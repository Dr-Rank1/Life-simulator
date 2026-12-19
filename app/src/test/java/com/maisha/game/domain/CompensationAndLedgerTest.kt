package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.BenefitsPackage
import com.maisha.game.data.model.BonusStyle
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CompanyCulture
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.EmployerSizeBand
import com.maisha.game.data.model.EquityGrant
import com.maisha.game.data.model.HealthCoverTier
import com.maisha.game.data.model.PayEquityEventType
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SalaryBandPosition
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.career.CompensationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompensationAndLedgerTest {

    private val financeEngine = FinanceEngine()

    private val countries15PlusNeutral = listOf(
        "KE", "NG", "ZA", "EG", "US", "CA", "GB", "FR", "DE", "IN", "JP", "PH", "ID", "BR", "MX", "XX"
    )

    @Test
    fun ledgerLines_reconcileExactToNetCashFlowAcrossAll15CountriesAndNeutralXX() {
        val thirteenthCountries = setOf("FR", "DE", "JP", "PH", "ID", "BR", "MX")

        for (code in countries15PlusNeutral) {
            val baseSalary = EconomyScaler.scaleAmount(850_000, code)
            val emp = EmployerProfile(
                id = "emp_$code",
                name = "Regional Enterprise",
                industryId = "finance",
                sizeBand = EmployerSizeBand.LARGE,
                countryCode = code,
                financialHealth = 78,
                culture = CompanyCulture(pay = 75, stability = 75, growth = 70),
                benefits = BenefitsPackage(
                    healthCover = HealthCoverTier.STANDARD,
                    pensionMatchPct = 6,
                    housingAllowanceKenya = 60_000,
                    transportAllowanceKenya = 30_000,
                    mealAllowanceKenya = 20_000,
                    bonusStyle = BonusStyle.PERFORMANCE_TIED
                )
            )
            val character = TestFixtures.character(
                age = 33,
                countryCode = code,
                stats = Stats(money = EconomyScaler.scaleAmount(200_000, code), smarts = 78),
                assets = listOf(
                    TestFixtures.asset(
                        id = "h1",
                        type = AssetType.HOUSE,
                        purchasePrice = EconomyScaler.scaleAmount(1_200_000, code),
                        currentValue = EconomyScaler.scaleAmount(1_300_000, code),
                        monthlyUpkeep = EconomyScaler.scaleAmount(2_000, code),
                        isRentedOut = true,
                        tenantHappiness = 80
                    )
                ),
                family = listOf(Person(id = "c1", name = "Child", age = 6, relation = RelationType.CHILD, alive = true)),
                career = CareerState(
                    currentJob = TestFixtures.job(id = "accountant", title = "Accountant", baseSalary = baseSalary, level = 3),
                    currentEmployerId = emp.id,
                    companyName = emp.name,
                    employersById = mapOf(emp.id to emp),
                    industryId = "finance",
                    competencies = CompetencyType.entries.associateWith { 68 },
                    competenciesSeeded = true
                ),
                finance = PersonalFinanceState(creditScore = 710)
            )

            val cf = financeEngine.computeAnnualCashFlow(character)

            val sumIncomeLines = cf.salaryIncome + cf.bonusIncome + cf.commissionIncome +
                cf.overtimeIncome + cf.allowanceIncome + cf.thirteenthMonthIncome +
                cf.partTimeIncome + cf.sideHustleIncome + cf.rentalIncome +
                cf.investmentDividends + cf.pensionIncome + cf.businessProfits +
                cf.socialMediaIncome + cf.otherIncome
            val sumDeductionLines = cf.incomeTax + cf.pensionEmployeeContribution +
                cf.livingCost + cf.mortgagePayments + cf.studentLoanPayment +
                cf.creditLinePayment + cf.assetUpkeep + cf.childSupport +
                cf.petUpkeep + cf.otherExpenses

            assertEquals("$code income lines must sum to grossIncome", sumIncomeLines, cf.grossIncome)
            assertEquals("$code deduction lines must sum to totalDeductions", sumDeductionLines, cf.totalDeductions)
            assertEquals("$code gross - deductions must equal netCashFlow", cf.grossIncome - cf.totalDeductions, cf.netCashFlow)

            assertTrue("$code should include bonus > 0", cf.bonusIncome > 0)
            assertTrue("$code should include allowances > 0", cf.allowanceIncome > 0)
            assertTrue("$code should track employer match + insurance", cf.employerPensionMatch > 0 && cf.employerInsuranceValue > 0)
            if (code in thirteenthCountries) {
                assertTrue("$code customary 13th month should be positive", cf.thirteenthMonthIncome > 0)
            } else {
                assertEquals("$code non-13th country should have 0 13th-month income", 0, cf.thirteenthMonthIncome)
            }
        }
    }

    @Test
    fun equityGrant_cliffVestingIpoCashOutAndBankruptcyWorthless_behaveCorrectly() {
        val healthyTech = EmployerProfile(
            id = "emp_tech_ipo",
            name = "Aozora Cloud",
            industryId = "technology",
            sizeBand = EmployerSizeBand.LARGE,
            countryCode = "US",
            financialHealth = 84,
            culture = CompanyCulture(growth = 85),
            benefits = BenefitsPackage(bonusStyle = BonusStyle.EQUITY_HEAVY)
        )
        val grant = EquityGrant(
            id = "eq_1",
            employerId = healthyTech.id,
            employerName = healthyTech.name,
            industryId = "technology",
            totalUnits = 400,
            grantYear = 2026,
            cliffYears = 2,
            vestingYears = 4,
            yearsServed = 0,
            strikeValuePerUnitKenya = 15_000,
            currentUnitValueCash = 1_000
        )
        var ch = TestFixtures.character(
            age = 27,
            countryCode = "US",
            stats = Stats(money = 10_000),
            career = CareerState(
                currentJob = TestFixtures.job(id = "software_developer", baseSalary = 120_000, level = 3),
                currentEmployerId = healthyTech.id,
                companyName = healthyTech.name,
                employersById = mapOf(healthyTech.id to healthyTech),
                equityGrants = listOf(grant)
            )
        )

        // Year 1 (before 2-year cliff): 0 units vested
        ch = CompensationEngine.tickCompensationAndEquityYear(ch)
        assertEquals(0, ch.career.equityGrants.first().vestedUnits)
        assertEquals(0, ch.career.equityGrants.first().availableCashOutValue)

        // Year 2 (cliff reached!): 50% (200 units) vested
        ch = CompensationEngine.tickCompensationAndEquityYear(ch)
        assertEquals(200, ch.career.equityGrants.first().vestedUnits)
        assertTrue(ch.career.equityGrants.first().availableCashOutValue > 0)

        // IPO boosts per-unit valuation sharply
        val preIpoValue = ch.career.equityGrants.first().currentUnitValueCash
        val ipoEmp = healthyTech.copy(ipoCompleted = true)
        ch = ch.copy(career = ch.career.copy(employersById = mapOf(ipoEmp.id to ipoEmp)))
        ch = CompensationEngine.tickCompensationAndEquityYear(ch) // year 3 -> 300 vested at IPO multiplier
        val ipoUnitVal = ch.career.equityGrants.first().currentUnitValueCash
        assertEquals(300, ch.career.equityGrants.first().vestedUnits)
        assertTrue("IPO ($ipoUnitVal) should lift share unit value above pre-IPO ($preIpoValue)", ipoUnitVal > preIpoValue)

        // Cash out vested shares
        val cashBefore = ch.stats.money
        val (afterCashout, payout) = CompensationEngine.cashOutEquityGrant(ch, grant.id)
        assertTrue(payout > 0)
        assertEquals(cashBefore + payout, afterCashout.stats.money)
        assertEquals(0, afterCashout.career.equityGrants.first().availableToCashOutUnits)

        // Bankruptcy wipes out uncashed grant value cleanly
        val bankruptEmp = healthyTech.copy(isBankrupt = true, financialHealth = 0)
        val deadChar = ch.copy(career = ch.career.copy(employersById = mapOf(bankruptEmp.id to bankruptEmp)))
        val tickedDead = CompensationEngine.tickCompensationAndEquityYear(deadChar)
        assertTrue(tickedDead.career.equityGrants.first().worthless)
        assertEquals(0, tickedDead.career.equityGrants.first().availableCashOutValue)
    }

    @Test
    fun salaryBandPlacementAndPayEquityEvents_workRespectively() {
        val baseChar = TestFixtures.character(age = 34, countryCode = "US")
        val lowBand = CompensationEngine.computeSalaryBand(
            job = TestFixtures.job(id = "software_developer", baseSalary = 45_000, level = 3),
            character = baseChar
        )
        val highBand = CompensationEngine.computeSalaryBand(
            job = TestFixtures.job(id = "software_developer", baseSalary = lowBand.maxSalary + 25_000, level = 3),
            character = baseChar
        )
        assertEquals(SalaryBandPosition.NEW_HIRE, lowBand.tier)
        assertEquals(SalaryBandPosition.TOP_OF_BAND, highBand.tier)

        PayEquityEventType.entries.forEach { evtType ->
            val evt = CompensationEngine.buildPayEquityEvent(baseChar, evtType, GameRandom.seeded(5L))
            assertTrue(evt.choices.size >= 3)
            assertTrue(evt.text.isNotBlank())
        }
    }
}
