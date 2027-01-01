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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView.*

internal fun WoodBlockPuzzleView.clearCompletedLinesAndBoxes(): Int {
    var fullRows = 0
    var fullCols = 0
    var fullBoxes = 0
    for (r in 0 until gridSize) {
        var full = true
        for (c in 0 until gridSize) if (board[r][c] == 0) full = false
        if (full) fullRows = fullRows or (1 shl r)
    }
    for (c in 0 until gridSize) {
        var full = true
        for (r in 0 until gridSize) if (board[r][c] == 0) full = false
        if (full) fullCols = fullCols or (1 shl c)
    }
    for (br in 0 until 3) {
        for (bc in 0 until 3) {
            var allFilled = true
            for (r in br * 3 until br * 3 + 3) {
                for (c in bc * 3 until bc * 3 + 3) {
                    if (board[r][c] == 0) {
                        allFilled = false
                        break
                    }
                }
                if (!allFilled) break
            }
            if (allFilled) fullBoxes = fullBoxes or (1 shl (br * 3 + bc))
        }
    }

    for (r in 0 until gridSize) if (fullRows and (1 shl r) != 0) {
        for (c in 0 until gridSize) board[r][c] = 0
    }
    for (c in 0 until gridSize) if (fullCols and (1 shl c) != 0) {
        for (r in 0 until gridSize) board[r][c] = 0
    }
    for (box in 0 until 9) if (fullBoxes and (1 shl box) != 0) {
        val br = box / 3
        val bc = box % 3
        for (r in br * 3 until br * 3 + 3) {
            for (c in bc * 3 until bc * 3 + 3) {
                board[r][c] = 0
            }
        }
    }
    return fullRows.countOneBits() + fullCols.countOneBits() + fullBoxes.countOneBits()
}

internal fun WoodBlockPuzzleView.anyPieceFits(): Boolean {
    for (piece in tray) {
        if (piece == null || piece.placed) continue
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (canPlace(piece.shape, r, c)) return true
            }
        }
    }
    return false
}

internal fun WoodBlockPuzzleView.updateScoreUi() {
    val target = session.level.target
    val progress = if (target == 0) "Endless · Score $score" else "Score $score/$target"
    val best = maxOf(score, ctx.progression.getBestScore(ctx.gameId))
    scoreText.text = "${session.level.name} · $progress · Best $best"
}

internal fun WoodBlockPuzzleView.boardcanvasview_drawPieceInBox(view: BoardCanvasView, canvas: Canvas, shape: BlockShape, left: Float, top: Float, w: Float, h: Float) = with(view) {
    val rows = shape.cells.maxOf { it.first } + 1
    val cols = shape.cells.maxOf { it.second } + 1
    val maxCell = min((w * 0.8f) / cols, (h * 0.8f) / rows)
    val totalW = cols * maxCell
    val totalH = rows * maxCell
    val ox = left + (w - totalW) / 2f
    val oy = top + (h - totalH) / 2f

    blockPaint.color = shape.color
    for ((dr, dc) in shape.cells) {
        rect.set(
            ox + dc * maxCell + 2f,
            oy + dr * maxCell + 2f,
            ox + (dc + 1) * maxCell - 2f,
            oy + (dr + 1) * maxCell - 2f
        )
        canvas.drawRoundRect(rect, 4f, 4f, blockPaint)
        canvas.drawRoundRect(rect, 4f, 4f, grainPaint)
        canvas.drawRoundRect(rect, 4f, 4f, bevelShadowPaint)
        canvas.drawLine(rect.left + 3f, rect.top + 2f, rect.right - 3f, rect.top + 2f, bevelLightPaint)
        canvas.drawRoundRect(rect, 4f, 4f, borderPaint)
    }
}

internal fun WoodBlockPuzzleView.boardcanvasview_updateHover(view: BoardCanvasView, x: Float, y: Float) = with(view) {
    val piece = tray.getOrNull(draggingIndex) ?: run {
        hoverRow = -1
        hoverCol = -1
        return@with
    }
    val maxR = piece.shape.cells.maxOf { it.first } + 1
    val maxC = piece.shape.cells.maxOf { it.second } + 1
    val anchorX = x - (maxC * cellSize) / 2f + cellSize * 0.5f
    val anchorY = y - (maxR * cellSize) / 2f - cellSize * 0.6f + cellSize * 0.5f

    if (anchorX in boardLeft..(boardLeft + boardSize) && anchorY in boardTop..(boardTop + boardSize)) {
        hoverCol = ((anchorX - boardLeft) / cellSize).toInt()
        hoverRow = ((anchorY - boardTop) / cellSize).toInt()
    } else {
        hoverRow = -1
        hoverCol = -1
    }
}
