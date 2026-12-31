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
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context) {
    internal val notes = Array(9) { IntArray(9) }
    internal var pencil = false
    internal var seconds = 0
    private val timer = object : Runnable {
        override fun run() {
            seconds++
            updateStatus("Hints: $hintsUsed • Mistakes: $mistakes/3")
            postDelayed(this, 1000)
        }
    }
    internal val session: `in`.bluetext.dualcalculator.games.core.StageSession = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Use notes to mark candidates. Three mistakes end the puzzle.", { startNewGame() },
        { removeCallbacks(timer) }, { removeCallbacks(timer); postDelayed(timer, 1000) })
    internal val solution = Array(9) { IntArray(9) }
    internal val board = Array(9) { IntArray(9) }
    internal val given = Array(9) { BooleanArray(9) }
    internal val conflicts = Array(9) { BooleanArray(9) }
    internal var selectedRow = -1
    internal var selectedCol = -1
    internal var hintsUsed = 0
    internal var mistakes = 0
    internal var solved = false
    internal lateinit var statusText: TextView
    internal lateinit var boardView: SudokuBoardView
    init { initView() }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(timer)
    }
    internal inner class SudokuBoardView(context: Context) : View(context) {
        internal val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.FILL
        }
        internal val givenBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#273549")
            style = Paint.Style.FILL
        }
        internal val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            alpha = 65
            style = Paint.Style.FILL
        }
        internal val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            alpha = 140
            style = Paint.Style.FILL
        }
        internal val conflictBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            alpha = 110
            style = Paint.Style.FILL
        }
        internal val thinLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        internal val boldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 5f
            style = Paint.Style.STROKE
        }
        internal val givenTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        internal val userTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        internal val conflictTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCA5A5")
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        internal val boardRect = RectF()
        internal var cellSize = 0f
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
                    if (v == 0) {
                        userTextPaint.textSize = cellSize * 0.25f
                        for (d in 1..9) if (notes[r][c] and (1 shl d) != 0) {
                            canvas.drawText("123456789", d - 1, d,
                                left + (c + ((d - 1) % 3 + 0.5f) / 3) * cellSize,
                                top + (r + ((d - 1) / 3 + 0.75f) / 3) * cellSize, userTextPaint)
                        }
                        userTextPaint.textSize = textSize
                        continue
                    }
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
}
