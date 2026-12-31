package `in`.bluetext.dualcalculator.games

import android.content.Context
import `in`.bluetext.dualcalculator.games.core.StageSession
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import `in`.bluetext.dualcalculator.games.core.PausableGame
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal data class GridPos(val row: Int, val col: Int)
internal data class PopFx(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int, var life: Float, val radius: Float)
class BubblePopView(
    context: Context,
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context), PausableGame {
    internal val session: StageSession = StageSession(ctx,
        "Match three. B blasts neighbors; R copies a nearby color. Clear the board or reach the goal.",
        { gameCanvas.restart() }, ::pauseGame, ::resumeGame)
    internal val cascade = BubbleCascade(ctx)
    internal var moves = 0
    internal lateinit var statusText: TextView
    internal lateinit var gameCanvas: BubbleCanvasView
    internal lateinit var hintButton: Button
    init { initView() }
    override fun onDetachedFromWindow() {
        gameCanvas.stopLoop()
        super.onDetachedFromWindow()
    }
    override fun pauseGame() {
        if (::gameCanvas.isInitialized) gameCanvas.stopLoop()
    }
    override fun resumeGame() {
        if (!::gameCanvas.isInitialized) return
        gameCanvas.running = true
        gameCanvas.lastTimeNs = 0L
        gameCanvas.removeCallbacks(gameCanvas.ticker)
        gameCanvas.postOnAnimation(gameCanvas.ticker)
    }
    internal inner class BubbleCanvasView(context: Context) : View(context) {
        internal val fieldW = 360f
        internal val fieldH = 520f
        internal val rows = 14
        internal val cols = 9
        internal val loseRow = 12
        internal val bubbleR = 18f
        internal val bubbleD = bubbleR * 2f
        internal val rowH = (bubbleD * sqrt(3.0) / 2.0).toFloat()
        internal val padX = (fieldW - (cols * bubbleD + bubbleR)) / 2f
        internal val padY = 16f
        internal val cannonX = 180f
        internal val cannonY = 474f
        internal val shotSpeed = 800f
        internal val shotsPerDrop = 6
        internal val palette = intArrayOf(
            Color.parseColor("#FF4D6D"), // 0: circle
            Color.parseColor("#00B4D8"), // 1: square
            Color.parseColor("#06D6A0"), // 2: triangle
            Color.parseColor("#FFD166"), // 3: diamond
            Color.parseColor("#9B5DE5"), // 4: +
            Color.parseColor("#FF8C42")  // 5: X
        )
        internal val grid = Array(rows) { IntArray(cols) { -1 } }
        internal val centers = Array(rows) { r -> Array(cols) { c -> bubblecanvasview_cellCenter(this, r, c) } }
        internal val viewport = `in`.bluetext.dualcalculator.games.core.GameViewport(fieldW, fieldH)
        internal val particles = mutableListOf<PopFx>()
        internal var curColor = 0
        internal var nextColor = 1
        internal var aimAngle = (-PI / 2.0).toFloat()
        internal var isAiming = false
        internal var flying = false
        internal var flyX = cannonX
        internal var flyY = cannonY
        internal var flyVx = 0f
        internal var flyVy = 0f
        internal var flyColor = 0
        internal var score = 0
        internal var shotsUntilDrop = shotsPerDrop
        internal var gameOver = false
        internal var hintTarget: GridPos? = null
        internal var hintTimer = 0f
        internal var scale = 1f
        internal var offsetX = 0f
        internal var offsetY = 0f
        internal var running = true
        internal var lastTimeNs = 0L
        internal val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#070A1F")
        }
        internal val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A356E")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        internal val loseLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#88FF4D6D")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
        }
        internal val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        internal val bubbleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#44FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        internal val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        internal val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#99E0E7FF")
            style = Paint.Style.FILL
        }
        internal val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF00F5D4")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        internal val cannonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B4782")
            style = Paint.Style.FILL
        }
        internal val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 24f
        }
        internal val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8C1EC")
            textAlign = Paint.Align.CENTER
            textSize = 14f
        }
        internal val tmpPath = Path()
        internal val tmpRect = RectF()
        internal val ticker = object : Runnable {
            override fun run() {
                if (!running) return
                hintButton.visibility = if (!flying && !gameOver && ctx.ads.isRewardedReady())
                    android.view.View.VISIBLE else android.view.View.GONE
                val now = System.nanoTime()
                val dt = if (lastTimeNs == 0L) 0.016f else ((now - lastTimeNs) / 1_000_000_000f).coerceAtMost(0.05f)
                lastTimeNs = now
                update(dt)
                invalidate()
                postOnAnimation(this)
            }
        }
        init {
            running = false
        }
        internal fun stopLoop() = this@BubblePopView.bubblecanvasview_stopLoop(this)
        internal fun restart() = this@BubblePopView.bubblecanvasview_restart(this)
        internal fun swapColors() = this@BubblePopView.bubblecanvasview_swapColors(this)
        internal fun showHint() = this@BubblePopView.bubblecanvasview_showHint(this)
        internal fun shuffleBoard() = this@BubblePopView.bubblecanvasview_shuffleBoard(this)
        internal fun updateStatus() = this@BubblePopView.bubblecanvasview_updateStatus(this)
        internal fun pickAvailableColor(): Int = this@BubblePopView.bubblecanvasview_pickAvailableColor(this)
        internal fun cellCenter(row: Int, col: Int) = centers[row][col]
        internal fun getNeighbors(row: Int, col: Int): List<GridPos> = this@BubblePopView.bubblecanvasview_getNeighbors(this, row, col)
        internal fun clampAim(angle: Float): Float = this@BubblePopView.bubblecanvasview_clampAim(this, angle)
        internal fun update(dt: Float) = this@BubblePopView.bubblecanvasview_update(this, dt)
        internal fun hitsAnyBubble(x: Float, y: Float): Boolean = this@BubblePopView.bubblecanvasview_hitsAnyBubble(this, x, y)
        internal fun snapAndResolve() = this@BubblePopView.bubblecanvasview_snapAndResolve(this)
        internal fun findCluster(startR: Int, startC: Int, color: Int): List<GridPos> = this@BubblePopView.bubblecanvasview_findCluster(this, startR, startC, color)
        internal fun findFloatingBubbles(): List<GridPos> = this@BubblePopView.bubblecanvasview_findFloatingBubbles(this)
        internal fun dropCeiling() = this@BubblePopView.bubblecanvasview_dropCeiling(this)
        internal fun checkGameOver(): Boolean = this@BubblePopView.bubblecanvasview_checkGameOver(this)
        internal fun spawnPopFx(x: Float, y: Float, color: Int, drop: Boolean = false) = this@BubblePopView.bubblecanvasview_spawnPopFx(this, x, y, color, drop)
        override fun onTouchEvent(event: MotionEvent): Boolean = this@BubblePopView.bubblecanvasview_onTouchEvent(this, event)
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@BubblePopView.bubblecanvasview_onDrawImpl(this, canvas) }
        internal fun drawAimGuide(canvas: Canvas) = this@BubblePopView.bubblecanvasview_drawAimGuide(this, canvas)
        internal fun drawBubble(canvas: Canvas, cx: Float, cy: Float, r: Float, colorIdx: Int) = this@BubblePopView.bubblecanvasview_drawBubble(this, canvas, cx, cy, r, colorIdx)
    }
}
