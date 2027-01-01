package `in`.bluetext.dualcalculator.games

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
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
    var text: String,
    var x: Float,
    var y: Float,
    var color: Int,
    var ageMs: Long = 0L,
    var maxAgeMs: Long = 650L,
    var active: Boolean = false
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
    internal var popupCursor = 0
    internal var gameOverScoreText = ""
    internal var timeLeftMs = WhackAMoleViewConsts.GAME_DURATION_MS
    internal var isRunning = false
    internal var gameOver = false
    internal var spawnCooldownMs = 450L
    internal var lastTickMs = 0L
    internal val slots = Array(9) { MoleSlot() }
    internal val popups = Array(12) { HitPopup("", 0f, 0f, Color.WHITE) }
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

            val simDt = juice.update(dt * 0.001f)
            if (simDt > 0f) updateGame((simDt * 1000f).toLong())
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
        internal val art = WhackMolePaints()
        internal val fieldPaint get() = art.fieldPaint
        internal val holePaint get() = art.hole
        internal val holeRimPaint get() = art.rim
        internal val brownMolePaint get() = art.brown
        internal val goldenMolePaint get() = art.gold
        internal val bombPaint get() = art.bomb
        internal val bombSparkPaint get() = art.spark
        internal val eyePaint get() = art.eye
        internal val nosePaint get() = art.nose
        internal val popupPaint get() = art.popup
        internal val overlayPaint get() = art.overlay
        internal val overlayTextPaint get() = art.overlayText
        internal val fieldRect = RectF()
        internal val soilRect = RectF()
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
