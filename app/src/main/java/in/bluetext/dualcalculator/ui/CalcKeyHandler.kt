package `in`.bluetext.dualcalculator.ui

import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import `in`.bluetext.dualcalculator.data.VaultStorage

private const val MAX_EXPRESSION_LENGTH = 200
private val FUNCTION_TOKENS = listOf("sin(", "cos(", "tan(", "log(", "ln(", "√(")

internal fun insertCalcToken(current: TextFieldValue, token: String): TextFieldValue? {
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(start, current.text.length)
    if (current.text.length - (end - start) + token.length > MAX_EXPRESSION_LENGTH) return null
    val updatedText = current.text.replaceRange(start, end, token)
    return TextFieldValue(text = updatedText, selection = TextRange(start + token.length))
}

internal fun applyCalcBackspace(
    current: TextFieldValue,
    variables: List<Pair<String, String>>
): TextFieldValue {
    val start = current.selection.min.coerceIn(0, current.text.length)
    val end = current.selection.max.coerceIn(start, current.text.length)
    val (updatedText, newCursor) = when {
        start != end -> current.text.removeRange(start, end) to start
        start > 0 -> {
            val before = current.text.substring(0, start)
            val smartTokens = (variables.map { it.first }.filter { it.length > 1 } + FUNCTION_TOKENS)
                .sortedByDescending { it.length }
            val match = smartTokens.firstOrNull { before.endsWith(it) }
            if (match != null) {
                val delStart = start - match.length
                current.text.removeRange(delStart, start) to delStart
            } else {
                current.text.removeRange(start - 1, start) to (start - 1)
            }
        }
        else -> current.text to 0
    }
    return TextFieldValue(text = updatedText, selection = TextRange(newCursor))
}

internal fun parenTokenForCursor(current: TextFieldValue): String {
    val before = current.text.substring(0, current.selection.min.coerceIn(0, current.text.length))
    val open = before.count { it == '(' }
    val close = before.count { it == ')' }
    val last = before.lastOrNull()
    val shouldClose = open > close && last != null &&
        (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%')
    return if (shouldClose) ")" else "("
}

internal fun wrapEvaluatedExpression(text: String, evaluated: String): String {
    return if (evaluated != "Error" && text.isNotBlank() && !(text.startsWith("(") && text.endsWith(")"))) {
        "($text)"
    } else {
        text
    }
}

internal fun handleCalcKey(
    key: String,
    session: CalcSessionState,
    variables: List<Pair<String, String>>,
    context: Context,
    onUpdate: (TextFieldValue, String) -> Unit,
    onOpenVault: () -> Unit,
    onEvaluationCommitted: (String, String, String) -> Unit
) {
    val current = session.input
    when (key) {
        "C", "AC" -> onUpdate(TextFieldValue(""), "0")
        "⌫", "DEL" -> {
            val next = applyCalcBackspace(current, variables)
            onUpdate(next, evalCalcExpression(next.text, variables))
        }
        "=" -> {
            val text = current.text
            if (VaultStorage(context).matchesSecretCode(text)) {
                onUpdate(TextFieldValue("", TextRange.Zero), "0")
                onOpenVault()
                return
            }
            val evaluated = evalCalcExpression(text, variables)
            val wrapped = wrapEvaluatedExpression(text, evaluated)
            if (evaluated != "Error" && text.isNotBlank()) {
                onEvaluationCommitted(session.uuid, text, evaluated)
            }
            onUpdate(TextFieldValue(text = wrapped, selection = TextRange(wrapped.length)), evaluated)
        }
        "√" -> insertCalcToken(current, "√(")?.let { onUpdate(it, evalCalcExpression(it.text, variables)) }
        "()" -> insertCalcToken(current, parenTokenForCursor(current))?.let {
            onUpdate(it, evalCalcExpression(it.text, variables))
        }
        else -> insertCalcToken(current, key)?.let { onUpdate(it, evalCalcExpression(it.text, variables)) }
    }
}
