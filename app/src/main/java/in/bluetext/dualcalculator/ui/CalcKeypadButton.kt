package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp

@Composable
internal fun CalculatorKey(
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
