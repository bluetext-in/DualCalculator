package `in`.bluetext.dualcalculator.games.core

import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class DailyMission(
    val index: Int,
    val title: String,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
    val kind: String
)

/**
 * Date-seeded daily missions (3 per day), login streak tracker, and daily-challenge seed.
 */
object DailyService {

    fun todayKey(now: Date = Date()): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(now)

    /** Deterministic daily seed so every player gets the exact same puzzle/word challenge. */
    fun dailyChallengeSeed(dateKey: String = todayKey()): Long {
        var h = 1125899906842597L
        for (ch in dateKey) h = 31L * h + ch.code
        return h and 0x7FFFFFFFFFFFFFFFL
    }

    fun missionTemplatesForDate(dateKey: String = todayKey()): List<Triple<String, Int, String>> {
        val rng = Random(dailyChallengeSeed("missions_$dateKey"))
        val pool = listOf(
            Triple("Play 3 games today", 3, "play"),
            Triple("Win 2 matches", 2, "win"),
            Triple("Earn 3 stars total", 3, "star"),
            Triple("Play 5 games today", 5, "play"),
            Triple("Beat a personal best", 1, "best"),
            Triple("Earn 2 stars in any game", 2, "star")
        )
        return pool.shuffled(rng).take(3)
    }

    fun updateLoginStreak(prefs: SharedPreferences, now: Date = Date()): Int {
        val today = todayKey(now)
        val last = prefs.getString("last_login_day", null)
        if (last == today) return prefs.getInt("login_streak", 1).coerceAtLeast(1)
        val cal = Calendar.getInstance().apply { time = now; add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = todayKey(cal.time)
        val next = if (last == yesterday) prefs.getInt("login_streak", 0) + 1 else 1
        prefs.edit()
            .putString("last_login_day", today)
            .putInt("login_streak", next)
            .apply()
        return next
    }

    fun getLoginStreak(prefs: SharedPreferences): Int =
        prefs.getInt("login_streak", 1).coerceAtLeast(1)

    fun getMissions(prefs: SharedPreferences, dateKey: String = todayKey()): List<DailyMission> {
        return missionTemplatesForDate(dateKey).mapIndexed { idx, (title, target, kind) ->
            val prog = prefs.getInt("mission_prog_${dateKey}_$idx", 0).coerceAtMost(target)
            val claimed = prefs.getBoolean("mission_claimed_${dateKey}_$idx", false)
            DailyMission(idx, title, target, prog, 20 + idx * 5, 30 + idx * 10, claimed, kind)
        }
    }

    fun recordActivity(
        prefs: SharedPreferences,
        won: Boolean,
        starsEarned: Int,
        isNewBest: Boolean,
        dateKey: String = todayKey(),
        firstPlay: Boolean = true,
        editor: SharedPreferences.Editor? = null
    ) {
        val templates = missionTemplatesForDate(dateKey)
        val edit = editor ?: prefs.edit()
        templates.forEachIndexed { idx, (_, target, kind) ->
            val key = "mission_prog_${dateKey}_$idx"
            val inc = when (kind) {
                "play" -> if (firstPlay) 1 else 0
                "win" -> if (won) 1 else 0
                "star" -> starsEarned.coerceAtLeast(0)
                "best" -> if (isNewBest) 1 else 0
                else -> 0
            }
            if (inc > 0) {
                val cur = prefs.getInt(key, 0)
                edit.putInt(key, (cur + inc).coerceAtMost(target))
            }
        }
        if (editor == null) edit.apply()
    }

    fun claimMission(prefs: SharedPreferences, index: Int, dateKey: String = todayKey()): Pair<Int, Int>? {
        val mission = getMissions(prefs, dateKey).getOrNull(index) ?: return null
        if (mission.claimed || mission.progress < mission.target) return null
        prefs.edit()
            .putBoolean("mission_claimed_${dateKey}_$index", true)
            .putInt("coins", prefs.getInt("coins", 0) + mission.rewardCoins)
            .putInt("xp", prefs.getInt("xp", 0) + mission.rewardXp)
            .apply()
        return mission.rewardXp to mission.rewardCoins
    }
}
