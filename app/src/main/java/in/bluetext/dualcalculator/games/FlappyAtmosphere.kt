package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.sin

internal object FlappyAtmosphere {
    private val starX = FloatArray(32) { i -> ((i * 197 + 43) % 1080).toFloat() }
    private val starY = FloatArray(32) { i -> ((i * 131 + 29) % 1150).toFloat() }
    private val starR = FloatArray(32) { i -> 2f + (i % 3) * 1.3f }
    private val rainX = FloatArray(28) { i -> ((i * 151 + 17) % 1080).toFloat() }
    private val rainY = FloatArray(28) { i -> ((i * 223 + 31) % 1920).toFloat() }
    private val hillPath = Path()
    private val cloudShape = Path().apply {
        addRoundRect(RectF(8f, 34f, 186f, 88f), 27f, 27f, Path.Direction.CW)
        addCircle(54f, 39f, 35f, Path.Direction.CW)
        addCircle(101f, 22f, 48f, Path.Direction.CW)
        addCircle(148f, 39f, 34f, Path.Direction.CW)
    }
    private val cloudX = floatArrayOf(-50f, 280f, 690f, 1080f, 1430f)
    private val cloudY = floatArrayOf(390f, 620f, 350f, 710f, 470f)
    private val cloudScale = floatArrayOf(0.88f, 0.72f, 0.66f, 0.9f, 0.76f)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55ffffff }
    private val skyline = Path().apply {
        var x = 0f
        var i = 0
        while (x < 1728f) {
            val width = 23f + (i * 41 % 37)
            val top = 1350f - (i * 83 % 225)
            addRect(x, top, x + width, 1452f, Path.Direction.CW)
            var y = top + 12f
            while (y < 1440f) {
                for (column in 0..1) {
                    val windowX = x + 5f + column * 9f
                    moveTo(windowX, y)
                    lineTo(windowX + 3f, y)
                    lineTo(windowX + 3f, y + 7f)
                    lineTo(windowX, y + 7f)
                    close()
                }
                y += 17f
            }
            x += width + 10f
            i++
        }
    }
    private val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val celestialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 150f,
            intArrayOf(0x70fff4c2, 0x30fff4c2, 0x00fff4c2), null, Shader.TileMode.CLAMP)
    }
    private val celestialMatrix = Matrix()
    private val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 260f,
            intArrayOf(0x00dbeafe, 0x30e0f2fe, 0x14e0f2fe, 0x00e0f2fe),
            floatArrayOf(0f, 0.42f, 0.72f, 1f), Shader.TileMode.CLAMP)
    }
    private val fogMatrix = Matrix()
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 198f,
            intArrayOf(0x66fff0af, 0x27ffeeb6, 0x00ffeeb6), null, Shader.TileMode.CLAMP)
    }
    private val glowMatrix = Matrix()
    private val rayPath = Path().apply {
        for (i in 0..3) {
            val x = -180f + i * 115f
            moveTo(x, -80f)
            lineTo(x + 27f, -80f)
            lineTo(x + 545f, 1710f)
            lineTo(x + 485f, 1710f)
            close()
        }
    }
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        shader = LinearGradient(0f, 0f, 0f, 1920f,
            intArrayOf(0x00fff2ca, 0x20fff2ca, 0x05fff2ca, 0), null, Shader.TileMode.CLAMP)
    }

    fun drawParallax(canvas: Canvas, world: FlappyWorld, w: Float, h: Float, scroll: Float, time: Float) {
        if (world.hasStars) {
            fxPaint.color = Color.WHITE
            for (i in starX.indices) {
                fxPaint.alpha = (140 + (sin(time * 3f + i) * 95f).toInt()).coerceIn(60, 255)
                canvas.drawCircle(starX[i], starY[i], starR[i], fxPaint)
            }
            fxPaint.alpha = 255
        }
        val cx = w * 0.78f
        val cy = 290f
        if (world.hasMoon || world.id == 1) {
            celestialMatrix.setTranslate(cx, cy)
            celestialPaint.shader?.setLocalMatrix(celestialMatrix)
            canvas.drawCircle(cx, cy, 150f, celestialPaint)
        }
        if (world.hasMoon) {
            fxPaint.color = if (world.id == 5) 0xFFE9D5FF.toInt() else 0xFFFEF3C7.toInt()
            canvas.drawCircle(cx, cy, 68f, fxPaint)
            fxPaint.color = world.skyTop
            canvas.drawCircle(cx + 24f, cy - 14f, 58f, fxPaint)
        } else if (world.id == 1) {
            fxPaint.color = 0xFFFFF4C2.toInt()
            canvas.drawCircle(cx, cy, 42f, fxPaint)
        }
        if (world.id >= 3) {
            fxPaint.color = if (world.id == 5) 0xff39345b.toInt() else 0xff273746.toInt()
            val offset = (scroll * 0.105f) % 1440f
            canvas.save()
            canvas.translate(-offset, 0f)
            canvas.drawPath(skyline, fxPaint)
            canvas.translate(1440f, 0f)
            canvas.drawPath(skyline, fxPaint)
            canvas.restore()
        }
        drawCloudBand(canvas, w, scroll, world)
        drawHill(canvas, w, h, h - 360f, 120f, 360f, scroll * 0.2f, world.farHill)
        drawHill(canvas, w, h, h - 180f, 75f, 240f, scroll * 0.45f, world.midHill)
        fogMatrix.setTranslate(0f, h - 310f)
        fogPaint.shader?.setLocalMatrix(fogMatrix)
        canvas.drawRect(0f, h - 310f, w, h - 50f, fogPaint)
    }

    fun drawGodRays(canvas: Canvas, world: FlappyWorld, time: Float) {
        if (world.id != 1 && world.id != 2) return
        val x = 875f + sin(time * 0.06f) * 25f
        glowMatrix.setTranslate(x, 360f)
        glowPaint.shader?.setLocalMatrix(glowMatrix)
        canvas.drawCircle(x, 360f, 198f, glowPaint)
        canvas.save()
        canvas.rotate(-13f + sin(time * 0.13f) * 1.8f, x, 360f)
        rayPaint.alpha = (105 + sin(time * 0.37f) * 25).toInt()
        canvas.drawPath(rayPath, rayPaint)
        canvas.restore()
        glowPaint.shader?.setLocalMatrix(null)
    }

    private fun drawCloudBand(canvas: Canvas, w: Float, scroll: Float, world: FlappyWorld) {
        cloudPaint.color = if (world.hasRain) 0x45dbe4ee else 0x55ffffff
        val cycle = w + 420f
        val offset = (scroll * 0.035f) % cycle
        for (i in cloudX.indices) {
            var x = (cloudX[i] - offset) % cycle
            if (x < -220f) x += cycle
            canvas.save()
            canvas.translate(x, cloudY[i])
            canvas.scale(cloudScale[i], cloudScale[i])
            canvas.drawPath(cloudShape, cloudPaint)
            canvas.restore()
        }
    }

    fun drawWeather(canvas: Canvas, world: FlappyWorld, w: Float, h: Float, time: Float) {
        if (!world.hasRain) return
        fxPaint.color = Color.argb(120, 186, 230, 253)
        fxPaint.strokeWidth = 3f
        for (i in rainX.indices) {
            val rx = (rainX[i] - time * 180f) % w
            val x = if (rx < 0f) rx + w else rx
            val y = (rainY[i] + time * 920f) % h
            canvas.drawLine(x, y, x - 14f, y + 36f, fxPaint)
        }
    }

    private fun drawHill(
        canvas: Canvas, w: Float, baseH: Float, topY: Float, amp: Float, segment: Float, offset: Float, color: Int
    ) {
        fxPaint.color = color
        hillPath.reset()
        hillPath.moveTo(0f, baseH)
        val shift = offset % segment
        var x = -segment - shift
        var index = 0
        while (x <= w + segment) {
            val height = if (index % 2 == 0) amp else amp * 0.45f
            hillPath.quadTo(x + segment * 0.5f, topY - height, x + segment, topY + 40f)
            x += segment
            index++
        }
        hillPath.lineTo(w, baseH)
        hillPath.close()
        canvas.drawPath(hillPath, fxPaint)
    }
}
