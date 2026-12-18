// app/src/main/java/com/maisha/game/data/local/CharacterRepository.kt
package com.maisha.game.data.local

import androidx.compose.runtime.Immutable
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.computeCharacterNetWorth
import com.maisha.game.domain.AncestryHistoryCap
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.RelationshipMilestoneCap
import com.maisha.game.domain.WorldStateCap
import com.maisha.game.domain.YearSnapshotCap
import com.maisha.game.util.SerializationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import javax.inject.Inject
import javax.inject.Singleton

const val MAX_SLOTS = 3
const val DAILY_SLOT_ID = MAX_SLOTS

@Immutable
data class SlotSummary(
    val slotId: Int,
    val name: String?,
    val age: Int?,
    val alive: Boolean?,
    val isEmpty: Boolean,
    val isCorrupted: Boolean = false,
    val countryCode: String? = null,
    val avatarConfig: AvatarConfig? = null,
    val generationNumber: Int? = null,
    val netWorth: Int? = null,
    val jobTitle: String? = null,
    val isRetired: Boolean = false,
    val lastSavedAtMillis: Long = 0L,
    val hasBackup: Boolean = false,
    val backupName: String? = null,
    val backupAge: Int? = null,
    val backedUpAtMillis: Long? = null
)

data class SavedGame(
    val character: Character,
    val triggeredEventIds: Set<String>,
    val lastSavedAtMillis: Long = 0L
)

sealed class RestoreBackupResult {
    data class Restored(val game: SavedGame) : RestoreBackupResult()
    data object NoBackup : RestoreBackupResult()
    data object CorruptedBackup : RestoreBackupResult()
    data object DatabaseUnavailable : RestoreBackupResult()
}

sealed class ImportSaveResult {
    data class Imported(val game: SavedGame) : ImportSaveResult()
    data class UnsupportedVersion(val version: Int) : ImportSaveResult()
    data class InvalidFile(val reason: String) : ImportSaveResult()
    data object DatabaseUnavailable : ImportSaveResult()
}

/**
 * Per-slot game persistence (slots 0..[MAX_SLOTS]-1).
 *
 * Each slot stores one [Character] plus [SavedGame.triggeredEventIds] for one-time JSON events,
 * a rolling last-known-good age-up backup in `character_save_backup`, and versioned `.maisha`
 * document export/import support. Not global — achievements and settings live elsewhere.
 */
@Singleton
class CharacterRepository(
    private val databaseHealth: GameDatabaseAccess,
    private val clockMillis: () -> Long = System::currentTimeMillis
) {
    @Inject
    constructor(databaseHealth: GameDatabaseAccess) : this(databaseHealth, System::currentTimeMillis)

    private val json = SerializationUtils.json

    val isDatabaseAvailable: Boolean
        get() = databaseHealth.isAvailable

    private val characterDao: CharacterDao?
        get() = databaseHealth.characterDao

    fun getCharacter(slotId: Int): Flow<Character?> =
        savedGameFlow(slotId).map { it?.character }

    fun savedGameFlow(slotId: Int): Flow<SavedGame?> =
        when (val dao = characterDao) {
            null -> flowOf(null)
            else -> dao.getCharacterFlow(requireValidSlot(slotId)).map { entity ->
                when (val result = entity?.let(CharacterSaveMapper::toSavedGame)) {
                    is SavedGameLoadResult.Success -> result.game
                    else -> null
                }
            }
        }

    suspend fun loadGame(slotId: Int): SavedGameLoadResult {
        val dao = characterDao ?: return SavedGameLoadResult.Corrupted
        val entity = dao.getCharacter(requireValidSlot(slotId)) ?: return SavedGameLoadResult.NotFound
        return CharacterSaveMapper.toSavedGame(entity)
    }

    suspend fun saveGame(
        slotId: Int,
        character: Character,
        triggeredEventIds: Set<String>,
        captureBackupFromPreviousAge: Boolean = false,
        clearExistingBackup: Boolean = false,
        savedAtMillis: Long = clockMillis()
    ) {
        val dao = characterDao ?: return
        val validSlot = requireValidSlot(slotId)
        databaseHealth.inTransaction {
            val backupEntity = if (!clearExistingBackup && captureBackupFromPreviousAge) {
                buildValidBackupIfAgeAdvanced(dao, validSlot, newAge = character.age, fallbackMillis = savedAtMillis)
            } else {
                null
            }
            val entity = character.toEntity(validSlot, triggeredEventIds, savedAtMillis)
            dao.saveCharacterWithBackup(
                entity = entity,
                backup = backupEntity,
                clearExistingBackup = clearExistingBackup
            )
        }
    }

    suspend fun saveCharacter(slotId: Int, character: Character, triggeredEventIds: Set<String> = emptySet()) {
        saveGame(slotId, character, triggeredEventIds)
    }

    suspend fun restoreBackup(slotId: Int): RestoreBackupResult {
        val dao = characterDao ?: return RestoreBackupResult.DatabaseUnavailable
        val validSlot = requireValidSlot(slotId)
        return databaseHealth.inTransaction {
            val backup = dao.getBackup(validSlot) ?: return@inTransaction RestoreBackupResult.NoBackup
            val document = CharacterSaveMapper.decodeBackup(backup)
                ?: return@inTransaction RestoreBackupResult.CorruptedBackup
            val restoredMillis = document.lastSavedAtMillis.takeIf { it > 0L }
                ?: backup.backedUpAtMillis.takeIf { it > 0L }
                ?: clockMillis()
            val restoredEntity = document.character.toEntity(
                slotId = validSlot,
                triggeredEventIds = document.triggeredEventIds,
                savedAtMillis = restoredMillis
            )
            dao.saveCharacter(restoredEntity)
            when (val loaded = CharacterSaveMapper.toSavedGame(restoredEntity)) {
                is SavedGameLoadResult.Success -> RestoreBackupResult.Restored(loaded.game)
                SavedGameLoadResult.Corrupted, SavedGameLoadResult.NotFound ->
                    RestoreBackupResult.CorruptedBackup
            }
        }
    }

    suspend fun exportSlotJson(slotId: Int): String? {
        val result = loadGame(slotId)
        val saved = (result as? SavedGameLoadResult.Success)?.game ?: return null
        val timestamp = saved.lastSavedAtMillis.takeIf { it > 0L } ?: clockMillis()
        return MaishaSaveCodec.encode(
            character = saved.character,
            triggeredEventIds = saved.triggeredEventIds,
            savedAtMillis = timestamp
        )
    }

    suspend fun importDocument(slotId: Int, document: MaishaSaveDocument): ImportSaveResult {
        val dao = characterDao ?: return ImportSaveResult.DatabaseUnavailable
        val validSlot = requireValidSlot(slotId)
        val saveMillis = document.lastSavedAtMillis.takeIf { it > 0L } ?: clockMillis()
        return databaseHealth.inTransaction {
            val backupBeforeOverwrite = buildValidBackupIfOccupied(dao, validSlot, fallbackMillis = clockMillis())
            val entity = document.character.toEntity(
                slotId = validSlot,
                triggeredEventIds = document.triggeredEventIds,
                savedAtMillis = saveMillis
            )
            dao.saveCharacterWithBackup(
                entity = entity,
                backup = backupBeforeOverwrite,
                clearExistingBackup = false
            )
            when (val loaded = CharacterSaveMapper.toSavedGame(entity)) {
                is SavedGameLoadResult.Success -> ImportSaveResult.Imported(loaded.game)
                SavedGameLoadResult.Corrupted, SavedGameLoadResult.NotFound ->
                    ImportSaveResult.InvalidFile("Failed to store imported slot data")
            }
        }
    }

    suspend fun importSlotJson(slotId: Int, rawJson: String): ImportSaveResult {
        return when (val decoded = MaishaSaveCodec.decode(rawJson)) {
            is MaishaSaveDecodeResult.Success -> importDocument(slotId, decoded.document)
            is MaishaSaveDecodeResult.UnsupportedVersion -> ImportSaveResult.UnsupportedVersion(decoded.version)
            is MaishaSaveDecodeResult.InvalidFormat -> ImportSaveResult.InvalidFile(decoded.reason)
        }
    }

    fun getAllSlots(): Flow<List<SlotSummary>> {
        val dao = characterDao ?: return flowOf(emptySlotSummaries())
        return combine(
            dao.getAllCharactersFlow(),
            dao.getAllBackupsFlow()
        ) { entities, backups ->
            val bySlot = entities.associateBy { it.slotId }
            val backupsBySlot = backups.associateBy { it.slotId }
            (0 until MAX_SLOTS).map { slotId ->
                val entity = bySlot[slotId]
                val backup = backupsBySlot[slotId]
                if (entity == null) {
                    CharacterSaveMapper.emptySlotSummary(slotId, backup)
                } else {
                    CharacterSaveMapper.toSlotSummary(entity, backup)
                }
            }
        }
    }

    suspend fun clearSlot(slotId: Int) {
        val dao = characterDao ?: return
        val validSlot = requireValidSlot(slotId)
        databaseHealth.inTransaction {
            dao.clearSlotAndBackup(validSlot)
        }
    }

    suspend fun clearAllSlots() {
        val dao = characterDao ?: return
        databaseHealth.inTransaction {
            dao.clearAllWithBackups()
        }
    }

    private suspend fun buildValidBackupIfAgeAdvanced(
        dao: CharacterDao,
        slotId: Int,
        newAge: Int,
        fallbackMillis: Long
    ): CharacterBackupEntity? {
        val existingEntity = dao.getCharacter(slotId) ?: return null
        if (!existingEntity.alive || newAge <= existingEntity.age) return null
        return toBackupEntityIfValid(existingEntity, fallbackMillis)
    }

    private suspend fun buildValidBackupIfOccupied(
        dao: CharacterDao,
        slotId: Int,
        fallbackMillis: Long
    ): CharacterBackupEntity? {
        val existingEntity = dao.getCharacter(slotId) ?: return null
        return toBackupEntityIfValid(existingEntity, fallbackMillis)
    }

    private fun toBackupEntityIfValid(
        entity: CharacterEntity,
        fallbackMillis: Long
    ): CharacterBackupEntity? {
        val loaded = (CharacterSaveMapper.toSavedGame(entity) as? SavedGameLoadResult.Success)
            ?.game ?: return null
        val timestamp = loaded.lastSavedAtMillis.takeIf { it > 0L } ?: fallbackMillis
        val payload = MaishaSaveCodec.encode(
            character = loaded.character,
            triggeredEventIds = loaded.triggeredEventIds,
            savedAtMillis = timestamp
        )
        return CharacterBackupEntity(
            slotId = entity.slotId,
            name = loaded.character.name,
            age = loaded.character.age,
            countryCode = loaded.character.countryCode,
            netWorth = computeCharacterNetWorth(loaded.character),
            backedUpAtMillis = timestamp,
            payloadJson = payload
        )
    }

    private fun emptySlotSummaries(): List<SlotSummary> =
        (0 until MAX_SLOTS).map { slotId ->
            CharacterSaveMapper.emptySlotSummary(slotId)
        }

    private fun requireValidSlot(slotId: Int): Int {
        require(slotId in 0 until MAX_SLOTS) { "Invalid slotId: $slotId" }
        return slotId
    }

    private fun Character.toEntity(
        slotId: Int,
        triggeredEventIds: Set<String>,
        savedAtMillis: Long
    ): CharacterEntity {
        return CharacterEntity(
            slotId = slotId,
            name = name,
            age = age,
            gender = gender.name,
            health = stats.health,
            happiness = stats.happiness,
            smarts = stats.smarts,
            looks = stats.looks,
            money = stats.money,
            karma = stats.karma,
            birthYear = birthYear,
            alive = alive,
            countryCode = countryCode,
            birthCountryCode = birthCountryCode,
            secondaryCountryCode = secondaryCountryCode,
            citizenshipsJson = json.encodeToString(passportsHeld()),
            currentVisa = currentVisa?.name,
            visaYearsRemaining = visaYearsRemaining,
            hasDrivingLicense = hasDrivingLicense,
            willJson = will?.let { json.encodeToString(it) },
            investmentPortfolioValue = investmentPortfolioValue,
            lastPortfolioReturnPercent = lastPortfolioReturnPercent,
            savingsBalance = savingsBalance,
            lastSavingsInterestPercent = lastSavingsInterestPercent,
            relocationCount = relocationCount,
            yearsInCurrentCountry = yearsInCurrentCountry,
            lastRelocationAge = lastRelocationAge,
            lastHolidayAge = lastHolidayAge,
            relocationHistoryJson = json.encodeToString(relocationHistory),
            ancestryHistoryJson = json.encodeToString(AncestryHistoryCap.trim(ancestryHistory)),
            avatarConfigJson = json.encodeToString(avatarConfig),
            eventLogJson = json.encodeToString(EventLogCap.trim(eventLog)),
            triggeredEventIdsJson = json.encodeToString(triggeredEventIds.toList()),
            familyJson = json.encodeToString(RelationshipMilestoneCap.trimFamily(family)),
            educationJson = json.encodeToString(education),
            careerJson = json.encodeToString(career),
            assetsJson = json.encodeToString(assets),
            petsJson = json.encodeToString(pets),
            criminalRecordJson = json.encodeToString(criminalRecord),
            healthConditionsJson = json.encodeToString(activeConditions),
            generationNumber = generationNumber,
            lifestyleJson = json.encodeToString(lifestyle),
            socialMediaJson = json.encodeToString(socialMedia),
            skillsJson = json.encodeToString(skills),
            businessesJson = json.encodeToString(businesses),
            politicsJson = json.encodeToString(politics),
            activeYearQuestsJson = json.encodeToString(activeYearQuests),
            questYearStreak = questYearStreak,
            questsCompletedThisYear = questsCompletedThisYear,
            unlockedMilestoneIdsJson = json.encodeToString(unlockedMilestoneIds),
            bucketListJson = json.encodeToString(bucketList),
            skillShowcaseDoneThisYear = skillShowcaseDoneThisYear,
            economicStateJson = json.encodeToString(economicState),
            doubleLifeJson = json.encodeToString(doubleLife),
            socialEcosystemJson = json.encodeToString(socialEcosystem),
            financeJson = json.encodeToString(finance),
            yearSnapshotsJson = json.encodeToString(YearSnapshotCap.trim(yearSnapshots)),
            pendingEventsJson = json.encodeToString(pendingEvents),
            traitsJson = json.encodeToString(traits),
            rngSeed = rngSeed,
            rngDrawCount = rngDrawCount.coerceAtLeast(0L),
            worldStateJson = json.encodeToString(
                worldState.copy(
                    recentHeadlines = worldState.recentHeadlines.take(WorldStateCap.MAX_HEADLINES)
                )
            ),
            activeFamilyPerkIdsJson = json.encodeToString(activeFamilyPerkIds),
            lastSavedAtMillis = savedAtMillis
        )
    }
}
