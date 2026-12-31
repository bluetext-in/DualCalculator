package `in`.bluetext.dualcalculator.games

internal class BubbleFlood(private val grid: Array<IntArray>) {
    private val cols = grid[0].size
    val queue = IntArray(grid.size * cols)
    private val seen = BooleanArray(queue.size)
    private val neighbors = Array(queue.size) { cell ->
        val r = cell / cols
        val c = cell % cols
        val left = c - 1 + r % 2
        IntArray(6) { i ->
            val y = when (i / 2) { 0 -> r; 1 -> r - 1; else -> r + 1 }
            val x = when (i) { 0 -> c - 1; 1 -> c + 1; else -> left + i % 2 }
            if (y in grid.indices && x in 0 until cols) y * cols + x else -1
        }
    }

    private fun color(cell: Int) = grid[cell / cols][cell % cols]

    fun firstNeighbor(cell: Int): Int {
        for (n in neighbors[cell]) if (n >= 0 && color(n) >= 0) return color(n)
        return -1
    }

    fun cluster(start: Int, bomb: Boolean): Int {
        seen.fill(false)
        seen[start] = true
        queue[0] = start
        return expand(1, if (bomb) -1 else color(start), bomb)
    }

    private fun expand(seeds: Int, match: Int, singleRing: Boolean): Int {
        var head = 0
        var tail = seeds
        while (head < tail) {
            for (n in neighbors[queue[head++]]) {
                if (n < 0 || seen[n]) continue
                val value = color(n)
                if (value < 0 || (match >= 0 && value != match)) continue
                seen[n] = true
                queue[tail++] = n
            }
            if (singleRing) break
        }
        return tail
    }

    fun floating(): Int {
        seen.fill(false)
        var count = 0
        for (c in 0 until cols) if (grid[0][c] >= 0) {
            seen[c] = true
            queue[count++] = c
        }
        expand(count, -1, false)
        count = 0
        for (i in queue.indices) if (!seen[i] && color(i) >= 0) queue[count++] = i
        return count
    }
}
