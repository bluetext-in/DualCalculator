package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

internal class TriviaProgressRing(context: Context) : View(context) {
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TriviaQuizViewConsts.BUTTON_BORDER_COLOR
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 4f * resources.displayMetrics.density
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TriviaQuizViewConsts.ACCENT_COLOR
        alpha = 52
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 8f * resources.displayMetrics.density
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TriviaQuizViewConsts.ACCENT_COLOR
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 4f * resources.displayMetrics.density
    }
    private val bounds = RectF()
    private var progress = 0f

    init {
        contentDescription = "Quiz progress"
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val inset = ringPaint.strokeWidth
        bounds.set(inset, inset, w - inset, h - inset)
    }

    fun setProgress(value: Float) {
        val next = value.coerceIn(0f, 1f)
        if (progress == next) return
        progress = next
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawArc(bounds, -90f, 360f, false, trackPaint)
        val sweep = 360f * progress
        if (sweep > 0f) {
            canvas.drawArc(bounds, -90f, sweep, false, glowPaint)
            canvas.drawArc(bounds, -90f, sweep, false, ringPaint)
        }
    }
}
