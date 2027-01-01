package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import org.json.JSONArray
import org.json.JSONObject
import `in`.bluetext.dualcalculator.games.ArrowDuelView.*

internal class ArrowDuelStageHost(private val view: ArrowDuelView, private val ctx: GameContext) {
    fun host(home: () -> Unit): GameHostFrame {
        lateinit var stage: StageSession
        stage = StageSession(ctx, "Drag back to aim, release to fire, and defeat this opponent in the wind.",
            begin = { view.beginOpponent(stage.level.id) },
            freeze = { view.pauseGame() }, unfreeze = { view.resumeGame() })
        stage.saveRound = view::saveRoundState
        stage.loadRound = view::restoreRoundState
        view.session = stage
        return stage.host(view, home)
    }
}

internal fun ArrowDuelView.beginOpponent(opponentId: Int) {
    val canvas = gameCanvas
    canvas.opponent = opponentId.coerceIn(1, 10)
    canvas.ladderWins = canvas.opponent - 1
    canvas.matchScore = 0
    canvas.resultSubmitted = false; canvas.runComplete = false
    canvas.resultLabel = ""; canvas.roundBanner = "OPPONENT ${canvas.opponent} / 10"
    canvas.started = true
    canvas.restartMatch()
}

internal fun ArrowDuelView.saveRoundState(): String {
    val c = gameCanvas
    val terrain = JSONArray(); for (y in c.terrainY) terrain.put(y)
    val cloudX = JSONArray(); for (cloud in c.clouds) cloudX.put(cloud.x)
    val trailX = JSONArray(); for (x in c.arrow.trailX) trailX.put(x)
    val trailY = JSONArray(); for (y in c.arrow.trailY) trailY.put(y)
    return JSONObject().put("opponent", c.opponent).put("wins", c.ladderWins).put("bestOpponent", c.bestOpponent)
        .put("round", c.roundNumber).put("shotCount", c.shotCount).put("score", c.matchScore)
        .put("wind", c.wind).put("windLabel", c.windLabel).put("turnLeft", c.currentTurnLeft)
        .put("phase", c.phase.ordinal).put("phaseTimer", c.phaseTimer).put("started", c.started)
        .put("left", saveArcher(c.leftArcher)).put("right", saveArcher(c.rightArcher))
        .put("arrow", JSONObject().put("x", c.arrow.x).put("y", c.arrow.y).put("vx", c.arrow.vx).put("vy", c.arrow.vy)
            .put("active", c.arrow.active).put("owner", c.arrow.ownerLeft).put("count", c.arrow.trailCount)
            .put("next", c.arrow.trailNext).put("tx", trailX).put("ty", trailY))
        .put("terrain", terrain).put("clouds", cloudX)
        .put("ai", JSONArray().put(c.aiStartAngle).put(c.aiStartPower).put(c.aiTargetAngle).put(c.aiTargetPower))
        .put("drag", JSONArray().put(c.isDragging).put(c.dragStartX).put(c.dragStartY).put(c.dragCurX).put(c.dragCurY))
        .put("banner", c.roundBanner).toString()
}

private fun saveArcher(a: DuelArcher) = JSONObject().put("x", a.x).put("ground", a.groundY).put("hp", a.hp)
    .put("rounds", a.roundsWon).put("angle", a.aimAngle).put("power", a.aimPower).put("flash", a.hitFlash)

internal fun ArrowDuelView.restoreRoundState(json: String) {
    val root = JSONObject(json); val c = gameCanvas
    c.opponent = root.optInt("opponent", 1).coerceIn(1, 10); c.ladderWins = root.optInt("wins", 0)
    c.bestOpponent = root.optInt("bestOpponent", 0); c.roundNumber = root.optInt("round", 1).coerceAtLeast(1)
    c.shotCount = root.optInt("shotCount", 0).coerceAtLeast(0); c.matchScore = root.optInt("score", 0).coerceAtLeast(0)
    c.wind = root.optDouble("wind", 0.0).toFloat(); c.windLabel = root.optString("windLabel", "WIND CALM")
    c.currentTurnLeft = root.optBoolean("turnLeft", true)
    c.phase = Phase.values().getOrElse(root.optInt("phase", 0)) { Phase.PLAYER_AIM }
    c.phaseTimer = root.optDouble("phaseTimer", 0.0).toFloat().coerceAtLeast(0f)
    c.started = root.optBoolean("started", true); c.roundBanner = root.optString("banner", "")
    restoreArcher(c.leftArcher, root.optJSONObject("left")); restoreArcher(c.rightArcher, root.optJSONObject("right"))
    val a = root.optJSONObject("arrow") ?: JSONObject()
    c.arrow.x = a.optDouble("x", 0.0).toFloat(); c.arrow.y = a.optDouble("y", 0.0).toFloat()
    c.arrow.vx = a.optDouble("vx", 0.0).toFloat(); c.arrow.vy = a.optDouble("vy", 0.0).toFloat()
    c.arrow.active = a.optBoolean("active", false); c.arrow.ownerLeft = a.optBoolean("owner", true)
    c.arrow.trailCount = a.optInt("count", 0).coerceIn(0, c.arrow.trailX.size); c.arrow.trailNext = a.optInt("next", 0).mod(c.arrow.trailX.size)
    copyFloats(a.optJSONArray("tx"), c.arrow.trailX); copyFloats(a.optJSONArray("ty"), c.arrow.trailY)
    val terrain = root.optJSONArray("terrain")
    if (terrain != null) for (i in 0 until minOf(c.terrainY.size, terrain.length())) c.terrainY[i] = terrain.optDouble(i, c.terrainY[i].toDouble()).toFloat()
    val cloudX = root.optJSONArray("clouds")
    if (cloudX != null) for (i in 0 until minOf(c.clouds.size, cloudX.length())) c.clouds[i].x = cloudX.optDouble(i, c.clouds[i].x.toDouble()).toFloat()
    val ai = root.optJSONArray("ai")
    if (ai != null && ai.length() >= 4) { c.aiStartAngle = ai.optDouble(0).toFloat(); c.aiStartPower = ai.optDouble(1).toFloat(); c.aiTargetAngle = ai.optDouble(2).toFloat(); c.aiTargetPower = ai.optDouble(3).toFloat() }
    val drag = root.optJSONArray("drag")
    if (drag != null && drag.length() >= 5) { c.isDragging = drag.optBoolean(0); c.dragStartX = drag.optDouble(1).toFloat(); c.dragStartY = drag.optDouble(2).toFloat(); c.dragCurX = drag.optDouble(3).toFloat(); c.dragCurY = drag.optDouble(4).toFloat() }
    rebuildTerrainPath(c); c.lastFrameMs = android.os.SystemClock.uptimeMillis(); c.shownLeftHp = -1; c.shownRightHp = -1
    c.floatingTexts.clear(); c.hitstopTimer = 0f; c.feedbackTimer = 0f; gameCanvas.invalidate()
}

private fun restoreArcher(a: DuelArcher, saved: JSONObject?) {
    if (saved == null) return
    a.x = saved.optDouble("x", a.x.toDouble()).toFloat(); a.groundY = saved.optDouble("ground", a.groundY.toDouble()).toFloat()
    a.hp = saved.optInt("hp", 100).coerceIn(0, 100); a.roundsWon = saved.optInt("rounds", 0).coerceAtLeast(0)
    a.aimAngle = saved.optDouble("angle", 0.0).toFloat(); a.aimPower = saved.optDouble("power", 0.0).toFloat(); a.hitFlash = saved.optDouble("flash", 0.0).toFloat()
}

private fun copyFloats(source: JSONArray?, destination: FloatArray) {
    if (source == null) return
    for (i in 0 until minOf(source.length(), destination.size)) destination[i] = source.optDouble(i, 0.0).toFloat()
}

private fun rebuildTerrainPath(c: ArrowDuelView.DuelCanvasView) {
    c.terrainPath.reset(); c.terrainPath.moveTo(0f, c.worldH)
    for (i in 0..c.worldW.toInt() step 4) c.terrainPath.lineTo(i.toFloat(), c.terrainY[i])
    c.terrainPath.lineTo(c.worldW, c.terrainY[c.worldW.toInt()]); c.terrainPath.lineTo(c.worldW, c.worldH); c.terrainPath.close()
}
