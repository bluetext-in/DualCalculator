package `in`.bluetext.dualcalculator.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import java.util.UUID

data class CalcSessionState(
    val id: Int,
    val label: String,
    val input: TextFieldValue = TextFieldValue(""),
    val result: String = "0",
    val uuid: String = UUID.randomUUID().toString()
) {
    val expression: String get() = input.text
}

internal fun buildInitialSessions(
    initialState: CalculatorUiState,
    initialSessions: List<SessionSnapshot>?
): List<CalcSessionState> {
    if (!initialSessions.isNullOrEmpty()) {
        return initialSessions.mapIndexed { idx, s ->
            CalcSessionState(
                id = idx + 1,
                label = s.label,
                input = TextFieldValue(s.currentInput, TextRange(s.currentInput.length)),
                result = s.result,
                uuid = s.uuid
            )
        }
    }
    return listOf(
        CalcSessionState(
            id = 1,
            label = initialState.primaryLabel,
            input = TextFieldValue(initialState.expression, TextRange(initialState.expression.length)),
            result = initialState.result
        )
    )
}

internal fun autoCloseParens(expr: String): String {
    val open = expr.count { it == '(' }
    val close = expr.count { it == ')' }
    return if (open > close) expr + ")".repeat(open - close) else expr
}

internal fun evalCalcExpression(expr: String, vars: List<Pair<String, String>>): String {
    if (expr.isBlank()) return "0"
    val map = vars.mapNotNull { (k, v) -> v.toBigDecimalOrNull()?.let { k to it } }.toMap()
    return when (val r = ExpressionEvaluator.evaluate(autoCloseParens(expr), map)) {
        is ExpressionEvaluator.EvalResult.Success -> r.formatted
        is ExpressionEvaluator.EvalResult.Error -> "Error"
    }
}

internal fun upsertCalcVariable(
    variables: List<Pair<String, String>>,
    name: String,
    value: String
): List<Pair<String, String>> {
    val existingIdx = variables.indexOfFirst { it.first.equals(name, ignoreCase = true) }
    return if (existingIdx >= 0) {
        variables.mapIndexed { idx, pair -> if (idx == existingIdx) name to value else pair }
    } else {
        variables + (name to value)
    }
}
