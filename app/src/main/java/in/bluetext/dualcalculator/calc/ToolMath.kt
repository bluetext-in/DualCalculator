package `in`.bluetext.dualcalculator.calc

import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculationRow
import java.math.BigDecimal

enum class ToolTemplate {
    FINANCE, CONVERTER, HEALTH, MATH
}

data class ToolOutput(
    val heroText: String,
    val detailText: String,
    val emoji: String,
    val breakdown: List<Pair<String, String>>,
    val insertValue: String,
    val historyExpr: String
)

object ToolMath {

    val CURRENCY_RATES = linkedMapOf(
        "USD" to 84.5, "EUR" to 91.2, "GBP" to 107.0, "AED" to 23.0, "INR" to 1.0
    )

    val UNIT_LIST = listOf(
        "kg → lb (×2.20462)" to 2.20462,
        "lb → kg (×0.45359)" to 0.453592,
        "m → ft (×3.28084)" to 3.28084,
        "ft → m (×0.3048)" to 0.3048,
        "L → mL (×1000)" to 1000.0,
        "sqft → sqm (×0.0929)" to 0.092903
    )

    fun addHistoryRow(state: AppState, targetSessionId: String?, expr: String, result: String): Boolean {
        val target = state.sessions.firstOrNull { it.id == targetSessionId }
            ?: state.sessions.firstOrNull()
            ?: return false
        target.rows.add(CalculationRow(expr, result))
        return true
    }

    fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return ""
        return ExpressionEvaluator.formatDecimal(BigDecimal.valueOf(v))
    }

    fun gst(amt: Double, rate: Double): ToolOutput = ToolMathFinance.gst(amt, rate)
    fun emi(p: Double, annualRate: Double, months: Double): ToolOutput = ToolMathFinance.emi(p, annualRate, months)
    fun mortgage(price: Double, down: Double, annualRate: Double, years: Double): ToolOutput = ToolMathFinance.mortgage(price, down, annualRate, years)
    fun interest(p: Double, annualRate: Double, t: Double): ToolOutput = ToolMathFinance.interest(p, annualRate, t)
    fun discount(price: Double, disc: Double): ToolOutput = ToolMathFinance.discount(price, disc)
    fun profitMargin(c: Double, s: Double): ToolOutput = ToolMathFinance.profitMargin(c, s)
    fun sip(p: Double, annualReturn: Double, years: Double): ToolOutput = ToolMathFinance.sip(p, annualReturn, years)
    fun roi(c: Double, v: Double): ToolOutput = ToolMathFinance.roi(c, v)
    fun inflation(a: Double, rate: Double, y: Double): ToolOutput = ToolMathFinance.inflation(a, rate, y)
    fun creditCardPayoff(b: Double, annualApr: Double, m: Double): ToolOutput = ToolMathFinance.creditCardPayoff(b, annualApr, m)

    fun currency(amt: Double, from: String, to: String): ToolOutput = ToolMathConverters.currency(amt, from, to)
    fun unitConvert(v: Double, index: Int): ToolOutput = ToolMathConverters.unitConvert(v, index)
    fun todayUtc(): String = ToolMathConverters.todayUtc()
    fun dateDiff(startStr: String, endStr: String): ToolOutput = ToolMathConverters.dateDiff(startStr, endStr)
    fun tipSplit(bill: Double, tip: Double, people: Double): ToolOutput = ToolMathConverters.tipSplit(bill, tip, people)
    fun unitPrice(p: Double, qty: Double): ToolOutput = ToolMathConverters.unitPrice(p, qty)
    fun salary(r: Double, c: Double): ToolOutput = ToolMathConverters.salary(r, c)
    fun fuelCost(d: Double, mileage: Double, f: Double): ToolOutput = ToolMathConverters.fuelCost(d, mileage, f)
    fun bmi(w: Double, heightCm: Double): ToolOutput = ToolMathConverters.bmi(w, heightCm)
    fun bmrTdee(w: Double, h: Double, age: Double): ToolOutput = ToolMathConverters.bmrTdee(w, h, age)
    fun electricity(w: Double, h: Double, r: Double): ToolOutput = ToolMathConverters.electricity(w, h, r)
    fun quadratic(a: Double, b: Double, c: Double): ToolOutput = ToolMathConverters.quadratic(a, b, c)
    fun aspectRatio(width: Int, height: Int): ToolOutput = ToolMathConverters.aspectRatio(width, height)
}
