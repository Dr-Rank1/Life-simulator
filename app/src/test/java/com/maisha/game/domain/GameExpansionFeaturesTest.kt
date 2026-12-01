package com.maisha.game.domain

import com.maisha.game.data.JobPool
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LawyerTier
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.PortfolioAllocation
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.TaxPolicyType
import com.maisha.game.data.model.TradeCertificate
import com.maisha.game.data.model.TrialDefenseStrategy
import com.maisha.game.data.model.UniversityMajor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameExpansionFeaturesTest {

    private val financeEngine = FinanceEngine()
    private val businessEngine = BusinessEngine(financeEngine)
    private val politicsEngine = PoliticsEngine(financeEngine)
    private val crimeEngine = CrimeEngine()
    private val miniChallengeEngine = MiniChallengeEngine(crimeEngine)
    private val relationshipEngine = RelationshipEngine(financeEngine)
    private val socialEcosystemEngine = SocialEcosystemEngine(financeEngine)
    private val mortalityEngine = MortalityEngine()
    private val legacyEngine = LegacyEngine(mortalityEngine, financeEngine, socialEcosystemEngine)
    private val eduEngine = EducationEngine(RelocationEngine())
    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
    private val gameEngine = TestFixtures.gameEngine()
    private val compatJson = Json { ignoreUnknownKeys = true }

    @Test
    fun `business hireFamilyMember boosts synergy metrics and relationship`() {
        val spouse = Person(
            id = "spouse_1",
            name = "Amina Patel",
            relation = RelationType.SPOUSE,
            relationshipLevel = 65,
            age = 27,
            gender = Gender.FEMALE,
            occupation = ""
        )
        val biz = Business(
            id = "biz_1",
            name = "Harbor Logistics",
            industry = BusinessIndustry.TECH,
            valuation = 200_000,
            revenue = 120_000,
            employeeCount = 4
        )
        val player = TestFixtures.character(
            age = 28,
            countryCode = "US",
            stats = Stats(money = 100_000),
            family = listOf(spouse),
            businesses = listOf(biz)
        )

        val result = businessEngine.hireFamilyMember(player, "biz_1", "spouse_1")
        assertTrue(result is BusinessResult.Success)
        val updated = (result as BusinessResult.Success).character
        val updatedBiz = updated.businesses.first()
        assertEquals(listOf("spouse_1"), updatedBiz.familyEmployeeIds)
        assertEquals(5, updatedBiz.employeeCount)
        assertTrue(updatedBiz.teamMorale > biz.teamMorale)
        assertTrue(updatedBiz.productQuality > biz.productQuality)
        assertTrue(updatedBiz.actionDoneThisYear)
        assertEquals(75, updated.family.first().relationshipLevel)
        assertTrue(updated.family.first().occupation.contains("Harbor Logistics"))
    }

    @Test
    fun `business calculateAnnualBurn reflects inflation surge vs steady climate`() {
        val biz = Business(
            id = "biz_1",
            name = "Apex Foods",
            industry = BusinessIndustry.FOOD,
            valuation = 300_000,
            revenue = 200_000,
            employeeCount = 5
        )
        val steadyBurn = businessEngine.calculateAnnualBurn(biz, "US", EconomicClimate.STEADY)
        val inflationBurn = businessEngine.calculateAnnualBurn(biz, "US", EconomicClimate.INFLATION_SURGE)
        val recessionBurn = businessEngine.calculateAnnualBurn(biz, "US", EconomicClimate.RECESSION)
        assertTrue(inflationBurn > steadyBurn)
        assertTrue(recessionBurn <= steadyBurn)
    }

    @Test
    fun `politics tickGovernance creates conflict of interest scandal with tax cuts and business`() {
        val player = TestFixtures.character(
            age = 42,
            countryCode = "US",
            stats = Stats(money = 500_000, smarts = 80),
            businesses = listOf(
                Business("b1", "Metro Media", BusinessIndustry.ENTERTAINMENT, 400_000, 150_000, 6)
            ),
            politics = PoliticalState(
                currentOffice = PoliticalOffice.GOVERNOR,
                approvalRating = 60,
                activeTaxPolicy = TaxPolicyType.TAX_CUTS,
                scandalHeat = 10,
                termYearsLeft = 4
            ),
            doubleLife = DoubleLifeState(
                activeSecret = SecretIdentity(
                    type = SecretIdentityType.SHADOW_OPERATOR,
                    codename = "Nightwing",
                    coverStory = "Overtime Auditing",
                    exposureRisk = 65
                )
            )
        )

        val tick = politicsEngine.tickGovernance(player)
        assertTrue(tick.character.politics.scandalHeat > 10)
    }

    @Test
    fun `cash flow forecast applies tax cuts reduction and bond yield`() {
        val base = TestFixtures.character(
            age = 30,
            countryCode = "US",
            stats = Stats(money = 200_000),
            career = CareerState(
                currentJob = Job("eng", "Engineer", SchoolStage.GRADUATED, baseSalary = 200_000)
            ),
            finance = PersonalFinanceState(
                portfolioAllocation = PortfolioAllocation(25, 25, 50, 0)
            ),
            politics = PoliticalState(activeTaxPolicy = null)
        ).copy(investmentPortfolioValue = 100_000)
        val taxCut = base.copy(politics = PoliticalState(activeTaxPolicy = TaxPolicyType.TAX_CUTS))
        val cfBase = financeEngine.computeAnnualCashFlow(base)
        val cfTaxCut = financeEngine.computeAnnualCashFlow(taxCut)

        assertTrue(cfBase.investmentDividends >= 2_000)
        assertTrue(cfTaxCut.incomeTax < cfBase.incomeTax)
        assertTrue(cfTaxCut.netCashFlow > cfBase.netCashFlow)
    }

    @Test
    fun `exam focus picks age-appropriate question and rewards accuracy`() {
        val teen = TestFixtures.character(age = 13, stats = Stats(smarts = 75))
        val adult = TestFixtures.character(age = 20, stats = Stats(smarts = 75))
        val qTeen = miniChallengeEngine.pickExamQuestion(teen.age, seed = 2)
        val qAdult = miniChallengeEngine.pickExamQuestion(adult.age, seed = 2)
        assertEquals(4, qTeen.options.size)
        assertTrue(qTeen.correctIndex in 0..3)
        assertEquals(4, qAdult.options.size)
        assertTrue(qAdult.correctIndex in 0..3)

        val correctRes = miniChallengeEngine.evaluateExamFocus(
            adult,
            ExamFocusTactic.ANALYTICAL_PRECISION,
            rapidResponseBonus = true,
            questionCorrect = true
        )
        val wrongRes = miniChallengeEngine.evaluateExamFocus(
            adult,
            ExamFocusTactic.ANALYTICAL_PRECISION,
            rapidResponseBonus = true,
            questionCorrect = false
        )
        assertEquals(12f, correctRes.scoreDelta - wrongRes.scoreDelta, 0.01f)
        assertEquals(-10, correctRes.stressDelta - wrongRes.stressDelta)
    }

    @Test
    fun `negotiation slider controls counter-offer raise amount`() {
        val challenge = NegotiationChallenge(
            type = NegotiationType.SALARY_RAISE,
            party = NegotiationParty("Director", "Supervisor", relationshipLevel = 80, resistanceLevel = 10),
            subjectLabel = "Annual Raise",
            baselineRewardLabel = "+10%"
        )
        val employee = TestFixtures.character(
            age = 29,
            stats = Stats(smarts = 90, looks = 80),
            career = CareerState(
                currentJob = Job("dev", "Developer", SchoolStage.GRADUATED, baseSalary = 100_000),
                performance = 92f
            )
        )

        val modest = miniChallengeEngine.evaluateNegotiation(
            employee, challenge, NegotiationTactics.VALUE_METRICS, requestedAskPercent = 6, rapportBoosted = true
        )
        val bold = miniChallengeEngine.evaluateNegotiation(
            employee, challenge, NegotiationTactics.VALUE_METRICS, requestedAskPercent = 16, rapportBoosted = true
        )
        assertTrue(modest.success)
        assertEquals(6_000, modest.bonusReward)
        assertTrue(bold.success)
        assertEquals(16_000, bold.bonusReward)
    }

    @Test
    fun `prison break tactical grid blocks walls and reaches escape gate`() {
        val inmate = TestFixtures.character(
            age = 26,
            stats = Stats(smarts = 80, health = 85),
            criminalRecord = CriminalRecord(currentlyIncarcerated = true, yearsRemaining = 5, totalSentenceYears = 5)
        )
        var session = miniChallengeEngine.startPrisonBreakSession(inmate)
        assertEquals(GridCellPos(3, 0), session.playerPos)
        assertEquals(GridCellPos(0, 3), session.exitPos)

        // Trying to teleport or step onto wall (1,1) keeps player in place
        val invalid = miniChallengeEngine.stepPrisonBreak(inmate, session, 1, 1)
        assertTrue(invalid is PrisonBreakStepResult.Continue)
        assertEquals(GridCellPos(3, 0), (invalid as PrisonBreakStepResult.Continue).session.playerPos)

        // Direct step to (0,3) when positioned adjacent at (0,2) escapes cleanly
        val nearExitSession = session.copy(
            playerPos = GridCellPos(0, 2),
            guards = emptyList(),
            turnsRemaining = 4
        )
        val escaped = miniChallengeEngine.stepPrisonBreak(inmate, nearExitSession, 0, 3)
        assertTrue(escaped is PrisonBreakStepResult.Escaped)
        val escapedChar = (escaped as PrisonBreakStepResult.Escaped).character
        assertFalse(escapedChar.criminalRecord.currentlyIncarcerated)
        assertEquals(90, escapedChar.criminalRecord.heatLevel)
    }

    @Test
    fun `autonomous NPC tick assigns starter career to young adult child`() {
        val youngChild = Person(
            id = "child_1",
            name = "Zuri Okafor",
            relation = RelationType.CHILD,
            relationshipLevel = 80,
            age = 22,
            gender = Gender.FEMALE,
            occupation = "Student"
        )
        val parent = TestFixtures.character(
            age = 50,
            family = listOf(youngChild)
        )
        val result = relationshipEngine.tickFamilyYear(parent)
        val updatedChild = result.family.first()
        assertEquals(23, updatedChild.age)
        assertTrue(updatedChild.occupation.isNotBlank())
        assertTrue(updatedChild.occupation != "Student")
    }

    @Test
    fun `legacy continuation inherits family businesses and credit score baseline`() {
        val heir = TestFixtures.child("heir_1", age = 25, relationship = 85)
        val biz = Business(
            id = "dynasty_biz",
            name = "Okafor Holdings",
            industry = BusinessIndustry.REAL_ESTATE,
            valuation = 800_000,
            revenue = 350_000,
            employeeCount = 14,
            actionDoneThisYear = true
        )
        val deceased = TestFixtures.character(
            age = 76,
            alive = false,
            countryCode = "KE",
            stats = Stats(money = 250_000),
            family = listOf(heir),
            businesses = listOf(biz),
            finance = PersonalFinanceState(creditScore = 810)
        )

        val previews = legacyEngine.previewHeirCandidates(deceased)
        assertEquals(1, previews.size)
        assertEquals(1, previews.first().inheritedBusinessesCount)

        val nextGen = legacyEngine.createLegacyCharacter(deceased, heir)
        assertEquals(1, nextGen.businesses.size)
        assertEquals("Okafor Holdings", nextGen.businesses.first().name)
        assertFalse(nextGen.businesses.first().actionDoneThisYear)
        assertTrue(nextGen.finance.creditScore >= 700)
    }

    @Test
    fun `multi-asset portfolio allocation validates weights and logs return history`() {
        val base = TestFixtures.character(
            age = 32,
            countryCode = "US"
        ).copy(investmentPortfolioValue = 50_000)
        val validMix = PortfolioAllocation(20, 45, 5, 30)
        val updated = financeEngine.setPortfolioAllocation(base, validMix)
        assertEquals(validMix, updated.finance.portfolioAllocation)

        val invalidMix = PortfolioAllocation(50, 50, 50, 0)
        val unchanged = financeEngine.setPortfolioAllocation(updated, invalidMix)
        assertEquals(validMix, unchanged.finance.portfolioAllocation)

        val afterTick = financeEngine.applyPortfolioReturn(updated, 14, logMarketMove = true)
        assertEquals(listOf(14), afterTick.finance.portfolioReturnHistory)
        assertEquals(57_000, afterTick.investmentPortfolioValue)
    }

    @Test
    fun `career license exam gates premier jobs and awards salary bump`() {
        val medGrad = TestFixtures.character(
            age = 25,
            countryCode = "US",
            stats = Stats(money = 50_000, smarts = 88, health = 80),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                universityMajor = UniversityMajor.MEDICINE
            )
        )
        val chiefSurgeon = JobPool.findById("chief_surgeon")!!
        assertFalse(careerEngine.isJobEligible(medGrad, chiefSurgeon))

        val licensedChar = medGrad.copy(
            career = medGrad.career.copy(acquiredLicenses = setOf(CareerLicense.MEDICAL_BOARD))
        )
        assertTrue(careerEngine.isJobEligible(licensedChar, chiefSurgeon))

        assertTrue(careerEngine.canSitLicenseExam(medGrad, CareerLicense.MEDICAL_BOARD))
        val result = careerEngine.takeLicenseExam(medGrad, CareerLicense.MEDICAL_BOARD)
        assertTrue(result is LicenseExamResult.Passed || result is LicenseExamResult.Failed)
    }

    @Test
    fun `scenario presets customize new life cleanly and serialization stays backward compatible`() {
        val mom = Person(
            id = "mom_1",
            name = "Grace Okafor",
            relation = RelationType.MOTHER,
            age = 26,
            gender = Gender.FEMALE
        )
        val base = TestFixtures.character(
            age = 0,
            countryCode = "US",
            family = listOf(mom)
        )
        val orphan = LifeArchetypeEngine.applyScenarioPreset(ScenarioPreset.ORPHAN_FROM_SCRATCH, base)
        assertTrue(orphan.family.isEmpty())
        assertTrue(orphan.stats.money > 0)

        val dynasty = LifeArchetypeEngine.applyScenarioPreset(ScenarioPreset.POLITICAL_DYNASTY, base)
        assertEquals(FamilyHeritageTag.PROSPEROUS_DYNASTY, dynasty.socialEcosystem.familyHeritage)
        assertTrue(dynasty.finance.juniorTrustBalance > 0)

        val hardcore = LifeArchetypeEngine.applyScenarioPreset(ScenarioPreset.HARDCORE_ECONOMY, base)
        assertEquals(EconomicClimate.RECESSION, hardcore.economicState.climate)

        // Legacy Room JSON blobs missing new optional fields deserialize safely with defaults
        val legacyFinanceJson = """{"creditScore":690,"juniorTrustBalance":0}"""
        val decodedFinance = compatJson.decodeFromString<PersonalFinanceState>(legacyFinanceJson)
        assertEquals(690, decodedFinance.creditScore)
        assertEquals(PortfolioAllocation(), decodedFinance.portfolioAllocation)
        assertTrue(decodedFinance.portfolioReturnHistory.isEmpty())

        val legacyCareerJson = """{"yearsAtCurrentJob":2,"isRetired":false}"""
        val decodedCareer = compatJson.decodeFromString<CareerState>(legacyCareerJson)
        assertTrue(decodedCareer.acquiredLicenses.isEmpty())
        assertFalse(decodedCareer.licenseExamAttemptedThisYear)

        val legacyBizJson = """{"id":"b1","name":"TestBiz","industry":"TECH","valuation":10000,"revenue":5000,"employeeCount":2}"""
        val decodedBiz = compatJson.decodeFromString<Business>(legacyBizJson)
        assertTrue(decodedBiz.familyEmployeeIds.isEmpty())
    }

    @Test
    fun `out of school and old adults are blocked from studying and primary re-enrollment`() {
        val eduEngine = EducationEngine(RelocationEngine())
        val gameEngine = TestFixtures.gameEngine()

        // Completed high school at age 18+ with KCSE grade -> no longer actively enrolled
        val finishedHighSchoolAdult = TestFixtures.character(
            age = 24,
            education = EducationState(
                stage = SchoolStage.SECONDARY,
                currentGrade = 4,
                kcseGrade = "B+",
                gpa = 3.4f,
                plannedStudyEffort = StudyEffort.NORMAL
            )
        )
        assertFalse(eduEngine.isEnrolled(finishedHighSchoolAdult))
        assertFalse(eduEngine.canVoluntarilyDropOut(finishedHighSchoolAdult))
        assertFalse(eduEngine.isSchoolClubEligible(finishedHighSchoolAdult))
        assertEquals(
            finishedHighSchoolAdult,
            eduEngine.setPlannedStudyEffort(finishedHighSchoolAdult, StudyEffort.HARD)
        )
        assertEquals(
            StudySessionResult.Ineligible,
            gameEngine.performStudySession(finishedHighSchoolAdult)
        )

        // University student remains enrolled, but once graduated becomes ineligible
        val uniStudent = TestFixtures.character(
            age = 21,
            education = EducationState(
                stage = SchoolStage.UNIVERSITY,
                currentGrade = 2,
                universityMajor = UniversityMajor.LAW,
                gpa = 3.5f
            )
        )
        assertTrue(eduEngine.isEnrolled(uniStudent))
        assertTrue(gameEngine.performStudySession(uniStudent) is StudySessionResult.Success)

        val graduatedAdult = uniStudent.copy(
            age = 28,
            education = uniStudent.education.copy(stage = SchoolStage.GRADUATED)
        )
        assertFalse(eduEngine.isEnrolled(graduatedAdult))
        assertEquals(StudySessionResult.Ineligible, gameEngine.performStudySession(graduatedAdult))

        // Secondary dropout aged 20 must NEVER be auto-enrolled back into Primary Grade 1
        val dropout = TestFixtures.character(
            age = 20,
            education = EducationState(stage = SchoolStage.NONE, droppedOutFrom = SchoolStage.SECONDARY)
        )
        val afterEnrollTick = eduEngine.enrollIfEligible(dropout)
        assertEquals(SchoolStage.NONE, afterEnrollTick.education.stage)
    }

    @Test
    fun `tickSchoolYear cleans stale classmates clubs and exam stress after leaving school`() {
        val eduEngine = EducationEngine(RelocationEngine())
        val roster = listOf(
            SchoolPerson(
                id = "mate_1",
                name = "Sam",
                role = SchoolRole.CLASSMATE,
                gender = Gender.MALE,
                age = 18
            )
        )
        val adultOutOfSchool = TestFixtures.character(
            age = 25,
            education = EducationState(
                stage = SchoolStage.SECONDARY,
                currentGrade = 4,
                kcseGrade = "C",
                schoolPeople = roster,
                schoolClub = SchoolClub.DEBATE,
                examStress = 45,
                pendingExpulsionHearing = true,
                onProbation = true,
                detentionCountThisYear = 2
            )
        )
        val cleaned = eduEngine.tickSchoolYear(adultOutOfSchool)
        assertTrue(cleaned.education.schoolPeople.isEmpty())
        assertTrue(cleaned.education.pendingExams.isEmpty())
        assertEquals(null, cleaned.education.schoolClub)
        assertEquals(0, cleaned.education.examStress)
        assertFalse(cleaned.education.pendingExpulsionHearing)
        assertFalse(cleaned.education.onProbation)
        assertEquals(0, cleaned.education.detentionCountThisYear)
    }

    @Test
    fun `retired workers cannot sit license exams and dependent children skip living-cost debt stress`() {
        val retiredWorker = TestFixtures.character(
            age = 68,
            stats = Stats(money = 100_000, smarts = 85),
            career = CareerState(isRetired = true),
            education = EducationState(stage = SchoolStage.GRADUATED, universityMajor = UniversityMajor.LAW)
        )
        assertFalse(careerEngine.canSitLicenseExam(retiredWorker, CareerLicense.BAR_EXAM))

        val parent = TestFixtures.person(id = "mom", relation = RelationType.MOTHER, age = 38)
        val childWithParent = TestFixtures.character(
            age = 12,
            countryCode = "US",
            stats = Stats(money = 0, health = 100, happiness = 90),
            family = listOf(parent)
        )
        val afterCol = financeEngine.applyCostOfLiving(childWithParent)
        assertEquals(90, afterCol.stats.happiness)
        assertEquals(100, afterCol.stats.health)
        assertEquals(0, financeEngine.computeAnnualCashFlow(childWithParent).livingCost)
    }

    @Test
    fun `adult night school GED and trade certificates unlock certified trade jobs`() {
        val dropout = TestFixtures.character(
            age = 22,
            countryCode = "US",
            stats = Stats(money = 25_000, smarts = 72),
            education = EducationState(stage = SchoolStage.NONE, droppedOutFrom = SchoolStage.SECONDARY)
        )
        assertTrue(eduEngine.canEarnAdultSecondaryDiploma(dropout))

        val gedOutcome = eduEngine.earnAdultSecondaryDiploma(dropout)
        assertTrue(gedOutcome is AdultEducationResult.Success)
        val withGed = (gedOutcome as AdultEducationResult.Success).character
        assertEquals(null, withGed.education.droppedOutFrom)
        assertEquals("B", withGed.education.kcseGrade)
        assertTrue(withGed.education.nightSchoolAttendedThisYear)
        assertTrue(withGed.stats.money < dropout.stats.money)

        // Second program in same year is blocked until next year
        assertEquals(
            AdultEducationResult.AlreadyAttendedThisYear,
            eduEngine.earnTradeCertificate(withGed, TradeCertificate.ELECTRICAL_SYSTEMS)
        )

        val nextYear = eduEngine.tickSchoolYear(withGed.copy(age = 23))
        assertFalse(nextYear.education.nightSchoolAttendedThisYear)

        val tradeJob = JobPool.findById("industrial_electrical_lead")!!
        assertFalse(careerEngine.isJobEligible(nextYear, tradeJob))

        val certOutcome = eduEngine.earnTradeCertificate(nextYear, TradeCertificate.ELECTRICAL_SYSTEMS)
        assertTrue(certOutcome is AdultEducationResult.Success)
        val certified = (certOutcome as AdultEducationResult.Success).character
        assertTrue(TradeCertificate.ELECTRICAL_SYSTEMS in certified.education.tradeCertificates)
        assertTrue(careerEngine.isJobEligible(certified, tradeJob))
    }

    @Test
    fun `revolving credit draw compounds interest and bankruptcy clears unsecured debt`() {
        val adult = TestFixtures.character(
            age = 27,
            countryCode = "US",
            stats = Stats(money = 5_000, happiness = 80),
            finance = PersonalFinanceState(creditScore = 700, mobileOverdraftUsed = 1_500),
            assets = listOf(
                Asset("car_1", type = AssetType.CAR, name = "Compact Sedan", purchasePrice = 20_000, currentValue = 20_000, monthlyUpkeep = 200),
                Asset("house_1", type = AssetType.HOUSE, name = "Family Duplex", purchasePrice = 250_000, currentValue = 250_000, monthlyUpkeep = 600)
            )
        )
        val limit = financeEngine.calculateCreditLimit(adult)
        assertTrue(limit >= 10_000)

        val overLimit = financeEngine.drawCreditLine(adult, limit + 5_000)
        assertEquals(FinanceEngine.CreditActionResult.LimitExceeded, overLimit)

        val drawnResult = financeEngine.drawCreditLine(adult, 4_000)
        assertTrue(drawnResult is FinanceEngine.CreditActionResult.Success)
        val drawn = (drawnResult as FinanceEngine.CreditActionResult.Success).character
        assertEquals(9_000, drawn.stats.money)
        assertEquals(4_000, drawn.finance.creditLineBalance)

        val ticked = financeEngine.tickCreditScoreAndCashFlow(drawn)
        assertTrue(ticked.finance.totalCreditInterestPaid > 0)

        val repaidResult = financeEngine.repayCreditLine(ticked, 1_000)
        assertTrue(repaidResult is FinanceEngine.CreditActionResult.Success)
        val repaid = (repaidResult as FinanceEngine.CreditActionResult.Success).character
        assertTrue(repaid.finance.creditLineBalance < ticked.finance.creditLineBalance)

        assertTrue(financeEngine.canDeclareBankruptcy(repaid))
        val bankruptedResult = financeEngine.declareBankruptcy(repaid)
        assertTrue(bankruptedResult is FinanceEngine.CreditActionResult.Success)
        val bankrupted = (bankruptedResult as FinanceEngine.CreditActionResult.Success).character
        assertEquals(0, bankrupted.finance.creditLineBalance)
        assertEquals(0, bankrupted.finance.mobileOverdraftUsed)
        assertEquals(340, bankrupted.finance.creditScore)
        assertEquals(0, bankrupted.finance.yearsSinceBankruptcy)
        assertTrue(bankrupted.assets.none { it.type == AssetType.CAR })
        assertTrue(bankrupted.assets.any { it.type == AssetType.HOUSE })
    }

    @Test
    fun `courtroom bail boosts acquittal odds and plea bargain caps sentence`() {
        val accused = TestFixtures.character(
            age = 28,
            countryCode = "US",
            stats = Stats(money = 60_000, smarts = 90),
            criminalRecord = CriminalRecord(
                awaitingTrial = true,
                pendingCrimeType = CrimeType.FRAUD.name,
                timesArrested = 1,
                totalSentenceYears = 8,
                yearsRemaining = 8,
                heatLevel = 30
            )
        )
        assertTrue(crimeEngine.canPostBail(accused))
        val highHeatAccused = accused.copy(
            criminalRecord = accused.criminalRecord.copy(heatLevel = 95)
        )
        assertFalse(crimeEngine.canPostBail(highHeatAccused))

        val bailOutcome = crimeEngine.postBail(accused)
        assertTrue(bailOutcome is CrimeEngine.BailResult.Success)
        val outOnBail = (bailOutcome as CrimeEngine.BailResult.Success).character
        assertTrue(outOnBail.criminalRecord.bailPosted)
        assertEquals(10, outOnBail.criminalRecord.heatLevel)

        val baseOdds = crimeEngine.calculateAcquittalChance(
            accused,
            LawyerTier.AVERAGE,
            TrialDefenseStrategy.PLEAD_NOT_GUILTY
        )
        val bailOnlyOdds = crimeEngine.calculateAcquittalChance(
            accused.copy(criminalRecord = accused.criminalRecord.copy(bailPosted = true)),
            LawyerTier.AVERAGE,
            TrialDefenseStrategy.PLEAD_NOT_GUILTY
        )
        assertEquals(0.08f, bailOnlyOdds - baseOdds, 0.01f)

        val postBailOdds = crimeEngine.calculateAcquittalChance(
            outOnBail,
            LawyerTier.AVERAGE,
            TrialDefenseStrategy.PLEAD_NOT_GUILTY
        )
        assertTrue(postBailOdds > bailOnlyOdds)

        val challengeOdds = crimeEngine.calculateAcquittalChance(
            outOnBail,
            LawyerTier.AVERAGE,
            TrialDefenseStrategy.CHALLENGE_EVIDENCE
        )
        assertTrue(challengeOdds > postBailOdds)

        val pleaTrial = crimeEngine.goToTrial(
            character = accused,
            lawyerTier = LawyerTier.EXPENSIVE,
            netWorth = 60_000,
            strategy = TrialDefenseStrategy.PLEA_BARGAIN
        )
        assertTrue(pleaTrial is TrialResult.Acquitted || pleaTrial is TrialResult.Sentenced)
        if (pleaTrial is TrialResult.Sentenced) {
            val maxSentence = crimeEngine.maxSentenceYears(CrimeType.FRAUD, accused.criminalRecord.timesArrested)
            assertTrue(pleaTrial.sentenceYears <= maxSentence / 2 + 1)
        }
    }

    @Test
    fun `excluding adult heir in custom will cuts bond and records grudge milestone`() {
        val spouse = TestFixtures.person(
            id = "spouse_1",
            name = "Amina",
            relation = RelationType.SPOUSE,
            age = 36,
            relationshipLevel = 80
        ).copy(isMarried = true)
        val adultSon = TestFixtures.person(
            id = "child_1",
            name = "Leo",
            relation = RelationType.CHILD,
            age = 22,
            relationshipLevel = 75
        )
        val wealthyParent = TestFixtures.character(
            age = 55,
            countryCode = "US",
            stats = Stats(money = 250_000),
            family = listOf(spouse, adultSon)
        )

        val updated = gameEngine.updateWill(
            wealthyParent,
            mapOf("spouse_1" to 100, "child_1" to 0)
        )
        val updatedSpouse = updated.family.first { it.id == "spouse_1" }
        val updatedSon = updated.family.first { it.id == "child_1" }
        assertEquals(80, updatedSpouse.relationshipLevel)
        assertEquals(63, updatedSon.relationshipLevel)
        assertTrue(updatedSon.milestones.any { it.kind == MilestoneKind.GRUDGE.name })
    }
}
