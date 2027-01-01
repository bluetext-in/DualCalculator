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
import android.widget.LinearLayout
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
    addView(arenaView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

    for (i in starX.indices) {
        starX[i] = Random.nextFloat() * AsteroidsFieldViewConsts.WORLD_W
        starY[i] = Random.nextFloat() * AsteroidsFieldViewConsts.WORLD_H
        starDepth[i] = 0.2f + Random.nextFloat() * 0.8f
    }
    resetGame()
}

internal fun AsteroidsFieldView.resetGame(startLevel: Int = 1) {
    score = 0
    lives = 3
    level = startLevel.coerceIn(1, 30)
    shieldsLeft = 2
    blastsLeft = 1
    gameOver = false
    started = false
    resultSubmitted = false
    runComplete = false
    resultLabel = ""
    combo = 0
    comboTimer = 0f
    hitstopTimer = 0f
    shakeTimer = 0f
    blastWaveTimer = 0f
    bullets.forEach { it.active = false }
    particles.forEach { it.active = false }
    rocks.forEach { it.active = false }
    ufo.active = false
    ship = AsteroidShip(shieldTimer = 2f)
    spawnWave()
    updateHud()
}

internal fun AsteroidsFieldView.spawnWave() {
    rocks.forEach { it.active = false }
    val count = min(4 + level, 12)
    for (index in 0 until count) {
        var rx: Float
        var ry: Float
        do {
            rx = Random.nextFloat() * AsteroidsFieldViewConsts.WORLD_W
            ry = Random.nextFloat() * AsteroidsFieldViewConsts.WORLD_H
        } while (hypot(rx - ship.x, ry - ship.y) < 110f)
        val ang = Random.nextFloat() * (2f * PI.toFloat())
        val speed = 42f + Random.nextFloat() * 38f + level * 6f
        val rock = rocks[index]
        rock.x = rx; rock.y = ry; rock.vx = cos(ang) * speed; rock.vy = sin(ang) * speed
        rock.r = 36f; rock.seed = Random.nextFloat() * 6f; rock.active = true
    }
    if (level > 1 && level % 3 == 0) {
        ufo.x = if (level % 2 == 0) -24f else AsteroidsFieldViewConsts.WORLD_W + 24f
        ufo.y = 48f + Random.nextFloat() * 75f
        ufo.vx = if (ufo.x < 0f) 72f + level else -72f - level
        ufo.shotTimer = 1.2f
        ufo.active = true
    }
}

internal fun AsteroidsFieldView.startRun() {
    if (gameOver) resetGame()
    started = true
    playTone(ToneGenerator.TONE_PROP_ACK, 70)
    arenaView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
    updateHud()
}

internal fun AsteroidsFieldView.activateShield() {
    if (!started) startRun()
    if (gameOver || shieldsLeft <= 0) return
    shieldsLeft--
    ship.shieldTimer = maxOf(ship.shieldTimer, 4f)
    playTone(ToneGenerator.TONE_PROP_ACK, 120)
    arenaView.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
    updateHud()
}
