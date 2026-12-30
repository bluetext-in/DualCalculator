package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.input.KeyboardType
import `in`.bluetext.dualcalculator.core.image.ImageMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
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

private enum class ImageFilter(val label: String) {
    NONE("None"),
    BW("B&W"),
    SEPIA("Sepia"),
    INVERT("Invert")
}

private fun decodeSampledWithExif(context: Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver
    // 1. Bounds pass (separate InputStream)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val sample = ImageMath.calculateInSampleSize(bounds.outWidth, bounds.outHeight, ImageMath.DEFAULT_MAX_DECODE_SIDE)

    // 2. EXIF orientation pass (separate InputStream)
    val exifOrientation = try {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    } catch (_: SecurityException) {
        ExifInterface.ORIENTATION_NORMAL
    }

    // 3. Decode pass (separate InputStream)
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return null

    val transform = ImageMath.orientationToTransform(exifOrientation)
    if (transform.isIdentity) return decoded

    val matrix = Matrix().apply {
        // Always ROTATE first, then FLIP (matches EXIF 5/7 spec)
        if (transform.degrees != 0f) {
            setRotate(transform.degrees)
        }
        if (transform.flipHorizontal || transform.flipVertical) {
            postScale(
                if (transform.flipHorizontal) -1f else 1f,
                if (transform.flipVertical) -1f else 1f
            )
        }
    }
    return try {
        val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (oriented !== decoded) decoded.recycle()
        oriented
    } catch (_: Exception) {
        decoded
    }
}

private fun applyFilter(src: Bitmap, filter: ImageFilter): Bitmap {
    if (filter == ImageFilter.NONE) return src
    val matrix = when (filter) {
        ImageFilter.BW -> ColorMatrix().apply { setSaturation(0f) }
        ImageFilter.SEPIA -> ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilter.INVERT -> ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ImageFilter.NONE -> return src
    }
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
}

@Composable
private fun ImageStudioTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var quality by remember { mutableFloatStateOf(80f) }
    var selectedFilter by remember { mutableStateOf(ImageFilter.NONE) }
    var format by remember { mutableStateOf("JPEG") }
    var widthText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }
    var keepAspect by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pick an image to compress, resize, rotate, filter, or convert.") }

    fun syncDimensions(bmp: Bitmap) {
        widthText = bmp.width.toString()
        heightText = bmp.height.toString()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            status = "Loading image…"
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching { decodeSampledWithExif(context, uri) }.getOrNull()
                }
                busy = false
                if (loaded != null) {
                    bitmap = loaded
                    syncDimensions(loaded)
                    status = "Loaded ${loaded.width}×${loaded.height}"
                } else {
                    status = "Could not load image."
                }
            }
        }
    }

    Button(onClick = { picker.launch("image/*") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }

    if (busy) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator()
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }

    bitmap?.let { bmp ->
        val rawWidth = widthText.toIntOrNull() ?: bmp.width
        val rawHeight = heightText.toIntOrNull() ?: bmp.height
        val out = ImageMath.clampOutputPixels(rawWidth, rawHeight)
        val outWidth = out.width
        val outHeight = out.height
        val wasLimited = outWidth != rawWidth || outHeight != rawHeight

        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(220.dp).padding(8.dp)
            )
        }
        Text(status, style = MaterialTheme.typography.bodySmall)

        Text(
            text = if (wasLimited) {
                "Resize (Limited to ${outWidth}×${outHeight} (40 MP max))"
            } else {
                "Resize (Output: ${outWidth}×${outHeight})"
            },
            style = MaterialTheme.typography.labelLarge
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = widthText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }
                    val parsed = digits.toIntOrNull()
                    if (parsed != null && keepAspect) {
                        val next = ImageMath.resizeForWidth(bmp.width, bmp.height, parsed, rawHeight, true)
                        widthText = next.width.toString()
                        heightText = next.height.toString()
                    } else {
                        widthText = digits
                    }
                },
                label = { Text("Width") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }
                    val parsed = digits.toIntOrNull()
                    if (parsed != null && keepAspect) {
                        val next = ImageMath.resizeForHeight(bmp.width, bmp.height, rawWidth, parsed, true)
                        widthText = next.width.toString()
                        heightText = next.height.toString()
                    } else {
                        heightText = digits
                    }
                },
                label = { Text("Height") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = keepAspect, onCheckedChange = { keepAspect = it })
            Text("Keep aspect ratio", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(25, 50, 75).forEach { pct ->
                OutlinedButton(
                    onClick = {
                        val next = ImageMath.resizeByPercent(bmp.width, bmp.height, pct)
                        widthText = next.width.toString()
                        heightText = next.height.toString()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("$pct%") }
            }
        }

        Text("Quality: ${quality.toInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f)

        Text("Format", style = MaterialTheme.typography.labelLarge)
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

        Text("Filter", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            ImageFilter.entries.forEach { f ->
                val selected = selectedFilter == f
                if (selected) {
                    Button(onClick = { selectedFilter = f }, modifier = Modifier.weight(1f)) { Text(f.label, maxLines = 1) }
                } else {
                    OutlinedButton(onClick = { selectedFilter = f }, modifier = Modifier.weight(1f)) { Text(f.label, maxLines = 1) }
                }
            }
        }

        OutlinedButton(
            onClick = {
                busy = true
                status = "Rotating…"
                scope.launch {
                    val prev = bmp
                    val result = withContext(Dispatchers.IO) {
                        try {
                            val m = Matrix().apply { postRotate(90f) }
                            val rotated = Bitmap.createBitmap(prev, 0, 0, prev.width, prev.height, m, true)
                            Result.success(rotated)
                        } catch (_: OutOfMemoryError) {
                            Result.failure<Bitmap>(IllegalStateException("Image too large for this device"))
                        } catch (e: Exception) {
                            Result.failure<Bitmap>(e)
                        }
                    }
                    busy = false
                    result.onSuccess { rotated ->
                        bitmap = rotated
                        syncDimensions(rotated)
                        status = "Rotated to ${rotated.width}×${rotated.height}"
                    }.onFailure { err ->
                        status = err.message ?: "Rotate failed"
                        Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Rotate 90°") }

        Button(
            onClick = {
                busy = true
                status = "Saving ${outWidth}×${outHeight} $format…"
                val snapFilter = selectedFilter
                val snapQuality = quality.toInt()
                val snapFormat = format
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        var scaled: Bitmap? = null
                        var filtered: Bitmap? = null
                        try {
                            val srcScaled = if (bmp.width != outWidth || bmp.height != outHeight) {
                                Bitmap.createScaledBitmap(bmp, outWidth, outHeight, true).also { scaled = it }
                            } else bmp
                            val outBmp = applyFilter(srcScaled, snapFilter).also {
                                if (it !== srcScaled) filtered = it
                            }

                            val ext = snapFormat.lowercase(Locale.US)
                            val mime = when (snapFormat) {
                                "PNG" -> "image/png"
                                "WEBP" -> "image/webp"
                                else -> "image/jpeg"
                            }
                            val compressFmt = when (snapFormat) {
                                "PNG" -> Bitmap.CompressFormat.PNG
                                "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Bitmap.CompressFormat.WEBP_LOSSY
                                } else {
                                    @Suppress("DEPRECATION")
                                    Bitmap.CompressFormat.WEBP
                                }
                                else -> Bitmap.CompressFormat.JPEG
                            }
                            val fileName = "img_${System.currentTimeMillis()}.$ext"

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val values = ContentValues().apply {
                                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/DualCalculator")
                                    put(MediaStore.Images.Media.IS_PENDING, 1)
                                }
                                val resolver = context.contentResolver
                                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                    ?: return@withContext Result.failure<String>(IOException("MediaStore insert failed"))
                                resolver.openOutputStream(uri)?.use { out ->
                                    if (!outBmp.compress(compressFmt, snapQuality, out)) {
                                        throw IOException("Bitmap compress failed")
                                    }
                                } ?: throw IOException("Output stream null")
                                values.clear()
                                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                                resolver.update(uri, values, null, null)
                                Result.success("Saved: $fileName (${outBmp.width}×${outBmp.height})")
                            } else {
                                // Pre-API 29 fallback: direct file write to public Pictures/DualCalculator
                                val outDir = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                                    "DualCalculator"
                                ).apply { mkdirs() }
                                val outFile = File(outDir, fileName)
                                FileOutputStream(outFile).use { out ->
                                    if (!outBmp.compress(compressFmt, snapQuality, out)) {
                                        throw IOException("Bitmap compress failed")
                                    }
                                }
                                Result.success("Saved: ${outFile.name} (${outFile.length() / 1024} KB)")
                            }
                        } catch (_: OutOfMemoryError) {
                            Result.failure<String>(IllegalStateException("Image too large for this device"))
                        } catch (e: Exception) {
                            Result.failure<String>(e)
                        } finally {
                            if (filtered != null && filtered !== bmp) filtered?.recycle()
                            if (scaled != null && scaled !== bmp && scaled !== filtered) scaled?.recycle()
                        }
                    }
                    busy = false
                    result.onSuccess { msg ->
                        status = msg
                        Toast.makeText(context, "Saved to Pictures/DualCalculator", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        status = "Save failed: ${err.message ?: "error"}"
                        Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Saving…" else "Save Converted Image")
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
