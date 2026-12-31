package `in`.bluetext.dualcalculator.games.ui

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal class ConsoleSky(ctx: Context, accent: Int) : View(ctx) {
    private val base = Paint()
    private val light = Paint()
    private var started = 0L
    private var from = accent
    private var to = accent

    fun focus(accent: Int) {
        if (accent == to) return
        from = to
        to = accent
        started = SystemClock.uptimeMillis()
        invalidate()
    }
    override fun onSizeChanged(w: Int,h: Int,ow: Int,oh: Int) {
        base.shader = LinearGradient(0f,0f,0f,h.coerceAtLeast(1).toFloat(),T.Deep,T.Night,Shader.TileMode.CLAMP)
        light.shader = RadialGradient(w*.24f,h*.16f,w.coerceAtLeast(1)*.95f,0x48ffffff,0,Shader.TileMode.CLAMP)
    }
    override fun onDraw(canvas: Canvas) {
        val t = ((SystemClock.uptimeMillis() - started)/320f).coerceIn(0f,1f)
        val mix = T.mix(from,to,T.settle.getInterpolation(t))
        canvas.drawPaint(base)
        canvas.saveLayerAlpha(0f,0f,width.toFloat(),height.toFloat(),112)
        canvas.drawPaint(light)
        canvas.drawColor(mix,PorterDuff.Mode.SRC_IN)
        canvas.restore()
        if (t < 1f) postInvalidateOnAnimation()
    }
}

internal class RankMeter(ctx: Context, private val level: Int, private val progress: Int) : View(ctx) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = ctx.dp(6).toFloat()
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val label = level.toString()
    private val digits = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = T.black
        textAlign = Paint.Align.CENTER
        textSize = ctx.dp(28).toFloat()
        color = T.Ink
    }
    init { contentDescription = "Level $level, $progress of 100 XP" }
    override fun onDraw(c: Canvas) {
        val s = minOf(width,height)*.5f
        stroke.color = T.Glass
        c.drawCircle(s,s,s*.83f,stroke)
        stroke.color = T.Cyan
        c.drawArc(s*.17f,s*.17f,s*1.83f,s*1.83f,-90f,progress*3.6f,false,stroke)
        c.drawText(label,s,s-(digits.ascent()+digits.descent())*.5f,digits)
    }
}

internal class Meter(ctx: Context, private val fraction: Float, private val color: Int) : View(ctx) {
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
        val h = height.toFloat()
        pen.color = T.Border
        c.drawRoundRect(0f,0f,width.toFloat(),h,h/2,h/2,pen)
        pen.color = color
        c.drawRoundRect(0f,0f,width*fraction.coerceIn(0f,1f),h,h/2,h/2,pen)
    }
}
