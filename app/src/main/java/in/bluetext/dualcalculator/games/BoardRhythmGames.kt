package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import `in`.bluetext.dualcalculator.games.core.*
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

internal class WaterSortView(private val ctx: GameContext) : View(ctx.activity) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val palette = intArrayOf(0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFF22C55E.toInt(), 0xFFFBBF24.toInt(),
        0xFFAB47BC.toInt(), 0xFF80DEEA.toInt(), 0xFFFF8A65.toInt())
    private val tubes = mutableListOf<MutableList<Int>>()
    private val puzzle = WaterPuzzle(tubes)
    private val viewport = GameViewport(1080f, 1440f)
    private var selected = -1
    private var extra = false
    private var arc = 0f
    private var from = 0
    private var dest = 0
    private var hud = ""
    private val loop = GameLoop(::animate)
    val session: StageSession = StageSession(ctx, "Pour matching colors. Three undos and one optional extra tube.",
        ::setupLevel, loop::pause, loop::resume)

    private fun setupLevel() {
        loop.stop()
        puzzle.generate(session.level.id, palette)
        selected = -1; extra = false; arc = 0f
        refresh()
    }

    private fun refresh() {
        hud = "Undo ${puzzle.undos}     Moves ${puzzle.moves}     ${if (extra) "Added" else "+ Tube 20¢"}     Pause"
        invalidate()
    }

    private fun animate(dt: Float) {
        arc = (arc - 2.8f * dt).coerceAtLeast(0f)
        invalidate()
        if (arc == 0f) {
            loop.stop()
            if (checkWin()) session.finish(puzzle.moves, true)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = viewport.updateSize(w, h)

    private fun checkWin() = tubes.all { it.isEmpty() || (it.size == 4 && it.all { col -> col == it[0] }) }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        if (arc > 0f || tubes.isEmpty()) return true
        val x = viewport.screenToLogicalX(e.x)
        val y = viewport.screenToLogicalY(e.y)
        if (y in 0f..170f) {
            when {
                x > 850 -> session.pauseCard()
                x < 260 -> { puzzle.undo(); selected = -1 }
                x > 510 && !extra -> {
                    if ((ctx.progression as ProgressionService).spendCoins(20, "water_tube")) {
                        tubes.add(mutableListOf()); extra = true
                    } else if (ctx.ads.isRewardedReady()) {
                        ctx.ads.showRewarded("water_tube", { tubes.add(mutableListOf()); extra = true; refresh() })
                    } else android.widget.Toast.makeText(context, "Need 20 coins", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            refresh()
            return true
        }
        if (y !in 450f..910f) return true
        val w = 1080f; val count = tubes.size; val gap = 24f
        val tw = ((w - gap * (count + 1)) / count).coerceAtMost(130f)
        val startX = (w - (count * tw + (count - 1) * gap)) / 2f
        val idx = kotlin.math.floor((x - startX) / (tw + gap)).toInt()
        if (idx !in tubes.indices) { selected = -1; invalidate(); return true }
        if (selected == -1) { if (tubes[idx].isNotEmpty()) selected = idx }
        else if (selected == idx) selected = -1
        else {
            if (puzzle.pour(selected, idx)) {
                from = selected; dest = idx; arc = 1f
                ctx.audio.playMaterial("water"); ctx.haptics.light()
                loop.start()
                refresh()
            }
            selected = -1
        }
        invalidate(); return true
    }

    override fun onDraw(c: Canvas) {
        if (tubes.isEmpty()) return
        val w = 1080f; val h = 1440f
        viewport.beginFrame(c, 0xFF090E1A.toInt(), 0xFF090E1A.toInt())
        val count = tubes.size; val gap = 24f
        val tw = ((w - gap * (count + 1)) / count).coerceAtMost(130f)
        val th = 380f; val segH = (th - 20f) / 4f
        val startX = (w - (count * tw + (count - 1) * gap)) / 2f; val baseY = h * 0.62f
        for (i in tubes.indices) {
            val x = startX + i * (tw + gap); val lift = if (i == selected) -36f else 0f; val top = baseY - th + lift
            p.color = 0xFF1E293B.toInt(); c.drawRoundRect(x, top, x + tw, baseY + lift, 24f, 24f, p)
            for (j in tubes[i].indices) {
                p.color = tubes[i][j]
                val sy = baseY + lift - 10f - (j + 1) * segH
                val wobble = if (i == dest && j == tubes[i].lastIndex) kotlin.math.sin(arc * 18f) * arc * 8f else 0f
                c.drawRoundRect(x + 8f, sy + 2f + wobble, x + tw - 8f, sy + segH - 2f, 10f, 10f, p)
            }
            p.style = Paint.Style.STROKE; p.strokeWidth = if (i == selected) 6f else 3f
            p.color = if (i == selected) 0xFF80D5CB.toInt() else 0xFF64748B.toInt()
            c.drawRoundRect(x, top, x + tw, baseY + lift, 24f, 24f, p); p.style = Paint.Style.FILL
        }
        p.color = Color.WHITE; p.textSize = 42f; p.textAlign = Paint.Align.CENTER
        c.drawText(hud, w / 2f, 100f, p)
        if (arc > 0f) {
            p.color = tubes[dest].last()
            val x = startX + (from * arc + dest * (1f - arc)) * (tw + gap) + tw / 2
            c.drawCircle(x, baseY - th - 840f * arc * (1f - arc), 22f, p)
        }
        viewport.endFrame(c)
    }
}
