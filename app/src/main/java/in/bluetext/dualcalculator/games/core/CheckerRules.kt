package `in`.bluetext.dualcalculator.games.core

import kotlin.math.abs

internal class CheckerRules(private val forced: Boolean) : BoardRules {
    override val width = 8
    override fun initial() = Position(IntArray(64) { i ->
        when {
            (i / 8 + i % 8) % 2 == 0 -> 0
            i < 24 -> -1
            i >= 40 -> 1
            else -> 0
        }
    })

    override fun destination(move: Int) = move % 64
    override fun moves(p: Position): List<Int> {
        val steps = mutableListOf<Int>()
        val jumps = mutableListOf<Int>()
        for (i in p.cells.indices) {
            if (p.chain >= 0 && p.chain != i) continue
            val piece = p.cells[i]
            if (piece * p.turn <= 0) continue
            for (dy in -1..1 step 2) for (dx in -1..1 step 2) {
                if (abs(piece) == 1 && dy != -p.turn) continue
                val x = i % 8 + dx
                val y = i / 8 + dy
                if (x !in 0..7 || y !in 0..7) continue
                val middle = y * 8 + x
                if (p.cells[middle] == 0 && p.chain < 0) steps.add(i * 64 + middle)
                if (p.cells[middle] * p.turn >= 0 || x + dx !in 0..7 || y + dy !in 0..7) continue
                val end = middle + dy * 8 + dx
                if (p.cells[end] == 0) jumps.add(i * 64 + end)
            }
        }
        if (!forced || jumps.isEmpty()) jumps.addAll(steps)
        return jumps
    }

    override fun play(p: Position, move: Int): Position {
        val from = move / 64
        val to = destination(move)
        val cells = p.cells.copyOf()
        val crown = abs(cells[from]) == 1 && to / 8 == (if (p.turn == 1) 0 else 7)
        cells[to] = if (crown) p.turn * 2 else cells[from]
        cells[from] = 0
        if (abs(from / 8 - to / 8) == 2) {
            cells[(from + to) / 2] = 0
            val chain = Position(cells, p.turn, to, from = from, chain = to)
            if (!crown && moves(chain).isNotEmpty()) return chain
        }
        val next = Position(cells, -p.turn, to, from = from)
        return if (moves(next).isEmpty()) next.copy(result = p.turn) else next
    }

    override fun evaluate(p: Position) = p.cells.sum() * 10
    override fun status(p: Position) = if (p.chain >= 0) " • Jump again" else ""
}

internal fun BoardGame.checkerTap(cell: Int): Int? {
    val move = selected * 64 + cell
    if (move in legal) return move
    if (legal.any { it / 64 == cell }) {
        selected = cell
        invalidate()
    }
    return null
}
