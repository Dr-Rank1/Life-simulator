package com.maisha.game.domain.career

import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.GigWorkType
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkplaceAction
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.BusinessResult
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.FamilyPerkCatalog
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.RetirementResult
import com.maisha.game.domain.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreelanceLeapAndLegacyTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
    private val financeEngine = FinanceEngine()
    private val businessEngine = BusinessEngine(financeEngine)

    @Test
    fun freelanceRecessionContrastsAndGigsAndVoluntaryPensionReconcile() {
        val rng = GameRandom.seeded(57_001L)
        val rookie = TestFixtures.character(
            age = 24,
            countryCode = "KE",
            education = EducationState(stage = SchoolStage.GRADUATED, universityMajor = UniversityMajor.COMPUTER_SCIENCE),
            stats = Stats(smarts = 82, health = 85, happiness = 75, looks = 70, money = 220_000)
        )

        // Gigs work immediately for rookies and build rating + cash
        val (afterGig, gigMsg) = FreelanceAndLeapEngine.workGigShift(rookie, GigWorkType.TUTORING, rng)
        assertTrue(afterGig.stats.money > rookie.stats.money)
        assertEquals(1, afterGig.career.freelanceState.completedGigsCount)
        assertTrue(gigMsg.contains("Worked") && gigMsg.contains("no benefits"))

        // Enter consulting with >= 2y experience
        val experienced = afterGig.copy(career = afterGig.career.copy(yearsAtCurrentJob = 3, reputation = 62))
        val (freelancer, _) = FreelanceAndLeapEngine.enterFreelanceMode(experienced, "Advisory Tech", rng)
        assertTrue(freelancer.career.freelanceState.isFreelancing)
        assertTrue(freelancer.career.freelanceState.clients.isNotEmpty())

        // Voluntary pension contribution adds directly into pool (with +10% tax-advantaged statutory match in US)
        val (withPension, _) = FreelanceAndLeapEngine.contributeVoluntaryPension(freelancer, 50_000)
        assertEquals(50_000, withPension.career.accumulatedPensionPool)
        assertEquals(50_000, withPension.career.freelanceState.voluntaryPensionContributedScaled)
        val usFreelancer = freelancer.copy(
            countryCode = "US",
            stats = freelancer.stats.copy(money = 200_000),
            career = freelancer.career.copy(accumulatedPensionPool = 0)
        )
        val (withUsMatch, _) = FreelanceAndLeapEngine.contributeVoluntaryPension(usFreelancer, 50_000)
        assertEquals(55_000, withUsMatch.career.accumulatedPensionPool)

        // Recession hits freelance utilisation & net noticeably harder than Boom
        var recessionNetTotal = 0L
        var boomNetTotal = 0L
        repeat(12) { i ->
            val recChar = withPension.copy(economicState = EconomicState(climate = EconomicClimate.RECESSION))
            val boomChar = withPension.copy(economicState = EconomicState(climate = EconomicClimate.BOOM))
            recessionNetTotal += FreelanceAndLeapEngine.tickFreelanceYear(recChar, GameRandom.seeded(700L + i))
                .career.freelanceState.lastYearFreelanceNetScaled
            boomNetTotal += FreelanceAndLeapEngine.tickFreelanceYear(boomChar, GameRandom.seeded(700L + i))
                .career.freelanceState.lastYearFreelanceNetScaled
        }
        assertTrue(
            "Recession net ($recessionNetTotal) should be clearly lower than Boom net ($boomNetTotal)",
            recessionNetTotal < boomNetTotal
        )
    }

    @Test
    fun leapRunwayRiskStartupWithFamilyHireAndIntrapreneurSpinOutWorkCleanly() {
        val rng = GameRandom.seeded(57_002L)
        val poorRunway = FreelanceAndLeapEngine.computeLeapRunway(
            TestFixtures.character(age = 27, countryCode = "KE", stats = Stats(money = 60_000)),
            proposedCapitalScaled = 10_000
        )
        assertEquals("HIGH RISK", poorRunway.riskTier)

        val strongRunway = FreelanceAndLeapEngine.computeLeapRunway(
            TestFixtures.character(age = 32, countryCode = "KE", stats = Stats(money = 900_000)),
            proposedCapitalScaled = 150_000
        )
        assertEquals("LOW RISK", strongRunway.riskTier)

        val spouse = Person(
            id = "spouse_leap",
            name = "Wanjiku Mwangi",
            gender = Gender.FEMALE,
            age = 30,
            relation = RelationType.SPOUSE,
            relationshipLevel = 88,
            alive = true
        )
        var worker = TestFixtures.character(
            age = 31,
            countryCode = "KE",
            family = listOf(spouse),
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.9f, universityMajor = UniversityMajor.BUSINESS),
            stats = Stats(smarts = 92, health = 88, happiness = 82, looks = 74, money = 1_400_000)
        )
        val (hired, res) = careerEngine.applyForJob(worker, "accountant", rng)
        assertTrue(res is CareerResult.Hired)
        worker = careerEngine.ensureWorkplaceInitialized(hired)

        // Direct startup leap via BusinessEngine + family employee hire
        val (founder, _) = FreelanceAndLeapEngine.takeLeapToStartup(
            character = worker,
            businessName = "Nairobi Ledger Tech",
            industry = BusinessIndustry.TECH,
            investmentScaled = businessEngine.minInvestment(worker),
            businessEngine = businessEngine,
            rng = rng
        )
        assertTrue(founder.businesses.any { it.name == "Nairobi Ledger Tech" })
        assertEquals(null, founder.career.currentJob)
        val bizId = founder.businesses.first().id
        val familyHired = (businessEngine.hireFamilyMember(founder, bizId, spouse.id) as BusinessResult.Success).character
        assertTrue(familyHired.businesses.first().familyEmployeeIds.contains(spouse.id))

        // Intrapreneur spin-out from workplace approved PITCH_PROJECT
        var pitchedWorker = worker.copy(
            career = worker.career.copy(performance = 95f),
            stats = worker.stats.copy(smarts = 98, money = 1_200_000)
        )
        val targetId = pitchedWorker.career.workplaceRoster.first().id
        for (attempt in 0 until 20) {
            val freshTargetWorker = pitchedWorker.copy(
                career = pitchedWorker.career.copy(
                    workplaceRoster = pitchedWorker.career.workplaceRoster.map { it.copy(interactedThisYear = false) }
                )
            )
            val (next, _) = careerEngine.handleWorkplaceAction(
                freshTargetWorker,
                targetId,
                WorkplaceAction.PITCH_PROJECT,
                GameRandom.seeded(900L + attempt)
            )
            if (next.career.internalVentureSeeded) {
                pitchedWorker = next
                break
            }
        }
        assertTrue("PITCH_PROJECT win should seed intrapreneur spin-out", pitchedWorker.career.internalVentureSeeded)
        val (spunOut, spinMsg) = FreelanceAndLeapEngine.spinOutInternalVenture(
            character = pitchedWorker,
            ventureName = "Internal Analytics Spin-Out",
            businessEngine = businessEngine,
            rng = rng
        )
        assertTrue(spinMsg, spunOut.businesses.any { it.name == "Internal Analytics Spin-Out" })
        assertTrue(spunOut.career.equityGrants.any { it.employerName == "Internal Analytics Spin-Out" })
        assertFalse(spunOut.career.internalVentureSeeded)
    }

    @Test
    fun fortyFiveYearCareerLegacyGoldenHandshakeGapWarningPhasedUnretireAndDynastyBonus() {
        val rng = GameRandom.seeded(58_001L)
        var ch: Character = TestFixtures.character(
            age = 22,
            countryCode = "DE",
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.9f, universityMajor = UniversityMajor.COMPUTER_SCIENCE),
            stats = Stats(smarts = 94, health = 92, happiness = 85, looks = 75, money = 150_000)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "software_developer", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired

        // Check Gap Warning for low-pool early retirement vs delayed retirement bonus in Germany
        val lowPoolGap = LateCareerAndLegacyEngine.projectRetirement(
            ch.copy(career = ch.career.copy(accumulatedPensionPool = 0, currentJob = null)),
            targetRetireAge = 58
        )
        assertTrue(lowPoolGap.earlyOrDelayAdjustmentPct < 0)
        assertTrue(lowPoolGap.hasGapWarning)

        val delayedBonus = LateCareerAndLegacyEngine.projectRetirement(ch, targetRetireAge = 68)
        assertTrue(delayedBonus.earlyOrDelayAdjustmentPct >= 24)

        // Simulate multi-decade career into late career (age 22 -> 60+)
        repeat(39) { yr ->
            ch = careerEngine.workYear(ch.copy(age = 22 + yr), WorkEffort.NORMAL, GameRandom.seeded(58_100L + yr))
            ch = ch.copy(career = ch.career.copy(performance = 88f, reputation = 78))
            ch = careerEngine.evaluatePromotion(ch, GameRandom.seeded(58_500L + yr)).first
        }
        assertTrue(ch.age >= 60)
        assertNotNull(ch.career.careerLegacy.peakRoleTitle)
        assertTrue(ch.career.cvTimeline.isNotEmpty())

        // Age bias contest & Phased Retirement
        val (refreshed, _) = LateCareerAndLegacyEngine.contestAgeBiasAndRefreshSkills(ch)
        assertEquals(1, refreshed.career.careerLegacy.ageBiasContestedCount)
        val stressedLate = refreshed.copy(career = refreshed.career.copy(stress = 42f))
        val salaryBeforePhased = stressedLate.career.currentJob!!.baseSalary
        val (phased, _) = LateCareerAndLegacyEngine.activatePhasedRetirement(stressedLate)
        assertTrue(phased.career.careerLegacy.phasedRetirementActive)
        assertTrue(phased.career.stress < stressedLate.career.stress)
        assertTrue(phased.career.currentJob!!.baseSalary < salaryBeforePhased)

        // Golden Handshake retirement StoryScene trigger + Farewell + Dynasty LP contribution
        val retireRes = LateCareerAndLegacyEngine.retireWithGoldenHandshake(phased, careerEngine, rng)
        assertTrue(retireRes is RetirementResult.Success)
        val retired = (retireRes as RetirementResult.Success).character
        assertTrue(retired.career.isRetired)
        assertTrue(retired.career.careerLegacy.goldenHandshakeScaled > 0)
        assertTrue(retired.career.careerLegacy.pendingRetirementFarewell)
        assertTrue(retired.stats.money > phased.stats.money)

        val dismissed = LateCareerAndLegacyEngine.dismissRetirementFarewell(retired)
        assertFalse(dismissed.career.careerLegacy.pendingRetirementFarewell)

        // Post-retirement consulting & Unretiring
        val (consulted, _) = LateCareerAndLegacyEngine.postRetirementConsultingShift(dismissed, rng)
        assertTrue(consulted.career.careerLegacy.consultingAfterRetirementActive)
        assertTrue(consulted.stats.money > dismissed.stats.money)

        val (unretired, _) = LateCareerAndLegacyEngine.unretireIntoAdvisoryRole(consulted)
        assertFalse(unretired.career.isRetired)
        assertNotNull(unretired.career.currentJob)
        assertEquals(1, unretired.career.careerLegacy.unretireCount)

        // Career Legacy directly boosts Dynasty Legacy Points
        val baselineNoAwards = retired.copy(
            career = retired.career.copy(
                careerLegacy = retired.career.careerLegacy.copy(awardsWon = emptyList(), publicationsOrPatents = 0)
            )
        )
        val boostedLegacy = retired.copy(
            career = retired.career.copy(
                careerLegacy = retired.career.careerLegacy.copy(
                    awardsWon = listOf("Lifetime Industry Distinction", "Master Mentor Medal"),
                    publicationsOrPatents = 4
                )
            )
        )
        assertTrue(
            FamilyPerkCatalog.calculateLegacyPointsEarned(boostedLegacy, 1_000_000) >
                FamilyPerkCatalog.calculateLegacyPointsEarned(baselineNoAwards, 1_000_000)
        )
    }
}
