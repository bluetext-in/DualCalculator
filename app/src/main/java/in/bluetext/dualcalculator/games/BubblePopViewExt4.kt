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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BubblePopView.*

internal fun BubblePopView.bubblecanvasview_onTouchEvent(view: BubbleCanvasView, event: MotionEvent): Boolean = with(view) {
    if (gameOver || flying || cascade.busy) return@with true
    val lx = (event.x - offsetX) / scale
    val ly = (event.y - offsetY) / scale

    when (event.action) {
        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
            isAiming = true
            aimAngle = clampAim(atan2(ly - cannonY, lx - cannonX))
            invalidate()
        }
        MotionEvent.ACTION_UP -> {
            isAiming = false
            aimAngle = clampAim(atan2(ly - cannonY, lx - cannonX))
            flyX = cannonX
            flyY = cannonY
            flyVx = cos(aimAngle) * shotSpeed
            flyVy = sin(aimAngle) * shotSpeed
            flyColor = curColor
            flying = true
            playTone(ToneGenerator.TONE_PROP_BEEP, 30)
            invalidate()
        }
        MotionEvent.ACTION_CANCEL -> {
            isAiming = false
            invalidate()
        }
    }
    return@with true
}

internal fun BubblePopView.bubblecanvasview_drawAimGuide(view: BubbleCanvasView, canvas: Canvas) = with(view) {
    var gx = cannonX
    var gy = cannonY
    var gvx = cos(aimAngle)
    var gvy = sin(aimAngle)
    val step = 6f
    var dist = 0f
    var nextDot = 24f

    var bounced = false
    while (dist < 900f) {
        gx += gvx * step
        gy += gvy * step
        dist += step

        if (gx - bubbleR <= 0f) {
            if (bounced) break
            bounced = true
            gx = bubbleR
            gvx = abs(gvx)
        } else if (gx + bubbleR >= fieldW) {
            if (bounced) break
            bounced = true
            gx = fieldW - bubbleR
            gvx = -abs(gvx)
        }

        if (gy - bubbleR <= padY || hitsAnyBubble(gx, gy)) {
            canvas.drawCircle(gx, gy, 3.5f, guidePaint)
            break
        }

        if (dist >= nextDot) {
            canvas.drawCircle(gx, gy, if (isAiming) 3f else 2.2f, guidePaint)
            nextDot += 16f
        }
    }
}

internal fun BubblePopView.bubblecanvasview_drawBubble(view: BubbleCanvasView, canvas: Canvas, cx: Float, cy: Float, r: Float, colorIdx: Int) = with(view) {
    bubblePaint.color = palette[colorIdx % palette.size]
    canvas.drawCircle(cx, cy, r, bubblePaint)
    canvas.drawCircle(cx, cy, r, bubbleStrokePaint)
    if (colorIdx >= 6) {
        subTextPaint.textSize = r
        canvas.drawText(if (colorIdx == 6) "B" else "R", cx, cy + r * 0.35f, subTextPaint)
        return@with
    }

    val s = r * 0.42f
    when (colorIdx % 6) {
        0 -> { // circle
            canvas.drawCircle(cx, cy, s, symbolPaint)
        }
        1 -> { // square
            canvas.drawRect(cx - s, cy - s, cx + s, cy + s, symbolPaint)
        }
        2 -> { // triangle
            tmpPath.reset()
            tmpPath.moveTo(cx, cy - s)
            tmpPath.lineTo(cx + s, cy + s * 0.85f)
            tmpPath.lineTo(cx - s, cy + s * 0.85f)
            tmpPath.close()
            canvas.drawPath(tmpPath, symbolPaint)
        }
        3 -> { // diamond
            tmpPath.reset()
            tmpPath.moveTo(cx, cy - s * 1.1f)
            tmpPath.lineTo(cx + s, cy)
            tmpPath.lineTo(cx, cy + s * 1.1f)
            tmpPath.lineTo(cx - s, cy)
            tmpPath.close()
            canvas.drawPath(tmpPath, symbolPaint)
        }
        4 -> { // +
            canvas.drawLine(cx - s, cy, cx + s, cy, symbolPaint)
            canvas.drawLine(cx, cy - s, cx, cy + s, symbolPaint)
        }
        5 -> { // X
            val d = s * 0.85f
            canvas.drawLine(cx - d, cy - d, cx + d, cy + d, symbolPaint)
            canvas.drawLine(cx + d, cy - d, cx - d, cy + d, symbolPaint)
        }
    }
}
