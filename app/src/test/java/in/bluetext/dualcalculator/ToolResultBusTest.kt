package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ToolResultBus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolResultBusTest {

    @Test
    fun saveToHistory_deliversToRegisteredListenerAndUnregistersCleanly() {
        ToolResultBus.unregister()
        assertFalse(ToolResultBus.saveToHistory("GST", "1180"))

        val received = mutableListOf<Pair<String, String>>()
        ToolResultBus.register { expr, res -> received.add(expr to res) }

        assertTrue(ToolResultBus.saveToHistory("GST", "1180"))
        assertTrue(ToolResultBus.saveToHistory("EMI", "8768.35"))
        assertEquals(listOf("GST" to "1180", "EMI" to "8768.35"), received)

        ToolResultBus.unregister()
        assertFalse(ToolResultBus.saveToHistory("SIP", "1000"))
    }
}
