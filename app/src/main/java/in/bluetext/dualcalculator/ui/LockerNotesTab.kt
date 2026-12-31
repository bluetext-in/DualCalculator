package `in`.bluetext.dualcalculator.ui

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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.data.VaultMessage

@Composable
internal fun LockerNotesTab(
    notes: List<VaultMessage>,
    listState: LazyListState,
    revealedIds: Set<String>,
    onToggleReveal: (String) -> Unit,
    onDeleteNote: (VaultMessage) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    if (notes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "No private notes or passwords yet.",
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(notes, key = { it.id }) { m ->
                val isSecret = m.sender.startsWith("PWD:")
                val displayTitle = if (isSecret) m.sender.removePrefix("PWD:") else m.sender
                val revealed = m.id in revealedIds
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (isSecret) Icons.Rounded.Lock else Icons.Rounded.Note,
                            contentDescription = null,
                            tint = colors.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayTitle, style = typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            Text(
                                if (isSecret && !revealed) "••••••••" else m.body,
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (isSecret) {
                            IconButton(onClick = { onToggleReveal(m.id) }) {
                                Icon(
                                    if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (revealed) "Hide password" else "Show password"
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteNote(m) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
