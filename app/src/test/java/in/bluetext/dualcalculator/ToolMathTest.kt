package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.ToolOutput
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolMathTest {

    private fun assertMatchesRef(ref: Triple<String, String, String>, out: ToolOutput) {
        assertEquals(ref, Triple(out.insertValue, out.heroText, out.detailText))
    }

    @Test fun gst_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.gst(1000.0, 18.0), ToolMath.gst(1000.0, 18.0))
        assertMatchesRef(OriginalToolReference.gst(0.0, 18.0), ToolMath.gst(0.0, 18.0))
        assertMatchesRef(OriginalToolReference.gst(500.0, 0.0), ToolMath.gst(500.0, 0.0))
    }

    @Test fun emi_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.emi(100000.0, 9.5, 12.0), ToolMath.emi(100000.0, 9.5, 12.0))
        assertMatchesRef(OriginalToolReference.emi(12000.0, 0.0, 12.0), ToolMath.emi(12000.0, 0.0, 12.0))
        assertMatchesRef(OriginalToolReference.emi(0.0, 10.0, 0.0), ToolMath.emi(0.0, 10.0, 0.0))
    }

    @Test fun mortgage_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.mortgage(5000000.0, 1000000.0, 8.5, 20.0), ToolMath.mortgage(5000000.0, 1000000.0, 8.5, 20.0))
        assertMatchesRef(OriginalToolReference.mortgage(1000000.0, 200000.0, 0.0, 10.0), ToolMath.mortgage(1000000.0, 200000.0, 0.0, 10.0))
        assertMatchesRef(OriginalToolReference.mortgage(100000.0, 200000.0, 8.5, 0.0), ToolMath.mortgage(100000.0, 200000.0, 8.5, 0.0))
    }

    @Test fun interest_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.interest(50000.0, 7.5, 3.0), ToolMath.interest(50000.0, 7.5, 3.0))
        assertMatchesRef(OriginalToolReference.interest(0.0, 7.5, 3.0), ToolMath.interest(0.0, 7.5, 3.0))
        assertMatchesRef(OriginalToolReference.interest(50000.0, 0.0, 5.0), ToolMath.interest(50000.0, 0.0, 5.0))
    }

    @Test fun discount_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.discount(1200.0, 15.0), ToolMath.discount(1200.0, 15.0))
        assertMatchesRef(OriginalToolReference.discount(0.0, 15.0), ToolMath.discount(0.0, 15.0))
        assertMatchesRef(OriginalToolReference.discount(1200.0, 100.0), ToolMath.discount(1200.0, 100.0))
    }

    @Test fun currency_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.currency(100.0, "USD", "INR"), ToolMath.currency(100.0, "USD", "INR"))
        assertMatchesRef(OriginalToolReference.currency(0.0, "EUR", "GBP"), ToolMath.currency(0.0, "EUR", "GBP"))
        assertMatchesRef(OriginalToolReference.currency(250.0, "AED", "USD"), ToolMath.currency(250.0, "AED", "USD"))
    }

    @Test fun unit_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.unitConvert(10.0, 0), ToolMath.unitConvert(10.0, 0))
        assertMatchesRef(OriginalToolReference.unitConvert(0.0, 2), ToolMath.unitConvert(0.0, 2))
        assertMatchesRef(OriginalToolReference.unitConvert(50.0, 5), ToolMath.unitConvert(50.0, 5))
    }

    @Test fun dateAge_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.dateDiff("2026-01-01", "2026-01-15"), ToolMath.dateDiff("2026-01-01", "2026-01-15"))
        assertMatchesRef(OriginalToolReference.dateDiff("2026-05-01", "2026-05-01"), ToolMath.dateDiff("2026-05-01", "2026-05-01"))
        assertMatchesRef(OriginalToolReference.dateDiff("2026-02-31", "2026-03-01"), ToolMath.dateDiff("2026-02-31", "2026-03-01"))
    }

    @Test fun tip_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.tipSplit(850.0, 10.0, 4.0), ToolMath.tipSplit(850.0, 10.0, 4.0))
        assertMatchesRef(OriginalToolReference.tipSplit(0.0, 10.0, 4.0), ToolMath.tipSplit(0.0, 10.0, 4.0))
        assertMatchesRef(OriginalToolReference.tipSplit(500.0, 0.0, 0.0), ToolMath.tipSplit(500.0, 0.0, 0.0))
    }

    @Test fun profitMargin_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.profitMargin(500.0, 650.0), ToolMath.profitMargin(500.0, 650.0))
        assertMatchesRef(OriginalToolReference.profitMargin(0.0, 100.0), ToolMath.profitMargin(0.0, 100.0))
        assertMatchesRef(OriginalToolReference.profitMargin(500.0, 300.0), ToolMath.profitMargin(500.0, 300.0))
    }

    @Test fun unitPrice_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.unitPrice(240.0, 1.5), ToolMath.unitPrice(240.0, 1.5))
        assertMatchesRef(OriginalToolReference.unitPrice(0.0, 2.0), ToolMath.unitPrice(0.0, 2.0))
        assertMatchesRef(OriginalToolReference.unitPrice(100.0, 0.0), ToolMath.unitPrice(100.0, 0.0))
    }

    @Test fun salary_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.salary(500.0, 26.0), ToolMath.salary(500.0, 26.0))
        assertMatchesRef(OriginalToolReference.salary(0.0, 26.0), ToolMath.salary(0.0, 26.0))
        assertMatchesRef(OriginalToolReference.salary(1200.0, 0.0), ToolMath.salary(1200.0, 0.0))
    }

    @Test fun fuelCost_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.fuelCost(120.0, 18.0, 105.0), ToolMath.fuelCost(120.0, 18.0, 105.0))
        assertMatchesRef(OriginalToolReference.fuelCost(0.0, 18.0, 105.0), ToolMath.fuelCost(0.0, 18.0, 105.0))
        assertMatchesRef(OriginalToolReference.fuelCost(100.0, 0.0, 100.0), ToolMath.fuelCost(100.0, 0.0, 100.0))
    }

    @Test fun bmi_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.bmi(70.0, 172.0), ToolMath.bmi(70.0, 172.0))
        assertMatchesRef(OriginalToolReference.bmi(0.0, 172.0), ToolMath.bmi(0.0, 172.0))
        assertMatchesRef(OriginalToolReference.bmi(95.0, 0.0), ToolMath.bmi(95.0, 0.0))
    }

    @Test fun sip_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.sip(5000.0, 12.0, 10.0), ToolMath.sip(5000.0, 12.0, 10.0))
        assertMatchesRef(OriginalToolReference.sip(1000.0, 0.0, 5.0), ToolMath.sip(1000.0, 0.0, 5.0))
        assertMatchesRef(OriginalToolReference.sip(0.0, 12.0, 0.0), ToolMath.sip(0.0, 12.0, 0.0))
    }

    @Test fun roi_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.roi(10000.0, 13500.0), ToolMath.roi(10000.0, 13500.0))
        assertMatchesRef(OriginalToolReference.roi(0.0, 100.0), ToolMath.roi(0.0, 100.0))
        assertMatchesRef(OriginalToolReference.roi(1000.0, 500.0), ToolMath.roi(1000.0, 500.0))
    }

    @Test fun inflation_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.inflation(100000.0, 6.0, 10.0), ToolMath.inflation(100000.0, 6.0, 10.0))
        assertMatchesRef(OriginalToolReference.inflation(0.0, 6.0, 10.0), ToolMath.inflation(0.0, 6.0, 10.0))
        assertMatchesRef(OriginalToolReference.inflation(50000.0, 0.0, 10.0), ToolMath.inflation(50000.0, 0.0, 10.0))
    }

    @Test fun creditCard_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.creditCardPayoff(50000.0, 36.0, 3000.0), ToolMath.creditCardPayoff(50000.0, 36.0, 3000.0))
        assertMatchesRef(OriginalToolReference.creditCardPayoff(50000.0, 36.0, 1000.0), ToolMath.creditCardPayoff(50000.0, 36.0, 1000.0))
        assertMatchesRef(OriginalToolReference.creditCardPayoff(10000.0, 0.0, 2500.0), ToolMath.creditCardPayoff(10000.0, 0.0, 2500.0))
    }

    @Test fun bmrTdee_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.bmrTdee(70.0, 172.0, 28.0), ToolMath.bmrTdee(70.0, 172.0, 28.0))
        assertMatchesRef(OriginalToolReference.bmrTdee(0.0, 0.0, 0.0), ToolMath.bmrTdee(0.0, 0.0, 0.0))
        assertMatchesRef(OriginalToolReference.bmrTdee(55.0, 160.0, 40.0), ToolMath.bmrTdee(55.0, 160.0, 40.0))
    }

    @Test fun electricity_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.electricity(1500.0, 5.0, 8.0), ToolMath.electricity(1500.0, 5.0, 8.0))
        assertMatchesRef(OriginalToolReference.electricity(0.0, 5.0, 8.0), ToolMath.electricity(0.0, 5.0, 8.0))
        assertMatchesRef(OriginalToolReference.electricity(2000.0, 0.0, 8.0), ToolMath.electricity(2000.0, 0.0, 8.0))
    }

    @Test fun quadratic_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.quadratic(1.0, -5.0, 6.0), ToolMath.quadratic(1.0, -5.0, 6.0))
        assertMatchesRef(OriginalToolReference.quadratic(0.0, -5.0, 6.0), ToolMath.quadratic(0.0, -5.0, 6.0))
        assertMatchesRef(OriginalToolReference.quadratic(1.0, 2.0, 5.0), ToolMath.quadratic(1.0, 2.0, 5.0))
    }

    @Test fun aspectRatio_matchesOriginal() {
        assertMatchesRef(OriginalToolReference.aspectRatio(1920, 1080), ToolMath.aspectRatio(1920, 1080))
        assertMatchesRef(OriginalToolReference.aspectRatio(0, 0), ToolMath.aspectRatio(0, 0))
        assertMatchesRef(OriginalToolReference.aspectRatio(1080, 1920), ToolMath.aspectRatio(1080, 1920))
    }

    @Test fun addHistoryRow_targetsSessionByIdAndFallsBackToFirst() {
        val s1 = `in`.bluetext.dualcalculator.model.CalculatorSession(id = "s1", name = "Calc 1")
        val s2 = `in`.bluetext.dualcalculator.model.CalculatorSession(id = "s2", name = "Calc 2")
        val state = `in`.bluetext.dualcalculator.model.AppState(
            sessions = mutableListOf(s1, s2),
            isDualMode = false,
            primarySessionId = "s1",
            secondarySessionId = "s2",
            variables = linkedMapOf()
        )

        assertEquals(true, ToolMath.addHistoryRow(state, "s2", "GST", "1180"))
        assertEquals(0, s1.rows.size)
        assertEquals(1, s2.rows.size)
        assertEquals("1180", s2.rows[0].result)

        assertEquals(true, ToolMath.addHistoryRow(state, "missing", "EMI", "8768"))
        assertEquals(1, s1.rows.size)
        assertEquals("8768", s1.rows[0].result)
    }
}
