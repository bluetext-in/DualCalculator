package `in`.bluetext.dualcalculator

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.addCallback
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.GameAudioEngine
import `in`.bluetext.dualcalculator.games.ui.consoleToast
import com.google.android.gms.ads.AdView
import `in`.bluetext.dualcalculator.games.core.AchievementRegistry
import `in`.bluetext.dualcalculator.games.core.AdsService
import `in`.bluetext.dualcalculator.games.core.DailyService
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameDifficulty
import `in`.bluetext.dualcalculator.games.core.GameSaveStore
import `in`.bluetext.dualcalculator.games.core.GameSession
import `in`.bluetext.dualcalculator.games.core.ProgressionService
import `in`.bluetext.dualcalculator.games.core.ScoreType
import java.util.Calendar

/**
 * Native 100% Kotlin Game Center with catalog hub UI, search, category filters,
 * XP/Level progression, achievements, and boot chime.
 */
class GamesActivity : AppCompatActivity() {

    internal lateinit var root: LinearLayout
    internal lateinit var content: FrameLayout
    internal lateinit var header: `in`.bluetext.dualcalculator.games.ui.HudBar
    internal var inGame = false
    internal var activeSession: GameSession? = null
    internal var activeContext: GameContext? = null
    internal var activeGameId: String? = null
    internal var settingsOverlay: View? = null
    internal lateinit var atmosphere: `in`.bluetext.dualcalculator.games.ui.ConsoleSky
    internal var pausedForResume = false
    internal var suppressFocusPause = false
    internal var hubPreferredLandscape = false
    private var bootShown = false
    internal var selectedCategory = "All"
    internal var currentTab = 0 // 0=Home, 1=Library, 2=Favorites, 3=Profile
    internal var searchQuery = ""
    internal val games: List<GameDef> by lazy { loadCatalogGames() }
    internal val saveStore by lazy { GameSaveStore(this) }
    internal val progressionService by lazy { ProgressionService(this, afterResult = ::notifyNewAchievements) }
    internal var hubBannerView: AdView? = null
    internal val adsService by lazy {
        AdsService(
            activity = this,
            prefs = prefs(),
            onFullScreenStart = {
                suppressFocusPause = true
                if (inGame) activeSession?.pause()
                audioEngine.stopMusic()
            },
            onFullScreenEnd = {
                suppressFocusPause = false
                if (inGame && !pausedForResume) activeSession?.resume()
                if (!inGame && isMusicOn()) audioEngine.startMusic()
            }
        )
    }
    internal var activeGameStartMs = 0L

    internal val audioEngine by lazy { GameAudioEngine(::isSoundOn, ::isMusicOn, this) }

    internal fun prefs() = getSharedPreferences("dc_native_games", Context.MODE_PRIVATE)
    internal fun getBest(key: String) = progressionService.getBestScore(key)
    internal fun getXp() = progressionService.getXp()
    internal fun getCoins() = progressionService.getCoins()
    internal fun getLevel() = progressionService.getLevel()
    internal fun getGamesPlayed() = progressionService.getGamesPlayed()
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
        hubBannerView?.resume()
        if (inGame && pausedForResume) {
            showResumeOverlayIfNeeded()
        } else if (isMusicOn()) {
            audioEngine.startMusic()
        }
    }

    override fun onPause() {
        hubBannerView?.pause()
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
        hubBannerView?.destroy()
        hubBannerView = null
        disposeActiveSession()
        audioEngine.release()
        super.onDestroy()
    }

    internal fun recordScore(key: String, score: Int) {
        val def = games.firstOrNull { it.id == key }
        val scoreType = def?.scoreType ?: ScoreType.POINTS
        val prevBest = progressionService.getBestScore(key)
        progressionService.recordResultWithReward(
            gameId = key,
            score = score,
            scoreType = scoreType,
            won = scoreType == ScoreType.WINS && score > 0
        )
        audioEngine.playSfx(if (score > prevBest) "win" else "coin")
    }

    internal fun notifyNewAchievements() {
        val newly = AchievementRegistry.checkAndUnlock(prefs())
        if (newly.isNotEmpty()) {
            val title = if (newly.size == 1) newly.first().title else "${newly.size} achievements"
            consoleToast("Unlocked: $title  ·  +${newly.sumOf { it.rewardCoins }} coins")
            audioEngine.playSfx("level")
            activeContext?.haptics?.success()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window,false)
        onBackPressedDispatcher.addCallback(this) { navigateBack() }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF090E1A.toInt())
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.Builder(insets).setInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
                androidx.core.graphics.Insets.NONE).build()
        }
        header = `in`.bluetext.dualcalculator.games.ui.HudBar(this)
        root.addView(header)
        content = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(content)
        setContentView(root)
        DailyService.updateLoginStreak(prefs())
        AchievementRegistry.checkAndUnlock(prefs())
        adsService.preloadAll()
        showHub()
        val today = Calendar.getInstance().let { "${it.get(Calendar.YEAR)}-${it.get(Calendar.DAY_OF_YEAR)}" }
        if (!bootShown && prefs().getString("last_intro_day", null) != today) {
            bootShown = true
            prefs().edit().putString("last_intro_day", today).apply()
            playBootIntro()
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        root.requestApplyInsets()
        if (!inGame) showHub()
    }
}
