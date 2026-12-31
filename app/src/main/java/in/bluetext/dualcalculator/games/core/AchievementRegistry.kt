package `in`.bluetext.dualcalculator.games.core

import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AchievementDef(
    val id: String,
    val group: String,
    val title: String,
    val desc: String,
    val target: Int = 1,
    val rewardCoins: Int = 15,
    val metricKey: String
)

/**
 * Achievement framework keeping the 7 original hub achievements and adding per-game
 * packs (Flappy Sky, Falling Blocks, 2048; expandable in Batches 5–9).
 */
object AchievementRegistry {
    private val extra = mutableListOf<AchievementDef>()

    private val coreDefs = listOf(
        AchievementDef("first_game", "Game Center", "First Game", "Finish your first game", 1, 10, "played"),
        AchievementDef("arcade_reg", "Game Center", "Arcade Regular", "Play 10 games total", 10, 20, "played"),
        AchievementDef("level_2", "Game Center", "Level 2 Player", "Earn 100 XP total", 100, 15, "xp"),
        AchievementDef("coin_col", "Game Center", "Coin Collector", "Hold 50 coins", 50, 15, "coins"),
        AchievementDef("gomoku_win", "Game Center", "Gomoku Winner", "Win a game of Gomoku", 1, 20, "best_gomoku"),
        AchievementDef("watersort_10", "Game Center", "Water Sort Solver", "Score 10+ in Water Sort", 10, 20, "best_watersort"),
        AchievementDef("piano_15", "Game Center", "Rhythm Pro", "Tap 15+ tiles in Piano Tiles", 15, 20, "best_pianotiles"),
        // Flappy Sky (4)
        AchievementDef("flappy_5", "Flappy Sky", "First Flight", "Pass 5 pipes", 5, 10, "best_flappy"),
        AchievementDef("flappy_15", "Flappy Sky", "Sky Glider", "Pass 15 pipes", 15, 20, "best_flappy"),
        AchievementDef("flappy_30", "Flappy Sky", "Cloud Ace", "Pass 30 pipes", 30, 35, "best_flappy"),
        AchievementDef("flappy_play5", "Flappy Sky", "Persistent Pilot", "Play Flappy Sky 5 times", 5, 15, "played_flappy"),
        // Falling Blocks (4)
        AchievementDef("blocks_500", "Falling Blocks", "Line Starter", "Score 500+ points", 500, 15, "best_blocks"),
        AchievementDef("blocks_2000", "Falling Blocks", "Stack Tactician", "Score 2,000+ points", 2000, 25, "best_blocks"),
        AchievementDef("blocks_quad", "Falling Blocks", "Quad Crusher", "Clear 4 lines at once", 1, 30, "event_blocks_quad"),
        AchievementDef("blocks_play5", "Falling Blocks", "Block Regular", "Play Falling Blocks 5 times", 5, 15, "played_blocks"),
        // 2048 (4)
        AchievementDef("n2048_512", "2048", "Tile Builder", "Score 512+ in 2048", 512, 15, "best_n2048"),
        AchievementDef("n2048_2048", "2048", "2048 Master", "Score 2,048+ in 2048", 2048, 30, "best_n2048"),
        AchievementDef("n2048_5000", "2048", "Grand Merger", "Score 5,000+ in 2048", 5000, 45, "best_n2048"),
        AchievementDef("n2048_play5", "2048", "Number Runner", "Play 2048 5 times", 5, 15, "played_n2048"),
        // Ball Run (4)
        AchievementDef("ballrun_100", "Ball Run", "Rolling Start", "Score 100+ in Ball Run", 100, 15, "best_ballrun"),
        AchievementDef("ballrun_300", "Ball Run", "Speed Runner", "Score 300+ in Ball Run", 300, 25, "best_ballrun"),
        AchievementDef("ballrun_nearmiss", "Ball Run", "Close Call", "Trigger 5 near misses", 5, 25, "event_ballrun_nearmiss"),
        AchievementDef("ballrun_play5", "Ball Run", "Track Regular", "Play Ball Run 5 times", 5, 15, "played_ballrun"),
        AchievementDef("pong_zenith", "Pong", "Summit", "Beat Zenith", 1, 40, "event_pong_zenith"),
        AchievementDef("pong_rally", "Pong", "Keep It Going", "Reach a rally of 20", 1, 20, "event_pong_rally"),
        AchievementDef("pong_hard", "Pong", "Hard Hitter", "Win on Hard", 1, 30, "event_pong_hard"),
        AchievementDef("bubble_drop", "Bubble Shooter", "Avalanche", "Detach five bubbles", 1, 15, "event_bubble_drop"),
        AchievementDef("bubble_bomb", "Bubble Shooter", "Blast", "Pop a bomb", 1, 10, "event_bubble_bomb"),
        AchievementDef("bubble_final", "Bubble Shooter", "Last Light", "Beat level 60", 1, 40, "event_bubble_final"),
        AchievementDef("alien_boss", "Alien Wave", "Boss Down", "Destroy a boss", 1, 15, "event_alien_boss"),
        AchievementDef("alien_clean", "Alien Wave", "Untouched", "Finish with three lives", 1, 25, "event_alien_clean"),
        AchievementDef("alien_final", "Alien Wave", "Sector Clear", "Beat wave 50", 1, 40, "event_alien_final"),
        AchievementDef("keys_song", "Piano Tiles", "Recital", "Finish a song", 1, 10, "event_keys_song"),
        AchievementDef("keys_combo", "Piano Tiles", "Legato", "Chain 20 notes", 1, 15, "event_keys_combo"),
        AchievementDef("keys_clean", "Piano Tiles", "Encore", "Play without a miss", 1, 25, "event_keys_clean"),
        AchievementDef("mole_gold", "Whack-A-Mole", "Gold Rush", "Hit five golden moles", 5, 10, "event_mole_gold"),
        AchievementDef("mole_combo", "Whack-A-Mole", "Hammer Time", "Chain ten hits", 1, 15, "event_mole_combo"),
        AchievementDef("mole_final", "Whack-A-Mole", "Ground Control", "Win level 15", 1, 30, "event_mole_final"),
        AchievementDef("cat_pet", "Chatty Cat", "Best Friends", "Pet Pip five times", 5, 10, "event_cat_pet"),
        AchievementDef("cat_combo", "Chatty Cat", "Fish Feast", "Catch five in a row", 1, 15, "event_cat_combo"),
        AchievementDef("cat_hard", "Chatty Cat", "Expert Angler", "Win Hard", 1, 25, "event_cat_hard"),
        // Tower Stacker (4)
        AchievementDef("tower_50", "Tower Stacker", "First Floors", "Score 50+ in Tower Stacker", 50, 15, "best_tower"),
        AchievementDef("tower_150", "Tower Stacker", "High Rise", "Score 150+ in Tower Stacker", 150, 25, "best_tower"),
        AchievementDef("tower_perfect5", "Tower Stacker", "Laser Focus", "Land a 5x Perfect streak", 1, 30, "event_tower_perfect5"),
        AchievementDef("tower_play5", "Tower Stacker", "Master Builder", "Play Tower Stacker 5 times", 5, 15, "played_tower")
    )

    fun register(defs: List<AchievementDef>) {
        defs.forEach { d -> if (extra.none { it.id == d.id }) extra.add(d) }
    }

    private val puzzleDefs = mapOf(
        "woodblock" to "Wood Block", "sudoku" to "Sudoku", "minesweeper" to "Minesweeper",
        "lightsout" to "Lights Out", "watersort" to "Water Sort"
    ).flatMap { (id, name) ->
        listOf(
            AchievementDef("${id}_clear", name, "First clear", "Win a round", 1, 10, "wins_$id"),
            AchievementDef("${id}_stars", name, "Three stars", "Earn three stars", 3, 20, "total_stars_$id"),
            AchievementDef("${id}_ten", name, "Regular", "Win ten rounds", 10, 30, "wins_$id")
        )
    }

    private val boards = boardTitles.flatMap { (id, title) ->
        val hard = if (id == "tictac") "Hold Hard to a draw" else "Beat Hard"
        listOf("win" to "Beat the computer", "clean" to "Win without help", "hard" to hard).map { (key, text) ->
            AchievementDef("${id}_board_$key", title, text, "$title: $text", metricKey = "event_${id}_board_$key")
        }
    }
    fun all(): List<AchievementDef> = coreDefs + puzzleDefs + boards + extra

    fun grouped(): Map<String, List<AchievementDef>> = all().groupBy { it.group }

    fun progressOf(def: AchievementDef, prefs: SharedPreferences): Int =
        prefs.getInt(def.metricKey, 0)

    fun unlockDate(def: AchievementDef, prefs: SharedPreferences): String? =
        prefs.getString("ach_date_${def.id}", null)

    fun checkAndUnlock(prefs: SharedPreferences): List<AchievementDef> {
        val unlocked = mutableListOf<AchievementDef>()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val edit = prefs.edit()
        for (def in all()) {
            if (prefs.getString("ach_date_${def.id}", null) != null) continue
            if (progressOf(def, prefs) >= def.target) {
                edit.putString("ach_date_${def.id}", today)
                unlocked.add(def)
            }
        }
        if (unlocked.isNotEmpty()) {
            edit.putInt("coins", prefs.getInt("coins", 0) + unlocked.sumOf { it.rewardCoins }).apply()
        }
        return unlocked
    }

    fun recordEvent(prefs: SharedPreferences, eventKey: String, inc: Int = 1) {
        val full = "event_$eventKey"
        prefs.edit().putInt(full, prefs.getInt(full, 0) + inc).apply()
    }
}
