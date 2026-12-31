package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.BallRunView.*

internal fun BallRunView.initView() {
    orientation = VERTICAL
    setBackgroundColor(Color.parseColor("#0E081C"))

    addView(
        canvasView,
        LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    )

    val controls = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.parseColor("#120A24"))
        val padH = dp(12)
        val padV = dp(8)
        setPadding(padH, padV, padH, padV)
    }

    val leftBtn = makeControlButton("◀  LEFT") { pressed ->
        holdLeft = pressed
        if (pressed && state == GameState.READY) startGame()
    }
    val rightBtn = makeControlButton("RIGHT  ▶") { pressed ->
        holdRight = pressed
        if (pressed && state == GameState.READY) startGame()
    }

    controls.addView(leftBtn, LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
    controls.addView(rightBtn, LayoutParams(0, dp(48), 1f).apply { marginStart = dp(8) })

    addView(controls, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    initTone()
    resetWorld()
}

internal fun BallRunView.makeControlButton(label: String, onPressedChanged: (Boolean) -> Unit): Button {
    return Button(context).apply {
        text = label
        setTextColor(Color.parseColor("#E0F2FE"))
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setBackgroundColor(Color.parseColor("#2A1B4E"))
        isAllCaps = false
        setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.setBackgroundColor(Color.parseColor("#00A8B5"))
                    onPressedChanged(true)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.setBackgroundColor(Color.parseColor("#2A1B4E"))
                    onPressedChanged(false)
                    true
                }
                else -> true
            }
        }
    }
}

internal fun BallRunView.initTone() {
    try {
        toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
    } catch (_: Throwable) {
        toneGen = null
    }
}

internal fun BallRunView.playSfx(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGen?.startTone(tone, durationMs)
    } catch (_: Throwable) {
    }
}

internal fun BallRunView.currentSpeed(): Float {
    val base = min(BallRunViewConsts.MAX_SPEED, BallRunViewConsts.BASE_SPEED + BallRunViewConsts.SPEED_ACCEL * elapsed)
    return if (boostTimer > 0f) min(BallRunViewConsts.MAX_SPEED + 4f, base * 1.28f) else base
}

internal fun BallRunView.resetWorld() {
    elapsed = 0f
    pos = 0f
    lanePos = 2f
    ballRoll = 0f
    gems = 0
    bonus = 0
    hasShield = false
    boostTimer = 0f
    hitstopTimer = 0f
    shakeTimer = 0f
    shakeIntensity = 0f
    gameOverReason = ""
    zoneIndex = 0
    speedLevel = 1
    zoneBannerTimer = 2.0f
    rows.clear()
    particles.clear()
    lastGeneratedRow = -1
    for (i in 0..(BallRunViewConsts.VISIBLE_ROWS + 6)) {
        rows.add(generateRow(i))
        lastGeneratedRow = i
    }
    lastFrameMs = SystemClock.uptimeMillis()
}

internal fun BallRunView.startGame() {
    resetWorld()
    state = GameState.PLAYING
    playSfx(ToneGenerator.TONE_PROP_ACK, 80)
}

internal fun BallRunView.endGame(reason: String) {
    if (state == GameState.GAME_OVER) return
    state = GameState.GAME_OVER
    gameOverReason = reason
    hitstopTimer = 0.09f
    shakeTimer = 0.35f
    shakeIntensity = 9f
    val finalScore = currentScore()
    if (finalScore > bestScore) bestScore = finalScore
    spawnBurst(laneToX(lanePos, BallRunViewConsts.BALL_Z), depthToY(BallRunViewConsts.BALL_Z), Color.parseColor("#FF4D8D"), 22)
    playSfx(ToneGenerator.TONE_SUP_ERROR, 260)
    onScore(gameKey, finalScore)
}
