package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.bluetext.dualcalculator.data.VaultContact
import `in`.bluetext.dualcalculator.data.VaultData
import `in`.bluetext.dualcalculator.data.VaultFile
import `in`.bluetext.dualcalculator.data.VaultFolder
import `in`.bluetext.dualcalculator.data.VaultMessage
import java.io.File
import java.util.Locale

private fun formatLockerBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun deviceFreeBytes(): Long = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    stat.availableBytes
}.getOrDefault(0L)

@OptIn(ExperimentalMaterial3Api::class)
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
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf("all") }
    var gridMode by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf("newest") } // newest, name, size
    var sortAscending by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var confirmEmptyBin by remember { mutableStateOf(false) }
    var forceShowSearch by remember { mutableStateOf(false) }
    var showAddMessage by remember { mutableStateOf(false) }
    var msgSender by remember { mutableStateOf("") }
    var msgBody by remember { mutableStateOf("") }
    var msgIsPassword by remember { mutableStateOf(false) }
    var revealedIds by remember { mutableStateOf(setOf<String>()) }
    var listRefresh by remember { mutableStateOf(0) }

    var selectedContactIds by remember { mutableStateOf(setOf<String>()) }
    var detailContact by remember { mutableStateOf<VaultContact?>(null) }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            var name = "Contact"
            var phone = ""
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    name = c.getString(0)?.takeIf { it.isNotBlank() } ?: "Contact"
                    phone = c.getString(1).orEmpty().trim()
                }
            }
            onAddContact(name, phone, "")
            selectedTab = "contacts"
            listRefresh++
        }
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val isScrolled = if (gridMode) {
        gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40
    } else {
        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
    }
    val showExpandedHeader = !isScrolled || forceShowSearch || query.isNotBlank()

    val activeFiles = remember(data.files) { data.files.filter { it.trashedAt == null } }
    val trashedFiles = remember(data.files) { data.files.filter { it.trashedAt != null } }

    val lockerUsedBytes = remember(data.files) { data.files.sumOf { it.sizeBytes } }
    val freeBytes = remember { deviceFreeBytes() }
    val usedPct = remember(lockerUsedBytes, freeBytes) {
        val total = lockerUsedBytes + freeBytes
        if (total <= 0L) 0f else (lockerUsedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    val filtered = remember(activeFiles, trashedFiles, selectedTab, query, sortMode, sortAscending) {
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
        if (sortAscending) sorted else sorted.reversed()
    }

    val tabs = listOf(
        Triple("all", "All", Icons.Rounded.Folder),
        Triple("photos", "Photos", Icons.Rounded.Image),
        Triple("videos", "Videos", Icons.Rounded.VideoLibrary),
        Triple("music", "Music", Icons.Rounded.AudioFile),
        Triple("files", "Files", Icons.Rounded.Description),
        Triple("contacts", "Contacts", Icons.Rounded.Contacts),
        Triple("notes", "Notes", Icons.Rounded.Note),
        Triple("bin", "Recycle Bin", Icons.Rounded.Delete)
    )

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedTab == "bin") "Recycle Bin" else "Private Locker",
                        style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground
                    )
                    Text(
                        text = "${filtered.size} item(s)",
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (!showExpandedHeader) {
                    IconButton(onClick = { forceShowSearch = true }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search")
                    }
                }
                OutlinedButton(
                    onClick = { gridMode = !gridMode },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (gridMode) "List" else "Grid", style = typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onSecurityClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Security", style = typography.labelMedium)
                }
            }

            AnimatedVisibility(
                visible = showExpandedHeader,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 2-row category icon tiles (4 per row)
                    tabs.chunked(4).forEach { rowTabs ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTabs.forEach { (id, label, icon) ->
                                val selected = selectedTab == id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedTab = id
                                            selectionMode = false
                                            selectedIds = emptySet()
                                            forceShowSearch = false
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            modifier = Modifier.size(20.dp),
                                            tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                                        )
                                        Text(
                                            text = label,
                                            style = typography.labelSmall,
                                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(4 - rowTabs.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Locker Storage vs Device Free Space card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                    Text("Locker Storage", style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                }
                                Surface(shape = CircleShape, color = colors.primaryContainer) {
                                    Text(
                                        text = "${(usedPct * 100).toInt()}%",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        style = typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onPrimaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "${formatLockerBytes(lockerUsedBytes)} used by Locker · ${formatLockerBytes(freeBytes)} free on device (${activeFiles.size} item(s))",
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { usedPct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search bar
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search locker files…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                }
            }

            // Action row: count, + Folder, Sort, Select checkbox on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${filtered.size} item(s)",
                    style = typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (selectedTab != "bin") {
                    TextButton(onClick = { showCreateFolder = true }) {
                        Text("+ Folder")
                    }
                } else if (trashedFiles.isNotEmpty()) {
                    TextButton(onClick = { confirmEmptyBin = true }) {
                        Text("Empty Bin", color = colors.error)
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showSortSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", modifier = Modifier.size(16.dp))
                        val label = when (sortMode) {
                            "name" -> "Name"
                            "size" -> "Size"
                            else -> "Newest"
                        }
                        Text("$label ${if (sortAscending) "↑" else "↓"}", style = typography.labelMedium)
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedIds = emptySet()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = selectionMode,
                        onCheckedChange = {
                            selectionMode = it
                            if (!it) selectedIds = emptySet()
                        },
                        modifier = Modifier.size(28.dp)
                    )
                    Text("Select", style = typography.labelMedium)
                }
            }

            // Multi-select bar
            if (selectionMode && selectedIds.isNotEmpty()) {
                val chosen = filtered.filter { it.id in selectedIds }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "${chosen.size} selected",
                            style = typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedTab == "bin") {
                            TextButton(onClick = {
                                onRestoreFiles(chosen)
                                selectedIds = emptySet()
                                selectionMode = false
                            }) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore")
                            }
                            TextButton(onClick = {
                                onPermanentDeleteFiles(chosen)
                                selectedIds = emptySet()
                                selectionMode = false
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = colors.error)
                            }
                        } else {
                            TextButton(onClick = {
                                onTrashFiles(chosen)
                                selectedIds = emptySet()
                                selectionMode = false
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Move to Bin")
                            }
                        }
                    }
                }
            }

            // Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (selectedTab == "contacts") {
                    val contacts = remember(listRefresh, query, data.contacts.size) {
                        data.contacts.filter {
                            query.isBlank() ||
                                it.name.contains(query.trim(), ignoreCase = true) ||
                                it.phone.contains(query.trim(), ignoreCase = true)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (selectedContactIds.isNotEmpty()) {
                            val chosen = contacts.filter { it.id in selectedContactIds }
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("${chosen.size} sel", style = typography.labelLarge, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val text = chosen.joinToString("\n") { "${it.name}: ${it.phone}" }
                                        cm.setPrimaryClip(android.content.ClipData.newPlainText("Contacts", text))
                                    }) { Text("Copy") }
                                    TextButton(onClick = {
                                        val vcard = chosen.joinToString("\n") {
                                            "BEGIN:VCARD\nVERSION:3.0\nFN:${it.name}\nTEL:${it.phone}\nEND:VCARD"
                                        }
                                        val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/x-vcard"
                                            putExtra(android.content.Intent.EXTRA_TEXT, vcard)
                                        }
                                        runCatching { context.startActivity(android.content.Intent.createChooser(share, "Export Contacts")) }
                                    }) { Text("Export") }
                                    TextButton(onClick = {
                                        chosen.forEach { onDeleteContact(it) }
                                        selectedContactIds = emptySet()
                                        listRefresh++
                                    }) { Text("Delete", color = colors.error) }
                                }
                            }
                        }
                        if (contacts.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No private contacts yet.", style = typography.bodyMedium, color = colors.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(contacts, key = { it.id }) { c ->
                                    val isSel = c.id in selectedContactIds
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { detailContact = c },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSel) colors.primaryContainer else colors.surfaceContainerLow
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Contacts, contentDescription = null, tint = colors.primary)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(c.name, style = typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                                Text(
                                                    c.phone.ifBlank { "No number" },
                                                    style = typography.bodySmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                            Checkbox(
                                                checked = isSel,
                                                onCheckedChange = {
                                                    selectedContactIds = if (isSel) selectedContactIds - c.id else selectedContactIds + c.id
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTab == "notes") {
                    val notes = remember(listRefresh, query, data.messages.size) {
                        data.messages.filter {
                            query.isBlank() ||
                                it.sender.contains(query.trim(), ignoreCase = true) ||
                                it.body.contains(query.trim(), ignoreCase = true)
                        }
                    }
                    if (notes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No private notes or passwords yet.", style = typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(notes, key = { it.id }) { m ->
                                val isSecret = m.sender.startsWith("PWD:")
                                val displayTitle = if (isSecret) m.sender.removePrefix("PWD:") else m.sender
                                val revealed = m.id in revealedIds
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceContainerLow
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            if (isSecret) Icons.Rounded.Lock else Icons.Rounded.Note,
                                            contentDescription = null,
                                            tint = colors.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(displayTitle, style = typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                            Text(
                                                if (isSecret && !revealed) "••••••••" else m.body,
                                                style = typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                        if (isSecret) {
                                            IconButton(onClick = {
                                                revealedIds = if (revealed) revealedIds - m.id else revealedIds + m.id
                                            }) {
                                                Icon(
                                                    if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (revealed) "Hide password" else "Show password"
                                                )
                                            }
                                        }
                                        IconButton(onClick = {
                                            onDeleteMessage(m)
                                            listRefresh++
                                        }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (selectedTab == "bin") {
                                "Recycle Bin is empty."
                            } else {
                                "Your locker is empty.\nTap below to move photos, videos, music, or files."
                            },
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else if (gridMode) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { file ->
                            LockerFileGridCard(
                                file = file,
                                rawFile = File(vaultFilesDir, file.storedFileName),
                                selected = file.id in selectedIds,
                                showCheckbox = selectionMode,
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (file.id in selectedIds) selectedIds - file.id else selectedIds + file.id
                                    } else {
                                        onFileClick(file)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { file ->
                            LockerFileRow(
                                file = file,
                                rawFile = File(vaultFilesDir, file.storedFileName),
                                selected = file.id in selectedIds,
                                showCheckbox = selectionMode,
                                isBin = selectedTab == "bin",
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (file.id in selectedIds) selectedIds - file.id else selectedIds + file.id
                                    } else {
                                        onFileClick(file)
                                    }
                                },
                                onRestore = { onRestoreFiles(listOf(file)) },
                                onTrashOrDelete = {
                                    if (selectedTab == "bin") onPermanentDeleteFiles(listOf(file))
                                    else onTrashFiles(listOf(file))
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Primary bottom button
            Button(
                onClick = {
                    when (selectedTab) {
                        "contacts" -> {
                            val pickIntent = android.content.Intent(
                                android.content.Intent.ACTION_PICK,
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                            )
                            contactPicker.launch(pickIntent)
                        }
                        "notes" -> showAddMessage = true
                        else -> onAddClick()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    when (selectedTab) {
                        "contacts" -> "Import Contact"
                        "notes" -> "Add Note / Password"
                        else -> "Move Files / Media"
                    }
                )
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Sort locker items", style = typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                listOf("newest" to "Date Added", "name" to "Name", "size" to "Size").forEach { (id, label) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                sortMode = id
                                showSortSheet = false
                            },
                        color = if (sortMode == id) colors.primaryContainer else colors.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            label,
                            modifier = Modifier.padding(14.dp),
                            style = typography.bodyLarge
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !sortAscending,
                        onClick = { sortAscending = false },
                        label = { Text("Descending ↓") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = sortAscending,
                        onClick = { sortAscending = true },
                        label = { Text("Ascending ↑") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreateFolder) {
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = folderName.trim()
                    if (trimmed.isNotEmpty()) {
                        onCreateFolder(trimmed)
                        folderName = ""
                    }
                    showCreateFolder = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolder = false }) { Text("Cancel") }
            }
        )
    }

    detailContact?.let { c ->
        AlertDialog(
            onDismissRequest = { detailContact = null },
            title = { Text(c.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Phone: ${c.phone.ifBlank { "No number" }}", style = typography.bodyLarge)
                    if (c.email.isNotBlank()) Text("Email: ${c.email}", style = typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_DIAL,
                                    Uri.parse("tel:${Uri.encode(c.phone)}")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Call") }
                        OutlinedButton(
                            onClick = {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_SENDTO,
                                    Uri.parse("smsto:${Uri.encode(c.phone)}")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("SMS") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText(c.name, "${c.name}: ${c.phone}"))
                        }) { Text("Copy") }
                        TextButton(onClick = {
                            val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/x-vcard"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "BEGIN:VCARD\nVERSION:3.0\nFN:${c.name}\nTEL:${c.phone}\nEND:VCARD"
                                )
                            }
                            runCatching { context.startActivity(android.content.Intent.createChooser(share, "Export Contact")) }
                        }) { Text("Export") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailContact = null }) { Text("Close") }
            }
        )
    }

    if (showAddMessage) {
        AlertDialog(
            onDismissRequest = { showAddMessage = false },
            title = { Text("Add Note / Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = msgSender,
                        onValueChange = { msgSender = it },
                        label = { Text("Title / Label") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = msgBody,
                        onValueChange = { msgBody = it },
                        label = { Text(if (msgIsPassword) "Password" else "Text / Message / Note") },
                        maxLines = 4
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = msgIsPassword, onCheckedChange = { msgIsPassword = it })
                        Text("Hide value as password (eye toggle)", style = typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val rawTitle = msgSender.trim().ifEmpty { if (msgIsPassword) "Password" else "Note" }
                    val s = if (msgIsPassword) "PWD:$rawTitle" else rawTitle
                    val b = msgBody.trim()
                    if (b.isNotEmpty()) {
                        onAddMessage(s, b)
                        listRefresh++
                        msgSender = ""
                        msgBody = ""
                        msgIsPassword = false
                    }
                    showAddMessage = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMessage = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmEmptyBin) {
        AlertDialog(
            onDismissRequest = { confirmEmptyBin = false },
            title = { Text("Empty Recycle Bin?") },
            text = { Text("This will permanently delete ${trashedFiles.size} item(s) from your locker.") },
            confirmButton = {
                TextButton(onClick = {
                    onPermanentDeleteFiles(trashedFiles)
                    confirmEmptyBin = false
                }) { Text("Delete all", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmptyBin = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LockerFileRow(
    file: VaultFile,
    rawFile: File,
    selected: Boolean,
    showCheckbox: Boolean,
    isBin: Boolean,
    onClick: () -> Unit,
    onRestore: () -> Unit,
    onTrashOrDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (file.mimeType.startsWith("image/") && rawFile.exists()) {
                AsyncImage(
                    model = rawFile,
                    contentDescription = file.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                val icon = when {
                    file.mimeType.startsWith("image/") -> Icons.Rounded.Image
                    file.mimeType.startsWith("video/") -> Icons.Rounded.VideoLibrary
                    file.mimeType.startsWith("audio/") -> Icons.Rounded.AudioFile
                    else -> Icons.Rounded.Description
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    file.displayName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${formatLockerBytes(file.sizeBytes)} · ${file.mimeType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (showCheckbox) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
            } else {
                if (isBin) {
                    IconButton(onClick = onRestore) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore")
                    }
                }
                IconButton(onClick = onTrashOrDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = if (isBin) colors.error else colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun LockerFileGridCard(
    file: VaultFile,
    rawFile: File,
    selected: Boolean,
    showCheckbox: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (file.mimeType.startsWith("image/") && rawFile.exists()) {
                    AsyncImage(
                        model = rawFile,
                        contentDescription = file.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val icon = when {
                        file.mimeType.startsWith("video/") -> Icons.Rounded.VideoLibrary
                        file.mimeType.startsWith("audio/") -> Icons.Rounded.AudioFile
                        else -> Icons.Rounded.Description
                    }
                    Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = colors.onSecondaryContainer)
                }
                if (showCheckbox) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
            Text(
                file.displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                formatLockerBytes(file.sizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}
