package com.maisha.game.data.local

import android.content.Context
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.ads.AdFrequencyController
import com.maisha.game.billing.BillingManager
import com.maisha.game.data.AchievementRepository
import com.maisha.game.data.content.CarMakeCatalog
import com.maisha.game.data.content.StreetCatalog
import com.maisha.game.data.model.AgingDetails
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.BucketGoal
import com.maisha.game.data.model.BucketGoalKind
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CareerLegacyState
import com.maisha.game.data.model.FreelanceClient
import com.maisha.game.data.model.FreelanceState
import com.maisha.game.data.model.CampaignAgenda
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.CrimeTarget
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.ExamKind
import com.maisha.game.data.model.ExamSchedule
import com.maisha.game.data.model.ExposedSecretRecord
import com.maisha.game.data.model.EyewearStyle
import com.maisha.game.data.model.FacialHairStyle
import com.maisha.game.data.model.FameTier
import com.maisha.game.data.model.FamilyAlliance
import com.maisha.game.data.model.FamilyFeud
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.GraduationHonors
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifestyleState
import com.maisha.game.data.model.LivingStandard
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.ExecDecisionType
import com.maisha.game.data.model.ExecStrategicDecision
import com.maisha.game.data.model.GapExplanationReason
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeState
import com.maisha.game.data.model.ManagementState
import com.maisha.game.data.model.Pet
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.PortfolioAllocation
import com.maisha.game.data.model.PortfolioStrategy
import com.maisha.game.data.model.PrisonGang
import com.maisha.game.data.model.ProvenanceEntry
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.RivalContention
import com.maisha.game.data.model.SatisfactionDriver
import com.maisha.game.data.model.SchoolClique
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SecretConfrontation
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.SeparationType
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.SocialEcosystemState
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.SoftwareIncident
import com.maisha.game.data.model.SoftwareModeState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.TaxPolicyType
import com.maisha.game.data.model.TeamHierarchyTier
import com.maisha.game.data.model.UnemploymentState
import com.maisha.game.data.model.WorkLifeEffectNote
import com.maisha.game.data.model.WorkLifeState
import com.maisha.game.data.model.WeeklyTimeBreakdown
import com.maisha.game.data.model.TradeCertificate
import com.maisha.game.data.model.UniversityFunding
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.VisaType
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldModifiers
import com.maisha.game.data.model.WorldScope
import com.maisha.game.data.model.WorldState
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.RoutineDilemmaEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.WeeklyChallengeEngine
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestEngine
import com.maisha.game.domain.YearQuestKind
import com.maisha.game.domain.YearSnapshotCap
import com.maisha.game.notifications.NotificationScheduler
import com.maisha.game.ui.main.LifeViewModel
import com.maisha.game.util.SerializationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.Modifier
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PersistenceHardeningTest {

    private lateinit var context: Context
    private val openDatabases = mutableListOf<MaishaDatabase>()
    private val tempDbFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        openDatabases.forEach { runCatching { it.close() } }
        openDatabases.clear()
        tempDbFiles.forEach { file ->
            file.delete()
            File("${file.path}-wal").delete()
            File("${file.path}-shm").delete()
        }
        tempDbFiles.clear()
        // Clean standard maisha_database if created during force-stop test
        context.deleteDatabase("maisha_database")
    }

    @Test
    fun migration28To29_opensRealV28DatabaseAndLoadsAllExistingData() = runBlocking {
        val dbFile = createTempDbFile("v28_migration")
        createAndPopulateRealV28Database(dbFile)

        val migratedDb = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += migratedDb

        val repo = CharacterRepository(DirectDatabaseAccess(migratedDb))
        val loadResult = repo.loadGame(0)
        assertTrue(loadResult is SavedGameLoadResult.Success)
        val saved = (loadResult as SavedGameLoadResult.Success).game

        assertEquals("Amara Diallo", saved.character.name)
        assertEquals(29, saved.character.age)
        assertEquals("NG", saved.character.countryCode)
        assertEquals(setOf("ev_school_honors", "ev_first_job"), saved.triggeredEventIds)
        assertTrue(saved.character.hasConsequenceFlag("stoodUpToBully"))
        assertEquals(listOf("Buddy"), saved.character.pets.map { it.name })
        assertEquals(listOf("goal_home"), saved.character.bucketList.map { it.id })
        assertEquals(SkillType.PROGRAMMING, saved.character.skills.single().type)
        assertEquals(listOf("TALK", "GIFT"), saved.character.family.single().interactedTypesThisYear)

        // Newly added v29 columns get safe defaults for migrated v28 saves
        assertEquals(EconomicState(), saved.character.economicState)
        assertEquals(DoubleLifeState(), saved.character.doubleLife)
        assertEquals(SocialEcosystemState(), saved.character.socialEcosystem)
        assertEquals(PersonalFinanceState(), saved.character.finance)

        // Verify character_save_backup table exists and round-trips after migration
        val older = saved.character.copy(age = 28)
        repo.saveGame(0, older, saved.triggeredEventIds)
        repo.saveGame(0, saved.character, saved.triggeredEventIds, captureBackupFromPreviousAge = true)
        val backupRow = migratedDb.characterDao().getBackup(0)
        assertNotNull(backupRow)
        assertEquals(28, backupRow!!.age)
        assertEquals(emptyList<YearSnapshot>(), saved.character.yearSnapshots)
    }

    @Test
    fun migration29To30_opensRealV29DatabaseAndLoadsWithEmptyYearSnapshotsDefault() = runBlocking {
        val dbFile = createTempDbFile("v29_migration")
        createAndPopulateRealV29Database(dbFile)

        val migratedDb = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += migratedDb

        val repo = CharacterRepository(DirectDatabaseAccess(migratedDb))
        val loadResult = repo.loadGame(0)
        assertTrue(loadResult is SavedGameLoadResult.Success)
        val saved = (loadResult as SavedGameLoadResult.Success).game

        assertEquals("Kwame Mensah", saved.character.name)
        assertEquals(745, saved.character.finance.creditScore)
        assertEquals(48_000, saved.character.finance.countryInstrumentBalance)
        assertEquals(emptyList<YearSnapshot>(), saved.character.yearSnapshots)
    }

    @Test
    fun migration30To31_opensRealV30DatabaseAndLoadsWithEmptyPendingEventsAndTraitsDefault() = runBlocking {
        val dbFile = createTempDbFile("v30_migration")
        createAndPopulateRealV30Database(dbFile)

        val migratedDb = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += migratedDb

        val repo = CharacterRepository(DirectDatabaseAccess(migratedDb))
        val loadResult = repo.loadGame(0)
        assertTrue(loadResult is SavedGameLoadResult.Success)
        val saved = (loadResult as SavedGameLoadResult.Success).game

        assertEquals("Kwame Mensah", saved.character.name)
        assertEquals(1, saved.character.yearSnapshots.size)
        assertEquals(emptyList<PendingScheduledEvent>(), saved.character.pendingEvents)
        assertEquals(emptyList<String>(), saved.character.traits)
    }

    @Test
    fun migration31To32_opensRealV31DatabaseAndLoadsWithSafeRngDefaults() = runBlocking {
        val dbFile = createTempDbFile("v31_migration")
        createAndPopulateRealV31Database(dbFile)

        val migratedDb = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += migratedDb

        val repo = CharacterRepository(DirectDatabaseAccess(migratedDb))
        val loadResult = repo.loadGame(0)
        assertTrue(loadResult is SavedGameLoadResult.Success)
        val saved = (loadResult as SavedGameLoadResult.Success).game

        assertEquals("Kwame Mensah", saved.character.name)
        assertEquals(listOf("QUICK_LEARNER"), saved.character.traits)
        assertEquals(0L, saved.character.rngSeed)
        assertEquals(0L, saved.character.rngDrawCount)
        assertEquals(WorldState(), saved.character.worldState)
    }

    @Test
    fun migration32To33_opensRealV32DatabaseAndLoadsWithDefaultWorldState() = runBlocking {
        val dbFile = createTempDbFile("v32_migration")
        createAndPopulateRealV32Database(dbFile)

        val migratedDb = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += migratedDb

        val repo = CharacterRepository(DirectDatabaseAccess(migratedDb))
        val loadResult = repo.loadGame(0)
        assertTrue(loadResult is SavedGameLoadResult.Success)
        val saved = (loadResult as SavedGameLoadResult.Success).game

        assertEquals("Kwame Mensah", saved.character.name)
        assertEquals(99_001L, saved.character.rngSeed)
        assertEquals(17L, saved.character.rngDrawCount)
        assertEquals(WorldState(), saved.character.worldState)
    }

    @Test
    fun migration33To34_opensRealV33DatabaseAndLoadsWithDefaultFamilyPerks() = runBlocking {
        val dbFile = createTempDbFile("v33_migration")
        createAndPopulateRealV33Database(dbFile)

        val migratedDb = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += migratedDb

        val repo = CharacterRepository(DirectDatabaseAccess(migratedDb))
        val loadResult = repo.loadGame(0)
        assertTrue(loadResult is SavedGameLoadResult.Success)
        val saved = (loadResult as SavedGameLoadResult.Success).game

        assertEquals("Kwame Mensah", saved.character.name)
        assertEquals(emptyList<String>(), saved.character.activeFamilyPerkIds)
    }

    @Test
    fun yearSnapshotCap_keeps120MostRecentUniqueYearsAndPersistsRoundTrip() = runBlocking {
        val db = buildInMemoryV29Db()
        val repo = CharacterRepository(DirectDatabaseAccess(db))

        val snapshots = (1..135).map { yr ->
            YearSnapshot(
                age = yr,
                netWorth = yr * 10_000,
                cash = yr * 3_500,
                health = (95 - yr / 4).coerceIn(10, 100),
                happiness = (80 - yr / 6).coerceIn(10, 100),
                smarts = (65 + yr / 5).coerceIn(10, 100)
            )
        }
        val source = buildFullyPopulatedCharacter(alive = true).copy(yearSnapshots = snapshots)
        repo.saveGame(0, source, setOf("evt_cap"))

        val loaded = (repo.loadGame(0) as SavedGameLoadResult.Success).game.character
        assertEquals(YearSnapshotCap.MAX_ENTRIES, loaded.yearSnapshots.size)
        assertEquals(16, loaded.yearSnapshots.first().age)
        assertEquals(135, loaded.yearSnapshots.last().age)
        assertEquals(1_350_000, loaded.yearSnapshots.last().netWorth)

        // Appending duplicate age replaces in place instead of creating two entries for same age
        val updatedAge135 = YearSnapshot(135, netWorth = 2_000_000, cash = 500_000, health = 60, happiness = 75, smarts = 92)
        val merged = YearSnapshotCap.append(loaded.yearSnapshots, updatedAge135)
        assertEquals(120, merged.size)
        assertEquals(1, merged.count { it.age == 135 })
        assertEquals(2_000_000, merged.last().netWorth)
    }

    @Test
    fun fullCharacterRoundTrip_nonDefaultNestedStatesSurviveSaveAndLoadExact() = runBlocking {
        val db = buildInMemoryV29Db()
        val repo = CharacterRepository(DirectDatabaseAccess(db))

        val fullCharacter = buildFullyPopulatedCharacter(alive = false)
        val triggeredIds = setOf("evt_alpha", "evt_beta", "evt_gamma")

        repo.saveGame(slotId = 1, character = fullCharacter, triggeredEventIds = triggeredIds, savedAtMillis = 1_700_000_000_000L)

        val result = repo.loadGame(1)
        assertTrue(result is SavedGameLoadResult.Success)
        val loaded = (result as SavedGameLoadResult.Success).game

        assertEquals(fullCharacter, loaded.character)
        assertEquals(triggeredIds, loaded.triggeredEventIds)
        assertEquals(1_700_000_000_000L, loaded.lastSavedAtMillis)
    }

    @Test
    fun characterFieldsGuard_failsWhenCharacterHasUncoveredFieldOrNonDefaultFixtureLeavesDefaults() {
        val expectedFields = setOf(
            "name",
            "age",
            "gender",
            "stats",
            "birthYear",
            "alive",
            "countryCode",
            "birthCountryCode",
            "secondaryCountryCode",
            "citizenships",
            "currentVisa",
            "visaYearsRemaining",
            "hasDrivingLicense",
            "will",
            "relocationCount",
            "yearsInCurrentCountry",
            "lastRelocationAge",
            "lastHolidayAge",
            "relocationHistory",
            "ancestryHistory",
            "avatarConfig",
            "eventLog",
            "family",
            "education",
            "career",
            "assets",
            "pets",
            "criminalRecord",
            "activeConditions",
            "generationNumber",
            "economicState",
            "investmentPortfolioValue",
            "lastPortfolioReturnPercent",
            "savingsBalance",
            "lastSavingsInterestPercent",
            "lifestyle",
            "socialMedia",
            "skills",
            "businesses",
            "politics",
            "activeYearQuests",
            "questYearStreak",
            "questsCompletedThisYear",
            "unlockedMilestoneIds",
            "bucketList",
            "skillShowcaseDoneThisYear",
            "doubleLife",
            "socialEcosystem",
            "finance",
            "yearSnapshots",
            "pendingEvents",
            "traits",
            "rngSeed",
            "rngDrawCount",
            "worldState",
            "activeFamilyPerkIds"
        )

        val actualCharacterFields = Character::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .toSet()

        assertEquals(
            "Character fields changed! Wire new fields into CharacterEntity, DatabaseMigrations, " +
                "CharacterSaveMapper, CharacterRepository, PersistenceHardeningTest, and docs/PERSISTENCE_AUDIT.md.",
            expectedFields,
            actualCharacterFields
        )

        // Ensure every single field in buildFullyPopulatedCharacter differs from the Kotlin default Character
        val defaultChar = Character(
            name = "Default",
            age = 0,
            gender = Gender.MALE,
            stats = Stats(),
            birthYear = 2000
        )
        val populated = buildFullyPopulatedCharacter(alive = false)
        Character::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) }
            .forEach { field ->
                field.isAccessible = true
                val defVal = field.get(defaultChar)
                val popVal = field.get(populated)
                assertTrue(
                    "Round-trip fixture field '${field.name}' equals default value ($defVal); set non-default data in buildFullyPopulatedCharacter().",
                    defVal != popVal
                )
            }

        // Verify CharacterEntity has JSON columns for every nested sub-state
        val entityFields = CharacterEntity::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .toSet()
        listOf(
            "economicStateJson",
            "doubleLifeJson",
            "socialEcosystemJson",
            "financeJson",
            "yearSnapshotsJson",
            "pendingEventsJson",
            "traitsJson",
            "activeFamilyPerkIdsJson",
            "lastSavedAtMillis"
        ).forEach { col ->
            assertTrue("Missing CharacterEntity column '$col'", col in entityFields)
        }
    }

    @Test
    fun perColumnSafeDeserialize_corruptedNewJsonColumnFallsBackWithoutLosingSiblingStates() = runBlocking {
        val db = buildInMemoryV29Db()
        val repo = CharacterRepository(DirectDatabaseAccess(db))
        val populated = buildFullyPopulatedCharacter(alive = true)
        repo.saveGame(0, populated, setOf("e1"))

        val entity = db.characterDao().getCharacter(0)!!
        val partialCorrupt = entity.copy(
            financeJson = "{corrupted_finance",
            yearSnapshotsJson = "{not_valid_list",
            pendingEventsJson = "{corrupted_pending",
            traitsJson = "{corrupted_traits",
            activeFamilyPerkIdsJson = "{corrupted_perks"
        )

        val loadedResult = CharacterSaveMapper.toSavedGame(partialCorrupt)
        assertTrue(loadedResult is SavedGameLoadResult.Success)
        val loadedChar = (loadedResult as SavedGameLoadResult.Success).game.character

        assertEquals(PersonalFinanceState(), loadedChar.finance)
        assertEquals(emptyList<YearSnapshot>(), loadedChar.yearSnapshots)
        assertEquals(emptyList<PendingScheduledEvent>(), loadedChar.pendingEvents)
        assertEquals(emptyList<String>(), loadedChar.traits)
        assertEquals(emptyList<String>(), loadedChar.activeFamilyPerkIds)
        assertEquals(populated.economicState, loadedChar.economicState)
        assertEquals(populated.doubleLife, loadedChar.doubleLife)
        assertEquals(populated.socialEcosystem, loadedChar.socialEcosystem)
    }

    @Test
    fun autosaveCoordinator_coalescesRapidActionsAndFlushesOnStop() = runBlocking {
        val db = buildInMemoryV29Db()
        val countingDao = CountingCharacterDao(db.characterDao())
        val repo = CharacterRepository(CountingDatabaseAccess(db, countingDao))
        val coordinator = SlotAutosaveCoordinator(repo, debounceMillis = 500L)

        var current = buildFullyPopulatedCharacter(alive = true)
        repeat(8) { idx ->
            current = current.copy(stats = current.stats.copy(money = 10_000 + idx))
            coordinator.scheduleActionSave(0, current, setOf("e1"))
        }

        // Rapid taps are debounced — nothing written immediately
        assertEquals(0, countingDao.saveCalls)
        assertTrue(coordinator.hasPendingSaves())

        // Simulated Activity.onStop flushes dirty write once transactionally
        coordinator.flushAllPendingBlocking()
        assertFalse(coordinator.hasPendingSaves())
        assertEquals(1, countingDao.saveCalls)

        val reloaded = (repo.loadGame(0) as SavedGameLoadResult.Success).game.character
        assertEquals(10_007, reloaded.stats.money)
    }

    @Test
    fun ageUpCapturesBackupAndRestoreRecoversWhenPrimaryCorrupted() = runBlocking {
        val db = buildInMemoryV29Db()
        val repo = CharacterRepository(DirectDatabaseAccess(db))

        val age20 = buildFullyPopulatedCharacter(alive = true).copy(age = 20, name = "Kofi Mensah")
        repo.saveGame(0, age20, setOf("ev_20"))

        val age21 = age20.copy(
            age = 21,
            stats = age20.stats.copy(money = age20.stats.money + 50_000)
        )
        repo.saveGame(0, age21, setOf("ev_20", "ev_21"), captureBackupFromPreviousAge = true)

        // Corrupt the primary row in SQLite directly
        db.openHelper.writableDatabase.execSQL(
            "UPDATE character_save SET gender = 'NOT_VALID_ENUM' WHERE slotId = 0"
        )

        assertEquals(SavedGameLoadResult.Corrupted, repo.loadGame(0))
        val summary = repo.getAllSlots().first().first { it.slotId == 0 }
        assertTrue(summary.isCorrupted)
        assertTrue(summary.hasBackup)
        assertEquals("Kofi Mensah", summary.backupName)
        assertEquals(20, summary.backupAge)

        val restore = repo.restoreBackup(0)
        assertTrue(restore is RestoreBackupResult.Restored)
        val recovered = (repo.loadGame(0) as SavedGameLoadResult.Success).game.character
        assertEquals(20, recovered.age)
        assertEquals("Kofi Mensah", recovered.name)
        assertEquals(age20.finance, recovered.finance)
        assertEquals(age20.doubleLife, recovered.doubleLife)
    }

    @Test
    fun exportAndImportMaishaDocument_roundTripsAndRejectsInvalidOrFutureVersions() = runBlocking {
        val db = buildInMemoryV29Db()
        val repo = CharacterRepository(DirectDatabaseAccess(db))
        val source = buildFullyPopulatedCharacter(alive = true)
        val events = setOf("evt_1", "evt_2")

        repo.saveGame(0, source, events)
        val exportedJson = repo.exportSlotJson(0)
        assertNotNull(exportedJson)
        assertTrue(exportedJson!!.contains(""""format":"${MaishaSaveDocument.FORMAT_MAGIC}""""))
        assertTrue(exportedJson.contains(""""formatVersion":${MaishaSaveDocument.CURRENT_FORMAT_VERSION}"""))

        val importResult = repo.importSlotJson(2, exportedJson)
        assertTrue(importResult is ImportSaveResult.Imported)
        val loadedSlot2 = (repo.loadGame(2) as SavedGameLoadResult.Success).game
        assertEquals(source, loadedSlot2.character)
        assertEquals(events, loadedSlot2.triggeredEventIds)

        // Malformed / wrong magic / newer version must be rejected without touching slot 2
        assertTrue(repo.importSlotJson(2, "{bad json") is ImportSaveResult.InvalidFile)
        val wrongMagic = exportedJson.replace(MaishaSaveDocument.FORMAT_MAGIC, "other_game")
        assertTrue(repo.importSlotJson(2, wrongMagic) is ImportSaveResult.InvalidFile)
        val futureVersion = exportedJson.replace(
            """"formatVersion":${MaishaSaveDocument.CURRENT_FORMAT_VERSION}""",
            """"formatVersion":99"""
        )
        assertTrue(repo.importSlotJson(2, futureVersion) is ImportSaveResult.UnsupportedVersion)
        assertEquals(source, (repo.loadGame(2) as SavedGameLoadResult.Success).game.character)
    }

    @Test
    fun forceStopAndReopen_preservesCreditScoreBankruptcyDoubleLifeFeudsAlliancesAndCountryInstrument() = runBlocking {
        // 1. Seed a real disk-backed database via DatabaseHealth and drive LifeViewModel mutations
        val healthSession1 = DatabaseHealth(context)
        val repo1 = CharacterRepository(healthSession1)
        val coordinator1 = SlotAutosaveCoordinator(repo1, debounceMillis = 500L)
        val seededChar = TestFixtures.character(
            name = "Wanjiku Mwangi",
            age = 31,
            countryCode = "KE",
            stats = Stats(money = 200_000, smarts = 82, happiness = 75, karma = 68),
            career = CareerState(currentJob = TestFixtures.job(id = "eng", title = "Engineer", baseSalary = 120_000)),
            finance = PersonalFinanceState(
                creditScore = 768,
                yearsSinceBankruptcy = 3,
                creditLineBalance = 14_500,
                countryInstrumentId = "sacco_chama_ke",
                countryInstrumentBalance = 75_000
            ),
            socialEcosystem = SocialEcosystemState(
                communityStandingScore = 81,
                familyHeritage = FamilyHeritageTag.HONORED_PHILANTHROPISTS,
                activeFeuds = listOf(
                    FamilyFeud(
                        id = "feud_1",
                        rivalFamilyName = "Kibet Clan",
                        intensity = 55,
                        originReason = "Land boundary dispute",
                        yearsActive = 4
                    )
                ),
                activeAlliances = listOf(
                    FamilyAlliance(
                        id = "ally_1",
                        allyFamilyName = "Njoroge Syndicate",
                        trustLevel = 82,
                        pactReason = "Co-op trade charter",
                        yearsActive = 3
                    )
                )
            )
        )
        repo1.saveGame(0, seededChar, setOf("evt_persist_check"))

        val vm1 = createLifeViewModel(healthSession1, repo1, coordinator1, slotId = 0)
        waitUntilLoaded(vm1)

        // Perform sequential live mutations in LifeViewModel across the checked expansion systems
        vm1.onDepositCountryInstrument(25_000)
        waitUntilState(vm1) { it.finance.countryInstrumentBalance == 100_000 }

        vm1.onAdoptSecretIdentity(
            type = SecretIdentityType.SHADOW_OPERATOR,
            codename = "ObsidianOwl",
            coverStory = "Night Archivist"
        )
        waitUntilState(vm1) { it.doubleLife.activeSecret?.codename == "ObsidianOwl" }

        vm1.onDrawCreditLine(5_000)
        waitUntilState(vm1) { it.finance.creditLineBalance == 19_500 }

        // Simulate Android onStop() flushing debounced action writes before process kill
        coordinator1.flushAllPendingBlocking()

        // Snapshot expected post-action state before simulating force-stop
        val preKillChar = vm1.uiState.value.character!!
        assertEquals(100_000, preKillChar.finance.countryInstrumentBalance)
        assertEquals("sacco_chama_ke", preKillChar.finance.countryInstrumentId)
        assertEquals(768, preKillChar.finance.creditScore)
        assertEquals(3, preKillChar.finance.yearsSinceBankruptcy)
        assertEquals(19_500, preKillChar.finance.creditLineBalance)
        assertEquals("ObsidianOwl", preKillChar.doubleLife.activeSecret?.codename)
        assertEquals(1, preKillChar.socialEcosystem.activeFeuds.size)
        assertEquals(1, preKillChar.socialEcosystem.activeAlliances.size)

        // 2. Simulate Force-Stop (tear down DatabaseHealth handle completely)
        healthSession1.closeForTesting()

        // 3. Reopen cold with brand-new DatabaseHealth, Repository, Coordinator, and LifeViewModel
        val healthSession2 = DatabaseHealth(context)
        val repo2 = CharacterRepository(healthSession2)
        val coordinator2 = SlotAutosaveCoordinator(repo2, debounceMillis = 500L)
        val vm2 = createLifeViewModel(healthSession2, repo2, coordinator2, slotId = 0)
        waitUntilLoaded(vm2)

        val reopenedChar = vm2.uiState.value.character!!
        assertEquals(preKillChar.finance.creditScore, reopenedChar.finance.creditScore)
        assertEquals(3, reopenedChar.finance.yearsSinceBankruptcy)
        assertEquals(19_500, reopenedChar.finance.creditLineBalance)
        assertEquals("sacco_chama_ke", reopenedChar.finance.countryInstrumentId)
        assertEquals(100_000, reopenedChar.finance.countryInstrumentBalance)
        assertEquals("ObsidianOwl", reopenedChar.doubleLife.activeSecret?.codename)
        assertEquals("Night Archivist", reopenedChar.doubleLife.activeSecret?.coverStory)
        assertEquals("Kibet Clan", reopenedChar.socialEcosystem.activeFeuds.single().rivalFamilyName)
        assertEquals(55, reopenedChar.socialEcosystem.activeFeuds.single().intensity)
        assertEquals("Njoroge Syndicate", reopenedChar.socialEcosystem.activeAlliances.single().allyFamilyName)
        assertEquals(82, reopenedChar.socialEcosystem.activeAlliances.single().trustLevel)

        healthSession2.closeForTesting()
    }

    private fun createLifeViewModel(
        health: DatabaseHealth,
        repo: CharacterRepository,
        coordinator: SlotAutosaveCoordinator,
        slotId: Int
    ): LifeViewModel {
        val settingsRepo = SettingsRepository(context)
        val metaRepo = MetaBonusRepository(context)
        val financeEngine = FinanceEngine()
        return LifeViewModel(
            context = context,
            savedStateHandle = SavedStateHandle(mapOf("slotId" to slotId)),
            characterRepository = repo,
            autosaveCoordinator = coordinator,
            settingsRepository = settingsRepo,
            achievementRepository = AchievementRepository(health),
            gameEngine = TestFixtures.gameEngine(),
            achievementEngine = com.maisha.game.domain.AchievementEngine(financeEngine),
            careerEngine = CareerEngine(HealthEngine(), RelocationEngine()),
            financeEngine = financeEngine,
            yearQuestEngine = YearQuestEngine(),
            weeklyChallengeEngine = WeeklyChallengeEngine(),
            adFrequencyController = AdFrequencyController(metaRepo),
            notificationScheduler = NotificationScheduler.forTesting(),
            routineDilemmaEngine = RoutineDilemmaEngine(),
            billingManager = BillingManager(context, settingsRepo),
            carMakeCatalog = object : CarMakeCatalog {
                override fun makeFor(assetId: String) = "Toyota"
                override fun randomMake() = "Toyota"
            },
            streetCatalog = object : StreetCatalog {
                override fun listingFor(countryCode: String, key: String) = "Moi Avenue"
            }
        )
    }

    private fun waitUntilLoaded(vm: LifeViewModel) {
        repeat(60) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (!vm.uiState.value.isLoading && vm.uiState.value.character != null) return
            Thread.sleep(15)
        }
        error("Timed out waiting for LifeViewModel to load character")
    }

    private fun waitUntilState(vm: LifeViewModel, predicate: (Character) -> Boolean) {
        repeat(60) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val c = vm.uiState.value.character
            if (c != null && predicate(c)) return
            Thread.sleep(15)
        }
        error("Timed out waiting for LifeViewModel state predicate")
    }

    private fun createTempDbFile(prefix: String): File {
        val file = File.createTempFile(prefix, ".db", context.cacheDir)
        if (file.exists()) file.delete()
        tempDbFiles += file
        return file
    }

    private fun createAndPopulateRealV28Database(dbFile: File) {
        val callback = object : SupportSQLiteOpenHelper.Callback(28) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_save` (
                        `slotId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `gender` TEXT NOT NULL,
                        `health` INTEGER NOT NULL,
                        `happiness` INTEGER NOT NULL,
                        `smarts` INTEGER NOT NULL,
                        `looks` INTEGER NOT NULL,
                        `money` INTEGER NOT NULL,
                        `karma` INTEGER NOT NULL,
                        `birthYear` INTEGER NOT NULL,
                        `alive` INTEGER NOT NULL,
                        `countryCode` TEXT NOT NULL,
                        `birthCountryCode` TEXT NOT NULL,
                        `secondaryCountryCode` TEXT,
                        `citizenshipsJson` TEXT NOT NULL,
                        `currentVisa` TEXT,
                        `visaYearsRemaining` INTEGER NOT NULL,
                        `hasDrivingLicense` INTEGER NOT NULL,
                        `willJson` TEXT,
                        `investmentPortfolioValue` INTEGER NOT NULL,
                        `lastPortfolioReturnPercent` INTEGER NOT NULL,
                        `savingsBalance` INTEGER NOT NULL,
                        `lastSavingsInterestPercent` INTEGER NOT NULL,
                        `relocationCount` INTEGER NOT NULL,
                        `yearsInCurrentCountry` INTEGER NOT NULL,
                        `lastRelocationAge` INTEGER,
                        `lastHolidayAge` INTEGER,
                        `relocationHistoryJson` TEXT NOT NULL,
                        `ancestryHistoryJson` TEXT NOT NULL,
                        `avatarConfigJson` TEXT NOT NULL,
                        `eventLogJson` TEXT NOT NULL,
                        `triggeredEventIdsJson` TEXT NOT NULL,
                        `familyJson` TEXT NOT NULL,
                        `educationJson` TEXT NOT NULL,
                        `careerJson` TEXT NOT NULL,
                        `assetsJson` TEXT NOT NULL,
                        `petsJson` TEXT NOT NULL,
                        `criminalRecordJson` TEXT NOT NULL,
                        `healthConditionsJson` TEXT NOT NULL,
                        `generationNumber` INTEGER NOT NULL,
                        `lifestyleJson` TEXT NOT NULL,
                        `socialMediaJson` TEXT NOT NULL,
                        `skillsJson` TEXT NOT NULL,
                        `businessesJson` TEXT NOT NULL,
                        `politicsJson` TEXT NOT NULL,
                        `activeYearQuestsJson` TEXT NOT NULL,
                        `questYearStreak` INTEGER NOT NULL,
                        `questsCompletedThisYear` INTEGER NOT NULL,
                        `unlockedMilestoneIdsJson` TEXT NOT NULL,
                        `bucketListJson` TEXT NOT NULL,
                        `skillShowcaseDoneThisYear` INTEGER NOT NULL,
                        PRIMARY KEY(`slotId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `achievement_progress` (
                        `achievementId` TEXT NOT NULL,
                        `unlocked` INTEGER NOT NULL,
                        `unlockedAt` INTEGER,
                        PRIMARY KEY(`achievementId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `procedural_cache` (
                        `kind` TEXT NOT NULL,
                        `id` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`kind`, `id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"
                )
                db.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '19e44720ad9b267ab826a3ae5d035030')"
                )

                val eduJson = SerializationUtils.json.encodeToString(
                    EducationState(
                        stage = SchoolStage.GRADUATED,
                        consequenceFlags = setOf("stoodUpToBully")
                    )
                )
                val familyJson = SerializationUtils.json.encodeToString(
                    listOf(
                        Person(
                            id = "mom_1",
                            name = "Nadia Diallo",
                            relation = RelationType.MOTHER,
                            age = 55,
                            interactedTypesThisYear = listOf("TALK", "GIFT")
                        )
                    )
                )
                val petsJson = SerializationUtils.json.encodeToString(
                    listOf(Pet(id = "p_1", name = "Buddy", species = PetSpecies.DOG, age = 4))
                )
                val bucketJson = SerializationUtils.json.encodeToString(
                    listOf(BucketGoal(id = "goal_home", kind = BucketGoalKind.OWN_HOME, templateId = "buy_home"))
                )
                val skillsJson = SerializationUtils.json.encodeToString(
                    listOf(SkillProgress(type = SkillType.PROGRAMMING, level = 70))
                )

                db.execSQL(
                    """
                    INSERT INTO character_save (
                        slotId, name, age, gender, health, happiness, smarts, looks, money, karma,
                        birthYear, alive, countryCode, birthCountryCode, secondaryCountryCode,
                        citizenshipsJson, currentVisa, visaYearsRemaining, hasDrivingLicense, willJson,
                        investmentPortfolioValue, lastPortfolioReturnPercent, savingsBalance,
                        lastSavingsInterestPercent, relocationCount, yearsInCurrentCountry,
                        lastRelocationAge, lastHolidayAge, relocationHistoryJson, ancestryHistoryJson,
                        avatarConfigJson, eventLogJson, triggeredEventIdsJson, familyJson,
                        educationJson, careerJson, assetsJson, petsJson, criminalRecordJson,
                        healthConditionsJson, generationNumber, lifestyleJson, socialMediaJson,
                        skillsJson, businessesJson, politicsJson, activeYearQuestsJson,
                        questYearStreak, questsCompletedThisYear, unlockedMilestoneIdsJson,
                        bucketListJson, skillShowcaseDoneThisYear
                    ) VALUES (
                        0, 'Amara Diallo', 29, 'FEMALE', 88, 76, 84, 71, 45000, 62,
                        1997, 1, 'NG', 'NG', NULL,
                        '["NG"]', NULL, 0, 1, NULL,
                        12000, 8, 9000,
                        4, 0, 29,
                        NULL, NULL, '[]', '[]',
                        '{"skinTone":4,"hairStyle":3,"hairColor":1,"outfitColor":5}',
                        '["Age 29"]', '["ev_school_honors","ev_first_job"]', ?,
                        ?, '{}', '[]', ?, '{}',
                        '[]', 1, '{}', '{}',
                        ?, '[]', '{}', '[]',
                        2, 1, '["ms_grad"]',
                        ?, 0
                    )
                    """.trimIndent(),
                    arrayOf<Any>(familyJson, eduJson, petsJson, skillsJson, bucketJson)
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun createAndPopulateRealV29Database(dbFile: File) {
        val callback = object : SupportSQLiteOpenHelper.Callback(29) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_save` (
                        `slotId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `gender` TEXT NOT NULL,
                        `health` INTEGER NOT NULL,
                        `happiness` INTEGER NOT NULL,
                        `smarts` INTEGER NOT NULL,
                        `looks` INTEGER NOT NULL,
                        `money` INTEGER NOT NULL,
                        `karma` INTEGER NOT NULL,
                        `birthYear` INTEGER NOT NULL,
                        `alive` INTEGER NOT NULL,
                        `countryCode` TEXT NOT NULL,
                        `birthCountryCode` TEXT NOT NULL,
                        `secondaryCountryCode` TEXT,
                        `citizenshipsJson` TEXT NOT NULL,
                        `currentVisa` TEXT,
                        `visaYearsRemaining` INTEGER NOT NULL,
                        `hasDrivingLicense` INTEGER NOT NULL,
                        `willJson` TEXT,
                        `investmentPortfolioValue` INTEGER NOT NULL,
                        `lastPortfolioReturnPercent` INTEGER NOT NULL,
                        `savingsBalance` INTEGER NOT NULL,
                        `lastSavingsInterestPercent` INTEGER NOT NULL,
                        `relocationCount` INTEGER NOT NULL,
                        `yearsInCurrentCountry` INTEGER NOT NULL,
                        `lastRelocationAge` INTEGER,
                        `lastHolidayAge` INTEGER,
                        `relocationHistoryJson` TEXT NOT NULL,
                        `ancestryHistoryJson` TEXT NOT NULL,
                        `avatarConfigJson` TEXT NOT NULL,
                        `eventLogJson` TEXT NOT NULL,
                        `triggeredEventIdsJson` TEXT NOT NULL,
                        `familyJson` TEXT NOT NULL,
                        `educationJson` TEXT NOT NULL,
                        `careerJson` TEXT NOT NULL,
                        `assetsJson` TEXT NOT NULL,
                        `petsJson` TEXT NOT NULL,
                        `criminalRecordJson` TEXT NOT NULL,
                        `healthConditionsJson` TEXT NOT NULL,
                        `generationNumber` INTEGER NOT NULL,
                        `lifestyleJson` TEXT NOT NULL,
                        `socialMediaJson` TEXT NOT NULL,
                        `skillsJson` TEXT NOT NULL,
                        `businessesJson` TEXT NOT NULL,
                        `politicsJson` TEXT NOT NULL,
                        `activeYearQuestsJson` TEXT NOT NULL,
                        `questYearStreak` INTEGER NOT NULL,
                        `questsCompletedThisYear` INTEGER NOT NULL,
                        `unlockedMilestoneIdsJson` TEXT NOT NULL,
                        `bucketListJson` TEXT NOT NULL,
                        `skillShowcaseDoneThisYear` INTEGER NOT NULL,
                        `economicStateJson` TEXT NOT NULL,
                        `doubleLifeJson` TEXT NOT NULL,
                        `socialEcosystemJson` TEXT NOT NULL,
                        `financeJson` TEXT NOT NULL,
                        `lastSavedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`slotId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_save_backup` (
                        `slotId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `countryCode` TEXT NOT NULL,
                        `netWorth` INTEGER NOT NULL,
                        `backedUpAtMillis` INTEGER NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        PRIMARY KEY(`slotId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `achievement_progress` (
                        `achievementId` TEXT NOT NULL,
                        `unlocked` INTEGER NOT NULL,
                        `unlockedAt` INTEGER,
                        PRIMARY KEY(`achievementId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `procedural_cache` (
                        `kind` TEXT NOT NULL,
                        `id` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`kind`, `id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"
                )
                db.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'a7980bed013108d28c75b72c34697335')"
                )
                val finJson = SerializationUtils.json.encodeToString(
                    PersonalFinanceState(creditScore = 745, countryInstrumentId = "sacco_chama_ke", countryInstrumentBalance = 48_000)
                )
                db.execSQL(
                    """
                    INSERT INTO character_save (
                        slotId, name, age, gender, health, happiness, smarts, looks, money, karma,
                        birthYear, alive, countryCode, birthCountryCode, secondaryCountryCode,
                        citizenshipsJson, currentVisa, visaYearsRemaining, hasDrivingLicense, willJson,
                        investmentPortfolioValue, lastPortfolioReturnPercent, savingsBalance,
                        lastSavingsInterestPercent, relocationCount, yearsInCurrentCountry,
                        lastRelocationAge, lastHolidayAge, relocationHistoryJson, ancestryHistoryJson,
                        avatarConfigJson, eventLogJson, triggeredEventIdsJson, familyJson,
                        educationJson, careerJson, assetsJson, petsJson, criminalRecordJson,
                        healthConditionsJson, generationNumber, lifestyleJson, socialMediaJson,
                        skillsJson, businessesJson, politicsJson, activeYearQuestsJson,
                        questYearStreak, questsCompletedThisYear, unlockedMilestoneIdsJson,
                        bucketListJson, skillShowcaseDoneThisYear, economicStateJson, doubleLifeJson,
                        socialEcosystemJson, financeJson, lastSavedAtMillis
                    ) VALUES (
                        0, 'Kwame Mensah', 34, 'MALE', 85, 80, 82, 74, 92000, 65,
                        1992, 1, 'GH', 'GH', NULL,
                        '["GH"]', NULL, 0, 1, NULL,
                        25000, 7, 15000,
                        4, 0, 34,
                        NULL, NULL, '[]', '[]',
                        '{"skinTone":4,"hairStyle":2,"hairColor":1,"outfitColor":3}',
                        '["Age 34"]', '["ev_grad"]', '[]',
                        '{}', '{}', '[]', '[]', '{}',
                        '[]', 1, '{}', '{}',
                        '[]', '[]', '{}', '[]',
                        1, 2, '[]',
                        '[]', 0, '{}', '{}',
                        '{}', ?, 1700000000000
                    )
                    """.trimIndent(),
                    arrayOf<Any>(finJson)
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun createAndPopulateRealV30Database(dbFile: File) {
        createAndPopulateRealV29Database(dbFile)
        val upgradeCallback = object : SupportSQLiteOpenHelper.Callback(30) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                if (oldVersion < 30) {
                    db.execSQL("ALTER TABLE character_save ADD COLUMN yearSnapshotsJson TEXT NOT NULL DEFAULT '[]'")
                    db.execSQL(
                        """
                        UPDATE character_save SET yearSnapshotsJson = '[{"age":34,"netWorth":140000,"cash":92000,"health":85,"happiness":80,"smarts":82}]'
                        WHERE slotId = 0
                        """.trimIndent()
                    )
                }
            }
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(upgradeCallback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun createAndPopulateRealV31Database(dbFile: File) {
        createAndPopulateRealV30Database(dbFile)
        val upgradeCallback = object : SupportSQLiteOpenHelper.Callback(31) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                if (oldVersion < 31) {
                    db.execSQL("ALTER TABLE character_save ADD COLUMN pendingEventsJson TEXT NOT NULL DEFAULT '[]'")
                    db.execSQL("ALTER TABLE character_save ADD COLUMN traitsJson TEXT NOT NULL DEFAULT '[]'")
                    db.execSQL(
                        """
                        UPDATE character_save SET traitsJson = '["QUICK_LEARNER"]'
                        WHERE slotId = 0
                        """.trimIndent()
                    )
                }
            }
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(upgradeCallback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun createAndPopulateRealV32Database(dbFile: File) {
        createAndPopulateRealV31Database(dbFile)
        val upgradeCallback = object : SupportSQLiteOpenHelper.Callback(32) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                if (oldVersion < 32) {
                    db.execSQL("ALTER TABLE character_save ADD COLUMN rngSeed INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE character_save ADD COLUMN rngDrawCount INTEGER NOT NULL DEFAULT 0")
                    db.execSQL(
                        """
                        UPDATE character_save SET rngSeed = 99001, rngDrawCount = 17
                        WHERE slotId = 0
                        """.trimIndent()
                    )
                }
            }
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(upgradeCallback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun createAndPopulateRealV33Database(dbFile: File) {
        createAndPopulateRealV32Database(dbFile)
        val upgradeCallback = object : SupportSQLiteOpenHelper.Callback(33) {
            override fun onCreate(db: SupportSQLiteDatabase) = Unit
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                if (oldVersion < 33) {
                    db.execSQL("ALTER TABLE character_save ADD COLUMN worldStateJson TEXT NOT NULL DEFAULT '{}'")
                }
            }
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(upgradeCallback)
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun buildInMemoryV29Db(): MaishaDatabase {
        val db = Room.inMemoryDatabaseBuilder(context, MaishaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDatabases += db
        return db
    }

    private fun buildFullyPopulatedCharacter(alive: Boolean): Character = Character(
        name = "Zuri Adebayo",
        age = 44,
        gender = Gender.FEMALE,
        stats = Stats(health = 84, happiness = 79, smarts = 91, looks = 77, money = 325_000, karma = 87),
        birthYear = 1982,
        alive = alive,
        countryCode = "NG",
        birthCountryCode = "KE",
        secondaryCountryCode = "GB",
        citizenships = listOf("KE", "NG"),
        currentVisa = VisaType.WORK,
        visaYearsRemaining = 4,
        hasDrivingLicense = true,
        will = mapOf("child_1" to 70, "spouse_1" to 30),
        relocationCount = 2,
        yearsInCurrentCountry = 6,
        lastRelocationAge = 38,
        lastHolidayAge = 43,
        relocationHistory = listOf("KE->GB", "GB->NG"),
        ancestryHistory = listOf(
            AncestryEntry(
                generationNumber = 1,
                characterName = "Otieno Adebayo",
                countryCode = "KE",
                relocatedTo = listOf("NG"),
                ageAtDeath = 81,
                cause = "Peaceful sleep",
                birthYear = 1901,
                deathYear = 1982,
                peakNetWorth = 980_000,
                finalNetWorth = 840_000,
                childrenCount = 3,
                headlineOccupation = "Civil Engineer",
                dominantTraits = listOf("PERFECTIONIST", "FRUGAL"),
                ribbonName = "BUILDER",
                heirloomsHeldCount = 2,
                estateAssetsHeldCount = 1
            )
        ),
        avatarConfig = AvatarConfig(
            skinTone = 5,
            hairStyle = 6,
            hairColor = 4,
            outfitColor = 7,
            accessoryId = 2,
            facialFeature = 3,
            facialHair = FacialHairStyle.GOATEE,
            eyewear = EyewearStyle.SUNGLASSES,
            agingDetails = AgingDetails.WRINKLES_AND_GRAYING
        ),
        eventLog = listOf("── Age 44 ──", "Expanded Harbor Tech into Lagos"),
        family = listOf(
            Person(
                id = "spouse_1",
                name = "Chidi Eze",
                relation = RelationType.SPOUSE,
                gender = Gender.MALE,
                age = 43,
                alive = true,
                relationshipLevel = 88,
                stats = Stats(health = 80, happiness = 82, smarts = 78, looks = 75, money = 50_000, karma = 70),
                dateOfPartnership = 28,
                isMarried = true,
                avatarConfig = AvatarConfig(skinTone = 4, hairStyle = 2, hairColor = 1, outfitColor = 6),
                complimentsThisYear = 1,
                countryCode = "NG",
                secondaryCountryCode = "KE",
                milestones = listOf(
                    RelationshipMilestone(
                        ageAtEvent = 30,
                        description = "Married in Abuja",
                        kind = MilestoneKind.MARRIED.name,
                        subjectName = "Chidi Eze"
                    )
                ),
                interactedThisYear = true,
                prenupSigned = true,
                isAdopted = false,
                occupation = "Architect",
                crazy = 14,
                stage = RelationshipStage.MARRIED,
                interactedTypesThisYear = listOf("TALK", "GIFT"),
                socialBond = SocialBondType.FAMILY_ALLY,
                feudFamilyName = "Eze House",
                traits = listOf("PEACEMAKER", "CHARISMATIC")
            )
        ),
        education = EducationState(
            stage = SchoolStage.GRADUATED,
            currentGrade = 4,
            gpa = 3.75f,
            expelled = false,
            droppedOutFrom = null,
            courseOfStudy = "Computer Science",
            universityMajor = UniversityMajor.COMPUTER_SCIENCE,
            universityFunding = UniversityFunding.SCHOLARSHIP,
            studentLoanBalance = 18_500,
            tuitionPerYear = 45_000,
            scholarshipActive = true,
            graduationHonors = GraduationHonors.MAGNA_CUM_LAUDE,
            campusJobDoneThisYear = true,
            internshipDoneThisYear = true,
            internshipYearsCompleted = 2,
            pendingCareerTrackOffer = false,
            schoolName = "University of Lagos",
            kcpePassed = true,
            kcseGrade = "A-",
            plannedStudyEffort = StudyEffort.HARD,
            schoolClub = SchoolClub.CODING,
            clubRank = ClubRank.CAPTAIN,
            clubSkill = 82,
            clubPrestige = 76,
            clubActivityDoneThisYear = true,
            clubMajorEventReady = true,
            clubAwardsWon = 3,
            clubYearsAsCaptain = 2,
            clubResumeClub = SchoolClub.CODING,
            clubFundraiserDoneThisYear = true,
            clubRivalryDoneThisYear = true,
            clubStrategyDoneThisYear = true,
            clubMentoringDoneThisYear = true,
            clubFame = 45,
            clubLetterJacket = true,
            schoolPeople = listOf(
                SchoolPerson(
                    id = "sp_1",
                    name = "Tunde",
                    role = SchoolRole.BEST_CLASSMATE,
                    age = 17,
                    relationshipLevel = 84,
                    traits = listOf("Sharp"),
                    clique = SchoolClique.NERDS
                )
            ),
            schoolReputation = 86,
            academicActionDoneThisYear = true,
            socialActionDoneThisYear = true,
            detentionYears = 1,
            detentionCountThisYear = 1,
            pendingExpulsionHearing = false,
            onProbation = false,
            detentionServedThisYear = true,
            principalAppealDoneThisYear = false,
            failedExamStreak = 0,
            pendingExams = listOf(
                ExamSchedule(
                    id = "ex_fin",
                    kind = ExamKind.NATIONAL_EXIT,
                    title = "WAEC",
                    yearsUntilDue = 1,
                    preparedness = 90
                )
            ),
            examStress = 18,
            examPrepDoneThisYear = true,
            plannedCheatOnExam = false,
            lastExamSummary = "Honors distinction",
            childhoodAptitude = ChildhoodAptitude.TECH_TINKERING,
            aptitudeScore = 78,
            aptitudeExploredThisYear = true,
            schoolClique = SchoolClique.NERDS,
            cliqueStanding = 88,
            parentalTrust = 92,
            curfewHour = 23,
            consequenceFlags = setOf("stoodUpToBully", "published_student_leak"),
            tradeCertificates = setOf(TradeCertificate.IT_CLOUD_BOOTCAMP),
            nightSchoolAttendedThisYear = true,
            passionPracticedThisYear = true
        ),
        career = CareerState(
            currentJob = Job(
                id = "cloud_architect",
                title = "Cloud Systems Specialist",
                minEducation = SchoolStage.GRADUATED,
                baseSalary = 680_000,
                level = 7,
                performanceScore = 88,
                minFollowers = 1_000,
                skillBypass = SkillType.PROGRAMMING,
                minSkillLevel = 60,
                isMilitary = false,
                requiresDrivingLicense = true,
                requiredLicense = CareerLicense.ENGINEERING_CHARTER,
                requiredTrade = TradeCertificate.IT_CLOUD_BOOTCAMP
            ),
            careerMigrationVersion = 1,
            industryId = "technology",
            pathId = "tech_cloud_infra",
            roleId = "tech_cloud_infra_mgr_l7",
            branchId = "manager",
            preferredBranchId = "manager",
            unlockedBranchIds = listOf("core", "manager"),
            competencies = mapOf(
                com.maisha.game.data.model.CompetencyType.TECHNICAL to 82,
                com.maisha.game.data.model.CompetencyType.ANALYTICAL to 78,
                com.maisha.game.data.model.CompetencyType.COMMUNICATION to 70,
                com.maisha.game.data.model.CompetencyType.LEADERSHIP to 75,
                com.maisha.game.data.model.CompetencyType.CREATIVITY to 60,
                com.maisha.game.data.model.CompetencyType.SALES to 45,
                com.maisha.game.data.model.CompetencyType.FINANCE to 58,
                com.maisha.game.data.model.CompetencyType.MANUAL_TRADE to 35,
                com.maisha.game.data.model.CompetencyType.CARE_EMPATHY to 52,
                com.maisha.game.data.model.CompetencyType.ORGANISATION to 74,
                com.maisha.game.data.model.CompetencyType.NEGOTIATION to 64,
                com.maisha.game.data.model.CompetencyType.RESILIENCE to 80
            ),
            competenciesSeeded = true,
            pathXp = mapOf("tech_cloud_infra" to 620, "tech_software" to 180),
            industryYears = mapOf("technology" to 9),
            roleXp = 140,
            trainingActionsUsedThisYear = 1,
            certificationExamDoneThisYear = true,
            competencyIdleYears = mapOf(com.maisha.game.data.model.CompetencyType.MANUAL_TRADE to 2),
            employersById = mapOf(
                "emp_test_1" to com.maisha.game.data.model.EmployerProfile(
                    id = "emp_test_1",
                    name = "Kilimani Cloud Systems Ltd",
                    industryId = "technology",
                    sizeBand = com.maisha.game.data.model.EmployerSizeBand.MEDIUM,
                    countryCode = "KE",
                    city = "Nairobi",
                    ageYears = 9,
                    reputation = 72,
                    financialHealth = 78,
                    culture = com.maisha.game.data.model.CompanyCulture(76, 62, 84, 66, 70, 74),
                    benefits = com.maisha.game.data.model.BenefitsPackage(
                        healthCover = com.maisha.game.data.model.HealthCoverTier.COMPREHENSIVE,
                        pensionMatchPct = 7,
                        paidLeaveDays = 24,
                        parentalLeaveWeeks = 14,
                        remotePolicy = com.maisha.game.data.model.RemotePolicy.HYBRID,
                        housingAllowanceKenya = 60_000,
                        transportAllowanceKenya = 24_000,
                        mealAllowanceKenya = 18_000,
                        bonusStyle = com.maisha.game.data.model.BonusStyle.EQUITY_HEAVY,
                        trainingBudgetKenya = 45_000
                    )
                )
            ),
            currentEmployerId = "emp_test_1",
            employerEquityUnits = 3,
            annualRaiseFreezeYears = 0,
            employerEquityCashoutTotal = 120_000,
            lastCorporateEventNote = "Strong Q4 profitability expansion.",
            yearPlan = com.maisha.game.data.model.YearPlan(coreDuties = 5, stretchProjects = 2, learning = 2, networking = 1, wellbeing = 0),
            yearPlanCustomizedThisYear = true,
            annualGoals = listOf(
                com.maisha.game.data.model.WorkGoal(
                    id = "g1_2025",
                    metric = com.maisha.game.data.model.WorkGoalMetric.PROJECTS_SHIPPED,
                    title = "Ship Core Platform",
                    targetLabel = "3 releases",
                    progressPct = 85,
                    completed = true
                )
            ),
            activeStretchProjects = listOf(
                com.maisha.game.data.model.StretchProject(
                    id = "proj_2025",
                    title = "Cross-Team Architecture Shift",
                    durationYears = 2,
                    yearsCompleted = 1,
                    riskPct = 24
                )
            ),
            lastPerformanceReview = com.maisha.game.data.model.PerformanceReview(
                year = 2025,
                rating = com.maisha.game.data.model.PerformanceRating.EXCEEDS,
                score = 88,
                narrativeLines = listOf("Delivered key architecture goals ahead of schedule."),
                raisePct = 6,
                bonusCash = 40_000,
                promotionEligible = true
            ),
            reputation = 78,
            networkContacts = listOf(
                com.maisha.game.data.model.NetworkContact(
                    id = "net_1",
                    name = "Grace Wambui",
                    roleTitle = "Engineering Director",
                    employerName = "Kilimani Cloud Systems Ltd",
                    industryId = "technology",
                    strength = 72,
                    isMentor = true,
                    lastContactYear = 2025
                )
            ),
            referenceStrength = 82,
            reliabilityScore = 88,
            currentJobStartYear = 2022,
            cvTimeline = listOf(
                com.maisha.game.data.model.CareerHistoryEntry(
                    employerId = "emp_test_1",
                    employerName = "Kilimani Cloud Systems Ltd",
                    jobTitle = "Senior Developer",
                    industryId = "technology",
                    roleLevel = 4,
                    startYear = 2022,
                    endYear = null,
                    separationReason = "Active"
                )
            ),
            equityGrants = listOf(
                com.maisha.game.data.model.EquityGrant(
                    id = "eq_emp_test_1_2022",
                    employerId = "emp_test_1",
                    employerName = "Kilimani Cloud Systems Ltd",
                    industryId = "technology",
                    totalUnits = 400,
                    grantYear = 2022,
                    yearsServed = 3,
                    vestedUnits = 300,
                    currentUnitValueCash = 1_500
                )
            ),
            accumulatedPensionPool = 185_000,
            jobHistory = listOf("Junior Developer", "Mid-Level Developer"),
            yearsAtCurrentJob = 7,
            isRetired = false,
            pensionAmount = 0,
            sideHustleDoneThisYear = true,
            workEffortThisYear = WorkEffort.GRIND,
            plannedWorkEffort = WorkEffort.GRIND,
            isDeployed = false,
            pendingDeployment = false,
            careerTrack = CareerTrack.SOFTWARE,
            trackLevel = 3,
            trackProgress = 64,
            partTimeWorkedThisYear = false,
            activePartTimeJob = PartTimeJob.FREELANCE_CODER,
            partTimeEarningsCollected = 15_000,
            partTimeHoursWorked = 120,
            energyLevel = 72,
            energyRestedThisYear = true,
            companyName = "Horizon Labs",
            performance = 88.5f,
            stress = 34.25f,
            bossRelationship = 74,
            colleagueRelationships = mapOf("Ada" to 85),
            workplaceRoster = listOf(
                WorkplacePerson(
                    id = "wp_1",
                    name = "Ada Obi",
                    role = "Principal Engineer",
                    relationshipLevel = 82,
                    competence = 90,
                    strictness = 40,
                    isSupervisor = true,
                    interactedThisYear = true,
                    isMentor = true,
                    tier = TeamHierarchyTier.SUPERVISOR,
                    ambition = 70,
                    loyalty = 88,
                    personalityTags = listOf("Strategic", "Warm"),
                    keyCompetency = CompetencyType.LEADERSHIP,
                    employerId = "emp_horizon",
                    protegeProgress = 50,
                    isProtege = false,
                    reportPerformance = 82,
                    disciplinaryWarnings = 0,
                    workloadDelegated = false
                )
            ),
            mentorPersonId = "wp_1",
            activeRivalContention = RivalContention(
                rivalPersonId = "wp_rival",
                rivalName = "Kofi Mensah",
                rivalRoleTitle = "Senior Engineer",
                targetLevel = 5,
                playerScore = 76,
                rivalScore = 79,
                playerWon = false,
                resolvedResponse = "STAY"
            ),
            managementState = ManagementState(
                teamMorale = 78,
                teamDelivery = 81,
                departmentBudgetScaled = 240_000,
                boardRapport = 74,
                activeExecDecisions = listOf(
                    ExecStrategicDecision(
                        id = "exec_pivot_1",
                        type = ExecDecisionType.STRATEGIC_PIVOT,
                        title = "Multi-Year Product Line Pivot",
                        costScaled = 220_000,
                        durationYears = 2,
                        yearsRemaining = 1,
                        expectedUpsidePct = 22
                    )
                ),
                protegeGraduations = 2,
                legacyMentorshipPoints = 30,
                managementActionsDoneThisYear = setOf("COACH:wp_2"),
                execActionsDoneThisYear = 1,
                totalHiresMade = 3,
                totalFiringsMade = 1,
                totalReportPromotions = 2,
                delegatedWorkloadActive = true
            ),
            jobModeState = JobModeState(
                activeModeId = JobModeId.SOFTWARE,
                actionsUsedThisYear = 1,
                maxActionsPerYear = 3,
                energySpentThisYear = 13,
                hoursLoggedThisYear = 12,
                recentOutcomeNote = "Shipped milestone release.",
                software = SoftwareModeState(
                    primaryStack = "Kotlin / Compose Multiplatform",
                    stackCurrency = 90,
                    featuresShippedThisYear = 2,
                    technicalDebt = 18,
                    openSourceReputation = 48,
                    sideProjectsLaunched = 2,
                    onCallIncidentsResolved = 3,
                    layoffExposure = 8,
                    activeIncidents = listOf(SoftwareIncident(id = "inc_p1", title = "Latency spike", severity = "SEV-2", resolved = true))
                )
            ),
            civilExamPassed = true,
            nationalServiceCompleted = true,
            apprenticeshipCompleted = false,
            activeApprenticeshipYearsRemaining = 1,
            activeApprenticeshipTrade = TradeCertificate.IT_CLOUD_BOOTCAMP,
            isInformalWork = false,
            isOverseasContractActive = true,
            overseasHostCountryCode = "GB",
            jobSatisfaction = 78,
            workLifeState = WorkLifeState(
                weeklyHoursWorked = 44,
                commuteHoursPerWeek = 4,
                annualCommuteCostScaled = 32_000,
                leaveDaysRemaining = 18,
                leaveTakenThisYear = true,
                sabbaticalsTaken = 1,
                lowSatisfactionStreakYears = 0,
                quitRiskPct = 4,
                topSatisfactionDrivers = listOf(
                    SatisfactionDriver("pay_fairness", "Fair Pay", 12, "Above band mid (+12).")
                ),
                activeCrossEffects = listOf(
                    WorkLifeEffectNote("Sleep & Mood", "-1 Mood", "Peak sprint quarter.")
                ),
                weeklyBreakdown = WeeklyTimeBreakdown(44, 4, 66, 54)
            ),
            unemploymentState = UnemploymentState(
                isActive = false,
                lastSeparationType = SeparationType.LAYOFF,
                lastEmployerName = "PastCo",
                lastRoleTitle = "Engineer",
                lastRoleLevel = 4,
                lastPathId = "tech_software",
                lastRoleXp = 90,
                severancePaidScaled = 120_000,
                annualUnemploymentBenefitScaled = 80_000,
                benefitsYearsRemaining = 1,
                benefitsContinuationMonths = 4,
                savingsRunwayMonths = 12,
                stigmaLevel = 5,
                gapExplanationReason = GapExplanationReason.RETRAINING,
                wrongfulDismissalClaimFiled = false,
                whistleblowerClaimFiled = false,
                retrainedThisGap = true
            ),
            internalVentureSeeded = true,
            freelanceState = FreelanceState(
                isFreelancing = true,
                fieldLabel = "Software Architecture Consulting",
                dayRateScaled = 45_000,
                utilisationPct = 78,
                clients = listOf(
                    FreelanceClient(
                        id = "cl_1",
                        name = "Savannah Systems",
                        monthlyRetainerScaled = 95_000,
                        isRetainer = true,
                        invoicingDelayYears = 0,
                        renewalYearsRemaining = 2
                    )
                ),
                pendingReceivablesScaled = 24_000,
                portfolioStrength = 74,
                freelancerReputation = 82,
                gigRatingPct = 91,
                completedGigsCount = 6,
                lastYearFreelanceNetScaled = 540_000,
                voluntaryPensionContributedScaled = 120_000
            ),
            careerLegacy = CareerLegacyState(
                peakRoleTitle = "Principal Systems Architect",
                peakRoleLevel = 6,
                awardsWon = listOf("Sector Excellence Award"),
                publicationsOrPatents = 3,
                phasedRetirementActive = false,
                consultingAfterRetirementActive = true,
                unretireCount = 1,
                goldenHandshakeScaled = 420_000,
                farewellMentoredNames = listOf("Amina O.", "David K."),
                pendingRetirementFarewell = false,
                ageBiasContestedCount = 1
            ),
            lastSeveranceReceivedThisYear = 120_000,
            lastUnemploymentBenefitReceivedThisYear = 80_000,
            officeWorkActionDoneThisYear = true,
            kissUpDoneThisYear = true,
            askPromotionDoneThisYear = false,
            networkColleagueDoneThisYear = true,
            promotionsEarned = 3,
            athleticism = 62,
            musicalTalent = 48,
            fame = 39,
            endorsementActive = true,
            endorsementPayoutPerYear = 40_000,
            gymTrainedThisYear = true,
            musicTrainedThisYear = false,
            talentGigDoneThisYear = true,
            fameIdleYears = 1,
            onPip = true,
            pipDeliverableCompletedThisYear = true,
            pipAppealedThisYear = false,
            acquiredLicenses = setOf(CareerLicense.ENGINEERING_CHARTER, CareerLicense.EXECUTIVE_MBA),
            licenseExamAttemptedThisYear = true
        ),
        assets = listOf(
            Asset(
                id = "house_lagos",
                catalogId = "villa_lekki",
                type = AssetType.HOUSE,
                name = "Lekki Waterside Villa",
                purchasePrice = 950_000,
                currentValue = 1_150_000,
                condition = 94,
                monthlyUpkeep = 4_200,
                isHeirloom = true,
                generationAcquired = 1,
                isRentedOut = true,
                tenantHappiness = 85,
                renovationLevel = 2,
                mortgageBalance = 240_000,
                annualMortgagePayment = 26_000,
                mortgageInterestRate = 0.065,
                servicedThisYear = true,
                isFamilyEstate = true,
                familyHistoryNote = "Built by Grandfather Otieno.",
                provenance = listOf(
                    ProvenanceEntry(
                        generation = 1,
                        ownerName = "Otieno Adebayo",
                        year = 1978,
                        countryCode = "NG",
                        note = "Built family home"
                    )
                )
            )
        ),
        pets = listOf(
            Pet(
                id = "pet_simba",
                name = "Simba",
                species = PetSpecies.DOG,
                age = 5,
                health = 92,
                relationshipLevel = 88,
                playedThisYear = true,
                caredThisYear = true
            )
        ),
        criminalRecord = CriminalRecord(
            hasRecord = true,
            timesArrested = 1,
            currentlyIncarcerated = false,
            yearsRemaining = 0,
            lastArrestAge = 24,
            crimeAttemptsThisYear = 1,
            awaitingTrial = false,
            pendingCrimeType = null,
            totalSentenceYears = 2,
            yearsServed = 2,
            negativePrisonEvents = 0,
            paroleBonus = 3,
            recordExpunged = true,
            notoriety = 28,
            heatLevel = 15,
            casedTarget = CrimeTarget.HEIST_JEWELRY,
            heatActionDoneThisYear = true,
            cellblockStanding = 68,
            prisonGang = PrisonGang.YARD_SYNDICATE,
            escapeAttemptsCount = 1,
            prisonJobDoneThisYear = false,
            inmateRivalryHeat = 22,
            bailPosted = true
        ),
        activeConditions = listOf(
            HealthCondition(
                id = "cond_bp",
                name = "Hypertension",
                severity = 2,
                treated = true,
                yearsUntreated = 0,
                isChronic = true
            )
        ),
        generationNumber = 3,
        economicState = EconomicState(
            climate = EconomicClimate.INFLATION_SURGE,
            marketModifier = 1.25f
        ),
        investmentPortfolioValue = 420_000,
        lastPortfolioReturnPercent = 14,
        savingsBalance = 95_000,
        lastSavingsInterestPercent = 6,
        lifestyle = LifestyleState(
            hasGymMembership = true,
            isVegan = true,
            hasTherapist = true,
            hasHealthInsurance = true,
            livingStandard = LivingStandard.COMFORTABLE,
            socializedThisYear = true,
            portfolioStrategy = PortfolioStrategy.AGGRESSIVE
        ),
        socialMedia = SocialMediaState(
            hasAccount = true,
            followers = 185_000,
            isVerified = true,
            monetizedThisYear = true,
            fameTier = FameTier.NATIONAL,
            reputation = 89,
            creatorBurnout = 35,
            activeBrandDeal = "Pulse Audio",
            brandDealDoneThisYear = true,
            collabDoneThisYear = true,
            detoxDoneThisYear = false,
            postDoneThisYear = true,
            dramaActive = true,
            scandalMessage = "Leaked keynote slides"
        ),
        skills = listOf(
            SkillProgress(type = SkillType.PROGRAMMING, level = 92),
            SkillProgress(type = SkillType.WRITING, level = 68)
        ),
        businesses = listOf(
            Business(
                id = "biz_1",
                name = "Kora Grid Ltd",
                industry = BusinessIndustry.TECH,
                valuation = 1_450_000,
                revenue = 620_000,
                employeeCount = 18,
                lastYearProfit = 210_000,
                stage = CompanyStage.GROWTH,
                annualBurn = 390_000,
                equityShare = 70,
                teamMorale = 84,
                productQuality = 88,
                actionDoneThisYear = true,
                familyEmployeeIds = listOf("spouse_1"),
                founderName = "Otieno Adebayo",
                founderGeneration = 1,
                lineageHistory = listOf("Founded in Lagos (Gen 1)", "Inherited by Zuri (Gen 3)")
            )
        ),
        politics = PoliticalState(
            currentOffice = PoliticalOffice.GOVERNOR,
            approvalRating = 71,
            campaignFunds = 90_000,
            activeTaxPolicy = TaxPolicyType.WEALTH_TAX,
            yearsInOffice = 2,
            campaignedThisYear = true,
            voterSupport = 62,
            campaignActiveFor = null,
            campaignAgenda = CampaignAgenda.INFRASTRUCTURE,
            termYearsLeft = 2,
            termsServed = 1,
            scandalHeat = 19,
            politicalActionDoneThisYear = true
        ),
        activeYearQuests = listOf(
            YearQuest(
                kind = YearQuestKind.GROW_SAVINGS,
                target = 50_000,
                titleResHint = "year_quest_grow_savings",
                rewardKarma = 5,
                rewardCashKenya = 10_000,
                rewardHappiness = 4
            )
        ),
        questYearStreak = 4,
        questsCompletedThisYear = 2,
        unlockedMilestoneIds = listOf("ms_grad", "ms_first_home", "ms_millionaire"),
        bucketList = listOf(
            BucketGoal(
                id = "bg_home",
                kind = BucketGoalKind.OWN_HOME,
                templateId = "own_home",
                targetValue = 500_000,
                commitmentPaid = 25_000,
                completed = true
            )
        ),
        skillShowcaseDoneThisYear = true,
        doubleLife = DoubleLifeState(
            activeSecret = SecretIdentity(
                type = SecretIdentityType.SHADOW_OPERATOR,
                codename = "Nightfalcon",
                coverStory = "Security Audits",
                exposureRisk = 42,
                suspicionLevel = 38,
                alibiStrength = 80,
                annualPayoff = 35_000,
                totalEarningsCollected = 105_000,
                yearsActive = 3,
                actionDoneThisYear = true,
                pendingConfrontation = SecretConfrontation(
                    triggerReason = "Anonymous whistleblower memo",
                    confrontedBy = "Auditor General",
                    severity = 65,
                    silenceBribeCost = 22_000
                )
            ),
            exposedHistory = listOf(
                ExposedSecretRecord(
                    type = SecretIdentityType.HIDDEN_CREATOR,
                    codename = "EchoByte",
                    yearExposed = 29,
                    falloutSummary = "Admitted side channel"
                )
            ),
            alibisPlantedTotal = 4,
            successfulBluffs = 2
        ),
        socialEcosystem = SocialEcosystemState(
            communityStandingScore = 88,
            familyHeritage = FamilyHeritageTag.PROSPEROUS_DYNASTY,
            activeFeuds = listOf(
                FamilyFeud(
                    id = "feud_9",
                    rivalFamilyName = "Danjuma Cartel",
                    rivalPersonId = "npc_r1",
                    intensity = 64,
                    originReason = "Port contract bidding war",
                    yearsActive = 5,
                    ancestral = true
                )
            ),
            activeAlliances = listOf(
                FamilyAlliance(
                    id = "ally_4",
                    allyFamilyName = "Okafor Guild",
                    allyPersonId = "npc_a1",
                    trustLevel = 91,
                    pactReason = "Co-founded venture incubator",
                    yearsActive = 6,
                    ancestral = true
                )
            ),
            socialActionDoneThisYear = true,
            neighborhoodFavorsRemaining = 0,
            pastAncestralVictories = 3
        ),
        finance = PersonalFinanceState(
            creditScore = 762,
            juniorTrustBalance = 14_000,
            onTimePaymentStreak = 9,
            missedPaymentsCount = 1,
            lastCashFlow = AnnualCashFlow(
                salaryIncome = 680_000,
                rentalIncome = 72_000,
                businessProfits = 210_000,
                grossIncome = 962_000,
                incomeTax = 215_000,
                livingCost = 145_000,
                mortgagePayments = 26_000,
                totalDeductions = 386_000,
                netCashFlow = 576_000
            ),
            countryInstrumentBalance = 180_000,
            countryInstrumentId = "tbills_ng",
            mobileOverdraftUsed = 4_500,
            lifetimeRemittancesSent = 62_000,
            portfolioAllocation = PortfolioAllocation(
                indexEtfPercent = 35,
                equitiesPercent = 35,
                bondsPercent = 20,
                venturePercent = 10
            ),
            portfolioReturnHistory = listOf(-4, 9, 14, 11),
            creditLineBalance = 18_500,
            yearsSinceBankruptcy = 2,
            totalCreditInterestPaid = 3_420
        ),
        yearSnapshots = listOf(
            YearSnapshot(age = 43, netWorth = 2_100_000, cash = 280_000, health = 86, happiness = 81, smarts = 90),
            YearSnapshot(age = 44, netWorth = 2_450_000, cash = 325_000, health = 84, happiness = 79, smarts = 91)
        ),
        pendingEvents = listOf(
            PendingScheduledEvent(
                eventId = "consequence_work_review",
                triggerAge = 46,
                sourceEventId = "wave4_workplace_missed_deadline",
                probability = 0.85f,
                hint = "Your supervisor remembers last quarter's review."
            )
        ),
        traits = listOf("SMOOTH_TALKER", "QUICK_LEARNER"),
        rngSeed = 987_654_321L,
        rngDrawCount = 142L,
        worldState = WorldState(
            enabled = true,
            eraPreset = WorldEraPreset.BORN_1990,
            activeEraTitleKey = "world_era_mobile_money_boom",
            activeEventIds = listOf("ce_mobile_money_boom_af"),
            modifiers = WorldModifiers(
                inflationIndex = 1.07f,
                sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.14f, WorldJobSector.TECH to 0.08f),
                healthRiskMultiplier = 0.96f,
                moodDelta = 2,
                propertyPriceMultiplier = 1.12f,
                vehiclePriceMultiplier = 0.94f
            ),
            recentHeadlines = listOf(
                WorldHeadline(
                    id = "ce_mobile_money_boom_af",
                    year = 2026,
                    countryCode = "NG",
                    scope = WorldScope.COUNTRY,
                    category = WorldCategory.TECH_ERA,
                    headlineKey = "world_h_ce_mobile_money_boom",
                    detailKey = "world_d_ce_mobile_money_boom",
                    eraTitleKey = "world_era_mobile_money_boom",
                    enrichmentLine = "Regional fintech rails hit record transaction throughput.",
                    inflationIndex = 1.07f,
                    propertyPriceMultiplier = 1.12f,
                    vehiclePriceMultiplier = 0.94f,
                    healthRiskMultiplier = 0.96f,
                    moodDelta = 2,
                    sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.14f)
                )
            )
        ),
        activeFamilyPerkIds = listOf("perk_old_money", "perk_estate_stewards")
    )

    private class DirectDatabaseAccess(private val db: MaishaDatabase) : GameDatabaseAccess {
        override val isAvailable: Boolean = true
        override val characterDao: CharacterDao = db.characterDao()
        override val achievementDao: AchievementDao = db.achievementDao()
        override val proceduralCacheDao: ProceduralCacheDao = db.proceduralCacheDao()
    }

    private class CountingCharacterDao(private val delegate: CharacterDao) : CharacterDao by delegate {
        var saveCalls: Int = 0

        override suspend fun saveCharacterWithBackup(
            entity: CharacterEntity,
            backup: CharacterBackupEntity?,
            clearExistingBackup: Boolean
        ) {
            saveCalls++
            delegate.saveCharacterWithBackup(entity, backup, clearExistingBackup)
        }
    }

    private class CountingDatabaseAccess(
        private val db: MaishaDatabase,
        override val characterDao: CharacterDao
    ) : GameDatabaseAccess {
        override val isAvailable: Boolean = true
        override val achievementDao: AchievementDao = db.achievementDao()
        override val proceduralCacheDao: ProceduralCacheDao = db.proceduralCacheDao()
    }
}
