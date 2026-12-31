package `in`.bluetext.dualcalculator.games

import android.graphics.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T
import kotlin.math.sin

internal class PianoArt(skin: String) {
    val accent = when (skin) { "keys_jade" -> T.Emerald; "keys_rose" -> T.Magenta; else -> T.Cyan }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = T.bold
        textAlign = Paint.Align.CENTER
        strokeCap = Paint.Cap.ROUND
    }
    private val digits = ArcadeDigits()
    private val skies = arrayOf(0xff152f53.toInt(),0xff384071.toInt(),0xff501749.toInt()).map {
        LinearGradient(0f,70f,0f,720f,intArrayOf(T.Night,it,T.Deep),null,Shader.TileMode.CLAMP)
    }.toTypedArray()
    private val materials = intArrayOf(0xff232e49.toInt(),accent,T.Amber).map {
        LinearGradient(-39f,0f,24f,124f,
            intArrayOf(T.mix(it,T.Ink,.45f),it,T.mix(it,T.Night,.22f)),null,Shader.TileMode.CLAMP)
    }.toTypedArray()
    private val reflection = LinearGradient(0f,126f,0f,210f,T.tint(accent,67),0,Shader.TileMode.CLAMP)
    private val bloom = RadialGradient(0f,64f,120f,T.tint(accent,136),0,Shader.TileMode.CLAMP)
    private val symbols = FloatArray(75) { i -> ((i*79+37)%293)/293f }
    private val tracks = arrayOf("I","II","III")
    private var seconds = 0f
    private var ring = 0f
    private var hitX = 0f
    private var hitY = 0f
    fun reset() { seconds = 0f; ring = 0f }
    fun strike(x: Float,y: Float) { hitX = x; hitY = y; ring = 1f }
    fun advance(dt: Float) { seconds += dt; ring = (ring-dt*4f).coerceAtLeast(0f) }

    fun lanes(c: Canvas,tier: Int) {
        ink.shader = skies[tier]
        ink.color = Color.WHITE
        c.drawRect(0f,0f,400f,720f,ink)
        ink.shader = null
        for (i in 0..3) {
            ink.color = if (i%2 == 0) 0x10000000 else 0x08ffffff
            c.drawRect(i*100f,62f,i*100f+100f,720f,ink)
            ink.color = T.Border; ink.strokeWidth = 1f
            c.drawLine(i*100f,62f,i*100f,720f,ink)
        }
        for (i in 0..24) {
            val r = 2f + symbols[i*3+2]*4f
            val x = symbols[i*3]*400f + sin(seconds*.7f+i)*6f
            val y = (symbols[i*3+1]*794f + seconds*(18f+i%3*17f))%794f-32f
            ink.color = T.tint(accent,20+i%3*10)
            ink.strokeWidth = r*.38f
            c.drawOval(x-r,y-r*.72f,x+r,y+r*.72f,ink)
            c.drawLine(x+r,y,x+r,y-r*3.8f,ink)
            c.drawLine(x+r,y-r*3.8f,x+r*2.5f,y-r*3f,ink)
        }
        if (ring > 0) {
            ink.color = T.tint(accent,(125*ring).toInt())
            c.drawRoundRect(hitX-45,hitY+12,hitX+45,hitY+120,12f,12f,ink)
            ink.style = Paint.Style.STROKE; ink.strokeWidth = 3f*ring
            c.drawCircle(hitX,hitY+64,45f+56f*(1-ring),ink)
            ink.style = Paint.Style.FILL
        }
    }

    fun tile(c: Canvas,x: Float,y: Float,hold: Boolean,active: Boolean,pressed: Float) {
        c.save();c.translate(x,y)
        if (active) {
            ink.color = Color.WHITE
            ink.shader = bloom
            c.drawCircle(0f,64f,120f,ink)
            ink.shader = reflection
            c.drawRoundRect(-43f,134f,43f,210f,10f,10f,ink)
            ink.shader = null
        }
        val depth = if (pressed>0) 5f else 0f
        ink.color = 0xa6000612.toInt()
        c.drawRoundRect(-43f,7f,45f,133f,13f,13f,ink)
        c.translate(0f,depth)
        ink.color = Color.WHITE
        ink.shader = materials[if (hold) 2 else if (active) 1 else 0]
        c.drawRoundRect(-45f,0f,45f,126f-depth,12f,12f,ink)
        ink.shader = null
        ink.color = 0x4affffff;ink.strokeWidth = 2f
        c.drawLine(-35f,3f,35f,3f,ink)
        c.drawRoundRect(-41f,6f,41f,22f,7f,7f,ink)
        ink.color = if (active || hold) T.Night else T.Muted
        ink.textSize = 13f
        if (hold) {
            c.drawText("HOLD",0f,68f,ink)
            c.drawRoundRect(-38f,112f,-38f+76f*pressed,117f,2f,2f,ink)
        } else if (active) {
            ink.style = Paint.Style.STROKE
            c.drawCircle(0f,64f,16f,ink)
            ink.style = Paint.Style.FILL
            c.drawCircle(0f,64f,6f,ink)
        } else c.drawLine(-9f,104f,9f,104f,ink)
        c.restore()
    }

    fun hud(c: Canvas,index: Int,combo: Int,misses: Int,guard: Boolean) {
        ink.color = T.Deep
        c.drawRect(0f,0f,400f,62f,ink)
        ink.textSize = 11f;ink.color = T.Muted
        c.drawText("NOTES",50f,20f,ink);c.drawText("CHAIN",150f,20f,ink)
        c.drawText("MISSES",250f,20f,ink);c.drawText(if (guard) "SHIELD" else "TEMPO",350f,20f,ink)
        ink.textSize = 22f;ink.color = T.Ink
        digits.draw(c,index,50f,48f,ink);digits.draw(c,misses,250f,48f,ink)
        ink.color = accent
        digits.draw(c,combo,150f,48f,ink)
        c.drawText(tracks[minOf(2,index/16)],350f,48f,ink)
    }
}
