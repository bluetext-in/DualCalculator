package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.core.tools.registry.DeviceCapabilities
import `in`.bluetext.dualcalculator.core.tools.registry.ToolCategory
import `in`.bluetext.dualcalculator.core.tools.registry.ToolRegistry
import `in`.bluetext.dualcalculator.core.tools.registry.ToolSpec

@Composable
fun ToolsScreen(
    onToolClick: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val isDark = isSystemInDarkTheme()
    val prefs = remember { context.getSharedPreferences("dc_tools_hub", Context.MODE_PRIVATE) }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryName?.let { n -> ToolCategory.entries.firstOrNull { it.name == n } }
    var infoTool by remember { mutableStateOf<ToolSpec?>(null) }
    var unavailableTool by remember { mutableStateOf<ToolSpec?>(null) }
    var pinnedIds by remember { mutableStateOf(prefs.getString("pinned_ids", null)?.split(",")?.filter { it.isNotBlank() } ?: ToolRegistry.defaultPinnedIds) }
    var recentIds by remember { mutableStateOf(prefs.getString("recent_ids", "").orEmpty().split(",").filter { it.isNotBlank() }) }
    var collapsedCats by remember { mutableStateOf(prefs.getStringSet("collapsed_cats", emptySet())?.toSet() ?: emptySet()) }
    var expandedFullCats by remember { mutableStateOf(emptySet<String>()) }
    var showComingSoon by rememberSaveable { mutableStateOf(false) }

    fun togglePin(tool: ToolSpec) {
        val next = if (tool.id in pinnedIds) pinnedIds.filter { it != tool.id } else (pinnedIds + tool.id).take(8)
        pinnedIds = next; prefs.edit().putString("pinned_ids", next.joinToString(",")).apply()
        Toast.makeText(context, if (tool.id in next) "Pinned ${tool.name}" else "Unpinned ${tool.name}", Toast.LENGTH_SHORT).show()
    }
    fun openTool(tool: ToolSpec) {
        if (!DeviceCapabilities.isAvailable(context, tool.hardware)) { unavailableTool = tool; return }
        if (tool.routeId != null) {
            val next = (listOf(tool.id) + recentIds.filter { it != tool.id }).take(8)
            recentIds = next; prefs.edit().putString("recent_ids", next.joinToString(",")).apply()
            onToolClick(tool.routeId)
        } else infoTool = tool
    }

    val trimmed = query.trim()
    val liveCount = remember { ToolRegistry.allTools.count { it.isImplemented } }
    val soonCount = remember { ToolRegistry.allTools.count { !it.isImplemented } }
    val liveCategories = remember { ToolCategory.entries.filter { cat -> ToolRegistry.allTools.any { it.category == cat && it.isImplemented } } }
    val filteredTools = remember(trimmed, selectedCategory) {
        ToolRegistry.allTools.filter { t ->
            (selectedCategory == null || t.category == selectedCategory) &&
                (trimmed.isEmpty() || t.name.contains(trimmed, true) || t.shortDesc.contains(trimmed, true) || t.keywords.contains(trimmed, true))
        }
    }
    val filteredLive = remember(filteredTools) { filteredTools.filter { it.isImplemented } }
    val filteredSoon = remember(filteredTools) { filteredTools.filter { !it.isImplemented } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        val gridColumns = ((maxWidth - 32.dp) / 112.dp).toInt().coerceIn(3, 6)
        val pinnedCardWidth = if (maxWidth >= 600.dp) 124.dp else 108.dp
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 1080.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tools", style = typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold), color = colors.onBackground)
                    Text("$liveCount ready · $soonCount soon · long-press to pin", style = typography.labelSmall, color = colors.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onBack, shape = CircleShape) { Text("Done", style = typography.labelLarge) }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Search $liveCount tools…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, "Search") },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Rounded.Close, "Clear") } },
                singleLine = true, shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = colors.surfaceContainerLow, focusedContainerColor = colors.surfaceContainerLow, unfocusedBorderColor = Color.Transparent, focusedBorderColor = colors.primary),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategoryName = null }, label = { Text("All", maxLines = 1) }, shape = CircleShape, border = null,
                    colors = FilterChipDefaults.filterChipColors(containerColor = colors.surfaceContainerHigh, selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary))
                liveCategories.forEach { cat ->
                    val sel = selectedCategory == cat
                    FilterChip(selected = sel, onClick = { selectedCategoryName = if (sel) null else cat.name }, label = { Text(cat.shortTitle, maxLines = 1) }, shape = CircleShape, border = null,
                        colors = FilterChipDefaults.filterChipColors(containerColor = colors.surfaceContainerHigh, selectedContainerColor = cat.mainColor, selectedLabelColor = Color.White))
                }
            }
            if (trimmed.isEmpty() && selectedCategory == null) {
                val pinnedTools = pinnedIds.mapNotNull { ToolRegistry.byId(it) }
                if (pinnedTools.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.PushPin, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Text("Pinned", style = typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onBackground)
                    }
                    Spacer(Modifier.height(8.dp))
                    ToolsHorizontalStrip(pinnedTools, pinnedCardWidth, isDark, ::openTool, ::togglePin)
                }
                val recentTools = recentIds.filter { it !in pinnedIds }.mapNotNull { ToolRegistry.byId(it) }
                if (recentTools.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Recent", style = typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onBackground)
                        TextButton({ recentIds = emptyList(); prefs.edit().remove("recent_ids").apply() }) { Text("Clear") }
                    }
                    ToolsHorizontalStrip(recentTools, pinnedCardWidth, isDark, ::openTool, ::togglePin)
                }
            }
            Spacer(Modifier.height(14.dp))
            ToolCategory.entries.forEach { category ->
                val catTools = filteredLive.filter { it.category == category }
                if (catTools.isEmpty()) return@forEach
                val filtering = trimmed.isNotEmpty() || selectedCategory != null
                ToolsCategorySection(
                    category = category, catTools = catTools, gridColumns = gridColumns, isDark = isDark,
                    isCollapsed = category.name in collapsedCats && !filtering,
                    isExpandedFull = category.name in expandedFullCats || filtering,
                    hasMore = catTools.size > gridColumns && !filtering,
                    onToggleCollapse = {
                        val next = collapsedCats.toMutableSet(); if (!next.add(category.name)) next.remove(category.name)
                        collapsedCats = next; prefs.edit().putStringSet("collapsed_cats", next).apply()
                    },
                    onToggleSeeAll = { expandedFullCats = if (category.name in expandedFullCats) expandedFullCats - category.name else expandedFullCats + category.name },
                    onToolClick = ::openTool, onToolLongClick = ::togglePin
                )
            }
            if (filteredSoon.isNotEmpty()) ToolsComingSoonSection(
                filteredSoon, showComingSoon || trimmed.isNotEmpty(), gridColumns, isDark,
                onToggle = { showComingSoon = !showComingSoon }, onToolClick = ::openTool, onToolLongClick = ::togglePin
            )
            if (filteredTools.isEmpty()) Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                Text("No tools match \"$trimmed\"", style = typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    ToolsInfoDialogs(infoTool, infoTool?.id in pinnedIds, unavailableTool, ::togglePin, { infoTool = null }, { unavailableTool = null })
}
