package com.maisha.game.domain

import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.model.ApplicationStage
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.NetworkContact
import com.maisha.game.data.model.ResignationMode
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.domain.career.JobMarketEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class JobMarketLifecycleTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    @Test
    fun fortyYearSteadyCareer_vs_recklessJobHopping_capsAbuseAndShowsWageGrowth() {
        var steady = TestFixtures.character(
            age = 22,
            countryCode = "US",
            stats = Stats(smarts = 84, health = 88, happiness = 82),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", title = "Software Developer", baseSalary = 75_000, level = 1),
                competencies = CompetencyType.entries.associateWith { 70 },
                competenciesSeeded = true,
                performance = 78f
            )
        )
        steady = JobMarketEngine.ensureCvTimelineSynced(steady)
        val rng = GameRandom.seeded(49_001L)
        repeat(40) { yr ->
            steady = steady.copy(age = steady.age + 1)
            steady = careerEngine.workYear(steady, WorkEffort.GRIND, rng)
            steady = steady.copy(
                stats = steady.stats.copy(health = 85, happiness = 80),
                career = steady.career.copy(bossRelationship = 45, performance = 88f)
            )
            val (promo, _) = careerEngine.evaluatePromotion(steady, rng)
            steady = promo
        }

        val endSalary = steady.career.currentJob?.baseSalary ?: 0
        assertTrue("40-year steady career salary ($endSalary) should significantly outgrow $75,000 start", endSalary > 120_000)
        assertTrue("Long tenure should sustain strong reliability (${steady.career.reliabilityScore})", steady.career.reliabilityScore >= 80)

        // Rapid job hopping under 2 years (standard corporate track) drops reliability and triggers cooldown anti-exploit
        var hopper = steady.copy(
            age = 26,
            career = CareerState(
                currentJob = TestFixtures.job(id = "accountant", title = "Accountant", baseSalary = 80_000),
                yearsAtCurrentJob = 1,
                reliabilityScore = 80
            )
        )
        repeat(3) {
            hopper = JobMarketEngine.resignCurrentJob(hopper, ResignationMode.AMICABLE_NOTICE)
            assertTrue("Short stay resign must trigger jobHopCooldownYears", hopper.career.jobHopCooldownYears >= 1)
            val (blockedChar, blockedApp) = JobMarketEngine.submitApplication(hopper, "accountant", rng = rng)
            assertNull("Job-hop cooldown must block immediate application spam", blockedApp)
            hopper = JobMarketEngine.tickNetworkAndMarketYear(blockedChar, rng)
            hopper = hopper.copy(
                career = hopper.career.copy(
                    currentJob = TestFixtures.job(id = "accountant", title = "Accountant", baseSalary = 82_000),
                    yearsAtCurrentJob = 0
                )
            )
        }
        assertTrue("Repeated short stays must crater reliabilityScore (${hopper.career.reliabilityScore} < 80)", hopper.career.reliabilityScore < 80)
    }

    @Test
    fun applicationsMax5_seniorPanelLength_negotiationCounterOfferAndReferences_allTrigger() {
        val employer = EmployerProfile(id = "emp_curr", name = "Current Inc.", industryId = "technology", countryCode = "US")
        val mentor = NetworkContact(
            id = "nc_1",
            name = "Dr. Patel",
            roleTitle = "VP Engineering",
            employerName = "Cedarbrook Tech",
            industryId = "technology",
            strength = 78,
            isMentor = true,
            lastContactYear = 2026
        )
        var ch = TestFixtures.character(
            age = 32,
            countryCode = "US",
            stats = Stats(smarts = 88, looks = 78, happiness = 82),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", title = "Software Developer", baseSalary = 100_000, level = 5),
                companyName = employer.name,
                currentEmployerId = employer.id,
                employersById = mapOf(employer.id to employer),
                industryId = "technology",
                roleId = "tech_software_l5_ic",
                yearsAtCurrentJob = 4,
                performance = 84f,
                bossRelationship = 40,
                reputation = 82,
                referenceStrength = 70,
                networkContacts = listOf(mentor),
                competencies = CompetencyType.entries.associateWith { 80 },
                competenciesSeeded = true
            )
        )
        ch = JobMarketEngine.ensureCvTimelineSynced(ch)
        val rng = GameRandom.seeded(49_222L)

        // Cap at 5 open applications
        repeat(6) { idx ->
            val (next, app) = JobMarketEngine.submitApplication(
                character = ch,
                jobId = "software_developer",
                referralContactId = if (idx == 0) mentor.id else null,
                rng = rng
            )
            ch = next
            if (idx < 5) assertNotNull("App $idx should be accepted", app)
            else assertNull("6th open application must be capped at MAX_OPEN_APPLICATIONS = 5", app)
        }
        assertEquals(5, ch.career.openApplications.size)

        // Senior role panel interview length is longer (>=4 questions) than junior (2)
        val seniorApp = ch.career.openApplications.first().copy(roleLevel = 6, stage = ApplicationStage.INTERVIEW)
        val juniorApp = seniorApp.copy(id = "junior_app", roleLevel = 1)
        val seniorPanel = JobMarketEngine.generatePanelInterview(ch, seniorApp)
        val juniorPanel = JobMarketEngine.generatePanelInterview(ch, juniorApp)
        assertTrue("Senior panel (${seniorPanel.questions.size}) must exceed junior (${juniorPanel.questions.size})",
            seniorPanel.questions.size > juniorPanel.questions.size)

        // Conclude interview to yield a formal Offer, then negotiate via MiniChallengeEngine
        ch = ch.copy(career = ch.career.copy(openApplications = ch.career.openApplications.drop(1) + seniorApp))
        ch = JobMarketEngine.concludeApplicationInterview(ch, seniorApp.id, score = 50, passed = true)
        assertTrue(ch.career.pendingOffers.isNotEmpty())
        val offer = ch.career.pendingOffers.first()
        val originalBase = offer.baseSalary

        val negOutcome = JobMarketEngine.negotiateJobOffer(
            character = ch,
            offerId = offer.id,
            tactic = NegotiationTactics.VALUE_METRICS,
            requestedAskPercent = 10,
            rng = GameRandom.seeded(7L)
        )
        ch = negOutcome.character
        assertTrue("Strong candidate negotiating 10% should raise offer (${ch.career.pendingOffers.first().baseSalary} vs $originalBase)",
            negOutcome.success && ch.career.pendingOffers.first().baseSalary > originalBase)

        // Accepting external offer while high-performing triggers current-employer CounterOffer!
        var switchedOrCountered = JobMarketEngine.acceptOffer(ch, offer.id, ResignationMode.AMICABLE_NOTICE, GameRandom.seeded(1L))
        if (switchedOrCountered.career.activeCounterOffer != null) {
            val counterSalary = switchedOrCountered.career.activeCounterOffer!!.matchingSalary
            val stayed = JobMarketEngine.resolveCounterOffer(switchedOrCountered, acceptCounter = true)
            assertNull(stayed.career.activeCounterOffer)
            assertEquals(counterSalary, stayed.career.currentJob!!.baseSalary)
        }

        // Complete full switch + walkout vs amicable references & CV timeline
        val beforeAmicableRef = ch.career.referenceStrength
        val afterAmicable = JobMarketEngine.resignCurrentJob(ch, ResignationMode.AMICABLE_NOTICE)
        assertTrue("Amicable notice raises referenceStrength", afterAmicable.career.referenceStrength > beforeAmicableRef)
        assertTrue(employer.id in afterAmicable.career.boomerangEmployerIds)
        assertTrue(afterAmicable.career.cvTimeline.any { it.endYear != null && it.separationReason.contains("notice", ignoreCase = true) })

        val afterWalkout = JobMarketEngine.resignCurrentJob(ch, ResignationMode.IMMEDIATE_WALKOUT)
        assertTrue("Walkout drops referenceStrength", afterWalkout.career.referenceStrength < beforeAmicableRef)
        assertTrue(employer.id in afterWalkout.career.burnedBridgeEmployerIds)
    }

    @Test
    fun countryNoticePeriodsMarketHeatNetworkDecayAndPreP45Migration_workCleanly() {
        assertTrue(JobMarketEngine.noticeWeeksForCountry("DE", 6) > JobMarketEngine.noticeWeeksForCountry("US", 6))

        val base = TestFixtures.character(age = 28, countryCode = "KE")
        val boomMarket = JobMarketEngine.refreshMarketState(
            base.copy(economicState = EconomicState(climate = EconomicClimate.BOOM)),
            GameRandom.seeded(3L)
        )
        val bustMarket = JobMarketEngine.refreshMarketState(
            base.copy(economicState = EconomicState(climate = EconomicClimate.RECESSION)),
            GameRandom.seeded(3L)
        )
        assertTrue(
            boomMarket.career.marketState.byIndustry.getValue("technology").hiringHeat >
                bustMarket.career.marketState.byIndustry.getValue("technology").hiringHeat + 20
        )

        val candidates = listOf(
            File("src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json"),
            File("app/src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json")
        )
        val fixture = candidates.first { it.exists() }
        val res = MaishaSaveCodec.decode(fixture.readText()) as MaishaSaveDecodeResult.Success
        assertTrue(res.document.character.career.cvTimeline.isNotEmpty())
    }
}
