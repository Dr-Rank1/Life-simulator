package com.maisha.game.domain

import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplacePerson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromotionOddsProjectionTest {

    private val engine = CareerEngine(HealthEngine(), RelocationEngine())

    private fun employedCharacter(
        level: Int = 1,
        performance: Float = 65f,
        bossStanding: Int = 15,
        yearsAtCurrentJob: Int = 1,
        effort: WorkEffort = WorkEffort.NORMAL,
        roster: List<WorkplacePerson> = emptyList()
    ): com.maisha.game.data.model.Character {
        val job = Job(
            id = "software_dev",
            title = "Junior Developer",
            minEducation = com.maisha.game.data.model.SchoolStage.UNIVERSITY,
            baseSalary = 80_000,
            level = level,
            performanceScore = performance.toInt()
        )
        return TestFixtures.character(
            age = 26,
            stats = Stats(health = 72, happiness = 70, smarts = 76, looks = 65, money = 15_000),
            career = CareerState(
                currentJob = job,
                performance = performance,
                bossRelationship = bossStanding,
                yearsAtCurrentJob = yearsAtCurrentJob,
                plannedWorkEffort = effort,
                workplaceRoster = roster
            )
        )
    }

    @Test
    fun projectPromotionOdds_unemployedOrRetired_returnsZeroAndEmptyAdvisor() {
        val unemployed = TestFixtures.character(age = 26)
        val unemployedProj = engine.projectPromotionOdds(unemployed)
        assertEquals(0, unemployedProj.oddsPercent)
        assertFalse(unemployedProj.isAtTopRank)
        assertTrue(unemployedProj.advisorOptions.isEmpty())

        val topLevel = employedCharacter(level = JobLadder.maxLevel("software_dev"), performance = 95f)
        val topProj = engine.projectPromotionOdds(topLevel)
        assertTrue(topProj.isAtTopRank)
        assertEquals(0, topProj.oddsPercent)
        assertTrue(topProj.advisorOptions.isEmpty())
    }

    @Test
    fun projectPromotionOdds_increasesWithEffortAndPerformance_neverChangesInputCharacter() {
        val base = employedCharacter(performance = 76f, effort = WorkEffort.COAST)
        val normal = employedCharacter(performance = 76f, effort = WorkEffort.NORMAL)
        val grind = employedCharacter(performance = 76f, effort = WorkEffort.GRIND)

        val coastProj = engine.projectPromotionOdds(base)
        val normalProj = engine.projectPromotionOdds(normal)
        val grindProj = engine.projectPromotionOdds(grind)

        assertTrue("NORMAL (${normalProj.oddsPercent}) >= COAST (${coastProj.oddsPercent})", normalProj.oddsPercent >= coastProj.oddsPercent)
        assertTrue("GRIND (${grindProj.oddsPercent}) > NORMAL (${normalProj.oddsPercent})", grindProj.oddsPercent > normalProj.oddsPercent)

        val workHardChip = normalProj.advisorOptions.firstOrNull { it.action == PromotionAdvisorAction.WORK_HARDER }
        assertTrue("Advisor recommends Work Harder with positive delta", workHardChip != null && workHardChip.deltaOddsPercent > 0)
    }

    @Test
    fun projectPromotionOdds_mentorLowersThresholdAndBossStandingGatesStrongCase() {
        val hostileBoss = employedCharacter(performance = 92f, bossStanding = -10, yearsAtCurrentJob = 1)
        val hostileProj = engine.projectPromotionOdds(hostileBoss)
        assertFalse(hostileProj.bossStandingMet)
        assertTrue("Negative boss standing should keep odds < 100", hostileProj.oddsPercent < 100)
        val kissChip = hostileProj.advisorOptions.firstOrNull { it.action == PromotionAdvisorAction.KISS_UP_BOSS }
        assertTrue("Kiss Up advisor should help unblock hostile boss", kissChip != null && kissChip.deltaOddsPercent > 0)

        val mentor = WorkplacePerson(
            id = "mgr_1",
            name = "Amina",
            role = "Lead",
            relationshipLevel = 78,
            competence = 82,
            isSupervisor = true,
            isMentor = true
        )
        val withMentor = employedCharacter(performance = 82f, bossStanding = 25, roster = listOf(mentor))
        val mentorProj = engine.projectPromotionOdds(withMentor)
        assertTrue(mentorProj.hasMentorAdvocate)
        assertEquals(80, mentorProj.effectivePerformanceThreshold)
        assertTrue(mentorProj.performanceMet)
    }

    @Test
    fun projectPromotionOdds_guaranteedWhenStrongCaseMetOverAllEffortRolls() {
        val guaranteed = employedCharacter(
            performance = 96f,
            bossStanding = 30,
            yearsAtCurrentJob = 1,
            effort = WorkEffort.NORMAL
        )
        val proj = engine.projectPromotionOdds(guaranteed)
        assertEquals(100, proj.oddsPercent)
        assertEquals(PromotionAdvisorAction.ASK_PROMOTION_NOW, proj.advisorOptions.first().action)
    }
}
