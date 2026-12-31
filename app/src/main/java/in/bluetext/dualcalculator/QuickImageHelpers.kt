package `in`.bluetext.dualcalculator

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.media.ExifInterface
import `in`.bluetext.dualcalculator.core.image.ImageMath
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

internal enum class QuickImageFilter(val label: String) {
    NONE("None"),
    BW("B&W"),
    SEPIA("Sepia"),
    INVERT("Invert")
}

internal fun decodeSampledWithExif(context: Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val sample = ImageMath.calculateInSampleSize(bounds.outWidth, bounds.outHeight, ImageMath.DEFAULT_MAX_DECODE_SIDE)

    val exifOrientation = try {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    } catch (_: SecurityException) {
        ExifInterface.ORIENTATION_NORMAL
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) } ?: return null

    val transform = ImageMath.orientationToTransform(exifOrientation)
    if (transform.isIdentity) return decoded

    val matrix = Matrix().apply {
        if (transform.degrees != 0f) setRotate(transform.degrees)
        if (transform.flipHorizontal || transform.flipVertical) {
            postScale(if (transform.flipHorizontal) -1f else 1f, if (transform.flipVertical) -1f else 1f)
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

internal fun applyQuickFilter(src: Bitmap, filter: QuickImageFilter): Bitmap {
    if (filter == QuickImageFilter.NONE) return src
    val matrix = when (filter) {
        QuickImageFilter.BW -> ColorMatrix().apply { setSaturation(0f) }
        QuickImageFilter.SEPIA -> ColorMatrix(floatArrayOf(0.393f, 0.769f, 0.189f, 0f, 0f, 0.349f, 0.686f, 0.168f, 0f, 0f, 0.272f, 0.534f, 0.131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
        QuickImageFilter.INVERT -> ColorMatrix(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f))
        QuickImageFilter.NONE -> return src
    }
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) })
    return out
}

internal fun saveStudioImage(
    context: Context,
    bmp: Bitmap,
    outWidth: Int,
    outHeight: Int,
    filter: QuickImageFilter,
    quality: Int,
    format: String
): Result<String> {
    var scaled: Bitmap? = null
    var filtered: Bitmap? = null
    return try {
        val srcScaled = if (bmp.width != outWidth || bmp.height != outHeight) {
            Bitmap.createScaledBitmap(bmp, outWidth, outHeight, true).also { scaled = it }
        } else bmp
        val outBmp = applyQuickFilter(srcScaled, filter).also { if (it !== srcScaled) filtered = it }
        val ext = format.lowercase(Locale.US)
        val mime = when (format) { "PNG" -> "image/png"; "WEBP" -> "image/webp"; else -> "image/jpeg" }
        val compressFmt = when (format) {
            "PNG" -> Bitmap.CompressFormat.PNG
            "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else {
                @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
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
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return Result.failure(IOException("MediaStore insert failed"))
            resolver.openOutputStream(uri)?.use { out ->
                if (!outBmp.compress(compressFmt, quality, out)) throw IOException("Bitmap compress failed")
            } ?: throw IOException("Output stream null")
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0); resolver.update(uri, values, null, null)
            Result.success("Saved: $fileName (${outBmp.width}×${outBmp.height})")
        } else {
            val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "DualCalculator").apply { mkdirs() }
            val outFile = File(outDir, fileName)
            FileOutputStream(outFile).use { out -> if (!outBmp.compress(compressFmt, quality, out)) throw IOException("Bitmap compress failed") }
            Result.success("Saved: ${outFile.name} (${outFile.length() / 1024} KB)")
        }
    } catch (_: OutOfMemoryError) {
        Result.failure(IllegalStateException("Image too large for this device"))
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        if (filtered != null && filtered !== bmp) filtered?.recycle()
        if (scaled != null && scaled !== bmp && scaled !== filtered) scaled?.recycle()
    }
}
