package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream

@Composable
internal fun PdfMergeTool() {
    val context = LocalContext.current
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by rememberSaveable { mutableStateOf("Pick 2 or more PDFs to merge into one.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected ->
        uris = selected
        status = if (selected.isEmpty()) "No PDFs selected" else "${selected.size} PDF(s) ready"
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDFs") }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.size >= 2) {
        Button(
            onClick = {
                val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DualCalculator").apply { mkdirs() }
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
                                    val p = doc.startPage(info); p.canvas.drawBitmap(bmp, 0f, 0f, null); doc.finishPage(p)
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
internal fun PdfSplitTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var fromText by rememberSaveable { mutableStateOf("1") }
    var toText by rememberSaveable { mutableStateOf("1") }
    var totalPages by rememberSaveable { mutableIntStateOf(0) }
    var status by rememberSaveable { mutableStateOf("Pick a PDF to extract a page range.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            withPdfRenderer(context, uri) { r -> totalPages = r.pageCount; toText = r.pageCount.toString(); status = "Loaded PDF ($totalPages pages)" }
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDF") }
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
                val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DualCalculator").apply { mkdirs() }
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
                            val p = doc.startPage(info); p.canvas.drawBitmap(bmp, 0f, 0f, null); doc.finishPage(p)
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
internal fun PdfFlipTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var horizontal by rememberSaveable { mutableStateOf(true) }
    var status by rememberSaveable { mutableStateOf("Pick a PDF to mirror all pages.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; status = "PDF ready." }
    }

    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDF") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (horizontal) {
            Button({ horizontal = true }, Modifier.weight(1f)) { Text("Horizontal") }
            OutlinedButton({ horizontal = false }, Modifier.weight(1f)) { Text("Vertical") }
        } else {
            OutlinedButton({ horizontal = true }, Modifier.weight(1f)) { Text("Horizontal") }
            Button({ horizontal = false }, Modifier.weight(1f)) { Text("Vertical") }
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
