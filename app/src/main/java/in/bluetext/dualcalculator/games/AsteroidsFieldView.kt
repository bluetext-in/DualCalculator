package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

import `in`.bluetext.dualcalculator.games.core.PausableGame

class AsteroidsFieldView(
    context: Context,
    internal val gameKey: String = "asteroids",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    data class Ship(
        var x: Float = AsteroidsFieldViewConsts.WORLD_W / 2f,
        var y: Float = AsteroidsFieldViewConsts.WORLD_H / 2f,
        var vx: Float = 0f,
        var vy: Float = 0f,
        var angle: Float = (-PI / 2.0).toFloat(),
        var shieldTimer: Float = 2f
    )
    data class Bullet(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float = 1.1f
    )
    data class Rock(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var r: Float
    )
    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var life: Float,
        var maxLife: Float,
        val color: Int
    )
    internal val handler = Handler(Looper.getMainLooper())
    internal val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }
    internal var running = false
    internal var gameOver = false
    internal var lastFrameMs = 0L
    internal var score = 0
    internal var lives = 3
    internal var level = 1
    internal var shieldsLeft = 2
    internal var blastsLeft = 1
    internal var ship = Ship()
    internal val bullets = mutableListOf<Bullet>()
    internal val rocks = mutableListOf<Rock>()
    internal val particles = mutableListOf<Particle>()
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
    internal val hudText = TextView(context)
    internal val arenaView = ArenaView(context)
    internal val shieldBtn = Button(context)
    internal val blastBtn = Button(context)
    internal val restartBtn = Button(context)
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
    internal fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        lastFrameMs = System.currentTimeMillis()
        handler.post(frameRunnable)
    }
    override fun onDetachedFromWindow() {
        pauseGame()
        toneGenerator?.release()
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
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@AsteroidsFieldView.arenaview_onDrawImpl(this, canvas) }
    }
}
