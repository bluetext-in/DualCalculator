package `in`.bluetext.dualcalculator

import android.view.View
import `in`.bluetext.dualcalculator.games.FallingBlocksView
import `in`.bluetext.dualcalculator.games.FlappySkyView
import `in`.bluetext.dualcalculator.games.Merge2048View
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.GameOverlays
import `in`.bluetext.dualcalculator.games.core.HowToStep
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import `in`.bluetext.dualcalculator.games.restartGame
import `in`.bluetext.dualcalculator.games.spawnPiece
import `in`.bluetext.dualcalculator.games.updateHud

internal fun GamesActivity.wrapFlappyShowcase(g: GameDef, ctx: GameContext): View {
    val view = FlappySkyView(this, g.id, ctx.isSoundOn, ctx.onScore, ctx)
    val host = GameHostFrame(this, view, view)
    var continued = false
    view.onEndCallback = { summary ->
        val canContinue = !continued && ctx.ads.isRewardedReady()
        host.showOverlay(
            GameOverlays.createEndCard(
                this,
                summary.copy(rewardedLabel = if (canContinue) "Continue (1x)" else null),
                onRetry = {
                    ctx.ads.maybeShowInterstitial(true) {
                        continued = false; host.clearOverlay(); view.gameCanvas.resetWorld(); view.gameCanvas.startGame()
                    }
                },
                onNextLevel = {
                    ctx.ads.maybeShowInterstitial(true) {
                        continued = false; view.currentLevelId = (view.currentLevelId + 1).coerceAtMost(5)
                        host.clearOverlay(); view.gameCanvas.resetWorld(); view.gameCanvas.startGame()
                    }
                },
                onHome = { ctx.ads.maybeShowInterstitial(true) { disposeActiveSession(); showHub() } },
                ads = ctx.ads,
                onDoubleCoinsEarned = { extra -> (ctx.progression as? `in`.bluetext.dualcalculator.games.core.ProgressionService)?.grantBonus(0, extra) },
                onRewarded = if (canContinue) {
                    {
                        ctx.ads.showRewarded(
                            placement = "flappy_continue",
                            onReward = {
                                continued = true
                                host.clearOverlay()
                                view.gameCanvas.apply {
                                    birdY = (1920f - groundHeight) * 0.45f
                                    birdVelocity = 0f
                                    var index = pipes.lastIndex
                                    while (index >= 0) {
                                        if (pipes[index].x < birdX + 360f) pipes.removeAt(index)
                                        index--
                                    }
                                    state = FlappySkyView.GameState.PLAYING
                                    scoreReported = false
                                    startLoop()
                                }
                            }
                        )
                    }
                } else null
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, ctx.progression.getBestScore(g.id),
            levels = LevelRegistry.getLevels(g.id),
            selectedLevelId = view.currentLevelId,
            howToSteps = listOf(
                HowToStep("TAP", "Tap anywhere to flap upward"),
                HowToStep("GAP", "Thread through the pipe gaps"),
                HowToStep("STAR", "Higher scores earn up to 3 stars")
            ),
            onSelectLevel = { view.currentLevelId = it },
            onStart = { continued = false; host.clearOverlay(); view.gameCanvas.startGame() }
        )
    )
    return host
}

internal fun GamesActivity.wrapFallingShowcase(g: GameDef, ctx: GameContext): View {
    val view = FallingBlocksView(this, g.id, ctx.isSoundOn, ctx.onScore, ctx)
    view.pauseGame()
    ctx.saveStore.restoreSession(g.id, view)
    val host = GameHostFrame(this, view, view)
    view.requestPause = {
        view.pause()
        host.showOverlay(GameOverlays.createPauseCard(this, { host.clearOverlay(); view.resume() },
            { host.restart() }, { launchGame(g) }, { disposeActiveSession(); showHub() }))
    }
    var continued = false
    view.onEndCallback = { summary ->
        val canContinue = summary.title != "COMPLETE" && !continued && ctx.ads.isRewardedReady()
        host.showOverlay(
            GameOverlays.createEndCard(
                this,
                summary.copy(rewardedLabel = if (canContinue) "Continue (1x)" else null),
                onRetry = {
                    ctx.ads.maybeShowInterstitial(true) { continued = false; host.clearOverlay(); view.restartGame() }
                },
                onHome = { ctx.ads.maybeShowInterstitial(true) { disposeActiveSession(); showHub() } },
                ads = ctx.ads,
                onDoubleCoinsEarned = { extra -> (ctx.progression as? `in`.bluetext.dualcalculator.games.core.ProgressionService)?.grantBonus(0, extra) },
                onRewarded = if (canContinue) {
                    {
                        ctx.ads.showRewarded(
                            placement = "blocks_continue",
                            onReward = {
                                continued = true
                                host.clearOverlay()
                                for (r in 0 until 5) view.board[r].fill(0)
                                view.gameOver = false
                                view.spawnPiece()
                                view.updateHud()
                                view.boardView.invalidate()
                                view.resumeGame()
                            }
                        )
                    }
                } else null
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, ctx.progression.getBestScore(g.id),
            levels = ctx.levels(), selectedLevelId = view.mode, onSelectLevel = { view.mode = it },
            howToSteps = listOf(
                HowToStep("◀▶", "Move blocks left or right"),
                HowToStep("↻", "Rotate to fit rows tightly"),
                HowToStep("⤓", "Hard drop for bonus points")
            ),
            onStart = { continued = false; host.clearOverlay(); view.restartGame() }
        )
    )
    return host
}

internal fun GamesActivity.wrap2048Showcase(g: GameDef, ctx: GameContext): View {
    val view = Merge2048View(this, g.id, ctx.onScore, ctx)
    ctx.saveStore.restoreSession(g.id, view)
    val host = GameHostFrame(this, view, view)
    view.onEndCallback = { summary ->
        val canUndo = summary.stars < 3 && ctx.ads.isRewardedReady()
        host.showOverlay(
            GameOverlays.createEndCard(
                this,
                summary.copy(rewardedLabel = if (canUndo) "Free Undo" else null),
                onRetry = {
                    ctx.ads.maybeShowInterstitial(true) { host.clearOverlay(); view.restart() }
                },
                onHome = { ctx.ads.maybeShowInterstitial(true) { disposeActiveSession(); showHub() } },
                ads = ctx.ads,
                onDoubleCoinsEarned = { extra -> (ctx.progression as? `in`.bluetext.dualcalculator.games.core.ProgressionService)?.grantBonus(0, extra) },
                onRewarded = if (canUndo) {
                    {
                        ctx.ads.showRewarded(
                            placement = "2048_undo",
                            onReward = { host.clearOverlay(); view.undoMove(); view.resume() }
                        )
                    }
                } else null
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, view.bestScore,
            levels = ctx.levels(), selectedLevelId = view.levelId,
            onSelectLevel = { view.levelId = it; view.resetBoard() },
            howToSteps = listOf(
                HowToStep("SWIPE", "Swipe up, down, left, or right"),
                HowToStep("MERGE", "Merge matching numbers to double them"),
                HowToStep("GOAL", "Reach the selected tile for three stars")
            ),
            onStart = { host.clearOverlay(); view.start() }
        )
    )
    return host
}
