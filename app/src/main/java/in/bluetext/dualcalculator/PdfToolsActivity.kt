package `in`.bluetext.dualcalculator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import java.io.File
import java.io.FileOutputStream

class PdfToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

@Composable
private fun PdfMergeTool() {
    val context = LocalContext.current
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("Pick 2 or more PDFs to merge into one.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected ->
        uris = selected
        status = if (selected.isEmpty()) "No PDFs selected" else "${selected.size} PDF(s) ready"
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDFs")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.size >= 2) {
        Button(
            onClick = {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "DualCalculator"
                ).apply { mkdirs() }
                val outFile = File(outDir, "merged_${System.currentTimeMillis()}.pdf")
                val doc = PdfDocument()
                var pageNum = 1
                val ok = runCatching {
                    for (uri in uris) {
                        withPdfRenderer(context, uri) { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { page ->
                                    val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pageNum++).create()
                                    val p = doc.startPage(info)
                                    p.canvas.drawBitmap(bmp, 0f, 0f, null)
                                    doc.finishPage(p)
                                }
                            }
                        }
                    }
                    FileOutputStream(outFile).use { doc.writeTo(it) }
                }.isSuccess
                doc.close()
                status = if (ok) "Saved: ${outFile.name} (${pageNum - 1} pages)" else "Merge failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Merge ${uris.size} PDFs") }
    }
}

@Composable
private fun PdfSplitTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var fromText by remember { mutableStateOf("1") }
    var toText by remember { mutableStateOf("1") }
    var totalPages by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Pick a PDF to extract a page range.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            withPdfRenderer(context, uri) { r ->
                totalPages = r.pageCount
                toText = r.pageCount.toString()
                status = "Loaded PDF ($totalPages pages)"
            }
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDF")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = fromText, onValueChange = { fromText = it }, label = { Text("From page") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = toText, onValueChange = { toText = it }, label = { Text("To page") }, singleLine = true, modifier = Modifier.weight(1f))
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            onClick = {
                val start = ((fromText.toIntOrNull() ?: 1) - 1).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                val end = ((toText.toIntOrNull() ?: totalPages) - 1).coerceIn(start, (totalPages - 1).coerceAtLeast(0))
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "DualCalculator"
                ).apply { mkdirs() }
                val outFile = File(outDir, "split_${start + 1}-${end + 1}_${System.currentTimeMillis()}.pdf")
                val doc = PdfDocument()
                var pageNum = 1
                val ok = withPdfRenderer(context, uri) { renderer ->
                    for (i in start..end) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pageNum++).create()
                            val p = doc.startPage(info)
                            p.canvas.drawBitmap(bmp, 0f, 0f, null)
                            doc.finishPage(p)
                        }
                    }
                }
                if (ok) runCatching { FileOutputStream(outFile).use { doc.writeTo(it) } }
                doc.close()
                status = if (ok) "Saved: ${outFile.name}" else "Split failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Extract Range & Save") }
    }
}

@Composable
private fun PdfFlipTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var horizontal by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Pick a PDF to mirror all pages.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            status = "PDF ready."
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDF")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (horizontal) {
            Button(onClick = { horizontal = true }, modifier = Modifier.weight(1f)) { Text("Horizontal") }
            OutlinedButton(onClick = { horizontal = false }, modifier = Modifier.weight(1f)) { Text("Vertical") }
        } else {
            OutlinedButton(onClick = { horizontal = true }, modifier = Modifier.weight(1f)) { Text("Horizontal") }
            Button(onClick = { horizontal = false }, modifier = Modifier.weight(1f)) { Text("Vertical") }
        }
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "flipped") { bmp, _, _ ->
                    val m = Matrix().apply {
                        if (horizontal) postScale(-1f, 1f, bmp.width / 2f, bmp.height / 2f)
                        else postScale(1f, -1f, bmp.width / 2f, bmp.height / 2f)
                    }
                    Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                }
                status = if (saved != null) "Saved: ${saved.name}" else "Flip failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Flip & Save PDF") }
    }
}

@Composable
private fun PdfSignTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var status by remember { mutableStateOf("Draw your signature below, then pick a PDF to stamp it.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            status = "PDF ready. Tap Sign & Save."
        }
    }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Canvas(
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
                    drawLine(
                        color = androidx.compose.ui.graphics.Color.Black,
                        start = pts[i],
                        end = pts[i + 1],
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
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
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.BLACK
                            strokeWidth = 6f
                            strokeCap = Paint.Cap.ROUND
                        }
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

private fun withPdfRenderer(context: Context, uri: Uri, block: (PdfRenderer) -> Unit): Boolean {
    return runCatching {
        val temp = File(context.cacheDir, "tmp_pdf_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return false
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    block(renderer)
                }
            }
        } finally {
            temp.delete()
        }
        true
    }.getOrDefault(false)
}

@Composable
private fun PdfViewerTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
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
        if (uri != null) {
            pdfUri = uri
            loadPage(uri, 0)
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Open PDF")
    }

    pageBitmap?.let { bmp ->
        Text("Page ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.titleSmall)
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF page",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(420.dp).padding(6.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = pageIndex > 0,
                onClick = { pdfUri?.let { loadPage(it, pageIndex - 1) } },
                modifier = Modifier.weight(1f)
            ) { Text("Prev") }
            OutlinedButton(
                enabled = pageIndex < pageCount - 1,
                onClick = { pdfUri?.let { loadPage(it, pageIndex + 1) } },
                modifier = Modifier.weight(1f)
            ) { Text("Next") }
        }
    }
}

@Composable
private fun PdfToImagesTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("Pick a PDF to export every page as a PNG image.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            status = "PDF ready. Tap Export to render all pages."
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDF")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            onClick = {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "DualCalculator"
                ).apply { mkdirs() }
                var exported = 0
                val ok = withPdfRenderer(context, uri) { renderer ->
                    val ts = System.currentTimeMillis()
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val outFile = File(outDir, "pdf_${ts}_p${i + 1}.png")
                            FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            exported++
                        }
                    }
                }
                status = if (ok) "Exported $exported page(s) to Pictures/DualCalculator" else "Export failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export All Pages as PNG") }
    }
}

@Composable
private fun PdfRotateTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var degrees by remember { mutableIntStateOf(90) }
    var status by remember { mutableStateOf("Pick a PDF to rotate all pages.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            status = "PDF ready."
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDF")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(90, 180, 270).forEach { deg ->
            if (degrees == deg) {
                Button(onClick = { degrees = deg }, modifier = Modifier.weight(1f)) { Text("${deg}°") }
            } else {
                OutlinedButton(onClick = { degrees = deg }, modifier = Modifier.weight(1f)) { Text("${deg}°") }
            }
        }
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "rotated") { bmp, _, _ ->
                    val m = Matrix().apply { postRotate(degrees.toFloat()) }
                    Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                }
                status = if (saved != null) "Saved: ${saved.name}" else "Rotation failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Rotate & Save PDF") }
    }
}

@Composable
private fun PdfWatermarkTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var wmText by remember { mutableStateOf("CONFIDENTIAL") }
    var status by remember { mutableStateOf("Pick a PDF to stamp a watermark on every page.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            status = "PDF ready."
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDF")
    }
    OutlinedTextField(
        value = wmText,
        onValueChange = { wmText = it },
        label = { Text("Watermark text") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "watermark") { bmp, _, _ ->
                    val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    val c = Canvas(out)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(90, 229, 72, 77)
                        textSize = (out.width / 10f).coerceAtLeast(36f)
                        textAlign = Paint.Align.CENTER
                    }
                    c.save()
                    c.rotate(-35f, out.width / 2f, out.height / 2f)
                    c.drawText(wmText, out.width / 2f, out.height / 2f, paint)
                    c.restore()
                    out
                }
                status = if (saved != null) "Saved: ${saved.name}" else "Watermark failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Apply Watermark & Save PDF") }
    }
}

@Composable
private fun PdfPageNumTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("Pick a PDF to add page numbers (e.g. Page 1 of 5).") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            status = "PDF ready."
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick PDF")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "numbered") { bmp, idx, total ->
                    val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    val c = Canvas(out)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.DKGRAY
                        textSize = (out.width / 32f).coerceAtLeast(22f)
                        textAlign = Paint.Align.CENTER
                    }
                    c.drawText("Page ${idx + 1} of $total", out.width / 2f, out.height - 28f, paint)
                    out
                }
                status = if (saved != null) "Saved: ${saved.name}" else "Numbering failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add Page Numbers & Save PDF") }
    }
}

private fun transformPdfPages(
    context: Context,
    uri: Uri,
    prefix: String,
    transform: (Bitmap, Int, Int) -> Bitmap
): File? {
    val outDir = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        "DualCalculator"
    ).apply { mkdirs() }
    val outFile = File(outDir, "${prefix}_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    return try {
        val ok = withPdfRenderer(context, uri) { renderer ->
            val total = renderer.pageCount
            for (i in 0 until total) {
                renderer.openPage(i).use { page ->
                    val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val outBmp = transform(bmp, i, total)
                    val info = PdfDocument.PageInfo.Builder(outBmp.width, outBmp.height, i + 1).create()
                    val pdfPage = doc.startPage(info)
                    pdfPage.canvas.drawBitmap(outBmp, 0f, 0f, null)
                    doc.finishPage(pdfPage)
                }
            }
        }
        if (!ok) return null
        FileOutputStream(outFile).use { doc.writeTo(it) }
        outFile
    } catch (_: Exception) {
        null
    } finally {
        doc.close()
    }
}
