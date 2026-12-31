package `in`.bluetext.dualcalculator.games.core

internal object ReversiRules : BoardRules {
    override val width = 8
    override fun initial() = Position(IntArray(64).apply {
        this[27] = -1; this[36] = -1; this[28] = 1; this[35] = 1
    })

    private fun capture(p: Position, cell: Int, out: IntArray? = null): Boolean {
        if (p.cells[cell] != 0) return false
        var found = false
        for (dx in -1..1) for (dy in -1..1) {
            if (dx == 0 && dy == 0) continue
            var x = cell % 8 + dx
            var y = cell / 8 + dy
            var count = 0
            while (x in 0..7 && y in 0..7 && p.cells[y * 8 + x] == -p.turn) {
                count++
                x += dx
                y += dy
            }
            if (count == 0 || x !in 0..7 || y !in 0..7 || p.cells[y * 8 + x] != p.turn) continue
            if (out == null) return true
            found = true
            for (i in 1..count) out[cell + i * (8 * dy + dx)] = p.turn
        }
        return found
    }

    override fun moves(p: Position) = p.cells.indices.filter { capture(p, it) }
    override fun play(p: Position, move: Int): Position {
        val cells = p.cells.copyOf()
        check(capture(p, move, cells))
        cells[move] = p.turn
        val next = Position(cells, -p.turn, move)
        if (cells.indices.any { capture(next, it) }) return next
        val pass = next.copy(turn = p.turn)
        if (cells.indices.any { capture(pass, it) }) return pass
        val sum = cells.sum()
        return next.copy(result = if (sum == 0) 2 else sum.compareTo(0))
    }

    override fun evaluate(p: Position) = with(p.cells) { sum() + 22 * (get(0) + get(7) + get(56) + get(63)) }
    override fun status(p: Position) = "   ○ ${p.cells.count { it > 0 }}  ● ${p.cells.count { it < 0 }}"
}
