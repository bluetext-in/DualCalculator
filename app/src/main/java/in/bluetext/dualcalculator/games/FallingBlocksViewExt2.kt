package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.media.ToneGenerator
import `in`.bluetext.dualcalculator.games.FallingBlocksView.*
import `in`.bluetext.dualcalculator.games.core.AchievementRegistry
import `in`.bluetext.dualcalculator.games.core.ProgressionService

internal fun FallingBlocksView.softDrop() {
    if (gameOver) return
    stepDown(fromGravity = false)
}

internal fun FallingBlocksView.hardDrop() {
    val piece = currentPiece ?: return
    if (gameOver) return
    var dropped = 0
    while (canPlace(piece.matrix, piece.row + 1, piece.col)) {
        piece.row += 1
        dropped += 1
    }
    if (dropped > 0) {
        score += dropped * 2
    }
    gameContext?.audio?.playMaterial("metal", 1f + dropped * 0.03f)
    gameContext?.haptics?.medium()
    lockAndAdvance(piece)
}

internal fun FallingBlocksView.stepDown(fromGravity: Boolean) {
    val piece = currentPiece ?: return
    if (canPlace(piece.matrix, piece.row + 1, piece.col)) {
        piece.row += 1
        if (!fromGravity) {
            score += 1
            gameContext?.audio?.playSfx("click")
            updateHud()
        }
        boardView.invalidate()
    }
}

internal fun FallingBlocksView.lockAndAdvance(piece: ActivePiece) {
    for (r in piece.matrix.indices) {
        for (c in piece.matrix[r].indices) {
            if (piece.matrix[r][c] != 0) {
                val br = piece.row + r
                val bc = piece.col + c
                if (br in 0 until FallingBlocksViewConsts.ROWS && bc in 0 until FallingBlocksViewConsts.COLS) {
                    board[br][bc] = piece.tetromino.color
                }
            }
        }
    }
    val cleared = clearFullLines()
    if (cleared > 0) {
        juiceFrames = 48
        gameContext?.juice?.burst(410f, 720f, 0xFF8CF5E4.toInt(), (cleared * 12).coerceAtMost(48))
        val base = if (cleared < FallingBlocksViewConsts.LINE_SCORES.size) FallingBlocksViewConsts.LINE_SCORES[cleared] else 800
        score += base * level
        linesCleared += cleared
        level = 1 + (linesCleared / FallingBlocksViewConsts.LINES_PER_LEVEL)
        if (score > bestScore) bestScore = score
        if (cleared >= 4) {
            juice.shake(20f, 0.35f)
            juice.hitStop(60L)
            juice.flash(Color.WHITE, 0.45f)
            juice.popup("QUAD! +${base * level}", 540f, 580f, 0xFFFDE047.toInt())
            gameContext?.audio?.playSfx("win") ?: playTone(ToneGenerator.TONE_PROP_ACK, 120)
            gameContext?.haptics?.heavy()
            AchievementRegistry.recordEvent(
                context.getSharedPreferences(ProgressionService.PREFS_NAME, Context.MODE_PRIVATE),
                "blocks_quad"
            )
        } else {
            juice.popup("+$cleared LINE${if (cleared > 1) "S" else ""}", 540f, 640f, 0xFF7DF5E1.toInt())
            gameContext?.audio?.playSfx("coin", cleared) ?: playTone(ToneGenerator.TONE_PROP_ACK, 120)
            gameContext?.haptics?.medium()
        }
        if (mode == 2 && linesCleared >= 40) {
            finishMode(true)
            return
        }
    } else {
        juiceFrames = 24
        gameContext?.juice?.burst(410f, 760f, piece.tetromino.color, 5)
        gameContext?.audio?.playMaterial("stone") ?: playTone(ToneGenerator.TONE_CDMA_PIP, 35)
        gameContext?.haptics?.light()
    }
    usedHold = false
    spawnPiece()
    updateHud()
    boardView.invalidate()
}

internal fun FallingBlocksView.clearFullLines(): Int {
    var cleared = 0
    var r = FallingBlocksViewConsts.ROWS - 1
    while (r >= 0) {
        var full = true
        for (c in 0 until FallingBlocksViewConsts.COLS) {
            if (board[r][c] == 0) {
                full = false
                break
            }
        }
        if (full) {
            cleared += 1
            val clearedRow = board[r]
            for (nr in r downTo 1) {
                board[nr] = board[nr - 1]
            }
            board[0] = clearedRow
            board[0].fill(0)
        } else {
            r -= 1
        }
    }
    return cleared
}

internal fun FallingBlocksView.computeGhostRow(piece: ActivePiece): Int {
    var ghostRow = piece.row
    while (canPlace(piece.matrix, ghostRow + 1, piece.col)) {
        ghostRow += 1
    }
    return ghostRow
}

internal fun FallingBlocksView.updateHud() {
    val status = when (mode) {
        2 -> " /40 · ${elapsed / 1000}s"
        3 -> " · ${120 - elapsed / 1000}s"
        else -> ""
    }
    val best = maxOf(bestScore, gameContext?.progression?.getBestScore(gameKey) ?: 0)
    val modeName = when (mode) { 2 -> "Sprint"; 3 -> "Ultra"; else -> "Marathon" }
    scoreText.text = "$modeName · $score · $linesCleared lines · Lv $level · Best $best$status"
}

internal fun FallingBlocksView.playTone(toneType: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(toneType, durationMs)
    } catch (_: Throwable) {
        // Ignore audio failures
    }
}

internal fun FallingBlocksView.boardcanvasview_drawCell(view: BoardCanvasView, canvas: Canvas,
            originX: Float,
            originY: Float,
            cellSize: Float,
            row: Int,
            col: Int,
            color: Int,
            alpha: Int,
            active: Boolean = false) = with(view) {
    val inset = 1.5f
    val x = originX + col * cellSize + inset
    val y = originY + row * cellSize + inset
    val size = cellSize - inset * 2f
    rect.set(x, y, x + size, y + size)

    val tinted = materials.tint(color)
    fillPaint.color = tinted
    fillPaint.alpha = alpha
    canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), fillPaint)
    materials.drawRelief(canvas, x, y, size, tinted, alpha, active)

    strokePaint.color = Color.argb(90, 255, 255, 255)
    strokePaint.strokeWidth = 1f
    canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), strokePaint)
}

internal fun FallingBlocksView.boardcanvasview_drawGhostCell(view: BoardCanvasView, canvas: Canvas,
            originX: Float,
            originY: Float,
            cellSize: Float,
            row: Int,
            col: Int,
            color: Int) = with(view) {
    val inset = 2f
    val x = originX + col * cellSize + inset
    val y = originY + row * cellSize + inset
    val size = cellSize - inset * 2f
    rect.set(x, y, x + size, y + size)

    fillPaint.color = materials.tint(color)
    fillPaint.alpha = 55
    canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), fillPaint)

    strokePaint.color = Color.argb(140, Color.red(color), Color.green(color), Color.blue(color))
    strokePaint.strokeWidth = 1.5f
    canvas.drawRoundRect(rect, dp(3).toFloat(), dp(3).toFloat(), strokePaint)
}
