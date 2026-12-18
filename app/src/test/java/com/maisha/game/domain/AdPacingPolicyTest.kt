package com.maisha.game.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPacingPolicyTest {

    private val installTime = 1_700_000_000_000L
    private val afterDayOne = installTime + AdPacingPolicy.DAY_ONE_MILLIS + 60_000L

    private fun baseSnapshot(
        nowMillis: Long = afterDayOne,
        installTimestampMillis: Long = installTime,
        totalAgeUps: Int = 21,
        sessionInterstitialCount: Int = 0,
        lastInterstitialShownMillis: Long? = null,
        lastRewardedAdMillis: Long? = null,
        lastDeathAgeUpCount: Int? = null,
        isAdFree: Boolean = false,
        isDuringEvent: Boolean = false,
        isCharacterDead: Boolean = false
    ) = AdPacingSnapshot(
        nowMillis = nowMillis,
        installTimestampMillis = installTimestampMillis,
        totalAgeUps = totalAgeUps,
        sessionInterstitialCount = sessionInterstitialCount,
        lastInterstitialShownMillis = lastInterstitialShownMillis,
        lastRewardedAdMillis = lastRewardedAdMillis,
        lastDeathAgeUpCount = lastDeathAgeUpCount,
        isAdFree = isAdFree,
        isDuringEvent = isDuringEvent,
        isCharacterDead = isCharacterDead
    )

    @Test
    fun adFree_alwaysBlocksInterstitials() {
        val decision = AdPacingPolicy.evaluateInterstitial(baseSnapshot(isAdFree = true))
        assertFalse(decision.shouldShow)
        assertEquals(AdBlockReason.AD_FREE, decision.reason)
    }

    @Test
    fun first20AgeUpsAfterInstall_blocksThrough20AndAllowsAt21() {
        for (ageUp in 1..20) {
            val blocked = AdPacingPolicy.evaluateInterstitial(baseSnapshot(totalAgeUps = ageUp))
            assertFalse("Age-up $ageUp must be blocked", blocked.shouldShow)
            assertEquals(AdBlockReason.INSTALL_AGE_UP_GRACE, blocked.reason)
        }
        val allowed = AdPacingPolicy.evaluateInterstitial(baseSnapshot(totalAgeUps = 21))
        assertTrue(allowed.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, allowed.reason)
    }

    @Test
    fun dayOneGrace_blocksBefore24HoursAndAllowsAt24Hours() {
        val almostOneDay = installTime + AdPacingPolicy.DAY_ONE_MILLIS - 1L
        val blocked = AdPacingPolicy.evaluateInterstitial(baseSnapshot(nowMillis = almostOneDay))
        assertFalse(blocked.shouldShow)
        assertEquals(AdBlockReason.INSTALL_DAY_ONE, blocked.reason)

        val exactOneDay = installTime + AdPacingPolicy.DAY_ONE_MILLIS
        val allowed = AdPacingPolicy.evaluateInterstitial(baseSnapshot(nowMillis = exactOneDay))
        assertTrue(allowed.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, allowed.reason)
    }

    @Test
    fun fourMinuteCooldown_enforcedBetweenInterstitials() {
        val prevShown = afterDayOne
        val tooSoon = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(
                nowMillis = prevShown + AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS - 1L,
                lastInterstitialShownMillis = prevShown
            )
        )
        assertFalse(tooSoon.shouldShow)
        assertEquals(AdBlockReason.INTERSTITIAL_COOLDOWN, tooSoon.reason)

        val ready = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(
                nowMillis = prevShown + AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS,
                lastInterstitialShownMillis = prevShown
            )
        )
        assertTrue(ready.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, ready.reason)
    }

    @Test
    fun sessionCap_blocksAt6InterstitialsPerSession() {
        val fifthAlreadyShown = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(sessionInterstitialCount = 5)
        )
        assertTrue(fifthAlreadyShown.shouldShow)

        val sixthAlreadyShown = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(sessionInterstitialCount = 6)
        )
        assertFalse(sixthAlreadyShown.shouldShow)
        assertEquals(AdBlockReason.SESSION_CAP, sixthAlreadyShown.reason)
    }

    @Test
    fun duringEvent_neverShowsInterstitial() {
        val decision = AdPacingPolicy.evaluateInterstitial(baseSnapshot(isDuringEvent = true))
        assertFalse(decision.shouldShow)
        assertEquals(AdBlockReason.DURING_EVENT, decision.reason)
    }

    @Test
    fun deathAndNextTwoAgeUps_neverShowInterstitials_allowsThirdAgeUpAfterDeath() {
        val onDeath = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 25, isCharacterDead = true, lastDeathAgeUpCount = 25)
        )
        assertFalse(onDeath.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, onDeath.reason)

        val plus1 = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 26, lastDeathAgeUpCount = 25)
        )
        assertFalse(plus1.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, plus1.reason)

        val plus2 = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 27, lastDeathAgeUpCount = 25)
        )
        assertFalse(plus2.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, plus2.reason)

        val plus3 = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 28, lastDeathAgeUpCount = 25)
        )
        assertTrue(plus3.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, plus3.reason)
    }

    @Test
    fun rewardedAdCooldown_blocksFor10MinutesAfterRewardedAd() {
        val rewardedAt = afterDayOne
        val tooSoon = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(
                nowMillis = rewardedAt + AdPacingPolicy.REWARDED_GRACE_MILLIS - 1L,
                lastRewardedAdMillis = rewardedAt
            )
        )
        assertFalse(tooSoon.shouldShow)
        assertEquals(AdBlockReason.REWARDED_COOLDOWN, tooSoon.reason)

        val ready = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(
                nowMillis = rewardedAt + AdPacingPolicy.REWARDED_GRACE_MILLIS,
                lastRewardedAdMillis = rewardedAt
            )
        )
        assertTrue(ready.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, ready.reason)
    }
}
