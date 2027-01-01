package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import org.json.JSONArray
import org.json.JSONObject

internal class BrickBreakerStageHost(private val view: BrickBreakerSpecView, private val ctx: GameContext) {
    fun host(home: () -> Unit): GameHostFrame {
        lateinit var stage: StageSession
        stage = StageSession(ctx, "Clear the reactor field. Use the paddle and launch controls; tactical boosters are limited.",
            begin = { view.startStage(stage.level.id) },
            freeze = { view.pauseGame() }, unfreeze = { view.resumeGame() })
        stage.saveRound = view::saveRoundState
        stage.loadRound = view::restoreRoundState
        view.session = stage
        return stage.host(view, home)
    }
}

internal fun BrickBreakerSpecView.startStage(stageId: Int) {
    buildLevel(resetAll = true)
    level = stageId.coerceIn(1, 30)
    buildLevel(resetAll = false)
    fieldView.invalidate()
}

internal fun BrickBreakerSpecView.settleStage(won: Boolean) {
    val active = session
    if (active != null) active.finish(score, won, metric = score, title = if (won) "Reactor clear" else "Run over", levelCompleted = won)
    else onScore(gameKey, score)
}

internal fun BrickBreakerSpecView.saveRoundState(): String {
    val state = JSONObject()
        .put("level", level).put("score", score).put("lives", lives).put("hits", hits)
        .put("paddleX", paddleX).put("paddleW", paddleW).put("ballX", ballX).put("ballY", ballY)
        .put("ballVx", ballVx).put("ballVy", ballVy).put("ballGlued", ballGlued)
        .put("wide", widePaddleRemaining).put("extra", extraLifeRemaining).put("wideTimer", widePaddleTimer)
        .put("combo", combo).put("comboTimer", comboTimer)
    val savedBricks = JSONArray()
    for (brick in bricks) savedBricks.put(JSONObject().put("hp", brick.hp).put("alive", brick.alive))
    return state.put("bricks", savedBricks).toString()
}

internal fun BrickBreakerSpecView.restoreRoundState(json: String) {
    val state = JSONObject(json)
    val savedLevel = state.optInt("level", 1).coerceIn(1, 30)
    level = savedLevel
    buildLevel(resetAll = false)
    score = state.optInt("score", 0).coerceAtLeast(0)
    lives = state.optInt("lives", 3).coerceIn(1, BrickBreakerSpecViewConsts.MAX_LIVES)
    hits = state.optInt("hits", 0).coerceAtLeast(0)
    paddleW = state.optDouble("paddleW", BrickBreakerSpecViewConsts.PADDLE_W_NORMAL.toDouble()).toFloat()
    paddleX = state.optDouble("paddleX", 0.0).toFloat().coerceIn(0f, BrickBreakerSpecViewConsts.FIELD_W - paddleW)
    ballX = state.optDouble("ballX", paddleX.toDouble()).toFloat()
    ballY = state.optDouble("ballY", BrickBreakerSpecViewConsts.PADDLE_Y.toDouble()).toFloat()
    ballVx = state.optDouble("ballVx", 0.0).toFloat(); ballVy = state.optDouble("ballVy", 0.0).toFloat()
    ballGlued = state.optBoolean("ballGlued", false)
    widePaddleRemaining = state.optInt("wide", 0).coerceAtLeast(0)
    extraLifeRemaining = state.optInt("extra", 0).coerceAtLeast(0)
    widePaddleTimer = state.optDouble("wideTimer", 0.0).toFloat().coerceAtLeast(0f)
    combo = state.optInt("combo", 0).coerceAtLeast(0); comboTimer = state.optDouble("comboTimer", 0.0).toFloat().coerceAtLeast(0f)
    val saved = state.optJSONArray("bricks") ?: JSONArray()
    aliveBricks = 0
    for (i in 0 until minOf(bricks.size, saved.length())) {
        val item = saved.optJSONObject(i) ?: continue
        val brick = bricks[i]
        brick.hp = item.optInt("hp", brick.hp).coerceAtLeast(0)
        brick.alive = item.optBoolean("alive", brick.alive)
        if (brick.alive) aliveBricks++
    }
    gameOver = false; runComplete = false; resultSubmitted = false
    particles.forEach { it.active = false }; floatingTexts.clear()
    updateBoosterButtons(); fieldView.invalidate()
}
