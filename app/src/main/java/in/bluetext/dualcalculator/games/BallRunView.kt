package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.*
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.core.*
import org.json.JSONObject
import kotlin.math.floor
import kotlin.random.Random

class BallRunView(
    context: Context,
    internal val gameKey: String = "ballrun",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> },
    internal val gameContext: GameContext? = null
) : LinearLayout(context), PausableGame, GameSession {
    internal val juice = (gameContext?.juice as? GameJuice) ?: GameJuice()
    internal var onEndCallback: ((EndSummary) -> Unit)? = null
    internal var currentLevelId = 1
    internal var coyoteTimer = 0f
    internal var nearMissRow = -1
    internal var pausedByHost = false
    override fun pauseGame() { pausedByHost = true; gameContext?.audio?.rollingRate(0f) }
    override fun resumeGame() {
        pausedByHost = false
        lastFrameMs = SystemClock.uptimeMillis()
        canvasView.invalidate()
    }
    override fun start() { startGame(); resumeGame() }
    override fun pause() = pauseGame()
    override fun resume() = resumeGame()
    override fun restart() { resetWorld(); startGame(); resumeGame() }
    override fun dispose() = pauseGame()
    override fun saveState(): String = JSONObject().put("levelId", currentLevelId).put("best", bestScore).toString()
    override fun restoreState(state: String) {
        val obj = runCatching { JSONObject(state) }.getOrNull() ?: return
        currentLevelId = obj.optInt("levelId", currentLevelId).coerceIn(1, 25)
        bestScore = maxOf(bestScore, obj.optInt("best", 0))
    }
    data class ZonePalette(
        val name: String,
        val skyTop: Int,
        val skyMid: Int,
        val skyBottom: Int,
        val sunTop: Int,
        val sunBottom: Int,
        val tileA: Int,
        val tileB: Int,
        val rail: Int,
        val horizonGlow: Int
    )
    data class TrackRow(
        val index: Int,
        val gaps: BooleanArray,
        val blockLane: Int = -1,
        val hasSweeper: Boolean = false,
        val sweeperPhase: Float = 0f,
        val sweeperSpeed: Float = 1.6f,
        val gemLane: Int = -1,
        var gemCollected: Boolean = false,
        val boostLane: Int = -1,
        var boostUsed: Boolean = false,
        val shieldLane: Int = -1,
        var shieldCollected: Boolean = false
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is TrackRow) return false
            return index == other.index
        }

        override fun hashCode(): Int = index
    }
    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        var maxLife: Float,
        var size: Float,
        val color: Int
    )
    internal enum class GameState { READY, PLAYING, GAME_OVER }
    internal val zones = createBallRunZones()
    internal var state = GameState.READY
    internal var elapsed = 0f
    internal var pos = 0f
    internal var lanePos = 2f
    internal var ballRoll = 0f
    internal var gems = 0
    internal var bonus = 0
    internal var bestScore = 0
    internal var hasShield = false
    internal var boostTimer = 0f
    internal var hitstopTimer = 0f
    internal var shakeTimer = 0f
    internal var shakeIntensity = 0f
    internal var lastFrameMs = 0L
    internal var lastGeneratedRow = -1
    internal var gameOverReason = ""
    internal var holdLeft = false
    internal var holdRight = false
    internal var dragging = false
    internal var lastDragX = 0f
    internal var touchStartX = 0f
    internal var swipeTargetLane = -1f
    internal var bufferedSwipeDir = 0
    internal var zoneIndex = 0
    internal var speedLevel = 1
    internal var zoneBannerTimer = 0f
    internal val rows = ArrayList<TrackRow>(BallRunViewConsts.VISIBLE_ROWS + 8)
    internal val particles = ArrayList<Particle>(64)
    internal val rng = Random(SystemClock.uptimeMillis())
    internal var toneGen: ToneGenerator? = null
    internal val canvasView = GameCanvasView(context)
    init { initView() }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    internal fun currentScore(): Int = floor(pos / 3f).toInt() + 10 * gems + bonus
    override fun onDetachedFromWindow() {
        gameContext?.audio?.rollingRate(0f)
        super.onDetachedFromWindow()
        try {
            toneGen?.release()
        } catch (_: Throwable) {
        }
        toneGen = null
    }
    internal inner class GameCanvasView(context: Context) : View(context) {
        internal val viewport = GameViewport(BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H)
        init {
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                viewport.updateInsets(bars.left, bars.top, bars.right, bars.bottom); insets
            }
        }
        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); viewport.updateSize(w, h) }
        internal val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        internal val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        internal val path = Path()
        internal val rect = RectF()
        internal var lastZoneShaderIndex = -1
        internal var skyShader: LinearGradient? = null
        internal var sunShader: LinearGradient? = null
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (state == GameState.READY || state == GameState.GAME_OVER) {
                        startGame()
                        invalidate()
                        return true
                    }
                    dragging = true
                    lastDragX = event.x
                    touchStartX = event.x
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (dragging && state == GameState.PLAYING && width > 0) {
                        if (lastDragX == touchStartX && kotlin.math.abs(event.x - touchStartX) < width * 0.22f) return true
                        bufferedSwipeDir = 0
                        val dx = event.x - lastDragX
                        lastDragX = event.x
                        swipeTargetLane = -1f
                        lanePos = (lanePos + (dx / width.toFloat()) * 6.5f).coerceIn(0f, (BallRunViewConsts.LANES - 1).toFloat())
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging && event.actionMasked == MotionEvent.ACTION_UP && lastDragX == touchStartX) finishSwipe(event.x - touchStartX, width)
                    dragging = false
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@BallRunView.gamecanvasview_onDrawImpl(this, canvas) }
        internal fun ensureShaders(palette: ZonePalette) = this@BallRunView.gamecanvasview_ensureShaders(this, palette)
        internal fun drawSky(canvas: Canvas, palette: ZonePalette) = this@BallRunView.gamecanvasview_drawSky(this, canvas, palette)
        internal fun drawTrack(canvas: Canvas, palette: ZonePalette) = this@BallRunView.gamecanvasview_drawTrack(this, canvas, palette)
        internal fun drawBlock3D(canvas: Canvas, lane: Float, z: Float, topColor: Int, frontColor: Int) = this@BallRunView.gamecanvasview_drawBlock3D(this, canvas, lane, z, topColor, frontColor)
        internal fun drawBall(canvas: Canvas) = this@BallRunView.gamecanvasview_drawBall(this, canvas)
        internal fun drawParticles(canvas: Canvas) = this@BallRunView.gamecanvasview_drawParticles(this, canvas)
        internal fun drawHud(canvas: Canvas, palette: ZonePalette) = this@BallRunView.gamecanvasview_drawHud(this, canvas, palette)
        internal fun drawOverlay(canvas: Canvas, title: String, subtitle: String, cta: String) = this@BallRunView.gamecanvasview_drawOverlay(this, canvas, title, subtitle, cta)
    }
}
