package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun LockerTopBar(
    isBin: Boolean,
    itemCount: Int,
    showSearchIcon: Boolean,
    gridMode: Boolean,
    onBack: () -> Unit,
    onShowSearch: () -> Unit,
    onToggleGridMode: () -> Unit,
    onSecurityClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isBin) "Recycle Bin" else "Private Locker",
                style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground
            )
            Text(text = "$itemCount item(s)", style = typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (showSearchIcon) {
            IconButton(onClick = onShowSearch) {
                Icon(Icons.Rounded.Search, contentDescription = "Search")
            }
        }
        OutlinedButton(onClick = onToggleGridMode, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            Icon(if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (gridMode) "List" else "Grid", style = typography.labelMedium)
        }
        OutlinedButton(onClick = onSecurityClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Security", style = typography.labelMedium)
        }
    }
}

@Composable
internal fun LockerCategoryGrid(
    tabs: List<Triple<String, String, ImageVector>>,
    selectedTab: String,
    onSelectTab: (String) -> Unit
) {
    tabs.chunked(4).forEach { rowTabs ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rowTabs.forEach { (id, label, icon) ->
                LockerCategoryTile(
                    label = label,
                    icon = icon,
                    selected = selectedTab == id,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(id) }
                )
            }
            repeat(4 - rowTabs.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun LockerStorageCard(
    lockerUsedBytes: Long,
    freeBytes: Long,
    activeFileCount: Int,
    usedPct: Float
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                text = "${formatLockerBytes(lockerUsedBytes)} used by Locker · ${formatLockerBytes(freeBytes)} free on device ($activeFileCount item(s))",
                style = typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            LinearProgressIndicator(
                progress = { usedPct },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }
    }
}
