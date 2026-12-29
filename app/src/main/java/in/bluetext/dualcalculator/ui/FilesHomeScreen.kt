package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import `in`.bluetext.dualcalculator.ui.components.ExpressiveSectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class FileCategoryChip(
    val id: String,
    val title: String,
    val icon: ImageVector
)

private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
private val VIDEO_EXTS = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp")
private val AUDIO_EXTS = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac")
private val DOC_EXTS = setOf("pdf", "doc", "docx", "txt", "rtf", "xls", "xlsx", "ppt", "pptx", "csv")
private val ZIP_EXTS = setOf("zip", "rar", "7z", "tar", "gz")
private val APK_EXTS = setOf("apk")

private fun collectByExtensions(roots: List<File>, exts: Set<String>, limit: Int = 500): List<File> {
    val result = mutableListOf<File>()
    fun walk(dir: File, depth: Int) {
        if (depth > 5 || result.size >= limit || !dir.exists() || !dir.isDirectory) return
        val children = dir.listFiles() ?: return
        for (file in children) {
            if (result.size >= limit) return
            if (file.name.startsWith(".")) continue
            if (file.isDirectory) {
                walk(file, depth + 1)
            } else if (file.extension.lowercase(Locale.US) in exts) {
                result.add(file)
            }
        }
    }
    roots.forEach { walk(it, 0) }
    return result.distinctBy { it.absolutePath }
}

private fun collectAllFiles(roots: List<File>, limit: Int = 500): List<File> {
    val result = mutableListOf<File>()
    fun walk(dir: File, depth: Int) {
        if (depth > 5 || result.size >= limit || !dir.exists() || !dir.isDirectory) return
        val children = dir.listFiles() ?: return
        for (file in children) {
            if (result.size >= limit) return
            if (file.name.startsWith(".")) continue
            if (file.isDirectory) {
                result.add(file)
                walk(file, depth + 1)
            } else {
                result.add(file)
            }
        }
    }
    roots.forEach { walk(it, 0) }
    return result.distinctBy { it.absolutePath }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun mimeType(file: File): String {
    val ext = file.extension.lowercase(Locale.US)
    return when (ext) {
        "apk" -> "application/vnd.android.package-archive"
        else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }
}

private fun openFile(context: Context, file: File): Boolean {
    return try {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
        true
    } catch (_: Exception) {
        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
        false
    }
}

private fun shareFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType(file)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    } catch (_: Exception) {
        Toast.makeText(context, "Could not share this file", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesHomeScreen(
    onOpenCategory: (String) -> Unit,
    onOpenLocker: () -> Unit,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("dual_calculator_files", Context.MODE_PRIVATE)
    }
    val hasAllFilesAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else true

    val rootDir = remember { Environment.getExternalStorageDirectory() }
    val coroutineScope = rememberCoroutineScope()
    var defaultTab by remember {
        mutableStateOf(prefs.getString("default_files_tab", "quick") ?: "quick")
    }
    var showDefaultTabDialog by remember { mutableStateOf(false) }
    val initialPage = if (defaultTab == "phone") 1 else 0
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 2 })

    var currentDir by remember { mutableStateOf(rootDir) }
    var selectedChip by remember { mutableStateOf(if (defaultTab == "phone") "phone" else "quick") }
    var sortMode by remember { mutableStateOf("newest") }
    var sortAscending by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf(setOf<String>()) }
    var confirmMultiDelete by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var gridMode by remember { mutableStateOf(true) }
    var favoritePaths by remember {
        mutableStateOf(prefs.getStringSet("favorite_paths", emptySet())?.toSet() ?: emptySet())
    }
    var actionFile by remember { mutableStateOf<File?>(null) }
    var renameFile by remember { mutableStateOf<File?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteFile by remember { mutableStateOf<File?>(null) }
    var detailsFile by remember { mutableStateOf<File?>(null) }
    var createFolderDialog by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    val recycleDir = remember { File(context.filesDir, "recycle_bin").apply { mkdirs() } }
    var recycleVersion by remember { mutableStateOf(0) }

    fun saveRecycleOrigin(binName: String, originalPath: String) {
        val current = prefs.getStringSet("recycle_origins", emptySet())?.toMutableSet() ?: mutableSetOf()
        current.removeAll { it.startsWith("$binName|||") }
        current.add("$binName|||$originalPath")
        prefs.edit().putStringSet("recycle_origins", current).apply()
    }

    fun getRecycleOrigin(binName: String): String? {
        return prefs.getStringSet("recycle_origins", emptySet())
            ?.firstOrNull { it.startsWith("$binName|||") }
            ?.substringAfter("|||")
    }

    fun moveToRecycleBin(file: File): Boolean {
        return try {
            val destName = "${System.currentTimeMillis()}_${file.name}"
            val dest = File(recycleDir, destName)
            val moved = if (file.renameTo(dest)) {
                true
            } else if (file.isDirectory) {
                file.copyRecursively(dest, overwrite = true) && file.deleteRecursively()
            } else {
                file.copyTo(dest, overwrite = true)
                file.delete()
            }
            if (moved) {
                saveRecycleOrigin(destName, file.absolutePath)
                recycleVersion++
            }
            moved
        } catch (_: Exception) {
            false
        }
    }

    fun restoreFromRecycleBin(file: File): Boolean {
        return try {
            val originalPath = getRecycleOrigin(file.name)
            val cleanName = file.name.substringAfter("_", file.name)
            val dest = if (!originalPath.isNullOrBlank()) {
                File(originalPath).also { it.parentFile?.mkdirs() }
            } else {
                File(File(rootDir, "Download").apply { mkdirs() }, cleanName)
            }
            val restored = if (file.renameTo(dest)) {
                true
            } else if (file.isDirectory) {
                file.copyRecursively(dest, overwrite = true) && file.deleteRecursively()
            } else {
                file.copyTo(dest, overwrite = true)
                file.delete()
            }
            if (restored) {
                val current = prefs.getStringSet("recycle_origins", emptySet())?.toMutableSet() ?: mutableSetOf()
                current.removeAll { it.startsWith("${file.name}|||") }
                prefs.edit().putStringSet("recycle_origins", current).apply()
                recycleVersion++
            }
            restored
        } catch (_: Exception) {
            false
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (selectedChip == "quick" || selectedChip == "phone") {
            selectedChip = if (pagerState.currentPage == 0) "quick" else "phone"
        }
    }

    val chips = listOf(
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
        FileCategoryChip("recycle", "Recycle Bin", Icons.Rounded.Delete)
    )

    val rawEntries: List<File> = remember(currentDir, selectedChip, hasAllFilesAccess, favoritePaths, recycleVersion) {
        if (selectedChip == "recycle") {
            recycleDir.listFiles()?.toList() ?: emptyList()
        } else if (!hasAllFilesAccess) {
            emptyList()
        } else try {
            when (selectedChip) {
                "quick" -> collectAllFiles(
                    listOf(
                        File(rootDir, "Download"),
                        File(rootDir, "DCIM/Camera"),
                        File(rootDir, "Pictures"),
                        File(rootDir, "Documents"),
                        File(rootDir, "Movies"),
                        File(rootDir, "Music")
                    ),
                    limit = 120
                ).sortedByDescending { it.lastModified() }
                "gallery" -> collectByExtensions(
                    listOf(File(rootDir, "DCIM"), File(rootDir, "Pictures"), File(rootDir, "Download")),
                    IMAGE_EXTS
                )
                "video" -> collectByExtensions(
                    listOf(File(rootDir, "DCIM"), File(rootDir, "Movies"), File(rootDir, "Download")),
                    VIDEO_EXTS
                )
                "music" -> collectByExtensions(
                    listOf(File(rootDir, "Music"), File(rootDir, "Download"), File(rootDir, "Ringtones")),
                    AUDIO_EXTS
                )
                "docs" -> collectByExtensions(
                    listOf(File(rootDir, "Documents"), File(rootDir, "Download")),
                    DOC_EXTS
                )
                "zip" -> collectByExtensions(
                    listOf(File(rootDir, "Download"), File(rootDir, "Documents")),
                    ZIP_EXTS
                )
                "apk" -> collectByExtensions(listOf(File(rootDir, "Download")), APK_EXTS)
                "favorites" -> favoritePaths.mapNotNull { File(it).takeIf { file -> file.exists() } }
                else -> currentDir.listFiles()?.filter { !it.name.startsWith(".") } ?: emptyList()
            }.distinctBy { it.absolutePath }
        } catch (_: Exception) {
            emptyList()
        }
    }

    val filteredEntries = remember(rawEntries, query, selectedChip, currentDir, hasAllFilesAccess) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            rawEntries
        } else if (selectedChip == "phone" && hasAllFilesAccess) {
            val matches = mutableListOf<File>()
            fun search(dir: File, depth: Int) {
                if (depth > 5 || matches.size >= 200 || !dir.exists() || !dir.isDirectory) return
                val children = dir.listFiles() ?: return
                for (file in children) {
                    if (matches.size >= 200) return
                    if (file.name.startsWith(".")) continue
                    if (file.name.contains(trimmed, ignoreCase = true)) {
                        matches.add(file)
                    }
                    if (file.isDirectory) {
                        search(file, depth + 1)
                    }
                }
            }
            search(currentDir, 0)
            matches.distinctBy { it.absolutePath }
        } else {
            rawEntries.filter { it.name.contains(trimmed, ignoreCase = true) }
        }
    }

    val entries = remember(filteredEntries, sortMode, sortAscending) {
        val comparator = when (sortMode) {
            "name" -> compareBy<File> { it.name.lowercase(Locale.US) }
            "size" -> compareBy<File> { it.length() }
            "type" -> compareBy<File> { it.extension.lowercase(Locale.US) }.thenBy { it.name.lowercase(Locale.US) }
            else -> compareBy<File> { it.lastModified() }
        }
        val ordered = if (sortAscending) comparator else comparator.reversed()
        filteredEntries.sortedWith(compareByDescending<File> { it.isDirectory }.then(ordered))
    }

    fun toggleFavorite(file: File) {
        val next = favoritePaths.toMutableSet().apply {
            if (!add(file.absolutePath)) remove(file.absolutePath)
        }
        favoritePaths = next
        prefs.edit().putStringSet("favorite_paths", next).apply()
    }

    fun openEntry(file: File) {
        if (file.isDirectory) {
            selectedChip = "phone"
            currentDir = file
            coroutineScope.launch { pagerState.animateScrollToPage(1) }
        } else {
            openFile(context, file)
        }
    }

    val breadcrumbs: List<File> = remember(currentDir, rootDir) {
        val chain = mutableListOf<File>()
        var cursor: File? = currentDir
        while (cursor != null && cursor.absolutePath.startsWith(rootDir.absolutePath)) {
            chain.add(cursor)
            if (cursor.absolutePath == rootDir.absolutePath) break
            cursor = cursor.parentFile
        }
        if (chain.isEmpty()) listOf(rootDir) else chain.reversed()
    }

    val (usedGb, totalGb, usedFraction) = remember {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toDouble()
            val free = stat.availableBytes.toDouble()
            val used = (total - free).coerceAtLeast(0.0)
            Triple(used / 1_073_741_824.0, total / 1_073_741_824.0, (used / total).toFloat().coerceIn(0f, 1f))
        } catch (_: Exception) {
            Triple(0.0, 0.0, 0f)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (selectedChip == "phone") {
                        val parent = currentDir.parentFile
                        if (currentDir != rootDir && parent != null && parent.canRead()) {
                            currentDir = parent
                        } else {
                            onBack()
                        }
                    } else if (selectedChip != "quick") {
                        selectedChip = if (pagerState.currentPage == 0) "quick" else "phone"
                    } else {
                        onBack()
                    }
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            selectedChip == "quick" -> "Quick Access"
                            selectedChip != "phone" -> chips.firstOrNull { it.id == selectedChip }?.title ?: "Files"
                            currentDir == rootDir -> "Phone Storage"
                            else -> currentDir.name
                        },
                        style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${entries.size} item(s)",
                        style = typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = { showDefaultTabDialog = true }) {
                    Text("Default", style = typography.labelMedium)
                }
                IconButton(onClick = { gridMode = !gridMode }) {
                    Icon(
                        imageVector = if (gridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = if (gridMode) "List view" else "Grid view",
                        tint = colors.primary
                    )
                }
            }

            // Swipeable Quick Access / Phone tabs
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = colors.background,
                contentColor = colors.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = {
                        selectedChip = "quick"
                        query = ""
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    },
                    text = { Text("Quick Access", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = {
                        selectedChip = "phone"
                        query = ""
                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                    },
                    text = { Text("Phone", fontWeight = FontWeight.SemiBold) }
                )
            }

            Spacer(Modifier.height(6.dp))

            // Vertical Icon-above-Text category tiles:
            // 2 rows in Quick Access, single scrollable row in Phone
            val onChipClick: (FileCategoryChip) -> Unit = { chip ->
                when (chip.id) {
                    "locker" -> onOpenLocker()
                    "browser" -> onOpenCategory("browser")
                    "quick" -> {
                        selectedChip = "quick"
                        query = ""
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    }
                    "phone" -> {
                        selectedChip = "phone"
                        query = ""
                        currentDir = rootDir
                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                    }
                    else -> {
                        selectedChip = chip.id
                        query = ""
                    }
                }
            }

            if (pagerState.currentPage == 0) {
                val quickChips = chips.filter { it.id != "phone" }
                val rows = quickChips.chunked((quickChips.size + 1) / 2)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { rowChips ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowChips.forEach { chip ->
                                val isSelected = selectedChip == chip.id
                                Surface(
                                    modifier = Modifier
                                        .widthIn(min = 68.dp)
                                        .combinedClickable(onClick = { onChipClick(chip) }),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = chip.icon,
                                            contentDescription = chip.title,
                                            tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = chip.title,
                                            style = typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chips.forEach { chip ->
                        val isSelected = selectedChip == chip.id
                        Surface(
                            modifier = Modifier
                                .widthIn(min = 68.dp)
                                .combinedClickable(onClick = { onChipClick(chip) }),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = chip.icon,
                                    contentDescription = chip.title,
                                    tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = chip.title,
                                    style = typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Improved Internal Storage card (shown in Quick Access only, not Phone)
            if (pagerState.currentPage == 0) {
                Spacer(Modifier.height(6.dp))
                val freeGb = (totalGb - usedGb).coerceAtLeast(0.0)
                val usedPct = (usedFraction * 100f).toInt().coerceIn(0, 100)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = "Internal Storage",
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "Internal Storage",
                                        style = typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%.1f GB used · %.1f GB free",
                                            usedGb,
                                            freeGb
                                        ),
                                        style = typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.primaryContainer
                            ) {
                                Text(
                                    text = "$usedPct%",
                                    style = typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { usedFraction },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = colors.primary,
                            trackColor = colors.surfaceContainerHigh
                        )
                    }
                }
            }

            // Clickable breadcrumb bar when browsing Phone folders
            if (selectedChip == "phone") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    breadcrumbs.forEachIndexed { index, dir ->
                        val isLast = index == breadcrumbs.lastIndex
                        val label = if (dir.absolutePath == rootDir.absolutePath) "Internal" else dir.name
                        Surface(
                            modifier = Modifier.combinedClickable(
                                onClick = { currentDir = dir }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLast) colors.secondaryContainer else Color.Transparent
                        ) {
                            Text(
                                text = label,
                                style = typography.labelMedium.copy(
                                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isLast) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                        if (!isLast) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (!hasAllFilesAccess) {
                ExpressiveSectionCard(
                    title = "Allow File Access",
                    subtitle = "Grant All Files Access to browse device folders and categories."
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Grant Access")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (selectedChip == "phone") "Search folders & files" else "Search files") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = colors.surfaceContainerLow,
                    focusedContainerColor = colors.surfaceContainerLow,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = colors.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (hasAllFilesAccess) {
                if (selectionMode) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${selectedPaths.size} selected",
                                style = typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onPrimaryContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(onClick = {
                                    selectedPaths = if (selectedPaths.size == entries.size) emptySet()
                                    else entries.map { it.absolutePath }.toSet()
                                }) {
                                    Text(if (selectedPaths.size == entries.size && entries.isNotEmpty()) "None" else "All")
                                }
                                TextButton(
                                    enabled = selectedPaths.isNotEmpty(),
                                    onClick = {
                                        val firstFile = selectedPaths.map { File(it) }.firstOrNull { !it.isDirectory && it.exists() }
                                        if (firstFile != null) shareFile(context, firstFile)
                                    }
                                ) { Text("Share") }
                                TextButton(
                                    enabled = selectedPaths.isNotEmpty(),
                                    onClick = { confirmMultiDelete = true }
                                ) { Text("Delete", color = colors.error) }
                                TextButton(onClick = {
                                    selectionMode = false
                                    selectedPaths = emptySet()
                                }) { Text("Done") }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${entries.size} item(s)",
                            style = typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (selectedChip == "phone") {
                                TextButton(onClick = { folderName = ""; createFolderDialog = true }) {
                                    Text("+ Folder")
                                }
                            }
                            Surface(
                                modifier = Modifier.combinedClickable(
                                    onClick = { showSortSheet = true }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "Sort",
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when (sortMode) {
                                            "name" -> "Name"
                                            "size" -> "Size"
                                            "type" -> "Type"
                                            else -> "Newest"
                                        } + if (sortAscending) " ↑" else " ↓",
                                        style = typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.onSurface
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.combinedClickable(
                                    onClick = {
                                        selectionMode = true
                                        selectedPaths = emptySet()
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 0.dp, bottom = 0.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = false,
                                        onCheckedChange = {
                                            selectionMode = true
                                            selectedPaths = emptySet()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "Select",
                                        style = typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            fun toggleSelection(file: File) {
                val next = selectedPaths.toMutableSet()
                if (!next.add(file.absolutePath)) next.remove(file.absolutePath)
                selectedPaths = next
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                if (entries.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (!hasAllFilesAccess) "Permission required to list files"
                            else if (query.isNotBlank()) "No files match \"$query\""
                            else "No files found in this category",
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else if (gridMode) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 144.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries, key = { it.absolutePath }) { file ->
                            val isSelected = selectedPaths.contains(file.absolutePath)
                            FileGridCard(
                                file = file,
                                isFavorite = favoritePaths.contains(file.absolutePath),
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                                onOpen = {
                                    if (selectionMode) toggleSelection(file) else openEntry(file)
                                },
                                onActions = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedPaths = setOf(file.absolutePath)
                                    } else {
                                        toggleSelection(file)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries, key = { it.absolutePath }) { file ->
                            val isSelected = selectedPaths.contains(file.absolutePath)
                            FileListRow(
                                file = file,
                                isFavorite = favoritePaths.contains(file.absolutePath),
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                                onOpen = {
                                    if (selectionMode) toggleSelection(file) else openEntry(file)
                                },
                                onActions = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedPaths = setOf(file.absolutePath)
                                    } else {
                                        toggleSelection(file)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDefaultTabDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultTabDialog = false },
            title = { Text("Default Start Tab") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        defaultTab = "quick"
                        prefs.edit().putString("default_files_tab", "quick").apply()
                        showDefaultTabDialog = false
                        Toast.makeText(context, "Quick Access set as default", Toast.LENGTH_SHORT).show()
                    }) {
                        Text(if (defaultTab == "quick") "● Quick Access (Recent Files)" else "○ Quick Access (Recent Files)")
                    }
                    TextButton(onClick = {
                        defaultTab = "phone"
                        prefs.edit().putString("default_files_tab", "phone").apply()
                        showDefaultTabDialog = false
                        Toast.makeText(context, "Phone Storage set as default", Toast.LENGTH_SHORT).show()
                    }) {
                        Text(if (defaultTab == "phone") "● Phone (Folder Browser)" else "○ Phone (Folder Browser)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDefaultTabDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSortSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sortOptions = listOf(
            "newest" to "Date modified",
            "name" to "Name",
            "size" to "Size",
            "type" to "Type (Extension)"
        )
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sort by",
                    style = typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f).combinedClickable(onClick = { sortAscending = true }),
                        shape = RoundedCornerShape(14.dp),
                        color = if (sortAscending) colors.primaryContainer else colors.surfaceContainerLow
                    ) {
                        Text(
                            text = "↑ Ascending",
                            style = typography.labelLarge.copy(
                                fontWeight = if (sortAscending) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (sortAscending) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier.weight(1f).combinedClickable(onClick = { sortAscending = false }),
                        shape = RoundedCornerShape(14.dp),
                        color = if (!sortAscending) colors.primaryContainer else colors.surfaceContainerLow
                    ) {
                        Text(
                            text = "↓ Descending",
                            style = typography.labelLarge.copy(
                                fontWeight = if (!sortAscending) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (!sortAscending) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
                sortOptions.forEach { (key, label) ->
                    val isSelected = sortMode == key
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    sortMode = key
                                    showSortSheet = false
                                }
                            ),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmMultiDelete) {
        val count = selectedPaths.size
        val inRecycle = selectedChip == "recycle"
        AlertDialog(
            onDismissRequest = { confirmMultiDelete = false },
            title = { Text(if (inRecycle) "Delete $count item(s) permanently?" else "Move $count item(s) to Recycle Bin?") },
            text = {
                Text(
                    if (inRecycle) "Selected items will be permanently removed."
                    else "Items will be moved to Recycle Bin and can be restored later."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val paths = selectedPaths.toList()
                    var countDone = 0
                    paths.forEach { path ->
                        val f = File(path)
                        val ok = if (inRecycle) {
                            if (f.isDirectory) f.deleteRecursively() else f.delete()
                        } else {
                            moveToRecycleBin(f)
                        }
                        if (ok) countDone++
                    }
                    if (inRecycle) recycleVersion++
                    favoritePaths = favoritePaths.filterNot { it in selectedPaths }.toSet()
                    prefs.edit().putStringSet("favorite_paths", favoritePaths).apply()
                    selectedPaths = emptySet()
                    selectionMode = false
                    confirmMultiDelete = false
                    Toast.makeText(
                        context,
                        if (inRecycle) "Deleted $countDone item(s)" else "Moved $countDone item(s) to Recycle Bin",
                        Toast.LENGTH_SHORT
                    ).show()
                }) { Text(if (inRecycle) "Delete" else "Move to Bin", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmMultiDelete = false }) { Text("Cancel") }
            }
        )
    }

    actionFile?.let { file ->
        val inRecycle = selectedChip == "recycle"
        AlertDialog(
            onDismissRequest = { actionFile = null },
            title = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (inRecycle) {
                        TextButton(onClick = {
                            actionFile = null
                            val ok = restoreFromRecycleBin(file)
                            Toast.makeText(
                                context,
                                if (ok) "Restored" else "Could not restore item",
                                Toast.LENGTH_SHORT
                            ).show()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.RestoreFromTrash,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                        TextButton(onClick = {
                            deleteFile = file
                            actionFile = null
                        }) { Text("Delete Permanently", color = colors.error) }
                    } else {
                        TextButton(onClick = {
                            actionFile = null
                            openEntry(file)
                        }) { Text(if (file.isDirectory) "Open Folder" else "Open") }
                        if (!file.isDirectory) {
                            TextButton(onClick = {
                                actionFile = null
                                shareFile(context, file)
                            }) { Text("Share") }
                        }
                        TextButton(onClick = {
                            actionFile = null
                            toggleFavorite(file)
                        }) { Text(if (favoritePaths.contains(file.absolutePath)) "Remove Favorite" else "Add Favorite") }
                        TextButton(onClick = {
                            renameText = file.name
                            renameFile = file
                            actionFile = null
                        }) { Text("Rename") }
                        TextButton(onClick = {
                            detailsFile = file
                            actionFile = null
                        }) { Text("Details") }
                        TextButton(onClick = {
                            deleteFile = file
                            actionFile = null
                        }) { Text("Move to Recycle Bin", color = colors.error) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionFile = null }) { Text("Close") }
            }
        )
    }

    renameFile?.let { file ->
        AlertDialog(
            onDismissRequest = { renameFile = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = renameText.trim()
                    if (name.isNotBlank() && name != file.name) {
                        val destination = File(file.parentFile, name)
                        if (!destination.exists() && file.renameTo(destination)) {
                            favoritePaths = favoritePaths.map { path ->
                                if (path == file.absolutePath) destination.absolutePath else path
                            }.toSet()
                        } else {
                            Toast.makeText(context, "Could not rename file", Toast.LENGTH_SHORT).show()
                        }
                    }
                    renameFile = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameFile = null }) { Text("Cancel") }
            }
        )
    }

    deleteFile?.let { file ->
        val inRecycle = selectedChip == "recycle"
        AlertDialog(
            onDismissRequest = { deleteFile = null },
            title = { Text(if (inRecycle) "Delete ${file.name} permanently?" else "Move ${file.name} to Recycle Bin?") },
            text = {
                Text(
                    if (inRecycle) "This item will be permanently removed."
                    else "This item will be moved to Recycle Bin and can be restored later."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = if (inRecycle) {
                        if (file.isDirectory) file.deleteRecursively() else file.delete()
                    } else {
                        moveToRecycleBin(file)
                    }
                    if (ok) {
                        if (inRecycle) recycleVersion++
                        favoritePaths = favoritePaths.filterNot { it == file.absolutePath }.toSet()
                        prefs.edit().putStringSet("favorite_paths", favoritePaths).apply()
                        Toast.makeText(
                            context,
                            if (inRecycle) "Deleted permanently" else "Moved to Recycle Bin",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(context, "Operation failed", Toast.LENGTH_SHORT).show()
                    }
                    deleteFile = null
                }) { Text(if (inRecycle) "Delete" else "Move to Bin", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteFile = null }) { Text("Cancel") }
            }
        )
    }

    detailsFile?.let { file ->
        val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(file.lastModified()))
        AlertDialog(
            onDismissRequest = { detailsFile = null },
            title = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Text(
                    "Type: ${if (file.isDirectory) "Folder" else mimeType(file)}\n" +
                        "Size: ${if (file.isDirectory) "${file.list()?.size ?: 0} item(s)" else formatFileSize(file.length())}\n" +
                        "Modified: $date\n" +
                        "Path: ${file.absolutePath}"
                )
            },
            confirmButton = {
                TextButton(onClick = { detailsFile = null }) { Text("Close") }
            }
        )
    }

    if (createFolderDialog) {
        AlertDialog(
            onDismissRequest = { createFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    placeholder = { Text("Folder name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = folderName.trim()
                    if (name.isNotBlank()) {
                        val folder = File(currentDir, name)
                        if (!folder.exists() && folder.mkdir()) {
                            Toast.makeText(context, "Folder created", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Could not create folder", Toast.LENGTH_SHORT).show()
                        }
                    }
                    createFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { createFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FileThumbnail(
    file: File,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val ext = file.extension.lowercase(Locale.US)
    val isImage = !file.isDirectory && ext in IMAGE_EXTS
    val isVideo = !file.isDirectory && ext in VIDEO_EXTS

    if (isImage) {
        AsyncImage(
            model = file,
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerHigh)
        )
    } else if (isVideo) {
        val videoThumb by produceState<Bitmap?>(initialValue = null, key1 = file.absolutePath) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        retriever.release()
                    }
                }.getOrNull()
            }
        }
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (videoThumb != null) {
                Image(
                    bitmap = videoThumb!!.asImageBitmap(),
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = file.name,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fileIcon(file),
                contentDescription = file.name,
                tint = if (file.isDirectory) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun FileGridCard(
    file: File,
    isFavorite: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onOpen: () -> Unit,
    onActions: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .combinedClickable(onClick = onOpen, onLongClick = onActions),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                FileThumbnail(
                    file = file,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                )
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isFavorite) "★ Favorite" else fileSubtitle(file),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onOpen() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                )
            }
        }
    }
}

@Composable
private fun FileListRow(
    file: File,
    isFavorite: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onOpen: () -> Unit,
    onActions: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = onActions),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileThumbnail(
                file = file,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isFavorite) "★ Favorite · ${fileSubtitle(file)}" else fileSubtitle(file),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectionMode) {
                Spacer(Modifier.width(6.dp))
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onOpen() }
                )
            }
        }
    }
}

@Composable
private fun fileIcon(file: File): ImageVector {
    val ext = file.extension.lowercase(Locale.US)
    return when {
        file.isDirectory -> Icons.Rounded.Folder
        ext in IMAGE_EXTS -> Icons.Rounded.Image
        ext in VIDEO_EXTS -> Icons.Rounded.VideoLibrary
        ext in AUDIO_EXTS -> Icons.Rounded.MusicNote
        ext in ZIP_EXTS -> Icons.Rounded.FolderZip
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}

private fun fileSubtitle(file: File): String {
    return if (file.isDirectory) {
        val count = file.list()?.size ?: 0
        "$count item(s)"
    } else {
        formatFileSize(file.length())
    }
}
