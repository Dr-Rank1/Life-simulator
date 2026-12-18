package com.maisha.game.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maisha.game.data.model.Character
import com.maisha.game.domain.AdClock
import com.maisha.game.domain.DailyCompletionOutcome
import com.maisha.game.domain.DailyLifeEngine
import com.maisha.game.domain.DailyLifeScoreResult
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.FamilyGenerator
import com.maisha.game.domain.SystemAdClock
import com.maisha.game.domain.WorldEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dailyLifeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "daily_life_state"
)

@Serializable
data class DailyRunSnapshot(
    val utcDateIso: String,
    val dayNumber: Int,
    val character: Character,
    val triggeredEventIds: Set<String> = emptySet(),
    val completed: Boolean = false,
    val lifeScore: DailyLifeScoreResult? = null,
    val legacyPointsAwarded: Int = 0,
    val doubleRewardClaimed: Boolean = false,
    val isNewPersonalBest: Boolean = false,
    val usedWeeklyFreeze: Boolean = false,
    val unlockedCosmeticIdsThisRun: List<String> = emptyList(),
    val savedAtMillis: Long = 0L
)

/**
 * Stores today's deterministic Daily Life run, UTC streak + weekly freeze state,
 * local personal best, and cosmetic unlocks in Preferences DataStore.
 */
@Singleton
class DailyLifeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val metaBonusRepository: MetaBonusRepository,
    private val clock: AdClock
) {
    constructor(context: Context) : this(
        context = context,
        metaBonusRepository = MetaBonusRepository(context),
        clock = SystemAdClock
    )

    private val dataStore = context.dailyLifeDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun preferencesFlow(): Flow<Preferences> = dataStore.data.catch { e ->
        Log.e(TAG, "Failed to read daily life preferences", e)
        emit(emptyPreferences())
    }

    val streakStateFlow: Flow<DailyStreakState> = preferencesFlow().map { prefs ->
        decodeStreak(prefs[STREAK_STATE_JSON_KEY])
    }

    val activeRunFlow: Flow<DailyRunSnapshot?> = preferencesFlow().map { prefs ->
        decodeRun(prefs[ACTIVE_RUN_JSON_KEY])
    }

    fun currentUtcDate(): LocalDate = DailyLifeEngine.todayUtc(clock.nowMillis())

    suspend fun getStreakSnapshot(): DailyStreakState = streakStateFlow.first()

    suspend fun getRunForToday(utcDate: LocalDate = currentUtcDate()): DailyRunSnapshot? {
        val run = activeRunFlow.first() ?: return null
        return run.takeIf { it.utcDateIso == utcDate.toString() }
    }

    suspend fun startOrResumeToday(
        utcDate: LocalDate = currentUtcDate(),
        familyGenerator: FamilyGenerator = FamilyGenerator(),
        worldEngine: WorldEngine = WorldEngine()
    ): DailyRunSnapshot {
        val existing = getRunForToday(utcDate)
        if (existing != null) return existing

        val profile = DailyLifeEngine.generateDailyProfile(
            utcDate = utcDate,
            familyGenerator = familyGenerator,
            worldEngine = worldEngine
        )
        val created = DailyRunSnapshot(
            utcDateIso = profile.utcDateIso,
            dayNumber = profile.dayNumber,
            character = profile.character,
            triggeredEventIds = emptySet(),
            completed = false,
            savedAtMillis = clock.nowMillis()
        )
        dataStore.edit { prefs ->
            prefs[ACTIVE_RUN_JSON_KEY] = json.encodeToString(created)
        }
        return created
    }

    suspend fun saveDailyProgress(
        character: Character,
        triggeredEventIds: Set<String>,
        utcDate: LocalDate = currentUtcDate()
    ) {
        dataStore.edit { prefs ->
            val current = decodeRun(prefs[ACTIVE_RUN_JSON_KEY])
            val dayNumber = DailyLifeEngine.dayNumberFor(utcDate)
            val updated = if (current != null && current.utcDateIso == utcDate.toString()) {
                current.copy(
                    character = character,
                    triggeredEventIds = triggeredEventIds,
                    savedAtMillis = clock.nowMillis()
                )
            } else {
                DailyRunSnapshot(
                    utcDateIso = utcDate.toString(),
                    dayNumber = dayNumber,
                    character = character,
                    triggeredEventIds = triggeredEventIds,
                    savedAtMillis = clock.nowMillis()
                )
            }
            prefs[ACTIVE_RUN_JSON_KEY] = json.encodeToString(updated)
        }
    }

    suspend fun recordDailyCompletion(
        character: Character,
        netWorth: Int,
        utcDate: LocalDate = currentUtcDate()
    ): DailyCompletionOutcome {
        var resolvedOutcome: DailyCompletionOutcome? = null
        dataStore.edit { prefs ->
            val currentStreak = decodeStreak(prefs[STREAK_STATE_JSON_KEY])
            val outcome = DailyLifeEngine.applyDailyCompletion(
                state = currentStreak,
                utcDate = utcDate,
                character = character,
                netWorth = netWorth
            )
            prefs[STREAK_STATE_JSON_KEY] = json.encodeToString(outcome.updatedStreakState)

            val prevRun = decodeRun(prefs[ACTIVE_RUN_JSON_KEY])
            val alreadyRecorded = prevRun?.completed == true && prevRun.utcDateIso == outcome.utcDateIso
            val updatedRun = DailyRunSnapshot(
                utcDateIso = outcome.utcDateIso,
                dayNumber = outcome.dayNumber,
                character = character,
                triggeredEventIds = prevRun?.triggeredEventIds ?: emptySet(),
                completed = true,
                lifeScore = outcome.score,
                legacyPointsAwarded = if (alreadyRecorded) {
                    prevRun?.legacyPointsAwarded ?: outcome.legacyPointsAwarded
                } else {
                    outcome.legacyPointsAwarded
                },
                doubleRewardClaimed = prevRun?.doubleRewardClaimed ?: false,
                isNewPersonalBest = (prevRun?.isNewPersonalBest == true) || outcome.isNewPersonalBest,
                usedWeeklyFreeze = (prevRun?.usedWeeklyFreeze == true) || outcome.usedWeeklyFreeze,
                unlockedCosmeticIdsThisRun = if (alreadyRecorded) {
                    prevRun?.unlockedCosmeticIdsThisRun.orEmpty()
                } else {
                    outcome.newlyUnlockedCosmetics.map { it.id }
                },
                savedAtMillis = clock.nowMillis()
            )
            prefs[ACTIVE_RUN_JSON_KEY] = json.encodeToString(updatedRun)
            resolvedOutcome = outcome
        }

        val outcome = resolvedOutcome ?: DailyLifeEngine.applyDailyCompletion(
            state = DailyStreakState(),
            utcDate = utcDate,
            character = character,
            netWorth = netWorth
        )
        if (outcome.legacyPointsAwarded > 0) {
            metaBonusRepository.recordDeathLegacyProgress(
                deathAwardKey = "daily:${outcome.utcDateIso}",
                pointsEarned = outcome.legacyPointsAwarded,
                generationsSustained = character.generationNumber.coerceAtLeast(1)
            )
        }
        return outcome
    }

    /**
     * Grants one-time 2x meta Legacy Points for watching a rewarded ad on the completed Daily run.
     * Returns the extra Legacy Points added, or `0` if ineligible / already claimed.
     */
    suspend fun claimDoubleDailyReward(utcDate: LocalDate = currentUtcDate()): Int {
        var extraLp = 0
        var targetDateIso = utcDate.toString()
        dataStore.edit { prefs ->
            val current = decodeRun(prefs[ACTIVE_RUN_JSON_KEY]) ?: return@edit
            if (!current.completed || current.doubleRewardClaimed || current.legacyPointsAwarded <= 0) {
                return@edit
            }
            targetDateIso = current.utcDateIso
            extraLp = current.legacyPointsAwarded
            prefs[ACTIVE_RUN_JSON_KEY] = json.encodeToString(
                current.copy(doubleRewardClaimed = true)
            )
        }
        if (extraLp > 0) {
            metaBonusRepository.recordDeathLegacyProgress(
                deathAwardKey = "daily_double:$targetDateIso",
                pointsEarned = extraLp,
                generationsSustained = 1
            )
        }
        return extraLp
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private fun decodeStreak(raw: String?): DailyStreakState {
        if (raw.isNullOrBlank()) return DailyStreakState()
        return runCatching { json.decodeFromString<DailyStreakState>(raw) }
            .getOrElse { DailyStreakState() }
    }

    private fun decodeRun(raw: String?): DailyRunSnapshot? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<DailyRunSnapshot>(raw) }
            .getOrNull()
    }

    private companion object {
        const val TAG = "DailyLifeRepository"
        val STREAK_STATE_JSON_KEY = stringPreferencesKey("daily_streak_state_json")
        val ACTIVE_RUN_JSON_KEY = stringPreferencesKey("daily_active_run_json")
    }
}
