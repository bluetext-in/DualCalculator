package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind { SPARK, CONFETTI, DUST, SPLASH, SMOKE, DEBRIS }

/**
 * Zero-allocation game-feel kit: screen shake, hit-stop, pooled particles (max 200),
 * floating score popups, flash-on-hit, and slow-motion multiplier.
 */
class GameJuice(maxParticles: Int = MAX_PARTICLES) : GameJuicePort {

    private class Particle {
        var active = false; var kind = ParticleKind.SPARK
        var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
        var life = 0f; var maxLife = 1f; var size = 6f; var gravity = 0f; var color = Color.WHITE
    }

    private class Popup {
        var active = false; var text = ""; var x = 0f; var y = 0f
        var vy = -90f; var life = 0f; var maxLife = 0.85f; var color = Color.WHITE; var scale = 1f
    }

    private val particles = Array(maxParticles.coerceAtMost(MAX_PARTICLES)) { Particle() }
    private val popups = Array(MAX_POPUPS) { Popup() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; textSize = 36f
    }

    var shakeX = 0f; private set
    var shakeY = 0f; private set
    private var shakeMag = 0f; private var shakeTime = 0f; private var shakeDur = 0.2f
    private var hitStopSec = 0f; private var slowMoSec = 0f; private var slowMoFactor = 1f
    var flashAlpha = 0f; private set
    private var flashColor = Color.WHITE

    override fun shake(magnitude: Float, durationSec: Float) {
        if (magnitude >= shakeMag || shakeTime <= 0f) {
            shakeMag = magnitude; shakeDur = durationSec.coerceAtLeast(0.05f); shakeTime = shakeDur
        }
    }

    override fun hitStop(durationMs: Long) {
        val sec = (durationMs.coerceIn(20L, 120L)) / 1000f
        if (sec > hitStopSec) hitStopSec = sec
    }

    fun slowMotion(factor: Float = 0.35f, durationSec: Float = 0.45f) {
        slowMoFactor = factor.coerceIn(0.15f, 1f); slowMoSec = durationSec.coerceAtLeast(0.05f)
    }

    fun flash(color: Int = Color.WHITE, alpha: Float = 0.55f) {
        flashColor = color; flashAlpha = alpha.coerceIn(0f, 1f)
    }

    override fun burst(x: Float, y: Float, color: Int, count: Int) =
        spawn(x, y, color, count, ParticleKind.SPARK)

    fun spawn(x: Float, y: Float, color: Int, count: Int, kind: ParticleKind) {
        var spawned = 0
        for (i in particles.indices) {
            if (spawned >= count) break
            val p = particles[i]
            if (p.active) continue
            p.active = true; p.kind = kind; p.x = x; p.y = y; p.color = color
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = when (kind) {
                ParticleKind.SPARK -> 140f + Random.nextFloat() * 340f
                ParticleKind.CONFETTI -> 120f + Random.nextFloat() * 280f
                ParticleKind.DUST -> 30f + Random.nextFloat() * 90f
                ParticleKind.SPLASH -> 90f + Random.nextFloat() * 220f
                ParticleKind.SMOKE -> 25f + Random.nextFloat() * 70f
                ParticleKind.DEBRIS -> 160f + Random.nextFloat() * 260f
            }
            p.vx = cos(angle) * speed
            p.vy = sin(angle) * speed - if (kind == ParticleKind.CONFETTI || kind == ParticleKind.SPLASH) 180f else 0f
            p.gravity = when (kind) {
                ParticleKind.CONFETTI -> 420f; ParticleKind.SPLASH -> 520f
                ParticleKind.DEBRIS -> 640f; ParticleKind.SMOKE -> -60f; else -> 120f
            }
            p.size = when (kind) {
                ParticleKind.CONFETTI -> 10f + Random.nextFloat() * 8f
                ParticleKind.SMOKE -> 14f + Random.nextFloat() * 14f
                ParticleKind.DUST -> 6f + Random.nextFloat() * 8f; else -> 5f + Random.nextFloat() * 7f
            }
            p.maxLife = when (kind) {
                ParticleKind.CONFETTI -> 0.9f + Random.nextFloat() * 0.6f
                ParticleKind.SMOKE -> 0.6f + Random.nextFloat() * 0.4f
                else -> 0.35f + Random.nextFloat() * 0.35f
            }
            p.life = p.maxLife; spawned++
        }
    }

    override fun popup(text: String, x: Float, y: Float, color: Int) {
        for (i in popups.indices) {
            val pop = popups[i]
            if (pop.active) continue
            pop.active = true; pop.text = text; pop.x = x; pop.y = y
            pop.vy = -110f; pop.maxLife = 0.9f; pop.life = 0.9f; pop.color = color; pop.scale = 1f
            return
        }
    }

    fun update(rawDt: Float): Float {
        if (hitStopSec > 0f) {
            hitStopSec = (hitStopSec - rawDt).coerceAtLeast(0f); return 0f
        }
        val dt = if (slowMoSec > 0f) {
            slowMoSec = (slowMoSec - rawDt).coerceAtLeast(0f); rawDt * slowMoFactor
        } else rawDt
        if (shakeTime > 0f) {
            shakeTime = (shakeTime - rawDt).coerceAtLeast(0f)
            val k = (shakeTime / shakeDur).coerceIn(0f, 1f)
            shakeX = (Random.nextFloat() * 2f - 1f) * shakeMag * k
            shakeY = (Random.nextFloat() * 2f - 1f) * shakeMag * k
        } else { shakeX = 0f; shakeY = 0f }
        if (flashAlpha > 0f) flashAlpha = (flashAlpha - rawDt * 2.8f).coerceAtLeast(0f)
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) { p.active = false; continue }
            p.vy += p.gravity * dt; p.x += p.vx * dt; p.y += p.vy * dt
        }
        for (pop in popups) {
            if (!pop.active) continue
            pop.life -= rawDt
            if (pop.life <= 0f) { pop.active = false; continue }
            pop.y += pop.vy * rawDt
            pop.scale = 0.8f + 0.45f * GameEasing.easeOutBack(1f - (pop.life / pop.maxLife).coerceIn(0f, 1f))
        }
        return dt
    }

    fun draw(canvas: Canvas, viewW: Float, viewH: Float) {
        for (p in particles) {
            if (!p.active) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            paint.color = p.color; paint.alpha = (t * 255f).toInt().coerceIn(0, 255)
            when (p.kind) {
                ParticleKind.CONFETTI -> canvas.drawRect(p.x - p.size * 0.6f, p.y - p.size * 0.35f, p.x + p.size * 0.6f, p.y + p.size * 0.35f, paint)
                ParticleKind.DEBRIS -> canvas.drawRect(p.x - p.size * 0.5f, p.y - p.size * 0.5f, p.x + p.size * 0.5f, p.y + p.size * 0.5f, paint)
                else -> canvas.drawCircle(p.x, p.y, p.size * (if (p.kind == ParticleKind.SMOKE) (1.3f - t * 0.4f) else t.coerceAtLeast(0.25f)), paint)
            }
        }
        paint.alpha = 255
        for (pop in popups) {
            if (!pop.active) continue
            textPaint.color = pop.color
            textPaint.alpha = ((pop.life / pop.maxLife).coerceIn(0f, 1f) * 255f).toInt()
            textPaint.textSize = 36f * pop.scale
            canvas.drawText(pop.text, pop.x, pop.y, textPaint)
        }
        if (flashAlpha > 0.01f) {
            paint.color = flashColor; paint.alpha = (flashAlpha * 255f).toInt().coerceIn(0, 255)
            canvas.drawRect(0f, 0f, viewW, viewH, paint); paint.alpha = 255
        }
    }

    fun clear() {
        for (p in particles) p.active = false
        for (pop in popups) pop.active = false
        shakeTime = 0f; shakeX = 0f; shakeY = 0f; hitStopSec = 0f; slowMoSec = 0f; flashAlpha = 0f
    }

    companion object {
        const val MAX_PARTICLES = 200
        private const val MAX_POPUPS = 18
    }
}
