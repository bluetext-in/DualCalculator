package `in`.bluetext.dualcalculator.games

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun BallRunView.spawnBurst(x: Float, y: Float, color: Int, count: Int) {
    var spawned = 0
    for (particle in particles) {
        if (spawned >= count) break
        if (particle.active) continue
        val angle = rng.nextFloat() * (2f * PI.toFloat())
        val speed = 35f + rng.nextFloat() * 145f
        val life = 0.28f + rng.nextFloat() * 0.34f
        particle.active = true; particle.x = x; particle.y = y
        particle.vx = cos(angle) * speed; particle.vy = sin(angle) * speed - 35f
        particle.life = life; particle.maxLife = life
        particle.size = 2.2f + rng.nextFloat() * 3.6f; particle.color = color
        spawned++
    }
}

internal fun BallRunView.updateParticles(dt: Float) {
    for (particle in particles) {
        if (!particle.active) continue
        particle.x += particle.vx * dt; particle.y += particle.vy * dt
        particle.vy += 180f * dt
        particle.life -= dt
        if (particle.life <= 0f) particle.active = false
    }
}

internal fun BallRunView.depthRatio(z: Float): Float {
    val norm = (z / BallRunViewConsts.VISIBLE_ROWS.toFloat()).coerceIn(0f, 1.25f)
    return 1f / (1f + norm * 3.1f)
}

internal fun BallRunView.depthToY(z: Float): Float {
    val p = depthRatio(z)
    return BallRunViewConsts.HORIZON_Y + (BallRunViewConsts.NEAR_Y - BallRunViewConsts.HORIZON_Y) * p
}

internal fun BallRunView.halfWidthAt(z: Float): Float {
    val p = depthRatio(z)
    return BallRunViewConsts.FAR_HALF_W + (BallRunViewConsts.NEAR_HALF_W - BallRunViewConsts.FAR_HALF_W) * p
}

internal fun BallRunView.laneToX(lane: Float, z: Float): Float {
    val halfWidth = halfWidthAt(z)
    val norm = ((lane + 0.5f) / BallRunViewConsts.LANES.toFloat()) * 2f - 1f
    return BallRunViewConsts.LOGICAL_W * 0.5f + norm * halfWidth
}
