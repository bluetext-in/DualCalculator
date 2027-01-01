package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

import `in`.bluetext.dualcalculator.games.core.PausableGame

class ChattyCatView(
    context: Context,
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context), PausableGame {
    data class FloatingParticle(
        var x: Float,
        var y: Float,
        var vy: Float,
        var life: Float,
        var kind: Int,
        var color: Int,
        var text: String? = null
    )
    data class FallingItem(
        var x: Float,
        var y: Float,
        var speed: Float,
        var kind: Int // 0 = fish, 1 = gold fish, 2 = boot
    )
    internal val prefs = context.getSharedPreferences("dc_cat_prefs", Context.MODE_PRIVATE)
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Care for Pip, then catch fish. A streak of five doubles points.",
        { if (fishTimeLeft <= 0f || playingFishGame) startFishGame() }, ::pauseGame, ::resumeGame)
    internal var style = prefs.getInt("style", 0)
    internal var streak = 0
    internal val viewport = `in`.bluetext.dualcalculator.games.core.GameViewport(600f, 600f)
    internal val handler = Handler(Looper.getMainLooper())
    internal var active = false
    internal var food = prefs.getInt("food", 80)
    internal var clean = prefs.getInt("clean", 80)
    internal var funLevel = prefs.getInt("fun", 80)
    internal var energy = prefs.getInt("energy", 85)
    internal var coins = prefs.getInt("coins", 0)
    internal var bestFishScore = prefs.getInt("fish_best", 0)
    internal var sleeping = false
    internal var animTime = 0f
    internal var blinkTimer = 0f
    internal var isBlinking = false
    internal var purrTimer = 0f
    internal var moodText = "Pip says: Mrrp! Pet me!"
    internal val particles = ArcadePool(96) { FloatingParticle(0f, 0f, 0f, 0f, 0, 0) }
    internal var playingFishGame = false
    internal var fishTimeLeft = 60f
    internal var fishScore = 0
    internal var basketX = 300f
    internal var fishSpawnTimer = 0f
    internal val fallingItems = ArcadePool(16) { FallingItem(0f, 0f, 0f, 0) }
    internal lateinit var statusView: TextView
    internal lateinit var coinsView: TextView
    internal lateinit var foodBar: ProgressBar
    internal lateinit var cleanBar: ProgressBar
    internal lateinit var funBar: ProgressBar
    internal lateinit var energyBar: ProgressBar
    internal lateinit var sleepBtn: Button
    internal lateinit var fishBtn: Button
    internal lateinit var styleBtn: Button
    internal lateinit var petCanvas: PetCanvasView
    internal val decayRunnable = object : Runnable {
        override fun run() {
            if (!playingFishGame) {
                if (sleeping) {
                    energy = (energy + 6).coerceAtMost(100)
                    food = (food - 1).coerceAtLeast(0)
                    if (energy >= 100) {
                        sleeping = false
                        moodText = "Pip woke up refreshed!"
                    }
                } else {
                    food = (food - 2).coerceAtLeast(0)
                    clean = (clean - 1).coerceAtLeast(0)
                    funLevel = (funLevel - 2).coerceAtLeast(0)
                    energy = (energy - 1).coerceAtLeast(0)
                }
                saveState()
                updateHud()
            }
            handler.postDelayed(this, 6000L)
        }
    }
    internal val frameRunnable = object : Runnable {
        override fun run() {
            val dt = 0.033f
            animTime += dt

            blinkTimer -= dt
            if (blinkTimer <= 0f) {
                if (isBlinking) {
                    isBlinking = false
                    blinkTimer = 2.4f + Random.nextFloat() * 2.5f
                } else {
                    isBlinking = true
                    blinkTimer = 0.14f
                }
            }

            if (purrTimer > 0f) purrTimer -= dt

            for (i in particles.lastIndex downTo 0) {
                val p = particles[i]
                p.y += p.vy * dt
                p.life -= dt
                if (p.life <= 0f) particles.removeAt(i)
            }

            if (playingFishGame) {
                updateFishGame(dt)
            }

            petCanvas.invalidate()
            if (active) handler.postDelayed(this, 33L)
        }
    }
    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#070B13"))
        setPadding(dp(12), dp(12), dp(12), dp(12))

        buildUi(); updateHud()
    }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow(); pauseGame()
    }
    override fun pauseGame() {
        active = false
        handler.removeCallbacksAndMessages(null)
    }
    override fun resumeGame() {
        active = true
        handler.removeCallbacksAndMessages(null)
        handler.post(frameRunnable)
        handler.postDelayed(decayRunnable, 6000L)
    }
    internal inner class PetCanvasView(context: Context) : View(context) {
        internal val game: ChattyCatView get() = this@ChattyCatView
        internal val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val path = Path()
        internal val rect = RectF()
        internal val winRect = RectF(370f, 60f, 540f, 220f)
        internal val day = android.graphics.LinearGradient(370f, 60f, 370f, 220f,
            0xFF81D4FA.toInt(), 0xFFE1F5FE.toInt(), android.graphics.Shader.TileMode.CLAMP)
        internal val night = android.graphics.LinearGradient(370f, 60f, 370f, 220f,
            0xFF11172E.toInt(), 0xFF25315E.toInt(), android.graphics.Shader.TileMode.CLAMP)
        internal val digits = ArcadeDigits()
        internal val art = ChattyCatPaints()
        override fun onTouchEvent(event: MotionEvent): Boolean = this@ChattyCatView.petcanvasview_onTouchEvent(this, event)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0) return

            if (viewport.viewWidth != width.toFloat() || viewport.viewHeight != height.toFloat())
                viewport.updateSize(width, height)
            viewport.beginFrame(canvas, 0xFFFFF8EE.toInt(), 0xFFFFF8EE.toInt())

            drawRoom(canvas)
            if (playingFishGame) {
                drawFishMiniGame(canvas)
            } else {
                drawPip(canvas)
            }
            drawParticles(canvas)

            viewport.endFrame(canvas)
        }
        internal fun drawRoom(canvas: Canvas) = this@ChattyCatView.petcanvasview_drawRoom(this, canvas)
        internal fun drawPip(canvas: Canvas) = this@ChattyCatView.petcanvasview_drawPip(this, canvas)
        internal fun drawFishMiniGame(canvas: Canvas) = this@ChattyCatView.petcanvasview_drawFishMiniGame(this, canvas)
        internal fun drawParticles(canvas: Canvas) = this@ChattyCatView.petcanvasview_drawParticles(this, canvas)
    }
}
