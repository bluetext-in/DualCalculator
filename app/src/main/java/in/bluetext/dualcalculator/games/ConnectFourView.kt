package `in`.bluetext.dualcalculator.games

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.BounceInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class ConnectFourView(
    context: Context,
    internal val gameKey: String = "connect_four",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {
    internal data class Cell(val row: Int, val col: Int)
    internal data class FallingDisc(
        val col: Int,
        val targetRow: Int,
        val player: Int,
        var currentRow: Float
    )
    internal val board = Array(ConnectFourViewConsts.ROWS) { IntArray(ConnectFourViewConsts.COLS) }
    internal var winningCells: List<Cell> = emptyList()
    internal var currentPlayer = ConnectFourViewConsts.PLAYER_1
    internal var vsAi = true
    internal var gameOver = false
    internal var isAnimating = false
    internal var aiThinking = false
    internal var player1Wins = 0
    internal var fallingDisc: FallingDisc? = null
    internal var dropAnimator: ValueAnimator? = null
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }
    internal lateinit var statusText: TextView
    internal lateinit var boardView: BoardView
    internal lateinit var modeButton: Button
    internal lateinit var restartButton: Button
    internal val aiRunnable = Runnable {
        aiThinking = false
        if (!gameOver && vsAi && currentPlayer == ConnectFourViewConsts.PLAYER_2) {
            val col = chooseAiColumn()
            if (col >= 0) {
                dropInColumn(col)
            }
        }
    }
    init { initView() }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(aiRunnable)
        dropAnimator?.cancel()
        dropAnimator = null
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore release errors
        }
        toneGenerator = null
    }
    internal inner class BoardView(context: Context) : View(context) {
        internal val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ConnectFourViewConsts.BOARD_COLOR
            style = Paint.Style.FILL
        }
        internal val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ConnectFourViewConsts.SLOT_COLOR
            style = Paint.Style.FILL
        }
        internal val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        internal val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ConnectFourViewConsts.HIGHLIGHT_COLOR
            style = Paint.Style.STROKE
        }
        internal val boardRect = RectF()
        internal var cellSize = 0f
        internal var boardLeft = 0f
        internal var boardTop = 0f
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            cellSize = minOf(w / ConnectFourViewConsts.COLS, h / ConnectFourViewConsts.ROWS)
            val boardW = cellSize * ConnectFourViewConsts.COLS
            val boardH = cellSize * ConnectFourViewConsts.ROWS
            boardLeft = (w - boardW) / 2f
            boardTop = (h - boardH) / 2f

            boardRect.set(boardLeft, boardTop, boardLeft + boardW, boardTop + boardH)
            val corner = cellSize * 0.2f
            canvas.drawRoundRect(boardRect, corner, corner, boardPaint)

            val radius = cellSize * 0.40f
            highlightPaint.strokeWidth = cellSize * 0.08f

            for (r in 0 until ConnectFourViewConsts.ROWS) {
                for (c in 0 until ConnectFourViewConsts.COLS) {
                    val cx = boardLeft + (c + 0.5f) * cellSize
                    val cy = boardTop + (r + 0.5f) * cellSize
                    val value = board[r][c]
                    when (value) {
                        ConnectFourViewConsts.PLAYER_1 -> {
                            discPaint.color = ConnectFourViewConsts.RED_COLOR
                            canvas.drawCircle(cx, cy, radius, discPaint)
                        }
                        ConnectFourViewConsts.PLAYER_2 -> {
                            discPaint.color = ConnectFourViewConsts.YELLOW_COLOR
                            canvas.drawCircle(cx, cy, radius, discPaint)
                        }
                        else -> {
                            canvas.drawCircle(cx, cy, radius, slotPaint)
                        }
                    }
                }
            }

            // Draw falling disc
            fallingDisc?.let { disc ->
                val cx = boardLeft + (disc.col + 0.5f) * cellSize
                val cy = boardTop + (disc.currentRow + 0.5f) * cellSize
                discPaint.color = if (disc.player == ConnectFourViewConsts.PLAYER_1) ConnectFourViewConsts.RED_COLOR else ConnectFourViewConsts.YELLOW_COLOR
                canvas.drawCircle(cx, cy, radius, discPaint)
            }

            // Highlight winning 4 discs
            for (cell in winningCells) {
                val cx = boardLeft + (cell.col + 0.5f) * cellSize
                val cy = boardTop + (cell.row + 0.5f) * cellSize
                canvas.drawCircle(cx, cy, radius * 0.96f, highlightPaint)
            }
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if (gameOver || isAnimating || aiThinking) return true
                if (vsAi && currentPlayer == ConnectFourViewConsts.PLAYER_2) return true
                if (cellSize <= 0f) return true
                val col = ((event.x - boardLeft) / cellSize).toInt()
                if (col in 0 until ConnectFourViewConsts.COLS) {
                    dropInColumn(col)
                }
                return true
            }
            return super.onTouchEvent(event)
        }
    }
}
