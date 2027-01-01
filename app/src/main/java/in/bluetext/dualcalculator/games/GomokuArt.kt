package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import `in`.bluetext.dualcalculator.games.core.BoardArtist
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameJuice
import `in`.bluetext.dualcalculator.games.core.LineRules
import kotlin.math.sin

internal class GomokuArt : BoardArtist {
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val boardLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            18f, 130f, 570f, 690f,
            intArrayOf(0x26fff2c7, 0x0bfff2c7, 0x00fff2c7), null, Shader.TileMode.CLAMP
        )
    }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x77000000 }
    private val stone = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val marker = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val winGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x77ffd369
        strokeCap = Paint.Cap.ROUND
    }
    private val winCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xffffe5a3.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val matrix = Matrix()
    private val black = RadialGradient(
        -.3f, -.38f, 1.55f,
        intArrayOf(0xff778394.toInt(), 0xff303844.toInt(), 0xff080b12.toInt()),
        floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP
    )
    private val ivory = RadialGradient(
        -.3f, -.38f, 1.55f,
        intArrayOf(0xffffffff.toInt(), 0xffece8dd.toInt(), 0xff928d84.toInt()),
        floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP
    )
    private val glint = RadialGradient(
        -.34f, -.4f, .72f,
        intArrayOf(0xbaffffff.toInt(), 0x45ffffff, 0x00ffffff),
        floatArrayOf(0f, .42f, 1f), Shader.TileMode.CLAMP
    )
    private val softShadow = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x55000000, 0x25000000, 0x00000000),
        floatArrayOf(0f, .58f, 1f), Shader.TileMode.CLAMP
    )

    override fun onMove(game: BoardGame, juice: GameJuice) {
        super.onMove(game, juice)
        val n = game.rules.width
        val step = 560f / n
        val index = game.board.last
        val x = 20f + (index % n + .5f) * step
        val y = 135f + (index / n + .5f) * step
        juice.burst(x, y, if (game.board.cells[index] > 0) 0xff263044.toInt() else 0xfffff1d5.toInt(), 6)
        game.ctx.audio.playSfx("place")
        if (game.board.result == 1 || game.board.result == -1) {
            game.ctx.audio.playSfx("combo", 3)
            juice.popup("FIVE!", 300f, 420f, 0xffffdf8a.toInt())
        }
    }

    override fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean {
        if (game.gameId != "gomoku") return false
        val n = game.rules.width
        val step = 560f / n
        val left = 20f + step * .5f
        val top = 135f + step * .5f
        val span = step * (n - 1)
        c.drawRoundRect(14f, 129f, 586f, 701f, 22f, 22f, boardLight)
        grid.color = when (game.material) {
            1 -> 0x777c8995
            2 -> 0x779ce0c4
            3 -> 0x77ffffff
            else -> 0x88331d0d.toInt()
        }
        grid.strokeWidth = if (game.material == 3) 1.15f else 1.8f
        for (i in 0 until n) {
            val x = left + i * step
            val y = top + i * step
            c.drawLine(x, top, x, top + span, grid)
            c.drawLine(left, y, left + span, y, grid)
        }
        grid.style = Paint.Style.FILL
        grid.color = if (game.material == 3) 0xffd8e8fa.toInt() else 0xff362315.toInt()
        for (row in 3..11 step 4) for (col in 3..11 step 4) {
            c.drawCircle(left + col * step, top + row * step, 3.8f, grid)
        }
        grid.style = Paint.Style.STROKE
        val radius = step * .43f
        val cells = game.board.cells
        for (i in cells.indices) {
            val piece = cells[i]
            if (piece == 0) continue
            val x = left + i % n * step
            val y = top + i / n * step
            val last = i == game.board.last
            val bounce = if (last) easeOutBack(phase) else 1f
            val sx = if (last) .82f + .18f * bounce else 1f
            val sy = if (last) 1.12f - .12f * bounce else 1f
            c.save()
            c.scale(sx, sy, x, y)
            if (last) {
                marker.color = 0x66ffd36b
                marker.strokeWidth = 2.2f
                c.drawCircle(x, y, radius * 1.42f, marker)
            }
            setRadial(softShadow, x + 1.2f, y + 3f, radius * 1.55f)
            shadow.shader = softShadow
            c.drawCircle(x + 1.2f, y + 3f, radius * 1.55f, shadow)
            shadow.shader = null
            drawLitStone(c, x, y, radius, if (piece > 0) black else ivory)
            if (last) {
                marker.color = 0xffff665d.toInt()
                marker.style = Paint.Style.FILL
                c.drawCircle(x, y, 4.2f, marker)
                marker.style = Paint.Style.STROKE
            }
            c.restore()
        }
        return true
    }

    override fun finish(game: BoardGame, c: Canvas, elapsed: Long) {
        val line = (game.rules as? LineRules)?.winningLine(game.board) ?: return
        val n = game.rules.width
        val step = 560f / n
        val left = 20f + step * .5f
        val top = 135f + step * .5f
        val first = line[0]
        val last = line[line.lastIndex]
        val x1 = left + first % n * step
        val y1 = top + first / n * step
        val x2 = left + last % n * step
        val y2 = top + last / n * step
        val sweep = (elapsed / 620f).coerceIn(0f, 1f)
        val endX = x1 + (x2 - x1) * sweep
        val endY = y1 + (y2 - y1) * sweep
        winGlow.strokeWidth = 12f + 2f * sin(elapsed * .012f)
        winCore.strokeWidth = 3f
        c.drawLine(x1, y1, endX, endY, winGlow)
        c.drawLine(x1, y1, endX, endY, winCore)
    }

    private fun drawLitStone(c: Canvas, x: Float, y: Float, radius: Float, shader: Shader) {
        setRadial(shader, x, y, radius)
        stone.shader = shader
        c.drawCircle(x, y, radius, stone)
        setRadial(glint, x, y, radius)
        highlight.shader = glint
        c.drawCircle(x, y, radius, highlight)
        stone.shader = null
        highlight.shader = null
    }

    private fun setRadial(shader: Shader, x: Float, y: Float, radius: Float) {
        matrix.setScale(radius, radius)
        matrix.postTranslate(x, y)
        shader.setLocalMatrix(matrix)
    }

    private fun easeOutBack(t: Float): Float {
        val x = t.coerceIn(0f, 1f) - 1f
        return 1f + 2.70158f * x * x * x + 1.70158f * x * x
    }
}
