package `in`.bluetext.dualcalculator.games.core

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import kotlin.math.sin

internal class BoardArt(private val owner: BoardGame, private val juice: GameJuice) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val surface = BoardSurface(owner)
    private val artist = boardArtist(owner.gameId)
    private val blue = 0xff172643.toInt()
    private val gold = 0xffffda70.toInt()
    private var lastFrame = 0L
    private var animationElapsedMs = 0L
    private var effectEnd = 0L

    fun clear() {
        juice.clear()
        animationElapsedMs = 0L
        effectEnd = 0L
    }

    fun onMove(round: BoardRound, now: Long) {
        val mode = round.rules
        val before = round.previous ?: return
        lastFrame = now
        animationElapsedMs = 0L
        artist.onMove(owner,juice)
        effectEnd = now + 700
        if (mode is DotsRules) {
            val step = 560f / mode.width
            for (i in mode.boxes) {
                if (before.cells[i] != 0 || round.board.cells[i] == 0) continue
                juice.burst(20f + (i % mode.width + .5f) * step, 135f + (i / mode.width + .5f) * step, gold, 8)
                effectEnd = now + 700
            }
        }
        if (round.board.result == 1 || round.local && round.board.result == -1) {
            juice.spawn(300f, 420f, gold, 42, ParticleKind.CONFETTI)
            effectEnd = now + 1500
        }
    }

    fun draw(game: BoardGame, c: Canvas) = with(game) {
        viewport.beginFrame(c, 0xff0b1220.toInt(), 0xff05070d.toInt())
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1000f).coerceIn(0f, 0.05f)
        val timeScale = juice.update(dt)
        lastFrame = now
        if (timeScale > 0f) animationElapsedMs += (dt * timeScale * 1000f).toLong()
        val elapsed = animationElapsedMs
        val t = if (active) (elapsed.toFloat() / duration).coerceIn(0f, 1f) else 1f
        ui.draw(c, paint, game)
        c.translate(0f, ui.boardShift)
        artist.background(game,c,t)
        surface.draw(c, material)
        val mode = rules
        if (!artist.draw(game,c,t)) when {
            mode is DotsRules -> drawBoxes(game, c, mode, t)
            gameId == "gomoku" -> surface.gomoku(c, game, t)
            else -> drawPieces(game, c, t)
        }
        artist.finish(game,c,elapsed)
        if (board.result != 0) {
            paint.color = gold
            paint.strokeWidth = 8f + 5f * sin(elapsed * .015f)
            paint.style = Paint.Style.STROKE
            c.drawRoundRect(12f, 127f, 588f, 703f, 12f, 12f, paint)
            paint.style = Paint.Style.FILL
        }
        if (now < effectEnd) {
            juice.draw(c, 600f, 860f)
        }
        viewport.endFrame(c)
        if (active && (now < effectEnd || elapsed < duration || (board.result != 0 && elapsed < duration + 700))) {
            postInvalidateOnAnimation()
        }
    }

    private fun drawBoxes(game: BoardGame, c: Canvas, mode: DotsRules, t: Float) {
        val cells = game.board.cells
        val n = mode.width
        val step = 560f / n
        val before = game.round.previous
        for (box in mode.boxes) {
            if (cells[box] == 0) continue
            val x = 20f + (box % n + .5f) * step
            val y = 135f + (box / n + .5f) * step
            val radius = step * if (before?.cells?.get(box) == 0) GameEasing.easeInOutCubic(t) else 1f
            paint.color = if (cells[box] == 1) Color.WHITE else blue
            paint.alpha = 180
            c.drawRect(x - radius, y - radius, x + radius, y + radius, paint)
        }
        for (i in 1 until cells.size step 2) {
            val x = 20f + (i % n + .5f) * step
            val y = 135f + (i / n + .5f) * step
            val horizontal = i / n % 2 == 0
            val dx = if (horizontal) step else 0f
            val dy = if (horizontal) 0f else step
            paint.color = when {
                i == game.hint -> gold
                cells[i] == 1 -> Color.WHITE
                cells[i] == -1 -> blue
                else -> 0x55000000
            }
            paint.strokeWidth = if (cells[i] == 0 && i != game.hint) 4f else 10f
            c.drawLine(x - dx, y - dy, x + dx, y + dy, paint)
            if (i == game.board.last) {
                paint.color = gold
                c.drawCircle(x, y, 8f, paint)
            }
        }
        paint.color = 0xffc8def7.toInt()
        for (row in 0 until n step 2) for (col in 0 until n step 2) {
            c.drawCircle(20f + (col + .5f) * step, 135f + (row + .5f) * step, 8f, paint)
        }
    }

    private fun drawPieces(game: BoardGame, c: Canvas, t: Float) = with(game) {
        val w = 560f / rules.width
        val h = 560f / rules.height
        val r = minOf(w, h) * .38f
        val before = round.previous
        var flips = 0
        if (gameId == "reversi" && before != null) for (i in board.cells.indices) {
            if (before.cells[i] != 0 && before.cells[i] != board.cells[i]) flips++
        }
        var order = 0
        for (i in board.cells.indices) {
            val x = 20f + (i % rules.width + .5f) * w
            val y = 135f + (i / rules.width + .5f) * h
            paint.color = when {
                i == board.last || i == selected -> 0x55ffffff
                gameId == "checkers" && (i / 8 + i % 8) % 2 == 1 -> 0x77000000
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
            if (gameId == "checkers") {
                val moving = i == board.last && board.from >= 0
                val cx = if (moving) x + (board.from % 8 - i % 8) * w * (1 - t) else x
                val cy = if (moving) y + (board.from / 8 - i / 8) * h * (1 - t) - r * sin(t * 3.14159f) else y
                c.drawCircle(cx, cy, radius, paint)
                if (kotlin.math.abs(piece) == 2) {
                    paint.color = if (piece > 0) blue else gold
                    paint.textSize = r * 1.4f
                    c.drawText("♛", cx, cy + r * .48f, paint)
                }
            } else if (gameId == "reversi") {
                if (before != null && before.cells[i] == -piece) {
                    val phase = (t * flips - order++).coerceIn(0f, 1f)
                    if (phase < .5f) paint.color = if (piece > 0) blue else Color.WHITE
                    val half = r * kotlin.math.abs(2 * phase - 1)
                    c.drawOval(x-half, y-r, x+half, y+r, paint)
                } else c.drawCircle(x, y, radius, paint)
            } else if (gameId == "connect4") {
                val drop = if (i != board.last || t >= 1f) 0f else if (t < .8f) {
                    (y - 135f) * (1f - t * t / .64f)
                } else r * .35f * sin((t - .8f) * 15.708f)
                c.drawCircle(x, y - drop, radius, paint)
            }
        }
    }
}
