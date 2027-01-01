package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import `in`.bluetext.dualcalculator.games.core.GameContext

internal class BubbleCascade(private val ctx: GameContext) {
    private val x = FloatArray(126)
    private val y = FloatArray(126)
    private val colors = IntArray(126)
    private var count = 0
    private var pops = 0
    private var played = 0
    private var time = 0f
    val busy get() = count > 0
    val playedCount get() = played
    var outcome = 0

    fun reset() {
        count = 0
        pops = 0
        played = 0
        time = 0f
        outcome = 0
    }

    fun add(cx: Float, cy: Float, color: Int, falling: Boolean) {
        x[count] = cx
        y[count] = cy
        colors[count++] = color
        if (!falling) pops++
    }

    fun tick(dt: Float) {
        time += dt
        val interval = minOf(0.055f, 0.8f / pops.coerceAtLeast(1))
        while (played < pops && time >= played * interval) {
            ctx.audio.playSfx("bubble", played++)
        }
        if (played == pops && time > pops * interval + if (count > pops) 0.65f else 0.08f) {
            count = 0
            pops = 0
            played = 0
            time = 0f
        }
    }

    fun draw(board: BubblePopView.BubbleCanvasView, canvas: Canvas) {
        for (i in played until count) {
            val fall = if (i >= pops && played == pops) (time - minOf(0.8f, pops * 0.055f)).coerceAtLeast(0f) else 0f
            board.drawBubble(canvas, x[i], y[i] + 1300f * fall * fall, 17f, colors[i])
        }
    }
}
