package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.BitmapShader
import android.graphics.Bitmap
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import kotlin.math.sin

internal class BoardSurface(game: BoardGame) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors = intArrayOf(0xffc58b57.toInt(), 0xff78899c.toInt(), 0xff166548.toInt(),0xff142139.toInt())
    private val glass = LinearGradient(12f,127f,555f,730f,
        intArrayOf(0xff264766.toInt(),0xff13223d.toInt(),0xff12182c.toInt(),0xff342044.toInt()),null,Shader.TileMode.CLAMP)
    private val coat = LinearGradient(24f,155f,345f,757f,
        intArrayOf(0x27ffffff,0x08ffffff,0x03ffffff,0x17ffffff,0x00ffffff),
        floatArrayOf(0f,.27f,.28f,.53f,.535f),Shader.TileMode.CLAMP)
    private val vignette = RadialGradient(305f,389f,400f,0,0x60000511,Shader.TileMode.CLAMP)
    private var textures = emptyArray<BitmapShader>()
    init {
        (game.context as `in`.bluetext.dualcalculator.GamesActivity).lifecycleScope.launch {
            textures = withContext(Dispatchers.Default) {
                Array(3) { style ->
                    val rng = kotlin.random.Random(171+style)
                    val pixels = IntArray(256*256) { i ->
                        val x = i%256
                        val y = i/256
                        val v = when (style) {
                            0 -> sin(.38f*y + sin(x*.049f)*2 + sin(y*.098f)*2)
                            1 -> sin(x*.098f + y*.049f + 2*sin(y*.074f))
                            else -> 0f
                        }
                        T.tint(if (v+ rng.nextFloat()-.5f > 0) T.Ink else T.Night,rng.nextInt(10,26))
                    }
                    BitmapShader(Bitmap.createBitmap(pixels,256,256,Bitmap.Config.ARGB_8888),
                        Shader.TileMode.MIRROR,Shader.TileMode.MIRROR)
                }
            }
            game.invalidate()
        }
    }
    private val grain = Path().apply {
        for (i in 0..44) {
            val y = 135f + i * 13f
            val bend = 23f * sin(i * .76f)
            moveTo(12f, y)
            cubicTo(192f, y + bend, 330f, y - bend, 588f, y + 5f)
        }
    }
    private val veins = Path().apply {
        for (i in 0..15) {
            val x = i * 54f - 240f
            moveTo(x, 127f)
            lineTo(x + 115f, 302f)
            lineTo(x + 84f + i * 3f, 365f)
            lineTo(x + 230f, 703f)
        }
    }
    private val weave = Path().apply {
        for (i in 0..72) {
            val offset = i * 8f
            moveTo(12f + offset, 127f)
            lineTo(12f + offset, 703f)
            moveTo(12f, 127f + offset)
            lineTo(588f, 127f + offset)
        }
    }

    fun draw(c: Canvas, material: Int) {
        ink.color = colors[material]
        ink.shader = if (material == 3) glass else null
        c.drawRoundRect(12f, 127f, 588f, 703f, 24f, 24f, ink)
        ink.shader = textures.getOrNull(material) ?: coat
        c.drawRoundRect(12f,127f,588f,703f,24f,24f,ink)
        ink.shader = if (material == 2) vignette else coat
        c.drawRoundRect(12f,127f,588f,703f,24f,24f,ink)
        ink.shader = null
        ink.style = Paint.Style.STROKE
        ink.strokeWidth = 2f
        ink.color = 0x55ffffff
        c.drawRoundRect(12f,127f,588f,703f,24f,24f,ink)
        ink.style = Paint.Style.FILL
        if (material == 3) return
        c.save()
        c.clipRect(16f, 131f, 584f, 699f)
        ink.style = Paint.Style.STROKE
        ink.strokeWidth = if (material == 2) 1f else 2f
        ink.color = if (material == 0) 0x2250200b else 0x17ffffff
        c.drawPath(when (material) { 0 -> grain; 1 -> veins; else -> weave }, ink)
        ink.style = Paint.Style.FILL
        c.restore()
    }

    fun gomoku(c: Canvas, game: BoardGame, t: Float) {
        val n = game.rules.width
        val step = 560f / n
        val left = 20f + step / 2
        val top = 135f + step / 2
        val span = step * (n - 1)
        ink.strokeWidth = 1.5f
        ink.color = if (game.material >= 2) 0x88ffffff.toInt() else 0x99231811.toInt()
        for (i in 0 until n) {
            val x = left + i * step
            val y = top + i * step
            c.drawLine(x, top, x, top + span, ink)
            c.drawLine(left, y, left + span, y, ink)
        }
        for (x in 3..11 step 4) for (y in 3..11 step 4) {
            c.drawCircle(left + x * step, top + y * step, 4f, ink)
        }
        val radius = step * .43f
        for (i in game.board.cells.indices) {
            val piece = game.board.cells[i]
            if (piece == 0 && i != game.hint) continue
            val x = left + i % n * step
            val y = top + i / n * step
            if (piece == 0) {
                ink.color = 0xffffdf5d.toInt()
                ink.style = Paint.Style.STROKE
                ink.strokeWidth = 4f
                c.drawCircle(x, y, radius, ink)
                ink.style = Paint.Style.FILL
                continue
            }
            val last = i == game.board.last
            val lift = when {
                !last || t >= 1f -> 0f
                t < .4f -> radius * (1f - t * t / .16f)
                else -> radius * .45f * sin((t - .4f) * 5.236f)
            }
            ink.color = 0x55000000
            c.drawCircle(x + 1f, y + 3f, radius, ink)
            ink.color = if (piece == 1) 0xff141925.toInt() else 0xfffff8e9.toInt()
            c.drawCircle(x, y - lift, radius, ink)
            ink.color = 0x44ffffff
            c.drawCircle(x - radius * .32f, y - lift - radius * .36f, radius * .28f, ink)
            if (last) {
                ink.color = 0xffee4949.toInt()
                c.drawCircle(x, y - lift, 4.5f, ink)
            }
        }
    }
}
