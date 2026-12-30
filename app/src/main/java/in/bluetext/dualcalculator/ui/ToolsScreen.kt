package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.core.tools.registry.DeviceCapabilities
import `in`.bluetext.dualcalculator.core.tools.registry.ToolCategory
import `in`.bluetext.dualcalculator.core.tools.registry.ToolRegistry
import `in`.bluetext.dualcalculator.core.tools.registry.ToolSpec

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolsScreen(
    onToolClick: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val prefs = remember { context.getSharedPreferences("dc_tools_hub", Context.MODE_PRIVATE) }

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var infoTool by remember { mutableStateOf<ToolSpec?>(null) }
    var unavailableTool by remember { mutableStateOf<ToolSpec?>(null) }

    var pinnedIds by remember {
        mutableStateOf(
            prefs.getString("pinned_ids", null)
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: ToolRegistry.defaultPinnedIds
        )
    }
    var recentIds by remember {
        mutableStateOf(
            prefs.getString("recent_ids", "")
                .orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
        )
    }
    var collapsedCats by remember {
        mutableStateOf(
            prefs.getStringSet("collapsed_cats", emptySet())?.toSet() ?: emptySet()
        )
    }

    fun recordRecent(id: String) {
        val next = (listOf(id) + recentIds.filter { it != id }).take(8)
        recentIds = next
        prefs.edit().putString("recent_ids", next.joinToString(",")).apply()
    }

    fun togglePin(tool: ToolSpec) {
        val next = if (tool.id in pinnedIds) {
            pinnedIds.filter { it != tool.id }
        } else {
            (pinnedIds + tool.id).take(8)
        }
        pinnedIds = next
        prefs.edit().putString("pinned_ids", next.joinToString(",")).apply()
        val msg = if (tool.id in next) "Pinned ${tool.name}" else "Unpinned ${tool.name}"
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun openTool(tool: ToolSpec) {
        val supported = DeviceCapabilities.isAvailable(context, tool.hardware)
        if (!supported) {
            unavailableTool = tool
            return
        }
        if (tool.routeId != null) {
            recordRecent(tool.id)
            onToolClick(tool.routeId)
        } else {
            infoTool = tool
        }
    }

    val trimmed = query.trim()
    val filteredTools = remember(trimmed, selectedCategory) {
        ToolRegistry.allTools.filter { tool ->
            val matchesCat = selectedCategory == null || tool.category == selectedCategory
            val matchesQuery = trimmed.isEmpty() ||
                tool.name.contains(trimmed, ignoreCase = true) ||
                tool.shortDesc.contains(trimmed, ignoreCase = true) ||
                tool.keywords.contains(trimmed, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val mediaQuick = listOf(
        Triple("gallery", "Gallery", "🖼️"),
        Triple("video", "Video", "🎬"),
        Triple("music", "Music", "🎵"),
        Triple("browser", "Browser", "🌐")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Tools",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.onBackground
                )
                Text(
                    text = "${ToolRegistry.allTools.size} tools · long-press to pin",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.primaryContainer,
                modifier = Modifier.clickable { onBack() }
            ) {
                Text(
                    text = "Done",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search ${ToolRegistry.allTools.size} tools") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = colors.surfaceContainerLow,
                focusedContainerColor = colors.surfaceContainerLow,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = colors.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        // Category filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allSelected = selectedCategory == null
            Surface(
                modifier = Modifier.clickable { selectedCategory = null },
                shape = RoundedCornerShape(16.dp),
                color = if (allSelected) colors.primary else colors.surfaceContainerHigh
            ) {
                Text(
                    text = "All",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (allSelected) colors.onPrimary else colors.onSurface
                )
            }
            ToolCategory.entries.forEach { cat ->
                val isSel = selectedCategory == cat
                Surface(
                    modifier = Modifier.clickable { selectedCategory = if (isSel) null else cat },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSel) cat.mainColor else colors.surfaceContainerHigh
                ) {
                    Text(
                        text = cat.shortTitle,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSel) Color.White else colors.onSurface
                    )
                }
            }
        }

        // Media quick row (preserved from existing app)
        if (trimmed.isEmpty() && selectedCategory == null) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                mediaQuick.forEach { (id, label, emoji) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable { onToolClick(id) },
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(emoji, fontSize = 20.sp)
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Pinned row
            val pinnedTools = pinnedIds.mapNotNull { ToolRegistry.byId(it) }
            if (pinnedTools.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Pinned",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pinnedTools.forEach { tool ->
                        ToolTileCard(
                            tool = tool,
                            isDark = isDark,
                            supported = DeviceCapabilities.isAvailable(context, tool.hardware),
                            modifier = Modifier.width(102.dp),
                            onClick = { openTool(tool) },
                            onLongClick = { togglePin(tool) }
                        )
                    }
                }
            }

            // Recent row
            val recentTools = recentIds.mapNotNull { ToolRegistry.byId(it) }
            if (recentTools.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground
                    )
                    TextButton(onClick = {
                        recentIds = emptyList()
                        prefs.edit().remove("recent_ids").apply()
                    }) { Text("Clear") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    recentTools.forEach { tool ->
                        ToolTileCard(
                            tool = tool,
                            isDark = isDark,
                            supported = DeviceCapabilities.isAvailable(context, tool.hardware),
                            modifier = Modifier.width(102.dp),
                            onClick = { openTool(tool) },
                            onLongClick = { togglePin(tool) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Collapsible category sections
        ToolCategory.entries.forEach { category ->
            val catTools = filteredTools.filter { it.category == category }
            if (catTools.isEmpty()) return@forEach
            val isCollapsed = category.name in collapsedCats && trimmed.isEmpty() && selectedCategory == null

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val next = collapsedCats.toMutableSet()
                        if (!next.add(category.name)) next.remove(category.name)
                        collapsedCats = next
                        prefs.edit().putStringSet("collapsed_cats", next).apply()
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(category.mainColor, RoundedCornerShape(5.dp))
                    )
                    Text(
                        text = "${category.title} (${catTools.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground
                    )
                }
                Icon(
                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant
                )
            }

            if (!isCollapsed) {
                val rows = catTools.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTools ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTools.forEach { tool ->
                                ToolTileCard(
                                    tool = tool,
                                    isDark = isDark,
                                    supported = DeviceCapabilities.isAvailable(context, tool.hardware),
                                    modifier = Modifier.weight(1f),
                                    onClick = { openTool(tool) },
                                    onLongClick = { togglePin(tool) }
                                )
                            }
                            repeat(3 - rowTools.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (filteredTools.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tools match \"$trimmed\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    infoTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { infoTool = null },
            title = { Text(tool.name) },
            text = {
                Text(
                    "${tool.shortDesc}\n\n" +
                        "Category: ${tool.category.title}\n" +
                        "Status: Coming soon (scheduled in a later phase)."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    togglePin(tool)
                    infoTool = null
                }) {
                    Text(if (tool.id in pinnedIds) "Unpin" else "Pin Tool")
                }
            },
            dismissButton = {
                TextButton(onClick = { infoTool = null }) { Text("Close") }
            }
        )
    }

    unavailableTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { unavailableTool = null },
            title = { Text("Not on this device") },
            text = { Text(DeviceCapabilities.unavailableReason(tool.hardware)) },
            confirmButton = {
                TextButton(onClick = { unavailableTool = null }) { Text("OK") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolTileCard(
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

    Surface(
        modifier = modifier
            .alpha(if (supported) 1f else 0.48f)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = container
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.name,
                            tint = onContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                if (tool.batch) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd),
                        shape = RoundedCornerShape(6.dp),
                        color = tool.category.mainColor
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Batch",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(2.dp)
                                .size(11.dp)
                        )
                    }
                }
            }
            Text(
                text = tool.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (tool.isImplemented) FontWeight.Bold else FontWeight.Medium
                ),
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!supported) {
                Text(
                    text = "Not on device",
                    fontSize = 9.sp,
                    color = colors.error,
                    maxLines = 1
                )
            } else if (!tool.isImplemented) {
                Text(
                    text = "Soon",
                    fontSize = 9.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
