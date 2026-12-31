package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.AsteroidsFieldView.*

internal fun AsteroidsFieldView.initView() {
    orientation = VERTICAL
    setBackgroundColor(Color.parseColor("#181926"))
    val pad = dp(8)
    setPadding(pad, pad, pad, pad)

    // HUD
    hudText.apply {
        setTextColor(Color.parseColor("#f8f8f2"))
        textSize = 14f
        typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER
        setPadding(0, dp(4), 0, dp(6))
    }
    addView(hudText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    // 600x450 logical arena (aspect ratio 4:3)
    addView(arenaView, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

    // Booster & restart row
    val boosterRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(6), 0, dp(2))
    }
    styleButton(shieldBtn, "SHIELD (2)", "#8be9fd", "#181926")
    shieldBtn.setOnClickListener { activateShield() }
    styleButton(blastBtn, "BLAST (1)", "#ffb86c", "#181926")
    blastBtn.setOnClickListener { activateBlast() }
    styleButton(restartBtn, "RESTART", "#ff5555", "#f8f8f2")
    restartBtn.setOnClickListener { resetGame() }

    val bParams = LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }
    boosterRow.addView(shieldBtn, bParams)
    boosterRow.addView(blastBtn, LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    boosterRow.addView(restartBtn, LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    addView(boosterRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    // Multi-touch controls row
    val ctrlRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(0, dp(4), 0, dp(2))
    }
    val leftBtn = makeHoldButton("LEFT", "#44475a") { rotLeftHeld = it }
    val thrustBtn = makeHoldButton("THRUST", "#50fa7b", "#181926") { thrustHeld = it }
    val rightBtn = makeHoldButton("RIGHT", "#44475a") { rotRightHeld = it }
    val fireBtn = makeHoldButton("FIRE", "#ff79c6", "#181926") { fireHeld = it }

    ctrlRow.addView(leftBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    ctrlRow.addView(thrustBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    ctrlRow.addView(rightBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    ctrlRow.addView(fireBtn, LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    addView(ctrlRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    resetGame()
}

@SuppressLint("ClickableViewAccessibility")
internal fun AsteroidsFieldView.makeHoldButton(
    label: String,
    bgHex: String,
    fgHex: String = "#f8f8f2",
    onHold: (Boolean) -> Unit
): Button {
    return Button(context).apply {
        styleButton(this, label, bgHex, fgHex)
        setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                    onHold(true)
                    v.alpha = 0.7f
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                    onHold(false)
                    v.alpha = 1f
                    true
                }
                else -> true
            }
        }
    }
}

internal fun AsteroidsFieldView.styleButton(btn: Button, label: String, bgHex: String, fgHex: String) {
    btn.text = label
    btn.textSize = 11f
    btn.isAllCaps = true
    btn.typeface = Typeface.MONOSPACE
    btn.setTextColor(Color.parseColor(fgHex))
    btn.setBackgroundColor(Color.parseColor(bgHex))
    btn.setPadding(dp(2), dp(2), dp(2), dp(2))
}

internal fun AsteroidsFieldView.resetGame() {
    score = 0
    lives = 3
    level = 1
    shieldsLeft = 2
    blastsLeft = 1
    gameOver = false
    hitstopTimer = 0f
    shakeTimer = 0f
    blastWaveTimer = 0f
    bullets.clear()
    particles.clear()
    ship = Ship(shieldTimer = 2f)
    spawnWave()
    updateHud()
}

internal fun AsteroidsFieldView.spawnWave() {
    rocks.clear()
    val count = min(4 + level, 12)
    repeat(count) {
        var rx: Float
        var ry: Float
        do {
            rx = Random.nextFloat() * AsteroidsFieldViewConsts.WORLD_W
            ry = Random.nextFloat() * AsteroidsFieldViewConsts.WORLD_H
        } while (hypot(rx - ship.x, ry - ship.y) < 110f)
        val ang = Random.nextFloat() * (2f * PI.toFloat())
        val speed = 42f + Random.nextFloat() * 38f + level * 6f
        rocks.add(Rock(rx, ry, cos(ang) * speed, sin(ang) * speed, 36f))
    }
}

internal fun AsteroidsFieldView.activateShield() {
    if (gameOver || shieldsLeft <= 0) return
    shieldsLeft--
    ship.shieldTimer = maxOf(ship.shieldTimer, 4f)
    playTone(ToneGenerator.TONE_PROP_ACK, 120)
    updateHud()
}
