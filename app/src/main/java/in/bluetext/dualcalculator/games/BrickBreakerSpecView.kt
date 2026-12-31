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
import `in`.bluetext.dualcalculator.games.core.PausableGame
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
    internal val gameKey: String = "brick_breaker",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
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
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = null
    internal var score = 0
    internal var level = 1
    internal var lives = 3
    internal var hits = 0
    internal var gameOver = false
    internal var widePaddleRemaining = 0
    internal var extraLifeRemaining = 0
    internal var widePaddleTimer = 0f
    internal var paddleX = (BrickBreakerSpecViewConsts.FIELD_W - BrickBreakerSpecViewConsts.PADDLE_W_NORMAL) / 2f
    internal var paddleW = BrickBreakerSpecViewConsts.PADDLE_W_NORMAL
    internal var ballX = BrickBreakerSpecViewConsts.FIELD_W / 2f
    internal var ballY = BrickBreakerSpecViewConsts.PADDLE_Y - BrickBreakerSpecViewConsts.BALL_RADIUS
    internal var ballVx = 0f
    internal var ballVy = 0f
    internal var ballGlued = true
    internal var holdLeft = false
    internal var holdRight = false
    internal var hitstopTimer = 0f
    internal var shakeTimer = 0f
    internal var shakeMagnitude = 0f
    internal val bricks = mutableListOf<Brick>()
    internal val particles = mutableListOf<Particle>()
    internal val floatingTexts = mutableListOf<FloatingText>()
    internal lateinit var fieldView: GameFieldView
    internal lateinit var widePaddleBtn: Button
    internal lateinit var extraLifeBtn: Button
    internal val loopRunnable = object : Runnable {
        override fun run() {
            update(BrickBreakerSpecViewConsts.DT)
            fieldView.invalidate()
            if (isAttachedToWindow) {
                handler.postDelayed(this, BrickBreakerSpecViewConsts.FRAME_MS)
            }
        }
    }
    init { initView() }
    internal fun brickPoints(): Int = 10 * level
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(loopRunnable)
        handler.post(loopRunnable)
    }
    override fun onDetachedFromWindow() {
        pauseGame()
        super.onDetachedFromWindow()
    }
    override fun pauseGame() {
        handler.removeCallbacks(loopRunnable)
    }
    override fun resumeGame() {
        handler.removeCallbacks(loopRunnable)
        if (isAttachedToWindow) handler.post(loopRunnable)
    }
    internal inner class GameFieldView(context: Context) : View(context) {
        internal val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
        }
        internal val floatingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 16f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        internal val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        internal var scale = 1f
        internal var offsetX = 0f
        internal var offsetY = 0f
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@BrickBreakerSpecView.gamefieldview_onDrawImpl(this, canvas) }
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (scale <= 0f) return false
            val logicalX = (event.x - offsetX) / scale
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    paddleX = (logicalX - paddleW / 2f).coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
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
