package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun DefaultStartTabDialog(
    defaultTab: String,
    onSelectTab: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Default Start Tab") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onSelectTab("quick") }) {
                    Text(if (defaultTab == "quick") "● Quick Access (Recent Files)" else "○ Quick Access (Recent Files)")
                }
                TextButton(onClick = { onSelectTab("phone") }) {
                    Text(if (defaultTab == "phone") "● Phone (Folder Browser)" else "○ Phone (Folder Browser)")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilesSortBottomSheet(
    sortMode: String,
    sortAscending: Boolean,
    onSortAscendingChange: (Boolean) -> Unit,
    onSortModeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sortOptions = listOf(
        "newest" to "Date modified",
        "name" to "Name",
        "size" to "Size",
        "type" to "Type (Extension)"
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Sort by", style = typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface, modifier = Modifier.padding(bottom = 4.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to "↑ Ascending", false to "↓ Descending").forEach { (asc, label) ->
                    val selected = sortAscending == asc
                    Surface(
                        modifier = Modifier.weight(1f).combinedClickable(onClick = { onSortAscendingChange(asc) }),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
                    ) {
                        Text(
                            text = label,
                            style = typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            sortOptions.forEach { (key, label) ->
                val isSelected = sortMode == key
                Surface(
                    modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { onSortModeSelected(key) }),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = typography.bodyLarge.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                        )
                        if (isSelected) Icon(Icons.Rounded.Check, "Selected", tint = colors.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
