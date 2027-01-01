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
    GameDef("gomoku", "Gomoku", "Board", "stone", GameEngine.GOMOKU, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("woodblock", "Wood Block", "Puzzle", "wood", GameEngine.WOODBLOCK, 0xFF92400E.toInt(), 0xFF451A03.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("checkers", "Checkers", "Board", "checkers", GameEngine.CHECKERS, 0xFF92400E.toInt(), 0xFF451A03.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("dotsboxes", "Dots & Boxes", "Board", "boxes", GameEngine.DOTSBOXES, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("pianotiles", "Piano Tiles", "Arcade", "piano", GameEngine.PIANO, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("pong", "Pong", "Arcade", "pong", GameEngine.PONG, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("chattycat", "Chatty Cat", "Arcade", "cat", GameEngine.CAT, 0xFFEA580C.toInt(), 0xFF7C2D12.toInt(), 1.0f, false, true, GameDifficulty.EASY, ScoreType.POINTS),
    GameDef("blocks", "Falling Blocks", "Puzzle", "blocks", GameEngine.FALLING, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("trivia", "Trivia Quiz", "Word", "trivia", GameEngine.TRIVIA, 0xFF7E22CE.toInt(), 0xFF4C1D95.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("bubble", "Bubble Shooter", "Arcade", "bubble", GameEngine.BUBBLE, 0xFF5B3BFF.toInt(), 0xFF1E1B4B.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("scramble", "Word Scramble", "Word", "letters", GameEngine.SCRAMBLE, 0xFF15803D.toInt(), 0xFF14532D.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.TIME),
    GameDef("hangman", "Hangman", "Word", "hangman", GameEngine.HANGMAN, 0xFF0F766E.toInt(), 0xFF115E59.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("sudoku", "Sudoku", "Puzzle", "grid", GameEngine.SUDOKU, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.TIME),
    GameDef("tower", "Tower Stacker", "Arcade", "tower", GameEngine.TOWER, 0xFFB45309.toInt(), 0xFF78350F.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("blackjack", "Blackjack", "Card", "cards", GameEngine.BLACKJACK, 0xFF0F5132.toInt(), 0xFF064E3B.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("watersort", "Water Sort", "Sort", "flask", GameEngine.WATERSORT, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.MOVES),
    GameDef("flappy", "Flappy Sky", "Arcade", "bird", GameEngine.FLAPPY, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("whackmole", "Whack-A-Mole", "Arcade", "hammer", GameEngine.WHACKMOLE, 0xFF14532D.toInt(), 0xFF052E16.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("alienwave", "Alien Wave", "Arcade", "alien", GameEngine.SHOOTER, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("ballrun", "Ball Run", "Arcade", "ball", GameEngine.RUNNER, 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("connect4", "Connect Four", "Board", "discs", GameEngine.CONNECT4, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("wordguess", "Word Guess", "Word", "word", GameEngine.WORDGUESS, 0xFF15803D.toInt(), 0xFF14532D.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.MOVES),
    GameDef("lightsout", "Lights Out", "Puzzle", "lights", GameEngine.LIGHTSOUT, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.MOVES),
    GameDef("n2048", "2048", "Puzzle", "tiles", GameEngine.MERGE2048, 0xFF0F766E.toInt(), 0xFF064E3B.toInt(), 1.0f, false, true, GameDifficulty.NORMAL, ScoreType.POINTS),
    GameDef("minesweeper", "Minesweeper", "Puzzle", "mine", GameEngine.MINESWEEPER, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.TIME),
    GameDef("tictac", "Tic Tac Toe", "Board", "tic-tac-toe", GameEngine.TTT, 0xFF1D4ED8.toInt(), 0xFF1E3A8A.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("reversi", "Reversi", "Board", "reversi", GameEngine.REVERSI, 0xFF166534.toInt(), 0xFF14532D.toInt(), 1.0f, true, true, GameDifficulty.NORMAL, ScoreType.WINS),
    GameDef("brickbreaker", "Brick Breaker", "Arcade", "breaker", GameEngine.BREAKER, 0xFFE11D48.toInt(), 0xFF7F1D1D.toInt(), hasLevels = true),
    GameDef("asteroids", "Asteroids Field", "Arcade", "asteroids", GameEngine.SKYHOP, 0xFF7C3AED.toInt(), 0xFF312E81.toInt(), hasLevels = true),
    GameDef("arrowduel", "Arrow Duel", "Arcade", "arrow", GameEngine.REFLEX, 0xFFD97706.toInt(), 0xFF78350F.toInt(), hasLevels = true, scoreType = ScoreType.WINS),
    GameDef("snake", "Snake", "Arcade", "snake", GameEngine.SNAKE, 0xFF16A34A.toInt(), 0xFF14532D.toInt(), hasLevels = true),
    GameDef("swat", "Swat", "Arcade", "swat", GameEngine.SWAT, 0xFFDB2777.toInt(), 0xFF831843.toInt(), hasLevels = true),
    GameDef("memory", "Memory", "Puzzle", "memory", GameEngine.MEMORY, 0xFF0891B2.toInt(), 0xFF164E63.toInt(), hasLevels = true)
)
