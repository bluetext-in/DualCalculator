package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Color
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
    private val art = PianoArt((ctx.progression as ProgressionService).selectedSkin("keys"))
    private val juice = ctx.juice as GameJuice
    private var notes = songs[0]
    private var index = 0
    private var top = 0f
    private var previous = 0f
    private var holding = false
    private var held = 0f
    private var combo = 0
    private var misses = 0
    private var guard = false
    private var perfects = 0
    private val loop = GameLoop(::tick)
    val session: StageSession = StageSession(ctx, "Tap the lowest tile. Hold gold tiles until they disappear. Two missed notes replay.",
        ::reset, { loop.pause(); holding = false }, { loop.start(); loop.resume() })

    init {
        session.saveRound = {
            org.json.JSONObject().put("index",index).put("combo",combo).put("misses",misses)
                .put("top",top.toDouble()).put("guard",guard).put("perfect",perfects).toString()
        }
        session.loadRound = { raw ->
            reset()
            val state = org.json.JSONObject(raw)
            index = state.getInt("index")
            combo = state.getInt("combo")
            misses = state.getInt("misses")
            top = state.getDouble("top").toFloat()
            previous = top
            guard = state.getBoolean("guard")
            perfects = state.getInt("perfect")
        }
    }

    private fun reset() {
        notes = songs.getOrNull(session.level.id - 1) ?: endless
        index = 0
        combo = 0
        misses = 0
        top = 250f
        previous = top
        perfects = 0
        guard = false
        holding = false
        juice.clear()
        art.reset()
    }

    private fun lane(i: Int) = (notes[i % notes.size] + i * 3) and 3
    private fun long(i: Int) = i % 7 == 6 || notes !== endless && i == notes.lastIndex

    private fun tick(seconds: Float) {
        val dt = juice.update(seconds)
        previous = top
        art.advance(dt)
        if (holding) {
            held += dt
            if (held >= 0.45f) complete()
        } else {
            top += dt * (175f + 35f * minOf(2,index / 16))
            if (top > 720f) miss()
        }
        invalidate()
    }

    private fun miss() {
        holding = false
        combo = 0
        if (guard) guard = false else misses++
        ctx.audio.playSfx("hit")
        juice.flash(Color.RED, 0.16f)
        ctx.haptics.error()
        top = 270f
        previous = top
        if (misses >= 3) session.finish(index, notes === endless && index >= 15)
    }

    private fun complete() {
        holding = false
        val x = lane(index) * 100f + 50f
        art.strike(x,top)
        juice.burst(x,top + 68f,if (long(index)) 0xffffd38a.toInt() else art.accent,10)
        index++
        combo++
        if (combo % 10 == 0) {
            guard = true
            ctx.audio.playSfx("combo",combo/10)
        }
        if (combo == 20) session.event("keys_combo")
        top -= 140f
        previous = top
        if (notes !== endless && index == notes.size) {
            session.event("keys_song")
            if (misses == 0) session.event("keys_clean")
            session.finish(index + perfects, true, 3 - misses)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (loop.isPaused || !loop.isRunning) return true
        val x = 400f * event.x / width
        val y = 720f * event.y / height
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> when {
                y < 62f -> return true
                (x / 100).toInt() != lane(index) || y < top || y > top + 128f -> miss()
                else -> {
                    holding = long(index)
                    if (y in (top+43f)..(top+85f)) {
                        perfects += 1 + minOf(combo/10,2)
                        juice.popup("Perfect",x.coerceIn(94f,306f),(top+48f).coerceIn(180f,685f),0xffffd38a.toInt())
                    }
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
        canvas.save()
        canvas.scale(viewport.viewWidth / 400f,viewport.viewHeight / 720f)
        art.lanes(canvas,minOf(2,index / 16))
        val y0 = previous + (top - previous) * loop.interpolation
        for (offset in 0..6) {
            val i = index + offset
            if (notes !== endless && i >= notes.size) break
            val y = y0 - offset * 140f
            if (y < -130f) break
            art.tile(canvas,lane(i)*100f+50f,y,long(i),offset==0,if (holding && offset==0) held/.45f else 0f)
        }
        art.hud(canvas,index,combo,misses,guard)
        juice.draw(canvas, 400f, 720f)
        canvas.restore()
    }
}
