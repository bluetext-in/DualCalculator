package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView.*

internal fun WoodBlockPuzzleView.boardcanvasview_onDrawImpl(view: BoardCanvasView, canvas: Canvas) = with(view) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return@with

    val trayAreaH = h * 0.24f
    val gap = h * 0.03f
    val availBoardH = h - trayAreaH - gap
    boardSize = min(w, availBoardH)
    boardLeft = (w - boardSize) / 2f
    boardTop = (availBoardH - boardSize) / 2f
    cellSize = boardSize / gridSize

    trayTop = availBoardH + gap
    trayHeight = trayAreaH
    trayWidth = w / 3f

    // Board frame
    rect.set(boardLeft - 6f, boardTop - 6f, boardLeft + boardSize + 6f, boardTop + boardSize + 6f)
    canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
    grainPaint.alpha = 30
    canvas.drawRoundRect(rect, 12f, 12f, grainPaint)
    grainPaint.alpha = 52

    // 9x9 cells
    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            val left = boardLeft + c * cellSize + 2f
            val top = boardTop + r * cellSize + 2f
            val right = boardLeft + (c + 1) * cellSize - 2f
            val bottom = boardTop + (r + 1) * cellSize - 2f
            rect.set(left, top, right, bottom)

            val color = board[r][c]
            if (color != 0) {
                blockPaint.color = color
                canvas.drawRoundRect(rect, 6f, 6f, blockPaint)
                canvas.drawRoundRect(rect, 6f, 6f, grainPaint)
                canvas.drawRoundRect(rect, 6f, 6f, bevelShadowPaint)
                canvas.drawLine(rect.left + 3f, rect.top + 2f, rect.right - 3f, rect.top + 2f, bevelLightPaint)
                canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            } else {
                val isAltBox = ((r / 3) + (c / 3)) % 2 == 0
                canvas.drawRoundRect(rect, 4f, 4f, if (isAltBox) cellLightPaint else cellDarkPaint)
            }
        }
    }

    // 3x3 subgrid lines
    for (i in 0..3) {
        val pos = i * 3 * cellSize
        canvas.drawLine(boardLeft + pos, boardTop, boardLeft + pos, boardTop + boardSize, subgridPaint)
        canvas.drawLine(boardLeft, boardTop + pos, boardLeft + boardSize, boardTop + pos, subgridPaint)
    }

    // Placement preview while dragging
    if (draggingIndex in tray.indices && hoverRow in 0 until gridSize && hoverCol in 0 until gridSize) {
        val piece = tray[draggingIndex]
        if (piece != null && !piece.placed) {
            val valid = canPlace(piece.shape, hoverRow, hoverCol)
            if (valid) previewClear(view, canvas, piece.shape)
            previewPaint.color = if (valid) 0x88FFE082.toInt() else 0x88EF5350.toInt()
            for ((dr, dc) in piece.shape.cells) {
                val r = hoverRow + dr
                val c = hoverCol + dc
                if (r in 0 until gridSize && c in 0 until gridSize) {
                    rect.set(
                        boardLeft + c * cellSize + 3f,
                        boardTop + r * cellSize + 3f,
                        boardLeft + (c + 1) * cellSize - 3f,
                        boardTop + (r + 1) * cellSize - 3f
                    )
                    if (valid) canvas.drawRoundRect(rect, 7f, 7f, previewGlowPaint)
                    canvas.drawRoundRect(rect, 6f, 6f, previewPaint)
                }
            }
        }
    }

    // 3 piece trays
    for (i in 0 until 3) {
        val tLeft = i * trayWidth + 8f
        val tRight = (i + 1) * trayWidth - 8f
        val tTop = trayTop + 4f
        val tBottom = trayTop + trayHeight - 4f
        rect.set(tLeft, tTop, tRight, tBottom)
        canvas.drawRoundRect(rect, 10f, 10f, trayBgPaint)
        if (i == selectedTrayIndex) {
            canvas.drawRoundRect(rect, 10f, 10f, selectedTrayPaint)
        }

        val piece = tray[i]
        if (piece != null && !piece.placed && i != draggingIndex) {
            drawPieceInBox(canvas, piece.shape, tLeft, tTop, tRight - tLeft, tBottom - tTop)
        }
    }

    // Draw dragged piece floating under finger
    if (draggingIndex in tray.indices) {
        val piece = tray[draggingIndex]
        if (piece != null && !piece.placed) {
            val maxR = piece.shape.cells.maxOf { it.first } + 1
            val maxC = piece.shape.cells.maxOf { it.second } + 1
            val startX = dragX - (maxC * cellSize) / 2f
            val startY = dragY - (maxR * cellSize) / 2f - cellSize * 0.6f
            blockPaint.color = piece.shape.color
            for ((dr, dc) in piece.shape.cells) {
                rect.set(
                    startX + dc * cellSize + 2f,
                    startY + dr * cellSize + 2f,
                    startX + (dc + 1) * cellSize - 2f,
                    startY + (dr + 1) * cellSize - 2f
                )
                canvas.drawRoundRect(rect, 6f, 6f, blockPaint)
                canvas.drawRoundRect(rect, 6f, 6f, grainPaint)
                canvas.drawRoundRect(rect, 6f, 6f, bevelShadowPaint)
                canvas.drawLine(rect.left + 3f, rect.top + 2f, rect.right - 3f, rect.top + 2f, bevelLightPaint)
                canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            }
        }
    }
    val now = android.os.SystemClock.uptimeMillis()
    val dt = if (lastFrameAt == 0L) 0.016f else ((now - lastFrameAt).coerceAtMost(50L) / 1000f)
    lastFrameAt = now
    owner.juice?.update(dt)
    owner.juice?.draw(canvas, w, h)
    if (now < feedbackUntil) postInvalidateOnAnimation()
}
