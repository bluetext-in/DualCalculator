package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.FallingBlocksView.*

internal fun FallingBlocksView.boardcanvasview_onDrawImpl(view: BoardCanvasView, canvas: Canvas) = with(view) {
    canvas.drawColor(FallingBlocksViewConsts.BG_COLOR)

    val lw = 1080f
    val lh = 1440f
    val sideWidth = (lw * 0.24f).coerceAtLeast(180f)
    val availableW = (lw - sideWidth - 28f).coerceAtLeast(100f)
    val availableH = (lh - 24f).coerceAtLeast(200f)

    val cellSize = minOf(availableW / FallingBlocksViewConsts.COLS, availableH / FallingBlocksViewConsts.ROWS)
    val boardW = cellSize * FallingBlocksViewConsts.COLS
    val boardH = cellSize * FallingBlocksViewConsts.ROWS
    val left = ((availableW - boardW) / 2f).coerceAtLeast(dp(2).toFloat())
    val top = (1440f - boardH) / 2f

    // Board background & border
    fillPaint.color = FallingBlocksViewConsts.PANEL_COLOR
    rect.set(left, top, left + boardW, top + boardH)
    canvas.drawRoundRect(rect, dp(6).toFloat(), dp(6).toFloat(), fillPaint)

    strokePaint.color = FallingBlocksViewConsts.GRID_COLOR
    strokePaint.strokeWidth = 1f
    for (r in 0..FallingBlocksViewConsts.ROWS) {
        val y = top + r * cellSize
        canvas.drawLine(left, y, left + boardW, y, strokePaint)
    }
    for (c in 0..FallingBlocksViewConsts.COLS) {
        val x = left + c * cellSize
        canvas.drawLine(x, top, x, top + boardH, strokePaint)
    }

    // Locked cells
    for (r in 0 until FallingBlocksViewConsts.ROWS) {
        for (c in 0 until FallingBlocksViewConsts.COLS) {
            val color = board[r][c]
            if (color != 0) {
                drawCell(canvas, left, top, cellSize, r, c, color, alpha = 255)
            }
        }
    }

    // Ghost + active piece
    val piece = currentPiece
    if (piece != null) {
        val ghostRow = computeGhostRow(piece)
        for (r in piece.matrix.indices) {
            for (c in piece.matrix[r].indices) {
                if (piece.matrix[r][c] != 0) {
                    drawGhostCell(
                        canvas,
                        left,
                        top,
                        cellSize,
                        ghostRow + r,
                        piece.col + c,
                        piece.tetromino.color
                    )
                }
            }
        }
        for (r in piece.matrix.indices) {
            for (c in piece.matrix[r].indices) {
                if (piece.matrix[r][c] != 0) {
                    drawCell(
                        canvas,
                        left,
                        top,
                        cellSize,
                        piece.row + r,
                        piece.col + c,
                        piece.tetromino.color,
                        alpha = 255
                    )
                }
            }
        }
    }

    // Board outer border
    strokePaint.color = FallingBlocksViewConsts.BORDER_COLOR
    strokePaint.strokeWidth = dp(2).toFloat()
    rect.set(left, top, left + boardW, top + boardH)
    canvas.drawRoundRect(rect, dp(6).toFloat(), dp(6).toFloat(), strokePaint)

    // Next piece indicator panel
    val panelLeft = left + boardW + dp(10)
    val panelW = (1080f - panelLeft - 8f).coerceAtLeast(150f)
    val panelH = 225f
    val panelTop = top

    fillPaint.color = FallingBlocksViewConsts.PANEL_COLOR
    rect.set(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH)
    canvas.drawRoundRect(rect, dp(8).toFloat(), dp(8).toFloat(), fillPaint)

    strokePaint.color = FallingBlocksViewConsts.BORDER_COLOR
    strokePaint.strokeWidth = dp(1).toFloat()
    canvas.drawRoundRect(rect, dp(8).toFloat(), dp(8).toFloat(), strokePaint)

    labelPaint.textSize = dp(12).toFloat()
    canvas.drawText("NEXT", panelLeft + panelW / 2f, panelTop + dp(20), labelPaint)

    for (slot in 0..3) {
    val item = when (slot) {
        0 -> nextTetromino
        3 -> held ?: continue
        else -> FallingBlocksViewConsts.SHAPES[bag.peek(slot - 1)]
    }
    val shape = item.shape
    val previewCell = minOf(
        (panelW - dp(16)) / 4f,
        (panelH - dp(38)) / 4f
    ).coerceAtLeast(dp(8).toFloat())
    val previewW = shape[0].size * previewCell
    val previewH = shape.size * previewCell
    val px = panelLeft + (panelW - previewW) / 2f
    val py = panelTop + slot * panelH + dp(28) + (panelH - dp(34) - previewH) / 2f
    if (slot == 3) canvas.drawText("HOLD", panelLeft + panelW / 2f, panelTop + slot * panelH, labelPaint)

    for (r in shape.indices) {
        for (c in shape[r].indices) {
            if (shape[r][c] != 0) {
                drawCell(canvas, px, py, previewCell, r, c, item.color, alpha = 255)
            }
        }
    }

    }
    if (gameOver) {
        fillPaint.color = Color.argb(185, 9, 14, 26)
        rect.set(left, top, left + boardW, top + boardH)
        canvas.drawRoundRect(rect, dp(6).toFloat(), dp(6).toFloat(), fillPaint)

        textPaint.textSize = dp(20).toFloat()
        canvas.drawText("GAME OVER", left + boardW / 2f, top + boardH / 2f - dp(6), textPaint)
        labelPaint.textSize = dp(13).toFloat()
        canvas.drawText("Tap Restart", left + boardW / 2f, top + boardH / 2f + dp(18), labelPaint)
    }
}
