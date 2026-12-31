package `in`.bluetext.dualcalculator

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.GameAudioEngine
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameDifficulty
import `in`.bluetext.dualcalculator.games.core.GameSaveStore
import `in`.bluetext.dualcalculator.games.core.GameSession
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
    internal var activeSession: GameSession? = null
    internal var activeContext: GameContext? = null
    internal var activeGameId: String? = null
    internal var pauseOverlay: View? = null
    internal var pausedForResume = false
    internal var suppressFocusPause = false
    internal var hubPreferredLandscape = false
    private var bootShown = false
    internal var selectedCategory = "All"
    internal var currentTab = 0 // 0=Home, 1=Library, 2=Favorites, 3=Profile
    internal var searchQuery = ""
    internal val games: List<GameDef> by lazy { loadCatalogGames() }
    internal val saveStore by lazy { GameSaveStore(this) }

    internal val audioEngine by lazy { GameAudioEngine(::isSoundOn, ::isMusicOn, this) }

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
    internal fun isHapticsOn() = prefs().getBoolean("haptics_on", true)
    internal fun setHapticsOn(on: Boolean) = prefs().edit().putBoolean("haptics_on", on).apply()
    internal fun getDifficulty(): GameDifficulty =
        runCatching { GameDifficulty.valueOf(prefs().getString("difficulty", GameDifficulty.NORMAL.name)!!) }
            .getOrDefault(GameDifficulty.NORMAL)

    internal fun getFavorites(): Set<String> =
        prefs().getStringSet("fav_games", emptySet())?.toSet() ?: emptySet()

    internal fun toggleFavorite(id: String) {
        val next = getFavorites().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs().edit().putStringSet("fav_games", next).apply()
    }

    override fun onResume() {
        super.onResume()
        if (inGame && pausedForResume) {
            showResumeOverlayIfNeeded()
        } else if (isMusicOn()) {
            audioEngine.startMusic()
        }
    }

    override fun onPause() {
        if (inGame) pauseActiveGameForInterrupt()
        audioEngine.stopMusic()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (suppressFocusPause) return
        if (!hasFocus && inGame) {
            pauseActiveGameForInterrupt()
        } else if (hasFocus && inGame && pausedForResume) {
            showResumeOverlayIfNeeded()
        }
    }

    override fun onDestroy() {
        disposeActiveSession()
        audioEngine.release()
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
}
