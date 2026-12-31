package `in`.bluetext.dualcalculator.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
internal fun FilesListContent(
    entries: List<File>,
    hasAllFilesAccess: Boolean,
    query: String,
    gridMode: Boolean,
    favoritePaths: Set<String>,
    selectionMode: Boolean,
    selectedPaths: Set<String>,
    onItemOpen: (File) -> Unit,
    onItemLongClick: (File) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (entries.isEmpty()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = when {
                    !hasAllFilesAccess -> "Permission required to list files"
                    query.isNotBlank() -> "No files match \"$query\""
                    else -> "No files found in this category"
                },
                style = MaterialTheme.typography.bodyMedium,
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
                FileGridCard(file, file.absolutePath in favoritePaths, selectionMode, file.absolutePath in selectedPaths, { onItemOpen(file) }, { onItemLongClick(file) })
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.absolutePath }) { file ->
                FileListRow(file, file.absolutePath in favoritePaths, selectionMode, file.absolutePath in selectedPaths, { onItemOpen(file) }, { onItemLongClick(file) })
            }
        }
    }
}

@Composable
internal fun FileThumbnail(file: File, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val ext = file.extension.lowercase(Locale.US)
    if (!file.isDirectory && ext in FILE_IMAGE_EXTS) {
        AsyncImage(model = file, contentDescription = file.name, contentScale = ContentScale.Crop, modifier = modifier.clip(RoundedCornerShape(12.dp)).background(colors.surfaceContainerHigh))
    } else if (!file.isDirectory && ext in FILE_VIDEO_EXTS) {
        val videoThumb by produceState<Bitmap?>(initialValue = null, key1 = file.absolutePath) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try { retriever.setDataSource(file.absolutePath); retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }
                    finally { retriever.release() }
                }.getOrNull()
            }
        }
        Box(modifier = modifier.clip(RoundedCornerShape(12.dp)).background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            if (videoThumb != null) Image(videoThumb!!.asImageBitmap(), file.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(Icons.Rounded.VideoLibrary, file.name, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(fileIcon(file), file.name, tint = if (file.isDirectory) colors.primary else colors.onSurfaceVariant, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
internal fun FileGridCard(file: File, isFavorite: Boolean, selectionMode: Boolean, isSelected: Boolean, onOpen: () -> Unit, onActions: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().height(148.dp).combinedClickable(onClick = onOpen, onLongClick = onActions), shape = RoundedCornerShape(18.dp), color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                FileThumbnail(file, Modifier.fillMaxWidth().height(78.dp))
                Text(file.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = if (isSelected) colors.onPrimaryContainer else colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (isFavorite) "★ Favorite" else fileSubtitle(file), style = MaterialTheme.typography.labelSmall, color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selectionMode) Checkbox(isSelected, { onOpen() }, Modifier.align(Alignment.TopEnd).padding(2.dp))
        }
    }
}

@Composable
internal fun FileListRow(file: File, isFavorite: Boolean, selectionMode: Boolean, isSelected: Boolean, onOpen: () -> Unit, onActions: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().combinedClickable(onClick = onOpen, onLongClick = onActions), shape = RoundedCornerShape(16.dp), color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            FileThumbnail(file, Modifier.size(44.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (isFavorite) "★ Favorite · ${fileSubtitle(file)}" else fileSubtitle(file), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selectionMode) { Spacer(Modifier.width(6.dp)); Checkbox(isSelected, { onOpen() }) }
        }
    }
}

private fun fileIcon(file: File): ImageVector {
    val ext = file.extension.lowercase(Locale.US)
    return when {
        file.isDirectory -> Icons.Rounded.Folder
        ext in FILE_IMAGE_EXTS -> Icons.Rounded.Image
        ext in FILE_VIDEO_EXTS -> Icons.Rounded.VideoLibrary
        ext in FILE_AUDIO_EXTS -> Icons.Rounded.MusicNote
        ext in FILE_ZIP_EXTS -> Icons.Rounded.FolderZip
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}
