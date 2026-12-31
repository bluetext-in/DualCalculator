package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import kotlin.math.sin

internal class BoardArt {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val colors = intArrayOf(0xffad7348.toInt(), 0xff64748b.toInt(), 0xff166548.toInt())
    private val blue = 0xff172643.toInt()
    private val gold = 0xffffda70.toInt()

    fun draw(game: BoardGame, c: Canvas) = with(game) {
        viewport.beginFrame(c, blue, 0xff101727.toInt())
        val elapsed = SystemClock.uptimeMillis() - changed
        val t = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
        val w = 560f / rules.width
        val h = 560f / rules.height
        val r = minOf(w, h) * .38f
        paint.color = Color.WHITE
        paint.textSize = 26f
        c.drawText(status, 226f, 61f, paint)
        c.drawText("Pause", 520f, 61f, paint)
        paint.color = gold
        c.drawText(session.level.name, 300f, 110f, paint)
        paint.color = colors[material]
        c.drawRoundRect(12f, 127f, 588f, 703f, 12f, 12f, paint)
        val before = history.lastOrNull()
        var flips = 0
        if (id == "reversi" && before != null) for (i in board.cells.indices) {
            if (before.cells[i] != 0 && before.cells[i] != board.cells[i]) flips++
        }
        var order = 0
        for (i in board.cells.indices) {
            val x = 20f + (i % rules.width + .5f) * w
            val y = 135f + (i / rules.width + .5f) * h
            paint.color = when {
                i == board.last || i == selected -> 0x55ffffff
                id == "checkers" && (i / 8 + i % 8) % 2 == 1 -> 0x77000000
                else -> 0x33000000
            }
            c.drawRect(x - w/2 + 1, y - h/2 + 1, x + w/2 - 1, y + h/2 - 1, paint)
            if (i == hint || i == selected) {
                paint.color = gold
                c.drawCircle(x, y, r * .55f, paint)
            }
            val piece = board.cells[i]
            if (piece == 0) continue
            val radius = if (i == board.last) r * (1f + .14f * sin(t * 3.14159f)) else r
            paint.color = if (piece > 0) Color.WHITE else blue
            paint.strokeWidth = r * .18f
            if (id == "checkers") {
                val moving = i == board.last && board.from >= 0
                val cx = if (moving) x + (board.from % 8 - i % 8) * w * (1 - t) else x
                val cy = if (moving) y + (board.from / 8 - i / 8) * h * (1 - t) - r * sin(t * 3.14159f) else y
                c.drawCircle(cx, cy, radius, paint)
                if (kotlin.math.abs(piece) == 2) {
                    paint.color = if (piece > 0) blue else gold
                    paint.textSize = r * 1.4f
                    c.drawText("♛", cx, cy + r * .48f, paint)
                }
            } else if (id == "reversi") {
                if (before != null && before.cells[i] == -piece) {
                    val phase = (t * flips - order++).coerceIn(0f, 1f)
                    if (phase < .5f) paint.color = if (piece > 0) blue else Color.WHITE
                    val half = r * kotlin.math.abs(2 * phase - 1)
                    c.drawOval(x-half, y-r, x+half, y+r, paint)
                } else c.drawCircle(x, y, radius, paint)
            } else if (id == "connect4") {
                val drop = if (i != board.last || t >= 1f) 0f else if (t < .8f) {
                    (y - 135f) * (1f - t * t / .64f)
                } else r * .35f * sin((t - .8f) * 15.708f)
                c.drawCircle(x, y - drop, radius, paint)
            } else if (piece > 0) {
                c.drawLine(x-radius, y-radius, x+radius, y+radius, paint)
                c.drawLine(x-radius, y+radius, x+radius, y-radius, paint)
            } else {
                paint.style = Paint.Style.STROKE
                c.drawCircle(x, y, radius, paint)
                paint.style = Paint.Style.FILL
            }
        }
        paint.color = Color.WHITE
        paint.textSize = 23f
        c.drawText("Undo", 75f, 805f, paint)
        c.drawText("Hint", 225f, 805f, paint)
        c.drawText(materials[material], 375f, 805f, paint)
        c.drawText(options[variant], 525f, 805f, paint)
        if (board.result != 0) {
            paint.color = gold
            paint.strokeWidth = 8f + 5f * sin(elapsed * .015f)
            paint.style = Paint.Style.STROKE
            c.drawRoundRect(12f, 127f, 588f, 703f, 12f, 12f, paint)
            paint.style = Paint.Style.FILL
        }
        viewport.endFrame(c)
        if (elapsed < duration || (board.result != 0 && elapsed < duration + 700)) postInvalidateOnAnimation()
    }
}
