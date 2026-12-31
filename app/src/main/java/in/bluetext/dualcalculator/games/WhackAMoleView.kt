package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
import `in`.bluetext.dualcalculator.games.core.PausableGame
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class MoleSlot(
    var kind: MoleKind = MoleKind.NONE,
    var progress: Float = 0f,
    var peakHoldMs: Long = 0L,
    var elapsedMs: Long = 0L,
    var durationMs: Long = 0L,
    var hit: Boolean = false
)

data class HitPopup(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Int,
    var ageMs: Long = 0L,
    val maxAgeMs: Long = 650L
)

enum class MoleKind {
    NONE,
    BROWN,
    GOLDEN,
    BOMB
}

@SuppressLint("ViewConstructor")
class WhackAMoleView(
    context: Context,
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context), PausableGame {
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Hit gold for extra points. Avoid bombs and keep your combo.", { startGame() }, ::pauseGame, ::resumeGame)
    internal val juice = ctx.juice as `in`.bluetext.dualcalculator.games.core.GameJuice
    internal var hammerX = 0f
    internal var hammerY = 0f
    internal var swing = 0f
    internal val viewport = `in`.bluetext.dualcalculator.games.core.GameViewport(1f, 1f)
    internal val handler = Handler(Looper.getMainLooper())
    internal var score = 0
    internal var combo = 0
    internal var hudSeconds = -1
    internal var hudScore = -1
    internal var hudCombo = -1
    internal var hudTarget = -1
    internal var timeLeftMs = WhackAMoleViewConsts.GAME_DURATION_MS
    internal var isRunning = false
    internal var gameOver = false
    internal var spawnCooldownMs = 450L
    internal var lastTickMs = 0L
    internal val slots = Array(9) { MoleSlot() }
    internal val popups = mutableListOf<HitPopup>()
    internal lateinit var scoreTextView: TextView
    internal lateinit var comboTextView: TextView
    internal lateinit var timerTextView: TextView
    internal lateinit var boardView: MoleBoardView
    internal lateinit var restartButton: Button
    internal val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val now = System.currentTimeMillis()
            val dt = (now - lastTickMs).coerceIn(0L, 100L)
            lastTickMs = now

            updateGame(dt)
            juice.update(dt * 0.001f)
            swing = (swing - dt * 0.005f).coerceAtLeast(0f)
            boardView.invalidate()

            if (isRunning) {
                handler.postDelayed(this, WhackAMoleViewConsts.FRAME_MS)
            }
        }
    }
    init { initView() }
    override fun pauseGame() {
        isRunning = false
        handler.removeCallbacks(tickRunnable)
    }
    override fun resumeGame() {
        if (isRunning) return
        isRunning = true
        lastTickMs = System.currentTimeMillis()
        handler.post(tickRunnable)
    }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        isRunning = false
        handler.removeCallbacksAndMessages(null)
    }
    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    internal inner class MoleBoardView(context: Context) : View(context) {
        internal val fieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14532D")
        }
        internal val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E120A")
        }
        internal val holeRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3F2A1A")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        internal val brownMolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8D5524")
        }
        internal val goldenMolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAB308")
        }
        internal val bombPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
        }
        internal val bombSparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EF4444")
        }
        internal val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
        }
        internal val nosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCA5A5")
        }
        internal val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 44f
        }
        internal val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 0, 0, 0)
        }
        internal val overlayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 56f
        }
        internal val fieldRect = RectF()
        internal val holeRect = RectF()
        internal val moleRect = RectF()
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@WhackAMoleView.moleboardview_onDrawImpl(this, canvas) }
        internal fun drawMoleFace(canvas: Canvas, cx: Float, y: Float, mw: Float) = this@WhackAMoleView.moleboardview_drawMoleFace(this, canvas, cx, y, mw)
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val w = width.toFloat()
                val h = height.toFloat()
                val boardSize = min(w, h)
                val left = (w - boardSize) / 2f
                val top = (h - boardSize) / 2f
                val cellSize = boardSize / 3f

                val x = event.x
                val y = event.y
                if (x >= left && x <= left + boardSize && y >= top && y <= top + boardSize) {
                    val col = ((x - left) / cellSize).toInt().coerceIn(0, 2)
                    val row = ((y - top) / cellSize).toInt().coerceIn(0, 2)
                    val idx = row * 3 + col
                    onSlotTapped(idx, x, y)
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
