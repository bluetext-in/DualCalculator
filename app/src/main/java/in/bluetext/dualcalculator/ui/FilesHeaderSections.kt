package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.ui.components.ExpressiveSectionCard
import java.io.File

@Composable
internal fun FilesTopBar(
    title: String,
    itemCount: Int,
    gridMode: Boolean,
    onBack: () -> Unit,
    onDefaultTabClick: () -> Unit,
    onToggleGridMode: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$itemCount item(s)",
                style = typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onDefaultTabClick) {
            Text("Default", style = typography.labelMedium)
        }
        IconButton(onClick = onToggleGridMode) {
            Icon(
                imageVector = if (gridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                contentDescription = if (gridMode) "List view" else "Grid view",
                tint = colors.primary
            )
        }
    }
}

@Composable
internal fun FilesCategorySection(
    isQuickPage: Boolean,
    chips: List<FileCategoryChip>,
    selectedChip: String,
    onChipClick: (FileCategoryChip) -> Unit
) {
    if (isQuickPage) {
        val quickChips = chips.filter { it.id != "phone" }
        val rows = quickChips.chunked((quickChips.size + 1) / 2)
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { rowChips ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowChips.forEach { chip ->
                        FileCategoryTile(chip, selectedChip == chip.id, Modifier.weight(1f)) { onChipClick(chip) }
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            chips.forEach { chip ->
                FileCategoryTile(chip, selectedChip == chip.id, Modifier.widthIn(min = 66.dp)) { onChipClick(chip) }
            }
        }
    }
}

@Composable
internal fun FilesBreadcrumbBar(breadcrumbs: List<File>, rootDir: File, onDirSelected: (File) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        breadcrumbs.forEachIndexed { index, dir ->
            val isLast = index == breadcrumbs.lastIndex
            Surface(modifier = Modifier.combinedClickable(onClick = { onDirSelected(dir) }), shape = RoundedCornerShape(12.dp), color = if (isLast) colors.secondaryContainer else Color.Transparent) {
                Text(
                    text = if (dir.absolutePath == rootDir.absolutePath) "Internal" else dir.name,
                    style = typography.labelMedium.copy(fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium),
                    color = if (isLast) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), maxLines = 1
                )
            }
            if (!isLast) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun FilesAccessPromptCard(onGrantClick: () -> Unit) {
    ExpressiveSectionCard(
        title = "Allow File Access",
        subtitle = "Grant All Files Access to browse device folders and categories."
    ) {
        Button(onClick = onGrantClick, shape = RoundedCornerShape(16.dp)) { Text("Grant Access") }
    }
}

@Composable
internal fun FilesSearchField(query: String, isPhoneTab: Boolean, onQueryChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(if (isPhoneTab) "Search folders & files" else "Search files") },
        leadingIcon = { Icon(Icons.Rounded.Search, "Search", tint = colors.onSurfaceVariant) },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, "Clear search", tint = colors.onSurfaceVariant)
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = colors.surfaceContainerLow,
            focusedContainerColor = colors.surfaceContainerLow,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = colors.primary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
