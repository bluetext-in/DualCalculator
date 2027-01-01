package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.TypedValue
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
import `in`.bluetext.dualcalculator.games.SudokuView.*

internal fun SudokuView.applyHint() {
    if (solved) return
    val candidates = mutableListOf<Pair<Int, Int>>()
    for (r in 0 until 9) {
        for (c in 0 until 9) {
            if (!given[r][c] && board[r][c] != solution[r][c]) {
                candidates.add(r to c)
            }
        }
    }
    if (candidates.isEmpty()) return
    val (r, c) = candidates.random()
    board[r][c] = solution[r][c]
    selectedRow = r
    selectedCol = c
    hintsUsed++
    boardView.pulseCell(r, c, 0xFF4DD0E1.toInt(), 12)
    recomputeConflicts()
    playTone(ToneGenerator.TONE_PROP_BEEP2, 80)
    updateStatus("Hint filled! • Hints: $hintsUsed • Mistakes: $mistakes")
    boardView.invalidate()
    checkWin()
}

internal fun SudokuView.recomputeConflicts(): Boolean {
    var anyConflict = false
    for (r in 0 until 9) {
        for (c in 0 until 9) {
            conflicts[r][c] = false
        }
    }
    for (r in 0 until 9) {
        for (c in 0 until 9) {
            val v = board[r][c]
            if (v == 0) continue
            for (k in 0 until 9) {
                if (k != c && board[r][k] == v) {
                    conflicts[r][c] = true
                    conflicts[r][k] = true
                    anyConflict = true
                }
                if (k != r && board[k][c] == v) {
                    conflicts[r][c] = true
                    conflicts[k][c] = true
                    anyConflict = true
                }
            }
            val br = (r / 3) * 3
            val bc = (c / 3) * 3
            for (dr in 0 until 3) {
                for (dc in 0 until 3) {
                    val nr = br + dr
                    val nc = bc + dc
                    if ((nr != r || nc != c) && board[nr][nc] == v) {
                        conflicts[r][c] = true
                        conflicts[nr][nc] = true
                        anyConflict = true
                    }
                }
            }
        }
    }
    return anyConflict
}

internal fun SudokuView.checkWin() {
    for (r in 0 until 9) {
        for (c in 0 until 9) {
            if (board[r][c] == 0 || conflicts[r][c]) return
        }
    }
    solved = true
    val score = (1000 - hintsUsed * 50 - mistakes * 25).coerceAtLeast(100)
    updateStatus("Solved! Score: $score")
    boardView.pulseCell(-1, -1, 0xFFB6F7D6.toInt(), 28)
    playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250)
    session.finish(maxOf(1, seconds), true, seconds + 1 + hintsUsed * 60 + mistakes * 30)
}

internal fun SudokuView.updateStatus(msg: String) {
    var remaining = 0
    for (row in board) for (value in row) if (value == 0) remaining++
    val best = ctx.progression.getBestScore(ctx.gameId)
    val bestLabel = if (best > 0) "${best}s" else "—"
    statusText.text = "${session.level.name} · ${seconds}s · $remaining left · Best $bestLabel · ${if (pencil) "Notes · " else ""}$msg"
}

internal fun SudokuView.playTone(tone: Int, durationMs: Int) {
    when (tone) {
        ToneGenerator.TONE_SUP_ERROR -> {
            ctx.audio.playSfx("over")
            ctx.haptics.error()
        }
        ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD -> {
            ctx.audio.playSfx("win")
            ctx.haptics.success()
        }
        ToneGenerator.TONE_PROP_ACK -> {
            ctx.audio.playSfx("coin", hintsUsed)
            ctx.haptics.medium()
        }
        ToneGenerator.TONE_PROP_BEEP2 -> {
            ctx.audio.playSfx("level")
            ctx.haptics.light()
        }
        else -> {
            ctx.audio.playMaterial(if (pencil) "pencil" else "glass")
            ctx.haptics.light()
        }
    }
}

internal fun SudokuView.dp(value: Int): Int {
    return TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
}
