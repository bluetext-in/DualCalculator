package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun PdfSignTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var status by rememberSaveable { mutableStateOf("Draw your signature below, then pick a PDF to stamp it.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; status = "PDF ready. Tap Sign & Save." }
    }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        ComposeCanvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(androidx.compose.ui.graphics.Color.White)
                .pointerInput(Unit) {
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
                for (i in 0 until pts.size - 1) {
                    drawLine(androidx.compose.ui.graphics.Color.Black, pts[i], pts[i + 1], strokeWidth = 6f, cap = StrokeCap.Round)
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { strokes = emptyList() }, modifier = Modifier.weight(1f)) { Text("Clear Pad") }
        Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.weight(1f)) { Text("Pick PDF") }
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            enabled = strokes.isNotEmpty(),
            onClick = {
                val saved = transformPdfPages(context, uri, "signed") { bmp, idx, total ->
                    if (idx != total - 1) bmp else {
                        val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                        val c = Canvas(out)
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; strokeWidth = 6f; strokeCap = Paint.Cap.ROUND }
                        val ox = out.width - 360f
                        val oy = out.height - 180f
                        strokes.forEach { pts ->
                            for (i in 0 until pts.size - 1) {
                                c.drawLine(ox + pts[i].x * 0.45f, oy + pts[i].y * 0.45f, ox + pts[i + 1].x * 0.45f, oy + pts[i + 1].y * 0.45f, paint)
                            }
                        }
                        out
                    }
                }
                status = if (saved != null) "Saved: ${saved.name}" else "Sign failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Sign Last Page & Save") }
    }
}

@Composable
internal fun PdfViewerTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    var pageCount by rememberSaveable { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    fun loadPage(uri: Uri, index: Int) {
        withPdfRenderer(context, uri) { renderer ->
            pageCount = renderer.pageCount
            val safeIdx = index.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
            pageIndex = safeIdx
            renderer.openPage(safeIdx).use { page ->
                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                pageBitmap = bmp
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; loadPage(uri, 0) }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Open PDF") }

    pageBitmap?.let { bmp ->
        Text("Page ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.titleSmall)
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val previewHeight = (maxWidth * 0.95f).coerceIn(220.dp, 460.dp)
                Image(bmp.asImageBitmap(), "PDF page", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(previewHeight).padding(6.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(enabled = pageIndex > 0, onClick = { pdfUri?.let { loadPage(it, pageIndex - 1) } }, modifier = Modifier.weight(1f)) { Text("Prev") }
            OutlinedButton(enabled = pageIndex < pageCount - 1, onClick = { pdfUri?.let { loadPage(it, pageIndex + 1) } }, modifier = Modifier.weight(1f)) { Text("Next") }
        }
    }
}
