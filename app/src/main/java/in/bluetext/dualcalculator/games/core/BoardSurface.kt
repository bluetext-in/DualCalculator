package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.sin

internal class BoardSurface {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors = intArrayOf(0xffc58b57.toInt(), 0xff78899c.toInt(), 0xff166548.toInt())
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
        c.drawRoundRect(12f, 127f, 588f, 703f, 12f, 12f, ink)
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
        ink.color = if (game.material == 2) 0x88ffffff.toInt() else 0x99231811.toInt()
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
