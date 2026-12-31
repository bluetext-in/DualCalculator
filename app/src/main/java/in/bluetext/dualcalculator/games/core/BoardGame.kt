package `in`.bluetext.dualcalculator.games.core

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import org.json.JSONObject
import java.util.concurrent.Future

internal val boardTitles = mapOf(
    "tictac" to "Tic Tac Toe",
    "connect4" to "Connect Four",
    "reversi" to "Reversi",
    "checkers" to "Checkers",
)

internal class BoardGame(val ctx: GameContext) : View(ctx.activity) {
    val id = ctx.gameDef.id
    val session = StageSession(ctx, "Pick a difficulty or play locally. Tap a square to move. Change variants before your first move.",
        ::reset, ::freeze, ::resume)
    val viewport = GameViewport(600f, 860f)
    val art = BoardArt()
    val materials = arrayOf("wood", "stone", "felt")
    var material = 0
    var variant = 0
    val options = when (id) {
        "tictac" -> arrayOf("3 × 3", "4 × 4")
        "checkers" -> arrayOf("Must jump", "Free choice")
        else -> arrayOf("")
    }
    private fun create(): BoardRules = when (id) {
        "tictac" -> LineRules(3 + variant)
        "connect4" -> LineRules(7, 6, 4, gravity = true)
        "reversi" -> ReversiRules
        "checkers" -> CheckerRules(variant == 0)
        else -> error("Missing board rules: $id")
    }
    var rules = create()
    var board = rules.initial()
    val history = mutableListOf<Position>()
    private val moves = mutableListOf<Int>()
    var legal = rules.moves(board)
    var selected = -1
    var hint = -1
    var status = ""
    var changed = 0L
    var duration = 300L
    private var active = false
    private var assisted = false
    private var generation = 0
    private var task: Future<*>? = null
    private val cpu get() = session.level.id != 4 && board.turn == -1
    private val advance = Runnable {
        if (active) {
            if (board.result != 0) finish() else if (cpu) think(false)
        }
    }

    init {
        session.saveRound = {
            JSONObject().put("variant", variant).put("material", material).put("help", assisted)
                .put("moves", moves.joinToString(",")).toString()
        }
        session.loadRound = { text ->
            val data = JSONObject(text)
            variant = data.getInt("variant")
            material = data.getInt("material")
            reset()
            assisted = data.getBoolean("help")
            for (token in data.getString("moves").split(',')) {
                if (token.isNotEmpty()) applyMove(token.toInt())
            }
            refresh()
        }
    }

    private fun freeze() {
        active = false
        generation++
        task?.cancel(true)
        task = null
        removeCallbacks(advance)
    }

    private fun resume() {
        active = true
        refresh()
    }

    private fun reset() {
        freeze()
        rules = create()
        board = rules.initial()
        moves.clear()
        history.clear()
        assisted = false
    }

    private fun refresh() {
        selected = board.chain
        hint = -1
        legal = if (board.result == 0) rules.moves(board) else emptyList()
        status = when (board.result) {
            2 -> "Draw"
            1 -> "Player 1 wins"
            -1 -> if (session.level.id == 4) "Player 2 wins" else "Computer wins"
            else -> if (cpu) "Thinking…" else if (board.turn == 1) "Player 1" else "Player 2"
        } + rules.status(board)
        changed = SystemClock.uptimeMillis()
        duration = if (id == "reversi") 620L else 300L
        invalidate()
        if (active && (board.result != 0 || cpu)) postDelayed(advance, if (cpu && board.result == 0) duration else duration + 700)
    }

    private fun think(help: Boolean) {
        val token = generation
        task = BoardAi.submit(rules, board, if (help) 3 else session.level.id) { move ->
            post {
                if (token == generation && active) {
                    task = null
                    if (help) {
                        hint = rules.destination(move)
                        if (id == "checkers") selected = move / 64
                        assisted = true
                        invalidate()
                    } else play(move)
                }
            }
        }
    }

    private fun applyMove(move: Int) {
        history.add(board)
        moves.add(move)
        board = rules.play(board, move)
    }

    private fun play(move: Int) {
        applyMove(move)
        ctx.audio.playMaterial(materials[material])
        ctx.haptics.light()
        refresh()
    }

    private fun finish() {
        val win = board.result == 1 || (session.level.id == 4 && board.result == -1)
        if (win && session.level.id != 4) {
            session.event("${id}_board_win")
            if (!assisted) session.event("${id}_board_clean")
            if (session.level.id == 3) session.event("${id}_board_hard")
        }
        session.finish(if (win) 1 else 0, win, if (assisted) 1 else 3)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = viewport.updateSize(w, h)
    override fun onDraw(canvas: android.graphics.Canvas) = art.draw(this, canvas)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!active || event.action != MotionEvent.ACTION_UP) return true
        val x = viewport.screenToLogicalX(event.x)
        val y = viewport.screenToLogicalY(event.y)
        if (x !in 0f..600f || y !in 0f..860f) return true
        when {
            y < 85 && x > 450 -> session.pauseCard()
            board.result != 0 -> return true
            y > 750 && x < 150 && history.isNotEmpty() -> {
                freeze()
                do {
                    board = history.removeAt(history.lastIndex)
                    moves.removeAt(moves.lastIndex)
                } while (cpu && history.isNotEmpty())
                assisted = true
                resume()
            }
            y > 750 && x >= 300 && x < 450 -> { material = (material + 1) % 3; invalidate() }
            cpu || task != null -> return true
            history.isNotEmpty() && SystemClock.uptimeMillis() - changed < duration -> return true
            y > 750 && x >= 450 && history.isEmpty() -> {
                variant = (variant + 1) % options.size
                reset()
                resume()
            }
            y > 750 && x >= 150 && x < 300 -> think(true)
            x >= 20 && x < 580 && y >= 135 && y < 695 -> {
                val col = ((x - 20) * rules.width / 560).toInt()
                val row = ((y - 135) * rules.height / 560).toInt()
                val cell = row * rules.width + col
                if (id == "checkers") checkerTap(cell)?.let(::play)
                else if (id == "connect4") legal.firstOrNull { it % rules.width == col }?.let(::play)
                else if (cell in legal) play(cell)
            }
        }
        return true
    }
}
