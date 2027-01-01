package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

internal class LightsOutTileArt {
    private val matrix = Matrix()
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAA020611.toInt() }
    private val surface = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val dark = LinearGradient(
        0f, 0f, 1f, 1f, intArrayOf(0xFF394B67.toInt(), 0xFF1E2A43.toInt(), 0xFF10182B.toInt()),
        floatArrayOf(0f, 0.46f, 1f), Shader.TileMode.CLAMP
    )
    private val cyan = LinearGradient(
        0f, 0f, 1f, 1f, intArrayOf(0xFFE3FFFF.toInt(), 0xFF35D9E9.toInt(), 0xFF0D7992.toInt()),
        floatArrayOf(0f, 0.46f, 1f), Shader.TileMode.CLAMP
    )
    private val amber = LinearGradient(
        0f, 0f, 1f, 1f, intArrayOf(0xFFFFF5D2.toInt(), 0xFFFFC04B.toInt(), 0xFFA75513.toInt()),
        floatArrayOf(0f, 0.46f, 1f), Shader.TileMode.CLAMP
    )
    private val topEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
    }
    private val bottomEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88020A18.toInt()
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
    }

    fun drawDark(canvas: Canvas, rect: RectF, corner: Float) {
        canvas.drawRoundRect(rect.left, rect.top + 3f, rect.right, rect.bottom + 3f, corner, corner, shadow)
        apply(dark, rect)
        surface.color = Color.WHITE
        canvas.drawRoundRect(rect, corner, corner, surface)
        surface.shader = null
        edge.color = 0xFF344762.toInt()
        canvas.drawRoundRect(rect, corner, corner, edge)
        canvas.drawLine(rect.left + corner, rect.top + 2f, rect.right - corner, rect.top + 2f, topEdge)
        canvas.drawLine(rect.left + corner, rect.bottom - 1f, rect.right - corner, rect.bottom - 1f, bottomEdge)
    }

    fun drawLit(canvas: Canvas, rect: RectF, corner: Float, useAmber: Boolean) {
        canvas.drawRoundRect(rect.left, rect.top + 3f, rect.right, rect.bottom + 3f, corner, corner, shadow)
        apply(if (useAmber) amber else cyan, rect)
        surface.color = Color.WHITE
        canvas.drawRoundRect(rect, corner, corner, surface)
        surface.shader = null
        edge.color = if (useAmber) 0xFFFFE5A0.toInt() else 0xFFA5FAFF.toInt()
        canvas.drawRoundRect(rect, corner, corner, edge)
        canvas.drawLine(rect.left + corner, rect.top + 2f, rect.right - corner, rect.top + 2f, topEdge)
        canvas.drawLine(rect.left + corner, rect.bottom - 1f, rect.right - corner, rect.bottom - 1f, bottomEdge)
    }

    private fun apply(shader: LinearGradient, rect: RectF) {
        matrix.setScale(rect.width(), rect.height())
        matrix.postTranslate(rect.left, rect.top)
        shader.setLocalMatrix(matrix)
        surface.shader = shader
    }
}
