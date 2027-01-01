package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.GameAudioMaterials
import `in`.bluetext.dualcalculator.games.GameAudioSynth
import `in`.bluetext.dualcalculator.games.renderStep

import `in`.bluetext.dualcalculator.games.core.GameDifficulty
import `in`.bluetext.dualcalculator.games.core.BubbleStages
import `in`.bluetext.dualcalculator.games.core.GameEasing
import `in`.bluetext.dualcalculator.games.core.GameLoop
import `in`.bluetext.dualcalculator.games.core.GameViewport
import `in`.bluetext.dualcalculator.games.core.LevelDef
import `in`.bluetext.dualcalculator.games.core.LevelRegistry
import `in`.bluetext.dualcalculator.games.core.ScoreType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameCoreTest {
    @Test fun fixedSimulationIsIndependentOfRefreshRateAndPauseDiscardsDebt() {
        val clock = `in`.bluetext.dualcalculator.games.core.FixedStepClock()
        var count = 0
        val tick = `in`.bluetext.dualcalculator.games.core.FrameStep { count++ }
        repeat(60) { clock.advance(1f / 60, tick) }
        assertEquals(120, count)
        repeat(120) { clock.advance(1f / 120, tick) }
        assertEquals(240, count)
        clock.advance(1f / 240,tick)
        assertEquals(.5f, clock.interpolation,.001f)
        clock.reset()
        assertEquals(0f, clock.interpolation,.001f)
    }
    @Test fun genreEnvelopesHaveHeadroomAndReturnToSilence() {
        val samples = ShortArray(GameAudioSynth.SAMPLE_RATE / 2)
        for (genre in gameCategories) {
            val theme = GameAudioMaterials.themeForCategory(genre, false)
            val count = theme.renderStep(0, 1f, samples)
            assertEquals(0, samples[0].toInt())
            assertEquals(0, samples[count - 1].toInt())
            assertTrue(samples.take(count).maxOf { kotlin.math.abs(it.toInt()) } in 100..6000)
            theme.renderStep(0, 0f, samples)
            assertTrue(samples.take(count).all { it.toInt() == 0 })
        }
    }

    @Test fun scrambleClockCountsOnlyActiveTimeIncludingRestoredTime() {
        var now = 100L
        val clock = `in`.bluetext.dualcalculator.games.RoundClock { now }
        clock.resume()
        now += 850
        clock.pause()
        now += 10000
        clock.pause()
        clock.resume()
        now += 300
        assertEquals(1150L, clock.millis())
        assertEquals(2, clock.seconds())
    }

    @Test fun libraryFilterDoesNotLeakIntoOtherTabs() {
        val games = loadCatalogGames()
        val saved = setOf("gomoku")
        assertEquals(0, games.gamesForTab(1, "All", "nothing matches", saved).size)
        assertEquals(games, games.gamesForTab(0, "All", "nothing matches", saved))
        assertEquals(games, games.gamesForTab(3, "Sort", "nothing matches", saved))
        assertEquals("gomoku", games.gamesForTab(2, "Sort", "nothing matches", saved).single().id)
        assertEquals("pong", games.gamesForTab(1, "All", " PONG ", saved).single().id)
    }

    @Test
    fun bubbleStagesStayAboveLossRowAndUsePlayableColors() {
        val levels = LevelRegistry.getLevels("bubble")
        assertEquals(60, levels.size)
        levels.forEach { level ->
            for (col in 0..8) {
                val depth = BubbleStages.depth(level.id, col)
                assertTrue(depth in 1..11)
                for (row in 0 until depth) assertTrue(BubbleStages.color(level.id, row, col) in 0..5)
            }
            assertEquals(1, level.starsForScore(1))
            assertEquals(3, level.starsForScore(BubbleStages.moves(level.id)))
        }
    }
    @Test
    fun pongLadderAwardsStarsOnlyForWinningMargins() {
        val ladder = LevelRegistry.getLevels("pong")
        assertEquals((1..10).toList(), ladder.map { it.id })
        assertEquals("Zenith", ladder.last().name)
        ladder.forEach { rival ->
            assertEquals(listOf(0, 0, 1, 1, 2, 2, 3, 3, 3), (-1..7).map { rival.starsForScore(it) })
        }
    }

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
        assertEquals(33, games.size)
        assertEquals(games.size, games.map { it.id }.distinct().size)
        assertEquals(GameEngine.entries.toSet(), games.map { it.engine }.toSet())
        assertTrue(games.all { game -> game.icon.all { it.code < 128 } })
        val pong = games.first { it.id == "pong" }
        assertTrue(pong.supportsLandscape)
        assertEquals(ScoreType.WINS, pong.scoreType)
        assertTrue(pong.hasLevels)
        assertEquals(GameDifficulty.NORMAL, pong.defaultDifficulty)
    }

    @Test
    fun hiddenGameStagesAreRegisteredForCatalogProgression() {
        assertEquals(30, LevelRegistry.getPackSize("brickbreaker"))
        assertEquals(30, LevelRegistry.getPackSize("asteroids"))
        assertEquals(10, LevelRegistry.getPackSize("arrowduel"))
        assertEquals(12, LevelRegistry.getPackSize("snake"))
        assertEquals(30, LevelRegistry.getPackSize("swat"))
        assertEquals(listOf(4, 5, 6), LevelRegistry.getLevels("memory").map {
            it.params.getValue("size").toInt()
        })
    }

    @Test
    fun viewportUniformlyFitsWithoutStretching() {
        val tall = GameViewport.computeFit(1080f, 2400f, 1080f, 1920f)
        assertEquals(1f, tall.scale, 0.001f)
        assertEquals(0f, tall.offsetX, 0.001f)
        assertEquals(240f, tall.offsetY, 0.001f)

        val tablet = GameViewport.computeFit(1600f, 2000f, 1080f, 1920f, inTop = 40f, inBottom = 40f)
        assertEquals(1f, tablet.scale, 0.001f)
        assertEquals(260f, tablet.offsetX, 0.001f)
        assertEquals(40f, tablet.offsetY, 0.001f)

        assertEquals(1f, GameEasing.easeOutBack(1f), 0.001f)
        assertEquals(0f, GameEasing.easeInOutCubic(0f), 0.001f)
        assertEquals(1f, GameEasing.easeOutElastic(1f), 0.001f)
    }
}
