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
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView.*

internal fun BrickBreakerSpecView.gamefieldview_onDrawImpl(view: GameFieldView, canvas: Canvas) = with(view) {
    canvas.drawColor(Color.parseColor("#0b0c10"))

    if (width <= 0 || height <= 0) return@with
    scale = min(width / BrickBreakerSpecViewConsts.FIELD_W, height / BrickBreakerSpecViewConsts.FIELD_H)
    offsetX = (width - BrickBreakerSpecViewConsts.FIELD_W * scale) / 2f
    offsetY = (height - BrickBreakerSpecViewConsts.FIELD_H * scale) / 2f

    val sx = if (shakeTimer > 0f) (Random.nextFloat() * 2f - 1f) * shakeMagnitude else 0f
    val sy = if (shakeTimer > 0f) (Random.nextFloat() * 2f - 1f) * shakeMagnitude else 0f

    canvas.save()
    canvas.translate(offsetX + sx * scale, offsetY + sy * scale)
    canvas.scale(scale, scale)

    // Logical black playfield
    paint.color = Color.BLACK
    canvas.drawRect(0f, 0f, BrickBreakerSpecViewConsts.FIELD_W, BrickBreakerSpecViewConsts.FIELD_H, paint)

    // Floor line y=410
    paint.color = Color.parseColor("#44475a")
    paint.strokeWidth = 2f
    canvas.drawLine(0f, BrickBreakerSpecViewConsts.FLOOR_Y, BrickBreakerSpecViewConsts.FIELD_W, BrickBreakerSpecViewConsts.FLOOR_Y, paint)

    // Bricks
    for (brick in bricks) {
        if (!brick.alive) continue
        paint.color = brick.color
        canvas.drawRoundRect(brick.rect, 3f, 3f, paint)
    }

    // Paddle (#50fa7b)
    paint.color = Color.parseColor("#50fa7b")
    canvas.drawRoundRect(
        paddleX,
        BrickBreakerSpecViewConsts.PADDLE_Y,
        paddleX + paddleW,
        BrickBreakerSpecViewConsts.PADDLE_Y + BrickBreakerSpecViewConsts.PADDLE_H,
        4f,
        4f,
        paint
    )

    // Ball (#ff5555)
    paint.color = Color.parseColor("#ff5555")
    canvas.drawCircle(ballX, ballY, BrickBreakerSpecViewConsts.BALL_RADIUS, paint)

    // Particles
    for (p in particles) {
        val alpha = ((p.life / p.maxLife).coerceIn(0f, 1f) * 255).toInt()
        paint.color = p.color
        paint.alpha = alpha
        canvas.drawCircle(p.x, p.y, p.radius, paint)
    }
    paint.alpha = 255

    // Floating +points
    for (ft in floatingTexts) {
        val alpha = ((ft.life / ft.maxLife).coerceIn(0f, 1f) * 255).toInt()
        floatingPaint.color = ft.color
        floatingPaint.alpha = alpha
        canvas.drawText(ft.text, ft.x, ft.y, floatingPaint)
    }
    floatingPaint.alpha = 255

    // HUD
    textPaint.color = Color.WHITE
    textPaint.textAlign = Paint.Align.LEFT
    canvas.drawText("Score: $score  Lv: $level", 14f, 26f, textPaint)
    textPaint.textAlign = Paint.Align.RIGHT
    canvas.drawText("Lives: $lives", BrickBreakerSpecViewConsts.FIELD_W - 14f, 26f, textPaint)

    if (gameOver) {
        paint.color = Color.argb(170, 0, 0, 0)
        canvas.drawRect(0f, 0f, BrickBreakerSpecViewConsts.FIELD_W, BrickBreakerSpecViewConsts.FIELD_H, paint)
        overlayPaint.color = Color.parseColor("#ff5555")
        canvas.drawText("GAME OVER", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H / 2f - 10f, overlayPaint)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Tap Launch to restart", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H / 2f + 24f, textPaint)
    } else if (ballGlued) {
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = Color.parseColor("#8be9fd")
        canvas.drawText("Tap field or Launch to serve", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H - 16f, textPaint)
    }

    canvas.restore()
}
