package `in`.bluetext.dualcalculator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.calc.ToolOutput

@Composable
internal fun ToolHeroCard(
    output: ToolOutput,
    emoji: String,
    feedbackText: String,
    accentColor: Color,
    strokeColor: Color
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    var bounceTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(output.heroText) { bounceTrigger++ }
    val popScale by animateFloatAsState(
        targetValue = if (bounceTrigger > 1) 1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "heroPop"
    )

    Surface(
        modifier = Modifier.fillMaxWidth().scale(popScale),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.5.dp, strokeColor)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedContent(
                    targetState = emoji,
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn())
                            .togetherWith(fadeOut())
                    },
                    label = "heroEmoji"
                ) { targetEmoji ->
                    Text(targetEmoji, fontSize = 26.sp)
                }
                Text(
                    text = feedbackText,
                    style = typography.labelLarge,
                    color = strokeColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedContent(
                targetState = output.heroText,
                transitionSpec = {
                    (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)))
                        .togetherWith(fadeOut())
                },
                label = "heroValue"
            ) { valueText ->
                Text(
                    text = valueText,
                    style = typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (output.detailText.isNotBlank()) {
                Text(text = output.detailText, style = typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}
