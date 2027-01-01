package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.View

internal class AlienShieldIcon(context: Context) : View(context) {
    private val shield = Path().apply {
        moveTo(50f, 4f); lineTo(91f, 19f); lineTo(87f, 57f)
        cubicTo(83f, 77f, 64f, 92f, 50f, 98f)
        cubicTo(36f, 92f, 17f, 77f, 13f, 57f); lineTo(9f, 19f); close()
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(20f, 10f, 75f, 92f,
            intArrayOf(0xFFBDEBFF.toInt(), 0xFF60A5FA.toInt(), 0xFF244D9A.toInt()),
            floatArrayOf(0f, .55f, 1f),
            Shader.TileMode.CLAMP)
    }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD9F5FF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val facet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt().toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.scale(width / 100f, height / 100f)
        canvas.drawPath(shield, fill)
        canvas.drawPath(shield, edge)
        canvas.drawLine(50f, 17f, 50f, 78f, facet)
        canvas.drawLine(28f, 30f, 50f, 40f, facet)
        canvas.drawLine(72f, 30f, 50f, 40f, facet)
        canvas.restore()
    }
}
