package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.core.tools.registry.ToolSpec

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ToolTileCard(
    tool: ToolSpec,
    isDark: Boolean,
    supported: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container = if (isDark) tool.category.darkContainer else tool.category.lightContainer
    val onContainer = if (isDark) Color.White else Color(0xFF14181F)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "toolTileScale"
    )
    val cardCorner by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 22.dp,
        animationSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium),
        label = "toolTileCorner"
    )
    val iconCorner by animateDpAsState(
        targetValue = if (isPressed) 26.dp else 18.dp,
        animationSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium),
        label = "toolIconCorner"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .alpha(if (supported) 1f else 0.48f)
            .clip(RoundedCornerShape(cardCorner))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(cardCorner),
        color = colors.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Top)
        ) {
            Box {
                Surface(modifier = Modifier.size(52.dp), shape = RoundedCornerShape(iconCorner), color = container) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(tool.icon, contentDescription = tool.name, tint = onContainer, modifier = Modifier.size(26.dp))
                    }
                }
                if (tool.batch) {
                    Surface(modifier = Modifier.align(Alignment.TopEnd), shape = CircleShape, color = tool.category.mainColor) {
                        Icon(Icons.Rounded.Layers, contentDescription = "Batch", tint = Color.White, modifier = Modifier.padding(3.dp).size(10.dp))
                    }
                }
            }
            Text(
                text = tool.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (tool.isImplemented) FontWeight.Bold else FontWeight.Medium),
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!supported) {
                Text("Not on device", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = colors.error, maxLines = 1)
            } else if (!tool.isImplemented) {
                Text("Soon", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = colors.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
