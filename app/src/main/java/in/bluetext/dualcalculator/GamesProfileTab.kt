package `in`.bluetext.dualcalculator

import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.core.*
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.section(name: String) = gameText(name,22).apply {
    setPadding(dp(16),dp(18),dp(16),dp(12))
}

internal fun GamesActivity.panel() = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    setPadding(dp(14),dp(12),dp(14),dp(12))
    background = T.surface(context)
    layoutParams = LayoutParams(-1,-2).apply { setMargins(dp(16),0,dp(16),dp(8)) }
}

internal fun GamesActivity.renderProfileTab(body: LinearLayout) {
    val totalStars = progressionService.getAllTotalStars(games.map { it.id })
    val streak = DailyService.getLoginStreak(prefs())
    val xp = getXp() % 100
    body.addView(panel().apply {
        background = T.surface(context,T.mix(T.Deep,T.Cyan,.09f),T.tint(T.Cyan,83),T.LargeRadius)
        addView(RankMeter(context,getLevel(),xp),dp(86),dp(86))
        val info = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12),0,0,0)
            addView(context.gameText("LEVEL ${getLevel()}    /    $xp XP",13,T.Cyan))
            addView(Meter(context,xp/100f,T.Cyan),LayoutParams(-1,dp(6)).apply { setMargins(0,dp(8),0,dp(8)) })
            addView(context.gameText("$totalStars stars   ·   ${streak}d streak"))
            addView(context.gameText("${getGamesPlayed()} rounds played",14,T.Muted))
        }
        addView(info,LayoutParams(0,-2,1f))
    })
    val badges = AchievementRegistry.all().count { AchievementRegistry.unlockDate(it,prefs()) != null }
    body.addView(ConsoleButton(this,"Achievements   ·   $badges earned",T.Amber,true,Glyph.TROPHY) {
        showAchievementsScreen()
    },LayoutParams(-1,dp(50)).apply { setMargins(dp(16),0,dp(16),dp(10)) })
    body.addView(buildRemoveAdsRow(::dp))
    body.addView(section("Daily missions"))
    for (mission in DailyService.getMissions(prefs())) {
        val ready = !mission.claimed && mission.progress >= mission.target
        val row = panel()
        val label = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(context.gameText(mission.title))
            addView(context.gameText("${mission.progress}/${mission.target}   ·   +${mission.rewardXp} XP   ·   ${mission.rewardCoins} coins",12,T.Muted))
            addView(Meter(context,mission.progress.toFloat()/mission.target,T.Emerald),
                LayoutParams(-1,dp(5)).apply { topMargin = dp(8) })
        }
        row.addView(label,LayoutParams(0,-2,1f).apply { marginEnd = dp(8) })
        val name = if (mission.claimed) "Done" else if (ready) "Claim" else "Active"
        row.addView(ConsoleButton(this,name,T.Emerald,ready) {
            DailyService.claimMission(prefs(),mission.index)?.let { (points,coins) ->
                audioEngine.playSfx("reward")
                showHub()
                consoleToast("+$coins coins   ·   +$points XP")
                notifyNewAchievements()
            }
        }.apply { isEnabled = ready },dp(76),dp(48))
        body.addView(row)
    }

    body.addView(section("Cosmetics"))
    val shelf = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
    val row = LinearLayout(this).apply { setPadding(dp(16),0,dp(4),0) }
    for (item in ProgressionService.DEFAULT_COSMETICS) {
        val owned = progressionService.ownsCosmetic(item.id)
        val active = progressionService.selectedSkin(item.slot) == item.id
        val color = if (active) T.Emerald else T.Ink
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            background = T.surface(context,T.Glass,if (active) color else T.Border)
            addView(context.gameText(item.slot.uppercase(),12,T.Muted))
            addView(context.gameText(item.label,16,color).apply { setPadding(0,dp(6),0,dp(6)) })
            addView(context.gameText(if (active) "Equipped" else if (owned) "Equip" else "${item.cost} coins",12,T.Amber))
            setOnClickListener {
                if (owned || progressionService.buyCosmetic(item)) {
                    progressionService.selectSkin(item.slot,item.id)
                    audioEngine.playSfx(if (owned) "click" else "reward")
                    showHub()
                    consoleToast("${item.label} equipped")
                } else consoleToast("Need ${item.cost} coins")
            }
        }
        row.addView(chip,LayoutParams(dp(120),dp(104)).apply { marginEnd = dp(12) })
    }
    shelf.addView(row)
    body.addView(shelf)

    body.addView(section("Game stats"))
    for (game in games) {
        val stats = progressionService.getGameStats(game.id)
        if (stats.played == 0 && stats.best == 0 && stats.totalStars == 0) continue
        body.addView(panel().apply {
            addView(GameCoverArt(context,game),dp(72),dp(45))
            val label = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12),0,0,0)
                addView(context.gameText("${game.title}   /   ${stats.best}"))
                addView(context.gameText("${stats.wins} wins · ${stats.totalStars} stars · ${stats.played} plays · ${stats.timePlayedSec/60}m",12,T.Muted))
            }
            addView(label,LayoutParams(0,-2,1f))
            setOnClickListener { launchGame(game) }
        })
    }
}
