package `in`.bluetext.dualcalculator.games.core

import android.app.Activity
import `in`.bluetext.dualcalculator.GameDef

/**
 * Single dependency bundle passed into every game hosted by the Game Center.
 */
class GameContext internal constructor(
    val activity: Activity,
    internal val gameDef: GameDef,
    val audio: GameAudioPort,
    val haptics: GameHapticsPort,
    val juice: GameJuicePort,
    val progression: GameProgressionPort,
    val ads: GameAdsPort,
    val saveStore: GameSaveStore,
    val settings: () -> GameSettings
) {
    val round = RoundCredit()
    val gameId: String get() = gameDef.id
    val category: String get() = gameDef.category
    val scoreType: ScoreType get() = gameDef.scoreType
    val isSoundOn: () -> Boolean = { settings().soundOn }
    val onScore: (String, Int) -> Unit = { id, score ->
        progression.recordResult(
            gameId = id,
            score = score,
            scoreType = gameDef.scoreType,
            won = gameDef.scoreType == ScoreType.WINS && score > 0
        )
    }

    fun levels(): List<LevelDef> = LevelRegistry.getLevels(gameDef.id)
}
