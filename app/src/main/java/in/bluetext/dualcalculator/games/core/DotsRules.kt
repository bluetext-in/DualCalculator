package `in`.bluetext.dualcalculator.games.core

internal class DotsRules(size: Int) : BoardRules {
    init { require(size in 3..6) }

    // Even rows alternate dots and horizontal edges; odd rows alternate vertical edges and boxes.
    override val width = 2 * size + 1
    val boxes = IntArray(size * size) { (it / size * 2 + 1) * width + it % size * 2 + 1 }

    override fun moves(p: Position) = (1 until p.cells.size step 2).filter { p.cells[it] == 0 }

    fun edgeAt(col: Float, row: Float): Int {
        var nearest = -1
        var distance = .8f
        for (edge in 1 until width * width step 2) {
            val dx = col - edge % width
            val dy = row - edge / width
            val d = dx * dx + dy * dy
            if (d < distance) {
                distance = d
                nearest = edge
            }
        }
        return nearest
    }

    private fun sides(cells: IntArray, box: Int): Int {
        var count = 0
        if (cells[box - width] != 0) count++
        if (cells[box + width] != 0) count++
        if (cells[box - 1] != 0) count++
        if (cells[box + 1] != 0) count++
        return count
    }

    override fun play(p: Position, move: Int): Position {
        val cells = p.cells.copyOf()
        cells[move] = p.turn
        var scored = false
        var remaining = 0
        var margin = 0
        for (box in boxes) {
            if (cells[box] == 0 && sides(cells, box) == 4) {
                cells[box] = p.turn
                scored = true
            }
            if (cells[box] == 0) remaining++
            margin += cells[box]
        }
        val result = when {
            remaining > 0 -> 0
            margin == 0 -> 2
            else -> margin.compareTo(0)
        }
        return Position(cells, if (scored) p.turn else -p.turn, move, result)
    }

    override fun evaluate(p: Position): Int {
        var score = 0
        for (box in boxes) {
            score += 10 * p.cells[box]
            if (sides(p.cells, box) == 3) score += 6 * p.turn
        }
        return score
    }

    override fun status(p: Position): String {
        val first = boxes.count { p.cells[it] == 1 }
        val second = boxes.count { p.cells[it] == -1 }
        return "   ○ $first  ● $second"
    }
}
