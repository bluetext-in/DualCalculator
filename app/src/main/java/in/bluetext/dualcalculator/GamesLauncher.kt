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
import `in`.bluetext.dualcalculator.games.FallingBlocksView
import `in`.bluetext.dualcalculator.games.FlappySkyView
import `in`.bluetext.dualcalculator.games.HangmanView
import `in`.bluetext.dualcalculator.games.LightsOutView
import `in`.bluetext.dualcalculator.games.MemoryView
import `in`.bluetext.dualcalculator.games.Merge2048View
import `in`.bluetext.dualcalculator.games.MinesweeperView
import `in`.bluetext.dualcalculator.games.PianoTilesView
import `in`.bluetext.dualcalculator.games.PongView
import `in`.bluetext.dualcalculator.games.SnakeView
import `in`.bluetext.dualcalculator.games.SudokuView
import `in`.bluetext.dualcalculator.games.SwatView
import `in`.bluetext.dualcalculator.games.TowerStackerView
import `in`.bluetext.dualcalculator.games.TriviaQuizView
import `in`.bluetext.dualcalculator.games.WaterSortView
import `in`.bluetext.dualcalculator.games.WhackAMoleView
import `in`.bluetext.dualcalculator.games.WoodBlockPuzzleView
import `in`.bluetext.dualcalculator.games.WordGuessView
import `in`.bluetext.dualcalculator.games.WordScrambleView
import `in`.bluetext.dualcalculator.games.core.BoardGame
import `in`.bluetext.dualcalculator.games.core.DefaultGameAudioPort
import `in`.bluetext.dualcalculator.games.core.GameContext
import `in`.bluetext.dualcalculator.games.core.GameHaptics
import `in`.bluetext.dualcalculator.games.core.GameJuice
import `in`.bluetext.dualcalculator.games.core.GameProgressionPort
import `in`.bluetext.dualcalculator.games.core.GameSession
import `in`.bluetext.dualcalculator.games.core.GameSettings
import `in`.bluetext.dualcalculator.games.core.ScoreType
import `in`.bluetext.dualcalculator.games.core.GameHostFrame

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
    audioEngine.stopMusic()
    audioEngine.playSfx("ui_select")
    inGame = true
    activeGameId = g.id
    bindHeader(g)
    hubBannerView?.destroy()
    hubBannerView = null
    prefs().edit().putString("last_game", g.id).apply()
    audioEngine.startMusic(g.category)
    applyOrientationForGame(g)
    content.removeAllViews()
    val ctx = buildGameContext(g)
    val view: View = when (g.engine) {
        GameEngine.RUNNER -> wrapBallRunShowcase(g, ctx)
        GameEngine.BREAKER -> BrickBreakerSpecView(this, g.id, ctx.isSoundOn, ctx.onScore)
            .host(ctx) { disposeActiveSession(); showHub() }
        GameEngine.SKYHOP -> AsteroidsFieldView(this, g.id, ctx.isSoundOn, ctx.onScore)
            .host(ctx) { disposeActiveSession(); showHub() }
        GameEngine.SWAT -> SwatView(this, g.id, g.icon, g.speedScale, ctx.onScore)
            .host(ctx) { disposeActiveSession(); showHub() }
        GameEngine.SNAKE -> SnakeView(this, g.id, g.primary, g.speedScale, ctx.onScore)
            .host(ctx) { disposeActiveSession(); showHub() }
        GameEngine.MERGE2048 -> wrap2048Showcase(g, ctx)
        GameEngine.TTT, GameEngine.CONNECT4, GameEngine.REVERSI,
        GameEngine.CHECKERS, GameEngine.DOTSBOXES, GameEngine.GOMOKU ->
            BoardGame(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.MEMORY -> MemoryView(this, g.id, ctx.onScore)
            .host(ctx) { disposeActiveSession(); showHub() }
        GameEngine.SHOOTER -> AlienWaveDefenseView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.REFLEX -> ArrowDuelView(this, g.id, ctx.isSoundOn, ctx.onScore)
            .host(ctx) { disposeActiveSession(); showHub() }
        GameEngine.PIANO -> PianoTilesView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.WATERSORT -> WaterSortView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.BUBBLE -> BubblePopView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.CAT -> ChattyCatView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.MINESWEEPER -> MinesweeperView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.FALLING -> wrapFallingShowcase(g, ctx)
        GameEngine.WOODBLOCK -> WoodBlockPuzzleView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.SUDOKU -> SudokuView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.LIGHTSOUT -> LightsOutView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.HANGMAN -> HangmanView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.SCRAMBLE -> WordScrambleView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.BLACKJACK -> BlackjackView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.WHACKMOLE -> WhackAMoleView(this, ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.WORDGUESS -> WordGuessView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
        GameEngine.PONG -> PongView(this, ctx).host { disposeActiveSession(); showHub() }
        GameEngine.TOWER -> wrapTowerShowcase(g, ctx)
        GameEngine.FLAPPY -> wrapFlappyShowcase(g, ctx)
        GameEngine.TRIVIA -> TriviaQuizView(ctx).let { it.session.host(it) { disposeActiveSession(); showHub() } }
    }
    content.addView(
        view,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    )
    val session = view as? GameSession
        ?: error("Game ${g.id} is missing its GameSession host")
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
    pausedForResume = false
    (activeSession as? GameHostFrame)?.requestPause()
    if (isMusicOn()) audioEngine.startMusic()
}

internal fun GamesActivity.disposeActiveSession() {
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
    requestedOrientation = if (g.supportsLandscape) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
}

internal fun GamesActivity.restoreHubOrientation() {
    if (isFinishing || isDestroyed) return
    requestedOrientation = if (hubPreferredLandscape) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
