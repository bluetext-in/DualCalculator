package `in`.bluetext.dualcalculator.games.core

import `in`.bluetext.dualcalculator.loadCatalogGames

internal val boardTitles = loadCatalogGames().filter { it.category == "Board" }.associate { it.id to it.title }

internal fun boardOptions(id: String) = when (id) {
    "tictac" -> arrayOf("3 × 3", "4 × 4")
    "checkers" -> arrayOf("Must jump", "Free choice")
    "dotsboxes" -> arrayOf("3 × 3", "4 × 4", "5 × 5", "6 × 6")
    else -> arrayOf("")
}

internal fun boardInstructions(id: String) = when (id) {
    "tictac" -> "Line up three marks, or switch to 4 × 4 for four in a row. Draw against Hard to clear it."
    "connect4" -> "Tap a column to drop a disc. Join four horizontally, vertically or diagonally."
    "reversi" -> "Trap opposing discs between yours to flip them. Most discs wins. Passes are automatic."
    "checkers" -> "Tap a piece, then its destination. Continue jumps with the same piece. Change capture rules before moving."
    "dotsboxes" -> "Tap between dots. Complete a box to move again. Most boxes wins. Tap the size before playing to change it."
    "gomoku" -> "Place a stone at an intersection. Join five horizontally, vertically or diagonally."
    else -> error("Missing instructions: $id")
}

internal class BoardRound(gameId: String, val variant: Int, val local: Boolean) {
    val rules: BoardRules = when (gameId) {
        "tictac" -> LineRules(3 + variant)
        "connect4" -> LineRules(7, 6, 4, gravity = true)
        "reversi" -> ReversiRules
        "checkers" -> CheckerRules(variant == 0)
        "dotsboxes" -> DotsRules(3 + variant)
        "gomoku" -> LineRules(15, goal = 5)
        else -> error("Missing board rules: $gameId")
    }
    private val history = mutableListOf<Position>()
    private val moves = mutableListOf<Int>()
    val previous get() = history.lastOrNull()
    var board = rules.initial()
        private set
    var legal = rules.moves(board)
        private set
    val cpu get() = !local && board.turn == -1 && board.result == 0
    var assists = 0
        private set
    var hintMove = -1
        private set
    var usedHint = false
        private set
    var extraHints = false
    val freeHint get() = local || !usedHint || extraHints
    val starMetric get() = (3 - assists).coerceAtLeast(1)

    fun hint(move: Int) {
        require(move in legal)
        hintMove = move
        usedHint = true
        assists++
    }

    fun play(move: Int) {
        require(move in legal)
        history.add(board)
        moves.add(move)
        board = rules.play(board, move)
        legal = if (board.result == 0) rules.moves(board) else emptyList()
        hintMove = -1
    }

    fun undo() {
        if (history.isEmpty()) return
        // One human decision can lead to several computer moves (chains, captures or a pass).
        do {
            board = history.removeAt(history.lastIndex)
            moves.removeAt(moves.lastIndex)
        } while (cpu && history.isNotEmpty())
        legal = rules.moves(board)
        hintMove = -1
        assists++
    }

    fun moveLog() = moves.joinToString(",")

    fun restore(log: String, help: Int, hinted: Boolean, pendingHint: Int) {
        if (log.isNotEmpty()) for (token in log.split(',')) play(token.toInt())
        require(pendingHint == -1 || pendingHint in legal)
        assists = help
        usedHint = hinted
        hintMove = pendingHint
    }
}
