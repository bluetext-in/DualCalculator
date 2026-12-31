package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import `in`.bluetext.dualcalculator.GamesActivity
import `in`.bluetext.dualcalculator.launchGame
import `in`.bluetext.dualcalculator.showHub
import `in`.bluetext.dualcalculator.updatePauseControl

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
        delegateSession.pause()
        clearOverlay()
        overlay.isClickable = true
        contentView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        activeOverlay = overlay
        addView(overlay)
        (context as? GamesActivity)?.updatePauseControl(false)
    }

    fun clearOverlay() {
        activeOverlay?.let { removeView(it) }
        activeOverlay = null
        contentView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_AUTO
        (context as? GamesActivity)?.updatePauseControl(true)
    }

    fun requestPause() {
        if (hasOverlay()) return
        val activity = context as? GamesActivity ?: return
        val game = activity.activeContext?.gameDef ?: return
        if (delegateSession is StageSession) return delegateSession.pauseCard()
        showOverlay(GameOverlays.createPauseCard(activity,
            onResume = { clearOverlay(); resume() }, onRestart = ::restart,
            onSettings = { activity.launchGame(game) }, onExit = { activity.showHub() }))
    }

    fun hasOverlay(): Boolean = activeOverlay != null

    override fun start() { if (!hasOverlay()) delegateSession.start() }
    override fun pause() = delegateSession.pause()
    override fun resume() { if (!hasOverlay()) delegateSession.resume() }
    override fun restart() { clearOverlay(); delegateSession.restart() }
    override fun dispose() { clearOverlay(); delegateSession.dispose() }
    override fun saveState(): String = delegateSession.saveState()
    override fun restoreState(state: String) = delegateSession.restoreState(state)
}
