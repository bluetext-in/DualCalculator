package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.ArcadePool
import `in`.bluetext.dualcalculator.games.BubbleFlood
import org.junit.Assert.*
import org.junit.Test

class ArcadeBuffersTest {
    @Test fun staggeredNeighborsAndDetachedGroups() {
        val board = arrayOf(intArrayOf(-1, 2, -1), intArrayOf(2, -1, -1), intArrayOf(3, 2, 2))
        val flood = BubbleFlood(board)
        assertEquals(4, flood.cluster(1, false))
        assertEquals(4, flood.cluster(3, true))
        assertEquals(0, flood.floating())
        board[1][0] = -1
        assertEquals(3, flood.floating())
        assertArrayEquals(intArrayOf(6, 7, 8), flood.queue.copyOf(3))
    }

    @Test fun removalPreservesOrderAndReusesSlot() {
        val pool = ArcadePool(3) { Any() }
        val first = pool.acquire()
        val middle = pool.acquire()
        val last = pool.acquire()
        pool.removeAt(1)
        assertSame(first, pool[0])
        assertSame(last, pool[1])
        assertSame(middle, pool.acquire())
    }
}
