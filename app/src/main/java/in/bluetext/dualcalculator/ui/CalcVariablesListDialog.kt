package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
internal fun VariablesListDialog(
    variables: List<Pair<String, String>>,
    isStoreMode: Boolean,
    onSelectVariable: (String) -> Unit,
    onToggleStoreMode: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Variables") },
        text = {
            Column {
                variables.forEach { (name, value) ->
                    TextButton(onClick = { onSelectVariable(name) }) {
                        Text("$name = ${value.ifBlank { "empty" }}")
                    }
                }
                TextButton(onClick = onToggleStoreMode) {
                    Text(
                        if (isStoreMode) "Store mode: ON (tap var to save)"
                        else "Save result to variable"
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
