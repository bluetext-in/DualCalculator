package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

class QuickToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "text_tools"
        setContent {
            DualCalcTheme {
                QuickToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_tool_id"
    }
}

@Composable
private fun QuickToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "img_compress" -> "Image Studio"
        "img_to_pdf" -> "Images to PDF"
        "text_tools" -> "Text Tools"
        "pass_gen" -> "Password & UUID"
        "random_gen" -> "Random Generator"
        "stopwatch" -> "Stopwatch"
        else -> "Quick Tool"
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (toolId) {
                    "img_compress" -> ImageStudioTool()
                    "img_to_pdf" -> ImagesToPdfTool()
                    "pass_gen" -> PasswordUuidTool()
                    "random_gen" -> RandomGenTool()
                    "stopwatch" -> StopwatchTool()
                    else -> TextToolsTool()
                }
            }
        }
    }
}

@Composable
private fun ImageStudioTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var quality by remember { mutableFloatStateOf(80f) }
    var grayscale by remember { mutableStateOf(false) }
    var format by remember { mutableStateOf("JPEG") }
    var status by remember { mutableStateOf("Pick an image to resize, rotate, filter, or convert.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let {
                bitmap = it
                status = "Loaded ${it.width}×${it.height}"
            }
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }

    bitmap?.let { bmp ->
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(220.dp).padding(8.dp)
            )
        }
        Text(status, style = MaterialTheme.typography.bodySmall)

        Text("Quality: ${quality.toInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("JPEG", "PNG", "WEBP").forEach { fmt ->
                val selected = format == fmt
                if (selected) {
                    Button(onClick = { format = fmt }, modifier = Modifier.weight(1f)) { Text(fmt) }
                } else {
                    OutlinedButton(onClick = { format = fmt }, modifier = Modifier.weight(1f)) { Text(fmt) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val m = Matrix().apply { postRotate(90f) }
                    bitmap = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Rotate 90°") }
            OutlinedButton(
                onClick = { grayscale = !grayscale },
                modifier = Modifier.weight(1f)
            ) { Text(if (grayscale) "B&W: ON" else "B&W: OFF") }
        }

        Button(
            onClick = {
                val outBmp = if (grayscale) {
                    val g = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(g)
                    val paint = Paint().apply {
                        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                    }
                    canvas.drawBitmap(bmp, 0f, 0f, paint)
                    g
                } else bmp
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "DualCalculator"
                ).apply { mkdirs() }
                val ext = format.lowercase(Locale.US)
                val outFile = File(outDir, "img_${System.currentTimeMillis()}.$ext")
                val compressFmt = when (format) {
                    "PNG" -> Bitmap.CompressFormat.PNG
                    "WEBP" -> if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    else -> Bitmap.CompressFormat.JPEG
                }
                runCatching {
                    FileOutputStream(outFile).use { outBmp.compress(compressFmt, quality.toInt(), it) }
                }.onSuccess {
                    status = "Saved: ${outFile.name} (${outFile.length() / 1024} KB)"
                    Toast.makeText(context, "Saved to Pictures/DualCalculator", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Converted Image")
        }
    }
}

@Composable
private fun ImagesToPdfTool() {
    val context = LocalContext.current
    val uris = remember { mutableStateListOf<Uri>() }
    var status by remember { mutableStateOf("Select 1 or more images to merge into a PDF.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { selected ->
        uris.clear()
        uris.addAll(selected)
        status = if (uris.isEmpty()) "No images selected" else "${uris.size} image(s) ready"
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Images")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.isNotEmpty()) {
        Button(
            onClick = {
                val doc = PdfDocument()
                var pageIndex = 1
                runCatching {
                    for (uri in uris) {
                        val bmp = context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        } ?: continue
                        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pageIndex++).create()
                        val page = doc.startPage(pageInfo)
                        page.canvas.drawBitmap(bmp, 0f, 0f, null)
                        doc.finishPage(page)
                    }
                    val outDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "DualCalculator"
                    ).apply { mkdirs() }
                    val outFile = File(outDir, "merged_${System.currentTimeMillis()}.pdf")
                    FileOutputStream(outFile).use { doc.writeTo(it) }
                    status = "Saved PDF: ${outFile.name} (${outFile.length() / 1024} KB)"
                    Toast.makeText(context, "PDF saved to Downloads/DualCalculator", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "PDF export failed", Toast.LENGTH_SHORT).show()
                }
                doc.close()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create PDF (${uris.size} pages)")
        }
    }
}

@Composable
private fun TextToolsTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val words = remember(text) { text.trim().split(Regex("\\s+")).count { it.isNotEmpty() } }
    val lines = remember(text) { if (text.isEmpty()) 0 else text.lines().size }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Enter or paste text") },
        modifier = Modifier.fillMaxWidth().height(160.dp),
        shape = RoundedCornerShape(16.dp)
    )
    Text(
        text = "${text.length} chars · $words words · $lines line(s)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { text = text.uppercase(Locale.US) }, modifier = Modifier.weight(1f)) { Text("UPPER") }
        OutlinedButton(onClick = { text = text.lowercase(Locale.US) }, modifier = Modifier.weight(1f)) { Text("lower") }
        OutlinedButton(onClick = { text = text.reversed() }, modifier = Modifier.weight(1f)) { Text("Reverse") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { text = text.lines().distinct().joinToString("\n") },
            modifier = Modifier.weight(1f)
        ) { Text("Dedup Lines") }
        OutlinedButton(
            onClick = {
                text = Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            },
            modifier = Modifier.weight(1f)
        ) { Text("Base64 Enc") }
        OutlinedButton(
            onClick = {
                runCatching { String(Base64.decode(text.trim(), Base64.DEFAULT), Charsets.UTF_8) }
                    .onSuccess { text = it }
                    .onFailure { Toast.makeText(context, "Invalid Base64", Toast.LENGTH_SHORT).show() }
            },
            modifier = Modifier.weight(1f)
        ) { Text("Base64 Dec") }
    }
    Button(onClick = { copyToClipboard(context, "Text", text) }, modifier = Modifier.fillMaxWidth()) {
        Text("Copy Result")
    }
}

@Composable
private fun PasswordUuidTool() {
    val context = LocalContext.current
    var length by remember { mutableFloatStateOf(16f) }
    var useUpper by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var output by remember { mutableStateOf("") }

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
        Text(
            text = output.ifBlank { "Tap Generate" },
            fontFamily = FontFamily.Monospace,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
    }

    Text("Length: ${length.toInt()}", style = MaterialTheme.typography.labelLarge)
    Slider(value = length, onValueChange = { length = it }, valueRange = 6f..40f)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = useUpper, onCheckedChange = { useUpper = it })
        Text("A–Z")
        Checkbox(checked = useDigits, onCheckedChange = { useDigits = it })
        Text("0–9")
        Checkbox(checked = useSymbols, onCheckedChange = { useSymbols = it })
        Text("!@#")
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { generatePassword() }, modifier = Modifier.weight(1f)) { Text("Password") }
        OutlinedButton(onClick = { output = UUID.randomUUID().toString() }, modifier = Modifier.weight(1f)) { Text("UUID") }
    }
    OutlinedButton(
        onClick = { if (output.isNotBlank()) copyToClipboard(context, "Generated", output) },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Copy") }
}

@Composable
private fun RandomGenTool() {
    var minText by remember { mutableStateOf("1") }
    var maxText by remember { mutableStateOf("100") }
    var result by remember { mutableStateOf("—") }
    val rng = remember { SecureRandom() }

    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = result,
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth().padding(24.dp)
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = minText, onValueChange = { minText = it }, label = { Text("Min") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = maxText, onValueChange = { maxText = it }, label = { Text("Max") }, modifier = Modifier.weight(1f), singleLine = true)
    }

    Button(
        onClick = {
            val lo = minText.toIntOrNull() ?: 1
            val hi = (maxText.toIntOrNull() ?: 100).coerceAtLeast(lo)
            result = (lo + rng.nextInt(hi - lo + 1)).toString()
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Generate Number") }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { result = "Dice: ${rng.nextInt(6) + 1}" }, modifier = Modifier.weight(1f)) { Text("Roll Dice") }
        OutlinedButton(onClick = { result = if (rng.nextBoolean()) "Heads" else "Tails" }, modifier = Modifier.weight(1f)) { Text("Flip Coin") }
    }
}

@Composable
private fun StopwatchTool() {
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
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
        OutlinedButton(
            onClick = { if (elapsedMs > 0L) laps.add(0, formatted) },
            modifier = Modifier.weight(1f)
        ) { Text("Lap") }
        OutlinedButton(
            onClick = {
                running = false
                elapsedMs = 0L
                laps.clear()
            },
            modifier = Modifier.weight(1f)
        ) { Text("Reset") }
    }

    if (laps.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        laps.forEachIndexed { idx, lap ->
            Text("Lap ${laps.size - idx}: $lap", fontFamily = FontFamily.Monospace)
        }
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
