package `in`.bluetext.dualcalculator

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton

internal fun GamesActivity.buildTopBar(dp: (Int) -> Int): LinearLayout {
    val bar = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(8), dp(12), dp(8))
    }
    bar.addView(iconTopBtn("←", 18f, dp(44), dp(44), 0) {
        it.playSoundEffect(SoundEffectConstants.CLICK)
        if (inGame) {
            disposeActiveSession()
            showHub()
        } else {
            finish()
        }
    })
    tvTitle = TextView(this).apply {
        text = "GAME CENTER"
        textSize = 17f
        letterSpacing = 0.08f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(12)
        }
    }
    bar.addView(tvTitle)
    bar.addView(iconTopBtn(if (isSoundOn()) "🔊" else "🔇", 15f, dp(40), dp(36), dp(6)) { v ->
        val next = !isSoundOn()
        setSoundOn(next)
        (v as MaterialButton).text = if (next) "🔊" else "🔇"
        if (next) audioEngine.playSfx("click")
    })
    bar.addView(iconTopBtn(if (isMusicOn()) "🎵" else "🔕", 15f, dp(40), dp(36), dp(6)) { v ->
        val next = !isMusicOn()
        setMusicOn(next)
        (v as MaterialButton).text = if (next) "🎵" else "🔕"
        if (next) audioEngine.startMusic() else audioEngine.stopMusic()
    })
    bar.addView(iconTopBtn(if (isHapticsOn()) "📳" else "📴", 15f, dp(40), dp(36), dp(6)) { v ->
        val next = !isHapticsOn()
        setHapticsOn(next)
        (v as MaterialButton).text = if (next) "📳" else "📴"
        if (next) activeContext?.haptics?.light()
    })
    bar.addView(iconTopBtn("🏆", 15f, dp(40), dp(36), dp(6)) { showAchievementsDialog() })
    var isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val orientBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
        tag = "dc_orient_toggle"
        text = if (isLand) "Vertical" else "Horizontal"
        textSize = 12f
        minWidth = 0
        insetTop = 0
        insetBottom = 0
        setTextColor(Color.WHITE)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
        setOnClickListener {
            isLand = !isLand
            if (!inGame) hubPreferredLandscape = isLand
            requestedOrientation = if (isLand) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            text = if (isLand) "Vertical" else "Horizontal"
        }
    }
    bar.addView(orientBtn)
    return bar
}

private fun GamesActivity.iconTopBtn(
    label: String,
    size: Float,
    w: Int,
    h: Int,
    endMargin: Int,
    onClick: (View) -> Unit
) = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
    text = label
    textSize = size
    minWidth = 0
    insetTop = 0
    insetBottom = 0
    setPadding(0, 0, 0, 0)
    setTextColor(Color.WHITE)
    layoutParams = LinearLayout.LayoutParams(w, h).apply { marginEnd = endMargin }
    setOnClickListener(onClick)
}

internal fun GamesActivity.showAchievementsDialog() {
    val played = getGamesPlayed()
    val xp = getXp()
    val coins = getCoins()
    val lvl = getLevel()
    val items = arrayOf(
        (if (played >= 1) "✅" else "🔒") + " First Game  ($played/1)",
        (if (played >= 10) "✅" else "🔒") + " Arcade Regular  ($played/10)",
        (if (xp >= 100) "✅" else "🔒") + " Level 2 Player  ($xp/100 XP)",
        (if (coins >= 50) "✅" else "🔒") + " Coin Collector  ($coins/50 🪙)",
        (if (getBest("gomoku") >= 1) "✅" else "🔒") + " Gomoku Winner",
        (if (getBest("watersort") >= 10) "✅" else "🔒") + " Water Sort Solver",
        (if (getBest("pianotiles") >= 15) "✅" else "🔒") + " Rhythm Pro (15+ tiles)"
    )
    suppressFocusPause = true
    AlertDialog.Builder(this)
        .setTitle("🏆 Achievements  •  LVL $lvl")
        .setItems(items, null)
        .setPositiveButton("Close", null)
        .setOnDismissListener { suppressFocusPause = false }
        .show()
}
