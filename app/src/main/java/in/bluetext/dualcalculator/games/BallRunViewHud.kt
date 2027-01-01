package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import `in`.bluetext.dualcalculator.games.BallRunView.*
import kotlin.math.abs
import kotlin.math.min

private fun drawCachedInt(canvas: Canvas, value: Int, x: Float, y: Float, paint: Paint, chars: CharArray) {
    var n = abs(value)
    var length = 0
    do {
        chars[length++] = ('0'.code + n % 10).toChar()
        n /= 10
    } while (n > 0 && length < chars.size - 1)
    if (value < 0 && length < chars.size) chars[length++] = '-'
    var left = 0
    var right = length - 1
    while (left < right) {
        val temp = chars[left]; chars[left] = chars[right]; chars[right] = temp
        left++; right--
    }
    canvas.drawText(chars, 0, length, x, y, paint)
}

private fun drawCachedFixed(canvas: Canvas, value: Float, x: Float, y: Float, paint: Paint, chars: CharArray) {
    val tenths = (value.coerceAtLeast(0f) * 10f + 0.5f).toInt()
    val whole = tenths / 10
    var n = whole
    var length = 0
    do {
        chars[length++] = ('0'.code + n % 10).toChar()
        n /= 10
    } while (n > 0 && length < chars.size - 3)
    var left = 0
    var right = length - 1
    while (left < right) {
        val temp = chars[left]; chars[left] = chars[right]; chars[right] = temp
        left++; right--
    }
    chars[length++] = '.'
    chars[length++] = ('0'.code + tenths % 10).toChar()
    canvas.drawText(chars, 0, length, x, y, paint)
}

internal fun BallRunView.gamecanvasview_drawHud(view: GameCanvasView, canvas: Canvas, palette: ZonePalette) = with(view) {
    textPaint.color = Color.WHITE; textPaint.textSize = 24f; textPaint.textAlign = Paint.Align.LEFT
    canvas.drawText("SCORE", 16f, 34f, textPaint)
    drawCachedInt(canvas, currentScore(), 84f, 34f, textPaint, numberChars)
    textPaint.textSize = 12f; textPaint.color = 0xFFE0F2FE.toInt()
    canvas.drawText("GEMS", 16f, 52f, textPaint)
    drawCachedInt(canvas, gems, 55f, 52f, textPaint, numberChars)
    canvas.drawText("SPD", 86f, 52f, textPaint)
    drawCachedFixed(canvas, currentSpeed(), 113f, 52f, textPaint, speedChars)

    textPaint.textAlign = Paint.Align.RIGHT; textPaint.color = palette.rail
    canvas.drawText(palette.name, BallRunViewConsts.LOGICAL_W - 16f, 30f, textPaint)
    textPaint.color = 0xFFE0F2FE.toInt()
    canvas.drawText("TIER", BallRunViewConsts.LOGICAL_W - 73f, 49f, textPaint)
    drawCachedInt(canvas, speedLevel, BallRunViewConsts.LOGICAL_W - 16f, 49f, textPaint, numberChars)
    if (hasShield) {
        textPaint.color = 0xFF38BDF8.toInt()
        canvas.drawText("SHIELD ON", BallRunViewConsts.LOGICAL_W - 16f, 68f, textPaint)
    } else if (boostTimer > 0f) {
        textPaint.color = 0xFF4ADE80.toInt()
        canvas.drawText("BOOST", BallRunViewConsts.LOGICAL_W - 64f, 68f, textPaint)
        drawCachedFixed(canvas, boostTimer, BallRunViewConsts.LOGICAL_W - 16f, 68f, textPaint, speedChars)
    }
    if (state == GameState.PLAYING && zoneBannerTimer > 0f) {
        textPaint.textAlign = Paint.Align.CENTER; textPaint.textSize = 16f
        textPaint.color = Color.argb((min(1f, zoneBannerTimer) * 230).toInt(), 255, 255, 255)
        canvas.drawText(palette.name, BallRunViewConsts.LOGICAL_W * 0.5f, 108f, textPaint)
    }
}

internal fun BallRunView.gamecanvasview_drawOverlay(view: GameCanvasView, canvas: Canvas, title: String, subtitle: String, cta: String) = with(view) {
    paint.color = 0xA50A0614.toInt()
    canvas.drawRect(0f, 0f, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H, paint)
    textPaint.textAlign = Paint.Align.CENTER
    textPaint.color = 0xFF00F5FF.toInt(); textPaint.textSize = 34f
    canvas.drawText(title, BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.LOGICAL_H * 0.42f, textPaint)
    textPaint.color = Color.WHITE; textPaint.textSize = 14f
    canvas.drawText(subtitle, BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.LOGICAL_H * 0.48f, textPaint)
    textPaint.color = 0xFFFFD700.toInt(); textPaint.textSize = 16f
    canvas.drawText(cta, BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.LOGICAL_H * 0.56f, textPaint)
}
