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

internal fun AlienWaveDefenseView.fieldview_onDraw(view: FieldView, canvas: Canvas) = with(view) {
    val now = android.os.SystemClock.uptimeMillis()
    val dt = if (pausedByHost) 0f else if (lastFrameMs == 0L) 1f / 60f else ((now - lastFrameMs) / 1000f).coerceIn(0f, 0.033f)
    lastFrameMs = now

    if (!pausedByHost && state == 1) update(dt)

    if (shake > 0.01f) shake = (shake - dt * 1.8f).coerceAtLeast(0f)
    if (flashAlpha > 0.01f) flashAlpha = (flashAlpha - dt * 1.2f).coerceAtLeast(0f)

    for (i in particles.lastIndex downTo 0) {
        val pt = particles[i]
        pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.vy += 320f * dt; pt.life -= dt
        if (pt.life <= 0f) particles.removeAt(i)
    }

    if (viewport.viewWidth != width.toFloat() || viewport.viewHeight != height.toFloat()) viewport.updateSize(width, height)
    viewport.beginFrame(canvas, 0xFF090E1A.toInt(), Color.BLACK)
    val sx = if (shake > 0f) (Random.nextFloat() * 2f - 1f) * 14f * shake * shake else 0f
    val sy = if (shake > 0f) (Random.nextFloat() * 2f - 1f) * 14f * shake * shake else 0f
    canvas.translate(sx, sy)

    // Field background
    p.color = Color.BLACK
    canvas.drawRect(0f, 0f, W, H, p)
    for (i in 1..80) {
        val depth = 1 + i % 3
        p.color = 0xFF8BE9FD.toInt()
        p.alpha = 50 * depth
        canvas.drawCircle((i * 197 % 600).toFloat(), (i * 79 + stars * depth) % H, depth * 0.5f, p)
    }
    p.alpha = 255
    if (muzzle > 0f) canvas.drawCircle(shipX + 16f, 372f, 8f, p)

    if (state == 1 || state == 2 || state == 3) {
        // Ship
        if (invuln <= 0f || floor(invuln * 10f).toInt() % 2 == 0) {
            p.color = 0xFF50FA7B.toInt()
            canvas.drawRect(shipX, 380f, shipX + 32f, 394f, p)
            canvas.drawRect(shipX + 13f, 374f, shipX + 19f, 380f, p)
        }
        // Lasers
        p.color = 0xFFF1FA8C.toInt()
        for (i in 0 until lasers.size) {
            val l = lasers[i]
            canvas.drawRect(l.x - 1f, l.y, l.x + 1f, l.y + 8f, p)
        }
        // Bombs
        p.color = 0xFFFF5555.toInt()
        for (i in 0 until bombs.size) {
            val b = bombs[i]
            canvas.drawRect(b.x, b.y, b.x + 4f, b.y + 10f, p)
        }
        // Aliens
        p.color = 0xFFFF79C6.toInt()
        for (i in aliens.indices) {
            val al = aliens[i]
            if (!al.active) continue
            p.color = if (al.flash > 0f) Color.WHITE else if (al.boss) Color.RED else 0xFFFF79C6.toInt()
            canvas.drawRect(al.x, al.y, al.x + al.w, al.y + al.h, p)
            if (al.boss) {
                p.color = Color.YELLOW
                canvas.drawRect(al.x, al.y - 7f, al.x + al.w * al.hp / (10 + level / 2), al.y - 3f, p)
            }
        }

        // Particles
        for (i in particles.indices) {
            val pt = particles[i]
            p.color = pt.col
            p.alpha = (pt.life * 255f).toInt().coerceIn(0, 255)
            canvas.drawCircle(pt.x, pt.y, 4f, p)
            p.alpha = 255
        }

        // HUD
        p.color = 0xFF8BE9FD.toInt()
        p.textSize = 14f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.LEFT
        canvas.drawText("Score:", 20f, 25f, p)
        digits.draw(canvas, score, 68f, 25f, p)
        canvas.drawText("Best:", 150f, 25f, p)
        digits.draw(canvas, max(bestScore, score), 190f, 25f, p)
        canvas.drawText("Level:", 300f, 25f, p)
        digits.draw(canvas, level, 345f, 25f, p)
        canvas.drawText("Lives:", 420f, 25f, p)
        digits.draw(canvas, lives, 465f, 25f, p)
        p.textAlign = Paint.Align.CENTER
        if (banner > 0f) {
            p.textSize = 28f
            canvas.drawText(waveTitle, 300f, 225f, p)
        }
        if (spread > 0f || rapid > 0f || invuln > 0f) {
            canvas.drawText(if (rapid > 0f) "RAPID" else if (spread > 0f) "SPREAD" else "SHIELD", 300f, 430f, p)
        }
    }

    if (flashAlpha > 0f) {
        p.color = 0xFF50FA7B.toInt()
        p.alpha = (flashAlpha * 255f).toInt()
        canvas.drawRect(0f, 0f, W, H, p)
        p.alpha = 255
    }

    // Overlays
    p.textAlign = Paint.Align.CENTER
    when (state) {
        0 -> {
            p.color = 0xFFFF5555.toInt(); p.textSize = 24f
            canvas.drawText("ALIEN WAVE DEFENSE", W / 2f, 185f, p)
            p.color = 0xFFF8F8F2.toInt(); p.textSize = 14f
            canvas.drawText("Tap to start", W / 2f, 225f, p)
            canvas.drawText("Best: $bestScore", W / 2f, 249f, p)
        }
        2 -> {
            p.color = 0x99000000.toInt(); canvas.drawRect(0f, 0f, W, H, p)
            p.color = 0xFFFFB86C.toInt(); p.textSize = 28f
            canvas.drawText("PAUSED", W / 2f, H / 2f - 10f, p)
            p.color = 0xFFF8F8F2.toInt(); p.textSize = 14f
            canvas.drawText("Tap to continue", W / 2f, H / 2f + 20f, p)
        }
        3 -> {
            p.color = 0x99000000.toInt(); canvas.drawRect(0f, 0f, W, H, p)
            p.color = 0xFFFF5555.toInt(); p.textSize = 24f
            canvas.drawText("GAME OVER", W / 2f, 185f, p)
            p.color = 0xFFF8F8F2.toInt(); p.textSize = 14f
            canvas.drawText("Score: $score   Best: $bestScore", W / 2f, 217f, p)
            if (newHigh) {
                p.color = 0xFFF1FA8C.toInt(); p.textSize = 16f
                canvas.drawText("New high score!", W / 2f, 243f, p)
            }
            p.color = 0xFFF8F8F2.toInt(); p.textSize = 13f
            canvas.drawText("Tap to play again", W / 2f, 272f, p)
        }
    }

    viewport.endFrame(canvas)
    if (!pausedByHost && (state == 1 || particles.isNotEmpty() || shake > 0f || flashAlpha > 0f)) {
        postInvalidateOnAnimation()
    }
}
