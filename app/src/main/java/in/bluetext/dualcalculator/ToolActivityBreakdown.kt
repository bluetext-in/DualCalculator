package `in`.bluetext.dualcalculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.ToolOutput
import `in`.bluetext.dualcalculator.calc.ToolTemplate
import `in`.bluetext.dualcalculator.ui.ToolKind

@Composable
internal fun ToolBreakdownSection(
    tool: ToolKind,
    template: ToolTemplate,
    output: ToolOutput,
    input0: Double,
    currencyFrom: String,
    accentColor: Color
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    when (template) {
        ToolTemplate.FINANCE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                output.breakdown.forEach { (label, value) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(value, style = typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accentColor)
                        }
                    }
                }
            }
        }
        ToolTemplate.MATH -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    output.breakdown.forEach { (k, v) ->
                        Text("$k: $v", style = typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), color = colors.onSurface)
                    }
                }
            }
        }
        ToolTemplate.HEALTH -> {
            val softBg = colorResource(R.color.tool_health_soft)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                output.breakdown.forEach { (k, v) ->
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = softBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(k, style = typography.bodyMedium, color = Color(0xFF1D192B), modifier = Modifier.weight(1f))
                            Text(v, style = typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF1D192B))
                        }
                    }
                }
            }
        }
        ToolTemplate.CONVERTER -> {
            if (tool == ToolKind.CURRENCY || tool == ToolKind.UNIT) {
                val fromLabel = if (tool == ToolKind.CURRENCY) "${ToolMath.fmt(input0)} $currencyFrom" else ToolMath.fmt(input0)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(fromLabel, style = typography.titleMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accentColor, modifier = Modifier.padding(horizontal = 8.dp))
                        Text(output.heroText, style = typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accentColor)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    output.breakdown.forEach { (k, v) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(k, style = typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text(v, style = typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}
