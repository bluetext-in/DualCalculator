package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.os.SystemClock
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.DotsRules

internal class DotsBoxesPainter {
    private val p = DotsBoxesPaints()
    private var extraTurnUntil = 0L

    fun flashExtraTurn() {
        extraTurnUntil = SystemClock.uptimeMillis() + 650L
    }

    fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean {
        val mode = game.rules as? DotsRules ?: return false
        val n = (mode.width - 1) / 2
        val step = 560f / n
        val cells = game.board.cells
        val previous = game.round.previous?.cells
        c.drawRoundRect(14f, 129f, 586f, 701f, 22f, 22f, p.fieldLight)
        for (b in mode.boxes.indices) {
            val i = mode.boxes[b]
            val owner = cells[i]
            if (owner == 0) continue
            val row = i / mode.width
            val col = i % mode.width
            val x = 20f + (col - 1) / 2f * step
            val y = 135f + (row - 1) / 2f * step
            val pop = if (previous != null && previous[i] == 0) .62f + .38f * easeOut(phase) else 1f
            val inset = step * .12f
            c.save()
            c.scale(pop, pop, x + step * .5f, y + step * .5f)
            c.drawRoundRect(x + inset + 1f, y + inset + 3f, x + step - inset + 1f, y + step - inset + 3f, step * .1f, step * .1f, p.boxShade)
            p.boxFill.shader = if (owner > 0) p.glassBlue else p.glassRose
            c.drawRoundRect(x + inset, y + inset, x + step - inset, y + step - inset, step * .1f, step * .1f, p.boxFill)
            p.boxFill.shader = null
            p.boxRim.color = if (owner > 0) 0x9989edff.toInt() else 0x99ffb0bb.toInt()
            p.boxRim.strokeWidth = 1.8f
            c.drawRoundRect(x + inset, y + inset, x + step - inset, y + step - inset, step * .1f, step * .1f, p.boxRim)
            p.edgeSheen.strokeWidth = 1.4f
            c.drawLine(x + inset * 2f, y + inset * 1.7f, x + step - inset * 2f, y + inset * 1.7f, p.edgeSheen)
            c.restore()
        }
        for (i in 1 until cells.size step 2) {
            val row = i / mode.width
            val col = i % mode.width
            if (row % 2 == col % 2) continue
            drawEdge(c, mode, i, cells[i], game.hint == i, game.board.last == i, step, phase)
        }
        drawTerminals(c, mode, step)
        drawExtraTurn(game, c)
        return true
    }

    fun finish(game: BoardGame, c: Canvas, elapsed: Long) {
        val mode = game.rules as? DotsRules ?: return
        val before = game.round.previous?.cells ?: return
        val cells = game.board.cells
        val step = 560f / ((mode.width - 1) / 2)
        var order = 0
        for (box in mode.boxes) {
            if (before[box] != 0 || cells[box] == 0) continue
            val age = elapsed - order * 115L
            order++
            if (age !in 0L..560L) continue
            val t = age / 560f
            val row = box / mode.width
            val col = box % mode.width
            val x = 20f + (col - 1) / 2f * step + step * .5f
            val y = 135f + (row - 1) / 2f * step + step * .5f
            p.wave.color = Color.argb(((1f - t) * 210f).toInt(), 255, 218, 106)
            p.wave.strokeWidth = step * .035f
            c.drawCircle(x, y, step * (.12f + .67f * t), p.wave)
        }
    }

    private fun drawTerminals(c: Canvas, mode: DotsRules, step: Float) {
        val radius = (step * .075f).coerceIn(4.2f, 9f)
        for (row in 0..mode.width step 2) for (col in 0..mode.width step 2) {
            val x = 20f + col / 2f * step
            val y = 135f + row / 2f * step
            setRadial(p.terminalFalloff, x + .6f, y + 1.5f, radius * 1.7f)
            p.terminalShadow.shader = p.terminalFalloff
            c.drawCircle(x + .6f, y + 1.5f, radius * 1.7f, p.terminalShadow)
            setRadial(p.terminalMetal, x, y, radius)
            p.terminal.shader = p.terminalMetal
            c.drawCircle(x, y, radius, p.terminal)
            setRadial(p.terminalGlint, x, y, radius)
            p.terminalShine.shader = p.terminalGlint
            c.drawCircle(x, y, radius, p.terminalShine)
        }
        p.terminal.shader = null
        p.terminalShine.shader = null
        p.terminalShadow.shader = null
    }

    private fun drawEdge(c: Canvas, mode: DotsRules, i: Int, owner: Int, isHint: Boolean, isLast: Boolean, step: Float, phase: Float) {
        val row = i / mode.width
        val col = i % mode.width
        val horizontal = row % 2 == 0
        var x1: Float
        var y1: Float
        var x2: Float
        var y2: Float
        if (horizontal) {
            y1 = 135f + row / 2f * step
            y2 = y1
            x1 = 20f + (col - 1) / 2f * step
            x2 = x1 + step
        } else {
            x1 = 20f + col / 2f * step
            x2 = x1
            y1 = 135f + (row - 1) / 2f * step
            y2 = y1 + step
        }
        val progress = if (isLast && owner != 0) easeOut(phase) else 1f
        val midX = (x1 + x2) * .5f
        val midY = (y1 + y2) * .5f
        if (progress < 1f) {
            if (horizontal) { x1 = midX - step * .5f * progress; x2 = midX + step * .5f * progress }
            else { y1 = midY - step * .5f * progress; y2 = midY + step * .5f * progress }
        }
        p.guide.strokeWidth = step * .075f
        c.drawLine(x1, y1, x2, y2, p.guide)
        if (owner == 0 && !isHint) {
            p.guide.strokeWidth = step * .022f
            p.guide.color = 0x995c7188.toInt()
            c.drawLine(x1, y1, x2, y2, p.guide)
            p.guide.color = 0x883b526d.toInt()
            return
        }
        val shader = if (isHint) p.hint else if (owner > 0) p.playerOne else p.playerTwo
        p.glow.color = if (isHint) 0xffffd875.toInt() else if (owner > 0) 0xff53d8ff.toInt() else 0xffff718b.toInt()
        p.glow.alpha = if (isLast) 155 else 112
        p.glow.strokeWidth = step * .28f
        c.drawLine(x1, y1, x2, y2, p.glow)
        p.edge.shader = shader
        p.edge.strokeWidth = step * .105f
        c.drawLine(x1, y1, x2, y2, p.edge)
        p.edge.shader = null
        p.edgeSheen.strokeWidth = step * .024f
        c.drawLine(x1, y1, x2, y2, p.edgeSheen)
    }

    private fun drawExtraTurn(game: BoardGame, c: Canvas) {
        val remaining = extraTurnUntil - SystemClock.uptimeMillis()
        if (remaining <= 0L || game.board.result != 0) return
        val alpha = (remaining * 255L / 650L).toInt().coerceIn(0, 255)
        val x = if (game.ui.wide) 860f else 300f
        val y = if (game.ui.wide) 665f else 755f
        p.extraTurnPlate.alpha = alpha
        p.extraTurnText.alpha = alpha
        c.drawRoundRect(x - 92f, y - 19f, x + 92f, y + 19f, 18f, 18f, p.extraTurnPlate)
        c.drawText("EXTRA TURN", x, y + 6f, p.extraTurnText)
        p.extraTurnPlate.alpha = 255
        p.extraTurnText.alpha = 255
    }

    private fun setRadial(shader: Shader, x: Float, y: Float, radius: Float) {
        p.matrix.setScale(radius, radius)
        p.matrix.postTranslate(x, y)
        shader.setLocalMatrix(p.matrix)
    }

    private fun easeOut(t: Float) = 1f - (1f - t.coerceIn(0f, 1f)).let { it * it * it }
}
