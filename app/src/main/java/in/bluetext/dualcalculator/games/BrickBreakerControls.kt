package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import kotlin.math.max
import kotlin.math.min
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView.*

internal fun BrickBreakerSpecView.drawControlDeck(view: GameFieldView, canvas: Canvas) = with(view) {
    layoutControls(this)
    val panelPaint = paint
    panelPaint.style = Paint.Style.FILL
    panelPaint.color = Color.rgb(8, 14, 27)
    canvas.drawRect(0f, controlsTop, width.toFloat(), height.toFloat(), panelPaint)
    panelPaint.color = Color.rgb(22, 37, 58)
    canvas.drawRoundRect(14f, controlsTop + 10f, width - 14f, height - 12f, 24f, 24f, panelPaint)
    panelPaint.color = Color.rgb(43, 73, 104)
    canvas.drawRoundRect(30f, controlsTop + 22f, width - 30f, controlsTop + 25f, 2f, 2f, panelPaint)
    drawTacticalPanel(canvas, panelPaint)
    drawButton(canvas, wideButton, wideLabel, Color.rgb(27, 104, 113), widePaddleRemaining > 0 && !gameOver)
    drawButton(canvas, lifeButton, lifeLabel, Color.rgb(102, 61, 121), extraLifeRemaining > 0 && lives < BrickBreakerSpecViewConsts.MAX_LIVES && !gameOver)
    drawButton(canvas, leftButton, "MOVE LEFT", Color.rgb(37, 54, 79), true, heldControl == 1)
    drawButton(canvas, launchButton, if (gameOver) "RETRY RUN" else if (ballGlued) "LAUNCH" else "SERVE", Color.rgb(58, 195, 156), true)
    drawButton(canvas, rightButton, "MOVE RIGHT", Color.rgb(37, 54, 79), true, heldControl == 2)
}

private fun BrickBreakerSpecView.layoutControls(view: GameFieldView) = with(view) {
    val h = height.toFloat(); val w = width.toFloat()
    val panelHeight = min(h * 0.3f, dp(218).toFloat())
    controlsTop = h - panelHeight
    val margin = dp(28).toFloat(); val gap = dp(12).toFloat()
    val topY = controlsTop + dp(38); val topH = dp(48).toFloat()
    val bottomY = controlsTop + panelHeight * 0.59f; val bottomH = (h - bottomY - dp(22)).coerceAtLeast(dp(44).toFloat())
    wideButton.set(margin, topY, w / 2f - gap / 2f, topY + topH)
    lifeButton.set(w / 2f + gap / 2f, topY, w - margin, topY + topH)
    val third = (w - margin * 2f - gap * 2f) / 3f
    leftButton.set(margin, bottomY, margin + third, bottomY + bottomH)
    launchButton.set(margin + third + gap, bottomY, margin + third * 2f + gap, bottomY + bottomH)
    rightButton.set(margin + third * 2f + gap * 2f, bottomY, w - margin, bottomY + bottomH)
}

private fun BrickBreakerSpecView.drawTacticalPanel(canvas: Canvas, paint: Paint) {
    val top = fieldView.arenaBottom + dp(24).toFloat()
    val bottom = fieldView.controlsTop - dp(20).toFloat()
    if (bottom - top < dp(90)) return
    val midX = fieldView.width / 2f
    paint.color = Color.rgb(14, 24, 42)
    canvas.drawRoundRect(24f, top, fieldView.width - 24f, bottom, 24f, 24f, paint)
    paint.color = Color.rgb(36, 66, 94)
    canvas.drawRoundRect(42f, top + dp(18), fieldView.width - 42f, top + dp(20), 2f, 2f, paint)
    paint.color = Color.rgb(95, 221, 220)
    canvas.drawCircle(midX, (top + bottom) / 2f, min((bottom - top) * 0.25f, dp(58).toFloat()), paint)
    paint.color = Color.rgb(14, 24, 42)
    canvas.drawCircle(midX, (top + bottom) / 2f, min((bottom - top) * 0.25f, dp(58).toFloat()) * 0.76f, paint)
    paint.color = Color.rgb(255, 110, 116)
    canvas.drawCircle(midX, (top + bottom) / 2f, dp(9).toFloat(), paint)
    paint.color = Color.rgb(206, 227, 244)
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = dp(14).toFloat()
    canvas.drawText("REACTOR FIELD  ·  TARGET 30", midX, top + dp(44), paint)
    val barY = bottom - dp(28)
    val segmentGap = 3f
    val segmentW = (fieldView.width - dp(88) - 29 * segmentGap) / 30f
    for (i in 0 until 30) {
        paint.color = if (i < level) Color.rgb(80, 230, 202) else Color.rgb(45, 62, 82)
        val left = dp(44) + i * (segmentW + segmentGap)
        canvas.drawRoundRect(left, barY, left + segmentW, barY + dp(6), 2f, 2f, paint)
    }
}

private fun BrickBreakerSpecView.drawButton(
    canvas: Canvas, rect: RectF, label: String, color: Int, enabled: Boolean, pressed: Boolean = false
) {
    val paint = fieldView.paint
    paint.color = if (!enabled) Color.rgb(31, 42, 57) else if (pressed) Color.rgb(75, 105, 133) else color
    canvas.drawRoundRect(rect, dp(14).toFloat(), dp(14).toFloat(), paint)
    paint.color = if (enabled) Color.argb(105, 230, 248, 255) else Color.argb(55, 230, 248, 255)
    canvas.drawRoundRect(rect.left + dp(5), rect.top + dp(4), rect.right - dp(5), rect.top + dp(7), 2f, 2f, paint)
    paint.color = if (enabled) Color.WHITE else Color.rgb(119, 137, 157)
    paint.textAlign = Paint.Align.CENTER; paint.textSize = dp(13).toFloat(); paint.isFakeBoldText = true
    canvas.drawText(label, rect.centerX(), rect.centerY() + dp(5), paint)
    paint.isFakeBoldText = false
}

internal fun BrickBreakerSpecView.handleFieldTouch(view: GameFieldView, event: MotionEvent): Boolean = with(view) {
    layoutControls(this)
    when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            if (event.y >= controlsTop) {
                heldControl = when {
                    wideButton.contains(event.x, event.y) -> { activateWidePaddle(); 0 }
                    lifeButton.contains(event.x, event.y) -> { activateExtraLife(); 0 }
                    leftButton.contains(event.x, event.y) -> 1
                    rightButton.contains(event.x, event.y) -> 2
                    launchButton.contains(event.x, event.y) -> {
                        if (gameOver) buildLevel(resetAll = true) else launchBall()
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); 0
                    }
                    else -> 0
                }
                holdLeft = heldControl == 1; holdRight = heldControl == 2
                invalidate()
            } else if (scale > 0f) {
                val logicalX = (event.x - offsetX) / scale
                paddleX = (logicalX - paddleW / 2f).coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
                if (gameOver) buildLevel(resetAll = true) else if (ballGlued) launchBall()
            }
            true
        }
        MotionEvent.ACTION_MOVE -> {
            if (heldControl == 0 && scale > 0f && event.y < controlsTop) {
                val logicalX = (event.x - offsetX) / scale
                paddleX = (logicalX - paddleW / 2f).coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
            }
            invalidate(); true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            holdLeft = false; holdRight = false; heldControl = 0; invalidate(); true
        }
        else -> true
    }
}
