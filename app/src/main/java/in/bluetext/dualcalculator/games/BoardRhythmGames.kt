package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import `in`.bluetext.dualcalculator.games.core.PausableGame
import kotlin.math.abs
import kotlin.random.Random

internal class GomokuView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val n = 15
    private val board = Array(n) { IntArray(n) }
    private var winner = 0; private var lastR = -1; private var lastC = -1; private var wins = 0

    private fun checkFive(r: Int, c: Int, who: Int): Boolean {
        for ((dr, dc) in arrayOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)) {
            var cnt = 1; var rr = r + dr; var cc = c + dc
            while (rr in 0 until n && cc in 0 until n && board[rr][cc] == who) { cnt++; rr += dr; cc += dc }
            rr = r - dr; cc = c - dc
            while (rr in 0 until n && cc in 0 until n && board[rr][cc] == who) { cnt++; rr -= dr; cc -= dc }
            if (cnt >= 5) return true
        }
        return false
    }

    private fun aiMove() {
        val empties = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until n) for (c in 0 until n) if (board[r][c] == 0) empties.add(r to c)
        if (empties.isEmpty()) return
        val pick = empties.minByOrNull { (r, c) -> abs(r - lastR) + abs(c - lastC) + Random.nextInt(3) } ?: empties.random()
        board[pick.first][pick.second] = 2; lastR = pick.first; lastC = pick.second
        if (checkFive(pick.first, pick.second, 2)) winner = 2
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        if (winner != 0) { for (r in 0 until n) board[r].fill(0); winner = 0; lastR = -1; lastC = -1; invalidate(); return true }
        val w = width.toFloat(); val h = height.toFloat()
        val boardSize = minOf(w, h - 160f) - 24f; val cell = boardSize / n
        val ox = (w - boardSize) / 2f; val oy = (h - boardSize) / 2f + 20f
        val c = ((e.x - ox) / cell).toInt(); val r = ((e.y - oy) / cell).toInt()
        if (r in 0 until n && c in 0 until n && board[r][c] == 0) {
            board[r][c] = 1; lastR = r; lastC = c
            if (checkFive(r, c, 1)) { winner = 1; wins++; onScore(gameKey, wins) } else aiMove()
            invalidate()
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        c.drawColor(0xFF090E1A.toInt())
        val boardSize = minOf(w, h - 160f) - 24f; val cell = boardSize / n
        val ox = (w - boardSize) / 2f; val oy = (h - boardSize) / 2f + 20f
        p.color = 0xFFD9A96A.toInt()
        c.drawRoundRect(RectF(ox - 12f, oy - 12f, ox + boardSize + 12f, oy + boardSize + 12f), 14f, 14f, p)
        p.color = 0xFF5C4020.toInt(); p.strokeWidth = 2f
        for (i in 0 until n) {
            val x = ox + i * cell + cell / 2f; val y = oy + i * cell + cell / 2f
            c.drawLine(ox + cell / 2f, y, ox + boardSize - cell / 2f, y, p)
            c.drawLine(x, oy + cell / 2f, x, oy + boardSize - cell / 2f, p)
        }
        for (r in 0 until n) for (cc in 0 until n) {
            val v = board[r][cc]; if (v == 0) continue
            val cx = ox + cc * cell + cell / 2f; val cy = oy + r * cell + cell / 2f
            p.color = if (v == 1) 0xFF111827.toInt() else Color.WHITE
            c.drawCircle(cx, cy, cell * 0.42f, p)
            if (r == lastR && cc == lastC) { p.color = 0xFFEF4444.toInt(); c.drawCircle(cx, cy, cell * 0.14f, p) }
        }
        p.color = Color.WHITE; p.textSize = 40f; p.textAlign = Paint.Align.CENTER
        val msg = when (winner) { 1 -> "YOU WIN! Tap to replay"; 2 -> "AI WINS! Tap to replay"; else -> "Five in a Row  •  Wins: $wins" }
        c.drawText(msg, w / 2f, 76f, p)
    }
}

internal class PianoTilesView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : View(ctx), PausableGame {
    private var paused = false
    override fun pauseGame() { paused = true }
    override fun resumeGame() { paused = false; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private data class Tile(val lane: Int, var y: Float, var hit: Boolean = false)
    private val tiles = mutableListOf<Tile>()
    private var score = 0; private var alive = true; private var speed = 10f; private val tileH = 220f

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        if (!alive) { tiles.clear(); score = 0; speed = 10f; alive = true; invalidate(); return true }
        val lane = (e.x / (width / 4f)).toInt().coerceIn(0, 3)
        val target = tiles.firstOrNull { !it.hit && it.lane == lane && e.y in it.y..(it.y + tileH + 40f) }
        if (target != null) { target.hit = true; score++; speed = 10f + (score / 10f); playSoundEffect(SoundEffectConstants.CLICK) }
        else { alive = false; onScore(gameKey, score) }
        return true
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        c.drawColor(0xFF0F172A.toInt()); val lw = w / 4f
        p.color = 0xFF1E293B.toInt(); p.strokeWidth = 3f
        for (i in 1..3) c.drawLine(lw * i, 0f, lw * i, h, p)
        if (alive) {
            if (tiles.isEmpty() || tiles.last().y > 0f) tiles.add(Tile(Random.nextInt(4), -tileH))
            val it = tiles.iterator()
            while (it.hasNext()) {
                val t = it.next(); t.y += speed
                if (!t.hit && t.y > h) { alive = false; onScore(gameKey, score) }
                if (t.y > h + tileH) it.remove()
            }
        }
        for (t in tiles) { p.color = if (t.hit) 0xFF334155.toInt() else 0xFF000000.toInt(); c.drawRect(t.lane * lw + 4f, t.y, (t.lane + 1) * lw - 4f, t.y + tileH, p) }
        drawClassicHud(c, p, w, h, score, alive)
        if (alive && !paused) postInvalidateOnAnimation()
    }
}

internal class WaterSortView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val palette = intArrayOf(0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFF22C55E.toInt(), 0xFFFBBF24.toInt())
    private val tubes = mutableListOf<MutableList<Int>>()
    private var selected = -1; private var level = 1; private var moves = 0; private var won = false

    init { setupLevel() }

    private fun setupLevel() {
        tubes.clear(); selected = -1; moves = 0; won = false
        val colorCount = (2 + (level / 2)).coerceIn(3, 4)
        val pool = mutableListOf<Int>()
        for (c in 0 until colorCount) repeat(4) { pool.add(palette[c]) }
        pool.shuffle()
        for (t in 0 until colorCount) tubes.add(pool.subList(t * 4, t * 4 + 4).toMutableList())
        tubes.add(mutableListOf()); tubes.add(mutableListOf()); invalidate()
    }

    private fun checkWin() = tubes.all { it.isEmpty() || (it.size == 4 && it.all { col -> col == it[0] }) }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        if (won) { level++; setupLevel(); return true }
        val w = width.toFloat(); val count = tubes.size; val gap = 24f
        val tw = ((w - gap * (count + 1)) / count).coerceAtMost(130f)
        val startX = (w - (count * tw + (count - 1) * gap)) / 2f
        val idx = ((e.x - startX) / (tw + gap)).toInt()
        if (idx !in tubes.indices) { selected = -1; invalidate(); return true }
        if (selected == -1) { if (tubes[idx].isNotEmpty()) selected = idx }
        else if (selected == idx) selected = -1
        else {
            val src = tubes[selected]; val dst = tubes[idx]
            if (src.isNotEmpty() && dst.size < 4 && (dst.isEmpty() || dst.last() == src.last())) {
                val color = src.last()
                while (src.isNotEmpty() && src.last() == color && dst.size < 4) dst.add(src.removeAt(src.size - 1))
                moves++; playSoundEffect(SoundEffectConstants.CLICK)
                if (checkWin()) { won = true; onScore(gameKey, (level * 20).coerceAtLeast(10)) }
            }
            selected = -1
        }
        invalidate(); return true
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        c.drawColor(0xFF090E1A.toInt())
        val count = tubes.size; val gap = 24f
        val tw = ((w - gap * (count + 1)) / count).coerceAtMost(130f)
        val th = 380f; val segH = (th - 20f) / 4f
        val startX = (w - (count * tw + (count - 1) * gap)) / 2f; val baseY = h * 0.62f
        for (i in tubes.indices) {
            val x = startX + i * (tw + gap); val lift = if (i == selected) -36f else 0f; val top = baseY - th + lift
            p.color = 0xFF1E293B.toInt(); c.drawRoundRect(RectF(x, top, x + tw, baseY + lift), 24f, 24f, p)
            tubes[i].forEachIndexed { j, col -> p.color = col; val sy = baseY + lift - 10f - (j + 1) * segH; c.drawRoundRect(RectF(x + 8f, sy + 2f, x + tw - 8f, sy + segH - 2f), 10f, 10f, p) }
            p.style = Paint.Style.STROKE; p.strokeWidth = if (i == selected) 6f else 3f
            p.color = if (i == selected) 0xFF80D5CB.toInt() else 0xFF64748B.toInt()
            c.drawRoundRect(RectF(x, top, x + tw, baseY + lift), 24f, 24f, p); p.style = Paint.Style.FILL
        }
        p.color = Color.WHITE; p.textSize = 42f; p.textAlign = Paint.Align.CENTER
        c.drawText(if (won) "SOLVED! Tap for Level ${level + 1}" else "WATER SORT  •  LVL $level  •  Moves: $moves", w / 2f, 84f, p)
    }
}
