package `in`.bluetext.dualcalculator.games
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.widget.Button

internal fun MinesweeperView.renderCell(r: Int, c: Int) {
    val view = cellButtons[r][c] ?: return
    val cell = grid[r][c]

    if (cell.isRevealed) {
        if (cell.isMine) {
            view.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFFFFB1A8.toInt(), 0xFFD94A55.toInt())).apply {
                setStroke(dp(1), 0xFFFFE2D9.toInt())
            }
            view.text = "*"
            view.setTextColor(0xFF351014.toInt())
            view.contentDescription = "Mine"
        } else {
            view.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF263B51.toInt(), 0xFF101C2B.toInt())).apply {
                setStroke(dp(1), 0xFF435C73.toInt())
            }
            if (cell.adjacentMines > 0) {
                view.text = cell.adjacentMines.toString()
                view.setTextColor(numberColor(cell.adjacentMines))
            } else {
                view.text = ""
            }
            view.contentDescription = if (cell.adjacentMines > 0) "${cell.adjacentMines} adjacent mines" else "Clear cell"
        }
        view.elevation = 0f
    } else {
        view.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            if (cell.isFlagged) intArrayOf(0xFFFFD982.toInt(), 0xFFD17938.toInt())
            else intArrayOf(0xFF42617D.toInt(), 0xFF20354C.toInt())).apply {
            setStroke(dp(1), if (cell.isFlagged) 0xFFFFE7AD.toInt() else 0xFF6E91AC.toInt())
        }
        if (cell.isFlagged) {
            view.text = "F"
            view.setTextColor(0xFF321C0A.toInt())
            view.contentDescription = "Flagged cell"
        } else {
            view.text = ""
            view.contentDescription = "Covered cell"
        }
        view.elevation = dp(2).toFloat()
    }
}

internal fun MinesweeperView.numberColor(count: Int): Int = when (count) {
    1 -> 0xFF76C1FF.toInt()
    2 -> 0xFF66DB9A.toInt()
    3 -> 0xFFFF7A87.toInt()
    4 -> 0xFFC0A6FF.toInt()
    5 -> 0xFFFFBF68.toInt()
    6 -> 0xFF6FE0E5.toInt()
    7 -> 0xFFF1F6FA.toInt()
    else -> 0xFFAAB8C6.toInt()
}

internal fun MinesweeperView.playAction(sound: String) {
    ctx.audio.playSfx(sound)
    ctx.haptics.light()
}

internal fun MinesweeperView.pulseCell(row: Int, col: Int) {
    val view = cellButtons[row][col] ?: return
    view.animate().cancel()
    view.scaleX = 0.88f
    view.scaleY = 0.88f
    view.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
}

internal fun MinesweeperView.styleMinesButton(button: Button, primary: Boolean) {
    val top = if (primary) 0xFF6CE5D2.toInt() else 0xFF253A52.toInt()
    val bottom = if (primary) 0xFF21AFA7.toInt() else 0xFF15243A.toInt()
    button.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(top, bottom)).apply {
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), if (primary) 0xFFB5FFF1.toInt() else 0xFF496682.toInt())
    }
    button.setTextColor(if (primary) 0xFF051719.toInt() else 0xFFE0EEF8.toInt())
    button.elevation = dp(2).toFloat()
}

internal fun MinesweeperView.dp(value: Int): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
