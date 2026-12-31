package `in`.bluetext.dualcalculator

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

@Composable
internal fun CsvJsonTool() {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("name,age,city\nAlice,28,Delhi\nBob,32,Mumbai") }
    var status by rememberSaveable { mutableStateOf("Convert between CSV and JSON array.") }
    OutlinedTextField(text, { text = it }, label = { Text("CSV or JSON input") }, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 260.dp))
    Text(status, style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({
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
            }.onSuccess { text = it; status = "Converted CSV → JSON" }.onFailure { status = "Error: ${it.message}" }
        }, Modifier.weight(1f)) { Text("CSV → JSON") }
        OutlinedButton({
            runCatching {
                val arr = JSONArray(text.trim())
                if (arr.length() == 0) error("Empty JSON array")
                val keys = arr.getJSONObject(0).keys().asSequence().toList()
                val sb = StringBuilder(keys.joinToString(",") + "\n")
                for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); sb.append(keys.joinToString(",") { o.optString(it, "") }).append("\n") }
                sb.toString().trimEnd()
            }.onSuccess { text = it; status = "Converted JSON → CSV" }.onFailure { status = "Error: ${it.message}" }
        }, Modifier.weight(1f)) { Text("JSON → CSV") }
    }
    OutlinedButton({ copyExtraText(context, "Converted", text) }, Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
internal fun DocConvertTool() {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("# Hello\n\nThis is **DualCalculator**.") }
    var status by rememberSaveable { mutableStateOf("Convert Markdown or plain text to HTML.") }
    OutlinedTextField(text, { text = it }, label = { Text("Markdown / Text input") }, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 260.dp))
    Text(status, style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({
            text = text.lines().joinToString("\n") { line ->
                when {
                    line.startsWith("### ") -> "<h3>${line.removePrefix("### ")}</h3>"
                    line.startsWith("## ") -> "<h2>${line.removePrefix("## ")}</h2>"
                    line.startsWith("# ") -> "<h1>${line.removePrefix("# ")}</h1>"
                    line.isBlank() -> ""
                    else -> "<p>${line.replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")}</p>"
                }
            }
            status = "Converted to HTML"
        }, Modifier.weight(1f)) { Text("MD → HTML") }
        OutlinedButton({ text = text.replace(Regex("<[^>]+>"), "").trim(); status = "Stripped HTML tags" }, Modifier.weight(1f)) { Text("HTML → Text") }
    }
    OutlinedButton({ copyExtraText(context, "Document", text) }, Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
internal fun PercentCalcTool() {
    var aText by rememberSaveable { mutableStateOf("15") }
    var bText by rememberSaveable { mutableStateOf("200") }
    val a = aText.toDoubleOrNull() ?: 0.0; val b = bText.toDoubleOrNull() ?: 0.0
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(aText, { aText = it }, label = { Text("Value A") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(bText, { bText = it }, label = { Text("Value B") }, singleLine = true, modifier = Modifier.weight(1f))
    }
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(String.format(Locale.US, "%s%% of %s = %.2f", aText, bText, (a / 100.0) * b), fontWeight = FontWeight.Bold)
            Text(String.format(Locale.US, "%s is %.2f%% of %s", aText, if (b != 0.0) (a / b) * 100.0 else 0.0, bText))
            Text(String.format(Locale.US, "Change %s → %s = %+.2f%%", aText, bText, if (a != 0.0) ((b - a) / a) * 100.0 else 0.0))
        }
    }
}

@Composable
internal fun BmiCalcTool() {
    var heightCm by rememberSaveable { mutableStateOf("170") }
    var weightKg by rememberSaveable { mutableStateOf("65") }
    val h = (heightCm.toDoubleOrNull() ?: 0.0) / 100.0; val w = weightKg.toDoubleOrNull() ?: 0.0
    val bmi = if (h > 0.0) w / (h * h) else 0.0
    val category = when { bmi <= 0.0 -> "—"; bmi < 18.5 -> "Underweight"; bmi < 25.0 -> "Normal"; bmi < 30.0 -> "Overweight"; else -> "Obese" }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(heightCm, { heightCm = it }, label = { Text("Height (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(weightKg, { weightKg = it }, label = { Text("Weight (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
    }
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(String.format(Locale.US, "%.1f", bmi), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(category, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
