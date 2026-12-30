package `in`.bluetext.dualcalculator.ui

import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculatorSession

/**
 * Pure-Kotlin snapshot of a Compose calculator session (no Android/Compose TextFieldValue dependency).
 */
data class SessionSnapshot(
    val uuid: String,
    val label: String,
    val currentInput: String,
    val result: String
)

data class MappedComposeState(
    val sessions: List<SessionSnapshot>,
    val variables: List<Pair<String, String>>,
    val activeIndex: Int
)

/**
 * Pure-Kotlin mapper between persisted [AppState] and Compose calculator sessions/variables.
 */
object CalcStateMapper {

    fun evaluateInput(expr: String, vars: List<Pair<String, String>>): String {
        if (expr.isBlank()) return "0"
        val map = vars.mapNotNull { (k, v) ->
            v.toBigDecimalOrNull()?.let { k to it }
        }.toMap()
        val open = expr.count { it == '(' }
        val close = expr.count { it == ')' }
        val closed = if (open > close) expr + ")".repeat(open - close) else expr
        return when (val r = ExpressionEvaluator.evaluate(closed, map)) {
            is ExpressionEvaluator.EvalResult.Success -> r.formatted
            is ExpressionEvaluator.EvalResult.Error -> "Error"
        }
    }

    fun fromAppState(state: AppState): MappedComposeState {
        val vars = state.variables.entries.map { it.key to it.value }
        if (state.sessions.isEmpty()) {
            val fallback = SessionSnapshot(
                uuid = state.primarySessionId.ifBlank { "default-calc-1" },
                label = "Calc 1",
                currentInput = "",
                result = "0"
            )
            return MappedComposeState(
                sessions = listOf(fallback),
                variables = vars,
                activeIndex = 0
            )
        }
        val mapped = state.sessions.map { s ->
            SessionSnapshot(
                uuid = s.id,
                label = s.name,
                currentInput = s.currentInput,
                result = evaluateInput(s.currentInput, vars)
            )
        }
        val activeIdx = state.sessions.indexOfFirst { it.id == state.primarySessionId }.coerceAtLeast(0)
        return MappedComposeState(
            sessions = mapped,
            variables = vars,
            activeIndex = activeIdx
        )
    }

    /**
     * Applies [sessions], [variables], and [activeIndex] back into [target],
     * preserving existing [CalculatorSession.rows] history untouched.
     */
    fun applyToAppState(
        target: AppState,
        sessions: List<SessionSnapshot>,
        variables: List<Pair<String, String>>,
        activeIndex: Int
    ) {
        val existingById = target.sessions.associateBy { it.id }
        val updated = sessions.map { snap ->
            val existing = existingById[snap.uuid]
            if (existing != null) {
                existing.name = snap.label
                existing.currentInput = snap.currentInput
                existing
            } else {
                CalculatorSession(
                    id = snap.uuid,
                    name = snap.label,
                    rows = mutableListOf(),
                    currentInput = snap.currentInput
                )
            }
        }
        target.sessions.clear()
        target.sessions.addAll(updated)
        target.variables.clear()
        for ((k, v) in variables) {
            target.variables[k] = v
        }
        val safeIdx = activeIndex.coerceIn(0, (updated.size - 1).coerceAtLeast(0))
        if (updated.isNotEmpty()) {
            target.primarySessionId = updated[safeIdx].id
        }
    }
}
