package `in`.bluetext.dualcalculator.games.core

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import org.json.JSONObject
import java.util.concurrent.Future

internal class BoardGame(val ctx: GameContext, private val onResult: () -> Unit) : View(ctx.activity) {
    val gameId = ctx.gameId
    val session = StageSession(ctx, boardInstructions(gameId), ::reset, ::freeze, ::resume)
    var ui = BoardLayout(false)
        private set
    var viewport = GameViewport(ui.width, ui.height)
        private set
    private val art = BoardArt(ctx.juice as GameJuice)
    val materials = arrayOf("wood", "stone", "felt")
    var material = 0
    val options = boardOptions(gameId)
    var round = BoardRound(gameId, 0, false)
        private set
    val rules get() = round.rules
    val board get() = round.board
    val legal get() = round.legal
    var selected = -1
    val hint get() = if (round.hintMove < 0) -1 else rules.destination(round.hintMove)
    var hintLabel = ""
    var status = ""
    var changed = 0L
    var duration = 300L
    var active = false
        private set
    private val hardDraw get() = gameId == "tictac" && session.level.id == 3 && board.result == 2
    private var hintOnResume = false
    private var generation = 0
    private var task: Future<*>? = null
    private val advance = Runnable {
        if (active) {
            if (board.result != 0) finish() else if (round.cpu) think(false)
        }
    }

    init {
        session.saveRound = {
            JSONObject().put("variant", round.variant).put("material", material)
                .put("assists", round.assists).put("usedHint", round.usedHint)
                .put("hint", round.hintMove).put("extraHints", round.extraHints)
                .put("moves", round.moveLog()).toString()
        }
        session.loadRound = { text ->
            val data = JSONObject(text)
            val variant = data.getInt("variant")
            val surface = data.getInt("material")
            require(variant in options.indices && surface in materials.indices)
            val restored = BoardRound(gameId, variant, session.level.id == 4)
            restored.restore(data.getString("moves"), data.optInt("assists", if (data.optBoolean("help")) 1 else 0),
                data.optBoolean("usedHint"), data.optInt("hint", -1))
            restored.extraHints = data.optBoolean("extraHints")
            round = restored
            material = surface
            refresh()
        }
    }

    private fun freeze() {
        active = false
        generation++
        task?.cancel(true)
        task = null
        art.clear()
        removeCallbacks(advance)
    }

    private fun resume() {
        active = true
        refresh()
        if (hintOnResume) {
            hintOnResume = false
            think(true)
        }
    }

    private fun reset() {
        freeze()
        hintOnResume = false
        round = BoardRound(gameId, round.variant, session.level.id == 4)
    }

    private fun refresh() {
        selected = if (gameId == "checkers" && round.hintMove >= 0) round.hintMove / 64 else board.chain
        hintLabel = when {
            round.cpu || board.result != 0 || hint >= 0 -> ""
            round.freeHint -> "Hint"
            ctx.ads.isRewardedReady() -> "Ad: Hints"
            else -> ""
        }
        status = when (board.result) {
            2 -> if (hardDraw) "Draw · Hard cleared" else "Draw"
            1 -> "Player 1 wins"
            -1 -> if (round.local) "Player 2 wins" else "Computer wins"
            else -> if (round.cpu) "Thinking…" else if (board.turn == 1) "Player 1" else "Player 2"
        } + rules.status(board)
        changed = SystemClock.uptimeMillis()
        duration = if (gameId == "reversi") 620L else 300L
        invalidate()
        removeCallbacks(advance)
        if (active && (board.result != 0 || round.cpu)) postDelayed(advance, if (round.cpu) duration else duration + 700)
    }

    private fun requestHint() {
        if (hintLabel.isEmpty()) return
        if (round.freeHint) return think(true)
        if (!ctx.ads.isRewardedReady()) return refresh()
        val current = round
        ctx.ads.showRewarded("${gameId}_hints", { current.extraHints = true }, {
            if (round === current && current.extraHints && isAttachedToWindow) {
                if (active) think(true) else hintOnResume = true
            }
        })
    }

    private fun think(help: Boolean) {
        val token = generation
        task = BoardAi.submit(rules, board, if (help) 3 else session.level.id) { move ->
            post {
                if (token == generation && active) {
                    task = null
                    if (help) {
                        round.hint(move)
                        hintLabel = ""
                        if (gameId == "checkers") selected = move / 64
                        invalidate()
                    } else play(move)
                }
            }
        }
    }

    private fun play(move: Int) {
        round.play(move)
        ctx.audio.playMaterial(materials[material])
        ctx.haptics.light()
        refresh()
        art.onMove(round, changed)
    }

    private fun finish() {
        val win = board.result == 1 || (round.local && board.result == -1)
        if (win && !round.local) {
            session.event("${gameId}_board_win")
            if (round.assists == 0) session.event("${gameId}_board_clean")
        }
        if ((win || hardDraw) && session.level.id == 3) session.event("${gameId}_board_hard")
        session.finish(if (win) 1 else 0, win, round.starMetric, status, levelCompleted = win || hardDraw)
        onResult()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        ui = BoardLayout(w > 1.32f * h)
        viewport = GameViewport(ui.width, ui.height).apply { updateSize(w, h) }
    }
    override fun onDraw(canvas: android.graphics.Canvas) = art.draw(this, canvas)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!active || event.action != MotionEvent.ACTION_UP) return true
        val x = viewport.screenToLogicalX(event.x)
        val y = viewport.screenToLogicalY(event.y)
        val boardY = y - ui.boardShift
        when {
            ui.pause.contains(x, y) -> session.pauseCard()
            board.result != 0 -> return true
            ui.undo.contains(x, y) && round.previous != null -> {
                freeze()
                round.undo()
                resume()
            }
            ui.surface.contains(x, y) -> {
                material = (material + 1) % materials.size
                ctx.audio.playMaterial(materials[material])
                invalidate()
            }
            round.cpu || task != null -> return true
            round.previous != null && SystemClock.uptimeMillis() - changed < duration -> return true
            ui.variant.contains(x, y) && round.previous == null && options.size > 1 -> {
                round = BoardRound(gameId, (round.variant + 1) % options.size, round.local)
                refresh()
            }
            ui.hint.contains(x, y) -> requestHint()
            x >= 20 && x < 580 && boardY >= 135 && boardY < 695 -> moveAt(x, boardY)?.let(::play)
        }
        return true
    }
}
