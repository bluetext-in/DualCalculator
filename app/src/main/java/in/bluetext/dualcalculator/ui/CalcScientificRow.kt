package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun ScientificBarRow(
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
