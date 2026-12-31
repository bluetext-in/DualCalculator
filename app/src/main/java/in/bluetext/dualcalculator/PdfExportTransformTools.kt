package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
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
internal fun PdfToImagesTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var status by rememberSaveable { mutableStateOf("Pick a PDF to export every page as a PNG image.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; status = "PDF ready. Tap Export to render all pages." }
    }
    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDF") }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    pdfUri?.let { uri ->
        Button(
            onClick = {
                val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "DualCalculator").apply { mkdirs() }
                var exported = 0
                val ok = withPdfRenderer(context, uri) { renderer ->
                    val ts = System.currentTimeMillis()
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            FileOutputStream(File(outDir, "pdf_${ts}_p${i + 1}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
internal fun PdfRotateTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var degrees by rememberSaveable { mutableIntStateOf(90) }
    var status by rememberSaveable { mutableStateOf("Pick a PDF to rotate all pages.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; status = "PDF ready." }
    }
    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDF") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(90, 180, 270).forEach { deg ->
            if (degrees == deg) Button({ degrees = deg }, Modifier.weight(1f)) { Text("${deg}°") }
            else OutlinedButton({ degrees = deg }, Modifier.weight(1f)) { Text("${deg}°") }
        }
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "rotated") { bmp, _, _ ->
                    Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
                }
                status = if (saved != null) "Saved: ${saved.name}" else "Rotation failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Rotate & Save PDF") }
    }
}

@Composable
internal fun PdfWatermarkTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var wmText by rememberSaveable { mutableStateOf("CONFIDENTIAL") }
    var status by rememberSaveable { mutableStateOf("Pick a PDF to stamp a watermark on every page.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; status = "PDF ready." }
    }
    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDF") }
    OutlinedTextField(wmText, { wmText = it }, label = { Text("Watermark text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Text(status, style = MaterialTheme.typography.bodyMedium)
    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "watermark") { bmp, _, _ ->
                    val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    val c = Canvas(out)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 229, 72, 77); textSize = (out.width / 10f).coerceAtLeast(36f); textAlign = Paint.Align.CENTER }
                    c.save(); c.rotate(-35f, out.width / 2f, out.height / 2f); c.drawText(wmText, out.width / 2f, out.height / 2f, paint); c.restore()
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
internal fun PdfPageNumTool() {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var status by rememberSaveable { mutableStateOf("Pick a PDF to add page numbers (e.g. Page 1 of 5).") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; status = "PDF ready." }
    }
    Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick PDF") }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    pdfUri?.let { uri ->
        Button(
            onClick = {
                val saved = transformPdfPages(context, uri, "numbered") { bmp, idx, total ->
                    val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    val c = Canvas(out)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = (out.width / 32f).coerceAtLeast(22f); textAlign = Paint.Align.CENTER }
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
