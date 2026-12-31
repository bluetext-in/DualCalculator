package `in`.bluetext.dualcalculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import `in`.bluetext.dualcalculator.data.VaultContact
import `in`.bluetext.dualcalculator.data.VaultFile
import java.util.Locale

internal fun formatLockerBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

internal fun deviceFreeBytes(): Long = runCatching {
    StatFs(Environment.getDataDirectory().path).availableBytes
}.getOrDefault(0L)

internal fun lockerCategoryTabs(): List<Triple<String, String, ImageVector>> = listOf(
    Triple("all", "All", Icons.Rounded.Folder),
    Triple("photos", "Photos", Icons.Rounded.Image),
    Triple("videos", "Videos", Icons.Rounded.VideoLibrary),
    Triple("music", "Music", Icons.Rounded.AudioFile),
    Triple("files", "Files", Icons.Rounded.Description),
    Triple("contacts", "Contacts", Icons.Rounded.Contacts),
    Triple("notes", "Notes", Icons.Rounded.Note),
    Triple("bin", "Recycle Bin", Icons.Rounded.Delete)
)

internal fun filterAndSortLockerFiles(
    activeFiles: List<VaultFile>,
    trashedFiles: List<VaultFile>,
    selectedTab: String,
    query: String,
    sortMode: String,
    sortAscending: Boolean
): List<VaultFile> {
    val base = when (selectedTab) {
        "photos" -> activeFiles.filter { it.mimeType.startsWith("image/") }
        "videos" -> activeFiles.filter { it.mimeType.startsWith("video/") }
        "music" -> activeFiles.filter { it.mimeType.startsWith("audio/") }
        "files" -> activeFiles.filter {
            !it.mimeType.startsWith("image/") &&
                !it.mimeType.startsWith("video/") &&
                !it.mimeType.startsWith("audio/")
        }
        "bin" -> trashedFiles
        else -> activeFiles
    }
    val searched = if (query.isBlank()) base else base.filter {
        it.displayName.contains(query.trim(), ignoreCase = true)
    }
    val sorted = when (sortMode) {
        "name" -> searched.sortedBy { it.displayName.lowercase(Locale.US) }
        "size" -> searched.sortedBy { it.sizeBytes }
        else -> searched.sortedBy { it.addedAt }
    }
    return if (sortAscending) sorted else sorted.reversed()
}

internal fun copyContactsToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

internal fun exportContactsVCard(context: Context, contacts: List<VaultContact>, title: String) {
    val vcard = contacts.joinToString("\n") {
        "BEGIN:VCARD\nVERSION:3.0\nFN:${it.name}\nTEL:${it.phone}\nEND:VCARD"
    }
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/x-vcard"
        putExtra(Intent.EXTRA_TEXT, vcard)
    }
    runCatching { context.startActivity(Intent.createChooser(share, title)) }
}
