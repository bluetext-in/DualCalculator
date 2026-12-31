package `in`.bluetext.dualcalculator.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.TextFieldValue

/** Official Material 3 Window Size Class breakpoints (no extra dependency required). */
internal enum class WindowWidthClass { COMPACT, MEDIUM, EXPANDED }
internal enum class WindowHeightClass { COMPACT, MEDIUM, EXPANDED }

data class CalculatorUiState(
    val activeTabIsSecondary: Boolean = false,
    val primaryLabel: String = "Calc 1",
    val secondaryLabel: String = "Calc 2",
    val sessionLabels: List<String> = listOf("Calc 1", "Calc 2"),
    val sessionIds: List<String> = emptyList(),
    val activeSessionIndex: Int = 0,
    val expression: String = "128 × 4 + 32",
    val expressionValue: TextFieldValue = TextFieldValue(expression),
    val result: String = "544",
    val variables: List<Pair<String, String>> = listOf(
        "A" to "12.5",
        "B" to "42",
        "C" to "",
        "D" to ""
    ),
    val isStoreMode: Boolean = false,
    val selectedBottomTab: Int = 0
)

internal val SCIENTIFIC_TOKENS = listOf(
    "√", "π", "e", "^", "!", "sin(", "cos(", "tan(", "log(", "ln("
)

internal val STANDARD_KEY_ROWS = listOf(
    listOf("AC", "%", "÷", "⌫"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("()", "0", ".", "=")
)

internal fun mapHardwareCalcKey(event: KeyEvent): String? {
    if (event.type != KeyEventType.KeyDown) return null
    return when (event.key) {
        Key.Zero, Key.NumPad0 -> if (event.isShiftPressed) "()" else "0"
        Key.One, Key.NumPad1 -> if (event.isShiftPressed) "!" else "1"
        Key.Two, Key.NumPad2 -> "2"
        Key.Three, Key.NumPad3 -> "3"
        Key.Four, Key.NumPad4 -> "4"
        Key.Five, Key.NumPad5 -> if (event.isShiftPressed) "%" else "5"
        Key.Six, Key.NumPad6 -> "6"
        Key.Seven, Key.NumPad7 -> "7"
        Key.Eight, Key.NumPad8 -> if (event.isShiftPressed) "×" else "8"
        Key.Nine, Key.NumPad9 -> if (event.isShiftPressed) "()" else "9"
        Key.Period, Key.NumPadDot -> "."
        Key.Plus, Key.NumPadAdd -> "+"
        Key.Minus, Key.NumPadSubtract -> "−"
        Key.Multiply, Key.NumPadMultiply -> "×"
        Key.Slash, Key.NumPadDivide -> "÷"
        Key.Enter, Key.NumPadEnter, Key.Equals -> if (event.isShiftPressed) "+" else "="
        Key.Backspace -> "⌫"
        Key.Escape, Key.Delete -> "AC"
        else -> null
    }
}
