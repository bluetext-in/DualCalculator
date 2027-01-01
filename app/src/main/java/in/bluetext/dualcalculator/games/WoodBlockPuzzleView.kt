package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import kotlin.random.Random

class WoodBlockPuzzleView(
    context: Context,
    internal val ctx: `in`.bluetext.dualcalculator.games.core.GameContext
) : LinearLayout(context) {
    internal val session = `in`.bluetext.dualcalculator.games.core.StageSession(ctx,
        "Clear lines and squares. Select a piece to rotate it once per round.", { resetGame() }, {}, {})
    internal val juice = ctx.juice as? `in`.bluetext.dualcalculator.games.core.GameJuice
    internal var combo = 0
    internal var rotateAvailable = true
    data class BlockShape(val cells: List<Pair<Int, Int>>, val color: Int)
    data class TrayPiece(val shape: BlockShape, var placed: Boolean = false)
    internal val gridSize = 9
    internal val board = Array(gridSize) { IntArray(gridSize) } // 0 = empty, else color
    internal val tray = arrayOfNulls<TrayPiece>(3)
    internal var selectedTrayIndex: Int = -1
    internal var score: Int = 0
    internal var gameOver: Boolean = false
    internal var toneGenerator: ToneGenerator? = null
    internal lateinit var scoreText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var canvasView: BoardCanvasView
    internal val shapes: List<BlockShape> = listOf(
        // Singles & small lines
        BlockShape(listOf(0 to 0), 0xFFD4A373.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1), 0xFFBC8A5F.toInt()),
        BlockShape(listOf(0 to 0, 1 to 0), 0xFFBC8A5F.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2), 0xFFA47148.toInt()),
        BlockShape(listOf(0 to 0, 1 to 0, 2 to 0), 0xFFA47148.toInt()),
        // 4-cell lines
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), 0xFF8B5E34.toInt()),
        BlockShape(listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), 0xFF8B5E34.toInt()),
        // Squares
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), 0xFFC68B59.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2, 2 to 0, 2 to 1, 2 to 2), 0xFF7F4F24.toInt()),
        // L-shapes (small)
        BlockShape(listOf(0 to 0, 1 to 0, 1 to 1), 0xFFB07D62.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 0), 0xFFB07D62.toInt()),
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 1), 0xFFB07D62.toInt()),
        BlockShape(listOf(0 to 1, 1 to 0, 1 to 1), 0xFFB07D62.toInt()),
        // T-shape
        BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), 0xFF9C6644.toInt()),
        // Z/S shapes
        BlockShape(listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), 0xFFCC9966.toInt()),
        BlockShape(listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1), 0xFFCC9966.toInt())
    )
    init { initView() }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
    internal inner class BoardCanvasView(context: Context) : View(context) {
        internal val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5D4037.toInt() }
        internal val cellLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8D6E63.toInt() }
        internal val cellDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF795548.toInt() }
        internal val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF3E2723.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        internal val subgridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2B1B17.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        internal val trayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4E342E.toInt() }
        internal val selectedTrayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFD54F.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        internal val previewPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        internal val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = WoodBlockMaterials.grainShader(context)
            alpha = 52
        }
        internal val bevelLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x9FFFF2C6.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        internal val bevelShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x770F0906
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        internal val previewGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x664FFFE1
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        internal val rect = RectF()
        internal val owner: WoodBlockPuzzleView get() = this@WoodBlockPuzzleView
        internal var feedbackUntil = 0L
        internal var lastFrameAt = 0L
        internal var boardLeft = 0f
        internal var boardTop = 0f
        internal var boardSize = 0f
        internal var cellSize = 0f
        internal var trayTop = 0f
        internal var trayHeight = 0f
        internal var trayWidth = 0f
        internal var draggingIndex = -1
        internal var dragX = 0f
        internal var dragY = 0f
        internal var hoverRow = -1
        internal var hoverCol = -1
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@WoodBlockPuzzleView.boardcanvasview_onDrawImpl(this, canvas) }
        internal fun drawPieceInBox(canvas: Canvas, shape: BlockShape, left: Float, top: Float, w: Float, h: Float) = this@WoodBlockPuzzleView.boardcanvasview_drawPieceInBox(this, canvas, shape, left, top, w, h)
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (gameOver) return super.onTouchEvent(event)
            val x = event.x
            val y = event.y

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Check tray touch
                    if (y >= trayTop && y <= trayTop + trayHeight) {
                        val idx = (x / trayWidth).toInt().coerceIn(0, 2)
                        val piece = tray[idx]
                        if (piece != null && !piece.placed) {
                            selectedTrayIndex = idx
                            draggingIndex = idx
                            dragX = x
                            dragY = y
                            updateHover(x, y)
                            playTone(ToneGenerator.TONE_PROP_BEEP2, 30)
                            invalidate()
                            return true
                        }
                    }
                    // Check board touch when a piece is already selected (tap-to-place)
                    if (selectedTrayIndex in tray.indices &&
                        x in boardLeft..(boardLeft + boardSize) &&
                        y in boardTop..(boardTop + boardSize)
                    ) {
                        val col = ((x - boardLeft) / cellSize).toInt().coerceIn(0, gridSize - 1)
                        val row = ((y - boardTop) / cellSize).toInt().coerceIn(0, gridSize - 1)
                        placePiece(selectedTrayIndex, row, col)
                        return true
                    }
                }

                MotionEvent.ACTION_MOVE -> {
                    if (draggingIndex in tray.indices) {
                        dragX = x
                        dragY = y
                        updateHover(x, y)
                        invalidate()
                        return true
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (draggingIndex in tray.indices) {
                        val idx = draggingIndex
                        if (hoverRow in 0 until gridSize && hoverCol in 0 until gridSize) {
                            placePiece(idx, hoverRow, hoverCol)
                        }
                        draggingIndex = -1
                        hoverRow = -1
                        hoverCol = -1
                        invalidate()
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }
        internal fun updateHover(x: Float, y: Float) = this@WoodBlockPuzzleView.boardcanvasview_updateHover(this, x, y)
    }
}
