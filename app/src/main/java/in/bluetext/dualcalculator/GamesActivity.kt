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

    private enum class Engine { RUNNER, BREAKER, SKYHOP, SWAT, SNAKE, MERGE2048, TTT, MEMORY, SHOOTER, REFLEX, GOMOKU, PIANO }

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
    private var searchQuery = ""

    private val categories = listOf("All", "Board", "Puzzle", "Match", "Sort", "Word", "Card", "Arcade")

    private val games: List<GameDef> by lazy { loadCatalogGames() }

    private fun loadCatalogGames(): List<GameDef> {
        val list = mutableListOf<GameDef>()
        try {
            val raw = assets.open("game_catalog.json").bufferedReader().use { it.readText() }
            val arr = org.json.JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.getString("id")
                val fullName = o.getString("name")
                val shortTitle = fullName.substringBefore(" (").substringBefore(" /")
                    .split(" ").take(2).joinToString(" ")
                val genre = o.optString("genre", "Arcade")
                val cat = when {
                    genre.contains("Board", true) -> "Board"
                    genre.contains("Sort", true) -> "Sort"
                    genre.contains("Match", true) || genre.contains("Triple", true) || genre.contains("Pair", true) -> "Match"
                    genre.contains("Word", true) -> "Word"
                    genre.contains("Card", true) -> "Card"
                    genre.contains("Arcade", true) || genre.contains("Rhythm", true) || genre.contains("Hyper", true) || genre.contains("Physics sports", true) || genre.contains("Aim", true) -> "Arcade"
                    else -> "Puzzle"
                }
                val (eng, icon, pCol, sCol) = when (id) {
                    "tictac" -> Quad(Engine.TTT, "❌", 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt())
                    "gomoku" -> Quad(Engine.GOMOKU, "⚫", 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt())
                    "n2048", "woodblock", "blocks", "blockjam", "parking", "nonogram" -> Quad(Engine.MERGE2048, if (id == "n2048") "🔢" else "🧱", 0xFF0F766E.toInt(), 0xFF064E3B.toInt())
                    "plane", "bubble" -> Quad(Engine.SHOOTER, if (id == "plane") "✈️" else "🫧", 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt())
                    "rollball", "busjam" -> Quad(Engine.RUNNER, "⚽", 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt())
                    "pianotiles" -> Quad(Engine.PIANO, "🎹", 0xFF334155.toInt(), 0xFF0F172A.toInt())
                    "rope" -> Quad(Engine.SNAKE, "🐍", 0xFF15803D.toInt(), 0xFF14532D.toInt())
                    "watersort", "hexasort", "donut", "ringstack", "screw" -> Quad(Engine.SWAT, "🧪", 0xFF0891B2.toInt(), 0xFF164E63.toInt())
                    "pool", "watermelon" -> Quad(Engine.BREAKER, if (id == "pool") "🎱" else "🍉", 0xFFB45309.toInt(), 0xFF78350F.toInt())
                    "solitaire", "spider", "mahjong", "tilematch", "goose", "sheep", "farm", "jewel", "houseblast", "girlstory" -> Quad(Engine.MEMORY, "🃏", 0xFF7E22CE.toInt(), 0xFF4C1D95.toInt())
                    "wordconnect", "wordcross", "mots" -> Quad(Engine.MEMORY, "🔤", 0xFF15803D.toInt(), 0xFF14532D.toInt())
                    else -> Quad(Engine.SKYHOP, "🎮", 0xFF4338CA.toInt(), 0xFF1E1B4B.toInt())
                }
                list.add(GameDef(id, shortTitle, cat, icon, eng, pCol, sCol, 1.0f))
            }
        } catch (_: Exception) {
            list.add(GameDef("lane_runner", "Lane Runner", "Arcade", "🏃", Engine.RUNNER, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f))
        }
        return list
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private fun prefs() = getSharedPreferences("dc_native_games", Context.MODE_PRIVATE)
    private fun getBest(key: String) = prefs().getInt("best_$key", 0)
    private fun getXp() = prefs().getInt("xp", 0)
    private fun getLevel() = (getXp() / 100) + 1

    private fun recordScore(key: String, score: Int) {
        val prev = getBest(key)
        prefs().edit().apply {
            if (score > prev) putInt("best_$key", score)
            putInt("xp", getXp() + (score / 2).coerceAtLeast(5))
            apply()
        }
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
        if (!bootShown) {
            bootShown = true
            playBootIntro()
        }
    }

    private fun playBootIntro() {
        val overlay = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF020617.toInt(), 0xFF090E1A.toInt(), 0xFF003733.toInt())
            )
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            isClickable = true
        }
        val logo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            alpha = 0f
            scaleX = 0.78f
            scaleY = 0.78f
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        }
        logo.addView(TextView(this).apply { text = "🎮"; textSize = 54f; gravity = Gravity.CENTER })
        logo.addView(TextView(this).apply {
            text = "GAME CENTER"
            textSize = 26f
            letterSpacing = 0.16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        logo.addView(TextView(this).apply {
            text = "${games.size} NATIVE GAMES"
            textSize = 11f
            letterSpacing = 0.22f
            setTextColor(0xFF80D5CB.toInt())
            gravity = Gravity.CENTER
        })
        overlay.addView(logo)
        content.addView(overlay)

        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            overlay.postDelayed({ tg.release() }, 300L)
        } catch (_: Exception) {}

        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(400L).withEndAction {
            overlay.postDelayed({
                overlay.animate().alpha(0f).setDuration(300L)
                    .withEndAction { content.removeView(overlay) }
                    .start()
            }, 450L)
        }.start()
    }

    private fun showHub() {
        inGame = false
        tvTitle.text = "GAME CENTER"
        content.removeAllViews()

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val gridHolder = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(24))
        }

        fun renderGrid() {
            gridHolder.removeAllViews()
            val q = searchQuery.trim().lowercase()
            val filtered = games.filter { g ->
                (selectedCategory == "All" || g.category == selectedCategory) &&
                    (q.isEmpty() || g.title.lowercase().contains(q) || g.category.lowercase().contains(q))
            }
            val cols = if (isLand) 4 else 2
            val gap = dp(10)
            var i = 0
            while (i < filtered.size) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = gap
                    }
                }
                for (c in 0 until cols) {
                    val g = filtered.getOrNull(i + c)
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, dp(108), 1f).apply {
                            if (c < cols - 1) marginEnd = gap
                        }
                        if (g != null) {
                            setPadding(dp(12), dp(12), dp(12), dp(12))
                            background = GradientDrawable(
                                GradientDrawable.Orientation.TL_BR,
                                intArrayOf(g.primary, g.secondary)
                            ).apply { cornerRadius = 16f * density }
                            setOnClickListener {
                                it.playSoundEffect(SoundEffectConstants.CLICK)
                                launchGame(g)
                            }
                        } else visibility = View.INVISIBLE
                    }
                    if (g != null) {
                        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                        top.addView(TextView(this).apply { text = g.icon; textSize = 24f })
                        val best = getBest(g.id)
                        top.addView(TextView(this).apply {
                            text = if (best > 0) "★ $best" else g.category.uppercase()
                            textSize = 10f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(0xCCFFFFFF.toInt())
                            gravity = Gravity.END
                            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        })
                        card.addView(top)
                        card.addView(TextView(this).apply {
                            text = g.title
                            textSize = 15f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(Color.WHITE)
                            setPadding(0, dp(10), 0, 0)
                            maxLines = 1
                        })
                        card.addView(TextView(this).apply {
                            text = "PLAY ▶"
                            textSize = 10f
                            setTypeface(null, Typeface.BOLD)
                            setTextColor(0xBBFFFFFF.toInt())
                            setPadding(0, dp(2), 0, 0)
                        })
                    }
                    row.addView(card)
                }
                gridHolder.addView(row)
                i += cols
            }
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val scrollBody = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Profile + XP bar
        val profile = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply { cornerRadius = 14f * density; setColor(0xFF131C2E.toInt()) }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(12), dp(4), dp(12), dp(10))
            }
        }
        profile.addView(TextView(this).apply {
            text = "LVL ${getLevel()}"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF090E1A.toInt())
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = GradientDrawable().apply { cornerRadius = 99f * density; setColor(0xFF80D5CB.toInt()) }
        })
        profile.addView(TextView(this).apply {
            text = "${getXp()} XP  •  ${games.size} Native Games"
            textSize = 13f
            setTextColor(0xFFE5E7EB.toInt())
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(10) }
        })
        scrollBody.addView(profile)

        // Featured Hero Banner
        val featured = games.first()
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0F766E.toInt(), 0xFF1D4ED8.toInt())
            ).apply { cornerRadius = 20f * density }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(12), 0, dp(12), dp(10))
            }
            setOnClickListener {
                it.playSoundEffect(SoundEffectConstants.CLICK)
                launchGame(featured)
            }
        }
        hero.addView(TextView(this).apply {
            text = "FEATURED"
            textSize = 10f
            letterSpacing = 0.16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFB2FFF5.toInt())
        })
        hero.addView(TextView(this).apply {
            text = "${featured.icon}  ${featured.title}"
            textSize = 23f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        hero.addView(TextView(this).apply {
            text = "Tap to play instantly  •  60 FPS Native"
            textSize = 12f
            setTextColor(0xEEFFFFFF.toInt())
        })
        scrollBody.addView(hero)

        // Search Bar
        val search = EditText(this).apply {
            hint = "Search 50 games..."
            setHintTextColor(0xFF94A3B8.toInt())
            setTextColor(Color.WHITE)
            textSize = 13f
            isSingleLine = true
            setText(searchQuery)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply { cornerRadius = 12f * density; setColor(0xFF131C2E.toInt()) }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(12), 0, dp(12), dp(10))
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    searchQuery = s?.toString().orEmpty()
                    renderGrid()
                }
            })
        }
        scrollBody.addView(search)

        // Category Tabs
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(12), 0, dp(12), dp(8))
        }
        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (cat in categories) {
            val sel = cat == selectedCategory
            tabRow.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = cat
                textSize = 12f
                minWidth = 0
                insetTop = 0
                insetBottom = 0
                setPadding(dp(14), 0, dp(14), 0)
                setTextColor(if (sel) 0xFF090E1A.toInt() else Color.WHITE)
                if (sel) backgroundTintList = ColorStateList.valueOf(0xFF80D5CB.toInt())
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply { marginEnd = dp(6) }
                setOnClickListener {
                    selectedCategory = cat
                    showHub()
                }
            })
        }
        tabScroll.addView(tabRow)
        scrollBody.addView(tabScroll)
        scrollBody.addView(gridHolder)
        scroll.addView(scrollBody)
        outer.addView(scroll)
        content.addView(outer)

        renderGrid()
    }

    private fun launchGame(g: GameDef) {
        inGame = true
        tvTitle.text = g.title
        content.removeAllViews()
        val view: View = when (g.engine) {
            Engine.RUNNER -> LaneRunnerView(this, g.id, g.primary, g.speedScale, ::recordScore)
            Engine.BREAKER -> BrickBreakerView(this, g.id, g.primary, g.speedScale, ::recordScore)
            Engine.SKYHOP -> SkyHopView(this, g.id, g.primary, g.speedScale, ::recordScore)
            Engine.SWAT -> SwatView(this, g.id, g.icon, g.speedScale, ::recordScore)
            Engine.SNAKE -> SnakeView(this, g.id, g.primary, g.speedScale, ::recordScore)
            Engine.MERGE2048 -> Merge2048View(this, g.id, ::recordScore)
            Engine.TTT -> TicTacToeView(this, g.id, ::recordScore)
            Engine.MEMORY -> MemoryView(this, g.id, ::recordScore)
            Engine.SHOOTER -> SpaceShooterView(this, g.id, g.primary, g.speedScale, ::recordScore)
            Engine.REFLEX -> ReflexView(this, g.id, g.primary, ::recordScore)
            Engine.GOMOKU -> GomokuView(this, g.id, ::recordScore)
            Engine.PIANO -> PianoTilesView(this, g.id, ::recordScore)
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
