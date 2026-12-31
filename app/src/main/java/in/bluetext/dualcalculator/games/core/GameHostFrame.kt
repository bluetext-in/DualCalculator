package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * Reusable FrameLayout wrapper that hosts a game View and overlays shared M3 Expressive
 * Start / Pause / End cards while forwarding GameSession lifecycle calls.
 */
class GameHostFrame(
    context: Context,
    val contentView: View,
    private val delegateSession: GameSession
) : FrameLayout(context), GameSession {

    private var activeOverlay: View? = null

    init {
        addView(
            contentView,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
    }

    fun showOverlay(overlay: View) {
        clearOverlay()
        activeOverlay = overlay
        addView(overlay)
    }

    fun clearOverlay() {
        activeOverlay?.let { removeView(it) }
        activeOverlay = null
    }

    fun hasOverlay(): Boolean = activeOverlay != null

    override fun start() = delegateSession.start()
    override fun pause() = delegateSession.pause()
    override fun resume() = delegateSession.resume()
    override fun restart() { clearOverlay(); delegateSession.restart() }
    override fun dispose() { clearOverlay(); delegateSession.dispose() }
    override fun saveState(): String = delegateSession.saveState()
    override fun restoreState(state: String) = delegateSession.restoreState(state)
}
