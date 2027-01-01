package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.media.ToneGenerator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

internal fun AsteroidsFieldView.update(dt: Float) {
    animTime += dt
    if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
    if (blastWaveTimer > 0f) blastWaveTimer = (blastWaveTimer - dt).coerceAtLeast(0f)
    if (comboTimer > 0f) comboTimer -= dt else combo = 0
    if (hitstopTimer > 0f) {
        hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
        updateParticles(dt)
        return
    }
    updateParticles(dt)
    if (!started || gameOver) return

    val tier = 1f + ((level - 1) / 10) * 0.14f
    if (rotLeftHeld) ship.angle -= 3.6f * dt
    if (rotRightHeld) ship.angle += 3.6f * dt
    if (thrustHeld) {
        ship.vx += cos(ship.angle) * 260f * dt
        ship.vy += sin(ship.angle) * 260f * dt
    }
    ship.vx *= 0.992f
    ship.vy *= 0.992f
    ship.x = wrap(ship.x + ship.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
    ship.y = wrap(ship.y + ship.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
    if (ship.shieldTimer > 0f) ship.shieldTimer = (ship.shieldTimer - dt).coerceAtLeast(0f)

    fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
    if (fireHeld && fireCooldown <= 0f) {
        fireCooldown = 0.16f
        val bx = ship.x + cos(ship.angle) * 16f
        val by = ship.y + sin(ship.angle) * 16f
        spawnBullet(bx, by, ship.vx + cos(ship.angle) * 420f * tier, ship.vy + sin(ship.angle) * 420f * tier, false)
        playTone(ToneGenerator.TONE_PROP_BEEP, 35)
    }

    for (i in bullets.indices) {
        val b = bullets[i]
        if (!b.active) continue
        b.x = wrap(b.x + b.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
        b.y = wrap(b.y + b.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
        b.life -= dt
        if (b.life <= 0f) b.active = false
    }
    for (rock in rocks) {
        if (!rock.active) continue
        rock.x = wrap(rock.x + rock.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
        rock.y = wrap(rock.y + rock.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
    }
    if (ufo.active) updateUfo(dt)
    checkBulletHits()

    if (ship.shieldTimer <= 0f) checkShipHits()
    if (!gameOver && !hasRocks() && !ufo.active) advanceStage()
    updateHud()
}

private fun AsteroidsFieldView.updateParticles(dt: Float) {
    for (p in particles) {
        if (!p.active) continue
        p.x = wrap(p.x + p.vx * dt, AsteroidsFieldViewConsts.WORLD_W)
        p.y = wrap(p.y + p.vy * dt, AsteroidsFieldViewConsts.WORLD_H)
        p.life -= dt
        if (p.life <= 0f) p.active = false
    }
}

private fun AsteroidsFieldView.updateUfo(dt: Float) {
    ufo.x += ufo.vx * dt
    if (ufo.x < -36f || ufo.x > AsteroidsFieldViewConsts.WORLD_W + 36f) ufo.active = false
    ufo.shotTimer -= dt
    if (ufo.shotTimer <= 0f) {
        ufo.shotTimer = (1.5f - level * 0.025f).coerceAtLeast(0.55f)
        val dx = ship.x - ufo.x
        val dy = ship.y - ufo.y
        val d = hypot(dx, dy).coerceAtLeast(1f)
        spawnBullet(ufo.x, ufo.y + 8f, dx / d * 135f, dy / d * 135f, true)
    }
}

private fun AsteroidsFieldView.checkBulletHits() {
    for (bi in bullets.indices) {
        val bullet = bullets[bi]
        if (!bullet.active) continue
        if (bullet.hostile) {
            if (hypot(bullet.x - ship.x, bullet.y - ship.y) < 13f && ship.shieldTimer <= 0f) {
                bullet.active = false
                takeShipHit()
            }
            continue
        }
        if (ufo.active && hypot(bullet.x - ufo.x, bullet.y - ufo.y) < 25f) {
            bullet.active = false
            ufo.active = false
            score += 250
            spawnBurst(ufo.x, ufo.y, Color.parseColor("#e879f9"), 18)
            playTone(ToneGenerator.TONE_CDMA_CONFIRM, 120)
            arenaView.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
            continue
        }
        for (ri in rocks.indices) {
            val rock = rocks[ri]
            if (!rock.active || hypot(bullet.x - rock.x, bullet.y - rock.y) >= rock.r + 3f) continue
            bullet.active = false
            scoreRock(rock)
            spawnBurst(rock.x, rock.y, Color.parseColor("#ffb86c"), 8)
            playTone(ToneGenerator.TONE_PROP_BEEP2, 55)
            hitstopTimer = 0.025f
            shakeTimer = 0.12f
            shakeMagnitude = 4f
            if (rock.r > 15f) {
                val halfR = rock.r / 2f
                val baseSpeed = hypot(rock.vx, rock.vy) * 1.25f
                val a1 = Random.nextFloat() * (2f * PI.toFloat())
                val a2 = a1 + PI.toFloat() * (0.6f + Random.nextFloat() * 0.8f)
                spawnRock(rock.x, rock.y, cos(a1) * baseSpeed, sin(a1) * baseSpeed, halfR)
                spawnRock(rock.x, rock.y, cos(a2) * baseSpeed, sin(a2) * baseSpeed, halfR)
            }
            rock.active = false
            break
        }
    }
}

private fun AsteroidsFieldView.checkShipHits() {
    for (rock in rocks) {
        if (!rock.active || hypot(ship.x - rock.x, ship.y - rock.y) >= rock.r + 10f) continue
        takeShipHit()
        return
    }
}

private fun AsteroidsFieldView.takeShipHit() {
    lives--
    combo = 0
    spawnBurst(ship.x, ship.y, Color.parseColor("#50fa7b"), 18)
    shakeTimer = 0.3f
    shakeMagnitude = 10f
    hitstopTimer = 0.06f
    playTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 220)
    arenaView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    if (lives <= 0) {
        gameOver = true
        bestRun = maxOf(bestRun, score)
        resultLabel = "Best $bestRun · tap Replay"
        if (!resultSubmitted) { resultSubmitted = true; settleAsteroidsStage(false) }
    } else {
        ship.x = AsteroidsFieldViewConsts.WORLD_W / 2f
        ship.y = AsteroidsFieldViewConsts.WORLD_H / 2f
        ship.vx = 0f
        ship.vy = 0f
        ship.angle = (-PI / 2.0).toFloat()
        ship.shieldTimer = 2f
    }
}
