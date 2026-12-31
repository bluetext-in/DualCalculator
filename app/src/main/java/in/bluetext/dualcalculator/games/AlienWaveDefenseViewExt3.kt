package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.edit
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.AlienWaveDefenseView.*

internal fun AlienWaveDefenseView.fieldview_update(view: FieldView, dt: Float) = with(view) {
    if (hitStop > 0f) {
        hitStop -= dt
        return@with
    }
    if (holdLeft) shipX -= 300f * dt
    if (holdRight) shipX += 300f * dt
    shipX = shipX.coerceIn(10f, 558f)

    laserCooldown -= dt
    if (holdFire && laserCooldown <= 0f) {
        lasers.add(Laser(shipX + 16f, 380f))
        laserCooldown = 0.4f
        playBeep(ToneGenerator.TONE_PROP_BEEP, 40)
    }

    lasers.forEach { it.y -= 360f * dt }
    lasers.removeAll { it.y < 0f }

    val activeCount = aliens.count { it.active }
    val af = if (aliens.isEmpty()) 1f else activeCount.toFloat() / aliens.size
    val spd = levelSpeed(level, af)
    var bounce = false
    for (al in aliens) {
        if (!al.active) continue
        al.x += dir * spd * dt
        if ((dir > 0f && al.x + 30f > 585f) || (dir < 0f && al.x < 15f)) bounce = true
    }
    if (bounce) {
        dir = -dir
        for (al in aliens) {
            if (!al.active) continue
            al.x = al.x.coerceIn(15f, 555f)
            al.y += 12f
        }
    }
    if (aliens.any { it.active && it.y + 18f >= 380f }) {
        lives = 0
        gameOver()
        return@with
    }

    bombTimer -= dt
    if (bombTimer <= 0f && activeCount > 0) {
        val shooter = aliens.filter { it.active }.random()
        bombs.add(Bomb(shooter.x + 13f, shooter.y + 18f, bombSpeed(level)))
        bombTimer = bombInterval(level) * (0.6f + Random.nextFloat() * 0.8f)
    }

    invuln = max(0f, invuln - dt)

    val bit = bombs.iterator()
    while (bit.hasNext()) {
        val b = bit.next()
        b.y += b.speed * dt
        if (b.y > 410f) {
            bit.remove()
        } else if (invuln <= 0f && b.x < shipX + 32f && b.x + 4f > shipX && b.y < 394f && b.y + 10f > 380f) {
            bit.remove()
            lives--
            invuln = 1.5f
            shake = 0.55f
            hitStop = 0.09f
            burst(shipX + 16f, 380f, intArrayOf(0xFFFF5555.toInt()), 20)
            playBeep(ToneGenerator.TONE_SUP_ERROR, 160)
            if (lives <= 0) {
                gameOver()
                return@with
            }
            break
        }
    }

    var kills = 0
    var pts = 0
    val lit = lasers.iterator()
    while (lit.hasNext()) {
        val l = lit.next()
        val hitAlien = aliens.firstOrNull {
            it.active && l.x > it.x && l.x < it.x + 30f && l.y > it.y && l.y < it.y + 18f
        }
        if (hitAlien != null) {
            hitAlien.active = false
            lit.remove()
            kills++
            pts += 20 * max(1, level)
            burst(hitAlien.x + 15f, hitAlien.y + 9f, intArrayOf(0xFFFF79C6.toInt(), 0xFFF1FA8C.toInt()), 12)
        }
    }
    if (kills > 0) {
        score += pts
        showScorePop("+$pts")
        playBeep(ToneGenerator.TONE_PROP_ACK, 55)
        if (kills >= 2) { shake = 0.25f; hitStop = 0.05f }
    }

    if (aliens.none { it.active }) {
        level++
        spawnWave()
        updateChips(level)
        shake = 0.4f
        flashAlpha = 0.3f
        burst(W / 2f, H / 2f, intArrayOf(0xFF50FA7B.toInt(), 0xFFFBBF24.toInt(), 0xFF60A5FA.toInt()), 44)
        showScorePop("Wave cleared!")
        playBeep(ToneGenerator.TONE_PROP_ACK, 150)
    }
}
