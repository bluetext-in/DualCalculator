package `in`.bluetext.dualcalculator.ui

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.data.VaultContact
import `in`.bluetext.dualcalculator.data.VaultData
import `in`.bluetext.dualcalculator.data.VaultFile
import `in`.bluetext.dualcalculator.data.VaultMessage
import java.io.File

@Composable
fun LockerHomeScreen(
    data: VaultData,
    vaultFilesDir: File,
    onBack: () -> Unit,
    onSecurityClick: () -> Unit,
    onAddClick: () -> Unit,
    onFileClick: (VaultFile) -> Unit,
    onTrashFiles: (List<VaultFile>) -> Unit,
    onRestoreFiles: (List<VaultFile>) -> Unit,
    onPermanentDeleteFiles: (List<VaultFile>) -> Unit,
    onCreateFolder: (String) -> Unit,
    onAddContact: (name: String, phone: String, email: String) -> Unit = { _, _, _ -> },
    onDeleteContact: (VaultContact) -> Unit = {},
    onAddMessage: (sender: String, body: String) -> Unit = { _, _ -> },
    onDeleteMessage: (VaultMessage) -> Unit = {}
) {
    val context = LocalContext.current
    val setSaver = remember { Saver<Set<String>, ArrayList<String>>({ ArrayList(it) }, { it.toSet() }) }

    var selectedTab by rememberSaveable { mutableStateOf("all") }
    var gridMode by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf("newest") }
    var sortAsc by rememberSaveable { mutableStateOf(false) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable(stateSaver = setSaver) { mutableStateOf(emptySet()) }
    var showCreateFolder by rememberSaveable { mutableStateOf(false) }
    var folderName by rememberSaveable { mutableStateOf("") }
    var confirmEmptyBin by rememberSaveable { mutableStateOf(false) }
    var forceShowSearch by rememberSaveable { mutableStateOf(false) }
    var showAddMessage by rememberSaveable { mutableStateOf(false) }
    var msgSender by rememberSaveable { mutableStateOf("") }
    var msgBody by rememberSaveable { mutableStateOf("") }
    var msgIsPassword by rememberSaveable { mutableStateOf(false) }
    var revealedIds by rememberSaveable(stateSaver = setSaver) { mutableStateOf(emptySet()) }
    var selectedContactIds by rememberSaveable(stateSaver = setSaver) { mutableStateOf(emptySet()) }
    var detailContact by remember { mutableStateOf<VaultContact?>(null) }
    var listRefresh by remember { mutableStateOf(0) }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            var name = "Contact"
            var phone = ""
            context.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { c ->
                if (c.moveToFirst()) { name = c.getString(0)?.takeIf { it.isNotBlank() } ?: "Contact"; phone = c.getString(1).orEmpty().trim() }
            }
            onAddContact(name, phone, ""); selectedTab = "contacts"; listRefresh++
        }
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val isScrolled = if (gridMode) gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40
    else listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
    val showExpandedHeader = !isScrolled || forceShowSearch || query.isNotBlank()

    val activeFiles = remember(data.files) { data.files.filter { it.trashedAt == null } }
    val trashedFiles = remember(data.files) { data.files.filter { it.trashedAt != null } }
    val lockerUsedBytes = remember(data.files) { data.files.sumOf { it.sizeBytes } }
    val freeBytes = remember { deviceFreeBytes() }
    val usedPct = remember(lockerUsedBytes, freeBytes) {
        val total = lockerUsedBytes + freeBytes; if (total <= 0L) 0f else (lockerUsedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
    val filtered = remember(activeFiles, trashedFiles, selectedTab, query, sortMode, sortAsc) {
        filterAndSortLockerFiles(activeFiles, trashedFiles, selectedTab, query, sortMode, sortAsc)
    }
    val tabs = remember { lockerCategoryTabs() }
    val isBin = selectedTab == "bin"

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 1080.dp).padding(horizontal = 14.dp)) {
                LockerTopBar(isBin, filtered.size, !showExpandedHeader, gridMode, onBack, { forceShowSearch = true }, { gridMode = !gridMode }, onSecurityClick)
                AnimatedVisibility(
                    visible = showExpandedHeader,
                    enter = expandVertically(spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)) + fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LockerCategoryGrid(tabs, selectedTab) { id -> selectedTab = id; selectionMode = false; selectedIds = emptySet(); forceShowSearch = false }
                        Spacer(Modifier.height(4.dp))
                        LockerStorageCard(lockerUsedBytes, freeBytes, activeFiles.size, usedPct)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(query, { query = it }, placeholder = { Text("Search locker files…") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                }
                LockerActionRow(filtered.size, isBin, trashedFiles.isNotEmpty(), sortMode, sortAsc, selectionMode, { showCreateFolder = true }, { confirmEmptyBin = true }, { showSortSheet = true }) { on ->
                    selectionMode = on; if (!on) selectedIds = emptySet()
                }
                if (selectionMode && selectedIds.isNotEmpty()) {
                    val chosen = filtered.filter { it.id in selectedIds }
                    LockerSelectionBar(chosen.size, isBin,
                        onRestore = { onRestoreFiles(chosen); selectedIds = emptySet(); selectionMode = false },
                        onPermanentDelete = { onPermanentDeleteFiles(chosen); selectedIds = emptySet(); selectionMode = false },
                        onMoveToBin = { onTrashFiles(chosen); selectedIds = emptySet(); selectionMode = false }
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        "contacts" -> LockerContactsTab(
                            remember(listRefresh, query, data.contacts.size) { data.contacts.filter { query.isBlank() || it.name.contains(query.trim(), true) || it.phone.contains(query.trim(), true) } },
                            listState, selectedContactIds,
                            onToggleSelect = { id -> selectedContactIds = if (id in selectedContactIds) selectedContactIds - id else selectedContactIds + id },
                            onContactClick = { detailContact = it },
                            onDeleteSelected = { chosen -> chosen.forEach(onDeleteContact); selectedContactIds = emptySet(); listRefresh++ }
                        )
                        "notes" -> LockerNotesTab(
                            remember(listRefresh, query, data.messages.size) { data.messages.filter { query.isBlank() || it.sender.contains(query.trim(), true) || it.body.contains(query.trim(), true) } },
                            listState, revealedIds,
                            onToggleReveal = { id -> revealedIds = if (id in revealedIds) revealedIds - id else revealedIds + id },
                            onDeleteNote = { m -> onDeleteMessage(m); listRefresh++ }
                        )
                        else -> LockerFilesContent(
                            filtered, vaultFilesDir, gridMode, isBin, listState, gridState, selectedIds, selectionMode,
                            onFileClick = { f -> if (selectionMode) selectedIds = if (f.id in selectedIds) selectedIds - f.id else selectedIds + f.id else onFileClick(f) },
                            onRestore = { onRestoreFiles(listOf(it)) },
                            onTrashOrDelete = { if (isBin) onPermanentDeleteFiles(listOf(it)) else onTrashFiles(listOf(it)) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        when (selectedTab) {
                            "contacts" -> contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                            "notes" -> showAddMessage = true
                            else -> onAddClick()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp))
                    Text(when (selectedTab) { "contacts" -> "Import Contact"; "notes" -> "Add Note / Password"; else -> "Move Files / Media" })
                }
            }
        }
    }

    if (showSortSheet) LockerSortSheet(sortMode, sortAsc, { sortMode = it; showSortSheet = false }, { sortAsc = it }) { showSortSheet = false }
    if (showCreateFolder) LockerCreateFolderDialog(folderName, { folderName = it }, { folderName.trim().takeIf { it.isNotEmpty() }?.let { onCreateFolder(it); folderName = "" }; showCreateFolder = false }) { showCreateFolder = false }
    detailContact?.let { LockerContactDetailDialog(it) { detailContact = null } }
    if (showAddMessage) LockerAddNoteDialog(msgSender, msgBody, msgIsPassword, { msgSender = it }, { msgBody = it }, { msgIsPassword = it }, onSave = {
        val raw = msgSender.trim().ifEmpty { if (msgIsPassword) "Password" else "Note" }
        val body = msgBody.trim()
        if (body.isNotEmpty()) { onAddMessage(if (msgIsPassword) "PWD:$raw" else raw, body); listRefresh++; msgSender = ""; msgBody = ""; msgIsPassword = false }
        showAddMessage = false
    }) { showAddMessage = false }
    if (confirmEmptyBin) LockerEmptyBinDialog(trashedFiles.size, { onPermanentDeleteFiles(trashedFiles); confirmEmptyBin = false }) { confirmEmptyBin = false }
}
