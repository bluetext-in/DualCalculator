package `in`.bluetext.dualcalculator

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

internal fun GamesActivity.populateHomeTab(
    body: LinearLayout,
    filtered: List<GameDef>,
    favs: Set<String>,
    dp: (Int) -> Int
) {
    val featured = if (filtered.size >= 4) filtered.take(4) else filtered
    val heroScroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        setPadding(dp(14), dp(4), dp(14), dp(6))
        clipToPadding = false
    }
    val heroRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    val cardW = (resources.displayMetrics.widthPixels - dp(44)).coerceAtLeast(dp(260))
    featured.forEach { g -> heroRow.addView(buildHeroCard(g, cardW, dp)) }
    heroScroll.addView(heroRow)
    body.addView(heroScroll)

    val dots = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(8))
    }
    featured.indices.forEach { i ->
        dots.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(if (i == 0) 18 else 7), dp(7)).apply { marginEnd = dp(6) }
            background = GradientDrawable().apply {
                cornerRadius = dp(99).toFloat()
                setColor(if (i == 0) GamesHubColors.PRIMARY else 0xFF334155.toInt())
            }
        })
    }
    body.addView(dots)
    body.addView(buildCategoryRow(dp))

    val half = (filtered.size + 1) / 2
    listOf(filtered.take(half), filtered.drop(half)).forEach { items ->
        if (items.isEmpty()) return@forEach
        val rScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(14), dp(4), dp(14), dp(10))
            clipToPadding = false
        }
        val rRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        items.forEach { g -> rRow.addView(buildPosterCard(g, favs.contains(g.id), dp)) }
        rScroll.addView(rRow)
        body.addView(rScroll)
    }
}

private fun GamesActivity.buildHeroCard(g: GameDef, cardW: Int, dp: (Int) -> Int): FrameLayout {
    val hero = FrameLayout(this).apply {
        layoutParams = LinearLayout.LayoutParams(cardW, dp(196)).apply { marginEnd = dp(12) }
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(g.primary, g.secondary, 0xFF090E1A.toInt())
        ).apply { cornerRadius = dp(22).toFloat(); setStroke(dp(1), 0x5522F5D4) }
        setOnClickListener { audioEngine.playSfx("level"); launchGame(g) }
    }
    hero.addView(TextView(this).apply {
        text = g.icon; textSize = 96f; alpha = 0.92f
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        )
    })
    val info = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), 0, dp(72), dp(16))
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        )
    }
    info.addView(TextView(this).apply {
        text = "FEATURED  •  ${g.category.uppercase()}"; textSize = 10f; letterSpacing = 0.14f
        setTypeface(null, Typeface.BOLD); setTextColor(0xFF7DF5E1.toInt())
    })
    info.addView(TextView(this).apply {
        text = g.title; textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
    })
    hero.addView(info)
    hero.addView(TextView(this).apply {
        text = "▶"; textSize = 18f; gravity = Gravity.CENTER; setTextColor(0xFF003733.toInt())
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFF7DF5E1.toInt()) }
        layoutParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, dp(16), dp(16))
        }
    })
    return hero
}

private fun GamesActivity.buildPosterCard(g: GameDef, isFav: Boolean, dp: (Int) -> Int): FrameLayout {
    val poster = FrameLayout(this).apply {
        layoutParams = LinearLayout.LayoutParams(dp(106), dp(148)).apply { marginEnd = dp(10) }
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(g.primary, g.secondary)
        ).apply { cornerRadius = dp(16).toFloat(); setStroke(dp(1), 0x33FFFFFF) }
        setOnClickListener { audioEngine.playSfx("click"); launchGame(g) }
    }
    poster.addView(TextView(this).apply {
        text = g.icon; textSize = 42f; gravity = Gravity.CENTER
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ).apply { bottomMargin = dp(14) }
    })
    poster.addView(TextView(this).apply {
        text = g.title; textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(6), 0, dp(6), dp(10))
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        )
    })
    poster.addView(TextView(this).apply {
        text = if (isFav) "★" else "☆"; textSize = 13f
        setTextColor(if (isFav) 0xFFFACC15.toInt() else 0x88FFFFFF.toInt())
        setPadding(dp(6), dp(4), dp(8), dp(6))
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END
        )
        setOnClickListener { toggleFavorite(g.id); showHub() }
    })
    return poster
}
