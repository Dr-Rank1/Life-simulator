// app/src/main/java/com/maisha/game/ads/AdFrequencyController.kt
package com.maisha.game.ads

import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.domain.AdBlockReason
import com.maisha.game.domain.AdClock
import com.maisha.game.domain.AdPacingDecision
import com.maisha.game.domain.AdPacingPolicy
import com.maisha.game.domain.AdPacingSnapshot
import com.maisha.game.domain.SystemAdClock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates persistent install metrics, session ad counters, and [AdPacingPolicy]
 * to enforce fair, predictable interstitial and rewarded ad spacing.
 */
@Singleton
class AdFrequencyController @Inject constructor(
    private val metaBonusRepository: MetaBonusRepository,
    private val sessionAdTracker: SessionAdTracker,
    private val clock: AdClock
) {
    /** Convenience constructor preserving call compatibility for lightweight unit/Robolectric tests. */
    constructor(metaBonusRepository: MetaBonusRepository) : this(
        metaBonusRepository = metaBonusRepository,
        sessionAdTracker = SessionAdTracker(),
        clock = SystemAdClock
    )

    suspend fun evaluateAgeUpInterstitial(
        isDuringEvent: Boolean = false,
        isCharacterDead: Boolean = false,
        isAdFree: Boolean = false
    ): AdPacingDecision {
        val nowMillis = clock.nowMillis()
        val installMillis = metaBonusRepository.getOrInitInstallTimestampMillis(nowMillis)
        val totalAgeUps = metaBonusRepository.incrementAgeUpCount()
        if (isCharacterDead) {
            metaBonusRepository.setLastDeathAgeUpCount(totalAgeUps)
        }
        val lastDeathAgeUpCount = metaBonusRepository.getLastDeathAgeUpCount()

        val decision = AdPacingPolicy.evaluateInterstitial(
            AdPacingSnapshot(
                nowMillis = nowMillis,
                installTimestampMillis = installMillis,
                totalAgeUps = totalAgeUps,
                sessionInterstitialCount = sessionAdTracker.currentSessionInterstitialCount(),
                lastInterstitialShownMillis = sessionAdTracker.lastInterstitialShownAtMillis(),
                lastRewardedAdMillis = sessionAdTracker.lastRewardedCompletedAtMillis(),
                lastDeathAgeUpCount = lastDeathAgeUpCount,
                isAdFree = isAdFree,
                isDuringEvent = isDuringEvent,
                isCharacterDead = isCharacterDead
            )
        )
        if (decision.shouldShow) {
            sessionAdTracker.recordInterstitialShown(nowMillis)
        }
        return decision
    }

    suspend fun recordAgeUpAndShouldShowInterstitial(
        isDuringEvent: Boolean = false,
        isCharacterDead: Boolean = false,
        isAdFree: Boolean = false
    ): Boolean = evaluateAgeUpInterstitial(
        isDuringEvent = isDuringEvent,
        isCharacterDead = isCharacterDead,
        isAdFree = isAdFree
    ).shouldShow

    /** Re-evaluates without incrementing age-up count (e.g. before releasing a deferred slot). */
    suspend fun canReleaseDeferredInterstitial(
        isDuringEvent: Boolean = false,
        isCharacterDead: Boolean = false,
        isAdFree: Boolean = false
    ): AdPacingDecision {
        val nowMillis = clock.nowMillis()
        val installMillis = metaBonusRepository.getOrInitInstallTimestampMillis(nowMillis)
        val totalAgeUps = metaBonusRepository.getAgeUpCount()
        val lastDeathAgeUpCount = metaBonusRepository.getLastDeathAgeUpCount()

        val decision = AdPacingPolicy.evaluateInterstitial(
            AdPacingSnapshot(
                nowMillis = nowMillis,
                installTimestampMillis = installMillis,
                totalAgeUps = totalAgeUps,
                sessionInterstitialCount = sessionAdTracker.currentSessionInterstitialCount(),
                lastInterstitialShownMillis = sessionAdTracker.lastInterstitialShownAtMillis(),
                lastRewardedAdMillis = sessionAdTracker.lastRewardedCompletedAtMillis(),
                lastDeathAgeUpCount = lastDeathAgeUpCount,
                isAdFree = isAdFree,
                isDuringEvent = isDuringEvent,
                isCharacterDead = isCharacterDead
            )
        )
        if (decision.shouldShow) {
            sessionAdTracker.recordInterstitialShown(nowMillis)
        }
        return decision
    }

    /** True while the install is in its ad-free welcome window (no banners or interstitials). */
    suspend fun isNewPlayerGraceActive(): Boolean {
        val nowMillis = clock.nowMillis()
        val installMillis = metaBonusRepository.getOrInitInstallTimestampMillis(nowMillis)
        return AdPacingPolicy.isInstallGraceActive(
            nowMillis = nowMillis,
            installTimestampMillis = installMillis,
            totalAgeUps = metaBonusRepository.getAgeUpCount()
        )
    }

    fun recordRewardedAdCompleted() {
        sessionAdTracker.recordRewardedCompleted(clock.nowMillis())
    }

    suspend fun recordDeathWithoutAgeUp() {
        val count = metaBonusRepository.getAgeUpCount()
        metaBonusRepository.setLastDeathAgeUpCount(count)
    }

    fun lastDecisionAllows(decision: AdPacingDecision): Boolean =
        decision.shouldShow && decision.reason == AdBlockReason.ALLOWED
}
