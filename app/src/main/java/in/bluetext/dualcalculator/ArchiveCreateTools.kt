package `in`.bluetext.dualcalculator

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
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Composable
internal fun CreateTarGzTool() {
    val context = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>() }
    var status by rememberSaveable { mutableStateOf("Pick one or more files to bundle into a .tar.gz archive.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected ->
        uris.clear(); uris.addAll(selected)
        status = if (uris.isEmpty()) "No files selected" else "${uris.size} file(s) ready"
    }
    Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick Files") }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    if (uris.isNotEmpty()) {
        Button(onClick = {
            val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DualCalculator").apply { mkdirs() }
            val outFile = File(outDir, "archive_${System.currentTimeMillis()}.tar.gz")
            val ok = runCatching {
                GZIPOutputStream(FileOutputStream(outFile)).use { gzos ->
                    for (uri in uris) {
                        val name = resolveArchiveFileName(context, uri).take(99)
                        val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                        gzos.write(createTarHeader(name, data.size.toLong()))
                        gzos.write(data)
                        val pad = (512 - (data.size % 512)) % 512
                        if (pad > 0) gzos.write(ByteArray(pad))
                    }
                    gzos.write(ByteArray(1024))
                }
            }.isSuccess
            status = if (ok) "Saved: ${outFile.name} (${outFile.length() / 1024} KB)" else "TAR.GZ creation failed"
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("Create TAR.GZ (${uris.size} files)") }
    }
}

private fun createTarHeader(name: String, size: Long): ByteArray {
    val header = ByteArray(512)
    name.toByteArray(Charsets.UTF_8).copyInto(header, 0)
    "0000644\u0000".toByteArray().copyInto(header, 100)
    "0000000\u0000".toByteArray().copyInto(header, 108)
    "0000000\u0000".toByteArray().copyInto(header, 116)
    size.toString(8).padStart(11, '0').toByteArray().copyInto(header, 124)
    (System.currentTimeMillis() / 1000L).toString(8).padStart(11, '0').toByteArray().copyInto(header, 136)
    "        ".toByteArray().copyInto(header, 148)
    header[156] = '0'.code.toByte()
    "ustar\u000000".toByteArray().copyInto(header, 257)
    var sum = 0
    for (b in header) sum += (b.toInt() and 0xFF)
    sum.toString(8).padStart(6, '0').toByteArray().copyInto(header, 148)
    header[154] = 0; header[155] = ' '.code.toByte()
    return header
}

@Composable
internal fun CreateZipTool() {
    val context = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>() }
    var status by rememberSaveable { mutableStateOf("Pick one or more files to bundle into a ZIP archive.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected ->
        uris.clear(); uris.addAll(selected)
        status = if (uris.isEmpty()) "No files selected" else "${uris.size} file(s) ready to zip"
    }
    Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick Files") }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    if (uris.isNotEmpty()) {
        Button(onClick = {
            val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DualCalculator").apply { mkdirs() }
            val outFile = File(outDir, "archive_${System.currentTimeMillis()}.zip")
            val ok = runCatching {
                ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                    val usedNames = mutableSetOf<String>()
                    for (uri in uris) {
                        var name = resolveArchiveFileName(context, uri)
                        if (!usedNames.add(name)) name = "${System.currentTimeMillis()}_$name"
                        zos.putNextEntry(ZipEntry(name))
                        context.contentResolver.openInputStream(uri)?.use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }.isSuccess
            status = if (ok) "Saved: ${outFile.name} (${outFile.length() / 1024} KB)" else "ZIP creation failed"
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("Create ZIP (${uris.size} files)") }
    }
}
