package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.awaitCancellation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.R
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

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
    val typography = MaterialTheme.typography

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val isExpanded = maxWidth >= 600.dp
        val isCompact = maxHeight < 700.dp
        val isLandscapePhone = maxWidth > maxHeight && maxHeight < 500.dp
        val keyHeight = when {
            maxHeight < 620.dp -> 40.dp
            maxHeight < 700.dp -> 46.dp
            maxHeight < 780.dp -> 60.dp
            else -> 74.dp
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded) {
                NavigationRail(
                    containerColor = colors.surfaceContainer,
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    val tabs = listOf(
                        "Calculator" to Icons.Rounded.Calculate,
                        "Tools" to Icons.Rounded.GridView,
                        "Games" to Icons.Rounded.SportsEsports,
                        "Files" to Icons.Rounded.Folder,
                        "Settings" to Icons.Rounded.Settings
                    )
                    Spacer(Modifier.weight(1f))
                    tabs.forEachIndexed { index, (title, icon) ->
                        NavigationRailItem(
                            selected = uiState.selectedBottomTab == index,
                            onClick = { onBottomTabSelected(index) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = title,
                                    style = typography.labelMedium
                                )
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }

            val calcFocusRequester = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
            androidx.compose.runtime.LaunchedEffect(uiState.selectedBottomTab) {
                if (uiState.selectedBottomTab == 0) {
                    runCatching { calcFocusRequester.requestFocus() }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(colors.background)
                    .statusBarsPadding()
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
                    .padding(top = 4.dp)
            ) {
                // 1. TOP NAVIGATION: 5 buttons (Icon above text label)
                if (isLandscapePhone) {
                    LandscapePhoneCalculator(
                        uiState = uiState,
                        onKeyPress = onKeyPress,
                        onTabSelect = onSelectSession,
                        onAddSession = onAddSession,
                        onOpenHistory = onOpenHistory,
                        onOpenMenu = onOpenMenu,
                        onOpenVariables = onToggleStoreMode,
                        onOpenVault = onOpenVault,
                        adSlot = adSlot
                    )
                } else {
                if (!isExpanded) Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        "Calc" to Icons.Rounded.Calculate,
                        "Tools" to Icons.Rounded.GridView,
                        "Games" to Icons.Rounded.SportsEsports,
                        "Files" to Icons.Rounded.Folder,
                        "Settings" to Icons.Rounded.Settings
                    )
                    tabs.forEachIndexed { index, (title, icon) ->
                        val selected = uiState.selectedBottomTab == index
                        val weight by animateFloatAsState(
                            targetValue = if (selected) 1.22f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "topNavWeight"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(weight)
                                .height(if (isCompact) 44.dp else 58.dp)
                                .clickable { onBottomTabSelected(index) },
                            shape = RoundedCornerShape(if (selected) 20.dp else 16.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHigh,
                            tonalElevation = if (selected) 4.dp else 1.dp,
                            shadowElevation = if (selected) 4.dp else 1.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 2.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = title,
                                    style = typography.labelMedium.copy(fontSize = 10.sp),
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2. SEPARATE FLOATING SESSIONS: [Calc 1]  [Calc 2]  ...  [+]  [↺] [⋮]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val labels = uiState.sessionLabels.ifEmpty { listOf(uiState.primaryLabel, uiState.secondaryLabel) }
                        labels.forEachIndexed { idx, label ->
                            val selected = idx == uiState.activeSessionIndex
                            val chipScale by animateFloatAsState(
                                targetValue = if (selected) 1.06f else 0.96f,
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
                                targetValue = if (selected) 22.dp else 14.dp,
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
                                tonalElevation = if (selected) 4.dp else 1.dp,
                                shadowElevation = if (selected) 4.dp else 1.dp
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                    style = typography.labelLarge,
                                    color = chipFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    ToolbarIconButton(text = "+", contentDescription = "New session", onClick = onAddSession)
                    ToolbarIconButton(text = "↺", contentDescription = "History", onClick = onOpenHistory)
                    ToolbarIconButton(text = "⋮", contentDescription = "More actions", onClick = onOpenMenu)
                }

                // 2b. VARIABLES ROW (hidden on compact screens for breathing room)
                if (!isCompact) Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.variables.forEach { (name, value) ->
                        val hasValue = value.isNotBlank()
                        Surface(
                            modifier = Modifier.clickable { onVariableClick(name) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (hasValue) colors.surfaceContainerHigh else colors.surfaceContainerLow
                        ) {
                            Text(
                                text = if (hasValue) "$name = $value" else name,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = typography.labelMedium,
                                color = if (hasValue) colors.onSurface else colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.clickable(onClick = onToggleStoreMode),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryContainer
                    ) {
                        Text(
                            text = "VAR +",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }

                // 3. CALCULATION SCREEN (swipe left/right to switch sessions with liquid slide)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .pointerInput(uiState.activeSessionIndex, uiState.sessionLabels.size) {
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
                                onHorizontalDrag = { _, dragAmount ->
                                    totalDrag += dragAmount
                                }
                            )
                        },
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerLow
                ) {
                    AnimatedContent(
                        targetState = uiState.activeSessionIndex,
                        transitionSpec = {
                            val dir = if (targetState >= initialState) 1 else -1
                            (slideInHorizontally(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) { it / 2 * dir } + fadeIn())
                                .togetherWith(slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 2 * dir } + fadeOut())
                        },
                        label = "sessionLiquidFlow"
                    ) { pageIndex ->
                        val expr = if (pageIndex == uiState.activeSessionIndex) uiState.expression else uiState.expression
                        val res = if (pageIndex == uiState.activeSessionIndex) uiState.result else uiState.result
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (isCompact) 18.dp else 24.dp,
                                    vertical = if (isCompact) 8.dp else 18.dp
                                ),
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
                                            fontSize = when {
                                                expr.length > 80 -> if (isCompact) 14.sp else 18.sp
                                                expr.length > 40 -> if (isCompact) 17.sp else 22.sp
                                                expr.length > 20 -> if (isCompact) 20.sp else 26.sp
                                                else -> if (isCompact) 22.sp else 32.sp
                                            },
                                            lineHeight = when {
                                                expr.length > 80 -> if (isCompact) 18.sp else 24.sp
                                                expr.length > 40 -> if (isCompact) 22.sp else 28.sp
                                                expr.length > 20 -> if (isCompact) 25.sp else 32.sp
                                                else -> if (isCompact) 26.sp else 38.sp
                                            },
                                            color = colors.onSurfaceVariant,
                                            textAlign = TextAlign.End
                                        ),
                                        cursorBrush = SolidColor(colors.primary),
                                        decorationBox = { innerTextField ->
                                            if (expr.isBlank()) {
                                                Text(
                                                    text = "0",
                                                    modifier = Modifier.fillMaxWidth(),
                                                    style = typography.headlineMedium.copy(fontSize = if (isCompact) 22.sp else 32.sp),
                                                    color = colors.onSurfaceVariant.copy(alpha = 0.4f),
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 6.dp))
                            val resultText = res.ifBlank { "0" }
                            val resultSize = when {
                                resultText.length > 20 -> if (isCompact) 18.sp else 22.sp
                                resultText.length > 16 -> if (isCompact) 22.sp else 26.sp
                                resultText.length > 12 -> if (isCompact) 26.sp else 34.sp
                                resultText.length > 8 -> if (isCompact) 32.sp else 46.sp
                                else -> if (isCompact) 38.sp else 62.sp
                            }
                            val resultScroll = rememberScrollState()
                            LaunchedEffect(resultText) {
                                resultScroll.scrollTo(resultScroll.maxValue)
                            }
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                Text(
                                    text = resultText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(resultScroll),
                                    style = typography.displayLarge.copy(fontSize = resultSize),
                                    color = colors.primary,
                                    maxLines = 1,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }

                // 4. KEYPAD (5x4 M3 Expressive morphing tray — pull down to reveal MIUI-style hidden locker)
                val vaultThreshold = 460f
                var keypadDragY by remember { mutableStateOf(0f) }
                val pullProgress = (keypadDragY / vaultThreshold).coerceIn(0f, 1f)
                val isVaultReady = pullProgress >= 1f
                val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
                LaunchedEffect(isVaultReady) {
                    if (isVaultReady) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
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
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Hidden locker reveal indicator (visible as keypad slides down)
                    if (animatedKeypadOffsetY > 6f) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(0.65f + (0.35f * pullProgress) + if (isVaultReady) 0.1f else 0f),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    progress = { pullProgress },
                                    modifier = Modifier.fillMaxSize(),
                                    color = if (isVaultReady) colors.primary else colors.onSurfaceVariant,
                                    trackColor = colors.surfaceContainerHigh,
                                    strokeWidth = 3.dp
                                )
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = CircleShape,
                                    color = if (isVaultReady) colors.primary else colors.surfaceContainerHigh
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isVaultReady) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                            contentDescription = "Hidden Vault",
                                            tint = if (isVaultReady) colors.onPrimary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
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
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .graphicsLayer {
                                translationY = animatedKeypadOffsetY
                            }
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
                                        keypadDragY = (keypadDragY + dragAmount).coerceIn(0f, 680f)
                                    }
                                )
                            },
                        shape = RoundedCornerShape(32.dp),
                        color = colors.primaryContainer
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Scrollable scientific row (hidden on compact screens for breathing room)
                        if (!isCompact) {
                        val scientificTokens = listOf(
                            "√", "π", "e", "^", "!", "sin(", "cos(", "tan(", "log(", "ln("
                        )
                        var pressedSciToken by remember { mutableStateOf<String?>(null) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            scientificTokens.forEach { token ->
                                val interactionSource = remember { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                LaunchedEffect(isPressed) {
                                    pressedSciToken = if (isPressed) token else if (pressedSciToken == token) null else pressedSciToken
                                }
                                val sciScale by animateFloatAsState(
                                    targetValue = when {
                                        pressedSciToken == null -> 1f
                                        isPressed -> 1.12f
                                        else -> 0.92f
                                    },
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "sciScale"
                                )
                                val sciHorizPad by animateDpAsState(
                                    targetValue = if (isPressed) 22.dp else 15.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "sciPad"
                                )
                                val sciCorner by animateDpAsState(
                                    targetValue = if (isPressed) 10.dp else 20.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "sciCorner"
                                )
                                val sciBg by animateColorAsState(
                                    targetValue = if (isPressed) colors.primary else colors.surfaceContainerLowest.copy(alpha = 0.78f),
                                    label = "sciBg"
                                )
                                val sciFg by animateColorAsState(
                                    targetValue = if (isPressed) colors.onPrimary else colors.onPrimaryContainer,
                                    label = "sciFg"
                                )
                                Surface(
                                    modifier = Modifier
                                        .scale(sciScale)
                                        .clip(RoundedCornerShape(sciCorner))
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null,
                                            onClick = { onKeyPress(token) }
                                        ),
                                    shape = RoundedCornerShape(sciCorner),
                                    color = sciBg
                                ) {
                                    Text(
                                        text = token.removeSuffix("("),
                                        modifier = Modifier.padding(horizontal = sciHorizPad, vertical = 9.dp),
                                        style = typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = sciFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        }

                        val standardRows = listOf(
                            listOf("AC", "%", "÷", "⌫"),
                            listOf("7", "8", "9", "×"),
                            listOf("4", "5", "6", "−"),
                            listOf("1", "2", "3", "+"),
                            listOf("()", "0", ".", "=")
                        )
                        standardRows.forEach { row ->
                            var pressedKey by remember { mutableStateOf<String?>(null) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { key ->
                                    val isPressed = pressedKey == key
                                    val keyWeight by animateFloatAsState(
                                        targetValue = when {
                                            pressedKey == null -> 1f
                                            isPressed -> 1.38f
                                            else -> 0.87f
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
                                            .height(keyHeight),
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

                // 5. AD BANNER AT THE VERY BOTTOM
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainerLow)
                        .height(50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    adSlot()
                }
                }
            }
        }
    }
}

@Composable
private fun LandscapePhoneCalculator(
    uiState: CalculatorUiState,
    onKeyPress: (String) -> Unit,
    onTabSelect: (Int) -> Unit,
    onAddSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenVariables: () -> Unit,
    onOpenVault: () -> Unit,
    adSlot: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val standardRows = listOf(
        listOf("AC", "%", "÷", "⌫"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("()", "0", ".", "=")
    )
    val sciTokens = listOf("√(", "π", "e", "^", "!", "sin(", "cos(", "tan(", "ln(", "log(")

    Row(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // LEFT COLUMN: session tabs, variables, display (weight 1f)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val labels = uiState.sessionLabels.ifEmpty { listOf(uiState.primaryLabel, uiState.secondaryLabel) }
                    labels.forEachIndexed { idx, label ->
                        PaneTabChip(
                            label = label,
                            selected = idx == uiState.activeSessionIndex,
                            onClick = { onTabSelect(idx) }
                        )
                    }
                }
                TextButton(onClick = onAddSession, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("+") }
                TextButton(onClick = onOpenHistory, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("↺") }
                TextButton(onClick = onOpenMenu, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("⋮") }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                uiState.variables.forEach { (k, v) ->
                    Surface(
                        modifier = Modifier.clickable { onKeyPress(k) },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceContainerHigh
                    ) {
                        Text(
                            text = if (v.isBlank()) k else "$k=$v",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = typography.labelSmall,
                            color = colors.onSurface,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    modifier = Modifier.clickable { onOpenVariables() },
                    shape = RoundedCornerShape(10.dp),
                    color = colors.primaryContainer
                ) {
                    Text(
                        text = "VAR+",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = typography.labelSmall,
                        color = colors.onPrimaryContainer,
                        maxLines = 1
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = uiState.expression.ifBlank { "0" },
                        style = typography.titleMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = uiState.result.ifBlank { "0" },
                        style = typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        // RIGHT COLUMN: scientific row, flexible keypad (weight 1f), ad slot
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sciTokens.forEach { token ->
                    Surface(
                        modifier = Modifier.clickable { onKeyPress(token) },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer
                    ) {
                        Text(
                            text = token.removeSuffix("("),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = typography.labelMedium,
                            color = colors.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var dragSum = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragSum = 0f },
                            onVerticalDrag = { _, dragAmount -> dragSum += dragAmount },
                            onDragEnd = { if (dragSum > 140f) onOpenVault() }
                        )
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                standardRows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { key ->
                            val isAccent = key == "="
                            val isOp = key in setOf("AC", "%", "÷", "×", "−", "+", "⌫")
                            val bg = when {
                                isAccent -> colors.primary
                                isOp -> colors.secondaryContainer
                                else -> colors.surfaceContainerHigh
                            }
                            val fg = when {
                                isAccent -> colors.onPrimary
                                isOp -> colors.onSecondaryContainer
                                else -> colors.onSurface
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { onKeyPress(key) },
                                shape = RoundedCornerShape(12.dp),
                                color = bg
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = fg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                adSlot()
            }
        }
    }
}

@Composable
private fun PaneTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) colors.primary else Color.Transparent
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            style = typography.labelLarge,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariant
        )
    }
}

@Composable
private fun ToolbarIconButton(
    text: String,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = colors.surfaceContainerHigh
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = typography.titleMedium,
                fontSize = 18.sp,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScientificRowKey(
    label: String,
    isBackspace: Boolean,
    modifier: Modifier = Modifier,
    onPressedChange: (Boolean) -> Unit = {},
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(isPressed) { onPressedChange(isPressed) }

    val corner by animateDpAsState(
        targetValue = if (isPressed) 12.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sciCorner"
    )
    val bg by animateColorAsState(
        targetValue = when {
            isPressed -> colors.primary.copy(alpha = 0.25f)
            else -> Color.Transparent
        },
        label = "sciBg"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isBackspace) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = label,
                style = typography.titleLarge,
                color = colors.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun CalculatorKey(
    label: String,
    isWidePill: Boolean = false,
    modifier: Modifier = Modifier,
    onPressedChange: (Boolean) -> Unit = {},
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(isPressed) { onPressedChange(isPressed) }

    // Morph circular keys into rounded squares on press (exact Material 3 Expressive behavior)
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 18.dp else 40.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "keyCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "keyScale"
    )

    val (baseBg, fg) = when (label) {
        "=" -> colors.tertiaryContainer to colors.onTertiaryContainer
        "AC", "C", "⌫" -> colors.surfaceContainerHigh to colors.onSurface
        "÷", "×", "−", "+", "%", "()", "( )" -> colors.secondaryContainer to colors.onSecondaryContainer
        else -> colors.surfaceContainerLowest to colors.onSurface
    }
    // Purple touch indicator tint blended into key on press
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
        shape = RoundedCornerShape(cornerRadius),
        color = animatedBg,
        contentColor = fg,
        tonalElevation = if (isPressed) 2.dp else 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Subtle purple circular touch indicator ring when pressed
            if (isPressed && !isWidePill) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.24f))
                )
            }
            if (label == "⌫") {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = fg,
                    modifier = Modifier.size(26.dp)
                )
            } else {
                Text(
                    text = label,
                    style = when {
                        label == "=" -> typography.displayMedium.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                        label == "AC" || label == "()" || label == "( )" -> typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        else -> typography.headlineMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    },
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

@Preview(name = "Calculator Light (Image Colors)", showSystemUi = true)
@Composable
private fun MainCalculatorScreenPreview() {
    DualCalcTheme(dynamicColor = false, darkTheme = false) {
        MainCalculatorScreen(uiState = CalculatorUiState(expression = "69+69+32+69", result = "239"))
    }
}

@Preview(name = "Calculator Dark", showSystemUi = true)
@Composable
private fun MainCalculatorScreenDarkPreview() {
    DualCalcTheme(dynamicColor = false, darkTheme = true) {
        MainCalculatorScreen(uiState = CalculatorUiState(expression = "69+69+32+69", result = "239"))
    }
}
