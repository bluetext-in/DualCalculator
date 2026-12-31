package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.model.AppState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: AppState,
    onSettingsUpdated: () -> Unit,
    onThemeModeChanged: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var largeKeypad by remember { mutableStateOf(state.settings.largeKeypad) }
    var highContrast by remember { mutableStateOf(state.settings.highContrastFocus) }
    var haptic by remember { mutableStateOf(state.settings.hapticFeedback) }
    var sound by remember { mutableStateOf(state.settings.soundFeedback) }
    var themeMode by remember { mutableStateOf(state.settings.themeMode) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Settings & Accessibility", style = typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = colors.onSurface)

            Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACCESSIBILITY & ERGONOMICS", style = typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    Spacer(Modifier.height(2.dp))
                    SettingsToggleRow("Extra-Large Keypad", "Taller ergonomic keys for rapid entry", largeKeypad) {
                        largeKeypad = it; state.settings.largeKeypad = it; onSettingsUpdated()
                    }
                    SettingsToggleRow("High-Contrast Focus Rings", "Visible outline for keyboard, mouse & joystick", highContrast) {
                        highContrast = it; state.settings.highContrastFocus = it; onSettingsUpdated()
                    }
                    SettingsToggleRow("Tactile Feedback", "Subtle haptic vibration on key press", haptic) {
                        haptic = it; state.settings.hapticFeedback = it; onSettingsUpdated()
                    }
                    SettingsToggleRow("Key Click Sounds", "Subtle click sound on key press", sound) {
                        sound = it; state.settings.soundFeedback = it; onSettingsUpdated()
                    }
                }
            }

            Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("KEYBOARD & JOYSTICK CONTROLS", style = typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    listOf(
                        "Swipe Pane" to "Switch Session",
                        "Switch Pane" to "L1 / R1 or Alt/Ctrl+◀/▶",
                        "Store Var" to "Ctrl + S",
                        "Clear Rows" to "Ctrl + L",
                        "Evaluate" to "Enter / Gamepad A or X",
                        "New Session" to "Ctrl + N"
                    ).forEach { (k, v) ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(k, style = typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(v, style = typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = colors.onSurface)
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("APPEARANCE", style = typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                            val selected = if (mode == "dark") themeMode == "dark" else themeMode != "dark"
                            if (selected) Button({}, Modifier.weight(1f), shape = CircleShape) { Text(label) }
                            else OutlinedButton({
                                themeMode = mode; state.settings.themeMode = mode
                                onSettingsUpdated(); onThemeModeChanged(mode); onDismiss()
                            }, Modifier.weight(1f), shape = CircleShape) { Text(label) }
                        }
                    }
                    Text("Web PWA Domain: dualcalculator.app.bluetext.in", style = typography.labelSmall, color = colors.primary)
                }
            }

            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), shape = CircleShape) { Text("Done") }
        }
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
