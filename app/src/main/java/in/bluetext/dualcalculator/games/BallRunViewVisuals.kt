package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.sin

internal class BallRunViewVisuals {
    private val buildings = 18
    private val x = FloatArray(buildings) { i -> i * 23f - 28f }
    private val width = FloatArray(buildings) { i -> 12f + (i % 4) * 3f }
    private val height = FloatArray(buildings) { i -> 12f + ((i * 17) % 36) }
    private val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x775AC7D9 }
    private val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 130f, 0f, 240f,
            intArrayOf(0x002DD4BF, 0x4438BDF8, 0x00160B2E),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x148DF7FF }

    fun drawHorizon(canvas: Canvas, time: Float) {
        cityPaint.color = 0xFF0D1424.toInt()
        for (i in 0 until buildings) {
            val left = x[i]
            val top = BallRunViewConsts.HORIZON_Y - height[i]
            canvas.drawRect(left, top, left + width[i], BallRunViewConsts.HORIZON_Y + 4f, cityPaint)
            val wy = top + 5f
            if (wy < BallRunViewConsts.HORIZON_Y - 2f) {
                canvas.drawRect(left + 3f, wy, left + 5f, wy + 3f, windowPaint)
                if (i % 2 == 0) canvas.drawRect(left + width[i] - 6f, wy + 5f, left + width[i] - 4f, wy + 8f, windowPaint)
            }
        }
        canvas.drawRect(0f, 130f, BallRunViewConsts.LOGICAL_W, 240f, fogPaint)
        for (i in 0..3) {
            val drift = ((time * (4f + i) + i * 100f) % 480f) - 60f
            rayPaint.alpha = (8f + (sin(time * 0.18f + i) + 1f) * 5f).toInt()
            canvas.drawRect(drift, 0f, drift + 28f, 168f, rayPaint)
        }
    }
}
