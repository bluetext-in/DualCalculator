package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import `in`.bluetext.dualcalculator.games.core.PausableGame
import kotlin.random.Random

internal data class CellState(
    var isMine: Boolean = false,
    var isRevealed: Boolean = false,
    var isFlagged: Boolean = false,
    var adjacentMines: Int = 0
)

class MinesweeperView(
    context: Context,
    internal val gameKey: String = "minesweeper",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context), PausableGame {
    internal val grid = Array(MinesweeperViewConsts.ROWS) { Array(MinesweeperViewConsts.COLS) { CellState() } }
    internal val cellButtons = Array(MinesweeperViewConsts.ROWS) { arrayOfNulls<TextView>(MinesweeperViewConsts.COLS) }
    internal var minesPlaced = false
    internal var gameOver = false
    internal var gameWon = false
    internal var flagMode = false
    internal var elapsedSeconds = 0
    internal lateinit var minesText: TextView
    internal lateinit var statusText: TextView
    internal lateinit var timerText: TextView
    internal lateinit var modeButton: Button
    internal lateinit var restartButton: Button
    internal lateinit var boardGrid: GridLayout
    internal val timerHandler = Handler(Looper.getMainLooper())
    internal val timerRunnable = object : Runnable {
        override fun run() {
            if (!gameOver && !gameWon && minesPlaced) {
                elapsedSeconds++
                updateHud()
                timerHandler.postDelayed(this, 1000L)
            }
        }
    }
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: RuntimeException) {
        null
    }
    init { initView() }
    override fun pauseGame() {
        timerHandler.removeCallbacks(timerRunnable)
    }
    override fun resumeGame() {
        timerHandler.removeCallbacks(timerRunnable)
        if (!gameOver && !gameWon && minesPlaced) timerHandler.postDelayed(timerRunnable, 1000L)
    }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        timerHandler.removeCallbacks(timerRunnable)
        toneGenerator?.release()
        toneGenerator = null
    }
}
