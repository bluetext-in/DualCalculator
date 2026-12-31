package `in`.bluetext.dualcalculator

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.GameOverlayTheme
import `in`.bluetext.dualcalculator.games.core.GameOverlayTheme.action
import `in`.bluetext.dualcalculator.games.ui.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal fun GamesActivity.navigateBack() {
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
    icon("Back",Glyph.BACK,::navigateBack)
    header.title.text = game?.title ?: "Game Center"
    header.heading()
    if (game == null) {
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
        if (enabled) host.audioEngine.startMusic() else host.audioEngine.stopMusic()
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
