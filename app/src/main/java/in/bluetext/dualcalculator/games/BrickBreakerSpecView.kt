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

@SuppressLint("ViewConstructor")
class BrickBreakerSpecView(
    context: Context,
    private val gameKey: String = "brick_breaker",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class Brick(
        val rect: RectF,
        val color: Int,
        var alive: Boolean = true
    )

    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        val maxLife: Float,
        val color: Int,
        val radius: Float
    )

    data class FloatingText(
        val text: String,
        var x: Float,
        var y: Float,
        var life: Float,
        val maxLife: Float,
        val color: Int
    )

    companion object {
        const val FIELD_W = 600f
        const val FIELD_H = 450f

        const val ROWS = 5
        const val COLS = 8
        const val BRICK_W = 60f
        const val BRICK_H = 15f
        const val BRICK_GAP = 8f
        const val BRICK_OFFSET_X = 35f
        const val BRICK_OFFSET_Y = 50f

        const val PADDLE_Y = 390f
        const val PADDLE_W_NORMAL = 90f
        const val PADDLE_W_WIDE = 140f
        const val PADDLE_H = 12f
        const val PADDLE_SPEED = 420f

        const val BALL_RADIUS = 6f
        const val FLOOR_Y = 410f
        const val MAX_LIVES = 9
        const val MAX_BOUNCE_DEG = 60.0

        private const val FRAME_MS = 16L
        private const val DT = 0.016f
        private val ROW_COLORS = intArrayOf(
            Color.parseColor("#ff5555"), // red
            Color.parseColor("#ffb86c"), // orange
            Color.parseColor("#f1fa8c"), // yellow
            Color.parseColor("#50fa7b"), // green
            Color.parseColor("#8be9fd")  // cyan
        )
    }

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null

    private var score = 0
    private var level = 1
    private var lives = 3
    private var hits = 0
    private var gameOver = false
    private var widePaddleRemaining = 0
    private var extraLifeRemaining = 0
    private var widePaddleTimer = 0f

    private var paddleX = (FIELD_W - PADDLE_W_NORMAL) / 2f
    private var paddleW = PADDLE_W_NORMAL

    private var ballX = FIELD_W / 2f
    private var ballY = PADDLE_Y - BALL_RADIUS
    private var ballVx = 0f
    private var ballVy = 0f
    private var ballGlued = true

    private var holdLeft = false
    private var holdRight = false

    private var hitstopTimer = 0f
    private var shakeTimer = 0f
    private var shakeMagnitude = 0f

    private val bricks = mutableListOf<Brick>()
    private val particles = mutableListOf<Particle>()
    private val floatingTexts = mutableListOf<FloatingText>()

    private val fieldView: GameFieldView
    private val widePaddleBtn: Button
    private val extraLifeBtn: Button

    private val loopRunnable = object : Runnable {
        override fun run() {
            update(DT)
            fieldView.invalidate()
            if (isAttachedToWindow) {
                handler.postDelayed(this, FRAME_MS)
            }
        }
    }

    init {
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
    private fun createHoldButton(label: String, onHold: (Boolean) -> Unit): Button {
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

    private fun initToneGenerator() {
        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun playTone(tone: Int, durationMs: Int = 55) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: RuntimeException) {
            // Ignore audio errors on headless/restricted devices
        }
    }

    private fun ballSpeed(level: Int, hits: Int): Float {
        return min(480, 240 + (level - 1) * 30 + hits * 2).toFloat()
    }

    private fun brickPoints(): Int = 10 * level

    private fun buildLevel(resetAll: Boolean) {
        if (resetAll) {
            score = 0
            level = 1
            lives = 3
            hits = 0
            gameOver = false
            widePaddleRemaining = 2
            extraLifeRemaining = 2
            widePaddleTimer = 0f
            paddleW = PADDLE_W_NORMAL
            particles.clear()
            floatingTexts.clear()
            updateBoosterButtons()
        }

        bricks.clear()
        for (r in 0 until ROWS) {
            val color = ROW_COLORS[r % ROW_COLORS.size]
            val y = BRICK_OFFSET_Y + r * (BRICK_H + BRICK_GAP)
            for (c in 0 until COLS) {
                val x = BRICK_OFFSET_X + c * (BRICK_W + BRICK_GAP)
                bricks.add(Brick(RectF(x, y, x + BRICK_W, y + BRICK_H), color, true))
            }
        }

        paddleX = (FIELD_W - paddleW) / 2f
        resetBallOnPaddle()
    }

    private fun resetBallOnPaddle() {
        ballGlued = true
        ballVx = 0f
        ballVy = 0f
        ballX = paddleX + paddleW / 2f
        ballY = PADDLE_Y - BALL_RADIUS - 1f
    }

    private fun launchBall() {
        if (!ballGlued || gameOver) return
        ballGlued = false
        val speed = ballSpeed(level, hits)
        val angleDeg = Random.nextDouble(-25.0, 25.0)
        val rad = angleDeg * PI / 180.0
        ballVx = (speed * sin(rad)).toFloat()
        ballVy = (-speed * cos(rad)).toFloat()
        playTone(ToneGenerator.TONE_PROP_BEEP, 45)
    }

    private fun activateWidePaddle() {
        if (gameOver || widePaddleRemaining <= 0) return
        widePaddleRemaining--
        widePaddleTimer = 15f
        val center = paddleX + paddleW / 2f
        paddleW = PADDLE_W_WIDE
        paddleX = (center - paddleW / 2f).coerceIn(0f, FIELD_W - paddleW)
        playTone(ToneGenerator.TONE_PROP_ACK, 80)
        spawnFloatingText("WIDE!", paddleX + paddleW / 2f, PADDLE_Y - 16f, Color.parseColor("#50fa7b"))
        updateBoosterButtons()
    }

    private fun activateExtraLife() {
        if (gameOver || extraLifeRemaining <= 0 || lives >= MAX_LIVES) return
        extraLifeRemaining--
        lives = min(MAX_LIVES, lives + 1)
        playTone(ToneGenerator.TONE_PROP_ACK, 80)
        spawnFloatingText("+1 LIFE", FIELD_W / 2f, FIELD_H / 2f, Color.parseColor("#ff79c6"))
        updateBoosterButtons()
    }

    private fun updateBoosterButtons() {
        widePaddleBtn.text = "Wide Paddle ($widePaddleRemaining)"
        widePaddleBtn.isEnabled = !gameOver && widePaddleRemaining > 0
        extraLifeBtn.text = "Extra Life ($extraLifeRemaining)"
        extraLifeBtn.isEnabled = !gameOver && extraLifeRemaining > 0 && lives < MAX_LIVES
    }

    private fun paddleBounce() {
        val paddleCenter = paddleX + paddleW / 2f
        val rel = ((ballX - paddleCenter) / (paddleW / 2f)).coerceIn(-1f, 1f)
        val angleRad = rel * (MAX_BOUNCE_DEG * PI / 180.0)
        val speed = ballSpeed(level, hits)
        ballVx = (speed * sin(angleRad)).toFloat()
        ballVy = (-speed * cos(angleRad)).toFloat()
        ballY = PADDLE_Y - BALL_RADIUS - 0.5f
        playTone(ToneGenerator.TONE_PROP_BEEP2, 35)
        spawnParticles(ballX, PADDLE_Y, Color.parseColor("#50fa7b"), 6)
    }

    private fun spawnParticles(x: Float, y: Float, color: Int, count: Int) {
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

    private fun spawnFloatingText(text: String, x: Float, y: Float, color: Int) {
        floatingTexts.add(FloatingText(text, x, y, 0.7f, 0.7f, color))
    }

    private fun triggerShake(magnitude: Float, duration: Float) {
        shakeMagnitude = max(shakeMagnitude, magnitude)
        shakeTimer = max(shakeTimer, duration)
    }

    private fun update(dt: Float) {
        if (shakeTimer > 0f) {
            shakeTimer = max(0f, shakeTimer - dt)
            if (shakeTimer == 0f) shakeMagnitude = 0f
        }

        // Update particles & floating texts even during hitstop
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 260f * dt
            p.life -= dt
            if (p.life <= 0f) pIt.remove()
        }

        val tIt = floatingTexts.iterator()
        while (tIt.hasNext()) {
            val ft = tIt.next()
            ft.y -= 36f * dt
            ft.life -= dt
            if (ft.life <= 0f) tIt.remove()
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
                paddleW = PADDLE_W_NORMAL
                paddleX = (center - paddleW / 2f).coerceIn(0f, FIELD_W - paddleW)
            }
        }

        // Paddle hold movement
        var moveDir = 0f
        if (holdLeft) moveDir -= 1f
        if (holdRight) moveDir += 1f
        if (moveDir != 0f) {
            paddleX = (paddleX + moveDir * PADDLE_SPEED * dt).coerceIn(0f, FIELD_W - paddleW)
        }

        if (ballGlued) {
            ballX = paddleX + paddleW / 2f
            ballY = PADDLE_Y - BALL_RADIUS - 1f
            return
        }

        // Move ball
        ballX += ballVx * dt
        ballY += ballVy * dt

        // Wall collisions
        if (ballX - BALL_RADIUS < 0f) {
            ballX = BALL_RADIUS
            ballVx = abs(ballVx)
            playTone(ToneGenerator.TONE_PROP_BEEP, 25)
        } else if (ballX + BALL_RADIUS > FIELD_W) {
            ballX = FIELD_W - BALL_RADIUS
            ballVx = -abs(ballVx)
            playTone(ToneGenerator.TONE_PROP_BEEP, 25)
        }

        if (ballY - BALL_RADIUS < 0f) {
            ballY = BALL_RADIUS
            ballVy = abs(ballVy)
            playTone(ToneGenerator.TONE_PROP_BEEP, 25)
        }

        // Paddle collision
        if (
            ballVy > 0f &&
            ballY + BALL_RADIUS >= PADDLE_Y &&
            ballY - BALL_RADIUS <= PADDLE_Y + PADDLE_H &&
            ballX + BALL_RADIUS >= paddleX &&
            ballX - BALL_RADIUS <= paddleX + paddleW
        ) {
            paddleBounce()
        }

        // Brick collisions
        val ballRect = RectF(
            ballX - BALL_RADIUS,
            ballY - BALL_RADIUS,
            ballX + BALL_RADIUS,
            ballY + BALL_RADIUS
        )
        for (brick in bricks) {
            if (!brick.alive) continue
            if (RectF.intersects(ballRect, brick.rect)) {
                brick.alive = false
                hits++
                val pts = brickPoints()
                score += pts
                onScore(gameKey, score)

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

                hitstopTimer = 0.03f
                triggerShake(4.5f, 0.12f)
                spawnParticles(brick.rect.centerX(), brick.rect.centerY(), brick.color, 12)
                spawnFloatingText("+$pts", brick.rect.centerX(), brick.rect.centerY(), brick.color)
                playTone(ToneGenerator.TONE_SUP_PIP, 40)
                break
            }
        }

        // Level clear check
        if (bricks.none { it.alive }) {
            level++
            hits = 0
            playTone(ToneGenerator.TONE_CDMA_CONFIRM, 140)
            spawnFloatingText("LEVEL $level", FIELD_W / 2f, FIELD_H / 2f, Color.parseColor("#8be9fd"))
            buildLevel(resetAll = false)
            return
        }

        // Floor miss
        if (ballY - BALL_RADIUS > FLOOR_Y) {
            lives--
            triggerShake(7f, 0.2f)
            playTone(ToneGenerator.TONE_SUP_ERROR, 160)
            updateBoosterButtons()
            if (lives <= 0) {
                gameOver = true
                onScore(gameKey, score)
            } else {
                resetBallOnPaddle()
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(loopRunnable)
        handler.post(loopRunnable)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(loopRunnable)
        super.onDetachedFromWindow()
    }

    fun release() {
        handler.removeCallbacks(loopRunnable)
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
        }
        toneGenerator = null
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private inner class GameFieldView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
        }
        private val floatingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 16f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        private var scale = 1f
        private var offsetX = 0f
        private var offsetY = 0f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(Color.parseColor("#0b0c10"))

            if (width <= 0 || height <= 0) return
            scale = min(width / FIELD_W, height / FIELD_H)
            offsetX = (width - FIELD_W * scale) / 2f
            offsetY = (height - FIELD_H * scale) / 2f

            val sx = if (shakeTimer > 0f) (Random.nextFloat() * 2f - 1f) * shakeMagnitude else 0f
            val sy = if (shakeTimer > 0f) (Random.nextFloat() * 2f - 1f) * shakeMagnitude else 0f

            canvas.save()
            canvas.translate(offsetX + sx * scale, offsetY + sy * scale)
            canvas.scale(scale, scale)

            // Logical black playfield
            paint.color = Color.BLACK
            canvas.drawRect(0f, 0f, FIELD_W, FIELD_H, paint)

            // Floor line y=410
            paint.color = Color.parseColor("#44475a")
            paint.strokeWidth = 2f
            canvas.drawLine(0f, FLOOR_Y, FIELD_W, FLOOR_Y, paint)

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
                PADDLE_Y,
                paddleX + paddleW,
                PADDLE_Y + PADDLE_H,
                4f,
                4f,
                paint
            )

            // Ball (#ff5555)
            paint.color = Color.parseColor("#ff5555")
            canvas.drawCircle(ballX, ballY, BALL_RADIUS, paint)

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
            canvas.drawText("Lives: $lives", FIELD_W - 14f, 26f, textPaint)

            if (gameOver) {
                paint.color = Color.argb(170, 0, 0, 0)
                canvas.drawRect(0f, 0f, FIELD_W, FIELD_H, paint)
                overlayPaint.color = Color.parseColor("#ff5555")
                canvas.drawText("GAME OVER", FIELD_W / 2f, FIELD_H / 2f - 10f, overlayPaint)
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("Tap Launch to restart", FIELD_W / 2f, FIELD_H / 2f + 24f, textPaint)
            } else if (ballGlued) {
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.color = Color.parseColor("#8be9fd")
                canvas.drawText("Tap field or Launch to serve", FIELD_W / 2f, FIELD_H - 16f, textPaint)
            }

            canvas.restore()
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (scale <= 0f) return false
            val logicalX = (event.x - offsetX) / scale
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    paddleX = (logicalX - paddleW / 2f).coerceIn(0f, FIELD_W - paddleW)
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                        if (gameOver) {
                            buildLevel(resetAll = true)
                        } else if (ballGlued) {
                            launchBall()
                        }
                    }
                    return true
                }
                else -> return super.onTouchEvent(event)
            }
        }
    }
}
