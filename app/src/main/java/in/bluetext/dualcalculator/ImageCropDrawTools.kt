package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun CropImageTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var aspect by rememberSaveable { mutableStateOf("1:1") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) bitmap = decodeBitmapFromUri(context, uri)
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("1:1", "4:3", "16:9").forEach { a ->
            if (aspect == a) Button({ aspect = a }, Modifier.weight(1f)) { Text(a) }
            else OutlinedButton({ aspect = a }, Modifier.weight(1f)) { Text(a) }
        }
    }
    bitmap?.let { bmp ->
        val (rw, rh) = when (aspect) { "4:3" -> 4f to 3f; "16:9" -> 16f to 9f; else -> 1f to 1f }
        val targetRatio = rw / rh; val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val cropW = if (srcRatio > targetRatio) (bmp.height * targetRatio).toInt() else bmp.width
        val cropH = if (srcRatio > targetRatio) bmp.height else (bmp.width / targetRatio).toInt()
        val x = ((bmp.width - cropW) / 2).coerceAtLeast(0); val y = ((bmp.height - cropH) / 2).coerceAtLeast(0)
        val cropped = remember(bmp, aspect) { Bitmap.createBitmap(bmp, x, y, cropW, cropH) }
        Image(cropped.asImageBitmap(), "Crop preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 300.dp))
        Button(onClick = { saveBitmapToPictures(context, cropped, "crop") }, modifier = Modifier.fillMaxWidth()) { Text("Save Cropped (${cropW}×${cropH})") }
    }
}

@Composable
internal fun DrawMarkupTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var preview by remember { mutableStateOf(IntSize.Zero) }
    var busy by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("Pick an image and draw on it.") }
    fun process(work: suspend () -> String) {
        busy = true
        scope.launch {
            try {
                status = work()
            } catch (e: IOException) {
                status = "Image error: ${e.localizedMessage}"
            } catch (e: SecurityException) {
                status = "Cannot access image: ${e.localizedMessage}"
            } catch (_: OutOfMemoryError) {
                status = "Image too large for this device"
            } finally {
                busy = false
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) process {
            bitmap = withContext(Dispatchers.IO) { decodeSampledWithExif(context, uri) }
            strokes = emptyList()
            if (bitmap != null) "Drag on the image to draw." else "Could not decode image"
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val source = bitmap
        val points = strokes
        if (uri != null && source != null) process {
            withContext(Dispatchers.IO) {
                val out = source.copy(Bitmap.Config.ARGB_8888, true) ?: throw IOException("Cannot create bitmap")
                try {
                    val canvas = Canvas(out)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.RED; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND
                    }
                    for (stroke in points) for (i in 1 until stroke.size) {
                        canvas.drawLine(stroke[i - 1].x, stroke[i - 1].y, stroke[i].x, stroke[i].y, paint)
                    }
                    context.contentResolver.openOutputStream(uri)?.use {
                        if (!out.compress(Bitmap.CompressFormat.JPEG, 92, it)) throw IOException("JPEG encoding failed")
                    } ?: throw IOException("Cannot open destination")
                } finally {
                    out.recycle()
                }
            }
            "Saved marked-up image!"
        }
    }
    Button({ picker.launch(arrayOf("image/*")) }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Pick Image") }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Text(status, style = MaterialTheme.typography.bodySmall)
    bitmap?.let { bmp ->
        val fit = remember(preview, bmp) { MarkupFit(preview.width.coerceAtLeast(1), preview.height.coerceAtLeast(1), bmp.width, bmp.height) }
        fun map(p: Offset) = Offset(fit.imageX(p.x), fit.imageY(p.y))
        fun project(p: Offset) = Offset(fit.screenX(p.x), fit.screenY(p.y))
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 340.dp).background(androidx.compose.ui.graphics.Color.Black)) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            ComposeCanvas(
                modifier = Modifier.fillMaxSize().onSizeChanged { preview = it }.pointerInput(fit, busy) {
                    if (busy) return@pointerInput
                    detectDragGestures(
                        onDragStart = { start -> strokes = strokes + listOf(listOf(map(start))) },
                        onDrag = { change, _ ->
                            change.consume()
                            val last = strokes.lastOrNull() ?: return@detectDragGestures
                            strokes = strokes.dropLast(1) + listOf(last + map(change.position))
                        }
                    )
                }
            ) {
                clipRect(fit.left, fit.top, size.width - fit.left, size.height - fit.top) {
                    for (pts in strokes) for (i in 1 until pts.size) {
                        drawLine(androidx.compose.ui.graphics.Color.Red, project(pts[i - 1]), project(pts[i]),
                            strokeWidth = 10f * fit.scale, cap = StrokeCap.Round)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton({ strokes = emptyList() }, Modifier.weight(1f), enabled = !busy) { Text("Clear") }
            Button({ save.launch("markup.jpg") }, Modifier.weight(1f), enabled = !busy) { Text("Save") }
        }
    }
}
