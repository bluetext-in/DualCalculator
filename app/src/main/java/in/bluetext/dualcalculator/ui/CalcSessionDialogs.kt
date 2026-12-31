package `in`.bluetext.dualcalculator.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
internal fun ManageSessionDialog(
    renameText: String,
    canDelete: Boolean,
    onRenameTextChange: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Session") },
        text = {
            OutlinedTextField(
                value = renameText,
                onValueChange = onRenameTextChange,
                label = { Text("Session name") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmRename) {
                Text("Rename")
            }
        },
        dismissButton = {
            if (canDelete) {
                TextButton(onClick = onDelete) {
                    Text("Delete")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
