package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View

internal class BlackjackCardView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val bounds = RectF()
    private val motif = Path()
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88000000.toInt() }
    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val backs = Array(3) { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
        color = 0xFFC9C4B8.toInt()
    }
    private val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 17f * density
        typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
    }
    private var value: BlackjackView.Card? = null
    private var hidden = true
    private var backStyle = 0

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        if (w > 0 && h > 0) {
            face.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                0xFFFFFFFF.toInt(), 0xFFE8E6DF.toInt(), Shader.TileMode.CLAMP)
            val colors = intArrayOf(0xFF4A2934.toInt(), 0xFF284547.toInt(), 0xFF243B53.toInt())
            for (i in backs.indices) {
                backs[i].shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                    colors[i], 0xFF102326.toInt(), Shader.TileMode.CLAMP)
            }
        }
    }

    fun bind(card: BlackjackView.Card, concealed: Boolean, style: Int) {
        val flip = hidden && !concealed && value != null
        value = card
        hidden = concealed
        backStyle = style
        visibility = VISIBLE
        invalidate()
        if (flip) {
            scaleX = 0.04f
            animate().scaleX(1f).setDuration(170L).start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = density * 2f
        bounds.set(inset, inset, width - inset, height - inset)
        canvas.drawRoundRect(bounds.left + inset, bounds.top + inset * 2f,
            bounds.right + inset, bounds.bottom + inset * 2f, 7f * density, 7f * density, shadow)
        canvas.drawRoundRect(bounds, 7f * density, 7f * density,
            if (hidden) backs[backStyle] else face)
        canvas.drawRoundRect(bounds, 7f * density, 7f * density, border)
        if (hidden) drawBack(canvas) else drawFace(canvas)
    }

    private fun drawBack(canvas: Canvas) {
        val color = when (backStyle) {
            1 -> 0xFFE6C46B.toInt()
            2 -> 0xFF8EC8CE.toInt()
            else -> 0xFFD57B70.toInt()
        }
        detail.color = color
        detail.alpha = 210
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val inset = 7f * density
        canvas.drawRoundRect(bounds.left + inset, bounds.top + inset, bounds.right - inset,
            bounds.bottom - inset, 5f * density, 5f * density, detail)
        motif.reset()
        motif.moveTo(cx, cy - 17f * density)
        motif.lineTo(cx + 12f * density, cy)
        motif.lineTo(cx, cy + 17f * density)
        motif.lineTo(cx - 12f * density, cy)
        motif.close()
        detail.style = Paint.Style.FILL
        canvas.drawPath(motif, detail)
        detail.style = Paint.Style.STROKE
        canvas.drawCircle(cx, cy, 4f * density, detail)
    }

    private fun drawFace(canvas: Canvas) {
        val card = value ?: return
        val tint = if (card.suit.isRed) 0xFF9A2633.toInt() else 0xFF15242A.toInt()
        ink.color = tint
        ink.textSize = 15f * density
        canvas.drawText(card.rank.label, bounds.left + 6f * density, bounds.top + 19f * density, ink)
        ink.textSize = 17f * density
        canvas.drawText(card.suit.symbol, bounds.left + 6f * density, bounds.top + 36f * density, ink)
        ink.textAlign = Paint.Align.CENTER
        ink.textSize = 32f * density
        canvas.drawText(card.suit.symbol, bounds.centerX(), bounds.centerY() + 11f * density, ink)
        ink.textAlign = Paint.Align.LEFT
        border.color = 0xFFB9B4A8.toInt()
    }
}
