package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.CheckersView.*

internal fun CheckersView.handleBoardTap(row: Int, col: Int) {
    if (gameOver) return
    if (vsAi && !isRedTurn) return
    if (row !in 0 until boardSize || col !in 0 until boardSize) return

    // If a valid destination for the currently selected piece was tapped, execute move
    val chosenMove = validMoves.firstOrNull { it.toRow == row && it.toCol == col }
    if (chosenMove != null) {
        executeMove(chosenMove)
        return
    }

    // If locked into a multi-jump, only allow re-selecting the jumping piece
    if (lockedJumpRow >= 0 && (row != lockedJumpRow || col != lockedJumpCol)) {
        return
    }

    val tappedPiece = board[row][col]
    if (tappedPiece != null && tappedPiece.isRed == isRedTurn) {
        val allTurnMoves = getAllValidMoves(isRedTurn)
        val pieceMoves = allTurnMoves.filter { it.fromRow == row && it.fromCol == col }
        if (pieceMoves.isNotEmpty()) {
            selectedRow = row
            selectedCol = col
            validMoves = pieceMoves
            playTone(ToneGenerator.TONE_PROP_ACK, 30)
        } else {
            selectedRow = -1
            selectedCol = -1
            validMoves = emptyList()
        }
        boardView.invalidate()
    } else {
        selectedRow = -1
        selectedCol = -1
        validMoves = emptyList()
        boardView.invalidate()
    }
}

internal fun CheckersView.executeMove(move: CheckerMove) {
    val piece = board[move.fromRow][move.fromCol] ?: return
    board[move.fromRow][move.fromCol] = null

    var promoted = false
    val reachesKingRow = (piece.isRed && move.toRow == 0) || (!piece.isRed && move.toRow == boardSize - 1)
    val movedPiece = if (!piece.isKing && reachesKingRow) {
        promoted = true
        piece.copy(isKing = true)
    } else {
        piece
    }
    board[move.toRow][move.toCol] = movedPiece

    if (move.isCapture) {
        board[move.captureRow][move.captureCol] = null
        if (piece.isRed) {
            redCapturedCount++
            onScore(gameKey, redCapturedCount)
        } else {
            blackCapturedCount++
        }
        playTone(ToneGenerator.TONE_PROP_BEEP2, 70)
    } else {
        playTone(ToneGenerator.TONE_PROP_ACK, 35)
    }

    if (promoted) {
        playTone(ToneGenerator.TONE_CDMA_PIP, 90)
    }

    // Multi-jump check (only if not just promoted, standard American checkers ends turn on promotion)
    if (move.isCapture && !promoted) {
        val followUpJumps = getCaptureMovesForPiece(move.toRow, move.toCol, movedPiece)
        if (followUpJumps.isNotEmpty()) {
            lockedJumpRow = move.toRow
            lockedJumpCol = move.toCol
            selectedRow = move.toRow
            selectedCol = move.toCol
            validMoves = followUpJumps
            updateHud()
            boardView.invalidate()
            if (vsAi && !isRedTurn) {
                handler.postDelayed(aiRunnable, 380)
            }
            return
        }
    }

    // End of turn
    lockedJumpRow = -1
    lockedJumpCol = -1
    selectedRow = -1
    selectedCol = -1
    validMoves = emptyList()
    isRedTurn = !isRedTurn

    checkGameOver()
    updateHud()
    boardView.invalidate()

    if (!gameOver && vsAi && !isRedTurn) {
        handler.postDelayed(aiRunnable, 420)
    }
}

internal fun CheckersView.checkGameOver() {
    var redPieces = 0
    var blackPieces = 0
    for (r in 0 until boardSize) {
        for (c in 0 until boardSize) {
            val p = board[r][c] ?: continue
            if (p.isRed) redPieces++ else blackPieces++
        }
    }

    val nextMoves = getAllValidMoves(isRedTurn)
    if (redPieces == 0 || (isRedTurn && nextMoves.isEmpty())) {
        gameOver = true
        blackWins++
        winnerText = if (vsAi) "Black (AI) wins!" else "Black wins!"
        playTone(ToneGenerator.TONE_SUP_ERROR, 180)
    } else if (blackPieces == 0 || (!isRedTurn && nextMoves.isEmpty())) {
        gameOver = true
        redWins++
        winnerText = "Red wins!"
        onScore(gameKey, redCapturedCount + 5)
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
    }
}

internal fun CheckersView.performAiMove() {
    if (gameOver || isRedTurn || !vsAi) return

    val candidateMoves = if (lockedJumpRow >= 0) {
        val piece = board[lockedJumpRow][lockedJumpCol] ?: return
        getCaptureMovesForPiece(lockedJumpRow, lockedJumpCol, piece)
    } else {
        getAllValidMoves(isRed = false)
    }

    if (candidateMoves.isEmpty()) {
        checkGameOver()
        updateHud()
        boardView.invalidate()
        return
    }

    // Simple smart AI: prefer captures, king promotion, advancing, and avoiding leaving piece exposed
    val bestScore = candidateMoves.maxOf { scoreAiMove(it) }
    val bestMoves = candidateMoves.filter { scoreAiMove(it) == bestScore }
    val chosen = bestMoves[Random.nextInt(bestMoves.size)]
    executeMove(chosen)
}
