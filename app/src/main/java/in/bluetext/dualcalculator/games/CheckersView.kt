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

private data class CheckerPiece(
    val isRed: Boolean,
    val isKing: Boolean = false
)

private data class CheckerMove(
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
    private val gameKey: String = "checkers",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    private val boardSize = 8
    private val board: Array<Array<CheckerPiece?>> = Array(boardSize) { arrayOfNulls(boardSize) }

    private var isRedTurn = true
    private var vsAi = true
    private var gameOver = false
    private var winnerText = ""

    private var selectedRow = -1
    private var selectedCol = -1
    private var lockedJumpRow = -1
    private var lockedJumpCol = -1
    private var validMoves: List<CheckerMove> = emptyList()

    private var redCapturedCount = 0
    private var blackCapturedCount = 0
    private var redWins = 0
    private var blackWins = 0

    private val statusText: TextView
    private val scoreText: TextView
    private val modeButton: Button
    private val restartButton: Button
    private val boardView: BoardCanvasView

    private val aiRunnable = Runnable { performAiMove() }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#2A1D15"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        // Title & Status HUD
        val headerRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }

        statusText = TextView(context).apply {
            setTextColor(Color.parseColor("#F5E6D3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        scoreText = TextView(context).apply {
            setTextColor(Color.parseColor("#E3C598"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.END
        }

        headerRow.addView(statusText)
        headerRow.addView(scoreText)
        addView(headerRow)

        // Board Canvas
        boardView = BoardCanvasView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(4)
                bottomMargin = dp(10)
            }
        }
        addView(boardView)

        // Controls row
        val controlsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        modeButton = createStyledButton("Mode: vs AI", "#5A3E2B").apply {
            layoutParams = LayoutParams(0, dp(46), 1f).apply {
                marginEnd = dp(8)
            }
            setOnClickListener {
                vsAi = !vsAi
                text = if (vsAi) "Mode: vs AI" else "Mode: 2P"
                playTone(ToneGenerator.TONE_PROP_BEEP, 50)
                resetGame()
            }
        }

        restartButton = createStyledButton("Restart", "#9E3623").apply {
            layoutParams = LayoutParams(0, dp(46), 1f).apply {
                marginStart = dp(8)
            }
            setOnClickListener {
                playTone(ToneGenerator.TONE_PROP_BEEP, 60)
                resetGame()
            }
        }

        controlsRow.addView(modeButton)
        controlsRow.addView(restartButton)
        addView(controlsRow)

        resetGame()
    }

    private fun createStyledButton(label: String, colorHex: String): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.parseColor("#FFF8EE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor(colorHex))
                setStroke(dp(1), Color.parseColor("#C9A277"))
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun resetGame() {
        handler.removeCallbacks(aiRunnable)
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                board[r][c] = null
            }
        }
        // Black at top (rows 0..2), Red at bottom (rows 5..7)
        for (r in 0..2) {
            for (c in 0 until boardSize) {
                if ((r + c) % 2 == 1) {
                    board[r][c] = CheckerPiece(isRed = false, isKing = false)
                }
            }
        }
        for (r in 5..7) {
            for (c in 0 until boardSize) {
                if ((r + c) % 2 == 1) {
                    board[r][c] = CheckerPiece(isRed = true, isKing = false)
                }
            }
        }

        isRedTurn = true
        gameOver = false
        winnerText = ""
        selectedRow = -1
        selectedCol = -1
        lockedJumpRow = -1
        lockedJumpCol = -1
        validMoves = emptyList()
        redCapturedCount = 0
        blackCapturedCount = 0

        updateHud()
        boardView.invalidate()
    }

    private fun updateHud() {
        statusText.text = when {
            gameOver -> winnerText
            isRedTurn -> if (lockedJumpRow >= 0) "Red: Jump again!" else "Red's turn"
            else -> if (vsAi) "Black (AI) thinking..." else if (lockedJumpRow >= 0) "Black: Jump again!" else "Black's turn"
        }
        val blackLabel = if (vsAi) "AI" else "P2"
        scoreText.text = "Red $redWins  •  $blackLabel $blackWins"
    }

    private fun handleBoardTap(row: Int, col: Int) {
        if (gameOver) return
        if (vsAi && !isRedTurn) return
        if (row !in 0 until boardSize || col !in 0 until boardSize) return

        // If a valid destination for the currently selected piece was tapped, execute move
        val chosenMove = validMoves.firstOrNull { it.toRow == row && it.toCol == col }
        if (chosenMove != null) {
            executeMove(chosenMove)
            return
        }

        // If locked into a multi-jump, only allow re-selecting the jumping piece
        if (lockedJumpRow >= 0 && (row != lockedJumpRow || col != lockedJumpCol)) {
            return
        }

        val tappedPiece = board[row][col]
        if (tappedPiece != null && tappedPiece.isRed == isRedTurn) {
            val allTurnMoves = getAllValidMoves(isRedTurn)
            val pieceMoves = allTurnMoves.filter { it.fromRow == row && it.fromCol == col }
            if (pieceMoves.isNotEmpty()) {
                selectedRow = row
                selectedCol = col
                validMoves = pieceMoves
                playTone(ToneGenerator.TONE_PROP_ACK, 30)
            } else {
                selectedRow = -1
                selectedCol = -1
                validMoves = emptyList()
            }
            boardView.invalidate()
        } else {
            selectedRow = -1
            selectedCol = -1
            validMoves = emptyList()
            boardView.invalidate()
        }
    }

    private fun executeMove(move: CheckerMove) {
        val piece = board[move.fromRow][move.fromCol] ?: return
        board[move.fromRow][move.fromCol] = null

        var promoted = false
        val reachesKingRow = (piece.isRed && move.toRow == 0) || (!piece.isRed && move.toRow == boardSize - 1)
        val movedPiece = if (!piece.isKing && reachesKingRow) {
            promoted = true
            piece.copy(isKing = true)
        } else {
            piece
        }
        board[move.toRow][move.toCol] = movedPiece

        if (move.isCapture) {
            board[move.captureRow][move.captureCol] = null
            if (piece.isRed) {
                redCapturedCount++
                onScore(gameKey, redCapturedCount)
            } else {
                blackCapturedCount++
            }
            playTone(ToneGenerator.TONE_PROP_BEEP2, 70)
        } else {
            playTone(ToneGenerator.TONE_PROP_ACK, 35)
        }

        if (promoted) {
            playTone(ToneGenerator.TONE_CDMA_PIP, 90)
        }

        // Multi-jump check (only if not just promoted, standard American checkers ends turn on promotion)
        if (move.isCapture && !promoted) {
            val followUpJumps = getCaptureMovesForPiece(move.toRow, move.toCol, movedPiece)
            if (followUpJumps.isNotEmpty()) {
                lockedJumpRow = move.toRow
                lockedJumpCol = move.toCol
                selectedRow = move.toRow
                selectedCol = move.toCol
                validMoves = followUpJumps
                updateHud()
                boardView.invalidate()
                if (vsAi && !isRedTurn) {
                    handler.postDelayed(aiRunnable, 380)
                }
                return
            }
        }

        // End of turn
        lockedJumpRow = -1
        lockedJumpCol = -1
        selectedRow = -1
        selectedCol = -1
        validMoves = emptyList()
        isRedTurn = !isRedTurn

        checkGameOver()
        updateHud()
        boardView.invalidate()

        if (!gameOver && vsAi && !isRedTurn) {
            handler.postDelayed(aiRunnable, 420)
        }
    }

    private fun checkGameOver() {
        var redPieces = 0
        var blackPieces = 0
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                val p = board[r][c] ?: continue
                if (p.isRed) redPieces++ else blackPieces++
            }
        }

        val nextMoves = getAllValidMoves(isRedTurn)
        if (redPieces == 0 || (isRedTurn && nextMoves.isEmpty())) {
            gameOver = true
            blackWins++
            winnerText = if (vsAi) "Black (AI) wins!" else "Black wins!"
            playTone(ToneGenerator.TONE_SUP_ERROR, 180)
        } else if (blackPieces == 0 || (!isRedTurn && nextMoves.isEmpty())) {
            gameOver = true
            redWins++
            winnerText = "Red wins!"
            onScore(gameKey, redCapturedCount + 5)
            playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
        }
    }

    private fun performAiMove() {
        if (gameOver || isRedTurn || !vsAi) return

        val candidateMoves = if (lockedJumpRow >= 0) {
            val piece = board[lockedJumpRow][lockedJumpCol] ?: return
            getCaptureMovesForPiece(lockedJumpRow, lockedJumpCol, piece)
        } else {
            getAllValidMoves(isRed = false)
        }

        if (candidateMoves.isEmpty()) {
            checkGameOver()
            updateHud()
            boardView.invalidate()
            return
        }

        // Simple smart AI: prefer captures, king promotion, advancing, and avoiding leaving piece exposed
        val bestScore = candidateMoves.maxOf { scoreAiMove(it) }
        val bestMoves = candidateMoves.filter { scoreAiMove(it) == bestScore }
        val chosen = bestMoves[Random.nextInt(bestMoves.size)]
        executeMove(chosen)
    }

    private fun scoreAiMove(move: CheckerMove): Int {
        val piece = board[move.fromRow][move.fromCol] ?: return -999
        var score = 0
        if (move.isCapture) score += 100
        if (!piece.isKing && move.toRow == boardSize - 1) score += 60
        if (piece.isKing) score += 5
        // Prefer center columns slightly
        val centerDist = abs(move.toCol - 3.5)
        score += ((4.0 - centerDist) * 2).toInt()
        // Slight preference to advance regular pieces
        if (!piece.isKing) score += move.toRow * 2
        // Slight preference for safe destination (not immediately capturable)
        if (!isDestinationImmediatelyCapturable(move)) score += 15
        return score
    }

    private fun isDestinationImmediatelyCapturable(move: CheckerMove): Boolean {
        val moving = board[move.fromRow][move.fromCol] ?: return false
        val savedCapture = if (move.isCapture) board[move.captureRow][move.captureCol] else null
        board[move.fromRow][move.fromCol] = null
        board[move.toRow][move.toCol] = moving
        if (move.isCapture) board[move.captureRow][move.captureCol] = null

        val enemyCanCaptureToSpot = getAllCaptureMoves(isRed = true).any {
            it.captureRow == move.toRow && it.captureCol == move.toCol
        }

        // Restore board
        board[move.fromRow][move.fromCol] = moving
        board[move.toRow][move.toCol] = null
        if (move.isCapture) board[move.captureRow][move.captureCol] = savedCapture
        return enemyCanCaptureToSpot
    }

    private fun getAllValidMoves(isRed: Boolean): List<CheckerMove> {
        val captures = getAllCaptureMoves(isRed)
        if (captures.isNotEmpty()) return captures

        val regulars = mutableListOf<CheckerMove>()
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                val piece = board[r][c] ?: continue
                if (piece.isRed != isRed) continue
                for (dr in moveRowDirections(piece)) {
                    for (dc in listOf(-1, 1)) {
                        val nr = r + dr
                        val nc = c + dc
                        if (nr in 0 until boardSize && nc in 0 until boardSize && board[nr][nc] == null) {
                            regulars.add(CheckerMove(r, c, nr, nc))
                        }
                    }
                }
            }
        }
        return regulars
    }

    private fun getAllCaptureMoves(isRed: Boolean): List<CheckerMove> {
        val captures = mutableListOf<CheckerMove>()
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                val piece = board[r][c] ?: continue
                if (piece.isRed != isRed) continue
                captures.addAll(getCaptureMovesForPiece(r, c, piece))
            }
        }
        return captures
    }

    private fun getCaptureMovesForPiece(r: Int, c: Int, piece: CheckerPiece): List<CheckerMove> {
        val captures = mutableListOf<CheckerMove>()
        for (dr in moveRowDirections(piece)) {
            for (dc in listOf(-1, 1)) {
                val midR = r + dr
                val midC = c + dc
                val dstR = r + dr * 2
                val dstC = c + dc * 2
                if (dstR !in 0 until boardSize || dstC !in 0 until boardSize) continue
                val midPiece = board[midR][midC] ?: continue
                if (midPiece.isRed != piece.isRed && board[dstR][dstC] == null) {
                    captures.add(CheckerMove(r, c, dstR, dstC, midR, midC))
                }
            }
        }
        return captures
    }

    private fun moveRowDirections(piece: CheckerPiece): List<Int> {
        return when {
            piece.isKing -> listOf(-1, 1)
            piece.isRed -> listOf(-1)
            else -> listOf(1)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }

    private inner class BoardCanvasView(context: Context) : View(context) {
        private val lightSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EED9B7")
        }
        private val darkSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C3A21")
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B2414")
            style = Paint.Style.FILL
        }
        private val selectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4C430")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val moveHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#994CAF50")
            style = Paint.Style.FILL
        }
        private val captureHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B3FF5722")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val redPiecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C62828")
        }
        private val redRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EF5350")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        private val blackPiecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212121")
        }
        private val blackRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#616161")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55000000")
        }
        private val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD54F")
            style = Paint.Style.FILL
        }
        private val crownPath = Path()
        private val boardRect = RectF()

        private var cellSize = 0f
        private var startX = 0f
        private var startY = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val framePad = dp(8).toFloat()
            val usable = min(width, height) - framePad * 2f
            if (usable <= 0f) return

            cellSize = usable / boardSize
            startX = (width - usable) / 2f
            startY = (height - usable) / 2f

            // Outer dark wood frame
            boardRect.set(
                startX - framePad,
                startY - framePad,
                startX + usable + framePad,
                startY + usable + framePad
            )
            canvas.drawRoundRect(boardRect, dp(10).toFloat(), dp(10).toFloat(), borderPaint)

            // Draw squares
            for (r in 0 until boardSize) {
                for (c in 0 until boardSize) {
                    val left = startX + c * cellSize
                    val top = startY + r * cellSize
                    val paint = if ((r + c) % 2 == 0) lightSquarePaint else darkSquarePaint
                    canvas.drawRect(left, top, left + cellSize, top + cellSize, paint)
                }
            }

            // Highlight selected square
            if (selectedRow >= 0 && selectedCol >= 0) {
                val left = startX + selectedCol * cellSize
                val top = startY + selectedRow * cellSize
                canvas.drawRect(left + 3f, top + 3f, left + cellSize - 3f, top + cellSize - 3f, selectPaint)
            }

            // Highlight valid moves / captures
            for (move in validMoves) {
                val cx = startX + (move.toCol + 0.5f) * cellSize
                val cy = startY + (move.toRow + 0.5f) * cellSize
                if (move.isCapture) {
                    canvas.drawCircle(cx, cy, cellSize * 0.34f, captureHintPaint)
                } else {
                    canvas.drawCircle(cx, cy, cellSize * 0.17f, moveHintPaint)
                }
            }

            // Draw pieces
            val pieceRadius = cellSize * 0.38f
            for (r in 0 until boardSize) {
                for (c in 0 until boardSize) {
                    val piece = board[r][c] ?: continue
                    val cx = startX + (c + 0.5f) * cellSize
                    val cy = startY + (r + 0.5f) * cellSize

                    // Shadow
                    canvas.drawCircle(cx, cy + cellSize * 0.05f, pieceRadius, shadowPaint)

                    // Base circle & inner rim
                    val bodyPaint = if (piece.isRed) redPiecePaint else blackPiecePaint
                    val rimPaint = if (piece.isRed) redRimPaint else blackRimPaint
                    canvas.drawCircle(cx, cy, pieceRadius, bodyPaint)
                    canvas.drawCircle(cx, cy, pieceRadius * 0.78f, rimPaint)

                    if (piece.isKing) {
                        drawCrown(canvas, cx, cy, pieceRadius * 0.55f)
                    }
                }
            }
        }

        private fun drawCrown(canvas: Canvas, cx: Float, cy: Float, r: Float) {
            crownPath.reset()
            crownPath.moveTo(cx - r, cy + r * 0.65f)
            crownPath.lineTo(cx - r, cy - r * 0.25f)
            crownPath.lineTo(cx - r * 0.45f, cy + r * 0.15f)
            crownPath.lineTo(cx, cy - r * 0.65f)
            crownPath.lineTo(cx + r * 0.45f, cy + r * 0.15f)
            crownPath.lineTo(cx + r, cy - r * 0.25f)
            crownPath.lineTo(cx + r, cy + r * 0.65f)
            crownPath.close()
            canvas.drawPath(crownPath, crownPaint)
        }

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
