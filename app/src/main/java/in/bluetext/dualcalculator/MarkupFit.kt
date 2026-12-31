package `in`.bluetext.dualcalculator

internal class MarkupFit(width: Int, height: Int, val imageWidth: Int, val imageHeight: Int) {
    val scale = minOf(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
    val left = (width - imageWidth * scale) / 2f
    val top = (height - imageHeight * scale) / 2f
    fun imageX(x: Float) = (x - left) / scale
    fun imageY(y: Float) = (y - top) / scale
    fun screenX(x: Float) = left + x * scale
    fun screenY(y: Float) = top + y * scale
}
