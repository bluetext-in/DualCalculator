package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class Pipe(
    var x: Float,
    val gapTop: Float,
    val gapHeight: Float,
    var scored: Boolean = false
)

data class Cloud(
    var x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float
)

class FlappySkyView(
    context: Context,
    private val gameKey: String = "flappy_sky",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private enum class GameState { READY, PLAYING, GAME_OVER }

    private val gameCanvas = FlappyCanvasView(context)

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }

    init {
        orientation = VERTICAL
        addView(
            gameCanvas,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Ignore audio failures on devices without tone support.
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        gameCanvas.stopLoop()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore release errors.
        }
        toneGenerator = null
    }

    private inner class FlappyCanvasView(context: Context) : View(context) {

        private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#86EFAC")
        }
        private val groundStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4ADE80")
        }
        private val dirtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6A77A")
        }
        private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
        }
        private val pipePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22C55E")
        }
        private val pipeDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16A34A")
        }
        private val pipeLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4ADE80")
        }
        private val pipeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14532D")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val birdBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FACC15")
        }
        private val birdBellyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF08A")
        }
        private val birdWingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAB308")
        }
        private val birdOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#713F12")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val birdBeakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F97316")
        }
        private val eyeWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        private val eyePupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
        }
        private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(6f, 0f, 3f, Color.argb(140, 15, 23, 42))
        }
        private val overlayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 15, 23, 42)
        }
        private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        private val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        private val pipes = mutableListOf<Pipe>()
        private val clouds = mutableListOf<Cloud>()
        private val tempRect = RectF()

        private var state = GameState.READY
        private var score = 0
        private var bestScore = 0
        private var birdX = 0f
        private var birdY = 0f
        private var birdVelocity = 0f
        private var birdRadius = 24f
        private var wingPhase = 0f
        private var groundOffset = 0f
        private var groundHeight = 80f
        private var pipeWidth = 100f
        private var pipeSpacing = 420f
        private var pipeSpeed = 5.5f
        private var gravity = 0.62f
        private var flapImpulse = -12.5f
        private var timeSeconds = 0f
        private var lastFrameNanos = 0L
        private var isRunning = false
        private var scoreReported = false

        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!isRunning) return
                val now = System.nanoTime()
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                }
                lastFrameNanos = now
                update(dt)
                invalidate()
                postOnAnimation(this)
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            startLoop()
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            stopLoop()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w <= 0 || h <= 0) return

            skyPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#38BDF8"),
                Color.parseColor("#BAE6FD"),
                Shader.TileMode.CLAMP
            )

            groundHeight = max(56f, h * 0.11f)
            birdRadius = (min(w, h) * 0.036f).coerceIn(18f, 34f)
            birdX = w * 0.28f
            pipeWidth = (w * 0.16f).coerceIn(76f, 130f)
            pipeSpacing = max(pipeWidth * 3.3f, w * 0.56f)
            pipeSpeed = (w * 0.38f).coerceIn(220f, 460f)
            gravity = (h * 1.45f).coerceIn(1100f, 2200f)
            flapImpulse = -(h * 0.52f).coerceIn(380f, 760f)

            scorePaint.textSize = (min(w, h) * 0.09f).coerceIn(40f, 84f)
            titlePaint.textSize = (min(w, h) * 0.068f).coerceIn(30f, 60f)
            subtitlePaint.textSize = (min(w, h) * 0.036f).coerceIn(18f, 34f)
            ctaPaint.textSize = (min(w, h) * 0.042f).coerceIn(22f, 40f)

            if (clouds.isEmpty()) {
                initClouds(w, h)
            }
            if (state == GameState.READY) {
                resetWorld()
            }
        }

        private fun initClouds(w: Int, h: Int) {
            clouds.clear()
            val playableH = h - groundHeight
            for (i in 0 until 5) {
                clouds.add(
                    Cloud(
                        x = (w * i / 5f) + Random.nextFloat() * 80f,
                        y = playableH * (0.12f + Random.nextFloat() * 0.42f),
                        radius = (min(w, h) * (0.045f + Random.nextFloat() * 0.035f)),
                        speed = 24f + Random.nextFloat() * 28f
                    )
                )
            }
        }

        private fun resetWorld() {
            val h = height.toFloat()
            val playableH = max(100f, h - groundHeight)
            birdY = playableH * 0.45f
            birdVelocity = 0f
            pipes.clear()
            score = 0
            scoreReported = false
            wingPhase = 0f
        }

        private fun startGame() {
            resetWorld()
            state = GameState.PLAYING
            birdVelocity = flapImpulse
            spawnPipe(width.toFloat() + pipeWidth * 0.5f)
            playTone(ToneGenerator.TONE_PROP_BEEP, 55)
        }

        private fun spawnPipe(startX: Float) {
            val playableH = max(120f, height - groundHeight)
            val gapHeight = (playableH * 0.27f).coerceIn(birdRadius * 6.0f, playableH * 0.42f)
            val minTop = playableH * 0.14f
            val maxTop = max(minTop + 10f, playableH - gapHeight - playableH * 0.14f)
            val gapTop = minTop + Random.nextFloat() * (maxTop - minTop)
            pipes.add(Pipe(x = startX, gapTop = gapTop, gapHeight = gapHeight))
        }

        fun startLoop() {
            if (isRunning) return
            isRunning = true
            lastFrameNanos = 0L
            postOnAnimation(frameRunnable)
        }

        fun stopLoop() {
            isRunning = false
            removeCallbacks(frameRunnable)
        }

        private fun update(dt: Float) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            timeSeconds += dt
            val playableH = h - groundHeight

            for (i in clouds.indices) {
                val c = clouds[i]
                c.x -= c.speed * dt
                if (c.x + c.radius * 2.6f < 0f) {
                    clouds[i] = Cloud(
                        x = w + c.radius * 1.8f + Random.nextFloat() * 60f,
                        y = playableH * (0.10f + Random.nextFloat() * 0.44f),
                        radius = c.radius,
                        speed = c.speed
                    )
                }
            }

            when (state) {
                GameState.READY -> {
                    wingPhase += dt * 7f
                    birdY = playableH * 0.45f + sin(timeSeconds * 3.5f) * (birdRadius * 0.45f)
                    groundOffset = (groundOffset + pipeSpeed * 0.4f * dt) % 48f
                }

                GameState.PLAYING -> {
                    wingPhase += dt * 15f
                    groundOffset = (groundOffset + pipeSpeed * dt) % 48f

                    birdVelocity += gravity * dt
                    birdY += birdVelocity * dt

                    if (birdY - birdRadius < 0f) {
                        birdY = birdRadius
                        birdVelocity = 0f
                    }

                    if (pipes.isEmpty() || (w - pipes.last().x) >= pipeSpacing) {
                        spawnPipe(w + pipeWidth * 0.25f)
                    }

                    val iterator = pipes.iterator()
                    while (iterator.hasNext()) {
                        val pipe = iterator.next()
                        pipe.x -= pipeSpeed * dt

                        if (!pipe.scored && pipe.x + pipeWidth < birdX - birdRadius * 0.2f) {
                            pipe.scored = true
                            score++
                            if (score > bestScore) bestScore = score
                            playTone(ToneGenerator.TONE_PROP_ACK, 70)
                        }

                        if (collidesWithPipe(pipe)) {
                            triggerGameOver()
                            return
                        }

                        if (pipe.x + pipeWidth < -24f) {
                            iterator.remove()
                        }
                    }

                    if (birdY + birdRadius >= playableH) {
                        birdY = playableH - birdRadius
                        triggerGameOver()
                    }
                }

                GameState.GAME_OVER -> {
                    if (birdY + birdRadius < playableH) {
                        birdVelocity += gravity * dt
                        birdY = min(playableH - birdRadius, birdY + birdVelocity * dt)
                    }
                }
            }
        }

        private fun collidesWithPipe(pipe: Pipe): Boolean {
            val hitPad = birdRadius * 0.18f
            val birdLeft = birdX - birdRadius + hitPad
            val birdRight = birdX + birdRadius - hitPad
            val birdTop = birdY - birdRadius + hitPad
            val birdBottom = birdY + birdRadius - hitPad

            val overlapsX = birdRight > pipe.x && birdLeft < pipe.x + pipeWidth
            if (!overlapsX) return false

            val hitsTop = birdTop < pipe.gapTop
            val hitsBottom = birdBottom > pipe.gapTop + pipe.gapHeight
            return hitsTop || hitsBottom
        }

        private fun triggerGameOver() {
            state = GameState.GAME_OVER
            if (score > bestScore) bestScore = score
            playTone(ToneGenerator.TONE_SUP_ERROR, 180)
            if (!scoreReported) {
                scoreReported = true
                onScore(gameKey, score)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                performClick()
                when (state) {
                    GameState.READY -> startGame()
                    GameState.PLAYING -> {
                        birdVelocity = flapImpulse
                        playTone(ToneGenerator.TONE_PROP_BEEP, 45)
                    }
                    GameState.GAME_OVER -> startGame()
                }
                return true
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean {
            return super.performClick()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val playableH = h - groundHeight

            // Sky gradient
            canvas.drawRect(0f, 0f, w, h, skyPaint)

            // Drifting clouds
            for (cloud in clouds) {
                drawCloud(canvas, cloud)
            }

            // Pipes
            for (pipe in pipes) {
                drawPipe(canvas, pipe, playableH)
            }

            // Ground
            canvas.drawRect(0f, playableH, w, playableH + groundHeight * 0.28f, groundPaint)
            var sx = -groundOffset
            while (sx < w + 48f) {
                canvas.drawRect(sx, playableH, sx + 24f, playableH + groundHeight * 0.28f, groundStripePaint)
                sx += 48f
            }
            canvas.drawRect(0f, playableH + groundHeight * 0.28f, w, h, dirtPaint)

            // Bird
            drawBird(canvas)

            // Score HUD during active play
            if (state == GameState.PLAYING) {
                canvas.drawText(score.toString(), w * 0.5f, h * 0.14f, scorePaint)
            }

            // Overlays
            if (state == GameState.READY) {
                drawOverlayCard(
                    canvas,
                    w,
                    h,
                    title = "Flappy Sky",
                    subtitle = "Tap anywhere to flap",
                    cta = "TAP TO START"
                )
            } else if (state == GameState.GAME_OVER) {
                drawOverlayCard(
                    canvas,
                    w,
                    h,
                    title = "Game Over",
                    subtitle = "Score: $score   Best: $bestScore",
                    cta = "TAP TO RETRY"
                )
            }
        }

        private fun drawCloud(canvas: Canvas, cloud: Cloud) {
            val r = cloud.radius
            canvas.drawCircle(cloud.x, cloud.y, r, cloudPaint)
            canvas.drawCircle(cloud.x + r * 0.9f, cloud.y - r * 0.25f, r * 1.1f, cloudPaint)
            canvas.drawCircle(cloud.x + r * 1.85f, cloud.y, r * 0.85f, cloudPaint)
        }

        private fun drawPipe(canvas: Canvas, pipe: Pipe, playableH: Float) {
            val capOverhang = pipeWidth * 0.12f
            val capHeight = (pipeWidth * 0.30f).coerceIn(22f, 38f)

            // Top pipe body
            if (pipe.gapTop > 0f) {
                val topBodyBottom = max(0f, pipe.gapTop - capHeight)
                canvas.drawRect(pipe.x, 0f, pipe.x + pipeWidth, topBodyBottom, pipePaint)
                canvas.drawRect(pipe.x + pipeWidth * 0.14f, 0f, pipe.x + pipeWidth * 0.28f, topBodyBottom, pipeLightPaint)
                canvas.drawRect(pipe.x + pipeWidth * 0.78f, 0f, pipe.x + pipeWidth, topBodyBottom, pipeDarkPaint)
                canvas.drawRect(pipe.x, 0f, pipe.x + pipeWidth, topBodyBottom, pipeBorderPaint)

                // Top pipe cap
                tempRect.set(
                    pipe.x - capOverhang,
                    topBodyBottom,
                    pipe.x + pipeWidth + capOverhang,
                    pipe.gapTop
                )
                canvas.drawRoundRect(tempRect, 8f, 8f, pipePaint)
                canvas.drawRoundRect(tempRect, 8f, 8f, pipeBorderPaint)
            }

            // Bottom pipe body
            val bottomStart = pipe.gapTop + pipe.gapHeight
            if (bottomStart < playableH) {
                val bottomCapEnd = min(playableH, bottomStart + capHeight)
                canvas.drawRect(pipe.x, bottomCapEnd, pipe.x + pipeWidth, playableH, pipePaint)
                canvas.drawRect(pipe.x + pipeWidth * 0.14f, bottomCapEnd, pipe.x + pipeWidth * 0.28f, playableH, pipeLightPaint)
                canvas.drawRect(pipe.x + pipeWidth * 0.78f, bottomCapEnd, pipe.x + pipeWidth, playableH, pipeDarkPaint)
                canvas.drawRect(pipe.x, bottomCapEnd, pipe.x + pipeWidth, playableH, pipeBorderPaint)

                // Bottom pipe cap
                tempRect.set(
                    pipe.x - capOverhang,
                    bottomStart,
                    pipe.x + pipeWidth + capOverhang,
                    bottomCapEnd
                )
                canvas.drawRoundRect(tempRect, 8f, 8f, pipePaint)
                canvas.drawRoundRect(tempRect, 8f, 8f, pipeBorderPaint)
            }
        }

        private fun drawBird(canvas: Canvas) {
            canvas.save()
            canvas.translate(birdX, birdY)

            val tilt = when (state) {
                GameState.READY -> cos(timeSeconds * 3.5f) * 8f
                else -> (birdVelocity / 22f).coerceIn(-28f, 65f)
            }
            canvas.rotate(tilt)

            // Body
            tempRect.set(-birdRadius * 1.15f, -birdRadius * 0.92f, birdRadius * 1.15f, birdRadius * 0.92f)
            canvas.drawOval(tempRect, birdBodyPaint)

            // Belly highlight
            tempRect.set(-birdRadius * 0.7f, 0f, birdRadius * 0.75f, birdRadius * 0.78f)
            canvas.drawOval(tempRect, birdBellyPaint)

            // Body outline
            tempRect.set(-birdRadius * 1.15f, -birdRadius * 0.92f, birdRadius * 1.15f, birdRadius * 0.92f)
            canvas.drawOval(tempRect, birdOutlinePaint)

            // Wing flap animation
            val wingOffsetY = sin(wingPhase) * birdRadius * 0.42f
            tempRect.set(
                -birdRadius * 0.85f,
                -birdRadius * 0.15f + wingOffsetY,
                birdRadius * 0.15f,
                birdRadius * 0.48f + wingOffsetY
            )
            canvas.drawOval(tempRect, birdWingPaint)
            canvas.drawOval(tempRect, birdOutlinePaint)

            // Beak
            tempRect.set(birdRadius * 0.72f, -birdRadius * 0.12f, birdRadius * 1.48f, birdRadius * 0.36f)
            canvas.drawRoundRect(tempRect, 6f, 6f, birdBeakPaint)
            canvas.drawRoundRect(tempRect, 6f, 6f, birdOutlinePaint)

            // Eye
            canvas.drawCircle(birdRadius * 0.45f, -birdRadius * 0.30f, birdRadius * 0.28f, eyeWhitePaint)
            canvas.drawCircle(birdRadius * 0.54f, -birdRadius * 0.30f, birdRadius * 0.12f, eyePupilPaint)

            canvas.restore()
        }

        private fun drawOverlayCard(
            canvas: Canvas,
            w: Float,
            h: Float,
            title: String,
            subtitle: String,
            cta: String
        ) {
            canvas.drawRect(0f, 0f, w, h, overlayBgPaint)
            val cardW = min(w * 0.80f, 520f)
            val cardH = min(h * 0.34f, 260f)
            val left = (w - cardW) * 0.5f
            val top = (h - cardH) * 0.46f
            tempRect.set(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(tempRect, 28f, 28f, cardBgPaint)

            canvas.drawText(title, w * 0.5f, top + cardH * 0.34f, titlePaint)
            canvas.drawText(subtitle, w * 0.5f, top + cardH * 0.58f, subtitlePaint)
            canvas.drawText(cta, w * 0.5f, top + cardH * 0.82f, ctaPaint)
        }
    }
}
