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
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.AsteroidsFieldView.*

internal fun AsteroidsFieldView.arenaview_onDrawImpl(view: ArenaView, canvas: Canvas) = with(view) {
    val w = width.toFloat(); val h = height.toFloat()
    if (w <= 0f || h <= 0f) return@with
    controlTop = h - min(h * 0.31f, dp(238).toFloat())
    val topInset = dp(62).toFloat()
    val scale = min(w / AsteroidsFieldViewConsts.WORLD_W,
        (controlTop - topInset - dp(38)) / AsteroidsFieldViewConsts.WORLD_H)
    val offsetX = (w - AsteroidsFieldViewConsts.WORLD_W * scale) / 2f
    val offsetY = topInset
    playScale = scale; playOffsetX = offsetX; playOffsetY = offsetY
    arenaBottom = offsetY + AsteroidsFieldViewConsts.WORLD_H * scale

    canvas.drawColor(Color.rgb(5, 9, 19))
    panelPaint.color = Color.argb(68, 25, 66, 117)
    canvas.drawCircle(w * 0.25f, h * 0.38f, w * 0.62f, panelPaint)
    panelPaint.color = Color.argb(42, 115, 35, 123)
    canvas.drawCircle(w * 0.82f, h * 0.58f, w * 0.5f, panelPaint)
    for (i in starX.indices) {
        val sx = starX[i] / AsteroidsFieldViewConsts.WORLD_W * w
        val sy = starY[i] / AsteroidsFieldViewConsts.WORLD_H * h
        starPaint.alpha = (72 + 150 * starDepth[i]).toInt()
        canvas.drawCircle(sx, sy, 0.8f + starDepth[i] * 1.2f, starPaint)
    }
    overlayPaint.color = Color.rgb(225, 239, 255)
    overlayPaint.textSize = dp(15).toFloat()
    canvas.drawText(hudLabel, w / 2f, dp(35).toFloat(), overlayPaint)
    canvas.save()
    val sx = if (shakeTimer > 0f) kotlin.math.sin(animTime * 43f) * shakeMagnitude else 0f
    val sy = if (shakeTimer > 0f) kotlin.math.cos(animTime * 35f) * shakeMagnitude else 0f
    canvas.translate(offsetX + sx * scale, offsetY + sy * scale)
    canvas.scale(scale, scale)

    // Logical 600x450 black arena
    canvas.drawRect(0f, 0f, AsteroidsFieldViewConsts.WORLD_W, AsteroidsFieldViewConsts.WORLD_H, bgPaint)
    canvas.drawRect(0f, 0f, AsteroidsFieldViewConsts.WORLD_W, AsteroidsFieldViewConsts.WORLD_H, borderPaint)
    for (i in starX.indices) {
        val x = wrap(starX[i] - ship.vx * starDepth[i] * 0.015f, AsteroidsFieldViewConsts.WORLD_W)
        val y = wrap(starY[i] - ship.vy * starDepth[i] * 0.015f, AsteroidsFieldViewConsts.WORLD_H)
        starPaint.alpha = (90 + 150 * starDepth[i]).toInt()
        canvas.drawCircle(x, y, 0.7f + starDepth[i] * 1.25f, starPaint)
    }

    // Blast shockwave
    if (blastWaveTimer > 0f) {
        val t = 1f - (blastWaveTimer / 0.45f)
        blastPaint.alpha = ((1f - t) * 255).toInt().coerceIn(0, 255)
        canvas.drawCircle(blastWaveX, blastWaveY, t * 180f, blastPaint)
    }

    // Rocks
    for (rock in rocks) {
        if (!rock.active) continue
        canvas.save()
        canvas.translate(rock.x, rock.y)
        canvas.scale(rock.r / 36f, rock.r / 36f)
        path.reset()
        for (point in 0..8) {
            val angle = point * (2f * PI.toFloat() / 8f)
            val irregular = 28f + (sin(rock.seed + point * 8.2f) * 6f)
            val px = cos(angle) * irregular
            val py = sin(angle) * irregular
            if (point == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, rockFillPaint)
        canvas.drawPath(path, rockPaint)
        rockHighlightPaint.alpha = 105
        canvas.drawCircle(-8f, -10f, 5f, rockHighlightPaint)
        canvas.restore()
    }

    // Lasers
    for (b in bullets) {
        if (!b.active) continue
        bulletPaint.color = if (b.hostile) Color.parseColor("#ff6a7b") else Color.parseColor("#78f6ff")
        canvas.drawCircle(b.x, b.y, if (b.hostile) 3.6f else 3.2f, bulletPaint)
    }

    // Particles
    for (p in particles) {
        if (!p.active) continue
        particlePaint.color = p.color
        particlePaint.alpha = ((p.life / p.maxLife) * 255).toInt().coerceIn(0, 255)
        canvas.drawCircle(p.x, p.y, 2.5f, particlePaint)
    }
    if (ufo.active) {
        ufoPaint.color = Color.parseColor("#e879f9")
        canvas.drawOval(ufo.x - 22f, ufo.y - 7f, ufo.x + 22f, ufo.y + 7f, ufoPaint)
        ufoPaint.color = Color.parseColor("#f5d0fe")
        canvas.drawCircle(ufo.x, ufo.y - 5f, 7f, ufoPaint)
        ufoPaint.color = Color.parseColor("#d946ef")
        canvas.drawCircle(ufo.x - 10f, ufo.y + 7f, 2f, ufoPaint)
        canvas.drawCircle(ufo.x + 10f, ufo.y + 7f, 2f, ufoPaint)
    }

    // Ship
    if (!gameOver) {
        val shielded = ship.shieldTimer > 0f
        val blinkCyan = shielded && ((animTime * 12f).toInt() % 2 == 0)
        shipPaint.color = Color.parseColor(if (blinkCyan) "#8be9fd" else "#50fa7b")

        canvas.save()
        canvas.translate(ship.x, ship.y)
        canvas.rotate(Math.toDegrees(ship.angle.toDouble()).toFloat())

        path.reset()
        path.moveTo(16f, 0f)
        path.lineTo(-12f, -10f)
        path.lineTo(-7f, 0f)
        path.lineTo(-12f, 10f)
        path.close()
        canvas.drawPath(path, shipPaint)

        if (thrustHeld) {
            val flameLen = 16f + 5f * sin(animTime * 36f)
            flamePaint.alpha = 150
            canvas.drawCircle(-18f, 0f, 9f + 2f * sin(animTime * 24f), flamePaint)
            flamePaint.alpha = 255
            path.reset()
            path.moveTo(-9f, -5f)
            path.lineTo(-9f - flameLen, 0f)
            path.lineTo(-9f, 5f)
            path.close()
            canvas.drawPath(path, flamePaint)
        }

        if (shielded) {
            shipPaint.color = Color.parseColor("#8be9fd")
            shipPaint.alpha = 110
            canvas.drawCircle(0f, 0f, 20f, shipPaint)
            shipPaint.alpha = 255
        }
        canvas.restore()
    } else {
        overlayPaint.color = if (runComplete) Color.parseColor("#8be9fd") else Color.parseColor("#ff5555")
        canvas.drawText(if (runComplete) "SECTOR 30 CLEARED" else "RUN OVER", AsteroidsFieldViewConsts.WORLD_W / 2f, AsteroidsFieldViewConsts.WORLD_H / 2f - 12f, overlayPaint)
        overlayPaint.textSize = 17f
        canvas.drawText(resultLabel, AsteroidsFieldViewConsts.WORLD_W / 2f, AsteroidsFieldViewConsts.WORLD_H / 2f + 20f, overlayPaint)
        overlayPaint.textSize = 28f
    }
    if (!started && !gameOver) {
        overlayPaint.color = Color.parseColor("#d9f7ff")
        canvas.drawText("ASTEROIDS FIELD", AsteroidsFieldViewConsts.WORLD_W / 2f, AsteroidsFieldViewConsts.WORLD_H / 2f - 12f, overlayPaint)
        overlayPaint.textSize = 16f
        canvas.drawText("Tap START or hold a control to launch", AsteroidsFieldViewConsts.WORLD_W / 2f, AsteroidsFieldViewConsts.WORLD_H / 2f + 18f, overlayPaint)
        overlayPaint.textSize = 28f
    }

    canvas.restore()
    drawFieldControls(this, canvas)
}
