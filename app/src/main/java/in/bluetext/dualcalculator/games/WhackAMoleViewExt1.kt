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

internal fun WhackAMoleView.initView() {
    orientation = VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    setBackgroundColor(Color.parseColor("#0B2E1A"))
    val pad = dp(12)
    setPadding(pad, pad, pad, pad)

    val hudRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        }
    }

    scoreTextView = createHudLabel("Score: 0", "#F8FAFC")
    comboTextView = createHudLabel("x1", "#FACC15")
    timerTextView = createHudLabel("30s", "#86EFAC")

    hudRow.addView(scoreTextView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    hudRow.addView(comboTextView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
        marginEnd = dp(12)
    })
    hudRow.addView(timerTextView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    addView(hudRow)

    boardView = MoleBoardView(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    }
    addView(boardView)

    restartButton = Button(context).apply {
        text = "Pause"
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.parseColor("#16A34A"))
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        }
        setOnClickListener { session.pauseCard() }
    }
    addView(restartButton)

}

internal fun WhackAMoleView.createHudLabel(initial: String, colorHex: String): TextView {
    return TextView(context).apply {
        text = initial
        textSize = 16f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor(colorHex))
    }
}

internal fun WhackAMoleView.startGame() {
    juice.clear()
    swing = 0f
    handler.removeCallbacks(tickRunnable)
    score = 0
    combo = 0
    timeLeftMs = WhackAMoleViewConsts.GAME_DURATION_MS
    gameOver = false
    gameOverScoreText = ""
    isRunning = true
    spawnCooldownMs = 450L
    lastTickMs = System.currentTimeMillis()
    for (popup in popups) popup.active = false
    for (i in slots.indices) {
        val slot = slots[i]
        slot.kind = MoleKind.NONE
        slot.progress = 0f
        slot.elapsedMs = 0L
        slot.durationMs = 0L
        slot.peakHoldMs = 0L
        slot.hit = false
    }
    updateHud()
    boardView.invalidate()
    handler.postDelayed(tickRunnable, WhackAMoleViewConsts.FRAME_MS)
}

internal fun WhackAMoleView.updateGame(dt: Long) {
    timeLeftMs = max(0L, timeLeftMs - dt)
    if (timeLeftMs <= 0L) {
        finishGame()
        return
    }

    spawnCooldownMs -= dt
    if (spawnCooldownMs <= 0L) {
        spawnRandomMole()
        val progressFactor = 1f - (timeLeftMs.toFloat() / WhackAMoleViewConsts.GAME_DURATION_MS.toFloat())
        val minDelay = (380L - (progressFactor * 140L).toLong()).coerceAtLeast(220L)
        val maxDelay = (820L - (progressFactor * 300L).toLong()).coerceAtLeast(420L)
        spawnCooldownMs = Random.nextLong(minDelay, maxDelay) * (101 - session.level.id * 2) / 100
    }

    for (slotIndex in slots.indices) {
        val slot = slots[slotIndex]
        if (slot.kind == MoleKind.NONE) continue
        slot.elapsedMs += dt
        val upMs = 180L
        val downMs = 180L
        val total = upMs + slot.peakHoldMs + downMs
        slot.progress = when {
            slot.elapsedMs < upMs -> slot.elapsedMs.toFloat() / upMs.toFloat()
            slot.elapsedMs < upMs + slot.peakHoldMs -> 1f
            slot.elapsedMs < total -> 1f - ((slot.elapsedMs - upMs - slot.peakHoldMs).toFloat() / downMs.toFloat())
            else -> 0f
        }
        if (slot.elapsedMs >= total) {
            if (!slot.hit && (slot.kind == MoleKind.BROWN || slot.kind == MoleKind.GOLDEN)) {
                combo = 0
            }
            slot.kind = MoleKind.NONE
            slot.progress = 0f
            slot.hit = false
        }
    }

    for (i in popups.indices) {
        val popup = popups[i]
        if (!popup.active) continue
        popup.ageMs += dt
        if (popup.ageMs >= popup.maxAgeMs) {
            popup.active = false
        }
    }

    updateHud()
}

internal fun WhackAMoleView.spawnRandomMole() {
    var index = -1
    var count = 0
    for (i in slots.indices) {
        if (slots[i].kind == MoleKind.NONE && Random.nextInt(++count) == 0) index = i
    }
    if (index < 0) return
    val roll = Random.nextFloat()
    val kind = when {
        roll < 0.14f -> MoleKind.GOLDEN
        roll < 0.34f -> MoleKind.BOMB
        else -> MoleKind.BROWN
    }
    val slot = slots[index]
    slot.kind = kind
    slot.elapsedMs = 0L
    slot.progress = 0f
    slot.hit = false
    slot.peakHoldMs = when (kind) {
        MoleKind.GOLDEN -> Random.nextLong(500L, 800L)
        MoleKind.BOMB -> Random.nextLong(700L, 1100L)
        else -> Random.nextLong(650L, 1050L)
    }
    slot.durationMs = slot.peakHoldMs + 360L
}
