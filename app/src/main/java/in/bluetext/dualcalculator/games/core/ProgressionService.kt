package `in`.bluetext.dualcalculator.games.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Single source of truth for Game Center progression backed by dc_native_games prefs.
 * Migrates safely without reducing any existing XP, coins, level, or best scores.
 */
class ProgressionService(
    context: Context? = null,
    private val prefs: SharedPreferences = context!!.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    private val afterResult: () -> Unit = {}
) : GameProgressionPort {

    init {
        migrateIfNeeded()
    }

    fun migrateIfNeeded() {
        if (prefs.getBoolean(KEY_MIGRATED, false)) return
        // Preserve existing best_<id>, xp, coins, played intact; only write migration marker.
        val existingXp = prefs.getInt("xp", 0).coerceAtLeast(0)
        val existingCoins = prefs.getInt("coins", 0).coerceAtLeast(0)
        val existingPlayed = prefs.getInt("played", 0).coerceAtLeast(0)
        prefs.edit()
            .putInt("xp", existingXp)
            .putInt("coins", existingCoins)
            .putInt("played", existingPlayed)
            .putBoolean(KEY_MIGRATED, true)
            .apply()
    }

    override fun getBestScore(gameId: String): Int = prefs.getInt("best_$gameId", 0)
    fun getXp(): Int = prefs.getInt("xp", 0)
    fun getCoins(): Int = prefs.getInt("coins", 0)
    fun getLevel(): Int = (getXp() / 100) + 1
    fun getGamesPlayed(): Int = prefs.getInt("played", 0)

    override fun getStars(gameId: String, levelId: Int): Int =
        prefs.getInt("stars_${gameId}_$levelId", 0)

    override fun getTotalStars(gameId: String): Int =
        prefs.getInt("total_stars_$gameId", 0)

    fun getAllTotalStars(gameIds: List<String>): Int =
        gameIds.sumOf { getTotalStars(it) }

    fun getGameStats(gameId: String): GameStats = GameStats(
        gameId = gameId,
        played = prefs.getInt("played_$gameId", 0),
        best = getBestScore(gameId),
        wins = prefs.getInt("wins_$gameId", 0),
        totalStars = getTotalStars(gameId),
        timePlayedSec = prefs.getLong("time_sec_$gameId", 0L)
    )

    fun recordTimePlayed(gameId: String, seconds: Long) {
        if (seconds <= 0L) return
        val cur = prefs.getLong("time_sec_$gameId", 0L)
        prefs.edit().putLong("time_sec_$gameId", cur + seconds).apply()
    }

    fun recordResultWithReward(
        gameId: String,
        score: Int,
        scoreType: ScoreType = ScoreType.POINTS,
        levelId: Int = 1,
        starsEarned: Int = -1,
        won: Boolean = false,
        levelCompleted: Boolean = false,
        round: RoundCredit? = null
    ): RewardResult {
        val prevBest = getBestScore(gameId)
        val isNewBest = if (scoreType == ScoreType.TIME || scoreType == ScoreType.MOVES)
            won && score > 0 && (prevBest == 0 || score < prevBest) else score > prevBest
        val lvlDef = LevelRegistry.getLevel(gameId, levelId)
        val resolvedStars = if (starsEarned >= 0) starsEarned.coerceIn(0, 3)
        else RewardCalculator.inferStars(scoreType, score, lvlDef, won)

        val winning = won || (scoreType == ScoreType.WINS && score > 0)
        val first = round?.played != true
        val firstWin = winning && round?.won != true
        val total = RewardCalculator.calculate(
            scoreType = scoreType,
            score = score,
            starsEarned = resolvedStars,
            won = winning,
            levelCompleted = levelCompleted || resolvedStars > 0,
            isNewBest = isNewBest || round?.best == true
        )
        val earnedStars = (total.stars - (round?.stars ?: 0)).coerceAtLeast(0)
        val firstBest = isNewBest && round?.best != true
        val reward = round?.settle(total, winning, isNewBest) ?: total

        val prevStars = getStars(gameId, levelId)
        val deltaStars = (reward.stars - prevStars).coerceAtLeast(0)
        prefs.edit().apply {
            if (isNewBest) putInt("best_$gameId", score)
            putInt("xp", getXp() + reward.xp)
            putInt("coins", getCoins() + reward.coins)
            if (first) {
                putInt("played", getGamesPlayed() + 1)
                putInt("played_$gameId", prefs.getInt("played_$gameId", 0) + 1)
            }
            if (firstWin) {
                putInt("wins_$gameId", prefs.getInt("wins_$gameId", 0) + 1)
            }
            if (deltaStars > 0) {
                putInt("stars_${gameId}_$levelId", reward.stars)
                putInt("total_stars_$gameId", getTotalStars(gameId) + deltaStars)
            }
            DailyService.recordActivity(prefs, firstWin, earnedStars, firstBest, firstPlay = first, editor = this)
            apply()
        }
        afterResult()
        return reward
    }

    override fun recordResult(
        gameId: String, score: Int, scoreType: ScoreType,
        levelId: Int, starsEarned: Int, won: Boolean
    ) {
        recordResultWithReward(gameId, score, scoreType, levelId, starsEarned, won)
    }

    fun grantBonus(xp: Int, coins: Int) {
        prefs.edit()
            .putInt("xp", getXp() + xp.coerceAtLeast(0))
            .putInt("coins", getCoins() + coins.coerceAtLeast(0))
            .apply()
    }

    fun spendCoins(amount: Int, reason: String = "spend"): Boolean {
        if (amount <= 0) return true
        val cur = getCoins()
        if (cur < amount) return false
        prefs.edit().putInt("coins", cur - amount).putInt("last_spend_amt", amount)
            .putString("last_spend_reason", reason).apply()
        return true
    }

    fun ownsCosmetic(id: String): Boolean =
        id == "default" || (prefs.getStringSet("owned_cosmetics", emptySet())?.contains(id) == true)

    fun buyCosmetic(item: CosmeticItem): Boolean {
        if (ownsCosmetic(item.id)) return true
        if (!spendCoins(item.cost, "cosmetic_${item.id}")) return false
        val next = (prefs.getStringSet("owned_cosmetics", emptySet()) ?: emptySet()).toMutableSet()
        next.add(item.id)
        prefs.edit().putStringSet("owned_cosmetics", next).apply()
        return true
    }

    fun selectedSkin(slot: String): String = prefs.getString("skin_$slot", "default") ?: "default"
    fun selectSkin(slot: String, id: String) {
        if (ownsCosmetic(id)) prefs.edit().putString("skin_$slot", id).apply()
    }

    companion object {
        const val PREFS_NAME = "dc_native_games"
        const val KEY_MIGRATED = "prog_migrated_v1"

        val DEFAULT_COSMETICS = listOf(
            CosmeticItem("default", "bird", "Sunny", "🐤", 0),
            CosmeticItem("bird_phoenix", "bird", "Phoenix", "🔥", 40),
            CosmeticItem("bird_mint", "bird", "Mint Jet", "🦋", 60),
            CosmeticItem("default", "block", "Classic", "🧱", 0),
            CosmeticItem("block_neon", "block", "Neon", "✨", 40),
            CosmeticItem("block_pastel", "block", "Pastel", "🍬", 60),
            CosmeticItem("default", "tile", "Warm", "2️⃣", 0),
            CosmeticItem("tile_ocean", "tile", "Ocean", "🌊", 40),
            CosmeticItem("tile_sunset", "tile", "Sunset", "🌅", 60),
            CosmeticItem("default", "ball", "Cyan Core", "🔵", 0),
            CosmeticItem("ball_solar", "ball", "Solar", "🟠", 45),
            CosmeticItem("ball_void", "ball", "Void", "🟣", 65),
            CosmeticItem("default", "keys", "Aurora", "", 0),
            CosmeticItem("keys_rose", "keys", "Rose", "", 50),
            CosmeticItem("keys_jade", "keys", "Jade", "", 70)
        )
    }
}
