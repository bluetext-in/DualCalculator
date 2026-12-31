package `in`.bluetext.dualcalculator.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.TextFieldValue

@Composable
internal fun CalcMainContent(
    sessions: List<CalcSessionState>,
    activeSessionIndex: Int,
    variables: List<Pair<String, String>>,
    isStoreMode: Boolean,
    selectedBottomTab: Int,
    onExpressionValueChange: (TextFieldValue) -> Unit,
    onSelectPane: (Boolean) -> Unit,
    onSelectSession: (Int) -> Unit,
    onSessionLongClick: (Int) -> Unit,
    onAddSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenVault: () -> Unit,
    onVariableClick: (String) -> Unit,
    onToggleStoreMode: () -> Unit,
    onKeyPress: (String) -> Unit,
    onBottomTabSelected: (Int) -> Unit,
    adSlot: @Composable () -> Unit
) {
    val activeSession = sessions.getOrElse(activeSessionIndex) { sessions.first() }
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
        onExpressionValueChange = onExpressionValueChange,
        onSelectPane = onSelectPane,
        onSelectSession = onSelectSession,
        onSessionLongClick = onSessionLongClick,
        onAddSession = onAddSession,
        onOpenHistory = onOpenHistory,
        onOpenMenu = onOpenMenu,
        onOpenVault = onOpenVault,
        onVariableClick = onVariableClick,
        onToggleStoreMode = onToggleStoreMode,
        onKeyPress = onKeyPress,
        onBottomTabSelected = onBottomTabSelected,
        adSlot = adSlot
    )
}
