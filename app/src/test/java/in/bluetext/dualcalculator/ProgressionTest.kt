package `in`.bluetext.dualcalculator

import android.content.SharedPreferences
import `in`.bluetext.dualcalculator.games.core.AchievementRegistry
import `in`.bluetext.dualcalculator.games.core.DailyService
import `in`.bluetext.dualcalculator.games.core.ProgressionService
import `in`.bluetext.dualcalculator.games.core.RewardCalculator
import `in`.bluetext.dualcalculator.games.core.RoundCredit
import `in`.bluetext.dualcalculator.games.core.ScoreType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests covering Batch 3 requirements: reward calculation, migration safety, and daily seeding.
 */
class ProgressionTest {
    @Test fun profileAndDailyMissionsShareOneResultIncludingContinues() {
        val prefs = InMemoryPrefs(mutableMapOf())
        val service = ProgressionService(prefs = prefs)
        val round = RoundCredit()
        service.recordResultWithReward("flappy", 0, starsEarned = 0, round = round)
        repeat(2) { service.recordResultWithReward("flappy", 18, starsEarned = 3, won = true, round = round) }
        val stats = service.getGameStats("flappy")
        assertEquals(1, stats.played)
        assertEquals(1, stats.wins)
        for (mission in DailyService.getMissions(prefs)) {
            val expected = if (mission.kind == "star") mission.target else 1
            assertEquals(mission.kind, expected, mission.progress)
        }
    }

    @Test fun continuedRunPaysOnlyTheImprovementAndRetryCountsSeparately() {
        val service = ProgressionService(prefs = InMemoryPrefs(mutableMapOf()))
        val round = RoundCredit()
        fun result(score: Int, stars: Int) = service.recordResultWithReward(
            "flappy", score, starsEarned = stars, won = stars > 0, round = round)
        val first = result(1, 0)
        val extra = result(16, 3)
        assertEquals(0, result(16, 3).coins)
        assertEquals(0, result(16, 3).xp)
        val expected = RewardCalculator.calculate(ScoreType.POINTS, 16, 3, true, true, true)
        assertEquals(expected.coins, first.coins + extra.coins)
        assertEquals(expected.xp, service.getXp())
        assertEquals(1, service.getGameStats("flappy").wins)
        assertEquals(1, service.getGamesPlayed())
        round.reset()
        result(16, 3)
        assertEquals(2, service.getGamesPlayed())
    }

    @Test
    fun cleanHardBoardWinCreditsAllSimultaneousAchievementsOnce() {
        val prefs = InMemoryPrefs(mutableMapOf("coins" to 7))
        for (event in listOf("win", "clean", "hard")) {
            AchievementRegistry.recordEvent(prefs, "gomoku_board_$event")
        }
        val unlocked = AchievementRegistry.checkAndUnlock(prefs)
        assertEquals(3, unlocked.count { it.group == "Gomoku" })
        assertEquals(7 + unlocked.sumOf { it.rewardCoins }, prefs.getInt("coins", 0))
        assertTrue(AchievementRegistry.checkAndUnlock(prefs).none { it.group == "Gomoku" })
    }

    @Test
    fun normalizedRewardsBalanceWinsAndPointsGames() {
        val winReward = RewardCalculator.calculate(ScoreType.WINS, score = 1, starsEarned = 3, won = true, levelCompleted = true, isNewBest = true)
        val highScoreReward = RewardCalculator.calculate(ScoreType.POINTS, score = 50000, starsEarned = 3, won = true, levelCompleted = true, isNewBest = true)
        assertTrue("Win-based reward should be comparable to high-score reward", winReward.xp >= 60 && highScoreReward.xp <= 90)
        assertTrue(winReward.coins > 15 && highScoreReward.coins <= 40)

        val playOnly = RewardCalculator.calculate(ScoreType.POINTS, score = 10, starsEarned = 0, won = false, levelCompleted = false, isNewBest = false)
        assertTrue(playOnly.xp in 4..15)
        assertTrue(playOnly.coins in 2..8)
    }

    @Test
    fun migrationPreservesExistingXpCoinsPlayedAndBestScores() {
        val fake = InMemoryPrefs(mutableMapOf("xp" to 420, "coins" to 135, "played" to 18, "best_n2048" to 2048))
        val svc = ProgressionService(prefs = fake)
        assertEquals(420, svc.getXp())
        assertEquals(135, svc.getCoins())
        assertEquals(18, svc.getGamesPlayed())
        assertEquals(2048, svc.getBestScore("n2048"))
        assertEquals(5, svc.getLevel())
        assertTrue(fake.getBoolean(ProgressionService.KEY_MIGRATED, false))
    }

    @Test
    fun dailySeedingIsDeterministicPerDateAndChangesAcrossDays() {
        val s1 = DailyService.dailyChallengeSeed("20261231")
        val s2 = DailyService.dailyChallengeSeed("20261231")
        val s3 = DailyService.dailyChallengeSeed("20270101")
        assertEquals(s1, s2)
        assertNotEquals(s1, s3)

        val m1 = DailyService.missionTemplatesForDate("20261231")
        val m2 = DailyService.missionTemplatesForDate("20261231")
        assertEquals(3, m1.size)
        assertEquals(m1, m2)
    }

    private class InMemoryPrefs(private val map: MutableMap<String, Any?>) : SharedPreferences {
        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String?, defValue: String?) = (map[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?) = (map[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int) = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long) = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float) = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean) = (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?) = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            override fun putString(k: String?, v: String?) = apply { if (k != null) pending[k] = v }
            override fun putStringSet(k: String?, v: MutableSet<String>?) = apply { if (k != null) pending[k] = v }
            override fun putInt(k: String?, v: Int) = apply { if (k != null) pending[k] = v }
            override fun putLong(k: String?, v: Long) = apply { if (k != null) pending[k] = v }
            override fun putFloat(k: String?, v: Float) = apply { if (k != null) pending[k] = v }
            override fun putBoolean(k: String?, v: Boolean) = apply { if (k != null) pending[k] = v }
            override fun remove(k: String?) = apply { if (k != null) pending[k] = null }
            override fun clear() = apply { map.clear() }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() { pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v } }
        }
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }
}
