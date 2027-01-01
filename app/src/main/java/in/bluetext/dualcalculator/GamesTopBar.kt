package `in`.bluetext.dualcalculator

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.GameOverlayTheme
import `in`.bluetext.dualcalculator.games.core.GameOverlayTheme.action
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.navigateBack() {
    audioEngine.playSfx("ui_back")
    when {
        settingsOverlay != null -> {
            content.removeView(settingsOverlay)
            settingsOverlay = null
        }
        inGame -> showHub()
        else -> finish()
    }
}

internal fun GamesActivity.updatePauseControl(enabled: Boolean) {
    header.findViewWithTag<View>("pause")?.let {
        it.visibility = if (enabled) View.VISIBLE else View.INVISIBLE
    }
}

internal fun GamesActivity.bindHeader(game: GameDef?) {
    val controls = WindowCompat.getInsetsController(window, root)
    controls.isAppearanceLightStatusBars = false
    controls.isAppearanceLightNavigationBars = false
    controls.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (game == null) controls.show(WindowInsetsCompat.Type.systemBars())
    else controls.hide(WindowInsetsCompat.Type.systemBars())
    header.removeAllViews()
    fun icon(name: String, glyph: Glyph, click: () -> Unit): ConsoleButton {
        val control = ConsoleButton(this,name,glyph = glyph,iconOnly = true,click = click)
        header.addView(control,LinearLayout.LayoutParams(dp(48),dp(48)).apply {
            if (glyph != Glyph.BACK) marginStart = dp(8)
        })
        return control
    }
    if (game == null) {
        icon("Back",Glyph.BACK,::navigateBack)
        val tabs = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        val tabSpec = listOf("My" to 0,"Discover" to 1,"Find games" to 2)
        tabSpec.forEach { (label,index) ->
            val text = TextView(this).apply {
                this.text = label
                textSize = 14f
                typeface = if (currentTab == index) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (currentTab == index) T.Ink else T.Muted)
                gravity = Gravity.CENTER
                isFocusable = true
                setPadding(dp(7),0,dp(7),0)
                setOnClickListener {
                    if (currentTab != index) {
                        audioEngine.playSfx("ui_tab")
                        currentTab = index
                        selectedCategory = "All"
                        showHub()
                    }
                }
            }
            tabs.addView(text,LinearLayout.LayoutParams(-2,dp(48)))
        }
        header.addView(tabs,LinearLayout.LayoutParams(0,dp(48),1f).apply { marginStart = dp(4) })
        icon(if (isMusicOn()) "Music on" else "Music off",Glyph.COIN) {
            setMusicOn(!isMusicOn())
            if (isMusicOn() && !introVisible) audioEngine.startMusic("Hub") else audioEngine.stopMusic()
            showHub()
        }
        icon("Search games",Glyph.SEARCH) {
            if (currentTab != 2) { audioEngine.playSfx("ui_tab"); currentTab = 2; selectedCategory = "All"; showHub() }
        }
        icon("Profile",Glyph.PROFILE) {
            audioEngine.playSfx("ui_tab")
            currentTab = 3
            showHub()
        }
        icon("Achievements",Glyph.TROPHY) { if (settingsOverlay == null) showAchievementsScreen() }
        icon("Settings",Glyph.SETTINGS) {
            if (settingsOverlay != null) navigateBack() else {
                val sheet = GameOverlayTheme.card(this,"Console settings") {
                    addConsoleSettings()
                    action("Done",T.Cyan,true,Glyph.CHECK,::navigateBack)
                }
                settingsOverlay = sheet
                content.addView(sheet)
            }
        }
    } else {
        icon("Back",Glyph.BACK,::navigateBack)
        header.title.text = game.title
        header.heading()
        icon("Pause",Glyph.PAUSE) { (activeSession as? GameHostFrame)?.requestPause() }.tag = "pause"
    }
}

internal fun ModalCard.addConsoleSettings() {
    val host = context as? GamesActivity ?: return
    fun toggle(name: String, initial: Boolean, change: (Boolean) -> Unit) {
        var enabled = initial
        fun label() = "$name   ·   ${if (enabled) "On" else "Off"}"
        lateinit var button: ConsoleButton
        button = ConsoleButton(host,label()) {
            enabled = !enabled
            change(enabled)
            button.text = label()
            button.setTextColor(if (enabled) T.Cyan else T.Muted)
        }
        button.setTextColor(if (enabled) T.Cyan else T.Muted)
        addView(button,LinearLayout.LayoutParams(-1,host.dp(48)).apply { topMargin = host.dp(8) })
    }
    toggle("Sound",host.isSoundOn(),host::setSoundOn)
    toggle("Music",host.isMusicOn()) { enabled ->
        host.setMusicOn(enabled)
        if (enabled && !host.inGame) host.audioEngine.startMusic("Hub") else if (!enabled) host.audioEngine.stopMusic()
    }
    toggle("Haptics",host.isHapticsOn(),host::setHapticsOn)
    if (host.activeContext?.gameDef?.supportsLandscape != false) {
        action("Rotate screen",T.Cyan,false,Glyph.RETRY) {
            val landscape = resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
            if (!host.inGame) host.hubPreferredLandscape = landscape
            host.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
}
