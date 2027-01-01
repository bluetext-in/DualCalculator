package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

internal class BubbleVisuals(palette: IntArray, private val baseRadius: Float) {
    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 320f, 520f,
            intArrayOf(0xFF07172A.toInt(), 0xFF102D4A.toInt(), 0xFF071321.toInt()),
            floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP
        )
    }
    private val backReefPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6630A8B6 }
    private val frontReefPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99416B9B.toInt() }
    private val backReef = Path().apply {
        moveTo(0f, 350f); cubicTo(70f, 300f, 105f, 380f, 180f, 326f)
        cubicTo(250f, 278f, 300f, 354f, 360f, 306f); lineTo(360f, 520f); lineTo(0f, 520f); close()
    }
    private val frontReef = Path().apply {
        moveTo(0f, 408f); cubicTo(90f, 365f, 133f, 450f, 218f, 395f)
        cubicTo(280f, 355f, 322f, 422f, 360f, 382f); lineTo(360f, 520f); lineTo(0f, 520f); close()
    }
    private val mote = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB6F5FF.toInt() }
    private val bubble = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 1.25f
    }
    private val contact = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x55314969
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDFFFFFFF.toInt() }
    private val glintRect = RectF()
    private val impactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
    }
    private val shaders = Array(palette.size) { index ->
        val color = palette[index]
        RadialGradient(
            -baseRadius * .35f, -baseRadius * .42f, baseRadius * 1.5f,
            intArrayOf(Color.WHITE, tint(color, 1.22f), tint(color, .62f)),
            floatArrayOf(0f, .34f, 1f), Shader.TileMode.CLAMP
        )
    }
    private val moteX = FloatArray(28) { ((it * 73 + 23) % 350).toFloat() }
    private val moteY = FloatArray(28) { ((it * 97 + 41) % 510).toFloat() }
    private val moteSize = FloatArray(28) { .7f + (it % 4) * .42f }
    private var time = 0f
    private var hitX = 0f
    private var hitY = 0f
    private var hitTime = 0f

    fun reset() {
        time = 0f
        hitTime = 0f
    }

    fun advance(dt: Float) {
        time = (time + dt) % 100f
        hitTime = (hitTime - dt).coerceAtLeast(0f)
    }

    fun hit(x: Float, y: Float) {
        hitX = x
        hitY = y
        hitTime = .24f
    }

    fun drawBackdrop(canvas: Canvas) {
        canvas.drawRect(0f, 0f, 360f, 520f, background)
        for (i in moteX.indices) {
            val depth = 1f + i % 3
            mote.alpha = (25 + depth * 24).toInt()
            canvas.drawCircle(moteX[i], (moteY[i] + time * (8f + depth * 5f)) % 520f, moteSize[i], mote)
        }
        mote.alpha = 255
        canvas.drawPath(backReef, backReefPaint)
        canvas.drawPath(frontReef, frontReefPaint)
    }

    fun drawBubbleBase(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int) {
        canvas.save()
        canvas.translate(x, y)
        val scale = radius / baseRadius
        canvas.scale(scale, scale)
        bubble.shader = shaders[color % shaders.size]
        canvas.drawCircle(0f, 0f, baseRadius, bubble)
        canvas.drawCircle(0f, 0f, baseRadius - .7f, rim)
        canvas.drawArc(-baseRadius * .78f, -baseRadius * .35f, baseRadius * .78f, baseRadius * .9f,
            24f, 132f, false, contact)
        glintRect.set(-baseRadius * .65f, -baseRadius * .72f, -baseRadius * .12f, -baseRadius * .5f)
        canvas.drawOval(glintRect, glint)
        canvas.restore()
    }

    fun drawImpact(canvas: Canvas) {
        if (hitTime <= 0f) return
        val progress = 1f - hitTime / .24f
        impactPaint.alpha = (180f * (1f - progress)).toInt()
        impactPaint.strokeWidth = 2.4f * (1f - progress * .5f)
        canvas.drawCircle(hitX, hitY, baseRadius * (1f + progress * 2.3f), impactPaint)
    }

    private fun tint(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )
}
