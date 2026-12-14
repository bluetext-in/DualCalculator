package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator.EvalResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ExpressionEvaluatorTest {

    private fun assertSuccess(expected: String, expr: String, vars: Map<String, BigDecimal> = emptyMap()) {
        val result = ExpressionEvaluator.evaluate(expr, vars)
        assertTrue("Expected success for '$expr' but got $result", result is EvalResult.Success)
        assertEquals(expected, (result as EvalResult.Success).formatted)
    }

    private fun assertError(expr: String, vars: Map<String, BigDecimal> = emptyMap()) {
        val result = ExpressionEvaluator.evaluate(expr, vars)
        assertTrue("Expected error for '$expr' but got $result", result is EvalResult.Error)
    }

    @Test
    fun basicArithmeticAndPrecedence() {
        assertSuccess("210", "120 + 45 × 2")
        assertSuccess("330", "(120 + 45) × 2")
        assertSuccess("0.3", "0.1 + 0.2")
        assertSuccess("12.5", "25 ÷ 2")
        assertSuccess("-5", "-10 + 5")
    }

    @Test
    fun shopkeeperPercentages() {
        assertSuccess("118", "100 + 18%")
        assertSuccess("450", "500 - 10%")
        assertSuccess("20", "200 × 10%")
        assertSuccess("0.5", "50%")
    }

    @Test
    fun variablesAndImplicitMultiplication() {
        val vars = mapOf(
            "A" to BigDecimal("120"),
            "Milk" to BigDecimal("45.5")
        )
        assertSuccess("240", "2A", vars)
        assertSuccess("165.5", "A + milk", vars)
        assertSuccess("14", "2(3 + 4)")
    }

    @Test
    fun scientificFunctionsAndPower() {
        assertSuccess("8", "2^3")
        assertSuccess("4", "sqrt(16)")
        assertSuccess("1", "cos(0)")
        assertSuccess("2", "log(100)")
    }

    @Test
    fun errorCases() {
        assertError("10 / 0")
        assertError("A + 5")
        assertError("(1 + 2")
        assertError("1 +")
    }
}
