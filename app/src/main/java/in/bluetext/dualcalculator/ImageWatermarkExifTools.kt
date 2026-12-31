package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Composable
internal fun WatermarkTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var text by rememberSaveable { mutableStateOf("DualCalculator") }
    var textSize by rememberSaveable { mutableFloatStateOf(48f) }
    var opacity by rememberSaveable { mutableFloatStateOf(0.65f) }
    var position by rememberSaveable { mutableStateOf("bottom_right") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) bitmap = decodeBitmapFromUri(context, uri)
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    bitmap?.let { bmp ->
        val preview = remember(bmp, text, textSize, opacity, position) { applyWatermark(bmp, text, textSize, opacity, position) }
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Image(preview.asImageBitmap(), "Watermark preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 300.dp).padding(8.dp))
        }
        OutlinedTextField(text, { text = it }, label = { Text("Watermark text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Size: ${textSize.toInt()} px", style = MaterialTheme.typography.labelLarge)
        Slider(textSize, { textSize = it }, valueRange = 18f..120f)
        Text("Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(opacity, { opacity = it }, valueRange = 0.1f..1f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("bottom_right" to "Bottom", "center" to "Center", "top_left" to "Top").forEach { (key, label) ->
                if (position == key) Button({ position = key }, Modifier.weight(1f)) { Text(label) }
                else OutlinedButton({ position = key }, Modifier.weight(1f)) { Text(label) }
            }
        }
        Button(onClick = { saveBitmapToPictures(context, preview, "wm") }, modifier = Modifier.fillMaxWidth()) { Text("Save Watermarked Image") }
    }
}

private fun applyWatermark(src: Bitmap, text: String, textSize: Float, opacity: Float, position: String): Bitmap {
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; alpha = (opacity * 255).toInt().coerceIn(20, 255); this.textSize = textSize; setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }
    val w = paint.measureText(text); val margin = 24f
    val (x, y) = when (position) {
        "center" -> (out.width - w) / 2f to out.height / 2f
        "top_left" -> margin to (margin + textSize)
        else -> (out.width - w - margin).coerceAtLeast(margin) to (out.height - margin)
    }
    Canvas(out).drawText(text, x, y, paint)
    return out
}

@Composable
internal fun ExifTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var infoText by rememberSaveable { mutableStateOf("Pick an image to inspect EXIF metadata or save a clean copy without metadata.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            bitmap = decodeBitmapFromUri(context, uri)
            val lines = mutableListOf<String>()
            bitmap?.let { lines.add("Dimensions: ${it.width} × ${it.height}") }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    fun add(label: String, tag: String) { exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { lines.add("$label: $it") } }
                    add("Make", ExifInterface.TAG_MAKE); add("Model", ExifInterface.TAG_MODEL); add("Date", ExifInterface.TAG_DATETIME)
                    add("Orientation", ExifInterface.TAG_ORIENTATION); add("Aperture", ExifInterface.TAG_F_NUMBER); add("ISO", ExifInterface.TAG_ISO_SPEED_RATINGS)
                    add("GPS Lat", ExifInterface.TAG_GPS_LATITUDE); add("GPS Lon", ExifInterface.TAG_GPS_LONGITUDE)
                }
            }
            infoText = if (lines.size <= 1) lines.joinToString("\n") + "\nNo extra EXIF tags found." else lines.joinToString("\n")
        }
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Text(infoText, fontFamily = FontFamily.Monospace, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    bitmap?.let { bmp ->
        Button(onClick = { saveBitmapToPictures(context, bmp, "clean") }, modifier = Modifier.fillMaxWidth()) { Text("Strip EXIF & Save Clean Copy") }
    }
}
