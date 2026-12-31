package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
internal fun FilesStorageCard(usedGb: Double, totalGb: Double, usedFraction: Float) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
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
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.PhoneAndroid,
                        "Internal Storage",
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            "Internal Storage",
                            style = typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface
                        )
                        Text(
                            String.format(Locale.US, "%.1f GB used · %.1f GB free", usedGb, freeGb),
                            style = typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = colors.primaryContainer) {
                    Text(
                        "$usedPct%",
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
