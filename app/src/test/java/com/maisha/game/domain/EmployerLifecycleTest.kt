package com.maisha.game.domain

import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.model.BenefitsPackage
import com.maisha.game.data.model.BonusStyle
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CompanyCulture
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.CorporateEventType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.EmployerSizeBand
import com.maisha.game.data.model.RemotePolicy
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldModifiers
import com.maisha.game.data.model.WorldState
import com.maisha.game.domain.career.EmployerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmployerLifecycleTest {

    private val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

    private val allCountries = listOf(
        "KE", "NG", "ZA", "EG", "US", "CA", "GB", "FR", "DE", "IN", "JP", "PH", "ID", "BR", "MX", "XX"
    )

    @Test
    fun generatedAndPooledEmployerNames_neverMatchRealCompanyBlocklist() {
        val industries = DefaultCareerGraphCatalog.allIndustries().map { it.id }
        val rng = GameRandom.seeded(2026L)
        val generatedNames = mutableListOf<String>()

        for (country in allCountries) {
            repeat(35) { idx ->
                val ind = industries[idx % industries.size]
                val emp = EmployerEngine.generateEmployer(
                    countryCode = country,
                    industryId = ind,
                    rng = rng,
                    allowSharedPool = (idx % 3 == 0)
                )
                generatedNames += emp.name
                assertFalse(
                    "Generated employer '${emp.name}' in $country matched real-company blocklist!",
                    EmployerEngine.containsBlockedRealCompanyName(emp.name)
                )
            }
        }
        assertTrue(generatedNames.size >= 500)
        // Verify blocklist itself catches real examples
        assertTrue(EmployerEngine.containsBlockedRealCompanyName("Safaricom PLC"))
        assertTrue(EmployerEngine.containsBlockedRealCompanyName("Microsoft Corp."))
    }

    @Test
    fun employerCulture_measurablyChanges30YearSimulationOutcomes() {
        fun simulate30Years(culture: CompanyCulture, remotePolicy: RemotePolicy, rngSeed: Long): Triple<Int, Int, Int> {
            val employer = EmployerProfile(
                id = "sim_emp",
                name = "Test Firm",
                industryId = "technology",
                worldSector = WorldJobSector.TECH,
                sizeBand = EmployerSizeBand.LARGE,
                countryCode = "US",
                city = "Seattle",
                ageYears = 15,
                reputation = 75,
                financialHealth = 82,
                culture = culture,
                benefits = BenefitsPackage(
                    remotePolicy = remotePolicy,
                    trainingBudgetKenya = if (culture.growth >= 70) 80_000 else 8_000,
                    bonusStyle = if (culture.growth >= 70) BonusStyle.EQUITY_HEAVY else BonusStyle.NONE
                )
            )
            val baseJob = TestFixtures.job(id = "software_developer", baseSalary = 100_000, level = 2)
            val scaledSalary = (baseJob.baseSalary * EmployerEngine.salaryMultiplier(employer)).toInt()
            var ch = TestFixtures.character(
                age = 24,
                countryCode = "US",
                stats = Stats(smarts = 78, health = 88, happiness = 82, money = 5_000),
                career = CareerState(
                    currentJob = baseJob.copy(baseSalary = scaledSalary),
                    companyName = employer.name,
                    currentEmployerId = employer.id,
                    employersById = mapOf(employer.id to employer),
                    industryId = "technology",
                    pathId = "tech_software",
                    roleId = "tech_software_l2",
                    competencies = CompetencyType.entries.associateWith { 40 },
                    competenciesSeeded = true,
                    stress = 20f
                )
            )
            val rng = GameRandom.seeded(rngSeed)
            var burnoutYears = 0
            repeat(30) {
                ch = ch.copy(career = ch.career.copy(stress = ch.career.stress.coerceAtMost(98f)))
                ch = careerEngine.workYear(ch, WorkEffort.GRIND, rng)
                ch = careerEngine.tickCareerTrackYear(ch)
                if (ch.career.stress >= 80f) burnoutYears++
                ch = ch.copy(
                    age = ch.age + 1,
                    stats = ch.stats.copy(health = ch.stats.health.coerceAtLeast(65))
                )
            }
            val endTechComp = ch.career.competencies.getValue(CompetencyType.TECHNICAL)
            return Triple(ch.stats.money, burnoutYears, endTechComp)
        }

        val thriving = simulate30Years(
            culture = CompanyCulture(pay = 92, stability = 90, growth = 92, workLife = 92, ethics = 88, prestige = 85),
            remotePolicy = RemotePolicy.REMOTE,
            rngSeed = 42L
        )
        val brutal = simulate30Years(
            culture = CompanyCulture(pay = 20, stability = 45, growth = 18, workLife = 16, ethics = 30, prestige = 35),
            remotePolicy = RemotePolicy.ON_SITE,
            rngSeed = 42L
        )

        assertTrue(
            "High Pay + equity culture should accumulate more cash over 30 yrs (${thriving.first} vs ${brutal.first})",
            thriving.first > brutal.first
        )
        assertTrue(
            "Low Work-Life + On-site should produce more high-stress/burnout years (${brutal.second} vs ${thriving.second})",
            brutal.second > thriving.second
        )
        assertTrue(
            "High Growth culture should raise technical competency faster (${thriving.third} vs ${brutal.third})",
            thriving.third > brutal.third
        )
    }

    @Test
    fun bankruptcyAndAcquisition_workEndToEnd() {
        val failingEmp = EmployerProfile(
            id = "emp_failing",
            name = "Fragile Ventures",
            industryId = "technology",
            sizeBand = EmployerSizeBand.SMALL,
            countryCode = "US",
            city = "Austin",
            financialHealth = 18,
            reputation = 58,
            culture = CompanyCulture(pay = 62, stability = 30, growth = 75, workLife = 50, ethics = 60, prestige = 55)
        )
        val hiredChar = TestFixtures.character(
            age = 30,
            countryCode = "US",
            stats = Stats(money = 10_000, happiness = 75),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", title = "Software Developer", baseSalary = 90_000),
                companyName = failingEmp.name,
                currentEmployerId = failingEmp.id,
                employersById = mapOf(failingEmp.id to failingEmp),
                employerEquityUnits = 4
            )
        )

        // Acquisition flow: upgrades size, sets acquiredByName, cashes out equity units
        val (afterAcq, acqOutcome) = EmployerEngine.applyCorporateEvent(
            character = hiredChar,
            employerId = failingEmp.id,
            eventType = CorporateEventType.ACQUISITION,
            rng = GameRandom.seeded(9L)
        )
        val acqEmp = afterAcq.career.employersById.getValue(failingEmp.id)
        assertNotNull(acqEmp.acquiredByName)
        assertEquals(EmployerSizeBand.MEDIUM, acqEmp.sizeBand)
        assertTrue(acqOutcome.equityWindfallCash > 0)
        assertEquals(0, afterAcq.career.employerEquityUnits)
        assertTrue(afterAcq.career.employerEquityCashoutTotal >= acqOutcome.equityWindfallCash)
        assertTrue(afterAcq.stats.money >= hiredChar.stats.money + acqOutcome.equityWindfallCash)

        // Bankruptcy flow: clears employment, marks employer bankrupt (health=0), pays distressed severance
        val (afterBankrupt, bankruptOutcome) = EmployerEngine.applyCorporateEvent(
            character = hiredChar,
            employerId = failingEmp.id,
            eventType = CorporateEventType.BANKRUPTCY,
            rng = GameRandom.seeded(11L)
        )
        val deadEmp = afterBankrupt.career.employersById.getValue(failingEmp.id)
        assertTrue(deadEmp.isBankrupt)
        assertEquals(0, deadEmp.financialHealth)
        assertTrue(deadEmp.hiringFrozen)
        assertTrue(bankruptOutcome.playerLaidOff)
        assertNull(afterBankrupt.career.currentJob)
        assertNull(afterBankrupt.career.currentEmployerId)
        assertTrue(bankruptOutcome.severanceCash > 0)
        assertEquals(hiredChar.stats.money + bankruptOutcome.severanceCash, afterBankrupt.stats.money)
    }

    @Test
    fun economicCyclesAndWorldModifiers_controlFinancialHealthAndHiringFreezes() {
        val techEmp = EmployerProfile(
            id = "emp_cycle",
            name = "Halcyon Circuit Labs",
            industryId = "technology",
            worldSector = WorldJobSector.TECH,
            sizeBand = EmployerSizeBand.MEDIUM,
            countryCode = "US",
            financialHealth = 48,
            culture = CompanyCulture(stability = 40)
        )
        val recessionChar = TestFixtures.character(
            age = 29,
            economicState = EconomicState(climate = EconomicClimate.RECESSION),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", baseSalary = 85_000),
                currentEmployerId = techEmp.id,
                companyName = techEmp.name,
                employersById = mapOf(techEmp.id to techEmp)
            )
        ).copy(
            worldState = WorldState(
                enabled = true,
                modifiers = WorldModifiers(sectorJobBias = mapOf(WorldJobSector.TECH to -0.35f))
            )
        )
        val boomChar = recessionChar.copy(
            economicState = EconomicState(climate = EconomicClimate.BOOM),
            worldState = WorldState(
                enabled = true,
                modifiers = WorldModifiers(sectorJobBias = mapOf(WorldJobSector.TECH to 0.35f))
            )
        )

        var recState = recessionChar
        var boomState = boomChar
        repeat(3) {
            recState = EmployerEngine.tickEmployersYear(recState, GameRandom.seeded(5L + it)).first
            boomState = EmployerEngine.tickEmployersYear(boomState, GameRandom.seeded(5L + it)).first
        }

        val recHealth = recState.career.employersById.getValue(techEmp.id).financialHealth
        val boomHealth = boomState.career.employersById.getValue(techEmp.id).financialHealth
        assertTrue("Boom ($boomHealth) should leave employer much healthier than Recession ($recHealth)", boomHealth > recHealth + 20)
        assertTrue("Distressed firm in recession should freeze hiring", recState.career.employersById.getValue(techEmp.id).hiringFrozen)
    }

    @Test
    fun countryBenefitsAndPreP45Fixtures_workCleanly() {
        val deBenefits = EmployerEngine.buildBenefitsPackage("DE", "technology", EmployerSizeBand.MEDIUM, CompanyCulture())
        val usBenefits = EmployerEngine.buildBenefitsPackage("US", "technology", EmployerSizeBand.MEDIUM, CompanyCulture())
        assertTrue("Germany statutory paid leave (${deBenefits.paidLeaveDays}) should exceed US (${usBenefits.paidLeaveDays})", deBenefits.paidLeaveDays > usBenefits.paidLeaveDays)
        assertTrue("Germany parental leave (${deBenefits.parentalLeaveWeeks}) should exceed US (${usBenefits.parentalLeaveWeeks})", deBenefits.parentalLeaveWeeks > usBenefits.parentalLeaveWeeks)

        val candidates = listOf(
            File("src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json"),
            File("app/src/test/resources/fixtures/pre_p45_saves/doctor_l3_ke.json")
        )
        val fixture = candidates.first { it.exists() }
        val result = MaishaSaveCodec.decode(fixture.readText()) as MaishaSaveDecodeResult.Success
        val migrated = result.document.character
        assertNotNull(migrated.career.currentEmployerId)
        assertTrue(migrated.career.employersById.containsKey(migrated.career.currentEmployerId))
    }
}
