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

internal fun BrickBreakerSpecView.initView() {
    orientation = VERTICAL
    setBackgroundColor(Color.parseColor("#111318"))

    initToneGenerator()
    buildLevel(resetAll = true)

    fieldView = GameFieldView(context)
    addView(
        fieldView,
        LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    )

    val boosterRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(4), dp(8), dp(2))
    }

    widePaddleBtn = Button(context).apply {
        text = "Wide Paddle (1)"
        textSize = 11f
        isAllCaps = false
        setOnClickListener { activateWidePaddle() }
    }
    extraLifeBtn = Button(context).apply {
        text = "Extra Life (1)"
        textSize = 11f
        isAllCaps = false
        setOnClickListener { activateExtraLife() }
    }

    boosterRow.addView(widePaddleBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    boosterRow.addView(extraLifeBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    addView(boosterRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    val controlRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(2), dp(8), dp(8))
    }

    val leftBtn = createHoldButton("Left") { pressed -> holdLeft = pressed }
    val launchBtn = Button(context).apply {
        text = "Launch"
        textSize = 13f
        isAllCaps = false
        setOnClickListener {
            if (gameOver) {
                buildLevel(resetAll = true)
            } else {
                launchBall()
            }
        }
    }
    val rightBtn = createHoldButton("Right") { pressed -> holdRight = pressed }

    controlRow.addView(leftBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    controlRow.addView(launchBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    controlRow.addView(rightBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    addView(controlRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    updateBoosterButtons()
}

@SuppressLint("ClickableViewAccessibility")
internal fun BrickBreakerSpecView.createHoldButton(label: String, onHold: (Boolean) -> Unit): Button {
    return Button(context).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    onHold(true)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    onHold(false)
                    true
                }
                else -> false
            }
        }
    }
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

internal fun BrickBreakerSpecView.buildLevel(resetAll: Boolean) {
    if (resetAll) {
        score = 0
        level = 1
        lives = 3
        hits = 0
        gameOver = false
        widePaddleRemaining = 2
        extraLifeRemaining = 2
        widePaddleTimer = 0f
        paddleW = BrickBreakerSpecViewConsts.PADDLE_W_NORMAL
        particles.clear()
        floatingTexts.clear()
        updateBoosterButtons()
    }

    bricks.clear()
    for (r in 0 until BrickBreakerSpecViewConsts.ROWS) {
        val color = BrickBreakerSpecViewConsts.ROW_COLORS[r % BrickBreakerSpecViewConsts.ROW_COLORS.size]
        val y = BrickBreakerSpecViewConsts.BRICK_OFFSET_Y + r * (BrickBreakerSpecViewConsts.BRICK_H + BrickBreakerSpecViewConsts.BRICK_GAP)
        for (c in 0 until BrickBreakerSpecViewConsts.COLS) {
            val x = BrickBreakerSpecViewConsts.BRICK_OFFSET_X + c * (BrickBreakerSpecViewConsts.BRICK_W + BrickBreakerSpecViewConsts.BRICK_GAP)
            bricks.add(Brick(RectF(x, y, x + BrickBreakerSpecViewConsts.BRICK_W, y + BrickBreakerSpecViewConsts.BRICK_H), color, true))
        }
    }

    paddleX = (BrickBreakerSpecViewConsts.FIELD_W - paddleW) / 2f
    resetBallOnPaddle()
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
    playTone(ToneGenerator.TONE_PROP_BEEP, 45)
}
