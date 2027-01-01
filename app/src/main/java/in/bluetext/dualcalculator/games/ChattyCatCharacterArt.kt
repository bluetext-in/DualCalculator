package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import `in`.bluetext.dualcalculator.games.ChattyCatView.*
import kotlin.math.PI
import kotlin.math.sin

internal fun ChattyCatView.drawPipArt(view: PetCanvasView, canvas: Canvas) = with(view) {
    val cat = game
    val breath = sin(cat.animTime * if (cat.sleeping) 1.6 else 3.0).toFloat() * 5f
    val wag = sin(cat.animTime * if (cat.purrTimer > 0f) 6.5 else 3.2).toFloat() * 26f
    val headY = 295f - breath
    rect.set(190f, 465f, 410f, 560f)
    canvas.drawOval(rect, art.contactShadow)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 22f
    paint.strokeCap = Paint.Cap.ROUND
    paint.color = 0xFFB95E34.toInt()
    path.reset()
    path.moveTo(355f, 445f)
    path.cubicTo(430f, 430f + wag * 0.4f, 450f + wag, 350f, 415f + wag, 315f)
    canvas.drawPath(path, paint)
    paint.style = Paint.Style.FILL

    paint.shader = art.body
    rect.set(220f, 350f - breath, 380f, 495f)
    canvas.drawOval(rect, paint)
    rect.set(255f, 385f - breath, 345f, 480f)
    paint.shader = null
    paint.color = 0xFFFFE0B2.toInt()
    canvas.drawOval(rect, paint)
    paint.shader = art.body
    canvas.drawOval(238f, 472f, 286f, 502f, paint)
    canvas.drawOval(314f, 472f, 362f, 502f, paint)

    paint.shader = art.face
    canvas.drawCircle(300f, headY, 82f, paint)
    paint.shader = null
    drawEar(canvas, 232f, headY - 35f, 222f, headY - 108f, 278f, headY - 68f, 0xFFE8863A.toInt())
    drawEar(canvas, 368f, headY - 35f, 378f, headY - 108f, 322f, headY - 68f, 0xFFE8863A.toInt())
    drawEar(canvas, 240f, headY - 46f, 234f, headY - 90f, 268f, headY - 66f, 0xFFF8BBD0.toInt())
    drawEar(canvas, 360f, headY - 46f, 366f, headY - 90f, 332f, headY - 66f, 0xFFF8BBD0.toInt())

    drawEyes(canvas, headY)
    paint.color = 0xFFF06292.toInt()
    path.reset()
    path.moveTo(293f, headY + 12f)
    path.lineTo(307f, headY + 12f)
    path.lineTo(300f, headY + 21f)
    path.close()
    canvas.drawPath(path, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 4f
    paint.color = 0xFF5D4037.toInt()
    canvas.drawArc(286f, headY + 15f, 300f, headY + 30f, 0f, 180f, false, paint)
    canvas.drawArc(300f, headY + 15f, 314f, headY + 30f, 0f, 180f, false, paint)
    canvas.drawLine(215f, headY + 6f, 252f, headY + 14f, paint)
    canvas.drawLine(212f, headY + 22f, 252f, headY + 22f, paint)
    canvas.drawLine(348f, headY + 14f, 385f, headY + 6f, paint)
    canvas.drawLine(348f, headY + 22f, 388f, headY + 22f, paint)
    paint.style = Paint.Style.FILL
    drawAccessories(canvas, headY)
    drawMood(canvas, headY)
}

private fun ChattyCatView.PetCanvasView.drawEar(
    canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, color: Int
) {
    paint.color = color
    path.reset()
    path.moveTo(x1, y1)
    path.lineTo(x2, y2)
    path.lineTo(x3, y3)
    path.close()
    canvas.drawPath(path, paint)
}

private fun ChattyCatView.PetCanvasView.drawEyes(canvas: Canvas, headY: Float) {
    val cat = game
    paint.color = 0xFF3E2723.toInt()
    if (cat.isBlinking || cat.sleeping) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(258f, headY - 5f, 282f, headY - 5f, paint)
        canvas.drawLine(318f, headY - 5f, 342f, headY - 5f, paint)
        paint.style = Paint.Style.FILL
    } else {
        canvas.drawCircle(270f, headY - 8f, 11f, paint)
        canvas.drawCircle(330f, headY - 8f, 11f, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(274f, headY - 12f, 4f, paint)
        canvas.drawCircle(334f, headY - 12f, 4f, paint)
    }
}

private fun ChattyCatView.PetCanvasView.drawAccessories(canvas: Canvas, y: Float) {
    val style = game.style
    if (style == 0) return
    paint.color = when (style) { 1 -> 0xFF00695C.toInt(); 2 -> 0xFF6A1B9A.toInt(); else -> 0xFFB71C1C.toInt() }
    canvas.drawRoundRect(250f, y + 74f, 350f, y + 85f, 5f, 5f, paint)
    canvas.drawRoundRect(237f, y - 79f, 363f, y - 67f, 6f, 6f, paint)
    canvas.drawRoundRect(258f, y - 94f - style * 8f, 342f, y - 75f, 10f, 10f, paint)
    paint.color = 0xFFFFD66B.toInt()
    canvas.drawCircle(300f, y + 86f, 9f, paint)
}

private fun ChattyCatView.PetCanvasView.drawMood(canvas: Canvas, y: Float) {
    val cat = game
    paint.textAlign = Paint.Align.CENTER
    paint.color = if (cat.sleeping) 0xFFFFE082.toInt() else 0xFFD81B60.toInt()
    paint.textSize = if (cat.sleeping) 30f else 26f
    if (cat.sleeping) {
        val floatY = (sin(cat.animTime * 2.0 * PI / 2.5) * 6.0).toFloat()
        canvas.drawText("Zzz", 380f, y - 105f + floatY, paint)
    } else if (cat.purrTimer > 0f) {
        val sway = (sin(cat.animTime * 20.0) * 3.0).toFloat()
        canvas.drawText("purr~", 300f + sway, y - 122f, paint)
    }
}
