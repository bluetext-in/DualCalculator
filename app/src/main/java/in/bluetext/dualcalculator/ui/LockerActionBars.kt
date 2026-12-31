package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun LockerActionRow(
    itemCount: Int,
    isBin: Boolean,
    hasTrashedFiles: Boolean,
    sortMode: String,
    sortAscending: Boolean,
    selectionMode: Boolean,
    onCreateFolder: () -> Unit,
    onEmptyBin: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onToggleSelectionMode: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$itemCount item(s)",
            style = typography.labelMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (!isBin) {
            TextButton(onClick = onCreateFolder) { Text("+ Folder") }
        } else if (hasTrashedFiles) {
            TextButton(onClick = onEmptyBin) { Text("Empty Bin", color = colors.error) }
        }
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenSortSheet),
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", modifier = Modifier.size(16.dp))
                val label = when (sortMode) {
                    "name" -> "Name"
                    "size" -> "Size"
                    else -> "Newest"
                }
                Text("$label ${if (sortAscending) "↑" else "↓"}", style = typography.labelMedium)
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleSelectionMode(!selectionMode) }
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selectionMode,
                onCheckedChange = onToggleSelectionMode,
                modifier = Modifier.size(28.dp)
            )
            Text("Select", style = typography.labelMedium)
        }
    }
}

@Composable
internal fun LockerSelectionBar(
    selectedCount: Int,
    isBin: Boolean,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    onMoveToBin: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.primaryContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "$selectedCount selected",
                style = typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            if (isBin) {
                TextButton(onClick = onRestore) {
                    Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restore")
                }
                TextButton(onClick = onPermanentDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = colors.error)
                }
            } else {
                TextButton(onClick = onMoveToBin) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Move to Bin")
                }
            }
        }
    }
}
