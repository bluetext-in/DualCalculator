package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.core.BoardArtist
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameJuice
import kotlin.math.min

internal class ReversiArt : BoardArtist {
    private val painter = ReversiBoardPainter()

    override fun background(game: BoardGame, c: Canvas, phase: Float) = painter.background(c, phase)

    override fun onMove(game: BoardGame, juice: GameJuice) {
        super.onMove(game, juice)
        val last = game.board.last
        val before = game.round.previous ?: return
        if (last < 0) return
        var flips = 0
        for (i in 0 until game.board.cells.size) {
            if (before.cells[i] != 0 && before.cells[i] != game.board.cells[i]) flips++
        }
        val x = 20f + (last % 8 + .5f) * 70f
        val y = 135f + (last / 8 + .5f) * 70f
        juice.burst(x, y, 0xffffd27a.toInt(), min(20, 7 + flips))
        game.ctx.audio.playSfx("place", flips)
        game.ctx.audio.playNote(330.0 + min(flips, 12) * 42.0, .11)
        if (flips >= 4) {
            juice.shake(3f, .2f)
            juice.hitStop(40L)
            juice.flash(0xffffd27a.toInt(), .1f)
            game.ctx.haptics.medium()
        }
    }

    override fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean =
        painter.draw(game, c, phase)

    override fun finish(game: BoardGame, c: Canvas, elapsed: Long) =
        painter.finish(game, c, elapsed)
}
