package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream
import java.util.Locale

@Composable
internal fun ColorPickerTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedColor by rememberSaveable { mutableIntStateOf(Color.DKGRAY) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) bitmap = decodeBitmapFromUri(context, uri)
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and pickedColor)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(48.dp).background(androidx.compose.ui.graphics.Color(pickedColor), RoundedCornerShape(12.dp)))
        Column(modifier = Modifier.weight(1f)) {
            Text(hex, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            Text("RGB(${Color.red(pickedColor)}, ${Color.green(pickedColor)}, ${Color.blue(pickedColor)})", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(onClick = {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Hex", hex))
            Toast.makeText(context, "Copied $hex", Toast.LENGTH_SHORT).show()
        }) { Text("Copy") }
    }
    bitmap?.let { bmp ->
        Text("Tap anywhere on the image to pick a color:", style = MaterialTheme.typography.labelMedium)
        Image(
            bmp.asImageBitmap(), "Color picker image", contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 340.dp).pointerInput(bmp) {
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
internal fun ImageBase64Tool() {
    val context = LocalContext.current
    var base64Text by rememberSaveable { mutableStateOf("") }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) decodeBitmapFromUri(context, uri)?.let { bmp ->
            preview = bmp
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
            base64Text = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        }
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image → Base64") }
    OutlinedTextField(base64Text, { base64Text = it }, label = { Text("Base64 string") }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp, max = 220.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton({
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Base64", base64Text))
            Toast.makeText(context, "Copied Base64", Toast.LENGTH_SHORT).show()
        }, Modifier.weight(1f)) { Text("Copy") }
        Button({
            runCatching { val b = Base64.decode(base64Text.trim(), Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size) }
                .getOrNull()?.let { preview = it } ?: Toast.makeText(context, "Invalid Base64 image", Toast.LENGTH_SHORT).show()
        }, Modifier.weight(1f)) { Text("Decode Preview") }
    }
    preview?.let { bmp ->
        Image(bmp.asImageBitmap(), "Preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 260.dp))
    }
}

@Composable
internal fun PaletteTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var colors by remember { mutableStateOf<List<Int>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) decodeBitmapFromUri(context, uri)?.let { bmp ->
            bitmap = bmp
            val scaled = Bitmap.createScaledBitmap(bmp, 64, 64, true)
            val buckets = mutableMapOf<Int, Int>()
            for (y in 0 until scaled.height) for (x in 0 until scaled.width) {
                val p = scaled.getPixel(x, y)
                val key = Color.rgb((Color.red(p) / 32) * 32, (Color.green(p) / 32) * 32, (Color.blue(p) / 32) * 32)
                buckets[key] = (buckets[key] ?: 0) + 1
            }
            colors = buckets.entries.sortedByDescending { it.value }.take(8).map { it.key }
        }
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    bitmap?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp)) }
    colors.forEach { c ->
        val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and c)
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(36.dp).background(androidx.compose.ui.graphics.Color(c), RoundedCornerShape(8.dp)))
                Text(hex, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Hex", hex))
                    Toast.makeText(context, "Copied $hex", Toast.LENGTH_SHORT).show()
                }) { Text("Copy") }
            }
        }
    }
}
