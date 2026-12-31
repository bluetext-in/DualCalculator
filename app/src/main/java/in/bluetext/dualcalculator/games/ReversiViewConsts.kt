package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min

internal object ReversiViewConsts {

    const val SIZE = 8
    const val EMPTY = 0
    const val BLACK = 1
    const val WHITE = 2
    const val AI_DELAY_MS = 380L

    val DIRECTIONS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1),
        intArrayOf(0, -1),                     intArrayOf(0, 1),
        intArrayOf(1, -1),  intArrayOf(1, 0),  intArrayOf(1, 1)
    )

    val WEIGHTS = arrayOf(
        intArrayOf(120, -20, 20,  5,  5, 20, -20, 120),
        intArrayOf(-20, -40, -5, -5, -5, -5, -40, -20),
        intArrayOf( 20,  -5, 15,  3,  3, 15,  -5,  20),
        intArrayOf(  5,  -5,  3,  3,  3,  3,  -5,   5),
        intArrayOf(  5,  -5,  3,  3,  3,  3,  -5,   5),
        intArrayOf( 20,  -5, 15,  3,  3, 15,  -5,  20),
        intArrayOf(-20, -40, -5, -5, -5, -5, -40, -20),
        intArrayOf(120, -20, 20,  5,  5, 20, -20, 120)
    )
}
