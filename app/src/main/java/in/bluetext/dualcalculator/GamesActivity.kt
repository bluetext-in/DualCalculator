package `in`.bluetext.dualcalculator

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import kotlin.math.abs
import kotlin.random.Random

/**
 * Native 100% Kotlin Game Center with 50 playable games across 10 native engines,
 * Roblox-style hub UI, search, category filters, XP/Level progression, and boot chime.
 */
class GamesActivity : AppCompatActivity() {

    private enum class Engine { RUNNER, BREAKER, SKYHOP, SWAT, SNAKE, MERGE2048, TTT, MEMORY, SHOOTER, REFLEX, GOMOKU, PIANO, WATERSORT, BUBBLE, CAT, CONNECT4, MINESWEEPER, FALLING, WOODBLOCK, SUDOKU, LIGHTSOUT, REVERSI, HANGMAN, SCRAMBLE, BLACKJACK, CHECKERS, DOTSBOXES, WHACKMOLE, WORDGUESS, PONG, TOWER, FLAPPY, TRIVIA }

    private data class GameDef(
        val id: String,
        val title: String,
        val category: String,
        val icon: String,
        val engine: Engine,
        val primary: Int,
        val secondary: Int,
        val speedScale: Float = 1f
    )

    private lateinit var root: LinearLayout
    private lateinit var content: FrameLayout
    private lateinit var tvTitle: TextView
    private var inGame = false
    private var bootShown = false
    private var selectedCategory = "All"
    private var currentTab = 0 // 0=Home, 1=Library, 2=Favorites, 3=Profile
    private var searchQuery = ""

    private fun getFavorites(): Set<String> =
        prefs().getStringSet("fav_games", emptySet())?.toSet() ?: emptySet()

    private fun toggleFavorite(id: String) {
        val next = getFavorites().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs().edit().putStringSet("fav_games", next).apply()
    }

    private val categories = listOf("All", "Board", "Puzzle", "Sort", "Word", "Card", "Arcade")

    private val games: List<GameDef> by lazy { loadCatalogGames() }

    private fun loadCatalogGames(): List<GameDef> = listOf(
        GameDef("gomoku", "Gomoku", "Board", "⚫", Engine.GOMOKU, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f),
        GameDef("woodblock", "Wood Block", "Puzzle", "🪵", Engine.WOODBLOCK, 0xFF92400E.toInt(), 0xFF451A03.toInt(), 1.0f),
        GameDef("checkers", "Checkers", "Board", "♟️", Engine.CHECKERS, 0xFF92400E.toInt(), 0xFF451A03.toInt(), 1.0f),
        GameDef("dotsboxes", "Dots & Boxes", "Board", "🟦", Engine.DOTSBOXES, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f),
        GameDef("pianotiles", "Piano Tiles", "Arcade", "🎹", Engine.PIANO, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 1.0f),
        GameDef("pong", "Pong", "Arcade", "🏓", Engine.PONG, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f),
        GameDef("chattycat", "Chatty Cat", "Arcade", "🐱", Engine.CAT, 0xFFEA580C.toInt(), 0xFF7C2D12.toInt(), 1.0f),
        GameDef("blocks", "Falling Blocks", "Puzzle", "🧱", Engine.FALLING, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f),
        GameDef("trivia", "Trivia Quiz", "Word", "❓", Engine.TRIVIA, 0xFF7E22CE.toInt(), 0xFF4C1D95.toInt(), 1.0f),
        GameDef("bubble", "Bubble Shooter", "Arcade", "🫧", Engine.BUBBLE, 0xFF5B3BFF.toInt(), 0xFF1E1B4B.toInt(), 1.0f),
        GameDef("scramble", "Word Scramble", "Word", "🔤", Engine.SCRAMBLE, 0xFF15803D.toInt(), 0xFF14532D.toInt(), 1.0f),
        GameDef("hangman", "Hangman", "Word", "📝", Engine.HANGMAN, 0xFF0F766E.toInt(), 0xFF115E59.toInt(), 1.0f),
        GameDef("sudoku", "Sudoku", "Puzzle", "🔢", Engine.SUDOKU, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f),
        GameDef("tower", "Tower Stacker", "Arcade", "🏗️", Engine.TOWER, 0xFFB45309.toInt(), 0xFF78350F.toInt(), 1.0f),
        GameDef("blackjack", "Blackjack", "Card", "🂡", Engine.BLACKJACK, 0xFF0F5132.toInt(), 0xFF064E3B.toInt(), 1.0f),
        GameDef("watersort", "Water Sort", "Sort", "🧪", Engine.WATERSORT, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), 1.0f),
        GameDef("flappy", "Flappy Sky", "Arcade", "🕊️", Engine.FLAPPY, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt(), 1.0f),
        GameDef("whackmole", "Whack-A-Mole", "Arcade", "🔨", Engine.WHACKMOLE, 0xFF14532D.toInt(), 0xFF052E16.toInt(), 1.0f),
        GameDef("alienwave", "Alien Wave", "Arcade", "👾", Engine.SHOOTER, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f),
        GameDef("ballrun", "Ball Run", "Arcade", "⚽", Engine.RUNNER, 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt(), 1.0f),
        GameDef("connect4", "Connect Four", "Board", "🔴", Engine.CONNECT4, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f),
        GameDef("wordguess", "Word Guess", "Word", "🟩", Engine.WORDGUESS, 0xFF15803D.toInt(), 0xFF14532D.toInt(), 1.0f),
        GameDef("lightsout", "Lights Out", "Puzzle", "💡", Engine.LIGHTSOUT, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), 1.0f),
        GameDef("n2048", "2048", "Puzzle", "2️⃣", Engine.MERGE2048, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f),
        GameDef("minesweeper", "Minesweeper", "Puzzle", "💣", Engine.MINESWEEPER, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 1.0f),
        GameDef("tictac", "Tic Tac Toe", "Board", "❌", Engine.TTT, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f),
        GameDef("reversi", "Reversi", "Board", "🟢", Engine.REVERSI, 0xFF166534.toInt(), 0xFF14532D.toInt(), 1.0f)
    )

    private fun prefs() = getSharedPreferences("dc_native_games", Context.MODE_PRIVATE)
    private fun getBest(key: String) = prefs().getInt("best_$key", 0)
    private fun getXp() = prefs().getInt("xp", 0)
    private fun getCoins() = prefs().getInt("coins", 0)
    private fun getLevel() = (getXp() / 100) + 1
    private fun getGamesPlayed() = prefs().getInt("played", 0)
    private fun isSoundOn() = prefs().getBoolean("sound_on", true)
    private fun setSoundOn(on: Boolean) = prefs().edit().putBoolean("sound_on", on).apply()
    private fun isMusicOn() = prefs().getBoolean("music_on", true)
    private fun setMusicOn(on: Boolean) = prefs().edit().putBoolean("music_on", on).apply()

    private val audioEngine by lazy {
        `in`.bluetext.dualcalculator.games.GameAudioEngine(::isSoundOn, ::isMusicOn)
    }

    private fun playSfx(tone: Int, durationMs: Int = 120) {
        if (!isSoundOn()) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
            tg.startTone(tone, durationMs)
            root.postDelayed({ tg.release() }, durationMs + 100L)
        } catch (_: Exception) {}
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

    private fun recordScore(key: String, score: Int) {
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

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        topBar.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "←"
            textSize = 18f
            minWidth = 0
            insetTop = 0
            insetBottom = 0
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            setOnClickListener {
                it.playSoundEffect(SoundEffectConstants.CLICK)
                if (inGame) showHub() else finish()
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
        topBar.addView(tvTitle)

        // Sound Mute/Unmute toggle (BlueTEXT cabinet bar pattern)
        topBar.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = if (isSoundOn()) "🔊" else "🔇"
            textSize = 15f
            minWidth = 0
            insetTop = 0
            insetBottom = 0
            setPadding(0, 0, 0, 0)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(36)).apply { marginEnd = dp(6) }
            setOnClickListener {
                val next = !isSoundOn()
                setSoundOn(next)
                text = if (next) "🔊" else "🔇"
                if (next) audioEngine.playSfx("click")
            }
        })

        // Music Mute/Unmute toggle
        topBar.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = if (isMusicOn()) "🎵" else "🔕"
            textSize = 15f
            minWidth = 0
            insetTop = 0
            insetBottom = 0
            setPadding(0, 0, 0, 0)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(36)).apply { marginEnd = dp(6) }
            setOnClickListener {
                val next = !isMusicOn()
                setMusicOn(next)
                text = if (next) "🎵" else "🔕"
                if (next) audioEngine.startMusic() else audioEngine.stopMusic()
            }
        })

        // Achievements / Leaderboards dialog
        topBar.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "🏆"
            textSize = 15f
            minWidth = 0
            insetTop = 0
            insetBottom = 0
            setPadding(0, 0, 0, 0)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(36)).apply { marginEnd = dp(6) }
            setOnClickListener { showAchievementsDialog() }
        })

        var isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        topBar.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = if (isLand) "Vertical" else "Horizontal"
            textSize = 12f
            minWidth = 0
            insetTop = 0
            insetBottom = 0
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
            setOnClickListener {
                isLand = !isLand
                requestedOrientation = if (isLand) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
                text = if (isLand) "Vertical" else "Horizontal"
            }
        })
        root.addView(topBar)

        content = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(content)
        setContentView(root)

        showHub()
        val today = java.util.Calendar.getInstance().let { "${it.get(java.util.Calendar.YEAR)}-${it.get(java.util.Calendar.DAY_OF_YEAR)}" }
        if (!bootShown && prefs().getString("last_intro_day", null) != today) {
            bootShown = true
            prefs().edit().putString("last_intro_day", today).apply()
            playBootIntro()
        }
    }

    private fun playBootIntro() {
        val d = resources.displayMetrics.density
        val overlay = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF000000.toInt(), 0xFF050B18.toInt(), 0xFF003733.toInt())
            )
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            isClickable = true
        }

        // Expanding neon energy ring (Redmi Game Turbo style)
        val ring = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke((4f * d).toInt(), 0xFF22F5D4.toInt())
            }
            scaleX = 0.2f
            scaleY = 0.2f
            alpha = 0f
            layoutParams = FrameLayout.LayoutParams((220f * d).toInt(), (220f * d).toInt(), Gravity.CENTER)
        }
        overlay.addView(ring)

        // Sweeping horizontal laser beam
        val beam = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.TRANSPARENT, 0xFF22F5D4.toInt(), Color.WHITE, 0xFF22F5D4.toInt(), Color.TRANSPARENT)
            )
            alpha = 0f
            scaleX = 0.1f
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (3f * d).toInt(), Gravity.CENTER)
        }
        overlay.addView(beam)

        val logo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            alpha = 0f
            scaleX = 1.45f
            scaleY = 1.45f
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        }
        logo.addView(TextView(this).apply {
            text = "⚡ GAME TURBO"
            textSize = 28f
            letterSpacing = 0.16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        logo.addView(TextView(this).apply {
            text = "PERFORMANCE BOOST  •  ${games.size} GAMES"
            textSize = 11f
            letterSpacing = 0.22f
            setTextColor(0xFF22F5D4.toInt())
            gravity = Gravity.CENTER
            setPadding(0, (6f * d).toInt(), 0, 0)
        })
        overlay.addView(logo)
        content.addView(overlay)

        var dismissed = false
        fun dismissIntro() {
            if (dismissed) return
            dismissed = true
            overlay.animate().cancel()
            overlay.animate().alpha(0f).setDuration(180L)
                .withEndAction { content.removeView(overlay) }
                .start()
        }
        overlay.setOnClickListener { dismissIntro() }

        // Play synthesized rising power-up chime only if sound is enabled
        if (isSoundOn()) audioEngine.playSfx("level")

        // Stage 1: Beam slash + ring pulse
        beam.animate().alpha(1f).scaleX(1f).setDuration(240L).withEndAction {
            beam.animate().alpha(0f).setDuration(220L).start()
        }.start()
        ring.animate().alpha(0.85f).scaleX(1.35f).scaleY(1.35f).setDuration(500L).withEndAction {
            ring.animate().alpha(0f).scaleX(1.8f).scaleY(1.8f).setDuration(240L).start()
        }.start()

        // Stage 2: Logo snap-in & brief hold (~1.2s total), then fade into hub
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280L).withEndAction {
            overlay.postDelayed({ dismissIntro() }, 650L)
        }.start()
    }

    private fun showAchievementsDialog() {
        val played = getGamesPlayed()
        val xp = getXp()
        val coins = getCoins()
        val lvl = getLevel()
        val items = listOf(
            (if (played >= 1) "✅" else "🔒") + " First Game  ($played/1)",
            (if (played >= 10) "✅" else "🔒") + " Arcade Regular  ($played/10)",
            (if (xp >= 100) "✅" else "🔒") + " Level 2 Player  ($xp/100 XP)",
            (if (coins >= 50) "✅" else "🔒") + " Coin Collector  ($coins/50 🪙)",
            (if (getBest("gomoku") >= 1) "✅" else "🔒") + " Gomoku Winner",
            (if (getBest("watersort") >= 10) "✅" else "🔒") + " Water Sort Solver",
            (if (getBest("pianotiles") >= 15) "✅" else "🔒") + " Rhythm Pro (15+ tiles)"
        )
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🏆 Achievements  •  LVL $lvl")
            .setItems(items.toTypedArray(), null)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showHub() {
        inGame = false
        tvTitle.text = "GAME CENTER"
        content.removeAllViews()

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val cyan = 0xFF6750A4.toInt() // M3 Expressive violet primary
        val bgDark = 0xFFFAF8F4.toInt() // Warm expressive cream surface
        val cardDark = 0xFFEBF5F0.toInt() // Tonal mint container
        val strokeDim = 0xFFC8D8D2.toInt()
        val favs = getFavorites()

        val filtered = games.filter { g ->
            (selectedCategory == "All" || g.category == selectedCategory) &&
                (searchQuery.isBlank() || g.title.contains(searchQuery, ignoreCase = true))
        }

        val rootFrame = FrameLayout(this).apply {
            setBackgroundColor(bgDark)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top compact status bar (XP/Coins pill + game count)
        val statusBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(6))
        }
        val xpPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(99).toFloat()
                setColor(cardDark)
                setStroke(dp(1), strokeDim)
            }
        }
        xpPill.addView(TextView(this).apply {
            text = "🪙 ${getCoins()}   LVL ${getLevel()}   ${getXp()} XP"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF003733.toInt())
        })
        statusBar.addView(xpPill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        statusBar.addView(TextView(this).apply {
            text = "${filtered.size} GAMES"
            textSize = 10f
            letterSpacing = 0.14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(cyan)
            setPadding(dp(10), 0, 0, 0)
        })
        mainCol.addView(statusBar)

        fun buildCategoryRow(): HorizontalScrollView {
            val tabScroll = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                setPadding(dp(14), dp(4), dp(14), dp(8))
            }
            val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (cat in categories) {
                val sel = cat == selectedCategory
                val pill = TextView(this).apply {
                    text = cat
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(if (sel) Color.WHITE else 0xFF14211E.toInt())
                    setPadding(dp(16), dp(7), dp(16), dp(7))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(99).toFloat()
                        setColor(if (sel) cyan else cardDark)
                        setStroke(dp(1), if (sel) cyan else strokeDim)
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(8) }
                    setOnClickListener {
                        audioEngine.playSfx("click")
                        selectedCategory = cat
                        showHub()
                    }
                }
                tabRow.addView(pill)
            }
            tabScroll.addView(tabRow)
            return tabScroll
        }

        val bodyScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(96))
        }

        when (currentTab) {
            0 -> {
                // Featured Hero Carousel (concept image6.png style)
                val featured = if (filtered.size >= 4) filtered.take(4) else filtered
                val heroScroll = HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    setPadding(dp(14), dp(4), dp(14), dp(6))
                    clipToPadding = false
                }
                val heroRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val cardW = (resources.displayMetrics.widthPixels - dp(44)).coerceAtLeast(dp(260))
                featured.forEach { g ->
                    val hero = FrameLayout(this).apply {
                        layoutParams = LinearLayout.LayoutParams(cardW, dp(196)).apply { marginEnd = dp(12) }
                        background = GradientDrawable(
                            GradientDrawable.Orientation.TL_BR,
                            intArrayOf(g.primary, g.secondary, 0xFF090E1A.toInt())
                        ).apply {
                            cornerRadius = dp(22).toFloat()
                            setStroke(dp(1), 0x5522F5D4)
                        }
                        setOnClickListener {
                            audioEngine.playSfx("level")
                            launchGame(g)
                        }
                    }
                    hero.addView(TextView(this).apply {
                        text = g.icon
                        textSize = 96f
                        alpha = 0.92f
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    })
                    val info = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(18), 0, dp(72), dp(16))
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.BOTTOM
                        )
                    }
                    info.addView(TextView(this).apply {
                        text = "FEATURED  •  ${g.category.uppercase()}"
                        textSize = 10f
                        letterSpacing = 0.14f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(0xFF7DF5E1.toInt())
                    })
                    info.addView(TextView(this).apply {
                        text = g.title
                        textSize = 24f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.WHITE)
                    })
                    hero.addView(info)
                    hero.addView(TextView(this).apply {
                        text = "▶"
                        textSize = 18f
                        gravity = Gravity.CENTER
                        setTextColor(0xFF003733.toInt())
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(0xFF7DF5E1.toInt())
                        }
                        layoutParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM or Gravity.END).apply {
                            setMargins(0, 0, dp(16), dp(16))
                        }
                    })
                    heroRow.addView(hero)
                }
                heroScroll.addView(heroRow)
                body.addView(heroScroll)

                val dots = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setPadding(0, dp(2), 0, dp(8))
                }
                featured.indices.forEach { i ->
                    dots.addView(View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(if (i == 0) 18 else 7), dp(7)).apply {
                            marginEnd = dp(6)
                        }
                        background = GradientDrawable().apply {
                            cornerRadius = dp(99).toFloat()
                            setColor(if (i == 0) cyan else 0xFF334155.toInt())
                        }
                    })
                }
                body.addView(dots)

                body.addView(buildCategoryRow())

                val half = (filtered.size + 1) / 2
                listOf(filtered.take(half), filtered.drop(half)).forEach { items ->
                    if (items.isEmpty()) return@forEach
                    val rScroll = HorizontalScrollView(this).apply {
                        isHorizontalScrollBarEnabled = false
                        setPadding(dp(14), dp(4), dp(14), dp(10))
                        clipToPadding = false
                    }
                    val rRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    items.forEach { g ->
                        val isFav = favs.contains(g.id)
                        val poster = FrameLayout(this).apply {
                            layoutParams = LinearLayout.LayoutParams(dp(106), dp(148)).apply { marginEnd = dp(10) }
                            background = GradientDrawable(
                                GradientDrawable.Orientation.TL_BR,
                                intArrayOf(g.primary, g.secondary)
                            ).apply {
                                cornerRadius = dp(16).toFloat()
                                setStroke(dp(1), 0x33FFFFFF)
                            }
                            setOnClickListener {
                                audioEngine.playSfx("click")
                                launchGame(g)
                            }
                        }
                        poster.addView(TextView(this).apply {
                            text = g.icon
                            textSize = 42f
                            gravity = Gravity.CENTER
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.CENTER
                            ).apply { bottomMargin = dp(14) }
                        })
                        poster.addView(TextView(this).apply {
                            text = g.title
                            textSize = 11f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            maxLines = 1
                            ellipsize = android.text.TextUtils.TruncateAt.END
                            setPadding(dp(6), 0, dp(6), dp(10))
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.BOTTOM
                            )
                        })
                        poster.addView(TextView(this).apply {
                            text = if (isFav) "★" else "☆"
                            textSize = 13f
                            setTextColor(if (isFav) 0xFFFACC15.toInt() else 0x88FFFFFF.toInt())
                            setPadding(dp(6), dp(4), dp(8), dp(6))
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.TOP or Gravity.END
                            )
                            setOnClickListener {
                                toggleFavorite(g.id)
                                showHub()
                            }
                        })
                        rRow.addView(poster)
                    }
                    rScroll.addView(rRow)
                    body.addView(rScroll)
                }
            }

            1, 2 -> {
                if (currentTab == 1) {
                    val searchInput = EditText(this).apply {
                        hint = "Search games..."
                        setHintTextColor(0xFF64748B.toInt())
                        setTextColor(Color.WHITE)
                        setText(searchQuery)
                        textSize = 14f
                        setSingleLine(true)
                        setPadding(dp(16), dp(10), dp(16), dp(10))
                        background = GradientDrawable().apply {
                            cornerRadius = dp(14).toFloat()
                            setColor(cardDark)
                            setStroke(dp(1), strokeDim)
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { setMargins(dp(14), dp(4), dp(14), dp(6)) }
                        setOnEditorActionListener { _, _, _ ->
                            searchQuery = text?.toString().orEmpty()
                            showHub()
                            true
                        }
                    }
                    body.addView(searchInput)
                    body.addView(buildCategoryRow())
                }

                val gridItems = if (currentTab == 2) games.filter { favs.contains(it.id) } else filtered
                if (gridItems.isEmpty()) {
                    body.addView(TextView(this).apply {
                        text = if (currentTab == 2) "No favorites yet.\nTap ☆ on any game card to pin it here." else "No games match your filter."
                        textSize = 14f
                        setTextColor(0xFF94A3B8.toInt())
                        gravity = Gravity.CENTER
                        setPadding(dp(24), dp(64), dp(24), dp(24))
                    })
                } else {
                    val cols = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 4 else 2
                    gridItems.chunked(cols).forEach { rowItems ->
                        val row = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            setPadding(dp(14), 0, dp(14), dp(12))
                        }
                        for (i in 0 until cols) {
                            val g = rowItems.getOrNull(i)
                            if (g == null) {
                                row.addView(View(this).apply {
                                    layoutParams = LinearLayout.LayoutParams(0, dp(168), 1f).apply {
                                        if (i < cols - 1) marginEnd = dp(12)
                                    }
                                })
                                continue
                            }
                            val isFav = favs.contains(g.id)
                            val card = FrameLayout(this).apply {
                                layoutParams = LinearLayout.LayoutParams(0, dp(168), 1f).apply {
                                    if (i < cols - 1) marginEnd = dp(12)
                                }
                                background = GradientDrawable(
                                    GradientDrawable.Orientation.TL_BR,
                                    intArrayOf(g.primary, g.secondary)
                                ).apply {
                                    cornerRadius = dp(18).toFloat()
                                    setStroke(dp(1), 0x44FFFFFF)
                                }
                                setOnClickListener {
                                    audioEngine.playSfx("click")
                                    launchGame(g)
                                }
                            }
                            card.addView(TextView(this).apply {
                                text = g.icon
                                textSize = 56f
                                gravity = Gravity.CENTER
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    Gravity.CENTER
                                ).apply { bottomMargin = dp(14) }
                            })
                            val labelBox = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(12), dp(6), dp(12), dp(10))
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    Gravity.BOTTOM
                                )
                            }
                            labelBox.addView(TextView(this).apply {
                                text = g.title
                                textSize = 14f
                                setTypeface(null, Typeface.BOLD)
                                setTextColor(Color.WHITE)
                                maxLines = 1
                                ellipsize = android.text.TextUtils.TruncateAt.END
                            })
                            labelBox.addView(TextView(this).apply {
                                text = g.category.uppercase()
                                textSize = 10f
                                setTextColor(0xCCFFFFFF.toInt())
                            })
                            card.addView(labelBox)
                            card.addView(TextView(this).apply {
                                text = if (isFav) "★" else "☆"
                                textSize = 18f
                                gravity = Gravity.CENTER
                                setTextColor(if (isFav) 0xFFFACC15.toInt() else 0xAAFFFFFF.toInt())
                                background = GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setColor(0x66000000)
                                }
                                layoutParams = FrameLayout.LayoutParams(dp(32), dp(32), Gravity.TOP or Gravity.END).apply {
                                    setMargins(0, dp(8), dp(8), 0)
                                }
                                setOnClickListener {
                                    toggleFavorite(g.id)
                                    showHub()
                                }
                            })
                            row.addView(card)
                        }
                        body.addView(row)
                    }
                }
            }

            3 -> {
                val pCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(24), dp(28), dp(24), dp(24))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(0xFF0E1D3B.toInt(), cardDark)
                    ).apply {
                        cornerRadius = dp(22).toFloat()
                        setStroke(dp(1), 0x4422F5D4)
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(dp(16), dp(8), dp(16), dp(16)) }
                }
                pCard.addView(TextView(this).apply {
                    text = "🎮"
                    textSize = 46f
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(0xFF091529.toInt())
                        setStroke(dp(3), cyan)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(88), dp(88))
                })
                pCard.addView(TextView(this).apply {
                    text = "LEVEL ${getLevel()}"
                    textSize = 24f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    setPadding(0, dp(12), 0, dp(2))
                })
                pCard.addView(TextView(this).apply {
                    text = "${getXp()} XP  •  🪙 ${getCoins()} Coins  •  ${getGamesPlayed()} Played"
                    textSize = 13f
                    setTextColor(0xFF94A3B8.toInt())
                })
                body.addView(pCard)
                body.addView(MaterialButton(this).apply {
                    text = "🏆 View Achievements"
                    textSize = 14f
                    setTextColor(0xFF050914.toInt())
                    backgroundTintList = ColorStateList.valueOf(cyan)
                    cornerRadius = dp(16)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                    ).apply { setMargins(dp(16), 0, dp(16), dp(12)) }
                    setOnClickListener { showAchievementsDialog() }
                })
            }
        }

        bodyScroll.addView(body)
        mainCol.addView(bodyScroll)
        rootFrame.addView(mainCol)

        // Floating Bottom Navigation Pill (concept image6.png style)
        val navPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(0xF5EBF5F0.toInt())
                setStroke(dp(1), strokeDim)
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(62),
                Gravity.BOTTOM
            ).apply { setMargins(dp(16), 0, dp(16), dp(14)) }
        }
        val navItems = listOf("🏠" to "Home", "▦" to "Library", "♡" to "Saved", "🏅" to "Profile")
        navItems.forEachIndexed { idx, (icon, label) ->
            val active = currentTab == idx
            val tab = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    audioEngine.playSfx("click")
                    currentTab = idx
                    showHub()
                }
            }
            tab.addView(TextView(this).apply {
                text = icon
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(if (active) cyan else 0xFF3F524C.toInt())
            })
            tab.addView(TextView(this).apply {
                text = label
                textSize = 10f
                gravity = Gravity.CENTER
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (active) cyan else 0xFF3F524C.toInt())
            })
            if (active) {
                tab.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(24), dp(3)).apply { topMargin = dp(2) }
                    background = GradientDrawable().apply {
                        cornerRadius = dp(99).toFloat()
                        setColor(cyan)
                    }
                })
            }
            navPill.addView(tab)
        }
        rootFrame.addView(navPill)
        content.addView(rootFrame)
    }

    private fun launchGame(g: GameDef) {
        inGame = true
        tvTitle.text = g.title
        content.removeAllViews()
        val view: View = when (g.engine) {
            Engine.RUNNER -> `in`.bluetext.dualcalculator.games.BallRunView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.BREAKER -> `in`.bluetext.dualcalculator.games.BrickBreakerSpecView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.SKYHOP -> `in`.bluetext.dualcalculator.games.AsteroidsFieldView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.SWAT -> SwatView(this, g.id, g.icon, g.speedScale, ::recordScore)
            Engine.SNAKE -> SnakeView(this, g.id, g.primary, g.speedScale, ::recordScore)
            Engine.MERGE2048 -> Merge2048View(this, g.id, ::recordScore)
            Engine.TTT -> TicTacToeView(this, g.id, ::recordScore)
            Engine.MEMORY -> MemoryView(this, g.id, ::recordScore)
            Engine.SHOOTER -> `in`.bluetext.dualcalculator.games.AlienWaveDefenseView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.REFLEX -> `in`.bluetext.dualcalculator.games.ArrowDuelView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.GOMOKU -> GomokuView(this, g.id, ::recordScore)
            Engine.PIANO -> PianoTilesView(this, g.id, ::recordScore)
            Engine.WATERSORT -> WaterSortView(this, g.id, ::recordScore)
            Engine.BUBBLE -> `in`.bluetext.dualcalculator.games.BubblePopView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.CAT -> `in`.bluetext.dualcalculator.games.ChattyCatView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.CONNECT4 -> `in`.bluetext.dualcalculator.games.ConnectFourView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.MINESWEEPER -> `in`.bluetext.dualcalculator.games.MinesweeperView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.FALLING -> `in`.bluetext.dualcalculator.games.FallingBlocksView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.WOODBLOCK -> `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.SUDOKU -> `in`.bluetext.dualcalculator.games.SudokuView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.LIGHTSOUT -> `in`.bluetext.dualcalculator.games.LightsOutView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.REVERSI -> `in`.bluetext.dualcalculator.games.ReversiView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.HANGMAN -> `in`.bluetext.dualcalculator.games.HangmanView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.SCRAMBLE -> `in`.bluetext.dualcalculator.games.WordScrambleView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.BLACKJACK -> `in`.bluetext.dualcalculator.games.BlackjackView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.CHECKERS -> `in`.bluetext.dualcalculator.games.CheckersView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.DOTSBOXES -> `in`.bluetext.dualcalculator.games.DotsAndBoxesView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.WHACKMOLE -> `in`.bluetext.dualcalculator.games.WhackAMoleView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.WORDGUESS -> `in`.bluetext.dualcalculator.games.WordGuessView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.PONG -> `in`.bluetext.dualcalculator.games.PongView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.TOWER -> `in`.bluetext.dualcalculator.games.TowerStackerView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.FLAPPY -> `in`.bluetext.dualcalculator.games.FlappySkyView(this, g.id, ::isSoundOn, ::recordScore)
            Engine.TRIVIA -> `in`.bluetext.dualcalculator.games.TriviaQuizView(this, g.id, ::isSoundOn, ::recordScore)
        }
        content.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    // --- Engine 1: Lane Runner ---
    private class LaneRunnerView(ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var lane = 1; private var px = 0f; private var score = 0; private var alive = true; private var downX = 0f; private var fc = 0
        private data class Ent(var lane: Int, var y: Float, val coin: Boolean)
        private val ents = mutableListOf<Ent>()
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { if (!alive) { lane = 1; score = 0; alive = true; ents.clear(); invalidate() }; downX = e.x; return true }
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                val dx = e.x - downX
                lane = if (abs(dx) > 40f) (lane + if (dx > 0) 1 else -1).coerceIn(0, 2)
                else if (e.x < width / 2f) (lane - 1).coerceAtLeast(0) else (lane + 1).coerceAtMost(2)
                return true
            }
            return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF090E1A.toInt()); val lw = w / 3f
            p.color = 0xFF1E293B.toInt(); p.strokeWidth = 4f
            c.drawLine(lw, 0f, lw, h, p); c.drawLine(lw * 2, 0f, lw * 2, h, p)
            val py = h * 0.8f
            if (alive) {
                fc++; if (fc % (36 / spd).toInt().coerceAtLeast(18) == 0) ents.add(Ent(Random.nextInt(3), -60f, Random.nextFloat() < 0.35f))
                val tx = lw * lane + lw / 2f; px = if (px == 0f) tx else px + (tx - px) * 0.25f
                val it = ents.iterator()
                while (it.hasNext()) {
                    val en = it.next(); en.y += (11f + score / 140f) * spd
                    val ex = lw * en.lane + lw / 2f
                    if (abs(ex - px) < lw * 0.35f && abs(en.y - py) < 56f) {
                        if (en.coin) { score += 10; it.remove() } else { alive = false; onScore(id, score) }
                    } else if (en.y > h + 70f) { if (!en.coin) score += 2; it.remove() }
                }
            }
            for (en in ents) {
                val ex = lw * en.lane + lw / 2f
                p.color = if (en.coin) 0xFFFBBF24.toInt() else 0xFFEF4444.toInt()
                if (en.coin) c.drawCircle(ex, en.y, 24f, p) else c.drawRoundRect(RectF(ex - 42f, en.y - 26f, ex + 42f, en.y + 26f), 14f, 14f, p)
            }
            p.color = accent; c.drawCircle(if (px == 0f) w / 2f else px, py, 34f, p)
            drawHud(c, p, w, h, score, alive)
            if (alive) postInvalidateOnAnimation()
        }
    }

    // --- Engine 2: Brick Breaker ---
    private class BrickBreakerView(ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var ready = false; private var px = 0f; private var bx = 0f; private var by = 0f; private var vx = 9f; private var vy = -11f; private var score = 0; private var alive = true
        private data class Brick(val r: RectF, val col: Int, var on: Boolean = true)
        private val bricks = mutableListOf<Brick>()
        private fun setup(w: Float, h: Float) {
            bricks.clear(); val cols = 6; val gap = 10f; val bw = (w - gap * 7) / cols
            val pal = intArrayOf(0xFFEF4444.toInt(), 0xFFF59E0B.toInt(), 0xFF34D399.toInt(), accent)
            for (r in 0..3) for (c in 0 until cols) bricks.add(Brick(RectF(gap + c * (bw + gap), 120f + r * 52f, gap + c * (bw + gap) + bw, 162f + r * 52f), pal[r]))
            px = w / 2f; bx = w / 2f; by = h * 0.72f; vx = 8f * spd; vy = -10f * spd; score = 0; alive = true; ready = true
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (!alive && e.actionMasked == MotionEvent.ACTION_DOWN) { setup(width.toFloat(), height.toFloat()); invalidate(); return true }
            px = e.x.coerceIn(90f, (width - 90f).coerceAtLeast(90f)); return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return; if (!ready) setup(w, h)
            c.drawColor(0xFF090E1A.toInt()); val py = h * 0.86f
            if (alive) {
                bx += vx; by += vy
                if (bx < 18f || bx > w - 18f) vx = -vx
                if (by < 18f) vy = -vy
                if (by > py - 24f && by < py + 20f && bx in (px - 90f)..(px + 90f) && vy > 0) { vy = -abs(vy); vx = ((bx - px) / 90f) * 12f * spd }
                for (b in bricks) if (b.on && b.r.contains(bx, by)) { b.on = false; vy = -vy; score += 10; break }
                if (bricks.none { it.on }) setup(w, h)
                if (by > h + 30f) { alive = false; onScore(id, score) }
            }
            for (b in bricks) if (b.on) { p.color = b.col; c.drawRoundRect(b.r, 8f, 8f, p) }
            p.color = accent; c.drawRoundRect(RectF(px - 90f, py - 14f, px + 90f, py + 14f), 14f, 14f, p)
            p.color = Color.WHITE; c.drawCircle(bx, by, 18f, p)
            drawHud(c, p, w, h, score, alive)
            if (alive) postInvalidateOnAnimation()
        }
    }

    // --- Engine 3: Sky Hop ---
    private class SkyHopView(ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var by = 0f; private var vel = 0f; private var score = 0; private var alive = true; private var ready = false
        private data class Pipe(var x: Float, val gy: Float, var sc: Boolean = false)
        private val pipes = mutableListOf<Pipe>()
        private fun reset(w: Float, h: Float) { by = h / 2f; vel = 0f; score = 0; alive = true; pipes.clear(); pipes.add(Pipe(w + 180f, h * 0.45f)); ready = true }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { if (!alive) reset(width.toFloat(), height.toFloat()) else vel = -16f; invalidate() }
            return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return; if (!ready) reset(w, h)
            c.drawColor(0xFF090E1A.toInt()); val bx = w * 0.25f; val gap = 270f
            if (alive) {
                vel += 0.85f; by += vel
                if (pipes.isEmpty() || pipes.last().x < w - 420f) pipes.add(Pipe(w + 80f, h * 0.25f + Random.nextFloat() * h * 0.5f))
                val it = pipes.iterator()
                while (it.hasNext()) {
                    val pp = it.next(); pp.x -= 8f * spd
                    if (!pp.sc && pp.x + 40f < bx) { pp.sc = true; score++ }
                    if (bx + 22f > pp.x && bx - 22f < pp.x + 88f && (by - 22f < pp.gy - gap / 2f || by + 22f > pp.gy + gap / 2f)) { alive = false; onScore(id, score) }
                    if (pp.x < -110f) it.remove()
                }
                if (by < 0f || by > h) { alive = false; onScore(id, score) }
            }
            p.color = accent
            for (pp in pipes) { c.drawRect(pp.x, 0f, pp.x + 88f, pp.gy - gap / 2f, p); c.drawRect(pp.x, pp.gy + gap / 2f, pp.x + 88f, h, p) }
            p.color = 0xFFFBBF24.toInt(); c.drawCircle(bx, by, 26f, p)
            drawHud(c, p, w, h, score, alive)
            if (alive) postInvalidateOnAnimation()
        }
    }

    // --- Engine 4: Mosquito / Target Swat ---
    private class SwatView(ctx: Context, val id: String, val icon: String, val spd: Float, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var tx = 300f; private var ty = 400f; private var vx = 6f; private var vy = 5f; private var score = 0; private var timeLeft = 20f; private var last = System.currentTimeMillis(); private var alive = true; private var popMsg = ""
        private val words = listOf("SWAT!", "GOTCHA!", "BOOM!", "NICE!", "ZAP!")
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                if (!alive) { score = 0; timeLeft = 20f; alive = true; last = System.currentTimeMillis(); invalidate(); return true }
                if (abs(e.x - tx) < 80f && abs(e.y - ty) < 80f) {
                    score += 10; popMsg = words.random()
                    tx = 80f + Random.nextFloat() * (width - 160f).coerceAtLeast(100f)
                    ty = 160f + Random.nextFloat() * (height - 260f).coerceAtLeast(100f)
                    vx = (if (Random.nextBoolean()) 1 else -1) * (5f + Random.nextFloat() * 6f) * spd
                    vy = (if (Random.nextBoolean()) 1 else -1) * (5f + Random.nextFloat() * 6f) * spd
                }
            }
            return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF090E1A.toInt())
            val now = System.currentTimeMillis(); val dt = (now - last) / 1000f; last = now
            if (alive) {
                timeLeft -= dt
                tx += vx; ty += vy
                if (tx < 60f || tx > w - 60f) vx = -vx
                if (ty < 140f || ty > h - 80f) vy = -vy
                if (timeLeft <= 0f) { alive = false; onScore(id, score) }
            }
            p.textAlign = Paint.Align.CENTER; p.textSize = 72f; c.drawText(icon, tx, ty + 24f, p)
            if (popMsg.isNotEmpty()) { p.color = 0xFFFBBF24.toInt(); p.textSize = 36f; c.drawText(popMsg, w / 2f, 140f, p) }
            p.color = Color.WHITE; p.textSize = 42f; c.drawText("SCORE: $score  •  ${timeLeft.toInt().coerceAtLeast(0)}s", w / 2f, 80f, p)
            if (!alive) drawHud(c, p, w, h, score, false) else postInvalidateOnAnimation()
        }
    }

    // --- Engine 5: Snake ---
    private class SnakeView(ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val n = 12; private val snake = mutableListOf(6 to 6, 6 to 5, 6 to 4); private var dir = 0 to 1; private var food = 3 to 9; private var score = 0; private var alive = true; private var lastTick = 0L; private var dx0 = 0f; private var dy0 = 0f
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                if (!alive) { snake.clear(); snake.addAll(listOf(6 to 6, 6 to 5, 6 to 4)); dir = 0 to 1; score = 0; alive = true; invalidate(); return true }
                dx0 = e.x; dy0 = e.y; return true
            }
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                val dx = e.x - dx0; val dy = e.y - dy0
                if (abs(dx) > 30f || abs(dy) > 30f) dir = if (abs(dx) > abs(dy)) (if (dx > 0) 0 to 1 else 0 to -1) else (if (dy > 0) 1 to 0 else -1 to 0)
            }
            return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF090E1A.toInt())
            val now = System.currentTimeMillis()
            if (alive && now - lastTick > (220f / spd).toLong()) {
                lastTick = now
                val nh = (snake.first().first + dir.first) to (snake.first().second + dir.second)
                if (nh.first !in 0 until n || nh.second !in 0 until n || nh in snake) { alive = false; onScore(id, score) }
                else { snake.add(0, nh); if (nh == food) { score += 10; food = Random.nextInt(n) to Random.nextInt(n) } else snake.removeAt(snake.size - 1) }
            }
            val cell = minOf(w, h - 160f) / n; val ox = (w - cell * n) / 2f; val oy = (h - cell * n) / 2f + 20f
            p.color = 0xFF131C2E.toInt(); c.drawRect(ox, oy, ox + cell * n, oy + cell * n, p)
            p.color = 0xFFEF4444.toInt(); c.drawCircle(ox + food.second * cell + cell / 2f, oy + food.first * cell + cell / 2f, cell * 0.38f, p)
            snake.forEachIndexed { idx, (r, cc) -> p.color = if (idx == 0) accent else 0xFF80D5CB.toInt(); c.drawRoundRect(RectF(ox + cc * cell + 2, oy + r * cell + 2, ox + (cc + 1) * cell - 2, oy + (r + 1) * cell - 2), 6f, 6f, p) }
            drawHud(c, p, w, h, score, alive)
            if (alive) postInvalidateOnAnimation()
        }
    }

    // --- Engine 6: 2048 ---
    private class Merge2048View(ctx: Context, val id: String, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val b = Array(4) { IntArray(4) }; private var score = 0; private var dx0 = 0f; private var dy0 = 0f
        init { add(); add() }
        private fun add() { val e = mutableListOf<Pair<Int, Int>>(); for (r in 0..3) for (c in 0..3) if (b[r][c] == 0) e.add(r to c); if (e.isNotEmpty()) { val (r, c) = e.random(); b[r][c] = if (Random.nextFloat() < 0.9f) 2 else 4 } }
        private fun slide(l: IntArray): IntArray {
            val nz = l.filter { it != 0 }; val out = IntArray(4); var i = 0; var o = 0
            while (i < nz.size) { if (i + 1 < nz.size && nz[i] == nz[i + 1]) { val v = nz[i] * 2; out[o++] = v; score += v; i += 2 } else { out[o++] = nz[i]; i++ } }
            return out
        }
        private fun move(d: Int) {
            var ch = false
            for (i in 0..3) {
                val l = IntArray(4) { j -> when (d) { 0 -> b[i][j]; 1 -> b[i][3 - j]; 2 -> b[j][i]; else -> b[3 - j][i] } }
                val res = slide(l)
                for (j in 0..3) { val cur = when (d) { 0 -> b[i][j]; 1 -> b[i][3 - j]; 2 -> b[j][i]; else -> b[3 - j][i] }; if (cur != res[j]) ch = true; when (d) { 0 -> b[i][j] = res[j]; 1 -> b[i][3 - j] = res[j]; 2 -> b[j][i] = res[j]; else -> b[3 - j][i] = res[j] } }
            }
            if (ch) { add(); onScore(id, score); invalidate() }
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { dx0 = e.x; dy0 = e.y; return true }
            if (e.actionMasked == MotionEvent.ACTION_UP) { val dx = e.x - dx0; val dy = e.y - dy0; if (abs(dx) > 35f || abs(dy) > 35f) move(if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 0) else (if (dy > 0) 3 else 2)) }
            return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF090E1A.toInt()); val cell = minOf(w - 64f, h - 220f) / 4f; val ox = (w - cell * 4) / 2f; val oy = (h - cell * 4) / 2f + 20f
            p.textAlign = Paint.Align.CENTER
            for (r in 0..3) for (cc in 0..3) {
                val v = b[r][cc]; p.color = when (v) { 0 -> 0xFF1E293B.toInt(); 2 -> 0xFFEEE4DA.toInt(); 4 -> 0xFFEDE0C8.toInt(); 8 -> 0xFFF2B179.toInt(); 16 -> 0xFFF59563.toInt(); else -> 0xFF0F766E.toInt() }
                c.drawRoundRect(RectF(ox + cc * cell + 6, oy + r * cell + 6, ox + (cc + 1) * cell - 6, oy + (r + 1) * cell - 6), 14f, 14f, p)
                if (v > 0) { p.color = if (v <= 4) 0xFF1F1F1F.toInt() else Color.WHITE; p.textSize = cell * 0.32f; c.drawText("$v", ox + cc * cell + cell / 2f, oy + r * cell + cell * 0.62f, p) }
            }
            p.color = Color.WHITE; p.textSize = 44f; c.drawText("SCORE: $score  (Swipe)", w / 2f, 80f, p)
        }
    }

    // --- Engine 7: Tic-Tac-Toe ---
    private class TicTacToeView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : LinearLayout(ctx) {
        init {
            orientation = VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFF090E1A.toInt())
            val b = Array(9) { "" }; var wins = 0; var over = false
            val st = TextView(ctx).apply { text = "Your Turn (X)"; textSize = 18f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, 0, 0, 24) }
            val btns = mutableListOf<MaterialButton>()
            fun win(): String? {
                val lines = arrayOf(intArrayOf(0,1,2),intArrayOf(3,4,5),intArrayOf(6,7,8),intArrayOf(0,3,6),intArrayOf(1,4,7),intArrayOf(2,5,8),intArrayOf(0,4,8),intArrayOf(2,4,6))
                for (l in lines) if (b[l[0]].isNotEmpty() && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]]
                return if (b.all { it.isNotEmpty() }) "D" else null
            }
            val grid = GridLayout(ctx).apply { rowCount = 3; columnCount = 3 }
            for (i in 0..8) {
                val bt = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    textSize = 28f; setTextColor(Color.WHITE); minWidth = 0
                    layoutParams = GridLayout.LayoutParams().apply { width = 220; height = 220; setMargins(8, 8, 8, 8) }
                    setOnClickListener {
                        if (over || b[i].isNotEmpty()) return@setOnClickListener
                        b[i] = "X"; text = "X"
                        when (win()) { "X" -> { over = true; wins++; onScore(gameKey, wins); st.text = "You Win! ($wins)"; return@setOnClickListener }; "D" -> { over = true; st.text = "Draw!"; return@setOnClickListener } }
                        val emp = b.indices.filter { b[it].isEmpty() }
                        if (emp.isNotEmpty()) { val ai = emp.random(); b[ai] = "O"; btns[ai].text = "O"; when (win()) { "O" -> { over = true; st.text = "AI Wins!" }; "D" -> { over = true; st.text = "Draw!" } } }
                    }
                }
                btns.add(bt); grid.addView(bt)
            }
            addView(st); addView(grid)
            addView(MaterialButton(ctx).apply { text = "Restart"; setOnClickListener { b.fill(""); btns.forEach { it.text = "" }; over = false; st.text = "Your Turn (X)" } })
        }
    }

    // --- Engine 8: Memory Match ---
    private class MemoryView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : LinearLayout(ctx) {
        init {
            orientation = VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFF090E1A.toInt())
            val em = listOf("🍎","🚀","💎","🎯","🔥","⭐","🎵","🍀"); val deck = (em + em).shuffled()
            val rev = BooleanArray(16); val mat = BooleanArray(16); var first = -1; var moves = 0; var busy = false
            val st = TextView(ctx).apply { text = "Moves: 0"; textSize = 18f; setTextColor(Color.WHITE); setPadding(0, 0, 0, 20) }
            val btns = mutableListOf<MaterialButton>()
            fun upd() { for (i in 0..15) { btns[i].text = if (rev[i] || mat[i]) deck[i] else "?"; btns[i].isEnabled = !mat[i] } }
            val g = GridLayout(ctx).apply { rowCount = 4; columnCount = 4 }
            for (i in 0..15) {
                val bt = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    textSize = 22f; setTextColor(Color.WHITE); minWidth = 0
                    layoutParams = GridLayout.LayoutParams().apply { width = 160; height = 160; setMargins(6, 6, 6, 6) }
                    setOnClickListener {
                        if (busy || rev[i] || mat[i]) return@setOnClickListener
                        rev[i] = true; upd()
                        if (first == -1) first = i else {
                            moves++; val pr = first; first = -1
                            if (deck[pr] == deck[i]) { mat[pr] = true; mat[i] = true; upd(); if (mat.all { it }) { st.text = "Cleared in $moves!"; onScore(gameKey, (100 - moves).coerceAtLeast(10)) } else st.text = "Moves: $moves" }
                            else { st.text = "Moves: $moves"; busy = true; postDelayed({ rev[pr] = false; rev[i] = false; busy = false; upd() }, 550L) }
                        }
                    }
                }
                btns.add(bt); g.addView(bt)
            }
            upd(); addView(st); addView(g)
        }
    }

    // --- Engine 9: Space Shooter ---
    private class SpaceShooterView(ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var sx = 0f; private var score = 0; private var alive = true; private var fc = 0
        private data class Obj(var x: Float, var y: Float)
        private val bullets = mutableListOf<Obj>(); private val enemies = mutableListOf<Obj>()
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (!alive && e.actionMasked == MotionEvent.ACTION_DOWN) { score = 0; alive = true; bullets.clear(); enemies.clear(); invalidate(); return true }
            sx = e.x; return true
        }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return; if (sx == 0f) sx = w / 2f
            c.drawColor(0xFF020617.toInt()); val sy = h * 0.85f
            if (alive) {
                fc++; if (fc % 10 == 0) bullets.add(Obj(sx, sy - 30f))
                if (fc % (34 / spd).toInt().coerceAtLeast(16) == 0) enemies.add(Obj(50f + Random.nextFloat() * (w - 100f), -40f))
                bullets.forEach { it.y -= 18f }; bullets.removeAll { it.y < -20f }
                enemies.forEach { it.y += 6f * spd }
                val eit = enemies.iterator()
                while (eit.hasNext()) {
                    val en = eit.next()
                    val hit = bullets.firstOrNull { abs(it.x - en.x) < 40f && abs(it.y - en.y) < 40f }
                    if (hit != null) { bullets.remove(hit); eit.remove(); score += 10 }
                    else if (en.y > h) { alive = false; onScore(id, score) }
                }
            }
            p.color = 0xFFFBBF24.toInt(); bullets.forEach { c.drawCircle(it.x, it.y, 8f, p) }
            p.color = 0xFFEF4444.toInt(); enemies.forEach { c.drawRect(it.x - 28f, it.y - 28f, it.x + 28f, it.y + 28f, p) }
            p.color = accent; c.drawCircle(sx, sy, 32f, p)
            drawHud(c, p, w, h, score, alive)
            if (alive) postInvalidateOnAnimation()
        }
    }

    // --- Engine 10: Reflex Tap ---
    private class ReflexView(ctx: Context, val id: String, val accent: Int, val onScore: (String, Int) -> Unit) : LinearLayout(ctx) {
        init {
            orientation = VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFF090E1A.toInt())
            var state = 0; var startMs = 0L
            val tv = TextView(ctx).apply { text = "Tap to Start"; textSize = 26f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER }
            addView(tv)
            setOnClickListener {
                when (state) {
                    0 -> { state = 1; setBackgroundColor(0xFF7F1D1D.toInt()); tv.text = "Wait for GREEN..."; postDelayed({ if (state == 1) { state = 2; startMs = System.currentTimeMillis(); setBackgroundColor(0xFF15803D.toInt()); tv.text = "TAP NOW!" } }, 1200L + Random.nextLong(1800L)) }
                    1 -> { state = 0; setBackgroundColor(0xFF090E1A.toInt()); tv.text = "Too early! Tap to retry" }
                    2 -> { val ms = (System.currentTimeMillis() - startMs).toInt(); val sc = (1000 - ms).coerceAtLeast(10); onScore(id, sc); state = 0; setBackgroundColor(accent); tv.text = "${ms} ms!\nTap to retry" }
                }
            }
        }
    }

    // --- Engine 11: Gomoku (15x15 Five in a Row) ---
    private class GomokuView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val n = 15
        private val board = Array(n) { IntArray(n) } // 0=empty, 1=black(player), 2=white(AI)
        private var winner = 0
        private var lastR = -1; private var lastC = -1
        private var wins = 0

        private fun checkFive(r: Int, c: Int, who: Int): Boolean {
            val dirs = arrayOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
            for ((dr, dc) in dirs) {
                var cnt = 1
                var rr = r + dr; var cc = c + dc
                while (rr in 0 until n && cc in 0 until n && board[rr][cc] == who) { cnt++; rr += dr; cc += dc }
                rr = r - dr; cc = c - dc
                while (rr in 0 until n && cc in 0 until n && board[rr][cc] == who) { cnt++; rr -= dr; cc -= dc }
                if (cnt >= 5) return true
            }
            return false
        }

        private fun aiMove() {
            val empties = mutableListOf<Pair<Int, Int>>()
            for (r in 0 until n) for (c in 0 until n) if (board[r][c] == 0) empties.add(r to c)
            if (empties.isEmpty()) return
            // Prefer cells near last move
            val pick = empties.minByOrNull { (r, c) -> abs(r - lastR) + abs(c - lastC) + Random.nextInt(3) } ?: empties.random()
            board[pick.first][pick.second] = 2
            lastR = pick.first; lastC = pick.second
            if (checkFive(pick.first, pick.second, 2)) winner = 2
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
            if (winner != 0) {
                for (r in 0 until n) board[r].fill(0)
                winner = 0; lastR = -1; lastC = -1
                invalidate(); return true
            }
            val w = width.toFloat(); val h = height.toFloat()
            val boardSize = minOf(w, h - 160f) - 24f
            val cell = boardSize / n
            val ox = (w - boardSize) / 2f; val oy = (h - boardSize) / 2f + 20f
            val c = ((e.x - ox) / cell).toInt()
            val r = ((e.y - oy) / cell).toInt()
            if (r in 0 until n && c in 0 until n && board[r][c] == 0) {
                board[r][c] = 1; lastR = r; lastC = c
                if (checkFive(r, c, 1)) { winner = 1; wins++; onScore(gameKey, wins) }
                else aiMove()
                invalidate()
            }
            return true
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF090E1A.toInt())
            val boardSize = minOf(w, h - 160f) - 24f
            val cell = boardSize / n
            val ox = (w - boardSize) / 2f; val oy = (h - boardSize) / 2f + 20f
            p.color = 0xFFD9A96A.toInt()
            c.drawRoundRect(RectF(ox - 12f, oy - 12f, ox + boardSize + 12f, oy + boardSize + 12f), 14f, 14f, p)
            p.color = 0xFF5C4020.toInt(); p.strokeWidth = 2f
            for (i in 0 until n) {
                val x = ox + i * cell + cell / 2f
                val y = oy + i * cell + cell / 2f
                c.drawLine(ox + cell / 2f, y, ox + boardSize - cell / 2f, y, p)
                c.drawLine(x, oy + cell / 2f, x, oy + boardSize - cell / 2f, p)
            }
            for (r in 0 until n) for (cc in 0 until n) {
                val v = board[r][cc]; if (v == 0) continue
                val cx = ox + cc * cell + cell / 2f; val cy = oy + r * cell + cell / 2f
                p.color = if (v == 1) 0xFF111827.toInt() else Color.WHITE
                c.drawCircle(cx, cy, cell * 0.42f, p)
                if (r == lastR && cc == lastC) {
                    p.color = 0xFFEF4444.toInt(); c.drawCircle(cx, cy, cell * 0.14f, p)
                }
            }
            p.color = Color.WHITE; p.textSize = 40f; p.textAlign = Paint.Align.CENTER
            val msg = when (winner) { 1 -> "YOU WIN! Tap to replay"; 2 -> "AI WINS! Tap to replay"; else -> "Five in a Row  •  Wins: $wins" }
            c.drawText(msg, w / 2f, 76f, p)
        }
    }

    // --- Engine 12: Magic Piano Tiles (4-Lane Rhythm) ---
    private class PianoTilesView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private data class Tile(val lane: Int, var y: Float, var hit: Boolean = false)
        private val tiles = mutableListOf<Tile>()
        private var score = 0; private var alive = true; private var speed = 10f
        private val tileH = 220f

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
            if (!alive) { tiles.clear(); score = 0; speed = 10f; alive = true; invalidate(); return true }
            val lane = (e.x / (width / 4f)).toInt().coerceIn(0, 3)
            val target = tiles.firstOrNull { !it.hit && it.lane == lane && e.y in it.y..(it.y + tileH + 40f) }
            if (target != null) {
                target.hit = true; score++; speed = 10f + (score / 10f)
                playSoundEffect(SoundEffectConstants.CLICK)
            } else {
                alive = false; onScore(gameKey, score)
            }
            return true
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF0F172A.toInt())
            val lw = w / 4f
            p.color = 0xFF1E293B.toInt(); p.strokeWidth = 3f
            for (i in 1..3) c.drawLine(lw * i, 0f, lw * i, h, p)
            if (alive) {
                if (tiles.isEmpty() || tiles.last().y > 0f) tiles.add(Tile(Random.nextInt(4), -tileH))
                val it = tiles.iterator()
                while (it.hasNext()) {
                    val t = it.next(); t.y += speed
                    if (!t.hit && t.y > h) { alive = false; onScore(gameKey, score) }
                    if (t.y > h + tileH) it.remove()
                }
            }
            for (t in tiles) {
                p.color = if (t.hit) 0xFF334155.toInt() else 0xFF000000.toInt()
                c.drawRect(t.lane * lw + 4f, t.y, (t.lane + 1) * lw - 4f, t.y + tileH, p)
            }
            drawHud(c, p, w, h, score, alive)
            if (alive) postInvalidateOnAnimation()
        }
    }

    // --- Engine 13: Water Sort (Color Tube Puzzle) ---
    private class WaterSortView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val palette = intArrayOf(0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFF22C55E.toInt(), 0xFFFBBF24.toInt())
        private val tubes = mutableListOf<MutableList<Int>>()
        private var selected = -1
        private var level = 1
        private var moves = 0
        private var won = false

        init { setupLevel() }

        private fun setupLevel() {
            tubes.clear(); selected = -1; moves = 0; won = false
            val colorCount = (2 + (level / 2)).coerceIn(3, 4)
            val pool = mutableListOf<Int>()
            for (c in 0 until colorCount) repeat(4) { pool.add(palette[c]) }
            pool.shuffle()
            for (t in 0 until colorCount) tubes.add(pool.subList(t * 4, t * 4 + 4).toMutableList())
            tubes.add(mutableListOf())
            tubes.add(mutableListOf())
            invalidate()
        }

        private fun checkWin(): Boolean {
            return tubes.all { it.isEmpty() || (it.size == 4 && it.all { col -> col == it[0] }) }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
            if (won) { level++; setupLevel(); return true }
            val w = width.toFloat(); val count = tubes.size
            val gap = 24f; val tw = ((w - gap * (count + 1)) / count).coerceAtMost(130f)
            val totalW = count * tw + (count - 1) * gap
            val startX = (w - totalW) / 2f
            val idx = ((e.x - startX) / (tw + gap)).toInt()
            if (idx !in tubes.indices) { selected = -1; invalidate(); return true }
            if (selected == -1) {
                if (tubes[idx].isNotEmpty()) selected = idx
            } else if (selected == idx) {
                selected = -1
            } else {
                val src = tubes[selected]; val dst = tubes[idx]
                if (src.isNotEmpty() && dst.size < 4 && (dst.isEmpty() || dst.last() == src.last())) {
                    val color = src.last()
                    while (src.isNotEmpty() && src.last() == color && dst.size < 4) {
                        dst.add(src.removeAt(src.size - 1))
                    }
                    moves++
                    playSoundEffect(SoundEffectConstants.CLICK)
                    if (checkWin()) { won = true; onScore(gameKey, (level * 20).coerceAtLeast(10)) }
                }
                selected = -1
            }
            invalidate()
            return true
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
            c.drawColor(0xFF090E1A.toInt())
            val count = tubes.size
            val gap = 24f; val tw = ((w - gap * (count + 1)) / count).coerceAtMost(130f)
            val th = 380f; val segH = (th - 20f) / 4f
            val totalW = count * tw + (count - 1) * gap
            val startX = (w - totalW) / 2f; val baseY = h * 0.62f

            for (i in tubes.indices) {
                val x = startX + i * (tw + gap)
                val lift = if (i == selected) -36f else 0f
                val top = baseY - th + lift
                p.color = 0xFF1E293B.toInt()
                c.drawRoundRect(RectF(x, top, x + tw, baseY + lift), 24f, 24f, p)
                tubes[i].forEachIndexed { j, col ->
                    p.color = col
                    val sy = baseY + lift - 10f - (j + 1) * segH
                    c.drawRoundRect(RectF(x + 8f, sy + 2f, x + tw - 8f, sy + segH - 2f), 10f, 10f, p)
                }
                p.style = Paint.Style.STROKE; p.strokeWidth = if (i == selected) 6f else 3f
                p.color = if (i == selected) 0xFF80D5CB.toInt() else 0xFF64748B.toInt()
                c.drawRoundRect(RectF(x, top, x + tw, baseY + lift), 24f, 24f, p)
                p.style = Paint.Style.FILL
            }
            p.color = Color.WHITE; p.textSize = 42f; p.textAlign = Paint.Align.CENTER
            c.drawText(if (won) "SOLVED! Tap for Level ${level + 1}" else "WATER SORT  •  LVL $level  •  Moves: $moves", w / 2f, 84f, p)
        }
    }

    /**
     * Reusable particle burst helper for tactile game feel.
     */
    private class JuiceFX {
        data class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int)
        val particles = mutableListOf<Particle>()
        var shake = 0f

        fun burst(x: Float, y: Float, color: Int, count: Int = 10) {
            repeat(count) {
                particles.add(Particle(x, y, (Random.nextFloat() - 0.5f) * 18f, (Random.nextFloat() - 0.5f) * 18f, 1f, color))
            }
        }

        fun updateAndDraw(c: Canvas, p: Paint) {
            if (shake > 0.2f) shake *= 0.85f else shake = 0f
            val it = particles.iterator()
            while (it.hasNext()) {
                val pt = it.next()
                pt.x += pt.vx; pt.y += pt.vy; pt.life -= 0.05f
                if (pt.life <= 0f) it.remove()
                else {
                    p.color = pt.color
                    p.alpha = (pt.life * 255).toInt().coerceIn(0, 255)
                    c.drawCircle(pt.x, pt.y, 8f * pt.life, p)
                    p.alpha = 255
                }
            }
        }
    }

    companion object {
        private fun drawHud(c: Canvas, p: Paint, w: Float, h: Float, score: Int, alive: Boolean) {
            p.color = Color.WHITE; p.textSize = 46f; p.textAlign = Paint.Align.CENTER
            c.drawText("SCORE: $score", w / 2f, 76f, p)
            if (!alive) {
                p.color = 0xCC000000.toInt(); c.drawRect(0f, 0f, w, h, p)
                p.color = Color.WHITE; p.textSize = 60f; c.drawText("GAME OVER", w / 2f, h * 0.45f, p)
                p.textSize = 36f; c.drawText("Score: $score  •  Tap to Retry", w / 2f, h * 0.54f, p)
            }
        }
    }
}
