package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.games.core.PausableGame
import kotlin.math.abs
import kotlin.random.Random

internal fun drawClassicHud(c: Canvas, p: Paint, w: Float, h: Float, score: Int, alive: Boolean) {
    p.color = Color.WHITE; p.textSize = 46f; p.textAlign = Paint.Align.CENTER
    c.drawText("SCORE: $score", w / 2f, 76f, p)
    if (!alive) {
        p.color = 0xCC000000.toInt(); c.drawRect(0f, 0f, w, h, p)
        p.color = Color.WHITE; p.textSize = 60f; c.drawText("GAME OVER", w / 2f, h * 0.45f, p)
        p.textSize = 36f; c.drawText("Score: $score  •  Tap to Retry", w / 2f, h * 0.54f, p)
    }
}
internal class SwatView(
    ctx: Context, val id: String, val icon: String, val spd: Float, val onScore: (String, Int) -> Unit
) : View(ctx), PausableGame {
    private var paused = false; override fun pauseGame() { paused = true }
    override fun resumeGame() { paused = false; last = System.currentTimeMillis(); invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var tx = 300f; private var ty = 400f; private var vx = 6f; private var vy = 5f
    private var score = 0; private var timeLeft = 20f; private var last = System.currentTimeMillis()
    private var alive = true; private var popMsg = ""
    private val words = listOf("SWAT!", "GOTCHA!", "BOOM!", "NICE!", "ZAP!")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            if (!alive) { score = 0; timeLeft = 20f; alive = true; last = System.currentTimeMillis(); invalidate(); return true }
            if (abs(e.x - tx) < 80f && abs(e.y - ty) < 80f) {
                score += 10; popMsg = words.random()
                tx = 80f + Random.nextFloat() * (width - 160f).coerceAtLeast(100f)
                ty = 160f + Random.nextFloat() * (height - 260f).coerceAtLeast(100f)
                vx = (if (Random.nextBoolean()) 1 else -1) * (5f + Random.nextFloat() * 6f) * spd
                vy = (if (Random.nextBoolean()) 1 else -1) * (5f + Random.nextFloat() * 6f) * spd
            }
        }
        return true
    }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        c.drawColor(0xFF090E1A.toInt())
        val now = System.currentTimeMillis(); val dt = (now - last) / 1000f; last = now
        if (alive) {
            timeLeft -= dt; tx += vx; ty += vy
            if (tx < 60f || tx > w - 60f) vx = -vx
            if (ty < 140f || ty > h - 80f) vy = -vy
            if (timeLeft <= 0f) { alive = false; onScore(id, score) }
        }
        p.textAlign = Paint.Align.CENTER; p.textSize = 72f; c.drawText(icon, tx, ty + 24f, p)
        if (popMsg.isNotEmpty()) { p.color = 0xFFFBBF24.toInt(); p.textSize = 36f; c.drawText(popMsg, w / 2f, 140f, p) }
        p.color = Color.WHITE; p.textSize = 42f; c.drawText("SCORE: $score  •  ${timeLeft.toInt().coerceAtLeast(0)}s", w / 2f, 80f, p)
        if (!alive) drawClassicHud(c, p, w, h, score, false) else if (!paused) postInvalidateOnAnimation()
    }
}

internal class SnakeView(
    ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit
) : View(ctx), PausableGame {
    private var paused = false; override fun pauseGame() { paused = true }
    override fun resumeGame() { paused = false; lastTick = System.currentTimeMillis(); invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val n = 12; private val snake = mutableListOf(6 to 6, 6 to 5, 6 to 4)
    private var dir = 0 to 1; private var food = 3 to 9; private var score = 0; private var alive = true; private var lastTick = 0L; private var dx0 = 0f; private var dy0 = 0f
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            if (!alive) { snake.clear(); snake.addAll(listOf(6 to 6, 6 to 5, 6 to 4)); dir = 0 to 1; score = 0; alive = true; invalidate(); return true }
            dx0 = e.x; dy0 = e.y; return true
        }
        if (e.actionMasked == MotionEvent.ACTION_UP) {
            val dx = e.x - dx0; val dy = e.y - dy0
            if (abs(dx) > 30f || abs(dy) > 30f) dir = if (abs(dx) > abs(dy)) (if (dx > 0) 0 to 1 else 0 to -1) else (if (dy > 0) 1 to 0 else -1 to 0)
        }
        return true
    }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        c.drawColor(0xFF090E1A.toInt())
        val now = System.currentTimeMillis()
        if (alive && now - lastTick > (220f / spd).toLong()) {
            lastTick = now
            val nh = (snake.first().first + dir.first) to (snake.first().second + dir.second)
            if (nh.first !in 0 until n || nh.second !in 0 until n || nh in snake) { alive = false; onScore(id, score) }
            else { snake.add(0, nh); if (nh == food) { score += 10; food = Random.nextInt(n) to Random.nextInt(n) } else snake.removeAt(snake.size - 1) }
        }
        val cell = minOf(w, h - 160f) / n; val ox = (w - cell * n) / 2f; val oy = (h - cell * n) / 2f + 20f
        p.color = 0xFF131C2E.toInt(); c.drawRect(ox, oy, ox + cell * n, oy + cell * n, p)
        p.color = 0xFFEF4444.toInt(); c.drawCircle(ox + food.second * cell + cell / 2f, oy + food.first * cell + cell / 2f, cell * 0.38f, p)
        snake.forEachIndexed { idx, (r, cc) -> p.color = if (idx == 0) accent else 0xFF80D5CB.toInt(); c.drawRoundRect(RectF(ox + cc * cell + 2, oy + r * cell + 2, ox + (cc + 1) * cell - 2, oy + (r + 1) * cell - 2), 6f, 6f, p) }
        drawClassicHud(c, p, w, h, score, alive)
        if (alive && !paused) postInvalidateOnAnimation()
    }
}

internal class Merge2048View(ctx: Context, val id: String, val onScore: (String, Int) -> Unit) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val b = Array(4) { IntArray(4) }; private var score = 0; private var dx0 = 0f; private var dy0 = 0f
    init { add(); add() }
    private fun add() { val e = mutableListOf<Pair<Int, Int>>(); for (r in 0..3) for (c in 0..3) if (b[r][c] == 0) e.add(r to c); if (e.isNotEmpty()) { val (r, c) = e.random(); b[r][c] = if (Random.nextFloat() < 0.9f) 2 else 4 } }
    private fun slide(l: IntArray): IntArray {
        val nz = l.filter { it != 0 }; val out = IntArray(4); var i = 0; var o = 0
        while (i < nz.size) { if (i + 1 < nz.size && nz[i] == nz[i + 1]) { val v = nz[i] * 2; out[o++] = v; score += v; i += 2 } else { out[o++] = nz[i]; i++ } }
        return out
    }
    private fun move(d: Int) {
        var ch = false
        for (i in 0..3) {
            val l = IntArray(4) { j -> when (d) { 0 -> b[i][j]; 1 -> b[i][3 - j]; 2 -> b[j][i]; else -> b[3 - j][i] } }
            val res = slide(l)
            for (j in 0..3) { val cur = when (d) { 0 -> b[i][j]; 1 -> b[i][3 - j]; 2 -> b[j][i]; else -> b[3 - j][i] }; if (cur != res[j]) ch = true; when (d) { 0 -> b[i][j] = res[j]; 1 -> b[i][3 - j] = res[j]; 2 -> b[j][i] = res[j]; else -> b[3 - j][i] = res[j] } }
        }
        if (ch) { add(); onScore(id, score); invalidate() }
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { dx0 = e.x; dy0 = e.y; return true }
        if (e.actionMasked == MotionEvent.ACTION_UP) { val dx = e.x - dx0; val dy = e.y - dy0; if (abs(dx) > 35f || abs(dy) > 35f) move(if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 0) else (if (dy > 0) 3 else 2)) }
        return true
    }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); if (w <= 0f) return
        c.drawColor(0xFF090E1A.toInt()); val cell = minOf(w - 64f, h - 220f) / 4f; val ox = (w - cell * 4) / 2f; val oy = (h - cell * 4) / 2f + 20f
        p.textAlign = Paint.Align.CENTER
        for (r in 0..3) for (cc in 0..3) {
            val v = b[r][cc]; p.color = when (v) { 0 -> 0xFF1E293B.toInt(); 2 -> 0xFFEEE4DA.toInt(); 4 -> 0xFFEDE0C8.toInt(); 8 -> 0xFFF2B179.toInt(); 16 -> 0xFFF59563.toInt(); else -> 0xFF0F766E.toInt() }
            c.drawRoundRect(RectF(ox + cc * cell + 6, oy + r * cell + 6, ox + (cc + 1) * cell - 6, oy + (r + 1) * cell - 6), 14f, 14f, p)
            if (v > 0) { p.color = if (v <= 4) 0xFF1F1F1F.toInt() else Color.WHITE; p.textSize = cell * 0.32f; c.drawText("$v", ox + cc * cell + cell / 2f, oy + r * cell + cell * 0.62f, p) }
        }
        p.color = Color.WHITE; p.textSize = 44f; c.drawText("SCORE: $score  (Swipe)", w / 2f, 80f, p)
    }
}

internal class TicTacToeView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : LinearLayout(ctx) {
    init {
        orientation = VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFF090E1A.toInt())
        val b = Array(9) { "" }; var wins = 0; var over = false
        val st = TextView(ctx).apply { text = "Your Turn (X)"; textSize = 18f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, 0, 0, 24) }
        val btns = mutableListOf<MaterialButton>()
        fun win(): String? {
            val lines = arrayOf(intArrayOf(0,1,2),intArrayOf(3,4,5),intArrayOf(6,7,8),intArrayOf(0,3,6),intArrayOf(1,4,7),intArrayOf(2,5,8),intArrayOf(0,4,8),intArrayOf(2,4,6))
            for (l in lines) if (b[l[0]].isNotEmpty() && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]]
            return if (b.all { it.isNotEmpty() }) "D" else null
        }
        val grid = GridLayout(ctx).apply { rowCount = 3; columnCount = 3 }
        for (i in 0..8) {
            val bt = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                textSize = 28f; setTextColor(Color.WHITE); minWidth = 0
                layoutParams = GridLayout.LayoutParams().apply { width = 220; height = 220; setMargins(8, 8, 8, 8) }
                setOnClickListener {
                    if (over || b[i].isNotEmpty()) return@setOnClickListener
                    b[i] = "X"; text = "X"
                    when (win()) { "X" -> { over = true; wins++; onScore(gameKey, wins); st.text = "You Win! ($wins)"; return@setOnClickListener }; "D" -> { over = true; st.text = "Draw!"; return@setOnClickListener } }
                    val emp = b.indices.filter { b[it].isEmpty() }
                    if (emp.isNotEmpty()) { val ai = emp.random(); b[ai] = "O"; btns[ai].text = "O"; when (win()) { "O" -> { over = true; st.text = "AI Wins!" }; "D" -> { over = true; st.text = "Draw!" } } }
                }
            }
            btns.add(bt); grid.addView(bt)
        }
        addView(st); addView(grid)
        addView(MaterialButton(ctx).apply { text = "Restart"; setOnClickListener { b.fill(""); btns.forEach { it.text = "" }; over = false; st.text = "Your Turn (X)" } })
    }
}

internal class MemoryView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : LinearLayout(ctx) {
    init {
        orientation = VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFF090E1A.toInt())
        val em = listOf("🍎","🚀","💎","🎯","🔥","⭐","🎵","🍀"); val deck = (em + em).shuffled()
        val rev = BooleanArray(16); val mat = BooleanArray(16); var first = -1; var moves = 0; var busy = false
        val st = TextView(ctx).apply { text = "Moves: 0"; textSize = 18f; setTextColor(Color.WHITE); setPadding(0, 0, 0, 20) }
        val btns = mutableListOf<MaterialButton>()
        fun upd() { for (i in 0..15) { btns[i].text = if (rev[i] || mat[i]) deck[i] else "?"; btns[i].isEnabled = !mat[i] } }
        val g = GridLayout(ctx).apply { rowCount = 4; columnCount = 4 }
        for (i in 0..15) {
            val bt = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                textSize = 22f; setTextColor(Color.WHITE); minWidth = 0
                layoutParams = GridLayout.LayoutParams().apply { width = 160; height = 160; setMargins(6, 6, 6, 6) }
                setOnClickListener {
                    if (busy || rev[i] || mat[i]) return@setOnClickListener
                    rev[i] = true; upd()
                    if (first == -1) first = i else {
                        moves++; val pr = first; first = -1
                        if (deck[pr] == deck[i]) { mat[pr] = true; mat[i] = true; upd(); if (mat.all { it }) { st.text = "Cleared in $moves!"; onScore(gameKey, (100 - moves).coerceAtLeast(10)) } else st.text = "Moves: $moves" }
                        else { st.text = "Moves: $moves"; busy = true; postDelayed({ rev[pr] = false; rev[i] = false; busy = false; upd() }, 550L) }
                    }
                }
            }
            btns.add(bt); g.addView(bt)
        }
        upd(); addView(st); addView(g)
    }
}
