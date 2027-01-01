package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader

internal class AlienWaveArt {
    private val sky = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 450f,
            intArrayOf(0xFF050913.toInt(), 0xFF101B33.toInt(), 0xFF101528.toInt()),
            floatArrayOf(0f, .68f, 1f), Shader.TileMode.CLAMP)
    }
    private val planet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(510f, 104f, 138f,
            intArrayOf(0xFF41638A.toInt(), 0xFF253C63.toInt(), 0xFF0A1223.toInt()),
            floatArrayOf(.58f, .83f, 1f), Shader.TileMode.CLAMP)
    }
    private val horizon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 332f, 0f, 412f,
            intArrayOf(0x00FF65C8.toInt(), 0x663ABDF2.toInt(), 0x003ABDF2.toInt()),
            floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
    }
    private val starsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD7EEFF.toInt() }
    private val alienGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FF4FA3.toInt() }
    private val alienBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 30f, 20f,
            intArrayOf(0xFFFFB5DE.toInt(), 0xFFFF4FA3.toInt(), 0xFF9D286E.toInt()),
            floatArrayOf(0f, .55f, 1f),
            Shader.TileMode.CLAMP)
    }
    private val bossBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 46f,
            intArrayOf(0xFFFFAD72.toInt(), 0xFFEB335F.toInt(), 0xFF701B55.toInt()),
            floatArrayOf(0f, .5f, 1f),
            Shader.TileMode.CLAMP)
    }
    private val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF4A3.toInt() }
    private val shipGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6650FA7B.toInt() }
    private val shipBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 20f,
            intArrayOf(0xFFB5FFCB.toInt(), 0xFF50FA7B.toInt(), 0xFF178F78.toInt()),
            floatArrayOf(0f, .52f, 1f),
            Shader.TileMode.CLAMP)
    }
    private val boltGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(170, 255, 242, 122)
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
    }
    private val boltCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFCB.toInt()
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
    }
    private val bombGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88FF405D.toInt() }
    private val bombCore = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF667A.toInt() }
    private val armor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAAFFE8A3.toInt()
        strokeWidth = 2f
    }
    private val alien = Path().apply {
        moveTo(1f, 5f); lineTo(6f, 5f); lineTo(9f, 1f); lineTo(13f, 5f)
        lineTo(17f, 5f); lineTo(21f, 1f); lineTo(24f, 5f); lineTo(29f, 5f)
        lineTo(27f, 16f); lineTo(23f, 18f); lineTo(7f, 18f); lineTo(3f, 16f); close()
    }
    private val ship = Path().apply {
        moveTo(0f, 15f); lineTo(12f, 11f); lineTo(16f, 0f); lineTo(20f, 11f)
        lineTo(32f, 15f); lineTo(25f, 19f); lineTo(7f, 19f); close()
    }
    private val starX = FloatArray(80) { ((it * 197) % 596).toFloat() }
    private val starY = FloatArray(80) { ((it * 79 + 17) % 446).toFloat() }
    private val starDepth = FloatArray(80) { .5f + (it % 3) * .5f }

    fun drawBackground(canvas: Canvas, scroll: Float) {
        canvas.drawRect(0f, 0f, 600f, 450f, sky)
        canvas.drawCircle(510f, 104f, 138f, planet)
        canvas.drawRect(0f, 332f, 600f, 412f, horizon)
        for (i in starX.indices) {
            starsPaint.alpha = (72 + starDepth[i].toInt() * 48).coerceAtMost(220)
            canvas.drawCircle(starX[i], (starY[i] + scroll * starDepth[i]) % 450f,
                starDepth[i] * .65f, starsPaint)
        }
        starsPaint.alpha = 255
    }

    fun drawShip(canvas: Canvas, x: Float, y: Float, phase: Float, visible: Boolean) {
        if (!visible) return
        canvas.drawOval(x - 5f, y + 14f, x + 37f, y + 23f, shipGlow)
        canvas.save()
        canvas.translate(x, y)
        canvas.drawPath(ship, shipBody)
        canvas.drawCircle(16f, 8f, 2.4f, eye)
        if (phase > 0f) {
            shipGlow.alpha = (90f + phase * 100f).toInt().coerceIn(0, 190)
            canvas.drawOval(12f, 18f, 20f, 25f, shipGlow)
            shipGlow.alpha = 102
        }
        canvas.restore()
    }

    fun drawAlien(canvas: Canvas, x: Float, y: Float, width: Float, height: Float, boss: Boolean, flash: Float, hp: Int) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(width / 30f, height / 18f)
        if (boss) {
            canvas.drawRoundRect(-3f, -4f, 33f, 22f, 7f, 7f, alienGlow)
            canvas.drawPath(alien, bossBody)
            for (i in 1..4) canvas.drawLine(i * 6f, 6f, i * 6f, 16f, armor)
            canvas.drawCircle(15f, 10f, 2.8f, eye)
        } else {
            alienGlow.alpha = if (flash > 0f) 200 else 104
            canvas.drawPath(alien, alienGlow)
            canvas.drawPath(alien, if (flash > 0f) eye else alienBody)
            canvas.drawCircle(10f, 10f, 1.7f, eye)
            canvas.drawCircle(20f, 10f, 1.7f, eye)
        }
        canvas.restore()
    }

    fun drawLaser(canvas: Canvas, x: Float, y: Float) {
        canvas.drawLine(x, y, x, y + 8f, boltGlow)
        canvas.drawLine(x, y, x, y + 8f, boltCore)
    }

    fun drawBomb(canvas: Canvas, x: Float, y: Float) {
        canvas.drawCircle(x, y + 4f, 6f, bombGlow)
        canvas.drawRoundRect(x - 2f, y, x + 2f, y + 10f, 2f, 2f, bombCore)
    }
}
