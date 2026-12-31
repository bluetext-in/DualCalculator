package `in`.bluetext.dualcalculator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun SplitImageTool() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var grid by rememberSaveable { mutableIntStateOf(2) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) bitmap = decodeBitmapFromUri(context, uri)
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(2, 3).forEach { n ->
            if (grid == n) Button({ grid = n }, Modifier.weight(1f)) { Text("${n}×${n} Grid") }
            else OutlinedButton({ grid = n }, Modifier.weight(1f)) { Text("${n}×${n} Grid") }
        }
    }
    bitmap?.let { bmp ->
        Image(bmp.asImageBitmap(), "Preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 280.dp))
        Button(onClick = {
            val tw = bmp.width / grid; val th = bmp.height / grid; var saved = 0
            for (r in 0 until grid) for (c in 0 until grid) {
                saveBitmapToPictures(context, Bitmap.createBitmap(bmp, c * tw, r * th, tw, th), "tile_${r + 1}_${c + 1}", silent = true); saved++
            }
            Toast.makeText(context, "Saved $saved tiles to Pictures/DualCalculator", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("Split & Save ${grid * grid} Tiles") }
    }
}

@Composable
internal fun CompareImagesTool() {
    val context = LocalContext.current
    var imgA by remember { mutableStateOf<Bitmap?>(null) }
    var imgB by remember { mutableStateOf<Bitmap?>(null) }
    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) imgA = decodeBitmapFromUri(context, uri) }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) imgB = decodeBitmapFromUri(context, uri) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({ pickA.launch("image/*") }, Modifier.weight(1f)) { Text("Image A") }
        Button({ pickB.launch("image/*") }, Modifier.weight(1f)) { Text("Image B") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.weight(1f).heightIn(min = 160.dp, max = 300.dp)) {
            imgA?.let { Image(it.asImageBitmap(), "A", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp)) }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.weight(1f).heightIn(min = 160.dp, max = 300.dp)) {
            imgB?.let { Image(it.asImageBitmap(), "B", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp)) }
        }
    }
}

@Composable
internal fun StitchImagesTool() {
    val context = LocalContext.current
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by rememberSaveable { mutableStateOf("Pick 2 or more images to stitch vertically.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { selected ->
        uris = selected; status = if (selected.isEmpty()) "No images selected" else "${selected.size} image(s) ready"
    }
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Images") }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    if (uris.size >= 2) {
        Button(onClick = {
            val bitmaps = uris.mapNotNull { decodeBitmapFromUri(context, it) }
            if (bitmaps.size >= 2) {
                val width = bitmaps.maxOf { it.width }; val totalH = bitmaps.sumOf { it.height }
                val out = Bitmap.createBitmap(width, totalH, Bitmap.Config.ARGB_8888); val canvas = Canvas(out); var y = 0f
                bitmaps.forEach { b -> canvas.drawBitmap(b, (width - b.width) / 2f, y, null); y += b.height }
                saveBitmapToPictures(context, out, "collage"); status = "Saved collage (${width}×${totalH})"
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Stitch & Save (${uris.size} images)") }
    }
}
