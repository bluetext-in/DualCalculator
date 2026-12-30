package `in`.bluetext.dualcalculator.core.image

/**
 * Pure-Kotlin math helpers for image sampling, resizing, clamping, and EXIF orientation mapping.
 * No Android framework imports.
 */
object ImageMath {
    const val MIN_DIMENSION = 1
    const val MAX_DIMENSION = 8192
    const val DEFAULT_MAX_DECODE_SIDE = 4096
    const val MAX_OUTPUT_PIXELS = 40_000_000L

    /**
     * EXIF orientation constants matching android.media.ExifInterface values.
     */
    const val EXIF_NORMAL = 1
    const val EXIF_FLIP_HORIZONTAL = 2
    const val EXIF_ROTATE_180 = 3
    const val EXIF_FLIP_VERTICAL = 4
    const val EXIF_TRANSPOSE = 5
    const val EXIF_ROTATE_90 = 6
    const val EXIF_TRANSVERSE = 7
    const val EXIF_ROTATE_270 = 8

    data class Dimensions(val width: Int, val height: Int)

    data class OrientationTransform(
        val degrees: Float,
        val flipHorizontal: Boolean = false,
        val flipVertical: Boolean = false
    ) {
        val isIdentity: Boolean
            get() = degrees == 0f && !flipHorizontal && !flipVertical
    }

    /**
     * Computes a power-of-two BitmapFactory inSampleSize so the decoded longest side is <= [maxSide].
     */
    fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, maxSide: Int = DEFAULT_MAX_DECODE_SIDE): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || maxSide <= 0) return 1
        val longest = maxOf(srcWidth, srcHeight)
        var sample = 1
        while (longest / sample > maxSide) {
            sample *= 2
        }
        return sample
    }

    /**
     * Clamps a dimension value to [MIN_DIMENSION]..[MAX_DIMENSION].
     */
    fun clampDimension(value: Int): Int = value.coerceIn(MIN_DIMENSION, MAX_DIMENSION)

    /**
     * Clamps [width] x [height] so total pixels <= [MAX_OUTPUT_PIXELS] while keeping aspect ratio.
     */
    fun clampOutputPixels(width: Int, height: Int, maxPixels: Long = MAX_OUTPUT_PIXELS): Dimensions {
        val w = clampDimension(width)
        val h = clampDimension(height)
        val total = w.toLong() * h.toLong()
        if (total <= maxPixels) return Dimensions(w, h)
        val scale = kotlin.math.sqrt(maxPixels.toDouble() / total.toDouble())
        return Dimensions(
            width = clampDimension((w * scale).toInt()),
            height = clampDimension((h * scale).toInt())
        )
    }

    /**
     * Computes target dimensions when scaling both sides by [percent] (e.g. 50 for 50%), clamped to 1..8192
     * and [MAX_OUTPUT_PIXELS].
     */
    fun resizeByPercent(srcWidth: Int, srcHeight: Int, percent: Int): Dimensions {
        val safeW = maxOf(srcWidth, 1)
        val safeH = maxOf(srcHeight, 1)
        val factor = percent.coerceAtLeast(1) / 100.0
        return clampOutputPixels(
            width = Math.round(safeW * factor).toInt(),
            height = Math.round(safeH * factor).toInt()
        )
    }

    /**
     * Computes target dimensions when editing width, optionally keeping aspect ratio.
     */
    fun resizeForWidth(
        srcWidth: Int,
        srcHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
        keepAspect: Boolean
    ): Dimensions {
        val w = clampDimension(targetWidth)
        if (!keepAspect || srcWidth <= 0 || srcHeight <= 0) {
            return clampOutputPixels(w, clampDimension(targetHeight))
        }
        val h = Math.round(w.toDouble() * srcHeight.toDouble() / srcWidth.toDouble()).toInt()
        return clampOutputPixels(w, h)
    }

    /**
     * Computes target dimensions when editing height, optionally keeping aspect ratio.
     */
    fun resizeForHeight(
        srcWidth: Int,
        srcHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
        keepAspect: Boolean
    ): Dimensions {
        val h = clampDimension(targetHeight)
        if (!keepAspect || srcWidth <= 0 || srcHeight <= 0) {
            return clampOutputPixels(clampDimension(targetWidth), h)
        }
        val w = Math.round(h.toDouble() * srcWidth.toDouble() / srcHeight.toDouble()).toInt()
        return clampOutputPixels(w, h)
    }

    /**
     * Maps an image pixel point ([x], [y]) in a [width]x[height] image through [transform]
     * (ROTATE clockwise first, then FLIP), normalized to positive [0..outW-1, 0..outH-1] coordinates.
     */
    fun transformPoint(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        transform: OrientationTransform
    ): Pair<Int, Int> {
        val maxX = width - 1
        val maxY = height - 1
        val (rx, ry, rw, rh) = when (transform.degrees.toInt()) {
            90 -> listOf(maxY - y, x, height, width)
            180 -> listOf(maxX - x, maxY - y, width, height)
            270 -> listOf(y, maxX - x, height, width)
            else -> listOf(x, y, width, height)
        }
        val fx = if (transform.flipHorizontal) (rw - 1) - rx else rx
        val fy = if (transform.flipVertical) (rh - 1) - ry else ry
        return fx to fy
    }

    /**
     * Maps an EXIF Orientation tag value to rotation degrees and flip flags.
     * Any unknown or missing value maps to identity (no transform).
     */
    fun orientationToTransform(exifOrientation: Int): OrientationTransform = when (exifOrientation) {
        EXIF_FLIP_HORIZONTAL -> OrientationTransform(degrees = 0f, flipHorizontal = true)
        EXIF_ROTATE_180 -> OrientationTransform(degrees = 180f)
        EXIF_FLIP_VERTICAL -> OrientationTransform(degrees = 0f, flipVertical = true)
        EXIF_TRANSPOSE -> OrientationTransform(degrees = 90f, flipHorizontal = true)
        EXIF_ROTATE_90 -> OrientationTransform(degrees = 90f)
        EXIF_TRANSVERSE -> OrientationTransform(degrees = 270f, flipHorizontal = true)
        EXIF_ROTATE_270 -> OrientationTransform(degrees = 270f)
        else -> OrientationTransform(degrees = 0f)
    }
}
