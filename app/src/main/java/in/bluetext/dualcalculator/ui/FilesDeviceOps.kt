package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

internal fun readStorageStats(): Triple<Double, Double, Float> = try {
    val stat = StatFs(Environment.getDataDirectory().path)
    val total = stat.totalBytes.toDouble()
    val free = stat.availableBytes.toDouble()
    val used = (total - free).coerceAtLeast(0.0)
    Triple(used / 1_073_741_824.0, total / 1_073_741_824.0, (used / total).toFloat().coerceIn(0f, 1f))
} catch (_: Exception) {
    Triple(0.0, 0.0, 0f)
}

internal fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

internal fun fileMimeType(file: File): String {
    val ext = file.extension.lowercase(Locale.US)
    return if (ext == "apk") "application/vnd.android.package-archive"
    else MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

internal fun fileSubtitle(file: File): String =
    if (file.isDirectory) "${file.list()?.size ?: 0} item(s)" else formatFileSize(file.length())

internal fun openDeviceFile(context: Context, file: File): Boolean = try {
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, fileMimeType(file))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
    true
} catch (_: Exception) {
    Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
    false
}

internal fun shareDeviceFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = fileMimeType(file)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    } catch (_: Exception) {
        Toast.makeText(context, "Could not share this file", Toast.LENGTH_SHORT).show()
    }
}
