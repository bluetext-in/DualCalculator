package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import org.json.JSONArray
import org.json.JSONObject

internal class AsteroidsStageHost(private val view: AsteroidsFieldView, private val ctx: GameContext) {
    fun host(home: () -> Unit): GameHostFrame {
        lateinit var stage: StageSession
        stage = StageSession(ctx, "Pilot, rotate, thrust and fire. Clear the rocks and UFO to complete the sector.",
            begin = { view.beginStage(stage.level.id) },
            freeze = { view.pauseGame() }, unfreeze = { view.resumeGame() })
        stage.saveRound = view::saveRoundState
        stage.loadRound = view::restoreRoundState
        view.session = stage
        return stage.host(view, home)
    }
}

internal fun AsteroidsFieldView.beginStage(stageId: Int) {
    resetGame(stageId)
    started = true
    updateHud()
}

internal fun AsteroidsFieldView.settleAsteroidsStage(won: Boolean) {
    val active = session
    if (active != null) active.finish(score, won, metric = score, title = if (won) "Sector clear" else "Ship lost", levelCompleted = won)
    else onScore(gameKey, score)
}

internal fun AsteroidsFieldView.saveRoundState(): String {
    val state = JSONObject().put("level", level).put("score", score).put("lives", lives)
        .put("shields", shieldsLeft).put("blasts", blastsLeft).put("started", started)
        .put("combo", combo).put("comboTimer", comboTimer).put("fireCooldown", fireCooldown)
        .put("blastTimer", blastWaveTimer).put("blastX", blastWaveX).put("blastY", blastWaveY)
        .put("hitstop", hitstopTimer).put("shake", shakeTimer).put("shakeMagnitude", shakeMagnitude)
        .put("ship", JSONObject().put("x", ship.x).put("y", ship.y).put("vx", ship.vx)
            .put("vy", ship.vy).put("angle", ship.angle).put("shield", ship.shieldTimer))
        .put("ufo", JSONObject().put("x", ufo.x).put("y", ufo.y).put("vx", ufo.vx)
            .put("shot", ufo.shotTimer).put("active", ufo.active))
    val savedRocks = JSONArray()
    for (r in rocks) savedRocks.put(JSONObject().put("x", r.x).put("y", r.y).put("vx", r.vx).put("vy", r.vy).put("r", r.r).put("seed", r.seed).put("active", r.active))
    val savedBullets = JSONArray()
    for (b in bullets) savedBullets.put(JSONObject().put("x", b.x).put("y", b.y).put("vx", b.vx).put("vy", b.vy).put("life", b.life).put("hostile", b.hostile).put("active", b.active))
    return state.put("rocks", savedRocks).put("bullets", savedBullets).toString()
}

internal fun AsteroidsFieldView.restoreRoundState(json: String) {
    val state = JSONObject(json)
    level = state.optInt("level", 1).coerceIn(1, 30); score = state.optInt("score", 0).coerceAtLeast(0)
    lives = state.optInt("lives", 3).coerceIn(1, 9); shieldsLeft = state.optInt("shields", 2).coerceAtLeast(0)
    blastsLeft = state.optInt("blasts", 1).coerceAtLeast(0); combo = state.optInt("combo", 0).coerceAtLeast(0)
    comboTimer = state.optDouble("comboTimer", 0.0).toFloat().coerceAtLeast(0f)
    fireCooldown = state.optDouble("fireCooldown", 0.0).toFloat().coerceAtLeast(0f)
    blastWaveTimer = state.optDouble("blastTimer", 0.0).toFloat().coerceAtLeast(0f)
    blastWaveX = state.optDouble("blastX", 0.0).toFloat(); blastWaveY = state.optDouble("blastY", 0.0).toFloat()
    hitstopTimer = state.optDouble("hitstop", 0.0).toFloat().coerceAtLeast(0f)
    shakeTimer = state.optDouble("shake", 0.0).toFloat().coerceAtLeast(0f)
    shakeMagnitude = state.optDouble("shakeMagnitude", 0.0).toFloat().coerceAtLeast(0f)
    val savedShip = state.optJSONObject("ship") ?: JSONObject()
    ship.x = savedShip.optDouble("x", 300.0).toFloat(); ship.y = savedShip.optDouble("y", 225.0).toFloat()
    ship.vx = savedShip.optDouble("vx", 0.0).toFloat(); ship.vy = savedShip.optDouble("vy", 0.0).toFloat()
    ship.angle = savedShip.optDouble("angle", -1.57).toFloat(); ship.shieldTimer = savedShip.optDouble("shield", 0.0).toFloat()
    val savedUfo = state.optJSONObject("ufo") ?: JSONObject()
    ufo.x = savedUfo.optDouble("x", 0.0).toFloat(); ufo.y = savedUfo.optDouble("y", 0.0).toFloat()
    ufo.vx = savedUfo.optDouble("vx", 0.0).toFloat(); ufo.shotTimer = savedUfo.optDouble("shot", 1.0).toFloat()
    ufo.active = savedUfo.optBoolean("active", false)
    readActors(state.optJSONArray("rocks"), state.optJSONArray("bullets"))
    gameOver = false; runComplete = false; resultSubmitted = false; started = state.optBoolean("started", true)
    rotLeftHeld = false; rotRightHeld = false; thrustHeld = false; fireHeld = false; lastFrameMs = System.currentTimeMillis()
    updateHud(); arenaView.invalidate()
}

private fun AsteroidsFieldView.readActors(savedRocks: JSONArray?, savedBullets: JSONArray?) {
    for (i in rocks.indices) {
        val item = savedRocks?.optJSONObject(i)
        val r = rocks[i]; r.active = item?.optBoolean("active", false) ?: false
        if (item != null) { r.x = item.optDouble("x", 0.0).toFloat(); r.y = item.optDouble("y", 0.0).toFloat(); r.vx = item.optDouble("vx", 0.0).toFloat(); r.vy = item.optDouble("vy", 0.0).toFloat(); r.r = item.optDouble("r", 0.0).toFloat(); r.seed = item.optDouble("seed", 0.0).toFloat() }
    }
    for (i in bullets.indices) {
        val item = savedBullets?.optJSONObject(i)
        val b = bullets[i]; b.active = item?.optBoolean("active", false) ?: false
        if (item != null) { b.x = item.optDouble("x", 0.0).toFloat(); b.y = item.optDouble("y", 0.0).toFloat(); b.vx = item.optDouble("vx", 0.0).toFloat(); b.vy = item.optDouble("vy", 0.0).toFloat(); b.life = item.optDouble("life", 0.0).toFloat(); b.hostile = item.optBoolean("hostile", false) }
    }
}
