package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.data.CalculatorStorage
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

class VariablesActivity : ComponentActivity() {
    companion object {
        const val EXTRA_CURRENT_VALUE = "extra_current_value"
        const val EXTRA_INSERT_VALUE = "extra_insert_value"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val currentResult = intent.getStringExtra(EXTRA_CURRENT_VALUE)?.takeIf { it.isNotBlank() }
        setContent {
            DualCalcTheme {
                VariablesScreen(
                    currentResult = currentResult,
                    onBack = { finish() },
                    onInsert = { key -> setResult(RESULT_OK, Intent().putExtra(EXTRA_INSERT_VALUE, key)); finish() }
                )
            }
        }
    }
}

private val VARIABLE_DEFAULTS = listOf("A", "B", "C", "D")

@Composable
private fun VariablesScreen(currentResult: String?, onBack: () -> Unit, onInsert: (String) -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val storage = remember { CalculatorStorage(context) }
    val state = remember { storage.load() }
    var version by remember { mutableIntStateOf(0) }

    var editingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var editValue by rememberSaveable { mutableStateOf("") }
    var editNote by rememberSaveable { mutableStateOf("") }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var addName by rememberSaveable { mutableStateOf("") }
    var addValue by rememberSaveable { mutableStateOf(currentResult.orEmpty()) }
    var addNote by rememberSaveable { mutableStateOf("") }
    var deleteKey by rememberSaveable { mutableStateOf<String?>(null) }

    val allKeys = remember(version) { (VARIABLE_DEFAULTS + state.variables.keys.filter { it !in VARIABLE_DEFAULTS }).distinct() }
    fun persist() { storage.save(state); version++ }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 960.dp).padding(horizontal = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.variables_store_title), style = typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = colors.onBackground)
                        Text(
                            if (currentResult != null) stringResource(R.string.current_result_value, currentResult) else stringResource(R.string.current_result_empty),
                            style = typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(onClick = { addName = ""; addValue = currentResult.orEmpty(); addNote = ""; showAddDialog = true }, shape = CircleShape) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.new_variable))
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 300.dp), modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(allKeys, key = { it }) { key ->
                        val value = state.variables[key]; val note = state.variableNotes[key]
                        VariableItemCard(
                            varKey = key, isDefault = key in VARIABLE_DEFAULTS, value = value, note = note, currentResult = currentResult,
                            onStore = { if (currentResult != null) { state.variables[key] = currentResult; Toast.makeText(context, resources.getString(R.string.var_stored_toast, currentResult, key), Toast.LENGTH_SHORT).show(); persist() } },
                            onEdit = { editingKey = key; editValue = value.orEmpty(); editNote = note.orEmpty() },
                            onCopy = {
                                if (!value.isNullOrBlank()) {
                                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(key, value))
                                    Toast.makeText(context, resources.getString(R.string.var_copied_toast, key, value), Toast.LENGTH_SHORT).show()
                                }
                            },
                            onInsert = { onInsert(key) },
                            onDelete = { deleteKey = key }
                        )
                    }
                }
            }
        }
    }

    editingKey?.let { key ->
        EditVariableDialog(key, editValue, editNote, { editValue = it }, { editNote = it }, onSave = {
            val v = editValue.trim(); val n = editNote.trim()
            if (v.isEmpty()) state.variables.remove(key) else state.variables[key] = v
            if (n.isEmpty()) state.variableNotes.remove(key) else state.variableNotes[key] = n
            persist(); editingKey = null
        }) { editingKey = null }
    }
    if (showAddDialog) {
        AddVariableScreenDialog(addName, addValue, addNote, { addName = it }, { addValue = it }, { addNote = it }, onSave = { n, v, nt ->
            state.variables[n] = v
            if (nt.isEmpty()) state.variableNotes.remove(n) else state.variableNotes[n] = nt
            persist(); showAddDialog = false
        }) { showAddDialog = false }
    }
    deleteKey?.let { key ->
        AlertDialog(
            onDismissRequest = { deleteKey = null },
            title = { Text(stringResource(R.string.var_delete_title, key)) },
            confirmButton = { Button({ state.variables.remove(key); state.variableNotes.remove(key); persist(); deleteKey = null }, shape = CircleShape) { Text(stringResource(R.string.var_action_delete)) } },
            dismissButton = { TextButton({ deleteKey = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
