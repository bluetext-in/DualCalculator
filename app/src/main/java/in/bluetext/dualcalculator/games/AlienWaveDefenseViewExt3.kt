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
    stars = (stars + dt * 24f) % 450f
    banner = max(0f, banner - dt)
    rapid = max(0f, rapid - dt)
    spread = max(0f, spread - dt)
    muzzle = max(0f, muzzle - dt)
    if (holdLeft) shipX -= 300f * dt
    if (holdRight) shipX += 300f * dt
    shipX = shipX.coerceIn(10f, 558f)

    laserCooldown -= dt
    if (holdFire && laserCooldown <= 0f) {
        shoot(0f)
        if (spread > 0f) {
            shoot(-95f)
            shoot(95f)
        }
        muzzle = 0.08f
        laserCooldown = if (rapid > 0f) 0.13f else 0.4f
        ctx.audio.playSfx("laser")
    }

    for (i in lasers.lastIndex downTo 0) {
        val laser = lasers[i]
        laser.y -= 360f * dt
        laser.x += laser.vx * dt
        if (laser.y < 0f) lasers.removeAt(i)
    }

    var activeCount = 0
    for (i in aliens.indices) if (aliens[i].active) activeCount++
    val af = if (aliens.isEmpty()) 1f else activeCount.toFloat() / aliens.size
    val spd = levelSpeed(level, af)
    var bounce = false
    for (i in aliens.indices) {
        val al = aliens[i]
        if (!al.active) continue
        al.x += dir * spd * dt
        al.flash = max(0f, al.flash - dt)
        if ((dir > 0f && al.x + al.w > 585f) || (dir < 0f && al.x < 15f)) bounce = true
    }
    if (bounce) {
        dir = -dir
        for (i in aliens.indices) {
            val al = aliens[i]
            if (!al.active) continue
            al.x = al.x.coerceIn(15f, 585f - al.w)
            al.y += 12f
        }
    }
    for (i in aliens.indices) {
        val al = aliens[i]
        if (!al.active || al.y + al.h < 380f) continue
        lives = 0
        gameOver()
        return@with
    }

    bombTimer -= dt
    if (bombTimer <= 0f && activeCount > 0) {
        var skip = Random.nextInt(activeCount)
        var index = 0
        while (!aliens[index].active || skip-- > 0) index++
        val shooter = aliens[index]
        val bomb = bombs.acquire()
        bomb.x = shooter.x + shooter.w / 2f
        bomb.y = shooter.y + shooter.h
        bomb.speed = bombSpeed(level)
        bombTimer = bombInterval(level) * (0.6f + Random.nextFloat() * 0.8f)
    }

    invuln = max(0f, invuln - dt)

    var bi = 0
    while (bi < bombs.size) {
        val b = bombs[bi++]
        b.y += b.speed * dt
        if (b.y > 410f) {
            bombs.removeAt(--bi)
        } else if (invuln <= 0f && b.x < shipX + 32f && b.x + 4f > shipX && b.y < 394f && b.y + 10f > 380f) {
            bombs.removeAt(--bi)
            lives--
            ctx.haptics.heavy()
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
    var li = 0
    while (li < lasers.size) {
        val l = lasers[li++]
        var hitAlien: Alien? = null
        for (i in aliens.indices) {
            val a = aliens[i]
            if (a.active && l.x > a.x && l.x < a.x + a.w && l.y > a.y && l.y < a.y + a.h) {
                hitAlien = a
                break
            }
        }
        if (hitAlien != null) {
            lasers.removeAt(--li)
            hitAlien.flash = 0.1f
            if (hitAlien.boss) {
                hitStop = 0.055f
                ctx.haptics.light()
                ctx.audio.playMaterial("metal")
            }
            if (--hitAlien.hp > 0) continue
            hitAlien.active = false
            if (++defeated % 8 == 0) {
                when (defeated / 8 % 3) {
                    1 -> spread = 7f
                    2 -> rapid = 7f
                    else -> invuln = 5f
                }
            }
            kills++
            pts += 20 * max(1, level)
            burst(hitAlien.x + 15f, hitAlien.y + 9f, intArrayOf(0xFFFF79C6.toInt(), 0xFFF1FA8C.toInt()), 12)
        }
    }
    if (kills > 0) {
        score += pts
        showScorePop("+$pts")
        ctx.audio.playSfx(if (kills > 1) "combo" else "pop", kills)
        ctx.haptics.light()
        if (kills >= 2) { shake = 0.25f; hitStop = 0.05f }
    }

    if (activeCount == kills) {
        if (level == session.level.target) {
            state = 3
            session.event("alien_boss")
            if (level == 50) session.event("alien_final")
            if (lives == 3) session.event("alien_clean")
            session.finish(score, true, lives)
            return@with
        }
        level++
        spawnWave()
        updateChips(level)
        shake = 0.4f
        flashAlpha = 0.3f
        burst(W / 2f, H / 2f, intArrayOf(0xFF50FA7B.toInt(), 0xFFFBBF24.toInt(), 0xFF60A5FA.toInt()), 44)
        showScorePop("Wave cleared!")
        ctx.audio.playSfx("level")
    }
}
