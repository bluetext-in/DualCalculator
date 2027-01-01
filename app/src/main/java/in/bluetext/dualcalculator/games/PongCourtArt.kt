package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

internal class PongCourtArt {
    private val backdrop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 360f, 520f,
            intArrayOf(Color.rgb(8, 14, 30), Color.rgb(10, 25, 44), Color.rgb(9, 14, 26)),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP
        )
    }
    private val court = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(18, 0, 245, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(26, 0, 245, 255)
    }
    private val cyanEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 145, 255, 255)
        strokeWidth = 1.5f
        strokeCap = Paint.Cap.ROUND
    }
    private val pinkEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 255, 165, 215)
        strokeWidth = 1.5f
        strokeCap = Paint.Cap.ROUND
    }
    private val darkEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 0, 0, 0)
        strokeWidth = 1.5f
        strokeCap = Paint.Cap.ROUND
    }
    private val ballCore = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ballGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 70 }
    private val ballShaders = arrayOf(
        RadialGradient(-3f, -4f, 20f, intArrayOf(Color.WHITE, 0xFFFFF7A8.toInt(), 0xFFFFE600.toInt()), floatArrayOf(0f, .28f, 1f), Shader.TileMode.CLAMP),
        RadialGradient(-3f, -4f, 20f, intArrayOf(Color.WHITE, 0xFFFFE0A0.toInt(), 0xFFF97316.toInt()), floatArrayOf(0f, .28f, 1f), Shader.TileMode.CLAMP),
        RadialGradient(-3f, -4f, 20f, intArrayOf(Color.WHITE, 0xFFE9D5FF.toInt(), 0xFF8B5CF6.toInt()), floatArrayOf(0f, .28f, 1f), Shader.TileMode.CLAMP)
    )
    private val ballShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6634D9E8 }
    private val specular = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDFFFFFFF.toInt() }
    private val rect = RectF()
    private var skin = "default"
    private var impact = 0f

    fun setSkin(value: String) {
        skin = value
    }

    fun impact() {
        impact = 1f
    }

    fun update(dt: Float) {
        impact = (impact - dt * 5f).coerceAtLeast(0f)
    }

    fun drawCourt(canvas: Canvas, width: Float, height: Float) {
        canvas.drawRect(0f, 0f, width, height, backdrop)
        val cx = width * 0.5f
        val cy = height * 0.5f
        glow.color = Color.argb(18, 0, 245, 255)
        canvas.drawCircle(cx, cy, width * 0.34f, glow)
        rect.set(width * 0.08f, height * 0.06f, width * 0.92f, height * 0.94f)
        canvas.drawRoundRect(rect, width * 0.035f, width * 0.035f, court)
        canvas.drawLine(width * 0.08f, cy, width * 0.92f, cy, court)
        canvas.drawLine(cx, height * 0.06f, cx, height * 0.94f, court)
        canvas.drawCircle(cx, cy, width * 0.15f, court)
        glow.color = Color.argb(22, 255, 46, 151)
        canvas.drawOval(width * 0.04f, height * 0.58f, width * 0.96f, height * 0.74f, glow)
        glow.color = Color.argb(22, 0, 245, 255)
        canvas.drawOval(width * 0.04f, height * 0.26f, width * 0.96f, height * 0.42f, glow)
    }

    fun drawPaddle(canvas: Canvas, rect: RectF, player: Boolean, radius: Float) {
        val edge = if (player) cyanEdge else pinkEdge
        canvas.drawLine(rect.left + radius, rect.top + 1f, rect.right - radius, rect.top + 1f, edge)
        canvas.drawLine(rect.left + radius, rect.bottom - 1f, rect.right - radius, rect.bottom - 1f, darkEdge)
        canvas.drawLine(rect.left + radius * 1.5f, rect.top + 3f, rect.right - radius * 1.5f, rect.top + 3f, edge)
    }

    fun drawBall(canvas: Canvas, x: Float, y: Float, radius: Float) {
        val solar = skin == "ball_solar"
        val violet = skin == "ball_void"
        ballGlow.color = when {
            solar -> 0x66FB923C
            violet -> 0x66C084FC
            else -> 0x6600F5FF
        }
        canvas.drawOval(x - radius, y + radius * .55f, x + radius, y + radius * 1.05f, ballShadow)
        if (impact > 0f) {
            ballGlow.alpha = (65f + impact * 100f).toInt().coerceIn(0, 165)
            canvas.drawCircle(x, y, radius * (1.8f + impact * .35f), ballGlow)
        } else {
            ballGlow.alpha = 65
            canvas.drawCircle(x, y, radius * 1.8f, ballGlow)
        }
        canvas.save()
        canvas.translate(x, y)
        val scale = radius / 9f
        canvas.scale(scale, scale)
        ballCore.shader = ballShaders[if (solar) 1 else if (violet) 2 else 0]
        canvas.drawCircle(0f, 0f, 9f, ballCore)
        canvas.drawOval(-6f, -7f, -1f, -4f, specular)
        canvas.restore()
    }
}
