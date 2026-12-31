package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView.BlockShape

private fun BlockShape.rotated(): BlockShape {
    val last = cells.maxOf { it.first }
    return copy(cells = cells.map { (r, c) -> c to last - r })
}

internal fun WoodBlockPuzzleView.rotationFits(): Boolean {
    for (piece in tray) {
        if (piece == null || piece.placed) continue
        val shape = piece.shape.rotated()
        for (r in board.indices) for (c in board.indices) if (canPlace(shape, r, c)) return true
    }
    return false
}

internal fun WoodBlockPuzzleView.rotateSelected() {
    if (!rotateAvailable) { statusText.text = "Rotation already used"; return }
    val piece = tray.getOrNull(selectedTrayIndex)
    if (piece == null || piece.placed) { statusText.text = "Select a piece first"; return }
    tray[selectedTrayIndex] = piece.copy(shape = piece.shape.rotated())
    rotateAvailable = false
    canvasView.invalidate()
    if (!anyPieceFits()) session.finish(score, session.level.target == 0)
}

internal fun WoodBlockPuzzleView.previewClear(view: WoodBlockPuzzleView.BoardCanvasView, canvas: Canvas, shape: BlockShape) = with(view) {
    var mask = 0L
    for (i in board.indices) {
        var row = true
        var col = true
        var box = true
        for (j in board.indices) {
            if (!filled(shape, i, j)) row = false
            if (!filled(shape, j, i)) col = false
            if (!filled(shape, i / 3 * 3 + j / 3, i % 3 * 3 + j % 3)) box = false
        }
        if (row) mask = mask or (1L shl i)
        if (col) mask = mask or (1L shl (9 + i))
        if (box) mask = mask or (1L shl (18 + i))
    }
    previewPaint.color = 0x99FFF59D.toInt()
    for (r in board.indices) for (c in board.indices) {
        val bits = (1L shl r) or (1L shl (9 + c)) or (1L shl (18 + r / 3 * 3 + c / 3))
        if (mask and bits == 0L) continue
        val x = boardLeft + c * cellSize
        val y = boardTop + r * cellSize
        canvas.drawRect(x, y, x + cellSize, y + cellSize, previewPaint)
    }
}

private fun WoodBlockPuzzleView.filled(shape: BlockShape, r: Int, c: Int): Boolean {
    if (board[r][c] != 0) return true
    for (i in shape.cells.indices) {
        val offset = shape.cells[i]
        if (canvasView.hoverRow + offset.first == r && canvasView.hoverCol + offset.second == c) return true
    }
    return false
}
