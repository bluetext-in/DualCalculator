package `in`.bluetext.dualcalculator.games.core

internal object HiddenGameLevels {
    fun registerAll(register: (String, List<LevelDef>) -> Unit) {
        register("brickbreaker", (1..30).map { level ->
            val target = 120 + level * 25
            LevelDef(level, "Stage $level", difficulty(level, 8, 22), target,
                target / 3, target * 2 / 3, target,
                mapOf("metalEvery" to 5f, "explosiveEvery" to 7f, "speed" to 1f + level * 0.015f))
        })
        register("asteroids", (1..30).map { stage ->
            LevelDef(stage, "Sector $stage", difficulty(stage, 3, 7), 5 + stage * 2,
                1, 3, 5, mapOf("ufoChance" to (0.08f + stage * 0.02f)))
        })
        register("arrowduel", (1..10).map { opponent ->
            LevelDef(opponent, "Opponent $opponent", difficulty(opponent, 3, 7), 1,
                1, 1, 1, mapOf("windScale" to (0.5f + opponent * 0.08f)))
        })
        register("snake", (1..12).map { maze ->
            val food = 3 + maze / 2
            LevelDef(maze, "Maze $maze", difficulty(maze, 7, 15), food,
                food, food + 2, food + 4, mapOf("maze" to maze.toFloat()))
        })
        register("swat", (1..30).map { level ->
            val target = 60 + level * 20
            LevelDef(level, "Garden $level", difficulty(level, 5, 11), target,
                target, target + 80, target + 160, mapOf("decoyRate" to (level * 0.025f)))
        })
        register("memory", (4..6).map { side ->
            val pairs = side * side / 2
            LevelDef(side - 3, "${side}x$side · $pairs pairs", difficulty(side, 4, 5),
                pairs, pairs * 2, pairs * 3, pairs * 4, mapOf("size" to side.toFloat()))
        })
    }

    private fun difficulty(level: Int, easyThrough: Int, normalThrough: Int) = when {
        level <= easyThrough -> GameDifficulty.EASY
        level <= normalThrough -> GameDifficulty.NORMAL
        else -> GameDifficulty.HARD
    }
}
