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

internal fun AlienWaveDefenseView.showScorePop(msg: String) {
    scorePop.animate().cancel()
    scorePop.text = msg
    scorePop.alpha = 1f
    scorePop.scaleX = 0.8f
    scorePop.scaleY = 0.8f
    scorePop.translationY = 0f
    scorePop.animate()
        .alpha(0f)
        .scaleX(1.35f)
        .scaleY(1.35f)
        .translationY(-48f)
        .setDuration(850L)
        .start()
}

internal fun AlienWaveDefenseView.playBeep(tone: Int, durMs: Int = 60) {
    ctx.audio.playSfx(when (tone) {
        ToneGenerator.TONE_SUP_ERROR -> "explosion"
        ToneGenerator.TONE_PROP_ACK -> "pop"
        else -> "laser"
    })
}

internal fun AlienWaveDefenseView.fieldview_levelSpeed(view: FieldView, lv: Int, aliveFrac: Float): Float = with(view) {
    val base = min(40f + (lv - 1) * 12f, 130f)
    return@with min(base * (1f + (1f - aliveFrac.coerceIn(0f, 1f)) * 0.6f), 190f)
}

internal fun AlienWaveDefenseView.fieldview_spawnWave(view: FieldView) = with(view) {
    aliens.clear()
    banner = 1.25f
    waveTitle = if (level % 5 == 0) "BOSS · $level" else "WAVE $level"
    if (level % 5 == 0) {
        aliens.add(Alien(252f, 55f, hp = 10 + level / 2, boss = true))
    } else for (r in 0 until 4) {
        for (c in 0 until 8) {
            aliens.add(Alien(60f + 45f * c, 50f + 33f * r, true))
        }
    }
    dir = 1f
    bombs.clear()
    lasers.clear()
    bombTimer = bombInterval(level)
}

internal fun AlienWaveDefenseView.fieldview_ensureStarted(view: FieldView) = with(view) {
    if (state == 0 || state == 3) {
        startNewGame()
    } else if (state == 2) {
        state = 1
        lastFrameMs = 0L
        invalidate()
    }
}

internal fun AlienWaveDefenseView.fieldview_togglePause(view: FieldView) = with(view) {
    if (state == 1) session.pauseCard()
}

internal fun AlienWaveDefenseView.fieldview_activateShield(view: FieldView) = with(view) {
    if (state != 1) return@with
    if (shieldStock <= 0) {
        shieldStock = 3
        prefs.edit { putInt("shields", shieldStock) }
        updateChips(level)
        showScorePop("Shields refilled!")
        return@with
    }
    shieldStock--
    prefs.edit { putInt("shields", shieldStock) }
    invuln = max(invuln, 4f)
    updateChips(level)
    ctx.audio.playSfx("reward")
    showScorePop("SHIELD 4s")
}

internal fun AlienWaveDefenseView.fieldview_startNewGame(view: FieldView) = with(view) {
    score = 0; level = session.level.target - 4; lives = 3; shipX = 280f
    spread = 0f; rapid = 0f; muzzle = 0f; defeated = 0
    laserCooldown = 0f; invuln = 0f; newHigh = false
    hitStop = 0f; shake = 0f; flashAlpha = 0f
    particles.clear()
    spawnWave()
    state = 1
    lastFrameMs = 0L
    updateChips(level)
    ctx.audio.playSfx("click")
    invalidate()
}

internal fun AlienWaveDefenseView.fieldview_burst(view: FieldView, x: Float, y: Float, colors: IntArray, count: Int) = with(view) {
    repeat(count) { i ->
        val a = Random.nextFloat() * 6.283f
        val spd = 60f + Random.nextFloat() * 180f
        val particle = particles.acquire()
        particle.x = x
        particle.y = y
        particle.vx = kotlin.math.cos(a) * spd
        particle.vy = kotlin.math.sin(a) * spd - 40f
        particle.life = 0.5f + Random.nextFloat() * 0.3f
        particle.col = colors[i % colors.size]
    }
}

internal fun AlienWaveDefenseView.fieldview_gameOver(view: FieldView) = with(view) {
    state = 3
    if (score > bestScore) {
        bestScore = score
        newHigh = true
        prefs.edit { putInt("best", bestScore) }
    }
    session.finish(score, false)
    shake = 0.8f
    burst(shipX + 16f, 380f, intArrayOf(0xFF50FA7B.toInt(), 0xFFFF5555.toInt()), 32)
    playBeep(ToneGenerator.TONE_SUP_ERROR, 260)
}

internal fun AlienWaveDefenseView.fieldview_onTouchEvent(view: FieldView, event: MotionEvent): Boolean = with(view) {
    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
        if (state != 1) {
            ensureStarted()
            return@with true
        }
    }
    if (state == 1 && (event.actionMasked == MotionEvent.ACTION_MOVE || event.actionMasked == MotionEvent.ACTION_DOWN)) {
        val lx = viewport.screenToLogicalX(event.x)
        shipX = (lx - 16f).coerceIn(10f, 558f)
    }
    return@with true
}
