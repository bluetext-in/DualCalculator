package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.WhackAMoleView.*

internal fun WhackAMoleView.onSlotTapped(index: Int, tapX: Float, tapY: Float) {
    if (!isRunning || gameOver) return
    val slot = slots[index]
    if (slot.kind == MoleKind.NONE || slot.progress < 0.2f || slot.hit) return

    slot.hit = true
    when (slot.kind) {
        MoleKind.BROWN -> {
            combo++
            val mult = comboMultiplier(combo)
            val pts = 10 * mult
            score += pts
            popups.add(HitPopup("+$pts", tapX, tapY, Color.parseColor("#86EFAC")))
            playTone(ToneGenerator.TONE_PROP_BEEP, 70)
        }
        MoleKind.GOLDEN -> {
            combo++
            val mult = comboMultiplier(combo)
            val pts = 25 * mult
            score += pts
            popups.add(HitPopup("+$pts!", tapX, tapY, Color.parseColor("#FDE047")))
            playTone(ToneGenerator.TONE_PROP_ACK, 95)
        }
        MoleKind.BOMB -> {
            combo = 0
            score = max(0, score - 15)
            popups.add(HitPopup("-15", tapX, tapY, Color.parseColor("#F87171")))
            playTone(ToneGenerator.TONE_SUP_ERROR, 140)
        }
        MoleKind.NONE -> Unit
    }
    slot.kind = MoleKind.NONE
    slot.progress = 0f
    updateHud()
    boardView.invalidate()
}

internal fun WhackAMoleView.comboMultiplier(currentCombo: Int): Int {
    return when {
        currentCombo >= 8 -> 3
        currentCombo >= 4 -> 2
        else -> 1
    }
}

internal fun WhackAMoleView.updateHud() {
    val secondsLeft = ((timeLeftMs + 999L) / 1000L).toInt()
    scoreTextView.text = "Score: $score"
    val mult = comboMultiplier(combo)
    comboTextView.text = if (combo > 1) "Combo x$mult ($combo)" else "x1"
    timerTextView.text = "${secondsLeft}s"
}

internal fun WhackAMoleView.finishGame() {
    isRunning = false
    gameOver = true
    handler.removeCallbacks(tickRunnable)
    updateHud()
    playTone(ToneGenerator.TONE_PROP_NACK, 180)
    boardView.invalidate()
    onScore(gameKey, score)
}

internal fun WhackAMoleView.playTone(toneType: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(toneType, durationMs)
    } catch (_: RuntimeException) {
        // Ignore audio errors on devices without tone support.
    }
}

internal fun WhackAMoleView.moleboardview_drawMoleFace(view: MoleBoardView, canvas: Canvas, cx: Float, y: Float, mw: Float) = with(view) {
    val eyeOffset = mw * 0.34f
    canvas.drawCircle(cx - eyeOffset, y, 5f, eyePaint)
    canvas.drawCircle(cx + eyeOffset, y, 5f, eyePaint)
    canvas.drawCircle(cx, y + mw * 0.25f, 7f, nosePaint)
}
