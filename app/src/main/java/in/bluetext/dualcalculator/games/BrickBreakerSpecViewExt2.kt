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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView.*

internal fun BrickBreakerSpecView.activateWidePaddle() {
    if (gameOver || widePaddleRemaining <= 0) return
    widePaddleRemaining--
    widePaddleTimer = 15f
    val center = paddleX + paddleW / 2f
    paddleW = BrickBreakerSpecViewConsts.PADDLE_W_WIDE
    paddleX = (center - paddleW / 2f).coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
    playTone(ToneGenerator.TONE_PROP_ACK, 80)
    spawnFloatingText("WIDE!", paddleX + paddleW / 2f, BrickBreakerSpecViewConsts.PADDLE_Y - 16f, Color.parseColor("#50fa7b"))
    updateBoosterButtons()
}

internal fun BrickBreakerSpecView.activateExtraLife() {
    if (gameOver || extraLifeRemaining <= 0 || lives >= BrickBreakerSpecViewConsts.MAX_LIVES) return
    extraLifeRemaining--
    lives = min(BrickBreakerSpecViewConsts.MAX_LIVES, lives + 1)
    playTone(ToneGenerator.TONE_PROP_ACK, 80)
    spawnFloatingText("+1 LIFE", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H / 2f, Color.parseColor("#ff79c6"))
    updateBoosterButtons()
}

internal fun BrickBreakerSpecView.updateBoosterButtons() {
    widePaddleBtn.text = "Wide Paddle ($widePaddleRemaining)"
    widePaddleBtn.isEnabled = !gameOver && widePaddleRemaining > 0
    extraLifeBtn.text = "Extra Life ($extraLifeRemaining)"
    extraLifeBtn.isEnabled = !gameOver && extraLifeRemaining > 0 && lives < BrickBreakerSpecViewConsts.MAX_LIVES
}

internal fun BrickBreakerSpecView.paddleBounce() {
    val paddleCenter = paddleX + paddleW / 2f
    val rel = ((ballX - paddleCenter) / (paddleW / 2f)).coerceIn(-1f, 1f)
    val angleRad = rel * (BrickBreakerSpecViewConsts.MAX_BOUNCE_DEG * PI / 180.0)
    val speed = ballSpeed(level, hits)
    ballVx = (speed * sin(angleRad)).toFloat()
    ballVy = (-speed * cos(angleRad)).toFloat()
    ballY = BrickBreakerSpecViewConsts.PADDLE_Y - BrickBreakerSpecViewConsts.BALL_RADIUS - 0.5f
    playTone(ToneGenerator.TONE_PROP_BEEP2, 35)
    spawnParticles(ballX, BrickBreakerSpecViewConsts.PADDLE_Y, Color.parseColor("#50fa7b"), 6)
}

internal fun BrickBreakerSpecView.spawnParticles(x: Float, y: Float, color: Int, count: Int) {
    repeat(count) {
        val angle = Random.nextDouble(0.0, 2.0 * PI)
        val speed = Random.nextFloat() * 140f + 40f
        val maxLife = Random.nextFloat() * 0.35f + 0.2f
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                life = maxLife,
                maxLife = maxLife,
                color = color,
                radius = Random.nextFloat() * 2.5f + 1.5f
            )
        )
    }
}

internal fun BrickBreakerSpecView.spawnFloatingText(text: String, x: Float, y: Float, color: Int) {
    floatingTexts.add(FloatingText(text, x, y, 0.7f, 0.7f, color))
}

internal fun BrickBreakerSpecView.triggerShake(magnitude: Float, duration: Float) {
    shakeMagnitude = max(shakeMagnitude, magnitude)
    shakeTimer = max(shakeTimer, duration)
}
