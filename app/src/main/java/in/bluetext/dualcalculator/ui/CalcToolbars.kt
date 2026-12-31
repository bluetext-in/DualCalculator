package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SessionToolbarRow(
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
internal fun VariablesRow(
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
internal fun ToolbarIconButton(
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
