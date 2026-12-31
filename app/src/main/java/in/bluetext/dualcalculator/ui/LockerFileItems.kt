package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import `in`.bluetext.dualcalculator.data.VaultFile
import java.io.File

@Composable
internal fun LockerFilesContent(
    files: List<VaultFile>,
    vaultFilesDir: File,
    gridMode: Boolean,
    isBin: Boolean,
    listState: LazyListState,
    gridState: LazyGridState,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onFileClick: (VaultFile) -> Unit,
    onRestore: (VaultFile) -> Unit,
    onTrashOrDelete: (VaultFile) -> Unit
) {
    if (files.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (isBin) "Recycle Bin is empty."
                else "Your locker is empty.\nTap below to move photos, videos, music, or files.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else if (gridMode) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(files, key = { it.id }) { file ->
                LockerFileGridCard(file, File(vaultFilesDir, file.storedFileName), file.id in selectedIds, selectionMode) {
                    onFileClick(file)
                }
            }
        }
    } else {
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(files, key = { it.id }) { file ->
                LockerFileRow(
                    file = file, rawFile = File(vaultFilesDir, file.storedFileName),
                    selected = file.id in selectedIds, showCheckbox = selectionMode, isBin = isBin,
                    onClick = { onFileClick(file) }, onRestore = { onRestore(file) }, onTrashOrDelete = { onTrashOrDelete(file) }
                )
            }
        }
    }
}

private fun lockerMimeIcon(mimeType: String): ImageVector = when {
    mimeType.startsWith("image/") -> Icons.Rounded.Image
    mimeType.startsWith("video/") -> Icons.Rounded.VideoLibrary
    mimeType.startsWith("audio/") -> Icons.Rounded.AudioFile
    else -> Icons.Rounded.Description
}

@Composable
internal fun LockerFileRow(
    file: VaultFile, rawFile: File, selected: Boolean, showCheckbox: Boolean,
    isBin: Boolean, onClick: () -> Unit, onRestore: () -> Unit, onTrashOrDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.98f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "lockerRowScale")
    val corner by animateDpAsState(if (isPressed) 12.dp else 18.dp, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium), label = "lockerRowCorner")
    Surface(
        modifier = Modifier.fillMaxWidth().scale(scale).clip(RoundedCornerShape(corner))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(corner),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (file.mimeType.startsWith("image/") && rawFile.exists()) {
                AsyncImage(rawFile, file.displayName, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
            } else {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(colors.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(lockerMimeIcon(file.mimeType), contentDescription = null, tint = colors.onSecondaryContainer)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(file.displayName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatLockerBytes(file.sizeBytes)} · ${file.mimeType}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
            }
            if (showCheckbox) Checkbox(checked = selected, onCheckedChange = { onClick() })
            else {
                if (isBin) IconButton(onClick = onRestore) { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore") }
                IconButton(onClick = onTrashOrDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = if (isBin) colors.error else colors.onSurfaceVariant) }
            }
        }
    }
}

@Composable
internal fun LockerFileGridCard(file: VaultFile, rawFile: File, selected: Boolean, showCheckbox: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "lockerGridScale")
    val corner by animateDpAsState(if (isPressed) 12.dp else 18.dp, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium), label = "lockerGridCorner")
    Surface(
        modifier = Modifier.fillMaxWidth().scale(scale).clip(RoundedCornerShape(corner))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(corner),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(12.dp)).background(colors.secondaryContainer), contentAlignment = Alignment.Center) {
                if (file.mimeType.startsWith("image/") && rawFile.exists()) {
                    AsyncImage(rawFile, file.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(lockerMimeIcon(file.mimeType), contentDescription = null, modifier = Modifier.size(36.dp), tint = colors.onSecondaryContainer)
                }
                if (showCheckbox) Checkbox(checked = selected, onCheckedChange = { onClick() }, modifier = Modifier.align(Alignment.TopEnd))
            }
            Text(file.displayName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatLockerBytes(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}
