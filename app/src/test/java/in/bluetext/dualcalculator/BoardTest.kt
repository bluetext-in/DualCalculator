package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.core.*
import org.junit.Assert.*
import org.junit.Test

class BoardTest {
    @Test fun reversiFlipsAndCountsOnlyAfterBothPass() {
        val start = ReversiRules.initial()
        assertEquals(listOf(19,26,37,44), ReversiRules.moves(start))
        assertEquals(1, ReversiRules.play(start,19).cells[27])
        val almost = IntArray(64) { 1 }
        almost[0] = 0; almost[1] = -1; almost[7] = 0; almost[6] = -1
        val pass = ReversiRules.play(Position(almost),0)
        assertEquals(1, pass.turn)
        assertEquals(0, pass.result)
        assertEquals(1, ReversiRules.play(pass,7).result)
    }
    @Test fun gravityAndForcedBlock() {
        val rules = LineRules(7, 6, 4, true)
        var p = rules.initial()
        for (m in listOf(35,41,36,34,37)) {
            assertTrue(m in rules.moves(p))
            p = rules.play(p,m)
        }
        assertFalse(31 in rules.moves(p))
        assertEquals(38, BoardAi.choose(rules,p,3))
    }
    @Test fun hardCannotLoseThreeByThree() {
        val rules = LineRules(3)
        val visited = mutableSetOf<String>()
        fun visit(p: Position) {
            assertNotEquals(1, p.result)
            if (p.result != 0 || !visited.add(p.cells.contentToString())) return
            if (p.turn == -1) visit(rules.play(p, BoardAi.choose(rules, p, 3)))
            else for (m in rules.moves(p)) visit(rules.play(p, m))
        }
        visit(rules.initial())
    }

    @Test fun fourByFourRequiresFour() {
        val rules = LineRules(4)
        var p = rules.initial()
        for (m in listOf(0,4,1,5,2,6)) p = rules.play(p,m)
        assertEquals(0, p.result)
        assertEquals(1, rules.play(p,3).result)
    }
}
