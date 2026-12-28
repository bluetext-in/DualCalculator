package `in`.bluetext.dualcalculator.games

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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import kotlin.random.Random

class WoodBlockPuzzleView(
    context: Context,
    private val gameKey: String = "woodblock",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class BlockShape(val cells: List<Pair<Int, Int>>, val color: Int)
    data class TrayPiece(val shape: BlockShape, var placed: Boolean = false)

    private val gridSize = 9
    private val board = Array(gridSize) { IntArray(gridSize) } // 0 = empty, else color
    private val tray = arrayOfNulls<TrayPiece>(3)
    private var selectedTrayIndex: Int = -1
    private var score: Int = 0
    private var gameOver: Boolean = false

    private var toneGenerator: ToneGenerator? = null

    private val scoreText: TextView
    private val statusText: TextView
    private val canvasView: BoardCanvasView

    private val shapes: List<BlockShape> = listOf(
        // Singles & small lines
        BlockShape(listOf(0 to 0), 0xFFD4A373.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1), 0xFFBC8A5F.toInt()),
        BlockShape(listOf(0 to 0, 1 to 0), 0xFFBC8A5F.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2), 0xFFA47148.toInt()),
        BlockShape(listOf(0 to 0, 1 to 0, 2 to 0), 0xFFA47148.toInt()),
        // 4-cell lines
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), 0xFF8B5E34.toInt()),
        BlockShape(listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), 0xFF8B5E34.toInt()),
        // Squares
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), 0xFFC68B59.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2, 2 to 0, 2 to 1, 2 to 2), 0xFF7F4F24.toInt()),
        // L-shapes (small)
        BlockShape(listOf(0 to 0, 1 to 0, 1 to 1), 0xFFB07D62.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 0), 0xFFB07D62.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 1), 0xFFB07D62.toInt()),
        BlockShape(listOf(0 to 1, 1 to 0, 1 to 1), 0xFFB07D62.toInt()),
        // T-shape
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), 0xFF9C6644.toInt()),
        // Z/S shapes
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), 0xFFCC9966.toInt()),
        BlockShape(listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1), 0xFFCC9966.toInt())
    )

    init {
        orientation = VERTICAL
        setBackgroundColor(0xFF3E2723.toInt())
        val pad = (12 * resources.displayMetrics.density).toInt()
        setPadding(pad, pad, pad, pad)

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        } catch (_: Exception) {
            null
        }

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        scoreText = TextView(context).apply {
            text = "Score: 0"
            setTextColor(0xFFFFE0B2.toInt())
            textSize = 18f
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val restartBtn = Button(context).apply {
            text = "Restart"
            setOnClickListener { resetGame() }
        }

        header.addView(scoreText)
        header.addView(restartBtn)
        addView(header)

        statusText = TextView(context).apply {
            text = "Tap a piece or drag to place"
            setTextColor(0xFFD7CCC8.toInt())
            textSize = 13f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, pad / 2, 0, pad / 2)
        }
        addView(statusText)

        canvasView = BoardCanvasView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        addView(canvasView)

        refillTray()
        updateScoreUi()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }

    private fun playTone(tone: Int, durationMs: Int = 80) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun resetGame() {
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                board[r][c] = 0
            }
        }
        score = 0
        gameOver = false
        selectedTrayIndex = -1
        refillTray()
        statusText.text = "Tap a piece or drag to place"
        updateScoreUi()
        canvasView.invalidate()
    }

    private fun refillTray() {
        for (i in tray.indices) {
            val shape = shapes[Random.nextInt(shapes.size)]
            tray[i] = TrayPiece(shape, placed = false)
        }
    }

    private fun canPlace(shape: BlockShape, row: Int, col: Int): Boolean {
        for ((dr, dc) in shape.cells) {
            val r = row + dr
            val c = col + dc
            if (r !in 0 until gridSize || c !in 0 until gridSize) return false
            if (board[r][c] != 0) return false
        }
        return true
    }

    private fun placePiece(trayIdx: Int, row: Int, col: Int): Boolean {
        if (gameOver) return false
        val piece = tray.getOrNull(trayIdx) ?: return false
        if (piece.placed) return false
        if (!canPlace(piece.shape, row, col)) {
            playTone(ToneGenerator.TONE_SUP_ERROR, 60)
            return false
        }

        for ((dr, dc) in piece.shape.cells) {
            board[row + dr][col + dc] = piece.shape.color
        }
        piece.placed = true
        selectedTrayIndex = -1

        val cellPoints = piece.shape.cells.size * 10
        val clearedCount = clearCompletedLinesAndBoxes()
        val bonusPoints = clearedCount * 50
        score += cellPoints + bonusPoints
        onScore(gameKey, score)

        if (clearedCount > 0) {
            playTone(ToneGenerator.TONE_PROP_ACK, 120)
            statusText.text = "Cleared $clearedCount! +${cellPoints + bonusPoints}"
        } else {
            playTone(ToneGenerator.TONE_PROP_BEEP, 60)
            statusText.text = "+$cellPoints"
        }

        if (tray.all { it == null || it.placed }) {
            refillTray()
        }

        if (!anyPieceFits()) {
            gameOver = true
            statusText.text = "Game Over! Score: $score"
            playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200)
        }

        updateScoreUi()
        canvasView.invalidate()
        return true
    }

    private fun clearCompletedLinesAndBoxes(): Int {
        val fullRows = mutableListOf<Int>()
        val fullCols = mutableListOf<Int>()
        val fullBoxes = mutableListOf<Pair<Int, Int>>()

        for (r in 0 until gridSize) {
            if ((0 until gridSize).all { c -> board[r][c] != 0 }) {
                fullRows.add(r)
            }
        }
        for (c in 0 until gridSize) {
            if ((0 until gridSize).all { r -> board[r][c] != 0 }) {
                fullCols.add(c)
            }
        }
        for (br in 0 until 3) {
            for (bc in 0 until 3) {
                var allFilled = true
                for (r in br * 3 until br * 3 + 3) {
                    for (c in bc * 3 until bc * 3 + 3) {
                        if (board[r][c] == 0) {
                            allFilled = false
                            break
                        }
                    }
                    if (!allFilled) break
                }
                if (allFilled) {
                    fullBoxes.add(br to bc)
                }
            }
        }

        for (r in fullRows) {
            for (c in 0 until gridSize) board[r][c] = 0
        }
        for (c in fullCols) {
            for (r in 0 until gridSize) board[r][c] = 0
        }
        for ((br, bc) in fullBoxes) {
            for (r in br * 3 until br * 3 + 3) {
                for (c in bc * 3 until bc * 3 + 3) {
                    board[r][c] = 0
                }
            }
        }

        return fullRows.size + fullCols.size + fullBoxes.size
    }

    private fun anyPieceFits(): Boolean {
        for (piece in tray) {
            if (piece == null || piece.placed) continue
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    if (canPlace(piece.shape, r, c)) return true
                }
            }
        }
        return false
    }

    private fun updateScoreUi() {
        scoreText.text = "Score: $score"
    }

    private inner class BoardCanvasView(context: Context) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5D4037.toInt() }
        private val cellLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8D6E63.toInt() }
        private val cellDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF795548.toInt() }
        private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF3E2723.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val subgridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2B1B17.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        private val trayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4E342E.toInt() }
        private val selectedTrayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFD54F.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        private val previewPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        private var boardLeft = 0f
        private var boardTop = 0f
        private var boardSize = 0f
        private var cellSize = 0f
        private var trayTop = 0f
        private var trayHeight = 0f
        private var trayWidth = 0f

        private var draggingIndex = -1
        private var dragX = 0f
        private var dragY = 0f
        private var hoverRow = -1
        private var hoverCol = -1

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val trayAreaH = h * 0.24f
            val gap = h * 0.03f
            val availBoardH = h - trayAreaH - gap
            boardSize = min(w, availBoardH)
            boardLeft = (w - boardSize) / 2f
            boardTop = (availBoardH - boardSize) / 2f
            cellSize = boardSize / gridSize

            trayTop = availBoardH + gap
            trayHeight = trayAreaH
            trayWidth = w / 3f

            // Board frame
            rect.set(boardLeft - 6f, boardTop - 6f, boardLeft + boardSize + 6f, boardTop + boardSize + 6f)
            canvas.drawRoundRect(rect, 12f, 12f, bgPaint)

            // 9x9 cells
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    val left = boardLeft + c * cellSize + 2f
                    val top = boardTop + r * cellSize + 2f
                    val right = boardLeft + (c + 1) * cellSize - 2f
                    val bottom = boardTop + (r + 1) * cellSize - 2f
                    rect.set(left, top, right, bottom)

                    val color = board[r][c]
                    if (color != 0) {
                        blockPaint.color = color
                        canvas.drawRoundRect(rect, 6f, 6f, blockPaint)
                        canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
                    } else {
                        val isAltBox = ((r / 3) + (c / 3)) % 2 == 0
                        canvas.drawRoundRect(rect, 4f, 4f, if (isAltBox) cellLightPaint else cellDarkPaint)
                    }
                }
            }

            // 3x3 subgrid lines
            for (i in 0..3) {
                val pos = i * 3 * cellSize
                canvas.drawLine(boardLeft + pos, boardTop, boardLeft + pos, boardTop + boardSize, subgridPaint)
                canvas.drawLine(boardLeft, boardTop + pos, boardLeft + boardSize, boardTop + pos, subgridPaint)
            }

            // Placement preview while dragging
            if (draggingIndex in tray.indices && hoverRow in 0 until gridSize && hoverCol in 0 until gridSize) {
                val piece = tray[draggingIndex]
                if (piece != null && !piece.placed) {
                    val valid = canPlace(piece.shape, hoverRow, hoverCol)
                    previewPaint.color = if (valid) 0x88FFE082.toInt() else 0x88EF5350.toInt()
                    for ((dr, dc) in piece.shape.cells) {
                        val r = hoverRow + dr
                        val c = hoverCol + dc
                        if (r in 0 until gridSize && c in 0 until gridSize) {
                            rect.set(
                                boardLeft + c * cellSize + 3f,
                                boardTop + r * cellSize + 3f,
                                boardLeft + (c + 1) * cellSize - 3f,
                                boardTop + (r + 1) * cellSize - 3f
                            )
                            canvas.drawRoundRect(rect, 6f, 6f, previewPaint)
                        }
                    }
                }
            }

            // 3 piece trays
            for (i in 0 until 3) {
                val tLeft = i * trayWidth + 8f
                val tRight = (i + 1) * trayWidth - 8f
                val tTop = trayTop + 4f
                val tBottom = trayTop + trayHeight - 4f
                rect.set(tLeft, tTop, tRight, tBottom)
                canvas.drawRoundRect(rect, 10f, 10f, trayBgPaint)
                if (i == selectedTrayIndex) {
                    canvas.drawRoundRect(rect, 10f, 10f, selectedTrayPaint)
                }

                val piece = tray[i]
                if (piece != null && !piece.placed && i != draggingIndex) {
                    drawPieceInBox(canvas, piece.shape, tLeft, tTop, tRight - tLeft, tBottom - tTop)
                }
            }

            // Draw dragged piece floating under finger
            if (draggingIndex in tray.indices) {
                val piece = tray[draggingIndex]
                if (piece != null && !piece.placed) {
                    val maxR = piece.shape.cells.maxOf { it.first } + 1
                    val maxC = piece.shape.cells.maxOf { it.second } + 1
                    val startX = dragX - (maxC * cellSize) / 2f
                    val startY = dragY - (maxR * cellSize) / 2f - cellSize * 0.6f
                    blockPaint.color = piece.shape.color
                    for ((dr, dc) in piece.shape.cells) {
                        rect.set(
                            startX + dc * cellSize + 2f,
                            startY + dr * cellSize + 2f,
                            startX + (dc + 1) * cellSize - 2f,
                            startY + (dr + 1) * cellSize - 2f
                        )
                        canvas.drawRoundRect(rect, 6f, 6f, blockPaint)
                        canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
                    }
                }
            }
        }

        private fun drawPieceInBox(canvas: Canvas, shape: BlockShape, left: Float, top: Float, w: Float, h: Float) {
            val rows = shape.cells.maxOf { it.first } + 1
            val cols = shape.cells.maxOf { it.second } + 1
            val maxCell = min((w * 0.8f) / cols, (h * 0.8f) / rows)
            val totalW = cols * maxCell
            val totalH = rows * maxCell
            val ox = left + (w - totalW) / 2f
            val oy = top + (h - totalH) / 2f

            blockPaint.color = shape.color
            for ((dr, dc) in shape.cells) {
                rect.set(
                    ox + dc * maxCell + 2f,
                    oy + dr * maxCell + 2f,
                    ox + (dc + 1) * maxCell - 2f,
                    oy + (dr + 1) * maxCell - 2f
                )
                canvas.drawRoundRect(rect, 4f, 4f, blockPaint)
                canvas.drawRoundRect(rect, 4f, 4f, borderPaint)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (gameOver) return super.onTouchEvent(event)
            val x = event.x
            val y = event.y

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Check tray touch
                    if (y >= trayTop && y <= trayTop + trayHeight) {
                        val idx = (x / trayWidth).toInt().coerceIn(0, 2)
                        val piece = tray[idx]
                        if (piece != null && !piece.placed) {
                            selectedTrayIndex = idx
                            draggingIndex = idx
                            dragX = x
                            dragY = y
                            updateHover(x, y)
                            playTone(ToneGenerator.TONE_PROP_BEEP2, 30)
                            invalidate()
                            return true
                        }
                    }
                    // Check board touch when a piece is already selected (tap-to-place)
                    if (selectedTrayIndex in tray.indices &&
                        x in boardLeft..(boardLeft + boardSize) &&
                        y in boardTop..(boardTop + boardSize)
                    ) {
                        val col = ((x - boardLeft) / cellSize).toInt().coerceIn(0, gridSize - 1)
                        val row = ((y - boardTop) / cellSize).toInt().coerceIn(0, gridSize - 1)
                        placePiece(selectedTrayIndex, row, col)
                        return true
                    }
                }

                MotionEvent.ACTION_MOVE -> {
                    if (draggingIndex in tray.indices) {
                        dragX = x
                        dragY = y
                        updateHover(x, y)
                        invalidate()
                        return true
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (draggingIndex in tray.indices) {
                        val idx = draggingIndex
                        if (hoverRow in 0 until gridSize && hoverCol in 0 until gridSize) {
                            placePiece(idx, hoverRow, hoverCol)
                        }
                        draggingIndex = -1
                        hoverRow = -1
                        hoverCol = -1
                        invalidate()
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }

        private fun updateHover(x: Float, y: Float) {
            val piece = tray.getOrNull(draggingIndex) ?: run {
                hoverRow = -1
                hoverCol = -1
                return
            }
            val maxR = piece.shape.cells.maxOf { it.first } + 1
            val maxC = piece.shape.cells.maxOf { it.second } + 1
            val anchorX = x - (maxC * cellSize) / 2f + cellSize * 0.5f
            val anchorY = y - (maxR * cellSize) / 2f - cellSize * 0.6f + cellSize * 0.5f

            if (anchorX in boardLeft..(boardLeft + boardSize) && anchorY in boardTop..(boardTop + boardSize)) {
                hoverCol = ((anchorX - boardLeft) / cellSize).toInt()
                hoverRow = ((anchorY - boardTop) / cellSize).toInt()
            } else {
                hoverRow = -1
                hoverCol = -1
            }
        }
    }
}
