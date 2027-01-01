package `in`.bluetext.dualcalculator.games
import android.graphics.Color
import android.graphics.RectF
import android.media.ToneGenerator
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView.*

internal fun BrickBreakerSpecView.update(dt: Float) {
    if (comboTimer > 0f) {
        comboTimer -= dt
        resetCombo()
    }
    if (shakeTimer > 0f) {
        shakeTimer = max(0f, shakeTimer - dt)
        if (shakeTimer == 0f) shakeMagnitude = 0f
        shakePhase += dt * 54f
    }

    // Update particles & floating texts even during hitstop
    for (i in particles.indices) {
        val p = particles[i]
        if (!p.active) continue
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vy += 260f * dt
        p.life -= dt
        if (p.life <= 0f) p.active = false
    }

    var textIndex = floatingTexts.lastIndex
    while (textIndex >= 0) {
        val ft = floatingTexts[textIndex]
        ft.y -= 36f * dt
        ft.life -= dt
        if (ft.life <= 0f) floatingTexts.removeAt(textIndex)
        textIndex--
    }

    if (gameOver) return

    if (hitstopTimer > 0f) {
        hitstopTimer = max(0f, hitstopTimer - dt)
        return
    }

    // Wide paddle countdown
    if (widePaddleTimer > 0f) {
        widePaddleTimer -= dt
        if (widePaddleTimer <= 0f) {
            widePaddleTimer = 0f
            val center = paddleX + paddleW / 2f
            paddleW = BrickBreakerSpecViewConsts.PADDLE_W_NORMAL
            paddleX = (center - paddleW / 2f).coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
        }
    }

    // Paddle hold movement
    var moveDir = 0f
    if (holdLeft) moveDir -= 1f
    if (holdRight) moveDir += 1f
    if (moveDir != 0f) {
        paddleX = (paddleX + moveDir * BrickBreakerSpecViewConsts.PADDLE_SPEED * dt).coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
    }

    if (ballGlued) {
        ballX = paddleX + paddleW / 2f
        ballY = BrickBreakerSpecViewConsts.PADDLE_Y - BrickBreakerSpecViewConsts.BALL_RADIUS - 1f
        return
    }

    // Move ball
    ballX += ballVx * dt
    ballY += ballVy * dt

    // Wall collisions
    if (ballX - BrickBreakerSpecViewConsts.BALL_RADIUS < 0f) {
        ballX = BrickBreakerSpecViewConsts.BALL_RADIUS
        ballVx = abs(ballVx)
        playTone(ToneGenerator.TONE_PROP_BEEP, 25)
    } else if (ballX + BrickBreakerSpecViewConsts.BALL_RADIUS > BrickBreakerSpecViewConsts.FIELD_W) {
        ballX = BrickBreakerSpecViewConsts.FIELD_W - BrickBreakerSpecViewConsts.BALL_RADIUS
        ballVx = -abs(ballVx)
        playTone(ToneGenerator.TONE_PROP_BEEP, 25)
    }

    if (ballY - BrickBreakerSpecViewConsts.BALL_RADIUS < 0f) {
        ballY = BrickBreakerSpecViewConsts.BALL_RADIUS
        ballVy = abs(ballVy)
        playTone(ToneGenerator.TONE_PROP_BEEP, 25)
    }

    // Paddle collision
    if (
        ballVy > 0f &&
        ballY + BrickBreakerSpecViewConsts.BALL_RADIUS >= BrickBreakerSpecViewConsts.PADDLE_Y &&
        ballY - BrickBreakerSpecViewConsts.BALL_RADIUS <= BrickBreakerSpecViewConsts.PADDLE_Y + BrickBreakerSpecViewConsts.PADDLE_H &&
        ballX + BrickBreakerSpecViewConsts.BALL_RADIUS >= paddleX &&
        ballX - BrickBreakerSpecViewConsts.BALL_RADIUS <= paddleX + paddleW
    ) {
        paddleBounce()
    }

    // Brick collisions
    ballRect.set(
        ballX - BrickBreakerSpecViewConsts.BALL_RADIUS,
        ballY - BrickBreakerSpecViewConsts.BALL_RADIUS,
        ballX + BrickBreakerSpecViewConsts.BALL_RADIUS,
        ballY + BrickBreakerSpecViewConsts.BALL_RADIUS
    )
    for (i in bricks.indices) {
        val brick = bricks[i]
        if (!brick.alive) continue
        if (RectF.intersects(ballRect, brick.rect)) {
            // Reflect along smallest penetration axis
            val overlapLeft = ballRect.right - brick.rect.left
            val overlapRight = brick.rect.right - ballRect.left
            val overlapTop = ballRect.bottom - brick.rect.top
            val overlapBottom = brick.rect.bottom - ballRect.top
            val minOverlapX = min(overlapLeft, overlapRight)
            val minOverlapY = min(overlapTop, overlapBottom)
            if (minOverlapX < minOverlapY) {
                ballVx = -ballVx
            } else {
                ballVy = -ballVy
            }

            // Re-normalize speed to ballSpeed(level, hits)
            val speed = ballSpeed(level, hits)
            val curMag = kotlin.math.hypot(ballVx.toDouble(), ballVy.toDouble()).toFloat()
            if (curMag > 0.001f) {
                ballVx = ballVx / curMag * speed
                ballVy = ballVy / curMag * speed
            }

            hitBrick(brick)
            break
        }
    }

    // Level clear check
    if (aliveBricks == 0) {
        if (session != null) {
            gameOver = true
            runComplete = level >= 30
            settleStage(true)
            return
        }
        if (level >= 30) {
            gameOver = true
            runComplete = true
            bestRun = max(bestRun, score)
            resultLabel = "30 stages · best $bestRun · tap Launch to replay"
            if (!resultSubmitted) {
                resultSubmitted = true
                settleStage(true)
            }
            playTone(ToneGenerator.TONE_CDMA_CONFIRM, 240)
            updateBoosterButtons()
            return
        }
        level++
        hits = 0
        combo = 0
        comboTimer = 0f
        playTone(ToneGenerator.TONE_CDMA_CONFIRM, 140)
        spawnFloatingText("LEVEL $level", BrickBreakerSpecViewConsts.FIELD_W / 2f, BrickBreakerSpecViewConsts.FIELD_H / 2f, Color.parseColor("#8be9fd"))
        buildLevel(resetAll = false)
        return
    }

    // Floor miss
    if (ballY - BrickBreakerSpecViewConsts.BALL_RADIUS > BrickBreakerSpecViewConsts.FLOOR_Y) {
        lives--
        triggerShake(7f, 0.2f)
        playTone(ToneGenerator.TONE_SUP_ERROR, 160)
        updateBoosterButtons()
        if (lives <= 0) {
            gameOver = true
            bestRun = max(bestRun, score)
            resultLabel = "Best $bestRun · tap Launch to replay"
            if (!resultSubmitted) {
                resultSubmitted = true
                settleStage(false)
            }
        } else {
            resetBallOnPaddle()
        }
    }
}
