package com.maisha.game.domain.career

import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.LeaveActionType
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RemotePolicy
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkLifeAndSatisfactionTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    @Test
    fun overworkDegradesRelationshipsAndHealthWithExplicitExplanations_whileLeaveRestores() {
        val rng = GameRandom.seeded(55_001L)
        val spouse = Person(id = "sp_1", name = "Amina", relation = RelationType.SPOUSE, age = 29, alive = true, relationshipLevel = 80, isMarried = true)
        val child = Person(id = "ch_1", name = "Leo", relation = RelationType.CHILD, age = 2, alive = true, relationshipLevel = 82)
        val base = TestFixtures.character(
            age = 30,
            countryCode = "JP",
            family = listOf(spouse, child),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.8f, universityMajor = UniversityMajor.COMPUTER_SCIENCE),
            stats = Stats(smarts = 92, health = 86, happiness = 80, looks = 72, money = 400_000, karma = 70)
        )
        val (hired, res) = careerEngine.applyForJob(base, "electrician", rng)
        assertTrue(res is CareerResult.Hired)
        var ch = hired.copy(
            career = hired.career.copy(performance = 85f)
        )

        val beforeSpouse = ch.family.first { it.id == "sp_1" }.relationshipLevel
        val beforeHealth = ch.stats.health

        // Grind effort across 4 years (JP 45h + 10h = 55h/wk + physical trade role)
        for (yr in 0 until 4) {
            ch = ch.copy(age = ch.age + 1)
            ch = careerEngine.workYear(ch, WorkEffort.GRIND, rng)
        }

        val afterSpouse = ch.family.first { it.id == "sp_1" }.relationshipLevel
        assertTrue("Overwork should reduce spouse relationship ($afterSpouse < $beforeSpouse)", afterSpouse < beforeSpouse)
        assertTrue("Physical overwork should weigh on health (${ch.stats.health} < $beforeHealth)", ch.stats.health < beforeHealth)
        assertTrue(ch.career.workLifeState.activeCrossEffects.any { it.domain.contains("Family") && it.explanation.isNotBlank() })
        assertTrue(ch.career.workLifeState.topSatisfactionDrivers.size == 3)
        assertEquals(168, ch.career.workLifeState.weeklyBreakdown.totalHours)

        // Parental leave restores child relationship & energy cleanly
        val beforeEnergy = ch.career.energyLevel
        val beforeChild = ch.family.first { it.id == "ch_1" }.relationshipLevel
        val (afterLeave, leaveMsg) = WorkLifeEngine.takeLeaveAction(ch, LeaveActionType.PARENTAL_LEAVE)
        assertTrue(leaveMsg.contains("parental leave", ignoreCase = true))
        assertTrue(afterLeave.family.first { it.id == "ch_1" }.relationshipLevel > beforeChild)
        assertTrue(afterLeave.career.energyLevel >= beforeEnergy)
    }

    @Test
    fun lowJobSatisfactionDivergesFromPerformanceAndElevatesQuitRisk() {
        val base = TestFixtures.character(
            age = 32,
            countryCode = "US",
            stats = Stats(smarts = 90, health = 82, happiness = 72, money = 100_000)
        )
        val underpaid = base.copy(
            career = base.career.copy(
                currentJob = TestFixtures.job(id = "software_developer", level = 5, baseSalary = 20_000),
                performance = 88f,
                annualRaiseFreezeYears = 2,
                workEffortThisYear = WorkEffort.GRIND,
                plannedWorkEffort = WorkEffort.GRIND
            )
        )
        val (satLow, wlLow) = WorkLifeEngine.evaluateWorkLifeSnapshot(underpaid, WorkEffort.GRIND)
        val remoteHighPay = underpaid.copy(
            career = underpaid.career.copy(
                currentJob = TestFixtures.job(id = "software_developer", level = 5, baseSalary = 250_000),
                annualRaiseFreezeYears = 0,
                currentEmployerId = "emp_remote",
                employersById = mapOf(
                    "emp_remote" to EmployerEngine.generateEmployer("US", "technology", rng = GameRandom.seeded(55_002L)).let { emp ->
                        emp.copy(
                            id = "emp_remote",
                            benefits = emp.benefits.copy(remotePolicy = RemotePolicy.REMOTE)
                        )
                    }
                )
            )
        )
        val (satHigh, wlHigh) = WorkLifeEngine.evaluateWorkLifeSnapshot(remoteHighPay, WorkEffort.NORMAL)

        assertTrue("Underpaid grind satisfaction ($satLow) should be much lower than high-pay remote ($satHigh)", satLow < satHigh - 20)
        assertTrue("Low satisfaction quit risk (${wlLow.quitRiskPct}) > high satisfaction (${wlHigh.quitRiskPct})", wlLow.quitRiskPct > wlHigh.quitRiskPct)
        assertEquals(0, wlHigh.commuteHoursPerWeek)
        assertNotEquals(wlHigh.commuteHoursPerWeek, wlLow.commuteHoursPerWeek)
    }
}
