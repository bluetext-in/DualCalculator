package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.sin

private val MOTIF_PALETTES = arrayOf(
    intArrayOf(0xFF63DDF5.toInt(), 0xFFFF8BB8.toInt(), 0xFFB5A4FF.toInt(), 0xFFFFCE75.toInt(), 0xFF79E3B1.toInt(), 0xFFFF876F.toInt()),
    intArrayOf(0xFF89E3A7.toInt(), 0xFFFFC66E.toInt(), 0xFF68D9CF.toInt(), 0xFFFF8FA3.toInt(), 0xFFB9E27D.toInt(), 0xFFC5A8F5.toInt()),
    intArrayOf(0xFFE6B968.toInt(), 0xFF75BDD9.toInt(), 0xFFDA8A67.toInt(), 0xFFB6A07B.toInt(), 0xFF8EC7AA.toInt(), 0xFFD28EB6.toInt())
)

internal fun MemoryCanvasView.drawMotif(canvas: Canvas, x: Float, y: Float, radius: Float, motif: Int, theme: Int) {
    val shape = motif % 6
    val color = MOTIF_PALETTES[theme][motif / 6]
    paint.color = color
    paint.style = Paint.Style.FILL
    when (shape) {
        0 -> {
            canvas.drawCircle(x, y, radius * 0.68f, paint)
            paint.color = Color.argb(190, 255, 255, 255)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = radius * 0.11f
            canvas.drawCircle(x, y, radius * 0.86f, paint)
            for (i in 0 until 4) {
                val a = i * 1.5708f
                canvas.drawLine(x + cos(a) * radius * 0.98f, y + sin(a) * radius * 0.98f,
                    x + cos(a) * radius * 1.22f, y + sin(a) * radius * 1.22f, paint)
            }
        }
        1 -> {
            motifPath.reset(); motifPath.moveTo(x, y - radius); motifPath.lineTo(x + radius, y)
            motifPath.lineTo(x, y + radius); motifPath.lineTo(x - radius, y); motifPath.close()
            canvas.drawPath(motifPath, paint)
            paint.color = Color.argb(185, 255, 255, 255); paint.style = Paint.Style.STROKE; paint.strokeWidth = radius * 0.1f
            canvas.drawLine(x - radius * 0.45f, y, x + radius * 0.45f, y, paint)
        }
        2 -> {
            motifPath.reset()
            for (i in 0..6) {
                val a = i * 1.0472f - 1.5708f
                val px = x + cos(a) * radius
                val py = y + sin(a) * radius
                if (i == 0) motifPath.moveTo(px, py) else motifPath.lineTo(px, py)
            }
            motifPath.close(); canvas.drawPath(motifPath, paint)
            paint.color = Color.argb(210, 255, 255, 255)
            canvas.drawCircle(x, y, radius * 0.22f, paint)
        }
        3 -> {
            paint.style = Paint.Style.STROKE; paint.strokeWidth = radius * 0.12f
            canvas.drawCircle(x, y, radius * 0.72f, paint)
            canvas.drawOval(x - radius * 1.12f, y - radius * 0.34f, x + radius * 1.12f, y + radius * 0.34f, paint)
            paint.style = Paint.Style.FILL; canvas.drawCircle(x, y, radius * 0.2f, paint)
        }
        4 -> {
            canvas.drawRoundRect(x - radius, y - radius * 0.78f, x + radius, y + radius * 0.78f, radius * 0.28f, radius * 0.28f, paint)
            paint.color = Color.argb(210, 255, 255, 255)
            canvas.drawCircle(x - radius * 0.34f, y, radius * 0.16f, paint)
            canvas.drawCircle(x + radius * 0.34f, y, radius * 0.16f, paint)
        }
        else -> {
            motifPath.reset(); motifPath.moveTo(x - radius, y + radius * 0.2f)
            motifPath.cubicTo(x - radius * 0.72f, y - radius, x + radius * 0.6f, y - radius, x + radius, y - radius * 0.22f)
            motifPath.cubicTo(x + radius * 0.2f, y + radius * 0.15f, x - radius * 0.2f, y + radius * 0.48f, x - radius, y + radius * 0.2f)
            canvas.drawPath(motifPath, paint)
            paint.color = Color.argb(190, 255, 255, 255); paint.strokeWidth = radius * 0.1f
            canvas.drawLine(x - radius * 0.55f, y + radius * 0.25f, x + radius * 0.58f, y - radius * 0.28f, paint)
        }
    }
    paint.style = Paint.Style.FILL
}
