package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcColors
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

data class CalculatorUiState(
    val activeTabIsSecondary: Boolean = false,
    val primaryLabel: String = "Calc 1",
    val secondaryLabel: String = "Calc 2",
    val expression: String = "128 × 4 + 32",
    val result: String = "544",
    val variables: List<Pair<String, String>> = listOf(
        "A" to "12.5",
        "B" to "42",
        "C" to "",
        "D" to ""
    ),
    val isStoreMode: Boolean = false,
    val selectedBottomTab: Int = 0
)

@Composable
fun MainCalculatorScreen(
    uiState: CalculatorUiState,
    onSelectPane: (secondary: Boolean) -> Unit = {},
    onAddSession: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onVariableClick: (String) -> Unit = {},
    onToggleStoreMode: () -> Unit = {},
    onKeyPress: (String) -> Unit = {},
    onBottomTabSelected: (Int) -> Unit = {},
    adSlot: @Composable () -> Unit = { DefaultAdSlotPlaceholder() }
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = 8.dp)
    ) {
        // Top Toolbar: Calc 1 | Calc 2 | + | History | ⋮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PaneTabChip(
                label = uiState.primaryLabel,
                selected = !uiState.activeTabIsSecondary,
                onClick = { onSelectPane(false) }
            )
            PaneTabChip(
                label = uiState.secondaryLabel,
                selected = uiState.activeTabIsSecondary,
                onClick = { onSelectPane(true) }
            )
            Spacer(modifier = Modifier.weight(1f))
            ToolbarIconButton(text = "+", onClick = onAddSession)
            ToolbarIconButton(text = "↺", onClick = onOpenHistory)
            ToolbarIconButton(text = "⋮", onClick = onOpenMenu)
        }

        // Ad Banner Slot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceVariant)
                .height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            adSlot()
        }

        // Display Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(28.dp),
            color = DualCalcColors.DisplayBg,
            border = BorderStroke(1.5.dp, DualCalcColors.BrandPrimary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = uiState.expression.ifBlank { "0" },
                    fontSize = 24.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.result.ifBlank { "0" },
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
        }

        // Variables Row: [A] [B] [C] [D] [STO]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            uiState.variables.forEach { (name, value) ->
                val hasValue = value.isNotBlank()
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clickable { onVariableClick(name) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasValue) DualCalcColors.VarChipBg else DualCalcColors.VarChipEmptyBg
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DualCalcColors.BrandPrimary
                        )
                        if (hasValue) {
                            Text(
                                text = value,
                                fontSize = 10.sp,
                                color = DualCalcColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .height(42.dp)
                    .clickable { onToggleStoreMode() },
                shape = RoundedCornerShape(14.dp),
                color = if (uiState.isStoreMode) DualCalcColors.StoActiveBg else DualCalcColors.KeyOpBg,
                border = if (uiState.isStoreMode) BorderStroke(1.dp, DualCalcColors.BrandSecondary) else null
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "STO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.isStoreMode) DualCalcColors.BrandSecondary else DualCalcColors.KeyOpText
                    )
                }
            }
        }

        // 5x4 Keypad
        val keypadRows = listOf(
            listOf("AC", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "( )", "=")
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            keypadRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        CalculatorKey(
                            label = key,
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp),
                            onClick = { onKeyPress(key) }
                        )
                    }
                }
            }
        }

        // 4-tab Bottom Navigation
        NavigationBar(
            containerColor = colors.surfaceVariant,
            tonalElevation = 0.dp
        ) {
            val tabs = listOf("Calculator", "Tools", "Games", "More")
            val icons = listOf("⊞", "⚒", "🎮", "⋯")
            tabs.forEachIndexed { index, title ->
                NavigationBarItem(
                    selected = uiState.selectedBottomTab == index,
                    onClick = { onBottomTabSelected(index) },
                    icon = { Text(text = icons[index], fontSize = 18.sp) },
                    label = { Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DualCalcColors.BrandOnPrimary,
                        selectedTextColor = DualCalcColors.BrandPrimary,
                        indicatorColor = DualCalcColors.BrandPrimary,
                        unselectedIconColor = DualCalcColors.TextSecondary,
                        unselectedTextColor = DualCalcColors.TextSecondary
                    )
                )
            }
        }
    }
}

@Composable
private fun PaneTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) DualCalcColors.BrandPrimary else DualCalcColors.PaneBg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else DualCalcColors.TextPrimary
        )
    }
}

@Composable
private fun ToolbarIconButton(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = DualCalcColors.PaneBg
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = DualCalcColors.TextPrimary
            )
        }
    }
}

@Composable
private fun CalculatorKey(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (bg, fg) = when (label) {
        "=" -> DualCalcColors.KeyEqualsBg to DualCalcColors.KeyEqualsText
        "AC", "⌫" -> DualCalcColors.KeyActionBg to DualCalcColors.KeyActionText
        "÷", "×", "−", "+", "%", "( )" -> DualCalcColors.KeyOpBg to DualCalcColors.KeyOpText
        else -> DualCalcColors.KeyDigitBg to DualCalcColors.TextPrimary
    }
    ElevatedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.elevatedButtonColors(
            containerColor = bg,
            contentColor = fg
        ),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.elevatedButtonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 2.dp
        )
    ) {
        Text(
            text = label,
            fontSize = if (label == "AC" || label == "( )") 18.sp else 24.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DefaultAdSlotPlaceholder() {
    Text(
        text = "Ad Space",
        fontSize = 12.sp,
        color = DualCalcColors.TextSecondary
    )
}

@Preview(name = "Calculator Light", showSystemUi = true)
@Composable
private fun MainCalculatorScreenPreview() {
    DualCalcTheme {
        MainCalculatorScreen(uiState = CalculatorUiState())
    }
}
