package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.*
import org.junit.Assert.*
import org.junit.Test

class PuzzleStagesTest {
    @Test fun waterLevelsCanBeReversedAndUndone() {
        val tubes = mutableListOf<MutableList<Int>>()
        val puzzle = WaterPuzzle(tubes)
        for (level in 1..120) {
            puzzle.generate(level, IntArray(7) { it })
            val original = tubes.map { it.toList() }
            val first = puzzle.solution.first()
            assertTrue(puzzle.pour(first.first, first.second))
            assertTrue(puzzle.undo())
            assertEquals(original, tubes)
            for ((a, b) in puzzle.solution) assertTrue("Level $level", puzzle.pour(a, b))
            assertTrue(tubes.all { it.isEmpty() || it.size == 4 && it.distinct().size == 1 })
        }
    }

    @Test fun bagDealsEachShapeOncePerSevenDraws() {
        val bag = BlockBag()
        repeat(100) { assertEquals((0..6).toSet(), List(7) { bag.take() }.toSet()) }
    }

    @Test fun wideBoardsMergeOncePerSwipe() {
        for (size in 4..6) {
            val grid = MergeGrid()
            grid.size = size
            intArrayOf(2, 2, 4, 4).copyInto(grid.cells[0])
            assertTrue(grid.slide(1) { _, _, _ -> })
            assertEquals(8, grid.cells[0][size - 1])
            assertEquals(4, grid.cells[0][size - 2])
            assertEquals(3, grid.sourceA[size - 1])
            assertEquals(2, grid.sourceB[size - 1])
            assertEquals(1, grid.sourceA[size - 2])
            assertEquals(0, grid.sourceB[size - 2])
            assertFalse(grid.slide(1) { _, _, _ -> })
        }
    }

    @Test fun sudokuRemovalPreservesUniqueness() {
        for (holes in listOf(34, 40, 46, 52)) {
            val board = Array(9) { r -> IntArray(9) { c -> (r * 3 + r / 3 + c) % 9 + 1 } }
            SudokuGenerator.removeClues(board, holes, (0..80).shuffled(kotlin.random.Random(holes)))
            assertEquals(1, SudokuGenerator.count(board))
            assertTrue(board.sumOf { row -> row.count { it == 0 } } >= 34)
        }
    }
}
