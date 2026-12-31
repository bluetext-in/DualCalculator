package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.core.GameDifficulty
import `in`.bluetext.dualcalculator.games.core.GameLoop
import `in`.bluetext.dualcalculator.games.core.LevelDef
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import `in`.bluetext.dualcalculator.games.core.ScoreType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameCoreTest {

    @Test
    fun gameLoopClampsDeltaTo33ms() {
        val dtHuge = GameLoop.computeClampedDt(1_000_000_000L, 5_000_000_000L)
        assertEquals(GameLoop.MAX_DT_SECONDS, dtHuge, 0.0001f)

        val dtNormal = GameLoop.computeClampedDt(1_000_000_000L, 1_016_000_000L)
        assertEquals(0.016f, dtNormal, 0.0005f)

        val dtScaled = GameLoop.computeClampedDt(1_000_000_000L, 1_016_000_000L, 1.5f)
        assertEquals(0.024f, dtScaled, 0.001f)
    }

    @Test
    fun levelDefComputesStarsForHigherAndLowerIsBetter() {
        val higher = LevelDef(id = 1, name = "Day", star1 = 10, star2 = 20, star3 = 30)
        assertEquals(0, higher.starsForScore(5))
        assertEquals(1, higher.starsForScore(10))
        assertEquals(2, higher.starsForScore(22))
        assertEquals(3, higher.starsForScore(30))

        val lower = LevelDef(id = 1, name = "Moves", star1 = 30, star2 = 20, star3 = 12)
        assertEquals(3, lower.starsForScore(10, lowerIsBetter = true))
        assertEquals(2, lower.starsForScore(18, lowerIsBetter = true))
        assertEquals(1, lower.starsForScore(28, lowerIsBetter = true))
    }

    @Test
    fun levelRegistryExposesSeededPacks() {
        assertEquals(5, LevelRegistry.getPackSize("flappy"))
        assertEquals(25, LevelRegistry.getPackSize("ballrun"))
        assertEquals(50, LevelRegistry.getPackSize("lightsout"))
        assertNotNull(LevelRegistry.getLevel("flappy", 3))
    }

    @Test
    fun catalogGameDefsCarryNewMetadata() {
        val games = loadCatalogGames()
        assertEquals(27, games.size)
        val pong = games.first { it.id == "pong" }
        assertTrue(pong.supportsLandscape)
        assertEquals(ScoreType.WINS, pong.scoreType)
        assertTrue(pong.hasLevels)
        assertEquals(GameDifficulty.NORMAL, pong.defaultDifficulty)
    }
}
