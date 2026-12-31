package `in`.bluetext.dualcalculator.games

import android.graphics.*
import `in`.bluetext.dualcalculator.games.core.*
import `in`.bluetext.dualcalculator.games.ui.GameTheme as T

internal class TicTacArt : BoardArtist {
    private val xColor = 0xff46e5ff.toInt()
    private val oColor = 0xffff749d.toInt()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val additive = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private val rim = LinearGradient(0f,0f,0f,160f,0x5dffffff,0x0affffff,Shader.TileMode.CLAMP)
    private val depth = RadialGradient(0f,0f,104f,0x10000000,0x9c010917.toInt(),Shader.TileMode.CLAMP)
    private val haloX = RadialGradient(0f,0f,93f,T.tint(xColor,92),0,Shader.TileMode.CLAMP)
    private val haloO = RadialGradient(0f,0f,93f,T.tint(oColor,92),0,Shader.TileMode.CLAMP)
    private val upper = RadialGradient(80f,132f,380f,T.tint(xColor,42),0,Shader.TileMode.CLAMP)
    private val lower = RadialGradient(520f,699f,340f,T.tint(oColor,42),0,Shader.TileMode.CLAMP)

    override fun onMove(game: BoardGame, juice: GameJuice) {
        super.onMove(game,juice)
        val last = game.board.last
        val n = game.rules.width
        val s = 560f / n
        val cross = game.board.cells[last] == 1
        juice.burst(20 + (last%n+.5f)*s,135 + (last/n+.5f)*s,if (cross) xColor else oColor,9)
        game.ctx.audio.playNote(if (cross) 523.25 else 659.25,.16)
    }

    override fun background(game: BoardGame,c: Canvas,phase: Float) {
        ink.style = Paint.Style.FILL
        ink.color = Color.WHITE
        ink.shader = upper
        c.drawCircle(80f,132f,380f,ink)
        ink.shader = lower
        c.drawCircle(520f,699f,340f,ink)
        ink.shader = null
    }

    override fun draw(game: BoardGame, c: Canvas, phase: Float): Boolean {
        val n = game.rules.width
        val side = 560f/n
        for (i in game.board.cells.indices) {
            val piece = game.board.cells[i]
            val last = i == game.board.last
            c.save()
            c.translate(20f+(i%n+.5f)*side,135f+(i/n+.5f)*side)
            c.scale(side/180f,side/180f)
            ink.style = Paint.Style.FILL
            ink.shader = depth
            ink.color = Color.WHITE
            c.drawRoundRect(-85f,-85f,85f,85f,16f,16f,ink)
            ink.style = Paint.Style.STROKE
            ink.shader = rim
            ink.strokeWidth = 1.6f
            c.drawRoundRect(-85f,-85f,85f,85f,16f,16f,ink)
            ink.shader = null
            if (i == game.hint) {
                ink.strokeWidth = 5f
                ink.color = T.Amber
                c.drawCircle(0f,0f,14f,ink)
            }
            if (piece != 0) {
                val color = if (piece == 1) xColor else oColor
                if (last) {
                    ink.color = T.tint(color,160)
                    c.drawRoundRect(-84f,-84f,84f,84f,16f,16f,ink)
                }
                ink.style = Paint.Style.FILL
                ink.shader = if (piece == 1) haloX else haloO
                ink.color = Color.WHITE
                c.drawCircle(0f,0f,86f,ink)
                ink.shader = null
                ink.style = Paint.Style.STROKE
                val t = if (last) phase else 1f
                val scale = .87f + .13f * GameEasing.easeOutBack(t)
                c.scale(scale,scale)
                c.translate(0f,6f)
                mark(c,piece,t,18f,0x9001050f.toInt())
                c.translate(0f,-6f)
                ink.xfermode = additive
                mark(c,piece,t,30f,T.tint(color,35))
                mark(c,piece,t,20f,T.tint(color,66))
                ink.xfermode = null
                mark(c,piece,t,13f,color)
                c.translate(-1f,-2f)
                mark(c,piece,t,3.5f,T.Ink)
            }
            c.restore()
        }
        ink.style = Paint.Style.FILL
        return true
    }

    private fun mark(c: Canvas,piece: Int,t: Float,stroke: Float,color: Int) {
        ink.color = color
        ink.strokeWidth = stroke
        if (piece < 0) c.drawArc(-48f,-48f,48f,48f,-90f,360f*t,false,ink)
        else {
            val end = -43f+86f*minOf(1f,t*2)
            c.drawLine(-43f,-43f,end,end,ink)
            if (t>.5f) {
                val other = -43f+86f*(t*2-1)
                c.drawLine(-43f,43f,other,-other,ink)
            }
        }
    }

    override fun finish(game: BoardGame,c: Canvas,elapsed: Long) {
        val line = (game.rules as LineRules).winningLine(game.board) ?: return
        val n = game.rules.width
        val side = 560f/n
        val x = 20f+(line.first()%n+.5f)*side
        val y = 135f+(line.first()/n+.5f)*side
        val t = T.settle.getInterpolation(((elapsed-game.duration)/360f).coerceIn(0f,1f))
        val right = x+(line.last()%n-line.first()%n)*side*t
        val bottom = y+(line.last()/n-line.first()/n)*side*t
        ink.color = T.tint(T.Amber,112); ink.strokeWidth = 22f
        c.drawLine(x,y,right,bottom,ink)
        ink.color = T.Amber; ink.strokeWidth = 9f
        c.drawLine(x,y,right,bottom,ink)
        ink.color = T.Ink; ink.strokeWidth = 3f
        c.drawLine(x,y,right,bottom,ink)
    }
}
