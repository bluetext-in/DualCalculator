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

    val sideWidth = (width * 0.24f).coerceAtLeast(dp(64).toFloat())
    val availableW = (width - sideWidth - dp(10)).coerceAtLeast(100f)
    val availableH = (height - dp(8)).toFloat().coerceAtLeast(200f)

    val cellSize = minOf(availableW / FallingBlocksViewConsts.COLS, availableH / FallingBlocksViewConsts.ROWS)
    val boardW = cellSize * FallingBlocksViewConsts.COLS
    val boardH = cellSize * FallingBlocksViewConsts.ROWS
    val left = ((availableW - boardW) / 2f).coerceAtLeast(dp(2).toFloat())
    val top = (height - boardH) / 2f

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
    val panelW = (width - panelLeft - dp(2)).coerceAtLeast(dp(56).toFloat())
    val panelH = dp(112).toFloat()
    val panelTop = top

    fillPaint.color = FallingBlocksViewConsts.PANEL_COLOR
    rect.set(panelLeft, panelTop, panelLeft + panelW, panelTop + panelH)
    canvas.drawRoundRect(rect, dp(8).toFloat(), dp(8).toFloat(), fillPaint)

    strokePaint.color = FallingBlocksViewConsts.BORDER_COLOR
    strokePaint.strokeWidth = dp(1).toFloat()
    canvas.drawRoundRect(rect, dp(8).toFloat(), dp(8).toFloat(), strokePaint)

    labelPaint.textSize = dp(12).toFloat()
    canvas.drawText("NEXT", panelLeft + panelW / 2f, panelTop + dp(20), labelPaint)

    val shape = nextTetromino.shape
    val previewCell = minOf(
        (panelW - dp(16)) / 4f,
        (panelH - dp(38)) / 4f
    ).coerceAtLeast(dp(8).toFloat())
    val previewW = shape[0].size * previewCell
    val previewH = shape.size * previewCell
    val px = panelLeft + (panelW - previewW) / 2f
    val py = panelTop + dp(28) + (panelH - dp(34) - previewH) / 2f

    for (r in shape.indices) {
        for (c in shape[r].indices) {
            if (shape[r][c] != 0) {
                drawCell(canvas, px, py, previewCell, r, c, nextTetromino.color, alpha = 255)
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
