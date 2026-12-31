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
    internal val gameKey: String = "dots_boxes",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {
    internal data class Edge(val isHorizontal: Boolean, val row: Int, val col: Int)
    internal val gridSize = 4 // 4x4 boxes, 5x5 dots
    internal val dotCount = gridSize + 1
    internal val hEdges = Array(dotCount) { IntArray(gridSize) }
    internal val vEdges = Array(gridSize) { IntArray(dotCount) }
    internal val boxes = Array(gridSize) { IntArray(gridSize) }
    internal var currentPlayer = 1
    internal var vsAi = true
    internal var gameOver = false
    internal var p1Score = 0
    internal var p2Score = 0
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }
    internal lateinit var modeButton: Button
    internal lateinit var scoreText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var restartButton: Button
    internal lateinit var boardView: BoardView
    internal val aiRunnable = Runnable { performAiMove() }
    init { initView() }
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
    internal inner class BoardView(context: Context) : View(context) {
        internal val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.FILL
        }
        internal val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            style = Paint.Style.STROKE
            strokeWidth = dp(1).toFloat()
        }
        internal val guideEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            strokeCap = Paint.Cap.ROUND
        }
        internal val p1EdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            strokeCap = Paint.Cap.ROUND
        }
        internal val p2EdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F87171")
            strokeCap = Paint.Cap.ROUND
        }
        internal val p1BoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3338BDF8")
            style = Paint.Style.FILL
        }
        internal val p2BoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33F87171")
            style = Paint.Style.FILL
        }
        internal val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.FILL
        }
        internal val boardRect = RectF()
        internal var startX = 0f
        internal var startY = 0f
        internal var cellSize = 0f
        internal var dotRadius = 0f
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
        override fun onTouchEvent(event: MotionEvent): Boolean = this@DotsAndBoxesView.boardview_onTouchEvent(this, event)
    }
}
