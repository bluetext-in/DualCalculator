package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.random.Random

internal object FallingBlocksViewConsts {

    const val COLS = 10
    const val ROWS = 20
    const val BASE_TICK_MS = 650L
    const val MIN_TICK_MS = 110L
    const val LEVEL_STEP_MS = 50L
    const val LINES_PER_LEVEL = 10

    val BG_COLOR = Color.parseColor("#090E1A")
    val PANEL_COLOR = Color.parseColor("#11192B")
    val GRID_COLOR = Color.parseColor("#1A253D")
    val BORDER_COLOR = Color.parseColor("#2A3B5E")
    val TEXT_COLOR = Color.parseColor("#E6EEFF")
    val MUTED_TEXT_COLOR = Color.parseColor("#8FA3C8")

    val SHAPES = listOf(
        // I
        FallingBlocksView.Tetromino(1, Color.parseColor("#00E5FF"), arrayOf(intArrayOf(1, 1, 1, 1))),
        // O
        FallingBlocksView.Tetromino(2, Color.parseColor("#FFD600"), arrayOf(intArrayOf(1, 1), intArrayOf(1, 1))),
        // T
        FallingBlocksView.Tetromino(3, Color.parseColor("#C56CF0"), arrayOf(intArrayOf(0, 1, 0), intArrayOf(1, 1, 1))),
        // S
        FallingBlocksView.Tetromino(4, Color.parseColor("#2ED573"), arrayOf(intArrayOf(0, 1, 1), intArrayOf(1, 1, 0))),
        // Z
        FallingBlocksView.Tetromino(5, Color.parseColor("#FF4757"), arrayOf(intArrayOf(1, 1, 0), intArrayOf(0, 1, 1))),
        // J
        FallingBlocksView.Tetromino(6, Color.parseColor("#3742FA"), arrayOf(intArrayOf(1, 0, 0), intArrayOf(1, 1, 1))),
        // L
        FallingBlocksView.Tetromino(7, Color.parseColor("#FFA502"), arrayOf(intArrayOf(0, 0, 1), intArrayOf(1, 1, 1)))
    )

    val LINE_SCORES = intArrayOf(0, 100, 300, 500, 800)
}
