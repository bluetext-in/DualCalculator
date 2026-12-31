package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

@Composable
fun MainCalculatorScreen(
    uiState: CalculatorUiState,
    onSelectPane: (secondary: Boolean) -> Unit = {},
    onSelectSession: (index: Int) -> Unit = {},
    onSessionLongClick: (index: Int) -> Unit = {},
    onAddSession: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onOpenVault: () -> Unit = {},
    onVariableClick: (String) -> Unit = {},
    onToggleStoreMode: () -> Unit = {},
    onExpressionValueChange: (TextFieldValue) -> Unit = {},
    onKeyPress: (String) -> Unit = {},
    onBottomTabSelected: (Int) -> Unit = {},
    adSlot: @Composable () -> Unit = { DefaultAdSlotPlaceholder() }
) {
    val colors = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val widthClass = when {
            screenW < 600.dp -> WindowWidthClass.COMPACT
            screenW < 840.dp -> WindowWidthClass.MEDIUM
            else -> WindowWidthClass.EXPANDED
        }
        val heightClass = when {
            screenH < 480.dp -> WindowHeightClass.COMPACT
            screenH < 900.dp -> WindowHeightClass.MEDIUM
            else -> WindowHeightClass.EXPANDED
        }
        val isUltraCompact = screenW < 300.dp || (widthClass == WindowWidthClass.COMPACT && screenH < 420.dp)
        val useNavRail = widthClass != WindowWidthClass.COMPACT && !isUltraCompact
        val isTwoColumn = widthClass != WindowWidthClass.COMPACT &&
            (heightClass == WindowHeightClass.COMPACT || screenW > screenH * 1.15f)
        val showVariables = !isUltraCompact && (isTwoColumn || screenH >= 520.dp)
        val showScientific = !isUltraCompact && (isTwoColumn || screenH >= 500.dp)
        val showAdSlot = !isUltraCompact && screenH >= 340.dp

        val calcFocusRequester = remember { FocusRequester() }
        LaunchedEffect(uiState.selectedBottomTab) {
            if (uiState.selectedBottomTab == 0) runCatching { calcFocusRequester.requestFocus() }
        }

        val rootKeyModifier = Modifier
            .fillMaxSize()
            .focusRequester(calcFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.isCtrlPressed && event.key == Key.N) {
                    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) onAddSession()
                    return@onPreviewKeyEvent true
                }
                val mapped = mapHardwareCalcKey(event) ?: return@onPreviewKeyEvent false
                onKeyPress(mapped)
                true
            }

        Row(modifier = rootKeyModifier) {
            if (useNavRail) {
                CalculatorNavRail(
                    selectedTab = uiState.selectedBottomTab,
                    compactHeight = heightClass == WindowHeightClass.COMPACT,
                    onBottomTabSelected = onBottomTabSelected
                )
            }
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                val contentModifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isTwoColumn) 1280.dp else 720.dp)

                if (isTwoColumn) {
                    val hPad = if (widthClass == WindowWidthClass.EXPANDED) 16.dp else 10.dp
                    val vPad = if (heightClass == WindowHeightClass.COMPACT) 6.dp else 12.dp
                    val colGap = if (widthClass == WindowWidthClass.EXPANDED) 14.dp else 10.dp
                    val compactH = heightClass == WindowHeightClass.COMPACT
                    Row(
                        modifier = contentModifier.padding(horizontal = hPad, vertical = vPad),
                        horizontalArrangement = Arrangement.spacedBy(colGap)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.46f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SessionToolbarRow(uiState, compactH, onSelectSession, onSessionLongClick, onAddSession, onOpenHistory, onOpenMenu)
                            if (showVariables) VariablesRow(uiState.variables, compactH, onVariableClick, onToggleStoreMode)
                            DisplayCard(uiState, compactH, Modifier.weight(1f).fillMaxWidth(), onSelectSession, onExpressionValueChange)
                        }
                        Column(
                            modifier = Modifier.weight(0.54f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KeypadTray(Modifier.weight(1f).fillMaxWidth(), compactH, showScientific, onKeyPress, onOpenVault)
                            if (showAdSlot) AdBannerContainer(if (compactH) 44.dp else 50.dp, adSlot)
                        }
                    }
                } else {
                    val hPad = if (isUltraCompact) 4.dp else 10.dp
                    val sectionGap = when {
                        isUltraCompact -> 3.dp
                        screenH < 640.dp -> 4.dp
                        else -> 6.dp
                    }
                    val displayWeight = when {
                        isUltraCompact -> 0.28f
                        screenH < 640.dp -> 0.27f
                        heightClass == WindowHeightClass.EXPANDED -> 0.34f
                        else -> 0.30f
                    }
                    val compactP = screenH < 660.dp || isUltraCompact
                    Column(
                        modifier = contentModifier.padding(horizontal = hPad, vertical = if (isUltraCompact) 2.dp else 4.dp),
                        verticalArrangement = Arrangement.spacedBy(sectionGap)
                    ) {
                        if (!useNavRail && !isUltraCompact) {
                            TopNavigationBar(
                                selectedTab = uiState.selectedBottomTab,
                                barHeight = when {
                                    screenH < 620.dp -> 44.dp
                                    screenH < 760.dp -> 50.dp
                                    else -> 56.dp
                                },
                                onBottomTabSelected = onBottomTabSelected
                            )
                        }
                        if (!isUltraCompact) {
                            SessionToolbarRow(uiState, screenH < 660.dp, onSelectSession, onSessionLongClick, onAddSession, onOpenHistory, onOpenMenu)
                        }
                        if (showVariables) VariablesRow(uiState.variables, screenH < 700.dp, onVariableClick, onToggleStoreMode)
                        DisplayCard(uiState, compactP, Modifier.weight(displayWeight).fillMaxWidth(), onSelectSession, onExpressionValueChange)
                        KeypadTray(Modifier.weight(1f - displayWeight).fillMaxWidth(), compactP, showScientific, onKeyPress, onOpenVault)
                        if (showAdSlot) AdBannerContainer(if (screenH < 640.dp) 44.dp else 50.dp, adSlot)
                    }
                }
            }
        }
    }
}
