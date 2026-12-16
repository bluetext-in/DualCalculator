package `in`.bluetext.dualcalculator.calc

import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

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

    fun addHistoryRow(
        state: `in`.bluetext.dualcalculator.model.AppState,
        targetSessionId: String?,
        expr: String,
        result: String
    ): Boolean {
        val target = state.sessions.firstOrNull { it.id == targetSessionId }
            ?: state.sessions.firstOrNull()
            ?: return false
        target.rows.add(`in`.bluetext.dualcalculator.model.CalculationRow(expr, result))
        return true
    }

    fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return ""
        return ExpressionEvaluator.formatDecimal(BigDecimal.valueOf(v))
    }

    fun gst(amt: Double, rate: Double): ToolOutput {
        val gst = amt * rate / 100.0
        val total = amt + gst
        val excl = if (rate > -100) amt / (1.0 + rate / 100.0) else 0.0
        val iv = fmt(total)
        return ToolOutput(
            heroText = "Total (Incl. GST): $iv",
            detailText = "GST: ${fmt(gst)}  |  Excl. GST from ${fmt(amt)}: ${fmt(excl)}",
            emoji = "🧾",
            breakdown = listOf(
                "GST" to fmt(gst),
                "Excl. GST from ${fmt(amt)}" to fmt(excl)
            ),
            insertValue = iv,
            historyExpr = "🧾 GST, Tax & Margin"
        )
    }

    fun emi(p: Double, annualRate: Double, months: Double): ToolOutput {
        val r = annualRate / 1200.0
        val n = months.coerceAtLeast(1.0)
        val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val total = emi * n
        val iv = fmt(emi)
        return ToolOutput(
            heroText = "Monthly EMI: $iv",
            detailText = "Total Interest: ${fmt(total - p)}  |  Total Payment: ${fmt(total)}",
            emoji = "🏦",
            breakdown = listOf(
                "Total Interest" to fmt(total - p),
                "Total Payment" to fmt(total)
            ),
            insertValue = iv,
            historyExpr = "🏦 Loan & EMI"
        )
    }

    fun mortgage(price: Double, down: Double, annualRate: Double, years: Double): ToolOutput {
        val p = (price - down).coerceAtLeast(0.0)
        val r = annualRate / 1200.0
        val n = (years * 12.0).coerceAtLeast(1.0)
        val pay = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val iv = fmt(pay)
        return ToolOutput(
            heroText = "Monthly Payment: $iv",
            detailText = "Loan: ${fmt(p)}  |  Total Interest: ${fmt(pay * n - p)}",
            emoji = "🏠",
            breakdown = listOf(
                "Loan" to fmt(p),
                "Total Interest" to fmt(pay * n - p)
            ),
            insertValue = iv,
            historyExpr = "🏠 Mortgage"
        )
    }

    fun interest(p: Double, annualRate: Double, t: Double): ToolOutput {
        val r = annualRate / 100.0
        val si = p * r * t
        val ci = p * (1 + r).pow(t) - p
        val iv = fmt(p + ci)
        return ToolOutput(
            heroText = "Compound Total: $iv",
            detailText = "Compound Int: ${fmt(ci)}  |  Simple Int: ${fmt(si)} (Total ${fmt(p + si)})",
            emoji = "📈",
            breakdown = listOf(
                "Compound Int" to fmt(ci),
                "Simple Int" to "${fmt(si)} (Total ${fmt(p + si)})"
            ),
            insertValue = iv,
            historyExpr = "📈 Simple & Compound Interest"
        )
    }

    fun discount(price: Double, disc: Double): ToolOutput {
        val saved = price * disc / 100.0
        val finalPrice = price - saved
        val iv = fmt(finalPrice)
        return ToolOutput(
            heroText = "Final Price: $iv",
            detailText = "You save: ${fmt(saved)}",
            emoji = "🏷️",
            breakdown = listOf("You save" to fmt(saved)),
            insertValue = iv,
            historyExpr = "🏷️ Discount & Percentage"
        )
    }

    val CURRENCY_RATES = linkedMapOf(
        "USD" to 84.5, "EUR" to 91.2, "GBP" to 107.0, "AED" to 23.0, "INR" to 1.0
    )

    fun currency(amt: Double, from: String, to: String): ToolOutput {
        val fromRate = CURRENCY_RATES[from] ?: 1.0
        val toRate = CURRENCY_RATES[to] ?: 1.0
        val res = amt * fromRate / toRate
        val iv = fmt(res)
        val unitRate = fmt(fromRate / toRate)
        return ToolOutput(
            heroText = "$iv $to",
            detailText = "Offline reference rate: 1 $from ≈ $unitRate $to",
            emoji = "💱",
            breakdown = listOf("Offline reference rate" to "1 $from ≈ $unitRate $to"),
            insertValue = iv,
            historyExpr = "💱 Currency Converter"
        )
    }

    val UNIT_LIST = listOf(
        "kg → lb (×2.20462)" to 2.20462,
        "lb → kg (×0.45359)" to 0.453592,
        "m → ft (×3.28084)" to 3.28084,
        "ft → m (×0.3048)" to 0.3048,
        "L → mL (×1000)" to 1000.0,
        "sqft → sqm (×0.0929)" to 0.092903
    )

    fun unitConvert(v: Double, index: Int): ToolOutput {
        val (label, factor) = UNIT_LIST.getOrElse(index) { UNIT_LIST[0] }
        val iv = fmt(v * factor)
        return ToolOutput(
            heroText = "Result: $iv",
            detailText = label,
            emoji = "📏",
            breakdown = listOf("Conversion" to label),
            insertValue = iv,
            historyExpr = "📏 Unit Converter"
        )
    }

    fun todayUtc(): String {
        val fmtDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmtDate.format(Date())
    }

    fun dateDiff(startStr: String, endStr: String): ToolOutput {
        val fmtDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return try {
            val d1 = fmtDate.parse(startStr.trim())
            val d2 = fmtDate.parse(endStr.trim())
            if (d1 != null && d2 != null) {
                val days = abs((d2.time - d1.time) / (1000L * 60 * 60 * 24))
                val iv = days.toString()
                val detail = "${days / 7} weeks · ~${fmt(days / 30.4375)} months"
                ToolOutput(
                    heroText = "$days days",
                    detailText = detail,
                    emoji = "📅",
                    breakdown = listOf(
                        "Weeks" to "${days / 7}",
                        "Approx. months" to "~${fmt(days / 30.4375)}"
                    ),
                    insertValue = iv,
                    historyExpr = "📅 Date & Age"
                )
            } else {
                ToolOutput("Invalid date", "", "⚠️", emptyList(), "", "")
            }
        } catch (_: Exception) {
            ToolOutput("Enter valid YYYY-MM-DD", "", "⚠️", emptyList(), "", "")
        }
    }

    fun tipSplit(bill: Double, tip: Double, people: Double): ToolOutput {
        val ppl = people.coerceAtLeast(1.0)
        val total = bill * (1 + tip / 100.0)
        val perPerson = total / ppl
        val iv = fmt(perPerson)
        return ToolOutput(
            heroText = "Per Person: $iv",
            detailText = "Grand Total: ${fmt(total)} (Tip ${fmt(total - bill)})",
            emoji = "🍽️",
            breakdown = listOf(
                "Grand Total" to fmt(total),
                "Tip" to fmt(total - bill)
            ),
            insertValue = iv,
            historyExpr = "🍽️ Tip & Bill Splitter"
        )
    }

    fun profitMargin(c: Double, s: Double): ToolOutput {
        val profit = s - c
        val markup = if (c > 0) profit / c * 100.0 else 0.0
        val margin = if (s > 0) profit / s * 100.0 else 0.0
        val iv = fmt(profit)
        return ToolOutput(
            heroText = "Profit: $iv",
            detailText = "Markup: ${fmt(markup)}%  |  Margin: ${fmt(margin)}%",
            emoji = "💰",
            breakdown = listOf(
                "Markup" to "${fmt(markup)}%",
                "Margin" to "${fmt(margin)}%"
            ),
            insertValue = iv,
            historyExpr = "💰 Profit & Margin"
        )
    }

    fun unitPrice(p: Double, qty: Double): ToolOutput {
        val q = qty.coerceAtLeast(0.0001)
        val perUnit = p / q
        val iv = fmt(perUnit)
        return ToolOutput(
            heroText = "Price per Unit: $iv",
            detailText = "${fmt(p)} ÷ ${fmt(q)}",
            emoji = "🛒",
            breakdown = listOf("Calculation" to "${fmt(p)} ÷ ${fmt(q)}"),
            insertValue = iv,
            historyExpr = "🛒 Unit Price"
        )
    }

    fun salary(r: Double, c: Double): ToolOutput {
        val tot = r * c
        val iv = fmt(tot)
        return ToolOutput(
            heroText = "Total Pay: $iv",
            detailText = "${fmt(r)} × ${fmt(c)}",
            emoji = "💼",
            breakdown = listOf("Calculation" to "${fmt(r)} × ${fmt(c)}"),
            insertValue = iv,
            historyExpr = "💼 Salary & Hourly Pay"
        )
    }

    fun fuelCost(d: Double, mileage: Double, f: Double): ToolOutput {
        val m = mileage.coerceAtLeast(0.1)
        val liters = d / m
        val cost = liters * f
        val iv = fmt(cost)
        return ToolOutput(
            heroText = "Fuel Cost: $iv",
            detailText = "Fuel needed: ${fmt(liters)} L",
            emoji = "⛽",
            breakdown = listOf("Fuel needed" to "${fmt(liters)} L"),
            insertValue = iv,
            historyExpr = "⛽ Fuel Cost"
        )
    }

    fun bmi(w: Double, heightCm: Double): ToolOutput {
        val hM = (heightCm / 100.0).coerceAtLeast(0.5)
        val bmi = w / (hM * hM)
        val cat = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val iv = fmt(bmi)
        return ToolOutput(
            heroText = "BMI: $iv ($cat)",
            detailText = "Normal range: 18.5 – 24.9",
            emoji = "⚖️",
            breakdown = listOf("Category" to cat, "Normal range" to "18.5 – 24.9"),
            insertValue = iv,
            historyExpr = "⚖️ BMI Calculator"
        )
    }

    fun sip(p: Double, annualReturn: Double, years: Double): ToolOutput {
        val i = annualReturn / 1200.0
        val n = (years * 12.0).coerceAtLeast(1.0)
        val fv = if (i == 0.0) p * n else p * (((1 + i).pow(n) - 1) / i) * (1 + i)
        val invested = p * n
        val iv = fmt(fv)
        return ToolOutput(
            heroText = "Future Value: $iv",
            detailText = "Invested: ${fmt(invested)}  |  Gain: ${fmt(fv - invested)}",
            emoji = "📊",
            breakdown = listOf(
                "Invested" to fmt(invested),
                "Gain" to fmt(fv - invested)
            ),
            insertValue = iv,
            historyExpr = "📊 SIP Calculator"
        )
    }

    fun roi(c: Double, v: Double): ToolOutput {
        val roi = if (c != 0.0) (v - c) / c * 100.0 else 0.0
        val iv = fmt(roi)
        return ToolOutput(
            heroText = "ROI: $iv%",
            detailText = "Net Profit: ${fmt(v - c)}",
            emoji = "💹",
            breakdown = listOf("Net Profit" to fmt(v - c)),
            insertValue = iv,
            historyExpr = "💹 ROI Calculator"
        )
    }

    fun inflation(a: Double, rate: Double, y: Double): ToolOutput {
        val r = rate / 100.0
        val fv = a * (1 + r).pow(y)
        val iv = fmt(fv)
        return ToolOutput(
            heroText = "Future Cost: $iv",
            detailText = "Equivalent to ${fmt(a)} today",
            emoji = "🎈",
            breakdown = listOf("Equivalent today" to fmt(a)),
            insertValue = iv,
            historyExpr = "🎈 Inflation Calculator"
        )
    }

    fun creditCardPayoff(b: Double, annualApr: Double, m: Double): ToolOutput {
        val r = annualApr / 1200.0
        return if (m <= b * r) {
            ToolOutput(
                heroText = "Payment too low",
                detailText = "Must exceed monthly interest (${fmt(b * r)})",
                emoji = "💳",
                breakdown = listOf("Monthly interest" to fmt(b * r)),
                insertValue = "",
                historyExpr = ""
            )
        } else {
            val months = if (r == 0.0) b / m else -ln(1 - (b * r) / m) / ln(1 + r)
            val iv = fmt(ceil(months))
            ToolOutput(
                heroText = "$iv months",
                detailText = "Total Paid: ${fmt(months * m)}",
                emoji = "💳",
                breakdown = listOf("Total Paid" to fmt(months * m)),
                insertValue = iv,
                historyExpr = "💳 Credit Card Payoff"
            )
        }
    }

    fun bmrTdee(w: Double, h: Double, age: Double): ToolOutput {
        val bmr = 10 * w + 6.25 * h - 5 * age + 5
        val tdee = bmr * 1.55
        val iv = fmt(tdee)
        return ToolOutput(
            heroText = "TDEE: $iv kcal",
            detailText = "BMR (resting): ${fmt(bmr)} kcal/day",
            emoji = "🔥",
            breakdown = listOf("BMR (resting)" to "${fmt(bmr)} kcal/day"),
            insertValue = iv,
            historyExpr = "🔥 BMR & TDEE"
        )
    }

    fun electricity(w: Double, h: Double, r: Double): ToolOutput {
        val kwhMonth = (w * h / 1000.0) * 30.0
        val cost = kwhMonth * r
        val iv = fmt(cost)
        return ToolOutput(
            heroText = "Monthly Bill: $iv",
            detailText = "${fmt(kwhMonth)} kWh / month",
            emoji = "⚡",
            breakdown = listOf("Usage" to "${fmt(kwhMonth)} kWh / month"),
            insertValue = iv,
            historyExpr = "⚡ Electricity Bill"
        )
    }

    fun quadratic(a: Double, b: Double, c: Double): ToolOutput {
        val d = b * b - 4 * a * c
        return if (a == 0.0 || d < 0) {
            ToolOutput(
                heroText = if (a == 0.0) "a cannot be 0" else "No real roots",
                detailText = "Discriminant: ${fmt(d)}",
                emoji = "📐",
                breakdown = listOf("Discriminant" to fmt(d)),
                insertValue = "",
                historyExpr = ""
            )
        } else {
            val x1 = (-b + sqrt(d)) / (2 * a)
            val x2 = (-b - sqrt(d)) / (2 * a)
            val iv = fmt(x1)
            ToolOutput(
                heroText = "x₁ = ${fmt(x1)}, x₂ = ${fmt(x2)}",
                detailText = "Discriminant: ${fmt(d)}",
                emoji = "📐",
                breakdown = listOf("x₁" to fmt(x1), "x₂" to fmt(x2), "Discriminant" to fmt(d)),
                insertValue = iv,
                historyExpr = "📐 Quadratic Solver"
            )
        }
    }

    fun aspectRatio(width: Int, height: Int): ToolOutput {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        fun gcd(x: Int, y: Int): Int = if (y == 0) x else gcd(y, x % y)
        val g = gcd(w, h)
        val iv = "${w / g}:${h / g}"
        return ToolOutput(
            heroText = "Ratio: $iv",
            detailText = "${w}×${h} (GCD $g)",
            emoji = "🖥️",
            breakdown = listOf("Original" to "${w}×${h}", "GCD" to "$g"),
            insertValue = iv,
            historyExpr = "🖥️ Aspect Ratio"
        )
    }
}
