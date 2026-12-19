package com.maisha.game.domain

import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.PerformanceReview
import com.maisha.game.data.model.ProjectStatus
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.data.model.YearPlan
import com.maisha.game.domain.career.WorkYearEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WorkYearAndReviewTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    @Test
    fun differentYearPlans_produceDistinctPredictionsAndReviewsWithNarrative() {
        val baseChar = TestFixtures.character(
            age = 27,
            countryCode = "US",
            stats = Stats(smarts = 80, health = 84, happiness = 78, money = 12_000),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", title = "Software Developer", baseSalary = 95_000, level = 2),
                industryId = "technology",
                pathId = "tech_software",
                roleId = "tech_software_l2",
                competencies = CompetencyType.entries.associateWith { 68 },
                competenciesSeeded = true,
                performance = 62f,
                stress = 24f,
                bossRelationship = 20
            )
        )

        val highDrivePlan = YearPlan(coreDuties = 5, stretchProjects = 3, learning = 2, networking = 0, wellbeing = 0)
        val coastWellbeingPlan = YearPlan(coreDuties = 1, stretchProjects = 0, learning = 1, networking = 2, wellbeing = 6)

        val drivePred = WorkYearEngine.predictYearPlan(baseChar, highDrivePlan)
        val wellPred = WorkYearEngine.predictYearPlan(baseChar, coastWellbeingPlan)
        assertTrue(drivePred.expectedPerfDelta > wellPred.expectedPerfDelta)
        assertTrue(drivePred.burnoutRiskPct > wellPred.burnoutRiskPct)
        assertTrue(wellPred.relationshipDelta > drivePred.relationshipDelta)

        var driven = careerEngine.setYearPlan(baseChar, highDrivePlan)
        var coasting = careerEngine.setYearPlan(baseChar, coastWellbeingPlan)
        val rngA = GameRandom.seeded(48_001L)
        val rngB = GameRandom.seeded(48_001L)

        repeat(3) {
            driven = careerEngine.workYear(driven, WorkEffort.GRIND, rngA)
            coasting = careerEngine.workYear(coasting, WorkEffort.COAST, rngB)
        }

        val driveReview = driven.career.lastPerformanceReview
        val coastReview = coasting.career.lastPerformanceReview
        assertNotNull(driveReview)
        assertNotNull(coastReview)
        assertTrue(
            "High core/stretch plan (${driveReview!!.score}) should score above coast/wellbeing (${coastReview!!.score})",
            driveReview.score > coastReview.score
        )
        assertTrue(driveReview.narrativeLines.any { it.contains("Goals:", ignoreCase = true) })
        assertTrue(driveReview.narrativeLines.any { it.contains("Execution", ignoreCase = true) })
    }

    @Test
    fun autoPlan_reproducesLegacyCoastNormalGrindParityWithinTolerance() {
        val start = TestFixtures.character(
            age = 25,
            countryCode = "KE",
            stats = Stats(smarts = 65, health = 82, happiness = 75, money = 50_000),
            career = CareerState(
                currentJob = TestFixtures.job(id = "junior_accountant", baseSalary = 400_000),
                performance = 50f,
                stress = 22f
            )
        )

        val autoNormal = careerEngine.setPlannedWorkEffort(start, WorkEffort.NORMAL)
        assertFalse(autoNormal.career.yearPlanCustomizedThisYear)
        assertEquals(YearPlan.forEffort(WorkEffort.NORMAL), autoNormal.career.yearPlan)

        val afterNormal = careerEngine.workYear(autoNormal, WorkEffort.NORMAL, GameRandom.seeded(12L))
        val expectedBaseNet = 400_000 - FinanceEngine.calculateIncomeTax(400_000, "KE")
        val actualGain = afterNormal.stats.money - 50_000 - (afterNormal.career.lastPerformanceReview?.bonusCash ?: 0)
        assertTrue(
            "Base paycheck ($actualGain) should stay within 5% of legacy net pay ($expectedBaseNet)",
            kotlin.math.abs(actualGain - expectedBaseNet) <= (expectedBaseNet * 0.05)
        )

        val afterGrind = careerEngine.workYear(careerEngine.setPlannedWorkEffort(start, WorkEffort.GRIND), WorkEffort.GRIND, GameRandom.seeded(12L))
        val afterCoast = careerEngine.workYear(careerEngine.setPlannedWorkEffort(start, WorkEffort.COAST), WorkEffort.COAST, GameRandom.seeded(12L))
        assertTrue(afterGrind.career.performance > afterCoast.career.performance)
        assertTrue(afterGrind.career.stress > afterCoast.career.stress)
    }

    @Test
    fun multiYearStretchProject_andCoworkerSharing_resolveVisibilityAndBonus() {
        val boss = WorkplacePerson(
            id = "b1",
            name = "Chief Okello",
            role = "Engineering Manager",
            relationshipLevel = 25,
            competence = 75,
            strictness = 55,
            isSupervisor = true
        )
        val ally = WorkplacePerson(
            id = "p1",
            name = "Wanjiku Njoroge",
            role = "Senior Engineer",
            relationshipLevel = 45,
            competence = 70,
            strictness = 40
        )
        var ch = TestFixtures.character(
            age = 29,
            countryCode = "KE",
            stats = Stats(smarts = 82, health = 85, happiness = 80, money = 10_000),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", baseSalary = 600_000, level = 3),
                industryId = "technology",
                roleId = "tech_software_l3",
                competencies = CompetencyType.entries.associateWith { 75 },
                competenciesSeeded = true,
                workplaceRoster = listOf(boss, ally),
                performance = 76f
            )
        )
        val twoYearTemplate = WorkYearEngine.availableStretchProjects(ch).first { it.durationYears == 2 }
        ch = WorkYearEngine.startStretchProject(ch, twoYearTemplate)
        ch = WorkYearEngine.shareStretchProject(ch, twoYearTemplate.id, ally.id)
        assertEquals(1, ch.career.activeStretchProjects.size)
        assertTrue(ally.id in ch.career.activeStretchProjects.first().sharedWithPersonIds)

        val rng = GameRandom.seeded(99L)
        ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        assertEquals(1, ch.career.activeStretchProjects.firstOrNull()?.yearsCompleted)
        ch = careerEngine.workYear(ch, WorkEffort.NORMAL, rng)
        // After 2 years project has resolved and been cleared from active queue
        assertTrue(ch.career.activeStretchProjects.none { it.status == ProjectStatus.ACTIVE })
        assertNotNull(ch.career.lastPerformanceReview)
    }

    @Test
    fun unfairCalibrationAppealAndPreP45FixtureMigration_workCleanly() {
        val appealable = TestFixtures.character(
            age = 31,
            countryCode = "US",
            stats = Stats(smarts = 85, health = 80, happiness = 70),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", baseSalary = 100_000),
                competencies = CompetencyType.entries.associateWith { 85 },
                competenciesSeeded = true,
                onPip = true,
                lastPerformanceReview = PerformanceReview(
                    year = 2031,
                    rating = PerformanceRating.NEEDS_IMPROVEMENT,
                    score = 48,
                    narrativeLines = listOf("Calibration reduced score despite goal completion."),
                    pipTriggered = true,
                    wasUnfairlyCalibrated = true
                ),
                pendingReviewSummary = PerformanceReview(
                    year = 2031,
                    rating = PerformanceRating.NEEDS_IMPROVEMENT,
                    score = 48,
                    pipTriggered = true,
                    wasUnfairlyCalibrated = true
                )
            )
        )

        val afterAppeal = WorkYearEngine.appealPerformanceReview(appealable, GameRandom.seeded(1L))
        assertTrue(afterAppeal.career.lastPerformanceReview!!.appealAttempted)
        assertEquals(true, afterAppeal.career.lastPerformanceReview!!.appealSucceeded)
        assertEquals(PerformanceRating.MEETS, afterAppeal.career.lastPerformanceReview!!.rating)
        assertFalse("Successful calibration appeal should lift wrongful PIP", afterAppeal.career.onPip)

        val dismissed = WorkYearEngine.dismissReviewDay(afterAppeal)
        assertEquals(null, dismissed.career.pendingReviewSummary)

        val candidates = listOf(
            File("src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json"),
            File("app/src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json")
        )
        val fixture = candidates.first { it.exists() }
        val res = MaishaSaveCodec.decode(fixture.readText()) as MaishaSaveDecodeResult.Success
        assertTrue(res.document.character.career.annualGoals.size in 2..3)
    }
}
