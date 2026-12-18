// app/src/main/java/com/maisha/game/data/local/MetaBonusRepository.kt
package com.maisha.game.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maisha.game.domain.FamilyPerkCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.metaBonusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "meta_bonus"
)

@Singleton
class MetaBonusRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.metaBonusDataStore

    data class LegacyPerksSnapshot(
        val legacyPoints: Int = 0,
        val lifetimePointsEarned: Int = 0,
        val unlockedPerkIds: Set<String> = emptySet(),
        val activePerkIds: List<String> = emptyList(),
        val maxGenerationsSustained: Int = 1
    )

    val legacyPerksFlow: Flow<LegacyPerksSnapshot> = dataStore.data.map { prefs ->
        LegacyPerksSnapshot(
            legacyPoints = (prefs[LEGACY_POINTS_KEY] ?: 0).coerceAtLeast(0),
            lifetimePointsEarned = (prefs[LIFETIME_LEGACY_POINTS_KEY] ?: 0).coerceAtLeast(0),
            unlockedPerkIds = prefs[UNLOCKED_FAMILY_PERKS_KEY] ?: emptySet(),
            activePerkIds = FamilyPerkCatalog.sanitizeActive(
                decodeActivePerkOrder(prefs[ACTIVE_FAMILY_PERKS_ORDER_KEY])
                    .ifEmpty { prefs[ACTIVE_FAMILY_PERKS_KEY].orEmpty() }
            ),
            maxGenerationsSustained = (prefs[MAX_GENERATIONS_KEY] ?: 1).coerceAtLeast(1)
        )
    }

    suspend fun getLegacyPerksSnapshot(): LegacyPerksSnapshot = legacyPerksFlow.first()

    /**
     * Awards Legacy Points after a death, guarded idempotently by [deathAwardKey]
     * (`slotId-gen-name-age`) so revisiting summary never double-awards points.
     * Also updates [max_generations_sustained]. Returns points awarded (0 if already recorded).
     */
    suspend fun recordDeathLegacyProgress(
        deathAwardKey: String,
        pointsEarned: Int,
        generationsSustained: Int
    ): Int {
        var awarded = 0
        val cleanPoints = pointsEarned.coerceAtLeast(0)
        val cleanGen = generationsSustained.coerceAtLeast(1)
        dataStore.edit { prefs ->
            val currentMaxGen = (prefs[MAX_GENERATIONS_KEY] ?: 1).coerceAtLeast(1)
            if (cleanGen > currentMaxGen) {
                prefs[MAX_GENERATIONS_KEY] = cleanGen
            }
            val alreadyAwarded = prefs[AWARDED_DEATH_KEYS_KEY] ?: emptySet()
            if (deathAwardKey !in alreadyAwarded && cleanPoints > 0) {
                val curBalance = (prefs[LEGACY_POINTS_KEY] ?: 0).coerceAtLeast(0)
                val curLifetime = (prefs[LIFETIME_LEGACY_POINTS_KEY] ?: 0).coerceAtLeast(0)
                prefs[LEGACY_POINTS_KEY] = curBalance + cleanPoints
                prefs[LIFETIME_LEGACY_POINTS_KEY] = curLifetime + cleanPoints
                prefs[AWARDED_DEATH_KEYS_KEY] = (alreadyAwarded + deathAwardKey)
                    .toList()
                    .takeLast(80)
                    .toSet()
                awarded = cleanPoints
            }
        }
        return awarded
    }

    /** Unlocks [perkId] if sufficient Legacy Points remain; auto-equips when fewer than 3 perks are active. */
    suspend fun unlockPerk(perkId: String): Boolean {
        val perk = FamilyPerkCatalog.find(perkId) ?: return false
        var unlocked = false
        dataStore.edit { prefs ->
            val currentUnlocked = prefs[UNLOCKED_FAMILY_PERKS_KEY] ?: emptySet()
            if (perk.id in currentUnlocked) {
                unlocked = true
                return@edit
            }
            val balance = (prefs[LEGACY_POINTS_KEY] ?: 0).coerceAtLeast(0)
            if (balance >= perk.costPoints) {
                prefs[LEGACY_POINTS_KEY] = balance - perk.costPoints
                prefs[UNLOCKED_FAMILY_PERKS_KEY] = currentUnlocked + perk.id
                val currentActive = FamilyPerkCatalog.sanitizeActive(
                    decodeActivePerkOrder(prefs[ACTIVE_FAMILY_PERKS_ORDER_KEY])
                        .ifEmpty { prefs[ACTIVE_FAMILY_PERKS_KEY].orEmpty() }
                )
                if (currentActive.size < FamilyPerkCatalog.MAX_ACTIVE_PERKS && perk.id !in currentActive) {
                    val nextActive = (currentActive + perk.id).take(FamilyPerkCatalog.MAX_ACTIVE_PERKS)
                    prefs[ACTIVE_FAMILY_PERKS_KEY] = nextActive.toSet()
                    prefs[ACTIVE_FAMILY_PERKS_ORDER_KEY] = nextActive.joinToString(",")
                }
                unlocked = true
            }
        }
        return unlocked
    }

    /** Equips or unequips an already unlocked perk, strictly enforcing at most 3 active perks. */
    suspend fun toggleActivePerk(perkId: String): Boolean {
        val perk = FamilyPerkCatalog.find(perkId) ?: return false
        var changed = false
        dataStore.edit { prefs ->
            val unlocked = prefs[UNLOCKED_FAMILY_PERKS_KEY] ?: emptySet()
            if (perk.id !in unlocked) return@edit
            val currentActive = FamilyPerkCatalog.sanitizeActive(
                decodeActivePerkOrder(prefs[ACTIVE_FAMILY_PERKS_ORDER_KEY])
                    .ifEmpty { prefs[ACTIVE_FAMILY_PERKS_KEY].orEmpty() }
            ).toMutableList()
            if (perk.id in currentActive) {
                currentActive.remove(perk.id)
                changed = true
            } else if (currentActive.size < FamilyPerkCatalog.MAX_ACTIVE_PERKS) {
                currentActive.add(perk.id)
                changed = true
            }
            if (changed) {
                prefs[ACTIVE_FAMILY_PERKS_KEY] = currentActive.toSet()
                prefs[ACTIVE_FAMILY_PERKS_ORDER_KEY] = currentActive.joinToString(",")
            }
        }
        return changed
    }

    /** Seeds test/debug Legacy Points (never used in production flows without explicit awards). */
    suspend fun grantLegacyPointsForTesting(points: Int) {
        if (points <= 0) return
        dataStore.edit { prefs ->
            val cur = (prefs[LEGACY_POINTS_KEY] ?: 0).coerceAtLeast(0)
            prefs[LEGACY_POINTS_KEY] = cur + points
        }
    }

    private fun decodeActivePerkOrder(raw: String?): List<String> =
        raw.orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    suspend fun incrementAgeUpCount(): Int {
        var newCount = 0
        dataStore.edit { prefs ->
            val current = prefs[AGE_UP_COUNT_KEY] ?: 0
            newCount = current + 1
            prefs[AGE_UP_COUNT_KEY] = newCount
        }
        return newCount
    }

    suspend fun getAgeUpCount(): Int {
        return dataStore.data.map { it[AGE_UP_COUNT_KEY] ?: 0 }.first()
    }

    suspend fun getOrInitInstallTimestampMillis(nowMillis: Long): Long {
        var resolved = 0L
        dataStore.edit { prefs ->
            val existing = prefs[INSTALL_TIMESTAMP_KEY]
            if (existing != null && existing > 0L) {
                resolved = existing
            } else {
                resolved = nowMillis
                prefs[INSTALL_TIMESTAMP_KEY] = nowMillis
            }
        }
        return resolved
    }

    suspend fun setLastDeathAgeUpCount(ageUpCount: Int) {
        dataStore.edit { prefs ->
            prefs[LAST_DEATH_AGE_UP_COUNT_KEY] = ageUpCount.coerceAtLeast(0)
        }
    }

    suspend fun getLastDeathAgeUpCount(): Int? {
        return dataStore.data.map { it[LAST_DEATH_AGE_UP_COUNT_KEY] }.first()
    }

    suspend fun setSecondWindBonus(statKey: String) {
        dataStore.edit { prefs ->
            prefs[SECOND_WIND_STAT_KEY] = statKey
        }
    }

    suspend fun peekSecondWindBonus(): String? {
        return dataStore.data.map { it[SECOND_WIND_STAT_KEY] }.first()
    }

    suspend fun consumeSecondWindBonus(): String? {
        var bonus: String? = null
        dataStore.edit { prefs ->
            bonus = prefs.remove(SECOND_WIND_STAT_KEY)
        }
        return bonus
    }

    fun secondWindBonusLabel(statKey: String): String = when (statKey) {
        STAT_HEALTH -> "+8 Health"
        STAT_HAPPINESS -> "+8 Happiness"
        STAT_SMARTS -> "+8 Smarts"
        STAT_LOOKS -> "+8 Looks"
        else -> "+8 to a random stat"
    }

    companion object {
        const val STAT_HEALTH = "health"
        const val STAT_HAPPINESS = "happiness"
        const val STAT_SMARTS = "smarts"
        const val STAT_LOOKS = "looks"
        const val SECOND_WIND_BONUS_AMOUNT = 8

        private val AGE_UP_COUNT_KEY = intPreferencesKey("age_up_count")
        private val SECOND_WIND_STAT_KEY = stringPreferencesKey("second_wind_stat")
        private val LEGACY_POINTS_KEY = intPreferencesKey("legacy_points_balance")
        private val LIFETIME_LEGACY_POINTS_KEY = intPreferencesKey("lifetime_legacy_points_earned")
        private val UNLOCKED_FAMILY_PERKS_KEY = stringSetPreferencesKey("unlocked_family_perks")
        private val ACTIVE_FAMILY_PERKS_KEY = stringSetPreferencesKey("active_family_perks")
        private val ACTIVE_FAMILY_PERKS_ORDER_KEY = stringPreferencesKey("active_family_perks_order")
        private val AWARDED_DEATH_KEYS_KEY = stringSetPreferencesKey("awarded_death_keys")
        private val MAX_GENERATIONS_KEY = intPreferencesKey("max_generations_sustained")
        private val INSTALL_TIMESTAMP_KEY = longPreferencesKey("install_timestamp_millis")
        private val LAST_DEATH_AGE_UP_COUNT_KEY = intPreferencesKey("last_death_age_up_count")
    }
}
