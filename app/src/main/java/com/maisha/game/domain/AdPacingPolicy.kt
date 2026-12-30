package com.maisha.game.domain

import kotlin.math.max

/**
 * Pure-Kotlin wall clock abstraction so ad pacing rules can be unit-tested deterministically.
 */
fun interface AdClock {
    fun nowMillis(): Long
}

/** Default production clock backed by UTC wall time. */
object SystemAdClock : AdClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}

/**
 * Explicit reason returned by [AdPacingPolicy.evaluateInterstitial] so callers and tests
 * know whether an interstitial was permitted or why it was held back.
 */
enum class AdBlockReason {
    ALLOWED,
    AD_FREE,
    INSTALL_AGE_UP_GRACE,
    INSTALL_DAY_ONE,
    INTERSTITIAL_COOLDOWN,
    SESSION_CAP,
    DURING_EVENT,
    NEAR_DEATH,
    REWARDED_COOLDOWN
}

data class AdPacingSnapshot(
    val nowMillis: Long,
    val installTimestampMillis: Long,
    val totalAgeUps: Int,
    val sessionInterstitialCount: Int,
    val lastInterstitialShownMillis: Long?,
    val lastRewardedAdMillis: Long?,
    val lastDeathAgeUpCount: Int?,
    val isAdFree: Boolean = false,
    val isDuringEvent: Boolean = false,
    val isCharacterDead: Boolean = false
)

data class AdPacingDecision(
    val shouldShow: Boolean,
    val reason: AdBlockReason
)

/**
 * Player-friendly interstitial pacing policy replacing the old fixed every-5-age-ups rule.
 *
 * Retention first: new players are never interrupted during their first days.
 *
 * All rules are enforced together:
 * 1. Honor the Dynasty Ad-Free unlock.
 * 2. No interstitials for the first 40 age-ups after install (`totalAgeUps <= 40`).
 * 3. No interstitials during the first 3 days after install (`now - installTimestamp < 72 hours`).
 * 4. Never show during an unresolved life event / modal dilemma.
 * 5. Never show at death or within 3 age-ups after a character death (`ageUpsSinceDeath < 3`).
 * 6. Never show within 10 minutes after a completed rewarded ad.
 * 7. At least 8 minutes between interstitials, and at most 3 interstitials per app session.
 */
object AdPacingPolicy {
    const val INSTALL_AGE_UP_GRACE = 40
    const val INSTALL_GRACE_MILLIS = 3L * 24L * 60L * 60L * 1000L
    const val INTERSTITIAL_COOLDOWN_MILLIS = 8L * 60L * 1000L
    const val REWARDED_GRACE_MILLIS = 10L * 60L * 1000L
    const val MAX_INTERSTITIALS_PER_SESSION = 3
    const val DEATH_PROXIMITY_AGE_UPS = 3

    /** True while a brand-new install is still inside its ad-free welcome window (time based). */
    fun isInstallGraceActive(nowMillis: Long, installTimestampMillis: Long, totalAgeUps: Int): Boolean =
        totalAgeUps <= INSTALL_AGE_UP_GRACE ||
            max(0L, nowMillis - installTimestampMillis) < INSTALL_GRACE_MILLIS

    fun evaluateInterstitial(snapshot: AdPacingSnapshot): AdPacingDecision {
        if (snapshot.isAdFree) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.AD_FREE)
        }
        if (snapshot.totalAgeUps <= INSTALL_AGE_UP_GRACE) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.INSTALL_AGE_UP_GRACE)
        }
        val millisSinceInstall = max(0L, snapshot.nowMillis - snapshot.installTimestampMillis)
        if (millisSinceInstall < INSTALL_GRACE_MILLIS) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.INSTALL_DAY_ONE)
        }
        if (snapshot.isDuringEvent) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.DURING_EVENT)
        }
        val lastDeathAgeUp = snapshot.lastDeathAgeUpCount
        val withinDeathWindow = snapshot.isCharacterDead ||
            (lastDeathAgeUp != null && (snapshot.totalAgeUps - lastDeathAgeUp) < DEATH_PROXIMITY_AGE_UPS)
        if (withinDeathWindow) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.NEAR_DEATH)
        }
        if (snapshot.sessionInterstitialCount >= MAX_INTERSTITIALS_PER_SESSION) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.SESSION_CAP)
        }
        val lastRewarded = snapshot.lastRewardedAdMillis
        if (lastRewarded != null && max(0L, snapshot.nowMillis - lastRewarded) < REWARDED_GRACE_MILLIS) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.REWARDED_COOLDOWN)
        }
        val lastInterstitial = snapshot.lastInterstitialShownMillis
        if (lastInterstitial != null &&
            max(0L, snapshot.nowMillis - lastInterstitial) < INTERSTITIAL_COOLDOWN_MILLIS
        ) {
            return AdPacingDecision(shouldShow = false, reason = AdBlockReason.INTERSTITIAL_COOLDOWN)
        }
        return AdPacingDecision(shouldShow = true, reason = AdBlockReason.ALLOWED)
    }
}
