package `in`.bluetext.dualcalculator

import android.content.pm.ActivityInfo
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import `in`.bluetext.dualcalculator.games.AlienWaveDefenseView
import `in`.bluetext.dualcalculator.games.ArrowDuelView
import `in`.bluetext.dualcalculator.games.AsteroidsFieldView
import `in`.bluetext.dualcalculator.games.BallRunView
import `in`.bluetext.dualcalculator.games.BlackjackView
import `in`.bluetext.dualcalculator.games.BrickBreakerSpecView
import `in`.bluetext.dualcalculator.games.BubblePopView
import `in`.bluetext.dualcalculator.games.ChattyCatView
import `in`.bluetext.dualcalculator.games.CheckersView
import `in`.bluetext.dualcalculator.games.ConnectFourView
import `in`.bluetext.dualcalculator.games.DotsAndBoxesView
import `in`.bluetext.dualcalculator.games.FallingBlocksView
import `in`.bluetext.dualcalculator.games.FlappySkyView
import `in`.bluetext.dualcalculator.games.GomokuView
import `in`.bluetext.dualcalculator.games.HangmanView
import `in`.bluetext.dualcalculator.games.LightsOutView
import `in`.bluetext.dualcalculator.games.MemoryView
import `in`.bluetext.dualcalculator.games.Merge2048View
import `in`.bluetext.dualcalculator.games.MinesweeperView
import `in`.bluetext.dualcalculator.games.PianoTilesView
import `in`.bluetext.dualcalculator.games.PongView
import `in`.bluetext.dualcalculator.games.ReversiView
import `in`.bluetext.dualcalculator.games.SnakeView
import `in`.bluetext.dualcalculator.games.SudokuView
import `in`.bluetext.dualcalculator.games.SwatView
import `in`.bluetext.dualcalculator.games.TicTacToeView
import `in`.bluetext.dualcalculator.games.TowerStackerView
import `in`.bluetext.dualcalculator.games.TriviaQuizView
import `in`.bluetext.dualcalculator.games.WaterSortView
import `in`.bluetext.dualcalculator.games.WhackAMoleView
import `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView
import `in`.bluetext.dualcalculator.games.WordGuessView
import `in`.bluetext.dualcalculator.games.WordScrambleView
import `in`.bluetext.dualcalculator.games.core.DefaultGameAudioPort
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHaptics
import `in`.bluetext.dualcalculator.games.core.GameJuice
import `in`.bluetext.dualcalculator.games.core.GameProgressionPort
import `in`.bluetext.dualcalculator.games.core.GameSession
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.GameSettings
import `in`.bluetext.dualcalculator.games.core.LegacyGameSessionAdapter
import `in`.bluetext.dualcalculator.games.core.ScoreType
import `in`.bluetext.dualcalculator.games.core.createPauseResumeOverlay

internal fun GamesActivity.buildGameContext(g: GameDef): GameContext {
    return GameContext(
        activity = this,
        gameDef = g,
        audio = DefaultGameAudioPort(audioEngine),
        haptics = GameHaptics(this, ::isHapticsOn),
        juice = GameJuice(),
        progression = progressionService,
        ads = adsService,
        saveStore = saveStore,
        settings = {
            GameSettings(
                soundOn = isSoundOn(),
                musicOn = isMusicOn(),
                hapticsOn = isHapticsOn(),
                difficulty = getDifficulty()
            )
        }
    )
}

internal fun GamesActivity.launchGame(g: GameDef) {
    disposeActiveSession()
    inGame = true
    activeGameId = g.id
    tvTitle.text = g.title
    applyOrientationForGame(g)
    content.removeAllViews()
    val ctx = buildGameContext(g)
    val view: View = when (g.engine) {
        GameEngine.RUNNER -> wrapBallRunShowcase(g, ctx)
        GameEngine.BREAKER -> BrickBreakerSpecView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SKYHOP -> AsteroidsFieldView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SWAT -> SwatView(this, g.id, g.icon, g.speedScale, ctx.onScore)
        GameEngine.SNAKE -> SnakeView(this, g.id, g.primary, g.speedScale, ctx.onScore)
        GameEngine.MERGE2048 -> wrap2048Showcase(g, ctx)
        GameEngine.TTT -> BoardGame(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.MEMORY -> MemoryView(this, g.id, ctx.onScore)
        GameEngine.SHOOTER -> AlienWaveDefenseView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.REFLEX -> ArrowDuelView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.GOMOKU -> GomokuView(this, g.id, ctx.onScore)
        GameEngine.PIANO -> PianoTilesView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.WATERSORT -> WaterSortView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.BUBBLE -> BubblePopView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.CAT -> ChattyCatView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.CONNECT4 -> BoardGame(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.MINESWEEPER -> MinesweeperView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.FALLING -> wrapFallingShowcase(g, ctx)
        GameEngine.WOODBLOCK -> WoodBlockPuzzleView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.SUDOKU -> SudokuView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.LIGHTSOUT -> LightsOutView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.REVERSI -> BoardGame(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.HANGMAN -> HangmanView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SCRAMBLE -> WordScrambleView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.BLACKJACK -> BlackjackView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.CHECKERS -> BoardGame(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.DOTSBOXES -> DotsAndBoxesView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.WHACKMOLE -> WhackAMoleView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.WORDGUESS -> WordGuessView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.PONG -> PongView(this, ctx).host { disposeActiveSession(); showHub() }
        GameEngine.TOWER -> wrapTowerShowcase(g, ctx)
        GameEngine.FLAPPY -> wrapFlappyShowcase(g, ctx)
        GameEngine.TRIVIA -> TriviaQuizView(this, g.id, ctx.isSoundOn, ctx.onScore)
    }
    content.addView(
        view,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    )
    val session = (view as? GameSession) ?: LegacyGameSessionAdapter(view)
    activeSession = session
    activeContext = ctx
    pausedForResume = false
    saveStore.restoreSession(g.id, session)
    activeGameStartMs = System.currentTimeMillis()
    session.start()
}

internal fun GamesActivity.pauseActiveGameForInterrupt() {
    val session = activeSession ?: return
    val id = activeGameId ?: return
    if (pausedForResume) return
    pausedForResume = true
    saveStore.saveSession(id, session)
    session.pause()
    audioEngine.stopMusic()
}

internal fun GamesActivity.showResumeOverlayIfNeeded() {
    if (!inGame || !pausedForResume || activeSession == null) return
    if (pauseOverlay != null) return
    val overlay = createPauseResumeOverlay(content) {
        hideResumeOverlay()
        pausedForResume = false
        activeSession?.resume()
        if (isMusicOn()) audioEngine.startMusic()
    }
    pauseOverlay = overlay
    content.addView(overlay)
}

internal fun GamesActivity.hideResumeOverlay() {
    pauseOverlay?.let { content.removeView(it) }
    pauseOverlay = null
}

internal fun GamesActivity.disposeActiveSession() {
    hideResumeOverlay()
    activeGameId?.let { id ->
        if (activeGameStartMs > 0L) {
            progressionService.recordTimePlayed(id, (System.currentTimeMillis() - activeGameStartMs) / 1000L)
            activeGameStartMs = 0L
        }
        activeSession?.let { saveStore.saveSession(id, it) }
    }
    activeSession?.dispose()
    activeSession = null
    activeContext = null
    activeGameId = null
    pausedForResume = false
    restoreHubOrientation()
}

internal fun GamesActivity.applyOrientationForGame(g: GameDef) {
    val orientBtn = root.findViewWithTag<View>("dc_orient_toggle")
    if (!g.supportsLandscape) {
        orientBtn?.visibility = View.GONE
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    } else {
        orientBtn?.visibility = View.VISIBLE
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}

internal fun GamesActivity.restoreHubOrientation() {
    val orientBtn = root.findViewWithTag<View>("dc_orient_toggle")
    orientBtn?.visibility = View.VISIBLE
    requestedOrientation = if (hubPreferredLandscape) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
