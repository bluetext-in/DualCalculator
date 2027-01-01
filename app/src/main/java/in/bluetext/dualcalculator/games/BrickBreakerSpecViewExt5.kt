package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView.*

internal fun BrickBreakerSpecView.gamefieldview_onDrawImpl(view: GameFieldView, canvas: Canvas) = with(view) {
    refreshHudLabels()
    canvas.drawColor(Color.parseColor("#05070d"))

    if (width <= 0 || height <= 0) return@with
    val controlHeight = min(height * 0.3f, dp(218).toFloat())
    scale = min(width / BrickBreakerSpecViewConsts.FIELD_W, (height - controlHeight - dp(40)) / BrickBreakerSpecViewConsts.FIELD_H)
    offsetX = (width - BrickBreakerSpecViewConsts.FIELD_W * scale) / 2f
    offsetY = dp(16).toFloat()
    arenaBottom = offsetY + BrickBreakerSpecViewConsts.FIELD_H * scale
    controlsTop = height - controlHeight

    val sx = if (shakeTimer > 0f) kotlin.math.sin(shakePhase) * shakeMagnitude else 0f
    val sy = if (shakeTimer > 0f) kotlin.math.cos(shakePhase * 0.83f) * shakeMagnitude else 0f

    canvas.save()
    canvas.translate(offsetX + sx * scale, offsetY + sy * scale)
    canvas.scale(scale, scale)

    // Cool reactor field with a low-contrast grid and a restrained horizon glow.
    canvas.drawRect(0f, 0f, BrickBreakerSpecViewConsts.FIELD_W, BrickBreakerSpecViewConsts.FIELD_H, backgroundPaint)
    glowPaint.color = Color.parseColor("#18304c")
    glowPaint.alpha = 105
    canvas.drawCircle(BrickBreakerSpecViewConsts.FIELD_W / 2f, 180f, 170f, glowPaint)
    paint.color = Color.argb(24, 117, 211, 255)
    paint.strokeWidth = 1f
    for (x in 0..BrickBreakerSpecViewConsts.FIELD_W.toInt() step 40) {
        canvas.drawLine(x.toFloat(), 0f, x.toFloat(), BrickBreakerSpecViewConsts.FLOOR_Y, paint)
    }

    // Floor line y=410
    paint.color = Color.parseColor("#44475a")
    paint.strokeWidth = 2f
    canvas.drawLine(0f, BrickBreakerSpecViewConsts.FLOOR_Y, BrickBreakerSpecViewConsts.FIELD_W, BrickBreakerSpecViewConsts.FLOOR_Y, paint)

    // Bricks
    for (index in bricks.indices) {
        val brick = bricks[index]
        if (!brick.alive) continue
        glowPaint.color = brick.color
        glowPaint.alpha = if (brick.kind == 2) 75 else 28
        canvas.drawRoundRect(brick.rect.left - 2f, brick.rect.top - 1f, brick.rect.right + 2f, brick.rect.bottom + 2f, 4f, 4f, glowPaint)
        paint.color = if (brick.hp > 1 && brick.kind == 0) Color.rgb(72, 93, 127) else brick.color
        canvas.drawRoundRect(brick.rect, 3f, 3f, paint)
        shinePaint.alpha = if (brick.kind == 1) 180 else 100
        canvas.drawRoundRect(brick.rect.left + 2f, brick.rect.top + 1f, brick.rect.right - 2f, brick.rect.top + 3f, 2f, 2f, shinePaint)
        if (brick.kind == 1) {
            paint.color = Color.argb(190, 234, 244, 255)
            canvas.drawLine(brick.rect.left + 8f, brick.rect.bottom - 3f, brick.rect.right - 8f, brick.rect.bottom - 3f, paint)
        } else if (brick.kind == 2) {
            paint.color = Color.WHITE
            canvas.drawCircle(brick.rect.centerX(), brick.rect.centerY(), 2.5f, paint)
        }
    }

    // Paddle (#50fa7b)
    paint.color = Color.parseColor("#2ba678")
    canvas.drawRoundRect(
        paddleX,
        BrickBreakerSpecViewConsts.PADDLE_Y,
        paddleX + paddleW,
        BrickBreakerSpecViewConsts.PADDLE_Y + BrickBreakerSpecViewConsts.PADDLE_H,
        4f,
        4f,
        paint
    )
    paint.color = Color.parseColor("#b8ffe4")
    canvas.drawRoundRect(paddleX + 5f, BrickBreakerSpecViewConsts.PADDLE_Y + 1f, paddleX + paddleW - 5f, BrickBreakerSpecViewConsts.PADDLE_Y + 4f, 3f, 3f, paint)

    // Emissive ball: soft halo, sharp core.
    glowPaint.color = Color.parseColor("#ff786a")
    glowPaint.alpha = 70
    canvas.drawCircle(ballX, ballY, BrickBreakerSpecViewConsts.BALL_RADIUS * 2.6f, glowPaint)
    paint.color = Color.parseColor("#ff625f")
    canvas.drawCircle(ballX, ballY, BrickBreakerSpecViewConsts.BALL_RADIUS, paint)
    shinePaint.alpha = 230
    canvas.drawCircle(ballX - 1.7f, ballY - 1.7f, 1.8f, shinePaint)

    // Particles
    for (p in particles) {
        if (!p.active) continue
        val alpha = ((p.life / p.maxLife).coerceIn(0f, 1f) * 255).toInt()
        paint.color = p.color
        paint.alpha = alpha
        canvas.drawCircle(p.x, p.y, p.radius, paint)
    }
    paint.alpha = 255

    // Floating +points
    for (index in floatingTexts.indices) {
        val ft = floatingTexts[index]
        val alpha = ((ft.life / ft.maxLife).coerceIn(0f, 1f) * 255).toInt()
        floatingPaint.color = ft.color
        floatingPaint.alpha = alpha
        canvas.drawText(ft.text, ft.x, ft.y, floatingPaint)
    }
    floatingPaint.alpha = 255

    // HUD
    textPaint.color = Color.WHITE
    textPaint.textAlign = Paint.Align.LEFT
    canvas.drawText(scoreLabel, 14f, 26f, textPaint)
    textPaint.textAlign = Paint.Align.RIGHT
    canvas.drawText(livesLabel, BrickBreakerSpecViewConsts.FIELD_W - 14f, 26f, textPaint)
    if (comboLabel.isNotEmpty()) {
        floatingPaint.color = Color.parseColor("#ffd166")
        canvas.drawText(comboLabel, BrickBreakerSpecViewConsts.FIELD_W / 2f, 28f, floatingPaint)
    }

    if (gameOver) {
        paint.color = Color.argb(170, 0, 0, 0)
        canvas.drawRect(0f, 0f, BrickBreakerSpecViewConsts.FIELD_W, BrickBreakerSpecViewConsts.FIELD_H, paint)
        overlayPaint.color = if (runComplete) Color.parseColor("#8be9fd") else Color.parseColor("#ff5555")
        canvas.drawText(if (runComplete) "REACTOR CLEARED" else "GAME OVER", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H / 2f - 10f, overlayPaint)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(resultLabel, BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H / 2f + 24f, textPaint)
    } else if (ballGlued) {
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = Color.parseColor("#8be9fd")
        canvas.drawText("Tap field or Launch to serve", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H - 16f, textPaint)
    }

    canvas.restore()
    drawControlDeck(view, canvas)
}
