package `in`.bluetext.dualcalculator.games.core

/**
 * Pure Kotlin frequency-cap state machine for interstitial ads.
 * Rules:
 *  - never on the first completed game of a session
 *  - at most once per 3 minutes (180_000 ms)
 *  - at most once per 3 completed rounds
 *  - never when removeAds is true
 */
class InterstitialCapPolicy(
    initialLastShownMs: Long = 0L,
    initialRoundsSinceShown: Int = 0
) {
    var lastShownMs: Long = initialLastShownMs
        private set
    var roundsSinceShown: Int = initialRoundsSinceShown
        private set
    var sessionCompletedRounds: Int = 0
        private set

    fun recordRoundCompleted() {
        sessionCompletedRounds++
        roundsSinceShown++
    }

    fun shouldShow(nowMs: Long, removeAds: Boolean): Boolean {
        if (removeAds) return false
        if (sessionCompletedRounds <= 1) return false
        if (roundsSinceShown < MIN_ROUNDS) return false
        if (lastShownMs > 0L && (nowMs - lastShownMs) < MIN_INTERVAL_MS) return false
        return true
    }

    fun recordShown(nowMs: Long) {
        lastShownMs = nowMs
        roundsSinceShown = 0
    }

    companion object {
        const val MIN_INTERVAL_MS = 180_000L
        const val MIN_ROUNDS = 3
    }
}
