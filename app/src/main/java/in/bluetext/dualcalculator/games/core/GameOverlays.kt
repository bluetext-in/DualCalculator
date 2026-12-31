package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import `in`.bluetext.dualcalculator.games.core.GameOverlayTheme.action
import `in`.bluetext.dualcalculator.games.core.GameOverlayTheme.doubleCoins
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T
import `in`.bluetext.dualcalculator.addConsoleSettings

data class HowToStep(val icon: String, val text: String)

data class EndSummary(
    val title: String,
    val scoreLabel: String,
    val score: Int,
    val bestScore: Int,
    val isNewBest: Boolean,
    val stars: Int = 0,
    val coinsEarned: Int = 0,
    val xpEarned: Int = 0,
    val hasNextLevel: Boolean = false,
    val rewardedLabel: String? = null
)

object GameOverlays {
    fun createStartCard(
        ctx: Context, title: String, icon: String, bestScore: Int,
        levels: List<LevelDef> = emptyList(), selectedLevelId: Int = 1,
        selectedDifficulty: GameDifficulty = GameDifficulty.NORMAL,
        howToSteps: List<HowToStep> = emptyList(), onSelectLevel: (Int) -> Unit = {},
        onSelectDifficulty: (GameDifficulty) -> Unit = {}, showDifficulty: Boolean = levels.isEmpty(),
        onStart: () -> Unit
    ): View = GameOverlayTheme.card(ctx,title) { accent ->
        addView(ctx.gameText("PERSONAL BEST   $bestScore",13,accent).apply { gravity = Gravity.CENTER })
        if (levels.isNotEmpty()) {
            val row = LinearLayout(ctx).apply { gravity = Gravity.CENTER }
            var index = levels.indexOfFirst { it.id == selectedLevelId }.coerceAtLeast(0)
            val label = ctx.gameText(levels[index].name,15).apply { gravity = Gravity.CENTER }
            fun select(direction: Int) {
                index = (index + direction + levels.size) % levels.size
                label.text = levels[index].name
                onSelectLevel(levels[index].id)
            }
            if (levels.size > 1) row.addView(ConsoleButton(ctx,"Previous level",accent,glyph = Glyph.BACK,
                iconOnly = true) { select(-1) },ctx.dp(48),ctx.dp(48))
            row.addView(label,LinearLayout.LayoutParams(0,-2,1f))
            if (levels.size > 1) row.addView(ConsoleButton(ctx,"Next level",accent,glyph = Glyph.NEXT,
                iconOnly = true) { select(1) },ctx.dp(48),ctx.dp(48))
            addView(row,LinearLayout.LayoutParams(-1,ctx.dp(52)).apply { topMargin = ctx.dp(8) })
        }
        if (showDifficulty) {
            addView(Segmented(ctx,listOf("Easy","Normal","Hard"),selectedDifficulty.ordinal) {
                onSelectDifficulty(GameDifficulty.entries[it])
            },LinearLayout.LayoutParams(-1,-2).apply { topMargin = ctx.dp(8) })
        }
        for (step in howToSteps.take(3)) {
            addView(ctx.gameText(step.text,14,T.Muted).apply {
                setSingleLine(false)
                gravity = Gravity.CENTER
                setPadding(ctx.dp(8),ctx.dp(8),ctx.dp(8),ctx.dp(4))
            })
        }
        action("Start game",accent,true,Glyph.PLAY,onStart)
    }

    fun createPauseCard(
        ctx: Context, onResume: () -> Unit, onRestart: () -> Unit,
        onSettings: () -> Unit, onExit: () -> Unit
    ): View = GameOverlayTheme.card(ctx,"Paused") { accent ->
        action("Resume",accent,true,Glyph.PLAY,onResume)
        action("Restart",accent,false,Glyph.RETRY,onRestart)
        addConsoleSettings()
        action("Game options",accent,false,Glyph.SETTINGS,onSettings)
        action("Exit to hub",accent,false,Glyph.BACK,onExit)
    }

    fun createEndCard(
        ctx: Context, summary: EndSummary, onRetry: () -> Unit,
        onNextLevel: (() -> Unit)? = null, onHome: () -> Unit,
        onRewarded: (() -> Unit)? = null, ads: GameAdsPort? = null,
        onDoubleCoinsEarned: ((Int) -> Unit)? = null
    ): View = GameOverlayTheme.card(ctx,summary.title) { accent ->
        addView(StarRow(ctx,summary.stars))
        val best = if (summary.isNewBest) "NEW BEST" else "BEST   ${summary.bestScore}"
        addView(ctx.gameText(best,13,T.Amber).apply { gravity = Gravity.CENTER })
        val score = ctx.gameText("${summary.scoreLabel}   ${summary.score}",22,accent).apply {
            gravity = Gravity.CENTER
            setPadding(0,ctx.dp(8),0,ctx.dp(12))
        }
        addView(score)
        addView(CoinXpPill(ctx,summary.coinsEarned,summary.xpEarned),LinearLayout.LayoutParams(-2,-2))
        if (summary.hasNextLevel && onNextLevel != null) action("Next level",accent,true,Glyph.NEXT,onNextLevel)
        if (summary.rewardedLabel != null && onRewarded != null && ads?.isRewardedReady() == true) {
            action("Ad · ${summary.rewardedLabel}",T.Emerald,false,Glyph.PLAY,onRewarded)
        }
        doubleCoins(summary.coinsEarned,ads,score,onDoubleCoinsEarned)
        action("Retry",accent,!summary.hasNextLevel,Glyph.RETRY,onRetry)
        action("Home",accent,false,Glyph.HOME,onHome)
    }
}
