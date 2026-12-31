package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun MultiDeleteConfirmDialog(count: Int, inRecycle: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (inRecycle) "Delete $count item(s) permanently?" else "Move $count item(s) to Recycle Bin?") },
        text = { Text(if (inRecycle) "Selected items will be permanently removed." else "Items will be moved to Recycle Bin and can be restored later.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text(if (inRecycle) "Delete" else "Move to Bin", color = colors.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun FileActionsDialog(
    file: File,
    inRecycle: Boolean,
    isFavorite: Boolean,
    onRestore: () -> Unit,
    onOpen: () -> Unit,
    onOpenWith: () -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (inRecycle) {
                    TextButton(onClick = onRestore) {
                        Icon(Icons.Rounded.RestoreFromTrash, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                    TextButton(onClick = onDelete) { Text("Delete Permanently", color = colors.error) }
                } else {
                    TextButton(onClick = onOpen) { Text(if (file.isDirectory) "Open Folder" else "Open") }
                    if (!file.isDirectory && playerMode(fileMimeType(file)) != null) {
                        TextButton(onClick = onOpenWith) { Text("Open with…") }
                    }
                    if (!file.isDirectory) TextButton(onClick = onShare) { Text("Share") }
                    TextButton(onClick = onToggleFavorite) { Text(if (isFavorite) "Remove Favorite" else "Add Favorite") }
                    TextButton(onClick = onRename) { Text("Rename") }
                    TextButton(onClick = onDetails) { Text("Details") }
                    TextButton(onClick = onDelete) { Text("Move to Recycle Bin", color = colors.error) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun RenameFileDialog(
    renameText: String,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = { OutlinedTextField(renameText, onTextChange, singleLine = true, shape = RoundedCornerShape(16.dp)) },
        confirmButton = { TextButton(onClick = onSave) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun DeleteFileDialog(fileName: String, inRecycle: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (inRecycle) "Delete $fileName permanently?" else "Move $fileName to Recycle Bin?") },
        text = { Text(if (inRecycle) "This item will be permanently removed." else "This item will be moved to Recycle Bin and can be restored later.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text(if (inRecycle) "Delete" else "Move to Bin", color = colors.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun FileDetailsDialog(file: File, onDismiss: () -> Unit) {
    val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(file.lastModified()))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Text(
                "Type: ${if (file.isDirectory) "Folder" else fileMimeType(file)}\n" +
                    "Size: ${if (file.isDirectory) "${file.list()?.size ?: 0} item(s)" else formatFileSize(file.length())}\n" +
                    "Modified: $date\n" +
                    "Path: ${file.absolutePath}"
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun CreateFolderDialog(
    folderName: String,
    onNameChange: (String) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Folder") },
        text = { OutlinedTextField(folderName, onNameChange, placeholder = { Text("Folder name") }, singleLine = true, shape = RoundedCornerShape(16.dp)) },
        confirmButton = { TextButton(onClick = onCreate) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
