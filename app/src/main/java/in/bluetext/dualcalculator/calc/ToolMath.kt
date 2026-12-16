package `in`.bluetext.dualcalculator.calc

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class ToolTemplate {
    FINANCE, CONVERTER, HEALTH, MATH
}

data class ToolOutput(
    val heroValue: String,
    val heroLabel: String,
    val emoji: String,
    val breakdown: List<Pair<String, String>>,
    val insertValue: String,
    val historyExpr: String
)

object ToolMath {

    fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "—"
        val df = DecimalFormat("#,##0.##")
        return df.format(v)
    }

    fun fmtRaw(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return ""
        val rounded = (v * 100.0).roundToInt() / 100.0
        return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
    }

    fun gst(amount: Double, rate: Double): ToolOutput {
        val addTax = amount * (rate / 100.0)
        val addTotal = amount + addTax
        val base = if (1 + rate / 100.0 != 0.0) amount / (1 + rate / 100.0) else 0.0
        val exclTax = amount - base
        return ToolOutput(
            heroValue = fmt(addTotal),
            heroLabel = "Total (+${fmt(rate)}% GST)",
            emoji = "🧾",
            breakdown = listOf(
                "GST Added" to fmt(addTax),
                "Pre-tax Base (excl. GST)" to fmt(base),
                "Included GST" to fmt(exclTax)
            ),
            insertValue = fmtRaw(addTotal),
            historyExpr = "GST(${fmtRaw(amount)}, ${fmtRaw(rate)}%)"
        )
    }

    fun emi(principal: Double, annualRate: Double, months: Int): ToolOutput {
        val n = months.coerceAtLeast(1)
        val r = annualRate / 12.0 / 100.0
        val emiVal = if (r == 0.0) {
            principal / n
        } else {
            val f = (1 + r).pow(n)
            principal * r * f / (f - 1)
        }
        val total = emiVal * n
        val interest = total - principal
        return ToolOutput(
            heroValue = fmt(emiVal),
            heroLabel = "Monthly EMI ($n mo)",
            emoji = "🏦",
            breakdown = listOf(
                "Total Interest" to fmt(interest),
                "Total Payment" to fmt(total),
                "Principal" to fmt(principal)
            ),
            insertValue = fmtRaw(emiVal),
            historyExpr = "EMI(${fmtRaw(principal)}, ${fmtRaw(annualRate)}%, $n)"
        )
    }

    fun mortgage(price: Double, downPayment: Double, annualRate: Double, years: Int): ToolOutput {
        val loan = (price - downPayment).coerceAtLeast(0.0)
        val n = (years * 12).coerceAtLeast(1)
        val r = annualRate / 12.0 / 100.0
        val emiVal = if (r == 0.0) loan / n else {
            val f = (1 + r).pow(n)
            loan * r * f / (f - 1)
        }
        val total = emiVal * n
        return ToolOutput(
            heroValue = fmt(emiVal),
            heroLabel = "Monthly Payment (${years}y)",
            emoji = "🏠",
            breakdown = listOf(
                "Loan Amount" to fmt(loan),
                "Total Interest" to fmt(total - loan),
                "Total Payment" to fmt(total)
            ),
            insertValue = fmtRaw(emiVal),
            historyExpr = "Mortgage(${fmtRaw(loan)}, ${fmtRaw(annualRate)}%, ${years}y)"
        )
    }

    fun interest(principal: Double, annualRate: Double, years: Double): ToolOutput {
        val simple = principal * annualRate * years / 100.0
        val compound = principal * (1 + annualRate / 100.0).pow(years) - principal
        val totalCompound = principal + compound
        return ToolOutput(
            heroValue = fmt(totalCompound),
            heroLabel = "Compound Total (${fmt(years)}y)",
            emoji = "📈",
            breakdown = listOf(
                "Compound Interest" to fmt(compound),
                "Simple Interest" to fmt(simple),
                "Simple Total" to fmt(principal + simple)
            ),
            insertValue = fmtRaw(totalCompound),
            historyExpr = "Interest(${fmtRaw(principal)}, ${fmtRaw(annualRate)}%, ${fmtRaw(years)}y)"
        )
    }

    fun discount(price: Double, discountPct: Double): ToolOutput {
        val saved = price * (discountPct / 100.0)
        val finalPrice = price - saved
        return ToolOutput(
            heroValue = fmt(finalPrice),
            heroLabel = "Final Price (${fmt(discountPct)}% off)",
            emoji = "🏷️",
            breakdown = listOf(
                "You Save" to fmt(saved),
                "Original Price" to fmt(price)
            ),
            insertValue = fmtRaw(finalPrice),
            historyExpr = "Discount(${fmtRaw(price)}, ${fmtRaw(discountPct)}%)"
        )
    }

    fun profitMargin(cost: Double, selling: Double): ToolOutput {
        val profit = selling - cost
        val margin = if (selling != 0.0) (profit / selling) * 100.0 else 0.0
        val markup = if (cost != 0.0) (profit / cost) * 100.0 else 0.0
        return ToolOutput(
            heroValue = fmt(profit),
            heroLabel = if (profit >= 0) "Net Profit" else "Net Loss",
            emoji = if (profit >= 0) "💰" else "📉",
            breakdown = listOf(
                "Profit Margin" to "${fmt(margin)}%",
                "Markup" to "${fmt(markup)}%"
            ),
            insertValue = fmtRaw(profit),
            historyExpr = "Profit(${fmtRaw(selling)} - ${fmtRaw(cost)})"
        )
    }

    fun unitPrice(totalPrice: Double, quantity: Double): ToolOutput {
        val perUnit = if (quantity > 0) totalPrice / quantity else 0.0
        return ToolOutput(
            heroValue = fmt(perUnit),
            heroLabel = "Price per Unit",
            emoji = "🛒",
            breakdown = listOf(
                "Total Price" to fmt(totalPrice),
                "Quantity" to fmt(quantity)
            ),
            insertValue = fmtRaw(perUnit),
            historyExpr = "UnitPrice(${fmtRaw(totalPrice)} / ${fmtRaw(quantity)})"
        )
    }

    fun salary(monthlySalary: Double, workDays: Double): ToolOutput {
        val d = workDays.coerceAtLeast(1.0)
        val daily = monthlySalary / d
        val hourly = daily / 8.0
        val annual = monthlySalary * 12.0
        return ToolOutput(
            heroValue = fmt(daily),
            heroLabel = "Daily Pay (${d.toInt()}d/mo)",
            emoji = "💼",
            breakdown = listOf(
                "Hourly (8h/day)" to fmt(hourly),
                "Annual Salary" to fmt(annual)
            ),
            insertValue = fmtRaw(daily),
            historyExpr = "Salary(${fmtRaw(monthlySalary)}/mo)"
        )
    }

    fun sip(monthlyInvestment: Double, annualReturn: Double, years: Int): ToolOutput {
        val n = (years * 12).coerceAtLeast(1)
        val i = annualReturn / 12.0 / 100.0
        val fv = if (i == 0.0) {
            monthlyInvestment * n
        } else {
            monthlyInvestment * (((1 + i).pow(n) - 1) / i) * (1 + i)
        }
        val invested = monthlyInvestment * n
        val gains = fv - invested
        return ToolOutput(
            heroValue = fmt(fv),
            heroLabel = "Future Value (${years}y)",
            emoji = "📊",
            breakdown = listOf(
                "Total Invested" to fmt(invested),
                "Est. Gains" to fmt(gains)
            ),
            insertValue = fmtRaw(fv),
            historyExpr = "SIP(${fmtRaw(monthlyInvestment)}, ${fmtRaw(annualReturn)}%, ${years}y)"
        )
    }

    fun roi(invested: Double, returned: Double): ToolOutput {
        val profit = returned - invested
        val roiPct = if (invested != 0.0) (profit / invested) * 100.0 else 0.0
        return ToolOutput(
            heroValue = "${fmt(roiPct)}%",
            heroLabel = "Return on Investment",
            emoji = if (roiPct >= 0) "💹" else "📉",
            breakdown = listOf(
                "Net Gain / Loss" to fmt(profit),
                "Invested" to fmt(invested),
                "Returned" to fmt(returned)
            ),
            insertValue = fmtRaw(roiPct),
            historyExpr = "ROI(${fmtRaw(invested)} → ${fmtRaw(returned)})"
        )
    }

    fun inflation(amount: Double, annualInflation: Double, years: Int): ToolOutput {
        val futureCost = amount * (1 + annualInflation / 100.0).pow(years)
        val purchasingPower = if ((1 + annualInflation / 100.0).pow(years) != 0.0) {
            amount / (1 + annualInflation / 100.0).pow(years)
        } else 0.0
        return ToolOutput(
            heroValue = fmt(futureCost),
            heroLabel = "Future Cost (${years}y)",
            emoji = "🎈",
            breakdown = listOf(
                "Purchasing Power" to fmt(purchasingPower),
                "Inflation Rate" to "${fmt(annualInflation)}%"
            ),
            insertValue = fmtRaw(futureCost),
            historyExpr = "Inflation(${fmtRaw(amount)}, ${fmtRaw(annualInflation)}%, ${years}y)"
        )
    }

    fun creditCardPayoff(balance: Double, apr: Double, monthlyPayment: Double): ToolOutput {
        val r = apr / 12.0 / 100.0
        if (monthlyPayment <= balance * r && r > 0) {
            return ToolOutput(
                heroValue = "∞",
                heroLabel = "Payment too low to cover interest",
                emoji = "⚠️",
                breakdown = listOf("Min Monthly Interest" to fmt(balance * r)),
                insertValue = "",
                historyExpr = "CCPayoff(low)"
            )
        }
        val months = if (r == 0.0) {
            if (monthlyPayment > 0) balance / monthlyPayment else 0.0
        } else {
            -ln(1 - (balance * r) / monthlyPayment) / ln(1 + r)
        }
        val totalPaid = months * monthlyPayment
        return ToolOutput(
            heroValue = "${fmt(months)} mo",
            heroLabel = "Months to Pay Off",
            emoji = "💳",
            breakdown = listOf(
                "Total Paid" to fmt(totalPaid),
                "Total Interest" to fmt(totalPaid - balance)
            ),
            insertValue = fmtRaw(months),
            historyExpr = "CCPayoff(${fmtRaw(balance)}, ${fmtRaw(apr)}%)"
        )
    }

    fun currency(amount: Double, rate: Double, pairLabel: String): ToolOutput {
        val converted = amount * rate
        return ToolOutput(
            heroValue = fmt(converted),
            heroLabel = pairLabel,
            emoji = "💱",
            breakdown = listOf(
                "Input Amount" to fmt(amount),
                "Exchange Rate" to fmt(rate)
            ),
            insertValue = fmtRaw(converted),
            historyExpr = "FX(${fmtRaw(amount)} × ${fmtRaw(rate)})"
        )
    }

    fun unitConvert(value: Double, factor: Double, label: String): ToolOutput {
        val converted = value * factor
        return ToolOutput(
            heroValue = fmt(converted),
            heroLabel = label,
            emoji = "📏",
            breakdown = listOf(
                "Input" to fmt(value),
                "Factor" to fmt(factor)
            ),
            insertValue = fmtRaw(converted),
            historyExpr = "Unit(${fmtRaw(value)} × ${fmtRaw(factor)})"
        )
    }

    fun dateDiff(startStr: String, endStr: String): ToolOutput {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        return try {
            val d1 = sdf.parse(startStr.trim())!!
            val d2 = sdf.parse(endStr.trim())!!
            val diffDays = abs((d2.time - d1.time) / 86_400_000L)
            val years = diffDays / 365
            val remDays = diffDays % 365
            ToolOutput(
                heroValue = "$diffDays days",
                heroLabel = "Date Duration",
                emoji = "📅",
                breakdown = listOf(
                    "Approx." to "${years}y ${remDays}d",
                    "Weeks" to fmt(diffDays / 7.0)
                ),
                insertValue = diffDays.toString(),
                historyExpr = "Days($startStr → $endStr)"
            )
        } catch (_: Exception) {
            ToolOutput(
                heroValue = "Invalid Date",
                heroLabel = "Use YYYY-MM-DD",
                emoji = "⚠️",
                breakdown = emptyList(),
                insertValue = "",
                historyExpr = ""
            )
        }
    }

    fun tipSplit(bill: Double, tipPct: Double, people: Int): ToolOutput {
        val n = people.coerceAtLeast(1)
        val tipAmt = bill * (tipPct / 100.0)
        val total = bill + tipAmt
        val perPerson = total / n
        return ToolOutput(
            heroValue = fmt(perPerson),
            heroLabel = "Per Person ($n people)",
            emoji = "🍽️",
            breakdown = listOf(
                "Tip (${fmt(tipPct)}%)" to fmt(tipAmt),
                "Total Bill" to fmt(total)
            ),
            insertValue = fmtRaw(perPerson),
            historyExpr = "Split(${fmtRaw(total)} / $n)"
        )
    }

    fun fuelCost(distanceKm: Double, mileageKmL: Double, fuelPrice: Double): ToolOutput {
        val m = mileageKmL.coerceAtLeast(0.1)
        val liters = distanceKm / m
        val cost = liters * fuelPrice
        return ToolOutput(
            heroValue = fmt(cost),
            heroLabel = "Total Fuel Cost",
            emoji = "⛽",
            breakdown = listOf(
                "Fuel Needed" to "${fmt(liters)} L",
                "Distance" to "${fmt(distanceKm)} km"
            ),
            insertValue = fmtRaw(cost),
            historyExpr = "Fuel(${fmtRaw(distanceKm)}km)"
        )
    }

    fun electricity(watts: Double, hoursPerDay: Double, tariff: Double): ToolOutput {
        val dailyKwh = (watts * hoursPerDay) / 1000.0
        val monthlyKwh = dailyKwh * 30.0
        val monthlyCost = monthlyKwh * tariff
        return ToolOutput(
            heroValue = fmt(monthlyCost),
            heroLabel = "Est. Monthly Bill (30d)",
            emoji = "⚡",
            breakdown = listOf(
                "Daily Usage" to "${fmt(dailyKwh)} kWh",
                "Monthly Usage" to "${fmt(monthlyKwh)} kWh"
            ),
            insertValue = fmtRaw(monthlyCost),
            historyExpr = "Power(${fmtRaw(watts)}W × ${fmtRaw(hoursPerDay)}h)"
        )
    }

    fun bmi(weightKg: Double, heightCm: Double): ToolOutput {
        val hM = (heightCm / 100.0).coerceAtLeast(0.1)
        val bmiVal = weightKg / (hM * hM)
        val (status, emoji) = when {
            bmiVal < 18.5 -> "Underweight" to "🔵"
            bmiVal < 25.0 -> "Healthy" to "🟢"
            bmiVal < 30.0 -> "Overweight" to "🟠"
            else -> "Obese" to "🔴"
        }
        return ToolOutput(
            heroValue = fmt(bmiVal),
            heroLabel = status,
            emoji = emoji,
            breakdown = listOf(
                "Weight" to "${fmt(weightKg)} kg",
                "Height" to "${fmt(heightCm)} cm"
            ),
            insertValue = fmtRaw(bmiVal),
            historyExpr = "BMI(${fmtRaw(weightKg)}kg, ${fmtRaw(heightCm)}cm)"
        )
    }

    fun bmrTdee(weightKg: Double, heightCm: Double, age: Int): ToolOutput {
        val bmr = (10 * weightKg) + (6.25 * heightCm) - (5 * age) + 5
        val tdee = bmr * 1.55
        return ToolOutput(
            heroValue = "${fmt(tdee)} kcal",
            heroLabel = "TDEE (Moderate 1.55×)",
            emoji = "🔥",
            breakdown = listOf(
                "BMR (Resting)" to "${fmt(bmr)} kcal",
                "Weight Loss (-500)" to "${fmt((tdee - 500).coerceAtLeast(0.0))} kcal"
            ),
            insertValue = fmtRaw(tdee),
            historyExpr = "TDEE(${fmtRaw(weightKg)}kg, ${age}y)"
        )
    }

    fun quadratic(a: Double, b: Double, c: Double): ToolOutput {
        if (a == 0.0) {
            return ToolOutput(
                heroValue = "a ≠ 0",
                heroLabel = "Not a quadratic equation",
                emoji = "⚠️",
                breakdown = emptyList(),
                insertValue = "",
                historyExpr = ""
            )
        }
        val d = b * b - 4 * a * c
        return when {
            d > 0 -> {
                val x1 = (-b + sqrt(d)) / (2 * a)
                val x2 = (-b - sqrt(d)) / (2 * a)
                ToolOutput(
                    heroValue = "x₁=${fmt(x1)}, x₂=${fmt(x2)}",
                    heroLabel = "Two Real Roots (Δ=${fmt(d)})",
                    emoji = "📐",
                    breakdown = listOf("x₁" to fmt(x1), "x₂" to fmt(x2)),
                    insertValue = fmtRaw(x1),
                    historyExpr = "Quad(${fmtRaw(a)},${fmtRaw(b)},${fmtRaw(c)})"
                )
            }
            d == 0.0 -> {
                val x = -b / (2 * a)
                ToolOutput(
                    heroValue = "x = ${fmt(x)}",
                    heroLabel = "One Real Root (Δ=0)",
                    emoji = "📐",
                    breakdown = listOf("x" to fmt(x)),
                    insertValue = fmtRaw(x),
                    historyExpr = "Quad(${fmtRaw(a)},${fmtRaw(b)},${fmtRaw(c)})"
                )
            }
            else -> {
                val real = -b / (2 * a)
                val imag = sqrt(-d) / (2 * a)
                ToolOutput(
                    heroValue = "${fmt(real)} ± ${fmt(imag)}i",
                    heroLabel = "Complex Roots (Δ=${fmt(d)})",
                    emoji = "📐",
                    breakdown = listOf("Real" to fmt(real), "Imaginary" to "±${fmt(imag)}i"),
                    insertValue = fmtRaw(real),
                    historyExpr = "Quad(${fmtRaw(a)},${fmtRaw(b)},${fmtRaw(c)})"
                )
            }
        }
    }

    fun aspectRatio(width: Int, height: Int): ToolOutput {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
        val g = gcd(w, h)
        val rw = w / g
        val rh = h / g
        return ToolOutput(
            heroValue = "$rw : $rh",
            heroLabel = "Simplified Aspect Ratio",
            emoji = "🖥️",
            breakdown = listOf(
                "Original" to "${w} × ${h}",
                "Decimal" to fmt(w.toDouble() / h.toDouble())
            ),
            insertValue = fmtRaw(w.toDouble() / h.toDouble()),
            historyExpr = "Ratio(${w}×${h})"
        )
    }
}
