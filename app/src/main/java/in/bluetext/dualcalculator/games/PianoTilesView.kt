package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import `in`.bluetext.dualcalculator.games.core.*
import kotlin.math.pow

internal class PianoTilesView(private val ctx: GameContext) : View(ctx.activity) {
    private val songs = arrayOf(
        intArrayOf(64,64,65,67,67,65,64,62,60,60,62,64,64,62,62,
            64,64,65,67,67,65,64,62,60,60,62,64,62,60,60,
            62,62,64,60,62,64,65,64,60,62,64,65,64,62,60,62,55,
            64,64,65,67,67,65,64,62,60,60,62,64,62,60,60),
        intArrayOf(76,75,76,75,76,71,74,72,69,60,64,69,71,64,68,71,72,
            64,76,75,76,75,76,71,74,72,69,60,64,69,71,64,72,71,69),
        intArrayOf(60,60,67,67,69,69,67,65,65,64,64,62,62,60,
            67,67,65,65,64,64,62,67,67,65,65,64,64,62,
            60,60,67,67,69,69,67,65,65,64,64,62,62,60)
    )
    private val endless = songs[0] + songs[1] + songs[2]
    private val viewport = GameViewport(400f, 720f)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 19f }
    private val juice = ctx.juice as GameJuice
    private var notes = songs[0]
    private var index = 0
    private var top = 0f
    private var holding = false
    private var held = 0f
    private var combo = 0
    private var misses = 0
    private val digits = ArcadeDigits()
    private val loop = GameLoop(::tick)
    val session: StageSession = StageSession(ctx, "Tap the lowest tile. Hold gold tiles until they disappear. Two missed notes replay.",
        ::reset, { loop.pause(); holding = false }, { loop.start(); loop.resume() })

    private fun reset() {
        notes = songs.getOrNull(session.level.id - 1) ?: endless
        index = 0
        combo = 0
        misses = 0
        top = 250f
        holding = false
        juice.clear()
    }

    private fun lane(i: Int) = (notes[i % notes.size] + i * 3) and 3
    private fun long(i: Int) = i % 7 == 6 || notes !== endless && i == notes.lastIndex

    private fun tick(seconds: Float) {
        val dt = juice.update(seconds)
        if (holding) {
            held += dt
            if (held >= 0.45f) complete()
        } else {
            top += dt * (175f + minOf(160f, index * 1.6f))
            if (top > 720f) miss()
        }
        invalidate()
    }

    private fun miss() {
        holding = false
        combo = 0
        misses++
        juice.flash(Color.RED, 0.35f)
        ctx.haptics.error()
        top = 270f
        if (misses >= 3) session.finish(index, notes === endless && index >= 15)
    }

    private fun complete() {
        holding = false
        index++
        combo++
        if (combo == 20) session.event("keys_combo")
        top -= 140f
        if (notes !== endless && index == notes.size) {
            session.event("keys_song")
            if (misses == 0) session.event("keys_clean")
            session.finish(index, true, 3 - misses)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (loop.isPaused || !loop.isRunning) return true
        val x = viewport.screenToLogicalX(event.x)
        val y = viewport.screenToLogicalY(event.y)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> when {
                y < 64f && x > 310f -> session.pauseCard()
                (x / 100).toInt() != lane(index) || y < top || y > top + 128f -> miss()
                else -> {
                    holding = long(index)
                    held = 0f
                    ctx.audio.playNote(440.0 * 2.0.pow((notes[index % notes.size] - 69) / 12.0), if (holding) 0.52 else 0.23)
                    ctx.haptics.light()
                    juice.flash(Color.CYAN, 0.09f)
                    if (!holding) complete()
                }
            }
            MotionEvent.ACTION_MOVE -> if (holding && (x / 100).toInt() != lane(index)) miss()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (holding) miss()
        }
        return true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = viewport.updateSize(w, h)

    override fun onDraw(canvas: Canvas) {
        viewport.beginFrame(canvas, 0xFF0F172A.toInt(), 0xFF334155.toInt())
        for (offset in 0..6) {
            val i = index + offset
            if (notes !== endless && i >= notes.size) break
            val x = lane(i) * 100f + 4f
            val y = top - offset * 140f
            paint.color = if (long(i)) 0xFFFBBF24.toInt() else if (offset == 0) Color.CYAN else Color.BLACK
            canvas.drawRoundRect(x, y, x + 92f, y + 128f, 10f, 10f, paint)
            if (long(i)) {
                paint.color = Color.BLACK
                canvas.drawText("HOLD", x + 18f, y + 65f, paint)
                if (holding && offset == 0) canvas.drawRect(x, y, x + 92f * held / 0.45f, y + 10f, paint)
            }
        }
        paint.color = 0xFF0F172A.toInt()
        canvas.drawRect(0f, 0f, 400f, 56f, paint)
        paint.color = Color.WHITE
        paint.textSize = 15f
        canvas.drawText("Notes", 8f, 34f, paint)
        digits.draw(canvas, index, 54f, 34f, paint)
        canvas.drawText("Combo", 108f, 34f, paint)
        digits.draw(canvas, combo, 162f, 34f, paint)
        canvas.drawText("Misses", 220f, 34f, paint)
        digits.draw(canvas, misses, 275f, 34f, paint)
        paint.textSize = 19f
        canvas.drawText("Pause", 330f, 34f, paint)
        juice.draw(canvas, 400f, 720f)
        viewport.endFrame(canvas)
    }
}
