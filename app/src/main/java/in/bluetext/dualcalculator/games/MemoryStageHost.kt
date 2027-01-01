package `in`.bluetext.dualcalculator.games

import android.os.SystemClock
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import org.json.JSONArray
import org.json.JSONObject

internal class MemoryStageHost(private val view: MemoryView, private val ctx: GameContext) {
    fun host(home: () -> Unit): GameHostFrame {
        lateinit var stage: StageSession
        stage = StageSession(ctx, "Turn over two cards. Match every pair in as few moves as possible.",
            begin = { view.game.beginStage(stage.level.id) },
            freeze = { view.pauseGame() }, unfreeze = { view.resumeGame() })
        view.game.stageSession = stage
        stage.saveRound = view.game::saveRoundState
        stage.loadRound = view.game::restoreRoundState
        view.session = stage
        return stage.host(view, home)
    }
}

internal fun MemoryCanvasView.saveRoundState(): String {
    val deck = JSONArray()
    for (i in 0 until 36) deck.put(JSONArray().put(motifs[i]).put(shown[i]).put(matched[i]).put(flip[i]).put(flipDir[i]))
    val hideRemaining = (hideAt - SystemClock.uptimeMillis()).coerceAtLeast(0L)
    return JSONObject().put("count", count).put("pairs", pairs).put("theme", theme).put("moves", moves)
        .put("matches", matches).put("first", first).put("second", second).put("started", started)
        .put("mismatch", mismatch).put("hideRemaining", hideRemaining).put("score", score).put("stars", stars)
        .put("resultSent", resultSent).put("deck", deck).put("endLabel", endLabel).put("title", title).toString()
}

internal fun MemoryCanvasView.restoreRoundState(json: String) {
    val state = JSONObject(json); count = state.optInt("count", 16).let { if (it == 25 || it == 36) it else 16 }
    pairs = state.optInt("pairs", count / 2).coerceIn(1, 18); theme = state.optInt("theme", 0).coerceIn(0, 2)
    moves = state.optInt("moves", 0).coerceAtLeast(0); matches = state.optInt("matches", 0).coerceIn(0, pairs)
    first = state.optInt("first", -1).coerceIn(-1, count - 1); second = state.optInt("second", -1).coerceIn(-1, count - 1)
    started = state.optBoolean("started", true); mismatch = state.optBoolean("mismatch", false)
    hideAt = SystemClock.uptimeMillis() + state.optLong("hideRemaining", 0L).coerceAtLeast(0L)
    score = state.optInt("score", 0).coerceAtLeast(0); stars = state.optInt("stars", 0).coerceIn(0, 3)
    resultSent = state.optBoolean("resultSent", false); endLabel = state.optString("endLabel", ""); title = state.optString("title", title)
    val deck = state.optJSONArray("deck")
    for (i in 0 until 36) {
        val card = deck?.optJSONArray(i)
        if (card != null) {
            motifs[i] = card.optInt(0, i / 2); shown[i] = card.optBoolean(1, false); matched[i] = card.optBoolean(2, false)
            flip[i] = card.optDouble(3, 0.0).toFloat().coerceIn(0f, 1f); flipDir[i] = card.optDouble(4, 0.0).toFloat().coerceIn(-1f, 1f)
        } else { motifs[i] = i / 2; shown[i] = false; matched[i] = false; flip[i] = 0f; flipDir[i] = 0f }
    }
    paused = false; lastFrame = SystemClock.uptimeMillis(); shownMoves = -1; shownMatches = -1; shownStars = -1; shownPairs = -1
    refreshAfterRestore(); invalidate()
}

private fun MemoryCanvasView.refreshAfterRestore() {
    hud = "MOVES $moves   ·   PAIRS $matches / $pairs   ·   STARS $stars"
    shownMoves = moves; shownMatches = matches; shownStars = stars; shownPairs = pairs
}
