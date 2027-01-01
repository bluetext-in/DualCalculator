package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import kotlin.math.min

private const val NOTE_DIGITS = "123456789"

internal class SudokuBoardArt {
    private val matrix = Matrix()
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, 1f,
            intArrayOf(0xFF263B56.toInt(), 0xFF111C2D.toInt()), null, Shader.TileMode.CLAMP)
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99020710.toInt() }
    private val keyLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x24FFFFFF
        strokeWidth = 1f
    }
    private val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33010913
        strokeWidth = 1f
    }
    val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.CYAN }
    private val frame = RectF()

    fun drawFrame(canvas: Canvas, left: Float, top: Float, size: Float) {
        matrix.setScale(size, size)
        matrix.postTranslate(left, top)
        framePaint.shader?.setLocalMatrix(matrix)
        frame.set(left - 5f, top - 5f, left + size + 5f, top + size + 5f)
        canvas.drawRoundRect(frame, 12f, 12f, shadowPaint)
        canvas.drawRoundRect(frame, 10f, 10f, framePaint)
    }

    fun drawCellEdges(canvas: Canvas, x: Float, y: Float, size: Float, given: Boolean) {
        val alpha = if (given) 65 else 34
        keyLightPaint.alpha = alpha
        contactPaint.alpha = alpha
        canvas.drawLine(x + 2f, y + 2f, x + size - 2f, y + 2f, keyLightPaint)
        canvas.drawLine(x + 2f, y + 2f, x + 2f, y + size - 2f, keyLightPaint)
        canvas.drawLine(x + 2f, y + size - 2f, x + size - 2f, y + size - 2f, contactPaint)
        canvas.drawLine(x + size - 2f, y + 2f, x + size - 2f, y + size - 2f, contactPaint)
    }
}

internal fun SudokuView.SudokuBoardView.drawSudokuBoard(canvas: Canvas) {
    val size = min(width, height).toFloat()
    if (size <= 0f) return
    val left = (width - size) / 2f
    val top = (height - size) / 2f
    cellSize = size / 9f
    boardRect.set(left, top, left + size, top + size)
    boardArt.drawFrame(canvas, left, top, size)
    canvas.drawRect(boardRect, bgPaint)

    val selectedValue = if (game.selectedRow in 0..8 && game.selectedCol in 0..8) {
        game.board[game.selectedRow][game.selectedCol]
    } else 0
    for (r in 0 until 9) for (c in 0 until 9) {
        val x = left + c * cellSize
        val y = top + r * cellSize
        if (game.given[r][c]) canvas.drawRect(x, y, x + cellSize, y + cellSize, givenBgPaint)
        if (game.selectedRow in 0..8 && game.selectedCol in 0..8) {
            val related = r == game.selectedRow || c == game.selectedCol ||
                (r / 3 == game.selectedRow / 3 && c / 3 == game.selectedCol / 3)
            if (r == game.selectedRow && c == game.selectedCol) {
                canvas.drawRect(x, y, x + cellSize, y + cellSize, selectedPaint)
            } else if (related || (selectedValue != 0 && game.board[r][c] == selectedValue)) {
                canvas.drawRect(x, y, x + cellSize, y + cellSize, highlightPaint)
            }
        }
        if (game.conflicts[r][c]) canvas.drawRect(x, y, x + cellSize, y + cellSize, conflictBgPaint)
        boardArt.drawCellEdges(canvas, x, y, cellSize, game.given[r][c])
    }
    drawPulse(canvas, left, top)
    drawGrid(canvas, left, top, size)
    drawDigits(canvas, left, top)
    drawJuice(canvas)
}

private fun SudokuView.SudokuBoardView.drawPulse(canvas: Canvas, left: Float, top: Float) {
    val age = SystemClock.uptimeMillis() - pulseStarted
    if (pulseStarted == 0L || age >= 480L) return
    val fade = (1f - age / 480f).coerceIn(0f, 1f)
    boardArt.pulsePaint.alpha = (105f * fade).toInt()
    if (pulseRow in 0..8 && pulseCol in 0..8) {
        val x = left + pulseCol * cellSize
        val y = top + pulseRow * cellSize
        canvas.drawRoundRect(x + 2f, y + 2f, x + cellSize - 2f, y + cellSize - 2f,
            5f, 5f, boardArt.pulsePaint)
    } else {
        canvas.drawRoundRect(boardRect, 8f, 8f, boardArt.pulsePaint)
    }
}

private fun SudokuView.SudokuBoardView.drawGrid(canvas: Canvas, left: Float, top: Float, size: Float) {
    for (i in 0..9) {
        val paint = if (i % 3 == 0) boldLinePaint else thinLinePaint
        val x = left + i * cellSize
        val y = top + i * cellSize
        canvas.drawLine(x, top, x, top + size, paint)
        canvas.drawLine(left, y, left + size, y, paint)
    }
}

private fun SudokuView.SudokuBoardView.drawDigits(canvas: Canvas, left: Float, top: Float) {
    val textSize = cellSize * 0.56f
    givenTextPaint.textSize = textSize
    userTextPaint.textSize = textSize
    conflictTextPaint.textSize = textSize
    givenTextPaint.getFontMetrics(textMetrics)
    val baseline = -(textMetrics.ascent + textMetrics.descent) / 2f
    for (r in 0 until 9) for (c in 0 until 9) {
        val value = game.board[r][c]
        if (value == 0) {
            userTextPaint.textSize = cellSize * 0.25f
            for (d in 1..9) if (game.notes[r][c] and (1 shl d) != 0) {
                canvas.drawText(NOTE_DIGITS, d - 1, d,
                    left + (c + ((d - 1) % 3 + 0.5f) / 3) * cellSize,
                    top + (r + ((d - 1) / 3 + 0.75f) / 3) * cellSize, userTextPaint)
            }
            userTextPaint.textSize = textSize
            continue
        }
        digitBuffer[0] = ('0'.code + value).toChar()
        val paint = when {
            game.conflicts[r][c] -> conflictTextPaint
            game.given[r][c] -> givenTextPaint
            else -> userTextPaint
        }
        canvas.drawText(digitBuffer, 0, 1, left + (c + 0.5f) * cellSize,
            top + (r + 0.5f) * cellSize + baseline, paint)
    }
}

private fun SudokuView.SudokuBoardView.drawJuice(canvas: Canvas) {
    val now = SystemClock.uptimeMillis()
    val dt = if (lastFrameAt == 0L) 0.016f else ((now - lastFrameAt).coerceAtMost(50L) / 1000f)
    lastFrameAt = now
    juice?.update(dt)
    juice?.draw(canvas, width.toFloat(), height.toFloat())
    if (now < juiceUntil || (pulseStarted > 0L && now - pulseStarted < 480L)) postInvalidateOnAnimation()
}

internal fun SudokuView.SudokuBoardView.pulseCell(row: Int, col: Int, color: Int, count: Int = 8) {
    pulseRow = row
    pulseCol = col
    pulseStarted = SystemClock.uptimeMillis()
    juiceUntil = pulseStarted + 700L
    boardArt.pulsePaint.color = color
    val x = if (row in 0..8 && col in 0..8) (col + 0.5f) * cellSize else width * 0.5f
    val y = if (row in 0..8 && col in 0..8) (row + 0.5f) * cellSize else height * 0.5f
    game.ctx.juice.burst(x, y, color, count)
    invalidate()
}

internal fun SudokuView.SudokuBoardView.pulseSelection(row: Int, col: Int) {
    pulseRow = row
    pulseCol = col
    pulseStarted = SystemClock.uptimeMillis()
    boardArt.pulsePaint.color = Color.CYAN
    invalidate()
}
