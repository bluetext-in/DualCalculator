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
        AchievementDef("n2048_play5", "2048", "Number Runner", "Play 2048 5 times", 5, 15, "played_n2048")
    )

    fun register(defs: List<AchievementDef>) {
        defs.forEach { d -> if (extra.none { it.id == d.id }) extra.add(d) }
    }

    fun all(): List<AchievementDef> = coreDefs + extra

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
                edit.putInt("coins", prefs.getInt("coins", 0) + def.rewardCoins)
                unlocked.add(def)
            }
        }
        if (unlocked.isNotEmpty()) edit.apply()
        return unlocked
    }

    fun recordEvent(prefs: SharedPreferences, eventKey: String, inc: Int = 1) {
        val full = "event_$eventKey"
        prefs.edit().putInt(full, prefs.getInt(full, 0) + inc).apply()
    }
}
