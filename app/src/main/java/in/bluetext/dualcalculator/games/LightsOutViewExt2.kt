package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.LightsOutView.*

internal fun LightsOutView.isAllOff(target: Array<BooleanArray>): Boolean {
    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            if (target[r][c]) return false
        }
    }
    return true
}

internal fun LightsOutView.onTileTapped(row: Int, col: Int) {
    if (levelSolved) return

    toggleCross(board, row, col)
    hint = -1
    ripple = row * gridSize + col
    rippleMask = 0L
    for (r in max(0, row - 1)..min(gridSize - 1, row + 1)) {
        for (c in max(0, col - 1)..min(gridSize - 1, col + 1)) {
            if (kotlin.math.abs(r - row) + kotlin.math.abs(c - col) <= 1) {
                rippleMask = rippleMask or (1L shl (r * gridSize + c))
            }
        }
    }
    rippleStart = android.os.SystemClock.uptimeMillis()
    remaining = remaining xor (1L shl ripple)
    moves++
    playAction("click")
    ctx.audio.playNote(340.0 + (moves % 8) * 26.0, 0.1)
    boardView.animate().cancel()
    boardView.scaleX = 0.985f
    boardView.scaleY = 0.985f
    boardView.animate().scaleX(1f).scaleY(1f).setDuration(150).start()

    if (isAllOff(board)) {
        levelSolved = true
        val levelScore = max(10, 100 + level * 25 - moves * 4)
        totalScore += levelScore
        ctx.audio.playSfx("clear")
        ctx.haptics.success()
        session.finish(moves, true)
    }

    updateHud()
    boardView.invalidate()
}

internal fun LightsOutView.updateHud() {
    levelText.text = "Level $level"
    movesText.text = "Moves $moves"
    statusText.text = if (levelSolved) {
        "Cleared! Total score: $totalScore"
    } else {
        "Tap a tile to toggle it and its neighbors"
    }
    statusText.setTextColor(
        Color.parseColor(if (levelSolved) "#5EF2FF" else "#A7B6D6")
    )
    nextLevelButton.isEnabled = true
    nextLevelButton.alpha = if (levelSolved) 1f else 0.78f
}

internal fun LightsOutView.playAction(name: String) {
    ctx.audio.playSfx(name)
    ctx.haptics.light()
}

internal fun LightsOutView.lightsoutboardview_onTouchEvent(view: LightsOutBoardView, event: MotionEvent): Boolean = with(view) {
    if (event.action != MotionEvent.ACTION_DOWN) return@with true
    if (boardSize <= 0f || cellSize <= 0f) return@with false

    val outerPad = dp(8).toFloat()
    val relX = event.x - (boardLeft + outerPad)
    val relY = event.y - (boardTop + outerPad)
    if (relX < 0f || relY < 0f) return@with false

    val stride = cellSize + gap
    val col = (relX / stride).toInt()
    val row = (relY / stride).toInt()
    if (row !in 0 until gridSize || col !in 0 until gridSize) return@with false

    // Ignore taps strictly in the gap between tiles.
    if (relX - col * stride > cellSize || relY - row * stride > cellSize) return@with false

    onTileTapped(row, col)
    performClick()
    return@with true
}
