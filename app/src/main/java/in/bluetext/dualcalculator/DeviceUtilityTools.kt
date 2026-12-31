package `in`.bluetext.dualcalculator

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun RulerTool() {
    val context = LocalContext.current
    var useInches by rememberSaveable { mutableStateOf(false) }
    val dm = context.resources.displayMetrics
    val pxPerUnit = if (useInches) dm.ydpi else (dm.ydpi / 2.54f)
    val lineColor = MaterialTheme.colorScheme.onBackground

    OutlinedButton(onClick = { useInches = !useInches }) { Text(if (useInches) "Switch to cm" else "Switch to inches") }
    Text(if (useInches) "Inches (calibrated to screen DPI)" else "Centimeters (calibrated to screen DPI)")
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val rulerHeight = (maxWidth * 0.9f).coerceIn(200.dp, 460.dp)
        Canvas(modifier = Modifier.fillMaxWidth().height(rulerHeight)) {
            val totalUnits = (size.height / pxPerUnit).toInt()
            for (i in 0..totalUnits) {
                val y = i * pxPerUnit
                drawLine(color = lineColor, start = Offset(0f, y), end = Offset(110f, y), strokeWidth = 4f)
                val halfY = y + pxPerUnit / 2f
                if (halfY <= size.height) drawLine(color = lineColor, start = Offset(0f, halfY), end = Offset(60f, halfY), strokeWidth = 2f)
            }
        }
    }
}

@Composable
internal fun CountdownTimerTool() {
    val context = LocalContext.current
    var remainingMs by rememberSaveable { mutableLongStateOf(60_000L) }
    var running by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingMs > 0L) {
            delay(1000L)
            remainingMs = (remainingMs - 1000L).coerceAtLeast(0L)
            if (remainingMs == 0L) { running = false; Toast.makeText(context, "Timer finished!", Toast.LENGTH_LONG).show() }
        }
    }

    val secs = remainingMs / 1000L
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(String.format(Locale.US, "%02d:%02d", secs / 60L, secs % 60), fontFamily = FontFamily.Monospace, fontSize = 48.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(32.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton({ running = false; remainingMs = 60_000L }, Modifier.weight(1f)) { Text("1 min") }
        OutlinedButton({ running = false; remainingMs = 300_000L }, Modifier.weight(1f)) { Text("5 min") }
        OutlinedButton({ running = false; remainingMs = 600_000L }, Modifier.weight(1f)) { Text("10 min") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({ if (remainingMs > 0L) running = !running }, Modifier.weight(1f)) { Text(if (running) "Pause" else "Start") }
        OutlinedButton({ running = false; remainingMs = 60_000L }, Modifier.weight(1f)) { Text("Reset") }
    }
}

@Composable
internal fun FlashlightTool() {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                if (id != null) cm.setTorchMode(id, false)
            }
        }
    }
    Button(
        onClick = {
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: error("No flash")
                torchOn = !torchOn; cm.setTorchMode(id, torchOn)
            }.onFailure { torchOn = false; Toast.makeText(context, "Flashlight not available on this device", Toast.LENGTH_SHORT).show() }
        },
        modifier = Modifier.size(160.dp),
        shape = RoundedCornerShape(80.dp)
    ) {
        Icon(if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, "Toggle flashlight", modifier = Modifier.size(64.dp), tint = Color.White)
    }
    Text(if (torchOn) "Flashlight ON" else "Tap to turn ON", style = MaterialTheme.typography.titleMedium)
}
