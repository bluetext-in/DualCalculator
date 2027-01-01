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

internal fun WoodBlockPuzzleView.initView() {
    orientation = VERTICAL
    setBackgroundColor(0xFF3E2723.toInt())
    val pad = (12 * resources.displayMetrics.density).toInt()
    setPadding(pad, pad, pad, pad)

    toneGenerator = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 70)
    } catch (_: Exception) {
        null
    }

    val header = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    scoreText = TextView(context).apply {
        text = "Score: 0"
        setTextColor(0xFFFFE0B2.toInt())
        textSize = 18f
        layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    }

    val restartBtn = Button(context).apply {
        text = "Pause"
        setOnClickListener { session.pauseCard() }
    }

    header.addView(scoreText)
    header.addView(Button(context).apply {
        text = "Rotate"
        setOnClickListener { rotateSelected() }
    })
    header.addView(restartBtn)
    addView(header)

    statusText = TextView(context).apply {
        text = "Tap a piece or drag to place"
        setTextColor(0xFFD7CCC8.toInt())
        textSize = 13f
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, pad / 2, 0, pad / 2)
    }
    addView(statusText)

    canvasView = BoardCanvasView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    }
    addView(canvasView)

    refillTray()
    updateScoreUi()
}

internal fun WoodBlockPuzzleView.playTone(tone: Int, durationMs: Int = 80) {
    actionSound(tone)
}

internal fun WoodBlockPuzzleView.resetGame() {
    juice?.clear()
    canvasView.feedbackUntil = 0L
    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            board[r][c] = 0
        }
    }
    score = 0
    combo = 0
    rotateAvailable = true
    gameOver = false
    selectedTrayIndex = -1
    refillTray()
    statusText.text = "Tap a piece or drag to place"
    updateScoreUi()
    canvasView.invalidate()
}

internal fun WoodBlockPuzzleView.refillTray() {
    for (i in tray.indices) {
        val shape = shapes[Random.nextInt(shapes.size)]
        tray[i] = TrayPiece(shape, placed = false)
    }
}

internal fun WoodBlockPuzzleView.canPlace(shape: BlockShape, row: Int, col: Int): Boolean {
    for ((dr, dc) in shape.cells) {
        val r = row + dr
        val c = col + dc
        if (r !in 0 until gridSize || c !in 0 until gridSize) return false
        if (board[r][c] != 0) return false
    }
    return true
}

internal fun WoodBlockPuzzleView.placePiece(trayIdx: Int, row: Int, col: Int): Boolean {
    if (gameOver) return false
    val piece = tray.getOrNull(trayIdx) ?: return false
    if (piece.placed) return false
    if (!canPlace(piece.shape, row, col)) {
        playTone(ToneGenerator.TONE_SUP_ERROR, 60)
        return false
    }

    for ((dr, dc) in piece.shape.cells) {
        board[row + dr][col + dc] = piece.shape.color
    }
    piece.placed = true
    selectedTrayIndex = -1

    val cellPoints = piece.shape.cells.size * 10
    val clearedCount = clearCompletedLinesAndBoxes()
    emitPlacementFeedback(row, col, piece.shape.color, clearedCount)
    combo = if (clearedCount > 0) combo + 1 else 0
    val bonusPoints = clearedCount * 50 * combo
    score += cellPoints + bonusPoints

    if (clearedCount > 0) {
        playTone(ToneGenerator.TONE_PROP_ACK, 120)
        statusText.text = "Cleared $clearedCount × $combo! +${cellPoints + bonusPoints}"
    } else {
        playTone(ToneGenerator.TONE_PROP_BEEP, 60)
        statusText.text = "+$cellPoints"
    }

    if (tray.all { it == null || it.placed }) {
        refillTray()
    }

    if (session.level.target > 0 && score >= session.level.target) {
        gameOver = true
        session.finish(score, true)
    } else if (!anyPieceFits() && rotateAvailable && rotationFits()) {
        statusText.text = "No moves. Select a piece and rotate."
    } else if (!anyPieceFits()) {
        gameOver = true
        statusText.text = "Game Over! Score: $score"
        playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200)
        session.finish(score, session.level.target == 0)
    }

    updateScoreUi()
    canvasView.invalidate()
    return true
}
