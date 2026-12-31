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

    // Front face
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

    val ballSkin = (gameContext?.progression as? `in`.bluetext.dualcalculator.games.core.ProgressionService)?.selectedSkin("ball") ?: "default"
    val glowCol: Int; val bodyTop: Int; val bodyBot: Int; val stripeCol: Int
    when (ballSkin) {
        "ball_solar" -> { glowCol = Color.argb(140, 251, 146, 60); bodyTop = 0xFFFEF08A.toInt(); bodyBot = 0xFFEA580C.toInt(); stripeCol = 0xFFFDE047.toInt() }
        "ball_void" -> { glowCol = Color.argb(140, 192, 132, 252); bodyTop = 0xFFE9D5FF.toInt(); bodyBot = 0xFF7E22CE.toInt(); stripeCol = 0xFFEC4899.toInt() }
        else -> { glowCol = Color.argb(130, 0, 245, 255); bodyTop = Color.parseColor("#B2FEFA"); bodyBot = Color.parseColor("#00B4D8"); stripeCol = Color.parseColor("#22C55E") }
    }
    paint.shader = RadialGradient(bx, by, BallRunViewConsts.BALL_RADIUS * 1.9f, glowCol, 0, Shader.TileMode.CLAMP)
    canvas.drawCircle(bx, by, BallRunViewConsts.BALL_RADIUS * 1.9f, paint)
    paint.shader = null

    if (hasShield) {
        strokePaint.color = Color.parseColor("#38BDF8")
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(bx, by, BallRunViewConsts.BALL_RADIUS + 6f + sin(elapsed * 8f) * 1.5f, strokePaint)
    }

    paint.shader = RadialGradient(bx - 5f, by - 6f, BallRunViewConsts.BALL_RADIUS * 1.2f, bodyTop, bodyBot, Shader.TileMode.CLAMP)
    canvas.drawCircle(bx, by, BallRunViewConsts.BALL_RADIUS, paint)
    paint.shader = null

    canvas.save()
    path.reset()
    path.addCircle(bx, by, BallRunViewConsts.BALL_RADIUS, Path.Direction.CW)
    canvas.clipPath(path)
    paint.color = stripeCol
    val stripeOffset = ((ballRoll % (PI.toFloat() * 2f)) / (PI.toFloat() * 2f)) * BallRunViewConsts.BALL_RADIUS * 2f
    for (k in -1..1) {
        val sy = by - BallRunViewConsts.BALL_RADIUS + ((stripeOffset + (k + 1) * BallRunViewConsts.BALL_RADIUS) % (BallRunViewConsts.BALL_RADIUS * 2f))
        rect.set(bx - BallRunViewConsts.BALL_RADIUS, sy - 3.2f, bx + BallRunViewConsts.BALL_RADIUS, sy + 3.2f)
        canvas.drawOval(rect, paint)
    }
    canvas.restore()
}

internal fun BallRunView.gamecanvasview_drawParticles(view: GameCanvasView, canvas: Canvas) = with(view) {
    for (p in particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        paint.color = p.color
        paint.alpha = (alpha * 255).toInt()
        canvas.drawCircle(p.x, p.y, p.size * alpha, paint)
    }
    paint.alpha = 255
}

internal fun BallRunView.gamecanvasview_drawHud(view: GameCanvasView, canvas: Canvas, palette: ZonePalette) = with(view) {
    textPaint.color = Color.WHITE
    textPaint.textSize = 24f
    textPaint.textAlign = Paint.Align.LEFT
    canvas.drawText("${currentScore()}", 16f, 34f, textPaint)

    textPaint.textSize = 12f
    textPaint.color = Color.parseColor("#E0F2FE")
    canvas.drawText("GEMS $gems   SPD ${"%.1f".format(currentSpeed())}", 16f, 52f, textPaint)

    textPaint.textAlign = Paint.Align.RIGHT
    textPaint.color = palette.rail
    textPaint.textSize = 12f
    canvas.drawText("LV $speedLevel  ${palette.name.uppercase()}", BallRunViewConsts.LOGICAL_W - 16f, 30f, textPaint)

    if (hasShield) {
        textPaint.color = Color.parseColor("#38BDF8")
        canvas.drawText("SHIELD ON", BallRunViewConsts.LOGICAL_W - 16f, 48f, textPaint)
    } else if (boostTimer > 0f) {
        textPaint.color = Color.parseColor("#4ADE80")
        canvas.drawText("BOOST ${"%.1f".format(boostTimer)}s", BallRunViewConsts.LOGICAL_W - 16f, 48f, textPaint)
    }

    if (state == GameState.PLAYING && zoneBannerTimer > 0f) {
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 16f
        textPaint.color = Color.argb(
            (min(1f, zoneBannerTimer) * 230).toInt(),
            255, 255, 255
        )
        canvas.drawText(palette.name.uppercase(), BallRunViewConsts.LOGICAL_W * 0.5f, 108f, textPaint)
    }
}

internal fun BallRunView.gamecanvasview_drawOverlay(view: GameCanvasView, canvas: Canvas, title: String, subtitle: String, cta: String) = with(view) {
    paint.color = Color.argb(165, 10, 6, 20)
    canvas.drawRect(0f, 0f, BallRunViewConsts.LOGICAL_W, BallRunViewConsts.LOGICAL_H, paint)

    textPaint.textAlign = Paint.Align.CENTER
    textPaint.color = Color.parseColor("#00F5FF")
    textPaint.textSize = 34f
    canvas.drawText(title, BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.LOGICAL_H * 0.42f, textPaint)

    textPaint.color = Color.WHITE
    textPaint.textSize = 14f
    canvas.drawText(subtitle, BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.LOGICAL_H * 0.48f, textPaint)

    textPaint.color = Color.parseColor("#FFD700")
    textPaint.textSize = 16f
    canvas.drawText(cta, BallRunViewConsts.LOGICAL_W * 0.5f, BallRunViewConsts.LOGICAL_H * 0.56f, textPaint)
}
