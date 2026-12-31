package `in`.bluetext.dualcalculator

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

internal object GamesHubColors {
    const val PRIMARY = 0xFF6750A4.toInt()
    const val BG = 0xFFFAF8F4.toInt()
    const val CARD = 0xFFEBF5F0.toInt()
    const val STROKE = 0xFFC8D8D2.toInt()
}

internal fun GamesActivity.showHub() {
    if (inGame) disposeActiveSession()
    inGame = false
    settingsOverlay = null
    bindHeader(null)
    content.removeAllViews()

    val density = resources.displayMetrics.density
    fun dp(v: Int) = (v * density).toInt()
    val favs = getFavorites()
    if (currentTab != 1) searchQuery = ""
    val filtered = games.gamesForTab(currentTab, selectedCategory, searchQuery, favs)

    val outerCol = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(GamesHubColors.BG)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }
    val rootFrame = FrameLayout(this).apply {
        setBackgroundColor(GamesHubColors.BG)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        )
    }
    val mainCol = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    mainCol.addView(buildHubStatusBar(filtered.size, ::dp))

    val bodyScroll = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
    }
    val body = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, 0, 0, dp(96))
    }

    when (currentTab) {
        0 -> populateHomeTab(body, filtered, favs, ::dp)
        1, 2 -> populateLibraryOrFavTab(body, filtered, favs, ::dp)
        3 -> populateProfileTab(body, ::dp)
    }

    bodyScroll.addView(body)
    mainCol.addView(bodyScroll)
    rootFrame.addView(mainCol)
    rootFrame.addView(buildBottomNavPill(::dp))
    outerCol.addView(rootFrame)
    outerCol.addView(buildReservedHubBanner(::dp))
    content.addView(outerCol)
}

private fun GamesActivity.buildHubStatusBar(count: Int, dp: (Int) -> Int): LinearLayout {
    val bar = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(8), dp(16), dp(6))
    }
    val xpPill = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(6), dp(12), dp(6))
        background = GradientDrawable().apply {
            cornerRadius = dp(99).toFloat()
            setColor(GamesHubColors.CARD)
            setStroke(dp(1), GamesHubColors.STROKE)
        }
    }
    xpPill.addView(TextView(this).apply {
        text = "🪙 ${getCoins()}   LVL ${getLevel()}   ${getXp()} XP"
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(0xFF003733.toInt())
    })
    bar.addView(xpPill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    bar.addView(TextView(this).apply {
        text = if (count == 1) "1 GAME" else "$count GAMES"
        textSize = 10f
        letterSpacing = 0.14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(GamesHubColors.PRIMARY)
        setPadding(dp(10), 0, 0, 0)
    })
    return bar
}

internal fun GamesActivity.buildCategoryRow(dp: (Int) -> Int): HorizontalScrollView {
    val tabScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        setPadding(dp(14), dp(4), dp(14), dp(8))
    }
    val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    for (cat in gameCategories) {
        val sel = cat == selectedCategory
        tabRow.addView(TextView(this).apply {
            text = cat
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (sel) 0xFFFFFFFF.toInt() else 0xFF14211E.toInt())
            setPadding(dp(16), dp(7), dp(16), dp(7))
            background = GradientDrawable().apply {
                cornerRadius = dp(99).toFloat()
                setColor(if (sel) GamesHubColors.PRIMARY else GamesHubColors.CARD)
                setStroke(dp(1), if (sel) GamesHubColors.PRIMARY else GamesHubColors.STROKE)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
            setOnClickListener {
                audioEngine.playSfx("click")
                selectedCategory = cat
                showHub()
            }
        })
    }
    tabScroll.addView(tabRow)
    return tabScroll
}

private fun GamesActivity.buildBottomNavPill(dp: (Int) -> Int): LinearLayout {
    val navPill = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(6), dp(8), dp(6))
        background = GradientDrawable().apply {
            cornerRadius = dp(28).toFloat()
            setColor(0xF5EBF5F0.toInt())
            setStroke(dp(1), GamesHubColors.STROKE)
        }
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(62),
            Gravity.BOTTOM
        ).apply { setMargins(dp(16), 0, dp(16), dp(14)) }
    }
    listOf("🏠" to "Home", "▦" to "Library", "♡" to "Saved", "🏅" to "Profile").forEachIndexed { idx, (icon, label) ->
        val active = currentTab == idx
        val tab = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            setOnClickListener {
                audioEngine.playSfx("click")
                if (currentTab != idx) selectedCategory = "All"
                currentTab = idx
                showHub()
            }
        }
        tab.addView(TextView(this).apply {
            text = icon; textSize = 18f; gravity = Gravity.CENTER
            setTextColor(if (active) GamesHubColors.PRIMARY else 0xFF3F524C.toInt())
        })
        tab.addView(TextView(this).apply {
            text = label; textSize = 10f; gravity = Gravity.CENTER
            setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(if (active) GamesHubColors.PRIMARY else 0xFF3F524C.toInt())
        })
        if (active) tab.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(3)).apply { topMargin = dp(2) }
            background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(GamesHubColors.PRIMARY) }
        })
        navPill.addView(tab)
    }
    return navPill
}
