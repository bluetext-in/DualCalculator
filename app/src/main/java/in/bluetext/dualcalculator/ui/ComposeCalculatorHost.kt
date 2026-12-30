package `in`.bluetext.dualcalculator.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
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

/**
 * Interactive Material 3 Expressive Compose host for [MainCalculatorScreen],
 * powered directly by the project's existing [ExpressionEvaluator] with
 * independent multi-session state (Calc 1, Calc 2, + new sessions) using
 * per-instance [TextFieldValue] so cursor position and text never leak across tabs.
 */
@Composable
fun ComposeCalculatorHost(
    initialState: CalculatorUiState = CalculatorUiState(),
    initialSessions: List<SessionSnapshot>? = null,
    initialVariables: List<Pair<String, String>>? = null,
    initialActiveIndex: Int = 0,
    onStateChanged: (List<SessionSnapshot>, List<Pair<String, String>>, Int) -> Unit = { _, _, _ -> },
    onAddSession: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    onToolSelected: (String) -> Unit = {},
    onOpenGames: () -> Unit = {},
    onOpenMore: () -> Unit = {},
    onOpenVault: () -> Unit = {},
    onEvaluationCommitted: (String, String, String) -> Unit = { _, _, _ -> },
    adSlot: @Composable () -> Unit = {}
) {
    val sessions = remember {
        mutableStateListOf<CalcSessionState>().apply {
            if (!initialSessions.isNullOrEmpty()) {
                initialSessions.forEachIndexed { idx, s ->
                    add(
                        CalcSessionState(
                            id = idx + 1,
                            label = s.label,
                            input = TextFieldValue(s.currentInput, TextRange(s.currentInput.length)),
                            result = s.result,
                            uuid = s.uuid
                        )
                    )
                }
            } else {
                add(
                    CalcSessionState(
                        id = 1,
                        label = initialState.primaryLabel,
                        input = TextFieldValue(initialState.expression, TextRange(initialState.expression.length)),
                        result = initialState.result
                    )
                )
            }
        }
    }
    var activeSessionIndex by remember { mutableStateOf(initialActiveIndex.coerceIn(0, (sessions.size - 1).coerceAtLeast(0))) }
    var selectedBottomTab by remember { mutableStateOf(initialState.selectedBottomTab) }
    var variables by remember { mutableStateOf(initialVariables ?: initialState.variables) }
    var isStoreMode by remember { mutableStateOf(initialState.isStoreMode) }
    var editingSessionIndex by remember { mutableStateOf<Int?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showVariablesDialog by remember { mutableStateOf(false) }
    var showAddVarDialog by remember { mutableStateOf(false) }
    var newVarName by remember { mutableStateOf("") }
    var newVarValue by remember { mutableStateOf("") }

    val context = androidx.compose.ui.platform.LocalContext.current
    val activeSession = sessions.getOrElse(activeSessionIndex) { sessions.first() }

    fun autoCloseParens(expr: String): String {
        val open = expr.count { it == '(' }
        val close = expr.count { it == ')' }
        return if (open > close) expr + ")".repeat(open - close) else expr
    }

    fun evalExpr(expr: String, vars: List<Pair<String, String>>): String {
        if (expr.isBlank()) return "0"
        val map = vars.mapNotNull { (k, v) ->
            v.toBigDecimalOrNull()?.let { k to it }
        }.toMap()
        return when (val r = ExpressionEvaluator.evaluate(autoCloseParens(expr), map)) {
            is ExpressionEvaluator.EvalResult.Success -> r.formatted
            is ExpressionEvaluator.EvalResult.Error -> "Error"
        }
    }

    fun notifyChanged() {
        onStateChanged(
            sessions.map { SessionSnapshot(it.uuid, it.label, it.expression, it.result) },
            variables,
            activeSessionIndex
        )
    }

    fun updateActive(input: TextFieldValue, result: String) {
        if (activeSessionIndex in sessions.indices) {
            sessions[activeSessionIndex] = sessions[activeSessionIndex].copy(
                input = input,
                result = result
            )
            notifyChanged()
        }
    }

    fun insertAtCursor(token: String) {
        val current = sessions.getOrNull(activeSessionIndex)?.input ?: return
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(start, current.text.length)
        if (current.text.length - (end - start) + token.length > 200) return
        val updatedText = current.text.replaceRange(start, end, token)
        val newCursor = start + token.length
        updateActive(
            TextFieldValue(text = updatedText, selection = TextRange(newCursor)),
            evalExpr(updatedText, variables)
        )
    }

    fun handleKey(key: String) {
        val current = sessions.getOrNull(activeSessionIndex)?.input ?: return
        when (key) {
            "C", "AC" -> updateActive(TextFieldValue(""), "0")
            "⌫", "DEL" -> {
                val start = current.selection.min.coerceIn(0, current.text.length)
                val end = current.selection.max.coerceIn(start, current.text.length)
                val (updatedText, newCursor) = when {
                    start != end -> current.text.removeRange(start, end) to start
                    start > 0 -> {
                        val before = current.text.substring(0, start)
                        val smartTokens = (variables.map { it.first }.filter { it.length > 1 } +
                            listOf("sin(", "cos(", "tan(", "log(", "ln(", "√("))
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
                updateActive(
                    TextFieldValue(text = updatedText, selection = TextRange(newCursor)),
                    evalExpr(updatedText, variables)
                )
            }
            "=" -> {
                val text = current.text
                if (`in`.bluetext.dualcalculator.data.VaultStorage(context).matchesSecretCode(text)) {
                    updateActive(TextFieldValue("", TextRange.Zero), "0")
                    onOpenVault()
                    return
                }
                val evaluated = evalExpr(text, variables)
                val wrapped = if (evaluated != "Error" && text.isNotBlank() && !(text.startsWith("(") && text.endsWith(")"))) {
                    "($text)"
                } else {
                    text
                }
                if (evaluated != "Error" && text.isNotBlank()) {
                    onEvaluationCommitted(activeSession.uuid, text, evaluated)
                }
                updateActive(
                    TextFieldValue(text = wrapped, selection = TextRange(wrapped.length)),
                    evaluated
                )
            }
            "√" -> insertAtCursor("√(")
            "()" -> {
                val before = current.text.substring(0, current.selection.min.coerceIn(0, current.text.length))
                val open = before.count { it == '(' }
                val close = before.count { it == ')' }
                val last = before.lastOrNull()
                val shouldClose = open > close && last != null &&
                    (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%')
                insertAtCursor(if (shouldClose) ")" else "(")
            }
            else -> insertAtCursor(key)
        }
    }

    fun handleVariable(name: String) {
        if (isStoreMode) {
            val liveResult = sessions.getOrNull(activeSessionIndex)?.result ?: return
            val valToStore = liveResult.takeIf { it != "Error" } ?: return
            variables = variables.map { (k, v) -> if (k == name) k to valToStore else k to v }
            isStoreMode = false
        } else {
            insertAtCursor(name)
        }
    }

    fun handleAddSession() {
        val nextNum = (sessions.maxOfOrNull { it.id } ?: 0) + 1
        sessions.add(CalcSessionState(nextNum, "Calc $nextNum", TextFieldValue(""), "0"))
        activeSessionIndex = sessions.lastIndex
        onAddSession()
    }

    DualCalcTheme {
        if (selectedBottomTab == 1) {
            ToolsScreen(
                onToolClick = { toolId -> onToolSelected(toolId) },
                onBack = { selectedBottomTab = 0 }
            )
            return@DualCalcTheme
        }
        if (selectedBottomTab == 3) {
            FilesHomeScreen(
                onOpenCategory = { catId -> onToolSelected(catId) },
                onOpenLocker = onOpenVault,
                onBack = { selectedBottomTab = 0 }
            )
            return@DualCalcTheme
        }
        MainCalculatorScreen(
            uiState = CalculatorUiState(
                activeTabIsSecondary = activeSessionIndex == 1,
                primaryLabel = sessions.getOrNull(0)?.label ?: "Calc 1",
                secondaryLabel = sessions.getOrNull(1)?.label ?: "Calc 2",
                sessionLabels = sessions.map { it.label },
                sessionIds = sessions.map { it.uuid },
                activeSessionIndex = activeSessionIndex,
                expression = activeSession.expression,
                expressionValue = activeSession.input,
                result = activeSession.result,
                variables = variables,
                isStoreMode = isStoreMode,
                selectedBottomTab = selectedBottomTab
            ),
            onExpressionValueChange = { newValue ->
                if (newValue.text.length <= 200) {
                    updateActive(newValue, evalExpr(newValue.text, variables))
                }
            },
            onSelectPane = { secondary ->
                activeSessionIndex = if (secondary && sessions.size > 1) 1 else 0
            },
            onSelectSession = { index ->
                if (index in sessions.indices) activeSessionIndex = index
            },
            onSessionLongClick = { index ->
                if (index in sessions.indices) {
                    editingSessionIndex = index
                    renameText = sessions[index].label
                }
            },
            onAddSession = ::handleAddSession,
            onOpenHistory = onOpenHistory,
            onOpenMenu = { showVariablesDialog = true },
            onOpenVault = onOpenVault,
            onVariableClick = ::handleVariable,
            onToggleStoreMode = {
                val liveResult = sessions.getOrNull(activeSessionIndex)?.result?.takeIf { it != "Error" } ?: ""
                newVarName = ""
                newVarValue = liveResult
                showAddVarDialog = true
            },
            onKeyPress = ::handleKey,
            onBottomTabSelected = { tab ->
                selectedBottomTab = tab
                when (tab) {
                    2 -> onOpenGames()
                    4 -> onOpenMore()
                }
            },
            adSlot = adSlot
        )

        editingSessionIndex?.let { idx ->
            if (idx in sessions.indices) {
                AlertDialog(
                    onDismissRequest = { editingSessionIndex = null },
                    title = { Text("Manage Session") },
                    text = {
                        OutlinedTextField(
                            value = renameText,
                            onValueChange = { renameText = it },
                            label = { Text("Session name") },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val trimmed = renameText.trim()
                            if (trimmed.isNotEmpty()) {
                                sessions[idx] = sessions[idx].copy(label = trimmed)
                                notifyChanged()
                            }
                            editingSessionIndex = null
                        }) {
                            Text("Rename")
                        }
                    },
                    dismissButton = {
                        if (sessions.size > 1) {
                            TextButton(onClick = {
                                sessions.removeAt(idx)
                                activeSessionIndex = activeSessionIndex.coerceIn(0, sessions.lastIndex)
                                editingSessionIndex = null
                                notifyChanged()
                            }) {
                                Text("Delete")
                            }
                        } else {
                            TextButton(onClick = { editingSessionIndex = null }) {
                                Text("Cancel")
                            }
                        }
                    }
                )
            }
        }

        if (showAddVarDialog) {
            AlertDialog(
                onDismissRequest = { showAddVarDialog = false },
                title = { Text("Save Variable") },
                text = {
                    androidx.compose.foundation.layout.Column(
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Save a value under a short name (like Tax or X) to reuse in any calculation.",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                        )
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newVarName,
                                onValueChange = { if (it.length <= 8) newVarName = it.trim() },
                                label = { Text("Name") },
                                placeholder = { Text("e.g. X") },
                                singleLine = true,
                                modifier = androidx.compose.ui.Modifier.weight(1f)
                            )
                            Text("=")
                            OutlinedTextField(
                                value = newVarValue,
                                onValueChange = { newVarValue = it.trim() },
                                label = { Text("Value") },
                                placeholder = { Text("Result") },
                                singleLine = true,
                                modifier = androidx.compose.ui.Modifier.weight(1.3f)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val name = newVarName.trim()
                            val value = newVarValue.trim()
                            if (name.isNotEmpty()) {
                                val existingIdx = variables.indexOfFirst { it.first.equals(name, ignoreCase = true) }
                                variables = if (existingIdx >= 0) {
                                    variables.mapIndexed { idx, pair ->
                                        if (idx == existingIdx) name to value else pair
                                    }
                                } else {
                                    variables + (name to value)
                                }
                                notifyChanged()
                            }
                            showAddVarDialog = false
                        }
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddVarDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showVariablesDialog) {
            AlertDialog(
                onDismissRequest = { showVariablesDialog = false },
                title = { Text("Variables") },
                text = {
                    androidx.compose.foundation.layout.Column {
                        variables.forEach { (name, value) ->
                            TextButton(
                                onClick = {
                                    handleVariable(name)
                                    showVariablesDialog = false
                                }
                            ) {
                                Text("$name = ${value.ifBlank { "empty" }}")
                            }
                        }
                        TextButton(onClick = { isStoreMode = !isStoreMode }) {
                            Text(if (isStoreMode) "Store mode: ON (tap var to save)" else "Save result to variable")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showVariablesDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}
