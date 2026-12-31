package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun FilesHomeScreen(
    onOpenCategory: (String) -> Unit,
    onOpenLocker: () -> Unit,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dual_calculator_files", Context.MODE_PRIVATE) }
    val hasAccess = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
    val rootDir = remember { Environment.getExternalStorageDirectory() }
    val recycleDir = remember { File(context.filesDir, "recycle_bin").apply { mkdirs() } }
    val scope = rememberCoroutineScope()
    val setSaver = remember { Saver<Set<String>, ArrayList<String>>({ ArrayList(it) }, { it.toSet() }) }

    var defaultTab by remember { mutableStateOf(prefs.getString("default_files_tab", "quick") ?: "quick") }
    var showDefaultDialog by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = if (defaultTab == "phone") 1 else 0, pageCount = { 2 })
    var currentDir by remember { mutableStateOf(rootDir) }
    var selectedChip by rememberSaveable { mutableStateOf(if (defaultTab == "phone") "phone" else "quick") }
    var sortMode by rememberSaveable { mutableStateOf("newest") }
    var sortAsc by rememberSaveable { mutableStateOf(false) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedPaths by rememberSaveable(stateSaver = setSaver) { mutableStateOf(emptySet()) }
    var confirmMultiDelete by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var gridMode by rememberSaveable { mutableStateOf(true) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorite_paths", emptySet())?.toSet() ?: emptySet()) }
    var actionFile by remember { mutableStateOf<File?>(null) }
    var renameFile by remember { mutableStateOf<File?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var deleteFile by remember { mutableStateOf<File?>(null) }
    var detailsFile by remember { mutableStateOf<File?>(null) }
    var createFolder by rememberSaveable { mutableStateOf(false) }
    var folderName by rememberSaveable { mutableStateOf("") }
    var recycleVersion by remember { mutableStateOf(0) }

    LaunchedEffect(pagerState.currentPage) {
        if (selectedChip == "quick" || selectedChip == "phone") selectedChip = if (pagerState.currentPage == 0) "quick" else "phone"
    }

    val chips = remember { defaultFileCategoryChips() }
    val rawEntries = remember(currentDir, selectedChip, hasAccess, favorites, recycleVersion) {
        loadFilesForCategory(rootDir, currentDir, recycleDir, selectedChip, hasAccess, favorites)
    }
    val entries = remember(rawEntries, query, selectedChip, currentDir, hasAccess, sortMode, sortAsc) {
        filterAndSortFiles(rawEntries, query, selectedChip, currentDir, hasAccess, sortMode, sortAsc)
    }
    val breadcrumbs = remember(currentDir, rootDir) { buildBreadcrumbs(currentDir, rootDir) }
    val (usedGb, totalGb, usedFraction) = remember { readStorageStats() }
    val inRecycle = selectedChip == "recycle"

    fun toggleFav(file: File) {
        val next = favorites.toMutableSet().apply { if (!add(file.absolutePath)) remove(file.absolutePath) }
        favorites = next; prefs.edit().putStringSet("favorite_paths", next).apply()
    }
    fun toggleSelect(file: File) {
        selectedPaths = selectedPaths.toMutableSet().apply { if (!add(file.absolutePath)) remove(file.absolutePath) }
    }
    fun openEntry(file: File) {
        if (file.isDirectory) { selectedChip = "phone"; currentDir = file; scope.launch { pagerState.animateScrollToPage(1) } }
        else openDeviceFile(context, file)
    }

    Surface(Modifier.fillMaxSize(), color = colors.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxSize().widthIn(max = 1080.dp).padding(horizontal = 16.dp)) {
                val title = when {
                    selectedChip == "quick" -> "Quick Access"
                    selectedChip != "phone" -> chips.firstOrNull { it.id == selectedChip }?.title ?: "Files"
                    currentDir == rootDir -> "Phone Storage"
                    else -> currentDir.name
                }
                FilesTopBar(title, entries.size, gridMode, onBack = {
                    val parent = currentDir.parentFile
                    when {
                        selectedChip == "phone" && currentDir != rootDir && parent != null && parent.canRead() -> currentDir = parent
                        selectedChip != "phone" && selectedChip != "quick" -> selectedChip = if (pagerState.currentPage == 0) "quick" else "phone"
                        else -> onBack()
                    }
                }, onDefaultTabClick = { showDefaultDialog = true }, onToggleGridMode = { gridMode = !gridMode })

                PrimaryTabRow(pagerState.currentPage, containerColor = colors.background, contentColor = colors.primary) {
                    Tab(pagerState.currentPage == 0, { selectedChip = "quick"; query = ""; scope.launch { pagerState.animateScrollToPage(0) } }, text = { Text("Quick Access", fontWeight = FontWeight.SemiBold) })
                    Tab(pagerState.currentPage == 1, { selectedChip = "phone"; query = ""; scope.launch { pagerState.animateScrollToPage(1) } }, text = { Text("Phone", fontWeight = FontWeight.SemiBold) })
                }
                Spacer(Modifier.height(6.dp))
                FilesCategorySection(pagerState.currentPage == 0, chips, selectedChip) { chip ->
                    when (chip.id) {
                        "locker" -> onOpenLocker(); "browser" -> onOpenCategory("browser")
                        "quick" -> { selectedChip = "quick"; query = ""; scope.launch { pagerState.animateScrollToPage(0) } }
                        "phone" -> { selectedChip = "phone"; query = ""; currentDir = rootDir; scope.launch { pagerState.animateScrollToPage(1) } }
                        else -> { selectedChip = chip.id; query = "" }
                    }
                }
                if (pagerState.currentPage == 0) { Spacer(Modifier.height(6.dp)); FilesStorageCard(usedGb, totalGb, usedFraction) }
                if (selectedChip == "phone") FilesBreadcrumbBar(breadcrumbs, rootDir) { currentDir = it }
                Spacer(Modifier.height(8.dp))
                if (!hasAccess) {
                    FilesAccessPromptCard {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) context.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                FilesSearchField(query, selectedChip == "phone") { query = it }
                if (hasAccess) {
                    if (selectionMode) FilesSelectionBar(
                        selectedCount = selectedPaths.size, allSelected = selectedPaths.size == entries.size && entries.isNotEmpty(),
                        onToggleSelectAll = { selectedPaths = if (selectedPaths.size == entries.size) emptySet() else entries.map { it.absolutePath }.toSet() },
                        onShare = { selectedPaths.map { File(it) }.firstOrNull { !it.isDirectory && it.exists() }?.let { shareDeviceFile(context, it) } },
                        onDelete = { confirmMultiDelete = true }, onDone = { selectionMode = false; selectedPaths = emptySet() }
                    ) else FilesSortSelectBar(
                        entries.size, selectedChip == "phone", sortMode, sortAsc,
                        onCreateFolder = { folderName = ""; createFolder = true }, onOpenSortSheet = { showSortSheet = true },
                        onEnterSelection = { selectionMode = true; selectedPaths = emptySet() }
                    )
                }
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().weight(1f)) {
                    FilesListContent(
                        entries, hasAccess, query, gridMode, favorites, selectionMode, selectedPaths,
                        onItemOpen = { f -> if (selectionMode) toggleSelect(f) else openEntry(f) },
                        onItemLongClick = { f -> if (!selectionMode) { selectionMode = true; selectedPaths = setOf(f.absolutePath) } else toggleSelect(f) }
                    )
                }
            }
        }
    }

    if (showDefaultDialog) DefaultStartTabDialog(defaultTab, { tab ->
        defaultTab = tab; prefs.edit().putString("default_files_tab", tab).apply(); showDefaultDialog = false
        Toast.makeText(context, if (tab == "quick") "Quick Access set as default" else "Phone Storage set as default", Toast.LENGTH_SHORT).show()
    }) { showDefaultDialog = false }
    if (showSortSheet) FilesSortBottomSheet(sortMode, sortAsc, { sortAsc = it }, { sortMode = it; showSortSheet = false }) { showSortSheet = false }
    if (confirmMultiDelete) MultiDeleteConfirmDialog(selectedPaths.size, inRecycle, onConfirm = {
        var done = 0
        selectedPaths.forEach { p -> val f = File(p); val ok = if (inRecycle) (if (f.isDirectory) f.deleteRecursively() else f.delete()) else moveFileToRecycleBin(prefs, recycleDir, f); if (ok) done++ }
        recycleVersion++; favorites = favorites.filterNot { it in selectedPaths }.toSet(); prefs.edit().putStringSet("favorite_paths", favorites).apply()
        selectedPaths = emptySet(); selectionMode = false; confirmMultiDelete = false
        Toast.makeText(context, if (inRecycle) "Deleted $done item(s)" else "Moved $done item(s) to Recycle Bin", Toast.LENGTH_SHORT).show()
    }) { confirmMultiDelete = false }
    actionFile?.let { f -> FileActionsDialog(f, inRecycle, f.absolutePath in favorites,
        onRestore = { actionFile = null; val ok = restoreFileFromRecycleBin(prefs, rootDir, f); if (ok) recycleVersion++; Toast.makeText(context, if (ok) "Restored" else "Could not restore item", Toast.LENGTH_SHORT).show() },
        onOpen = { actionFile = null; openEntry(f) }, onShare = { actionFile = null; shareDeviceFile(context, f) },
        onToggleFavorite = { actionFile = null; toggleFav(f) }, onRename = { renameText = f.name; renameFile = f; actionFile = null },
        onDetails = { detailsFile = f; actionFile = null }, onDelete = { deleteFile = f; actionFile = null }, onDismiss = { actionFile = null }) }
    renameFile?.let { f -> RenameFileDialog(renameText, { renameText = it }, onSave = {
        val name = renameText.trim()
        if (name.isNotBlank() && name != f.name) {
            val dest = File(f.parentFile, name)
            if (!dest.exists() && f.renameTo(dest)) favorites = favorites.map { if (it == f.absolutePath) dest.absolutePath else it }.toSet()
            else Toast.makeText(context, "Could not rename file", Toast.LENGTH_SHORT).show()
        }
        renameFile = null
    }) { renameFile = null } }
    deleteFile?.let { f -> DeleteFileDialog(f.name, inRecycle, onConfirm = {
        val ok = if (inRecycle) (if (f.isDirectory) f.deleteRecursively() else f.delete()) else moveFileToRecycleBin(prefs, recycleDir, f)
        if (ok) { recycleVersion++; favorites = favorites.filterNot { it == f.absolutePath }.toSet(); prefs.edit().putStringSet("favorite_paths", favorites).apply() }
        Toast.makeText(context, if (!ok) "Operation failed" else if (inRecycle) "Deleted permanently" else "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
        deleteFile = null
    }) { deleteFile = null } }
    detailsFile?.let { FileDetailsDialog(it) { detailsFile = null } }
    if (createFolder) CreateFolderDialog(folderName, { folderName = it }, onCreate = {
        val name = folderName.trim()
        if (name.isNotBlank()) { val dir = File(currentDir, name); Toast.makeText(context, if (!dir.exists() && dir.mkdir()) "Folder created" else "Could not create folder", Toast.LENGTH_SHORT).show() }
        createFolder = false
    }) { createFolder = false }
}
