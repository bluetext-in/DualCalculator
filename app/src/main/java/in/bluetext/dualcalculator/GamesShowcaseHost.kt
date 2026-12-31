package `in`.bluetext.dualcalculator

import android.view.View
import `in`.bluetext.dualcalculator.games.FallingBlocksView
import `in`.bluetext.dualcalculator.games.FlappySkyView
import `in`.bluetext.dualcalculator.games.Merge2048View
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.GameOverlays
import `in`.bluetext.dualcalculator.games.core.HowToStep
import `in`.bluetext.dualcalculator.games.core.LegacyGameSessionAdapter
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import `in`.bluetext.dualcalculator.games.restartGame

internal fun GamesActivity.wrapFlappyShowcase(g: GameDef, ctx: GameContext): View {
    val view = FlappySkyView(this, g.id, ctx.isSoundOn, ctx.onScore, ctx)
    val host = GameHostFrame(this, view, LegacyGameSessionAdapter(view))
    view.onEndCallback = { summary ->
        host.showOverlay(
            GameOverlays.createEndCard(
                this, summary,
                onRetry = { host.clearOverlay(); view.gameCanvas.resetWorld(); view.gameCanvas.startGame() },
                onNextLevel = {
                    view.currentLevelId = (view.currentLevelId + 1).coerceAtMost(5)
                    host.clearOverlay(); view.gameCanvas.resetWorld(); view.gameCanvas.startGame()
                },
                onHome = { disposeActiveSession(); showHub() }
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, ctx.progression.getBestScore(g.id),
            levels = LevelRegistry.getLevels(g.id),
            selectedLevelId = view.currentLevelId,
            howToSteps = listOf(
                HowToStep("👆", "Tap anywhere to flap upward"),
                HowToStep("🟢", "Thread through the pipe gaps"),
                HowToStep("⭐", "Higher scores earn up to 3 stars")
            ),
            onSelectLevel = { view.currentLevelId = it },
            onStart = { host.clearOverlay(); view.gameCanvas.startGame() }
        )
    )
    return host
}

internal fun GamesActivity.wrapFallingShowcase(g: GameDef, ctx: GameContext): View {
    val view = FallingBlocksView(this, g.id, ctx.isSoundOn, ctx.onScore, ctx)
    view.pauseGame()
    val host = GameHostFrame(this, view, LegacyGameSessionAdapter(view))
    view.onEndCallback = { summary ->
        host.showOverlay(
            GameOverlays.createEndCard(
                this, summary,
                onRetry = { host.clearOverlay(); view.restartGame() },
                onHome = { disposeActiveSession(); showHub() }
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, ctx.progression.getBestScore(g.id),
            howToSteps = listOf(
                HowToStep("◀▶", "Move blocks left or right"),
                HowToStep("↻", "Rotate to fit rows tightly"),
                HowToStep("⤓", "Hard drop for bonus points")
            ),
            onStart = { host.clearOverlay(); view.restartGame() }
        )
    )
    return host
}

internal fun GamesActivity.wrap2048Showcase(g: GameDef, ctx: GameContext): View {
    val view = Merge2048View(this, g.id, ctx.onScore, ctx)
    val host = GameHostFrame(this, view, view)
    view.onEndCallback = { summary ->
        host.showOverlay(
            GameOverlays.createEndCard(
                this, summary,
                onRetry = { host.clearOverlay(); view.restart() },
                onHome = { disposeActiveSession(); showHub() }
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, view.bestScore,
            howToSteps = listOf(
                HowToStep("👆", "Swipe up, down, left, or right"),
                HowToStep("➕", "Merge matching numbers to double them"),
                HowToStep("🏆", "Reach 2048 to earn bonus stars")
            ),
            onStart = { host.clearOverlay(); view.start() }
        )
    )
    return host
}
