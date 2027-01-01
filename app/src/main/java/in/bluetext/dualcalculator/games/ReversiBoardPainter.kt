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
import `in`.bluetext.dualcalculator.games.ui.GameTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

internal class ReversiBoardPainter {
    private val cellTint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0bffffff }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1.6f; color = 0x708fe2c2
    }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f; color = 0x8898d2b4.toInt()
    }
    private val black = arrayOf(
        discShader(0xff637080.toInt(), 0xff222b39.toInt(), 0xff090d15.toInt()),
        discShader(0xffa8b4c5.toInt(), 0xff4b5665.toInt(), 0xff18212c.toInt()),
        discShader(0xff829c92.toInt(), 0xff203d37.toInt(), 0xff0b1819.toInt()),
        discShader(0xffb8f5ff.toInt(), 0xff367b91.toInt(), 0xff142d51.toInt())
    )
    private val ivory = arrayOf(
        discShader(0xffffffff.toInt(), 0xffe7e5d7.toInt(), 0xff969a9c.toInt()),
        discShader(0xffffffff.toInt(), 0xffd9e1e8.toInt(), 0xff89929f.toInt()),
        discShader(0xffffffff.toInt(), 0xffe8efde.toInt(), 0xffa1b29d.toInt()),
        discShader(0xffffffff.toInt(), 0xffa4e6f3.toInt(), 0xff4a8ba0.toInt())
    )
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(-10f, -13f, 24f,
            intArrayOf(0xcfffffff.toInt(), 0x38ffffff, 0x00ffffff), null, Shader.TileMode.CLAMP)
    }
    private val lastGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 38f,
            intArrayOf(0x91ffd37b.toInt(), 0x30ffd37b, 0x00ffd37b), null, Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val legalGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 17f,
            intArrayOf(0x9affdf91.toInt(), 0x56ffbd61, 0x00ffbd61), null, Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(300f, 410f, 530f,
            intArrayOf(0x00000000, 0x14020a11, 0x58020810), null, Shader.TileMode.CLAMP)
    }
    private val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(16f, 125f, 560f, 700f,
            intArrayOf(0x12ffffff, 0x02ffffff, 0x0bffffff), null, Shader.TileMode.CLAMP)
    }
    private val resultRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f; color = GameTheme.Amber
    }

    fun background(c: Canvas, phase: Float) {
        vignette.alpha = (210f + 18f * sin(phase * 3.14159f)).toInt()
        c.drawRect(0f, 110f, 600f, 730f, vignette)
        vignette.alpha = 255
        c.drawRect(0f, 120f, 600f, 710f, grain)
    }

    fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean {
        val juice = game.ctx.juice as? GameJuice
        c.save()
        if (juice != null) c.translate(juice.shakeX, juice.shakeY)
        var row = 0
        while (row < 8) {
            var col = 0
            while (col < 8) {
                if ((row + col) % 2 == 0) {
                    val left = 20f + col * 70f
                    val top = 135f + row * 70f
                    c.drawRect(left, top, left + 70f, top + 70f, cellTint)
                }
                col++
            }
            row++
        }
        var line = 0
        while (line <= 8) {
            val pos = 20f + line * 70f
            c.drawLine(pos, 135f, pos, 695f, grid)
            c.drawLine(20f, 135f + line * 70f, 580f, 135f + line * 70f, grid)
            line++
        }
        c.drawRoundRect(20f, 135f, 580f, 695f, 4f, 4f, border)
        drawLegal(game, c)
        var i = 0
        while (i < 64) {
            val piece = game.board.cells[i]
            if (piece != 0) drawDisc(game, c, i, piece, phase)
            i++
        }
        c.restore()
        return true
    }

    private fun drawLegal(game: BoardGame, c: Canvas) {
        var i = 0
        while (i < game.legal.size) {
            val cell = game.legal[i++]
            val x = 20f + (cell % 8 + .5f) * 70f
            val y = 135f + (cell / 8 + .5f) * 70f
            c.save()
            c.translate(x, y)
            c.drawCircle(0f, 0f, 16f, legalGlow)
            fill.color = 0x6cffdf91
            c.drawCircle(0f, 0f, 4.5f, fill)
            c.restore()
        }
        val hint = game.hint
        if (hint >= 0) {
            val x = 20f + (hint % 8 + .5f) * 70f
            val y = 135f + (hint / 8 + .5f) * 70f
            resultRim.strokeWidth = 3f
            c.drawCircle(x, y, 30f, resultRim)
        }
    }

    private fun drawDisc(game: BoardGame, c: Canvas, i: Int, piece: Int, t: Float) {
        val x = 20f + (i % 8 + .5f) * 70f
        val y = 135f + (i / 8 + .5f) * 70f
        val r = 27.5f
        val old = game.round.previous?.cells?.get(i) ?: 0
        val flipping = old != 0 && old != piece && i != game.board.last
        var face = piece
        var squash = 1f
        if (flipping && t < 1f) {
            val last = game.board.last
            val distance = max(abs(i % 8 - last % 8), abs(i / 8 - last / 8))
            val flip = ((t * 1.25f - (distance - 1) * .075f) / .82f).coerceIn(0f, 1f)
            squash = abs(2f * flip - 1f).coerceAtLeast(.035f)
            if (flip < .5f) face = old
        }
        c.save()
        c.translate(x, y)
        if (i == game.board.last) {
            lastGlow.alpha = 190
            c.drawCircle(0f, 0f, 38f, lastGlow)
        }
        c.drawOval(-r, -r + 4f, r, r + 4f, shade)
        c.scale(squash, 1f)
        val material = game.material.coerceIn(0, 3)
        fill.shader = if (face > 0) ivory[material] else black[material]
        fill.color = Color.WHITE
        c.drawCircle(0f, 0f, r, fill)
        fill.shader = null; fill.style = Paint.Style.STROKE
        fill.strokeWidth = 1.4f
        fill.color = if (face > 0) 0x99ffffff.toInt() else 0x889eafc3.toInt()
        c.drawCircle(0f, 0f, r - .7f, fill)
        fill.style = Paint.Style.FILL
        c.drawCircle(-3f, -5f, 7f, highlight)
        c.restore()
    }

    fun finish(game: BoardGame, c: Canvas, elapsed: Long) {
        if (game.board.result == 0) return
        val t = ((elapsed - game.duration).toFloat() / 520f).coerceIn(0f, 1f)
        resultRim.alpha = (55f + 170f * t).toInt()
        resultRim.strokeWidth = 2f + 3f * t
        c.drawRoundRect(13f, 128f, 587f, 702f, 25f, 25f, resultRim)
        resultRim.alpha = 255
    }

    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x73000000 }

    private fun discShader(top: Int, middle: Int, bottom: Int) =
        LinearGradient(-25f, -27f, 25f, 28f,
            intArrayOf(top, middle, bottom), floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
}
