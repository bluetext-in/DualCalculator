package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.core.BoardArtist
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameJuice

internal class ConnectFourArt : BoardArtist {
    private val painter = ConnectFourBoardPainter()

    override fun background(game: BoardGame, c: Canvas, phase: Float) = painter.background(c, phase)

    override fun onMove(game: BoardGame, juice: GameJuice) {
        super.onMove(game, juice)
        val cell = game.board.last
        if (cell < 0) return
        val width = game.rules.width
        val x = 60f + cell % width * 80f
        val y = 215f + cell / width * 80f
        val color = if (game.board.cells[cell] > 0) RED else GOLD
        juice.burst(x, y, color, if (game.board.result == 0) 9 else 22)
        game.ctx.audio.playSfx("place")
        game.ctx.audio.playNote(if (game.board.cells[cell] > 0) 392.0 else 493.88, .12)
        if (game.board.result == 0) {
            juice.shake(2.5f, .18f)
            game.ctx.haptics.medium()
        } else if (game.board.result == 1 || game.board.result == -1) {
            juice.shake(8f, .32f)
            juice.hitStop(60L)
            juice.flash(GOLD, .16f)
            game.ctx.haptics.success()
        } else {
            juice.shake(3f, .18f)
            game.ctx.haptics.light()
        }
    }

    override fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean =
        painter.draw(game, c, phase)

    override fun finish(game: BoardGame, c: Canvas, elapsed: Long) =
        painter.finish(game, c, elapsed)

    private companion object {
        const val RED = 0xffff6372.toInt()
        const val GOLD = 0xffffd875.toInt()
    }
}
