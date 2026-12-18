// app/src/main/java/com/maisha/game/ads/SessionAdTracker.kt
package com.maisha.game.ads

import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory per-app-session tracker for ad offers and frequency caps.
 */
@Singleton
class SessionAdTracker @Inject constructor() {

    private var secondWindOfferUsedThisSession = false
    private var outcomeRerollsUsedInLife = 0
    private var sessionInterstitialCount = 0
    private var lastInterstitialShownMillis: Long? = null
    private var lastRewardedCompletedMillis: Long? = null

    fun canShowSecondWindOffer(): Boolean = !secondWindOfferUsedThisSession

    fun markSecondWindOfferUsed() {
        secondWindOfferUsedThisSession = true
    }

    fun currentSessionInterstitialCount(): Int = sessionInterstitialCount

    fun lastInterstitialShownAtMillis(): Long? = lastInterstitialShownMillis

    fun lastRewardedCompletedAtMillis(): Long? = lastRewardedCompletedMillis

    fun recordInterstitialShown(atMillis: Long) {
        sessionInterstitialCount += 1
        lastInterstitialShownMillis = atMillis
    }

    fun recordRewardedCompleted(atMillis: Long) {
        lastRewardedCompletedMillis = atMillis
    }

    fun recordOutcomeRerollUsed() {
        outcomeRerollsUsedInLife += 1
    }

    fun outcomeRerollCount(): Int = outcomeRerollsUsedInLife
}
