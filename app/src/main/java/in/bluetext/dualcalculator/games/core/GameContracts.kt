package `in`.bluetext.dualcalculator.games.core

enum class ScoreType { POINTS, WINS, TIME, MOVES }

enum class GameDifficulty { EASY, NORMAL, HARD }

data class GameSettings(
    val soundOn: Boolean = true,
    val musicOn: Boolean = true,
    val hapticsOn: Boolean = true,
    val difficulty: GameDifficulty = GameDifficulty.NORMAL
)

/**
 * Unified lifecycle contract for every game view hosted by GamesActivity.
 * Games that do not yet implement this directly are wrapped by LegacyGameSessionAdapter.
 */
interface GameSession {
    fun start()
    fun pause()
    fun resume()
    fun restart()
    fun dispose()
    fun saveState(): String = ""
    fun restoreState(state: String) {}
}

/**
 * Minimal opt-in contract for legacy game Views so LegacyGameSessionAdapter can
 * truly halt and restart their animation loop / timers without a dt spike.
 */
interface PausableGame {
    fun pauseGame()
    fun resumeGame()
}

interface GameAudioPort {
    fun rollingRate(rate: Float)
    fun playSfx(name: String, combo: Int = 0)
    fun playMaterial(material: String, intensity: Float = 1f)
    fun playNote(freqHz: Double, durationSec: Double = 0.25)
    fun startMusic(category: String, tension: Boolean = false)
    fun stopMusic()
    fun duckMusic(durationMs: Long = 350L)
}

interface GameHapticsPort {
    fun light()
    fun medium()
    fun heavy()
    fun success()
    fun error()
}

interface GameJuicePort {
    fun shake(magnitude: Float, durationSec: Float = 0.2f)
    fun hitStop(durationMs: Long = 55L)
    fun burst(x: Float, y: Float, color: Int, count: Int = 14)
    fun popup(text: String, x: Float, y: Float, color: Int)
}

interface GameProgressionPort {
    fun getBestScore(gameId: String): Int
    fun getStars(gameId: String, levelId: Int): Int
    fun getTotalStars(gameId: String): Int
    fun recordResult(
        gameId: String,
        score: Int,
        scoreType: ScoreType = ScoreType.POINTS,
        levelId: Int = 1,
        starsEarned: Int = 0,
        won: Boolean = false
    )
}

interface GameAdsPort {
    fun isRewardedReady(): Boolean
    fun showRewarded(placement: String, onReward: () -> Unit, onClosed: () -> Unit = {})
    fun maybeShowInterstitial(roundCompleted: Boolean, onClosed: () -> Unit = {})
}
