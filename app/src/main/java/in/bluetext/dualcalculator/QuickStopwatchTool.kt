package `in`.bluetext.dualcalculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun StopwatchTool() {
    var running by rememberSaveable { mutableStateOf(false) }
    var elapsedMs by rememberSaveable { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }

    LaunchedEffect(running) {
        while (running) {
            delay(50L)
            elapsedMs += 50L
        }
    }

    val secs = elapsedMs / 1000L
    val mins = secs / 60L
    val hrs = mins / 60L
    val tenths = (elapsedMs % 1000L) / 100L
    val formatted = String.format(Locale.US, "%02d:%02d:%02d.%d", hrs, mins % 60, secs % 60, tenths)

    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(
            text = formatted,
            fontFamily = FontFamily.Monospace,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(28.dp)
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { running = !running }, modifier = Modifier.weight(1f)) {
            Text(if (running) "Pause" else "Start")
        }
        OutlinedButton(onClick = { if (elapsedMs > 0L) laps.add(0, formatted) }, modifier = Modifier.weight(1f)) {
            Text("Lap")
        }
        OutlinedButton(
            onClick = { running = false; elapsedMs = 0L; laps.clear() },
            modifier = Modifier.weight(1f)
        ) {
            Text("Reset")
        }
    }

    if (laps.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        laps.forEachIndexed { idx, lap ->
            Text("Lap ${laps.size - idx}: $lap", fontFamily = FontFamily.Monospace)
        }
    }
}
