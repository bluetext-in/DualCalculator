package `in`.bluetext.dualcalculator

import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

@Composable
internal fun ExtractZipTool() {
    val context = LocalContext.current
    var status by rememberSaveable { mutableStateOf("Pick a .zip archive to extract safely (with zip-slip protection).") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DualCalculator/extracted_${System.currentTimeMillis()}").apply { mkdirs() }
            val canonicalRoot = outDir.canonicalPath
            var count = 0
            val ok = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(input).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val target = File(outDir, entry.name)
                            if (!target.canonicalPath.startsWith(canonicalRoot + File.separator)) throw SecurityException("Blocked unsafe zip path: ${entry.name}")
                            if (entry.isDirectory) target.mkdirs()
                            else { target.parentFile?.mkdirs(); FileOutputStream(target).use { zis.copyTo(it) }; count++ }
                            zis.closeEntry(); entry = zis.nextEntry
                        }
                    }
                }
            }.isSuccess
            status = if (ok) "Extracted $count file(s) to ${outDir.name}" else "Extraction failed"
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }
    Button(onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick ZIP & Extract") }
    Text(status, style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun ChecksumTool() {
    val context = LocalContext.current
    var fileName by rememberSaveable { mutableStateOf("No file selected") }
    var md5 by rememberSaveable { mutableStateOf("") }
    var sha256 by rememberSaveable { mutableStateOf("") }
    var compare by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileName = resolveArchiveFileName(context, uri)
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) { md5 = digestHex(bytes, "MD5"); sha256 = digestHex(bytes, "SHA-256") }
        }
    }
    Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Pick File") }
    Text("File: $fileName", style = MaterialTheme.typography.labelLarge)
    if (sha256.isNotEmpty()) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MD5", fontWeight = FontWeight.Bold)
                Text(md5, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { copyHash(context, "MD5", md5) }) { Text("Copy MD5") }
                Text("SHA-256", fontWeight = FontWeight.Bold)
                Text(sha256, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { copyHash(context, "SHA-256", sha256) }) { Text("Copy SHA-256") }
            }
        }
        OutlinedTextField(compare, { compare = it }, label = { Text("Paste hash to verify") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (compare.isNotBlank()) {
            val c = compare.trim().lowercase()
            val match = c == md5 || c == sha256
            Text(if (match) "✓ Hash matches" else "✕ Does not match", fontWeight = FontWeight.Bold, color = if (match) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
    }
}
