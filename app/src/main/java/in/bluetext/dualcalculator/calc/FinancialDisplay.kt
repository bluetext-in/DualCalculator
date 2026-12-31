package `in`.bluetext.dualcalculator.calc

import java.math.BigDecimal
import java.math.RoundingMode

private val amount = Regex("""-?\d+(?:\.\d+)?(?![\d.]| months)""")
private fun BigDecimal.cents() = setScale(2, RoundingMode.HALF_UP)
private fun String.roundAmounts() = amount.replace(this) { it.value.toBigDecimal().cents().toPlainString() }

/** Format only the tool's presentation, not the operands or full-precision calculator insertion. */
internal fun ToolOutput.financialDisplay() = copy(
    heroText = heroText.roundAmounts(),
    detailText = detailText.roundAmounts(),
    breakdown = breakdown.map { (name, value) -> name.roundAmounts() to value.roundAmounts() }
)

internal fun checkout(values: List<String>): ToolOutput {
    val invalid = ToolOutput("Check values", "Use a non-negative price, tax and tip and a 0–100% discount.",
        "🏷️", emptyList(), "", "")
    if (values.size < 4) return invalid
    val (price, discount, tax, tip) = values.take(4).map {
        if (!it.matches(Regex("""(?:\d{1,15}(?:\.\d{0,10})?|\.\d{1,10})"""))) return invalid
        it.toBigDecimal()
    }
    if (discount > BigDecimal(100)) return invalid
    val saved = (price * discount).movePointLeft(2).cents()
    val subtotal = price.cents() - saved
    val taxCost = (subtotal * tax).movePointLeft(2).cents()
    val gratuity = (subtotal * tip).movePointLeft(2).cents()
    val total = (subtotal + taxCost + gratuity).toPlainString()
    return ToolOutput("Final Price: $total", "Discounted price: $subtotal", "🏷️",
        listOf("You save" to saved.toPlainString(), "Tax" to taxCost.toPlainString(), "Tip" to gratuity.toPlainString()),
        total, "Discount $discount%, tax $tax%, tip $tip%")
}
