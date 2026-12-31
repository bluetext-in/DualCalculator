package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.core.BoardRound
import `in`.bluetext.dualcalculator.games.core.DotsRules
import org.junit.Assert.*
import org.junit.Test

class DotsRulesTest {
    @Test fun everyEdgeCanBeSelectedAndEveryBoxScoredOnce() {
        for (size in 3..6) {
            val rules = DotsRules(size)
            var p = rules.initial()
            val edges = rules.moves(p)
            assertEquals(2 * size * (size + 1), edges.size)
            assertEquals(-1, rules.edgeAt(0f, 0f))
            assertEquals(-1, rules.edgeAt(1f, 1f))
            for (edge in edges) {
                assertEquals(0, p.result)
                val x = (edge % rules.width).toFloat()
                val y = (edge / rules.width).toFloat()
                assertEquals(edge, rules.edgeAt(x + .15f, y - .2f))
                val next = rules.play(p, edge)
                assertFalse(edge in rules.moves(next))
                for (box in rules.boxes) {
                    if (p.cells[box] != 0) assertEquals(p.cells[box], next.cells[box])
                }
                p = next
            }
            assertTrue(rules.boxes.all { p.cells[it] != 0 })
            val margin = rules.boxes.sumOf { p.cells[it] }
            assertEquals(if (margin == 0) 2 else margin.compareTo(0), p.result)
        }
    }

    @Test fun doubleCaptureKeepsTurnAndUndoRewindsComputerSequenceAfterRestore() {
        val round = BoardRound("dotsboxes", 0, false)
        for (edge in listOf(1, 15, 7, 3, 17, 11)) round.play(edge)
        val before = round.board
        round.play(5)
        round.play(9)
        assertEquals(-1, round.board.cells[8])
        assertEquals(-1, round.board.cells[10])
        assertTrue(round.cpu)
        round.play(13)
        assertFalse(round.cpu)
        round.hint(19)
        val restored = BoardRound("dotsboxes", 0, false)
        restored.restore(round.moveLog(), round.assists, round.usedHint, round.hintMove)
        assertArrayEquals(round.board.cells, restored.board.cells)
        assertEquals(19, restored.hintMove)
        assertFalse(restored.freeHint)
        assertEquals(2, restored.starMetric)
        restored.undo()
        assertArrayEquals(before.cells, restored.board.cells)
        assertEquals(before.turn, restored.board.turn)
        assertEquals(before.last, restored.board.last)
        assertEquals(-1, restored.hintMove)
        assertEquals(1, restored.starMetric)
    }
}
