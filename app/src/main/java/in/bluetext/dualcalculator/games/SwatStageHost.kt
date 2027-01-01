package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import org.json.JSONArray
import org.json.JSONObject
import android.os.SystemClock

internal class SwatStageHost(private val view: SwatView, private val ctx: GameContext) {
    fun host(home: () -> Unit): GameHostFrame {
        lateinit var stage: StageSession
        stage = StageSession(ctx, "Tap the live insects for streak points; decoys cost time.",
            begin = { view.game.beginStage(stage.level.id) },
            freeze = { view.pauseGame() }, unfreeze = { view.resumeGame() })
        view.game.stageSession = stage
        stage.saveRound = view.game::saveRoundState
        stage.loadRound = view.game::restoreRoundState
        view.session = stage
        return stage.host(view, home)
    }
}

internal fun SwatCanvasView.saveRoundState(): String {
    val savedTargets = JSONArray()
    for (t in targets) savedTargets.put(JSONObject().put("x", t.x).put("y", t.y).put("vx", t.vx)
        .put("vy", t.vy).put("active", t.active).put("decoy", t.decoy).put("phase", t.phase))
    val savedSplats = JSONArray()
    for (i in splatLife.indices) savedSplats.put(JSONArray().put(splatX[i]).put(splatY[i]).put(splatLife[i]).put(splatColor[i]))
    return JSONObject().put("stage", stageLevel).put("score", score).put("streak", streak).put("time", timeLeft)
        .put("started", started).put("resultSent", resultSent).put("best", best).put("liveCount", liveCount)
        .put("shake", shake).put("splatNext", splatNext)
        .put("popRemaining", (popUntil - SystemClock.uptimeMillis()).coerceAtLeast(0L)).put("popText", popText)
        .put("targets", savedTargets).put("splats", savedSplats).toString()
}

internal fun SwatCanvasView.restoreRoundState(json: String) {
    val state = JSONObject(json); stageLevel = state.optInt("stage", 1).coerceIn(1, 30)
    score = state.optInt("score", 0).coerceAtLeast(0); streak = state.optInt("streak", 0).coerceAtLeast(0)
    timeLeft = state.optDouble("time", 30.0).toFloat().coerceIn(0f, 30f)
    started = state.optBoolean("started", true); resultSent = state.optBoolean("resultSent", false)
    best = state.optInt("best", 0).coerceAtLeast(0); liveCount = state.optInt("liveCount", 3).coerceIn(3, 6)
    shake = state.optDouble("shake", 0.0).toFloat().coerceIn(0f, 1f); splatNext = state.optInt("splatNext", 0).coerceAtLeast(0)
    popUntil = SystemClock.uptimeMillis() + state.optLong("popRemaining", 0L).coerceAtLeast(0L); popText = state.optString("popText", "")
    val savedTargets = state.optJSONArray("targets")
    for (i in targets.indices) {
        val item = savedTargets?.optJSONObject(i) ?: JSONObject()
        val t = targets[i]; t.x = item.optDouble("x", 0.5).toFloat(); t.y = item.optDouble("y", 0.5).toFloat()
        t.vx = item.optDouble("vx", 0.0).toFloat(); t.vy = item.optDouble("vy", 0.0).toFloat()
        t.active = item.optBoolean("active", false); t.decoy = item.optBoolean("decoy", false); t.phase = item.optDouble("phase", 0.0).toFloat()
    }
    val splats = state.optJSONArray("splats")
    for (i in splatLife.indices) {
        val item = splats?.optJSONArray(i)
        splatLife[i] = item?.optDouble(2, 0.0)?.toFloat()?.coerceAtLeast(0f) ?: 0f
        if (item != null) { splatX[i] = item.optDouble(0, 0.0).toFloat(); splatY[i] = item.optDouble(1, 0.0).toFloat(); splatColor[i] = item.optInt(3, 0) }
    }
    paused = false; lastFrame = SystemClock.uptimeMillis(); shownScore = -1; shownSecond = -1; shownStreak = -1; invalidate()
}
