package `in`.bluetext.dualcalculator

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.sqrt

class DeviceToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "dev_ruler"
        setContent {
            DualCalcTheme {
                DeviceToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_device_tool_id"
    }
}

@Composable
private fun DeviceToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "dev_compass" -> "Compass"
        "dev_level" -> "Bubble Level"
        "dev_sensors" -> "Sensor Dashboard"
        "dev_timer" -> "Timer"
        "dev_flash" -> "Flashlight"
        else -> "Ruler"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onBackground
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (toolId) {
                    "dev_compass" -> CompassTool()
                    "dev_level" -> BubbleLevelTool()
                    "dev_sensors" -> SensorDashboardTool()
                    "dev_timer" -> CountdownTimerTool()
                    "dev_flash" -> FlashlightTool()
                    else -> RulerTool()
                }
            }
        }
    }
}

@Composable
private fun CompassTool() {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var azimuth by remember { mutableFloatStateOf(0f) }
    val accel = remember { FloatArray(3) }
    val mag = remember { FloatArray(3) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val aSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (aSensor == null || mSensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) System.arraycopy(event.values, 0, accel, 0, 3)
                    if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) System.arraycopy(event.values, 0, mag, 0, 3)
                    val r = FloatArray(9)
                    val orient = FloatArray(3)
                    if (SensorManager.getRotationMatrix(r, null, accel, mag)) {
                        SensorManager.getOrientation(r, orient)
                        val deg = ((Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0).toFloat()
                        azimuth = deg
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, aSensor, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, mSensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    if (!hasSensor) {
        Text("Magnetometer not available on this device.")
        return
    }

    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val cardinal = dirs[(((azimuth + 22.5f) / 45f).toInt()) % 8]
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(modifier = Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(cardinal, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(String.format(Locale.US, "%.0f°", azimuth), fontSize = 24.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun BubbleLevelTool() {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var roll by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    roll = Math.toDegrees(atan2(x.toDouble(), sqrt((y * y + z * z).toDouble()))).toFloat()
                    pitch = Math.toDegrees(atan2(y.toDouble(), sqrt((x * x + z * z).toDouble()))).toFloat()
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    if (!hasSensor) {
        Text("Accelerometer not available on this device.")
        return
    }

    val bubbleColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier = Modifier.size(220.dp)) {
        drawCircle(color = bgColor)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxShift = size.width * 0.35f
        val bx = cx + (roll / 45f).coerceIn(-1f, 1f) * maxShift
        val by = cy - (pitch / 45f).coerceIn(-1f, 1f) * maxShift
        drawCircle(color = bubbleColor, radius = 26.dp.toPx(), center = Offset(bx, by))
    }
    Text(String.format(Locale.US, "X: %.1f°   Y: %.1f°", roll, pitch), fontFamily = FontFamily.Monospace, fontSize = 18.sp)
}

@Composable
private fun RulerTool() {
    val context = LocalContext.current
    var useInches by remember { mutableStateOf(false) }
    val dm = context.resources.displayMetrics
    val pxPerUnit = if (useInches) dm.ydpi else (dm.ydpi / 2.54f)
    val lineColor = MaterialTheme.colorScheme.onBackground

    OutlinedButton(onClick = { useInches = !useInches }) {
        Text(if (useInches) "Switch to cm" else "Switch to inches")
    }
    Text(if (useInches) "Inches (calibrated to screen DPI)" else "Centimeters (calibrated to screen DPI)")

    Canvas(modifier = Modifier.fillMaxWidth().height(420.dp)) {
        val totalUnits = (size.height / pxPerUnit).toInt()
        for (i in 0..totalUnits) {
            val y = i * pxPerUnit
            drawLine(color = lineColor, start = Offset(0f, y), end = Offset(110f, y), strokeWidth = 4f)
            val halfY = y + pxPerUnit / 2f
            if (halfY <= size.height) {
                drawLine(color = lineColor, start = Offset(0f, halfY), end = Offset(60f, halfY), strokeWidth = 2f)
            }
        }
    }
}

@Composable
private fun SensorDashboardTool() {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensors = remember { sm.getSensorList(Sensor.TYPE_ALL) }

    Text("${sensors.size} sensors detected", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
    sensors.forEach { s ->
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(s.name, fontWeight = FontWeight.SemiBold)
                Text("${s.vendor} · ${s.power} mA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CountdownTimerTool() {
    val context = LocalContext.current
    var remainingMs by remember { mutableLongStateOf(60_000L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingMs > 0L) {
            delay(1000L)
            remainingMs = (remainingMs - 1000L).coerceAtLeast(0L)
            if (remainingMs == 0L) {
                running = false
                Toast.makeText(context, "Timer finished!", Toast.LENGTH_LONG).show()
            }
        }
    }

    val secs = remainingMs / 1000L
    val mins = secs / 60L
    val display = String.format(Locale.US, "%02d:%02d", mins, secs % 60)

    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(display, fontFamily = FontFamily.Monospace, fontSize = 48.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(32.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { running = false; remainingMs = 60_000L }, modifier = Modifier.weight(1f)) { Text("1 min") }
        OutlinedButton(onClick = { running = false; remainingMs = 300_000L }, modifier = Modifier.weight(1f)) { Text("5 min") }
        OutlinedButton(onClick = { running = false; remainingMs = 600_000L }, modifier = Modifier.weight(1f)) { Text("10 min") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { if (remainingMs > 0L) running = !running }, modifier = Modifier.weight(1f)) {
            Text(if (running) "Pause" else "Start")
        }
        OutlinedButton(onClick = { running = false; remainingMs = 60_000L }, modifier = Modifier.weight(1f)) {
            Text("Reset")
        }
    }
}

@Composable
private fun FlashlightTool() {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.firstOrNull {
                    cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
                if (id != null) cm.setTorchMode(id, false)
            }
        }
    }

    Button(
        onClick = {
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.firstOrNull {
                    cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                } ?: error("No flash")
                torchOn = !torchOn
                cm.setTorchMode(id, torchOn)
            }.onFailure {
                torchOn = false
                Toast.makeText(context, "Flashlight not available on this device", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = Modifier.size(160.dp),
        shape = RoundedCornerShape(80.dp)
    ) {
        Icon(
            imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            contentDescription = "Toggle flashlight",
            modifier = Modifier.size(64.dp),
            tint = Color.White
        )
    }
    Text(if (torchOn) "Flashlight ON" else "Tap to turn ON", style = MaterialTheme.typography.titleMedium)
}
