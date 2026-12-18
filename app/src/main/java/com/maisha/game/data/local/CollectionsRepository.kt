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
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.CollectionsSnapshot
import com.maisha.game.domain.CollectionsSummary
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.DeathCause
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.collectionsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "collections_state"
)

/**
 * Global, cross-life Collections persistence for ribbons, titles, cosmetic portrait frames,
 * heirlooms, countries lived in, careers held, and endings by cause of death.
 */
@Singleton
class CollectionsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val dailyLifeRepository: DailyLifeRepository
) {
    constructor(context: Context) : this(
        context = context,
        settingsRepository = SettingsRepository(context),
        dailyLifeRepository = DailyLifeRepository(context)
    )

    private val dataStore = context.collectionsDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun preferencesFlow(): Flow<Preferences> = dataStore.data.catch { e ->
        Log.e(TAG, "Failed to read collections preferences", e)
        emit(emptyPreferences())
    }

    val snapshotFlow: Flow<CollectionsSnapshot> = preferencesFlow().map { prefs ->
        decodeSnapshot(prefs[COLLECTIONS_JSON_KEY])
    }

    val equippedFrameIdFlow: Flow<String> = snapshotFlow.map { snapshot ->
        val validUnlocked = snapshot.unlockedFrameIds + DailyStreakState.DEFAULT_FRAME_ID
        if (snapshot.equippedFrameId in validUnlocked) {
            snapshot.equippedFrameId
        } else {
            DailyStreakState.DEFAULT_FRAME_ID
        }
    }

    val summaryFlow: Flow<CollectionsSummary> = combine(
        snapshotFlow,
        settingsRepository.earnedRibbonIds,
        dailyLifeRepository.streakStateFlow
    ) { snapshot, weeklyRibbons, streak ->
        val merged = mergeExternalUnlocks(snapshot, weeklyRibbons, streak.unlockedCosmeticIds)
        CollectionsCatalog.summarize(merged)
    }

    suspend fun getSnapshot(): CollectionsSnapshot = snapshotFlow.first()

    suspend fun getSummarySnapshot(): CollectionsSummary = summaryFlow.first()

    suspend fun recordFromCharacter(
        character: Character,
        netWorth: Int,
        deathCause: DeathCause? = null
    ) {
        val earnedRibbons = settingsRepository.getEarnedRibbonsSnapshot()
        val dailyCosmetics = dailyLifeRepository.getStreakSnapshot().unlockedCosmeticIds
        dataStore.edit { prefs ->
            val current = decodeSnapshot(prefs[COLLECTIONS_JSON_KEY])
            val updated = CollectionsCatalog.captureFromCharacter(
                existing = current,
                character = character,
                netWorth = netWorth,
                deathCause = deathCause,
                earnedRibbonIds = earnedRibbons,
                dailyCosmeticIds = dailyCosmetics
            )
            if (updated != current) {
                prefs[COLLECTIONS_JSON_KEY] = json.encodeToString(updated)
            }
        }
    }

    suspend fun syncExternalUnlocks(
        earnedRibbonIds: Set<String> = emptySet(),
        dailyCosmeticIds: Set<String> = emptySet()
    ) {
        if (earnedRibbonIds.isEmpty() && dailyCosmeticIds.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeSnapshot(prefs[COLLECTIONS_JSON_KEY])
            val updated = mergeExternalUnlocks(current, earnedRibbonIds, dailyCosmeticIds)
            if (updated != current) {
                prefs[COLLECTIONS_JSON_KEY] = json.encodeToString(updated)
            }
        }
    }

    suspend fun equipPortraitFrame(frameId: String): Boolean {
        val summary = getSummarySnapshot()
        val unlockedFrames = summary.categories
            .firstOrNull { it.category == com.maisha.game.domain.CollectionCategory.PORTRAIT_FRAMES }
            ?.items
            ?.filter { it.unlocked }
            ?.map { it.entry.id }
            ?.toSet()
            .orEmpty() + DailyStreakState.DEFAULT_FRAME_ID
        if (frameId !in unlockedFrames) return false
        dataStore.edit { prefs ->
            val current = decodeSnapshot(prefs[COLLECTIONS_JSON_KEY])
            prefs[COLLECTIONS_JSON_KEY] = json.encodeToString(
                current.copy(
                    unlockedFrameIds = current.unlockedFrameIds + unlockedFrames,
                    equippedFrameId = frameId
                )
            )
        }
        return true
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private fun mergeExternalUnlocks(
        snapshot: CollectionsSnapshot,
        earnedRibbonIds: Set<String>,
        dailyCosmeticIds: Set<String>
    ): CollectionsSnapshot {
        val extraRibbons = earnedRibbonIds + dailyCosmeticIds.filter { it.startsWith("ribbon_") }
        val extraFrames = dailyCosmeticIds.filter { it.startsWith("frame_") }
        return snapshot.copy(
            unlockedRibbonIds = snapshot.unlockedRibbonIds + extraRibbons,
            unlockedFrameIds = snapshot.unlockedFrameIds + DailyStreakState.DEFAULT_FRAME_ID + extraFrames
        )
    }

    private fun decodeSnapshot(raw: String?): CollectionsSnapshot {
        if (raw.isNullOrBlank()) return CollectionsSnapshot()
        return runCatching { json.decodeFromString<CollectionsSnapshot>(raw) }
            .getOrElse { CollectionsSnapshot() }
    }

    private companion object {
        const val TAG = "CollectionsRepository"
        val COLLECTIONS_JSON_KEY = stringPreferencesKey("collections_snapshot_json")
    }
}
