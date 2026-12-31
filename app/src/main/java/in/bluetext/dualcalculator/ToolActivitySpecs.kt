package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.FeedbackMessage
import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.ToolOutput
import `in`.bluetext.dualcalculator.calc.ToolTemplate
import `in`.bluetext.dualcalculator.calc.checkout
import `in`.bluetext.dualcalculator.calc.financialDisplay
import `in`.bluetext.dualcalculator.ui.ToolKind

internal data class ToolInputSpec(
    val labelRes: Int,
    val defaultValue: String,
    val isDate: Boolean = false
)

internal fun templateFor(kind: ToolKind): ToolTemplate = when (kind) {
    ToolKind.GST, ToolKind.EMI, ToolKind.MORTGAGE, ToolKind.INTEREST,
    ToolKind.DISCOUNT, ToolKind.PROFIT_MARGIN, ToolKind.UNIT_PRICE,
    ToolKind.SALARY, ToolKind.SIP, ToolKind.ROI, ToolKind.INFLATION,
    ToolKind.CREDIT_CARD -> ToolTemplate.FINANCE

    ToolKind.BMI, ToolKind.BMR_TDEE -> ToolTemplate.HEALTH

    ToolKind.QUADRATIC, ToolKind.ASPECT_RATIO -> ToolTemplate.MATH

    ToolKind.CURRENCY, ToolKind.UNIT, ToolKind.DATE_AGE,
    ToolKind.TIP, ToolKind.FUEL_COST, ToolKind.ELECTRICITY -> ToolTemplate.CONVERTER
}

internal fun inputSpecsFor(tool: ToolKind): List<ToolInputSpec> = when (tool) {
    ToolKind.GST -> listOf(ToolInputSpec(R.string.tool_in_base_amount, "1000"), ToolInputSpec(R.string.tool_in_gst_pct, "18"))
    ToolKind.EMI -> listOf(ToolInputSpec(R.string.tool_in_loan_principal, "100000"), ToolInputSpec(R.string.tool_in_annual_interest_pct, "9.5"), ToolInputSpec(R.string.tool_in_tenure_months, "12"))
    ToolKind.MORTGAGE -> listOf(ToolInputSpec(R.string.tool_in_property_price, "5000000"), ToolInputSpec(R.string.tool_in_down_payment, "1000000"), ToolInputSpec(R.string.tool_in_annual_rate_pct, "8.5"), ToolInputSpec(R.string.tool_in_tenure_years, "20"))
    ToolKind.INTEREST -> listOf(ToolInputSpec(R.string.tool_in_principal, "50000"), ToolInputSpec(R.string.tool_in_annual_rate_pct, "7.5"), ToolInputSpec(R.string.tool_in_years, "3"))
    ToolKind.DISCOUNT -> listOf(ToolInputSpec(R.string.tool_in_original_price, "1200"),
        ToolInputSpec(R.string.tool_in_discount_pct, "15"), ToolInputSpec(R.string.tool_in_tax_pct, "0"),
        ToolInputSpec(R.string.tool_in_tip_pct, "0"))
    ToolKind.CURRENCY -> listOf(ToolInputSpec(R.string.tool_in_amount, "100"))
    ToolKind.UNIT -> listOf(ToolInputSpec(R.string.tool_in_value, "10"))
    ToolKind.DATE_AGE -> listOf(ToolInputSpec(R.string.tool_in_start_date, "2026-01-01", isDate = true), ToolInputSpec(R.string.tool_in_end_date, ToolMath.todayUtc(), isDate = true))
    ToolKind.TIP -> listOf(ToolInputSpec(R.string.tool_in_bill_total, "850"), ToolInputSpec(R.string.tool_in_tip_pct, "10"), ToolInputSpec(R.string.tool_in_people, "4"))
    ToolKind.PROFIT_MARGIN -> listOf(ToolInputSpec(R.string.tool_in_cost_price, "500"), ToolInputSpec(R.string.tool_in_selling_price, "650"))
    ToolKind.UNIT_PRICE -> listOf(ToolInputSpec(R.string.tool_in_total_price, "240"), ToolInputSpec(R.string.tool_in_qty_weight, "1.5"))
    ToolKind.SALARY -> listOf(ToolInputSpec(R.string.tool_in_hourly_daily_rate, "500"), ToolInputSpec(R.string.tool_in_hours_days_worked, "26"))
    ToolKind.FUEL_COST -> listOf(ToolInputSpec(R.string.tool_in_distance_km, "120"), ToolInputSpec(R.string.tool_in_mileage_kml, "18"), ToolInputSpec(R.string.tool_in_fuel_price_l, "105"))
    ToolKind.BMI -> listOf(ToolInputSpec(R.string.tool_in_weight_kg, "70"), ToolInputSpec(R.string.tool_in_height_cm, "172"))
    ToolKind.SIP -> listOf(ToolInputSpec(R.string.tool_in_monthly_sip, "5000"), ToolInputSpec(R.string.tool_in_annual_return_pct, "12"), ToolInputSpec(R.string.tool_in_years, "10"))
    ToolKind.ROI -> listOf(ToolInputSpec(R.string.tool_in_cost_invested, "10000"), ToolInputSpec(R.string.tool_in_current_value, "13500"))
    ToolKind.INFLATION -> listOf(ToolInputSpec(R.string.tool_in_present_amount, "100000"), ToolInputSpec(R.string.tool_in_inflation_rate_pct, "6"), ToolInputSpec(R.string.tool_in_years, "10"))
    ToolKind.CREDIT_CARD -> listOf(ToolInputSpec(R.string.tool_in_card_balance, "50000"), ToolInputSpec(R.string.tool_in_annual_apr_pct, "36"), ToolInputSpec(R.string.tool_in_monthly_payment, "3000"))
    ToolKind.BMR_TDEE -> listOf(ToolInputSpec(R.string.tool_in_weight_kg, "70"), ToolInputSpec(R.string.tool_in_height_cm, "172"), ToolInputSpec(R.string.tool_in_age_years, "28"))
    ToolKind.ELECTRICITY -> listOf(ToolInputSpec(R.string.tool_in_watts, "1500"), ToolInputSpec(R.string.tool_in_hours_day, "5"), ToolInputSpec(R.string.tool_in_rate_kwh, "8"))
    ToolKind.QUADRATIC -> listOf(ToolInputSpec(R.string.tool_in_quad_a, "1"), ToolInputSpec(R.string.tool_in_quad_b, "-5"), ToolInputSpec(R.string.tool_in_quad_c, "6"))
    ToolKind.ASPECT_RATIO -> listOf(ToolInputSpec(R.string.tool_in_width_px, "1920"), ToolInputSpec(R.string.tool_in_height_px, "1080"))
}

internal fun computeToolOutput(
    tool: ToolKind,
    values: List<String>,
    currencyKeys: List<String>,
    spin1: Int,
    spin2: Int
): ToolOutput {
    fun num(idx: Int, fallback: Double = 0.0): Double = values.getOrNull(idx)?.toDoubleOrNull() ?: fallback
    val output = when (tool) {
        ToolKind.GST -> ToolMath.gst(num(0), num(1))
        ToolKind.EMI -> ToolMath.emi(num(0), num(1), num(2, 1.0))
        ToolKind.MORTGAGE -> ToolMath.mortgage(num(0), num(1), num(2), num(3, 1.0))
        ToolKind.INTEREST -> ToolMath.interest(num(0), num(1), num(2))
        ToolKind.DISCOUNT -> return checkout(values)
        ToolKind.CURRENCY -> ToolMath.currency(num(0), currencyKeys.getOrElse(spin1) { "USD" }, currencyKeys.getOrElse(spin2) { "INR" })
        ToolKind.UNIT -> ToolMath.unitConvert(num(0), spin1)
        ToolKind.DATE_AGE -> ToolMath.dateDiff(values.getOrElse(0) { "" }, values.getOrElse(1) { "" })
        ToolKind.TIP -> ToolMath.tipSplit(num(0), num(1), num(2, 1.0))
        ToolKind.PROFIT_MARGIN -> ToolMath.profitMargin(num(0), num(1))
        ToolKind.UNIT_PRICE -> ToolMath.unitPrice(num(0), num(1, 1.0))
        ToolKind.SALARY -> ToolMath.salary(num(0), num(1))
        ToolKind.FUEL_COST -> ToolMath.fuelCost(num(0), num(1, 1.0), num(2))
        ToolKind.BMI -> ToolMath.bmi(num(0), num(1, 170.0))
        ToolKind.SIP -> ToolMath.sip(num(0), num(1), num(2, 1.0))
        ToolKind.ROI -> ToolMath.roi(num(0), num(1))
        ToolKind.INFLATION -> ToolMath.inflation(num(0), num(1), num(2))
        ToolKind.CREDIT_CARD -> ToolMath.creditCardPayoff(num(0), num(1), num(2))
        ToolKind.BMR_TDEE -> ToolMath.bmrTdee(num(0), num(1), num(2))
        ToolKind.ELECTRICITY -> ToolMath.electricity(num(0), num(1), num(2))
        ToolKind.QUADRATIC -> ToolMath.quadratic(num(0), num(1), num(2))
        ToolKind.ASPECT_RATIO -> ToolMath.aspectRatio(num(0).toInt(), num(1).toInt())
    }
    return when (tool) {
        ToolKind.CURRENCY, ToolKind.TIP, ToolKind.FUEL_COST, ToolKind.ELECTRICITY -> output.financialDisplay()
        else -> if (templateFor(tool) == ToolTemplate.FINANCE) output.financialDisplay() else output
    }
}

internal fun feedbackMessageRes(key: FeedbackMessage): Int = when (key) {
    FeedbackMessage.BMI_UNDERWEIGHT -> R.string.fb_bmi_underweight
    FeedbackMessage.BMI_NORMAL -> R.string.fb_bmi_normal
    FeedbackMessage.BMI_OVERWEIGHT -> R.string.fb_bmi_overweight
    FeedbackMessage.BMI_OBESE -> R.string.fb_bmi_obese
    FeedbackMessage.BMR_DAILY -> R.string.fb_bmr_daily
    FeedbackMessage.LOAN_LOW_INTEREST -> R.string.fb_loan_low
    FeedbackMessage.LOAN_MODERATE_INTEREST -> R.string.fb_loan_moderate
    FeedbackMessage.LOAN_HIGH_INTEREST -> R.string.fb_loan_high
    FeedbackMessage.GROWTH_POSITIVE -> R.string.fb_growth_positive
    FeedbackMessage.INFLATION_INFO -> R.string.fb_inflation_info
    FeedbackMessage.DISCOUNT_NONE -> R.string.fb_discount_none
    FeedbackMessage.DISCOUNT_NICE -> R.string.fb_discount_nice
    FeedbackMessage.DISCOUNT_GREAT -> R.string.fb_discount_great
    FeedbackMessage.PROFIT_POSITIVE -> R.string.fb_profit_positive
    FeedbackMessage.PROFIT_LOSS -> R.string.fb_profit_loss
    FeedbackMessage.PROFIT_ZERO -> R.string.fb_profit_zero
    FeedbackMessage.CC_TOO_LOW -> R.string.fb_cc_too_low
    FeedbackMessage.CC_LONG_PAYOFF -> R.string.fb_cc_long
    FeedbackMessage.CC_OK -> R.string.fb_cc_ok
    FeedbackMessage.DATE_INVALID -> R.string.fb_date_invalid
    FeedbackMessage.DATE_OK -> R.string.fb_date_ok
    FeedbackMessage.QUAD_NOT_QUADRATIC -> R.string.fb_quad_not_quadratic
    FeedbackMessage.QUAD_NO_REAL -> R.string.fb_quad_no_real
    FeedbackMessage.QUAD_SOLVED -> R.string.fb_quad_solved
    FeedbackMessage.INVALID_INPUT -> R.string.fb_invalid_input
    FeedbackMessage.READY -> R.string.fb_ready
}
