package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import kotlin.random.Random

class SudokuView @JvmOverloads constructor(
    context: Context,
    private val gameKey: String = "sudoku",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }

    private val solution = Array(9) { IntArray(9) }
    private val board = Array(9) { IntArray(9) }
    private val given = Array(9) { BooleanArray(9) }
    private val conflicts = Array(9) { BooleanArray(9) }

    private var selectedRow = -1
    private var selectedCol = -1
    private var hintsUsed = 0
    private var mistakes = 0
    private var solved = false

    private val statusText: TextView
    private val boardView: SudokuBoardView

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor("#0F172A"))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        statusText = TextView(context).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            text = "Sudoku • Tap a cell to begin"
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        addView(statusText)

        boardView = SudokuBoardView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                bottomMargin = dp(10)
            }
        }
        addView(boardView)

        val actionRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        actionRow.addView(createActionButton("Erase", "#475569") { eraseSelected() })
        actionRow.addView(createActionButton("Hint", "#0284C7") { applyHint() })
        actionRow.addView(createActionButton("New Game", "#059669") { startNewGame() })
        addView(actionRow)

        val numRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        for (digit in 1..9) {
            val btn = Button(context).apply {
                text = digit.toString()
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.DEFAULT_BOLD
                setBackgroundColor(Color.parseColor("#1E293B"))
                setPadding(0, dp(8), 0, dp(8))
                minimumWidth = 0
                minimumHeight = 0
                layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener { enterDigit(digit) }
            }
            numRow.addView(btn)
        }
        addView(numRow)

        startNewGame()
    }

    private fun createActionButton(label: String, colorHex: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.parseColor(colorHex))
            setPadding(dp(8), dp(6), dp(8), dp(6))
            minimumHeight = 0
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun startNewGame() {
        val base = BASE_GRIDS.random()
        val perm = (1..9).shuffled()
        val rowBandOrder = listOf(0, 1, 2).shuffled()
        val colBandOrder = listOf(0, 1, 2).shuffled()

        val rowMap = IntArray(9)
        val colMap = IntArray(9)
        var ri = 0
        for (b in rowBandOrder) {
            val inner = listOf(0, 1, 2).shuffled()
            for (r in inner) rowMap[ri++] = b * 3 + r
        }
        var ci = 0
        for (b in colBandOrder) {
            val inner = listOf(0, 1, 2).shuffled()
            for (c in inner) colMap[ci++] = b * 3 + c
        }

        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val value = perm[base[rowMap[r]][colMap[c]] - 1]
                solution[r][c] = value
                board[r][c] = value
                given[r][c] = true
                conflicts[r][c] = false
            }
        }

        val cells = (0 until 81).shuffled()
        val holes = 42 + Random.nextInt(5)
        for (i in 0 until holes) {
            val r = cells[i] / 9
            val c = cells[i] % 9
            board[r][c] = 0
            given[r][c] = false
        }

        selectedRow = -1
        selectedCol = -1
        hintsUsed = 0
        mistakes = 0
        solved = false
        updateStatus("Sudoku • Fill all cells with 1–9")
        boardView.invalidate()
        playTone(ToneGenerator.TONE_PROP_BEEP, 60)
    }

    private fun enterDigit(digit: Int) {
        if (solved || selectedRow !in 0..8 || selectedCol !in 0..8) return
        if (given[selectedRow][selectedCol]) {
            playTone(ToneGenerator.TONE_PROP_NACK, 60)
            return
        }
        board[selectedRow][selectedCol] = digit
        val hasConflict = recomputeConflicts()
        if (hasConflict && conflicts[selectedRow][selectedCol]) {
            mistakes++
            playTone(ToneGenerator.TONE_SUP_ERROR, 90)
            updateStatus("Conflict detected! • Mistakes: $mistakes")
        } else {
            playTone(ToneGenerator.TONE_PROP_ACK, 45)
            updateStatus("Hints: $hintsUsed • Mistakes: $mistakes")
        }
        boardView.invalidate()
        checkWin()
    }

    private fun eraseSelected() {
        if (solved || selectedRow !in 0..8 || selectedCol !in 0..8) return
        if (given[selectedRow][selectedCol]) return
        board[selectedRow][selectedCol] = 0
        recomputeConflicts()
        playTone(ToneGenerator.TONE_PROP_BEEP, 40)
        updateStatus("Hints: $hintsUsed • Mistakes: $mistakes")
        boardView.invalidate()
    }

    private fun applyHint() {
        if (solved) return
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (!given[r][c] && board[r][c] != solution[r][c]) {
                    candidates.add(r to c)
                }
            }
        }
        if (candidates.isEmpty()) return
        val (r, c) = candidates.random()
        board[r][c] = solution[r][c]
        selectedRow = r
        selectedCol = c
        hintsUsed++
        recomputeConflicts()
        playTone(ToneGenerator.TONE_PROP_BEEP2, 80)
        updateStatus("Hint filled! • Hints: $hintsUsed • Mistakes: $mistakes")
        boardView.invalidate()
        checkWin()
    }

    private fun recomputeConflicts(): Boolean {
        var anyConflict = false
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                conflicts[r][c] = false
            }
        }
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val v = board[r][c]
                if (v == 0) continue
                for (k in 0 until 9) {
                    if (k != c && board[r][k] == v) {
                        conflicts[r][c] = true
                        conflicts[r][k] = true
                        anyConflict = true
                    }
                    if (k != r && board[k][c] == v) {
                        conflicts[r][c] = true
                        conflicts[k][c] = true
                        anyConflict = true
                    }
                }
                val br = (r / 3) * 3
                val bc = (c / 3) * 3
                for (dr in 0 until 3) {
                    for (dc in 0 until 3) {
                        val nr = br + dr
                        val nc = bc + dc
                        if ((nr != r || nc != c) && board[nr][nc] == v) {
                            conflicts[r][c] = true
                            conflicts[nr][nc] = true
                            anyConflict = true
                        }
                    }
                }
            }
        }
        return anyConflict
    }

    private fun checkWin() {
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                if (board[r][c] == 0 || conflicts[r][c]) return
            }
        }
        solved = true
        val score = (1000 - hintsUsed * 50 - mistakes * 25).coerceAtLeast(100)
        updateStatus("Solved! Score: $score")
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250)
        onScore(gameKey, score)
    }

    private fun updateStatus(msg: String) {
        statusText.text = msg
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }

    private inner class SudokuBoardView(context: Context) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.FILL
        }
        private val givenBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#273549")
            style = Paint.Style.FILL
        }
        private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            alpha = 65
            style = Paint.Style.FILL
        }
        private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            alpha = 140
            style = Paint.Style.FILL
        }
        private val conflictBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            alpha = 110
            style = Paint.Style.FILL
        }
        private val thinLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        private val boldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 5f
            style = Paint.Style.STROKE
        }
        private val givenTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val userTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val conflictTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCA5A5")
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val boardRect = RectF()
        private var cellSize = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val size = min(width, height).toFloat()
            if (size <= 0f) return
            val left = (width - size) / 2f
            val top = (height - size) / 2f
            cellSize = size / 9f
            boardRect.set(left, top, left + size, top + size)

            canvas.drawRect(boardRect, bgPaint)

            val selectedValue = if (selectedRow in 0..8 && selectedCol in 0..8) {
                board[selectedRow][selectedCol]
            } else 0

            for (r in 0 until 9) {
                for (c in 0 until 9) {
                    val x = left + c * cellSize
                    val y = top + r * cellSize
                    if (given[r][c]) {
                        canvas.drawRect(x, y, x + cellSize, y + cellSize, givenBgPaint)
                    }
                    if (selectedRow in 0..8 && selectedCol in 0..8) {
                        val sameRowOrCol = (r == selectedRow || c == selectedCol)
                        val sameBox = (r / 3 == selectedRow / 3 && c / 3 == selectedCol / 3)
                        val sameVal = (selectedValue != 0 && board[r][c] == selectedValue)
                        if (r == selectedRow && c == selectedCol) {
                            canvas.drawRect(x, y, x + cellSize, y + cellSize, selectedPaint)
                        } else if (sameRowOrCol || sameBox || sameVal) {
                            canvas.drawRect(x, y, x + cellSize, y + cellSize, highlightPaint)
                        }
                    }
                    if (conflicts[r][c]) {
                        canvas.drawRect(x, y, x + cellSize, y + cellSize, conflictBgPaint)
                    }
                }
            }

            for (i in 0..9) {
                val p = if (i % 3 == 0) boldLinePaint else thinLinePaint
                val x = left + i * cellSize
                val y = top + i * cellSize
                canvas.drawLine(x, top, x, top + size, p)
                canvas.drawLine(left, y, left + size, y, p)
            }

            val textSize = cellSize * 0.56f
            givenTextPaint.textSize = textSize
            userTextPaint.textSize = textSize
            conflictTextPaint.textSize = textSize
            val fm = givenTextPaint.fontMetrics
            val baselineOffset = -(fm.ascent + fm.descent) / 2f

            for (r in 0 until 9) {
                for (c in 0 until 9) {
                    val v = board[r][c]
                    if (v == 0) continue
                    val cx = left + c * cellSize + cellSize / 2f
                    val cy = top + r * cellSize + cellSize / 2f + baselineOffset
                    val paint = when {
                        conflicts[r][c] -> conflictTextPaint
                        given[r][c] -> givenTextPaint
                        else -> userTextPaint
                    }
                    canvas.drawText(v.toString(), cx, cy, paint)
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN && cellSize > 0f) {
                if (boardRect.contains(event.x, event.y)) {
                    val c = ((event.x - boardRect.left) / cellSize).toInt().coerceIn(0, 8)
                    val r = ((event.y - boardRect.top) / cellSize).toInt().coerceIn(0, 8)
                    selectedRow = r
                    selectedCol = c
                    playTone(ToneGenerator.TONE_PROP_BEEP, 25)
                    invalidate()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }

    companion object {
        private val BASE_GRIDS = listOf(
            arrayOf(
                intArrayOf(5, 3, 4, 6, 7, 8, 9, 1, 2),
                intArrayOf(6, 7, 2, 1, 9, 5, 3, 4, 8),
                intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
                intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
                intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
                intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
                intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
                intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
                intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 9)
            ),
            arrayOf(
                intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9),
                intArrayOf(4, 5, 6, 7, 8, 9, 1, 2, 3),
                intArrayOf(7, 8, 9, 1, 2, 3, 4, 5, 6),
                intArrayOf(2, 3, 4, 5, 6, 7, 8, 9, 1),
                intArrayOf(5, 6, 7, 8, 9, 1, 2, 3, 4),
                intArrayOf(8, 9, 1, 2, 3, 4, 5, 6, 7),
                intArrayOf(3, 4, 5, 6, 7, 8, 9, 1, 2),
                intArrayOf(6, 7, 8, 9, 1, 2, 3, 4, 5),
                intArrayOf(9, 1, 2, 3, 4, 5, 6, 7, 8)
            )
        )
    }
}
