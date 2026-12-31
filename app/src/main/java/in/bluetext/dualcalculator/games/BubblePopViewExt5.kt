package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.BubblePopView.*

internal fun BubblePopView.bubblecanvasview_onDrawImpl(view: BubbleCanvasView, canvas: Canvas) = with(view) {
    val vw = width.toFloat()
    val vh = height.toFloat()
    if (vw <= 0f || vh <= 0f) return@with

    scale = minOf(vw / fieldW, vh / fieldH)
    offsetX = (vw - fieldW * scale) / 2f
    offsetY = (vh - fieldH * scale) / 2f

    canvas.save()
    canvas.translate(offsetX, offsetY)
    canvas.scale(scale, scale)

    // Field background & border
    canvas.drawRect(0f, 0f, fieldW, fieldH, bgPaint)
    canvas.drawRect(0f, 0f, fieldW, fieldH, borderPaint)

    // Lose threshold line
    val loseY = padY + loseRow * rowH
    canvas.drawLine(0f, loseY, fieldW, loseY, loseLinePaint)

    // Aim guide
    if (!gameOver && !flying) {
        drawAimGuide(canvas)
    }

    // Hint highlight
    hintTarget?.let { h ->
        val (hx, hy) = cellCenter(h.row, h.col)
        canvas.drawCircle(hx, hy, bubbleR + 2f, hintPaint)
    }

    // Bubbles
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val colorIdx = grid[r][c]
            if (colorIdx < 0) continue
            val (cx, cy) = cellCenter(r, c)
            drawBubble(canvas, cx, cy, bubbleR - 1f, colorIdx)
        }
    }

    // Flying bubble
    if (flying) {
        drawBubble(canvas, flyX, flyY, bubbleR - 1f, flyColor)
    }

    // Particles
    for (p in particles) {
        bubblePaint.color = p.color
        bubblePaint.alpha = (p.life / 0.7f * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawCircle(p.x, p.y, p.radius, bubblePaint)
    }
    bubblePaint.alpha = 255

    // Cannon base & barrel
    canvas.save()
    canvas.translate(cannonX, cannonY)
    canvas.rotate((aimAngle * 180f / PI.toFloat()) + 90f)
    tmpRect.set(-10f, -34f, 10f, 6f)
    canvas.drawRoundRect(tmpRect, 6f, 6f, cannonPaint)
    canvas.restore()

    canvas.drawCircle(cannonX, cannonY, 22f, cannonPaint)
    drawBubble(canvas, cannonX, cannonY, bubbleR - 2f, curColor)

    // Next bubble preview
    drawBubble(canvas, 54f, 478f, 12f, nextColor)
    subTextPaint.textSize = 11f
    canvas.drawText("NEXT", 54f, 508f, subTextPaint)

    if (gameOver) {
        bgPaint.color = Color.parseColor("#CC050714")
        canvas.drawRect(0f, 0f, fieldW, fieldH, bgPaint)
        bgPaint.color = Color.parseColor("#070A1F")
        canvas.drawText("GAME OVER", fieldW / 2f, fieldH / 2f - 12f, textPaint)
        subTextPaint.textSize = 14f
        canvas.drawText("Score: $score", fieldW / 2f, fieldH / 2f + 18f, subTextPaint)
    }

    canvas.restore()
}
