package `in`.bluetext.dualcalculator

import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

@Composable
internal fun TextToolsTool() {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    val words = remember(text) { text.trim().split(Regex("\\s+")).count { it.isNotEmpty() } }
    val lines = remember(text) { if (text.isEmpty()) 0 else text.lines().size }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Enter or paste text") },
        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp),
        shape = RoundedCornerShape(16.dp)
    )
    Text("${text.length} chars · $words words · $lines line(s)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton({ text = text.uppercase(Locale.US) }, Modifier.weight(1f)) { Text("UPPER") }
        OutlinedButton({ text = text.lowercase(Locale.US) }, Modifier.weight(1f)) { Text("lower") }
        OutlinedButton({ text = text.reversed() }, Modifier.weight(1f)) { Text("Reverse") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton({ text = text.lines().distinct().joinToString("\n") }, Modifier.weight(1f)) { Text("Dedup Lines") }
        OutlinedButton({ text = Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP) }, Modifier.weight(1f)) { Text("Base64 Enc") }
        OutlinedButton({
            runCatching { String(Base64.decode(text.trim(), Base64.DEFAULT), Charsets.UTF_8) }
                .onSuccess { text = it }
                .onFailure { Toast.makeText(context, "Invalid Base64", Toast.LENGTH_SHORT).show() }
        }, Modifier.weight(1f)) { Text("Base64 Dec") }
    }
    Button({ copyQuickToolText(context, "Text", text) }, Modifier.fillMaxWidth()) { Text("Copy Result") }
}

@Composable
internal fun PasswordUuidTool() {
    val context = LocalContext.current
    var length by rememberSaveable { mutableFloatStateOf(16f) }
    var useUpper by rememberSaveable { mutableStateOf(true) }
    var useDigits by rememberSaveable { mutableStateOf(true) }
    var useSymbols by rememberSaveable { mutableStateOf(true) }
    var output by rememberSaveable { mutableStateOf("") }

    fun generatePassword() {
        val pool = buildString {
            append("abcdefghijklmnopqrstuvwxyz")
            if (useUpper) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (useDigits) append("0123456789")
            if (useSymbols) append("!@#\$%^&*()-_=+[]{}")
        }
        val rng = SecureRandom()
        output = (1..length.toInt()).map { pool[rng.nextInt(pool.length)] }.joinToString("")
    }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(output.ifBlank { "Tap Generate" }, fontFamily = FontFamily.Monospace, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    Text("Length: ${length.toInt()}", style = MaterialTheme.typography.labelLarge)
    Slider(value = length, onValueChange = { length = it }, valueRange = 6f..40f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(useUpper, { useUpper = it }); Text("A–Z")
        Checkbox(useDigits, { useDigits = it }); Text("0–9")
        Checkbox(useSymbols, { useSymbols = it }); Text("!@#")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({ generatePassword() }, Modifier.weight(1f)) { Text("Password") }
        OutlinedButton({ output = UUID.randomUUID().toString() }, Modifier.weight(1f)) { Text("UUID") }
    }
    OutlinedButton({ if (output.isNotBlank()) copyQuickToolText(context, "Generated", output) }, Modifier.fillMaxWidth()) { Text("Copy") }
}

@Composable
internal fun RandomGenTool() {
    var minText by rememberSaveable { mutableStateOf("1") }
    var maxText by rememberSaveable { mutableStateOf("100") }
    var result by rememberSaveable { mutableStateOf("—") }
    val rng = remember { SecureRandom() }

    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Text(result, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth().padding(24.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(minText, { minText = it }, label = { Text("Min") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(maxText, { maxText = it }, label = { Text("Max") }, modifier = Modifier.weight(1f), singleLine = true)
    }
    Button({
        val lo = minText.toIntOrNull() ?: 1
        val hi = (maxText.toIntOrNull() ?: 100).coerceAtLeast(lo)
        result = (lo + rng.nextInt(hi - lo + 1)).toString()
    }, Modifier.fillMaxWidth()) { Text("Generate Number") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton({ result = "Dice: ${rng.nextInt(6) + 1}" }, Modifier.weight(1f)) { Text("Roll Dice") }
        OutlinedButton({ result = if (rng.nextBoolean()) "Heads" else "Tails" }, Modifier.weight(1f)) { Text("Flip Coin") }
    }
}
