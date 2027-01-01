package `in`.bluetext.dualcalculator

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator

internal fun GamesActivity.playBootIntro() {
    val d = resources.displayMetrics.density
    val overlay = FrameLayout(this).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF000000.toInt(), 0xFF050B18.toInt(), 0xFF003733.toInt())
        )
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        isClickable = true
    }
    val ring = View(this).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke((4f * d).toInt(), 0xFF22F5D4.toInt())
        }
        scaleX = 0.2f
        scaleY = 0.2f
        alpha = 0f
        layoutParams = FrameLayout.LayoutParams((220f * d).toInt(), (220f * d).toInt(), Gravity.CENTER)
    }
    overlay.addView(ring)

    val beam = View(this).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.TRANSPARENT, 0xFF22F5D4.toInt(), Color.WHITE, 0xFF22F5D4.toInt(), Color.TRANSPARENT)
        )
        alpha = 0f
        scaleX = 0.1f
        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (3f * d).toInt(), Gravity.CENTER)
    }
    overlay.addView(beam)

    val logo = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        alpha = 0f
        scaleX = 1.45f
        scaleY = 1.45f
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        )
    }
    logo.addView(TextView(this).apply {
        text = "GAME CENTER"
        textSize = 28f
        letterSpacing = 0.16f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
    })
    logo.addView(TextView(this).apply {
        text = "LIBRARY   /   ${games.size} GAMES"
        textSize = 11f
        letterSpacing = 0.22f
        setTextColor(0xFF22F5D4.toInt())
        gravity = Gravity.CENTER
        setPadding(0, (6f * d).toInt(), 0, 0)
    })
    overlay.addView(logo)
    content.addView(overlay)

    var dismissed = false
    introVisible = true
    fun dismissIntro() {
        if (dismissed) return
        dismissed = true
        introVisible = false
        overlay.animate().cancel()
        overlay.animate().alpha(0f).setDuration(180L)
            .withEndAction { content.removeView(overlay) }
            .start()
    }
    overlay.setOnClickListener {
        dismissIntro()
        if (!inGame && isMusicOn()) audioEngine.startMusic("Hub")
    }
    overlay.postDelayed({
        if (!dismissed) {
            dismissIntro()
            if (!inGame && isMusicOn()) audioEngine.startMusic("Hub")
        }
    },1200L)

    if (isSoundOn()) audioEngine.playSfx("hub_chime")

    ValueAnimator.ofFloat(-1.3f, 1.3f).apply {
        duration = 820L
        interpolator = LinearInterpolator()
        addUpdateListener {
            beam.translationX = (it.animatedValue as Float) * resources.displayMetrics.widthPixels
            beam.alpha = if (it.animatedFraction < .5f) it.animatedFraction * 1.5f else (1f - it.animatedFraction) * 1.5f
        }
        start()
    }
    ring.animate().alpha(0.85f).scaleX(1.35f).scaleY(1.35f).setDuration(500L).withEndAction {
        ring.animate().alpha(0f).scaleX(1.8f).scaleY(1.8f).setDuration(240L).start()
    }.start()
    logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280L).withEndAction {
        overlay.postDelayed({
            dismissIntro()
            if (!inGame && isMusicOn()) audioEngine.startMusic("Hub")
        }, 900L)
    }.start()
}
