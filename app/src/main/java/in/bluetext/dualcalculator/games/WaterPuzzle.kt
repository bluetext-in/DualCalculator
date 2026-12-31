package `in`.bluetext.dualcalculator.games

import kotlin.random.Random

internal class WaterPuzzle(val tubes: MutableList<MutableList<Int>>) {
    val solution = mutableListOf<Pair<Int, Int>>()
    private val history = ArrayDeque<List<List<Int>>>()
    var moves = 0
        private set
    var undos = 3
        private set

    fun generate(level: Int, palette: IntArray) {
        val random = Random(level)
        val colors = minOf(palette.size, 3 + level / 25)
        moves = 0
        undos = 3
        history.clear()
        solution.clear()
        tubes.clear()
        repeat(colors) { i -> tubes.add(MutableList(4) { palette[i] }) }
        repeat(2) { tubes.add(mutableListOf()) }
        // Reverse only moves whose forward pour restores exactly the removed unit.
        repeat(8 + level / 4) {
            val choices = mutableListOf<Pair<Int, Int>>()
            for (a in tubes.indices) {
                val from = tubes[a]
                if (from.size < 2 || from.last() != from[from.lastIndex - 1]) continue
                for (b in tubes.indices) {
                    val to = tubes[b]
                    if (to.size < 4 && to.lastOrNull() != from.last()) choices.add(a to b)
                }
            }
            if (choices.isEmpty()) return@repeat
            val (a, b) = choices.random(random)
            tubes[b].add(tubes[a].removeAt(tubes[a].lastIndex))
            solution.add(0, b to a)
        }
    }

    fun pour(a: Int, b: Int): Boolean {
        val from = tubes[a]
        val to = tubes[b]
        if (a == b || from.isEmpty() || to.size == 4 || to.isNotEmpty() && from.last() != to.last()) return false
        if (history.size == 3) history.removeFirst()
        history.addLast(tubes.map { it.toList() })
        val color = from.last()
        while (from.lastOrNull() == color && to.size < 4) to.add(from.removeAt(from.lastIndex))
        moves++
        return true
    }

    fun undo(): Boolean {
        if (undos == 0 || history.isEmpty()) return false
        val snapshot = history.removeLast()
        for (i in tubes.indices) {
            tubes[i].clear()
            snapshot.getOrNull(i)?.let { tubes[i].addAll(it) }
        }
        moves--
        undos--
        return true
    }
}
