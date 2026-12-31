package `in`.bluetext.dualcalculator.games.core

import kotlin.math.abs

internal class LineRules(
    override val width: Int,
    override val height: Int = width,
    private val goal: Int = width,
    val gravity: Boolean = false
) : BoardRules {
    private val order = (0 until width * height).sortedBy {
        abs(2 * (it % width) - width + 1) + abs(2 * (it / width) - height + 1)
    }.toIntArray()

    // Share the same winning windows between move resolution, search ordering and evaluation.
    private val lines = buildList {
        val directions = intArrayOf(1, 0, 0, 1, 1, 1, 1, -1)
        for (i in order) for (d in directions.indices step 2) {
            val dx = directions[d]
            val dy = directions[d + 1]
            if (i % width + dx * (goal - 1) !in 0 until width ||
                i / width + dy * (goal - 1) !in 0 until height) continue
            add(IntArray(goal) { j -> i + j * (dx + width * dy) })
        }
    }.toTypedArray()
    private val through = Array(order.size) { ArrayList<IntArray>() }.also { index ->
        for (line in lines) for (cell in line) index[cell].add(line)
    }

    private fun legal(p: Position, i: Int) = p.cells[i] == 0 &&
        (!gravity || i + width >= p.cells.size || p.cells[i + width] != 0)

    override fun moves(p: Position) = order.filter { legal(p, it) }

    /** The returned window is precomputed and read-only. */
    fun winningLine(p: Position): IntArray? {
        if (p.last < 0 || p.result == 0 || p.result == 2) return null
        val windows = through[p.last]
        for (index in windows.indices) {
            val window = windows[index]
            if (window.all { p.cells[it] == p.result }) return window
        }
        return null
    }

    override fun play(p: Position, move: Int): Position {
        val cells = p.cells.copyOf()
        cells[move] = p.turn
        val affected = through[move]
        for (i in affected.indices) {
            if (affected[i].all { cells[it] == p.turn }) return Position(cells, -p.turn, move, p.turn)
        }
        return Position(cells, -p.turn, move, if (0 in cells) 0 else 2)
    }

    private fun strength(cells: IntArray, line: IntArray): Int {
        var sum = 0
        for (i in line) {
            if (cells[i] * sum < 0) return 0
            sum += cells[i]
        }
        return sum
    }

    override fun evaluate(p: Position): Int {
        var score = 0
        for (line in lines) {
            val sum = strength(p.cells, line)
            if (sum != 0) score += sum.compareTo(0) * (1 shl (3 * abs(sum)))
        }
        return score.coerceIn(-90000, 90000)
    }

    override fun searchMoves(p: Position, hardRoot: Boolean): List<Int> {
        if (goal != 5 && !hardRoot) return moves(p)
        val rank = IntArray(order.size)
        var block = -1
        for (line in lines) {
            val sum = strength(p.cells, line)
            if (sum == 0) continue
            if (abs(sum) == goal - 1) {
                val gap = line.first { p.cells[it] == 0 }
                if (legal(p, gap)) {
                    if (sum * p.turn > 0) return listOf(gap)
                    block = gap
                }
            }
            if (goal == 5) for (i in line) {
                if (p.cells[i] == 0) rank[i] += 1 shl (3 * abs(sum))
            }
        }
        if (block >= 0) return listOf(block)
        val legal = moves(p)
        if (goal == 5) {
            // Search the strongest intersections only after checking every possible win or block.
            return legal.sortedByDescending { rank[it] }.take(16)
        }
        if (width == 4 && height == 4) {
            val safe = legal.filter { canDefend(p, it) }
            if (safe.isNotEmpty()) return safe
        }
        return legal
    }

    // On 4×4 a full search can time out. Reserve two distinct empty squares for each
    // unblocked line, so the second player can always answer on the other square.
    private fun canDefend(p: Position, move: Int): Boolean {
        val owner = IntArray(order.size) { -1 }
        val seen = IntArray(order.size)
        var pass = 0
        fun reserve(line: Int): Boolean {
            for (cell in lines[line]) {
                if (p.cells[cell] != 0 || seen[cell] == pass) continue
                seen[cell] = pass
                if (owner[cell] < 0 || reserve(owner[cell])) {
                    owner[cell] = line
                    return true
                }
            }
            return false
        }
        for (i in lines.indices) {
            if (move in lines[i] || lines[i].any { p.cells[it] == p.turn }) continue
            repeat(2) {
                pass++
                if (!reserve(i)) return false
            }
        }
        return true
    }
}
