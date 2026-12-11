package com.maisha.game.domain

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.local.AchievementDao
import com.maisha.game.data.local.CharacterDao
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.DatabaseMigrations
import com.maisha.game.data.local.GameDatabaseAccess
import com.maisha.game.data.local.MaishaDatabase
import com.maisha.game.data.local.ProceduralCacheDao
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.PassionTier
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.StudyEffort
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TraitAndDeterministicRngTest {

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
        tempDbFiles.forEach { runCatching { it.delete(); File("${it.path}-wal").delete(); File("${it.path}-shm").delete() } }
        tempDbFiles.clear()
    }

    @Test
    fun traitCatalog_matchesKnownIds_hasBonusFlawAndLocalizedStringsForAll30() {
        assertEquals(30, TraitCatalog.ALL.size)
        assertEquals(EventTagRegistry.KNOWN_TRAIT_IDS, TraitCatalog.BY_ID.keys)

        TraitCatalog.ALL.forEach { def ->
            val (bonuses, flaws) = TraitEngine.summarizeBalance(def)
            assertTrue("Trait ${def.id} must have >=1 bonus", bonuses >= 1)
            assertTrue("Trait ${def.id} must have >=1 flaw", flaws >= 1)

            val nameResId = context.resources.getIdentifier(def.nameKey, "string", context.packageName)
            val descResId = context.resources.getIdentifier(def.descKey, "string", context.packageName)
            assertTrue("Missing string ${def.nameKey}", nameResId != 0)
            assertTrue("Missing string ${def.descKey}", descResId != 0)
            assertTrue(context.getString(nameResId).isNotBlank())
            assertTrue(context.getString(descResId).isNotBlank())
        }
    }

    @Test
    fun domainLayer_hasZeroUnseededRandomOrUuidCallsOutsideGameRandom() {
        val domainDir = File("app/src/main/java/com/maisha/game/domain")
            .takeIf { it.exists() }
            ?: File("src/main/java/com/maisha/game/domain")
        assertTrue("Domain dir must exist at ${domainDir.absolutePath}", domainDir.exists())

        val violations = mutableListOf<String>()
        val forbidden = listOf(
            Regex("""\bRandom\.Default\b"""),
            Regex("""\bRandom\.next(Int|Float|Double|Boolean|Long|Bytes)\b"""),
            Regex("""\bjava\.util\.Random\b"""),
            Regex("""\bUUID\.randomUUID\b"""),
            Regex("""AvatarConfig\.random\(\s*\)"""),
            Regex("""\.random\(\s*\)"""),
            Regex("""\.shuffled\(\s*\)""")
        )
        domainDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "GameRandom.kt" }
            .forEach { file ->
                file.readLines().forEachIndexed { idx, line ->
                    val code = line.substringBefore("//")
                    forbidden.forEach { regex ->
                        if (regex.containsMatchIn(code)) {
                            violations += "${file.name}:${idx + 1}: $code"
                        }
                    }
                }
            }
        assertTrue("Unseeded RNG calls found in domain/: $violations", violations.isEmpty())
    }

    @Test
    fun traitModifiers_areAppliedExactlyOncePerEngineMechanic() {
        val educationEngine = EducationEngine(RelocationEngine())
        val baseStudent = TestFixtures.character(
            age = 15,
            stats = Stats(smarts = 60, happiness = 70, health = 80),
            education = EducationState(stage = SchoolStage.SECONDARY, currentGrade = 10, gpa = 2.5f)
        )
        // QUICK_LEARNER: +0.06 GPA, +1 smarts
        val quickLearner = baseStudent.copy(traits = listOf("QUICK_LEARNER"))
        val afterBaseStudy = educationEngine.applyStudyEffort(baseStudent, StudyEffort.NORMAL, GameRandom.seeded(77L))
        val afterQuickStudy = educationEngine.applyStudyEffort(quickLearner, StudyEffort.NORMAL, GameRandom.seeded(77L))
        assertEquals(0.06f, afterQuickStudy.education.gpa - afterBaseStudy.education.gpa, 0.005f)
        assertEquals(1, afterQuickStudy.stats.smarts - afterBaseStudy.stats.smarts)

        // Duplicate trait in list is deduplicated cleanly and never double-counted
        val duplicateQuick = baseStudent.copy(traits = listOf("QUICK_LEARNER", "quick_learner"))
        assertEquals(
            TraitEngine.modifiersFor(quickLearner),
            TraitEngine.modifiersFor(duplicateQuick)
        )

        // CareerEngine hire & promotion odds (SMOOTH_TALKER +8% hire, PERFECTIONIST +5% promotion)
        val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
        val jobCandidate = TestFixtures.character(
            age = 24,
            stats = Stats(smarts = 65, looks = 60, happiness = 70),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.0f)
        )
        assertEquals(
            0.08f,
            careerEngine.hireSuccessChance(jobCandidate.copy(traits = listOf("SMOOTH_TALKER"))) -
                careerEngine.hireSuccessChance(jobCandidate),
            0.002f
        )

        val worker = jobCandidate.copy(
            career = CareerState(
                currentJob = TestFixtures.job(id = "teacher", baseSalary = 100_000, performanceScore = 88),
                bossRelationship = 65,
                yearsAtCurrentJob = 2
            )
        )
        val basePromo = careerEngine.projectPromotionOdds(worker)
        val perfectPromo = careerEngine.projectPromotionOdds(worker.copy(traits = listOf("PERFECTIONIST")))
        assertEquals(5, basePromo.effectivePerformanceThreshold - perfectPromo.effectivePerformanceThreshold)

        // FinanceEngine cost of living (FRUGAL -15% multiplier applied once)
        val financeEngine = FinanceEngine()
        val adult = TestFixtures.character(age = 28, countryCode = "US", stats = Stats(money = 50_000))
        val baseCol = financeEngine.estimateAnnualCostOfLiving(adult)
        val frugalCol = financeEngine.estimateAnnualCostOfLiving(adult.copy(traits = listOf("FRUGAL")))
        assertTrue("Frugal cost of living ($frugalCol) should be ~85% of $baseCol", frugalCol in ((baseCol * 0.83).toInt()..(baseCol * 0.87).toInt()))

        // CrimeEngine success chance (HUSTLER +0.07)
        val crimeEngine = CrimeEngine()
        val baseCrimeChance = crimeEngine.successChance(adult, CrimeType.PICKPOCKET)
        val hustlerCrimeChance = crimeEngine.successChance(adult.copy(traits = listOf("HUSTLER")), CrimeType.PICKPOCKET)
        assertEquals(0.07f, hustlerCrimeChance - baseCrimeChance, 0.002f)

        // MortalityEngine multiplier (LUCKY 0.85x)
        val mortalityEngine = MortalityEngine()
        val baseIllness = mortalityEngine.illnessChance(adult)
        val luckyIllness = mortalityEngine.illnessChance(adult.copy(traits = listOf("LUCKY")))
        assertEquals(baseIllness * 0.85f, luckyIllness, 0.002f)

        // RelationshipEngine bond decay (PEACEMAKER slows decay vs SHORT_FUSE accelerates decay)
        val relationshipEngine = RelationshipEngine(financeEngine)
        val friend = TestFixtures.person(id = "f1", relation = RelationType.FRIEND, age = 26, relationshipLevel = 70)
        val withFriend = adult.copy(family = listOf(friend))
        val peacemakerTick = relationshipEngine.tickFamilyYear(withFriend.copy(traits = listOf("PEACEMAKER")), GameRandom.seeded(99L))
        val shortFuseTick = relationshipEngine.tickFamilyYear(withFriend.copy(traits = listOf("SHORT_FUSE")), GameRandom.seeded(99L))
        assertTrue(
            "Peacemaker should preserve higher friend bond (${peacemakerTick.family.single().relationshipLevel}) than Short Fuse (${shortFuseTick.family.single().relationshipLevel})",
            peacemakerTick.family.single().relationshipLevel > shortFuseTick.family.single().relationshipLevel
        )

        // Prompt 16 condition tag integration
        val cond = EventConditionEngine.parseCondition("trait:SMOOTH_TALKER").getOrThrow()
        assertFalse(EventConditionEngine.evaluate(cond, adult))
        assertTrue(EventConditionEngine.evaluate(cond, adult.copy(traits = listOf("SMOOTH_TALKER"))))
    }

    @Test
    fun allStartingTraitPairs_andHardenedPairs_neverSoftLockProgressionGates() {
        val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
        val educationEngine = EducationEngine(RelocationEngine())
        val crimeEngine = CrimeEngine()
        val mortalityEngine = MortalityEngine()

        val allIds = TraitCatalog.ALL.map { it.id }
        val pairs = buildList {
            for (i in allIds.indices) {
                for (j in i + 1 until allIds.size) {
                    add(listOf(allIds[i], allIds[j]))
                }
            }
        }
        assertTrue(pairs.size == 435)

        val baseJobCandidate = TestFixtures.character(
            age = 24,
            stats = Stats(smarts = 72, looks = 68, happiness = 75, health = 82),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.2f)
        )
        val baseWorker = baseJobCandidate.copy(
            career = CareerState(
                currentJob = TestFixtures.job(id = "teacher", baseSalary = 100_000, performanceScore = 96),
                bossRelationship = 80,
                yearsAtCurrentJob = 2
            )
        )
        val baseStudent = TestFixtures.character(
            age = 16,
            stats = Stats(smarts = 80, happiness = 75, health = 85),
            education = EducationState(stage = SchoolStage.SECONDARY, currentGrade = 11, gpa = 3.3f)
        )

        pairs.forEach { pair ->
            val hireChance = careerEngine.hireSuccessChance(baseJobCandidate.copy(traits = pair))
            assertTrue("Hire gate locked for $pair: $hireChance", hireChance >= 0.20f)

            val promoOdds = careerEngine.projectPromotionOdds(baseWorker.copy(traits = pair)).oddsPercent
            assertTrue("Promotion gate locked for $pair: $promoOdds", promoOdds >= 50)

            val passChance = educationEngine.calculateExamPassChance(baseStudent.copy(traits = pair))
            assertTrue("Exam gate locked for $pair: $passChance", passChance >= 0.35f)

            val crimeChance = crimeEngine.successChance(baseJobCandidate.copy(traits = pair), CrimeType.PICKPOCKET)
            assertTrue("Crime gate locked for $pair: $crimeChance", crimeChance >= 0.08f)

            val accident = mortalityEngine.accidentChance(baseJobCandidate.copy(traits = pair))
            assertTrue("Mortality bound exceeded for $pair: $accident", accident < 0.25f)
        }
    }

    @Test
    fun prisonRelease_grantsHardened_andHeirInheritsParentTrait() {
        val crimeEngine = CrimeEngine()
        val inmate = TestFixtures.character(
            age = 29,
            stats = Stats(happiness = 55),
            criminalRecord = CriminalRecord(
                currentlyIncarcerated = true,
                yearsRemaining = 1,
                totalSentenceYears = 3,
                yearsServed = 2
            )
        ).copy(traits = listOf("HUSTLER", "NIGHT_OWL"))
        val released = crimeEngine.serveYear(inmate, GameRandom.seeded(404L))
        assertFalse(released.criminalRecord.currentlyIncarcerated)
        assertTrue(released.hasTrait("HARDENED"))
        assertTrue(released.eventLog.first().startsWith("Released", ignoreCase = true))

        val legacyEngine = LegacyEngine(MortalityEngine(), FinanceEngine())
        val deceased = TestFixtures.character(
            age = 78,
            alive = false,
            countryCode = "BR",
            stats = Stats(money = 200_000, happiness = 70, smarts = 70, looks = 70, health = 0)
        ).copy(
            traits = listOf("PEACEMAKER", "FRUGAL"),
            rngSeed = 55_555L,
            rngDrawCount = 910L
        )
        val childHeir = TestFixtures.child(id = "heir_1", age = 22, relationship = 90, countryCode = "BR")
        val legacyHeir = legacyEngine.createLegacyCharacter(
            deceased = deceased,
            heir = childHeir,
            rng = GameRandom.seeded(707L)
        )
        assertEquals(TraitEngine.STARTING_TRAIT_COUNT, legacyHeir.traits.size)
        assertTrue(
            "Heir traits ${legacyHeir.traits} must inherit one of ${deceased.traits}",
            legacyHeir.traits.any { it in deceased.traits }
        )
        assertNotEquals(0L, legacyHeir.rngSeed)
        assertNotEquals(deceased.rngSeed, legacyHeir.rngSeed)
        assertEquals(0L, legacyHeir.rngDrawCount)
    }

    @Test
    fun passionMasteryLadder_advancesSparkToMasterWhileKeepingChildhoodAptitudesIntact() {
        val engine = EducationEngine(RelocationEngine())

        // Childhood exploration (age 7) still sets childhoodAptitude & respects yearly limit
        val child = TestFixtures.character(
            age = 7,
            stats = Stats(health = 70, happiness = 70, smarts = 60)
        )
        val explored = engine.exploreChildhoodAptitude(child, ChildhoodAptitude.TECH_TINKERING)
        assertTrue(explored is ChildhoodAptitudeResult.Success)
        val childAfter = (explored as ChildhoodAptitudeResult.Success).character
        assertEquals(ChildhoodAptitude.TECH_TINKERING, childAfter.education.childhoodAptitude)
        assertTrue(childAfter.education.aptitudeExploredThisYear)
        assertEquals(PassionTier.SPARK, childAfter.education.passion().tier)

        // Teen/adult mastery progression climbs Spark -> Hobby -> Dedicated -> Virtuoso -> Master
        var progressionChar = childAfter.copy(age = 14)
        val observedTiers = mutableSetOf(progressionChar.education.passion().tier)
        repeat(9) { yearOffset ->
            progressionChar = progressionChar.copy(
                age = 14 + yearOffset,
                education = progressionChar.education.copy(passionPracticedThisYear = false)
            )
            val result = engine.practicePassion(progressionChar, rng = GameRandom.seeded(900L + yearOffset))
            assertTrue(result is ChildhoodAptitudeResult.Success)
            progressionChar = (result as ChildhoodAptitudeResult.Success).character
            observedTiers += progressionChar.education.passion().tier
            // Double practice in same year blocked
            assertEquals(
                ChildhoodAptitudeResult.AlreadyDoneThisYear,
                engine.practicePassion(progressionChar, rng = GameRandom.seeded(999L))
            )
        }
        assertTrue(PassionTier.HOBBY in observedTiers)
        assertTrue(PassionTier.DEDICATED in observedTiers)
        assertTrue(PassionTier.VIRTUOSO in observedTiers)
        assertEquals(PassionTier.MASTER, progressionChar.education.passion().tier)
        assertEquals(100, progressionChar.education.aptitudeScore)
    }

    @Test
    fun goldenSeeded30YearLife_replaysIdenticallyAndAcrossRoomSaveReload() = runBlocking {
        val goldenSeed = 2026_1212L
        val dbFile = createTempDbFile("golden_replay")
        val db1 = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += db1
        val repo1 = CharacterRepository(DirectDatabaseAccess(db1))

        val endRunA = runSeeded30YearScript(seed = goldenSeed)
        val endRunB = runSeeded30YearScript(seed = goldenSeed)
        assertEquals(
            "Same seed + same player inputs must produce bit-identical 30-year Character state",
            endRunA,
            endRunB
        )
        assertTrue(endRunA.rngDrawCount > 50L)

        // Now save at age 15 into Room v32, close & reopen DB cleanly (simulating process kill), and finish years 15..30
        val engineSplit = TestFixtures.gameEngine()
        val halfWay = runSeededYears(engineSplit, createSeededNewborn(goldenSeed), startAge = 0, endAge = 15)
        repo1.saveGame(
            slotId = 1,
            character = halfWay,
            triggeredEventIds = setOf("seed_test_marker"),
            captureBackupFromPreviousAge = false,
            clearExistingBackup = true
        )
        db1.close()

        val db2 = Room.databaseBuilder(
            context,
            MaishaDatabase::class.java,
            dbFile.absolutePath
        )
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        openDatabases += db2
        val freshRepo = CharacterRepository(DirectDatabaseAccess(db2))
        val loaded = freshRepo.loadGame(1)
        assertTrue(loaded is SavedGameLoadResult.Success)
        val reloadedAt15 = (loaded as SavedGameLoadResult.Success).game.character
        assertEquals(halfWay, reloadedAt15)

        val resumedEngine = TestFixtures.gameEngine()
        val finishedFromReload = runSeededYears(resumedEngine, reloadedAt15, startAge = 15, endAge = 30)
        assertEquals(
            "Reloaded Room save continuing years 15..30 must replay identically to continuous run",
            endRunA,
            finishedFromReload
        )
    }

    private fun createSeededNewborn(seed: Long): Character {
        val birthRng = GameRandom.seeded(seed)
        val familyGenerator = FamilyGenerator()
        val rolledTraits = TraitEngine.rollStartingTraits(birthRng)
        return TestFixtures.character(
            name = "Amina Golden",
            age = 0,
            gender = Gender.FEMALE,
            countryCode = "JP",
            stats = Stats(health = 82, happiness = 78, smarts = 76, looks = 74, money = 3_500, karma = 60),
            birthYear = 2002,
            family = familyGenerator.generateFamily(characterAge = 0, countryCode = "JP", rng = birthRng)
        ).copy(
            traits = rolledTraits,
            rngSeed = birthRng.seed,
            rngDrawCount = birthRng.drawCount
        )
    }

    private fun runSeeded30YearScript(seed: Long): Character {
        val engine = TestFixtures.gameEngine()
        return runSeededYears(engine, createSeededNewborn(seed), startAge = 0, endAge = 30)
    }

    private fun runSeededYears(
        engine: GameEngine,
        initial: Character,
        startAge: Int,
        endAge: Int
    ): Character {
        var current = initial
        val triggered = mutableSetOf<String>()
        val scriptEvent = LifeEvent(
            id = "golden_choice_event",
            minAge = 5,
            maxAge = 30,
            text = "A crossroads awaits this year.",
            choices = listOf(
                EventChoice(
                    label = "Commit",
                    statEffects = mapOf("smarts" to 2, "happiness" to 1),
                    resultText = "Focused effort paid off."
                ),
                EventChoice(
                    label = "Coast",
                    statEffects = mapOf("happiness" to 2),
                    resultText = "You took an easier route."
                )
            )
        )
        for (year in startAge until endAge) {
            if (!current.alive) break
            if (current.age in 4..10 && !current.education.aptitudeExploredThisYear) {
                val res = engine.exploreChildhoodAptitude(current, ChildhoodAptitude.ACADEMICS)
                if (res is ChildhoodAptitudeResult.Success) current = res.character
            } else if (current.age >= 11 && !current.education.passionPracticedThisYear) {
                val res = engine.practicePassion(current)
                if (res is ChildhoodAptitudeResult.Success) current = res.character
            }
            if (current.age in 6..17) {
                current = engine.setPlannedStudyEffort(current, StudyEffort.HARD)
            }
            if (current.age == 18 && current.career.currentJob == null) {
                val jobs = engine.getEligibleJobs(current)
                if (jobs.isNotEmpty()) {
                    current = engine.applyForJob(current, jobs.first().id).first
                }
            }
            val outcome = engine.ageUp(current, triggered, emptyList(), slotId = 0)
            current = outcome.character
            if (year % 5 == 0 && current.alive) {
                current = engine.applyChoice(current, scriptEvent.choices.first(), scriptEvent)
            }
        }
        return current
    }

    private fun createTempDbFile(prefix: String): File {
        val file = File.createTempFile(prefix, ".db", context.cacheDir)
        if (file.exists()) file.delete()
        tempDbFiles += file
        return file
    }

    private class DirectDatabaseAccess(private val db: MaishaDatabase) : GameDatabaseAccess {
        override val isAvailable: Boolean = true
        override val characterDao: CharacterDao = db.characterDao()
        override val achievementDao: AchievementDao = db.achievementDao()
        override val proceduralCacheDao: ProceduralCacheDao = db.proceduralCacheDao()
    }
}
