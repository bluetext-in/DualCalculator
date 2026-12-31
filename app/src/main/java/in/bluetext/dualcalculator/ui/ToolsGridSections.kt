package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.core.tools.registry.DeviceCapabilities
import `in`.bluetext.dualcalculator.core.tools.registry.ToolCategory
import `in`.bluetext.dualcalculator.core.tools.registry.ToolSpec

@Composable
internal fun ToolsHorizontalStrip(
    tools: List<ToolSpec>,
    cardWidth: Dp,
    isDark: Boolean,
    onToolClick: (ToolSpec) -> Unit,
    onToolLongClick: (ToolSpec) -> Unit
) {
    val context = LocalContext.current
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        tools.forEach { tool ->
            ToolTileCard(
                tool = tool,
                isDark = isDark,
                supported = DeviceCapabilities.isAvailable(context, tool.hardware),
                modifier = Modifier.width(cardWidth).height(132.dp),
                onClick = { onToolClick(tool) },
                onLongClick = { onToolLongClick(tool) }
            )
        }
    }
}

@Composable
internal fun ToolsGridRows(
    tools: List<ToolSpec>,
    gridColumns: Int,
    isDark: Boolean,
    onToolClick: (ToolSpec) -> Unit,
    onToolLongClick: (ToolSpec) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tools.chunked(gridColumns).forEach { rowTools ->
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowTools.forEach { tool ->
                    ToolTileCard(
                        tool = tool,
                        isDark = isDark,
                        supported = DeviceCapabilities.isAvailable(context, tool.hardware),
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 122.dp),
                        onClick = { onToolClick(tool) },
                        onLongClick = { onToolLongClick(tool) }
                    )
                }
                repeat(gridColumns - rowTools.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun ToolsCategorySection(
    category: ToolCategory,
    catTools: List<ToolSpec>,
    gridColumns: Int,
    isDark: Boolean,
    isCollapsed: Boolean,
    isExpandedFull: Boolean,
    hasMore: Boolean,
    onToggleCollapse: () -> Unit,
    onToggleSeeAll: () -> Unit,
    onToolClick: (ToolSpec) -> Unit,
    onToolLongClick: (ToolSpec) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val chevron by animateFloatAsState(if (isCollapsed) 0f else 180f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "categoryChevron")
    val visibleTools = if (isExpandedFull) catTools else catTools.take(gridColumns)

    Row(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onToggleCollapse).padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Box(Modifier.size(10.dp).background(category.mainColor, CircleShape))
            Text("${category.title} (${catTools.size})", style = typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onBackground)
        }
        if (hasMore && !isCollapsed) {
            TextButton(onClick = onToggleSeeAll) { Text(if (isExpandedFull) "Show less" else "See all", style = typography.labelMedium) }
        }
        Icon(Icons.Rounded.ExpandMore, if (isCollapsed) "Expand" else "Collapse", tint = colors.onSurfaceVariant, modifier = Modifier.rotate(chevron))
    }
    AnimatedVisibility(
        visible = !isCollapsed,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + expandVertically(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium))
    ) {
        ToolsGridRows(visibleTools, gridColumns, isDark, onToolClick, onToolLongClick)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
internal fun ToolsComingSoonSection(
    soonTools: List<ToolSpec>,
    expanded: Boolean,
    gridColumns: Int,
    isDark: Boolean,
    onToggle: () -> Unit,
    onToolClick: (ToolSpec) -> Unit,
    onToolLongClick: (ToolSpec) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "soonChevron")
    Row(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onToggle).padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Coming soon (${soonTools.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSurfaceVariant)
        Icon(Icons.Rounded.ExpandMore, if (expanded) "Collapse" else "Expand", tint = colors.onSurfaceVariant, modifier = Modifier.rotate(chevron))
    }
    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + expandVertically(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium))
    ) {
        ToolsGridRows(soonTools, gridColumns, isDark, onToolClick, onToolLongClick)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
internal fun ToolsInfoDialogs(
    infoTool: ToolSpec?, isPinned: Boolean, unavailableTool: ToolSpec?,
    onTogglePin: (ToolSpec) -> Unit, onDismissInfo: () -> Unit, onDismissUnavailable: () -> Unit
) {
    infoTool?.let { tool ->
        AlertDialog(
            onDismissRequest = onDismissInfo,
            title = { Text(tool.name) },
            text = { Text("${tool.shortDesc}\n\nCategory: ${tool.category.title}\nStatus: Coming soon (scheduled in a later phase).") },
            confirmButton = { TextButton(onClick = { onTogglePin(tool); onDismissInfo() }) { Text(if (isPinned) "Unpin" else "Pin Tool") } },
            dismissButton = { TextButton(onClick = onDismissInfo) { Text("Close") } }
        )
    }
    unavailableTool?.let { tool ->
        AlertDialog(
            onDismissRequest = onDismissUnavailable,
            title = { Text("Not on this device") },
            text = { Text(DeviceCapabilities.unavailableReason(tool.hardware)) },
            confirmButton = { TextButton(onClick = onDismissUnavailable) { Text("OK") } }
        )
    }
}
