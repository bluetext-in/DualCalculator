package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.bluetext.dualcalculator.MediaToolsActivity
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

@Composable
internal fun rememberFilesAccess(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun allowed() = android.os.Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
    var access by remember { mutableStateOf(allowed()) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) access = allowed() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return access
}

internal fun playerMode(mime: String) = when {
    mime.startsWith("audio/") -> MediaToolsActivity.Mode.MUSIC
    mime.startsWith("video/") -> MediaToolsActivity.Mode.VIDEO
    else -> null
}

internal fun openDeviceFile(context: Context, file: File, external: Boolean = false): Boolean = try {
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val mime = fileMimeType(file)
    val mode = if (external) null else playerMode(mime)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (mode != null) {
            setClass(context, MediaToolsActivity::class.java)
            putExtra(MediaToolsActivity.EXTRA_MODE, mode.name)
        }
    }
    context.startActivity(if (mode != null) intent else Intent.createChooser(intent, "Open ${file.name}"))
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
