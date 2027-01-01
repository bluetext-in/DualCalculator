package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import org.json.JSONArray
import org.json.JSONObject

internal class SnakeStageHost(private val view: SnakeView, private val ctx: GameContext) {
    fun host(home: () -> Unit): GameHostFrame {
        lateinit var stage: StageSession
        stage = StageSession(ctx, "Swipe to steer. Eat five signals to clear the maze; do not reverse into your trail.",
            begin = { view.game.beginStage(stage.level.id) },
            freeze = { view.pauseGame() }, unfreeze = { view.resumeGame() })
        view.game.stageSession = stage
        stage.saveRound = view.game::saveRoundState
        stage.loadRound = view.game::restoreRoundState
        view.session = stage
        return stage.host(view, home)
    }
}

internal fun SnakeCanvasView.saveRoundState(): String {
    val body = JSONArray(); for (i in 0 until length) body.put(JSONArray().put(rows[i]).put(cols[i]))
    val wallData = JSONArray(); for (wall in walls) wallData.put(wall)
    val particles = JSONArray()
    for (i in pLife.indices) particles.put(JSONArray().put(pX[i]).put(pY[i]).put(pLife[i]).put(pColor[i]))
    return JSONObject().put("level", level).put("score", score).put("foodCount", foodCount).put("length", length)
        .put("body", body).put("walls", wallData).put("foodR", foodR).put("foodC", foodC).put("foodKind", foodKind)
        .put("dirR", dirR).put("dirC", dirC).put("queuedR", queuedR).put("queuedC", queuedC)
        .put("started", started).put("alive", alive).put("resultSent", resultSent).put("accumulator", accumulator)
        .put("prevR", prevHeadR).put("prevC", prevHeadC).put("pNext", pNext).put("particles", particles).toString()
}

internal fun SnakeCanvasView.restoreRoundState(json: String) {
    val state = JSONObject(json); level = state.optInt("level", 1).coerceIn(1, 12)
    val body = state.optJSONArray("body") ?: JSONArray()
    length = body.length().coerceIn(3, rows.size)
    for (i in 0 until length) {
        val part = body.optJSONArray(i) ?: JSONArray()
        rows[i] = part.optInt(0, 6).coerceIn(0, 15); cols[i] = part.optInt(1, 6).coerceIn(0, 15)
    }
    val wallData = state.optJSONArray("walls") ?: JSONArray()
    for (i in walls.indices) walls[i] = wallData.optBoolean(i, false)
    score = state.optInt("score", 0).coerceAtLeast(0); foodCount = state.optInt("foodCount", 0).coerceAtLeast(0)
    foodR = state.optInt("foodR", 3).coerceIn(0, 15); foodC = state.optInt("foodC", 9).coerceIn(0, 15)
    foodKind = state.optInt("foodKind", 0).coerceIn(0, 1)
    dirR = state.optInt("dirR", 0); dirC = state.optInt("dirC", 1)
    queuedR = state.optInt("queuedR", dirR); queuedC = state.optInt("queuedC", dirC)
    started = state.optBoolean("started", true); alive = state.optBoolean("alive", true)
    resultSent = state.optBoolean("resultSent", false); accumulator = state.optDouble("accumulator", 0.0).toFloat().coerceIn(0f, 0.3f)
    prevHeadR = state.optDouble("prevR", rows[0].toDouble()).toFloat(); prevHeadC = state.optDouble("prevC", cols[0].toDouble()).toFloat()
    pNext = state.optInt("pNext", 0).coerceAtLeast(0); restoreSnakeParticles(state.optJSONArray("particles"))
    lastFrame = android.os.SystemClock.uptimeMillis(); paused = false; invalidate()
}

private fun SnakeCanvasView.restoreSnakeParticles(saved: JSONArray?) {
    for (i in pLife.indices) {
        val part = saved?.optJSONArray(i)
        if (part == null) { pLife[i] = 0f; continue }
        pX[i] = part.optDouble(0, 0.0).toFloat(); pY[i] = part.optDouble(1, 0.0).toFloat()
        pLife[i] = part.optDouble(2, 0.0).toFloat().coerceAtLeast(0f); pColor[i] = part.optInt(3, 0)
    }
}
