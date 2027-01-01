package `in`.bluetext.dualcalculator.games

import `in`.bluetext.dualcalculator.games.core.*

internal class BlockBag {
    private val queue = IntArray(14)
    private var count = 0
    private val pieces = IntArray(7) { it }

    fun reset() { count = 0 }
    fun peek(index: Int) = queue[index]
    fun take(): Int {
        if (count < 3) {
            pieces.shuffle()
            pieces.copyInto(queue, count)
            count += 7
        }
        val result = queue[0]
        queue.copyInto(queue, 0, 1, count--)
        return result
    }
}

internal fun FallingBlocksView.holdPiece() {
    val piece = currentPiece ?: return
    if (usedHold || gameOver) return
    val saved = held
    held = piece.tetromino
    usedHold = true
    gameContext?.audio?.playMaterial("glass")
    gameContext?.haptics?.light()
    spawnPiece(saved)
    boardView.invalidate()
}

internal fun FallingBlocksView.tickMode() {
    val now = android.os.SystemClock.uptimeMillis()
    val delta = now - lastTick
    lastTick = now
    val previous = elapsed / 1000
    elapsed += delta
    if (mode == 3 && elapsed >= 120_000) {
        finishMode(true)
        return
    }
    if (mode != 1 && elapsed / 1000 != previous) updateHud()
    val piece = currentPiece ?: return
    if (!canPlace(piece.matrix, piece.row + 1, piece.col)) {
        grounded += delta
        if (grounded >= 450) lockAndAdvance(piece)
    } else {
        grounded = 0
        gravity += delta
        if (gravity >= currentTickDelay()) {
            gravity = 0
            stepDown(true)
        }
    }
}

internal fun FallingBlocksView.finishMode(completed: Boolean) {
    if (gameOver) return
    gameOver = true
    pauseGame()
    val improved = score > bestScore
    bestScore = maxOf(bestScore, score)
    val def = LevelRegistry.getLevels(gameKey)[mode - 1]
    val stars = when {
        mode == 2 && completed -> if (elapsed <= 120000) 3 else if (elapsed <= 240000) 2 else 1
        mode != 1 && !completed -> 0
        else -> def.starsForScore(linesCleared)
    }
    val reward = (gameContext?.progression as? ProgressionService)?.recordResultWithReward(
        gameKey, score, ScoreType.POINTS, mode, stars, completed, completed, gameContext?.round)
    if (reward == null) onScore(gameKey, score)
    onEndCallback?.invoke(EndSummary(if (completed) "COMPLETE" else "GAME OVER", "Score",
        score, bestScore, improved, stars, reward?.coins ?: 0, reward?.xp ?: 0))
}
