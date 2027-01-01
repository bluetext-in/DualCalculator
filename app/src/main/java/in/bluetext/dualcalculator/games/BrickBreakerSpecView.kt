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
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import `in`.bluetext.dualcalculator.games.core.PausableGame
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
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
    internal val gameKey: String = "brickbreaker",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    data class Brick(
        val rect: RectF,
        val color: Int,
        val kind: Int = 0,
        var hp: Int = 1,
        var alive: Boolean = true
    )
    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        var maxLife: Float,
        var color: Int,
        var radius: Float,
        var active: Boolean = false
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
    internal var shakePhase = 0f
    internal var combo = 0
    internal var comboTimer = 0f
    internal var aliveBricks = 0
    internal var resultSubmitted = false
    internal var runComplete = false
    internal var bestRun = 0
    internal var shownScore = Int.MIN_VALUE
    internal var shownLevel = Int.MIN_VALUE
    internal var shownLives = Int.MIN_VALUE
    internal var scoreLabel = ""
    internal var livesLabel = ""
    internal var wideLabel = ""
    internal var lifeLabel = ""
    internal var comboLabel = ""
    internal var resultLabel = ""
    internal var session: StageSession? = null
    internal val ballRect = RectF()
    internal val bricks = mutableListOf<Brick>()
    internal val particles = Array(80) { Particle(0f, 0f, 0f, 0f, 0f, 1f, Color.WHITE, 1f) }
    internal val floatingTexts = mutableListOf<FloatingText>()
    internal lateinit var fieldView: GameFieldView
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
    fun host(gameContext: GameContext, home: () -> Unit): GameHostFrame =
        BrickBreakerStageHost(this, gameContext).host(home)
    internal fun brickPoints(): Int = 10 * level
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (toneGenerator == null) initToneGenerator()
        handler.removeCallbacks(loopRunnable)
        handler.post(loopRunnable)
    }
    override fun onDetachedFromWindow() {
        release()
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
        internal val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, BrickBreakerSpecViewConsts.FIELD_H,
                Color.parseColor("#101a31"), Color.parseColor("#05070d"),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        internal val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 70 }
        internal val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 105 }
        internal var scale = 1f
        internal var offsetX = 0f
        internal var offsetY = 0f
        internal var arenaBottom = 0f
        internal var controlsTop = 0f
        internal val wideButton = RectF()
        internal val lifeButton = RectF()
        internal val leftButton = RectF()
        internal val launchButton = RectF()
        internal val rightButton = RectF()
        internal var heldControl = 0
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@BrickBreakerSpecView.gamefieldview_onDrawImpl(this, canvas) }
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean = this@BrickBreakerSpecView.handleFieldTouch(this, event)
    }
}
