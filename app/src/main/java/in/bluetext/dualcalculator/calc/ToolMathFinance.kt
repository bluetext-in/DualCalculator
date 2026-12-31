package `in`.bluetext.dualcalculator.calc

import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow

internal object ToolMathFinance {
    fun gst(amt: Double, rate: Double): ToolOutput {
        val gst = amt * rate / 100.0; val total = amt + gst
        val excl = if (rate > -100) amt / (1.0 + rate / 100.0) else 0.0
        val iv = ToolMath.fmt(total)
        return ToolOutput("Total (Incl. GST): $iv", "GST: ${ToolMath.fmt(gst)}  |  Excl. GST from ${ToolMath.fmt(amt)}: ${ToolMath.fmt(excl)}", "🧾",
            listOf("GST" to ToolMath.fmt(gst), "Excl. GST from ${ToolMath.fmt(amt)}" to ToolMath.fmt(excl)), iv, "🧾 GST, Tax & Margin")
    }

    fun emi(p: Double, annualRate: Double, months: Double): ToolOutput {
        val r = annualRate / 1200.0; val n = months.coerceAtLeast(1.0)
        val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val total = emi * n; val iv = ToolMath.fmt(emi)
        return ToolOutput("Monthly EMI: $iv", "Total Interest: ${ToolMath.fmt(total - p)}  |  Total Payment: ${ToolMath.fmt(total)}", "🏦",
            listOf("Total Interest" to ToolMath.fmt(total - p), "Total Payment" to ToolMath.fmt(total)), iv, "🏦 Loan & EMI")
    }

    fun mortgage(price: Double, down: Double, annualRate: Double, years: Double): ToolOutput {
        val p = (price - down).coerceAtLeast(0.0); val r = annualRate / 1200.0; val n = (years * 12.0).coerceAtLeast(1.0)
        val pay = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val iv = ToolMath.fmt(pay)
        return ToolOutput("Monthly Payment: $iv", "Loan: ${ToolMath.fmt(p)}  |  Total Interest: ${ToolMath.fmt(pay * n - p)}", "🏠",
            listOf("Loan" to ToolMath.fmt(p), "Total Interest" to ToolMath.fmt(pay * n - p)), iv, "🏠 Mortgage")
    }

    fun interest(p: Double, annualRate: Double, t: Double): ToolOutput {
        val r = annualRate / 100.0; val si = p * r * t; val ci = p * (1 + r).pow(t) - p
        val iv = ToolMath.fmt(p + ci)
        return ToolOutput("Compound Total: $iv", "Compound Int: ${ToolMath.fmt(ci)}  |  Simple Int: ${ToolMath.fmt(si)} (Total ${ToolMath.fmt(p + si)})", "📈",
            listOf("Compound Int" to ToolMath.fmt(ci), "Simple Int" to "${ToolMath.fmt(si)} (Total ${ToolMath.fmt(p + si)})"), iv, "📈 Simple & Compound Interest")
    }

    fun discount(price: Double, disc: Double): ToolOutput {
        val saved = price * disc / 100.0; val iv = ToolMath.fmt(price - saved)
        return ToolOutput("Final Price: $iv", "You save: ${ToolMath.fmt(saved)}", "🏷️", listOf("You save" to ToolMath.fmt(saved)), iv, "🏷️ Discount & Percentage")
    }

    fun profitMargin(c: Double, s: Double): ToolOutput {
        val profit = s - c
        val markup = if (c > 0) profit / c * 100.0 else 0.0
        val margin = if (s > 0) profit / s * 100.0 else 0.0
        val iv = ToolMath.fmt(profit)
        return ToolOutput("Profit: $iv", "Markup: ${ToolMath.fmt(markup)}%  |  Margin: ${ToolMath.fmt(margin)}%", "💰",
            listOf("Markup" to "${ToolMath.fmt(markup)}%", "Margin" to "${ToolMath.fmt(margin)}%"), iv, "💰 Profit & Margin")
    }

    fun sip(p: Double, annualReturn: Double, years: Double): ToolOutput {
        val i = annualReturn / 1200.0; val n = (years * 12.0).coerceAtLeast(1.0)
        val fv = if (i == 0.0) p * n else p * (((1 + i).pow(n) - 1) / i) * (1 + i)
        val invested = p * n; val iv = ToolMath.fmt(fv)
        return ToolOutput("Future Value: $iv", "Invested: ${ToolMath.fmt(invested)}  |  Gain: ${ToolMath.fmt(fv - invested)}", "📊",
            listOf("Invested" to ToolMath.fmt(invested), "Gain" to ToolMath.fmt(fv - invested)), iv, "📊 SIP Calculator")
    }

    fun roi(c: Double, v: Double): ToolOutput {
        val roi = if (c != 0.0) (v - c) / c * 100.0 else 0.0
        val iv = ToolMath.fmt(roi)
        return ToolOutput("ROI: $iv%", "Net Profit: ${ToolMath.fmt(v - c)}", "💹", listOf("Net Profit" to ToolMath.fmt(v - c)), iv, "💹 ROI Calculator")
    }

    fun inflation(a: Double, rate: Double, y: Double): ToolOutput {
        val iv = ToolMath.fmt(a * (1 + rate / 100.0).pow(y))
        return ToolOutput("Future Cost: $iv", "Equivalent to ${ToolMath.fmt(a)} today", "🎈", listOf("Equivalent today" to ToolMath.fmt(a)), iv, "🎈 Inflation Calculator")
    }

    fun creditCardPayoff(b: Double, annualApr: Double, m: Double): ToolOutput {
        val r = annualApr / 1200.0
        return if (m <= b * r) {
            ToolOutput("Payment too low", "Must exceed monthly interest (${ToolMath.fmt(b * r)})", "💳", listOf("Monthly interest" to ToolMath.fmt(b * r)), "", "")
        } else {
            val months = if (r == 0.0) b / m else -ln(1 - (b * r) / m) / ln(1 + r)
            val iv = ToolMath.fmt(ceil(months))
            ToolOutput("$iv months", "Total Paid: ${ToolMath.fmt(months * m)}", "💳", listOf("Total Paid" to ToolMath.fmt(months * m)), iv, "💳 Credit Card Payoff")
        }
    }
}
