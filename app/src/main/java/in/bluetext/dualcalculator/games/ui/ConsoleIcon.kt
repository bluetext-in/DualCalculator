package `in`.bluetext.dualcalculator.games.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

internal enum class Glyph {
    BACK, NEXT, HOME, LIBRARY, SAVED, PROFILE, PAUSE, SETTINGS, PLAY, RETRY, STAR, COIN, TROPHY, CHECK, CLOSE, SEARCH, LOCK
}

/** Original 24-unit monoline paths, prepared once rather than parsed or shaped while drawing. */
internal object ConsoleIcon {
    private val paths = Glyph.entries.map { glyph ->
        Path().apply {
            fun stroke(vararg coords: Int) {
                moveTo(coords[0].toFloat(), coords[1].toFloat())
                for (i in 2 until coords.size step 2) lineTo(coords[i].toFloat(), coords[i+1].toFloat())
            }
            fun ring(x: Float, y: Float, r: Float) = addCircle(x, y, r, Path.Direction.CW)
            when (glyph) {
                Glyph.BACK -> stroke(15,4,7,12,15,20)
                Glyph.NEXT -> stroke(9,4,17,12,9,20)
                Glyph.HOME -> stroke(3,10,12,3,21,10,21,21,15,21,15,14,9,14,9,21,3,21,3,10)
                Glyph.LIBRARY -> for (x in 3..14 step 11) for (y in 3..14 step 11)
                    addRoundRect(x.toFloat(),y.toFloat(),x+7f,y+7f,1.7f,1.7f,Path.Direction.CW)
                Glyph.SAVED -> stroke(5,3,19,3,19,21,12,16,5,21,5,3)
                Glyph.PROFILE -> {
                    ring(12f,7f,4f); moveTo(3f,21f); cubicTo(3f,11f,21f,11f,21f,21f)
                }
                Glyph.PAUSE -> {
                    addRoundRect(5f,4f,9f,20f,1f,1f,Path.Direction.CW)
                    addRoundRect(15f,4f,19f,20f,1f,1f,Path.Direction.CW)
                }
                Glyph.SETTINGS -> {
                    stroke(3,6,8,6); ring(11f,6f,3f); stroke(14,6,21,6)
                    stroke(3,17,13,17); ring(16f,17f,3f); stroke(19,17,21,17)
                }
                Glyph.PLAY -> { stroke(6,3,21,12,6,21); close() }
                Glyph.RETRY -> { addArc(4f,4f,20f,20f,-140f,285f); stroke(3,3,3,10,10,10) }
                Glyph.STAR -> {
                    for (i in 0..9) {
                        val a = (i * .2f - .5f) * Math.PI.toFloat()
                        val r = if (i % 2 == 0) 10f else 4.9f
                        if (i == 0) moveTo(12f,2f) else lineTo(12f + cos(a)*r,12f + sin(a)*r)
                    }
                    close()
                }
                Glyph.COIN -> { ring(12f,12f,9f); stroke(12,7,16,12,12,17,8,12,12,7) }
                Glyph.TROPHY -> {
                    stroke(6,4,18,4,18,9); quadTo(18f,15f,12f,16f); quadTo(6f,15f,6f,9f); lineTo(6f,4f)
                    stroke(6,6,2,6,3,11,7,12); stroke(18,6,22,6,21,11,17,12)
                    stroke(12,16,12,21); stroke(7,21,17,21)
                }
                Glyph.CHECK -> stroke(3,12,9,18,21,5)
                Glyph.CLOSE -> { stroke(5,5,19,19); stroke(5,19,19,5) }
                Glyph.SEARCH -> { ring(10f,10f,7f); stroke(15,15,21,21) }
                Glyph.LOCK -> {
                    addRoundRect(5f,10f,19f,21f,2f,2f,Path.Direction.CW)
                    moveTo(8f,10f); cubicTo(8f,0f,16f,0f,16f,10f)
                }
            }
        }
    }.toTypedArray()

    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    fun draw(c: Canvas, icon: Glyph, x: Float, y: Float, size: Float, color: Int, filled: Boolean = false) {
        c.save()
        c.translate(x - size/2, y - size/2)
        c.scale(size/24, size/24)
        pen.color = color
        pen.style = if (filled || icon == Glyph.PLAY || icon == Glyph.PAUSE) Paint.Style.FILL else Paint.Style.STROKE
        c.drawPath(paths[icon.ordinal], pen)
        c.restore()
    }
}

internal class IconView(ctx: Context, private val glyph: Glyph, private val ink: Int) : View(ctx) {
    override fun onDraw(canvas: Canvas) =
        ConsoleIcon.draw(canvas, glyph, width*.5f, height*.5f, minOf(width,height)*.62f, ink)
}

internal class GlyphLayer(
    private val icon: Glyph, private val color: Int, private val side: Float, private val centered: Boolean
) : android.graphics.drawable.Drawable() {
    override fun draw(canvas: Canvas) {
        ConsoleIcon.draw(canvas,icon,if (centered) bounds.exactCenterX() else bounds.left + side,
            bounds.exactCenterY(),side,color)
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: android.graphics.ColorFilter?) = Unit
    @Deprecated("Drawable opacity is no longer used")
    override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
}
