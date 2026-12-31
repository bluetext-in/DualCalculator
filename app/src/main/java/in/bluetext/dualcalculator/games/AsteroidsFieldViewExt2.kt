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

internal fun AsteroidsFieldView.activateBlast() {
    if (gameOver || blastsLeft <= 0) return
    blastsLeft--
    blastWaveX = ship.x
    blastWaveY = ship.y
    blastWaveTimer = 0.45f
    shakeTimer = 0.25f
    shakeMagnitude = 8f
    hitstopTimer = 0.05f
    playTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 160)

    val it = rocks.iterator()
    while (it.hasNext()) {
        val rock = it.next()
        val d = hypot(rock.x - ship.x, rock.y - ship.y)
        if (d <= 150f + rock.r) {
            scoreRock(rock)
            spawnBurst(rock.x, rock.y, Color.parseColor("#ffb86c"), 10)
            it.remove()
        }
    }
    if (rocks.isEmpty()) {
        level++
        spawnWave()
    }
    updateHud()
}

internal fun AsteroidsFieldView.scoreRock(rock: Rock) {
    val pts = when {
        rock.r > 30f -> 20
        rock.r > 15f -> 50
        else -> 100
    }
    score += pts
    onScore(gameKey, score)
}

internal fun AsteroidsFieldView.spawnBurst(x: Float, y: Float, color: Int, count: Int) {
    repeat(count) {
        val ang = Random.nextFloat() * (2f * PI.toFloat())
        val spd = 35f + Random.nextFloat() * 140f
        val life = 0.25f + Random.nextFloat() * 0.45f
        particles.add(Particle(x, y, cos(ang) * spd, sin(ang) * spd, life, life, color))
    }
}

internal fun AsteroidsFieldView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGenerator?.startTone(tone, durationMs)
    } catch (_: Exception) {
    }
}

internal fun AsteroidsFieldView.wrap(v: Float, max: Float): Float {
    var out = v % max
    if (out < 0f) out += max
    return out
}

internal fun AsteroidsFieldView.updateHud() {
    hudText.text = "SCORE $score   LIVES $lives   LVL $level" + if (gameOver) "   GAME OVER" else ""
    shieldBtn.text = "SHIELD ($shieldsLeft)"
    shieldBtn.isEnabled = !gameOver && shieldsLeft > 0
    blastBtn.text = "BLAST ($blastsLeft)"
    blastBtn.isEnabled = !gameOver && blastsLeft > 0
}
