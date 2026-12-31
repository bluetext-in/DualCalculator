package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal object BrickBreakerSpecViewConsts {

    const val FIELD_W = 600f
    const val FIELD_H = 450f

    const val ROWS = 5
    const val COLS = 8
    const val BRICK_W = 60f
    const val BRICK_H = 15f
    const val BRICK_GAP = 8f
    const val BRICK_OFFSET_X = 35f
    const val BRICK_OFFSET_Y = 50f

    const val PADDLE_Y = 390f
    const val PADDLE_W_NORMAL = 90f
    const val PADDLE_W_WIDE = 140f
    const val PADDLE_H = 12f
    const val PADDLE_SPEED = 420f

    const val BALL_RADIUS = 6f
    const val FLOOR_Y = 410f
    const val MAX_LIVES = 9
    const val MAX_BOUNCE_DEG = 60.0

    const val FRAME_MS = 16L
    const val DT = 0.016f
    val ROW_COLORS = intArrayOf(
        Color.parseColor("#ff5555"), // red
        Color.parseColor("#ffb86c"), // orange
        Color.parseColor("#f1fa8c"), // yellow
        Color.parseColor("#50fa7b"), // green
        Color.parseColor("#8be9fd")  // cyan
    )
}
