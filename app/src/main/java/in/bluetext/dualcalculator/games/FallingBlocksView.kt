package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

import `in`.bluetext.dualcalculator.games.core.EndSummary
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameJuice
import `in`.bluetext.dualcalculator.games.core.GameViewport
import `in`.bluetext.dualcalculator.games.core.PausableGame
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.core.ProgressionService

class FallingBlocksView(
    context: Context,
    internal val gameKey: String = "blocks",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> },
    internal val gameContext: GameContext? = null
) : LinearLayout(context), PausableGame, `in`.bluetext.dualcalculator.games.core.GameSession {
    internal val bag = BlockBag()
    internal var mode = 1
    internal var elapsed = 0L
    internal var gravity = 0L
    internal var grounded = 0L
    internal var lastTick = 0L
    internal var held: Tetromino? = null
    internal var usedHold = false
    internal lateinit var requestPause: () -> Unit
    override fun start() = Unit
    override fun pause() = pauseGame()
    override fun resume() = resumeGame()
    override fun restart() = restartGame()
    override fun dispose() = pauseGame()
    override fun saveState() = org.json.JSONObject().put("levelId", mode).put("best", bestScore).toString()
    override fun restoreState(state: String) {
        if (state.isBlank()) return
        val data = org.json.JSONObject(state)
        mode = data.optInt("levelId", 1).coerceIn(1, 3)
        bestScore = maxOf(bestScore, data.optInt("best"))
    }
    internal val juice = (gameContext?.juice as? GameJuice) ?: GameJuice()
    internal val materials = FallingBlockMaterials(
        (gameContext?.progression as? ProgressionService)?.selectedSkin("block") ?: "default"
    )
    internal var juiceFrames = 0
    internal var lastFrameAt = 0L
    internal var onEndCallback: ((EndSummary) -> Unit)? = null
    internal var bestScore = gameContext?.progression?.getBestScore(gameKey) ?: 0
    data class Tetromino(
        val id: Int,
        val color: Int,
        val shape: Array<IntArray>
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Tetromino) return false
            return id == other.id
        }

        override fun hashCode(): Int = id
    }
    data class ActivePiece(
        val tetromino: Tetromino,
        var matrix: Array<IntArray>,
        var row: Int,
        var col: Int
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is ActivePiece) return false
            return tetromino == other.tetromino && row == other.row && col == other.col
        }

        override fun hashCode(): Int = 31 * (31 * tetromino.hashCode() + row) + col
    }
    internal val board = Array(FallingBlocksViewConsts.ROWS) { IntArray(FallingBlocksViewConsts.COLS) }
    internal var currentPiece: ActivePiece? = null
    internal var nextTetromino: Tetromino = randomTetromino()
    internal var score = 0
    internal var linesCleared = 0
    internal var level = 1
    internal var gameOver = false
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = null
    internal lateinit var scoreText: TextView
    internal lateinit var boardView: BoardCanvasView
    internal val tickRunnable = object : Runnable {
        override fun run() {
            if (!gameOver) {
                tickMode()
                if (!gameOver) handler.postDelayed(this, 16L)
            }
        }
    }
    init { initView() }
    override fun pauseGame() {
        handler.removeCallbacks(tickRunnable)
    }
    override fun resumeGame() {
        handler.removeCallbacks(tickRunnable)
        lastTick = android.os.SystemClock.uptimeMillis()
        if (!gameOver) handler.postDelayed(tickRunnable, 16L)
    }
    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
            // Ignore release errors on shutdown
        }
        toneGenerator = null
        super.onDetachedFromWindow()
    }
    internal fun randomTetromino(): Tetromino = FallingBlocksViewConsts.SHAPES[bag.take()]
    internal fun cloneMatrix(src: Array<IntArray>): Array<IntArray> =
        Array(src.size) { r -> src[r].clone() }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    internal inner class BoardCanvasView(context: Context) : View(context) {
        internal val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        internal val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FallingBlocksViewConsts.TEXT_COLOR
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        internal val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FallingBlocksViewConsts.MUTED_TEXT_COLOR
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        internal val rect = RectF()
        internal val viewport = GameViewport(1080f, 1440f)
        init {
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                viewport.updateInsets(bars.left, bars.top, bars.right, bars.bottom); insets
            }
        }
        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); viewport.updateSize(w, h) }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val now = android.os.SystemClock.uptimeMillis()
            val dt = if (lastFrameAt == 0L) 0.016f else ((now - lastFrameAt).coerceAtMost(50L) / 1000f)
            lastFrameAt = now
            juice.update(dt)
            viewport.beginFrame(canvas, FallingBlocksViewConsts.BG_COLOR, 0xFF11192B.toInt())
            canvas.save()
            canvas.translate(juice.shakeX, juice.shakeY)
            this@FallingBlocksView.boardcanvasview_onDrawImpl(this, canvas)
            juice.draw(canvas, 1080f, 1440f)
            canvas.restore()
            viewport.endFrame(canvas)
            if (juiceFrames > 0) juiceFrames--
            if (juiceFrames > 0 || juice.shakeX != 0f || juice.shakeY != 0f || juice.flashAlpha > 0f) postInvalidateOnAnimation()
        }
        internal fun drawCell(canvas: Canvas,
            originX: Float,
            originY: Float,
            cellSize: Float,
            row: Int,
            col: Int,
            color: Int,
            alpha: Int,
            active: Boolean = false) = this@FallingBlocksView.boardcanvasview_drawCell(this, canvas, originX, originY, cellSize, row, col, color, alpha, active)
        internal fun drawGhostCell(canvas: Canvas,
            originX: Float,
            originY: Float,
            cellSize: Float,
            row: Int,
            col: Int,
            color: Int) = this@FallingBlocksView.boardcanvasview_drawGhostCell(this, canvas, originX, originY, cellSize, row, col, color)
    }
}
