package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.random.Random

import `in`.bluetext.dualcalculator.games.core.PausableGame
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession

class ArrowDuelView(
    context: Context,
    internal val gameKey: String = "arrowduel",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    internal var pausedByHost = false
    internal var session: StageSession? = null
    override fun pauseGame() { pausedByHost = true }
    override fun resumeGame() {
        pausedByHost = false; gameCanvas.lastFrameMs = SystemClock.uptimeMillis(); gameCanvas.invalidate()
    }
    internal val gameCanvas = DuelCanvasView(context)
    fun host(gameContext: GameContext, home: () -> Unit): GameHostFrame =
        ArrowDuelStageHost(this, gameContext).host(home)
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
        internal val windMotesX = FloatArray(30) { Random.nextFloat() * worldW }
        internal val windMotesY = FloatArray(30) { 170f + Random.nextFloat() * 170f }
        internal val headRect = RectF()
        internal val bodyRect = RectF()
        internal val legRect = RectF()
        internal val arrowTip = Path().apply {
            moveTo(14f, 0f); lineTo(6f, -4f); lineTo(6f, 4f); close()
        }
        internal val terrainPath = Path()
        internal val farHillsPath = Path()
        internal val clouds = ArrayList<DuelCloud>()
        internal val floatingTexts = ArrayList<DuelFloatingText>()
        internal val arrow = DuelArrow()
        internal val leftArcher = DuelArcher(isLeft = true, x = 135f, groundY = 380f)
        internal val rightArcher = DuelArcher(isLeft = false, x = 825f, groundY = 380f)
        internal var phase = Phase.PLAYER_AIM
        internal var started = false
        internal var shownOpponent = -1
        internal var opponentLabel = ""
        internal var roundNumber = 1
        internal var opponent = 1
        internal var ladderWins = 0
        internal var bestOpponent = 0
        internal var resultSubmitted = false
        internal var runComplete = false
        internal var resultLabel = ""
        internal var leftHpLabel = ""
        internal var rightHpLabel = ""
        internal var shownLeftHp = -1
        internal var shownRightHp = -1
        internal var hitstopTimer = 0f
        internal var shakeTimer = 0f
        internal var shakePhase = 0f
        internal var feedbackLabel = ""
        internal var feedbackTimer = 0f
        internal var animTime = 0f
        internal var shotCount = 0
        internal var wind = 0f // px/s^2 horizontal accel
        internal var windLabel = "WIND CALM"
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
        internal val fogPaint get() = paints.fogPaint
        internal val windPaint get() = paints.windPaint
        internal val glowPaint get() = paints.glowPaint
        internal val highlightPaint get() = paints.highlightPaint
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
            val strength = kotlin.math.abs(wind / 10f).toInt()
            windLabel = when {
                wind > 8f -> "WIND → $strength"
                wind < -8f -> "WIND ← $strength"
                else -> "WIND CALM"
            }
        }
        internal fun startNewRound() = this@ArrowDuelView.duelcanvasview_startNewRound(this)
        internal fun restartMatch() = this@ArrowDuelView.duelcanvasview_restartMatch(this)
        internal fun fireArrow(fromLeft: Boolean, angle: Float, power: Float) = this@ArrowDuelView.duelcanvasview_fireArrow(this, fromLeft, angle, power)
        internal fun beginAiTurn() = this@ArrowDuelView.duelcanvasview_beginAiTurn(this)
        internal fun computeAiShot() = this@ArrowDuelView.duelcanvasview_computeAiShot(this)
        internal fun onTurnFinished() = this@ArrowDuelView.duelcanvasview_onTurnFinished(this)
        internal fun spawnText(text: String, x: Float, y: Float, color: Int, duration: Float = 1.0f) {
            floatingTexts.add(DuelFloatingText(text, x, y, color, duration, duration))
        }
        internal fun update(dt: Float) = this@ArrowDuelView.duelcanvasview_update(this, dt)
        internal fun updateArrow(dt: Float) = this@ArrowDuelView.duelcanvasview_updateArrow(this, dt)
        internal fun screenToWorldX(sx: Float): Float = (sx - offsetX) / scaleFactor
        internal fun screenToWorldY(sy: Float): Float = (sy - offsetY) / scaleFactor
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) started = true
            return if (this@ArrowDuelView.handleDuelTouch(this, event)) true else super.onTouchEvent(event)
        }
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@ArrowDuelView.duelcanvasview_onDrawImpl(this, canvas) }
        internal fun drawBackground(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawBackground(this, canvas)
        internal fun drawArcher(canvas: Canvas, a: DuelArcher) = this@ArrowDuelView.duelcanvasview_drawArcher(this, canvas, a)
        internal fun drawAimPreview(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawAimPreview(this, canvas)
        internal fun drawArrow(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawArrow(this, canvas)
        internal fun drawFloatingTexts(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawFloatingTexts(this, canvas)
        internal fun drawHud(canvas: Canvas) = this@ArrowDuelView.duelcanvasview_drawHud(this, canvas)
        internal fun drawHealthBar(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, a: DuelArcher, alignLeft: Boolean) = this@ArrowDuelView.duelcanvasview_drawHealthBar(this, canvas, x, y, w, h, a, alignLeft)
        internal fun drawRoundPips(canvas: Canvas, startX: Float, y: Float, won: Int, color: Int, alignLeft: Boolean) = this@ArrowDuelView.duelcanvasview_drawRoundPips(this, canvas, startX, y, won, color, alignLeft)
    }
}
