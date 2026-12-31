package `in`.bluetext.dualcalculator.games
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.BounceInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

internal object ConnectFourViewConsts {

    const val COLS = 7
    const val ROWS = 6
    const val EMPTY = 0
    const val PLAYER_1 = 1
    const val PLAYER_2 = 2

    const val BOARD_COLOR = 0xFF1D4ED8.toInt()
    const val SLOT_COLOR = 0xFF0F172A.toInt()
    const val RED_COLOR = 0xFFEF4444.toInt()
    const val YELLOW_COLOR = 0xFFFBBF24.toInt()
    const val HIGHLIGHT_COLOR = Color.WHITE
}
