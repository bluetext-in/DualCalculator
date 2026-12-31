package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

class ExtraToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "txt_replace"
        setContent { DualCalcTheme { ExtraToolScreen(toolId = toolId, onBack = { finish() }) } }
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
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).padding(horizontal = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                    Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.onBackground)
                }
                Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
}

internal fun copyExtraText(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
