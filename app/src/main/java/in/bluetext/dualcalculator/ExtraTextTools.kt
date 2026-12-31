package `in`.bluetext.dualcalculator

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

@Composable
internal fun FindReplaceTool() {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var find by rememberSaveable { mutableStateOf("") }
    var replace by rememberSaveable { mutableStateOf("") }
    var caseSensitive by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(text, { text = it }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 220.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(find, { find = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(replace, { replace = it }, label = { Text("Replace") }, singleLine = true, modifier = Modifier.weight(1f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(caseSensitive, { caseSensitive = it }); Text("Case sensitive") }
    Button({ if (find.isNotEmpty()) { text = text.replace(find, replace, ignoreCase = !caseSensitive); Toast.makeText(context, "Replaced", Toast.LENGTH_SHORT).show() } }, Modifier.fillMaxWidth()) { Text("Replace All") }
    OutlinedButton({ copyExtraText(context, "Replaced", text) }, Modifier.fillMaxWidth()) { Text("Copy Result") }
}

@Composable
internal fun SortLinesTool() {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(text, { text = it }, label = { Text("Lines to sort") }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp, max = 240.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({ text = text.lines().sortedBy { it.lowercase(Locale.US) }.joinToString("\n") }, Modifier.weight(1f)) { Text("A → Z") }
        Button({ text = text.lines().sortedByDescending { it.lowercase(Locale.US) }.joinToString("\n") }, Modifier.weight(1f)) { Text("Z → A") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton({ text = text.lines().sortedBy { it.length }.joinToString("\n") }, Modifier.weight(1f)) { Text("By Length") }
        OutlinedButton({ text = text.lines().filter { it.isNotBlank() }.joinToString("\n") }, Modifier.weight(1f)) { Text("Trim Blanks") }
    }
    OutlinedButton({ copyExtraText(context, "Sorted", text) }, Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
internal fun LoremIpsumTool() {
    val context = LocalContext.current
    var paragraphs by rememberSaveable { mutableFloatStateOf(2f) }
    val base = "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat."
    val output = remember(paragraphs) { (1..paragraphs.toInt()).joinToString("\n\n") { base } }
    Text("Paragraphs: ${paragraphs.toInt()}", style = MaterialTheme.typography.labelLarge)
    Slider(paragraphs, { paragraphs = it }, valueRange = 1f..10f, steps = 8)
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) { Text(output, Modifier.fillMaxWidth().padding(14.dp)) }
    Button({ copyExtraText(context, "Lorem Ipsum", output) }, Modifier.fillMaxWidth()) { Text("Copy Text") }
}

@Composable
internal fun JsonFormatterTool() {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("Paste JSON to validate, pretty-print, or minify.") }
    OutlinedTextField(text, { text = it }, label = { Text("JSON input") }, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 260.dp))
    Text(status, style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({
            runCatching { val t = text.trim(); if (t.startsWith("[")) JSONArray(t).toString(2) else JSONObject(t).toString(2) }
                .onSuccess { text = it; status = "Valid JSON (formatted)" }.onFailure { status = "Invalid JSON: ${it.message}" }
        }, Modifier.weight(1f)) { Text("Format") }
        OutlinedButton({
            runCatching { val t = text.trim(); if (t.startsWith("[")) JSONArray(t).toString() else JSONObject(t).toString() }
                .onSuccess { text = it; status = "Valid JSON (minified)" }.onFailure { status = "Invalid JSON: ${it.message}" }
        }, Modifier.weight(1f)) { Text("Minify") }
    }
    OutlinedButton({ copyExtraText(context, "JSON", text) }, Modifier.fillMaxWidth()) { Text("Copy") }
}
