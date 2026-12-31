package `in`.bluetext.dualcalculator.games.ui

import android.graphics.*
import `in`.bluetext.dualcalculator.GameEngine
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

/** Logical artboard: center (0,0), 320 × 200, pad beyond the hero for wide feature cards. */
internal class CoverBrush(val c: Canvas, val accent: Int) {
    val dark = 0xff10162e.toInt()
    val white = 0xfff6f9ff.toInt()
    val blue = 0xff5597ff.toInt()
    val pink = 0xffff579b.toInt()
    val gold = T.Amber
    val ice = T.Cyan
    val mint = T.Emerald
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = T.black
        textAlign = Paint.Align.CENTER
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun dot(x: Float,y: Float,r: Float,color: Int) {
        p.color = color
        c.drawCircle(x,y,r,p)
    }
    fun line(x: Float,y: Float,u: Float,v: Float,w: Float,color: Int) {
        p.color = color; p.strokeWidth = w
        c.drawLine(x,y,u,v,p)
    }
    fun arc(x: Float,y: Float,r: Float,start: Float,sweep: Float,w: Float,color: Int) {
        p.color = color; p.strokeWidth = w; p.style = Paint.Style.STROKE
        c.drawArc(x-r,y-r,x+r,y+r,start,sweep,false,p)
        p.style = Paint.Style.FILL
    }
    fun halo(x: Float,y: Float,r: Float,color: Int) {
        p.color = Color.WHITE
        p.shader = RadialGradient(x,y,r,T.tint(color,136),T.tint(color,0),Shader.TileMode.CLAMP)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        c.drawCircle(x,y,r,p)
        p.xfermode = null
        p.shader = null
    }
    fun orb(x: Float,y: Float,r: Float,color: Int) {
        p.color = Color.WHITE
        p.setShadowLayer(r*.36f,2f,r*.19f,0xa0000718.toInt())
        p.shader = RadialGradient(x-r*.42f,y-r*.48f,r*1.6f,
            intArrayOf(T.mix(color,white,.58f),color,T.mix(color,dark,.74f)),null,Shader.TileMode.CLAMP)
        c.drawCircle(x,y,r,p)
        p.clearShadowLayer(); p.shader = null; p.color = 0x9cffffff.toInt()
        c.drawOval(x-r*.61f,y-r*.68f,x+r*.04f,y-r*.39f,p)
    }
    fun face(x: Float,y: Float,w: Float,h: Float,color: Int,r: Float = 9f) {
        val l = x - w/2; val t = y - h/2
        p.color = T.mix(color,dark,.64f)
        p.setShadowLayer(10f,2f,6f,0x98000718.toInt())
        c.drawRoundRect(l,t+4,l+w,t+h+4,r,r,p)
        p.clearShadowLayer()
        p.color = white
        p.shader = LinearGradient(l,t,l+w*.42f,t+h,T.mix(color,white,.34f),color,Shader.TileMode.CLAMP)
        c.drawRoundRect(l,t,l+w,t+h,r,r,p)
        p.shader = null
        line(l+r,t+2,l+w-r,t+2,1.7f,0x8affffff.toInt())
    }
    fun mark(value: String,x: Float,y: Float,size: Float,color: Int) {
        p.textSize = size
        p.color = color
        c.drawText(value,x,y-(p.ascent()+p.descent())*.5f,p)
    }
    fun poly(color: Int,vararg points: Float) {
        val path = Path()
        path.moveTo(points[0],points[1])
        for (i in 2 until points.size step 2) path.lineTo(points[i],points[i+1])
        path.close(); p.color = color
        c.drawPath(path,p)
    }
    fun motif(engine: GameEngine) {
        when (engine) {
            GameEngine.GOMOKU, GameEngine.TTT, GameEngine.CHECKERS, GameEngine.REVERSI,
            GameEngine.DOTSBOXES, GameEngine.CONNECT4 -> boardMotif(engine)
            GameEngine.MERGE2048, GameEngine.LIGHTSOUT, GameEngine.WOODBLOCK, GameEngine.MINESWEEPER,
            GameEngine.FALLING, GameEngine.MEMORY, GameEngine.SUDOKU, GameEngine.WATERSORT -> puzzleMotif(engine)
            GameEngine.WORDGUESS, GameEngine.HANGMAN, GameEngine.TRIVIA, GameEngine.SCRAMBLE,
            GameEngine.BLACKJACK -> loungeMotif(engine)
            else -> arcadeMotif(engine)
        }
    }
}
