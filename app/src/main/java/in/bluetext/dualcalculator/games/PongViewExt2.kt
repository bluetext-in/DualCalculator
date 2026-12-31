package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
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
import `in`.bluetext.dualcalculator.games.PongView.*

internal fun PongView.pongcanvasview_resetBall(view: PongCanvasView, serveTowardPlayer: Boolean) = with(view) {
    if (width <= 0 || height <= 0) return@with
    ballX = width / 2f
    ballY = height / 2f
    trailX.fill(ballX)
    trailY.fill(ballY)
    rally = 0
    lastTop = topPaddleX
    lastBottom = bottomPaddleX
    topSquash = 0f
    bottomSquash = 0f
    currentSpeed = baseSpeed
    val angleDeg = Random.nextFloat() * 56f - 28f
    val angleRad = angleDeg * (PI / 180.0)
    val directionY = if (serveTowardPlayer) 1f else -1f
    ballVx = (currentSpeed * sin(angleRad)).toFloat()
    ballVy = (currentSpeed * cos(angleRad) * directionY).toFloat()
}

internal fun PongView.pongcanvasview_stepPhysics(view: PongCanvasView) = with(view) {
    if (!initialized || gameOver || width <= 0 || height <= 0) return@with

    // Move AI paddle smoothly toward ball
    if (vsAi) {
        val targetX = (ballX - paddleWidth / 2f).coerceIn(0f, width - paddleWidth)
        val aiMaxStep = baseSpeed * (0.38f + difficulty * 0.25f + rival * 0.05f) *
            if (ballVy < 0f) 1f else 0.48f
        val delta = targetX - topPaddleX
        topPaddleX += delta.coerceIn(-aiMaxStep, aiMaxStep)
    }

    trailX[trailHead] = ballX
    trailY[trailHead] = ballY
    trailHead = (trailHead + 1) % trailX.size
    topSquash *= 0.78f
    bottomSquash *= 0.78f
    ballX += ballVx
    ballY += ballVy

    // Left / right wall bounce
    if (ballX - ballRadius <= 0f) {
        ballX = ballRadius
        ballVx = abs(ballVx)
        playTone(ToneGenerator.TONE_PROP_BEEP, 25)
    } else if (ballX + ballRadius >= width) {
        ballX = width - ballRadius
        ballVx = -abs(ballVx)
        playTone(ToneGenerator.TONE_PROP_BEEP, 25)
    }

    updatePaddleRects()

    // Bottom paddle collision (player)
    if (ballVy > 0f &&
        ballY + ballRadius >= bottomPaddleRect.top &&
        ballY - ballRadius <= bottomPaddleRect.bottom &&
        ballX + ballRadius >= bottomPaddleRect.left &&
        ballX - ballRadius <= bottomPaddleRect.right
    ) {
        ballY = bottomPaddleRect.top - ballRadius
        reflectOffPaddle(bottomPaddleRect, bounceUp = true)
        playTone(ToneGenerator.TONE_PROP_BEEP2, 35)
    }

    // Top paddle collision (AI or P2)
    if (ballVy < 0f &&
        ballY - ballRadius <= topPaddleRect.bottom &&
        ballY + ballRadius >= topPaddleRect.top &&
        ballX + ballRadius >= topPaddleRect.left &&
        ballX - ballRadius <= topPaddleRect.right
    ) {
        ballY = topPaddleRect.bottom + ballRadius
        reflectOffPaddle(topPaddleRect, bounceUp = false)
        playTone(ToneGenerator.TONE_PROP_BEEP, 35)
    }

    // Check scoring
    lastTop = topPaddleX
    lastBottom = bottomPaddleX
    if (ballY - ballRadius > height) {
        handlePointScored(scoredByPlayer = false)
        return@with
    } else if (ballY + ballRadius < 0f) {
        handlePointScored(scoredByPlayer = true)
        return@with
    }

    invalidate()
}

internal fun PongView.pongcanvasview_reflectOffPaddle(view: PongCanvasView, paddle: RectF, bounceUp: Boolean) = with(view) {
    currentSpeed = min(maxSpeed, currentSpeed * 1.07f)
    val hitRatio = ((ballX - paddle.centerX()) / (paddleWidth / 2f)).coerceIn(-1f, 1f)
    val maxAngleRad = 60.0 * (PI / 180.0)
    rally++
    if (bounceUp) bottomSquash = 0.36f else topSquash = 0.36f
    val motion = if (bounceUp) bottomPaddleX - lastBottom else topPaddleX - lastTop
    val spin = (motion / baseSpeed).coerceIn(-2f, 2f) * 0.16f
    val angle = (hitRatio + spin).coerceIn(-1f, 1f) * maxAngleRad
    val dirY = if (bounceUp) -1f else 1f
    ballVx = (currentSpeed * sin(angle)).toFloat()
    ballVy = (currentSpeed * cos(angle) * dirY).toFloat()
}

internal fun PongView.pongcanvasview_updatePaddleRects(view: PongCanvasView) = with(view) {
    topPaddleRect.set(
        topPaddleX,
        paddleMargin,
        topPaddleX + paddleWidth,
        paddleMargin + paddleHeight
    )
    bottomPaddleRect.set(
        bottomPaddleX,
        height - paddleMargin - paddleHeight,
        bottomPaddleX + paddleWidth,
        height - paddleMargin
    )
}

internal fun PongView.pongcanvasview_movePaddle(view: PongCanvasView, touchX: Float, isBottom: Boolean) = with(view) {
    val clampedX = (touchX - paddleWidth / 2f).coerceIn(0f, max(0f, width - paddleWidth))
    if (isBottom) {
        bottomPaddleX = clampedX
    } else if (!vsAi) {
        topPaddleX = clampedX
    }
    invalidate()
}
