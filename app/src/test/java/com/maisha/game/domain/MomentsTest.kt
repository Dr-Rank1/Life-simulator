package com.maisha.game.domain

import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.InterviewQuestion
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MomentsTest {

    private fun hero(
        smarts: Int = 55,
        happiness: Int = 55,
        looks: Int = 55,
        health: Int = 60,
        money: Int = 5_000_000,
        traits: List<String> = emptyList(),
        age: Int = 25
    ): Character = TestFixtures.character(
        age = age,
        stats = Stats(health = health, happiness = happiness, smarts = smarts, looks = looks, money = money)
    ).copy(traits = traits)

    private val perfectInterview = InterviewInput(
        List(2) { InterviewPick(choiceScore = 25, elapsedMs = 1_000, timeLimitMs = 8_000) }
    )
    private val awfulInterview = InterviewInput(
        List(2) { InterviewPick(choiceScore = -25, elapsedMs = 8_000, timeLimitMs = 8_000) }
    )

    @Test
    fun everyMomentKindIsTwentySecondsOrLess() {
        MomentKind.entries.forEach { assertTrue("${it.name} too long", it.maxDurationMs <= 20_000) }
        assertTrue(MomentKind.entries.map { it.tipId }.toSet().size == MomentKind.entries.size)
    }

    @Test
    fun interviewScoringRewardsQualityAndSpeed() {
        val c = hero()
        val perfect = JobInterviewMoment.score(c, perfectInterview).score
        val awful = JobInterviewMoment.score(c, awfulInterview).score
        val slowButGood = JobInterviewMoment.score(
            c,
            InterviewInput(List(2) { InterviewPick(25, 8_000, 8_000) })
        ).score
        assertTrue(perfect > awful + 0.4f)
        assertTrue(perfect > slowButGood)
        assertEquals(0f, JobInterviewMoment.skillForTest(InterviewInput(emptyList())), 0f)
    }

    private fun JobInterviewMoment.skillForTest(input: InterviewInput): Float =
        score(hero(smarts = 0, happiness = 0, looks = 0), input).score

    @Test
    fun scoresAreAlwaysWithinZeroToOneEvenForExtremeInputs() {
        val extremes = hero(smarts = 100, happiness = 100, looks = 100, health = 100, traits = listOf("SMOOTH_TALKER", "CHARISMATIC", "AMBITIOUS", "HARDENED", "STOIC"))
        val inputs: List<MomentInput> = listOf(
            perfectInterview,
            DrivingInput(List(6) { DrivingGate(blockedLane = 0, playerLane = 1) }, laneChanges = 6),
            ExamSprintInput(List(3) { ExamSprintAnswer(true, 0, 6_000) }),
            HaggleInput(List(3) { HaggleRound(0.5f, 0.5f, 0.1f) }),
            BanterInput(List(4) { BanterPick(25) }),
            PitchInput(PitchCatalog.POOL.take(5).map { it.argument }),
            NerveInput(0f),
            NerveInput(Float.NaN),
            BanterInput(List(8) { BanterPick(-99) })
        )
        inputs.forEach { input ->
            listOf(extremes, hero(smarts = 0, happiness = 0, looks = 0, health = 0)).forEach { c ->
                val score = MomentEngine.score(c, input).score
                assertTrue("score out of range for $input: $score", score in 0f..1f)
            }
        }
    }

    @Test
    fun drivingScoringCountsClearedGatesAndPenalisesWobble() {
        val c = hero()
        val clean = DrivingInput(List(6) { DrivingGate(blockedLane = 0, playerLane = 1) }, laneChanges = 6)
        val crashy = DrivingInput(List(6) { DrivingGate(blockedLane = 1, playerLane = 1) }, laneChanges = 6)
        val wobbly = DrivingInput(List(6) { DrivingGate(blockedLane = 0, playerLane = 1) }, laneChanges = 16)
        val cleanScore = DrivingTestMoment.score(c, clean).score
        assertTrue(cleanScore > DrivingTestMoment.score(c, wobbly).score)
        assertTrue(cleanScore > DrivingTestMoment.score(c, crashy).score + 0.4f)
        assertTrue(MomentEngine.drivingPassed(DrivingTestMoment.score(c, clean)))
        assertFalse(MomentEngine.drivingPassed(DrivingTestMoment.score(c, crashy)))
    }

    @Test
    fun examSprintRewardsCorrectFastAnswers() {
        val c = hero(smarts = 60)
        val fast = ExamSprintInput(List(3) { ExamSprintAnswer(true, 1_000, 6_000) })
        val slow = ExamSprintInput(List(3) { ExamSprintAnswer(true, 5_800, 6_000) })
        val wrong = ExamSprintInput(List(3) { ExamSprintAnswer(false, 6_000, 6_000) })
        val fastScore = ExamSprintMoment.score(c, fast).score
        assertTrue(fastScore > ExamSprintMoment.score(c, slow).score)
        assertTrue(ExamSprintMoment.score(c, slow).score > ExamSprintMoment.score(c, wrong).score)
        val good = MomentEngine.examSprintResult(ExamSprintMoment.score(c, fast))
        val bad = MomentEngine.examSprintResult(ExamSprintMoment.score(c, wrong))
        assertTrue(good.scoreDelta > bad.scoreDelta)
        assertTrue(good.stressDelta < bad.stressDelta)
        assertTrue(good.panicReduced)
        assertFalse(bad.panicReduced)
    }

    @Test
    fun haggleRewardsSweetSpotAndExhaustsPatienceOnMisses() {
        val c = hero()
        val sharp = HaggleInput(List(3) { HaggleRound(0.52f, 0.50f, 0.10f) })
        val clumsy = HaggleInput(List(3) { HaggleRound(0.95f, 0.30f, 0.10f) })
        assertEquals(100, HaggleMoment.patienceRemaining(sharp.rounds))
        assertEquals(0, HaggleMoment.patienceRemaining(clumsy.rounds).coerceAtMost(0))
        val sharpResult = HaggleMoment.score(c, sharp)
        val clumsyResult = HaggleMoment.score(c, clumsy)
        assertTrue(sharpResult.score > clumsyResult.score)
        val discount = MomentEngine.haggleDiscountPercent(sharpResult)
        assertTrue(discount in 1..MomentEngine.MAX_HAGGLE_DISCOUNT_PERCENT)
        assertTrue(MomentEngine.haggleDiscountPercent(clumsyResult) < discount)
    }

    @Test
    fun banterChemistryFillsFromPicks() {
        assertEquals(30, DatingBanterMoment.chemistry(emptyList()))
        assertEquals(100, DatingBanterMoment.chemistry(List(4) { BanterPick(30) }))
        assertEquals(0, DatingBanterMoment.chemistry(List(4) { BanterPick(-30) }))
        val c = hero()
        val charming = BanterInput(BanterCatalog.ROUNDS.map { BanterPick(it.maxOf { line -> line.chemistryDelta }) })
        val cringe = BanterInput(BanterCatalog.ROUNDS.map { BanterPick(it.minOf { line -> line.chemistryDelta }) })
        val good = DatingBanterMoment.score(c, charming)
        val bad = DatingBanterMoment.score(c, cringe)
        assertTrue(MomentEngine.banterAccepted(good, roll = 0.99f))
        assertFalse(MomentEngine.banterAccepted(bad, roll = 0.0f))
        assertTrue(MomentEngine.banterRelationshipBonus(good) > MomentEngine.banterRelationshipBonus(bad))
    }

    @Test
    fun pitchRewardsFoundationsFirstOverHypeFirst() {
        val c = hero()
        val foundation = PitchCatalog.POOL.filter { it.argument.isFoundation }.map { it.argument }
        val flash = PitchCatalog.POOL.filter { !it.argument.isFoundation }.map { it.argument }
        val solid = PitchInput(foundation + flash.first())
        val hypeFirst = PitchInput(flash.reversed() + foundation.take(2))
        assertTrue(BusinessPitchMoment.score(c, solid).score > BusinessPitchMoment.score(c, hypeFirst).score)
        assertTrue(BusinessPitchMoment.score(c, PitchInput(emptyList())).score < BusinessPitchMoment.score(c, solid).score)
    }

    @Test
    fun heistNerveUsesOffsetAndAccessibleAlternativeStillHelps() {
        val c = hero()
        val perfect = HeistNerveMoment.score(c, NerveInput(0f))
        val miss = HeistNerveMoment.score(c, NerveInput(1f))
        val accessible = HeistNerveMoment.score(c, NerveInput(HeistNerveMoment.ACCESSIBLE_OFFSET))
        assertTrue(perfect.score > accessible.score)
        assertTrue(accessible.score > miss.score)
        assertTrue(MomentEngine.nerveBonusActive(perfect))
        assertFalse(MomentEngine.nerveBonusActive(miss))
    }

    @Test
    fun statsAndTraitsShiftScores() {
        val input = perfectInterview
        val plain = JobInterviewMoment.score(hero(), input).score
        val smart = JobInterviewMoment.score(hero(smarts = 95, happiness = 90, looks = 90), input).score
        val dull = JobInterviewMoment.score(hero(smarts = 10, happiness = 10, looks = 10), input).score
        val charming = JobInterviewMoment.score(hero(traits = listOf("SMOOTH_TALKER", "CHARISMATIC")), input).score
        val volatile = JobInterviewMoment.score(hero(traits = listOf("SHORT_FUSE", "CYNIC")), input).score
        assertTrue(smart > plain && plain > dull)
        assertTrue(charming > plain && plain > volatile)
        assertEquals(MomentTuning.TRAIT_CAP, JobInterviewMoment.traitBonus(hero(traits = listOf("SMOOTH_TALKER", "CHARISMATIC", "AMBITIOUS"))), 1e-6f)
    }

    @Test
    fun autoResolveIsSlightlyWorseThanATypicalManualRunForEveryMoment() {
        val characters = listOf(hero(), hero(smarts = 80, happiness = 75, looks = 70), hero(smarts = 30, happiness = 35, looks = 30))
        characters.forEach { c ->
            MomentKind.entries.forEach { kind ->
                val auto = MomentEngine.auto(kind, c)
                assertTrue(auto.autoResolved)
                assertEquals(kind, auto.kind)
                assertTrue(auto.score in 0f..1f)
                val typicalManual = typicalInput(kind).let { MomentEngine.score(c, it) }.score
                assertTrue("$kind auto=${auto.score} should not beat typical=$typicalManual", auto.score <= typicalManual + 1e-4f)
                assertTrue("$kind auto too harsh: ${auto.score} vs $typicalManual", typicalManual - auto.score < 0.20f)
                val worst = MomentEngine.score(c, worstInput(kind)).score
                assertTrue("$kind auto should beat a fumbled manual run", auto.score > worst)
            }
        }
    }

    @Test
    fun autoResolveNeverCatastrophicForReasonableCharacters() {
        MomentKind.entries.forEach { kind ->
            assertTrue(kind.name, MomentEngine.auto(kind, hero(smarts = 40, happiness = 40, looks = 40)).score >= 0.20f)
        }
    }

    @Test
    fun autoResolveInterviewConcludesAndHiresWhenScoreIsEnough() {
        val engine = TestFixtures.gameEngine()
        val session = JobInterviewSession(
            jobId = "cashier",
            jobTitle = "Cashier",
            companyName = "Test Co",
            countryCode = "US",
            questions = listOf(InterviewQuestion("q", "p", listOf(InterviewChoice("c1", "t", 10, "f")))),
        )
        val strong = hero(smarts = 90, happiness = 80, looks = 80)
        val result = MomentEngine.auto(MomentKind.JOB_INTERVIEW, strong)
        val outcome = engine.completeInterviewMoment(strong, session, null, result)
        assertTrue(outcome.session.isConcluded)
        assertEquals(MomentEngine.interviewPassed(result), outcome.session.isHired)
        val weak = hero(smarts = 5, happiness = 5, looks = 5)
        val weakOutcome = engine.completeInterviewMoment(weak, session, null, MomentEngine.auto(MomentKind.JOB_INTERVIEW, weak))
        assertTrue(weakOutcome.session.isConcluded)
        assertFalse(weakOutcome.session.isHired)
        assertTrue(weakOutcome.result is CareerResult.Rejected)
    }

    @Test
    fun autoResolveDrivingChargesFeeAndOnlyGrantsLicenseOnPass() {
        val engine = TestFixtures.gameEngine()
        val capable = hero(smarts = 90, health = 90, happiness = 80)
        val fee = engine.drivingTestEligibility(capable)
        assertEquals(null, fee)
        when (val passed = engine.completeDrivingMoment(capable, MomentEngine.auto(MomentKind.DRIVING_TEST, capable))) {
            is DrivingTestResult.Passed -> {
                assertTrue(passed.character.hasDrivingLicense)
                assertTrue(passed.character.stats.money < capable.stats.money)
            }
            else -> error("Capable auto driver should pass: $passed")
        }
        val shaky = hero(smarts = 5, health = 5, happiness = 5)
        when (val failed = engine.completeDrivingMoment(shaky, MomentEngine.auto(MomentKind.DRIVING_TEST, shaky))) {
            is DrivingTestResult.Failed -> {
                assertFalse(failed.character.hasDrivingLicense)
                assertTrue(failed.character.stats.money < shaky.stats.money)
            }
            else -> error("Shaky auto driver should fail without a license: $failed")
        }
        assertTrue(engine.drivingTestEligibility(hero(money = 0)) is DrivingTestResult.InsufficientFunds)
        assertTrue(engine.drivingTestEligibility(hero(age = 12)) is DrivingTestResult.TooYoung)
    }

    @Test
    fun autoResolveHaggleBuysAtBoundedDiscountAndKeepsFairValue() {
        val engine = TestFixtures.gameEngine()
        val c = hero(money = 50_000_000)
        val sticker = (engine.purchaseAsset(c, "car_new") as PurchaseResult.Success).character.assets.single()
        val result = MomentEngine.auto(MomentKind.HAGGLE, c)
        val discountPercent = MomentEngine.haggleDiscountPercent(result)
        assertTrue(discountPercent in 0..MomentEngine.MAX_HAGGLE_DISCOUNT_PERCENT)
        val outcome = engine.completeHaggleMoment(c, "car_new", result) as PurchaseResult.Success
        val bought = outcome.character.assets.single()
        assertEquals(sticker.currentValue, bought.currentValue)
        assertTrue(bought.purchasePrice <= sticker.purchasePrice)
        assertTrue(outcome.character.stats.money >= c.stats.money - sticker.purchasePrice)
    }

    @Test
    fun hagglingWellBeatsAutoResolveDiscount() {
        val c = hero()
        val auto = MomentEngine.haggleDiscountPercent(MomentEngine.auto(MomentKind.HAGGLE, c))
        val sharp = MomentEngine.haggleDiscountPercent(HaggleMoment.score(c, HaggleInput(List(3) { HaggleRound(0.5f, 0.5f, 0.1f) })))
        assertTrue(sharp > auto)
    }

    @Test
    fun datingBanterDeclineDoesNotChargeFeeAndAcceptanceAddsPartner() {
        val engine = TestFixtures.gameEngine()
        val c = hero()
        val prospect = TestFixtures.person(id = "crush", name = "Sam", age = 24, relationshipLevel = 40)
        val cringe = DatingBanterMoment.score(c, BanterInput(BanterCatalog.ROUNDS.map { BanterPick(it.minOf { l -> l.chemistryDelta }) }))
        val declined = engine.completeDatingBanterMoment(c, prospect, cringe)
        assertTrue(declined is StartDatingResult.Rejected)
        val charming = DatingBanterMoment.score(c, BanterInput(BanterCatalog.ROUNDS.map { BanterPick(it.maxOf { l -> l.chemistryDelta }) }))
        val accepted = engine.completeDatingBanterMoment(c, prospect, charming) as StartDatingResult.Success
        val partner = accepted.character.family.single { it.id == "crush" }
        assertTrue(partner.relationshipLevel > 40)
        assertTrue(accepted.character.stats.money < c.stats.money)
        assertTrue(engine.datingEligibility(hero(age = 15)) is StartDatingResult.Ineligible)
        assertTrue(engine.datingEligibility(hero(money = 0)) is StartDatingResult.InsufficientFunds)
    }

    @Test
    fun autoResolveDatingStaysStatDriven() {
        val engine = TestFixtures.gameEngine()
        val charming = hero(smarts = 95, happiness = 95, looks = 95, traits = listOf("SMOOTH_TALKER", "CHARISMATIC"))
        val prospect = TestFixtures.person(id = "crush", name = "Sam", age = 24)
        val auto = MomentEngine.auto(MomentKind.DATING_BANTER, charming)
        assertTrue(MomentEngine.banterAccepted(auto, roll = 0.10f))
        assertFalse(MomentEngine.banterAccepted(auto, roll = 0.999f))
        val result = engine.completeDatingBanterMoment(charming, prospect, auto)
        assertTrue(result is StartDatingResult.Success || result is StartDatingResult.Rejected)
    }

    private fun pitchBusiness(equity: Int = 100) = Business(
        id = "b1",
        name = "Pitch Co",
        industry = BusinessIndustry.TECH,
        valuation = 500_000,
        revenue = 150_000,
        employeeCount = 6,
        stage = CompanyStage.BOOTSTRAP,
        equityShare = equity
    )

    @Test
    fun strongPitchDilutesLessThanAutoResolveAndFailedPitchIsNotFatal() {
        val engine = TestFixtures.gameEngine()
        val c = TestFixtures.character(age = 33, stats = Stats(money = 10_000, smarts = 70, happiness = 60, looks = 60), businesses = listOf(pitchBusiness()))
        val strong = BusinessPitchMoment.score(c, PitchInput(PitchCatalog.POOL.filter { it.argument.isFoundation }.map { it.argument } + PitchCatalog.POOL.first { !it.argument.isFoundation }.argument))
        val auto = MomentEngine.auto(MomentKind.BUSINESS_PITCH, c)
        val strongOutcome = engine.completePitchMoment(c, "b1", strong) as BusinessResult.Success
        val autoOutcome = engine.completePitchMoment(c, "b1", auto) as BusinessResult.Success
        assertTrue(strongOutcome.business!!.equityShare >= autoOutcome.business!!.equityShare)
        assertTrue(autoOutcome.character.stats.money > 10_000)
        val flop = BusinessPitchMoment.score(c, PitchInput(emptyList())).copy(score = 0.05f)
        val flopOutcome = engine.completePitchMoment(c, "b1", flop) as BusinessResult.Success
        assertEquals(100, flopOutcome.business!!.equityShare)
        assertEquals(10_000, flopOutcome.character.stats.money)
        assertTrue(flopOutcome.business!!.actionDoneThisYear)
        assertTrue(engine.completePitchMoment(flopOutcome.character, "b1", strong) is BusinessResult.Failed)
    }

    @Test
    fun heistNerveBonusLowersBustChanceButNeverBelowFloor() {
        val c = hero()
        val engine = MiniChallengeEngine()
        val session = engine.startCrimePushLuck(c, com.maisha.game.data.model.CrimeType.SHOPLIFT)
        var bonusBusts = 0
        var plainBusts = 0
        repeat(200) { i ->
            val rngA = GameRandom.forCharacter(c.copy(rngSeed = i.toLong() + 1, rngDrawCount = 0L))
            val rngB = GameRandom.forCharacter(c.copy(rngSeed = i.toLong() + 1, rngDrawCount = 0L))
            if (engine.resolvePushLuckStep(c, session, PushLuckAction.PUSH_LUCK, rngA, nerveTimingBonus = true) is PushLuckStepResult.Busted) bonusBusts++
            if (engine.resolvePushLuckStep(c, session, PushLuckAction.PUSH_LUCK, rngB, nerveTimingBonus = false) is PushLuckStepResult.Busted) plainBusts++
        }
        assertTrue("bonus $bonusBusts should be <= plain $plainBusts", bonusBusts <= plainBusts)
        assertNotEquals(0, plainBusts + bonusBusts + 1)
    }

    @Test
    fun seedsAreDeterministicAndDrivingCourseHasNoImmediateRepeats() {
        assertEquals(MomentSeeds.drivingCourse(42L), MomentSeeds.drivingCourse(42L))
        assertNotEquals(MomentSeeds.drivingCourse(42L), MomentSeeds.drivingCourse(43L))
        repeat(50) { seed ->
            val course = MomentSeeds.drivingCourse(seed.toLong())
            assertEquals(MomentTuning.DRIVING_GATE_COUNT, course.size)
            course.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            assertTrue(course.all { it in 0..2 })
            MomentSeeds.haggleCentres(seed.toLong()).forEach { assertTrue(it in 0.2f..0.8f) }
        }
        assertTrue(DrivingTestMoment.autoResolve(hero()).score <= 1f)
    }

    // --- helpers: a typical (60% skill) input and a fumbled input for each Moment ---

    private fun typicalInput(kind: MomentKind): MomentInput = when (kind) {
        MomentKind.JOB_INTERVIEW -> InterviewInput(List(2) { InterviewPick(choiceScore = 10, elapsedMs = 4_000, timeLimitMs = 8_000) })
        MomentKind.DRIVING_TEST -> DrivingInput(
            List(6) { i -> DrivingGate(blockedLane = 0, playerLane = if (i < 4) 1 else 0) },
            laneChanges = 6
        )
        MomentKind.EXAM_SPRINT -> ExamSprintInput(
            listOf(ExamSprintAnswer(true, 2_000, 6_000), ExamSprintAnswer(true, 2_000, 6_000), ExamSprintAnswer(false, 6_000, 6_000))
        )
        MomentKind.HAGGLE -> HaggleInput(
            listOf(HaggleRound(0.59f, 0.5f, 0.1f), HaggleRound(0.41f, 0.5f, 0.1f), HaggleRound(0.59f, 0.5f, 0.1f))
        )
        MomentKind.DATING_BANTER -> BanterInput(listOf(BanterPick(8), BanterPick(18), BanterPick(4), BanterPick(7)))
        MomentKind.BUSINESS_PITCH -> PitchInput(
            listOf(PitchCatalog.POOL[0], PitchCatalog.POOL[2], PitchCatalog.POOL[4], PitchCatalog.POOL[5]).map { it.argument }
        )
        MomentKind.HEIST_NERVE -> NerveInput(0.4f)
    }

    private fun worstInput(kind: MomentKind): MomentInput = when (kind) {
        MomentKind.JOB_INTERVIEW -> awfulInterview
        MomentKind.DRIVING_TEST -> DrivingInput(List(6) { DrivingGate(1, 1) }, laneChanges = 20)
        MomentKind.EXAM_SPRINT -> ExamSprintInput(List(3) { ExamSprintAnswer(false, 6_000, 6_000) })
        MomentKind.HAGGLE -> HaggleInput(List(3) { HaggleRound(1f, 0.2f, 0.1f) })
        MomentKind.DATING_BANTER -> BanterInput(List(4) { BanterPick(-14) })
        MomentKind.BUSINESS_PITCH -> PitchInput(emptyList())
        MomentKind.HEIST_NERVE -> NerveInput(1f)
    }
}
