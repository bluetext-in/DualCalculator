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
        internal val textMetrics = Paint.FontMetrics()
        internal val boardArt = SudokuBoardArt()
        internal val digitBuffer = charArrayOf('0')
        internal val game: SudokuView get() = this@SudokuView
        internal var pulseRow = -1
        internal var pulseCol = -1
        internal var pulseStarted = 0L
        internal var lastFrameAt = 0L
        internal var juiceUntil = 0L
        internal val juice = ctx.juice as? `in`.bluetext.dualcalculator.games.core.GameJuice
        internal var cellSize = 0f
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            drawSudokuBoard(canvas)
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN && cellSize > 0f) {
                if (boardRect.contains(event.x, event.y)) {
                    val c = ((event.x - boardRect.left) / cellSize).toInt().coerceIn(0, 8)
                    val r = ((event.y - boardRect.top) / cellSize).toInt().coerceIn(0, 8)
                    selectedRow = r
                    selectedCol = c
                    pulseSelection(r, c)
                    playTone(ToneGenerator.TONE_PROP_BEEP, 25)
                    invalidate()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
