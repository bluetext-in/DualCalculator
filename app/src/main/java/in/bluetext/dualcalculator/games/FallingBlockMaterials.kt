package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

internal class FallingBlockMaterials(skin: String) {
    private val colors = IntArray(FallingBlocksViewConsts.SHAPES.size)
    private val matrix = Matrix()
    private val wellShader = LinearGradient(0f, 0f, 1f, 1f,
        intArrayOf(0xFF1A2941.toInt(), 0xFF0A101D.toInt()), null, Shader.TileMode.CLAMP)
    private val wellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = wellShader }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x6679D7FF
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val radius = 5f

    init {
        for (i in colors.indices) {
            val base = FallingBlocksViewConsts.SHAPES[i].color
            colors[i] = when (skin) {
                "block_neon" -> Color.rgb(
                    (Color.red(base) * 1.15f).toInt().coerceIn(80, 255),
                    (Color.green(base) * 0.8f + 50).toInt().coerceIn(40, 255), 255)
                "block_pastel" -> Color.rgb(
                    (Color.red(base) + 255) / 2,
                    (Color.green(base) + 255) / 2,
                    (Color.blue(base) + 255) / 2)
                else -> base
            }
        }
    }

    fun tint(color: Int): Int {
        for (i in FallingBlocksViewConsts.SHAPES.indices) {
            if (FallingBlocksViewConsts.SHAPES[i].color == color) return colors[i]
        }
        return color
    }

    fun drawWell(canvas: Canvas, left: Float, top: Float, width: Float, height: Float, rect: RectF) {
        matrix.setScale(width, height)
        matrix.postTranslate(left, top)
        wellShader.setLocalMatrix(matrix)
        rect.set(left, top, left + width, top + height)
        canvas.drawRoundRect(rect, 8f, 8f, wellPaint)
        canvas.drawRoundRect(rect, 8f, 8f, rimPaint)
    }

    fun drawRelief(canvas: Canvas, x: Float, y: Float, size: Float, color: Int, alpha: Int, active: Boolean) {
        if (active) {
            glowPaint.color = color
            glowPaint.alpha = (alpha * 0.22f).toInt()
            canvas.drawRoundRect(x - 2f, y - 2f, x + size + 2f, y + size + 2f, radius + 2f, radius + 2f, glowPaint)
        }
        shadowPaint.alpha = (alpha * 0.34f).toInt()
        canvas.drawRoundRect(x + 1f, y + 2f, x + size, y + size + 1f, radius, radius, shadowPaint)
        keyLightPaint.alpha = (alpha * 0.48f).toInt()
        contactPaint.alpha = (alpha * 0.38f).toInt()
        canvas.drawLine(x + 2f, y + 1.5f, x + size - 2f, y + 1.5f, keyLightPaint)
        canvas.drawLine(x + 1.5f, y + 2f, x + 1.5f, y + size - 2f, keyLightPaint)
        canvas.drawLine(x + 2f, y + size - 1.5f, x + size - 2f, y + size - 1.5f, contactPaint)
        canvas.drawLine(x + size - 1.5f, y + 2f, x + size - 1.5f, y + size - 2f, contactPaint)
    }
}
