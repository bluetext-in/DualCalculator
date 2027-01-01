package `in`.bluetext.dualcalculator.games.core

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import `in`.bluetext.dualcalculator.games.GameAudioEngine

/**
 * Default adapter wrapping legacy game Views that do not yet implement GameSession.
 * Preserves existing behavior until each game is migrated in Batches 5–9.
 */
class LegacyGameSessionAdapter(
    val view: View
) : GameSession {
    private var paused = false

    override fun start() {
        paused = false
        view.visibility = View.VISIBLE
        if (view is PausableGame) view.resumeGame()
    }

    override fun pause() {
        paused = true
        if (view is PausableGame) {
            view.pauseGame()
        } else {
            view.onWindowFocusChanged(false)
        }
    }

    override fun resume() {
        paused = false
        if (view is PausableGame) {
            view.resumeGame()
        } else {
            view.onWindowFocusChanged(true)
        }
        view.invalidate()
    }

    override fun restart() {
        paused = false
        if (view is PausableGame) view.resumeGame()
        view.invalidate()
    }

    override fun dispose() {
        paused = true
        if (view is PausableGame) view.pauseGame()
    }

    fun isPaused(): Boolean = paused
}

class DefaultGameAudioPort(private val engine: GameAudioEngine) : GameAudioPort {
    override fun rollingRate(rate: Float) = engine.rollingRate(rate)
    override fun playSfx(name: String, combo: Int) = engine.playSfx(name, combo)
    override fun playMaterial(material: String, intensity: Float) = engine.playSfx(material, intensity = intensity)
    override fun playNote(freqHz: Double, durationSec: Double) = engine.playNote(freqHz, durationSec)
    override fun startMusic(category: String, tension: Boolean) = engine.startMusic(category, tension)
    override fun stopMusic() = engine.stopMusic()
    override fun duckMusic(durationMs: Long) = engine.duckMusic(durationMs)
}

object NoOpHapticsPort : GameHapticsPort {
    override fun light() {}
    override fun medium() {}
    override fun heavy() {}
    override fun success() {}
    override fun error() {}
}

object NoOpJuicePort : GameJuicePort {
    override fun shake(magnitude: Float, durationSec: Float) {}
    override fun hitStop(durationMs: Long) {}
    override fun burst(x: Float, y: Float, color: Int, count: Int) {}
    override fun popup(text: String, x: Float, y: Float, color: Int) {}
}

object NoOpAdsPort : GameAdsPort {
    override fun isRewardedReady(): Boolean = false
    override fun showRewarded(placement: String, onReward: () -> Unit, onClosed: () -> Unit) = onClosed()
    override fun maybeShowInterstitial(roundCompleted: Boolean, onClosed: () -> Unit) = onClosed()
}

internal fun createPauseResumeOverlay(container: FrameLayout, onResume: () -> Unit): View {
    val d = container.resources.displayMetrics.density
    fun dp(v: Int) = (v * d).toInt()
    val overlay = FrameLayout(container.context).apply {
        setBackgroundColor(0xBB090E1A.toInt())
        isClickable = true
        isFocusable = true
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setOnClickListener { onResume() }
    }
    val card = LinearLayout(container.context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(28), dp(22), dp(28), dp(22))
        background = GradientDrawable().apply {
            cornerRadius = dp(24).toFloat()
            setColor(0xFF1E293B.toInt())
            setStroke(dp(1), 0x66FFFFFF)
        }
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        )
    }
    card.addView(TextView(container.context).apply {
        text = "PAUSED"
        textSize = 22f
        letterSpacing = 0.12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
    })
    card.addView(TextView(container.context).apply {
        text = "Tap to continue"
        textSize = 14f
        setTextColor(0xFF7DF5E1.toInt())
        gravity = Gravity.CENTER
        setPadding(0, dp(8), 0, 0)
    })
    overlay.addView(card)
    return overlay
}
