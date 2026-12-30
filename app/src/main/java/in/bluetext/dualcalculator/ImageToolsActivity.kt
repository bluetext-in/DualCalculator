package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class ImageToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val toolId = intent.getStringExtra(EXTRA_TOOL_ID) ?: "img_watermark"
        setContent {
            DualCalcTheme {
                ImageToolScreen(toolId = toolId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TOOL_ID = "extra_image_tool_id"
    }
}

@Composable
private fun ImageToolScreen(toolId: String, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val title = when (toolId) {
        "img_watermark" -> "Watermark"
        "img_exif" -> "EXIF Viewer & Strip"
        "img_color" -> "Color Picker"
        "img_base64" -> "Image ↔ Base64"
        "img_split" -> "Split Image"
        "img_palette" -> "Palette Extractor"
        "img_compare" -> "Compare Images"
        "img_stitch" -> "Collage & Stitch"
        "img_draw" -> "Draw & Markup"
        "img_crop" -> "Crop Image"
        else -> "Image Tool"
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
                    "img_exif" -> ExifTool()
                    "img_color" -> ColorPickerTool()
                    "img_base64" -> ImageBase64Tool()
                    "img_split" -> SplitImageTool()
                    "img_palette" -> PaletteTool()
                    "img_compare" -> CompareImagesTool()
                    "img_stitch" -> StitchImagesTool()
                    "img_draw" -> DrawMarkupTool()
                    "img_crop" -> CropImageTool()
                    else -> WatermarkTool()
                }
            }
        }
    }
}

@Composable
private fun WatermarkTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var text by remember { mutableStateOf("DualCalculator") }
    var textSize by remember { mutableFloatStateOf(48f) }
    var opacity by remember { mutableFloatStateOf(0.65f) }
    var position by remember { mutableStateOf("bottom_right") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            bitmap = decodeBitmapFromUri(context, uri)
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }

    bitmap?.let { bmp ->
        val preview = remember(bmp, text, textSize, opacity, position) {
            applyWatermark(bmp, text, textSize, opacity, position)
        }
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "Watermark preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(240.dp).padding(8.dp)
            )
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Watermark text") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Size: ${textSize.toInt()} px", style = MaterialTheme.typography.labelLarge)
        Slider(value = textSize, onValueChange = { textSize = it }, valueRange = 18f..120f)
        Text("Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.1f..1f)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("bottom_right" to "Bottom", "center" to "Center", "top_left" to "Top").forEach { (key, label) ->
                if (position == key) {
                    Button(onClick = { position = key }, modifier = Modifier.weight(1f)) { Text(label) }
                } else {
                    OutlinedButton(onClick = { position = key }, modifier = Modifier.weight(1f)) { Text(label) }
                }
            }
        }
        Button(
            onClick = { saveBitmapToPictures(context, preview, "wm") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save Watermarked Image") }
    }
}

private fun applyWatermark(src: Bitmap, text: String, textSize: Float, opacity: Float, position: String): Bitmap {
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = (opacity * 255).toInt().coerceIn(20, 255)
        this.textSize = textSize
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }
    val w = paint.measureText(text)
    val margin = 24f
    val (x, y) = when (position) {
        "center" -> (out.width - w) / 2f to out.height / 2f
        "top_left" -> margin to (margin + textSize)
        else -> (out.width - w - margin).coerceAtLeast(margin) to (out.height - margin)
    }
    canvas.drawText(text, x, y, paint)
    return out
}

@Composable
private fun ExifTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var infoText by remember { mutableStateOf("Pick an image to inspect EXIF metadata or save a clean copy without metadata.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            bitmap = decodeBitmapFromUri(context, uri)
            val lines = mutableListOf<String>()
            bitmap?.let { lines.add("Dimensions: ${it.width} × ${it.height}") }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    fun add(label: String, tag: String) {
                        val v = exif.getAttribute(tag)
                        if (!v.isNullOrBlank()) lines.add("$label: $v")
                    }
                    add("Make", ExifInterface.TAG_MAKE)
                    add("Model", ExifInterface.TAG_MODEL)
                    add("Date", ExifInterface.TAG_DATETIME)
                    add("Orientation", ExifInterface.TAG_ORIENTATION)
                    add("Aperture", ExifInterface.TAG_F_NUMBER)
                    add("ISO", ExifInterface.TAG_ISO_SPEED_RATINGS)
                    add("GPS Lat", ExifInterface.TAG_GPS_LATITUDE)
                    add("GPS Lon", ExifInterface.TAG_GPS_LONGITUDE)
                }
            }
            infoText = if (lines.size <= 1) lines.joinToString("\n") + "\nNo extra EXIF tags found." else lines.joinToString("\n")
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Text(
            text = infoText,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
    }
    bitmap?.let { bmp ->
        Button(
            onClick = { saveBitmapToPictures(context, bmp, "clean") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Strip EXIF & Save Clean Copy") }
    }
}

@Composable
private fun ColorPickerTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedColor by remember { mutableIntStateOf(Color.DKGRAY) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            bitmap = decodeBitmapFromUri(context, uri)
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }

    val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and pickedColor)
    val r = Color.red(pickedColor)
    val g = Color.green(pickedColor)
    val b = Color.blue(pickedColor)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(androidx.compose.ui.graphics.Color(pickedColor), RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(hex, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            Text("RGB($r, $g, $b)", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(onClick = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Hex", hex))
            Toast.makeText(context, "Copied $hex", Toast.LENGTH_SHORT).show()
        }) { Text("Copy") }
    }

    bitmap?.let { bmp ->
        Text("Tap anywhere on the image to pick a color:", style = MaterialTheme.typography.labelMedium)
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Color picker image",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .pointerInput(bmp) {
                    detectTapGestures { offset ->
                        val px = ((offset.x / size.width) * bmp.width).toInt().coerceIn(0, bmp.width - 1)
                        val py = ((offset.y / size.height) * bmp.height).toInt().coerceIn(0, bmp.height - 1)
                        pickedColor = bmp.getPixel(px, py)
                    }
                }
        )
    }
}

@Composable
private fun ImageBase64Tool() {
    val context = LocalContext.current
    var base64Text by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            decodeBitmapFromUri(context, uri)?.let { bmp ->
                preview = bmp
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                base64Text = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            }
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image → Base64")
    }
    OutlinedTextField(
        value = base64Text,
        onValueChange = { base64Text = it },
        label = { Text("Base64 string") },
        modifier = Modifier.fillMaxWidth().height(150.dp)
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Base64", base64Text))
            Toast.makeText(context, "Copied Base64", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.weight(1f)) { Text("Copy") }
        Button(onClick = {
            runCatching {
                val bytes = Base64.decode(base64Text.trim(), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()?.let {
                preview = it
            } ?: Toast.makeText(context, "Invalid Base64 image", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.weight(1f)) { Text("Decode Preview") }
    }
    preview?.let { bmp ->
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(200.dp)
        )
    }
}

@Composable
private fun SplitImageTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var grid by remember { mutableIntStateOf(2) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) bitmap = decodeBitmapFromUri(context, uri)
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(2, 3).forEach { n ->
            if (grid == n) {
                Button(onClick = { grid = n }, modifier = Modifier.weight(1f)) { Text("${n}×${n} Grid") }
            } else {
                OutlinedButton(onClick = { grid = n }, modifier = Modifier.weight(1f)) { Text("${n}×${n} Grid") }
            }
        }
    }
    bitmap?.let { bmp ->
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(220.dp)
        )
        Button(
            onClick = {
                val tw = bmp.width / grid
                val th = bmp.height / grid
                var saved = 0
                for (r in 0 until grid) {
                    for (c in 0 until grid) {
                        val tile = Bitmap.createBitmap(bmp, c * tw, r * th, tw, th)
                        saveBitmapToPictures(context, tile, "tile_${r + 1}_${c + 1}", silent = true)
                        saved++
                    }
                }
                Toast.makeText(context, "Saved $saved tiles to Pictures/DualCalculator", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Split & Save ${grid * grid} Tiles") }
    }
}

@Composable
private fun PaletteTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var colors by remember { mutableStateOf<List<Int>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            decodeBitmapFromUri(context, uri)?.let { bmp ->
                bitmap = bmp
                val scaled = Bitmap.createScaledBitmap(bmp, 64, 64, true)
                val buckets = mutableMapOf<Int, Int>()
                for (y in 0 until scaled.height) {
                    for (x in 0 until scaled.width) {
                        val p = scaled.getPixel(x, y)
                        val r = (Color.red(p) / 32) * 32
                        val g = (Color.green(p) / 32) * 32
                        val b = (Color.blue(p) / 32) * 32
                        val key = Color.rgb(r, g, b)
                        buckets[key] = (buckets[key] ?: 0) + 1
                    }
                }
                colors = buckets.entries.sortedByDescending { it.value }.take(8).map { it.key }
            }
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Image")
    }
    bitmap?.let {
        Image(bitmap = it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(180.dp))
    }
    colors.forEach { c ->
        val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and c)
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(36.dp).background(androidx.compose.ui.graphics.Color(c), RoundedCornerShape(8.dp)))
                Text(hex, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Hex", hex))
                    Toast.makeText(context, "Copied $hex", Toast.LENGTH_SHORT).show()
                }) { Text("Copy") }
            }
        }
    }
}

@Composable
private fun CompareImagesTool() {
    val context = LocalContext.current
    var imgA by remember { mutableStateOf<Bitmap?>(null) }
    var imgB by remember { mutableStateOf<Bitmap?>(null) }

    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imgA = decodeBitmapFromUri(context, uri)
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imgB = decodeBitmapFromUri(context, uri)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { pickA.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Image A") }
        Button(onClick = { pickB.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Image B") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.weight(1f).height(260.dp)) {
            imgA?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "A", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp)) }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.weight(1f).height(260.dp)) {
            imgB?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "B", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp)) }
        }
    }
}

@Composable
private fun StitchImagesTool() {
    val context = LocalContext.current
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("Pick 2 or more images to stitch vertically.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { selected ->
        uris = selected
        status = if (selected.isEmpty()) "No images selected" else "${selected.size} image(s) ready"
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Pick Images")
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)

    if (uris.size >= 2) {
        Button(
            onClick = {
                val bitmaps = uris.mapNotNull { decodeBitmapFromUri(context, it) }
                if (bitmaps.size >= 2) {
                    val width = bitmaps.maxOf { it.width }
                    val totalH = bitmaps.sumOf { it.height }
                    val out = Bitmap.createBitmap(width, totalH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(out)
                    var y = 0f
                    bitmaps.forEach { b ->
                        canvas.drawBitmap(b, ((width - b.width) / 2f), y, null)
                        y += b.height
                    }
                    saveBitmapToPictures(context, out, "collage")
                    status = "Saved collage (${width}×${totalH})"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Stitch & Save (${uris.size} images)") }
    }
}

@Composable
private fun CropImageTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var aspect by remember { mutableStateOf("1:1") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) bitmap = decodeBitmapFromUri(context, uri)
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("1:1", "4:3", "16:9").forEach { a ->
            if (aspect == a) Button(onClick = { aspect = a }, modifier = Modifier.weight(1f)) { Text(a) }
            else OutlinedButton(onClick = { aspect = a }, modifier = Modifier.weight(1f)) { Text(a) }
        }
    }
    bitmap?.let { bmp ->
        val (rw, rh) = when (aspect) {
            "4:3" -> 4f to 3f
            "16:9" -> 16f to 9f
            else -> 1f to 1f
        }
        val targetRatio = rw / rh
        val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val cropW = if (srcRatio > targetRatio) (bmp.height * targetRatio).toInt() else bmp.width
        val cropH = if (srcRatio > targetRatio) bmp.height else (bmp.width / targetRatio).toInt()
        val x = ((bmp.width - cropW) / 2).coerceAtLeast(0)
        val y = ((bmp.height - cropH) / 2).coerceAtLeast(0)
        val cropped = remember(bmp, aspect) { Bitmap.createBitmap(bmp, x, y, cropW, cropH) }

        Image(bitmap = cropped.asImageBitmap(), contentDescription = "Crop preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(240.dp))
        Button(onClick = { saveBitmapToPictures(context, cropped, "crop") }, modifier = Modifier.fillMaxWidth()) {
            Text("Save Cropped (${cropW}×${cropH})")
        }
    }
}

@Composable
private fun DrawMarkupTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var strokes by remember { mutableStateOf<List<List<androidx.compose.ui.geometry.Offset>>>(emptyList()) }
    var status by remember { mutableStateOf("Pick an image and draw on it.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            bitmap = decodeBitmapFromUri(context, uri)
            strokes = emptyList()
            status = "Drag on the image to draw."
        }
    }

    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    Text(status, style = MaterialTheme.typography.bodySmall)

    bitmap?.let { bmp ->
        Box(modifier = Modifier.fillMaxWidth().height(300.dp).background(androidx.compose.ui.graphics.Color.Black)) {
            Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start -> strokes = strokes + listOf(listOf(start)) },
                            onDrag = { change, _ ->
                                change.consume()
                                val last = strokes.lastOrNull() ?: return@detectDragGestures
                                strokes = strokes.dropLast(1) + listOf(last + change.position)
                            }
                        )
                    }
            ) {
                strokes.forEach { pts ->
                    for (i in 0 until pts.size - 1) {
                        drawLine(
                            color = androidx.compose.ui.graphics.Color.Red,
                            start = pts[i],
                            end = pts[i + 1],
                            strokeWidth = 8f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { strokes = emptyList() }, modifier = Modifier.weight(1f)) { Text("Clear") }
            Button(onClick = {
                val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
                val c = Canvas(out)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.RED
                    strokeWidth = 10f
                    strokeCap = Paint.Cap.ROUND
                }
                strokes.forEach { pts ->
                    for (i in 0 until pts.size - 1) {
                        c.drawLine(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, paint)
                    }
                }
                saveBitmapToPictures(context, out, "markup")
                status = "Saved marked-up image!"
            }, modifier = Modifier.weight(1f)) { Text("Save") }
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

private fun saveBitmapToPictures(context: Context, bmp: Bitmap, prefix: String, silent: Boolean = false) {
    val outDir = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
        "DualCalculator"
    ).apply { mkdirs() }
    val outFile = File(outDir, "${prefix}_${System.currentTimeMillis()}.jpg")
    runCatching {
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }.onSuccess {
        if (!silent) Toast.makeText(context, "Saved: ${outFile.name}", Toast.LENGTH_SHORT).show()
    }.onFailure {
        if (!silent) Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show()
    }
}
