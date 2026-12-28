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

class FallingBlocksView(
    context: Context,
    private val gameKey: String = "blocks",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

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

    private companion object {
        const val COLS = 10
        const val ROWS = 20
        const val BASE_TICK_MS = 650L
        const val MIN_TICK_MS = 110L
        const val LEVEL_STEP_MS = 50L
        const val LINES_PER_LEVEL = 10

        val BG_COLOR = Color.parseColor("#090E1A")
        val PANEL_COLOR = Color.parseColor("#11192B")
        val GRID_COLOR = Color.parseColor("#1A253D")
        val BORDER_COLOR = Color.parseColor("#2A3B5E")
        val TEXT_COLOR = Color.parseColor("#E6EEFF")
        val MUTED_TEXT_COLOR = Color.parseColor("#8FA3C8")

        val SHAPES = listOf(
            // I
            Tetromino(1, Color.parseColor("#00E5FF"), arrayOf(intArrayOf(1, 1, 1, 1))),
            // O
            Tetromino(2, Color.parseColor("#FFD600"), arrayOf(intArrayOf(1, 1), intArrayOf(1, 1))),
            // T
            Tetromino(3, Color.parseColor("#C56CF0"), arrayOf(intArrayOf(0, 1, 0), intArrayOf(1, 1, 1))),
            // S
            Tetromino(4, Color.parseColor("#2ED573"), arrayOf(intArrayOf(0, 1, 1), intArrayOf(1, 1, 0))),
            // Z
            Tetromino(5, Color.parseColor("#FF4757"), arrayOf(intArrayOf(1, 1, 0), intArrayOf(0, 1, 1))),
            // J
            Tetromino(6, Color.parseColor("#3742FA"), arrayOf(intArrayOf(1, 0, 0), intArrayOf(1, 1, 1))),
            // L
            Tetromino(7, Color.parseColor("#FFA502"), arrayOf(intArrayOf(0, 0, 1), intArrayOf(1, 1, 1)))
        )

        val LINE_SCORES = intArrayOf(0, 100, 300, 500, 800)
    }

    private val board = Array(ROWS) { IntArray(COLS) }
    private var currentPiece: ActivePiece? = null
    private var nextTetromino: Tetromino = randomTetromino()
    private var score = 0
    private var linesCleared = 0
    private var level = 1
    private var gameOver = false

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null
    private val scoreText: TextView
    private val boardView: BoardCanvasView

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!gameOver) {
                stepDown(fromGravity = true)
                handler.postDelayed(this, currentTickDelay())
            }
        }
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(BG_COLOR)
        val pad = dp(10)
        setPadding(pad, pad, pad, pad)

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Throwable) {
            null
        }

        scoreText = TextView(context).apply {
            setTextColor(TEXT_COLOR)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(6))
        }
        addView(
            scoreText,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        boardView = BoardCanvasView(context)
        addView(
            boardView,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val controlsRow1 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }
        controlsRow1.addView(makeControlButton("◀", "#1E2D4A") { moveHorizontal(-1) })
        controlsRow1.addView(makeControlButton("↻", "#2A3F66") { rotatePiece() })
        controlsRow1.addView(makeControlButton("▶", "#1E2D4A") { moveHorizontal(1) })
        addView(
            controlsRow1,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        val controlsRow2 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(2))
        }
        controlsRow2.addView(makeControlButton("▼ Drop", "#1E2D4A") { softDrop() })
        controlsRow2.addView(makeControlButton("⤓ Hard", "#264653") { hardDrop() })
        controlsRow2.addView(makeControlButton("Restart", "#4A1E2D") { restartGame() })
        addView(
            controlsRow2,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        restartGame()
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

    private fun makeControlButton(label: String, bgHex: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(TEXT_COLOR)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), BORDER_COLOR)
            }
            setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                val m = dp(4)
                setMargins(m, 0, m, 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun restartGame() {
        handler.removeCallbacksAndMessages(null)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                board[r][c] = 0
            }
        }
        score = 0
        linesCleared = 0
        level = 1
        gameOver = false
        nextTetromino = randomTetromino()
        spawnPiece()
        updateHud()
        boardView.invalidate()
        handler.postDelayed(tickRunnable, currentTickDelay())
    }

    private fun currentTickDelay(): Long {
        val delay = BASE_TICK_MS - (level - 1) * LEVEL_STEP_MS
        return delay.coerceAtLeast(MIN_TICK_MS)
    }

    private fun randomTetromino(): Tetromino = SHAPES[Random.nextInt(SHAPES.size)]

    private fun cloneMatrix(src: Array<IntArray>): Array<IntArray> =
        Array(src.size) { r -> src[r].clone() }

    private fun spawnPiece() {
        val tet = nextTetromino
        nextTetromino = randomTetromino()
        val matrix = cloneMatrix(tet.shape)
        val startCol = (COLS - matrix[0].size) / 2
        val piece = ActivePiece(tet, matrix, 0, startCol)
        if (!canPlace(piece.matrix, piece.row, piece.col)) {
            currentPiece = null
            gameOver = true
            playTone(ToneGenerator.TONE_SUP_ERROR, 260)
            onScore(gameKey, score)
        } else {
            currentPiece = piece
        }
    }

    private fun canPlace(matrix: Array<IntArray>, row: Int, col: Int): Boolean {
        for (r in matrix.indices) {
            for (c in matrix[r].indices) {
                if (matrix[r][c] == 0) continue
                val nr = row + r
                val nc = col + c
                if (nc < 0 || nc >= COLS || nr < 0 || nr >= ROWS) return false
                if (board[nr][nc] != 0) return false
            }
        }
        return true
    }

    private fun moveHorizontal(dx: Int) {
        val piece = currentPiece ?: return
        if (gameOver) return
        if (canPlace(piece.matrix, piece.row, piece.col + dx)) {
            piece.col += dx
            playTone(ToneGenerator.TONE_PROP_BEEP, 25)
            boardView.invalidate()
        }
    }

    private fun rotatePiece() {
        val piece = currentPiece ?: return
        if (gameOver) return
        val h = piece.matrix.size
        val w = piece.matrix[0].size
        val rotated = Array(w) { r ->
            IntArray(h) { c ->
                piece.matrix[h - 1 - c][r]
            }
        }
        // Simple wall-kick offsets
        val kicks = intArrayOf(0, -1, 1, -2, 2)
        for (dx in kicks) {
            if (canPlace(rotated, piece.row, piece.col + dx)) {
                piece.matrix = rotated
                piece.col += dx
                playTone(ToneGenerator.TONE_PROP_BEEP2, 35)
                boardView.invalidate()
                return
            }
        }
    }

    private fun softDrop() {
        if (gameOver) return
        stepDown(fromGravity = false)
    }

    private fun hardDrop() {
        val piece = currentPiece ?: return
        if (gameOver) return
        var dropped = 0
        while (canPlace(piece.matrix, piece.row + 1, piece.col)) {
            piece.row += 1
            dropped += 1
        }
        if (dropped > 0) {
            score += dropped * 2
        }
        lockAndAdvance(piece)
    }

    private fun stepDown(fromGravity: Boolean) {
        val piece = currentPiece ?: return
        if (canPlace(piece.matrix, piece.row + 1, piece.col)) {
            piece.row += 1
            if (!fromGravity) {
                score += 1
                updateHud()
            }
            boardView.invalidate()
        } else {
            lockAndAdvance(piece)
        }
    }

    private fun lockAndAdvance(piece: ActivePiece) {
        for (r in piece.matrix.indices) {
            for (c in piece.matrix[r].indices) {
                if (piece.matrix[r][c] != 0) {
                    val br = piece.row + r
                    val bc = piece.col + c
                    if (br in 0 until ROWS && bc in 0 until COLS) {
                        board[br][bc] = piece.tetromino.color
                    }
                }
            }
        }
        val cleared = clearFullLines()
        if (cleared > 0) {
            val base = if (cleared < LINE_SCORES.size) LINE_SCORES[cleared] else 800
            score += base * level
            linesCleared += cleared
            level = 1 + (linesCleared / LINES_PER_LEVEL)
            playTone(ToneGenerator.TONE_PROP_ACK, 120)
            onScore(gameKey, score)
        } else {
            playTone(ToneGenerator.TONE_CDMA_PIP, 35)
        }
        spawnPiece()
        updateHud()
        boardView.invalidate()
    }

    private fun clearFullLines(): Int {
        var cleared = 0
        var r = ROWS - 1
        while (r >= 0) {
            var full = true
            for (c in 0 until COLS) {
                if (board[r][c] == 0) {
                    full = false
                    break
                }
            }
            if (full) {
                cleared += 1
                for (nr in r downTo 1) {
                    board[nr] = board[nr - 1].clone()
                }
                board[0] = IntArray(COLS)
            } else {
                r -= 1
            }
        }
        return cleared
    }

    private fun computeGhostRow(piece: ActivePiece): Int {
        var ghostRow = piece.row
        while (canPlace(piece.matrix, ghostRow + 1, piece.col)) {
            ghostRow += 1
        }
        return ghostRow
    }

    private fun updateHud() {
        val status = if (gameOver) "  •  GAME OVER" else ""
        scoreText.text = "Score: $score   Lines: $linesCleared   Lv: $level$status"
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (_: Throwable) {
            // Ignore audio failures
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inner class BoardCanvasView(context: Context) : View(context) {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_COLOR
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_TEXT_COLOR
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(BG_COLOR)

            val sideWidth = (width * 0.24f).coerceAtLeast(dp(64).toFloat())
            val availableW = (width - sideWidth - dp(10)).coerceAtLeast(100f)
            val availableH = (height - dp(8)).toFloat().coerceAtLeast(200f)

            val cellSize = minOf(availableW / COLS, availableH / ROWS)
            val boardW = cellSize * COLS
            val boardH = cellSize * ROWS
            val left = ((availableW - boardW) / 2f).coerceAtLeast(dp(2).toFloat())
            val top = (height - boardH) / 2f

            // Board background & border
            fillPaint.color = PANEL_COLOR
            rect.set(left, top, left + boardW, top + boardH)
            canvas.drawRoundRect(rect, dp(6).toFloat(), dp(6).toFloat(), fillPaint)

            strokePaint.color = GRID_COLOR
            strokePaint.strokeWidth = 1f
            for (r in 0..ROWS) {
                val y = top + r * cellSize
                canvas.drawLine(left, y, left + boardW, y, strokePaint)
            }
            for (c in 0..COLS) {
                val x = left + c * cellSize
                canvas.drawLine(x, top, x, top + boardH, strokePaint)
            }

            // Locked cells
            for (r in 0 until ROWS) {
                for (c in 0 until COLS) {
                    val color = board[r][c]
                    if (color != 0) {
                        drawCell(canvas, left, top, cellSize, r, c, color, alpha = 255)
                    }
                }
            }

            // Ghost + active piece
            val piece = currentPiece
            if (piece != null) {
                val ghostRow = computeGhostRow(piece)
                for (r in piece.matrix.indices) {
                    for (c in piece.matrix[r].indices) {
                        if (piece.matrix[r][c] != 0) {
                            drawGhostCell(
                                canvas,
                                left,
                                top,
                                cellSize,
                                ghostRow + r,
                                piece.col + c,
                                piece.tetromino.color
                            )
                        }
                    }
                }
                for (r in piece.matrix.indices) {
                    for (c in piece.matrix[r].indices) {
                        if (piece.matrix[r][c] != 0) {
                            drawCell(
                                canvas,
                                left,
                                top,
                                cellSize,
                                piece.row + r,
                                piece.col + c,
                                piece.tetromino.color,
                                alpha = 255
                            )
                        }
                    }
                }
            }

            // Board outer border
            strokePaint.color = BORDER_COLOR
            strokePaint.strokeWidth = dp(2).toFloat()
            rect.set(left, top, left + boardW, top + boardH)
            canvas.drawRoundRect(rect, dp(6).toFloat(), dp(6).toFloat(), strokePaint)

            // Next piece indicator panel
            val panelLeft = left + boardW + dp(10)
            val panelW = (width - panelLeft - dp(2)).coerceAtLeast(dp(56).toFloat())
            val panelH = dp(112).toFloat()
            val panelTop = top

            fillPaint.color = PANEL_COLOR
            rect.set(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH)
            canvas.drawRoundRect(rect, dp(8).toFloat(), dp(8).toFloat(), fillPaint)

            strokePaint.color = BORDER_COLOR
            strokePaint.strokeWidth = dp(1).toFloat()
            canvas.drawRoundRect(rect, dp(8).toFloat(), dp(8).toFloat(), strokePaint)

            labelPaint.textSize = dp(12).toFloat()
            canvas.drawText("NEXT", panelLeft + panelW / 2f, panelTop + dp(20), labelPaint)

            val shape = nextTetromino.shape
            val previewCell = minOf(
                (panelW - dp(16)) / 4f,
                (panelH - dp(38)) / 4f
            ).coerceAtLeast(dp(8).toFloat())
            val previewW = shape[0].size * previewCell
            val previewH = shape.size * previewCell
            val px = panelLeft + (panelW - previewW) / 2f
            val py = panelTop + dp(28) + (panelH - dp(34) - previewH) / 2f

            for (r in shape.indices) {
                for (c in shape[r].indices) {
                    if (shape[r][c] != 0) {
                        drawCell(canvas, px, py, previewCell, r, c, nextTetromino.color, alpha = 255)
                    }
                }
            }

            if (gameOver) {
                fillPaint.color = Color.argb(185, 9, 14, 26)
                rect.set(left, top, left + boardW, top + boardH)
                canvas.drawRoundRect(rect, dp(6).toFloat(), dp(6).toFloat(), fillPaint)

                textPaint.textSize = dp(20).toFloat()
                canvas.drawText("GAME OVER", left + boardW / 2f, top + boardH / 2f - dp(6), textPaint)
                labelPaint.textSize = dp(13).toFloat()
                canvas.drawText("Tap Restart", left + boardW / 2f, top + boardH / 2f + dp(18), labelPaint)
            }
        }

        private fun drawCell(
            canvas: Canvas,
            originX: Float,
            originY: Float,
            cellSize: Float,
            row: Int,
            col: Int,
            color: Int,
            alpha: Int
        ) {
            val inset = 1.5f
            val x = originX + col * cellSize + inset
            val y = originY + row * cellSize + inset
            val size = cellSize - inset * 2f
            rect.set(x, y, x + size, y + size)

            fillPaint.color = color
            fillPaint.alpha = alpha
            canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), fillPaint)

            strokePaint.color = Color.argb(90, 255, 255, 255)
            strokePaint.strokeWidth = 1f
            canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), strokePaint)
        }

        private fun drawGhostCell(
            canvas: Canvas,
            originX: Float,
            originY: Float,
            cellSize: Float,
            row: Int,
            col: Int,
            color: Int
        ) {
            val inset = 2f
            val x = originX + col * cellSize + inset
            val y = originY + row * cellSize + inset
            val size = cellSize - inset * 2f
            rect.set(x, y, x + size, y + size)

            fillPaint.color = color
            fillPaint.alpha = 55
            canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), fillPaint)

            strokePaint.color = Color.argb(140, Color.red(color), Color.green(color), Color.blue(color))
            strokePaint.strokeWidth = 1.5f
            canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), strokePaint)
        }
    }
}
