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

internal fun AsteroidsFieldView.update(dt: Float) {
    animTime += dt
    if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
    if (blastWaveTimer > 0f) blastWaveTimer = (blastWaveTimer - dt).coerceAtLeast(0f)

    if (hitstopTimer > 0f) {
        hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
        return
    }

    // Particles update even after game over
    val pIt = particles.iterator()
    while (pIt.hasNext()) {
        val p = pIt.next()
        p.x = wrap(p.x + p.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
        p.y = wrap(p.y + p.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
        p.life -= dt
        if (p.life <= 0f) pIt.remove()
    }

    if (gameOver) return

    // Ship controls
    val rotSpeed = 3.6f
    if (rotLeftHeld) ship.angle -= rotSpeed * dt
    if (rotRightHeld) ship.angle += rotSpeed * dt
    if (thrustHeld) {
        val thrust = 260f
        ship.vx += cos(ship.angle) * thrust * dt
        ship.vy += sin(ship.angle) * thrust * dt
    }
    val drag = 0.992f
    ship.vx *= drag
    ship.vy *= drag
    ship.x = wrap(ship.x + ship.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
    ship.y = wrap(ship.y + ship.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
    if (ship.shieldTimer > 0f) ship.shieldTimer = (ship.shieldTimer - dt).coerceAtLeast(0f)

    // Firing
    fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
    if (fireHeld && fireCooldown <= 0f) {
        fireCooldown = 0.16f
        val bx = ship.x + cos(ship.angle) * 16f
        val by = ship.y + sin(ship.angle) * 16f
        val bSpeed = 420f
        bullets.add(Bullet(bx, by, ship.vx + cos(ship.angle) * bSpeed, ship.vy + sin(ship.angle) * bSpeed))
        playTone(ToneGenerator.TONE_PROP_BEEP, 35)
    }

    // Bullets
    val bIt = bullets.iterator()
    while (bIt.hasNext()) {
        val b = bIt.next()
        b.x = wrap(b.x + b.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
        b.y = wrap(b.y + b.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
        b.life -= dt
        if (b.life <= 0f) bIt.remove()
    }

    // Rocks
    for (rock in rocks) {
        rock.x = wrap(rock.x + rock.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
        rock.y = wrap(rock.y + rock.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
    }

    // Bullet-Rock collisions
    val newRocks = mutableListOf<Rock>()
    val bulletIter = bullets.iterator()
    while (bulletIter.hasNext()) {
        val b = bulletIter.next()
        var hit = false
        val rockIter = rocks.iterator()
        while (rockIter.hasNext()) {
            val rock = rockIter.next()
            if (hypot(b.x - rock.x, b.y - rock.y) < rock.r + 3f) {
                hit = true
                scoreRock(rock)
                spawnBurst(rock.x, rock.y, Color.parseColor("#ffb86c"), 8)
                playTone(ToneGenerator.TONE_PROP_BEEP2, 55)
                hitstopTimer = 0.025f
                shakeTimer = 0.12f
                shakeMagnitude = 4f
                if (rock.r > 15f) {
                    val halfR = rock.r / 2f
                    val baseSpd = hypot(rock.vx, rock.vy) * 1.25f
                    val a1 = Random.nextFloat() * (2f * PI.toFloat())
                    val a2 = a1 + PI.toFloat() * (0.6f + Random.nextFloat() * 0.8f)
                    newRocks.add(Rock(rock.x, rock.y, cos(a1) * baseSpd, sin(a1) * baseSpd, halfR))
                    newRocks.add(Rock(rock.x, rock.y, cos(a2) * baseSpd, sin(a2) * baseSpd, halfR))
                }
                rockIter.remove()
                break
            }
        }
        if (hit) bulletIter.remove()
    }
    rocks.addAll(newRocks)

    // Wave clear
    if (rocks.isEmpty()) {
        level++
        playTone(ToneGenerator.TONE_SUP_CONFIRM, 160)
        spawnWave()
    }

    // Ship-Rock collision
    if (ship.shieldTimer <= 0f) {
        for (rock in rocks) {
            if (hypot(ship.x - rock.x, ship.y - rock.y) < rock.r + 10f) {
                lives--
                spawnBurst(ship.x, ship.y, Color.parseColor("#50fa7b"), 18)
                shakeTimer = 0.3f
                shakeMagnitude = 10f
                hitstopTimer = 0.06f
                playTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 220)
                if (lives <= 0) {
                    gameOver = true
                    onScore(gameKey, score)
                } else {
                    ship = Ship(shieldTimer = 2f)
                }
                break
            }
        }
    }

    updateHud()
}
