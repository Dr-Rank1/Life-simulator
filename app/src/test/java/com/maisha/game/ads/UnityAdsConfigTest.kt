package com.maisha.game.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnityAdsConfigTest {

    @Test
    fun `unity ads default configuration targets Android Game ID and standard placements`() {
        assertEquals("6237472", AdUnitConfig.GAME_ID)
        assertEquals("Interstitial_Android", AdUnitConfig.INTERSTITIAL)
        assertEquals("Rewarded_Android", AdUnitConfig.REWARDED)
        assertEquals("Banner_Android", AdUnitConfig.BANNER)
        assertTrue(AdUnitConfig.isSdkConfigured)
        assertTrue(AdUnitConfig.isInterstitialEnabled)
        assertTrue(AdUnitConfig.isRewardedEnabled)
        assertTrue(AdUnitConfig.isBannerEnabled)
        assertTrue(AdUnitConfig.areAdsGloballyEnabled)
    }

    @Test
    fun `session ad tracker permits second wind once per session`() {
        val tracker = SessionAdTracker()
        assertTrue(tracker.canShowSecondWindOffer())
        tracker.markSecondWindOfferUsed()
        assertFalse(tracker.canShowSecondWindOffer())
    }
}
