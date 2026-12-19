package com.maisha.game.domain.career

import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.JobModeFeatureFlags
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.LegalPracticeTrack
import com.maisha.game.data.model.MedicalStage
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.career.modes.JobModeEngine
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobModePart1Test {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    @After
    fun restoreDefaultFlags() {
        JobModeEngine.featureFlags = JobModeFeatureFlags()
    }

    @Test
    fun medicalThirtyYearCareer_trainingDeckSpecExamAndPrivatePractice() {
        val rng = GameRandom.seeded(52_001L)
        var ch = TestFixtures.character(
            age = 24,
            countryCode = "KE",
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                currentGrade = 4,
                gpa = 3.9f,
                universityMajor = UniversityMajor.MEDICINE,
                courseOfStudy = "Medicine"
            ),
            stats = Stats(health = 90, happiness = 82, smarts = 94, looks = 72, money = 900_000, karma = 80)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "doctor", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired.copy(
            career = hired.career.copy(
                competencies = hired.career.competencies + mapOf(
                    CompetencyType.ANALYTICAL to 88,
                    CompetencyType.CARE_EMPATHY to 85
                )
            )
        )
        assertTrue(ch.hasConsequenceFlag("jobmode_medical"))
        assertEquals(MedicalStage.INTERNSHIP, ch.career.jobModeState.medical?.stage)
        assertTrue((ch.career.jobModeState.medical?.annualCaseDeck?.size ?: 0) in 3..5)

        var sawResidency = false
        var sawAttending = false
        for (yr in 0 until 30) {
            ch = ch.copy(
                age = ch.age + 1,
                career = ch.career.copy(energyLevel = 95, bossRelationship = 45),
                stats = ch.stats.copy(health = ch.stats.health.coerceAtLeast(75), happiness = ch.stats.happiness.coerceAtLeast(70))
            )
            val snap = JobModeEngine.describeDeskSnapshot(ch)!!
            snap.actions.firstOrNull { it.id == "SIT_SPEC_EXAM" && it.enabled }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            snap.actions.firstOrNull { it.id.startsWith("TREAT_CASE:") && it.enabled }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            JobModeEngine.describeDeskSnapshot(ch)?.actions?.firstOrNull { it.id == "OPEN_PRIVATE_CLINIC" && it.enabled }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
            ch = careerEngine.evaluatePromotion(ch, rng).first
            val stage = ch.career.jobModeState.medical?.stage
            if (stage == MedicalStage.RESIDENCY) sawResidency = true
            if (stage == MedicalStage.ATTENDING || stage == MedicalStage.PRIVATE_PRACTICE) sawAttending = true
        }
        assertTrue(sawResidency)
        assertTrue(sawAttending)
        assertTrue((ch.career.jobModeState.medical?.patientsTreated ?: 0) >= 10)
    }

    @Test
    fun legalThirtyYearCareer_billablesProBonoEthicsJudgeAndProsecutorTracks() {
        val rng = GameRandom.seeded(52_002L)
        var ch = TestFixtures.character(
            age = 25,
            countryCode = "US",
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                currentGrade = 4,
                gpa = 3.8f,
                universityMajor = UniversityMajor.LAW,
                courseOfStudy = "Law"
            ),
            stats = Stats(health = 88, happiness = 82, smarts = 90, looks = 75, money = 250_000, karma = 60)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "lawyer", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired
        assertTrue(ch.hasConsequenceFlag("jobmode_legal"))
        val initialDeck = ch.career.jobModeState.legal?.annualCaseload.orEmpty()
        assertTrue(initialDeck.size in 3..4)

        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95))
            if (yr == 15) {
                ch = ch.copy(career = ch.career.copy(branchId = "judge"))
                ch = JobModeEngine.syncModeOnHireOrPromotion(ch, rng)
            }
            val snap = JobModeEngine.describeDeskSnapshot(ch)!!
            snap.actions.firstOrNull { it.id.startsWith("PREP_CASE:") }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            JobModeEngine.describeDeskSnapshot(ch)?.actions?.firstOrNull { it.id.startsWith("ARGUE_CASE:") }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            JobModeEngine.describeDeskSnapshot(ch)?.actions?.firstOrNull { it.id == "ETHICS_UPHOLD" }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        val legal = ch.career.jobModeState.legal!!
        assertEquals(LegalPracticeTrack.JUDGE, legal.track)
        assertTrue(legal.casesWon + legal.casesLost >= 20)
        assertTrue(legal.ethicsRulingsResolved >= 15)
        assertTrue(legal.partnerPoints > 0)
    }

    @Test
    fun softwareThirtyYearCareer_eraStackAgingOssDownturnAndJobHoppingPremium() {
        val rng = GameRandom.seeded(52_003L)
        var ch = TestFixtures.character(
            age = 23,
            countryCode = "GB",
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                currentGrade = 4,
                gpa = 3.85f,
                universityMajor = UniversityMajor.COMPUTER_SCIENCE,
                courseOfStudy = "Computer Science"
            ),
            economicState = EconomicState(climate = EconomicClimate.RECESSION),
            stats = Stats(health = 90, happiness = 82, smarts = 92, looks = 72, money = 150_000, karma = 70)
        ).copy(worldState = WorldState(eraPreset = WorldEraPreset.NEAR_FUTURE))
        val (hired, res) = careerEngine.applyForJob(ch, "software_developer", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired
        assertTrue(ch.hasConsequenceFlag("jobmode_software"))
        val startStackCurrency = ch.career.jobModeState.software!!.stackCurrency

        for (yr in 0 until 30) {
            ch = ch.copy(age = ch.age + 1, career = ch.career.copy(energyLevel = 95))
            val snap = JobModeEngine.describeDeskSnapshot(ch)!!
            snap.actions.firstOrNull { it.id.startsWith("RESOLVE_INCIDENT:") }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            JobModeEngine.describeDeskSnapshot(ch)?.actions?.firstOrNull { it.id == "SHIP_FEATURE" }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            JobModeEngine.describeDeskSnapshot(ch)?.actions?.firstOrNull { it.id == "SHIP_OPEN_SOURCE" }?.let {
                ch = JobModeEngine.performDeskAction(ch, it.id, rng).character
            }
            ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        val sw = ch.career.jobModeState.software!!
        assertTrue(sw.stackCurrency < startStackCurrency) // Near-future era ages stack currency cleanly
        assertTrue(sw.openSourceReputation > 20)
        assertTrue(sw.onCallIncidentsResolved >= 15)

        // Verify Software high job-hopping tolerance (no cooldown penalty after 1y tenure)
        val hopped = JobMarketEngine.resignCurrentJob(
            character = ch.copy(career = ch.career.copy(yearsAtCurrentJob = 1))
        )
        assertEquals(0, hopped.career.jobHopCooldownYears)
    }

    @Test
    fun featureFlagRollback_disablesModeSafelyAndPreservesCoreCareerEngine() {
        val rng = GameRandom.seeded(52_004L)
        val medStudent = TestFixtures.character(
            age = 24,
            countryCode = "US",
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                universityMajor = UniversityMajor.MEDICINE,
                courseOfStudy = "Medicine"
            ),
            stats = Stats(smarts = 92, health = 88, happiness = 80, money = 100_000, karma = 70)
        )
        JobModeEngine.featureFlags = JobModeFeatureFlags(
            enabledModes = JobModeId.entries.toSet() - JobModeId.MEDICAL
        )
        val (hiredDisabled, res) = careerEngine.applyForJob(medStudent, "doctor", rng)
        assertTrue(res is CareerResult.Hired)
        assertFalse(hiredDisabled.hasConsequenceFlag("jobmode_medical"))
        assertNull(JobModeEngine.describeDeskSnapshot(hiredDisabled))
        assertNull(hiredDisabled.career.jobModeState.activeModeId)

        // Normal workYear runs without error even when mode flag disabled
        val afterYear = careerEngine.workYear(hiredDisabled.copy(age = 25), WorkEffort.NORMAL, rng)
        assertNotNull(afterYear.career.currentJob)
        assertNotEquals(MedicalStage.RESIDENCY, afterYear.career.jobModeState.medical?.stage)
    }
}
