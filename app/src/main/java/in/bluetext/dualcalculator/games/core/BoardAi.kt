package `in`.bluetext.dualcalculator.games.core

import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeoutException

internal data class Position(
    val cells: IntArray, val turn: Int = 1, val last: Int = -1,
    val result: Int = 0, val from: Int = -1, val chain: Int = -1
)

internal interface BoardRules {
    val width: Int
    val height get() = width
    fun initial() = Position(IntArray(width * height))
    fun moves(p: Position): List<Int>
    fun play(p: Position, move: Int): Position
    fun evaluate(p: Position): Int
    fun destination(move: Int) = move
    fun status(p: Position) = ""
}

internal object BoardAi {
    private val worker = Executors.newSingleThreadExecutor()

    fun submit(rules: BoardRules, p: Position, difficulty: Int, done: (Int) -> Unit): Future<*> =
        worker.submit {
            val move = choose(rules, p, difficulty)
            if (!Thread.currentThread().isInterrupted) done(move)
        }

    fun choose(rules: BoardRules, p: Position, difficulty: Int): Int {
        val deadline = System.nanoTime() + if (difficulty == 3) 450_000_000L else 100_000_000L
        val moves = rules.moves(p)
        if (difficulty == 1) return moves.random()
        var best = moves.first()
        val exact = rules is LineRules && rules.width == 3 && difficulty == 3
        val memo = HashMap<Int, Int>()
        fun search(s: Position, depth: Int, low: Int, high: Int): Int {
            if (s.result != 0) return if (s.result == 2) 0 else s.result * (100000 + depth)
            if (Thread.currentThread().isInterrupted || System.nanoTime() >= deadline) throw TimeoutException()
            if (depth == 0) return rules.evaluate(s)
            var key = 0
            if (exact) {
                for (v in s.cells) key = key * 3 + v + 1
                memo[key]?.let { return it }
            }
            var a = low
            var b = high
            var value = -1000000 * s.turn
            for (m in rules.moves(s)) {
                val score = search(rules.play(s, m), depth - 1, a, b)
                if (s.turn == 1) {
                    value = maxOf(value, score)
                    a = maxOf(a, value)
                } else {
                    value = minOf(value, score)
                    b = minOf(b, value)
                }
                if (a >= b) break
            }
            if (exact && value > low && value < high) memo[key] = value
            return value
        }
        val limit = if (exact) moves.size else if (difficulty == 2) 2 else 9
        try {
            for (depth in (if (exact) limit else 1)..limit) {
                var score = -1000000
                var candidate = best
                for (m in moves) {
                    val v = search(rules.play(p, m), depth - 1, -1000000, 1000000) * p.turn
                    if (v > score) { score = v; candidate = m }
                }
                best = candidate
                if (score >= 100000) break
            }
        } catch (_: TimeoutException) {
            // Only publish a fully searched depth.
        }
        return best
    }
}

internal class LineRules(override val width: Int, override val height: Int = width,
                        val goal: Int = width, val gravity: Boolean = false) : BoardRules {
    private val directions = intArrayOf(1, 0, 0, 1, 1, 1, 1, -1)
    override fun moves(p: Position) = p.cells.indices.filter { i ->
        p.cells[i] == 0 && (!gravity || i + width >= p.cells.size || p.cells[i + width] != 0)
    }.sortedBy { kotlin.math.abs(it % width - width / 2) }

    override fun play(p: Position, move: Int): Position {
        val cells = p.cells.copyOf()
        cells[move] = p.turn
        for (d in directions.indices step 2) {
            var count = 1
            for (sign in -1..1 step 2) {
                var x = move % width
                var y = move / width
                while (true) {
                    x += directions[d] * sign
                    y += directions[d + 1] * sign
                    if (x !in 0 until width || y !in 0 until height || cells[y * width + x] != p.turn) break
                    count++
                }
            }
            if (count >= goal) return Position(cells, -p.turn, move, p.turn)
        }
        return Position(cells, -p.turn, move, if (0 in cells) 0 else 2)
    }

    override fun evaluate(p: Position): Int {
        var score = 0
        for (i in p.cells.indices) for (d in directions.indices step 2) {
            val dx = directions[d]
            val dy = directions[d + 1]
            if (i % width + dx * (goal - 1) !in 0 until width ||
                i / width + dy * (goal - 1) !in 0 until height) continue
            var sum = 0
            for (j in 0 until goal) {
                val v = p.cells[i + j * (dx + width * dy)]
                if (v * sum < 0) { sum = 0; break }
                sum += v
            }
            if (sum != 0) score += (if (sum > 0) 1 else -1) * (1 shl (3 * kotlin.math.abs(sum)))
        }
        return score.coerceIn(-90000, 90000)
    }
}
