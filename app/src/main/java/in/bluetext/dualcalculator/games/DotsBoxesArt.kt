package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.core.BoardArtist
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.DotsRules
import `in`.bluetext.dualcalculator.games.core.GameJuice

internal class DotsBoxesArt : BoardArtist {
    private val painter = DotsBoxesPainter()

    override fun onMove(game: BoardGame, juice: GameJuice) {
        super.onMove(game, juice)
        val mode = game.rules as? DotsRules ?: return
        val before = game.round.previous?.cells ?: return
        val cells = game.board.cells
        val gained = countNewBoxes(mode, before, cells)
        val index = game.board.last
        val row = index / mode.width
        val col = index % mode.width
        val step = 560f / ((mode.width - 1) / 2)
        juice.burst(
            20f + col / 2f * step, 135f + row / 2f * step,
            if (cells[index] > 0) 0xff62dfff.toInt() else 0xffff8395.toInt(), 4
        )
        game.ctx.audio.playSfx("pencil")
        for (i in 0 until gained) game.ctx.audio.playSfx("coin", i)
        if (gained > 0) {
            game.ctx.haptics.medium()
            if (gained > 1) game.ctx.haptics.success()
            popupNewBoxes(mode, before, cells, step, juice)
            if (game.board.result == 0 && game.round.previous?.turn == game.board.turn) {
                painter.flashExtraTurn()
            }
        }
        if (game.board.result == 1 || game.board.result == -1) game.ctx.audio.playSfx("combo", gained)
    }

    override fun draw(game: BoardGame, c: Canvas, phase: Float) = painter.draw(game, c, phase)

    override fun finish(game: BoardGame, c: Canvas, elapsed: Long) = painter.finish(game, c, elapsed)

    private fun countNewBoxes(mode: DotsRules, before: IntArray, cells: IntArray): Int {
        var count = 0
        for (box in mode.boxes) if (before[box] == 0 && cells[box] != 0) count++
        return count
    }

    private fun popupNewBoxes(mode: DotsRules, before: IntArray, cells: IntArray, step: Float, juice: GameJuice) {
        for (box in mode.boxes) {
            if (before[box] != 0 || cells[box] == 0) continue
            val row = box / mode.width
            val col = box % mode.width
            val x = 20f + (col - 1) / 2f * step + step * .5f
            val y = 135f + (row - 1) / 2f * step + step * .5f
            juice.popup("+1 BOX", x, y, if (cells[box] > 0) 0xff72e4ff.toInt() else 0xffffa0aa.toInt())
        }
    }
}
