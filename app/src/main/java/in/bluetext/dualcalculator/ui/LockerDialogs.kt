package `in`.bluetext.dualcalculator.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LockerSortSheet(
    sortMode: String,
    sortAscending: Boolean,
    onSortModeSelected: (String) -> Unit,
    onSortAscendingChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sort locker items", style = typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            listOf("newest" to "Date Added", "name" to "Name", "size" to "Size").forEach { (id, label) ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSortModeSelected(id) },
                    color = if (sortMode == id) colors.primaryContainer else colors.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(label, modifier = Modifier.padding(14.dp), style = typography.bodyLarge)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !sortAscending, onClick = { onSortAscendingChange(false) }, label = { Text("Descending ↓") }, modifier = Modifier.weight(1f))
                FilterChip(selected = sortAscending, onClick = { onSortAscendingChange(true) }, label = { Text("Ascending ↑") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun LockerCreateFolderDialog(
    folderName: String,
    onNameChange: (String) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Folder") },
        text = { OutlinedTextField(value = folderName, onValueChange = onNameChange, label = { Text("Folder name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = onCreate) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun LockerContactDetailDialog(contact: VaultContact, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val typography = MaterialTheme.typography
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(contact.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Phone: ${contact.phone.ifBlank { "No number" }}", style = typography.bodyLarge)
                if (contact.email.isNotBlank()) Text("Email: ${contact.email}", style = typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(contact.phone)}"))) } },
                        modifier = Modifier.weight(1f)
                    ) { Text("Call") }
                    OutlinedButton(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(contact.phone)}"))) } },
                        modifier = Modifier.weight(1f)
                    ) { Text("SMS") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { copyContactsToClipboard(context, contact.name, "${contact.name}: ${contact.phone}") }) { Text("Copy") }
                    TextButton(onClick = { exportContactsVCard(context, listOf(contact), "Export Contact") }) { Text("Export") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun LockerAddNoteDialog(
    title: String,
    body: String,
    isPassword: Boolean,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onIsPasswordChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Note / Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = onTitleChange, label = { Text("Title / Label") }, singleLine = true)
                OutlinedTextField(value = body, onValueChange = onBodyChange, label = { Text(if (isPassword) "Password" else "Text / Message / Note") }, maxLines = 4)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPassword, onCheckedChange = onIsPasswordChange)
                    Text("Hide value as password (eye toggle)", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun LockerEmptyBinDialog(itemCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Empty Recycle Bin?") },
        text = { Text("This will permanently delete $itemCount item(s) from your locker.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete all", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
