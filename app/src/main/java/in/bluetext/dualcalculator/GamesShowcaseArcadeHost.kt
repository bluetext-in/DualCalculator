package `in`.bluetext.dualcalculator

import android.view.View
import `in`.bluetext.dualcalculator.games.BallRunView
import `in`.bluetext.dualcalculator.games.TowerStackerView
import `in`.bluetext.dualcalculator.games.continueRun
import `in`.bluetext.dualcalculator.games.continueTower
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.GameOverlays
import `in`.bluetext.dualcalculator.games.core.HowToStep
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import `in`.bluetext.dualcalculator.games.core.ProgressionService

internal fun GamesActivity.wrapBallRunShowcase(g: GameDef, ctx: GameContext): View {
    val view = BallRunView(this, g.id, ctx.isSoundOn, ctx.onScore, ctx)
    view.pauseGame()
    val host = GameHostFrame(this, view, view)
    var continued = false
    view.onEndCallback = { summary ->
        val canContinue = !continued && ctx.ads.isRewardedReady() && !summary.title.contains("CLEAR")
        host.showOverlay(
            GameOverlays.createEndCard(
                this,
                summary.copy(rewardedLabel = if (canContinue) "Continue (1x)" else null),
                onRetry = {
                    ctx.ads.maybeShowInterstitial(true) { continued = false; host.clearOverlay(); view.restart() }
                },
                onNextLevel = {
                    ctx.ads.maybeShowInterstitial(true) {
                        continued = false; view.currentLevelId = (view.currentLevelId + 1).coerceAtMost(25)
                        host.clearOverlay(); view.restart()
                    }
                },
                onHome = { ctx.ads.maybeShowInterstitial(true) { disposeActiveSession(); showHub() } },
                onRewarded = if (canContinue) {
                    { ctx.ads.showRewarded("ballrun_continue", onReward = { continued = true; host.clearOverlay(); view.continueRun() }) }
                } else null,
                ads = ctx.ads,
                onDoubleCoinsEarned = { extra -> (ctx.progression as? ProgressionService)?.grantBonus(0, extra) }
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, ctx.progression.getBestScore(g.id),
            levels = LevelRegistry.getLevels(g.id),
            selectedLevelId = view.currentLevelId,
            howToSteps = listOf(
                HowToStep("◀▶", "Drag or hold Left/Right to steer"),
                HowToStep("BOOST", "Grab gems, shields & speed boosts"),
                HowToStep("DODGE", "Dodge blocks & gaps for 3 stars")
            ),
            onSelectLevel = { view.currentLevelId = it },
            onStart = { continued = false; host.clearOverlay(); view.start() }
        )
    )
    return host
}

internal fun GamesActivity.wrapTowerShowcase(g: GameDef, ctx: GameContext): View {
    val view = TowerStackerView(this, g.id, ctx.isSoundOn, ctx.onScore, ctx)
    view.pauseGame()
    val host = GameHostFrame(this, view, view)
    var continued = false
    view.onEndCallback = { summary ->
        val canContinue = !continued && ctx.ads.isRewardedReady()
        host.showOverlay(
            GameOverlays.createEndCard(
                this,
                summary.copy(rewardedLabel = if (canContinue) "Continue (1x)" else null),
                onRetry = {
                    ctx.ads.maybeShowInterstitial(true) { continued = false; host.clearOverlay(); view.restart() }
                },
                onNextLevel = {
                    ctx.ads.maybeShowInterstitial(true) {
                        continued = false; view.currentLevelId = (view.currentLevelId + 1).coerceAtMost(5)
                        host.clearOverlay(); view.restart()
                    }
                },
                onHome = { ctx.ads.maybeShowInterstitial(true) { disposeActiveSession(); showHub() } },
                onRewarded = if (canContinue) {
                    { ctx.ads.showRewarded("tower_continue", onReward = { continued = true; host.clearOverlay(); view.continueTower() }) }
                } else null,
                ads = ctx.ads,
                onDoubleCoinsEarned = { extra -> (ctx.progression as? ProgressionService)?.grantBonus(0, extra) }
            )
        )
    }
    host.showOverlay(
        GameOverlays.createStartCard(
            this, g.title, g.icon, ctx.progression.getBestScore(g.id),
            levels = LevelRegistry.getLevels(g.id),
            selectedLevelId = view.currentLevelId,
            howToSteps = listOf(
                HowToStep("DROP", "Tap anywhere to drop the block"),
                HowToStep("COMBO", "Align perfectly for bonus combos"),
                HowToStep("CLIMB", "Climb higher to unlock 3 stars")
            ),
            onSelectLevel = { view.currentLevelId = it },
            onStart = { continued = false; host.clearOverlay(); view.start() }
        )
    )
    return host
}
