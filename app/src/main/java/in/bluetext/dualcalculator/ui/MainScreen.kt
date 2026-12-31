package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import kotlinx.coroutines.awaitCancellation

/**
 * Official Material 3 Window Size Class breakpoints (no extra dependency required).
 */
private enum class WindowWidthClass { COMPACT, MEDIUM, EXPANDED }
private enum class WindowHeightClass { COMPACT, MEDIUM, EXPANDED }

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

private val SCIENTIFIC_TOKENS = listOf(
    "√", "π", "e", "^", "!", "sin(", "cos(", "tan(", "log(", "ln("
)

private val STANDARD_KEY_ROWS = listOf(
    listOf("AC", "%", "÷", "⌫"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("()", "0", ".", "=")
)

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

        // Ultra-compact (watch / tiny narrow window) vs two-column (landscape phone, foldable, tablet, TV, car, desktop)
        val isUltraCompact = screenW < 300.dp || (widthClass == WindowWidthClass.COMPACT && screenH < 420.dp)
        val useNavRail = widthClass != WindowWidthClass.COMPACT && !isUltraCompact
        val isTwoColumn = widthClass != WindowWidthClass.COMPACT &&
            (heightClass == WindowHeightClass.COMPACT || screenW > screenH * 1.15f)

        val showVariables = !isUltraCompact && (isTwoColumn || screenH >= 520.dp)
        val showScientific = !isUltraCompact && (isTwoColumn || screenH >= 500.dp)
        val showAdSlot = !isUltraCompact && screenH >= 340.dp

        val calcFocusRequester = remember { FocusRequester() }
        LaunchedEffect(uiState.selectedBottomTab) {
            if (uiState.selectedBottomTab == 0) {
                runCatching { calcFocusRequester.requestFocus() }
            }
        }

        val rootKeyModifier = Modifier
            .fillMaxSize()
            .focusRequester(calcFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val mapped = when (event.key) {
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
                if (mapped != null) {
                    onKeyPress(mapped)
                    true
                } else {
                    false
                }
            }

        Row(modifier = rootKeyModifier) {
            if (useNavRail) {
                CalculatorNavRail(
                    selectedTab = uiState.selectedBottomTab,
                    compactHeight = heightClass == WindowHeightClass.COMPACT,
                    onBottomTabSelected = onBottomTabSelected
                )
            }

            // Center content with comfortable max width on ultra-wide desktop / TV monitors
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                val contentModifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isTwoColumn) 1280.dp else 720.dp)

                if (isTwoColumn) {
                    // TWO-COLUMN ADAPTIVE LAYOUT: Landscape phone, foldable, tablet, car, TV, desktop
                    val hPad = if (widthClass == WindowWidthClass.EXPANDED) 16.dp else 10.dp
                    val vPad = if (heightClass == WindowHeightClass.COMPACT) 6.dp else 12.dp
                    val colGap = if (widthClass == WindowWidthClass.EXPANDED) 14.dp else 10.dp

                    Row(
                        modifier = contentModifier.padding(horizontal = hPad, vertical = vPad),
                        horizontalArrangement = Arrangement.spacedBy(colGap)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SessionToolbarRow(
                                uiState = uiState,
                                compact = heightClass == WindowHeightClass.COMPACT,
                                onSelectSession = onSelectSession,
                                onSessionLongClick = onSessionLongClick,
                                onAddSession = onAddSession,
                                onOpenHistory = onOpenHistory,
                                onOpenMenu = onOpenMenu
                            )
                            if (showVariables) {
                                VariablesRow(
                                    variables = uiState.variables,
                                    compact = heightClass == WindowHeightClass.COMPACT,
                                    onVariableClick = onVariableClick,
                                    onToggleStoreMode = onToggleStoreMode
                                )
                            }
                            DisplayCard(
                                uiState = uiState,
                                compact = heightClass == WindowHeightClass.COMPACT,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                onSelectSession = onSelectSession,
                                onExpressionValueChange = onExpressionValueChange
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KeypadTray(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                compact = heightClass == WindowHeightClass.COMPACT,
                                showScientific = showScientific,
                                onKeyPress = onKeyPress,
                                onOpenVault = onOpenVault
                            )
                            if (showAdSlot) {
                                AdBannerContainer(
                                    height = if (heightClass == WindowHeightClass.COMPACT) 44.dp else 50.dp,
                                    adSlot = adSlot
                                )
                            }
                        }
                    }
                } else {
                    // SINGLE-COLUMN PROPORTIONAL LAYOUT: All portrait phones (4" to 7"), watches, narrow split-screen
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
                    val keypadWeight = 1f - displayWeight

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
                            SessionToolbarRow(
                                uiState = uiState,
                                compact = screenH < 660.dp,
                                onSelectSession = onSelectSession,
                                onSessionLongClick = onSessionLongClick,
                                onAddSession = onAddSession,
                                onOpenHistory = onOpenHistory,
                                onOpenMenu = onOpenMenu
                            )
                        }

                        if (showVariables) {
                            VariablesRow(
                                variables = uiState.variables,
                                compact = screenH < 700.dp,
                                onVariableClick = onVariableClick,
                                onToggleStoreMode = onToggleStoreMode
                            )
                        }

                        // PROPORTIONAL DISPLAY: Always guaranteed 27-34% of body height (never crushed!)
                        DisplayCard(
                            uiState = uiState,
                            compact = screenH < 660.dp || isUltraCompact,
                            modifier = Modifier
                                .weight(displayWeight)
                                .fillMaxWidth(),
                            onSelectSession = onSelectSession,
                            onExpressionValueChange = onExpressionValueChange
                        )

                        // PROPORTIONAL KEYPAD: Always fills its 66-73% share equally across all 5 rows
                        KeypadTray(
                            modifier = Modifier
                                .weight(keypadWeight)
                                .fillMaxWidth(),
                            compact = screenH < 660.dp || isUltraCompact,
                            showScientific = showScientific,
                            onKeyPress = onKeyPress,
                            onOpenVault = onOpenVault
                        )

                        if (showAdSlot) {
                            AdBannerContainer(
                                height = if (screenH < 640.dp) 44.dp else 50.dp,
                                adSlot = adSlot
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorNavRail(
    selectedTab: Int,
    compactHeight: Boolean,
    onBottomTabSelected: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val tabs = listOf(
        "Calc" to Icons.Rounded.Calculate,
        "Tools" to Icons.Rounded.GridView,
        "Games" to Icons.Rounded.SportsEsports,
        "Files" to Icons.Rounded.Folder,
        "Settings" to Icons.Rounded.Settings
    )
    NavigationRail(containerColor = colors.surfaceContainer) {
        Spacer(Modifier.weight(1f))
        tabs.forEachIndexed { index, (title, icon) ->
            NavigationRailItem(
                selected = selectedTab == index,
                onClick = { onBottomTabSelected(index) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        modifier = Modifier.size(if (compactHeight) 20.dp else 24.dp)
                    )
                },
                label = if (compactHeight) null else {
                    { Text(text = title, style = typography.labelSmall, maxLines = 1) }
                }
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun TopNavigationBar(
    selectedTab: Int,
    barHeight: Dp,
    onBottomTabSelected: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val tabs = listOf(
        "Calc" to Icons.Rounded.Calculate,
        "Tools" to Icons.Rounded.GridView,
        "Games" to Icons.Rounded.SportsEsports,
        "Files" to Icons.Rounded.Folder,
        "Settings" to Icons.Rounded.Settings
    )
    val showLabels = barHeight >= 48.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, (title, icon) ->
            val selected = selectedTab == index
            val weight by animateFloatAsState(
                targetValue = if (selected) 1.18f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "topNavWeight"
            )
            Surface(
                modifier = Modifier
                    .weight(weight)
                    .height(barHeight)
                    .clickable { onBottomTabSelected(index) },
                shape = RoundedCornerShape(if (selected) 18.dp else 14.dp),
                color = if (selected) colors.primary else colors.surfaceContainerHigh,
                tonalElevation = if (selected) 3.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.size(if (showLabels) 20.dp else 22.dp)
                    )
                    if (showLabels) {
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = title,
                            style = typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionToolbarRow(
    uiState: CalculatorUiState,
    compact: Boolean,
    onSelectSession: (Int) -> Unit,
    onSessionLongClick: (Int) -> Unit,
    onAddSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val btnSize = if (compact) 32.dp else 38.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val labels = uiState.sessionLabels.ifEmpty { listOf(uiState.primaryLabel, uiState.secondaryLabel) }
            labels.forEachIndexed { idx, label ->
                val selected = idx == uiState.activeSessionIndex
                val chipScale by animateFloatAsState(
                    targetValue = if (selected) 1.04f else 0.96f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "sessionScale"
                )
                val chipBg by animateColorAsState(
                    targetValue = if (selected) colors.primary else colors.surfaceContainerHigh,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "sessionBg"
                )
                val chipFg by animateColorAsState(
                    targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                    label = "sessionFg"
                )
                val chipCorner by animateDpAsState(
                    targetValue = if (selected) 20.dp else 13.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "sessionCorner"
                )
                Surface(
                    modifier = Modifier
                        .scale(chipScale)
                        .combinedClickable(
                            onClick = { onSelectSession(idx) },
                            onLongClick = { onSessionLongClick(idx) }
                        ),
                    shape = RoundedCornerShape(chipCorner),
                    color = chipBg,
                    tonalElevation = if (selected) 3.dp else 1.dp
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(
                            horizontal = if (compact) 12.dp else 15.dp,
                            vertical = if (compact) 6.dp else 8.dp
                        ),
                        style = if (compact) typography.labelMedium else typography.labelLarge,
                        color = chipFg,
                        maxLines = 1
                    )
                }
            }
        }
        ToolbarIconButton(text = "+", contentDescription = "New session", size = btnSize, onClick = onAddSession)
        ToolbarIconButton(text = "↺", contentDescription = "History", size = btnSize, onClick = onOpenHistory)
        ToolbarIconButton(text = "⋮", contentDescription = "More actions", size = btnSize, onClick = onOpenMenu)
    }
}

@Composable
private fun VariablesRow(
    variables: List<Pair<String, String>>,
    compact: Boolean,
    onVariableClick: (String) -> Unit,
    onToggleStoreMode: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        variables.forEach { (name, value) ->
            val hasValue = value.isNotBlank()
            Surface(
                modifier = Modifier.clickable { onVariableClick(name) },
                shape = RoundedCornerShape(12.dp),
                color = if (hasValue) colors.surfaceContainerHigh else colors.surfaceContainerLow
            ) {
                Text(
                    text = if (hasValue) "$name = $value" else name,
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 12.dp,
                        vertical = if (compact) 4.dp else 6.dp
                    ),
                    style = typography.labelMedium,
                    color = if (hasValue) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Surface(
            modifier = Modifier.clickable(onClick = onToggleStoreMode),
            shape = RoundedCornerShape(12.dp),
            color = colors.primaryContainer
        ) {
            Text(
                text = "VAR +",
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 4.dp else 6.dp
                ),
                style = typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DisplayCard(
    uiState: CalculatorUiState,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onSelectSession: (Int) -> Unit,
    onExpressionValueChange: (TextFieldValue) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Surface(
        modifier = modifier.pointerInput(uiState.activeSessionIndex, uiState.sessionLabels.size) {
            var totalDrag = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDrag = 0f },
                onDragEnd = {
                    val count = uiState.sessionLabels.size.coerceAtLeast(1)
                    if (totalDrag < -90f && uiState.activeSessionIndex < count - 1) {
                        onSelectSession(uiState.activeSessionIndex + 1)
                    } else if (totalDrag > 90f && uiState.activeSessionIndex > 0) {
                        onSelectSession(uiState.activeSessionIndex - 1)
                    }
                    totalDrag = 0f
                },
                onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
            )
        },
        shape = RoundedCornerShape(if (compact) 22.dp else 28.dp),
        color = colors.surfaceContainerLow
    ) {
        AnimatedContent(
            targetState = uiState.activeSessionIndex,
            transitionSpec = {
                val dir = if (targetState >= initialState) 1 else -1
                (slideInHorizontally(
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                ) { it / 2 * dir } + fadeIn())
                    .togetherWith(
                        slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 2 * dir } + fadeOut()
                    )
            },
            label = "sessionLiquidFlow"
        ) { pageIndex ->
            val cardKey = pageIndex
            // Scale expression and result proportionally to the ACTUAL rendered card height so text never clips!
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (compact) 14.dp else 22.dp,
                        vertical = if (compact) 8.dp else 14.dp
                    )
            ) {
                val cardH = maxHeight.value
                val expr = if (cardKey == uiState.activeSessionIndex) uiState.expression else uiState.expression
                val resultText = (if (cardKey == uiState.activeSessionIndex) uiState.result else uiState.result).ifBlank { "0" }

                val baseExprSp = (cardH * 0.19f).coerceIn(13f, 30f)
                val exprFontSize = when {
                    expr.length > 80 -> (baseExprSp * 0.62f).coerceAtLeast(12f)
                    expr.length > 40 -> (baseExprSp * 0.76f).coerceAtLeast(13f)
                    expr.length > 20 -> (baseExprSp * 0.88f).coerceAtLeast(14f)
                    else -> baseExprSp
                }.sp

                val baseResultSp = (cardH * 0.36f).coerceIn(20f, 60f)
                val resultFontSize = when {
                    resultText.length > 18 -> (baseResultSp * 0.50f).coerceAtLeast(16f)
                    resultText.length > 13 -> (baseResultSp * 0.65f).coerceAtLeast(18f)
                    resultText.length > 9 -> (baseResultSp * 0.80f).coerceAtLeast(20f)
                    else -> baseResultSp
                }.sp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    val exprScroll = rememberScrollState()
                    LaunchedEffect(expr.length) {
                        exprScroll.animateScrollTo(exprScroll.maxValue)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(exprScroll),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        @OptIn(ExperimentalComposeUiApi::class)
                        InterceptPlatformTextInput(
                            interceptor = { _, _ -> awaitCancellation() }
                        ) {
                            BasicTextField(
                                value = uiState.expressionValue,
                                onValueChange = onExpressionValueChange,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = typography.headlineMedium.copy(
                                    fontSize = exprFontSize,
                                    lineHeight = (exprFontSize.value * 1.2f).sp,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.End
                                ),
                                cursorBrush = SolidColor(colors.primary),
                                decorationBox = { innerTextField ->
                                    if (expr.isBlank()) {
                                        Text(
                                            text = "0",
                                            modifier = Modifier.fillMaxWidth(),
                                            style = typography.headlineMedium.copy(
                                                fontSize = exprFontSize,
                                                lineHeight = (exprFontSize.value * 1.2f).sp
                                            ),
                                            color = colors.onSurfaceVariant.copy(alpha = 0.4f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

                    val resultScroll = rememberScrollState()
                    LaunchedEffect(resultText) {
                        resultScroll.scrollTo(resultScroll.maxValue)
                    }
                    SelectionContainer {
                        Text(
                            text = resultText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(resultScroll),
                            style = typography.displayLarge.copy(
                                fontSize = resultFontSize,
                                lineHeight = (resultFontSize.value * 1.08f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.primary,
                            maxLines = 1,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadTray(
    modifier: Modifier = Modifier,
    compact: Boolean,
    showScientific: Boolean,
    onKeyPress: (String) -> Unit,
    onOpenVault: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val vaultThreshold = 420f
    var keypadDragY by remember { mutableFloatStateOf(0f) }
    val pullProgress = (keypadDragY / vaultThreshold).coerceIn(0f, 1f)
    val isVaultReady = pullProgress >= 1f
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(isVaultReady) {
        if (isVaultReady) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val animatedKeypadOffsetY by animateFloatAsState(
        targetValue = keypadDragY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "keypadPullDown"
    )

    Box(modifier = modifier) {
        // Hidden locker reveal indicator (visible as keypad slides down)
        if (animatedKeypadOffsetY > 6f) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .scale(0.65f + (0.35f * pullProgress) + if (isVaultReady) 0.1f else 0f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { pullProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = if (isVaultReady) colors.primary else colors.onSurfaceVariant,
                        trackColor = colors.surfaceContainerHigh,
                        strokeWidth = 3.dp
                    )
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = if (isVaultReady) colors.primary else colors.surfaceContainerHigh
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isVaultReady) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = "Hidden Vault",
                                tint = if (isVaultReady) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (isVaultReady) "Release to open Vault" else "Pull down for Vault",
                    style = typography.labelSmall,
                    color = if (isVaultReady) colors.primary else colors.onSurfaceVariant.copy(alpha = pullProgress)
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = animatedKeypadOffsetY }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (keypadDragY > vaultThreshold) {
                                onOpenVault()
                            }
                            keypadDragY = 0f
                        },
                        onDragCancel = { keypadDragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            keypadDragY = (keypadDragY + dragAmount).coerceIn(0f, 640f)
                        }
                    )
                },
            shape = RoundedCornerShape(if (compact) 24.dp else 30.dp),
            color = colors.primaryContainer
        ) {
            val trayPad = if (compact) 6.dp else 10.dp
            val rowGap = if (compact) 4.dp else 8.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(trayPad),
                verticalArrangement = Arrangement.spacedBy(rowGap)
            ) {
                if (showScientific) {
                    ScientificBarRow(
                        compact = compact,
                        onKeyPress = onKeyPress
                    )
                }

                // Every keypad row shares remaining height equally via weight(1f)!
                STANDARD_KEY_ROWS.forEach { row ->
                    var pressedKey by remember { mutableStateOf<String?>(null) }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(rowGap)
                    ) {
                        row.forEach { key ->
                            val isPressed = pressedKey == key
                            val keyWeight by animateFloatAsState(
                                targetValue = when {
                                    pressedKey == null -> 1f
                                    isPressed -> 1.28f
                                    else -> 0.91f
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "rowKeyWeight"
                            )
                            CalculatorKey(
                                label = key,
                                modifier = Modifier
                                    .weight(keyWeight)
                                    .fillMaxHeight(),
                                onPressedChange = { down ->
                                    pressedKey = if (down) key else if (pressedKey == key) null else pressedKey
                                },
                                onClick = { onKeyPress(key) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScientificBarRow(
    compact: Boolean,
    onKeyPress: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    var pressedSciToken by remember { mutableStateOf<String?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SCIENTIFIC_TOKENS.forEach { token ->
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            LaunchedEffect(isPressed) {
                pressedSciToken = if (isPressed) token else if (pressedSciToken == token) null else pressedSciToken
            }
            val sciScale by animateFloatAsState(
                targetValue = when {
                    pressedSciToken == null -> 1f
                    isPressed -> 1.10f
                    else -> 0.94f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "sciScale"
            )
            val sciBg by animateColorAsState(
                targetValue = if (isPressed) colors.primary else colors.surfaceContainerLowest.copy(alpha = 0.80f),
                label = "sciBg"
            )
            val sciFg by animateColorAsState(
                targetValue = if (isPressed) colors.onPrimary else colors.onPrimaryContainer,
                label = "sciFg"
            )
            Surface(
                modifier = Modifier
                    .scale(sciScale)
                    .clip(RoundedCornerShape(if (isPressed) 10.dp else 18.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onKeyPress(token) }
                    ),
                shape = RoundedCornerShape(if (isPressed) 10.dp else 18.dp),
                color = sciBg
            ) {
                Text(
                    text = token.removeSuffix("("),
                    modifier = Modifier.padding(
                        horizontal = if (compact) 11.dp else 14.dp,
                        vertical = if (compact) 4.dp else 8.dp
                    ),
                    style = if (compact) {
                        typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                    } else {
                        typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                    },
                    color = sciFg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AdBannerContainer(
    height: Dp,
    adSlot: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        adSlot()
    }
}

@Composable
private fun ToolbarIconButton(
    text: String,
    contentDescription: String,
    size: Dp = 38.dp,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier
            .size(size)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = colors.surfaceContainerHigh
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = typography.titleMedium,
                fontSize = if (size < 36.dp) 15.sp else 18.sp,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalculatorKey(
    label: String,
    modifier: Modifier = Modifier,
    onPressedChange: (Boolean) -> Unit = {},
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(isPressed) { onPressedChange(isPressed) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "keyScale"
    )
    val shape = if (isPressed) RoundedCornerShape(16.dp) else RoundedCornerShape(percent = 50)

    val (baseBg, fg) = when (label) {
        "=" -> colors.tertiaryContainer to colors.onTertiaryContainer
        "AC", "C", "⌫" -> colors.surfaceContainerHigh to colors.onSurface
        "÷", "×", "−", "+", "%", "()", "( )" -> colors.secondaryContainer to colors.onSecondaryContainer
        else -> colors.surfaceContainerLowest to colors.onSurface
    }
    val animatedBg by animateColorAsState(
        targetValue = if (isPressed) {
            if (label == "=") colors.tertiary.copy(alpha = 0.55f)
            else colors.primary.copy(alpha = 0.24f)
        } else {
            baseBg
        },
        label = "keyBg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.scale(scale),
        shape = shape,
        color = animatedBg,
        contentColor = fg,
        tonalElevation = if (isPressed) 2.dp else 0.dp,
        shadowElevation = 0.dp
    ) {
        // Scale label and icon proportionally to the actual rendered button size!
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val minSide = min(maxWidth, maxHeight).value
            val fontSize = when {
                label == "=" -> (minSide * 0.48f).coerceIn(16f, 36f).sp
                label == "AC" || label == "()" || label == "( )" -> (minSide * 0.34f).coerceIn(12f, 24f).sp
                else -> (minSide * 0.42f).coerceIn(14f, 30f).sp
            }
            val iconSize = (minSide * 0.38f).coerceIn(14f, 28.dp.value).dp

            if (isPressed) {
                Box(
                    modifier = Modifier
                        .size((minSide * 0.72f).dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.20f))
                )
            }

            if (label == "⌫") {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = fg,
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Text(
                    text = label,
                    style = typography.headlineMedium.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DefaultAdSlotPlaceholder() {
    Text(
        text = "Ad Space",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Preview(name = "Small 4\" Phone", widthDp = 320, heightDp = 568, showBackground = true)
@Preview(name = "Pixel 4", widthDp = 393, heightDp = 829, showBackground = true)
@Preview(name = "Medium Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Landscape Phone", widthDp = 829, heightDp = 393, showBackground = true)
@Preview(name = "Foldable Unfolded", widthDp = 673, heightDp = 841, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun MainCalculatorFormFactorPreviews() {
    DualCalcTheme(dynamicColor = false, darkTheme = false) {
        MainCalculatorScreen(uiState = CalculatorUiState(expression = "128 × 4 + 32", result = "544"))
    }
}

@Preview(name = "Calculator Dark", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun MainCalculatorScreenDarkPreview() {
    DualCalcTheme(dynamicColor = false, darkTheme = true) {
        MainCalculatorScreen(uiState = CalculatorUiState(expression = "69+69+32+69", result = "239"))
    }
}
