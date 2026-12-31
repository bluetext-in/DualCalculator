package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.ChattyCatView.*

internal fun ChattyCatView.endFishGame() {
    playingFishGame = false
    fallingItems.clear()
    coins += fishScore
    funLevel = (funLevel + 15).coerceAtMost(100)
    energy = (energy - 10).coerceAtLeast(0)
    moodText = "Caught $fishScore coins!"
    fishBtn.text = "Catch Fish (60s)"
    onScore(gameKey, coins)
    saveState()
    updateHud()
}

internal fun ChattyCatView.updateFishGame(dt: Float) {
    fishTimeLeft -= dt
    if (fishTimeLeft <= 0f) {
        endFishGame()
        return
    }
    fishSpawnTimer -= dt
    if (fishSpawnTimer <= 0f) {
        val roll = Random.nextFloat()
        val kind = when {
            roll < 0.15f -> 1 // gold fish
            roll < 0.35f -> 2 // boot
            else -> 0 // regular fish
        }
        fallingItems.add(
            FallingItem(
                x = 50f + Random.nextFloat() * 500f,
                y = -20f,
                speed = 180f + Random.nextFloat() * 140f,
                kind = kind
            )
        )
        fishSpawnTimer = 0.45f + Random.nextFloat() * 0.45f
    }

    val it = fallingItems.iterator()
    while (it.hasNext()) {
        val item = it.next()
        item.y += item.speed * dt
        if (item.y in 495f..545f && kotlin.math.abs(item.x - basketX) < 58f) {
            when (item.kind) {
                0 -> {
                    fishScore += 2
                    spawnParticles(item.x, item.y, "+2", Color.parseColor("#2196F3"), 1)
                    playTone(ToneGenerator.TONE_PROP_ACK, 55)
                }
                1 -> {
                    fishScore += 5
                    spawnParticles(item.x, item.y, "+5", Color.parseColor("#FFC107"), 1)
                    playTone(ToneGenerator.TONE_PROP_BEEP2, 90)
                }
                else -> {
                    fishScore = (fishScore - 3).coerceAtLeast(0)
                    spawnParticles(item.x, item.y, "-3", Color.parseColor("#D32F2F"), 1)
                    playTone(ToneGenerator.TONE_SUP_ERROR, 100)
                }
            }
            it.remove()
        } else if (item.y > 630f) {
            it.remove()
        }
    }
    statusView.text = "Fish: ${fishTimeLeft.toInt()}s | Score: $fishScore"
}

internal fun ChattyCatView.spawnParticles(x: Float, y: Float, symbol: String, color: Int, count: Int) {
    repeat(count) {
        particles.add(
            FloatingParticle(
                x = x + (Random.nextFloat() - 0.5f) * 90f,
                y = y + (Random.nextFloat() - 0.5f) * 30f,
                vy = -65f - Random.nextFloat() * 45f,
                life = 1.0f + Random.nextFloat() * 0.5f,
                symbol = symbol,
                color = color
            )
        )
    }
}

internal fun ChattyCatView.updateHud() {
    if (!playingFishGame) {
        statusView.text = moodText
    }
    coinsView.text = "Coins: $coins"
    foodBar.progress = food
    cleanBar.progress = clean
    funBar.progress = funLevel
    energyBar.progress = energy
    sleepBtn.text = if (sleeping) "Wake" else "Sleep"
}

internal fun ChattyCatView.saveState() {
    prefs.edit()
        .putInt("food", food)
        .putInt("clean", clean)
        .putInt("fun", funLevel)
        .putInt("energy", energy)
        .putInt("coins", coins)
        .apply()
}

internal fun ChattyCatView.playTone(tone: Int, durationMs: Int) {
    if (!isSoundOn()) return
    try {
        toneGen?.startTone(tone, durationMs)
    } catch (_: Throwable) {
    }
}

internal fun ChattyCatView.petcanvasview_onTouchEvent(view: PetCanvasView, event: MotionEvent): Boolean = with(view) {
    if (width <= 0 || height <= 0) return@with false
    val scale = minOf(width / 600f, height / 600f)
    val ox = (width - 600f * scale) / 2f
    val oy = (height - 600f * scale) / 2f
    val lx = (event.x - ox) / scale
    val ly = (event.y - oy) / scale

    if (playingFishGame) {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            basketX = lx.coerceIn(50f, 550f)
        }
        return@with true
    }

    if (event.action == MotionEvent.ACTION_DOWN && lx in 170f..430f && ly in 190f..510f) {
        sleeping = false
        purrTimer = 2.0f
        funLevel = (funLevel + 6).coerceAtMost(100)
        spawnParticles(lx, ly - 20f, "❤", Color.parseColor("#E91E63"), 4)
        moodText = "Pip: Meow! ♥"
        playTone(ToneGenerator.TONE_PROP_BEEP2, 130)
        saveState()
        updateHud()
        return@with true
    }
    return@with true
}
