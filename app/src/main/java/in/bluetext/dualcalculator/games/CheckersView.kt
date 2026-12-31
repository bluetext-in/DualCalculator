package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

internal data class CheckerPiece(
    val isRed: Boolean,
    val isKing: Boolean = false
)

internal data class CheckerMove(
    val fromRow: Int,
    val fromCol: Int,
    val toRow: Int,
    val toCol: Int,
    val captureRow: Int = -1,
    val captureCol: Int = -1
) {
    val isCapture: Boolean get() = captureRow >= 0 && captureCol >= 0
}

class CheckersView(
    context: Context,
    internal val gameKey: String = "checkers",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }
    internal val boardSize = 8
    internal val board: Array<Array<CheckerPiece?>> = Array(boardSize) { arrayOfNulls(boardSize) }
    internal var isRedTurn = true
    internal var vsAi = true
    internal var gameOver = false
    internal var winnerText = ""
    internal var selectedRow = -1
    internal var selectedCol = -1
    internal var lockedJumpRow = -1
    internal var lockedJumpCol = -1
    internal var validMoves: List<CheckerMove> = emptyList()
    internal var redCapturedCount = 0
    internal var blackCapturedCount = 0
    internal var redWins = 0
    internal var blackWins = 0
    internal lateinit var statusText: TextView
    internal lateinit var scoreText: TextView
    internal lateinit var modeButton: Button
    internal lateinit var restartButton: Button
    internal lateinit var boardView: BoardCanvasView
    internal val aiRunnable = Runnable { performAiMove() }
    init { initView() }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
    internal inner class BoardCanvasView(context: Context) : View(context) {
        internal val lightSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EED9B7")
        }
        internal val darkSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C3A21")
        }
        internal val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B2414")
            style = Paint.Style.FILL
        }
        internal val selectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4C430")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        internal val moveHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#994CAF50")
            style = Paint.Style.FILL
        }
        internal val captureHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B3FF5722")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        internal val redPiecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C62828")
        }
        internal val redRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EF5350")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        internal val blackPiecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212121")
        }
        internal val blackRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#616161")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        internal val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55000000")
        }
        internal val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD54F")
            style = Paint.Style.FILL
        }
        internal val crownPath = Path()
        internal val boardRect = RectF()
        internal var cellSize = 0f
        internal var startX = 0f
        internal var startY = 0f
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@CheckersView.boardcanvasview_onDrawImpl(this, canvas) }
        internal fun drawCrown(canvas: Canvas, cx: Float, cy: Float, r: Float) = this@CheckersView.boardcanvasview_drawCrown(this, canvas, cx, cy, r)
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN && cellSize > 0f) {
                val col = ((event.x - startX) / cellSize).toInt()
                val row = ((event.y - startY) / cellSize).toInt()
                if (row in 0 until boardSize && col in 0 until boardSize) {
                    handleBoardTap(row, col)
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
