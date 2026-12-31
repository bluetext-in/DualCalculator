package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.*

internal fun boardArtist(id: String): BoardArtist = when (id) {
    "tictac" -> TicTacArt()
    "checkers" -> CheckersArt()
    "connect4" -> ConnectFourArt()
    "reversi" -> ReversiArt()
    "gomoku" -> GomokuArt()
    "dotsboxes" -> DotsBoxesArt()
    else -> error("Missing board art: $id")
}

internal interface BoardArtist {
    fun onMove(game: BoardGame, juice: GameJuice) {
        game.ctx.audio.playMaterial(game.materials[game.material])
        game.ctx.haptics.light()
    }
    fun background(game: BoardGame, c: Canvas, phase: Float) = Unit
    /** Return true only when the custom renderer drew all cells and pieces. */
    fun draw(game: BoardGame, c: Canvas, phase: Float) = false
    fun finish(game: BoardGame, c: Canvas, elapsed: Long) = Unit
}
