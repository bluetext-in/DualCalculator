package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameJuice
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

internal class ConnectFourBoardPainter {
    private val field = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(16f, 160f, 570f, 668f,
            intArrayOf(0xff48a7ff.toInt(), 0xff1460c8.toInt(), 0xff0a2b78.toInt()),
            null, Shader.TileMode.CLAMP)
    }
    private val panelRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = 0x99bfeeff.toInt()
    }
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88051436.toInt() }
    private val slot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(-10f, -13f, 37f,
            intArrayOf(0xff020914.toInt(), 0xff08172b.toInt(), 0xff19365b.toInt()),
            null, Shader.TileMode.CLAMP)
    }
    private val slotRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f; color = 0x883f86de.toInt()
    }
    private val redDiscs = arrayOf(
        discShader(0xffffa0a5.toInt(), 0xffed4557.toInt(), 0xff762334.toInt()),
        discShader(0xffffcbc6.toInt(), 0xffca4a55.toInt(), 0xff5e2430.toInt()),
        discShader(0xfffaa28f.toInt(), 0xffbf3c48.toInt(), 0xff5f202a.toInt()),
        discShader(0xffff94bb.toInt(), 0xffc33974.toInt(), 0xff4b1c54.toInt())
    )
    private val goldDiscs = arrayOf(
        discShader(0xfffff3a8.toInt(), 0xffffca49.toInt(), 0xffa75a20.toInt()),
        discShader(0xffffffec.toInt(), 0xffd8bb74.toInt(), 0xff79623b.toInt()),
        discShader(0xfffff2c4.toInt(), 0xffe4bd5a.toInt(), 0xff967039.toInt()),
        discShader(0xffb8f5ff.toInt(), 0xff43c8e6.toInt(), 0xff18527e.toInt())
    )
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gloss = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(-10f, -15f, 23f, 0xd9ffffff.toInt(), 0x00ffffff, Shader.TileMode.CLAMP)
    }
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 39f,
            intArrayOf(0x88ffffff.toInt(), 0x22ffffff, 0x00ffffff), null, Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val atmosphere = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(530f, 190f, 430f,
            intArrayOf(0x182987ff, 0x0b29245c, 0x00000000), null, Shader.TileMode.CLAMP)
    }
    private val winGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = 0x99ffd975.toInt()
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val winCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = 0xffffe8a1.toInt()
    }
    private var x0 = 0f
    private var y0 = 0f
    private var x1 = 0f
    private var y1 = 0f

    fun background(c: Canvas, phase: Float) {
        atmosphere.alpha = (190f + 18f * sin(phase * 3.14159f)).toInt()
        c.drawRect(0f, 120f, 600f, 730f, atmosphere)
        atmosphere.alpha = 255
    }

    fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean {
        val shake = game.ctx.juice as? GameJuice
        c.save()
        if (shake != null) c.translate(shake.shakeX, shake.shakeY)
        c.drawRoundRect(12f, 157f, 588f, 673f, 36f, 36f, shade)
        c.drawRoundRect(12f, 155f, 588f, 669f, 34f, 34f, field)
        c.drawRoundRect(12f, 155f, 588f, 669f, 34f, 34f, panelRim)
        var row = 0
        while (row < 6) {
            var col = 0
            while (col < 7) {
                val x = 60f + col * 80f
                val y = 215f + row * 80f
                c.save()
                c.translate(x, y)
                c.drawCircle(0f, 4f, 35f, shade)
                c.drawCircle(0f, 0f, 34f, slot)
                c.drawCircle(0f, 0f, 34f, slotRim)
                val i = row * 7 + col
                val player = game.board.cells[i]
                if (player != 0) drawDisc(c, game, i, player, phase)
                c.restore()
                col++
            }
            row++
        }
        c.restore()
        return true
    }

    private fun drawDisc(c: Canvas, game: BoardGame, i: Int, player: Int, phase: Float) {
        val material = game.material.coerceIn(0, 3)
        val radius = 29f
        var y = 0f
        val last = i == game.board.last
        if (last && phase < 1f) {
            val row = i / 7
            val fall = 1f - (1f - phase) * (1f - phase)
            y = -row * 80f * (1f - fall)
            if (phase > .78f) {
                val bounce = (1f - phase) / .22f
                y += sin((phase - .78f) * 3.14159f / .22f) * 4f * bounce
            }
        }
        if (last) {
            halo.alpha = (155f + 80f * sin(phase * 3.14159f)).toInt()
            c.drawCircle(0f, y, 38f, halo)
            halo.alpha = 255
        }
        fill.shader = null; fill.color = 0x6c020817
        c.drawOval(-radius, y - radius + 5f, radius, y + radius + 5f, fill)
        fill.shader = if (player > 0) redDiscs[material] else goldDiscs[material]
        fill.color = Color.WHITE
        c.drawCircle(0f, y, radius, fill)
        fill.shader = null; fill.style = Paint.Style.STROKE; fill.strokeWidth = 2f
        fill.color = if (player > 0) 0xffffc1c2.toInt() else 0xfffff3c2.toInt()
        c.drawCircle(0f, y, radius - 1f, fill)
        fill.style = Paint.Style.FILL
        c.drawCircle(-7f, y - 9f, 13f, gloss)
    }

    fun finish(game: BoardGame, c: Canvas, elapsed: Long) {
        if (game.board.result == 0 || game.board.result == 2 || !findWinningRun(game)) return
        val progress = ((elapsed - game.duration).toFloat() / 500f).coerceIn(0f, 1f)
        val endX = x0 + (x1 - x0) * progress
        val endY = y0 + (y1 - y0) * progress
        val shake = game.ctx.juice as? GameJuice
        c.save()
        if (shake != null) c.translate(shake.shakeX, shake.shakeY)
        winGlow.strokeWidth = 22f
        c.drawLine(x0, y0, endX, endY, winGlow)
        winCore.strokeWidth = 7f
        c.drawLine(x0, y0, endX, endY, winCore)
        c.restore()
    }

    private fun findWinningRun(game: BoardGame): Boolean {
        val last = game.board.last
        if (last < 0) return false
        val player = game.board.result
        val row = last / 7
        val col = last % 7
        var d = 0
        while (d < 4) {
            val dx = if (d == 0 || d == 2 || d == 3) 1 else 0
            val dy = if (d == 1 || d == 2) 1 else if (d == 3) -1 else 0
            var back = 0
            var x = col - dx
            var y = row - dy
            while (x in 0..6 && y in 0..5 && game.board.cells[y * 7 + x] == player) {
                back++; x -= dx; y -= dy
            }
            var front = 0
            x = col + dx; y = row + dy
            while (x in 0..6 && y in 0..5 && game.board.cells[y * 7 + x] == player) {
                front++; x += dx; y += dy
            }
            if (back + front + 1 >= 4) {
                val firstBack = min(back, 3)
                val forward = 3 - firstBack
                x0 = 60f + (col - dx * firstBack) * 80f
                y0 = 215f + (row - dy * firstBack) * 80f
                x1 = 60f + (col + dx * forward) * 80f
                y1 = 215f + (row + dy * forward) * 80f
                return true
            }
            d++
        }
        return false
    }

    private fun discShader(top: Int, middle: Int, bottom: Int) =
        LinearGradient(-25f, -27f, 25f, 29f,
            intArrayOf(top, middle, bottom), floatArrayOf(0f, .43f, 1f), Shader.TileMode.CLAMP)
}
