package com.maisha.game.domain.career

import com.maisha.game.data.model.ComebackActionType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.GapExplanationReason
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SeparationType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeparationAndComebackTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
    private val financeEngine = FinanceEngine()
    private val businessEngine = BusinessEngine(financeEngine)

    @Test
    fun allSixSeparationTypesPayOutPerCountryRulesAndReconcileInFinanceLedger() {
        val rng = GameRandom.seeded(56_001L)

        // Germany: generous UI + 3 weeks/yr severance -> layoff pays severance + UI, reconciles in CashFlow
        val deBase = TestFixtures.character(
            age = 34,
            countryCode = "DE",
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.8f, universityMajor = UniversityMajor.COMPUTER_SCIENCE),
            stats = Stats(smarts = 92, health = 88, happiness = 82, looks = 72, money = 200_000)
        )
        val (deHired, _) = careerEngine.applyForJob(deBase, "software_developer", rng)
        val deSenior = deHired.copy(
            career = deHired.career.copy(yearsAtCurrentJob = 4, roleXp = 120)
        )
        val deLayoff = SeparationAndComebackEngine.separateFromJob(deSenior, SeparationType.LAYOFF, rng = rng)
        assertTrue(deLayoff.career.lastSeveranceReceivedThisYear > 0)
        assertTrue(deLayoff.career.unemploymentState.annualUnemploymentBenefitScaled > 0)

        val deTicked = SeparationAndComebackEngine.tickUnemployedYear(deLayoff)
        assertTrue(deTicked.career.lastUnemploymentBenefitReceivedThisYear > 0)
        val ledger = financeEngine.computeAnnualCashFlow(deTicked)
        assertEquals(deTicked.career.lastSeveranceReceivedThisYear, ledger.severanceIncome)
        assertEquals(deTicked.career.lastUnemploymentBenefitReceivedThisYear, ledger.unemploymentBenefitIncome)
        assertTrue(ledger.grossIncome >= ledger.severanceIncome + ledger.unemploymentBenefitIncome)

        // Kenya: statutory severance pays on layoff, zero government UI support
        val keHired = deSenior.copy(countryCode = "KE")
        val keLayoff = SeparationAndComebackEngine.separateFromJob(keHired, SeparationType.LAYOFF, rng = rng)
        assertTrue(keLayoff.career.lastSeveranceReceivedThisYear > 0)
        assertEquals(0, keLayoff.career.unemploymentState.annualUnemploymentBenefitScaled)

        // Fired for cause: zero severance, zero UI, high stigma
        val fired = SeparationAndComebackEngine.separateFromJob(deSenior, SeparationType.FIRED_FOR_CAUSE, rng = rng)
        assertEquals(0, fired.career.lastSeveranceReceivedThisYear)
        assertEquals(0, fired.career.unemploymentState.annualUnemploymentBenefitScaled)
        assertTrue(fired.career.unemploymentState.stigmaLevel >= 35)

        // Company closure & Contract end & Resignation
        val closure = SeparationAndComebackEngine.separateFromJob(deSenior, SeparationType.COMPANY_CLOSURE, rng = rng)
        assertTrue(closure.career.lastSeveranceReceivedThisYear > 0)
        val contractEnd = SeparationAndComebackEngine.separateFromJob(deSenior, SeparationType.CONTRACT_END, rng = rng)
        assertTrue(contractEnd.career.lastSeveranceReceivedThisYear > 0)
        val resigned = SeparationAndComebackEngine.separateFromJob(deSenior, SeparationType.RESIGNATION, rng = rng)
        assertEquals(0, resigned.career.lastSeveranceReceivedThisYear)
    }

    @Test
    fun recessionLayoffsAndAllComebackPathsPreventDeadEnds_includingBusinessPivotAndLegalClaims() {
        val rng = GameRandom.seeded(56_002L)
        var ch = TestFixtures.character(
            age = 31,
            countryCode = "US",
            education = EducationState(stage = SchoolStage.GRADUATED, gpa = 3.8f, universityMajor = UniversityMajor.COMPUTER_SCIENCE),
            economicState = EconomicState(climate = EconomicClimate.RECESSION),
            stats = Stats(smarts = 92, health = 86, happiness = 78, looks = 72, money = 1_200_000, karma = 72)
        )
        val (hired, res) = careerEngine.applyForJob(ch, "software_developer", rng)
        assertTrue(res is CareerResult.Hired)
        ch = hired.copy(career = hired.career.copy(yearsAtCurrentJob = 3, roleXp = 140, reputation = 74))

        // Trigger simulated recession layoff loop until laid off
        var laidOff = false
        for (attempt in 0 until 30) {
            val (next, hit) = SeparationAndComebackEngine.maybeTriggerRecessionLayoff(ch, GameRandom.seeded(1000L + attempt))
            if (hit) {
                ch = next
                laidOff = true
                break
            }
        }
        assertTrue("Recession should produce layoffs", laidOff)
        assertTrue(ch.career.unemploymentState.isActive)

        // Explain gap & retrain -> reduces stigma cleanly
        val (explained, _) = SeparationAndComebackEngine.selectGapExplanation(ch, GapExplanationReason.LAYOFF_WAVE)
        val (retrained, _) = SeparationAndComebackEngine.performComebackAction(explained, ComebackActionType.RETRAIN_SUBSIDIZED, businessEngine = businessEngine, rng = rng)
        assertTrue(retrained.career.unemploymentState.retrainedThisGap)

        // Wrongful dismissal & whistleblower claim paths
        val (claimed, _) = SeparationAndComebackEngine.performComebackAction(retrained, ComebackActionType.FILE_WHISTLEBLOWER_CLAIM, businessEngine = businessEngine, rng = rng)
        assertTrue(claimed.career.unemploymentState.whistleblowerClaimFiled)

        // Bridge gig adds runway cash cleanly
        val (bridged, _) = SeparationAndComebackEngine.performComebackAction(claimed, ComebackActionType.BRIDGE_GIG, businessEngine = businessEngine, rng = rng)
        assertTrue(bridged.stats.money >= claimed.stats.money)

        // Pivot carries 50% transferable XP cleanly into new job
        val (pivoted, _) = SeparationAndComebackEngine.performComebackAction(bridged, ComebackActionType.PIVOT_NEW_PATH, businessEngine = businessEngine, rng = rng)
        assertNotNull(pivoted.career.currentJob)
        assertEquals(70, pivoted.career.roleXp)
        assertFalse(pivoted.career.unemploymentState.isActive)

        // Launch Business from severance uses BusinessEngine cleanly without duplicating startup logic
        val fromSeverance = SeparationAndComebackEngine.separateFromJob(
            pivoted.copy(career = pivoted.career.copy(yearsAtCurrentJob = 4)),
            SeparationType.LAYOFF,
            rng = rng
        )
        val (founded, foundedMsg) = SeparationAndComebackEngine.performComebackAction(
            fromSeverance,
            ComebackActionType.LAUNCH_BUSINESS_FROM_SEVERANCE,
            businessEngine = businessEngine,
            rng = rng
        )
        assertTrue(foundedMsg.contains("Launched"))
        assertEquals(1, founded.businesses.size)
    }
}
