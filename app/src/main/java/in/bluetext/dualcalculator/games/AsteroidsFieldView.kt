package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import kotlin.math.min
import kotlin.random.Random

import `in`.bluetext.dualcalculator.games.core.PausableGame
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession

class AsteroidsFieldView(
    context: Context,
    internal val gameKey: String = "asteroids",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    internal val handler = Handler(Looper.getMainLooper())
    internal var toneGenerator: ToneGenerator? = newToneGenerator()
    internal fun newToneGenerator(): ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }
    internal var running = false
    internal var gameOver = false
    internal var started = false
    internal var resultSubmitted = false
    internal var runComplete = false
    internal var bestRun = 0
    internal var combo = 0
    internal var comboTimer = 0f
    internal var shownScore = Int.MIN_VALUE
    internal var shownLevel = Int.MIN_VALUE
    internal var shownLives = Int.MIN_VALUE
    internal var shownShields = Int.MIN_VALUE
    internal var shownBlasts = Int.MIN_VALUE
    internal var hudLabel = ""
    internal var resultLabel = ""
    internal var buttonMode = ""
    internal var shieldLabel = ""
    internal var blastLabel = ""
    internal var startLabel = ""
    internal var tacticalLabel = ""
    internal var session: StageSession? = null
    internal var lastFrameMs = 0L
    internal var score = 0
    internal var lives = 3
    internal var level = 1
    internal var shieldsLeft = 2
    internal var blastsLeft = 1
    internal var ship = AsteroidShip()
    internal val bullets = Array(48) { AsteroidBullet() }
    internal val rocks = Array(64) { AsteroidRock() }
    internal val particles = Array(180) { AsteroidParticle(0f, 0f, 0f, 0f, 0f, 1f, Color.WHITE) }
    internal val ufo = AsteroidUfo()
    internal var rotLeftHeld = false
    internal var rotRightHeld = false
    internal var thrustHeld = false
    internal var fireHeld = false
    internal var fireCooldown = 0f
    internal var shakeTimer = 0f
    internal var shakeMagnitude = 0f
    internal var hitstopTimer = 0f
    internal var blastWaveTimer = 0f
    internal var blastWaveX = 0f
    internal var blastWaveY = 0f
    internal var animTime = 0f
    internal val starX = FloatArray(100)
    internal val starY = FloatArray(100)
    internal val starDepth = FloatArray(100)
    internal val arenaView = ArenaView(context)
    internal val frameRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            val now = System.currentTimeMillis()
            val dt = ((now - lastFrameMs) / 1000f).coerceIn(0f, 0.05f)
            lastFrameMs = now
            update(dt)
            arenaView.invalidate()
            handler.postDelayed(this, 16L)
        }
    }
    init { initView() }
    fun host(gameContext: GameContext, home: () -> Unit): GameHostFrame =
        AsteroidsStageHost(this, gameContext).host(home)
    internal fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (toneGenerator == null) toneGenerator = newToneGenerator()
        running = true
        lastFrameMs = System.currentTimeMillis()
        handler.post(frameRunnable)
    }
    override fun onDetachedFromWindow() {
        pauseGame()
        toneGenerator?.release()
        toneGenerator = null
        super.onDetachedFromWindow()
    }
    override fun pauseGame() {
        running = false
        handler.removeCallbacks(frameRunnable)
    }
    override fun resumeGame() {
        if (running) return
        running = true
        lastFrameMs = System.currentTimeMillis()
        handler.post(frameRunnable)
    }
    internal inner class ArenaView(context: Context) : View(context) {
        internal val bgPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
        internal val borderPaint = Paint().apply {
            color = Color.parseColor("#44475a")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        internal val shipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        internal val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffb86c")
            style = Paint.Style.FILL
        }
        internal val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ff79c6")
            style = Paint.Style.FILL
        }
        internal val rockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffb86c")
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        internal val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        internal val blastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ffb86c")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        internal val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ff5555")
            textSize = 36f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        internal val path = Path()
        internal val rockFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#37445d") }
        internal val rockHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(115, 206, 227, 255) }
        internal val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        internal val ufoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#e879f9") }
        internal val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 28f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
        }
        internal var playScale = 1f
        internal var playOffsetX = 0f
        internal var playOffsetY = 0f
        internal var arenaBottom = 0f
        internal var controlTop = 0f
        internal var heldControl = 0
        internal val pointerControl = IntArray(10)
        internal val shieldRect = RectF()
        internal val blastRect = RectF()
        internal val startRect = RectF()
        internal val leftRect = RectF()
        internal val thrustRect = RectF()
        internal val rightRect = RectF()
        internal val fireRect = RectF()
        internal val uiPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@AsteroidsFieldView.arenaview_onDrawImpl(this, canvas) }
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean = this@AsteroidsFieldView.handleArenaTouch(this, event)
    }
}
