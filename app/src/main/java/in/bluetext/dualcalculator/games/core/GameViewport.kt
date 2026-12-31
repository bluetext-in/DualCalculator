package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.min

/**
 * Uniform logical-canvas viewport mapper for any aspect ratio (16:9 to 21:9+, tablets, foldables).
 * Scales without stretching and fills letterbox/pillarbox margins with a themed gradient.
 */
class GameViewport(
    val logicalWidth: Float = 1080f,
    val logicalHeight: Float = 1920f
) {
    var viewWidth = 0f; private set
    var viewHeight = 0f; private set
    var scale = 1f; private set
    var offsetX = 0f; private set
    var offsetY = 0f; private set
    var insetLeft = 0f; private set
    var insetTop = 0f; private set
    var insetRight = 0f; private set
    var insetBottom = 0f; private set

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lastBgTop = 0
    private var lastBgBottom = 0
    private var lastShaderH = -1f

    fun updateInsets(left: Int, top: Int, right: Int, bottom: Int) {
        insetLeft = left.toFloat()
        insetTop = top.toFloat()
        insetRight = right.toFloat()
        insetBottom = bottom.toFloat()
        if (viewWidth > 0f && viewHeight > 0f) recompute()
    }

    fun updateSize(width: Int, height: Int) {
        viewWidth = width.toFloat().coerceAtLeast(1f)
        viewHeight = height.toFloat().coerceAtLeast(1f)
        recompute()
    }

    private fun recompute() {
        val fit = computeFit(
            viewWidth, viewHeight, logicalWidth, logicalHeight,
            insetLeft, insetTop, insetRight, insetBottom
        )
        scale = fit.scale
        offsetX = fit.offsetX
        offsetY = fit.offsetY
    }

    fun beginFrame(canvas: Canvas, bgTopColor: Int, bgBottomColor: Int) {
        if (lastBgTop != bgTopColor || lastBgBottom != bgBottomColor || lastShaderH != viewHeight) {
            lastBgTop = bgTopColor
            lastBgBottom = bgBottomColor
            lastShaderH = viewHeight
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, viewHeight.coerceAtLeast(1f),
                bgTopColor, bgBottomColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, viewWidth, viewHeight, bgPaint)
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
    }

    fun endFrame(canvas: Canvas) {
        canvas.restore()
    }

    fun screenToLogicalX(sx: Float): Float = (sx - offsetX) / scale.coerceAtLeast(0.001f)
    fun screenToLogicalY(sy: Float): Float = (sy - offsetY) / scale.coerceAtLeast(0.001f)
    fun logicalToScreenX(lx: Float): Float = lx * scale + offsetX
    fun logicalToScreenY(ly: Float): Float = ly * scale + offsetY
    fun scaledTextSize(baseSpLogical: Float): Float = baseSpLogical
    fun minTouchTargetLogical(density: Float): Float = (48f * density) / scale.coerceAtLeast(0.001f)

    data class FitResult(val scale: Float, val offsetX: Float, val offsetY: Float)

    companion object {
        fun computeFit(
            viewW: Float,
            viewH: Float,
            logicalW: Float,
            logicalH: Float,
            inLeft: Float = 0f,
            inTop: Float = 0f,
            inRight: Float = 0f,
            inBottom: Float = 0f
        ): FitResult {
            val safeW = (viewW - inLeft - inRight).coerceAtLeast(1f)
            val safeH = (viewH - inTop - inBottom).coerceAtLeast(1f)
            val s = min(safeW / logicalW, safeH / logicalH)
            val ox = inLeft + (safeW - logicalW * s) * 0.5f
            val oy = inTop + (safeH - logicalH * s) * 0.5f
            return FitResult(s, ox, oy)
        }
    }
}
