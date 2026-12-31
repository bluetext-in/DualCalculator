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
    fun searchMoves(p: Position, hardRoot: Boolean = false) = moves(p)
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
        if (difficulty == 1) return rules.moves(p).random()
        val moves = rules.searchMoves(p, difficulty == 3)
        if (moves.size == 1) return moves[0]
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
            for (m in rules.searchMoves(s)) {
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
                    val low = if (p.turn == 1) score else -1000000
                    val high = if (p.turn == -1) -score else 1000000
                    val v = search(rules.play(p, m), depth - 1, low, high) * p.turn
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
