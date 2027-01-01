package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameJuice
import `in`.bluetext.dualcalculator.games.ui.GameTheme
import kotlin.math.abs
import kotlin.math.sin

internal class CheckersBoardPainter {
    private val lightSquare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 70f, 70f,
            intArrayOf(0xffe7c897.toInt(), 0xffc18c56.toInt(), 0xff94633d.toInt()),
            null, Shader.TileMode.CLAMP)
    }
    private val darkSquare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 70f, 70f,
            intArrayOf(0xff74432b.toInt(), 0xff4a291d.toInt(), 0xff281712.toInt()),
            null, Shader.TileMode.CLAMP)
    }
    private val squareRim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f }
    private val darkPieces = arrayOf(
        pieceShader(0xffd8b77f.toInt(), 0xff87582f.toInt()),
        pieceShader(0xffe8e6df.toInt(), 0xff777d88.toInt()),
        pieceShader(0xfff1ead6.toInt(), 0xff9a7b4d.toInt()),
        pieceShader(0xff8ce8fa.toInt(), 0xff14527c.toInt())
    )
    private val redPieces = arrayOf(
        pieceShader(0xffec7770.toInt(), 0xff78242a.toInt()),
        pieceShader(0xffffa49c.toInt(), 0xff862d38.toInt()),
        pieceShader(0xffe99a81.toInt(), 0xff682b32.toInt()),
        pieceShader(0xffff8eae.toInt(), 0xff542579.toInt())
    )
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 40f,
            intArrayOf(0x88ffc85d.toInt(), 0x31ffc85d, 0x00ffc85d), null, Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(-12f, -15f, 25f, 0xbaffffff.toInt(), 0x00ffffff, Shader.TileMode.CLAMP)
    }
    private val aura = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(120f, 155f, 430f,
            intArrayOf(0x263b2620, 0x12351c17, 0x00000000), null, Shader.TileMode.CLAMP)
    }
    private val crown = Path().apply {
        moveTo(-22f, 12f); lineTo(-22f, -11f); lineTo(-11f, 0f)
        lineTo(0f, -20f); lineTo(11f, 0f); lineTo(22f, -11f)
        lineTo(22f, 12f); close()
    }
    private val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xffffd46e.toInt() }
    private val crownRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xfffff2b4.toInt()
    }
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = GameTheme.Amber
    }
    private val trail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = GameTheme.Amber
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    fun background(c: Canvas) {
        aura.color = Color.WHITE
        c.drawRect(0f, 110f, 600f, 720f, aura)
    }
    fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean {
        val juice = game.ctx.juice as? GameJuice
        c.save()
        if (juice != null) c.translate(juice.shakeX, juice.shakeY)
        var row = 0
        while (row < 8) {
            var col = 0
            while (col < 8) {
                val x = 20f + col * 70f
                val y = 135f + row * 70f
                val dark = (row + col) % 2 == 1
                c.save()
                c.translate(x, y)
                c.drawRect(0f, 0f, 70f, 70f, if (dark) darkSquare else lightSquare)
                squareRim.color = if (dark) 0x2affffff else 0x22612818
                c.drawRect(1f, 1f, 69f, 69f, squareRim)
                c.restore()
                col++
            }
            row++
        }
        val selected = game.selected
        if (selected in 0 until 64) {
            val x = 20f + (selected % 8 + .5f) * 70f
            val y = 135f + (selected / 8 + .5f) * 70f
            hint.alpha = (210f * (.7f + .3f * sin(phase * 3.14159f))).toInt()
            c.drawCircle(x, y, 30f, hint)
        }
        if (selected >= 0) {
            var m = 0
            while (m < game.legal.size) {
                val move = game.legal[m++]
                val from = move / 64
                if (from != selected && from != game.board.chain) continue
                val to = move % 64
                val cx = 20f + (to % 8 + .5f) * 70f
                val cy = 135f + (to / 8 + .5f) * 70f
                if (abs(from / 8 - to / 8) == 2) {
                    hint.alpha = 210
                    hint.strokeWidth = 3.2f
                    c.drawCircle(cx, cy, 24.5f, hint)
                } else {
                    hint.style = Paint.Style.FILL
                    hint.alpha = 180
                    c.drawCircle(cx, cy, 6f, hint)
                    hint.style = Paint.Style.STROKE
                }
            }
        }
        drawMoveTrail(game, c, phase)
        var i = 0
        while (i < 64) {
            val piece = game.board.cells[i]
            if (piece != 0) drawPiece(game, c, i, piece, phase)
            i++
        }
        c.restore()
        hint.alpha = 255
        hint.strokeWidth = 3f
        return true
    }
    private fun drawPiece(game: BoardGame, c: Canvas, i: Int, piece: Int, phase: Float) {
        val x = 20f + (i % 8 + .5f) * 70f
        val y = 135f + (i / 8 + .5f) * 70f
        val last = i == game.board.last
        var cx = x
        var cy = y
        if (last && game.board.from >= 0 && phase < 1f) {
            val from = game.board.from
            val t = phase.coerceIn(0f, 1f)
            val sx = 20f + (from % 8 + .5f) * 70f
            cx = sx + (x - sx) * t
            cy -= 13f * sin(t * 3.14159f)
        }
        c.save()
        c.translate(cx, cy)
        if (last) {
            glow.alpha = (145f + 70f * sin(phase * 3.14159f)).toInt()
            c.drawCircle(0f, 0f, 40f, glow)
        }
        val r = 25.8f
        fill.shader = null; fill.color = 0x70000000
        c.drawOval(-r, -r + 5f, r, r + 5f, fill)
        fill.shader = if (piece > 0) redPieces[game.material.coerceIn(0, 3)] else darkPieces[game.material.coerceIn(0, 3)]
        fill.color = Color.WHITE
        c.drawCircle(0f, 0f, r, fill)
        fill.shader = null; fill.style = Paint.Style.STROKE
        fill.strokeWidth = 2f
        fill.color = if (piece > 0) 0xffffb0a0.toInt() else 0xffffe5b0.toInt()
        c.drawCircle(0f, 0f, r - 1f, fill)
        fill.style = Paint.Style.FILL
        c.drawCircle(-4f, -6f, 8f, shine)
        if (abs(piece) == 2) drawCrown(c)
        c.restore()
    }
    private fun drawCrown(c: Canvas) {
        c.save()
        c.scale(.42f, .42f)
        fill.color = 0x883c2412.toInt(); fill.shader = null
        c.save()
        c.translate(2f, 3f)
        c.drawPath(crown, fill)
        c.restore()
        c.drawPath(crown, crownPaint)
        c.drawPath(crown, crownRim)
        c.restore()
    }
    private fun drawMoveTrail(game: BoardGame, c: Canvas, phase: Float) {
        val from = game.board.from
        val to = game.board.last
        if (from < 0 || to < 0 || abs(from % 8 - to % 8) != 2) return
        val ax = 20f + (from % 8 + .5f) * 70f
        val ay = 135f + (from / 8 + .5f) * 70f
        val bx = 20f + (to % 8 + .5f) * 70f
        val by = 135f + (to / 8 + .5f) * 70f
        val alpha = ((1f - phase.coerceIn(0f, 1f)) * 210f).toInt()
        trail.alpha = alpha; trail.strokeWidth = 10f
        c.drawLine((ax + bx) * .5f, (ay + by) * .5f, bx, by, trail)
        trail.strokeWidth = 2.5f
        c.drawLine((ax + bx) * .5f, (ay + by) * .5f, bx, by, trail)
        trail.alpha = 255
    }
    private fun pieceShader(top: Int, bottom: Int) =
        LinearGradient(-28f, -28f, 28f, 32f,
            intArrayOf(top, Color.WHITE, bottom), floatArrayOf(0f, .24f, 1f), Shader.TileMode.CLAMP)
}
