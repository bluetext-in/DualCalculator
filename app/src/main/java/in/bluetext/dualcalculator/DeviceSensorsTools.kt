package `in`.bluetext.dualcalculator

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.sqrt

@Composable
internal fun CompassTool() {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var azimuth by remember { mutableFloatStateOf(0f) }
    val accel = remember { FloatArray(3) }
    val mag = remember { FloatArray(3) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val aSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (aSensor == null || mSensor == null) { hasSensor = false; onDispose { } }
        else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) System.arraycopy(event.values, 0, accel, 0, 3)
                    if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) System.arraycopy(event.values, 0, mag, 0, 3)
                    val r = FloatArray(9); val orient = FloatArray(3)
                    if (SensorManager.getRotationMatrix(r, null, accel, mag)) {
                        SensorManager.getOrientation(r, orient)
                        azimuth = ((Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0).toFloat()
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, aSensor, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, mSensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    if (!hasSensor) { Text("Magnetometer not available on this device."); return }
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
internal fun BubbleLevelTool() {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var roll by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null) { hasSensor = false; onDispose { } }
        else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]; val y = event.values[1]; val z = event.values[2]
                    roll = Math.toDegrees(atan2(x.toDouble(), sqrt((y * y + z * z).toDouble()))).toFloat()
                    pitch = Math.toDegrees(atan2(y.toDouble(), sqrt((x * x + z * z).toDouble()))).toFloat()
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    if (!hasSensor) { Text("Accelerometer not available on this device."); return }
    val bubbleColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier = Modifier.size(220.dp)) {
        drawCircle(color = bgColor)
        val cx = size.width / 2f; val cy = size.height / 2f; val maxShift = size.width * 0.35f
        drawCircle(color = bubbleColor, radius = 26.dp.toPx(), center = Offset(cx + (roll / 45f).coerceIn(-1f, 1f) * maxShift, cy - (pitch / 45f).coerceIn(-1f, 1f) * maxShift))
    }
    Text(String.format(Locale.US, "X: %.1f°   Y: %.1f°", roll, pitch), fontFamily = FontFamily.Monospace, fontSize = 18.sp)
}

@Composable
internal fun SensorDashboardTool() {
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
