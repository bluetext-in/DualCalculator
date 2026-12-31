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
import `in`.bluetext.dualcalculator.games.core.GameSettings
import `in`.bluetext.dualcalculator.games.core.LegacyGameSessionAdapter
import `in`.bluetext.dualcalculator.games.core.NoOpAdsPort
import `in`.bluetext.dualcalculator.games.core.ScoreType
import `in`.bluetext.dualcalculator.games.core.createPauseResumeOverlay

internal fun GamesActivity.buildGameContext(g: GameDef): GameContext {
    val progression = object : GameProgressionPort {
        override fun getBestScore(gameId: String): Int = getBest(gameId)
        override fun getStars(gameId: String, levelId: Int): Int =
            prefs().getInt("stars_${gameId}_$levelId", 0)
        override fun getTotalStars(gameId: String): Int =
            prefs().getInt("total_stars_$gameId", 0)
        override fun recordResult(
            gameId: String, score: Int, scoreType: ScoreType,
            levelId: Int, starsEarned: Int, won: Boolean
        ) = recordScore(gameId, score)
    }
    return GameContext(
        activity = this,
        gameDef = g,
        audio = DefaultGameAudioPort(audioEngine),
        haptics = GameHaptics(this, ::isHapticsOn),
        juice = GameJuice(),
        progression = progression,
        ads = NoOpAdsPort,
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
        GameEngine.RUNNER -> BallRunView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.BREAKER -> BrickBreakerSpecView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SKYHOP -> AsteroidsFieldView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SWAT -> SwatView(this, g.id, g.icon, g.speedScale, ctx.onScore)
        GameEngine.SNAKE -> SnakeView(this, g.id, g.primary, g.speedScale, ctx.onScore)
        GameEngine.MERGE2048 -> Merge2048View(this, g.id, ctx.onScore)
        GameEngine.TTT -> TicTacToeView(this, g.id, ctx.onScore)
        GameEngine.MEMORY -> MemoryView(this, g.id, ctx.onScore)
        GameEngine.SHOOTER -> AlienWaveDefenseView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.REFLEX -> ArrowDuelView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.GOMOKU -> GomokuView(this, g.id, ctx.onScore)
        GameEngine.PIANO -> PianoTilesView(this, g.id, ctx.onScore)
        GameEngine.WATERSORT -> WaterSortView(this, g.id, ctx.onScore)
        GameEngine.BUBBLE -> BubblePopView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.CAT -> ChattyCatView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.CONNECT4 -> ConnectFourView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.MINESWEEPER -> MinesweeperView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.FALLING -> FallingBlocksView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.WOODBLOCK -> WoodBlockPuzzleView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SUDOKU -> SudokuView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.LIGHTSOUT -> LightsOutView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.REVERSI -> ReversiView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.HANGMAN -> HangmanView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.SCRAMBLE -> WordScrambleView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.BLACKJACK -> BlackjackView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.CHECKERS -> CheckersView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.DOTSBOXES -> DotsAndBoxesView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.WHACKMOLE -> WhackAMoleView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.WORDGUESS -> WordGuessView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.PONG -> PongView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.TOWER -> TowerStackerView(this, g.id, ctx.isSoundOn, ctx.onScore)
        GameEngine.FLAPPY -> FlappySkyView(this, g.id, ctx.isSoundOn, ctx.onScore)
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
