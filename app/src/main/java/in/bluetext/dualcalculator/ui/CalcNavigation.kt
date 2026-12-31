package `in`.bluetext.dualcalculator.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CALC_NAV_TABS = listOf(
    "Calc" to Icons.Rounded.Calculate,
    "Tools" to Icons.Rounded.GridView,
    "Games" to Icons.Rounded.SportsEsports,
    "Files" to Icons.Rounded.Folder,
    "Settings" to Icons.Rounded.Settings
)

@Composable
internal fun CalculatorNavRail(
    selectedTab: Int,
    compactHeight: Boolean,
    onBottomTabSelected: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    NavigationRail(containerColor = colors.surfaceContainer) {
        Spacer(Modifier.weight(1f))
        CALC_NAV_TABS.forEachIndexed { index, (title, icon) ->
            NavigationRailItem(
                selected = selectedTab == index,
                onClick = { onBottomTabSelected(index) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        modifier = Modifier.size(if (compactHeight) 20.dp else 24.dp)
                    )
                },
                label = if (compactHeight) null else {
                    { Text(text = title, style = typography.labelSmall, maxLines = 1) }
                }
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
internal fun TopNavigationBar(
    selectedTab: Int,
    barHeight: Dp,
    onBottomTabSelected: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val showLabels = barHeight >= 48.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CALC_NAV_TABS.forEachIndexed { index, (title, icon) ->
            val selected = selectedTab == index
            val weight by animateFloatAsState(
                targetValue = if (selected) 1.18f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "topNavWeight"
            )
            Surface(
                modifier = Modifier
                    .weight(weight)
                    .height(barHeight)
                    .clickable { onBottomTabSelected(index) },
                shape = RoundedCornerShape(if (selected) 18.dp else 14.dp),
                color = if (selected) colors.primary else colors.surfaceContainerHigh,
                tonalElevation = if (selected) 3.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.size(if (showLabels) 20.dp else 22.dp)
                    )
                    if (showLabels) {
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = title,
                            style = typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdBannerContainer(
    height: Dp,
    adSlot: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        adSlot()
    }
}

@Composable
internal fun DefaultAdSlotPlaceholder() {
    Text(
        text = "Ad Space",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
