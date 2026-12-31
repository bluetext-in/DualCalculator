package `in`.bluetext.dualcalculator.games.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.LruCache
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

object GameEasing {
    fun easeOutBack(t: Float): Float {
        val c1 = 1.70158f; val c3 = c1 + 1f; val x = t.coerceIn(0f, 1f) - 1f
        return 1f + c3 * x * x * x + c1 * x * x
    }

    fun easeOutElastic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        if (x == 0f || x == 1f) return x
        return 2f.pow(-10f * x) * sin((x * 10f - 0.75f) * (2f * PI.toFloat() / 3f)) + 1f
    }

    fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
    }
}

class TrailBuffer(private val capacity: Int = 14) {
    private val xs = FloatArray(capacity)
    private val ys = FloatArray(capacity)
    private var head = 0
    private var count = 0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun push(x: Float, y: Float) {
        xs[head] = x; ys[head] = y; head = (head + 1) % capacity
        if (count < capacity) count++
    }

    fun clear() { head = 0; count = 0 }

    fun draw(canvas: Canvas, color: Int, baseRadius: Float) {
        if (count == 0) return
        paint.color = color
        for (i in 0 until count) {
            val idx = (head - 1 - i + capacity) % capacity
            val f = 1f - (i.toFloat() / count)
            paint.alpha = (f * 150f).toInt().coerceIn(0, 255)
            canvas.drawCircle(xs[idx], ys[idx], baseRadius * f, paint)
        }
        paint.alpha = 255
    }
}

class SpringValue(initial: Float = 1f) {
    var value = initial; private set
    private var target = initial
    private var velocity = 0f

    fun snap(v: Float) { value = v; target = v; velocity = 0f }
    fun impulse(vel: Float) { velocity += vel }
    fun setTarget(t: Float) { target = t }

    fun update(dt: Float, stiffness: Float = 180f, damping: Float = 14f): Float {
        val force = (target - value) * stiffness
        velocity += (force - velocity * damping) * dt
        value += velocity * dt
        return value
    }
}

object GlowCache {
    private val cache = LruCache<Long, Bitmap>(16)

    fun get(color: Int, radiusPx: Int): Bitmap {
        val r = radiusPx.coerceIn(16, 160)
        val key = (color.toLong() shl 32) or (r.toLong() and 0xFFFFFFFFL)
        cache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(r * 2, r * 2, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                r.toFloat(), r.toFloat(), r.toFloat(),
                intArrayOf(
                    Color.argb(180, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(55, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
        }
        Canvas(bmp).drawCircle(r.toFloat(), r.toFloat(), r.toFloat(), p)
        cache.put(key, bmp)
        return bmp
    }
}
