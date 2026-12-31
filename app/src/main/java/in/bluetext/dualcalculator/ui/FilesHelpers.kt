package `in`.bluetext.dualcalculator.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import java.io.File
import java.util.Locale

internal data class FileCategoryChip(
    val id: String,
    val title: String,
    val icon: ImageVector
)

internal val FILE_IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
internal val FILE_VIDEO_EXTS = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp")
internal val FILE_AUDIO_EXTS = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac")
internal val FILE_DOC_EXTS = setOf("pdf", "doc", "docx", "txt", "rtf", "xls", "xlsx", "ppt", "pptx", "csv")
internal val FILE_ZIP_EXTS = setOf("zip", "rar", "7z", "tar", "gz")
internal val FILE_APK_EXTS = setOf("apk")

internal fun defaultFileCategoryChips(): List<FileCategoryChip> = listOf(
    FileCategoryChip("quick", "Recent", Icons.Rounded.History),
    FileCategoryChip("phone", "Phone", Icons.Rounded.PhoneAndroid),
    FileCategoryChip("gallery", "Images", Icons.Rounded.Image),
    FileCategoryChip("video", "Videos", Icons.Rounded.VideoLibrary),
    FileCategoryChip("music", "Music", Icons.Rounded.MusicNote),
    FileCategoryChip("docs", "Docs", Icons.Rounded.Description),
    FileCategoryChip("zip", "Archives", Icons.Rounded.FolderZip),
    FileCategoryChip("apk", "APK", Icons.Rounded.PhoneAndroid),
    FileCategoryChip("browser", "Browser", Icons.Rounded.Public),
    FileCategoryChip("locker", "Locker", Icons.Rounded.Lock),
    FileCategoryChip("recycle", "Bin", Icons.Rounded.Delete)
)

internal fun collectByExtensions(roots: List<File>, exts: Set<String>, limit: Int = 500): List<File> {
    val result = mutableListOf<File>()
    fun walk(dir: File, depth: Int) {
        if (depth > 5 || result.size >= limit || !dir.exists() || !dir.isDirectory) return
        val children = dir.listFiles() ?: return
        for (file in children) {
            if (result.size >= limit) return
            if (file.name.startsWith(".")) continue
            if (file.isDirectory) walk(file, depth + 1)
            else if (file.extension.lowercase(Locale.US) in exts) result.add(file)
        }
    }
    roots.forEach { walk(it, 0) }
    return result.distinctBy { it.absolutePath }
}

internal fun collectAllFiles(roots: List<File>, limit: Int = 500): List<File> {
    val result = mutableListOf<File>()
    fun walk(dir: File, depth: Int) {
        if (depth > 5 || result.size >= limit || !dir.exists() || !dir.isDirectory) return
        val children = dir.listFiles() ?: return
        for (file in children) {
            if (result.size >= limit) return
            if (file.name.startsWith(".")) continue
            result.add(file)
            if (file.isDirectory) walk(file, depth + 1)
        }
    }
    roots.forEach { walk(it, 0) }
    return result.distinctBy { it.absolutePath }
}

internal fun loadFilesForCategory(
    rootDir: File,
    currentDir: File,
    recycleDir: File,
    selectedChip: String,
    hasAllFilesAccess: Boolean,
    favoritePaths: Set<String>
): List<File> {
    if (selectedChip == "recycle") return recycleDir.listFiles()?.toList() ?: emptyList()
    if (!hasAllFilesAccess) return emptyList()
    return try {
        when (selectedChip) {
            "quick" -> collectAllFiles(
                listOf("Download", "DCIM/Camera", "Pictures", "Documents", "Movies", "Music").map { File(rootDir, it) },
                limit = 120
            ).sortedByDescending { it.lastModified() }
            "gallery" -> collectByExtensions(listOf("DCIM", "Pictures", "Download").map { File(rootDir, it) }, FILE_IMAGE_EXTS)
            "video" -> collectByExtensions(listOf("DCIM", "Movies", "Download").map { File(rootDir, it) }, FILE_VIDEO_EXTS)
            "music" -> collectByExtensions(listOf("Music", "Download", "Ringtones").map { File(rootDir, it) }, FILE_AUDIO_EXTS)
            "docs" -> collectByExtensions(listOf("Documents", "Download").map { File(rootDir, it) }, FILE_DOC_EXTS)
            "zip" -> collectByExtensions(listOf("Download", "Documents").map { File(rootDir, it) }, FILE_ZIP_EXTS)
            "apk" -> collectByExtensions(listOf(File(rootDir, "Download")), FILE_APK_EXTS)
            "favorites" -> favoritePaths.mapNotNull { File(it).takeIf { f -> f.exists() } }
            else -> currentDir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()
        }.distinctBy { it.absolutePath }
    } catch (_: Exception) {
        emptyList()
    }
}

internal fun filterAndSortFiles(
    rawEntries: List<File>,
    query: String,
    selectedChip: String,
    currentDir: File,
    hasAllFilesAccess: Boolean,
    sortMode: String,
    sortAscending: Boolean
): List<File> {
    val trimmed = query.trim()
    val filtered = if (trimmed.isEmpty()) {
        rawEntries
    } else if (selectedChip == "phone" && hasAllFilesAccess) {
        val matches = mutableListOf<File>()
        fun search(dir: File, depth: Int) {
            if (depth > 5 || matches.size >= 200 || !dir.exists() || !dir.isDirectory) return
            val children = dir.listFiles() ?: return
            for (file in children) {
                if (matches.size >= 200) return
                if (file.name.startsWith(".")) continue
                if (file.name.contains(trimmed, ignoreCase = true)) matches.add(file)
                if (file.isDirectory) search(file, depth + 1)
            }
        }
        search(currentDir, 0)
        matches.distinctBy { it.absolutePath }
    } else {
        rawEntries.filter { it.name.contains(trimmed, ignoreCase = true) }
    }
    val comparator = when (sortMode) {
        "name" -> compareBy<File> { it.name.lowercase(Locale.US) }
        "size" -> compareBy<File> { it.length() }
        "type" -> compareBy<File> { it.extension.lowercase(Locale.US) }.thenBy { it.name.lowercase(Locale.US) }
        else -> compareBy<File> { it.lastModified() }
    }
    val ordered = if (sortAscending) comparator else comparator.reversed()
    return filtered.sortedWith(compareByDescending<File> { it.isDirectory }.then(ordered))
}

internal fun buildBreadcrumbs(currentDir: File, rootDir: File): List<File> {
    val chain = mutableListOf<File>()
    var cursor: File? = currentDir
    while (cursor != null && cursor.absolutePath.startsWith(rootDir.absolutePath)) {
        chain.add(cursor)
        if (cursor.absolutePath == rootDir.absolutePath) break
        cursor = cursor.parentFile
    }
    return if (chain.isEmpty()) listOf(rootDir) else chain.reversed()
}
