package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.core.BoardArtist
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameJuice

internal class CheckersArt : BoardArtist {
    private val painter = CheckersBoardPainter()

    override fun background(game: BoardGame, c: Canvas, phase: Float) = painter.background(c)

    override fun onMove(game: BoardGame, juice: GameJuice) {
        super.onMove(game, juice)
        val last = game.board.last
        if (last < 0) return
        val x = 20f + (last % 8 + .5f) * 70f
        val y = 135f + (last / 8 + .5f) * 70f
        val before = game.round.previous ?: return
        var oldCount = 0
        var newCount = 0
        for (i in 0 until 64) {
            if (before.cells[i] != 0) oldCount++
            if (game.board.cells[i] != 0) newCount++
        }
        val capture = newCount < oldCount
        juice.burst(x, y, if (game.board.cells[last] > 0) 0xffff867a.toInt() else 0xffffd98b.toInt(),
            if (capture) 16 else 8)
        if (capture) {
            juice.shake(5f, .22f)
            juice.hitStop(45L)
            juice.flash(0xffffbd61.toInt(), .14f)
            game.ctx.audio.playSfx("hit", 1)
            game.ctx.haptics.medium()
        } else {
            game.ctx.audio.playSfx("place")
        }
        if (kotlin.math.abs(game.board.cells[last]) == 2 && kotlin.math.abs(before.cells[last]) != 2) {
            game.ctx.audio.playMaterial("metal")
            game.ctx.audio.playSfx("reward")
            juice.burst(x, y - 8f, 0xffffd46e.toInt(), 14)
            game.ctx.haptics.success()
        }
    }

    override fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean =
        painter.draw(game, c, phase)
}
