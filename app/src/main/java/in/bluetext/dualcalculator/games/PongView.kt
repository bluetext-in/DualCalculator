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

import `in`.bluetext.dualcalculator.games.core.PausableGame

class PongView(
    context: Context,
    internal val gameKey: String = "pong",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }
    internal val handler = Handler(Looper.getMainLooper())
    internal var vsAi = true
    internal val rivals = arrayOf("Pip", "Echo", "Flux", "Nova", "Dash", "Volt", "Luna", "Orbit", "Jet", "Zenith")
    internal val difficulties = arrayOf("Easy", "Normal", "Hard")
    internal var rival = 0
    internal var difficulty = 1
    internal var selecting = false
    internal var playerScore = 0
    internal var opponentScore = 0
    internal var gameOver = false
    internal var winnerText = ""
    internal lateinit var scoreText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var modeButton: Button
    internal lateinit var restartButton: Button
    internal lateinit var boardView: PongCanvasView
    internal val tickRunnable = object : Runnable {
        override fun run() {
            if (!selecting) boardView.stepPhysics()
            if (!gameOver) {
                handler.postDelayed(this, PongViewConsts.FRAME_DELAY_MS)
            }
        }
    }
    init { initView() }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startLoop()
    }
    override fun pauseGame() {
        handler.removeCallbacks(tickRunnable)
    }
    override fun resumeGame() {
        handler.removeCallbacks(tickRunnable)
        if (!gameOver) handler.post(tickRunnable)
    }
    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tickRunnable)
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }
    internal inner class PongCanvasView(context: Context) : View(context) {
        internal val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(PongViewConsts.BG_COLOR)
        }
        internal val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
        }
        internal val centerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#243452")
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
            pathEffect = DashPathEffect(floatArrayOf(dp(8).toFloat(), dp(8).toFloat()), 0f)
        }
        internal val playerPaddlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(PongViewConsts.NEON_CYAN)
            setShadowLayer(dp(10).toFloat(), 0f, 0f, Color.parseColor(PongViewConsts.NEON_CYAN))
        }
        internal val opponentPaddlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(PongViewConsts.NEON_PINK)
            setShadowLayer(dp(10).toFloat(), 0f, 0f, Color.parseColor(PongViewConsts.NEON_PINK))
        }
        internal val ballGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55FFE600")
        }
        internal val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(PongViewConsts.NEON_YELLOW)
            setShadowLayer(dp(12).toFloat(), 0f, 0f, Color.parseColor(PongViewConsts.NEON_YELLOW))
        }
        internal val overlayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(PongViewConsts.NEON_GREEN)
            textAlign = Paint.Align.CENTER
            textSize = dp(28).toFloat()
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(dp(10).toFloat(), 0f, 0f, Color.parseColor(PongViewConsts.NEON_GREEN))
        }
        internal val topPaddleRect = RectF()
        internal val bottomPaddleRect = RectF()
        internal var initialized = false
        internal val trailX = FloatArray(12)
        internal val trailY = FloatArray(12)
        internal var trailHead = 0
        internal var rally = 0
        internal val digits = CharArray(10)
        internal val counter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.CYAN
            textSize = dp(16).toFloat()
        }
        internal var lastTop = 0f
        internal var lastBottom = 0f
        internal var topSquash = 0f
        internal var bottomSquash = 0f
        internal var paddleWidth = 0f
        internal var paddleHeight = 0f
        internal var paddleMargin = 0f
        internal var ballRadius = 0f
        internal var topPaddleX = 0f
        internal var bottomPaddleX = 0f
        internal var ballX = 0f
        internal var ballY = 0f
        internal var ballVx = 0f
        internal var ballVy = 0f
        internal var baseSpeed = 0f
        internal var maxSpeed = 0f
        internal var currentSpeed = 0f
        internal val activePointers = mutableMapOf<Int, Boolean>() // pointerId -> isBottom
        init {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
        }
        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); this@PongView.pongcanvasview_onSizeChangedImpl(this, w, h, oldw, oldh) }
        internal fun resetBoard(serveTowardPlayer: Boolean) = this@PongView.pongcanvasview_resetBoard(this, serveTowardPlayer)
        internal fun resetBall(serveTowardPlayer: Boolean) = this@PongView.pongcanvasview_resetBall(this, serveTowardPlayer)
        internal fun stepPhysics() = this@PongView.pongcanvasview_stepPhysics(this)
        internal fun reflectOffPaddle(paddle: RectF, bounceUp: Boolean) = this@PongView.pongcanvasview_reflectOffPaddle(this, paddle, bounceUp)
        internal fun updatePaddleRects() = this@PongView.pongcanvasview_updatePaddleRects(this)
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
        internal fun movePaddle(touchX: Float, isBottom: Boolean) = this@PongView.pongcanvasview_movePaddle(this, touchX, isBottom)
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@PongView.pongcanvasview_onDrawImpl(this, canvas) }
    }
}
