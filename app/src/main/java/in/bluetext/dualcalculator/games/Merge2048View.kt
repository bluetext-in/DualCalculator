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
    private val renderer = Merge2048Renderer()
    private val grid = MergeGrid()
    private val side get() = grid.size
    private val pitch get() = 832f / side
    private var buffered = -1
    private var slideSeconds = 0f
    private var comboCount = 0
    private var skin = "default"
    internal var levelId = 3
    private val level get() = LevelRegistry.getLevels("n2048")[levelId - 1]
    private var heading = ""
    private val loop: GameLoop = GameLoop { dt ->
        val simDt = juice.update(dt)
        if (slideSeconds > 0f) slideSeconds = (slideSeconds - simDt).coerceAtLeast(0f)
        if (anyMergeAnim()) {
            for (r in 0 until side) for (c in 0 until side) if (popScale[r][c] > 1f) {
                popScale[r][c] = (popScale[r][c] - simDt * 2.4f).coerceAtLeast(1f)
            }
        }
        if (!anyMergeAnim() && buffered >= 0) {
            val direction = buffered
            buffered = -1
            move(direction)
        }
        invalidate()
    }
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
        if (slideSeconds > 0f) return true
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
        slideSeconds = 0f
        skin = (gameContext?.progression as? ProgressionService)?.selectedSkin("tile") ?: "default"
        renderer.setSkin(skin)
        juice.clear()
        addRandomTile(); addRandomTile()
        invalidate()
    }

    fun undoMove() {
        if (!canUndo) return
        for (r in 0 until side) prevBoard[r].copyInto(board[r])
        buffered = -1
        slideSeconds = 0f
        for (r in popScale.indices) popScale[r].fill(1f)
        grid.sourceA.fill(-1)
        grid.sourceB.fill(-1)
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
                comboCount++
                popScale[rr][cc] = 1.32f
                val cx = 124f + (cc + 0.5f) * pitch; val cy = 528f + (rr + 0.5f) * pitch
                juice.popup("+$merged", cx, cy - 20f, 0xFFFDE047.toInt())
                juice.spawn(cx, cy, renderer.colorFor(merged), 10, if (merged >= goalTile) ParticleKind.CONFETTI else ParticleKind.SPARK)
                if (merged >= 128) juice.shake(8f, 0.14f)
                val midi = (58 + (log2(merged.toDouble()).toInt() * 2) + comboCount - 1).coerceIn(58, 96)
                gameContext?.audio?.playNote(440.0 * 2.0.pow((midi - 69) / 12.0), 0.18)
                gameContext?.audio?.playSfx("pop", comboCount - 1)
                gameContext?.haptics?.medium()
                if (comboCount > 1) juice.popup("COMBO x$comboCount", cx, cy - 68f, 0xFF8FE8DD.toInt())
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
        comboCount = 0
        if (grid.slide(dir, onMerge)) {
            prevScore = snapScore; canUndo = true
            addRandomTile(); gameContext?.haptics?.light()
            gameContext?.audio?.playMaterial("wood")
            slideSeconds = 0.14f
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
        val slideProgress = if (slideSeconds <= 0f) 1f else 1f - slideSeconds / 0.14f
        renderer.draw(canvas, heading, score, bestScore, board, side, pitch, popScale,
            grid.sourceA, grid.sourceB, slideProgress, juice, 1080f, 1920f)
        viewport.endFrame(canvas)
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
