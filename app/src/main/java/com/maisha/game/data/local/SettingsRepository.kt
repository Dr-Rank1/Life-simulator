// app/src/main/java/com/maisha/game/data/local/SettingsRepository.kt (modified — notifications + last opened)
package com.maisha.game.data.local

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maisha.game.domain.ContentComfortSettings
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.util.LocaleManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

object OnboardingTips {
    const val FAMILY_DATING = "family_dating"
    const val FAMILY_DETAIL = "family_detail"
    const val FIRST_DEATH_ACHIEVEMENTS = "first_death_achievements"
    const val YEAR_QUESTS = "year_quests"
    const val LEISURE = "leisure_intro"
    const val ASSETS_MARKETS = "assets_markets"

    const val TOUR_AGE_UP = "tour_age_up"
    const val TOUR_STAT_ORBS = "tour_stat_orbs"
    const val TOUR_ACTIONS_TAB = "tour_actions_tab"
    const val TOUR_FIRST_EVENT = "tour_first_event"

    val GUIDED_TOUR_IDS: Set<String> = setOf(
        TOUR_AGE_UP,
        TOUR_STAT_ORBS,
        TOUR_ACTIONS_TAB,
        TOUR_FIRST_EVENT
    )
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maisha_settings"
)

/**
 * App-wide preferences via DataStore (not per slot).
 *
 * Sound, locale, onboarding tips, notification toggles, last-opened slot, etc.
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.settingsDataStore

    private fun preferencesFlow() = dataStore.data.catch { e ->
        Log.e(TAG, "DataStore read failed; using defaults", e)
        emit(emptyPreferences())
    }

    val soundEnabled: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[SOUND_KEY] ?: true
    }

    val musicEnabled: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[MUSIC_ENABLED_KEY] ?: true
    }

    val musicVolume: Flow<Float> = preferencesFlow().map { prefs ->
        (prefs[MUSIC_VOLUME_KEY] ?: 0.70f).coerceIn(0.0f, 1.0f)
    }

    val sfxVolume: Flow<Float> = preferencesFlow().map { prefs ->
        (prefs[SFX_VOLUME_KEY] ?: 1.0f).coerceIn(0.0f, 1.0f)
    }

    val hapticsEnabled: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[HAPTICS_KEY] ?: true
    }

    val language: Flow<String> = preferencesFlow().map { prefs ->
        prefs[LANGUAGE_KEY] ?: LocaleManager.systemDefaultLanguage()
    }

    val hasCompletedOnboarding: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[ONBOARDING_KEY] ?: false
    }

    val onboardingStep: Flow<Int> = preferencesFlow().map { prefs ->
        (prefs[ONBOARDING_STEP_KEY] ?: 0).coerceIn(0, 2)
    }

    val seenTipIds: Flow<Set<String>> = preferencesFlow().map { prefs ->
        prefs[SEEN_TIPS_KEY] ?: emptySet()
    }

    val notificationsEnabled: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[NOTIFICATIONS_KEY] ?: true
    }

    val lastOpenedTimestamp: Flow<Long> = preferencesFlow().map { prefs ->
        prefs[LAST_OPENED_KEY] ?: System.currentTimeMillis()
    }

    val flagEmojiFallbackPreferred: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[FLAG_EMOJI_FALLBACK_KEY] ?: false
    }

    val earnedRibbonIds: Flow<Set<String>> = preferencesFlow().map { prefs ->
        prefs[EARNED_RIBBONS_KEY] ?: emptySet()
    }

    val adPersonalizationConsent: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[AD_PERSONALIZATION_CONSENT_KEY] ?: false
    }

    val underAgeAdRestricted: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[UNDER_AGE_AD_RESTRICTED_KEY] ?: false
    }

    val appSessionCount: Flow<Int> = preferencesFlow().map { prefs ->
        (prefs[APP_SESSION_COUNT_KEY] ?: 0).coerceAtLeast(0)
    }

    val lastReviewPromptTimestampMs: Flow<Long> = preferencesFlow().map { prefs ->
        (prefs[LAST_REVIEW_PROMPT_MS_KEY] ?: 0L).coerceAtLeast(0L)
    }

    val claimedChallengeIds: Flow<Set<String>> = preferencesFlow().map { prefs ->
        prefs[CLAIMED_CHALLENGES_KEY] ?: emptySet()
    }

    val isAdFree: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[AD_FREE_KEY] ?: false
    }

    val isCreatorPass: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[CREATOR_PASS_KEY] ?: false
    }

    val performanceTierSetting: Flow<PerformanceTierSetting> = preferencesFlow().map { prefs ->
        PerformanceTierSetting.fromStorageKey(prefs[VISUAL_QUALITY_KEY])
    }

    val reduceMotion: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[REDUCE_MOTION_KEY] ?: false
    }

    val gyroParallaxEnabled: Flow<Boolean> = preferencesFlow().map { prefs ->
        prefs[GYRO_PARALLAX_KEY] ?: false
    }

    val textScaleMultiplier: Flow<Float> = preferencesFlow().map { prefs ->
        (prefs[TEXT_SCALE_MULTIPLIER_KEY] ?: 1.0f).coerceIn(0.85f, 2.0f)
    }

    val hapticIntensity: Flow<Float> = preferencesFlow().map { prefs ->
        (prefs[HAPTIC_INTENSITY_KEY] ?: 1.0f).coerceIn(0.0f, 1.0f)
    }

    val contentComfort: Flow<ContentComfortSettings> = preferencesFlow().map { prefs ->
        ContentComfortSettings(
            allowViolenceAndCrime = prefs[CONTENT_ALLOW_VIOLENCE_CRIME_KEY] ?: true,
            allowMatureRomance = prefs[CONTENT_ALLOW_MATURE_ROMANCE_KEY] ?: true,
            allowSubstanceUse = prefs[CONTENT_ALLOW_SUBSTANCE_USE_KEY] ?: true,
            allowDeathAndSelfHarm = prefs[CONTENT_ALLOW_DEATH_SELF_HARM_KEY] ?: true
        )
    }

    suspend fun setPerformanceTierSetting(setting: PerformanceTierSetting) {
        dataStore.edit { it[VISUAL_QUALITY_KEY] = setting.storageKey }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        dataStore.edit { it[REDUCE_MOTION_KEY] = enabled }
    }

    suspend fun setGyroParallaxEnabled(enabled: Boolean) {
        dataStore.edit { it[GYRO_PARALLAX_KEY] = enabled }
    }

    suspend fun setTextScaleMultiplier(multiplier: Float) {
        dataStore.edit { it[TEXT_SCALE_MULTIPLIER_KEY] = multiplier.coerceIn(0.85f, 2.0f) }
    }

    suspend fun setHapticIntensity(intensity: Float) {
        dataStore.edit { it[HAPTIC_INTENSITY_KEY] = intensity.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setAllowViolenceAndCrime(allowed: Boolean) {
        dataStore.edit { it[CONTENT_ALLOW_VIOLENCE_CRIME_KEY] = allowed }
    }

    suspend fun setAllowMatureRomance(allowed: Boolean) {
        dataStore.edit { it[CONTENT_ALLOW_MATURE_ROMANCE_KEY] = allowed }
    }

    suspend fun setAllowSubstanceUse(allowed: Boolean) {
        dataStore.edit { it[CONTENT_ALLOW_SUBSTANCE_USE_KEY] = allowed }
    }

    suspend fun setAllowDeathAndSelfHarm(allowed: Boolean) {
        dataStore.edit { it[CONTENT_ALLOW_DEATH_SELF_HARM_KEY] = allowed }
    }

    suspend fun getContentComfortSnapshot(): ContentComfortSettings =
        contentComfort.first()

    suspend fun setAdFree(enabled: Boolean) {
        dataStore.edit { it[AD_FREE_KEY] = enabled }
    }

    suspend fun setCreatorPass(enabled: Boolean) {
        dataStore.edit { it[CREATOR_PASS_KEY] = enabled }
    }

    suspend fun isAdFreeNow(): Boolean = isAdFree.first()
    suspend fun isCreatorPassNow(): Boolean = isCreatorPass.first()

    suspend fun getEarnedRibbonsSnapshot(): Set<String> =
        preferencesFlow().first()[EARNED_RIBBONS_KEY] ?: emptySet()

    suspend fun getClaimedChallengesSnapshot(): Set<String> =
        preferencesFlow().first()[CLAIMED_CHALLENGES_KEY] ?: emptySet()

    suspend fun awardRibbon(ribbonId: String) {
        dataStore.edit { prefs ->
            val current = prefs[EARNED_RIBBONS_KEY] ?: emptySet()
            prefs[EARNED_RIBBONS_KEY] = current + ribbonId
        }
    }

    suspend fun recordChallengeClaimed(challengeId: String) {
        dataStore.edit { prefs ->
            val current = prefs[CLAIMED_CHALLENGES_KEY] ?: emptySet()
            prefs[CLAIMED_CHALLENGES_KEY] = current + challengeId
        }
    }

    fun areSystemNotificationsEnabled(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun notificationsEnabledEffectiveFlow(): Flow<Boolean> =
        notificationsEnabled.map { stored ->
            stored && areSystemNotificationsEnabled()
        }

    suspend fun getLanguageSnapshot(): String =
        language.first()

    suspend fun hasCompletedOnboardingSnapshot(): Boolean = hasCompletedOnboarding.first()

    suspend fun getOnboardingStepSnapshot(): Int = onboardingStep.first()

    suspend fun getSeenTipsSnapshot(): Set<String> = seenTipIds.first()

    suspend fun isNotificationsEnabledNow(): Boolean = notificationsEnabled.first()

    suspend fun hasRecordedFirstAgeUp(): Boolean =
        preferencesFlow().first()[FIRST_AGE_UP_KEY] ?: false

    suspend fun isSoundEnabledNow(): Boolean = soundEnabled.first()

    suspend fun isHapticsEnabledNow(): Boolean = hapticsEnabled.first()

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[SOUND_KEY] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { it[MUSIC_ENABLED_KEY] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        dataStore.edit { it[MUSIC_VOLUME_KEY] = volume.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setSfxVolume(volume: Float) {
        dataStore.edit { it[SFX_VOLUME_KEY] = volume.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS_KEY] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_KEY] = enabled }
    }

    suspend fun setAdPersonalizationConsent(enabled: Boolean) {
        dataStore.edit { it[AD_PERSONALIZATION_CONSENT_KEY] = enabled }
    }

    suspend fun setUnderAgeAdRestricted(restricted: Boolean) {
        dataStore.edit { it[UNDER_AGE_AD_RESTRICTED_KEY] = restricted }
    }

    suspend fun incrementAppSessionCount() {
        dataStore.edit { prefs ->
            val current = prefs[APP_SESSION_COUNT_KEY] ?: 0
            prefs[APP_SESSION_COUNT_KEY] = current + 1
        }
    }

    suspend fun recordReviewPromptShown(timestampMs: Long) {
        dataStore.edit { it[LAST_REVIEW_PROMPT_MS_KEY] = timestampMs }
    }

    suspend fun privacyPreferencesSnapshot(): Pair<Boolean, Boolean> {
        val prefs = preferencesFlow().first()
        return (prefs[AD_PERSONALIZATION_CONSENT_KEY] ?: false) to
            (prefs[UNDER_AGE_AD_RESTRICTED_KEY] ?: false)
    }

    suspend fun reviewEligibilitySnapshot(): Pair<Int, Long> {
        val prefs = preferencesFlow().first()
        return (prefs[APP_SESSION_COUNT_KEY] ?: 0) to
            (prefs[LAST_REVIEW_PROMPT_MS_KEY] ?: 0L)
    }

    suspend fun updateLastOpenedTimestamp() {
        dataStore.edit { it[LAST_OPENED_KEY] = System.currentTimeMillis() }
    }

    suspend fun setFirstAgeUpRecorded() {
        dataStore.edit { it[FIRST_AGE_UP_KEY] = true }
    }

    suspend fun setLanguage(lang: String) {
        val normalized = LocaleManager.normalizeLanguageCode(lang)
        dataStore.edit { it[LANGUAGE_KEY] = normalized }
        LocaleManager.applyLocale(normalized)
    }

    suspend fun setOnboardingStep(step: Int) {
        dataStore.edit { it[ONBOARDING_STEP_KEY] = step.coerceIn(0, 2) }
    }

    suspend fun setOnboardingCompleted() {
        dataStore.edit {
            it[ONBOARDING_KEY] = true
            it[ONBOARDING_STEP_KEY] = 2
        }
    }

    suspend fun markTipSeen(tipId: String) {
        markTipsSeen(listOf(tipId))
    }

    suspend fun markTipsSeen(tipIds: Collection<String>) {
        if (tipIds.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[SEEN_TIPS_KEY] ?: emptySet()
            prefs[SEEN_TIPS_KEY] = current + tipIds
        }
    }

    suspend fun markAllGuidedTourTipsSeen() {
        markTipsSeen(OnboardingTips.GUIDED_TOUR_IDS)
    }

    suspend fun resetGuidedTourTips() {
        dataStore.edit { prefs ->
            val current = prefs[SEEN_TIPS_KEY] ?: emptySet()
            prefs[SEEN_TIPS_KEY] = current - OnboardingTips.GUIDED_TOUR_IDS
        }
    }

    suspend fun isFlagEmojiFallbackPreferred(): Boolean =
        preferencesFlow().first()[FLAG_EMOJI_FALLBACK_KEY] ?: false

    suspend fun setFlagEmojiFallbackPreferred(preferred: Boolean) {
        dataStore.edit { it[FLAG_EMOJI_FALLBACK_KEY] = preferred }
    }

    suspend fun resetToDefaults() {
        dataStore.edit { prefs ->
            prefs.remove(SOUND_KEY)
            prefs.remove(MUSIC_ENABLED_KEY)
            prefs.remove(MUSIC_VOLUME_KEY)
            prefs.remove(SFX_VOLUME_KEY)
            prefs.remove(HAPTICS_KEY)
            prefs.remove(LANGUAGE_KEY)
            prefs.remove(ONBOARDING_KEY)
            prefs.remove(ONBOARDING_STEP_KEY)
            prefs.remove(SEEN_TIPS_KEY)
            prefs.remove(NOTIFICATIONS_KEY)
            prefs.remove(LAST_OPENED_KEY)
            prefs.remove(FIRST_AGE_UP_KEY)
            prefs.remove(FLAG_EMOJI_FALLBACK_KEY)
            prefs.remove(EARNED_RIBBONS_KEY)
            prefs.remove(CLAIMED_CHALLENGES_KEY)
            prefs.remove(VISUAL_QUALITY_KEY)
            prefs.remove(REDUCE_MOTION_KEY)
            prefs.remove(GYRO_PARALLAX_KEY)
            prefs.remove(TEXT_SCALE_MULTIPLIER_KEY)
            prefs.remove(HAPTIC_INTENSITY_KEY)
            prefs.remove(CONTENT_ALLOW_VIOLENCE_CRIME_KEY)
            prefs.remove(CONTENT_ALLOW_MATURE_ROMANCE_KEY)
            prefs.remove(CONTENT_ALLOW_SUBSTANCE_USE_KEY)
            prefs.remove(CONTENT_ALLOW_DEATH_SELF_HARM_KEY)
            prefs.remove(AD_PERSONALIZATION_CONSENT_KEY)
            prefs.remove(UNDER_AGE_AD_RESTRICTED_KEY)
        }
        LocaleManager.applyLocale(LocaleManager.systemDefaultLanguage())
    }

    companion object {
        private const val TAG = "SettingsRepository"
        private val SOUND_KEY = booleanPreferencesKey("sound_enabled")
        private val MUSIC_ENABLED_KEY = booleanPreferencesKey("music_enabled")
        private val MUSIC_VOLUME_KEY = floatPreferencesKey("music_volume")
        private val SFX_VOLUME_KEY = floatPreferencesKey("sfx_volume")
        private val HAPTICS_KEY = booleanPreferencesKey("haptics_enabled")
        private val LANGUAGE_KEY = stringPreferencesKey("language")
        private val ONBOARDING_KEY = booleanPreferencesKey("has_completed_onboarding")
        private val ONBOARDING_STEP_KEY = intPreferencesKey("onboarding_step")
        private val SEEN_TIPS_KEY = stringSetPreferencesKey("seen_tip_ids")
        private val NOTIFICATIONS_KEY = booleanPreferencesKey("notifications_enabled")
        private val LAST_OPENED_KEY = longPreferencesKey("last_opened_timestamp")
        private val FIRST_AGE_UP_KEY = booleanPreferencesKey("first_age_up_recorded")
        private val FLAG_EMOJI_FALLBACK_KEY = booleanPreferencesKey("flag_emoji_fallback")
        private val EARNED_RIBBONS_KEY = stringSetPreferencesKey("earned_ribbon_ids")
        private val CLAIMED_CHALLENGES_KEY = stringSetPreferencesKey("claimed_challenge_ids")
        private val AD_FREE_KEY = booleanPreferencesKey("dynasty_ad_free")
        private val CREATOR_PASS_KEY = booleanPreferencesKey("dynasty_creator_pass")
        private val VISUAL_QUALITY_KEY = stringPreferencesKey("visual_quality_mode")
        private val REDUCE_MOTION_KEY = booleanPreferencesKey("reduce_motion_enabled")
        private val GYRO_PARALLAX_KEY = booleanPreferencesKey("hero_gyro_parallax_enabled")
        private val TEXT_SCALE_MULTIPLIER_KEY = floatPreferencesKey("text_scale_multiplier")
        private val HAPTIC_INTENSITY_KEY = floatPreferencesKey("haptic_intensity")
        private val CONTENT_ALLOW_VIOLENCE_CRIME_KEY = booleanPreferencesKey("content_allow_violence_crime")
        private val CONTENT_ALLOW_MATURE_ROMANCE_KEY = booleanPreferencesKey("content_allow_mature_romance")
        private val CONTENT_ALLOW_SUBSTANCE_USE_KEY = booleanPreferencesKey("content_allow_substance_use")
        private val CONTENT_ALLOW_DEATH_SELF_HARM_KEY = booleanPreferencesKey("content_allow_death_self_harm")
        private val AD_PERSONALIZATION_CONSENT_KEY = booleanPreferencesKey("ad_personalization_consent")
        private val UNDER_AGE_AD_RESTRICTED_KEY = booleanPreferencesKey("under_age_ad_restricted")
        private val APP_SESSION_COUNT_KEY = intPreferencesKey("app_session_count")
        private val LAST_REVIEW_PROMPT_MS_KEY = longPreferencesKey("last_review_prompt_ms")
    }
}
