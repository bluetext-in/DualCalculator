package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal class BoardLayout(val wide: Boolean) {
    val width = if (wide) 1120f else 600f
    val height = if (wide) 600f else 860f
    val boardShift = if (wide) -115f else 0f
    val undo = slot(0)
    val hint = slot(1)
    val surface = slot(2)
    val variant = slot(3)

    private fun slot(i: Int) = if (wide) Button(738f + 244f * (i % 2), 244f + 124f * (i / 2), 228f)
        else Button(75f + 150f * i, 794f, 144f)

    class Button(private val x: Float, private val y: Float, width: Float) {
        private val left = x - width / 2
        private val right = x + width / 2
        fun contains(px: Float, py: Float) = px >= left && px < right && py >= y - 48 && py < y + 48
        fun draw(c: Canvas, p: Paint, label: String, enabled: Boolean = true) {
            if (label.isEmpty()) return
            p.color = if (enabled) T.Glass else 0x09ffffff
            c.drawRoundRect(left+3, y - 43, right-3, y + 43, 29f, 29f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.5f
            p.color = T.Border
            c.drawRoundRect(left+3, y - 43, right-3, y + 43, 29f, 29f, p)
            p.style = Paint.Style.FILL
            p.color = if (enabled) Color.WHITE else 0xffacb8ce.toInt()
            c.drawText(label, x, y + p.textSize * .35f, p)
        }
    }

    fun draw(c: Canvas, p: Paint, game: BoardGame) {
        p.color = T.Ink
        p.typeface = T.bold
        p.textSize = if (wide) 32f else 30f
        c.drawText(game.status, if (wide) 860f else 300f, if (wide) 78f else 65f, p)
        p.color = T.Amber
        p.typeface = T.medium
        p.textSize = if (wide) 26f else 22f
        c.drawText(game.session.level.name, if (wide) 860f else 300f, if (wide) 140f else 110f, p)
        p.textSize = if (wide) 30f else 23f
        undo.draw(c, p, "Undo", game.round.previous != null)
        hint.draw(c, p, game.hintLabel.ifEmpty { "Hint" }, game.hintLabel.isNotEmpty())
        surface.draw(c, p, game.materials[game.material])
        variant.draw(c, p, game.options[game.round.variant], game.round.previous == null)
    }
}

internal fun BoardGame.moveAt(x: Float, y: Float): Int? {
    val ux = (x - 20) * rules.width / 560
    val uy = (y - 135) * rules.height / 560
    val col = ux.toInt()
    val cell = uy.toInt() * rules.width + col
    return when (val mode = rules) {
        is CheckerRules -> checkerTap(cell)
        is DotsRules -> mode.edgeAt(ux - .5f, uy - .5f).takeIf { it in legal }
        is LineRules -> if (mode.gravity) legal.firstOrNull { it % rules.width == col } else cell.takeIf { it in legal }
        else -> cell.takeIf { it in legal }
    }
}
