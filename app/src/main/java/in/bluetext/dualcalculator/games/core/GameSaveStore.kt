package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Per-game JSON state store allowing unfinished games/levels to resume after app restart.
 */
class GameSaveStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(gameId: String, stateJson: String) {
        if (stateJson.isEmpty()) {
            clear(gameId)
            return
        }
        prefs.edit().putString(keyFor(gameId), stateJson).apply()
    }

    fun load(gameId: String): String? = prefs.getString(keyFor(gameId), null)

    fun hasSave(gameId: String): Boolean = !load(gameId).isNullOrEmpty()

    fun clear(gameId: String) {
        prefs.edit().remove(keyFor(gameId)).apply()
    }

    fun saveSession(gameId: String, session: GameSession) {
        val state = runCatching { session.saveState() }.getOrDefault("")
        if (state.isNotEmpty()) save(gameId, state)
    }

    fun restoreSession(gameId: String, session: GameSession): Boolean {
        val state = load(gameId) ?: return false
        return runCatching {
            session.restoreState(state)
            true
        }.getOrDefault(false)
    }

    private fun keyFor(gameId: String) = "save_$gameId"

    companion object {
        private const val PREFS_NAME = "dc_game_saves"
    }
}
