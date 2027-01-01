package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import `in`.bluetext.dualcalculator.games.core.StageSession
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.edit
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Alien Wave Defense — faithful native Android implementation of the BlueTEXT spec.
 * Logical field: 600 x 450, 4x8 grid of 32 pink aliens, green ship + turret,
 * yellow lasers, red bombs, exact levelParams, shield booster, particles, shake, hit-stop.
 */
import `in`.bluetext.dualcalculator.games.core.PausableGame

@SuppressLint("ViewConstructor")
class AlienWaveDefenseView(
    context: Context,
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context), PausableGame {
    internal val session: StageSession = StageSession(ctx,
        "Clear five waves. Every eighth kill grants spread, rapid fire or a shield.",
        { fieldView.startNewGame() }, ::pauseGame, ::resumeGame)
    internal var pausedByHost = false
    override fun pauseGame() {
        pausedByHost = true
        holdLeft = false; holdRight = false; holdFire = false
    }
    override fun resumeGame() {
        pausedByHost = false
        fieldView.lastFrameMs = android.os.SystemClock.uptimeMillis()
        fieldView.invalidate()
    }
    internal val prefs = context.getSharedPreferences("dc_awd_prefs", Context.MODE_PRIVATE)
    internal var bestScore = prefs.getInt("best", 0)
    internal var bestLevel = prefs.getInt("best_level", 1)
    internal var shieldStock = prefs.getInt("shields", 3)
    internal lateinit var fieldView: FieldView
    internal lateinit var levelChip: TextView
    internal lateinit var shieldBadge: TextView
    internal lateinit var shieldBtn: FrameLayout
    internal lateinit var scorePop: TextView
    internal var holdLeft = false
    internal var holdRight = false
    internal var holdFire = false
    init {
        initView()
        session.saveRound = { fieldView.saveAlienRound() }
        session.loadRound = { fieldView.restoreAlienRound(it); updateChips(fieldView.level) }
    }
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { holdLeft = true; return true }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { holdRight = true; return true }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> { holdFire = true; fieldView.ensureStarted(); return true }
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_ESCAPE -> { fieldView.togglePause(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }
    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { holdLeft = false; return true }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { holdRight = false; return true }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> { holdFire = false; return true }
        }
        return super.onKeyUp(keyCode, event)
    }
    internal data class Alien(var x: Float, var y: Float, var active: Boolean = true, var hp: Int = 1, val boss: Boolean = false) {
        val w = if (boss) 96f else 30f
        val h = if (boss) 46f else 18f
        var flash = 0f
    }
    internal data class Laser(var x: Float, var y: Float, var vx: Float = 0f)
    internal data class Bomb(var x: Float, var y: Float, var speed: Float)
    internal class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, var col: Int)
    internal inner class FieldView(context: Context) : View(context) {
        internal val W = 600f
        internal val H = 450f
        internal val viewport = `in`.bluetext.dualcalculator.games.core.GameViewport(W, H)
        internal val art = AlienWaveArt()
        internal var spread = 0f
        internal var rapid = 0f
        internal var muzzle = 0f
        internal var banner = 0f
        internal var stars = 0f
        internal var defeated = 0
        internal var waveTitle = ""
        internal val p = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val digits = ArcadeDigits()
        internal val aliens = mutableListOf<Alien>()
        internal val lasers = ArcadePool(96) { Laser(0f, 0f) }
        internal val bombs = ArcadePool(64) { Bomb(0f, 0f, 0f) }
        internal fun shoot(velocity: Float) {
            val laser = lasers.acquire()
            laser.x = shipX + 16f
            laser.y = 380f
            laser.vx = velocity
        }
        internal val particles = ArcadePool(180) { Particle(0f, 0f, 0f, 0f, 0f, Color.WHITE) }
        internal var state = 0 // 0=title, 1=playing, 2=paused, 3=gameover
        internal var shipX = 280f
        internal var score = 0
        internal var level = 1
        internal var lives = 3
        internal var dir = 1f
        internal var laserCooldown = 0f
        internal var bombTimer = 1.8f
        internal var invuln = 0f
        internal var hitStop = 0f
        internal var shake = 0f
        internal var flashAlpha = 0f
        internal var newHigh = false
        internal var lastFrameMs = 0L
        internal fun levelSpeed(lv: Int, aliveFrac: Float): Float = this@AlienWaveDefenseView.fieldview_levelSpeed(this, lv, aliveFrac)
        internal fun bombInterval(lv: Int) = max(0.45f, 1.8f - (lv - 1) * 0.15f)
        internal fun bombSpeed(lv: Int) = min(150f + (lv - 1) * 12f, 260f)
        internal fun spawnWave() = this@AlienWaveDefenseView.fieldview_spawnWave(this)
        internal fun ensureStarted() = this@AlienWaveDefenseView.fieldview_ensureStarted(this)
        internal fun togglePause() = this@AlienWaveDefenseView.fieldview_togglePause(this)
        internal fun activateShield() = this@AlienWaveDefenseView.fieldview_activateShield(this)
        internal fun startNewGame() = this@AlienWaveDefenseView.fieldview_startNewGame(this)
        internal fun burst(x: Float, y: Float, colors: IntArray, count: Int) = this@AlienWaveDefenseView.fieldview_burst(this, x, y, colors, count)
        internal fun gameOver() = this@AlienWaveDefenseView.fieldview_gameOver(this)
        override fun onTouchEvent(event: MotionEvent): Boolean = this@AlienWaveDefenseView.fieldview_onTouchEvent(this, event)
        internal fun update(dt: Float) = this@AlienWaveDefenseView.fieldview_update(this, dt)
        override fun onDraw(canvas: Canvas) = this@AlienWaveDefenseView.fieldview_onDraw(this, canvas)
    }
}
