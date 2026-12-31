package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.games.core.InterstitialCapPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsCapTest {

    @Test
    fun firstGameInSessionIsAlwaysBlocked() {
        val cap = InterstitialCapPolicy(initialLastShownMs = 0L, initialRoundsSinceShown = 10)
        cap.recordRoundCompleted()
        assertFalse(cap.shouldShow(nowMs = 1_000_000L, removeAds = false))
    }

    @Test
    fun requiresAtLeastThreeCompletedRounds() {
        val cap = InterstitialCapPolicy()
        cap.recordRoundCompleted()
        cap.recordRoundCompleted()
        assertFalse(cap.shouldShow(nowMs = 1_000_000L, removeAds = false))
        cap.recordRoundCompleted()
        assertTrue(cap.shouldShow(nowMs = 1_000_000L, removeAds = false))
    }

    @Test
    fun enforcesThreeMinuteCooldown() {
        val cap = InterstitialCapPolicy()
        repeat(3) { cap.recordRoundCompleted() }
        val t0 = 500_000L
        assertTrue(cap.shouldShow(nowMs = t0, removeAds = false))
        cap.recordShown(t0)
        assertEquals(0, cap.roundsSinceShown)
        repeat(3) { cap.recordRoundCompleted() }
        assertFalse(cap.shouldShow(nowMs = t0 + InterstitialCapPolicy.MIN_INTERVAL_MS - 1L, removeAds = false))
        assertTrue(cap.shouldShow(nowMs = t0 + InterstitialCapPolicy.MIN_INTERVAL_MS, removeAds = false))
    }

    @Test
    fun removeAdsBlocksInterstitial() {
        val cap = InterstitialCapPolicy()
        repeat(5) { cap.recordRoundCompleted() }
        assertFalse(cap.shouldShow(nowMs = 1_000_000L, removeAds = true))
    }

    @Test
    fun persistedStateRestoresCooldownAndRounds() {
        val t0 = 200_000L
        val cap = InterstitialCapPolicy(initialLastShownMs = t0, initialRoundsSinceShown = 2)
        // Two rounds in new session so first-game gate is satisfied and roundsSinceShown becomes 4
        cap.recordRoundCompleted()
        cap.recordRoundCompleted()
        assertFalse(cap.shouldShow(nowMs = t0 + 60_000L, removeAds = false))
        assertTrue(cap.shouldShow(nowMs = t0 + 180_000L, removeAds = false))
    }
}
