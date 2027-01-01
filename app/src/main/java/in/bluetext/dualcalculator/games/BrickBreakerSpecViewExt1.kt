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

internal fun BrickBreakerSpecView.initView() {
    orientation = VERTICAL
    setBackgroundColor(Color.parseColor("#111318"))

    initToneGenerator()

    fieldView = GameFieldView(context)
    addView(fieldView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

    buildLevel(resetAll = true)
}

internal fun BrickBreakerSpecView.initToneGenerator() {
    toneGenerator = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: RuntimeException) {
        null
    }
}

internal fun BrickBreakerSpecView.playTone(tone: Int, durationMs: Int = 55) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: RuntimeException) {
        // Ignore audio errors on headless/restricted devices
    }
}

internal fun BrickBreakerSpecView.ballSpeed(level: Int, hits: Int): Float {
    return min(480, 240 + (level - 1) * 30 + hits * 2).toFloat()
}

internal fun BrickBreakerSpecView.resetBallOnPaddle() {
    ballGlued = true
    ballVx = 0f
    ballVy = 0f
    ballX = paddleX + paddleW / 2f
    ballY = BrickBreakerSpecViewConsts.PADDLE_Y - BrickBreakerSpecViewConsts.BALL_RADIUS - 1f
}

internal fun BrickBreakerSpecView.launchBall() {
    if (!ballGlued || gameOver) return
    ballGlued = false
    val speed = ballSpeed(level, hits)
    val angleDeg = Random.nextDouble(-25.0, 25.0)
    val rad = angleDeg * PI / 180.0
    ballVx = (speed * sin(rad)).toFloat()
    ballVy = (-speed * cos(rad)).toFloat()
    playTone(ToneGenerator.TONE_PROP_ACK, 55)
    fieldView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
}
