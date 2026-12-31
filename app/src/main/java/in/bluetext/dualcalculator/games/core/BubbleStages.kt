package `in`.bluetext.dualcalculator.games.core

internal object BubbleStages {
    // Each digit is a column depth, from left to right.
    private val layouts = listOf(
        "333333333", "234343432", "432343234", "234565432", "443333344",
        "543454345", "345434543", "654323456", "345656543", "554343455",
        "454545454", "655434556", "345676543", "665444566", "565454565",
        "456765456", "765434567", "556676655", "654565456", "765676567",
        "676545676", "567787765", "876545678", "676767676", "787656787",
        "677787776", "876787678", "787878787", "887676788", "788898887"
    )

    fun depth(id: Int, column: Int): Int = if (id <= layouts.size) layouts[id - 1][column].digitToInt()
        else 5 + (id * 3 + column * column + column * (id / 5)) % 5

    fun color(id: Int, row: Int, column: Int): Int =
        ((column + id % 2) / 2 + row / 2 + id + (if (id > 30) row * (id % 3) else 0)) % colors(id)

    fun colors(id: Int) = minOf(6, 3 + (id - 1) / 10)
    fun moves(id: Int) = 14 + id / 4
    fun levels() = (1..60).map { id ->
        val goal = 80 + 10 * id
        LevelDef(id, "$goal pts / ${moves(id)} shots", target = goal, star1 = 1, star2 = 4, star3 = 8)
    }
}
