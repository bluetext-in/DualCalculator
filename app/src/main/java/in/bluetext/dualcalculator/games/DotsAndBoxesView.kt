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

class DotsAndBoxesView(
    context: Context,
    private val gameKey: String = "dots_boxes",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private data class Edge(val isHorizontal: Boolean, val row: Int, val col: Int)

    private val gridSize = 4 // 4x4 boxes, 5x5 dots
    private val dotCount = gridSize + 1

    // hEdges[row][col]: 0 = unclaimed, 1 = player 1 (blue), 2 = player 2 / AI (red)
    private val hEdges = Array(dotCount) { IntArray(gridSize) }
    private val vEdges = Array(gridSize) { IntArray(dotCount) }
    // boxes[row][col]: 0 = unclaimed, 1 = player 1, 2 = player 2 / AI
    private val boxes = Array(gridSize) { IntArray(gridSize) }

    private var currentPlayer = 1
    private var vsAi = true
    private var gameOver = false
    private var p1Score = 0
    private var p2Score = 0

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    private val modeButton: Button
    private val scoreText: TextView
    private val statusText: TextView
    private val restartButton: Button
    private val boardView: BoardView

    private val aiRunnable = Runnable { performAiMove() }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#0F172A"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        // Top controls row
        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        modeButton = Button(context).apply {
            text = "vs AI"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            isAllCaps = false
            background = pillDrawable("#1E293B", "#334155")
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minimumHeight = 0
            minHeight = 0
            setOnClickListener {
                vsAi = !vsAi
                text = if (vsAi) "vs AI" else "2P"
                restartGame()
            }
        }

        scoreText = TextView(context).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        restartButton = Button(context).apply {
            text = "Restart"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            isAllCaps = false
            background = pillDrawable("#334155", "#475569")
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minimumHeight = 0
            minHeight = 0
            setOnClickListener { restartGame() }
        }

        topRow.addView(modeButton)
        topRow.addView(scoreText)
        topRow.addView(restartButton)
        addView(topRow)

        statusText = TextView(context).apply {
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        }
        addView(statusText)

        boardView = BoardView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        addView(boardView)

        updateHud()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun pillDrawable(fillHex: String, strokeHex: String): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor(fillHex))
            setStroke(dp(1), Color.parseColor(strokeHex))
        }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Ignore audio errors on restricted devices
        }
    }

    private fun restartGame() {
        handler.removeCallbacks(aiRunnable)
        for (r in 0 until dotCount) hEdges[r].fill(0)
        for (r in 0 until gridSize) {
            vEdges[r].fill(0)
            boxes[r].fill(0)
        }
        currentPlayer = 1
        gameOver = false
        p1Score = 0
        p2Score = 0
        updateHud()
        boardView.invalidate()
    }

    private fun updateHud() {
        val p2Label = if (vsAi) "AI" else "P2"
        scoreText.text = "P1: $p1Score  •  $p2Label: $p2Score"
        statusText.text = when {
            gameOver -> when {
                p1Score > p2Score -> "P1 wins!"
                p2Score > p1Score -> "$p2Label wins!"
                else -> "It's a draw!"
            }
            currentPlayer == 1 -> "P1's turn (Blue)"
            else -> "$p2Label's turn (Red)"
        }
    }

    private fun claimEdge(edge: Edge) {
        if (gameOver) return
        val claimed = if (edge.isHorizontal) {
            if (hEdges[edge.row][edge.col] != 0) return
            hEdges[edge.row][edge.col] = currentPlayer
            true
        } else {
            if (vEdges[edge.row][edge.col] != 0) return
            vEdges[edge.row][edge.col] = currentPlayer
            true
        }
        if (!claimed) return

        val boxesCompleted = checkAndFillBoxes()
        if (boxesCompleted > 0) {
            playTone(ToneGenerator.TONE_PROP_ACK, 90)
        } else {
            playTone(ToneGenerator.TONE_PROP_BEEP, 45)
        }

        if (p1Score + p2Score == gridSize * gridSize) {
            gameOver = true
            playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
            updateHud()
            boardView.invalidate()
            onScore(gameKey, p1Score)
            return
        }

        if (boxesCompleted == 0) {
            currentPlayer = if (currentPlayer == 1) 2 else 1
        }
        updateHud()
        boardView.invalidate()

        if (vsAi && currentPlayer == 2 && !gameOver) {
            handler.removeCallbacks(aiRunnable)
            handler.postDelayed(aiRunnable, 320L)
        }
    }

    private fun checkAndFillBoxes(): Int {
        var gained = 0
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (boxes[r][c] == 0 && countSides(r, c) == 4) {
                    boxes[r][c] = currentPlayer
                    if (currentPlayer == 1) p1Score++ else p2Score++
                    gained++
                }
            }
        }
        return gained
    }

    private fun countSides(r: Int, c: Int): Int {
        var count = 0
        if (hEdges[r][c] != 0) count++
        if (hEdges[r + 1][c] != 0) count++
        if (vEdges[r][c] != 0) count++
        if (vEdges[r][c + 1] != 0) count++
        return count
    }

    private fun getAvailableEdges(): List<Edge> {
        val list = ArrayList<Edge>()
        for (r in 0 until dotCount) {
            for (c in 0 until gridSize) {
                if (hEdges[r][c] == 0) list.add(Edge(true, r, c))
            }
        }
        for (r in 0 until gridSize) {
            for (c in 0 until dotCount) {
                if (vEdges[r][c] == 0) list.add(Edge(false, r, c))
            }
        }
        return list
    }

    private fun adjacentBoxes(edge: Edge): List<Pair<Int, Int>> {
        val result = ArrayList<Pair<Int, Int>>(2)
        if (edge.isHorizontal) {
            if (edge.row > 0) result.add(edge.row - 1 to edge.col)
            if (edge.row < gridSize) result.add(edge.row to edge.col)
        } else {
            if (edge.col > 0) result.add(edge.row to edge.col - 1)
            if (edge.col < gridSize) result.add(edge.row to edge.col)
        }
        return result
    }

    private fun performAiMove() {
        if (gameOver || !vsAi || currentPlayer != 2) return
        val available = getAvailableEdges()
        if (available.isEmpty()) return

        // 1. Complete any 3-sided box immediately.
        val scoringMoves = available.filter { edge ->
            adjacentBoxes(edge).any { (r, c) -> countSides(r, c) == 3 }
        }
        if (scoringMoves.isNotEmpty()) {
            claimEdge(scoringMoves[Random.nextInt(scoringMoves.size)])
            return
        }

        // 2. Avoid giving away a 3-sided box (moves that leave an adjacent box at 2 sides -> 3).
        val safeMoves = available.filter { edge ->
            adjacentBoxes(edge).none { (r, c) -> countSides(r, c) == 2 }
        }
        val pool = if (safeMoves.isNotEmpty()) safeMoves else available
        claimEdge(pool[Random.nextInt(pool.size)])
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore
        }
        toneGenerator = null
        super.onDetachedFromWindow()
    }

    private inner class BoardView(context: Context) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.FILL
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            style = Paint.Style.STROKE
            strokeWidth = dp(1).toFloat()
        }
        private val guideEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            strokeCap = Paint.Cap.ROUND
        }
        private val p1EdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            strokeCap = Paint.Cap.ROUND
        }
        private val p2EdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F87171")
            strokeCap = Paint.Cap.ROUND
        }
        private val p1BoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3338BDF8")
            style = Paint.Style.FILL
        }
        private val p2BoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33F87171")
            style = Paint.Style.FILL
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.FILL
        }
        private val boardRect = RectF()
        private var startX = 0f
        private var startY = 0f
        private var cellSize = 0f
        private var dotRadius = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val outerPad = dp(8).toFloat()
            val size = min(w - outerPad * 2f, h - outerPad * 2f)
            if (size <= 0f) return

            val left = (w - size) / 2f
            val top = (h - size) / 2f
            boardRect.set(left, top, left + size, top + size)
            val radius = dp(16).toFloat()
            canvas.drawRoundRect(boardRect, radius, radius, bgPaint)
            canvas.drawRoundRect(boardRect, radius, radius, borderPaint)

            val innerPad = size * 0.12f
            startX = left + innerPad
            startY = top + innerPad
            cellSize = (size - innerPad * 2f) / gridSize
            dotRadius = (cellSize * 0.11f).coerceIn(dp(4).toFloat(), dp(8).toFloat())

            guideEdgePaint.strokeWidth = (cellSize * 0.08f).coerceAtLeast(dp(3).toFloat())
            p1EdgePaint.strokeWidth = (cellSize * 0.13f).coerceAtLeast(dp(5).toFloat())
            p2EdgePaint.strokeWidth = p1EdgePaint.strokeWidth

            // Draw claimed boxes
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    val owner = boxes[r][c]
                    if (owner != 0) {
                        val bx = startX + c * cellSize
                        val by = startY + r * cellSize
                        val paint = if (owner == 1) p1BoxPaint else p2BoxPaint
                        canvas.drawRect(bx, by, bx + cellSize, by + cellSize, paint)
                    }
                }
            }

            // Draw horizontal edges
            for (r in 0 until dotCount) {
                for (c in 0 until gridSize) {
                    val y = startY + r * cellSize
                    val x1 = startX + c * cellSize
                    val x2 = x1 + cellSize
                    val paint = when (hEdges[r][c]) {
                        1 -> p1EdgePaint
                        2 -> p2EdgePaint
                        else -> guideEdgePaint
                    }
                    canvas.drawLine(x1, y, x2, y, paint)
                }
            }

            // Draw vertical edges
            for (r in 0 until gridSize) {
                for (c in 0 until dotCount) {
                    val x = startX + c * cellSize
                    val y1 = startY + r * cellSize
                    val y2 = y1 + cellSize
                    val paint = when (vEdges[r][c]) {
                        1 -> p1EdgePaint
                        2 -> p2EdgePaint
                        else -> guideEdgePaint
                    }
                    canvas.drawLine(x, y1, x, y2, paint)
                }
            }

            // Draw dots on top
            for (r in 0 until dotCount) {
                for (c in 0 until dotCount) {
                    canvas.drawCircle(
                        startX + c * cellSize,
                        startY + r * cellSize,
                        dotRadius,
                        dotPaint
                    )
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_UP) return true
            if (gameOver || (vsAi && currentPlayer == 2) || cellSize <= 0f) return true

            val x = event.x
            val y = event.y
            val threshold = cellSize * 0.34f
            var bestEdge: Edge? = null
            var bestDist = threshold

            // Check horizontal edges
            for (r in 0 until dotCount) {
                val ey = startY + r * cellSize
                val dy = abs(y - ey)
                if (dy >= bestDist) continue
                for (c in 0 until gridSize) {
                    if (hEdges[r][c] != 0) continue
                    val ex1 = startX + c * cellSize
                    val ex2 = ex1 + cellSize
                    if (x in (ex1 + dotRadius * 0.5f)..(ex2 - dotRadius * 0.5f) && dy < bestDist) {
                        bestDist = dy
                        bestEdge = Edge(true, r, c)
                    }
                }
            }

            // Check vertical edges
            for (c in 0 until dotCount) {
                val ex = startX + c * cellSize
                val dx = abs(x - ex)
                if (dx >= bestDist) continue
                for (r in 0 until gridSize) {
                    if (vEdges[r][c] != 0) continue
                    val ey1 = startY + r * cellSize
                    val ey2 = ey1 + cellSize
                    if (y in (ey1 + dotRadius * 0.5f)..(ey2 - dotRadius * 0.5f) && dx < bestDist) {
                        bestDist = dx
                        bestEdge = Edge(false, r, c)
                    }
                }
            }

            bestEdge?.let { claimEdge(it) }
            return true
        }
    }
}
