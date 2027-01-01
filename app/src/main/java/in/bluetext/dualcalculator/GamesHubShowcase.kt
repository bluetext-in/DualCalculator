package `in`.bluetext.dualcalculator

import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.os.Handler
import android.os.Looper
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.carouselGames(last: GameDef?): List<GameDef> {
    val preferred = last ?: games.first { it.engine == GameEngine.FLAPPY }
    return (listOf(preferred) + games.filter { it.id != preferred.id }).take(5)
}

internal fun GamesActivity.buildConsoleShowcase(items: List<GameDef>): LinearLayout {
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16),dp(8),dp(16),0)
    }
    val landscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val stage = LinearLayout(this).apply { orientation = if (landscape) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL }
    val hero = createHero(items)
    val heroParams = if (landscape) LinearLayout.LayoutParams(0,dp(250),.62f)
        else LinearLayout.LayoutParams(-1,dp(230))
    stage.addView(hero,heroParams)
    val secondary = items.drop(1).take(if (landscape) 2 else 2)
    val side = LinearLayout(this).apply {
        orientation = if (landscape) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
    }
    secondary.forEach { game ->
        val card = miniFeature(game)
        side.addView(card,LinearLayout.LayoutParams(
            if (landscape) -1 else 0,
            if (landscape) 0 else dp(126),
            1f
        ).apply { if (landscape) bottomMargin = dp(8) else marginEnd = dp(8) })
    }
    stage.addView(side,if (landscape) LinearLayout.LayoutParams(0,dp(250),.38f).apply { marginStart = dp(10) }
        else LinearLayout.LayoutParams(-1,dp(126)).apply { topMargin = dp(10) })
    root.addView(stage)
    val dots = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0,dp(8),0,dp(2)) }
    repeat(items.size) { i ->
        dots.addView(ViewDot(this,i == 0) {
            hero.setTag(R.id.game_hub_carousel_index,i)
            showHero(items[i], hero)
            playCarouselMove()
        },
            LinearLayout.LayoutParams(dp(18),dp(18)))
    }
    root.addView(dots)
    return root
}

private fun GamesActivity.createHero(items: List<GameDef>): FrameLayout {
    val host = FrameLayout(this).apply { setTag(R.id.game_hub_carousel_index,0) }
    showHero(items[0],host)
    host.isFocusable = true
    host.setOnClickListener { (host.tag as? GameDef)?.let(::launchGame) }
    host.setOnTouchListener { _, event ->
        if (event.action == MotionEvent.ACTION_DOWN) host.setTag(R.id.game_hub_touch_paused,true)
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) host.postDelayed({
            host.setTag(R.id.game_hub_touch_paused,false)
        },350L)
        false
    }
    val handler = Handler(Looper.getMainLooper())
    var index = 0
    val tick = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed && host.parent != null) {
                if (host.getTag(R.id.game_hub_touch_paused) != true) {
                    index = ((host.getTag(R.id.game_hub_carousel_index) as? Int ?: index) + 1) % items.size
                    host.setTag(R.id.game_hub_carousel_index,index)
                    showHero(items[index],host)
                    playCarouselMove()
                }
                handler.postDelayed(this,6000L)
            }
        }
    }
    host.postDelayed(tick,6000L)
    return host
}

internal fun GamesActivity.showHero(game: GameDef, host: FrameLayout) {
    host.tag = game
    host.removeAllViews()
    val color = T.accent(game.category)
    host.background = T.surface(this,T.Panel,T.tint(color,90),T.LargeRadius)
    host.clipToOutline = true
    val cover = GameCoverArt(this,game,true).apply { scaleX = 1f; scaleY = 1f }
    host.addView(cover)
    cover.animate().scaleX(1.05f).scaleY(1.05f).setDuration(6000L).start()
    val shade = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.BOTTOM
        setPadding(dp(18),dp(12),dp(52),dp(16))
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(0,0x1205070d,0xff05070d.toInt()))
        addView(gameText(if (game.id == prefs().getString("last_game",null)) "CONTINUE PLAYING" else "FEATURED",12,color))
        addView(gameText(game.title,30).apply { setPadding(0,dp(4),0,0) })
        alpha = 0f
        translationY = dp(12).toFloat()
    }
    host.addView(shade)
    shade.animate().alpha(1f).translationY(0f).setDuration(250L).start()
    host.addView(ConsoleButton(this,"Play ${game.title}",color,true,Glyph.PLAY,true) { launchGame(game) },
        FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END or Gravity.BOTTOM).apply {
            marginEnd = dp(10); bottomMargin = dp(12)
        })
}

private class ViewDot(
    context: android.content.Context,
    selected: Boolean,
    click: () -> Unit
) : TextView(context) {
    init {
        text = if (selected) "●" else "○"
        textSize = 12f
        gravity = Gravity.CENTER
        setTextColor(if (selected) T.Cyan else T.Muted)
        setOnClickListener { click() }
        isFocusable = true
    }
}

private fun GamesActivity.playCarouselMove() {
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastMoveSoundMs >= 90L) {
        lastMoveSoundMs = now
        audioEngine.playSfx("ui_move")
    }
}

private fun GamesActivity.miniFeature(game: GameDef) = FrameLayout(this).apply {
    background = T.surface(context,T.Glass,T.Border,T.LargeRadius)
    clipToOutline = true
    addView(GameCoverArt(this@miniFeature,game,true))
    addView(gameText(game.title,16).apply {
        gravity = Gravity.BOTTOM
        setPadding(dp(12),dp(8),dp(8),dp(10))
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(0,0xd705070d.toInt()))
    })
    isFocusable = true
    setOnClickListener { launchGame(game) }
    setOnFocusChangeListener { _, focused -> if (focused) audioEngine.playSfx("ui_move") }
}
