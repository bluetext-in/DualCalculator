package `in`.bluetext.dualcalculator

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import `in`.bluetext.dualcalculator.games.AlienWaveDefenseView
import `in`.bluetext.dualcalculator.games.ArrowDuelView
import `in`.bluetext.dualcalculator.games.AsteroidsFieldView
import `in`.bluetext.dualcalculator.games.BallRunView
import `in`.bluetext.dualcalculator.games.BlackjackView
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView
import `in`.bluetext.dualcalculator.games.BubblePopView
import `in`.bluetext.dualcalculator.games.ChattyCatView
import `in`.bluetext.dualcalculator.games.CheckersView
import `in`.bluetext.dualcalculator.games.ConnectFourView
import `in`.bluetext.dualcalculator.games.DotsAndBoxesView
import `in`.bluetext.dualcalculator.games.FallingBlocksView
import `in`.bluetext.dualcalculator.games.FlappySkyView
import `in`.bluetext.dualcalculator.games.GomokuView
import `in`.bluetext.dualcalculator.games.HangmanView
import `in`.bluetext.dualcalculator.games.LightsOutView
import `in`.bluetext.dualcalculator.games.MemoryView
import `in`.bluetext.dualcalculator.games.Merge2048View
import `in`.bluetext.dualcalculator.games.MinesweeperView
import `in`.bluetext.dualcalculator.games.PianoTilesView
import `in`.bluetext.dualcalculator.games.PongView
import `in`.bluetext.dualcalculator.games.ReversiView
import `in`.bluetext.dualcalculator.games.SnakeView
import `in`.bluetext.dualcalculator.games.SudokuView
import `in`.bluetext.dualcalculator.games.SwatView
import `in`.bluetext.dualcalculator.games.TicTacToeView
import `in`.bluetext.dualcalculator.games.TowerStackerView
import `in`.bluetext.dualcalculator.games.TriviaQuizView
import `in`.bluetext.dualcalculator.games.WaterSortView
import `in`.bluetext.dualcalculator.games.WhackAMoleView
import `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView
import `in`.bluetext.dualcalculator.games.WordGuessView
import `in`.bluetext.dualcalculator.games.WordScrambleView

internal fun GamesActivity.launchGame(g: GameDef) {
    inGame = true
    tvTitle.text = g.title
    content.removeAllViews()
    val view: View = when (g.engine) {
        GameEngine.RUNNER -> BallRunView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.BREAKER -> BrickBreakerSpecView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.SKYHOP -> AsteroidsFieldView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.SWAT -> SwatView(this, g.id, g.icon, g.speedScale, ::recordScore)
        GameEngine.SNAKE -> SnakeView(this, g.id, g.primary, g.speedScale, ::recordScore)
        GameEngine.MERGE2048 -> Merge2048View(this, g.id, ::recordScore)
        GameEngine.TTT -> TicTacToeView(this, g.id, ::recordScore)
        GameEngine.MEMORY -> MemoryView(this, g.id, ::recordScore)
        GameEngine.SHOOTER -> AlienWaveDefenseView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.REFLEX -> ArrowDuelView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.GOMOKU -> GomokuView(this, g.id, ::recordScore)
        GameEngine.PIANO -> PianoTilesView(this, g.id, ::recordScore)
        GameEngine.WATERSORT -> WaterSortView(this, g.id, ::recordScore)
        GameEngine.BUBBLE -> BubblePopView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.CAT -> ChattyCatView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.CONNECT4 -> ConnectFourView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.MINESWEEPER -> MinesweeperView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.FALLING -> FallingBlocksView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.WOODBLOCK -> WoodBlockPuzzleView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.SUDOKU -> SudokuView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.LIGHTSOUT -> LightsOutView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.REVERSI -> ReversiView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.HANGMAN -> HangmanView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.SCRAMBLE -> WordScrambleView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.BLACKJACK -> BlackjackView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.CHECKERS -> CheckersView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.DOTSBOXES -> DotsAndBoxesView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.WHACKMOLE -> WhackAMoleView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.WORDGUESS -> WordGuessView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.PONG -> PongView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.TOWER -> TowerStackerView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.FLAPPY -> FlappySkyView(this, g.id, ::isSoundOn, ::recordScore)
        GameEngine.TRIVIA -> TriviaQuizView(this, g.id, ::isSoundOn, ::recordScore)
    }
    content.addView(
        view,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    )
}
