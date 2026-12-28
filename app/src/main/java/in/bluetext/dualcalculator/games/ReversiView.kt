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
    private val gameKey: String = "reversi",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    companion object {
        private const val SIZE = 8
        private const val EMPTY = 0
        private const val BLACK = 1
        private const val WHITE = 2
        private const val AI_DELAY_MS = 380L

        private val DIRECTIONS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1),
            intArrayOf(0, -1),                     intArrayOf(0, 1),
            intArrayOf(1, -1),  intArrayOf(1, 0),  intArrayOf(1, 1)
        )

        private val WEIGHTS = arrayOf(
            intArrayOf(120, -20, 20,  5,  5, 20, -20, 120),
            intArrayOf(-20, -40, -5, -5, -5, -5, -40, -20),
            intArrayOf( 20,  -5, 15,  3,  3, 15,  -5,  20),
            intArrayOf(  5,  -5,  3,  3,  3,  3,  -5,   5),
            intArrayOf(  5,  -5,  3,  3,  3,  3,  -5,   5),
            intArrayOf( 20,  -5, 15,  3,  3, 15,  -5,  20),
            intArrayOf(-20, -40, -5, -5, -5, -5, -40, -20),
            intArrayOf(120, -20, 20,  5,  5, 20, -20, 120)
        )
    }

    private val board = Array(SIZE) { IntArray(SIZE) }
    private var currentPlayer = BLACK
    private var vsAi = true
    private var gameOver = false
    private var aiThinking = false

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null

    private val statusText: TextView
    private val scoreText: TextView
    private val modeButton: Button
    private val restartButton: Button
    private val boardView: BoardView

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#0F172A"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        }.getOrNull()

        statusText = TextView(context).apply {
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(4))
        }
        addView(statusText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        scoreText = TextView(context).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        addView(scoreText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        boardView = BoardView(context)
        val boardParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            bottomMargin = dp(10)
        }
        addView(boardView, boardParams)

        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }

        modeButton = Button(context).apply {
            text = "vs AI"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E293B"))
            setOnClickListener {
                vsAi = !vsAi
                text = if (vsAi) "vs AI" else "2P"
                restartGame()
            }
        }
        restartButton = Button(context).apply {
            text = "Restart"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#166534"))
            setOnClickListener { restartGame() }
        }

        controls.addView(modeButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(6)
        })
        controls.addView(restartButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(6)
        })
        addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        restartGame()
    }

    private fun restartGame() {
        handler.removeCallbacksAndMessages(null)
        aiThinking = false
        gameOver = false
        currentPlayer = BLACK
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                board[r][c] = EMPTY
            }
        }
        board[3][3] = WHITE
        board[3][4] = BLACK
        board[4][3] = BLACK
        board[4][4] = WHITE

        updateUi()
        boardView.invalidate()
    }

    private fun countDiscs(player: Int): Int {
        var count = 0
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                if (board[r][c] == player) count++
            }
        }
        return count
    }

    private fun opponent(player: Int): Int = if (player == BLACK) WHITE else BLACK

    private fun getFlips(r: Int, c: Int, player: Int): List<Pair<Int, Int>> {
        if (r !in 0 until SIZE || c !in 0 until SIZE || board[r][c] != EMPTY) {
            return emptyList()
        }
        val opp = opponent(player)
        val flips = mutableListOf<Pair<Int, Int>>()
        for (dir in DIRECTIONS) {
            val dr = dir[0]
            val dc = dir[1]
            var nr = r + dr
            var nc = c + dc
            val line = mutableListOf<Pair<Int, Int>>()
            while (nr in 0 until SIZE && nc in 0 until SIZE && board[nr][nc] == opp) {
                line.add(nr to nc)
                nr += dr
                nc += dc
            }
            if (line.isNotEmpty() && nr in 0 until SIZE && nc in 0 until SIZE && board[nr][nc] == player) {
                flips.addAll(line)
            }
        }
        return flips
    }

    private fun getValidMoves(player: Int): Map<Pair<Int, Int>, List<Pair<Int, Int>>> {
        val moves = mutableMapOf<Pair<Int, Int>, List<Pair<Int, Int>>>()
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                val flips = getFlips(r, c, player)
                if (flips.isNotEmpty()) {
                    moves[r to c] = flips
                }
            }
        }
        return moves
    }

    private fun makeMove(r: Int, c: Int): Boolean {
        val flips = getFlips(r, c, currentPlayer)
        if (flips.isEmpty()) return false

        board[r][c] = currentPlayer
        for ((fr, fc) in flips) {
            board[fr][fc] = currentPlayer
        }
        playTone(if (currentPlayer == BLACK) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_ACK, 55)

        val next = opponent(currentPlayer)
        val nextMoves = getValidMoves(next)
        if (nextMoves.isNotEmpty()) {
            currentPlayer = next
            updateUi()
        } else {
            val currentMoves = getValidMoves(currentPlayer)
            if (currentMoves.isNotEmpty()) {
                val skipped = if (next == BLACK) "Black" else "White"
                updateUi("$skipped has no moves — passed")
            } else {
                finishGame()
            }
        }

        boardView.invalidate()
        maybeTriggerAi()
        return true
    }

    private fun maybeTriggerAi() {
        if (!vsAi || gameOver || currentPlayer != WHITE || aiThinking) return
        aiThinking = true
        handler.postDelayed({
            aiThinking = false
            if (gameOver || currentPlayer != WHITE || !vsAi) return@postDelayed
            val moves = getValidMoves(WHITE)
            if (moves.isEmpty()) {
                val blackMoves = getValidMoves(BLACK)
                if (blackMoves.isNotEmpty()) {
                    currentPlayer = BLACK
                    updateUi("White has no moves — passed")
                } else {
                    finishGame()
                }
                boardView.invalidate()
                return@postDelayed
            }
            val best = moves.entries.maxByOrNull { (pos, flips) ->
                val (r, c) = pos
                WEIGHTS[r][c] + flips.size * 3
            }?.key
            if (best != null) {
                makeMove(best.first, best.second)
            }
        }, AI_DELAY_MS)
    }

    private fun finishGame() {
        gameOver = true
        val blackCount = countDiscs(BLACK)
        val whiteCount = countDiscs(WHITE)
        val message = when {
            blackCount > whiteCount -> "Black wins! ($blackCount – $whiteCount)"
            whiteCount > blackCount -> "White wins! ($whiteCount – $blackCount)"
            else -> "Draw! ($blackCount – $whiteCount)"
        }
        statusText.text = message
        scoreText.text = "● Black: $blackCount   ○ White: $whiteCount"
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
        onScore(gameKey, blackCount)
    }

    private fun updateUi(note: String? = null) {
        val blackCount = countDiscs(BLACK)
        val whiteCount = countDiscs(WHITE)
        scoreText.text = "● Black: $blackCount   ○ White: $whiteCount"
        if (gameOver) return
        val turnLabel = if (currentPlayer == BLACK) {
            "Black's turn"
        } else {
            if (vsAi) "White's turn (AI)" else "White's turn"
        }
        statusText.text = if (note != null) "$turnLabel • $note" else turnLabel
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!isSoundOn()) return
        runCatching {
            toneGenerator?.startTone(toneType, durationMs)
        }
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inner class BoardView(context: Context) : View(context) {
        private val feltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#166534")
            style = Paint.Style.FILL
        }
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4C26")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#052E16")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val blackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            style = Paint.Style.FILL
        }
        private val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 255, 255, 255)
            style = Paint.Style.FILL
        }

        private var boardLeft = 0f
        private var boardTop = 0f
        private var cellSize = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val boardSize = min(width, height).toFloat()
            cellSize = boardSize / SIZE
            boardLeft = (width - boardSize) / 2f
            boardTop = (height - boardSize) / 2f

            canvas.drawRect(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize, feltPaint)

            for (i in 0..SIZE) {
                val x = boardLeft + i * cellSize
                val y = boardTop + i * cellSize
                canvas.drawLine(x, boardTop, x, boardTop + boardSize, gridPaint)
                canvas.drawLine(boardLeft, y, boardLeft + boardSize, y, gridPaint)
            }
            canvas.drawRect(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize, borderPaint)

            val validMoves = if (!gameOver && !(vsAi && currentPlayer == WHITE)) {
                getValidMoves(currentPlayer).keys
            } else {
                emptySet()
            }

            val discRadius = cellSize * 0.4f
            val hintRadius = cellSize * 0.12f

            for (r in 0 until SIZE) {
                for (c in 0 until SIZE) {
                    val cx = boardLeft + (c + 0.5f) * cellSize
                    val cy = boardTop + (r + 0.5f) * cellSize
                    when (board[r][c]) {
                        BLACK -> {
                            canvas.drawCircle(cx, cy, discRadius, blackPaint)
                            canvas.drawCircle(cx, cy, discRadius, rimPaint)
                        }
                        WHITE -> {
                            canvas.drawCircle(cx, cy, discRadius, whitePaint)
                            canvas.drawCircle(cx, cy, discRadius, rimPaint)
                        }
                        EMPTY -> {
                            if ((r to c) in validMoves) {
                                canvas.drawCircle(cx, cy, hintRadius, hintPaint)
                            }
                        }
                    }
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_UP) return true
            if (gameOver || aiThinking || (vsAi && currentPlayer == WHITE)) return true
            if (cellSize <= 0f) return true

            val c = ((event.x - boardLeft) / cellSize).toInt()
            val r = ((event.y - boardTop) / cellSize).toInt()
            if (r in 0 until SIZE && c in 0 until SIZE) {
                makeMove(r, c)
            }
            return true
        }
    }
}
