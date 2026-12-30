package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class ExtraToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "txt_replace"
        setContent {
            DualCalcTheme {
                ExtraToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_tool_id"
    }
}

@Composable
private fun ExtraToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "txt_sort" -> "Sort Lines"
        "txt_lorem" -> "Lorem Ipsum"
        "txt_json" -> "JSON Formatter"
        "calc_percent" -> "Percentage Calculator"
        "calc_bmi" -> "BMI Calculator"
        "file_sheet" -> "CSV ↔ JSON"
        "file_docconvert" -> "Document Convert"
        else -> "Find & Replace"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onBackground
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (toolId) {
                    "txt_sort" -> SortLinesTool()
                    "txt_lorem" -> LoremIpsumTool()
                    "txt_json" -> JsonFormatterTool()
                    "calc_percent" -> PercentCalcTool()
                    "calc_bmi" -> BmiCalcTool()
                    "file_sheet" -> CsvJsonTool()
                    "file_docconvert" -> DocConvertTool()
                    else -> FindReplaceTool()
                }
            }
        }
    }
}

@Composable
private fun CsvJsonTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("name,age,city\nAlice,28,Delhi\nBob,32,Mumbai") }
    var status by remember { mutableStateOf("Convert between CSV and JSON array.") }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("CSV or JSON input") },
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        modifier = Modifier.fillMaxWidth().height(200.dp)
    )
    Text(status, style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = {
            runCatching {
                val lines = text.lines().filter { it.isNotBlank() }
                if (lines.size < 2) error("Need header + 1 row")
                val headers = lines.first().split(",").map { it.trim() }
                val arr = JSONArray()
                for (i in 1 until lines.size) {
                    val vals = lines[i].split(",").map { it.trim() }
                    val obj = JSONObject()
                    headers.forEachIndexed { idx, h -> obj.put(h, vals.getOrElse(idx) { "" }) }
                    arr.put(obj)
                }
                arr.toString(2)
            }.onSuccess {
                text = it
                status = "Converted CSV → JSON"
            }.onFailure { status = "Error: ${it.message}" }
        }, modifier = Modifier.weight(1f)) { Text("CSV → JSON") }
        OutlinedButton(onClick = {
            runCatching {
                val arr = JSONArray(text.trim())
                if (arr.length() == 0) error("Empty JSON array")
                val keys = arr.getJSONObject(0).keys().asSequence().toList()
                val sb = StringBuilder(keys.joinToString(",") + "\n")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    sb.append(keys.joinToString(",") { obj.optString(it, "") }).append("\n")
                }
                sb.toString().trimEnd()
            }.onSuccess {
                text = it
                status = "Converted JSON → CSV"
            }.onFailure { status = "Error: ${it.message}" }
        }, modifier = Modifier.weight(1f)) { Text("JSON → CSV") }
    }
    OutlinedButton(onClick = { copyText(context, "Converted", text) }, modifier = Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
private fun DocConvertTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("# Hello\n\nThis is **DualCalculator**.") }
    var status by remember { mutableStateOf("Convert Markdown or plain text to HTML.") }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Markdown / Text input") },
        modifier = Modifier.fillMaxWidth().height(200.dp)
    )
    Text(status, style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = {
            val html = text.lines().joinToString("\n") { line ->
                when {
                    line.startsWith("### ") -> "<h3>${line.removePrefix("### ")}</h3>"
                    line.startsWith("## ") -> "<h2>${line.removePrefix("## ")}</h2>"
                    line.startsWith("# ") -> "<h1>${line.removePrefix("# ")}</h1>"
                    line.isBlank() -> ""
                    else -> "<p>${line.replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")}</p>"
                }
            }
            text = html
            status = "Converted to HTML"
        }, modifier = Modifier.weight(1f)) { Text("MD → HTML") }
        OutlinedButton(onClick = {
            text = text.replace(Regex("<[^>]+>"), "").trim()
            status = "Stripped HTML tags"
        }, modifier = Modifier.weight(1f)) { Text("HTML → Text") }
    }
    OutlinedButton(onClick = { copyText(context, "Document", text) }, modifier = Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
private fun FindReplaceTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }

    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth().height(150.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Replace") }, singleLine = true, modifier = Modifier.weight(1f))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
        Text("Case sensitive")
    }
    Button(
        onClick = {
            if (find.isNotEmpty()) {
                text = text.replace(find, replace, ignoreCase = !caseSensitive)
                Toast.makeText(context, "Replaced", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Replace All") }
    OutlinedButton(onClick = { copyText(context, "Replaced", text) }, modifier = Modifier.fillMaxWidth()) { Text("Copy Result") }
}

@Composable
private fun SortLinesTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }

    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Lines to sort") }, modifier = Modifier.fillMaxWidth().height(180.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { text = text.lines().sortedBy { it.lowercase(Locale.US) }.joinToString("\n") }, modifier = Modifier.weight(1f)) { Text("A → Z") }
        Button(onClick = { text = text.lines().sortedByDescending { it.lowercase(Locale.US) }.joinToString("\n") }, modifier = Modifier.weight(1f)) { Text("Z → A") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { text = text.lines().sortedBy { it.length }.joinToString("\n") }, modifier = Modifier.weight(1f)) { Text("By Length") }
        OutlinedButton(onClick = { text = text.lines().filter { it.isNotBlank() }.joinToString("\n") }, modifier = Modifier.weight(1f)) { Text("Trim Blanks") }
    }
    OutlinedButton(onClick = { copyText(context, "Sorted", text) }, modifier = Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
private fun LoremIpsumTool() {
    val context = LocalContext.current
    var paragraphs by remember { mutableFloatStateOf(2f) }
    val base = "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat."
    val output = remember(paragraphs) {
        (1..paragraphs.toInt()).joinToString("\n\n") { base }
    }

    Text("Paragraphs: ${paragraphs.toInt()}", style = MaterialTheme.typography.labelLarge)
    Slider(value = paragraphs, onValueChange = { paragraphs = it }, valueRange = 1f..10f, steps = 8)
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Text(output, modifier = Modifier.fillMaxWidth().padding(14.dp))
    }
    Button(onClick = { copyText(context, "Lorem Ipsum", output) }, modifier = Modifier.fillMaxWidth()) { Text("Copy Text") }
}

@Composable
private fun JsonFormatterTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Paste JSON to validate, pretty-print, or minify.") }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("JSON input") },
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        modifier = Modifier.fillMaxWidth().height(200.dp)
    )
    Text(status, style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = {
            runCatching {
                val t = text.trim()
                if (t.startsWith("[")) JSONArray(t).toString(2) else JSONObject(t).toString(2)
            }.onSuccess {
                text = it
                status = "Valid JSON (formatted)"
            }.onFailure {
                status = "Invalid JSON: ${it.message}"
            }
        }, modifier = Modifier.weight(1f)) { Text("Format") }
        OutlinedButton(onClick = {
            runCatching {
                val t = text.trim()
                if (t.startsWith("[")) JSONArray(t).toString() else JSONObject(t).toString()
            }.onSuccess {
                text = it
                status = "Valid JSON (minified)"
            }.onFailure {
                status = "Invalid JSON: ${it.message}"
            }
        }, modifier = Modifier.weight(1f)) { Text("Minify") }
    }
    OutlinedButton(onClick = { copyText(context, "JSON", text) }, modifier = Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
private fun PercentCalcTool() {
    var aText by remember { mutableStateOf("15") }
    var bText by remember { mutableStateOf("200") }
    val a = aText.toDoubleOrNull() ?: 0.0
    val b = bText.toDoubleOrNull() ?: 0.0

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = aText, onValueChange = { aText = it }, label = { Text("Value A") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = bText, onValueChange = { bText = it }, label = { Text("Value B") }, singleLine = true, modifier = Modifier.weight(1f))
    }

    val ofResult = (a / 100.0) * b
    val whatPct = if (b != 0.0) (a / b) * 100.0 else 0.0
    val changePct = if (a != 0.0) ((b - a) / a) * 100.0 else 0.0

    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(String.format(Locale.US, "%s%% of %s = %.2f", aText, bText, ofResult), fontWeight = FontWeight.Bold)
            Text(String.format(Locale.US, "%s is %.2f%% of %s", aText, whatPct, bText))
            Text(String.format(Locale.US, "Change %s → %s = %+.2f%%", aText, bText, changePct))
        }
    }
}

@Composable
private fun BmiCalcTool() {
    var heightCm by remember { mutableStateOf("170") }
    var weightKg by remember { mutableStateOf("65") }
    val h = (heightCm.toDoubleOrNull() ?: 0.0) / 100.0
    val w = weightKg.toDoubleOrNull() ?: 0.0
    val bmi = if (h > 0.0) w / (h * h) else 0.0
    val category = when {
        bmi <= 0.0 -> "—"
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Normal"
        bmi < 30.0 -> "Overweight"
        else -> "Obese"
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = heightCm, onValueChange = { heightCm = it }, label = { Text("Height (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = weightKg, onValueChange = { weightKg = it }, label = { Text("Weight (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
    }

    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(String.format(Locale.US, "%.1f", bmi), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(category, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

private fun copyText(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
