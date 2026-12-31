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
import `in`.bluetext.dualcalculator.games.CheckersView.*

internal fun CheckersView.boardcanvasview_onDrawImpl(view: BoardCanvasView, canvas: Canvas) = with(view) {
    val framePad = dp(8).toFloat()
    val usable = min(width, height) - framePad * 2f
    if (usable <= 0f) return@with

    cellSize = usable / boardSize
    startX = (width - usable) / 2f
    startY = (height - usable) / 2f

    // Outer dark wood frame
    boardRect.set(
        startX - framePad,
        startY - framePad,
        startX + usable + framePad,
        startY + usable + framePad
    )
    canvas.drawRoundRect(boardRect, dp(10).toFloat(), dp(10).toFloat(), borderPaint)

    // Draw squares
    for (r in 0 until boardSize) {
        for (c in 0 until boardSize) {
            val left = startX + c * cellSize
            val top = startY + r * cellSize
            val paint = if ((r + c) % 2 == 0) lightSquarePaint else darkSquarePaint
            canvas.drawRect(left, top, left + cellSize, top + cellSize, paint)
        }
    }

    // Highlight selected square
    if (selectedRow >= 0 && selectedCol >= 0) {
        val left = startX + selectedCol * cellSize
        val top = startY + selectedRow * cellSize
        canvas.drawRect(left + 3f, top + 3f, left + cellSize - 3f, top + cellSize - 3f, selectPaint)
    }

    // Highlight valid moves / captures
    for (move in validMoves) {
        val cx = startX + (move.toCol + 0.5f) * cellSize
        val cy = startY + (move.toRow + 0.5f) * cellSize
        if (move.isCapture) {
            canvas.drawCircle(cx, cy, cellSize * 0.34f, captureHintPaint)
        } else {
            canvas.drawCircle(cx, cy, cellSize * 0.17f, moveHintPaint)
        }
    }

    // Draw pieces
    val pieceRadius = cellSize * 0.38f
    for (r in 0 until boardSize) {
        for (c in 0 until boardSize) {
            val piece = board[r][c] ?: continue
            val cx = startX + (c + 0.5f) * cellSize
            val cy = startY + (r + 0.5f) * cellSize

            // Shadow
            canvas.drawCircle(cx, cy + cellSize * 0.05f, pieceRadius, shadowPaint)

            // Base circle & inner rim
            val bodyPaint = if (piece.isRed) redPiecePaint else blackPiecePaint
            val rimPaint = if (piece.isRed) redRimPaint else blackRimPaint
            canvas.drawCircle(cx, cy, pieceRadius, bodyPaint)
            canvas.drawCircle(cx, cy, pieceRadius * 0.78f, rimPaint)

            if (piece.isKing) {
                drawCrown(canvas, cx, cy, pieceRadius * 0.55f)
            }
        }
    }
}
