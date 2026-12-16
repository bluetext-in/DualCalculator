package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ToolMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolMathTest {

    @Test
    fun gst_addsTaxCorrectly() {
        val out = ToolMath.gst(1000.0, 18.0)
        assertEquals("1180", out.insertValue)
        assertEquals("🧾", out.emoji)
    }

    @Test
    fun emi_computesMonthlyPayment() {
        val out = ToolMath.emi(100000.0, 9.5, 12)
        val emi = out.insertValue.toDouble()
        assertEquals(8768.35, emi, 0.02)
    }

    @Test
    fun sip_computesFutureValue() {
        val out = ToolMath.sip(5000.0, 12.0, 10)
        val fv = out.insertValue.toDouble()
        assertTrue(fv > 1_100_000.0 && fv < 1_200_000.0)
    }

    @Test
    fun bmi_classifiesHealthyWithGreenEmoji() {
        val out = ToolMath.bmi(70.0, 175.0)
        assertEquals("🟢", out.emoji)
        assertEquals("Healthy", out.heroLabel)
    }

    @Test
    fun quadratic_solvesTwoRealRoots() {
        val out = ToolMath.quadratic(1.0, -5.0, 6.0)
        assertEquals("3", out.insertValue)
        assertTrue(out.heroLabel.contains("Two Real Roots"))
    }
}
