package `in`.bluetext.dualcalculator

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private val VARIABLE_RESERVED = setOf("sin", "cos", "tan", "log", "ln", "sqrt", "pi", "e")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VariableItemCard(
    varKey: String,
    isDefault: Boolean,
    value: String?,
    note: String?,
    currentResult: String?,
    onStore: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onInsert: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isDefault) stringResource(R.string.var_preset_label, varKey) else varKey, style = typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface, modifier = Modifier.weight(1f))
                Text(value ?: stringResource(R.string.var_empty), style = typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = if (value != null) colors.primary else colors.onSurfaceVariant)
            }
            if (!note.isNullOrBlank()) Text(note, style = typography.bodySmall, color = colors.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (currentResult != null) OutlinedButton(onClick = onStore, shape = CircleShape, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(stringResource(R.string.var_action_store), style = typography.labelMedium) }
                OutlinedButton(onClick = onEdit, shape = CircleShape, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(stringResource(R.string.var_action_edit), style = typography.labelMedium) }
                if (!value.isNullOrBlank()) {
                    OutlinedButton(onClick = onCopy, shape = CircleShape, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(stringResource(R.string.var_action_copy), style = typography.labelMedium) }
                    Button(onClick = onInsert, shape = CircleShape, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) { Text(stringResource(R.string.var_action_insert), style = typography.labelMedium) }
                }
                if (!isDefault) OutlinedButton(onClick = onDelete, shape = CircleShape, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(stringResource(R.string.var_action_delete), style = typography.labelMedium, color = colors.error) }
            }
        }
    }
}

@Composable
internal fun EditVariableDialog(
    varKey: String,
    value: String,
    note: String,
    onValueChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_var_title, varKey)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value, onValueChange, label = { Text(stringResource(R.string.var_numeric_hint)) }, singleLine = true, shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, onNoteChange, label = { Text(stringResource(R.string.var_note_hint)) }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val v = value.trim()
                if (v.isNotEmpty() && v.toDoubleOrNull() == null) { Toast.makeText(context, R.string.var_invalid_number, Toast.LENGTH_SHORT).show(); return@Button }
                onSave()
            }, shape = CircleShape) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
internal fun AddVariableScreenDialog(
    name: String,
    value: String,
    note: String,
    onNameChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_var_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, onNameChange, label = { Text(stringResource(R.string.var_name_hint)) }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value, onValueChange, label = { Text(stringResource(R.string.var_numeric_hint)) }, singleLine = true, shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, onNoteChange, label = { Text(stringResource(R.string.var_note_hint)) }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val n = name.trim(); val v = value.trim(); val nt = note.trim()
                if (n.isEmpty() || !n[0].isLetter() || !n.all { it.isLetterOrDigit() || it == '_' }) { Toast.makeText(context, R.string.var_invalid_name, Toast.LENGTH_SHORT).show(); return@Button }
                if (n.lowercase() in VARIABLE_RESERVED) { Toast.makeText(context, resources.getString(R.string.var_reserved_name, n), Toast.LENGTH_SHORT).show(); return@Button }
                if (v.isEmpty() || v.toDoubleOrNull() == null) { Toast.makeText(context, R.string.var_invalid_number, Toast.LENGTH_SHORT).show(); return@Button }
                onSave(n, v, nt)
            }, shape = CircleShape) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
