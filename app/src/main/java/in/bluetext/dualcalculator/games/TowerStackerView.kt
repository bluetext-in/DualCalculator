package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.core.*
import org.json.JSONObject

class TowerStackerView(
    context: Context,
    internal val gameKey: String = "tower",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> },
    internal val gameContext: GameContext? = null
) : LinearLayout(context), PausableGame, GameSession {
    internal val juice = (gameContext?.juice as? GameJuice) ?: GameJuice()
    internal var onEndCallback: ((EndSummary) -> Unit)? = null
    internal var currentLevelId = 1
    internal var bestScore = gameContext?.progression?.getBestScore(gameKey) ?: 0
    override fun start() { if (::gameCanvas.isInitialized && gameCanvas.initialized) { gameCanvas.resetGame(); gameCanvas.startLoop() } }
    override fun pause() = pauseGame()
    override fun resume() = resumeGame()
    override fun restart() = start()
    override fun dispose() = pauseGame()
    override fun saveState(): String = JSONObject().put("levelId", currentLevelId).put("best", bestScore).toString()
    override fun restoreState(state: String) {
        val obj = runCatching { JSONObject(state) }.getOrNull() ?: return
        currentLevelId = obj.optInt("levelId", currentLevelId).coerceIn(1, 5)
        bestScore = maxOf(bestScore, obj.optInt("best", 0))
    }
    data class StackBlock(
        var left: Float,
        var right: Float,
        val level: Int,
        val colorTop: Int,
        val colorBottom: Int,
        var popScale: Float = 0f
    ) {
        val width: Float get() = right - left
    }
    data class FallingSlice(
        var left: Float,
        var right: Float,
        var y: Float,
        var vy: Float,
        var vx: Float,
        val colorTop: Int,
        val colorBottom: Int,
        var alpha: Float = 1f,
        var angle: Float = 0f,
        var vAngle: Float = if (vx >= 0f) 110f else -110f
    )
    data class PopRing(
        var cx: Float,
        var cy: Float,
        var halfWidth: Float,
        var alpha: Float = 1f,
        var expand: Float = 0f
    )
    internal val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: RuntimeException) {
        null
    }
    internal lateinit var scoreView: TextView
    internal lateinit var gameCanvas: StackerCanvas
    internal var score = 0
    internal var combo = 0
    internal var isGameOver = false
    init { initView() }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        gameCanvas.stopLoop()
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
        }
    }
    override fun pauseGame() {
        if (::gameCanvas.isInitialized) gameCanvas.stopLoop()
    }
    override fun resumeGame() {
        if (!::gameCanvas.isInitialized) return
        gameCanvas.lastFrameNanos = 0L
        if (gameCanvas.initialized) gameCanvas.startLoop()
    }
    internal inner class StackerCanvas(context: Context) : View(context) {
        internal val viewport = GameViewport(1080f, 1920f)
        init {
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                viewport.updateInsets(bars.left, bars.top, bars.right, bars.bottom); insets
            }
        }
        internal val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 255, 255, 255)
        }
        internal val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = 4f
        }
        internal val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        internal val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textAlign = Paint.Align.CENTER
        }
        internal val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 15, 23, 42)
        }
        internal val rect = RectF()
        internal var visuals: TowerStackerVisuals? = null
        internal val blocks = mutableListOf<StackBlock>()
        internal val slices = mutableListOf<FallingSlice>()
        internal val popRings = mutableListOf<PopRing>()
        internal var activeBlock: StackBlock? = null
        internal var direction = 1f
        internal var speed = 0f
        internal var blockHeight = 0f
        internal var baseY = 0f
        internal var cameraY = 0f
        internal var targetCameraY = 0f
        internal var perfectTolerance = 0f
        internal var initialized = false
        internal var lastFrameNanos = 0L
        internal var running = false
        internal var feedbackText = ""
        internal var feedbackAlpha = 0f
        internal var elapsedTime = 0f
        internal var endScoreText = ""
        internal var endBestText = ""
        internal val skylineX = FloatArray(10) { i -> i * 116f }
        internal val skylineW = FloatArray(10) { i -> 92f + (i % 3) * 18f }
        internal val skylineH = FloatArray(10) { i -> 260f + ((i * 97) % 340) }
        internal fun materialName(): String = when (currentLevelId) { 3 -> "glass"; 4, 5 -> "metal"; else -> "wood" }
        internal val palette = listOf(
            Color.parseColor("#38BDF8") to Color.parseColor("#0284C7"),
            Color.parseColor("#34D399") to Color.parseColor("#059669"),
            Color.parseColor("#FBBF24") to Color.parseColor("#D97706"),
            Color.parseColor("#F472B6") to Color.parseColor("#DB2777"),
            Color.parseColor("#A78BFA") to Color.parseColor("#7C3AED"),
            Color.parseColor("#FB7185") to Color.parseColor("#E11D48")
        )
        internal val frameRunnable = object : Runnable {
            override fun run() {
                if (!running) return
                val now = System.nanoTime()
                val dt = if (lastFrameNanos == 0L) 1f / 60f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNanos = now
                update(dt)
                invalidate()
                if (running) postOnAnimation(this)
            }
        }
        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); this@TowerStackerView.stackercanvas_onSizeChangedImpl(this, w, h, oldw, oldh) }
        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (initialized && onEndCallback == null) startLoop()
        }
        internal fun startLoop() = this@TowerStackerView.stackercanvas_startLoop(this)
        internal fun stopLoop() = this@TowerStackerView.stackercanvas_stopLoop(this)
        internal fun colorsForLevel(level: Int): Pair<Int, Int> {
            return palette[level % palette.size]
        }
        internal fun resetGame() = this@TowerStackerView.stackercanvas_resetGame(this)
        internal fun spawnNextBlock() = this@TowerStackerView.stackercanvas_spawnNextBlock(this)
        internal fun dropActiveBlock() = this@TowerStackerView.stackercanvas_dropActiveBlock(this)
        internal fun blockWorldY(level: Int): Float = baseY - (level + 1) * blockHeight
        internal fun blockScreenY(level: Int): Float = blockWorldY(level) + cameraY
        internal fun update(dt: Float) = this@TowerStackerView.stackercanvas_update(this, dt)
        internal fun drawBlock(canvas: Canvas, left: Float, top: Float, right: Float, height: Float, colorTop: Int, colorBottom: Int, alpha: Int = 255) = this@TowerStackerView.stackercanvas_drawBlock(this, canvas, left, top, right, height, colorTop, colorBottom, alpha)
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@TowerStackerView.stackercanvas_onDrawImpl(this, canvas) }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if (isGameOver) {
                    resetGame()
                } else {
                    dropActiveBlock()
                }
                return true
            }
            return super.onTouchEvent(event)
        }
    }
}
