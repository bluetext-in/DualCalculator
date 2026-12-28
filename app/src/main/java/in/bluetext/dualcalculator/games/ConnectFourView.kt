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
    private val gameKey: String = "connect_four",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private data class Cell(val row: Int, val col: Int)

    private data class FallingDisc(
        val col: Int,
        val targetRow: Int,
        val player: Int,
        var currentRow: Float
    )

    companion object {
        private const val COLS = 7
        private const val ROWS = 6
        private const val EMPTY = 0
        private const val PLAYER_1 = 1
        private const val PLAYER_2 = 2

        private const val BOARD_COLOR = 0xFF1D4ED8.toInt()
        private const val SLOT_COLOR = 0xFF0F172A.toInt()
        private const val RED_COLOR = 0xFFEF4444.toInt()
        private const val YELLOW_COLOR = 0xFFFBBF24.toInt()
        private const val HIGHLIGHT_COLOR = Color.WHITE
    }

    private val board = Array(ROWS) { IntArray(COLS) }
    private var winningCells: List<Cell> = emptyList()
    private var currentPlayer = PLAYER_1
    private var vsAi = true
    private var gameOver = false
    private var isAnimating = false
    private var aiThinking = false
    private var player1Wins = 0
    private var fallingDisc: FallingDisc? = null
    private var dropAnimator: ValueAnimator? = null

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }

    private val statusText: TextView
    private val boardView: BoardView
    private val modeButton: Button
    private val restartButton: Button

    private val aiRunnable = Runnable {
        aiThinking = false
        if (!gameOver && vsAi && currentPlayer == PLAYER_2) {
            val col = chooseAiColumn()
            if (col >= 0) {
                dropInColumn(col)
            }
        }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        statusText = TextView(context).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(10))
        }
        addView(
            statusText,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        boardView = BoardView(context)
        addView(
            boardView,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val controlsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(4))
        }

        modeButton = Button(context).apply {
            text = "vs AI"
            setOnClickListener {
                vsAi = !vsAi
                text = if (vsAi) "vs AI" else "2P"
                playTone(ToneGenerator.TONE_PROP_BEEP, 40)
                restart()
            }
        }
        controlsRow.addView(
            modeButton,
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        )

        restartButton = Button(context).apply {
            text = "Restart"
            setOnClickListener {
                playTone(ToneGenerator.TONE_PROP_BEEP2, 40)
                restart()
            }
        }
        controlsRow.addView(
            restartButton,
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        )

        addView(
            controlsRow,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        updateStatus()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Ignore audio errors on devices without audio sink
        }
    }

    private fun restart() {
        removeCallbacks(aiRunnable)
        dropAnimator?.cancel()
        dropAnimator = null
        fallingDisc = null
        isAnimating = false
        aiThinking = false
        gameOver = false
        winningCells = emptyList()
        currentPlayer = PLAYER_1
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                board[r][c] = EMPTY
            }
        }
        updateStatus()
        boardView.invalidate()
    }

    private fun updateStatus() {
        statusText.text = when {
            gameOver && winningCells.isNotEmpty() -> {
                val winner = board[winningCells[0].row][winningCells[0].col]
                if (winner == PLAYER_1) {
                    "Red Wins!"
                } else {
                    if (vsAi) "AI (Yellow) Wins!" else "Yellow Wins!"
                }
            }
            gameOver -> "Draw!"
            currentPlayer == PLAYER_1 -> "Red's Turn"
            vsAi -> "AI Thinking..."
            else -> "Yellow's Turn"
        }
    }

    private fun findOpenRow(col: Int): Int {
        for (r in ROWS - 1 downTo 0) {
            if (board[r][col] == EMPTY) return r
        }
        return -1
    }

    private fun dropInColumn(col: Int) {
        if (col !in 0 until COLS || gameOver || isAnimating) return
        val targetRow = findOpenRow(col)
        if (targetRow < 0) return

        val player = currentPlayer
        isAnimating = true
        val disc = FallingDisc(col = col, targetRow = targetRow, player = player, currentRow = -0.6f)
        fallingDisc = disc
        playTone(ToneGenerator.TONE_PROP_ACK, 35)

        dropAnimator?.cancel()
        val duration = (160L + targetRow * 45L)
        dropAnimator = ValueAnimator.ofFloat(-0.6f, targetRow.toFloat()).apply {
            this.duration = duration
            interpolator = BounceInterpolator()
            addUpdateListener { anim ->
                disc.currentRow = anim.animatedValue as Float
                boardView.invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (fallingDisc !== disc) return
                    fallingDisc = null
                    isAnimating = false
                    board[targetRow][col] = player
                    onDiscLanded(targetRow, col, player)
                }
            })
            start()
        }
    }

    private fun onDiscLanded(row: Int, col: Int, player: Int) {
        val win = findWinningFour(player)
        if (win.isNotEmpty()) {
            winningCells = win
            gameOver = true
            if (player == PLAYER_1) {
                player1Wins++
                onScore(gameKey, player1Wins)
                playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
            } else {
                playTone(ToneGenerator.TONE_PROP_NACK, 180)
            }
            updateStatus()
            boardView.invalidate()
            return
        }

        if (isBoardFull()) {
            gameOver = true
            playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
            updateStatus()
            boardView.invalidate()
            return
        }

        currentPlayer = if (player == PLAYER_1) PLAYER_2 else PLAYER_1
        updateStatus()
        boardView.invalidate()

        if (vsAi && currentPlayer == PLAYER_2) {
            aiThinking = true
            postDelayed(aiRunnable, 260L)
        }
    }

    private fun isBoardFull(): Boolean {
        for (c in 0 until COLS) {
            if (board[0][c] == EMPTY) return false
        }
        return true
    }

    private fun findWinningFour(player: Int): List<Cell> {
        val dirs = arrayOf(
            intArrayOf(0, 1),
            intArrayOf(1, 0),
            intArrayOf(1, 1),
            intArrayOf(1, -1)
        )
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (board[r][c] != player) continue
                for (d in dirs) {
                    val dr = d[0]
                    val dc = d[1]
                    val cells = mutableListOf(Cell(r, c))
                    for (step in 1..3) {
                        val nr = r + dr * step
                        val nc = c + dc * step
                        if (nr in 0 until ROWS && nc in 0 until COLS && board[nr][nc] == player) {
                            cells.add(Cell(nr, nc))
                        } else {
                            break
                        }
                    }
                    if (cells.size == 4) return cells
                }
            }
        }
        return emptyList()
    }

    private fun chooseAiColumn(): Int {
        // 1. Take winning move if available
        for (c in 0 until COLS) {
            val r = findOpenRow(c)
            if (r < 0) continue
            board[r][c] = PLAYER_2
            val wins = findWinningFour(PLAYER_2).isNotEmpty()
            board[r][c] = EMPTY
            if (wins) return c
        }

        // 2. Block player 1's winning move
        for (c in 0 until COLS) {
            val r = findOpenRow(c)
            if (r < 0) continue
            board[r][c] = PLAYER_1
            val blocks = findWinningFour(PLAYER_1).isNotEmpty()
            board[r][c] = EMPTY
            if (blocks) return c
        }

        // 3. Prefer center column, then outward
        val order = intArrayOf(3, 2, 4, 1, 5, 0, 6)
        for (c in order) {
            if (findOpenRow(c) >= 0) return c
        }
        return -1
    }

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

    private inner class BoardView(context: Context) : View(context) {
        private val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BOARD_COLOR
            style = Paint.Style.FILL
        }
        private val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SLOT_COLOR
            style = Paint.Style.FILL
        }
        private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = HIGHLIGHT_COLOR
            style = Paint.Style.STROKE
        }
        private val boardRect = RectF()

        private var cellSize = 0f
        private var boardLeft = 0f
        private var boardTop = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            cellSize = minOf(w / COLS, h / ROWS)
            val boardW = cellSize * COLS
            val boardH = cellSize * ROWS
            boardLeft = (w - boardW) / 2f
            boardTop = (h - boardH) / 2f

            boardRect.set(boardLeft, boardTop, boardLeft + boardW, boardTop + boardH)
            val corner = cellSize * 0.2f
            canvas.drawRoundRect(boardRect, corner, corner, boardPaint)

            val radius = cellSize * 0.40f
            highlightPaint.strokeWidth = cellSize * 0.08f

            for (r in 0 until ROWS) {
                for (c in 0 until COLS) {
                    val cx = boardLeft + (c + 0.5f) * cellSize
                    val cy = boardTop + (r + 0.5f) * cellSize
                    val value = board[r][c]
                    when (value) {
                        PLAYER_1 -> {
                            discPaint.color = RED_COLOR
                            canvas.drawCircle(cx, cy, radius, discPaint)
                        }
                        PLAYER_2 -> {
                            discPaint.color = YELLOW_COLOR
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
                discPaint.color = if (disc.player == PLAYER_1) RED_COLOR else YELLOW_COLOR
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
                if (vsAi && currentPlayer == PLAYER_2) return true
                if (cellSize <= 0f) return true
                val col = ((event.x - boardLeft) / cellSize).toInt()
                if (col in 0 until COLS) {
                    dropInColumn(col)
                }
                return true
            }
            return super.onTouchEvent(event)
        }
    }
}
