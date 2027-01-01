package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.sin

internal class TowerStackerVisuals(palette: List<Pair<Int, Int>>) {
    private val matrix = Matrix()
    private val blockRect = RectF()
    private val gradientTops = IntArray(palette.size) { i -> palette[i].first }
    private val gradients = Array(palette.size) { i ->
        LinearGradient(0f, 0f, 0f, 76f, palette[i].first, palette[i].second, Shader.TileMode.CLAMP)
    }
    private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66020712.toInt() }
    private val lowerEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88020712.toInt() }
    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x55421D0B
        strokeWidth = 2f
    }
    private val rimGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x5538BDF8
        strokeWidth = 9f
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xCCDBF5FF.toInt()
        strokeWidth = 2f
    }
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55E0F2FE }
    private val steelBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x77FFFFFF }
    private val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x557BA2C7 }
    private val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, 260f,
            intArrayOf(0x000D1828, 0x443B6280, 0x00111B2A),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1D8ED9FF }

    fun drawSkyline(
        canvas: Canvas,
        skylineX: FloatArray,
        skylineW: FloatArray,
        skylineH: FloatArray,
        cameraY: Float,
        time: Float,
        height: Float
    ) {
        blockPaint.shader = null
        blockPaint.color = 0xFF162133.toInt()
        val shift = cameraY * 0.125f
        for (i in skylineX.indices) {
            val left = skylineX[i]
            val top = height - skylineH[i] + shift
            val right = left + skylineW[i]
            canvas.drawRect(left, top, right, height + shift, blockPaint)
            for (row in 0..2) {
                val wy = top + 22f + row * 34f
                if (wy < height) {
                    canvas.drawRect(left + 12f, wy, left + 20f, wy + 12f, windowPaint)
                    canvas.drawRect(right - 25f, wy + 5f, right - 17f, wy + 17f, windowPaint)
                }
            }
        }
        canvas.drawRect(0f, height - 260f + shift, 1080f, height, fogPaint)

        val phase = time * 0.12f
        canvas.save()
        canvas.rotate(-14f, 540f, height * 0.48f)
        for (i in 0..2) {
            val drift = ((time * (10f + i * 4f) + i * 310f) % 1450f) - 180f
            rayPaint.alpha = (10f + (sin(phase + i) + 1f) * 5f).toInt()
            canvas.drawRect(drift, 0f, drift + 95f, height * 0.62f, rayPaint)
        }
        canvas.restore()
    }

    fun drawBlock(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        height: Float,
        colorTop: Int,
        material: String,
        alpha: Int
    ) {
        val index = gradientTops.indexOf(colorTop).coerceAtLeast(0)
        val shader = gradients[index]
        matrix.setTranslate(left, top)
        shader.setLocalMatrix(matrix)
        blockPaint.shader = shader
        blockPaint.alpha = alpha
        blockRect.set(left + 2f, top + 5f, right + 3f, top + height + 3f)
        canvas.drawRoundRect(blockRect, 8f, 8f, shadowPaint)
        blockRect.set(left, top, right, top + height - 2f)
        canvas.drawRoundRect(blockRect, 8f, 8f, blockPaint)
        blockPaint.shader = null
        blockPaint.alpha = 255

        canvas.drawRect(left + 3f, top + height - 7f, right - 2f, top + height - 2f, lowerEdgePaint)
        when (material) {
            "wood" -> {
                val grainStep = max(18f, (right - left) / 4f)
                for (i in 1..3) {
                    val x = left + grainStep * i
                    if (x < right - 5f) canvas.drawLine(x, top + 16f, x, top + height - 12f, grainPaint)
                }
                canvas.drawRect(left + 5f, top + 3f, right - 5f, top + 7f, steelBandPaint)
            }
            "glass" -> {
                canvas.drawRect(left + 5f, top + 3f, right - 5f, top + 11f, glassPaint)
                blockRect.set(left + 3f, top + 3f, right - 3f, top + height - 3f)
                canvas.drawRoundRect(blockRect, 7f, 7f, rimGlowPaint)
                canvas.drawRoundRect(blockRect, 7f, 7f, rimPaint)
            }
            else -> {
                canvas.drawRect(left + 4f, top + 3f, right - 4f, top + 9f, steelBandPaint)
                canvas.drawLine(left + 8f, top + 12f, right - 8f, top + 12f, rimPaint)
            }
        }
        if (alpha < 255) {
            blockRect.set(left + 3f, top + 3f, right - 3f, top + height - 3f)
            canvas.drawRoundRect(blockRect, 7f, 7f, glassPaint)
        }
    }
}
