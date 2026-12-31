package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min

class ReversiView(
    context: Context,
    internal val gameKey: String = "reversi",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {
    internal val board = Array(ReversiViewConsts.SIZE) { IntArray(ReversiViewConsts.SIZE) }
    internal var currentPlayer = ReversiViewConsts.BLACK
    internal var vsAi = true
    internal var gameOver = false
    internal var aiThinking = false
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = null
    internal lateinit var statusText: TextView
    internal lateinit var scoreText: TextView
    internal lateinit var modeButton: Button
    internal lateinit var restartButton: Button
    internal lateinit var boardView: BoardView
    init { initView() }
    internal fun opponent(player: Int): Int = if (player == ReversiViewConsts.BLACK) ReversiViewConsts.WHITE else ReversiViewConsts.BLACK
    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    internal inner class BoardView(context: Context) : View(context) {
        internal val feltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#166534")
            style = Paint.Style.FILL
        }
        internal val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4C26")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        internal val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#052E16")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        internal val blackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            style = Paint.Style.FILL
        }
        internal val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        internal val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        internal val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 255, 255, 255)
            style = Paint.Style.FILL
        }
        internal var boardLeft = 0f
        internal var boardTop = 0f
        internal var cellSize = 0f
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val boardSize = min(width, height).toFloat()
            cellSize = boardSize / ReversiViewConsts.SIZE
            boardLeft = (width - boardSize) / 2f
            boardTop = (height - boardSize) / 2f

            canvas.drawRect(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize, feltPaint)

            for (i in 0..ReversiViewConsts.SIZE) {
                val x = boardLeft + i * cellSize
                val y = boardTop + i * cellSize
                canvas.drawLine(x, boardTop, x, boardTop + boardSize, gridPaint)
                canvas.drawLine(boardLeft, y, boardLeft + boardSize, y, gridPaint)
            }
            canvas.drawRect(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize, borderPaint)

            val validMoves = if (!gameOver && !(vsAi && currentPlayer == ReversiViewConsts.WHITE)) {
                getValidMoves(currentPlayer).keys
            } else {
                emptySet()
            }

            val discRadius = cellSize * 0.4f
            val hintRadius = cellSize * 0.12f

            for (r in 0 until ReversiViewConsts.SIZE) {
                for (c in 0 until ReversiViewConsts.SIZE) {
                    val cx = boardLeft + (c + 0.5f) * cellSize
                    val cy = boardTop + (r + 0.5f) * cellSize
                    when (board[r][c]) {
                        ReversiViewConsts.BLACK -> {
                            canvas.drawCircle(cx, cy, discRadius, blackPaint)
                            canvas.drawCircle(cx, cy, discRadius, rimPaint)
                        }
                        ReversiViewConsts.WHITE -> {
                            canvas.drawCircle(cx, cy, discRadius, whitePaint)
                            canvas.drawCircle(cx, cy, discRadius, rimPaint)
                        }
                        ReversiViewConsts.EMPTY -> {
                            if ((r to c) in validMoves) {
                                canvas.drawCircle(cx, cy, hintRadius, hintPaint)
                            }
                        }
                    }
                }
            }
        }
        override fun onTouchEvent(event: MotionEvent): Boolean = this@ReversiView.boardview_onTouchEvent(this, event)
    }
}
