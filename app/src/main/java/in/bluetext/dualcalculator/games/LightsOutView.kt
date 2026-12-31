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
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context) {
    internal val session: `in`.bluetext.dualcalculator.games.core.StageSession =
        `in`.bluetext.dualcalculator.games.core.StageSession(ctx, "Toggle a cross. Turn all lights off.",
            ::startSelected, {}, {})
    private fun startSelected() { generateLevel(session.level.id) }
    internal val gridSize get() = session.level.params.getValue("size").toInt()
    internal val board = Array(7) { BooleanArray(7) }
    internal val initialBoard = Array(7) { BooleanArray(7) }
    internal var remaining = 0L
    internal var hint = -1
    internal var ripple = -1
    internal var rippleStart = 0L
    internal var level = 1
    internal var moves = 0
    internal var totalScore = 0
    internal var levelSolved = false
    internal lateinit var levelText: TextView
    internal lateinit var movesText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var restartButton: Button
    internal lateinit var nextLevelButton: Button
    internal lateinit var boardView: LightsOutBoardView
    internal var toneGenerator: ToneGenerator? = null
    init { initView() }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
            // Ignore release errors
        }
        toneGenerator = null
    }
    internal inner class LightsOutBoardView(context: Context) : View(context) {
        internal val tileRect = RectF()
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = dp(2).toFloat() }
        internal val glowRect = RectF()
        internal val boardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#11192E")
        }
        internal val unlitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B243B")
        }
        internal val unlitStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#2A3859")
            strokeWidth = dp(1).toFloat()
        }
        internal val cyanGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4422E6FF")
        }
        internal val cyanTilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
        }
        internal val cyanCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7FAFF")
        }
        internal val amberGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#44FFB830")
        }
        internal val amberTilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
        }
        internal val amberCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF4C2")
        }
        internal var boardLeft = 0f
        internal var boardTop = 0f
        internal var boardSize = 0f
        internal var cellSize = 0f
        internal var gap = 0f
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
                    val i = r * gridSize + c
                    if (i == hint) canvas.drawRoundRect(tileRect, corner, corner, ring)
                    val t = (android.os.SystemClock.uptimeMillis() - rippleStart) / 350f
                    if (i == ripple && t < 1f) {
                        ring.alpha = ((1f - t) * 255).toInt()
                        canvas.drawCircle(tileRect.centerX(), tileRect.centerY(), t * cellSize * 1.6f, ring)
                        ring.alpha = 255
                        postInvalidateOnAnimation()
                    }
                }
            }
        }
        override fun onTouchEvent(event: MotionEvent): Boolean = this@LightsOutView.lightsoutboardview_onTouchEvent(this, event)
        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }
}
