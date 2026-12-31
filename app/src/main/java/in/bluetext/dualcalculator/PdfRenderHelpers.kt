package `in`.bluetext.dualcalculator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream

internal fun withPdfRenderer(context: Context, uri: Uri, block: (PdfRenderer) -> Unit): Boolean {
    return runCatching {
        val temp = File(context.cacheDir, "tmp_pdf_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return false
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> block(renderer) }
            }
        } finally {
            temp.delete()
        }
        true
    }.getOrDefault(false)
}

internal fun transformPdfPages(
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
