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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import `in`.bluetext.dualcalculator.games.AsteroidsFieldView.*

internal fun AsteroidsFieldView.arenaview_onDrawImpl(view: ArenaView, canvas: Canvas) = with(view) {
    val scale = min(width / AsteroidsFieldViewConsts.WORLD_W, height / AsteroidsFieldViewConsts.WORLD_H)
    val offsetX = (width - AsteroidsFieldViewConsts.WORLD_W * scale) / 2f
    val offsetY = (height - AsteroidsFieldViewConsts.WORLD_H * scale) / 2f

    canvas.drawColor(Color.parseColor("#181926"))
    canvas.save()
    var sx = 0f
    var sy = 0f
    if (shakeTimer > 0f) {
        sx = (Random.nextFloat() * 2f - 1f) * shakeMagnitude
        sy = (Random.nextFloat() * 2f - 1f) * shakeMagnitude
    }
    canvas.translate(offsetX + sx, offsetY + sy)
    canvas.scale(scale, scale)

    // Logical 600x450 black arena
    canvas.drawRect(0f, 0f, AsteroidsFieldViewConsts.WORLD_W, AsteroidsFieldViewConsts.WORLD_H, bgPaint)
    canvas.drawRect(0f, 0f, AsteroidsFieldViewConsts.WORLD_W, AsteroidsFieldViewConsts.WORLD_H, borderPaint)

    // Blast shockwave
    if (blastWaveTimer > 0f) {
        val t = 1f - (blastWaveTimer / 0.45f)
        blastPaint.alpha = ((1f - t) * 255).toInt().coerceIn(0, 255)
        canvas.drawCircle(blastWaveX, blastWaveY, t * 180f, blastPaint)
    }

    // Rocks
    for (rock in rocks) {
        canvas.drawCircle(rock.x, rock.y, rock.r, rockPaint)
    }

    // Lasers
    for (b in bullets) {
        canvas.drawCircle(b.x, b.y, 3.2f, bulletPaint)
    }

    // Particles
    for (p in particles) {
        particlePaint.color = p.color
        particlePaint.alpha = ((p.life / p.maxLife) * 255).toInt().coerceIn(0, 255)
        canvas.drawCircle(p.x, p.y, 2.5f, particlePaint)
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
            val flameLen = 14f + Random.nextFloat() * 10f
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
        canvas.drawText("GAME OVER", AsteroidsFieldViewConsts.WORLD_W / 2f, AsteroidsFieldViewConsts.WORLD_H / 2f, textPaint)
    }

    canvas.restore()
}
