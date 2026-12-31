package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.checkout
import `in`.bluetext.dualcalculator.calc.financialDisplay
import org.junit.Assert.*
import org.junit.Test

class AuditRegressionTest {
    @Test fun markupPreservesImageLocationAcrossBothLetterboxDirections() {
        val wide = MarkupFit(1200, 600, 800, 600)
        val tall = MarkupFit(400, 800, 800, 600)
        assertEquals(0f, wide.imageX(200f), .001f)
        assertEquals(600f, tall.imageY(550f), .001f)
        assertEquals(390f, tall.screenX(wide.imageX(980f)), .001f)
        assertEquals(500f, tall.screenY(wide.imageY(500f)), .001f)
    }

    @Test fun checkoutUsesDiscountedPretaxBaseAndRoundsChargesIndividually() {
        val receipt = checkout(listOf("100", "20", "10", "15"))
        assertEquals("100.00", receipt.insertValue)
        assertEquals("8.00", receipt.breakdown.toMap()["Tax"])
        assertEquals("12.00", receipt.breakdown.toMap()["Tip"])
        assertEquals("1.02", checkout(listOf("1", "0", "0.5", ".5")).insertValue)
        assertTrue(checkout(listOf("100", "110", "0", "0")).insertValue.isBlank())
    }

    @Test fun moneyRoundsForDisplayWithoutChangingFormulaPrecision() {
        val loan = ToolMath.emi(80000.0, 6.0, 24.0)
        assertEquals("Monthly EMI: 3545.65", loan.financialDisplay().heroText)
        assertEquals(loan.insertValue, loan.financialDisplay().insertValue)
        assertEquals("Total (Incl. GST): 236.00", ToolMath.gst(200.0,18.0).financialDisplay().heroText)
    }
}
