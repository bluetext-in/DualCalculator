package `in`.bluetext.dualcalculator.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

/** Interactive M3 Expressive host for [MainCalculatorScreen] with multi-session state. */
@Composable
fun ComposeCalculatorHost(
    initialState: CalculatorUiState = CalculatorUiState(),
    initialSessions: List<SessionSnapshot>? = null,
    initialVariables: List<Pair<String, String>>? = null,
    initialActiveIndex: Int = 0,
    insertValue: String? = null,
    onInserted: () -> Unit = {},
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
    val sessions = remember { mutableStateListOf<CalcSessionState>().apply { addAll(buildInitialSessions(initialState, initialSessions)) } }
    var activeIdx by rememberSaveable { mutableStateOf(initialActiveIndex.coerceIn(0, (sessions.size - 1).coerceAtLeast(0))) }
    var selectedTab by rememberSaveable { mutableStateOf(initialState.selectedBottomTab) }
    var variables by remember { mutableStateOf(initialVariables ?: initialState.variables) }
    var isStoreMode by rememberSaveable { mutableStateOf(initialState.isStoreMode) }
    var editingIdx by rememberSaveable { mutableStateOf<Int?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var showVarsDialog by rememberSaveable { mutableStateOf(false) }
    var showAddVarDialog by rememberSaveable { mutableStateOf(false) }
    var newVarName by rememberSaveable { mutableStateOf("") }
    var newVarValue by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current

    fun notifyChanged() = onStateChanged(sessions.map { SessionSnapshot(it.uuid, it.label, it.expression, it.result) }, variables, activeIdx)
    fun updateActive(input: TextFieldValue, result: String) {
        if (activeIdx in sessions.indices) { sessions[activeIdx] = sessions[activeIdx].copy(input = input, result = result); notifyChanged() }
    }
    fun handleVariable(name: String) {
        if (isStoreMode) {
            val v = sessions.getOrNull(activeIdx)?.result?.takeIf { it != "Error" } ?: return
            variables = variables.map { (k, old) -> if (k == name) k to v else k to old }; isStoreMode = false
        } else sessions.getOrNull(activeIdx)?.let { s -> insertCalcToken(s.input, name)?.let { updateActive(it, evalCalcExpression(it.text, variables)) } }
    }
    LaunchedEffect(insertValue) {
        insertValue?.let { value ->
            selectedTab = 0
            updateActive(TextFieldValue(value, TextRange(value.length)), evalCalcExpression(value, variables))
            onInserted()
        }
    }

    DualCalcTheme {
        if (selectedTab == 1) { ToolsScreen(onToolClick = onToolSelected, onBack = { selectedTab = 0 }); return@DualCalcTheme }
        if (selectedTab == 3) { FilesHomeScreen(onOpenCategory = onToolSelected, onOpenLocker = onOpenVault, onBack = { selectedTab = 0 }); return@DualCalcTheme }
        CalcMainContent(
            sessions = sessions, activeSessionIndex = activeIdx, variables = variables, isStoreMode = isStoreMode, selectedBottomTab = selectedTab,
            onExpressionValueChange = { if (it.text.length <= 200) updateActive(it, evalCalcExpression(it.text, variables)) },
            onSelectPane = { activeIdx = if (it && sessions.size > 1) 1 else 0 },
            onSelectSession = { if (it in sessions.indices) activeIdx = it },
            onSessionLongClick = { if (it in sessions.indices) { editingIdx = it; renameText = sessions[it].label } },
            onAddSession = {
                val n = (sessions.maxOfOrNull { it.id } ?: 0) + 1
                sessions.add(CalcSessionState(n, "Calc $n"))
                activeIdx = sessions.lastIndex
                notifyChanged()
                onAddSession()
            },
            onOpenHistory = onOpenHistory, onOpenMenu = { showVarsDialog = true }, onOpenVault = onOpenVault, onVariableClick = ::handleVariable,
            onToggleStoreMode = { newVarName = ""; newVarValue = sessions.getOrNull(activeIdx)?.result?.takeIf { it != "Error" } ?: ""; showAddVarDialog = true },
            onKeyPress = { key -> sessions.getOrNull(activeIdx)?.let { handleCalcKey(key, it, variables, context, ::updateActive, onOpenVault, onEvaluationCommitted) } },
            onBottomTabSelected = { notifyChanged(); selectedTab = it; if (it == 2) onOpenGames() else if (it == 4) onOpenMore() }, adSlot = adSlot
        )
        val validEditIdx = editingIdx?.takeIf { it in sessions.indices }
        CalcHostDialogs(
            showSessionDialog = validEditIdx != null, renameText = renameText, canDeleteSession = sessions.size > 1,
            onRenameTextChange = { renameText = it },
            onConfirmRename = { validEditIdx?.let { idx -> renameText.trim().takeIf { it.isNotEmpty() }?.let { sessions[idx] = sessions[idx].copy(label = it); notifyChanged() } }; editingIdx = null },
            onDeleteSession = { validEditIdx?.let { idx -> sessions.removeAt(idx); activeIdx = activeIdx.coerceIn(0, sessions.lastIndex); notifyChanged() }; editingIdx = null },
            onDismissSession = { editingIdx = null },
            showAddVarDialog = showAddVarDialog, newVarName = newVarName, newVarValue = newVarValue,
            onNewVarNameChange = { newVarName = it }, onNewVarValueChange = { newVarValue = it },
            onSaveVariable = { newVarName.trim().takeIf { it.isNotEmpty() }?.let { variables = upsertCalcVariable(variables, it, newVarValue.trim()); notifyChanged() }; showAddVarDialog = false },
            onDismissAddVar = { showAddVarDialog = false },
            showVariablesDialog = showVarsDialog, variables = variables, isStoreMode = isStoreMode,
            onSelectVariable = { handleVariable(it); showVarsDialog = false },
            onToggleStoreMode = { isStoreMode = !isStoreMode }, onDismissVariables = { showVarsDialog = false }
        )
    }
}
