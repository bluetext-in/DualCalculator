package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ToolMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolMathTest {

    @Test fun gst_default() {
        val out = ToolMath.gst(1000.0, 18.0)
        assertEquals("1180", out.insertValue)
        assertTrue(out.detailText.contains("Excl. GST from 1000:"))
    }

    @Test fun emi_default() {
        val out = ToolMath.emi(100000.0, 9.5, 12.0)
        assertEquals("8768.3511773999", out.insertValue)
        assertTrue(out.detailText.contains("Total Interest:"))
    }

    @Test fun mortgage_default() {
        val out = ToolMath.mortgage(5000000.0, 1000000.0, 8.5, 20.0)
        assertEquals(34712.93, out.insertValue.toDouble(), 0.05)
        assertTrue(out.detailText.contains("Loan: 4000000"))
    }

    @Test fun interest_default() {
        val out = ToolMath.interest(50000.0, 7.5, 3.0)
        assertEquals("62114.84375", out.insertValue)
        assertTrue(out.detailText.contains("Simple Int: 11250"))
    }

    @Test fun discount_default() {
        val out = ToolMath.discount(1200.0, 15.0)
        assertEquals("1020", out.insertValue)
        assertEquals("You save: 180", out.detailText)
    }

    @Test fun currency_default() {
        val out = ToolMath.currency(100.0, "USD", "INR")
        assertEquals("8450", out.insertValue)
        assertEquals("Offline reference rate: 1 USD ≈ 84.5 INR", out.detailText)
    }

    @Test fun unit_default() {
        val out = ToolMath.unitConvert(10.0, 0)
        assertEquals("22.0462", out.insertValue)
        assertEquals("kg → lb (×2.20462)", out.detailText)
    }

    @Test fun dateAge_default() {
        val out = ToolMath.dateDiff("2026-01-01", "2026-01-15")
        assertEquals("14", out.insertValue)
        assertTrue(out.detailText.contains("2 weeks · ~"))
        assertTrue(out.detailText.contains("months"))
    }

    @Test fun tip_default() {
        val out = ToolMath.tipSplit(850.0, 10.0, 4.0)
        assertEquals("233.75", out.insertValue)
        assertEquals("Grand Total: 935 (Tip 85)", out.detailText)
    }

    @Test fun profitMargin_default() {
        val out = ToolMath.profitMargin(500.0, 650.0)
        assertEquals("150", out.insertValue)
        assertEquals("Markup: 30%  |  Margin: 23.0769230769%", out.detailText)
    }

    @Test fun unitPrice_default() {
        val out = ToolMath.unitPrice(240.0, 1.5)
        assertEquals("160", out.insertValue)
        assertEquals("240 ÷ 1.5", out.detailText)
    }

    @Test fun salary_default() {
        val out = ToolMath.salary(500.0, 26.0)
        assertEquals("13000", out.insertValue)
        assertEquals("500 × 26", out.detailText)
    }

    @Test fun fuelCost_default() {
        val out = ToolMath.fuelCost(120.0, 18.0, 105.0)
        assertEquals("700", out.insertValue)
        assertTrue(out.detailText.startsWith("Fuel needed:"))
    }

    @Test fun bmi_default() {
        val out = ToolMath.bmi(70.0, 172.0)
        assertEquals("23.6614386155", out.insertValue)
        assertTrue(out.heroText.contains("(Normal)"))
        assertEquals("Normal range: 18.5 – 24.9", out.detailText)
    }

    @Test fun sip_default() {
        val out = ToolMath.sip(5000.0, 12.0, 10.0)
        assertTrue(out.insertValue.startsWith("1161695.38"))
        assertTrue(out.detailText.contains("Invested: 600000"))
    }

    @Test fun roi_default() {
        val out = ToolMath.roi(10000.0, 13500.0)
        assertEquals("35", out.insertValue)
        assertEquals("Net Profit: 3500", out.detailText)
    }

    @Test fun inflation_default() {
        val out = ToolMath.inflation(100000.0, 6.0, 10.0)
        assertEquals("179084.7696542855", out.insertValue)
        assertEquals("Equivalent to 100000 today", out.detailText)
    }

    @Test fun creditCard_default() {
        val out = ToolMath.creditCardPayoff(50000.0, 36.0, 3000.0)
        assertEquals("24", out.insertValue)
        assertTrue(out.detailText.startsWith("Total Paid:"))
    }

    @Test fun bmrTdee_default() {
        val out = ToolMath.bmrTdee(70.0, 172.0, 28.0)
        assertEquals("2542", out.insertValue)
        assertEquals("BMR (resting): 1640 kcal/day", out.detailText)
    }

    @Test fun electricity_default() {
        val out = ToolMath.electricity(1500.0, 5.0, 8.0)
        assertEquals("1800", out.insertValue)
        assertEquals("225 kWh / month", out.detailText)
    }

    @Test fun quadratic_default() {
        val out = ToolMath.quadratic(1.0, -5.0, 6.0)
        assertEquals("3", out.insertValue)
        assertEquals("x₁ = 3, x₂ = 2", out.heroText)
        assertEquals("Discriminant: 1", out.detailText)
    }

    @Test fun aspectRatio_default() {
        val out = ToolMath.aspectRatio(1920, 1080)
        assertEquals("16:9", out.insertValue)
        assertEquals("1920×1080 (GCD 120)", out.detailText)
    }
}
