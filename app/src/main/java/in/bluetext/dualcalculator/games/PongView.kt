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

class PongView(
    context: Context,
    private val gameKey: String = "pong",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private companion object {
        const val WIN_SCORE = 7
        const val FRAME_DELAY_MS = 16L
        const val BG_COLOR = "#090E1A"
        const val NEON_CYAN = "#00F5FF"
        const val NEON_PINK = "#FF2E97"
        const val NEON_YELLOW = "#FFE600"
        const val NEON_GREEN = "#39FF14"
        const val MUTED_TEXT = "#94A3B8"
        const val SURFACE_DARK = "#111A2E"
    }

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var vsAi = true
    private var playerScore = 0
    private var opponentScore = 0
    private var gameOver = false
    private var winnerText = ""

    private val scoreText: TextView
    private val statusText: TextView
    private val modeButton: Button
    private val restartButton: Button
    private val boardView: PongCanvasView

    private val tickRunnable = object : Runnable {
        override fun run() {
            boardView.stepPhysics()
            if (!gameOver) {
                handler.postDelayed(this, FRAME_DELAY_MS)
            }
        }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.parseColor(BG_COLOR))
        val pad = dp(12)
        setPadding(pad, pad, pad, pad)

        scoreText = TextView(context).apply {
            text = formatScore()
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.parseColor(NEON_CYAN))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(2))
        }
        addView(scoreText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        statusText = TextView(context).apply {
            text = "Drag bottom paddle to play"
            textSize = 13f
            setTextColor(Color.parseColor(MUTED_TEXT))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        addView(statusText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        boardView = PongCanvasView(context)
        addView(
            boardView,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                setMargins(0, 0, 0, dp(10))
            }
        )

        val controls = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }

        modeButton = createStyledButton("Mode: vs AI", NEON_PINK).apply {
            setOnClickListener {
                vsAi = !vsAi
                text = if (vsAi) "Mode: vs AI" else "Mode: 2P"
                restartGame()
            }
        }
        restartButton = createStyledButton("Restart", NEON_CYAN).apply {
            setOnClickListener {
                restartGame()
            }
        }

        controls.addView(
            modeButton,
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
        )
        controls.addView(
            restartButton,
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
        )
        addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startLoop()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tickRunnable)
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }

    private fun startLoop() {
        handler.removeCallbacks(tickRunnable)
        if (!gameOver) {
            handler.postDelayed(tickRunnable, FRAME_DELAY_MS)
        }
    }

    private fun restartGame() {
        playerScore = 0
        opponentScore = 0
        gameOver = false
        winnerText = ""
        scoreText.text = formatScore()
        statusText.text = if (vsAi) "Drag bottom paddle to play" else "2P: Drag top & bottom paddles"
        boardView.resetBoard(serveTowardPlayer = true)
        startLoop()
    }

    private fun formatScore(): String {
        val topLabel = if (vsAi) "AI" else "P2"
        return "$topLabel $opponentScore  :  $playerScore P1"
    }

    private fun playTone(tone: Int, durationMs: Int) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun handlePointScored(scoredByPlayer: Boolean) {
        if (scoredByPlayer) {
            playerScore++
            playTone(ToneGenerator.TONE_PROP_ACK, 120)
        } else {
            opponentScore++
            playTone(ToneGenerator.TONE_PROP_NACK, 160)
        }
        scoreText.text = formatScore()

        if (playerScore >= WIN_SCORE || opponentScore >= WIN_SCORE) {
            gameOver = true
            val playerWon = playerScore >= WIN_SCORE
            winnerText = when {
                playerWon -> "P1 WINS!"
                vsAi -> "AI WINS!"
                else -> "P2 WINS!"
            }
            statusText.text = "$winnerText • Score: ${playerScore * 10}"
            onScore(gameKey, playerScore * 10)
            handler.removeCallbacks(tickRunnable)
        } else {
            boardView.resetBall(serveTowardPlayer = !scoredByPlayer)
        }
        boardView.invalidate()
    }

    private fun createStyledButton(label: String, strokeHex: String): Button {
        return Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(SURFACE_DARK))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.parseColor(strokeHex))
            }
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
    }

    private fun dp(value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    private inner class PongCanvasView(context: Context) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(BG_COLOR)
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
        }
        private val centerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#243452")
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
            pathEffect = DashPathEffect(floatArrayOf(dp(8).toFloat(), dp(8).toFloat()), 0f)
        }
        private val playerPaddlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(NEON_CYAN)
            setShadowLayer(dp(10).toFloat(), 0f, 0f, Color.parseColor(NEON_CYAN))
        }
        private val opponentPaddlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(NEON_PINK)
            setShadowLayer(dp(10).toFloat(), 0f, 0f, Color.parseColor(NEON_PINK))
        }
        private val ballGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55FFE600")
        }
        private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(NEON_YELLOW)
            setShadowLayer(dp(12).toFloat(), 0f, 0f, Color.parseColor(NEON_YELLOW))
        }
        private val overlayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(NEON_GREEN)
            textAlign = Paint.Align.CENTER
            textSize = dp(28).toFloat()
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(dp(10).toFloat(), 0f, 0f, Color.parseColor(NEON_GREEN))
        }

        private val topPaddleRect = RectF()
        private val bottomPaddleRect = RectF()

        private var initialized = false
        private var paddleWidth = 0f
        private var paddleHeight = 0f
        private var paddleMargin = 0f
        private var ballRadius = 0f

        private var topPaddleX = 0f
        private var bottomPaddleX = 0f
        private var ballX = 0f
        private var ballY = 0f
        private var ballVx = 0f
        private var ballVy = 0f
        private var baseSpeed = 0f
        private var maxSpeed = 0f
        private var currentSpeed = 0f

        private val activePointers = mutableMapOf<Int, Boolean>() // pointerId -> isBottom

        init {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w <= 0 || h <= 0) return
            paddleWidth = max(dp(72).toFloat(), w * 0.24f)
            paddleHeight = dp(12).toFloat()
            paddleMargin = dp(22).toFloat()
            ballRadius = dp(9).toFloat()
            baseSpeed = max(dp(5).toFloat(), h * 0.0115f)
            maxSpeed = baseSpeed * 2.25f

            if (!initialized) {
                initialized = true
                resetBoard(serveTowardPlayer = true)
            } else {
                topPaddleX = topPaddleX.coerceIn(0f, w - paddleWidth)
                bottomPaddleX = bottomPaddleX.coerceIn(0f, w - paddleWidth)
                ballX = ballX.coerceIn(ballRadius, w - ballRadius)
                ballY = ballY.coerceIn(ballRadius, h - ballRadius)
            }
        }

        fun resetBoard(serveTowardPlayer: Boolean) {
            if (width <= 0 || height <= 0) return
            topPaddleX = (width - paddleWidth) / 2f
            bottomPaddleX = (width - paddleWidth) / 2f
            resetBall(serveTowardPlayer)
            invalidate()
        }

        fun resetBall(serveTowardPlayer: Boolean) {
            if (width <= 0 || height <= 0) return
            ballX = width / 2f
            ballY = height / 2f
            currentSpeed = baseSpeed
            val angleDeg = Random.nextFloat() * 56f - 28f
            val angleRad = angleDeg * (PI / 180.0)
            val directionY = if (serveTowardPlayer) 1f else -1f
            ballVx = (currentSpeed * sin(angleRad)).toFloat()
            ballVy = (currentSpeed * cos(angleRad) * directionY).toFloat()
        }

        fun stepPhysics() {
            if (!initialized || gameOver || width <= 0 || height <= 0) return

            // Move AI paddle smoothly toward ball
            if (vsAi) {
                val targetX = (ballX - paddleWidth / 2f).coerceIn(0f, width - paddleWidth)
                val aiMaxStep = baseSpeed * if (ballVy < 0f) 0.78f else 0.42f
                val delta = targetX - topPaddleX
                topPaddleX += delta.coerceIn(-aiMaxStep, aiMaxStep)
            }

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
            if (ballY - ballRadius > height) {
                handlePointScored(scoredByPlayer = false)
                return
            } else if (ballY + ballRadius < 0f) {
                handlePointScored(scoredByPlayer = true)
                return
            }

            invalidate()
        }

        private fun reflectOffPaddle(paddle: RectF, bounceUp: Boolean) {
            currentSpeed = min(maxSpeed, currentSpeed * 1.07f)
            val hitRatio = ((ballX - paddle.centerX()) / (paddleWidth / 2f)).coerceIn(-1f, 1f)
            val maxAngleRad = 60.0 * (PI / 180.0)
            val angle = hitRatio * maxAngleRad
            val dirY = if (bounceUp) -1f else 1f
            ballVx = (currentSpeed * sin(angle)).toFloat()
            ballVy = (currentSpeed * cos(angle) * dirY).toFloat()
        }

        private fun updatePaddleRects() {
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

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (width <= 0 || height <= 0) return false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                    val idx = event.actionIndex
                    val id = event.getPointerId(idx)
                    val isBottom = if (vsAi) true else event.getY(idx) >= height / 2f
                    activePointers[id] = isBottom
                    movePaddle(event.getX(idx), isBottom)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    for (i in 0 until event.pointerCount) {
                        val id = event.getPointerId(i)
                        val isBottom = activePointers[id] ?: if (vsAi) true else event.getY(i) >= height / 2f
                        movePaddle(event.getX(i), isBottom)
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                    activePointers.remove(event.getPointerId(event.actionIndex))
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    activePointers.clear()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun movePaddle(touchX: Float, isBottom: Boolean) {
            val clampedX = (touchX - paddleWidth / 2f).coerceIn(0f, max(0f, width - paddleWidth))
            if (isBottom) {
                bottomPaddleX = clampedX
            } else if (!vsAi) {
                topPaddleX = clampedX
            }
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            canvas.drawRect(0f, 0f, w, h, bgPaint)
            canvas.drawRect(1f, 1f, w - 1f, h - 1f, borderPaint)
            canvas.drawLine(0f, h / 2f, w, h / 2f, centerLinePaint)

            updatePaddleRects()
            val corner = dp(6).toFloat()
            canvas.drawRoundRect(topPaddleRect, corner, corner, opponentPaddlePaint)
            canvas.drawRoundRect(bottomPaddleRect, corner, corner, playerPaddlePaint)

            canvas.drawCircle(ballX, ballY, ballRadius * 1.6f, ballGlowPaint)
            canvas.drawCircle(ballX, ballY, ballRadius, ballPaint)

            if (gameOver && winnerText.isNotEmpty()) {
                canvas.drawText(winnerText, w / 2f, h / 2f, overlayTextPaint)
            }
        }
    }
}
