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
    hammerX = tapX
    hammerY = tapY
    swing = 1f
    juice.hitStop(42L)
    juice.shake(if (slot.kind == MoleKind.BOMB) 7f else 3f, 0.14f)
    juice.burst(tapX, tapY, 0xFF996633.toInt(), 12)
    if (slot.kind == MoleKind.BOMB) ctx.haptics.heavy() else ctx.haptics.light()
    when (slot.kind) {
        MoleKind.BROWN -> {
            combo++
            val mult = comboMultiplier(combo)
            val pts = 10 * mult
            score += pts
            showPopup("+$pts", tapX, tapY, Color.parseColor("#86EFAC"))
            playTone(ToneGenerator.TONE_PROP_BEEP, 70)
        }
        MoleKind.GOLDEN -> {
            session.event("mole_gold")
            combo++
            val mult = comboMultiplier(combo)
            val pts = 25 * mult
            score += pts
            showPopup("+$pts!", tapX, tapY, Color.parseColor("#FDE047"))
            playTone(ToneGenerator.TONE_PROP_ACK, 95)
        }
        MoleKind.BOMB -> {
            combo = 0
            score = max(0, score - 15)
            showPopup("-15", tapX, tapY, Color.parseColor("#F87171"))
            playTone(ToneGenerator.TONE_SUP_ERROR, 140)
        }
        MoleKind.NONE -> Unit
    }
    if (combo == 10) session.event("mole_combo")
    if (combo >= 4 && slot.kind != MoleKind.BOMB) ctx.audio.playSfx("combo", combo)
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
    if (hudSeconds == secondsLeft && hudScore == score && hudCombo == combo && hudTarget == session.level.target) return
    hudSeconds = secondsLeft
    hudScore = score
    hudCombo = combo
    hudTarget = session.level.target
    scoreTextView.text = "$score / ${session.level.target}"
    val mult = comboMultiplier(combo)
    comboTextView.text = if (combo > 1) "Combo x$mult ($combo)" else "x1"
    timerTextView.text = "${secondsLeft}s"
}

internal fun WhackAMoleView.finishGame() {
    isRunning = false
    gameOver = true
    gameOverScoreText = "Score: $score"
    handler.removeCallbacks(tickRunnable)
    updateHud()
    playTone(ToneGenerator.TONE_PROP_NACK, 180)
    boardView.invalidate()
    val won = score >= session.level.target
    if (won && session.level.id == 15) session.event("mole_final")
    session.finish(score, won)
}

internal fun WhackAMoleView.playTone(toneType: Int, durationMs: Int) {
    val cue = when (toneType) {
        ToneGenerator.TONE_SUP_ERROR -> "over"
        ToneGenerator.TONE_PROP_ACK -> "coin"
        else -> "hit"
    }
    ctx.audio.playSfx(cue, combo)
}

internal fun WhackAMoleView.showPopup(text: String, x: Float, y: Float, color: Int) {
    val popup = popups[popupCursor]
    popupCursor = (popupCursor + 1) % popups.size
    popup.text = text
    popup.x = x
    popup.y = y
    popup.color = color
    popup.ageMs = 0L
    popup.maxAgeMs = 650L
    popup.active = true
}

internal fun WhackAMoleView.moleboardview_drawMoleFace(view: MoleBoardView, canvas: Canvas, cx: Float, y: Float, mw: Float) = with(view) {
    val eyeOffset = mw * 0.34f
    canvas.drawCircle(cx - eyeOffset, y, 5f, art.eye)
    canvas.drawCircle(cx + eyeOffset, y, 5f, art.eye)
    canvas.drawCircle(cx, y + mw * 0.25f, 7f, art.nose)
}
