package com.maisha.game.feedback

import android.app.Activity
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory
import com.maisha.game.data.local.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

/**
 * Pure gating rules for prompting Google Play In-App Review:
 * - Never on the user's first session (`sessionCount < 2`)
 * - Never after character death (`!characterAlive`)
 * - Never immediately after a negative life event (`recentNegativeEvent`)
 * - At most once every [REVIEW_COOLDOWN_DAYS] (90 days)
 */
object ReviewEligibilityPolicy {
    const val MIN_SESSIONS_REQUIRED = 2
    const val REVIEW_COOLDOWN_DAYS = 90L
    const val REVIEW_COOLDOWN_MS = REVIEW_COOLDOWN_DAYS * 24L * 60L * 60L * 1000L

    fun isEligible(
        sessionCount: Int,
        lastPromptTimestampMs: Long,
        nowMs: Long,
        characterAlive: Boolean,
        recentNegativeEvent: Boolean
    ): Boolean {
        if (sessionCount < MIN_SESSIONS_REQUIRED) return false
        if (!characterAlive || recentNegativeEvent) return false
        if (lastPromptTimestampMs > 0L && (nowMs - lastPromptTimestampMs) < REVIEW_COOLDOWN_MS) {
            return false
        }
        return true
    }
}

@Singleton
class PlayReviewManager private constructor(
    private val settingsRepository: SettingsRepository,
    private val clockMs: () -> Long
) {
    @Inject
    constructor(settingsRepository: SettingsRepository) : this(
        settingsRepository = settingsRepository,
        clockMs = System::currentTimeMillis
    )

    suspend fun requestReviewIfEligible(
        activity: Activity,
        characterAlive: Boolean,
        recentNegativeEvent: Boolean
    ): Boolean {
        val (sessions, lastPromptMs) = settingsRepository.reviewEligibilitySnapshot()
        val nowMs = clockMs()
        if (!ReviewEligibilityPolicy.isEligible(
                sessionCount = sessions,
                lastPromptTimestampMs = lastPromptMs,
                nowMs = nowMs,
                characterAlive = characterAlive,
                recentNegativeEvent = recentNegativeEvent
            )
        ) {
            return false
        }

        return runCatching {
            val reviewManager = ReviewManagerFactory.create(activity)
            val reviewInfo = reviewManager.requestReviewFlow().await()
            reviewManager.launchReviewFlow(activity, reviewInfo).await()
            settingsRepository.recordReviewPromptShown(nowMs)
            true
        }.onFailure { err ->
            Log.w(TAG, "Play In-App Review flow unavailable: ${err.message}")
        }.getOrDefault(false)
    }

    companion object {
        private const val TAG = "PlayReviewManager"

        fun forTesting(
            settingsRepository: SettingsRepository,
            clockMs: () -> Long
        ): PlayReviewManager = PlayReviewManager(settingsRepository, clockMs)
    }
}
