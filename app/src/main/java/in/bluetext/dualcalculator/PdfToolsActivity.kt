package `in`.bluetext.dualcalculator

import android.os.Bundle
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

class PdfToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "pdf_view"
        setContent {
            DualCalcTheme {
                PdfToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_pdf_tool_id"
    }
}

@Composable
private fun PdfToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "pdf_merge" -> "Merge PDF"
        "pdf_split" -> "Split PDF"
        "pdf_flip" -> "Flip PDF Pages"
        "pdf_sign" -> "Sign PDF"
        "pdf_toimg" -> "PDF to Images"
        "pdf_rotate" -> "Rotate PDF"
        "pdf_watermark" -> "Watermark PDF"
        "pdf_pagenum" -> "Page Numbers"
        else -> "PDF Viewer"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).padding(horizontal = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                    Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.onBackground)
                }
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (toolId) {
                        "pdf_merge" -> PdfMergeTool()
                        "pdf_split" -> PdfSplitTool()
                        "pdf_flip" -> PdfFlipTool()
                        "pdf_sign" -> PdfSignTool()
                        "pdf_toimg" -> PdfToImagesTool()
                        "pdf_rotate" -> PdfRotateTool()
                        "pdf_watermark" -> PdfWatermarkTool()
                        "pdf_pagenum" -> PdfPageNumTool()
                        else -> PdfViewerTool()
                    }
                }
            }
        }
    }
}
