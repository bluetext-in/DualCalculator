package `in`.bluetext.dualcalculator

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import `in`.bluetext.dualcalculator.data.VaultStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MediaStringListSaver = Saver<List<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toList() }
)

@Composable
internal fun MediaToolsScreen(
    mode: MediaToolsActivity.Mode,
    initialUri: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vaultStorage = remember { VaultStorage(context) }
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    var selectedUriStrings by rememberSaveable(stateSaver = MediaStringListSaver) { mutableStateOf(listOfNotNull(initialUri)) }
    var moving by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) selectedUriStrings = uris.map { it.toString() }
    }
    val singleVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) selectedUriStrings = listOf(uri.toString())
    }
    val singleAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) selectedUriStrings = listOf(uri.toString())
    }

    fun launchPicker() {
        when (mode) {
            MediaToolsActivity.Mode.GALLERY -> multiPicker.launch(arrayOf("image/*"))
            MediaToolsActivity.Mode.VIDEO -> singleVideoPicker.launch(arrayOf("video/*"))
            MediaToolsActivity.Mode.MUSIC -> singleAudioPicker.launch(arrayOf("audio/*"))
            MediaToolsActivity.Mode.DOCUMENTS -> multiPicker.launch(arrayOf("application/pdf", "text/*", "application/msword", "application/vnd.openxmlformats-officedocument.*"))
            MediaToolsActivity.Mode.ARCHIVES -> multiPicker.launch(arrayOf("application/zip", "application/x-zip-compressed"))
            MediaToolsActivity.Mode.BROWSER -> Unit
        }
    }

    fun moveToLocker() {
        if (selectedUriStrings.isEmpty() || moving) return
        val uris = selectedUriStrings.map { it.toUri() }
        moving = true
        scope.launch {
            val (added, moved) = withContext(Dispatchers.IO) {
                val data = vaultStorage.load()
                var a = 0; var m = 0
                for (uri in uris) {
                    val imported = vaultStorage.importFile(uri)
                    if (imported != null) { data.files.add(0, imported); a++; if (vaultStorage.tryDeleteOriginal(uri)) m++ }
                }
                if (a > 0) vaultStorage.save(data)
                a to m
            }
            moving = false
            if (added > 0) {
                val msg = if (moved == added) "Moved $added item(s) to locker" else "Saved $added item(s) to locker ($moved original removed)"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                selectedUriStrings = emptyList()
            } else {
                Toast.makeText(context, "Could not move files to locker", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        if (mode == MediaToolsActivity.Mode.BROWSER) {
            BrowserScreen(onBack = onBack)
        } else {
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                Column(modifier = Modifier.fillMaxSize().widthIn(max = 1080.dp).padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                        Text(mode.title, style = typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = colors.onBackground, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FilledTonalButton(onClick = ::launchPicker, shape = CircleShape) { Text(mode.pickLabel, maxLines = 1) }
                    }
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val uris = selectedUriStrings.map { it.toUri() }
                        when (mode) {
                            MediaToolsActivity.Mode.GALLERY -> GalleryContent(uris)
                            MediaToolsActivity.Mode.VIDEO -> VideoContent(uris.firstOrNull())
                            MediaToolsActivity.Mode.MUSIC -> MusicContent(uris.firstOrNull())
                            MediaToolsActivity.Mode.DOCUMENTS -> FileSelectionContent(uris, "Tap \"Pick Files\" to browse documents and move them to your Private Locker.")
                            MediaToolsActivity.Mode.ARCHIVES -> FileSelectionContent(uris, "Tap \"Pick ZIP\" to select archives and move them to your Private Locker.")
                            else -> Unit
                        }
                    }
                    if (selectedUriStrings.isNotEmpty()) {
                        Button(onClick = ::moveToLocker, enabled = !moving, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), shape = CircleShape) {
                            if (moving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                Spacer(Modifier.width(8.dp)); Text("Moving to Locker…")
                            } else {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(when (mode) {
                                    MediaToolsActivity.Mode.GALLERY -> "Move ${selectedUriStrings.size} Photo(s) to Locker"
                                    MediaToolsActivity.Mode.VIDEO -> "Move Video to Locker"
                                    MediaToolsActivity.Mode.MUSIC -> "Move Audio to Locker"
                                    else -> "Move ${selectedUriStrings.size} Item(s) to Locker"
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmptyMediaHint(message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
