package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.core.image.ImageMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ImageStudioTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var quality by rememberSaveable { mutableFloatStateOf(80f) }
    var selectedFilter by rememberSaveable { mutableStateOf(QuickImageFilter.NONE) }
    var format by rememberSaveable { mutableStateOf("JPEG") }
    var widthText by rememberSaveable { mutableStateOf("") }
    var heightText by rememberSaveable { mutableStateOf("") }
    var keepAspect by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("Pick an image to compress, resize, rotate, filter, or convert.") }

    fun syncDimensions(bmp: Bitmap) {
        widthText = bmp.width.toString()
        heightText = bmp.height.toString()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            busy = true; status = "Loading image…"
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { runCatching { decodeSampledWithExif(context, uri) }.getOrNull() }
                busy = false
                if (loaded != null) { bitmap = loaded; syncDimensions(loaded); status = "Loaded ${loaded.width}×${loaded.height}" }
                else status = "Could not load image."
            }
        }
    }

    Button(onClick = { picker.launch("image/*") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    if (busy) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator()
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }

    bitmap?.let { bmp ->
        val rawW = widthText.toIntOrNull() ?: bmp.width
        val rawH = heightText.toIntOrNull() ?: bmp.height
        val out = ImageMath.clampOutputPixels(rawW, rawH)
        val wasLimited = out.width != rawW || out.height != rawH

        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Image(bmp.asImageBitmap(), "Preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 280.dp).padding(8.dp))
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
        Text(
            if (wasLimited) "Resize (Limited to ${out.width}×${out.height} (40 MP max))" else "Resize (Output: ${out.width}×${out.height})",
            style = MaterialTheme.typography.labelLarge
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = widthText,
                onValueChange = { raw ->
                    val d = raw.filter { it.isDigit() }; val p = d.toIntOrNull()
                    if (p != null && keepAspect) { val n = ImageMath.resizeForWidth(bmp.width, bmp.height, p, rawH, true); widthText = n.width.toString(); heightText = n.height.toString() }
                    else widthText = d
                },
                label = { Text("Width") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = { raw ->
                    val d = raw.filter { it.isDigit() }; val p = d.toIntOrNull()
                    if (p != null && keepAspect) { val n = ImageMath.resizeForHeight(bmp.width, bmp.height, rawW, p, true); widthText = n.width.toString(); heightText = n.height.toString() }
                    else heightText = d
                },
                label = { Text("Height") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = keepAspect, onCheckedChange = { keepAspect = it })
            Text("Keep aspect ratio", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(25, 50, 75).forEach { pct ->
                OutlinedButton(onClick = { val n = ImageMath.resizeByPercent(bmp.width, bmp.height, pct); widthText = n.width.toString(); heightText = n.height.toString() }, modifier = Modifier.weight(1f)) { Text("$pct%") }
            }
        }
        Text("Quality: ${quality.toInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f)

        Text("Format", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("JPEG", "PNG", "WEBP").forEach { fmt ->
                if (format == fmt) Button({ format = fmt }, Modifier.weight(1f)) { Text(fmt) }
                else OutlinedButton({ format = fmt }, Modifier.weight(1f)) { Text(fmt) }
            }
        }
        Text("Filter", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            QuickImageFilter.entries.forEach { f ->
                if (selectedFilter == f) Button({ selectedFilter = f }, Modifier.weight(1f)) { Text(f.label, maxLines = 1) }
                else OutlinedButton({ selectedFilter = f }, Modifier.weight(1f)) { Text(f.label, maxLines = 1) }
            }
        }
        fun transform(name: String, matrix: Matrix) {
            busy = true
            status = "Transforming…"
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                    }
                    bitmap = result
                    syncDimensions(result)
                    status = "$name · ${result.width}×${result.height}"
                } catch (_: OutOfMemoryError) {
                    status = "Image too large for this device"
                } finally {
                    busy = false
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton({ transform("Rotated", Matrix().apply { setRotate(90f) }) }, Modifier.weight(1f), enabled = !busy) { Text("Rotate 90°") }
            OutlinedButton({ transform("Mirrored", Matrix().apply { setScale(-1f, 1f) }) }, Modifier.weight(1f), enabled = !busy) { Text("Flip X") }
            OutlinedButton({ transform("Flipped", Matrix().apply { setScale(1f, -1f) }) }, Modifier.weight(1f), enabled = !busy) { Text("Flip Y") }
        }
        Button(
            onClick = {
                busy = true; status = "Saving ${out.width}×${out.height} $format…"
                val snapFilter = selectedFilter; val snapQ = quality.toInt(); val snapFmt = format
                scope.launch {
                    val result = withContext(Dispatchers.IO) { saveStudioImage(context, bmp, out.width, out.height, snapFilter, snapQ, snapFmt) }
                    busy = false
                    result.onSuccess { msg -> status = msg; Toast.makeText(context, "Saved to Pictures/DualCalculator", Toast.LENGTH_SHORT).show() }
                        .onFailure { err -> status = "Save failed: ${err.message ?: "error"}"; Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show() }
                }
            },
            enabled = !busy, modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "Saving…" else "Save Converted Image") }
    }
}
