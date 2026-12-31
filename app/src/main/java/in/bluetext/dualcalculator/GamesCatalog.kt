package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.core.GameDifficulty
import `in`.bluetext.dualcalculator.games.core.ScoreType

internal enum class GameEngine {
    RUNNER, BREAKER, SKYHOP, SWAT, SNAKE, MERGE2048, TTT, MEMORY, SHOOTER, REFLEX,
    GOMOKU, PIANO, WATERSORT, BUBBLE, CAT, CONNECT4, MINESWEEPER, FALLING, WOODBLOCK,
    SUDOKU, LIGHTSOUT, REVERSI, HANGMAN, SCRAMBLE, BLACKJACK, CHECKERS, DOTSBOXES,
    WHACKMOLE, WORDGUESS, PONG, TOWER, FLAPPY, TRIVIA
}

internal data class GameDef(
    val id: String,
    val title: String,
    val category: String,
    val icon: String,
    val engine: GameEngine,
    val primary: Int,
    val secondary: Int,
    val speedScale: Float = 1f,
    val supportsLandscape: Boolean = false,
    val hasLevels: Boolean = false,
    val defaultDifficulty: GameDifficulty = GameDifficulty.NORMAL,
    val scoreType: ScoreType = ScoreType.POINTS
)

internal val gameCategories = listOf("All", "Board", "Puzzle", "Sort", "Word", "Card", "Arcade")

internal fun List<GameDef>.gamesForTab(tab: Int, category: String, search: String, saved: Set<String>) = when (tab) {
    2 -> filter { it.id in saved }
    3 -> this
    else -> filter { (category == "All" || it.category == category) &&
        (tab != 1 || it.title.contains(search.trim(), ignoreCase = true)) }
}

internal fun loadCatalogGames(): List<GameDef> = listOf(
    GameDef("gomoku", "Gomoku", "Board", "⚫", GameEngine.GOMOKU, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("woodblock", "Wood Block", "Puzzle", "🪵", GameEngine.WOODBLOCK, 0xFF92400E.toInt(), 0xFF451A03.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("checkers", "Checkers", "Board", "♟️", GameEngine.CHECKERS, 0xFF92400E.toInt(), 0xFF451A03.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("dotsboxes", "Dots & Boxes", "Board", "🟦", GameEngine.DOTSBOXES, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("pianotiles", "Piano Tiles", "Arcade", "🎹", GameEngine.PIANO, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("pong", "Pong", "Arcade", "🏓", GameEngine.PONG, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("chattycat", "Chatty Cat", "Arcade", "🐱", GameEngine.CAT, 0xFFEA580C.toInt(), 0xFF7C2D12.toInt(), 1.0f, false, true, GameDifficulty.EASY, ScoreType.POINTS),
    GameDef("blocks", "Falling Blocks", "Puzzle", "🧱", GameEngine.FALLING, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("trivia", "Trivia Quiz", "Word", "❓", GameEngine.TRIVIA, 0xFF7E22CE.toInt(), 0xFF4C1D95.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("bubble", "Bubble Shooter", "Arcade", "🫧", GameEngine.BUBBLE, 0xFF5B3BFF.toInt(), 0xFF1E1B4B.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("scramble", "Word Scramble", "Word", "🔤", GameEngine.SCRAMBLE, 0xFF15803D.toInt(), 0xFF14532D.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.TIME),
    GameDef("hangman", "Hangman", "Word", "📝", GameEngine.HANGMAN, 0xFF0F766E.toInt(), 0xFF115E59.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("sudoku", "Sudoku", "Puzzle", "🔢", GameEngine.SUDOKU, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.TIME),
    GameDef("tower", "Tower Stacker", "Arcade", "🏗️", GameEngine.TOWER, 0xFFB45309.toInt(), 0xFF78350F.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("blackjack", "Blackjack", "Card", "🂡", GameEngine.BLACKJACK, 0xFF0F5132.toInt(), 0xFF064E3B.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("watersort", "Water Sort", "Sort", "🧪", GameEngine.WATERSORT, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.MOVES),
    GameDef("flappy", "Flappy Sky", "Arcade", "🕊️", GameEngine.FLAPPY, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("whackmole", "Whack-A-Mole", "Arcade", "🔨", GameEngine.WHACKMOLE, 0xFF14532D.toInt(), 0xFF052E16.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("alienwave", "Alien Wave", "Arcade", "👾", GameEngine.SHOOTER, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("ballrun", "Ball Run", "Arcade", "⚽", GameEngine.RUNNER, 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("connect4", "Connect Four", "Board", "🔴", GameEngine.CONNECT4, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("wordguess", "Word Guess", "Word", "🟩", GameEngine.WORDGUESS, 0xFF15803D.toInt(), 0xFF14532D.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.MOVES),
    GameDef("lightsout", "Lights Out", "Puzzle", "💡", GameEngine.LIGHTSOUT, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.MOVES),
    GameDef("n2048", "2048", "Puzzle", "2️⃣", GameEngine.MERGE2048, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("minesweeper", "Minesweeper", "Puzzle", "💣", GameEngine.MINESWEEPER, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.TIME),
    GameDef("tictac", "Tic Tac Toe", "Board", "❌", GameEngine.TTT, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("reversi", "Reversi", "Board", "🟢", GameEngine.REVERSI, 0xFF166534.toInt(), 0xFF14532D.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS)
)
