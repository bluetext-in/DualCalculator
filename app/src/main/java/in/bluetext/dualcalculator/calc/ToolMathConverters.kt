package `in`.bluetext.dualcalculator.calc

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.sqrt

internal object ToolMathConverters {
    fun currency(amt: Double, from: String, to: String): ToolOutput {
        val fromRate = ToolMath.CURRENCY_RATES[from] ?: 1.0
        val toRate = ToolMath.CURRENCY_RATES[to] ?: 1.0
        val iv = ToolMath.fmt(amt * fromRate / toRate)
        val unitRate = ToolMath.fmt(fromRate / toRate)
        return ToolOutput("$iv $to", "Offline reference rate: 1 $from ≈ $unitRate $to", "💱",
            listOf("Offline reference rate" to "1 $from ≈ $unitRate $to"), iv, "💱 Currency Converter")
    }

    fun unitConvert(v: Double, index: Int): ToolOutput {
        val (label, factor) = ToolMath.UNIT_LIST.getOrElse(index) { ToolMath.UNIT_LIST[0] }
        val iv = ToolMath.fmt(v * factor)
        return ToolOutput("Result: $iv", label, "📏", listOf("Conversion" to label), iv, "📏 Unit Converter")
    }

    fun todayUtc(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false; timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())

    fun dateDiff(startStr: String, endStr: String): ToolOutput {
        val fmtDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false; timeZone = TimeZone.getTimeZone("UTC")
        }
        return try {
            val d1 = fmtDate.parse(startStr.trim()); val d2 = fmtDate.parse(endStr.trim())
            if (d1 != null && d2 != null) {
                val days = abs((d2.time - d1.time) / (1000L * 60 * 60 * 24))
                ToolOutput("$days days", "${days / 7} weeks · ~${ToolMath.fmt(days / 30.4375)} months", "📅",
                    listOf("Weeks" to "${days / 7}", "Approx. months" to "~${ToolMath.fmt(days / 30.4375)}"), days.toString(), "📅 Date & Age")
            } else ToolOutput("Invalid date", "", "⚠️", emptyList(), "", "")
        } catch (_: Exception) {
            ToolOutput("Enter valid YYYY-MM-DD", "", "⚠️", emptyList(), "", "")
        }
    }

    fun tipSplit(bill: Double, tip: Double, people: Double): ToolOutput {
        val ppl = people.coerceAtLeast(1.0); val total = bill * (1 + tip / 100.0); val iv = ToolMath.fmt(total / ppl)
        return ToolOutput("Per Person: $iv", "Grand Total: ${ToolMath.fmt(total)} (Tip ${ToolMath.fmt(total - bill)})", "🍽️",
            listOf("Grand Total" to ToolMath.fmt(total), "Tip" to ToolMath.fmt(total - bill)), iv, "🍽️ Tip & Bill Splitter")
    }

    fun unitPrice(p: Double, qty: Double): ToolOutput {
        val q = qty.coerceAtLeast(0.0001); val iv = ToolMath.fmt(p / q)
        return ToolOutput("Price per Unit: $iv", "${ToolMath.fmt(p)} ÷ ${ToolMath.fmt(q)}", "🛒",
            listOf("Calculation" to "${ToolMath.fmt(p)} ÷ ${ToolMath.fmt(q)}"), iv, "🛒 Unit Price")
    }

    fun salary(r: Double, c: Double): ToolOutput {
        val iv = ToolMath.fmt(r * c)
        return ToolOutput("Total Pay: $iv", "${ToolMath.fmt(r)} × ${ToolMath.fmt(c)}", "💼",
            listOf("Calculation" to "${ToolMath.fmt(r)} × ${ToolMath.fmt(c)}"), iv, "💼 Salary & Hourly Pay")
    }

    fun fuelCost(d: Double, mileage: Double, f: Double): ToolOutput {
        val liters = d / mileage.coerceAtLeast(0.1); val iv = ToolMath.fmt(liters * f)
        return ToolOutput("Fuel Cost: $iv", "Fuel needed: ${ToolMath.fmt(liters)} L", "⛽",
            listOf("Fuel needed" to "${ToolMath.fmt(liters)} L"), iv, "⛽ Fuel Cost")
    }

    fun bmi(w: Double, heightCm: Double): ToolOutput {
        val hM = (heightCm / 100.0).coerceAtLeast(0.5); val bmi = w / (hM * hM)
        val cat = when { bmi < 18.5 -> "Underweight"; bmi < 25.0 -> "Normal"; bmi < 30.0 -> "Overweight"; else -> "Obese" }
        val iv = ToolMath.fmt(bmi)
        return ToolOutput("BMI: $iv ($cat)", "Normal range: 18.5 – 24.9", "⚖️",
            listOf("Category" to cat, "Normal range" to "18.5 – 24.9"), iv, "⚖️ BMI Calculator")
    }

    fun bmrTdee(w: Double, h: Double, age: Double): ToolOutput {
        val bmr = 10 * w + 6.25 * h - 5 * age + 5; val iv = ToolMath.fmt(bmr * 1.55)
        return ToolOutput("TDEE: $iv kcal", "BMR (resting): ${ToolMath.fmt(bmr)} kcal/day", "🔥",
            listOf("BMR (resting)" to "${ToolMath.fmt(bmr)} kcal/day"), iv, "🔥 BMR & TDEE")
    }

    fun electricity(w: Double, h: Double, r: Double): ToolOutput {
        val kwhMonth = (w * h / 1000.0) * 30.0; val iv = ToolMath.fmt(kwhMonth * r)
        return ToolOutput("Monthly Bill: $iv", "${ToolMath.fmt(kwhMonth)} kWh / month", "⚡",
            listOf("Usage" to "${ToolMath.fmt(kwhMonth)} kWh / month"), iv, "⚡ Electricity Bill")
    }

    fun quadratic(a: Double, b: Double, c: Double): ToolOutput {
        val d = b * b - 4 * a * c
        return if (a == 0.0 || d < 0) {
            ToolOutput(if (a == 0.0) "a cannot be 0" else "No real roots", "Discriminant: ${ToolMath.fmt(d)}", "📐",
                listOf("Discriminant" to ToolMath.fmt(d)), "", "")
        } else {
            val x1 = (-b + sqrt(d)) / (2 * a); val x2 = (-b - sqrt(d)) / (2 * a); val iv = ToolMath.fmt(x1)
            ToolOutput("x₁ = ${ToolMath.fmt(x1)}, x₂ = ${ToolMath.fmt(x2)}", "Discriminant: ${ToolMath.fmt(d)}", "📐",
                listOf("x₁" to ToolMath.fmt(x1), "x₂" to ToolMath.fmt(x2), "Discriminant" to ToolMath.fmt(d)), iv, "📐 Quadratic Solver")
        }
    }

    fun aspectRatio(width: Int, height: Int): ToolOutput {
        val w = width.coerceAtLeast(1); val h = height.coerceAtLeast(1)
        fun gcd(x: Int, y: Int): Int = if (y == 0) x else gcd(y, x % y)
        val g = gcd(w, h); val iv = "${w / g}:${h / g}"
        return ToolOutput("Ratio: $iv", "${w}×${h} (GCD $g)", "🖥️",
            listOf("Original" to "${w}×${h}", "GCD" to "$g"), iv, "🖥️ Aspect Ratio")
    }
}
