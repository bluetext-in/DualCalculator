package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ArrowDuelView.*

internal fun ArrowDuelView.duelcanvasview_drawBackground(view: DuelCanvasView, canvas: Canvas) = with(view) {
    canvas.drawRect(0f, 0f, worldW, worldH, skyPaint)

    // Sun
    canvas.drawCircle(780f, 92f, 52f, sunGlowPaint)
    canvas.drawCircle(780f, 92f, 32f, sunPaint)

    // Drifting clouds
    for (c in clouds) {
        val r = 20f * c.scale
        canvas.drawCircle(c.x, c.y, r, cloudPaint)
        canvas.drawCircle(c.x - r * 0.9f, c.y + r * 0.2f, r * 0.78f, cloudPaint)
        canvas.drawCircle(c.x + r * 0.95f, c.y + r * 0.22f, r * 0.82f, cloudPaint)
    }

    // Far hills
    canvas.drawPath(farHillsPath, hillPaint)

    // Ground & grass top
    canvas.drawPath(terrainPath, groundPaint)
    for (i in 0 until worldW.toInt() step 8) {
        canvas.drawLine(
            i.toFloat(), terrainY[i],
            (i + 8).toFloat(), terrainY[min(i + 8, worldW.toInt())],
            grassTopPaint
        )
    }
}

internal fun ArrowDuelView.duelcanvasview_drawArcher(view: DuelCanvasView, canvas: Canvas, a: Archer) = with(view) {
    val baseColor = if (a.hitFlash > 0.2f) Color.WHITE else a.color
    val x = a.x
    val gy = a.groundY

    // Shadow
    fillPaint.color = Color.argb(60, 0, 0, 0)
    canvas.drawOval(x - 16f, gy - 4f, x + 16f, gy + 5f, fillPaint)

    // Legs
    strokePaint.color = Color.parseColor("#1e293b")
    strokePaint.strokeWidth = 6f
    canvas.drawLine(x - 6f, gy - 24f, x - 9f, gy, strokePaint)
    canvas.drawLine(x + 6f, gy - 24f, x + 9f, gy, strokePaint)

    // Body
    fillPaint.color = baseColor
    canvas.drawRoundRect(x - 11f, gy - 50f, x + 11f, gy - 22f, 6f, 6f, fillPaint)

    // Head
    fillPaint.color = if (a.hitFlash > 0.2f) Color.WHITE else Color.parseColor("#fde2c4")
    canvas.drawCircle(x, a.headY, a.headRadius, fillPaint)

    // Hood / cap
    fillPaint.color = baseColor
    canvas.drawArc(x - 12f, a.headY - 12f, x + 12f, a.headY + 12f, 180f, 180f, true, fillPaint)

    // Bow
    val bx = a.bowX
    val by = a.bowY
    canvas.save()
    canvas.translate(bx, by)
    val drawAngleDeg = Math.toDegrees(a.aimAngle.toDouble()).toFloat()
    canvas.rotate(drawAngleDeg)
    strokePaint.color = Color.parseColor("#78350f")
    strokePaint.strokeWidth = 3.5f
    canvas.drawArc(-10f, -20f, 14f, 20f, -75f, 150f, false, strokePaint)
    strokePaint.color = Color.parseColor("#e2e8f0")
    strokePaint.strokeWidth = 1.5f
    val pullOffset = if ((a.isLeft && isDragging) || (!a.isLeft && phase == Phase.AI_AIM)) -a.aimPower * 12f else 0f
    canvas.drawLine(2f, -19f, pullOffset, 0f, strokePaint)
    canvas.drawLine(pullOffset, 0f, 2f, 19f, strokePaint)
    canvas.restore()
}

internal fun ArrowDuelView.duelcanvasview_drawAimPreview(view: DuelCanvasView, canvas: Canvas) = with(view) {
    canvas.drawLine(dragStartX, dragStartY, dragCurX, dragCurY, dragLinePaint)

    val speed = maxArrowSpeed * leftArcher.aimPower.coerceIn(0.18f, 1f)
    val vx = cos(leftArcher.aimAngle) * speed
    val vy = sin(leftArcher.aimAngle) * speed
    val startX = leftArcher.bowX
    val startY = leftArcher.bowY

    // Dotted aim preview (intentionally ignores wind)
    for (i in 1..14) {
        val t = i * 0.085f
        val px = startX + vx * t
        val py = startY + vy * t + 0.5f * gravity * t * t
        if (px > worldW || py > worldH) break
        val alpha = (230 - i * 13).coerceAtLeast(45)
        aimDotPaint.alpha = alpha
        canvas.drawCircle(px, py, 3.6f - i * 0.12f, aimDotPaint)
    }
}

internal fun ArrowDuelView.duelcanvasview_drawArrow(view: DuelCanvasView, canvas: Canvas) = with(view) {
    // Trail
    strokePaint.color = Color.argb(120, 255, 255, 255)
    strokePaint.strokeWidth = 2f
    for (i in 1 until arrow.trail.size) {
        val p1 = arrow.trail[i - 1]
        val p2 = arrow.trail[i]
        canvas.drawLine(p1.first, p1.second, p2.first, p2.second, strokePaint)
    }

    val angle = atan2(arrow.vy, arrow.vx)
    canvas.save()
    canvas.translate(arrow.x, arrow.y)
    canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
    strokePaint.color = Color.parseColor("#3f2e1d")
    strokePaint.strokeWidth = 3f
    canvas.drawLine(-16f, 0f, 10f, 0f, strokePaint)
    // Tip
    fillPaint.color = Color.parseColor("#e2e8f0")
    val tip = Path().apply {
        moveTo(14f, 0f)
        lineTo(6f, -4f)
        lineTo(6f, 4f)
        close()
    }
    canvas.drawPath(tip, fillPaint)
    // Fletching
    fillPaint.color = if (arrow.ownerLeft) leftArcher.color else rightArcher.color
    canvas.drawRect(-18f, -3f, -12f, 3f, fillPaint)
    canvas.restore()
}

internal fun ArrowDuelView.duelcanvasview_drawFloatingTexts(view: DuelCanvasView, canvas: Canvas) = with(view) {
    textPaint.textSize = 20f
    for (ft in floatingTexts) {
        val alpha = ((ft.life / ft.maxLife) * 255).toInt().coerceIn(0, 255)
        textPaint.color = ft.color
        textPaint.alpha = alpha
        canvas.drawText(ft.text, ft.x, ft.y, textPaint)
    }
    textPaint.alpha = 255
}
