package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import `in`.bluetext.dualcalculator.games.ChattyCatView.*

internal fun ChattyCatView.drawFishingArt(view: PetCanvasView, canvas: Canvas) = with(view) {
    val cat = game
    for (i in cat.fallingItems.indices) {
        val item = cat.fallingItems[i]
        when (item.kind) {
            2 -> drawBoot(canvas, item.x, item.y, 0xFF6D7581.toInt())
            else -> drawFish(canvas, item.x, item.y, 1.25f, item.kind == 1)
        }
    }

    paint.color = 0x99432D24.toInt()
    rect.set(cat.basketX - 57f, 513f, cat.basketX + 57f, 551f)
    canvas.drawRoundRect(rect, 12f, 12f, paint)
    paint.shader = art.body
    rect.set(cat.basketX - 54f, 505f, cat.basketX + 54f, 543f)
    canvas.drawRoundRect(rect, 12f, 12f, paint)
    paint.shader = null
    paint.color = 0xFFFFE2B5.toInt()
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 4f
    canvas.drawArc(cat.basketX - 45f, 493f, cat.basketX + 45f, 526f, 180f, 180f, false, paint)
    paint.style = Paint.Style.FILL
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 19f
    paint.color = Color.WHITE
    digits.draw(canvas, cat.fishTimeLeft.toInt(), 105f, 30f, paint)
    digits.draw(canvas, cat.fishScore, 248f, 30f, paint)
    digits.draw(canvas, cat.bestFishScore, 382f, 30f, paint)
    digits.draw(canvas, cat.streak, 520f, 30f, paint)
    paint.textSize = 13f
    paint.color = 0xFFE1E7EE.toInt()
    canvas.drawText("TIME", 63f, 30f, paint)
    canvas.drawText("SCORE", 194f, 30f, paint)
    canvas.drawText("BEST", 340f, 30f, paint)
    canvas.drawText("STREAK", 463f, 30f, paint)
}

internal fun ChattyCatView.drawPetParticles(view: PetCanvasView, canvas: Canvas) = with(view) {
    val cat = game
    paint.textAlign = Paint.Align.CENTER
    for (i in cat.particles.indices) {
        val p = cat.particles[i]
        paint.color = p.color
        paint.alpha = (p.life.coerceIn(0f, 1f) * 255).toInt()
        when (p.kind) {
            0 -> drawFish(canvas, p.x, p.y, 0.72f, false)
            1 -> drawBubble(canvas, p.x, p.y)
            2 -> drawYarn(canvas, p.x, p.y)
            3 -> drawHeart(canvas, p.x, p.y)
            else -> {
                paint.textSize = 24f
                canvas.drawText(p.text ?: "", p.x, p.y, paint)
            }
        }
    }
    paint.alpha = 255
    paint.style = Paint.Style.FILL
}

private fun ChattyCatView.PetCanvasView.drawFish(
    canvas: Canvas, x: Float, y: Float, scale: Float, gold: Boolean
) {
    paint.color = if (gold) 0xFFFFC84A.toInt() else 0xFF65B9DC.toInt()
    rect.set(x - 15f * scale, y - 8f * scale, x + 12f * scale, y + 8f * scale)
    canvas.drawOval(rect, paint)
    path.reset()
    path.moveTo(x + 9f * scale, y)
    path.lineTo(x + 19f * scale, y - 9f * scale)
    path.lineTo(x + 19f * scale, y + 9f * scale)
    path.close()
    canvas.drawPath(path, paint)
    paint.color = 0xFF18313A.toInt()
    canvas.drawCircle(x - 7f * scale, y - 2f * scale, 1.8f * scale, paint)
    paint.color = if (gold) 0xFFFFE58E.toInt() else 0xFFB6E8F8.toInt()
    canvas.drawLine(x - 3f * scale, y - 6f * scale, x + 4f * scale, y + 5f * scale, paint)
}

private fun ChattyCatView.PetCanvasView.drawBoot(canvas: Canvas, x: Float, y: Float, color: Int) {
    paint.color = color
    path.reset()
    path.moveTo(x - 10f, y - 14f)
    path.lineTo(x + 4f, y - 14f)
    path.lineTo(x + 4f, y + 2f)
    path.lineTo(x + 17f, y + 8f)
    path.lineTo(x + 17f, y + 14f)
    path.lineTo(x - 13f, y + 14f)
    path.lineTo(x - 13f, y + 6f)
    path.lineTo(x - 7f, y + 2f)
    path.close()
    canvas.drawPath(path, paint)
    paint.color = 0xFFD7DCE3.toInt()
    canvas.drawLine(x - 14f, y + 14f, x + 18f, y + 14f, paint)
}

private fun ChattyCatView.PetCanvasView.drawBubble(canvas: Canvas, x: Float, y: Float) {
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2.5f
    canvas.drawCircle(x, y, 7f, paint)
    canvas.drawCircle(x + 9f, y - 7f, 3f, paint)
    paint.style = Paint.Style.FILL
}

private fun ChattyCatView.PetCanvasView.drawYarn(canvas: Canvas, x: Float, y: Float) {
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2.5f
    canvas.drawCircle(x, y, 8f, paint)
    path.reset()
    path.moveTo(x - 7f, y - 2f)
    path.cubicTo(x - 1f, y - 12f, x + 4f, y + 10f, x + 8f, y - 3f)
    canvas.drawPath(path, paint)
    paint.style = Paint.Style.FILL
}

private fun ChattyCatView.PetCanvasView.drawHeart(canvas: Canvas, x: Float, y: Float) {
    path.reset()
    path.moveTo(x, y + 9f)
    path.cubicTo(x - 16f, y - 1f, x - 7f, y - 13f, x, y - 5f)
    path.cubicTo(x + 7f, y - 13f, x + 16f, y - 1f, x, y + 9f)
    path.close()
    canvas.drawPath(path, paint)
}
