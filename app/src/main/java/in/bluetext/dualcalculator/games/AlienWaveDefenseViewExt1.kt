package `in`.bluetext.dualcalculator.games
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.edit
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import android.widget.LinearLayout.HORIZONTAL
import android.widget.LinearLayout.VERTICAL
import android.widget.LinearLayout.LayoutParams
import `in`.bluetext.dualcalculator.games.AlienWaveDefenseView.*

internal fun AlienWaveDefenseView.initView() {
    orientation = VERTICAL
    setBackgroundColor(0xFF090E1A.toInt())
    val d = resources.displayMetrics.density
    fun dp(v: Int) = (v * d).toInt()

    fieldView = FieldView(context)
    val fieldHolder = FrameLayout(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
            setMargins(dp(8), dp(6), dp(8), dp(6))
        }
    }
    fieldHolder.addView(
        fieldView,
        FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
    )
    addView(fieldHolder)

    // Juice row: Level chip + Score pop + Shield button
    val juiceRow = FrameLayout(context).apply {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(12), dp(2), dp(12), dp(6))
        }
    }
    levelChip = TextView(context).apply {
        setOnClickListener { session.pauseCard() }
        textSize = 13f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        setPadding(dp(18), dp(10), dp(18), dp(10))
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF7C3AED.toInt(), 0xFF2563EB.toInt())
        ).apply { cornerRadius = 99f * d }
        layoutParams = FrameLayout.LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.START or Gravity.CENTER_VERTICAL
        )
    }
    juiceRow.addView(levelChip)

    scorePop = TextView(context).apply {
        textSize = 18f
        setTypeface(null, Typeface.BOLD)
        setTextColor(0xFFFBBF24.toInt())
        alpha = 0f
        layoutParams = FrameLayout.LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        )
    }
    juiceRow.addView(scorePop)

    shieldBtn = FrameLayout(context).apply {
        layoutParams = FrameLayout.LayoutParams(dp(48), dp(48), Gravity.END or Gravity.CENTER_VERTICAL)
        contentDescription = "Shield booster: 4 seconds of protection"
        setOnClickListener { fieldView.activateShield() }
    }
    val shieldCircle = TextView(context).apply {
        text = "🛡"
        textSize = 20f
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF1E293B.toInt())
            setStroke(dp(2), 0xFF60A5FA.toInt())
        }
        layoutParams = FrameLayout.LayoutParams(dp(48), dp(48))
    }
    shieldBadge = TextView(context).apply {
        text = "$shieldStock"
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFFEF4444.toInt())
        }
        layoutParams = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.TOP or Gravity.END)
    }
    shieldBtn.addView(shieldCircle)
    shieldBtn.addView(shieldBadge)
    juiceRow.addView(shieldBtn)
    addView(juiceRow)

    // Touch control row: Left / Fire / Right
    val controls = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(12), dp(2), dp(12), dp(12))
        }
    }
    fun makeHoldBtn(label: String, isFire: Boolean, onHold: (Boolean) -> Unit): TextView {
        val normalBg = GradientDrawable().apply {
            cornerRadius = 12f * d
            setColor(0xFF282A36.toInt())
            setStroke(dp(2), if (isFire) 0xFFFF5555.toInt() else 0xFF44475A.toInt())
        }
        val pressBg = GradientDrawable().apply {
            cornerRadius = 12f * d
            setColor(0xFF44475A.toInt())
            setStroke(dp(2), if (isFire) 0xFFFF5555.toInt() else 0xFF8BE9FD.toInt())
        }
        return TextView(context).apply {
            text = label
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (isFire) 0xFFFFB86C.toInt() else 0xFFF8F8F2.toInt())
            gravity = Gravity.CENTER
            minHeight = dp(60)
            background = normalBg
            layoutParams = LayoutParams(0, dp(60), 1f).apply {
                setMargins(dp(6), 0, dp(6), 0)
            }
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = pressBg
                        onHold(true)
                        fieldView.ensureStarted()
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = normalBg
                        onHold(false)
                        v.performClick()
                        true
                    }
                    else -> true
                }
            }
        }
    }
    controls.addView(makeHoldBtn("◀", false) { holdLeft = it })
    controls.addView(makeHoldBtn("▲ FIRE", true) { holdFire = it })
    controls.addView(makeHoldBtn("▶", false) { holdRight = it })
    addView(controls)

    isFocusable = true
    isFocusableInTouchMode = true
    updateChips(1)
}

internal fun AlienWaveDefenseView.updateChips(level: Int) {
    if (level > bestLevel) {
        bestLevel = level
        prefs.edit { putInt("best_level", bestLevel) }
    }
    levelChip.text = "Wave $level · Pause"
    shieldBadge.text = "$shieldStock"
}
