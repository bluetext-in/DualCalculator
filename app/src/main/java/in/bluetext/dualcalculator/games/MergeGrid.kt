package `in`.bluetext.dualcalculator.games

internal class MergeGrid {
    val cells = Array(6) { IntArray(6) }
    val previous = Array(6) { IntArray(6) }
    private val before = Array(6) { IntArray(6) }
    private val line = IntArray(6)
    private val lineSource = IntArray(6)
    val sourceA = IntArray(36) { -1 }
    val sourceB = IntArray(36) { -1 }
    var size = 4
    var highest = 0
    private val empty = IntArray(36)

    fun spawn(): Int {
        var count = 0
        for (r in 0 until size) for (c in 0 until size) if (cells[r][c] == 0) empty[count++] = r * size + c
        if (count == 0) return -1
        val index = empty[kotlin.random.Random.nextInt(count)]
        cells[index / size][index % size] = if (kotlin.random.Random.nextInt(10) == 0) 4 else 2
        return index
    }

    fun slide(direction: Int, merge: (Int, Int, Int) -> Unit): Boolean {
        var changed = false
        highest = 0
        sourceA.fill(-1)
        sourceB.fill(-1)
        for (r in 0 until size) cells[r].copyInto(before[r])
        for (i in 0 until size) {
            var n = 0
            for (j in 0 until size) {
                val k = if (direction % 2 == 0) j else size - j - 1
                val value = if (direction < 2) cells[i][k] else cells[k][i]
                if (value != 0) {
                    val sourceRow = if (direction < 2) i else k
                    val sourceCol = if (direction < 2) k else i
                    line[n] = value
                    lineSource[n++] = sourceRow * size + sourceCol
                }
            }
            var next = 0
            for (j in 0 until size) {
                val k = if (direction % 2 == 0) j else size - j - 1
                val r = if (direction < 2) i else k
                val c = if (direction < 2) k else i
                val destination = r * size + c
                val firstSource = next
                var value = if (next < n) line[next++] else 0
                if (value != 0) sourceA[destination] = lineSource[firstSource]
                if (next < n && line[next] == value) {
                    sourceB[destination] = lineSource[next]
                    value *= 2
                    next++
                    merge(r, c, value)
                }
                highest = maxOf(highest, value)
                if (cells[r][c] != value) changed = true
                cells[r][c] = value
            }
        }
        if (changed) for (r in 0 until size) before[r].copyInto(previous[r])
        return changed
    }
}
