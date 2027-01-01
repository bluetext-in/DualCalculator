package `in`.bluetext.dualcalculator

import android.view.Gravity
import android.view.View
import android.widget.*
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.populateHomeTab(body: LinearLayout, last: GameDef?, favs: Set<String>) {
    val featured = carouselGames(last)
    body.addView(buildConsoleShowcase(featured),LayoutParams(-1,-2))
    for (category in gameCategories.drop(1)) {
        val color = T.accent(category)
        val items = games.filter { it.category == category }
        if (items.isEmpty()) continue
        val head = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18),dp(8),dp(12),0)
        }
        head.addView(gameText(category,22),LayoutParams(0,-2,1f))
        head.addView(ConsoleButton(this,"All ${items.size}",T.accent(category)) {
            currentTab = 1
            selectedCategory = category
            showHub()
        },dp(82),dp(48))
        body.addView(head)
        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(dp(16),dp(10),dp(8),dp(10))
        }
        val w = (resources.displayMetrics.widthPixels*.45f).toInt().coerceIn(dp(148),dp(224))
        for (game in items) {
            row.addView(poster(game,game.id in favs,w),LayoutParams(w,-2).apply { marginEnd = dp(16) })
        }
        var centered = -1
        val pitch = w + dp(16)
        scroll.setOnScrollChangeListener { view, x, _, _, _ ->
            val index = ((x + view.width/2) / pitch).coerceIn(items.indices)
            if (index != centered) {
                if (centered >= 0) row.getChildAt(centered).focusTile(false,color)
                centered = index
                atmosphere.focus(color)
                row.getChildAt(index).focusTile(true,color)
                playMoveSound()
            }
        }
        scroll.addView(row)
        body.addView(scroll)
    }
}

private fun GamesActivity.playMoveSound() {
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastMoveSoundMs >= 90L) {
        lastMoveSoundMs = now
        audioEngine.playSfx("ui_move")
    }
}

internal fun GamesActivity.poster(g: GameDef, saved: Boolean, w: Int): LinearLayout {
    val color = T.accent(g.category)
    val tile = object : LinearLayout(this) {
        override fun setPressed(pressed: Boolean) {
            if (isPressed != pressed) T.press(this,pressed,if (isFocused) 1.08f else 1f)
            super.setPressed(pressed)
        }
    }
    val cover = GameCoverArt(this,g)
    val image = FrameLayout(this)
    image.addView(cover)
    var marked = saved
    val bookmark = IconView(this,Glyph.SAVED,if (saved) T.Amber else T.Ink).apply {
        background = T.surface(context,0xc509101f.toInt(),T.Border)
        isFocusable = true
        contentDescription = if (saved) "Unsave ${g.title}" else "Save ${g.title}"
        setOnClickListener {
            toggleFavorite(g.id)
            marked = !marked
            audioEngine.playSfx(if (marked) "reward" else "click")
            if (currentTab == 2) showHub() else {
                contentDescription = if (marked) "Unsave ${g.title}" else "Save ${g.title}"
                setInk(if (marked) T.Amber else T.Ink)
            }
        }
    }
    image.addView(bookmark,FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP or Gravity.END).apply {
        topMargin = dp(4); marginEnd = dp(4)
    })
    return tile.apply {
        orientation = LinearLayout.VERTICAL
        isFocusable = true
        background = T.surface(context,T.Glass)
        addView(image,w,w*10/16)
        addView(context.gameText(g.title,15).apply { setPadding(dp(10),dp(8),dp(8),dp(10)) },-1,-2)
        setOnClickListener { launchGame(g) }
        setOnFocusChangeListener { _, focused ->
            if (focused) { atmosphere.focus(color); playMoveSound() }
            focusTile(focused,color)
        }
    }
}

private fun View.focusTile(focused: Boolean, color: Int) {
    isSelected = focused
    val zoom = if (focused) 1.08f else 1f
    animate().scaleX(zoom).scaleY(zoom).setDuration(T.Motion).setInterpolator(T.settle)
    T.elevate(this,color,focused)
    background = T.surface(context,T.Glass,if (focused) color else T.Border)
}
