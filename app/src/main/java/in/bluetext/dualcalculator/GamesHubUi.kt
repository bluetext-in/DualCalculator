package `in`.bluetext.dualcalculator

import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.ScrollView
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal object GamesHubColors {
    const val BG = T.Night
    const val CARD = T.Panel
    const val STROKE = T.Border
    const val PRIMARY = T.Cyan
}

internal fun GamesActivity.showHub() {
    if (inGame) disposeActiveSession()
    inGame = false
    settingsOverlay = null
    bindHeader(null)
    content.removeAllViews()
    val favs = getFavorites()
    if (currentTab != 1) searchQuery = ""
    val filtered = games.gamesForTab(currentTab,selectedCategory,searchQuery,favs)
    val last = games.find { it.id == prefs().getString("last_game",null) }
    atmosphere = ConsoleSky(this,T.accent(last?.category ?: "Puzzle"))
    content.addView(atmosphere)
    val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    content.addView(column)
    val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
    val body = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0,0,0,dp(16))
    }
    body.addView(buildHubStatusBar(filtered.size))
    when (currentTab) {
        0 -> populateHomeTab(body,last,favs)
        1,2 -> populateLibraryOrFavTab(body,filtered,favs)
        3 -> renderProfileTab(body)
    }
    scroll.addView(body)
    column.addView(scroll,LayoutParams(-1,0,1f))
    column.addView(buildBottomNav(),-1,dp(62))
    column.addView(buildReservedHubBanner(::dp))
}

private fun GamesActivity.buildHubStatusBar(count: Int) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL
    setPadding(dp(16),dp(10),dp(16),dp(8))
    addView(CoinXpPill(context,getCoins(),getXp()))
    addView(context.gameText(if (count == 1) "1 GAME" else "$count GAMES",13,T.Muted).apply {
        gravity = Gravity.END
    },LayoutParams(0,-2,1f))
}

internal fun GamesActivity.buildCategoryRow(): HorizontalScrollView {
    val tabs = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
    val row = LinearLayout(this).apply { setPadding(dp(16),dp(4),dp(8),dp(8)) }
    for (cat in gameCategories) {
        val chip = Chip(this,cat,T.accent(cat),selectedCategory == cat) {
            selectedCategory = cat
            showHub()
        }
        row.addView(chip,LayoutParams(-2,dp(48)).apply { marginEnd = dp(8) })
        if (selectedCategory == cat && cat != "All") tabs.post { tabs.scrollTo(chip.left - dp(16),0) }
    }
    tabs.addView(row)
    return tabs
}

private fun GamesActivity.buildBottomNav(): LinearLayout {
    val nav = LinearLayout(this).apply {
        setBackgroundColor(T.Deep)
        setPadding(dp(8),dp(4),dp(8),dp(4))
    }
    val labels = arrayOf("Home","Library","Saved","Profile")
    val icons = arrayOf(Glyph.HOME,Glyph.LIBRARY,Glyph.SAVED,Glyph.PROFILE)
    for (idx in labels.indices) {
        val active = currentTab == idx
        val tone = if (active) T.Cyan else T.Muted
        val tab = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isSelected = active
            if (active) background = T.surface(context,T.tint(tone,28),T.tint(tone,64))
            addView(IconView(context,icons[idx],tone),dp(32),dp(32))
            addView(context.gameText(labels[idx],12,tone).apply { gravity = Gravity.CENTER })
            setOnClickListener {
                if (currentTab != idx) {
                    audioEngine.playSfx("click")
                    selectedCategory = "All"
                    currentTab = idx
                    showHub()
                }
            }
        }
        nav.addView(tab,LayoutParams(0,-1,1f))
    }
    return nav
}
