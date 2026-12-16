package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

object OriginalToolReference {

    private fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return ""
        return ExpressionEvaluator.formatDecimal(BigDecimal.valueOf(v))
    }

    fun gst(amt: Double, rate: Double): Triple<String, String, String> {
        val gst = amt * rate / 100.0
        val total = amt + gst
        val excl = if (rate > -100) amt / (1.0 + rate / 100.0) else 0.0
        val insertValue = fmt(total)
        return Triple(insertValue, "Total (Incl. GST): $insertValue", "GST: ${fmt(gst)}  |  Excl. GST from ${fmt(amt)}: ${fmt(excl)}")
    }

    fun emi(p: Double, annualRate: Double, months: Double): Triple<String, String, String> {
        val r = annualRate / 1200.0
        val n = months.coerceAtLeast(1.0)
        val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val total = emi * n
        val insertValue = fmt(emi)
        return Triple(insertValue, "Monthly EMI: $insertValue", "Total Interest: ${fmt(total - p)}  |  Total Payment: ${fmt(total)}")
    }

    fun mortgage(price: Double, down: Double, annualRate: Double, years: Double): Triple<String, String, String> {
        val p = (price - down).coerceAtLeast(0.0)
        val r = annualRate / 1200.0
        val n = (years * 12.0).coerceAtLeast(1.0)
        val pay = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val insertValue = fmt(pay)
        return Triple(insertValue, "Monthly Payment: $insertValue", "Loan: ${fmt(p)}  |  Total Interest: ${fmt(pay * n - p)}")
    }

    fun interest(p: Double, annualRate: Double, t: Double): Triple<String, String, String> {
        val r = annualRate / 100.0
        val si = p * r * t
        val ci = p * (1 + r).pow(t) - p
        val insertValue = fmt(p + ci)
        return Triple(insertValue, "Compound Total: $insertValue", "Compound Int: ${fmt(ci)}  |  Simple Int: ${fmt(si)} (Total ${fmt(p + si)})")
    }

    fun discount(price: Double, disc: Double): Triple<String, String, String> {
        val saved = price * disc / 100.0
        val finalPrice = price - saved
        val insertValue = fmt(finalPrice)
        return Triple(insertValue, "Final Price: $insertValue", "You save: ${fmt(saved)}")
    }

    fun currency(amt: Double, from: String, to: String): Triple<String, String, String> {
        val ratesToInr = linkedMapOf("USD" to 84.5, "EUR" to 91.2, "GBP" to 107.0, "AED" to 23.0, "INR" to 1.0)
        val res = amt * (ratesToInr[from] ?: 1.0) / (ratesToInr[to] ?: 1.0)
        val insertValue = fmt(res)
        return Triple(insertValue, "$insertValue $to", "Offline reference rate: 1 $from ≈ ${fmt((ratesToInr[from] ?: 1.0) / (ratesToInr[to] ?: 1.0))} $to")
    }

    fun unitConvert(v: Double, index: Int): Triple<String, String, String> {
        val units = listOf(
            "kg → lb (×2.20462)" to 2.20462,
            "lb → kg (×0.45359)" to 0.453592,
            "m → ft (×3.28084)" to 3.28084,
            "ft → m (×0.3048)" to 0.3048,
            "L → mL (×1000)" to 1000.0,
            "sqft → sqm (×0.0929)" to 0.092903
        )
        val factor = units[index].second
        val insertValue = fmt(v * factor)
        return Triple(insertValue, "Result: $insertValue", units[index].first)
    }

    fun dateDiff(fromStr: String, toStr: String): Triple<String, String, String> {
        val fmtDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return try {
            val d1 = fmtDate.parse(fromStr.trim())
            val d2 = fmtDate.parse(toStr.trim())
            if (d1 != null && d2 != null) {
                val days = abs((d2.time - d1.time) / (1000L * 60 * 60 * 24))
                Triple(days.toString(), "$days days", "${days / 7} weeks · ~${fmt(days / 30.4375)} months")
            } else {
                Triple("", "Invalid date", "")
            }
        } catch (_: Exception) {
            Triple("", "Enter valid YYYY-MM-DD", "")
        }
    }

    fun tipSplit(bill: Double, tip: Double, people: Double): Triple<String, String, String> {
        val ppl = people.coerceAtLeast(1.0)
        val total = bill * (1 + tip / 100.0)
        val perPerson = total / ppl
        val iv = fmt(perPerson)
        return Triple(iv, "Per Person: $iv", "Grand Total: ${fmt(total)} (Tip ${fmt(total - bill)})")
    }

    fun profitMargin(c: Double, s: Double): Triple<String, String, String> {
        val profit = s - c
        val markup = if (c > 0) profit / c * 100.0 else 0.0
        val margin = if (s > 0) profit / s * 100.0 else 0.0
        val iv = fmt(profit)
        return Triple(iv, "Profit: $iv", "Markup: ${fmt(markup)}%  |  Margin: ${fmt(margin)}%")
    }

    fun unitPrice(p: Double, qty: Double): Triple<String, String, String> {
        val q = qty.coerceAtLeast(0.0001)
        val iv = fmt(p / q)
        return Triple(iv, "Price per Unit: $iv", "${fmt(p)} ÷ ${fmt(q)}")
    }

    fun salary(r: Double, c: Double): Triple<String, String, String> {
        val iv = fmt(r * c)
        return Triple(iv, "Total Pay: $iv", "${fmt(r)} × ${fmt(c)}")
    }

    fun fuelCost(d: Double, mil: Double, f: Double): Triple<String, String, String> {
        val m = mil.coerceAtLeast(0.1)
        val liters = d / m
        val iv = fmt(liters * f)
        return Triple(iv, "Fuel Cost: $iv", "Fuel needed: ${fmt(liters)} L")
    }

    fun bmi(w: Double, hCm: Double): Triple<String, String, String> {
        val hM = (hCm / 100.0).coerceAtLeast(0.5)
        val bmi = w / (hM * hM)
        val cat = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val iv = fmt(bmi)
        return Triple(iv, "BMI: $iv ($cat)", "Normal range: 18.5 – 24.9")
    }

    fun sip(p: Double, annualReturn: Double, years: Double): Triple<String, String, String> {
        val i = annualReturn / 1200.0
        val n = (years * 12.0).coerceAtLeast(1.0)
        val fv = if (i == 0.0) p * n else p * (((1 + i).pow(n) - 1) / i) * (1 + i)
        val invested = p * n
        val iv = fmt(fv)
        return Triple(iv, "Future Value: $iv", "Invested: ${fmt(invested)}  |  Gain: ${fmt(fv - invested)}")
    }

    fun roi(c: Double, v: Double): Triple<String, String, String> {
        val roi = if (c != 0.0) (v - c) / c * 100.0 else 0.0
        val iv = fmt(roi)
        return Triple(iv, "ROI: $iv%", "Net Profit: ${fmt(v - c)}")
    }

    fun inflation(a: Double, rate: Double, y: Double): Triple<String, String, String> {
        val r = rate / 100.0
        val fv = a * (1 + r).pow(y)
        val iv = fmt(fv)
        return Triple(iv, "Future Cost: $iv", "Equivalent to ${fmt(a)} today")
    }

    fun creditCardPayoff(b: Double, apr: Double, m: Double): Triple<String, String, String> {
        val r = apr / 1200.0
        return if (m <= b * r) {
            Triple("", "Payment too low", "Must exceed monthly interest (${fmt(b * r)})")
        } else {
            val months = if (r == 0.0) b / m else -ln(1 - (b * r) / m) / ln(1 + r)
            val iv = fmt(ceil(months))
            Triple(iv, "$iv months", "Total Paid: ${fmt(months * m)}")
        }
    }

    fun bmrTdee(w: Double, h: Double, age: Double): Triple<String, String, String> {
        val bmr = 10 * w + 6.25 * h - 5 * age + 5
        val tdee = bmr * 1.55
        val iv = fmt(tdee)
        return Triple(iv, "TDEE: $iv kcal", "BMR (resting): ${fmt(bmr)} kcal/day")
    }

    fun electricity(w: Double, h: Double, r: Double): Triple<String, String, String> {
        val kwhMonth = (w * h / 1000.0) * 30.0
        val iv = fmt(kwhMonth * r)
        return Triple(iv, "Monthly Bill: $iv", "${fmt(kwhMonth)} kWh / month")
    }

    fun quadratic(a: Double, b: Double, c: Double): Triple<String, String, String> {
        val d = b * b - 4 * a * c
        return if (a == 0.0 || d < 0) {
            Triple("", if (a == 0.0) "a cannot be 0" else "No real roots", "Discriminant: ${fmt(d)}")
        } else {
            val x1 = (-b + sqrt(d)) / (2 * a)
            val x2 = (-b - sqrt(d)) / (2 * a)
            Triple(fmt(x1), "x₁ = ${fmt(x1)}, x₂ = ${fmt(x2)}", "Discriminant: ${fmt(d)}")
        }
    }

    fun aspectRatio(width: Int, height: Int): Triple<String, String, String> {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        fun gcd(x: Int, y: Int): Int = if (y == 0) x else gcd(y, x % y)
        val g = gcd(w, h)
        val iv = "${w / g}:${h / g}"
        return Triple(iv, "Ratio: $iv", "${w}×${h} (GCD $g)")
    }
}
