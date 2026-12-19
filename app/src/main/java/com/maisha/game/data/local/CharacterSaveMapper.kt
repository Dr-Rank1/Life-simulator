package com.maisha.game.data.local

import android.util.Log
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.LifestyleState
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.Pet
import com.maisha.game.data.model.BucketGoal
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SocialEcosystemState
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.VisaType
import com.maisha.game.data.model.WorldState
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.data.model.computeCharacterNetWorth
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.career.CareerGraphService
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.domain.career.JobMarketEngine
import com.maisha.game.domain.career.WorkYearEngine
import com.maisha.game.util.SerializationUtils

sealed class SavedGameLoadResult {
    data class Success(val game: SavedGame) : SavedGameLoadResult()
    data object NotFound : SavedGameLoadResult()
    data object Corrupted : SavedGameLoadResult()
}

internal object CharacterSaveMapper {

    private const val TAG = "CharacterSaveMapper"

    fun toSavedGame(entity: CharacterEntity): SavedGameLoadResult {
        return try {
            val gender = Gender.valueOf(entity.gender)
            val slotId = entity.slotId
            val log = SerializationUtils.safeDeserialize(
                entity.eventLogJson,
                fieldName = "eventLog",
                default = emptyList<String>(),
                slotId = slotId
            )
            val triggeredIds = SerializationUtils.safeDeserialize(
                entity.triggeredEventIdsJson,
                fieldName = "triggeredEventIds",
                default = emptyList<String>(),
                slotId = slotId
            )
            val family = SerializationUtils.safeDeserialize(
                entity.familyJson,
                fieldName = "family",
                default = emptyList<Person>(),
                slotId = slotId
            )
            val education = SerializationUtils.safeDeserialize(
                entity.educationJson,
                fieldName = "education",
                default = EducationState(),
                slotId = slotId
            )
            val careerRaw = SerializationUtils.safeDeserialize(
                entity.careerJson,
                fieldName = "career",
                default = CareerState(),
                slotId = slotId
            )
            val career = CareerGraphService.migrateCareerState(careerRaw, entity.countryCode)
            val assets = SerializationUtils.safeDeserialize(
                entity.assetsJson,
                fieldName = "assets",
                default = emptyList<Asset>(),
                slotId = slotId
            )
            val pets = SerializationUtils.safeDeserialize(
                entity.petsJson,
                fieldName = "pets",
                default = emptyList<Pet>(),
                slotId = slotId
            )
            val criminalRecord = SerializationUtils.safeDeserialize(
                entity.criminalRecordJson,
                fieldName = "criminalRecord",
                default = CriminalRecord(),
                slotId = slotId
            )
            val healthConditions = SerializationUtils.safeDeserialize(
                entity.healthConditionsJson,
                fieldName = "activeConditions",
                default = emptyList<HealthCondition>(),
                slotId = slotId
            )
            val avatar = SerializationUtils.safeDeserialize(
                entity.avatarConfigJson,
                fieldName = "avatarConfig",
                default = AvatarConfig.DEFAULT,
                slotId = slotId
            )
            val relocationHistory = SerializationUtils.safeDeserialize(
                entity.relocationHistoryJson,
                fieldName = "relocationHistory",
                default = emptyList<String>(),
                slotId = slotId
            )
            val ancestryHistory = SerializationUtils.safeDeserialize(
                entity.ancestryHistoryJson,
                fieldName = "ancestryHistory",
                default = emptyList<AncestryEntry>(),
                slotId = slotId
            )
            val lifestyle = SerializationUtils.safeDeserialize(
                entity.lifestyleJson,
                fieldName = "lifestyle",
                default = LifestyleState(),
                slotId = slotId
            )
            val socialMedia = SerializationUtils.safeDeserialize(
                entity.socialMediaJson,
                fieldName = "socialMedia",
                default = SocialMediaState(),
                slotId = slotId
            )
            val skills = SerializationUtils.safeDeserialize(
                entity.skillsJson,
                fieldName = "skills",
                default = emptyList<SkillProgress>(),
                slotId = slotId
            )
            val businesses = SerializationUtils.safeDeserialize(
                entity.businessesJson,
                fieldName = "businesses",
                default = emptyList<Business>(),
                slotId = slotId
            )
            val politics = SerializationUtils.safeDeserialize(
                entity.politicsJson,
                fieldName = "politics",
                default = PoliticalState(),
                slotId = slotId
            )
            val activeYearQuests = SerializationUtils.safeDeserialize(
                entity.activeYearQuestsJson,
                fieldName = "activeYearQuests",
                default = emptyList<YearQuest>(),
                slotId = slotId
            )
            val unlockedMilestoneIds = SerializationUtils.safeDeserialize(
                entity.unlockedMilestoneIdsJson,
                fieldName = "unlockedMilestoneIds",
                default = emptyList<String>(),
                slotId = slotId
            )
            val bucketList = SerializationUtils.safeDeserialize(
                entity.bucketListJson,
                fieldName = "bucketList",
                default = emptyList<BucketGoal>(),
                slotId = slotId
            )
            val economicState = SerializationUtils.safeDeserialize(
                entity.economicStateJson,
                fieldName = "economicState",
                default = EconomicState(),
                slotId = slotId
            )
            val doubleLife = SerializationUtils.safeDeserialize(
                entity.doubleLifeJson,
                fieldName = "doubleLife",
                default = DoubleLifeState(),
                slotId = slotId
            )
            val socialEcosystem = SerializationUtils.safeDeserialize(
                entity.socialEcosystemJson,
                fieldName = "socialEcosystem",
                default = SocialEcosystemState(),
                slotId = slotId
            )
            val finance = SerializationUtils.safeDeserialize(
                entity.financeJson,
                fieldName = "finance",
                default = PersonalFinanceState(),
                slotId = slotId
            )
            val yearSnapshots = SerializationUtils.safeDeserialize(
                entity.yearSnapshotsJson,
                fieldName = "yearSnapshots",
                default = emptyList<YearSnapshot>(),
                slotId = slotId
            )
            val pendingEvents = SerializationUtils.safeDeserialize(
                entity.pendingEventsJson,
                fieldName = "pendingEvents",
                default = emptyList<PendingScheduledEvent>(),
                slotId = slotId
            )
            val traits = SerializationUtils.safeDeserialize(
                entity.traitsJson,
                fieldName = "traits",
                default = emptyList<String>(),
                slotId = slotId
            )
            val worldState = SerializationUtils.safeDeserialize(
                entity.worldStateJson,
                fieldName = "worldState",
                default = WorldState(),
                slotId = slotId
            )
            val activeFamilyPerkIds = SerializationUtils.safeDeserialize(
                entity.activeFamilyPerkIdsJson,
                fieldName = "activeFamilyPerkIds",
                default = emptyList<String>(),
                slotId = slotId
            )
            val will = entity.willJson?.let { json ->
                SerializationUtils.safeDeserialize(
                    json,
                    fieldName = "will",
                    default = emptyMap<String, Int>(),
                    slotId = slotId
                ).takeIf { it.isNotEmpty() }
            }
            val citizenships = SerializationUtils.safeDeserialize(
                entity.citizenshipsJson,
                fieldName = "citizenships",
                default = emptyList<String>(),
                slotId = slotId
            ).ifEmpty { listOf(entity.birthCountryCode) }
            val currentVisa = entity.currentVisa?.let { visaName ->
                runCatching { VisaType.valueOf(visaName) }.getOrNull()
            }
            val decodedChar = Character(
                name = entity.name,
                age = entity.age,
                gender = gender,
                stats = Stats(
                    health = entity.health,
                    happiness = entity.happiness,
                    smarts = entity.smarts,
                    looks = entity.looks,
                    money = entity.money,
                    karma = entity.karma.coerceIn(0, 100)
                ),
                birthYear = entity.birthYear,
                alive = entity.alive,
                countryCode = entity.countryCode,
                birthCountryCode = entity.birthCountryCode,
                secondaryCountryCode = entity.secondaryCountryCode,
                citizenships = citizenships,
                currentVisa = currentVisa,
                visaYearsRemaining = entity.visaYearsRemaining.coerceAtLeast(0),
                hasDrivingLicense = entity.hasDrivingLicense,
                will = will,
                investmentPortfolioValue = entity.investmentPortfolioValue.coerceAtLeast(0),
                lastPortfolioReturnPercent = entity.lastPortfolioReturnPercent,
                savingsBalance = entity.savingsBalance.coerceAtLeast(0),
                lastSavingsInterestPercent = entity.lastSavingsInterestPercent,
                relocationCount = entity.relocationCount,
                yearsInCurrentCountry = entity.yearsInCurrentCountry,
                lastRelocationAge = entity.lastRelocationAge,
                lastHolidayAge = entity.lastHolidayAge,
                relocationHistory = relocationHistory,
                ancestryHistory = ancestryHistory,
                avatarConfig = avatar,
                eventLog = log,
                family = family,
                education = education,
                career = career,
                assets = assets,
                pets = pets,
                criminalRecord = criminalRecord,
                activeConditions = healthConditions,
                generationNumber = entity.generationNumber,
                economicState = economicState,
                lifestyle = lifestyle,
                socialMedia = socialMedia,
                skills = skills,
                businesses = businesses,
                politics = politics,
                activeYearQuests = activeYearQuests,
                questYearStreak = entity.questYearStreak.coerceAtLeast(0),
                questsCompletedThisYear = entity.questsCompletedThisYear.coerceAtLeast(0),
                unlockedMilestoneIds = unlockedMilestoneIds,
                bucketList = bucketList,
                skillShowcaseDoneThisYear = entity.skillShowcaseDoneThisYear,
                doubleLife = doubleLife,
                socialEcosystem = socialEcosystem,
                finance = finance,
                yearSnapshots = yearSnapshots,
                pendingEvents = pendingEvents,
                traits = traits,
                rngSeed = entity.rngSeed,
                rngDrawCount = entity.rngDrawCount.coerceAtLeast(0L),
                worldState = worldState,
                activeFamilyPerkIds = activeFamilyPerkIds
            )
            val normalizedChar = JobMarketEngine.ensureCvTimelineSynced(
                WorkYearEngine.ensureAnnualGoalsInitialized(
                    EmployerEngine.ensureEmployerInitialized(
                        CompetencyEngine.ensureCompetenciesInitialized(decodedChar)
                    )
                )
            )
            SavedGameLoadResult.Success(
                SavedGame(
                    character = normalizedChar,
                    triggeredEventIds = triggeredIds.toSet(),
                    lastSavedAtMillis = entity.lastSavedAtMillis
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load save for slot ${entity.slotId}; marking corrupted", e)
            SavedGameLoadResult.Corrupted
        }
    }

    fun decodeBackup(backup: CharacterBackupEntity): MaishaSaveDocument? =
        when (val decoded = MaishaSaveCodec.decode(backup.payloadJson)) {
            is MaishaSaveDecodeResult.Success -> decoded.document
            else -> null
        }

    fun emptySlotSummary(slotId: Int, backup: CharacterBackupEntity? = null): SlotSummary {
        val validBackup = backup?.takeIf { decodeBackup(it) != null }
        return SlotSummary(
            slotId = slotId,
            name = null,
            age = null,
            alive = null,
            isEmpty = true,
            isCorrupted = false,
            hasBackup = validBackup != null,
            backupName = validBackup?.name,
            backupAge = validBackup?.age,
            backedUpAtMillis = validBackup?.backedUpAtMillis
        )
    }

    fun toSlotSummary(
        entity: CharacterEntity,
        backup: CharacterBackupEntity? = null
    ): SlotSummary {
        val validBackup = backup?.takeIf { decodeBackup(it) != null }
        return when (val result = toSavedGame(entity)) {
            is SavedGameLoadResult.Success -> {
                val character = result.game.character
                SlotSummary(
                    slotId = entity.slotId,
                    name = character.name,
                    age = character.age,
                    alive = character.alive,
                    isEmpty = false,
                    isCorrupted = false,
                    countryCode = character.countryCode,
                    avatarConfig = character.avatarConfig,
                    generationNumber = character.generationNumber,
                    netWorth = computeCharacterNetWorth(character),
                    jobTitle = character.career.currentJob?.title
                        ?: character.career.jobHistory.lastOrNull(),
                    isRetired = character.career.isRetired,
                    lastSavedAtMillis = entity.lastSavedAtMillis,
                    hasBackup = validBackup != null,
                    backupName = validBackup?.name,
                    backupAge = validBackup?.age,
                    backedUpAtMillis = validBackup?.backedUpAtMillis
                )
            }
            is SavedGameLoadResult.Corrupted -> SlotSummary(
                slotId = entity.slotId,
                name = entity.name,
                age = entity.age,
                alive = entity.alive,
                isEmpty = false,
                isCorrupted = true,
                countryCode = entity.countryCode,
                avatarConfig = SerializationUtils.safeDeserialize(
                    entity.avatarConfigJson,
                    fieldName = "avatarConfig",
                    default = AvatarConfig.DEFAULT,
                    slotId = entity.slotId
                ),
                generationNumber = entity.generationNumber,
                lastSavedAtMillis = entity.lastSavedAtMillis,
                hasBackup = validBackup != null,
                backupName = validBackup?.name,
                backupAge = validBackup?.age,
                backedUpAtMillis = validBackup?.backedUpAtMillis
            )
            SavedGameLoadResult.NotFound -> emptySlotSummary(entity.slotId, validBackup)
        }
    }
}
