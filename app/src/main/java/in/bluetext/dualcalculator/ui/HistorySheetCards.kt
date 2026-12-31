package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.model.CalculatorSession
import java.math.BigDecimal

@Composable
internal fun HistoryStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerHigh) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun HistorySessionCard(
    session: CalculatorSession,
    version: Int,
    selectedRows: Set<Pair<String, Int>>,
    onToggleRow: (Pair<String, Int>, Boolean) -> Unit,
    onEditRow: (Int, String) -> Unit,
    onDeleteRow: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val sessionSum = remember(session.rows.size, version) {
        var sSum = BigDecimal.ZERO
        session.rows.forEach { r -> r.result.toBigDecimalOrNull()?.let { sSum = sSum.add(it) } }
        ExpressionEvaluator.formatDecimal(sSum)
    }
    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(session.name, style = typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary, modifier = Modifier.weight(1f))
                Text("Σ $sessionSum", style = typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurfaceVariant)
            }
            session.rows.forEachIndexed { idx, row ->
                val key = session.id to idx
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = key in selectedRows, onCheckedChange = { onToggleRow(key, it) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.expression, style = typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("= ${row.result}", style = typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                    }
                    IconButton(onClick = { onEditRow(idx, row.expression) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit row", modifier = Modifier.size(18.dp), tint = colors.primary)
                    }
                    IconButton(onClick = { onDeleteRow(idx) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Delete row", modifier = Modifier.size(18.dp), tint = colors.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun HistoryEditRowDialog(
    editText: String,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Row") },
        text = { OutlinedTextField(value = editText, onValueChange = onTextChange, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = onSave, shape = CircleShape) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
