package com.maisha.game.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPacingPolicyTest {

    private val installTime = 1_700_000_000_000L
    private val afterDayOne = installTime + AdPacingPolicy.INSTALL_GRACE_MILLIS + 60_000L

    private fun baseSnapshot(
        nowMillis: Long = afterDayOne,
        installTimestampMillis: Long = installTime,
        totalAgeUps: Int = 41,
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
    fun first40AgeUpsAfterInstall_blocksThrough40AndAllowsAt41() {
        for (ageUp in 1..40) {
            val blocked = AdPacingPolicy.evaluateInterstitial(baseSnapshot(totalAgeUps = ageUp))
            assertFalse("Age-up $ageUp must be blocked", blocked.shouldShow)
            assertEquals(AdBlockReason.INSTALL_AGE_UP_GRACE, blocked.reason)
        }
        val allowed = AdPacingPolicy.evaluateInterstitial(baseSnapshot(totalAgeUps = 41))
        assertTrue(allowed.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, allowed.reason)
    }

    @Test
    fun installGrace_blocksBefore72HoursAndAllowsAt72Hours() {
        val almostGrace = installTime + AdPacingPolicy.INSTALL_GRACE_MILLIS - 1L
        val blocked = AdPacingPolicy.evaluateInterstitial(baseSnapshot(nowMillis = almostGrace))
        assertFalse(blocked.shouldShow)
        assertEquals(AdBlockReason.INSTALL_DAY_ONE, blocked.reason)

        val exactGrace = installTime + AdPacingPolicy.INSTALL_GRACE_MILLIS
        val allowed = AdPacingPolicy.evaluateInterstitial(baseSnapshot(nowMillis = exactGrace))
        assertTrue(allowed.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, allowed.reason)
    }

    @Test
    fun eightMinuteCooldown_enforcedBetweenInterstitials() {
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
    fun sessionCap_blocksAt3InterstitialsPerSession() {
        val secondAlreadyShown = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(sessionInterstitialCount = 2)
        )
        assertTrue(secondAlreadyShown.shouldShow)

        val thirdAlreadyShown = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(sessionInterstitialCount = 3)
        )
        assertFalse(thirdAlreadyShown.shouldShow)
        assertEquals(AdBlockReason.SESSION_CAP, thirdAlreadyShown.reason)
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
            baseSnapshot(totalAgeUps = 45, isCharacterDead = true, lastDeathAgeUpCount = 45)
        )
        assertFalse(onDeath.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, onDeath.reason)

        val plus1 = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 46, lastDeathAgeUpCount = 45)
        )
        assertFalse(plus1.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, plus1.reason)

        val plus2 = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 47, lastDeathAgeUpCount = 45)
        )
        assertFalse(plus2.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, plus2.reason)

        val plus3 = AdPacingPolicy.evaluateInterstitial(
            baseSnapshot(totalAgeUps = 48, lastDeathAgeUpCount = 45)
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
