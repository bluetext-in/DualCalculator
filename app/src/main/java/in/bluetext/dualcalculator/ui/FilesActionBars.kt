package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun FilesSelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.primaryContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$selectedCount selected",
                style = typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onPrimaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onToggleSelectAll) {
                    Text(if (allSelected) "None" else "All")
                }
                TextButton(enabled = selectedCount > 0, onClick = onShare) {
                    Text("Share")
                }
                TextButton(enabled = selectedCount > 0, onClick = onDelete) {
                    Text("Delete", color = colors.error)
                }
                TextButton(onClick = onDone) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
internal fun FilesSortSelectBar(
    itemCount: Int,
    isPhoneTab: Boolean,
    sortMode: String,
    sortAscending: Boolean,
    onCreateFolder: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onEnterSelection: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$itemCount item(s)",
            style = typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPhoneTab) {
                TextButton(onClick = onCreateFolder) { Text("+ Folder") }
            }
            Surface(
                modifier = Modifier.combinedClickable(onClick = onOpenSortSheet),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort",
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    val label = when (sortMode) {
                        "name" -> "Name"
                        "size" -> "Size"
                        "type" -> "Type"
                        else -> "Newest"
                    } + if (sortAscending) " ↑" else " ↓"
                    Text(
                        text = label,
                        style = typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface
                    )
                }
            }
            Surface(
                modifier = Modifier.combinedClickable(onClick = onEnterSelection),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(start = 4.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = false,
                        onCheckedChange = { onEnterSelection() },
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Select",
                        style = typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface
                    )
                }
            }
        }
    }
}
