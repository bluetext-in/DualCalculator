package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.core.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class BoardTest {
    @Test fun sweepFollowsWinningAntiDiagonalAndNotADraw() {
        val rules = LineRules(3)
        var p = rules.initial()
        for (move in listOf(6, 1, 4, 3)) p = rules.play(p, move)
        assertNull(rules.winningLine(p))
        assertArrayEquals(intArrayOf(6, 4, 2), rules.winningLine(rules.play(p, 2)))
        assertNull(rules.winningLine(p.copy(result = 2)))
    }
    @Test fun gomokuBlocksAGapButTakesAWinFirst() {
        val rules = BoardRound("gomoku", 0, false).rules
        val cells = IntArray(225)
        for (i in listOf(0, 16, 32, 64)) cells[i] = 1
        assertEquals(48, BoardAi.choose(rules, Position(cells, -1), 3))
        for (i in 195..198) cells[i] = -1
        val p = Position(cells, -1)
        val win = BoardAi.choose(rules, p, 3)
        assertEquals(199, win)
        assertEquals(-1, rules.play(p, win).result)
        assertEquals(0, cells[win])
    }

    @Test fun gomokuDoesNotWrapAtTheSideAndAcceptsAnOverline() {
        val rules = LineRules(15, goal = 5)
        val cells = IntArray(225)
        for (i in 13..16) cells[i] = 1
        assertEquals(0, rules.play(Position(cells), 17).result)
        for (i in listOf(15, 16, 18, 19, 20)) cells[i] = 1
        assertEquals(1, rules.play(Position(cells), 17).result)
    }

    @Test fun aiSearchRunsOffCallerThreadAndReturnsALegalMove() {
        val p = BoardRound("gomoku", 0, false)
        p.play(112)
        val caller = Thread.currentThread()
        var reply = -1
        var worker: Thread? = null
        BoardAi.submit(p.rules, p.board, 3) {
            reply = it
            worker = Thread.currentThread()
        }.get(3, TimeUnit.SECONDS)
        assertNotSame(caller, worker)
        assertTrue(reply in p.legal)
        assertEquals(112, p.board.last)
    }

    @Test fun everyBoardVariantCanResumeAndUndoALocalMove() {
        val boards = loadCatalogGames().filter { it.category == "Board" }
        assertEquals(6, boards.size)
        for (game in boards) {
            assertTrue(game.hasLevels)
            assertEquals(4, LevelRegistry.getPackSize(game.id))
            assertTrue(AchievementRegistry.grouped().getValue(game.title).size in 3..5)
            for (variant in boardOptions(game.id).indices) {
                val original = BoardRound(game.id, variant, true)
                repeat(5) { original.play(original.legal.first()) }
                val restored = BoardRound(game.id, variant, true)
                restored.restore(original.moveLog(), 0, false, -1)
                assertArrayEquals(original.board.cells, restored.board.cells)
                assertEquals(original.legal, restored.legal)
                restored.undo()
                assertArrayEquals(original.previous!!.cells, restored.board.cells)
                assertEquals(original.previous!!.turn, restored.board.turn)
                assertFalse(restored.cpu)
            }
        }
    }

    @Test fun jumpLocksPieceUntilCrowning() {
        val rules = CheckerRules(true)
        val p = Position(IntArray(64).apply {
            this[33] = 1; this[26] = -1; this[12] = -1; this[14] = -1
        })
        assertEquals(listOf(33 * 64 + 19), rules.moves(p))
        assertTrue(33 * 64 + 24 in CheckerRules(false).moves(p))
        val chain = rules.play(p, rules.moves(p).single())
        assertEquals(19, chain.chain)
        val end = rules.play(chain, rules.moves(chain).single())
        assertEquals(2, end.cells[5])
        assertEquals(-1, end.turn)
    }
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

    @Test fun fourByFourHardRetainsDefensiveRepliesFromEveryOpening() {
        val rules = LineRules(4)
        val random = Random(24)
        for (opening in 0..15) repeat(20) {
            var p = rules.play(rules.initial(), opening)
            while (p.result == 0) {
                val move = if (p.turn == -1) rules.searchMoves(p, hardRoot = true).random(random)
                    else rules.moves(p).random(random)
                p = rules.play(p, move)
                if (p.turn == 1 && p.result == 0) {
                    assertFalse(rules.moves(p).any { rules.play(p, it).result == 1 })
                }
            }
            assertNotEquals(1, p.result)
        }
    }
}
