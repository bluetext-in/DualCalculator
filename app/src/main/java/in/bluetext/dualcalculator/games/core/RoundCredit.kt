package `in`.bluetext.dualcalculator.games.core

/** Retry starts a new credit. A rewarded continuation only earns improvements. */
class RoundCredit {
    internal var played = false
        private set
    internal var won = false
        private set
    internal var best = false
        private set
    internal var stars = 0
        private set
    private var xp = 0
    private var coins = 0

    fun reset() {
        played = false
        won = false
        best = false
        stars = 0
        xp = 0
        coins = 0
    }

    internal fun settle(reward: RewardResult, win: Boolean, improved: Boolean): RewardResult {
        val delta = reward.copy(xp = (reward.xp - xp).coerceAtLeast(0), coins = (reward.coins - coins).coerceAtLeast(0))
        played = true
        won = won || win
        best = best || improved
        stars = maxOf(stars, reward.stars)
        xp += delta.xp
        coins += delta.coins
        return delta
    }
}
