package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.os.SystemClock
import `in`.bluetext.dualcalculator.games.core.*
import `in`.bluetext.dualcalculator.games.BallRunView.*
import kotlin.math.floor

internal fun BallRunView.resetWorld() {
    dragging = false; bufferedSwipeDir = 0; swipeTargetLane = -1f
    elapsed = 0f; pos = 0f; lanePos = 2f; ballRoll = 0f
    gems = 0; bonus = 0; hasShield = false; boostTimer = 0f
    hitstopTimer = 0f; shakeTimer = 0f; shakeIntensity = 0f
    ballSquash = 0f
    gameOverReason = ""; gameOverSummary = "BEST $bestScore"
    zoneIndex = (currentLevelId - 1) % zones.size
    speedLevel = 1; zoneBannerTimer = 2f; coyoteTimer = 0f; nearMissRow = -1
    juice.clear(); rows.clear()
    for (particle in particles) particle.active = false
    lastGeneratedRow = -1
    rowPoolUsed = BallRunViewConsts.VISIBLE_ROWS + 7
    for (i in 0 until rowPoolUsed) {
        generateRow(i, rowPool[i])
        rows.add(rowPool[i])
        lastGeneratedRow = i
    }
    lastFrameMs = SystemClock.uptimeMillis()
}

internal fun BallRunView.startGame() {
    gameContext?.round?.reset()
    resetWorld()
    ballSkin = (gameContext?.progression as? ProgressionService)?.selectedSkin("ball") ?: "default"
    canvasView.updateBallMaterials()
    state = GameState.PLAYING
    gameContext?.audio?.playSfx("click") ?: playSfx(android.media.ToneGenerator.TONE_PROP_ACK, 80)
}

internal fun BallRunView.continueRun() {
    state = GameState.PLAYING
    hasShield = true
    coyoteTimer = 0.25f
    val ballRow = floor(pos + BallRunViewConsts.BALL_Z).toInt()
    for (r in rows) if (r.index in (ballRow - 1)..(ballRow + 3)) r.gaps.fill(false)
    consumeBlock(ballRow); consumeBlock(ballRow + 1)
    consumeSweeper(ballRow); consumeSweeper(ballRow + 1)
    resumeGame()
}

internal fun BallRunView.endGame(reason: String, levelWon: Boolean = false) {
    if (state == GameState.GAME_OVER) return
    state = GameState.GAME_OVER
    gameContext?.audio?.rollingRate(0f)
    gameOverReason = reason
    hitstopTimer = 0.09f; shakeTimer = 0.35f; shakeIntensity = 9f
    val finalScore = currentScore()
    val isNewBest = finalScore > bestScore
    if (isNewBest) bestScore = finalScore
    gameOverSummary = "SCORE $finalScore   BEST $bestScore"
    juice.shake(12f, 0.3f); juice.hitStop(55L)
    spawnBurst(laneToX(lanePos, BallRunViewConsts.BALL_Z), depthToY(BallRunViewConsts.BALL_Z),
        if (levelWon) 0xFF4ADE80.toInt() else 0xFFFF4D8D.toInt(), 24)
    gameContext?.audio?.playMaterial(if (levelWon) "win" else "explosion")
    gameContext?.audio?.playSfx(if (levelWon) "clear" else "over")
    if (levelWon) gameContext?.haptics?.success() else gameContext?.haptics?.heavy()
    val level = LevelRegistry.getLevel(gameKey, currentLevelId)
    val stars = level?.starsForScore(finalScore) ?: when {
        finalScore >= 250 -> 3
        finalScore >= 120 -> 2
        finalScore >= 50 -> 1
        else -> 0
    }
    val progression = gameContext?.progression as? ProgressionService
    val reward = progression?.recordResultWithReward(
        gameKey, finalScore, ScoreType.POINTS, currentLevelId, stars,
        levelWon || stars > 0, levelWon || stars > 0, gameContext?.round
    ) ?: run {
        onScore(gameKey, finalScore)
        RewardCalculator.calculate(ScoreType.POINTS, finalScore, stars, levelWon, levelWon, isNewBest)
    }
    onEndCallback?.invoke(EndSummary(
        title = if (levelWon) "STAGE CLEAR!" else reason.ifEmpty { "GAME OVER" },
        scoreLabel = "Score", score = finalScore, bestScore = bestScore,
        isNewBest = isNewBest && finalScore > 0, stars = reward.stars,
        coinsEarned = reward.coins, xpEarned = reward.xp,
        hasNextLevel = (levelWon || reward.stars >= 1) && currentLevelId < 25
    ))
}
