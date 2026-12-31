package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.core.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.random.Random

/**
 * Upgraded 2048 showcase view: uniform GameViewport scaling, pooled merge particles/popups,
 * musical pitch-by-value merge tones, haptics, undo snapshot, and JSON save/restore.
 */
class Merge2048View(
    context: Context,
    private val gameKey: String,
    private val onScore: (String, Int) -> Unit,
    private val gameContext: GameContext? = null
) : View(context), GameSession, PausableGame {

    private val viewport = GameViewport(1080f, 1920f)
    private val juice = (gameContext?.juice as? GameJuice) ?: GameJuice()
    private val grid = MergeGrid()
    private val side get() = grid.size
    private val pitch get() = 832f / side
    private var buffered = -1
    internal var levelId = 3
    private val level get() = LevelRegistry.getLevels("n2048")[levelId - 1]
    private var heading = ""
    private val loop: GameLoop = GameLoop { dt ->
        juice.update(dt)
        if (anyMergeAnim()) {
            for (r in 0 until side) for (c in 0 until side) if (popScale[r][c] > 1f) {
                popScale[r][c] = (popScale[r][c] - dt * 2.4f).coerceAtLeast(1f)
            } else if (buffered >= 0) {
                val direction = buffered
                buffered = -1
                move(direction)
            }
        }
        invalidate()
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    private val tileRect = RectF()
    private val board = grid.cells
    private val prevBoard = grid.previous
    private val popScale = Array(6) { FloatArray(6) { 1f } }
    private var prevScore = 0
    private var canUndo = false
    private var score = 0
    internal var bestScore = gameContext?.progression?.getBestScore(gameKey) ?: 0
    private var wonGoal = false
    private var goalTile = 2048
    private var dx0 = 0f; private var dy0 = 0f; private var paused = false
    internal var onEndCallback: ((EndSummary) -> Unit)? = null
    init {
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            viewport.updateInsets(bars.left, bars.top, bars.right, bars.bottom); insets
        }
        resetBoard()
    }

    private fun anyMergeAnim(): Boolean {
        for (r in 0 until side) for (c in 0 until side) if (popScale[r][c] > 1f) return true
        return false
    }
    fun resetBoard() {
        gameContext?.round?.reset()
        grid.size = level.params.getValue("size").toInt()
        goalTile = level.target
        heading = level.name
        buffered = -1
        for (r in board.indices) { board[r].fill(0); popScale[r].fill(1f) }
        score = 0; prevScore = 0; canUndo = false; wonGoal = false
        juice.clear()
        addRandomTile(); addRandomTile()
        invalidate()
    }

    fun undoMove() {
        if (!canUndo) return
        for (r in 0 until side) prevBoard[r].copyInto(board[r])
        buffered = -1
        wonGoal = false
        score = prevScore; canUndo = false
        gameContext?.audio?.playMaterial("wood")
        gameContext?.haptics?.light()
        invalidate()
    }

    private fun addRandomTile() {
        val pick = grid.spawn()
        if (pick >= 0) popScale[pick / side][pick % side] = 1.25f
    }

    private val onMerge: (Int, Int, Int) -> Unit = { rr, cc, merged ->
                score += merged
                popScale[rr][cc] = 1.32f
                val cx = 124f + (cc + 0.5f) * pitch; val cy = 528f + (rr + 0.5f) * pitch
                juice.popup("+$merged", cx, cy - 20f, 0xFFFDE047.toInt())
                juice.spawn(cx, cy, tileColor(merged), 10, if (merged >= goalTile) ParticleKind.CONFETTI else ParticleKind.SPARK)
                if (merged >= 128) juice.shake(8f, 0.14f)
                val midi = (58 + (log2(merged.toDouble()).toInt() * 2)).coerceIn(58, 96)
                gameContext?.audio?.playNote(440.0 * 2.0.pow((midi - 69) / 12.0), 0.18)
                gameContext?.haptics?.medium()
                if (merged >= goalTile && !wonGoal) {
                    wonGoal = true
                    gameContext?.audio?.playSfx("win")
                    gameContext?.haptics?.success()
                }
    }

    private fun move(dir: Int) {
        if (paused) return
        if (anyMergeAnim()) { buffered = dir; return }
        val snapScore = score
        if (grid.slide(dir, onMerge)) {
            prevScore = snapScore; canUndo = true
            addRandomTile(); gameContext?.haptics?.light()
            if (score > bestScore) bestScore = score
            invalidate()
            if (wonGoal || !hasMoves()) {
                pause()
                val stars = level.starsForScore(grid.highest)
                val progress = gameContext?.progression as? ProgressionService
                val reward = progress?.recordResultWithReward(gameKey, score, ScoreType.POINTS, levelId, stars, wonGoal, wonGoal, gameContext?.round)
                if (progress == null) onScore(gameKey, score)
                onEndCallback?.invoke(EndSummary(if (wonGoal) "YOU WIN!" else "NO MOVES", "Score", score,
                    bestScore, score >= bestScore && score > 0, stars, reward?.coins ?: 0, reward?.xp ?: 0))
            }
        }
    }

    private fun hasMoves(): Boolean {
        for (r in 0 until side) for (c in 0 until side) {
            val v = board[r][c]; if (v == 0) return true
            if (r + 1 < side && board[r + 1][c] == v) return true
            if (c + 1 < side && board[r][c + 1] == v) return true
        }
        return false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); viewport.updateSize(w, h) }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { dx0 = e.x; dy0 = e.y; return true }
        if (e.actionMasked == MotionEvent.ACTION_UP) {
            val dx = e.x - dx0; val dy = e.y - dy0
            if (abs(dx) > 35f || abs(dy) > 35f) move(if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 0) else (if (dy > 0) 3 else 2))
        }
        return true
    }
    override fun onDraw(canvas: Canvas) {
        viewport.beginFrame(canvas, 0xFF0F172A.toInt(), 0xFF1E1B4B.toInt())
        canvas.translate(juice.shakeX, juice.shakeY)
        textPaint.color = Color.WHITE; textPaint.textSize = 68f; canvas.drawText(heading, 540f, 270f, textPaint)
        textPaint.color = 0xFF94A3B8.toInt(); textPaint.textSize = 40f; canvas.drawText("SCORE $score   ·   BEST $bestScore", 540f, 360f, textPaint)
        paint.color = 0xFF1E293B.toInt(); tileRect.set(108f, 512f, 972f, 1376f); canvas.drawRoundRect(tileRect, 32f, 32f, paint)
        for (r in 0 until side) for (c in 0 until side) {
            val v = board[r][c]; val s = popScale[r][c]; val cx = 124f + (c + 0.5f) * pitch; val cy = 528f + (r + 0.5f) * pitch; val half = (pitch / 2 - 7f) * s
            paint.color = tileColor(v); tileRect.set(cx - half, cy - half, cx + half, cy + half); canvas.drawRoundRect(tileRect, 22f, 22f, paint)
            if (v > 0) { textPaint.color = if (v <= 4) 0xFF1F2937.toInt() else Color.WHITE; textPaint.textSize = if (v < 100) 72f else if (v < 1000) 58f else 48f; canvas.drawText("$v", cx, cy + textPaint.textSize * 0.35f, textPaint) }
        }
        juice.draw(canvas, 1080f, 1920f); viewport.endFrame(canvas)
    }
    private fun tileColor(v: Int): Int {
        val skin = (gameContext?.progression as? ProgressionService)?.selectedSkin("tile") ?: "default"
        if (v == 0) return 0xFF334155.toInt()
        return when (skin) {
            "tile_ocean" -> when (v) { 2 -> 0xFFBAE6FD.toInt(); 4 -> 0xFF7DD3FC.toInt(); 8 -> 0xFF38BDF8.toInt(); 16 -> 0xFF0EA5E9.toInt(); 32 -> 0xFF0284C7.toInt(); 64 -> 0xFF0369A1.toInt(); 128 -> 0xFF14B8A6.toInt(); 256 -> 0xFF0D9488.toInt(); else -> 0xFF0F766E.toInt() }
            "tile_sunset" -> when (v) { 2 -> 0xFFFDE68A.toInt(); 4 -> 0xFFFCD34D.toInt(); 8 -> 0xFFFBBF24.toInt(); 16 -> 0xFFFB923C.toInt(); 32 -> 0xFFF97316.toInt(); 64 -> 0xFFEA580C.toInt(); 128 -> 0xFFFB7185.toInt(); 256 -> 0xFFF43F5E.toInt(); else -> 0xFFBE123C.toInt() }
            else -> when (v) { 2 -> 0xFFEEE4DA.toInt(); 4 -> 0xFFEDE0C8.toInt(); 8 -> 0xFFF2B179.toInt(); 16 -> 0xFFF59563.toInt(); 32 -> 0xFFF67C5F.toInt(); 64 -> 0xFFF65E3B.toInt(); 128 -> 0xFFEDCF72.toInt(); 256 -> 0xFFEDCC61.toInt(); 512 -> 0xFFEDC850.toInt(); 1024 -> 0xFF0F766E.toInt(); else -> 0xFF6750A4.toInt() }
        }
    }
    override fun start() { paused = false; loop.start() }; override fun pause() { paused = true; loop.pause() }
    override fun resume() { paused = false; loop.resume() }; override fun restart() { resetBoard(); resume() }
    override fun dispose() { loop.stop() }; override fun pauseGame() = pause(); override fun resumeGame() = resume()
    override fun saveState(): String = JSONObject().put("score", score).put("levelId", levelId).put("board", JSONArray().apply { for (r in 0 until side) for (c in 0 until side) put(board[r][c]) }).toString()
    override fun restoreState(state: String) {
        val obj = JSONObject(state)
        levelId = obj.optInt("levelId", 3).coerceIn(1, 6)
        resetBoard()
        val arr = obj.optJSONArray("board") ?: return
        if (arr.length() != side * side) return
        score = obj.optInt("score", 0)
        for (r in 0 until side) for (c in 0 until side) board[r][c] = arr.optInt(r * side + c, 0)
        if (!hasMoves() || board.any { row -> row.any { it >= goalTile } }) resetBoard()
        invalidate()
    }
}
