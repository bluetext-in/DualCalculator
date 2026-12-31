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

internal fun CheckersView.scoreAiMove(move: CheckerMove): Int {
    val piece = board[move.fromRow][move.fromCol] ?: return -999
    var score = 0
    if (move.isCapture) score += 100
    if (!piece.isKing && move.toRow == boardSize - 1) score += 60
    if (piece.isKing) score += 5
    // Prefer center columns slightly
    val centerDist = abs(move.toCol - 3.5)
    score += ((4.0 - centerDist) * 2).toInt()
    // Slight preference to advance regular pieces
    if (!piece.isKing) score += move.toRow * 2
    // Slight preference for safe destination (not immediately capturable)
    if (!isDestinationImmediatelyCapturable(move)) score += 15
    return score
}

internal fun CheckersView.isDestinationImmediatelyCapturable(move: CheckerMove): Boolean {
    val moving = board[move.fromRow][move.fromCol] ?: return false
    val savedCapture = if (move.isCapture) board[move.captureRow][move.captureCol] else null
    board[move.fromRow][move.fromCol] = null
    board[move.toRow][move.toCol] = moving
    if (move.isCapture) board[move.captureRow][move.captureCol] = null

    val enemyCanCaptureToSpot = getAllCaptureMoves(isRed = true).any {
        it.captureRow == move.toRow && it.captureCol == move.toCol
    }

    // Restore board
    board[move.fromRow][move.fromCol] = moving
    board[move.toRow][move.toCol] = null
    if (move.isCapture) board[move.captureRow][move.captureCol] = savedCapture
    return enemyCanCaptureToSpot
}

internal fun CheckersView.getAllValidMoves(isRed: Boolean): List<CheckerMove> {
    val captures = getAllCaptureMoves(isRed)
    if (captures.isNotEmpty()) return captures

    val regulars = mutableListOf<CheckerMove>()
    for (r in 0 until boardSize) {
        for (c in 0 until boardSize) {
            val piece = board[r][c] ?: continue
            if (piece.isRed != isRed) continue
            for (dr in moveRowDirections(piece)) {
                for (dc in listOf(-1, 1)) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until boardSize && nc in 0 until boardSize && board[nr][nc] == null) {
                        regulars.add(CheckerMove(r, c, nr, nc))
                    }
                }
            }
        }
    }
    return regulars
}

internal fun CheckersView.getAllCaptureMoves(isRed: Boolean): List<CheckerMove> {
    val captures = mutableListOf<CheckerMove>()
    for (r in 0 until boardSize) {
        for (c in 0 until boardSize) {
            val piece = board[r][c] ?: continue
            if (piece.isRed != isRed) continue
            captures.addAll(getCaptureMovesForPiece(r, c, piece))
        }
    }
    return captures
}

internal fun CheckersView.getCaptureMovesForPiece(r: Int, c: Int, piece: CheckerPiece): List<CheckerMove> {
    val captures = mutableListOf<CheckerMove>()
    for (dr in moveRowDirections(piece)) {
        for (dc in listOf(-1, 1)) {
            val midR = r + dr
            val midC = c + dc
            val dstR = r + dr * 2
            val dstC = c + dc * 2
            if (dstR !in 0 until boardSize || dstC !in 0 until boardSize) continue
            val midPiece = board[midR][midC] ?: continue
            if (midPiece.isRed != piece.isRed && board[dstR][dstC] == null) {
                captures.add(CheckerMove(r, c, dstR, dstC, midR, midC))
            }
        }
    }
    return captures
}

internal fun CheckersView.moveRowDirections(piece: CheckerPiece): List<Int> {
    return when {
        piece.isKing -> listOf(-1, 1)
        piece.isRed -> listOf(-1)
        else -> listOf(1)
    }
}

internal fun CheckersView.boardcanvasview_drawCrown(view: BoardCanvasView, canvas: Canvas, cx: Float, cy: Float, r: Float) = with(view) {
    crownPath.reset()
    crownPath.moveTo(cx - r, cy + r * 0.65f)
    crownPath.lineTo(cx - r, cy - r * 0.25f)
    crownPath.lineTo(cx - r * 0.45f, cy + r * 0.15f)
    crownPath.lineTo(cx, cy - r * 0.65f)
    crownPath.lineTo(cx + r * 0.45f, cy + r * 0.15f)
    crownPath.lineTo(cx + r, cy - r * 0.25f)
    crownPath.lineTo(cx + r, cy + r * 0.65f)
    crownPath.close()
    canvas.drawPath(crownPath, crownPaint)
}
