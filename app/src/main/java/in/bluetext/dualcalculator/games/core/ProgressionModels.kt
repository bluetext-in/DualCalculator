package `in`.bluetext.dualcalculator.games.core

data class RewardResult(
    val xp: Int,
    val coins: Int,
    val stars: Int,
    val tier: String
)

data class GameStats(
    val gameId: String,
    val played: Int,
    val best: Int,
    val wins: Int,
    val totalStars: Int,
    val timePlayedSec: Long
)

data class CosmeticItem(
    val id: String,
    val slot: String,
    val label: String,
    val icon: String,
    val cost: Int
)

/**
 * Normalised reward formula replacing raw score/2 so win-based, move-based, time-based,
 * and high-scoring endless games all progress at a balanced rate.
 */
object RewardCalculator {

    fun calculate(
        scoreType: ScoreType,
        score: Int,
        starsEarned: Int,
        won: Boolean,
        levelCompleted: Boolean,
        isNewBest: Boolean
    ): RewardResult {
        val clampedStars = starsEarned.coerceIn(0, 3)
        val baseXp = when (scoreType) {
            ScoreType.WINS -> if (won) 28 else 8
            ScoreType.MOVES -> if (clampedStars > 0 || levelCompleted) 20 else 6
            ScoreType.TIME -> if (clampedStars > 0 || levelCompleted) 22 else 6
            ScoreType.POINTS -> when {
                clampedStars >= 3 -> 26
                clampedStars == 2 -> 20
                clampedStars == 1 -> 14
                score > 0 -> 8
                else -> 4
            }
        }
        val starXp = clampedStars * 10
        val clearXp = if (levelCompleted) 12 else 0
        val bestXp = if (isNewBest && score > 0) 10 else 0
        val totalXp = (baseXp + starXp + clearXp + bestXp).coerceIn(4, 90)

        val baseCoins = when (scoreType) {
            ScoreType.WINS -> if (won) 12 else 3
            else -> if (clampedStars > 0 || levelCompleted) 6 else 2
        }
        val totalCoins = (baseCoins + clampedStars * 5 + if (isNewBest && score > 0) 5 else 0).coerceIn(2, 40)

        val tier = when {
            clampedStars >= 3 -> "Gold"
            clampedStars == 2 -> "Silver"
            clampedStars == 1 || won -> "Bronze"
            else -> "Played"
        }
        return RewardResult(totalXp, totalCoins, clampedStars, tier)
    }

    /** Maps a raw legacy score into 0–3 stars using LevelDef thresholds or safe fallbacks. */
    fun inferStars(scoreType: ScoreType, score: Int, levelDef: LevelDef?, won: Boolean): Int {
        if (levelDef != null) {
            val lower = (scoreType == ScoreType.MOVES || scoreType == ScoreType.TIME)
            return levelDef.starsForScore(score, lowerIsBetter = lower)
        }
        return when (scoreType) {
            ScoreType.WINS -> if (won || score > 0) 3 else 0
            ScoreType.MOVES -> when { score in 1..20 -> 3; score in 21..40 -> 2; score > 40 -> 1; else -> 0 }
            ScoreType.TIME -> when { score in 1..45 -> 3; score in 46..120 -> 2; score > 120 -> 1; else -> 0 }
            ScoreType.POINTS -> when { score >= 500 -> 3; score >= 150 -> 2; score >= 25 -> 1; else -> 0 }
        }
    }
}
