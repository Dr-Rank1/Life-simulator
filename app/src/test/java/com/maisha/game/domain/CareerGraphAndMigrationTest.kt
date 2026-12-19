package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.domain.career.CareerGraphService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CareerGraphAndMigrationTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    private fun fixtureText(name: String): String {
        val candidates = listOf(
            File("src/test/resources/fixtures/pre_p45_saves/$name"),
            File("app/src/test/resources/fixtures/pre_p45_saves/$name")
        )
        return candidates.first { it.isFile }.readText()
    }

    @Test
    fun allPrePrompt45SaveFixtures_decodeAndMigrateLosslessly() {
        val fixtures = listOf(
            "doctor_l3_ke.json",
            "software_l2_track_ng.json",
            "military_l5_us.json",
            "trade_retired_gb.json",
            "student_part_time_de.json",
            "custom_unmapped_role_de.json"
        )
        fixtures.forEach { filename ->
            val decoded = MaishaSaveCodec.decode(fixtureText(filename))
            assertTrue("Failed to decode $filename: $decoded", decoded is MaishaSaveDecodeResult.Success)
            val char = (decoded as MaishaSaveDecodeResult.Success).document.character
            assertEquals(1, char.career.careerMigrationVersion)
            if (char.career.currentJob != null) {
                assertNotNull("Expected industryId for $filename", char.career.industryId)
                assertNotNull("Expected pathId for $filename", char.career.pathId)
                assertNotNull("Expected roleId for $filename", char.career.roleId)
                assertNotNull("Expected branchId for $filename", char.career.branchId)
            }
        }
    }

    @Test
    fun unmappedLegacyCustomJob_fallsBackToGenericEqualPayRoleWithoutPayLoss() {
        val decoded = MaishaSaveCodec.decode(fixtureText("custom_unmapped_role_de.json"))
        assertTrue(decoded is MaishaSaveDecodeResult.Success)
        val char = (decoded as MaishaSaveDecodeResult.Success).document.character
        assertEquals("general_operations", char.career.pathId)
        assertEquals(138_000, char.career.currentJob!!.baseSalary)
        assertEquals("Senior Guild Artisan", char.career.currentJob!!.title)
    }

    @Test
    fun doctorSave_migratesOntoTenLevelMedicalGraphWithPreservedPayAndCredentials() {
        val decoded = MaishaSaveCodec.decode(fixtureText("doctor_l3_ke.json")) as MaishaSaveDecodeResult.Success
        val char = decoded.document.character
        assertEquals("healthcare_medicine", char.career.pathId)
        assertEquals(1_656_000, char.career.currentJob!!.baseSalary)
        assertTrue(CareerLicense.MEDICAL_BOARD in char.career.acquiredLicenses)
        assertEquals(3, char.career.workplaceRoster.size)
        val maxLevel = careerEngine.maxCareerLevel(char.career, char.career.currentJob!!)
        assertEquals(10, maxLevel)
    }

    @Test
    fun all130JobPoolEntries_scaleAcrossAll15CountriesAndNeutralXX() {
        val allCodes = CountryCatalog.all().map { it.code } + "XX"
        JobPool.jobs.forEach { legacyJob ->
            allCodes.forEach { country ->
                val resolved = DefaultCareerGraphCatalog.resolveLegacyPosition(legacyJob, country)
                assertNotNull("Unresolved ${legacyJob.id} in $country", resolved)
                val scaled = DefaultCareerGraphCatalog.resolveRoleSalary(resolved!!.path, resolved.role, country)
                assertTrue("Non-positive salary for ${legacyJob.id} in $country", scaled > 0)
            }
        }
    }

    @Test
    fun signaturePaths_exposeExpectedDomainSpecialisationsAndLevel5Forks() {
        val medicalBranches = DefaultCareerGraphCatalog.branchesForPath("healthcare_medicine").map { it.id }.toSet()
        listOf("gp", "surgeon", "paediatrics", "psychiatry", "public_health").forEach { branch ->
            assertTrue("Medical missing $branch", branch in medicalBranches)
            assertTrue("Medical missing ${branch}_specialist", "${branch}_specialist" in medicalBranches)
            assertTrue("Medical missing ${branch}_manager", "${branch}_manager" in medicalBranches)
        }

        val sweBranches = DefaultCareerGraphCatalog.branchesForPath("tech_software").map { it.id }.toSet()
        listOf("backend", "mobile", "data", "security").forEach { branch ->
            assertTrue("Software missing $branch", branch in sweBranches)
        }

        val lawBranches = DefaultCareerGraphCatalog.branchesForPath("law_practice").map { it.id }.toSet()
        listOf("litigation", "corporate", "prosecutor", "judge").forEach { branch ->
            assertTrue("Law missing $branch", branch in lawBranches)
        }

        val eduBranches = DefaultCareerGraphCatalog.branchesForPath("edu_schooling").map { it.id }.toSet()
        listOf("teacher", "hod", "principal", "inspector").forEach { branch ->
            assertTrue("Education missing $branch", branch in eduBranches)
        }
    }

    @Test
    fun simulatedFortyYearCareer_walksThroughAtLeastTwoBranchesWithoutErrors() {
        var character = TestFixtures.character(
            age = 22,
            countryCode = "US",
            stats = Stats(health = 88, happiness = 82, smarts = 92, looks = 78, money = 10_000, karma = 75),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                currentGrade = 4,
                gpa = 3.9f,
                universityMajor = UniversityMajor.COMPUTER_SCIENCE,
                courseOfStudy = "Computer Science"
            )
        )
        val rng = GameRandom.seeded(45_001L)
        val (hiredChar, hireResult) = careerEngine.applyForJob(
            character = character,
            jobId = "software_developer",
            rng = rng
        )
        assertTrue(hireResult is CareerResult.Hired)
        character = careerEngine.selectCareerBranch(hiredChar, "mobile_specialist")

        val seenBranches = mutableSetOf<String>()
        character.career.branchId?.let { seenBranches.add(it) }
        var switchedBranch = false

        for (year in 0 until 40) {
            character = character.copy(age = character.age + 1)
            character = careerEngine.workYear(character, WorkEffort.GRIND, rng)
            // Keep health/happiness healthy for long career trajectory
            character = character.copy(
                stats = character.stats.copy(
                    health = character.stats.health.coerceAtLeast(70),
                    happiness = character.stats.happiness.coerceAtLeast(70)
                ),
                career = character.career.copy(bossRelationship = 60, performance = maxOf(character.career.performance, 88f))
            )
            val (afterPromo, promoted) = careerEngine.evaluatePromotion(character, rng)
            character = afterPromo
            character.career.branchId?.let { seenBranches.add(it) }

            // Exercise a lateral switch at level 5 or 6 between Specialist IC & Manager
            if (promoted && !switchedBranch && character.career.currentJob!!.level >= 5) {
                val snap = careerEngine.progressionSnapshot(character)
                val lateral = snap?.lateralRoles?.firstOrNull()
                if (lateral != null) {
                    val (moved, moveResult) = careerEngine.performLateralMove(character, lateral.id)
                    assertTrue(moveResult is CareerResult.Hired)
                    character = moved
                    character.career.branchId?.let { seenBranches.add(it) }
                    switchedBranch = true
                }
            }
        }

        assertTrue("Expected career to reach at least level 6, was ${character.career.currentJob?.level}",
            (character.career.currentJob?.level ?: 0) >= 6)
        assertTrue("Expected career to walk >= 2 branches, saw $seenBranches", seenBranches.size >= 2)
        assertTrue("Expected historical unlocked branches tracked", character.career.unlockedBranchIds.size >= 2)
        assertNotEquals(1, character.career.currentJob?.level)
    }
}
