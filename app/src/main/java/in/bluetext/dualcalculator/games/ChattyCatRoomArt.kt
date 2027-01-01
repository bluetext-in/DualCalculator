package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import `in`.bluetext.dualcalculator.games.ChattyCatView.*

internal fun ChattyCatView.drawRoomArt(view: PetCanvasView, canvas: Canvas) = with(view) {
    val cat = game
    paint.shader = if (cat.sleeping) art.wallNight else art.wallDay
    canvas.drawRect(0f, 0f, 600f, 440f, paint)
    paint.shader = if (cat.sleeping) art.floorNight else art.floorDay
    canvas.drawRect(0f, 440f, 600f, 600f, paint)
    paint.shader = null

    if (!cat.sleeping) {
        canvas.save()
        canvas.rotate(-16f + (kotlin.math.sin(cat.animTime * 0.22f) * 1.2f).toFloat(), 455f, 210f)
        val drift = (cat.animTime * 8f) % 72f
        canvas.drawRect(406f + drift, -80f, 438f + drift, 350f, art.shaft)
        canvas.drawRect(486f + drift, -90f, 508f + drift, 320f, art.shaft)
        canvas.restore()
    }

    if (!cat.sleeping) canvas.drawCircle(485f, 110f, 78f, art.windowGlow)
    paint.shader = if (cat.sleeping) night else day
    canvas.drawRoundRect(winRect, 14f, 14f, paint)
    paint.shader = null
    paint.color = if (cat.sleeping) 0xFFFFF3B0.toInt() else 0xFFFFD66B.toInt()
    canvas.drawCircle(485f, 110f, if (cat.sleeping) 19f else 24f, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 8f
    paint.color = if (cat.sleeping) 0xFF736A80.toInt() else 0xFF8D6E63.toInt()
    canvas.drawRoundRect(winRect, 14f, 14f, paint)
    canvas.drawLine(455f, 60f, 455f, 220f, paint)
    canvas.drawLine(370f, 140f, 540f, 140f, paint)
    paint.style = Paint.Style.FILL

    rect.set(130f, 468f, 470f, 558f)
    paint.shader = art.rug
    canvas.drawOval(rect, paint)
    paint.shader = null
    paint.color = Color.WHITE
    rect.set(180f, 495f, 420f, 536f)
    canvas.drawOval(rect, art.contactShadow)
}
