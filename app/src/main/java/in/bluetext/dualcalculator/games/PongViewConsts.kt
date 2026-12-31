package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal object PongViewConsts {

    const val WIN_SCORE = 7
    const val FRAME_DELAY_MS = 16L
    const val BG_COLOR = "#090E1A"
    const val NEON_CYAN = "#00F5FF"
    const val NEON_PINK = "#FF2E97"
    const val NEON_YELLOW = "#FFE600"
    const val NEON_GREEN = "#39FF14"
    const val MUTED_TEXT = "#94A3B8"
    const val SURFACE_DARK = "#111A2E"
}
