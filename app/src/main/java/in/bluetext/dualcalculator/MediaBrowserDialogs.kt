package `in`.bluetext.dualcalculator

import android.webkit.URLUtil
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun BrowserHistoryDialog(
    items: List<String>,
    onSelectUrl: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Browser History") },
        text = {
            if (items.isEmpty()) {
                Text("No browsing history yet.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items) { url ->
                        Text(
                            text = url,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectUrl(url) }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            if (items.isNotEmpty()) TextButton(onClick = onClear) { Text("Clear") }
        }
    )
}

@Composable
internal fun BrowserDownloadsDialog(
    items: List<String>,
    currentUrl: String,
    onDownloadItem: (String) -> Unit,
    onDownloadPage: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (items.isNotEmpty()) "Detected Videos & Files (${items.size})" else "Download File or Video") },
        text = {
            if (items.isEmpty()) {
                Text("No direct video/file link was auto-detected yet. Play a video or open a direct file link, or download the current URL.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items) { url ->
                        val name = URLUtil.guessFileName(url, null, null)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onDownloadItem(url) }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                        ) {
                            Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(url.take(70), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentUrl.startsWith("http")) TextButton(onClick = onDownloadPage) { Text("Download Page URL") }
            else TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
