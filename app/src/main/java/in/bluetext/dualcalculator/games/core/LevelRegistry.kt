package `in`.bluetext.dualcalculator.games.core

data class LevelDef(
    val id: Int,
    val name: String,
    val difficulty: GameDifficulty = GameDifficulty.NORMAL,
    val target: Int = 0,
    val star1: Int = 1,
    val star2: Int = 2,
    val star3: Int = 3,
    val params: Map<String, Float> = emptyMap()
) {
    fun starsForScore(score: Int, lowerIsBetter: Boolean = false): Int = when {
        lowerIsBetter -> when {
            score <= 0 -> 0
            score <= star3 -> 3
            score <= star2 -> 2
            score <= star1 -> 1
            else -> 1
        }
        score >= star3 -> 3
        score >= star2 -> 2
        score >= star1 -> 1
        else -> 0
    }
}

/**
 * Data-driven level catalog keyed by game ID. Game batches populate richer level packs
 * without introducing hard-coded branches in the launcher or hub.
 */
object LevelRegistry {
    private val packs = mutableMapOf<String, List<LevelDef>>()

    init {
        register("flappy", (1..5).map { i ->
            val names = listOf("Day", "Sunset", "Night", "Storm", "Space")
            LevelDef(
                id = i,
                name = names[i - 1],
                difficulty = if (i <= 2) GameDifficulty.EASY else if (i <= 4) GameDifficulty.NORMAL else GameDifficulty.HARD,
                target = 5 + i * 5,
                star1 = 5 + i * 3,
                star2 = 10 + i * 4,
                star3 = 18 + i * 5,
                params = mapOf("speed" to (1f + (i - 1) * 0.14f), "gapScale" to (1f - (i - 1) * 0.06f))
            )
        })
        register("ballrun", (1..25).map { i ->
            LevelDef(
                id = i,
                name = "Zone ${(i - 1) / 5 + 1} · Stage ${(i - 1) % 5 + 1}",
                difficulty = if (i <= 8) GameDifficulty.EASY else if (i <= 18) GameDifficulty.NORMAL else GameDifficulty.HARD,
                target = 100 + i * 40,
                star1 = 100 + i * 30,
                star2 = 150 + i * 40,
                star3 = 220 + i * 50,
                params = mapOf("zone" to ((i - 1) / 5).toFloat(), "speed" to (1f + i * 0.025f))
            )
        })
        register("lightsout", (1..50).map { i ->
            val size = if (i <= 20) 5 else if (i <= 35) 6 else 7
            LevelDef(
                id = i,
                name = "Level $i (${size}×$size)",
                difficulty = if (i <= 15) GameDifficulty.EASY else if (i <= 35) GameDifficulty.NORMAL else GameDifficulty.HARD,
                target = size + (i % 5),
                star1 = size * 3,
                star2 = size * 2,
                star3 = size + (i % 4),
                params = mapOf("size" to size.toFloat(), "seed" to i.toFloat())
            )
        })
        register("pong", listOf("Pip", "Echo", "Flux", "Nova", "Dash", "Volt", "Luna", "Orbit", "Jet", "Zenith")
            .mapIndexed { i, name -> LevelDef(i + 1, name, target = 7, star1 = 1, star2 = 3, star3 = 5) })
        register("bubble", BubbleStages.levels())
        register("alienwave", (1..10).map { id ->
            LevelDef(id, "Waves ${id * 5 - 4}-${id * 5}", target = id * 5, star1 = 1, star2 = 2, star3 = 3)
        })
        register("tower", listOf(
            LevelDef(1, "Skyscraper", GameDifficulty.EASY, 15, 5, 10, 15, mapOf("speed" to 0.44f)),
            LevelDef(2, "Cloud Line", GameDifficulty.EASY, 25, 10, 18, 25, mapOf("speed" to 0.52f)),
            LevelDef(3, "Stratosphere", GameDifficulty.NORMAL, 40, 15, 28, 40, mapOf("speed" to 0.60f)),
            LevelDef(4, "Orbit", GameDifficulty.NORMAL, 60, 22, 40, 60, mapOf("speed" to 0.68f)),
            LevelDef(5, "Space Needle", GameDifficulty.HARD, 80, 30, 55, 80, mapOf("speed" to 0.76f))
        ))
    }

    fun register(gameId: String, levels: List<LevelDef>) {
        packs[gameId] = levels
    }

    fun getLevels(gameId: String): List<LevelDef> = packs[gameId] ?: emptyList()

    fun getLevel(gameId: String, levelId: Int): LevelDef? =
        packs[gameId]?.firstOrNull { it.id == levelId }

    fun getPackSize(gameId: String): Int = packs[gameId]?.size ?: 0
}
