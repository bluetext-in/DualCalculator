package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ArchiveToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "arc_zip"
        setContent {
            DualCalcTheme {
                ArchiveToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_archive_tool_id"
    }
}

@Composable
private fun ArchiveToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "arc_targz" -> "Create TAR.GZ"
        "arc_extract" -> "Extract Archive"
        "file_hash" -> "Checksum"
        else -> "Create ZIP"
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
                    "arc_targz" -> CreateTarGzTool()
                    "arc_extract" -> ExtractZipTool()
                    "file_hash" -> ChecksumTool()
                    else -> CreateZipTool()
                }
            }
        }
    }
}

@Composable
private fun CreateTarGzTool() {
    val context = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>() }
    var status by remember { mutableStateOf("Pick one or more files to bundle into a .tar.gz archive.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected ->
        uris.clear()
        uris.addAll(selected)
        status = if (uris.isEmpty()) "No files selected" else "${uris.size} file(s) ready"
    }

    Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Files")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.isNotEmpty()) {
        Button(
            onClick = {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "DualCalculator"
                ).apply { mkdirs() }
                val outFile = File(outDir, "archive_${System.currentTimeMillis()}.tar.gz")
                val ok = runCatching {
                    GZIPOutputStream(FileOutputStream(outFile)).use { gzos ->
                        for (uri in uris) {
                            val name = resolveFileName(context, uri).take(99)
                            val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                            gzos.write(createTarHeader(name, data.size.toLong()))
                            gzos.write(data)
                            val pad = (512 - (data.size % 512)) % 512
                            if (pad > 0) gzos.write(ByteArray(pad))
                        }
                        gzos.write(ByteArray(1024)) // EOF blocks
                    }
                }.isSuccess
                status = if (ok) "Saved: ${outFile.name} (${outFile.length() / 1024} KB)" else "TAR.GZ creation failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create TAR.GZ (${uris.size} files)") }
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
    header[154] = 0
    header[155] = ' '.code.toByte()
    return header
}

@Composable
private fun CreateZipTool() {
    val context = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>() }
    var status by remember { mutableStateOf("Pick one or more files to bundle into a ZIP archive.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected ->
        uris.clear()
        uris.addAll(selected)
        status = if (uris.isEmpty()) "No files selected" else "${uris.size} file(s) ready to zip"
    }

    Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Files")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.isNotEmpty()) {
        Button(
            onClick = {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "DualCalculator"
                ).apply { mkdirs() }
                val outFile = File(outDir, "archive_${System.currentTimeMillis()}.zip")
                val ok = runCatching {
                    ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                        val usedNames = mutableSetOf<String>()
                        for (uri in uris) {
                            var name = resolveFileName(context, uri)
                            if (!usedNames.add(name)) {
                                name = "${System.currentTimeMillis()}_$name"
                            }
                            zos.putNextEntry(ZipEntry(name))
                            context.contentResolver.openInputStream(uri)?.use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }.isSuccess
                status = if (ok) "Saved: ${outFile.name} (${outFile.length() / 1024} KB)" else "ZIP creation failed"
                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create ZIP (${uris.size} files)") }
    }
}

@Composable
private fun ExtractZipTool() {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Pick a .zip archive to extract safely (with zip-slip protection).") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val outDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "DualCalculator/extracted_${System.currentTimeMillis()}"
            ).apply { mkdirs() }
            val canonicalRoot = outDir.canonicalPath
            var count = 0
            val ok = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(input).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val target = File(outDir, entry.name)
                            if (!target.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                                throw SecurityException("Blocked unsafe zip path: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                target.mkdirs()
                            } else {
                                target.parentFile?.mkdirs()
                                FileOutputStream(target).use { zis.copyTo(it) }
                                count++
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
            }.isSuccess
            status = if (ok) "Extracted $count file(s) to ${outDir.name}" else "Extraction failed"
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }

    Button(onClick = { picker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick ZIP & Extract")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ChecksumTool() {
    val context = LocalContext.current
    var fileName by remember { mutableStateOf("No file selected") }
    var md5 by remember { mutableStateOf("") }
    var sha256 by remember { mutableStateOf("") }
    var compare by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileName = resolveFileName(context, uri)
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                md5 = digestHex(bytes, "MD5")
                sha256 = digestHex(bytes, "SHA-256")
            }
        }
    }

    Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick File")
    }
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
        OutlinedTextField(
            value = compare,
            onValueChange = { compare = it },
            label = { Text("Paste hash to verify") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (compare.isNotBlank()) {
            val c = compare.trim().lowercase()
            val match = c == md5 || c == sha256
            Text(
                text = if (match) "✓ Hash matches" else "✕ Does not match",
                fontWeight = FontWeight.Bold,
                color = if (match) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun resolveFileName(context: Context, uri: Uri): String {
    var name = "file_${System.currentTimeMillis()}"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && !c.isNull(idx)) name = c.getString(idx)
        }
    }
    return name
}

private fun digestHex(bytes: ByteArray, algorithm: String): String {
    return MessageDigest.getInstance(algorithm)
        .digest(bytes)
        .joinToString("") { "%02x".format(it) }
}

private fun copyHash(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
}
