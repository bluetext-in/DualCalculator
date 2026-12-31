package `in`.bluetext.dualcalculator

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.FileOutputStream

@Composable
internal fun ImagesToPdfTool() {
    val context = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>() }
    var status by rememberSaveable { mutableStateOf("Select 1 or more images to merge into a PDF.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { selected ->
        uris.clear()
        uris.addAll(selected)
        status = if (uris.isEmpty()) "No images selected" else "${uris.size} image(s) ready"
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Images")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.isNotEmpty()) {
        Button(
            onClick = {
                val doc = PdfDocument()
                var pageIndex = 1
                runCatching {
                    for (uri in uris) {
                        val bmp = context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        } ?: continue
                        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pageIndex++).create()
                        val page = doc.startPage(pageInfo)
                        page.canvas.drawBitmap(bmp, 0f, 0f, null)
                        doc.finishPage(page)
                    }
                    val outDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "DualCalculator"
                    ).apply { mkdirs() }
                    val outFile = File(outDir, "merged_${System.currentTimeMillis()}.pdf")
                    FileOutputStream(outFile).use { doc.writeTo(it) }
                    status = "Saved PDF: ${outFile.name} (${outFile.length() / 1024} KB)"
                    Toast.makeText(context, "PDF saved to Downloads/DualCalculator", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "PDF export failed", Toast.LENGTH_SHORT).show()
                }
                doc.close()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create PDF (${uris.size} pages)")
        }
    }
}
