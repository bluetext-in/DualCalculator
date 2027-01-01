package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.core.*
import org.json.JSONObject
import android.view.View
import android.widget.ScrollView

private fun PongView.showCard(card: View) {
    frame.showOverlay(ScrollView(context).apply {
        isFillViewport = true
        addView(card)
    })
}

internal fun PongView.savePong(): String = JSONObject()
    .put("rival", rival).put("difficulty", difficulty).put("unlocked", unlocked)
    .put("best", best).put("bestRally", bestRally).toString()

internal fun PongView.restorePong(state: String) {
    if (state.isBlank()) return
    val saved = JSONObject(state)
    unlocked = saved.optInt("unlocked", unlocked).coerceIn(unlocked, rivals.lastIndex)
    rival = saved.optInt("rival", 0).coerceIn(0, unlocked)
    difficulty = saved.optInt("difficulty", 1).coerceIn(0, GameDifficulty.entries.lastIndex)
    best = maxOf(best, saved.optInt("best", 0))
    bestRally = maxOf(bestRally, saved.optInt("bestRally", 0))
}

internal fun PongView.showPicker() {
    pause()
    showCard(GameOverlays.createStartCard(
        context, "Pong", ctx.gameDef.icon, best,
        levels = ctx.levels().take(unlocked + 1), selectedLevelId = rival + 1,
        selectedDifficulty = GameDifficulty.entries[difficulty], showDifficulty = true,
        howToSteps = listOf(HowToStep("↔", "Drag to add spin. Win at 7 to unlock the next rival.")),
        onSelectLevel = { rival = it - 1 }, onSelectDifficulty = { difficulty = it.ordinal },
        onStart = {
            vsAi = true
            modeButton.text = "Mode: vs AI"
            ctx.saveStore.saveSession(gameKey, this)
            restart()
        }
    ))
}

internal fun PongView.showPongPause() {
    pause()
    showCard(GameOverlays.createPauseCard(
        context, onResume = { frame.clearOverlay(); resume() }, onRestart = ::restart,
        onSettings = { showPicker() }, onExit = home
    ))
}

internal fun PongView.pongEvent(key: String) {
    AchievementRegistry.recordEvent(prefs, key)
}

internal fun PongView.finishPong(playerWon: Boolean) {
    val won = vsAi && playerWon
    val margin = if (won) playerScore - opponentScore else 0
    val level = ctx.levels()[rival]
    val stars = level.starsForScore(margin)
    if (won) {
        unlocked = maxOf(unlocked, (rival + 1).coerceAtMost(rivals.lastIndex))
        if (rival == rivals.lastIndex) pongEvent("pong_zenith")
        if (difficulty == GameDifficulty.HARD.ordinal) pongEvent("pong_hard")
        ctx.haptics.success()
    }
    val service = ctx.progression as ProgressionService
    val reward = if (vsAi) service.recordResultWithReward(
        gameKey, margin, ScoreType.WINS, level.id, stars, won, won
    ) else null
    val improved = margin > best
    best = maxOf(best, margin)
    ctx.saveStore.saveSession(gameKey, this)
    val summary = EndSummary(
        winnerText, if (vsAi) "Win margin" else "Winning score",
        if (vsAi) margin else maxOf(playerScore, opponentScore), best, improved,
        stars, reward?.coins ?: 0, reward?.xp ?: 0, won && rival < rivals.lastIndex
    )
    showCard(GameOverlays.createEndCard(
        context, summary, onRetry = ::restart,
        onNextLevel = if (summary.hasNextLevel) ({ rival++; restart() }) else null,
        onHome = home, ads = ctx.ads, onDoubleCoinsEarned = { service.grantBonus(0, it) }
    ))
}
