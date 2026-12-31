package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

import `in`.bluetext.dualcalculator.games.core.PausableGame

class ArrowDuelView(
    context: Context,
    internal val gameKey: String = "arrow_duel",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    internal var pausedByHost = false
    override fun pauseGame() { pausedByHost = true }
    override fun resumeGame() {
        pausedByHost = false; gameCanvas.lastFrameMs = SystemClock.uptimeMillis(); gameCanvas.invalidate()
    }
    internal val gameCanvas = DuelCanvasView(context)
    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#1e293b"))
        addView(
            gameCanvas,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
    }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        gameCanvas.releaseResources()
    }
    internal enum class Phase {
        PLAYER_AIM,
        ARROW_FLYING,
        AI_THINK,
        AI_AIM,
        ROUND_OVER,
        MATCH_OVER
    }
    internal data class Cloud(var x: Float, val y: Float, val scale: Float, val speed: Float)
    internal data class Arrow(
        var x: Float = 0f,
        var y: Float = 0f,
        var vx: Float = 0f,
        var vy: Float = 0f,
        var active: Boolean = false,
        var ownerLeft: Boolean = true,
        val trail: ArrayList<Pair<Float, Float>> = ArrayList()
    )
    internal data class FloatingText(
        val text: String,
        var x: Float,
        var y: Float,
        val color: Int,
        var life: Float,
        val maxLife: Float
    )
    internal data class Archer(
        val isLeft: Boolean,
        var x: Float,
        var groundY: Float,
        var hp: Int = 100,
        var roundsWon: Int = 0,
        var aimAngle: Float = 0f, // radians
        var aimPower: Float = 0f, // 0..1
        var hitFlash: Float = 0f
    ) {
        val color: Int = if (isLeft) Color.parseColor("#2f7bff") else Color.parseColor("#ff4d6d")
        val bowX: Float get() = x + if (isLeft) 14f else -14f
        val bowY: Float get() = groundY - 42f
        val headY: Float get() = groundY - 62f
        val headRadius: Float get() = 11f

        fun headRect(): RectF = RectF(x - 12f, groundY - 73f, x + 12f, groundY - 50f)
        fun bodyRect(): RectF = RectF(x - 13f, groundY - 50f, x + 13f, groundY - 24f)
        fun legRect(): RectF = RectF(x - 14f, groundY - 24f, x + 14f, groundY)
    }
    internal inner class DuelCanvasView(context: Context) : View(context) {
        internal val worldW = 960f
        internal val worldH = 540f
        internal val gravity = 520f
        internal val maxArrowSpeed = 880f
        internal val maxDragDist = 140f
        internal var scaleFactor = 1f
        internal var offsetX = 0f
        internal var offsetY = 0f
        internal var lastFrameMs = 0L
        internal var toneGen: ToneGenerator? = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Exception) {
            null
        }
        internal val terrainY = FloatArray(worldW.toInt() + 1)
        internal val terrainPath = Path()
        internal val farHillsPath = Path()
        internal val clouds = ArrayList<Cloud>()
        internal val floatingTexts = ArrayList<FloatingText>()
        internal val arrow = Arrow()
        internal val leftArcher = Archer(isLeft = true, x = 135f, groundY = 380f)
        internal val rightArcher = Archer(isLeft = false, x = 825f, groundY = 380f)
        internal var phase = Phase.PLAYER_AIM
        internal var roundNumber = 1
        internal var shotCount = 0
        internal var wind = 0f // px/s^2 horizontal accel
        internal var currentTurnLeft = true
        internal var matchScore = 0
        internal var roundBanner = ""
        internal var phaseTimer = 0f
        internal var isDragging = false
        internal var dragStartX = 0f
        internal var dragStartY = 0f
        internal var dragCurX = 0f
        internal var dragCurY = 0f
        internal var aiStartAngle = (PI - 0.55).toFloat()
        internal var aiStartPower = 0.5f
        internal var aiTargetAngle = (PI - 0.65).toFloat()
        internal var aiTargetPower = 0.72f
        internal val paints = ArrowDuelPaints()
        internal val skyPaint get() = paints.skyPaint; internal val sunPaint get() = paints.sunPaint
        internal val sunGlowPaint get() = paints.sunGlowPaint; internal val cloudPaint get() = paints.cloudPaint
        internal val hillPaint get() = paints.hillPaint; internal val groundPaint get() = paints.groundPaint
        internal val grassTopPaint get() = paints.grassTopPaint; internal val fillPaint get() = paints.fillPaint
        internal val strokePaint get() = paints.strokePaint; internal val textPaint get() = paints.textPaint
        internal val aimDotPaint get() = paints.aimDotPaint; internal val dragLinePaint get() = paints.dragLinePaint
        internal val hudBgPaint get() = paints.hudBgPaint
        init {
            skyPaint.shader = LinearGradient(
                0f, 0f, 0f, worldH,
                Color.parseColor("#5ec8ff"),
                Color.parseColor("#d8f3ff"),
                Shader.TileMode.CLAMP
            )
            initClouds()
            generateTerrain()
            shiftWind()
            lastFrameMs = SystemClock.uptimeMillis()
        }
        internal fun releaseResources() = this@ArrowDuelView.duelcanvasview_releaseResources(this)
        internal fun playTone(tone: Int, durationMs: Int) = this@ArrowDuelView.duelcanvasview_playTone(this, tone, durationMs)
        internal fun initClouds() = this@ArrowDuelView.duelcanvasview_initClouds(this)
        internal fun generateTerrain() = this@ArrowDuelView.duelcanvasview_generateTerrain(this)
        internal fun getGroundY(x: Float): Float = this@ArrowDuelView.duelcanvasview_getGroundY(this, x)
        internal fun shiftWind() {
            wind = (Random.nextFloat() * 2f - 1f) * 110f
        }
        internal fun startNewRound() = this@ArrowDuelView.duelcanvasview_startNewRound(this)
        internal fun restartMatch() = this@ArrowDuelView.duelcanvasview_restartMatch(this)
        internal fun fireArrow(fromLeft: Boolean, angle: Float, power: Float) = this@ArrowDuelView.duelcanvasview_fireArrow(this, fromLeft, angle, power)
        internal fun beginAiTurn() = this@ArrowDuelView.duelcanvasview_beginAiTurn(this)
        internal fun computeAiShot() = this@ArrowDuelView.duelcanvasview_computeAiShot(this)
        internal fun onTurnFinished() = this@ArrowDuelView.duelcanvasview_onTurnFinished(this)
        internal fun spawnText(text: String, x: Float, y: Float, color: Int, duration: Float = 1.0f) {
            floatingTexts.add(FloatingText(text, x, y, color, duration, duration))
        }
        internal fun update(dt: Float) = this@ArrowDuelView.duelcanvasview_update(this, dt)
        internal fun updateArrow(dt: Float) = this@ArrowDuelView.duelcanvasview_updateArrow(this, dt)
        internal fun screenToWorldX(sx: Float): Float = (sx - offsetX) / scaleFactor
        internal fun screenToWorldY(sy: Float): Float = (sy - offsetY) / scaleFactor
        override fun onTouchEvent(event: MotionEvent): Boolean =
            if (this@ArrowDuelView.handleDuelTouch(this, event)) true else super.onTouchEvent(event)
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@ArrowDuelView.duelcanvasview_onDrawImpl(this, canvas) }
        internal fun drawBackground(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawBackground(this, canvas)
        internal fun drawArcher(canvas: Canvas, a: Archer) = this@ArrowDuelView.duelcanvasview_drawArcher(this, canvas, a)
        internal fun drawAimPreview(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawAimPreview(this, canvas)
        internal fun drawArrow(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawArrow(this, canvas)
        internal fun drawFloatingTexts(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawFloatingTexts(this, canvas)
        internal fun drawHud(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawHud(this, canvas)
        internal fun drawHealthBar(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, a: Archer, alignLeft: Boolean) = this@ArrowDuelView.duelcanvasview_drawHealthBar(this, canvas, x, y, w, h, a, alignLeft)
        internal fun drawRoundPips(canvas: Canvas, startX: Float, y: Float, won: Int, color: Int, alignLeft: Boolean) = this@ArrowDuelView.duelcanvasview_drawRoundPips(this, canvas, startX, y, won, color, alignLeft)
    }
}
