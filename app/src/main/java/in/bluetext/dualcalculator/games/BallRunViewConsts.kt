package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal object BallRunViewConsts {

    const val LOGICAL_W = 360f
    const val LOGICAL_H = 560f
    const val LANES = 5
    const val VISIBLE_ROWS = 18
    const val HORIZON_Y = 178f
    const val NEAR_Y = 532f
    const val NEAR_HALF_W = 166f
    const val FAR_HALF_W = 24f
    const val BALL_Z = 2.0f
    const val BALL_RADIUS = 17f
    const val BASE_SPEED = 6f
    const val SPEED_ACCEL = 0.11f
    const val MAX_SPEED = 17f
}
