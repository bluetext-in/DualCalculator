package `in`.bluetext.dualcalculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculationRow
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryExportSheet(
    state: AppState,
    onHistoryChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var version by remember { mutableIntStateOf(0) }
    var selectedSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRows by remember { mutableStateOf(setOf<Pair<String, Int>>()) }
    var editingTarget by remember { mutableStateOf<Triple<String, Int, String>?>(null) }
    var editText by rememberSaveable { mutableStateOf("") }

    val stats = remember(version) {
        var totalRows = 0; var sum = BigDecimal.ZERO
        for (s in state.sessions) {
            totalRows += s.rows.size
            for (r in s.rows) r.result.toBigDecimalOrNull()?.let { sum = sum.add(it) }
        }
        Triple(ExpressionEvaluator.formatDecimal(sum), state.sessions.size, totalRows)
    }
    val sessionsToShow = remember(version, selectedSessionId) {
        val base = if (selectedSessionId == null) state.sessions else state.sessions.filter { it.id == selectedSessionId }
        base.filter { it.rows.isNotEmpty() }
    }

    fun buildExport(csv: Boolean): String {
        val useSelected = selectedRows.isNotEmpty()
        val sb = StringBuilder()
        if (csv) {
            sb.appendLine("Session,Expression,Result")
            for (s in state.sessions) for ((idx, r) in s.rows.withIndex()) {
                if (!useSelected || (s.id to idx) in selectedRows) {
                    val esc = { v: String -> "\"${v.replace("\"", "\"\"")}\"" }
                    sb.appendLine("${esc(s.name)},${esc(r.expression)},${esc(r.result)}")
                }
            }
        } else {
            sb.appendLine("DualCalculator Receipt (Combined Σ = ${stats.first})")
            for (s in state.sessions) {
                val matching = s.rows.withIndex().filter { (idx, _) -> !useSelected || (s.id to idx) in selectedRows }
                if (matching.isEmpty()) continue
                sb.appendLine("\n[${s.name}]")
                for ((_, r) in matching) sb.appendLine("  ${r.expression} = ${r.result}")
            }
        }
        return sb.toString()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("History & Export", style = typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = colors.onSurface)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryStatCard("Combined Σ", stats.first, Modifier.weight(1f))
                HistoryStatCard("Sessions", stats.second.toString(), Modifier.weight(1f))
                HistoryStatCard("Rows", stats.third.toString(), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedSessionId == null, onClick = { selectedSessionId = null; selectedRows = emptySet() }, label = { Text("All Sessions", maxLines = 1) }, shape = CircleShape, border = null,
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary))
                state.sessions.forEach { s ->
                    FilterChip(selected = selectedSessionId == s.id, onClick = { selectedSessionId = s.id; selectedRows = emptySet() }, label = { Text(s.name, maxLines = 1) }, shape = CircleShape, border = null,
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary))
                }
            }
            if (sessionsToShow.isEmpty()) {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Text("No calculation rows yet. Press = in any session to record rows.", style = typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(20.dp))
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(sessionsToShow, key = { "${it.id}_$version" }) { session ->
                        HistorySessionCard(
                            session = session, version = version, selectedRows = selectedRows,
                            onToggleRow = { key, checked -> selectedRows = if (checked) selectedRows + key else selectedRows - key },
                            onEditRow = { idx, expr -> editingTarget = Triple(session.id, idx, expr); editText = expr },
                            onDeleteRow = { idx -> if (idx in session.rows.indices) { session.rows.removeAt(idx); selectedRows = emptySet(); version++; onHistoryChanged() } }
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (selectedRows.isEmpty()) { Toast.makeText(context, "Select rows to delete", Toast.LENGTH_SHORT).show(); return@OutlinedButton }
                        for (s in state.sessions) selectedRows.filter { it.first == s.id }.map { it.second }.sortedDescending().forEach { idx -> if (idx in s.rows.indices) s.rows.removeAt(idx) }
                        selectedRows = emptySet(); version++; onHistoryChanged()
                    },
                    modifier = Modifier.weight(1f), shape = CircleShape, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) { Text("Delete Sel", color = colors.error, maxLines = 1) }
                OutlinedButton(
                    onClick = {
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("DualCalculator CSV", buildExport(true)))
                        Toast.makeText(context, "CSV copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f), shape = CircleShape, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) { Text("Export CSV", maxLines = 1) }
                Button(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, buildExport(false)) }
                        context.startActivity(Intent.createChooser(send, "Share Receipt"))
                    },
                    modifier = Modifier.weight(1f), shape = CircleShape, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) { Icon(Icons.Rounded.Share, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Share", maxLines = 1) }
            }
        }
    }

    editingTarget?.let { (sid, idx, _) ->
        HistoryEditRowDialog(editText, { editText = it }, onSave = {
            val newExpr = editText.trim()
            val numVars = state.variables.mapNotNull { (k, v) -> v.toBigDecimalOrNull()?.let { k to it } }.toMap()
            val eval = ExpressionEvaluator.evaluate(newExpr, numVars)
            val session = state.sessions.firstOrNull { it.id == sid }
            if (eval is ExpressionEvaluator.EvalResult.Success && session != null && idx in session.rows.indices) {
                session.rows[idx] = CalculationRow(newExpr, eval.formatted); version++; onHistoryChanged(); editingTarget = null
            } else Toast.makeText(context, "Invalid expression", Toast.LENGTH_SHORT).show()
        }) { editingTarget = null }
    }
}
