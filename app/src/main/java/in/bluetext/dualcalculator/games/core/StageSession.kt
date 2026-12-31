package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.view.View
import android.widget.ScrollView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject

internal class StageSession(
    val ctx: GameContext,
    private val instructions: String,
    private val begin: () -> Unit,
    private val freeze: () -> Unit,
    private val unfreeze: () -> Unit
) : GameSession {
    private val game = ctx.gameDef
    private val activity = ctx.activity
    private val progression = ctx.progression as ProgressionService
    private val prefs = activity.getSharedPreferences(ProgressionService.PREFS_NAME, Context.MODE_PRIVATE)
    private lateinit var frame: GameHostFrame
    private lateinit var exit: () -> Unit
    private var best = progression.getBestScore(game.id)
    private var playing = false
    var saveRound: (() -> String)? = null
    var loadRound: ((String) -> Unit)? = null
    private var restoredRound = false
    private var levelId = 1
    val level get() = ctx.levels()[levelId - 1]

    fun host(content: View, home: () -> Unit): GameHostFrame {
        exit = home
        frame = GameHostFrame(activity, content, this)
        ViewCompat.setOnApplyWindowInsetsListener(frame) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        return frame
    }

    private fun show(card: View) {
        frame.showOverlay(ScrollView(activity).apply { isFillViewport = true; addView(card) })
    }

    override fun start() {
        if (restoredRound) {
            playing = true
            restoredRound = false
            pauseCard()
            return
        }
        playing = false
        freeze()
        show(GameOverlays.createStartCard(activity, game.title, game.icon, best, ctx.levels(), levelId,
            howToSteps = listOf(HowToStep("▶", instructions)),
            onSelectLevel = { levelId = it }, onStart = ::restart))
    }

    override fun restart() {
        frame.clearOverlay()
        playing = true
        begin()
        unfreeze()
    }

    override fun pause() = freeze()
    override fun resume() { if (playing && !frame.hasOverlay()) unfreeze() }
    override fun dispose() { playing = false; freeze() }

    fun pauseCard() {
        if (!playing || frame.hasOverlay()) return
        pause()
        show(GameOverlays.createPauseCard(activity, { frame.clearOverlay(); resume() }, ::restart, ::start, exit))
    }

    fun event(key: String) = AchievementRegistry.recordEvent(prefs, key)

    fun finish(
        score: Int, won: Boolean, metric: Int = score,
        title: String = if (won) "Stage clear" else "Game over", levelCompleted: Boolean = won
    ) {
        if (!playing) return
        dispose()
        val lower = game.scoreType == ScoreType.TIME || game.scoreType == ScoreType.MOVES
        val stars = if (levelCompleted) level.starsForScore(metric, lower) else 0
        val reward = progression.recordResultWithReward(game.id, score, game.scoreType, levelId, stars, won, levelCompleted)
        val improved = if (lower) won && score > 0 && (best == 0 || score < best) else score > best
        if (improved) best = score
        val next = won && levelId < ctx.levels().size && (game.category != "Board" || levelId < 3)
        if (levelCompleted) ctx.haptics.success() else ctx.haptics.error()
        ctx.audio.playMaterial(if (levelCompleted) "win" else "over")
        ctx.saveStore.saveSession(game.id, this)
        show(GameOverlays.createEndCard(activity, EndSummary(
            title, "Score", score, best, improved,
            stars, reward.coins, reward.xp, next
        ), onRetry = ::restart, onNextLevel = if (next) ({ levelId++; restart() }) else null,
            onHome = exit, ads = ctx.ads, onDoubleCoinsEarned = { progression.grantBonus(0, it) }))
    }

    override fun saveState() = JSONObject().put("levelId", levelId).put("best", best)
        .put("round", if (playing) saveRound?.invoke() else null).toString()
    override fun restoreState(state: String) {
        if (state.isBlank()) return
        val saved = JSONObject(state)
        levelId = saved.optInt("levelId", 1).coerceIn(1, ctx.levels().size)
        if (best == 0) best = saved.optInt("best", 0)
        val round = saved.optString("round", "")
        val restore = loadRound ?: return
        if (round.isNotEmpty()) {
            restore(round)
            restoredRound = true
        }
    }
}
