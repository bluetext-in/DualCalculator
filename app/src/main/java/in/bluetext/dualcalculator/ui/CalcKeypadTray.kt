package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
internal fun KeypadTray(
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
                            if (keypadDragY > vaultThreshold) onOpenVault()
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
                modifier = Modifier.fillMaxSize().padding(trayPad),
                verticalArrangement = Arrangement.spacedBy(rowGap)
            ) {
                if (showScientific) {
                    ScientificBarRow(compact = compact, onKeyPress = onKeyPress)
                }
                STANDARD_KEY_ROWS.forEach { row ->
                    var pressedKey by remember { mutableStateOf<String?>(null) }
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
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
                                modifier = Modifier.weight(keyWeight).fillMaxHeight(),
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
