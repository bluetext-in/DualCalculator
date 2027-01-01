package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.games.core.PausableGame
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHostFrame
import `in`.bluetext.dualcalculator.games.core.StageSession
import kotlin.math.abs
import kotlin.random.Random

internal class SwatView(
    ctx: Context, val id: String, val icon: String, val spd: Float, val onScore: (String, Int) -> Unit
) : FrameLayout(ctx), PausableGame {
    internal val game = SwatCanvasView(ctx, id, spd, onScore)
    internal var session: StageSession? = null
    init { addView(game, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)) }
    fun host(gameContext: GameContext, home: () -> Unit): GameHostFrame = SwatStageHost(this, gameContext).host(home)
    override fun pauseGame() = game.pauseGame()
    override fun resumeGame() = game.resumeGame()
}

internal class SnakeView(
    ctx: Context, val id: String, val accent: Int, val spd: Float, val onScore: (String, Int) -> Unit
) : FrameLayout(ctx), PausableGame {
    internal val game = SnakeCanvasView(ctx, id, accent, spd, onScore)
    internal var session: StageSession? = null
    init { addView(game, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)) }
    fun host(gameContext: GameContext, home: () -> Unit): GameHostFrame = SnakeStageHost(this, gameContext).host(home)
    override fun pauseGame() = game.pauseGame()
    override fun resumeGame() = game.resumeGame()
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

internal class MemoryView(ctx: Context, val gameKey: String, val onScore: (String, Int) -> Unit) : LinearLayout(ctx), PausableGame {
    internal val game = MemoryCanvasView(ctx, gameKey, onScore)
    internal var session: StageSession? = null
    init {
        orientation = VERTICAL
        setBackgroundColor(Color.rgb(5, 7, 13))
        addView(game, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }
    fun host(gameContext: GameContext, home: () -> Unit): GameHostFrame = MemoryStageHost(this, gameContext).host(home)
    override fun pauseGame() = game.pauseGame()
    override fun resumeGame() = game.resumeGame()
}
