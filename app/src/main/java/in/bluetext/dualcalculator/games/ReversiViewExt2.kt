package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ReversiView.*

internal fun ReversiView.maybeTriggerAi() {
    if (!vsAi || gameOver || currentPlayer != ReversiViewConsts.WHITE || aiThinking) return
    aiThinking = true
    handler.postDelayed({
        aiThinking = false
        if (gameOver || currentPlayer != ReversiViewConsts.WHITE || !vsAi) return@postDelayed
        val moves = getValidMoves(ReversiViewConsts.WHITE)
        if (moves.isEmpty()) {
            val blackMoves = getValidMoves(ReversiViewConsts.BLACK)
            if (blackMoves.isNotEmpty()) {
                currentPlayer = ReversiViewConsts.BLACK
                updateUi("White has no moves — passed")
            } else {
                finishGame()
            }
            boardView.invalidate()
            return@postDelayed
        }
        val best = moves.entries.maxByOrNull { (pos, flips) ->
            val (r, c) = pos
            ReversiViewConsts.WEIGHTS[r][c] + flips.size * 3
        }?.key
        if (best != null) {
            makeMove(best.first, best.second)
        }
    }, ReversiViewConsts.AI_DELAY_MS)
}

internal fun ReversiView.finishGame() {
    gameOver = true
    val blackCount = countDiscs(ReversiViewConsts.BLACK)
    val whiteCount = countDiscs(ReversiViewConsts.WHITE)
    val message = when {
        blackCount > whiteCount -> "Black wins! ($blackCount – $whiteCount)"
        whiteCount > blackCount -> "White wins! ($whiteCount – $blackCount)"
        else -> "Draw! ($blackCount – $whiteCount)"
    }
    statusText.text = message
    scoreText.text = "● Black: $blackCount   ○ White: $whiteCount"
    playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
    onScore(gameKey, blackCount)
}

internal fun ReversiView.updateUi(note: String? = null) {
    val blackCount = countDiscs(ReversiViewConsts.BLACK)
    val whiteCount = countDiscs(ReversiViewConsts.WHITE)
    scoreText.text = "● Black: $blackCount   ○ White: $whiteCount"
    if (gameOver) return
    val turnLabel = if (currentPlayer == ReversiViewConsts.BLACK) {
        "Black's turn"
    } else {
        if (vsAi) "White's turn (AI)" else "White's turn"
    }
    statusText.text = if (note != null) "$turnLabel • $note" else turnLabel
}

internal fun ReversiView.playTone(toneType: Int, durationMs: Int) {
    if (!isSoundOn()) return
    runCatching {
        toneGenerator?.startTone(toneType, durationMs)
    }
}

internal fun ReversiView.boardview_onTouchEvent(view: BoardView, event: MotionEvent): Boolean = with(view) {
    if (event.action != MotionEvent.ACTION_UP) return@with true
    if (gameOver || aiThinking || (vsAi && currentPlayer == ReversiViewConsts.WHITE)) return@with true
    if (cellSize <= 0f) return@with true

    val c = ((event.x - boardLeft) / cellSize).toInt()
    val r = ((event.y - boardTop) / cellSize).toInt()
    if (r in 0 until ReversiViewConsts.SIZE && c in 0 until ReversiViewConsts.SIZE) {
        makeMove(r, c)
    }
    return@with true
}
