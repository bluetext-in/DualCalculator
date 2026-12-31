package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.data.VaultContact

@Composable
internal fun LockerContactsTab(
    contacts: List<VaultContact>,
    listState: LazyListState,
    selectedContactIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onContactClick: (VaultContact) -> Unit,
    onDeleteSelected: (List<VaultContact>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectedContactIds.isNotEmpty()) {
            val chosen = contacts.filter { it.id in selectedContactIds }
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.primaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("${chosen.size} sel", style = typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        val text = chosen.joinToString("\n") { "${it.name}: ${it.phone}" }
                        copyContactsToClipboard(context, "Contacts", text)
                    }) { Text("Copy") }
                    TextButton(onClick = {
                        exportContactsVCard(context, chosen, "Export Contacts")
                    }) { Text("Export") }
                    TextButton(onClick = { onDeleteSelected(chosen) }) {
                        Text("Delete", color = colors.error)
                    }
                }
            }
        }
        if (contacts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No private contacts yet.", style = typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(contacts, key = { it.id }) { c ->
                    val isSel = c.id in selectedContactIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onContactClick(c) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) colors.primaryContainer else colors.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Contacts, contentDescription = null, tint = colors.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(
                                    c.phone.ifBlank { "No number" },
                                    style = typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Checkbox(checked = isSel, onCheckedChange = { onToggleSelect(c.id) })
                        }
                    }
                }
            }
        }
    }
}
