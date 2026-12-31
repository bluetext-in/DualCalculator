package `in`.bluetext.dualcalculator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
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
import java.io.File
import java.io.FileOutputStream

class ImageToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "img_watermark"
        setContent {
            DualCalcTheme {
                ImageToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_image_tool_id"
    }
}

@Composable
private fun ImageToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "img_watermark" -> "Watermark"
        "img_exif" -> "EXIF Viewer & Strip"
        "img_color" -> "Color Picker"
        "img_base64" -> "Image ↔ Base64"
        "img_split" -> "Split Image"
        "img_palette" -> "Palette Extractor"
        "img_compare" -> "Compare Images"
        "img_stitch" -> "Collage & Stitch"
        "img_draw" -> "Draw & Markup"
        "img_crop" -> "Crop Image"
        else -> "Image Tool"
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
                        "img_exif" -> ExifTool()
                        "img_color" -> ColorPickerTool()
                        "img_base64" -> ImageBase64Tool()
                        "img_split" -> SplitImageTool()
                        "img_palette" -> PaletteTool()
                        "img_compare" -> CompareImagesTool()
                        "img_stitch" -> StitchImagesTool()
                        "img_draw" -> DrawMarkupTool()
                        "img_crop" -> CropImageTool()
                        else -> WatermarkTool()
                    }
                }
            }
        }
    }
}

internal fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? =
    runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()

internal fun saveBitmapToPictures(context: Context, bmp: Bitmap, prefix: String, silent: Boolean = false) {
    val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "DualCalculator").apply { mkdirs() }
    val outFile = File(outDir, "${prefix}_${System.currentTimeMillis()}.jpg")
    runCatching { FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
        .onSuccess { if (!silent) Toast.makeText(context, "Saved: ${outFile.name}", Toast.LENGTH_SHORT).show() }
        .onFailure { if (!silent) Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show() }
}
