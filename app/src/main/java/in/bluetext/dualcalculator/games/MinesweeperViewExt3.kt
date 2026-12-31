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
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.MinesweeperView.*

internal fun MinesweeperView.renderCell(r: Int, c: Int) {
    val view = cellButtons[r][c] ?: return
    val cell = grid[r][c]

    val bg = GradientDrawable()
    if (cell.isRevealed) {
        if (cell.isMine) {
            bg.setColor(Color.parseColor("#EF9A9A"))
            view.text = "*"
            view.setTextColor(Color.BLACK)
        } else {
            bg.setColor(Color.parseColor("#CFD8DC"))
            if (cell.adjacentMines > 0) {
                view.text = cell.adjacentMines.toString()
                view.setTextColor(numberColor(cell.adjacentMines))
            } else {
                view.text = ""
            }
        }
    } else {
        bg.setColor(Color.parseColor("#B0BEC5"))
        bg.setStroke(dp(1), Color.parseColor("#78909C"))
        if (cell.isFlagged) {
            view.text = "F"
            view.setTextColor(Color.parseColor("#D32F2F"))
        } else {
            view.text = ""
        }
    }
    view.background = bg
}

internal fun MinesweeperView.numberColor(count: Int): Int = when (count) {
    1 -> Color.BLUE
    2 -> Color.parseColor("#008000")
    3 -> Color.RED
    4 -> Color.parseColor("#000080")
    5 -> Color.parseColor("#800000")
    6 -> Color.parseColor("#008080")
    7 -> Color.BLACK
    else -> Color.DKGRAY
}

internal fun MinesweeperView.playTone(toneType: Int, durationMs: Int) {
    ctx.haptics.light()
    if (ctx.isSoundOn()) {
        toneGenerator?.startTone(toneType, durationMs)
    }
}

internal fun MinesweeperView.dp(value: Int): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
