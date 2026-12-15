package `in`.bluetext.dualcalculator.model

data class CalculationRow(
    val expression: String,
    val result: String
)

data class CalculatorSession(
    val id: String,
    var name: String,
    val rows: MutableList<CalculationRow> = mutableListOf(),
    var currentInput: String = "",
    var justEvaluated: Boolean = false
)

data class AppSettings(
    var themeMode: String = "system", // "light", "dark", "system"
    var accentTheme: String = "teal", // "teal", "indigo", "emerald", "amber", "slate"
    var largeKeypad: Boolean = false,
    var highContrastFocus: Boolean = true,
    var hapticFeedback: Boolean = true,
    var soundFeedback: Boolean = true,
    var scientificMode: Boolean = false
)

data class AppState(
    val sessions: MutableList<CalculatorSession>,
    var primarySessionId: String,
    var secondarySessionId: String,
    var isDualMode: Boolean?,
    val variables: LinkedHashMap<String, String>,
    val variableNotes: LinkedHashMap<String, String> = linkedMapOf(),
    val settings: AppSettings = AppSettings()
)
