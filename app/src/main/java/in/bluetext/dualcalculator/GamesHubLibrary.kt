package `in`.bluetext.dualcalculator

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton

internal fun GamesActivity.populateLibraryOrFavTab(
    body: LinearLayout, filtered: List<GameDef>, favs: Set<String>, dp: (Int) -> Int
) {
    if (currentTab == 1) {
        body.addView(EditText(this).apply {
            hint = "Search games..."; setHintTextColor(0xFF64748B.toInt()); setTextColor(0xFF14211E.toInt())
            setText(searchQuery); textSize = 14f; setSingleLine(true)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat(); setColor(GamesHubColors.CARD); setStroke(dp(1), GamesHubColors.STROKE)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(14), dp(4), dp(14), dp(6)) }
            setOnEditorActionListener { _, _, _ -> searchQuery = text?.toString().orEmpty(); showHub(); true }
        })
        body.addView(buildCategoryRow(dp))
    }
    val gridItems = if (currentTab == 2) games.filter { favs.contains(it.id) } else filtered
    if (gridItems.isEmpty()) {
        body.addView(TextView(this).apply {
            text = if (currentTab == 2) "No favorites yet.\nTap ☆ on any game card to pin it here." else "No games match your filter."
            textSize = 14f; setTextColor(0xFF64748B.toInt()); gravity = Gravity.CENTER
            setPadding(dp(24), dp(64), dp(24), dp(24))
        })
        return
    }
    val cols = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 4 else 2
    gridItems.chunked(cols).forEach { rowItems ->
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(dp(14), 0, dp(14), dp(12))
        }
        for (i in 0 until cols) {
            val g = rowItems.getOrNull(i)
            val lp = LinearLayout.LayoutParams(0, dp(168), 1f).apply { if (i < cols - 1) marginEnd = dp(12) }
            if (g == null) { row.addView(View(this).apply { layoutParams = lp }); continue }
            row.addView(buildLibraryCard(g, favs.contains(g.id), lp, dp))
        }
        body.addView(row)
    }
}

private fun GamesActivity.buildLibraryCard(
    g: GameDef, isFav: Boolean, lp: LinearLayout.LayoutParams, dp: (Int) -> Int
): FrameLayout {
    val card = FrameLayout(this).apply {
        layoutParams = lp
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(g.primary, g.secondary)
        ).apply { cornerRadius = dp(18).toFloat(); setStroke(dp(1), 0x44FFFFFF) }
        setOnClickListener { audioEngine.playSfx("click"); launchGame(g) }
    }
    card.addView(TextView(this).apply {
        text = g.icon; textSize = 56f; gravity = Gravity.CENTER
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ).apply { bottomMargin = dp(14) }
    })
    val labelBox = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(6), dp(12), dp(10))
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        )
    }
    labelBox.addView(TextView(this).apply {
        text = g.title; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    })
    labelBox.addView(TextView(this).apply { text = g.category.uppercase(); textSize = 10f; setTextColor(0xCCFFFFFF.toInt()) })
    card.addView(labelBox)
    card.addView(TextView(this).apply {
        text = if (isFav) "★" else "☆"; textSize = 18f; gravity = Gravity.CENTER
        setTextColor(if (isFav) 0xFFFACC15.toInt() else 0xAAFFFFFF.toInt())
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x66000000) }
        layoutParams = FrameLayout.LayoutParams(dp(32), dp(32), Gravity.TOP or Gravity.END).apply {
            setMargins(0, dp(8), dp(8), 0)
        }
        setOnClickListener { toggleFavorite(g.id); showHub() }
    })
    return card
}

internal fun GamesActivity.populateProfileTab(body: LinearLayout, dp: (Int) -> Int) {
    val pCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(24), dp(28), dp(24), dp(24))
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF0E1D3B.toInt(), GamesHubColors.CARD)
        ).apply { cornerRadius = dp(22).toFloat(); setStroke(dp(1), 0x4422F5D4) }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(16), dp(8), dp(16), dp(16)) }
    }
    pCard.addView(TextView(this).apply {
        text = "🎮"; textSize = 46f; gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL; setColor(0xFF091529.toInt()); setStroke(dp(3), GamesHubColors.PRIMARY)
        }
        layoutParams = LinearLayout.LayoutParams(dp(88), dp(88))
    })
    pCard.addView(TextView(this).apply {
        text = "LEVEL ${getLevel()}"; textSize = 24f; setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE); setPadding(0, dp(12), 0, dp(2))
    })
    pCard.addView(TextView(this).apply {
        text = "${getXp()} XP  •  🪙 ${getCoins()} Coins  •  ${getGamesPlayed()} Played"
        textSize = 13f; setTextColor(0xFF94A3B8.toInt())
    })
    body.addView(pCard)
    body.addView(MaterialButton(this).apply {
        text = "🏆 View Achievements"; textSize = 14f; setTextColor(Color.WHITE)
        backgroundTintList = ColorStateList.valueOf(GamesHubColors.PRIMARY)
        cornerRadius = dp(16)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)).apply {
            setMargins(dp(16), 0, dp(16), dp(12))
        }
        setOnClickListener { showAchievementsDialog() }
    })
}
