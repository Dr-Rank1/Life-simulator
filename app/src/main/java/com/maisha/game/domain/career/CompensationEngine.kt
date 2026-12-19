package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.BonusStyle
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.EmployerSizeBand
import com.maisha.game.data.model.EquityGrant
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.HealthCoverTier
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.PayEquityEventType
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.SalaryBand
import com.maisha.game.data.model.SalaryBandPosition
import com.maisha.game.data.model.TaxPolicyType
import com.maisha.game.data.model.TotalCompensationBreakdown
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine owning Prompt 50:
 * - Total Compensation modeling (base, bonus, commission, overtime, equity cliff/vesting,
 *   country allowances, 13th-month pay, pension contributions, insurance value)
 * - Role-level salary bands & pay-position tracking
 * - Integration with [FinanceEngine] country income taxes & pension deductions
 * - Equity grant cliff, multi-year vesting, valuation tied to employer health / IPO / bankruptcy, cash-out choice
 * - Respectful Pay Transparency & Pay Equity events
 */
object CompensationEngine {

    /** Computes salary band bounds for [job] / [role] in [countryCode]. */
    fun computeSalaryBand(
        job: Job,
        character: Character,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): SalaryBand {
        val role = character.career.roleId?.let(catalog::roleById)
        val roleMid = if (role != null) {
            catalog.resolveRoleSalary(role, character.countryCode)
        } else {
            EconomyScaler.scaleAmount(360_000 + job.level * 120_000, character.countryCode)
        }
        val mid = maxOf(roleMid, 1_000)
        val min = (mid * 0.82f).roundToInt().coerceAtLeast(500)
        val max = (mid * 1.24f).roundToInt().coerceAtLeast(min + 500)
        val span = (max - min).coerceAtLeast(1)
        val pct = (((job.baseSalary - min).toFloat() / span) * 100f).roundToInt().coerceIn(0, 100)
        val tier = when {
            pct <= 15 -> SalaryBandPosition.NEW_HIRE
            pct <= 39 -> SalaryBandPosition.LOWER_MID
            pct <= 64 -> SalaryBandPosition.MIDPOINT
            pct <= 84 -> SalaryBandPosition.UPPER_MID
            else -> SalaryBandPosition.TOP_OF_BAND
        }
        return SalaryBand(
            roleLevel = role?.level ?: job.level,
            minSalary = min,
            midSalary = mid,
            maxSalary = max,
            positionPct = pct,
            tier = tier
        )
    }

    /** Full annualized [TotalCompensationBreakdown] reconciled with [FinanceEngine] taxes. */
    fun computeTotalCompensation(
        character: Character,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): TotalCompensationBreakdown {
        val job = character.career.currentJob
        if (job == null || character.career.isRetired) return TotalCompensationBreakdown()

        val employer = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val base = job.baseSalary.coerceAtLeast(0)
        val band = computeSalaryBand(job, character, catalog)
        val ind = character.career.industryId ?: "technology"
        val profile = CountryCatalog.financeProfileFor(character.countryCode)

        val bonus = if (employer == null) 0 else {
            val ratingMult = when (character.career.lastPerformanceReview?.rating) {
                PerformanceRating.EXCEEDS -> 1.45f
                PerformanceRating.MEETS -> 1.0f
                PerformanceRating.NEEDS_IMPROVEMENT -> 0.45f
                PerformanceRating.UNACCEPTABLE -> 0f
                null -> 1.0f
            }
            val pct = when (employer.benefits.bonusStyle) {
                BonusStyle.NONE -> 0.0f
                BonusStyle.FLAT_ANNUAL -> 0.04f
                BonusStyle.PERFORMANCE_TIED -> 0.10f
                BonusStyle.PROFIT_SHARE -> if (employer.financialHealth >= 55) 0.08f else 0.02f
                BonusStyle.EQUITY_HEAVY -> 0.05f
            }
            (base * pct * ratingMult).roundToInt().coerceAtLeast(0)
        }

        val commission = if (character.career.yearlyCommissionEarned > 0) {
            character.career.yearlyCommissionEarned
        } else if (employer != null && ind in setOf("retail_commerce", "finance", "hospitality_tourism")) {
            val salesSkill = (character.career.competencies[CompetencyType.SALES] ?: 40) / 100f
            val marketMult = character.career.marketState.byIndustry[ind]?.wageIndex ?: 1.0f
            (base * 0.10f * salesSkill * marketMult).roundToInt().coerceAtLeast(0)
        } else 0

        val overtime = if (character.career.yearlyOvertimeEarned > 0) {
            character.career.yearlyOvertimeEarned
        } else if (employer != null && job.level <= 4 &&
            (character.career.plannedWorkEffort == WorkEffort.GRIND || character.career.yearPlan.coreDuties >= 5)
        ) {
            (base * 0.06f).roundToInt().coerceAtLeast(0)
        } else 0

        val housing = if (employer == null) 0 else EconomyScaler.scaleAmount(employer.benefits.housingAllowanceKenya, character.countryCode)
        val transport = if (employer == null) 0 else EconomyScaler.scaleAmount(employer.benefits.transportAllowanceKenya, character.countryCode)
        val meal = if (employer == null) 0 else EconomyScaler.scaleAmount(employer.benefits.mealAllowanceKenya, character.countryCode)

        val customary13th = profile.customary13thMonthPay && employer != null
        val thirteenthMonth = if (customary13th) (base / 12f).roundToInt() else 0

        val activeEmployerGrants = character.career.equityGrants.filter {
            it.employerId == employer?.id && !it.worthless && it.vestedUnits > 0
        }
        val vestedEquityValue = activeEmployerGrants.sumOf { it.availableCashOutValue }

        val matchPct = employer?.benefits?.pensionMatchPct ?: 0
        val employerPensionMatch = if (employer == null) 0 else (base * matchPct / 100f).roundToInt()
        val empPensionDeductPct = if (employer == null || matchPct == 0) 0 else minOf(5, matchPct)
        val employeePensionContribution = if (employer == null) 0 else (base * empPensionDeductPct / 100f).roundToInt()

        val rawInsuranceKenya = when (employer?.benefits?.healthCover) {
            HealthCoverTier.NONE, null -> 0
            HealthCoverTier.BASIC -> 12_000
            HealthCoverTier.STANDARD -> 26_000
            HealthCoverTier.COMPREHENSIVE -> 48_000
        }
        val insuranceValue = if (employer == null) 0 else EconomyScaler.scaleAmount(rawInsuranceKenya, character.countryCode)

        val grossCash = base + bonus + commission + overtime + housing + transport + meal + thirteenthMonth
        val taxableCash = (base + bonus + commission + overtime + thirteenthMonth -
            if (profile.primaryInstrument.isRetirementTaxAdvantaged) employeePensionContribution else 0
            ).coerceAtLeast(0)

        val rawTax = FinanceEngine.calculateIncomeTax(taxableCash, character.countryCode)
        val incomeTax = when (character.politics.activeTaxPolicy) {
            TaxPolicyType.TAX_CUTS -> (rawTax * 0.85f).roundToInt()
            TaxPolicyType.WEALTH_TAX -> rawTax
            null -> rawTax
        }

        val netTakeHome = (grossCash - incomeTax - employeePensionContribution).coerceAtLeast(0)
        val totalPackage = grossCash + vestedEquityValue + employerPensionMatch + insuranceValue

        return TotalCompensationBreakdown(
            baseSalary = base,
            annualBonus = bonus,
            commission = commission,
            overtime = overtime,
            housingAllowance = housing,
            transportAllowance = transport,
            mealAllowance = meal,
            thirteenthMonthPay = thirteenthMonth,
            vestedEquityValue = vestedEquityValue,
            employerPensionMatch = employerPensionMatch,
            insuranceValue = insuranceValue,
            grossCashCompensation = grossCash,
            totalPackageValue = totalPackage,
            incomeTax = incomeTax,
            employeePensionContribution = employeePensionContribution,
            netTakeHome = netTakeHome,
            customary13thMonthApplied = customary13th,
            band = band
        )
    }

    /** Creates an [EquityGrant] with cliff (1 yr) & 4-yr vesting for eligible employers/industries. */
    fun maybeIssueGrantOnHireOrPromotion(
        character: Character,
        employer: EmployerProfile?,
        roleLevel: Int,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        if (employer == null) return character
        val eligible = employer.benefits.bonusStyle == BonusStyle.EQUITY_HEAVY ||
            (employer.sizeBand in setOf(EmployerSizeBand.SMALL, EmployerSizeBand.MEDIUM, EmployerSizeBand.LARGE) &&
                employer.industryId in setOf("technology", "finance", "healthcare", "science_biotech") &&
                employer.culture.growth >= 62)
        if (!eligible) return character

        // Avoid duplicate unvested grant for exact same employer in the same year
        val currentYear = character.birthYear + character.age
        if (character.career.equityGrants.any { it.employerId == employer.id && it.grantYear == currentYear }) {
            return character
        }

        val totalUnits = (100 * maxOf(1, roleLevel)).coerceIn(100, 1_000)
        val strikeKenya = when {
            employer.financialHealth >= 75 -> 16_000
            employer.financialHealth >= 50 -> 11_000
            else -> 6_500
        }
        val unitValue = valuePerUnitCash(strikeKenya, employer, character.countryCode)
        val grant = EquityGrant(
            id = "eq_${employer.id}_$currentYear",
            employerId = employer.id,
            employerName = employer.name,
            industryId = employer.industryId,
            totalUnits = totalUnits,
            grantYear = currentYear,
            cliffYears = 1,
            vestingYears = 4,
            yearsServed = 0,
            vestedUnits = 0,
            strikeValuePerUnitKenya = strikeKenya,
            currentUnitValueCash = unitValue
        )
        return character.copy(
            career = character.career.copy(equityGrants = character.career.equityGrants + grant)
        )
    }

    /**
     * Advances equity vesting schedules by 1 working year, re-values grants from employer
     * financial health / IPO / acquisition / bankruptcy, accrues pension pool, and snapshots
     * [CareerState.lastCompensation].
     */
    fun tickCompensationAndEquityYear(
        character: Character,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val currentEmpId = character.career.currentEmployerId
        val updatedGrants = character.career.equityGrants.map { grant ->
            val employer = character.career.employersById[grant.employerId]
            val bankrupt = employer?.isBankrupt == true
            if (bankrupt) {
                grant.copy(worthless = true, currentUnitValueCash = 0)
            } else {
                val stillHere = grant.employerId == currentEmpId && character.career.currentJob != null && !grant.forfeitUnvested
                val nextYears = if (stillHere) grant.yearsServed + 1 else grant.yearsServed
                val nextVested = if (!stillHere) {
                    grant.vestedUnits
                } else if (nextYears < grant.cliffYears) {
                    0
                } else {
                    ((grant.totalUnits.toFloat() * minOf(nextYears, grant.vestingYears)) / grant.vestingYears)
                        .roundToInt()
                        .coerceIn(0, grant.totalUnits)
                }
                val unitCash = if (employer != null) {
                    valuePerUnitCash(grant.strikeValuePerUnitKenya, employer, character.countryCode)
                } else {
                    grant.currentUnitValueCash
                }
                grant.copy(
                    yearsServed = nextYears,
                    vestedUnits = maxOf(grant.vestedUnits, nextVested),
                    currentUnitValueCash = unitCash
                )
            }
        }

        val withGrants = character.copy(
            career = character.career.copy(equityGrants = updatedGrants)
        )
        val breakdown = computeTotalCompensation(withGrants, catalog)
        val pensionAdd = breakdown.employeePensionContribution + breakdown.employerPensionMatch
        val profile = CountryCatalog.financeProfileFor(withGrants.countryCode)
        val poolReturnRate = if (profile.primaryInstrument.isRetirementTaxAdvantaged) 0.055 else 0.042
        val compoundedPool = if (withGrants.career.accumulatedPensionPool > 0) {
            (withGrants.career.accumulatedPensionPool * (1.0 + poolReturnRate)).roundToInt()
        } else 0

        return withGrants.copy(
            career = withGrants.career.copy(
                lastCompensation = breakdown,
                accumulatedPensionPool = compoundedPool + pensionAdd,
                yearlyOvertimeEarned = 0,
                yearlyCommissionEarned = 0
            )
        )
    }

    /** Marks unvested equity tranches forfeited upon separation while preserving vested units unless bankrupt. */
    fun freezeUnvestedEquityOnSeparation(character: Character, employerId: String?): Character {
        if (employerId == null) return character
        val nextGrants = character.career.equityGrants.map { grant ->
            if (grant.employerId == employerId && !grant.forfeitUnvested) {
                grant.copy(forfeitUnvested = true, totalUnits = grant.vestedUnits)
            } else {
                grant
            }
        }
        return character.copy(career = character.career.copy(equityGrants = nextGrants))
    }

    /** Cashes out vested, uncashed units in [grantId] for liquid cash. */
    fun cashOutEquityGrant(character: Character, grantId: String): Pair<Character, Int> {
        val grant = character.career.equityGrants.firstOrNull { it.id == grantId } ?: return character to 0
        val value = grant.availableCashOutValue
        if (value <= 0 || grant.worthless) return character to 0
        val updatedGrants = character.career.equityGrants.map {
            if (it.id == grant.id) it.copy(cashedOutUnits = it.vestedUnits) else it
        }
        val msg = "Cashed out ${grant.availableToCashOutUnits} vested shares of ${grant.employerName} for ${formatMoney(value, character.countryCode)}."
        val updated = character.copy(
            stats = character.stats.copy(money = character.stats.money + value),
            career = character.career.copy(
                equityGrants = updatedGrants,
                employerEquityCashoutTotal = character.career.employerEquityCashoutTotal + value
            ),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return updated to value
    }

    /**
     * Respectful pay-transparency / gender or age pay-gap workplace dilemma with concrete
     * career choices and consequences.
     */
    fun buildPayEquityEvent(
        character: Character,
        type: PayEquityEventType,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): LifeEvent {
        val job = character.career.currentJob
        val title = job?.title ?: "Team Member"
        val band = job?.let { computeSalaryBand(it, character) }
        val gapRaisePct = when {
            (band?.positionPct ?: 50) < 40 -> 9
            else -> 5
        }
        val bump = ((job?.baseSalary ?: 50_000) * (gapRaisePct / 100f)).roundToInt().coerceAtLeast(100)

        val prompt = when (type) {
            PayEquityEventType.PAY_TRANSPARENCY_AUDIT ->
                "An internal pay band summary circulates at ${character.career.companyName ?: "work"}. Newer hires in $title roles appear to sit higher in the band than your current base."
            PayEquityEventType.GENDER_PAY_DISPARITY ->
                "During an annual compensation cycle, public reporting shows an unadjusted pay gap in peer $title cohorts at ${character.career.companyName ?: "the firm"}."
            PayEquityEventType.AGE_PAY_COMPRESSION ->
                "With decades of context as $title, you notice salary compression against fast-rising cohorts is weighing on your relative pay band placement."
        }

        val winBenchmark = (character.career.competencies[CompetencyType.NEGOTIATION] ?: 45) +
            (character.career.reputation / 3) >= 62 || rng.nextFloat() < 0.55f

        return LifeEvent(
            id = "career_pay_equity_${type.name.lowercase()}_${character.age}",
            minAge = character.age,
            maxAge = character.age,
            text = prompt,
            choices = listOf(
                EventChoice(
                    label = "Request a formal pay-band alignment review",
                    resultText = if (winBenchmark) {
                        "HR reviewed internal bands and approved a +$gapRaisePct% equity adjustment (+${formatMoney(bump, character.countryCode)}/yr)."
                    } else {
                        "Compensation committee acknowledged the gap and scheduled an adjustment for next review cycle."
                    },
                    statEffects = mapOf(
                        "money" to if (winBenchmark) bump else 0,
                        "happiness" to if (winBenchmark) 6 else -2
                    )
                ),
                EventChoice(
                    label = "Push for published salary ranges for the team",
                    resultText = "Leadership published band midpoints next quarter. Peers appreciated your steady advocacy.",
                    statEffects = mapOf("karma" to 4, "happiness" to 3)
                ),
                EventChoice(
                    label = "Benchmark external offers quietly",
                    resultText = "You documented market benchmarks carefully ahead of your next career move.",
                    statEffects = mapOf("smarts" to 2)
                )
            ),
            tags = listOf("career", "compensation", "one_time")
        )
    }

    private fun valuePerUnitCash(
        strikeKenya: Int,
        employer: EmployerProfile,
        countryCode: String
    ): Int {
        if (employer.isBankrupt) return 0
        val healthFactor = (0.4f + employer.financialHealth / 80f).coerceIn(0.4f, 1.8f)
        val eventMult = when {
            employer.ipoCompleted -> 2.6f
            employer.acquiredByName != null -> 1.8f
            else -> 1.0f
        }
        val baseScaled = EconomyScaler.scaleAmount(strikeKenya / 10, countryCode).coerceAtLeast(10)
        return (baseScaled * healthFactor * eventMult).roundToInt().coerceAtLeast(1)
    }
}
