package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BallRunView.*

internal fun BallRunView.gamecanvasview_drawBlock3D(view: GameCanvasView, canvas: Canvas, lane: Float, z: Float, topColor: Int, frontColor: Int) = with(view) {
    val p = depthRatio(z)
    val hw = halfWidthAt(z)
    val laneW = (hw * 2f) / BallRunViewConsts.LANES
    val cx = laneToX(lane, z)
    val yBase = depthToY(z)
    val w = laneW * 0.78f
    val h = max(4f, 34f * p)
    val d = max(2f, 10f * p)

    // Contact shadow and front face.
    paint.color = 0x77020813
    canvas.drawRect(cx - w * 0.5f + d * 0.25f, yBase - h + d, cx + w * 0.5f + d * 0.25f, yBase + d, paint)
    paint.color = frontColor
    canvas.drawRect(cx - w * 0.5f, yBase - h, cx + w * 0.5f, yBase, paint)

    // Top face
    paint.color = topColor
    path.reset()
    path.moveTo(cx - w * 0.5f, yBase - h)
    path.lineTo(cx + w * 0.5f, yBase - h)
    path.lineTo(cx + w * 0.42f, yBase - h - d)
    path.lineTo(cx - w * 0.42f, yBase - h - d)
    path.close()
    canvas.drawPath(path, paint)

    strokePaint.color = topColor
    strokePaint.alpha = 65
    strokePaint.strokeWidth = max(3f, 7f * p)
    canvas.drawPath(path, strokePaint)
    strokePaint.color = Color.WHITE
    strokePaint.alpha = 150
    strokePaint.strokeWidth = max(0.8f, 1.5f * p)
    canvas.drawRect(cx - w * 0.5f, yBase - h, cx + w * 0.5f, yBase, strokePaint)
    strokePaint.alpha = 255
}

internal fun BallRunView.gamecanvasview_drawBall(view: GameCanvasView, canvas: Canvas) = with(view) {
    val bx = laneToX(lanePos, BallRunViewConsts.BALL_Z)
    val by = depthToY(BallRunViewConsts.BALL_Z) - BallRunViewConsts.BALL_RADIUS * 0.75f

    // Shadow
    paint.color = Color.argb(110, 0, 0, 0)
    rect.set(bx - BallRunViewConsts.BALL_RADIUS * 1.1f, by + BallRunViewConsts.BALL_RADIUS * 0.55f, bx + BallRunViewConsts.BALL_RADIUS * 1.1f, by + BallRunViewConsts.BALL_RADIUS * 1.05f)
    canvas.drawOval(rect, paint)

    val squash = ballSquash
    canvas.save()
    canvas.scale(1f + squash * 0.12f, 1f - squash * 0.1f, bx, by)
    val glow = ballGlowShader
    if (glow != null) {
        ballMatrix.setTranslate(bx, by)
        glow.setLocalMatrix(ballMatrix)
        paint.shader = glow
        canvas.drawCircle(bx, by, BallRunViewConsts.BALL_RADIUS * 1.9f, paint)
    }
    paint.shader = null

    if (hasShield) {
        strokePaint.color = Color.parseColor("#38BDF8")
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(bx, by, BallRunViewConsts.BALL_RADIUS + 6f + sin(elapsed * 8f) * 1.5f, strokePaint)
    }

    val body = ballBodyShader
    if (body != null) {
        ballMatrix.setTranslate(bx, by)
        body.setLocalMatrix(ballMatrix)
        paint.shader = body
    }
    canvas.drawCircle(bx, by, BallRunViewConsts.BALL_RADIUS, paint)
    paint.shader = null

    paint.color = 0xAAFFFFFF.toInt()
    rect.set(bx - 8f, by - 10f, bx - 1f, by - 6f)
    canvas.drawOval(rect, paint)
    canvas.save()
    path.reset()
    path.addCircle(bx, by, BallRunViewConsts.BALL_RADIUS, Path.Direction.CW)
    canvas.clipPath(path)
    paint.color = when (ballSkin) {
        "ball_solar" -> 0xFFFDE047.toInt()
        "ball_void" -> 0xFFEC4899.toInt()
        else -> 0xFF22C55E.toInt()
    }
    val stripeOffset = ((ballRoll % (PI.toFloat() * 2f)) / (PI.toFloat() * 2f)) * BallRunViewConsts.BALL_RADIUS * 2f
    for (k in -1..1) {
        val sy = by - BallRunViewConsts.BALL_RADIUS + ((stripeOffset + (k + 1) * BallRunViewConsts.BALL_RADIUS) % (BallRunViewConsts.BALL_RADIUS * 2f))
        rect.set(bx - BallRunViewConsts.BALL_RADIUS, sy - 3.2f, bx + BallRunViewConsts.BALL_RADIUS, sy + 3.2f)
        canvas.drawOval(rect, paint)
    }
    canvas.restore()
    canvas.restore()
}

internal fun BallRunView.gamecanvasview_drawParticles(view: GameCanvasView, canvas: Canvas) = with(view) {
    for (p in particles) {
        if (!p.active) continue
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        paint.color = p.color
        paint.alpha = (alpha * 255).toInt()
        canvas.drawCircle(p.x, p.y, p.size * alpha, paint)
    }
    paint.alpha = 255
}
