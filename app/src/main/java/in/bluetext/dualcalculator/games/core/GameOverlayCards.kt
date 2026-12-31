package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import `in`.bluetext.dualcalculator.GamesActivity
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal object GameOverlayTheme {
    fun card(ctx: Context, title: String, build: ModalCard.(Int) -> Unit): View {
        val game = (ctx as? GamesActivity)?.let { host -> host.games.find { it.id == host.activeGameId } }
        val accent = T.accent(game?.category ?: "Puzzle")
        val frame = FrameLayout(ctx)
        val card = ModalCard(ctx)
        frame.addView(card)
        if (game != null) {
            val height = if (ctx.resources.configuration.screenHeightDp < 520) 76 else 128
            card.addView(GameCoverArt(ctx,game,true),LinearLayout.LayoutParams(-1,ctx.dp(height)).apply {
                bottomMargin = ctx.dp(10)
            })
        }
        card.addView(ctx.gameText(title,22).apply {
            gravity = Gravity.CENTER
            setPadding(0,ctx.dp(4),0,ctx.dp(10))
        })
        card.build(accent)
        return ScrollView(ctx).apply {
            isFillViewport = true
            setBackgroundColor(0xd005070d.toInt())
            setPadding(0,ctx.dp(12),0,ctx.dp(12))
            addView(frame)
        }
    }

    fun ModalCard.action(name: String, accent: Int, primary: Boolean, icon: Glyph, onClick: () -> Unit): ConsoleButton {
        val button = ConsoleButton(context,name,accent,primary,icon,click = onClick)
        addView(button,LinearLayout.LayoutParams(-1,context.dp(48)).apply { topMargin = context.dp(8) })
        return button
    }

    fun ModalCard.doubleCoins(coins: Int, ads: GameAdsPort?, summary: TextView, onEarned: ((Int) -> Unit)?) {
        if (ads == null || !ads.isRewardedReady() || coins <= 0 || onEarned == null) return
        var claimed = false
        lateinit var button: ConsoleButton
        button = action("Ad · Double coins (+$coins)",T.Amber,false,Glyph.COIN) {
            if (claimed) return@action
            button.isEnabled = false
            ads.showRewarded("double_coins", {
                if (!claimed) {
                    claimed = true
                    onEarned(coins)
                    summary.text = "Bonus +$coins coins"
                    button.text = "Coins doubled"
                    button.alpha = .65f
                }
            }, { if (!claimed) button.isEnabled = true })
        }
    }
}
