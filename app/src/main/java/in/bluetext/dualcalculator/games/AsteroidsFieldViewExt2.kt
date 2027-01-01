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

internal fun AsteroidsFieldView.activateBlast() {
    if (!started) startRun()
    if (gameOver || blastsLeft <= 0) return
    blastsLeft--
    blastWaveX = ship.x
    blastWaveY = ship.y
    blastWaveTimer = 0.45f
    shakeTimer = 0.25f
    shakeMagnitude = 8f
    hitstopTimer = 0.05f
    playTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 160)

    for (i in rocks.indices) {
        val rock = rocks[i]
        if (!rock.active) continue
        val d = hypot(rock.x - ship.x, rock.y - ship.y)
        if (d <= 150f + rock.r) {
            scoreRock(rock)
            spawnBurst(rock.x, rock.y, Color.parseColor("#ffb86c"), 10)
            rock.active = false
        }
    }
    if (ufo.active && hypot(ufo.x - ship.x, ufo.y - ship.y) < 150f) { score += 250; ufo.active = false }
    if (!hasRocks()) advanceStage()
    updateHud()
}

internal fun AsteroidsFieldView.scoreRock(rock: AsteroidRock) {
    combo = if (comboTimer > 0f) combo + 1 else 1
    comboTimer = 1.1f
    val base = when {
        rock.r > 30f -> 20
        rock.r > 15f -> 50
        else -> 100
    }
    score += base * combo.coerceAtMost(6)
}

internal fun AsteroidsFieldView.spawnBurst(x: Float, y: Float, color: Int, count: Int) {
    for (n in 0 until count) {
        var particle: AsteroidParticle? = null
        for (i in particles.indices) if (!particles[i].active) { particle = particles[i]; break }
        val p = particle ?: return
        val ang = Random.nextFloat() * (2f * PI.toFloat())
        val spd = 35f + Random.nextFloat() * 140f
        val life = 0.25f + Random.nextFloat() * 0.45f
        p.x = x; p.y = y; p.vx = cos(ang) * spd; p.vy = sin(ang) * spd
        p.life = life; p.maxLife = life; p.color = color; p.active = true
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
    if (shownScore != score || shownLives != lives || shownLevel != level) {
        shownScore = score; shownLives = lives; shownLevel = level
        hudLabel = "SCORE $score     LIVES $lives     STAGE $level / 30"
        tacticalLabel = "SHIELDS $shieldsLeft     BLASTS $blastsLeft     COMBO ${combo.coerceAtMost(6)}"
    }
    if (shownShields != shieldsLeft) {
        shownShields = shieldsLeft
        shieldLabel = "SHIELD  $shieldsLeft"
    }
    if (shownBlasts != blastsLeft) {
        shownBlasts = blastsLeft
        blastLabel = "BLAST  $blastsLeft"
        tacticalLabel = "SHIELDS $shieldsLeft     BLASTS $blastsLeft     COMBO ${combo.coerceAtMost(6)}"
    }
    val mode = if (gameOver) "REPLAY" else if (started) "RESTART" else "START"
    if (buttonMode != mode) { buttonMode = mode; startLabel = mode }
    arenaView.invalidate()
}

internal fun AsteroidsFieldView.hasRocks(): Boolean {
    for (rock in rocks) if (rock.active) return true
    return false
}

internal fun AsteroidsFieldView.advanceStage() {
    if (session != null && level < 30) {
        session?.finish(score, true, metric = score, title = "Sector $level cleared")
        return
    }
    if (level >= 30) {
        gameOver = true
        runComplete = true
        bestRun = maxOf(bestRun, score)
        resultLabel = "30 stages · best $bestRun · tap Replay"
        if (!resultSubmitted) { resultSubmitted = true; settleAsteroidsStage(true) }
        playTone(ToneGenerator.TONE_CDMA_CONFIRM, 250)
        updateHud()
        return
    }
    level++
    shieldsLeft = minOf(2, shieldsLeft + 1)
    playTone(ToneGenerator.TONE_SUP_CONFIRM, 180)
    arenaView.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
    spawnWave()
}

internal fun AsteroidsFieldView.spawnBullet(x: Float, y: Float, vx: Float, vy: Float, hostile: Boolean) {
    for (bullet in bullets) {
        if (bullet.active) continue
        bullet.x = x; bullet.y = y; bullet.vx = vx; bullet.vy = vy
        bullet.life = if (hostile) 2.5f else 1.1f
        bullet.hostile = hostile
        bullet.active = true
        return
    }
}

internal fun AsteroidsFieldView.spawnRock(x: Float, y: Float, vx: Float, vy: Float, radius: Float) {
    for (rock in rocks) {
        if (rock.active) continue
        rock.x = x; rock.y = y; rock.vx = vx; rock.vy = vy
        rock.r = radius; rock.seed = Random.nextFloat() * 6f; rock.active = true
        return
    }
}
