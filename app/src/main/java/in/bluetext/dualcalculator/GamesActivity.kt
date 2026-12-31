package `in`.bluetext.dualcalculator

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.SoundEffectConstants
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.games.GameAudioEngine
import java.util.Calendar

/**
 * Native 100% Kotlin Game Center with catalog hub UI, search, category filters,
 * XP/Level progression, achievements, and boot chime.
 */
class GamesActivity : AppCompatActivity() {

    internal lateinit var root: LinearLayout
    internal lateinit var content: FrameLayout
    internal lateinit var tvTitle: TextView
    internal var inGame = false
    private var bootShown = false
    internal var selectedCategory = "All"
    internal var currentTab = 0 // 0=Home, 1=Library, 2=Favorites, 3=Profile
    internal var searchQuery = ""
    internal val games: List<GameDef> by lazy { loadCatalogGames() }

    internal val audioEngine by lazy { GameAudioEngine(::isSoundOn, ::isMusicOn) }

    internal fun prefs() = getSharedPreferences("dc_native_games", Context.MODE_PRIVATE)
    internal fun getBest(key: String) = prefs().getInt("best_$key", 0)
    internal fun getXp() = prefs().getInt("xp", 0)
    internal fun getCoins() = prefs().getInt("coins", 0)
    internal fun getLevel() = (getXp() / 100) + 1
    internal fun getGamesPlayed() = prefs().getInt("played", 0)
    internal fun isSoundOn() = prefs().getBoolean("sound_on", true)
    internal fun setSoundOn(on: Boolean) = prefs().edit().putBoolean("sound_on", on).apply()
    internal fun isMusicOn() = prefs().getBoolean("music_on", true)
    internal fun setMusicOn(on: Boolean) = prefs().edit().putBoolean("music_on", on).apply()

    internal fun getFavorites(): Set<String> =
        prefs().getStringSet("fav_games", emptySet())?.toSet() ?: emptySet()

    internal fun toggleFavorite(id: String) {
        val next = getFavorites().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs().edit().putStringSet("fav_games", next).apply()
    }

    override fun onResume() {
        super.onResume()
        if (isMusicOn()) audioEngine.startMusic()
    }

    override fun onPause() {
        audioEngine.stopMusic()
        super.onPause()
    }

    override fun onDestroy() {
        audioEngine.stopMusic()
        super.onDestroy()
    }

    internal fun recordScore(key: String, score: Int) {
        val prev = getBest(key)
        val earnedXp = (score / 2).coerceAtLeast(5)
        val earnedCoins = (score / 5).coerceAtLeast(2)
        prefs().edit().apply {
            if (score > prev) putInt("best_$key", score)
            putInt("xp", getXp() + earnedXp)
            putInt("coins", getCoins() + earnedCoins)
            putInt("played", getGamesPlayed() + 1)
            apply()
        }
        audioEngine.playSfx(if (score > prev) "win" else "coin")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF090E1A.toInt())
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        root.addView(buildTopBar(::dp))
        content = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(content)
        setContentView(root)

        showHub()
        val today = Calendar.getInstance().let { "${it.get(Calendar.YEAR)}-${it.get(Calendar.DAY_OF_YEAR)}" }
        if (!bootShown && prefs().getString("last_intro_day", null) != today) {
            bootShown = true
            prefs().edit().putString("last_intro_day", today).apply()
            playBootIntro()
        }
    }

    private fun buildTopBar(dp: (Int) -> Int): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        bar.addView(iconTopBtn("←", 18f, dp(44), dp(44), 0) {
            it.playSoundEffect(SoundEffectConstants.CLICK)
            if (inGame) showHub() else finish()
        })
        tvTitle = TextView(this).apply {
            text = "GAME CENTER"; textSize = 17f; letterSpacing = 0.08f
            setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) }
        }
        bar.addView(tvTitle)
        bar.addView(iconTopBtn(if (isSoundOn()) "🔊" else "🔇", 15f, dp(40), dp(36), dp(6)) { v ->
            val next = !isSoundOn(); setSoundOn(next)
            (v as MaterialButton).text = if (next) "🔊" else "🔇"
            if (next) audioEngine.playSfx("click")
        })
        bar.addView(iconTopBtn(if (isMusicOn()) "🎵" else "🔕", 15f, dp(40), dp(36), dp(6)) { v ->
            val next = !isMusicOn(); setMusicOn(next)
            (v as MaterialButton).text = if (next) "🎵" else "🔕"
            if (next) audioEngine.startMusic() else audioEngine.stopMusic()
        })
        bar.addView(iconTopBtn("🏆", 15f, dp(40), dp(36), dp(6)) { showAchievementsDialog() })
        var isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        bar.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = if (isLand) "Vertical" else "Horizontal"; textSize = 12f
            minWidth = 0; insetTop = 0; insetBottom = 0; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
            setOnClickListener {
                isLand = !isLand
                requestedOrientation = if (isLand) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                text = if (isLand) "Vertical" else "Horizontal"
            }
        })
        return bar
    }

    private fun iconTopBtn(label: String, size: Float, w: Int, h: Int, endMargin: Int, onClick: (android.view.View) -> Unit) =
        MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = label; textSize = size; minWidth = 0; insetTop = 0; insetBottom = 0
            setPadding(0, 0, 0, 0); setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(w, h).apply { marginEnd = endMargin }
            setOnClickListener(onClick)
        }

    internal fun showAchievementsDialog() {
        val played = getGamesPlayed(); val xp = getXp(); val coins = getCoins(); val lvl = getLevel()
        val items = arrayOf(
            (if (played >= 1) "✅" else "🔒") + " First Game  ($played/1)",
            (if (played >= 10) "✅" else "🔒") + " Arcade Regular  ($played/10)",
            (if (xp >= 100) "✅" else "🔒") + " Level 2 Player  ($xp/100 XP)",
            (if (coins >= 50) "✅" else "🔒") + " Coin Collector  ($coins/50 🪙)",
            (if (getBest("gomoku") >= 1) "✅" else "🔒") + " Gomoku Winner",
            (if (getBest("watersort") >= 10) "✅" else "🔒") + " Water Sort Solver",
            (if (getBest("pianotiles") >= 15) "✅" else "🔒") + " Rhythm Pro (15+ tiles)"
        )
        AlertDialog.Builder(this)
            .setTitle("🏆 Achievements  •  LVL $lvl")
            .setItems(items, null)
            .setPositiveButton("Close", null)
            .show()
    }
}
