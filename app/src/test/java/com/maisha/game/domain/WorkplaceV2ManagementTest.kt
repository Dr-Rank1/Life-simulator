package com.maisha.game.domain

import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.ExecDecisionType
import com.maisha.game.data.model.ManagerReportAction
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.TeamHierarchyTier
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplaceAction
import com.maisha.game.domain.career.WorkplaceV2Engine
import com.maisha.game.util.SerializationUtils
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkplaceV2ManagementTest {

    private val engine = CareerEngine(HealthEngine(), RelocationEngine())

    @Test
    fun orgGeneration_buildsSkipLevelSupervisorPeersReports_withinFiveToTenInvariant() {
        val rng = GameRandom.seeded(51_001L)
        val entryRoster = WorkplaceV2Engine.generateTeamRoster("KE", roleLevel = 1, employerId = "emp_1", rng = rng)
        assertTrue(entryRoster.size in 5..10)
        assertTrue(entryRoster.any { it.tier == TeamHierarchyTier.SKIP_LEVEL })
        assertTrue(entryRoster.any { it.isSupervisor })
        assertTrue(entryRoster.any { it.isRival })
        assertTrue(entryRoster.any { it.isMentor })

        val managerRoster = WorkplaceV2Engine.generateTeamRoster("US", roleLevel = 6, employerId = "emp_2", rng = rng)
        assertTrue(managerRoster.size in 5..10)
        assertTrue(managerRoster.any { it.tier == TeamHierarchyTier.DIRECT_REPORT })
    }

    @Test
    fun promotionRivalLoss_andStayLeaveSabotageResolutionsWork() {
        val rng = GameRandom.seeded(51_002L)
        val base = TestFixtures.character(
            age = 29,
            countryCode = "KE",
            stats = TestFixtures.character().stats.copy(smarts = 90),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                currentGrade = 4,
                gpa = 3.8f,
                universityMajor = UniversityMajor.COMPUTER_SCIENCE,
                courseOfStudy = "Computer Science"
            )
        )
        val (hired, hireRes) = engine.applyForJob(base, "software_developer", rng)
        assertTrue(hireRes is CareerResult.Hired)
        // Put strong rival on team while player has qualifying performance (86) but weaker executive rapport
        val riggedRoster = hired.career.workplaceRoster.map {
            when {
                it.isRival -> it.copy(competence = 96, ambition = 95)
                it.isMentor -> it.copy(relationshipLevel = 30)
                else -> it.copy(relationshipLevel = 25)
            }
        }
        val contender = hired.copy(
            career = hired.career.copy(
                workplaceRoster = riggedRoster,
                performance = 86f,
                bossRelationship = 2,
                yearsAtCurrentJob = 2
            )
        )
        val (afterLoss, promoted) = engine.evaluatePromotion(contender, GameRandom.seeded(99L))
        assertFalse(promoted)
        assertNotNull(afterLoss.career.activeRivalContention)

        val stayed = WorkplaceV2Engine.resolveRivalLossChoice(afterLoss, "STAY", rng)
        assertEquals("STAY", stayed.career.activeRivalContention?.resolvedResponse)

        val left = WorkplaceV2Engine.resolveRivalLossChoice(afterLoss, "LEAVE", rng)
        assertEquals("LEAVE", left.career.activeRivalContention?.resolvedResponse)
        assertEquals(0, left.career.jobHopCooldownYears)

        val sabotaged = WorkplaceV2Engine.resolveRivalLossChoice(afterLoss, "SABOTAGE", GameRandom.seeded(51_009L))
        assertEquals("SABOTAGE", sabotaged.career.activeRivalContention?.resolvedResponse)
        assertTrue(sabotaged.stats.karma < afterLoss.stats.karma)
    }

    @Test
    fun thirtyYearManagementCareer_hiresCoachesPromotesProtegesExecDecisions_andAntiFarming() {
        val rng = GameRandom.seeded(51_003L)
        var ch = TestFixtures.character(
            age = 31,
            countryCode = "GB",
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                currentGrade = 4,
                gpa = 3.8f,
                universityMajor = UniversityMajor.COMPUTER_SCIENCE,
                courseOfStudy = "Computer Science"
            ),
            stats = TestFixtures.character().stats.copy(smarts = 92, health = 90, happiness = 85)
        )
        val (hired, result) = engine.applyForJob(ch, "software_developer", rng)
        assertTrue(result is CareerResult.Hired)
        // Start directly at Senior L4 to exercise protege -> L5 manager -> L7 exec arc
        val seniorJob = hired.career.currentJob!!.copy(level = 4, title = "Staff Engineer", baseSalary = 2_400_000)
        ch = hired.copy(career = hired.career.copy(currentJob = seniorJob))

        // Mentor request sets mentorPersonId and blocks repeat interaction in same year
        val mentorCandidate = ch.career.workplaceRoster.first { it.isMentor }
        val (mentored, mRes) = engine.handleWorkplaceAction(ch, mentorCandidate.id, WorkplaceAction.MENTOR_REQUEST, rng)
        assertTrue(mRes is WorkplaceActionResult.Success)
        assertEquals(mentorCandidate.id, mentored.career.mentorPersonId)
        ch = mentored

        val juniorTarget = ch.career.workplaceRoster.first { !it.isSupervisor && !it.isRival && it.tier != TeamHierarchyTier.SKIP_LEVEL && it.id != mentorCandidate.id }
        val (adopted, _) = WorkplaceV2Engine.adoptProtege(ch, juniorTarget.id)
        ch = adopted
        // Anti-farming: cannot re-adopt same protege or coach without annual reset
        val (_, repeatAdopt) = WorkplaceV2Engine.adoptProtege(ch, juniorTarget.id)
        assertTrue(repeatAdopt.contains("protege", ignoreCase = true))

        // Advance 4 years so protege graduates -> legacy mentorship points & graduations rise
        for (yr in 0 until 4) {
            ch = ch.copy(age = ch.age + 1)
            ch = engine.workYear(ch, WorkEffort.NORMAL, rng)
        }
        assertTrue(ch.career.managementState.protegeGraduations >= 1)
        assertTrue(ch.career.managementState.legacyMentorshipPoints >= 15)

        // Promote to Manager Level 5 and ensure direct reports exist
        val mgrJob = ch.career.currentJob!!.copy(level = 5, title = "Engineering Manager", baseSalary = 3_200_000)
        ch = WorkplaceV2Engine.ensureManagementDirectReports(ch.copy(career = ch.career.copy(currentJob = mgrJob)), rng)
        assertTrue(ch.career.workplaceRoster.any { it.tier == TeamHierarchyTier.DIRECT_REPORT })

        val (hiredReportChar, hireMsg) = WorkplaceV2Engine.performManagerAction(ch, null, ManagerReportAction.HIRE_REPORT, rng)
        assertTrue(hireMsg.contains("Hired"))
        ch = hiredReportChar
        // Anti-farming: second hire in same year rejected
        val (blockedHireChar, blockedHireMsg) = WorkplaceV2Engine.performManagerAction(ch, null, ManagerReportAction.HIRE_REPORT, rng)
        assertTrue(blockedHireMsg.contains("Already used"))
        assertEquals(ch.career.managementState.totalHiresMade, blockedHireChar.career.managementState.totalHiresMade)

        val directReport = ch.career.workplaceRoster.first { it.tier == TeamHierarchyTier.DIRECT_REPORT && !it.interactedThisYear }
        val (coachedChar, _) = WorkplaceV2Engine.performManagerAction(ch, directReport.id, ManagerReportAction.COACH, rng)
        ch = coachedChar
        val (blockedCoachChar, _) = WorkplaceV2Engine.performManagerAction(ch, directReport.id, ManagerReportAction.COACH, rng)
        assertEquals(ch.career.managementState.teamDelivery, blockedCoachChar.career.managementState.teamDelivery)

        // Promote to Director Level 7 & run 30-year simulation loop with Exec Strategic Decisions
        val execJob = ch.career.currentJob!!.copy(level = 7, title = "Engineering Director", baseSalary = 5_000_000)
        ch = ch.copy(career = ch.career.copy(currentJob = execJob))

        var completedExecCount = 0
        for (yr in 0 until 26) {
            ch = ch.copy(age = ch.age + 1)
            if (ch.career.managementState.execActionsDoneThisYear == 0) {
                val (afterExec, _) = WorkplaceV2Engine.executeStrategicDecision(ch, ExecDecisionType.EXPAND_DIVISION, rng)
                ch = afterExec
            }
            val activeBeforeTick = ch.career.managementState.activeExecDecisions.size
            val report = ch.career.workplaceRoster.firstOrNull { it.tier == TeamHierarchyTier.DIRECT_REPORT && !it.interactedThisYear }
            if (report != null) {
                ch = WorkplaceV2Engine.performManagerAction(ch, report.id, ManagerReportAction.DELEGATE, rng).first
            }
            ch = engine.workYear(ch, WorkEffort.NORMAL, rng)
            if (activeBeforeTick > ch.career.managementState.activeExecDecisions.size) {
                completedExecCount++
            }
        }
        assertTrue(completedExecCount >= 1)

        // Round-trip serialization preserves WorkplaceV2 state cleanly
        val json = SerializationUtils.json.encodeToString(ch)
        val decoded = SerializationUtils.json.decodeFromString<com.maisha.game.data.model.Character>(json)
        assertEquals(ch.career.managementState, decoded.career.managementState)
        assertEquals(ch.career.mentorPersonId, decoded.career.mentorPersonId)
        assertNull(decoded.career.activeRivalContention)
    }
}
