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
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var status by rememberSaveable { mutableStateOf("Pick an image and draw on it.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { bitmap = decodeBitmapFromUri(context, uri); strokes = emptyList(); status = "Drag on the image to draw." }
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    Text(status, style = MaterialTheme.typography.bodySmall)
    bitmap?.let { bmp ->
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 340.dp).background(androidx.compose.ui.graphics.Color.Black)) {
            Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            ComposeCanvas(
                modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start -> strokes = strokes + listOf(listOf(start)) },
                        onDrag = { change, _ ->
                            change.consume()
                            val last = strokes.lastOrNull() ?: return@detectDragGestures
                            strokes = strokes.dropLast(1) + listOf(last + change.position)
                        }
                    )
                }
            ) {
                strokes.forEach { pts ->
                    for (i in 0 until pts.size - 1) drawLine(androidx.compose.ui.graphics.Color.Red, pts[i], pts[i + 1], strokeWidth = 8f, cap = StrokeCap.Round)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton({ strokes = emptyList() }, Modifier.weight(1f)) { Text("Clear") }
            Button({
                val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                val c = Canvas(out)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.RED; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND }
                strokes.forEach { pts -> for (i in 0 until pts.size - 1) c.drawLine(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, paint) }
                saveBitmapToPictures(context, out, "markup"); status = "Saved marked-up image!"
            }, Modifier.weight(1f)) { Text("Save") }
        }
    }
}
