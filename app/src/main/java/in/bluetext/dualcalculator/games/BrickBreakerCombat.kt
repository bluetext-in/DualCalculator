package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal fun BrickBreakerSpecView.hitBrick(brick: BrickBreakerSpecView.Brick) {
    hits++
    combo = if (comboTimer > 0f) combo + 1 else 1
    comboTimer = 0.9f
    val multiplier = combo.coerceAtMost(5)
    val points = brickPoints() * multiplier
    score += points
    brick.hp--
    spawnParticles(brick.rect.centerX(), brick.rect.centerY(), brick.color, if (brick.hp <= 0) 10 else 4)
    spawnFloatingText(if (multiplier > 1) "+$points ×$multiplier" else "+$points", brick.rect.centerX(), brick.rect.centerY(), brick.color)
    if (brick.hp <= 0) {
        brick.alive = false
        aliveBricks--
        if (brick.kind == 2) explodeBrick(brick)
        playTone(ToneGenerator.TONE_SUP_PIP, 55)
    } else {
        playTone(if (brick.kind == 1) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2, 42)
    }
    hitstopTimer = if (brick.kind == 1) 0.055f else 0.035f
    triggerShake(if (brick.kind == 2) 7f else 4f, 0.13f)
    fieldView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
}

private fun BrickBreakerSpecView.explodeBrick(source: BrickBreakerSpecView.Brick) {
    val radius = BrickBreakerSpecViewConsts.BRICK_W * 1.7f
    for (i in bricks.indices) {
        val neighbor = bricks[i]
        if (!neighbor.alive || neighbor === source) continue
        val dx = neighbor.rect.centerX() - source.rect.centerX()
        val dy = neighbor.rect.centerY() - source.rect.centerY()
        if (dx * dx + dy * dy > radius * radius) continue
        neighbor.hp = 0
        neighbor.alive = false
        aliveBricks--
        val bonus = brickPoints() * 2
        score += bonus
        spawnParticles(neighbor.rect.centerX(), neighbor.rect.centerY(), Color.parseColor("#ffb86c"), 8)
        spawnFloatingText("+$bonus", neighbor.rect.centerX(), neighbor.rect.centerY(), Color.parseColor("#ffd166"))
    }
    playTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 110)
}

internal fun BrickBreakerSpecView.spawnParticles(x: Float, y: Float, color: Int, count: Int) {
    repeat(count) {
        var slot = -1
        for (i in particles.indices) if (!particles[i].active) { slot = i; break }
        if (slot < 0) return
        val angle = Random.nextFloat() * (Math.PI.toFloat() * 2f)
        val speed = Random.nextFloat() * 140f + 40f
        val particle = particles[slot]
        particle.x = x
        particle.y = y
        particle.vx = cos(angle) * speed
        particle.vy = sin(angle) * speed
        particle.life = Random.nextFloat() * 0.35f + 0.2f
        particle.maxLife = particle.life
        particle.color = color
        particle.radius = Random.nextFloat() * 2.5f + 1.5f
        particle.active = true
    }
}

internal fun BrickBreakerSpecView.resetCombo() {
    if (comboTimer <= 0f) combo = 0
}

internal fun BrickBreakerSpecView.refreshHudLabels() {
    if (shownScore != score || shownLevel != level) {
        shownScore = score
        shownLevel = level
        scoreLabel = "SCORE $score   ·   STAGE $level / 30"
    }
    if (shownLives != lives) {
        shownLives = lives
        livesLabel = "LIVES $lives"
    }
    val nextCombo = if (combo > 1 && comboTimer > 0f) "COMBO ×${combo.coerceAtMost(5)}" else ""
    if (comboLabel != nextCombo) comboLabel = nextCombo
}
