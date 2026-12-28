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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class LightsOutCell(
    val row: Int,
    val col: Int,
    val lit: Boolean
)

class LightsOutView(
    context: Context,
    private val gameKey: String = "lights_out",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private val gridSize = 5
    private val board = Array(gridSize) { BooleanArray(gridSize) }
    private val initialBoard = Array(gridSize) { BooleanArray(gridSize) }

    private var level = 1
    private var moves = 0
    private var totalScore = 0
    private var levelSolved = false

    private val levelText: TextView
    private val movesText: TextView
    private val statusText: TextView
    private val restartButton: Button
    private val nextLevelButton: Button
    private val boardView: LightsOutBoardView

    private var toneGenerator: ToneGenerator? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#0B1020"))
        val pad = dp(16)
        setPadding(pad, pad, pad, pad)

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: RuntimeException) {
            null
        }

        val hudRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }

        levelText = createHudText("Level 1", Color.parseColor("#5EF2FF"))
        movesText = createHudText("Moves 0", Color.parseColor("#FFCA58")).apply {
            gravity = Gravity.END
        }

        hudRow.addView(levelText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        hudRow.addView(movesText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(hudRow)

        statusText = TextView(context).apply {
            text = "Turn off all lights"
            textSize = 14f
            setTextColor(Color.parseColor("#A7B6D6"))
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        addView(statusText)

        boardView = LightsOutBoardView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                bottomMargin = dp(12)
            }
        }
        addView(boardView)

        val buttonRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        restartButton = createActionButton("Restart", "#1E2942", "#E2ECFF").apply {
            setOnClickListener { restartLevel() }
        }
        nextLevelButton = createActionButton("Next Level", "#0EA5B7", "#06131A").apply {
            setOnClickListener { nextLevel() }
        }

        buttonRow.addView(
            restartButton,
            LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(8) }
        )
        buttonRow.addView(
            nextLevelButton,
            LayoutParams(0, dp(46), 1f).apply { marginStart = dp(8) }
        )
        addView(buttonRow)

        generateLevel(level)
    }

    private fun createHudText(label: String, color: Int): TextView =
        TextView(context).apply {
            text = label
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color)
        }

    private fun createActionButton(label: String, bgHex: String, textHex: String): Button =
        Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(textHex))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor(bgHex))
            }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun generateLevel(targetLevel: Int) {
        level = targetLevel
        moves = 0
        levelSolved = false

        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                board[r][c] = false
            }
        }

        val rng = Random(System.nanoTime())
        val scrambleMoves = min(4 + targetLevel, 18)
        repeat(scrambleMoves) {
            val r = rng.nextInt(gridSize)
            val c = rng.nextInt(gridSize)
            toggleCross(board, r, c)
        }

        // Ensure at least one tile is lit.
        if (isAllOff(board)) {
            toggleCross(board, gridSize / 2, gridSize / 2)
        }

        for (r in 0 until gridSize) {
            System.arraycopy(board[r], 0, initialBoard[r], 0, gridSize)
        }

        updateHud()
        boardView.invalidate()
    }

    private fun restartLevel() {
        moves = 0
        levelSolved = false
        for (r in 0 until gridSize) {
            System.arraycopy(initialBoard[r], 0, board[r], 0, gridSize)
        }
        playTone(ToneGenerator.TONE_PROP_ACK, 70)
        updateHud()
        boardView.invalidate()
    }

    private fun nextLevel() {
        playTone(ToneGenerator.TONE_PROP_BEEP2, 90)
        generateLevel(level + 1)
    }

    private fun toggleCross(target: Array<BooleanArray>, row: Int, col: Int) {
        val deltas = arrayOf(
            intArrayOf(0, 0),
            intArrayOf(-1, 0),
            intArrayOf(1, 0),
            intArrayOf(0, -1),
            intArrayOf(0, 1)
        )
        for (d in deltas) {
            val nr = row + d[0]
            val nc = col + d[1]
            if (nr in 0 until gridSize && nc in 0 until gridSize) {
                target[nr][nc] = !target[nr][nc]
            }
        }
    }

    private fun isAllOff(target: Array<BooleanArray>): Boolean {
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (target[r][c]) return false
            }
        }
        return true
    }

    private fun onTileTapped(row: Int, col: Int) {
        if (levelSolved) return

        toggleCross(board, row, col)
        moves++
        playTone(ToneGenerator.TONE_PROP_BEEP, 45)

        if (isAllOff(board)) {
            levelSolved = true
            val levelScore = max(10, 100 + level * 25 - moves * 4)
            totalScore += levelScore
            playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
            onScore(gameKey, totalScore)
        }

        updateHud()
        boardView.invalidate()
    }

    private fun updateHud() {
        levelText.text = "Level $level"
        movesText.text = "Moves $moves"
        statusText.text = if (levelSolved) {
            "Cleared! Total score: $totalScore"
        } else {
            "Tap a tile to toggle it and its neighbors"
        }
        statusText.setTextColor(
            Color.parseColor(if (levelSolved) "#5EF2FF" else "#A7B6D6")
        )
        nextLevelButton.isEnabled = true
        nextLevelButton.alpha = if (levelSolved) 1f else 0.78f
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (_: RuntimeException) {
            // Ignore audio hardware failures
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // Ignore release errors
        }
        toneGenerator = null
    }

    private inner class LightsOutBoardView(context: Context) : View(context) {
        private val tileRect = RectF()
        private val glowRect = RectF()

        private val boardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#11192E")
        }

        private val unlitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B243B")
        }

        private val unlitStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#2A3859")
            strokeWidth = dp(1).toFloat()
        }

        private val cyanGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4422E6FF")
        }

        private val cyanTilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
        }

        private val cyanCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7FAFF")
        }

        private val amberGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#44FFB830")
        }

        private val amberTilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
        }

        private val amberCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF4C2")
        }

        private var boardLeft = 0f
        private var boardTop = 0f
        private var boardSize = 0f
        private var cellSize = 0f
        private var gap = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val availW = width.toFloat()
            val availH = height.toFloat()
            boardSize = min(availW, availH)
            if (boardSize <= 0f) return

            boardLeft = (availW - boardSize) / 2f
            boardTop = (availH - boardSize) / 2f
            val outerPad = dp(8).toFloat()
            val innerSize = boardSize - outerPad * 2f
            gap = dp(6).toFloat()
            cellSize = (innerSize - gap * (gridSize - 1)) / gridSize
            val corner = dp(10).toFloat()

            tileRect.set(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize)
            canvas.drawRoundRect(tileRect, dp(16).toFloat(), dp(16).toFloat(), boardBgPaint)

            val useAmber = level % 2 == 0
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    val left = boardLeft + outerPad + c * (cellSize + gap)
                    val top = boardTop + outerPad + r * (cellSize + gap)
                    val right = left + cellSize
                    val bottom = top + cellSize
                    tileRect.set(left, top, right, bottom)

                    if (board[r][c]) {
                        val glowExpand = dp(3).toFloat()
                        glowRect.set(
                            left - glowExpand,
                            top - glowExpand,
                            right + glowExpand,
                            bottom + glowExpand
                        )
                        canvas.drawRoundRect(
                            glowRect,
                            corner + glowExpand,
                            corner + glowExpand,
                            if (useAmber) amberGlowPaint else cyanGlowPaint
                        )
                        canvas.drawRoundRect(
                            tileRect,
                            corner,
                            corner,
                            if (useAmber) amberTilePaint else cyanTilePaint
                        )
                        val inset = cellSize * 0.28f
                        glowRect.set(left + inset, top + inset, right - inset, bottom - inset)
                        canvas.drawRoundRect(
                            glowRect,
                            corner * 0.6f,
                            corner * 0.6f,
                            if (useAmber) amberCorePaint else cyanCorePaint
                        )
                    } else {
                        canvas.drawRoundRect(tileRect, corner, corner, unlitPaint)
                        canvas.drawRoundRect(tileRect, corner, corner, unlitStrokePaint)
                    }
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_DOWN) return true
            if (boardSize <= 0f || cellSize <= 0f) return false

            val outerPad = dp(8).toFloat()
            val relX = event.x - (boardLeft + outerPad)
            val relY = event.y - (boardTop + outerPad)
            if (relX < 0f || relY < 0f) return false

            val stride = cellSize + gap
            val col = (relX / stride).toInt()
            val row = (relY / stride).toInt()
            if (row !in 0 until gridSize || col !in 0 until gridSize) return false

            // Ignore taps strictly in the gap between tiles.
            if (relX - col * stride > cellSize || relY - row * stride > cellSize) return false

            onTileTapped(row, col)
            performClick()
            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }
}
