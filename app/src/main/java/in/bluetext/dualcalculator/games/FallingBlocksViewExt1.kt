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
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.FallingBlocksView.*
import `in`.bluetext.dualcalculator.games.core.EndSummary

internal fun FallingBlocksView.initView() {
    orientation = VERTICAL
    setBackgroundColor(FallingBlocksViewConsts.BG_COLOR)
    val pad = dp(10)
    setPadding(pad, pad, pad, pad)

    toneGenerator = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Throwable) {
        null
    }

    scoreText = TextView(context).apply {
        setTextColor(FallingBlocksViewConsts.TEXT_COLOR)
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(4), dp(8), dp(6))
    }
    addView(
        scoreText,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

    boardView = BoardCanvasView(context)
    addView(
        boardView,
        LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    )

    val controlsRow1 = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(8), 0, dp(4))
    }
    controlsRow1.addView(makeControlButton("◀", "#1E2D4A") { moveHorizontal(-1) })
    controlsRow1.addView(makeControlButton("↻", "#2A3F66") { rotatePiece() })
    controlsRow1.addView(makeControlButton("▶", "#1E2D4A") { moveHorizontal(1) })
    addView(
        controlsRow1,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

    val controlsRow2 = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(2), 0, dp(2))
    }
    controlsRow2.addView(makeControlButton("▼ Drop", "#1E2D4A") { softDrop() })
    controlsRow2.addView(makeControlButton("⤓ Hard", "#264653") { hardDrop() })
    controlsRow2.addView(makeControlButton("Hold", "#2A3F66") { holdPiece() })
    controlsRow2.addView(makeControlButton("Pause", "#4A1E2D") { requestPause() })
    addView(
        controlsRow2,
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

}

internal fun FallingBlocksView.makeControlButton(label: String, bgHex: String, onClick: () -> Unit): Button {
    return Button(context).apply {
        text = label
        isAllCaps = false
        setTextColor(FallingBlocksViewConsts.TEXT_COLOR)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            setColor(Color.parseColor(bgHex))
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), FallingBlocksViewConsts.BORDER_COLOR)
        }
        setPadding(dp(8), dp(10), dp(8), dp(10))
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            val m = dp(4)
            setMargins(m, 0, m, 0)
        }
        setOnClickListener { onClick() }
    }
}

internal fun FallingBlocksView.restartGame() {
    gameContext?.round?.reset()
    handler.removeCallbacksAndMessages(null)
    juice.clear()
    juiceFrames = 0
    for (r in 0 until FallingBlocksViewConsts.ROWS) {
        for (c in 0 until FallingBlocksViewConsts.COLS) {
            board[r][c] = 0
        }
    }
    score = 0
    linesCleared = 0
    level = 1
    gameOver = false
    elapsed = 0L; held = null; usedHold = false; bag.reset()
    nextTetromino = randomTetromino()
    spawnPiece()
    updateHud()
    boardView.invalidate()
    resumeGame()
}

internal fun FallingBlocksView.currentTickDelay(): Long {
    val delay = FallingBlocksViewConsts.BASE_TICK_MS - (level - 1) * FallingBlocksViewConsts.LEVEL_STEP_MS
    return delay.coerceAtLeast(FallingBlocksViewConsts.MIN_TICK_MS)
}

internal fun FallingBlocksView.spawnPiece(swapped: Tetromino? = null) {
    gravity = 0; grounded = 0
    val tet = swapped ?: nextTetromino
    if (swapped == null) nextTetromino = randomTetromino()
    val matrix = cloneMatrix(tet.shape)
    val startCol = (FallingBlocksViewConsts.COLS - matrix[0].size) / 2
    val piece = ActivePiece(tet, matrix, 0, startCol)
    if (!canPlace(piece.matrix, piece.row, piece.col)) {
        currentPiece = null
        juice.shake(16f, 0.3f)
        gameContext?.audio?.playSfx("over") ?: playTone(ToneGenerator.TONE_SUP_ERROR, 260)
        gameContext?.haptics?.error()
        finishMode(false)
    } else {
        currentPiece = piece
    }
}

internal fun FallingBlocksView.canPlace(matrix: Array<IntArray>, row: Int, col: Int): Boolean {
    for (r in matrix.indices) {
        for (c in matrix[r].indices) {
            if (matrix[r][c] == 0) continue
            val nr = row + r
            val nc = col + c
            if (nc < 0 || nc >= FallingBlocksViewConsts.COLS || nr < 0 || nr >= FallingBlocksViewConsts.ROWS) return false
            if (board[nr][nc] != 0) return false
        }
    }
    return true
}

internal fun FallingBlocksView.moveHorizontal(dx: Int) {
    val piece = currentPiece ?: return
    if (gameOver) return
    if (canPlace(piece.matrix, piece.row, piece.col + dx)) {
        piece.col += dx
        gameContext?.audio?.playSfx("click") ?: playTone(ToneGenerator.TONE_PROP_BEEP, 25)
        boardView.invalidate()
    }
}

internal fun FallingBlocksView.rotatePiece() {
    val piece = currentPiece ?: return
    if (gameOver) return
    val h = piece.matrix.size
    val w = piece.matrix[0].size
    val rotated = Array(w) { r ->
        IntArray(h) { c ->
            piece.matrix[h - 1 - c][r]
        }
    }
    // Simple wall-kick offsets
    val kicks = intArrayOf(0, -1, 1, -2, 2)
    for (dx in kicks) {
        if (canPlace(rotated, piece.row, piece.col + dx)) {
            piece.matrix = rotated
            piece.col += dx
            gameContext?.audio?.playMaterial("metal") ?: playTone(ToneGenerator.TONE_PROP_BEEP2, 35)
            gameContext?.haptics?.light()
            boardView.invalidate()
            return
        }
    }
}
