// app/src/main/java/com/maisha/game/domain/BusinessEngine.kt
package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.TaxPolicyType
import com.maisha.game.util.clampRelationshipLevel
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

sealed class BusinessResult {
    data class Success(
        val character: Character,
        val business: Business? = null,
        val message: String? = null,
        val cashDelta: Int = 0
    ) : BusinessResult()
    data class Failed(val reason: BusinessFailure) : BusinessResult()
}

enum class BusinessFailure {
    INELIGIBLE,
    INSUFFICIENT_FUNDS,
    MAX_BUSINESSES,
    NOT_FOUND,
    INVALID_INVESTMENT,
    ACTION_ALREADY_DONE,
    CANNOT_RAISE_CAPITAL,
    CANNOT_PIVOT
}

@Singleton
class BusinessEngine @Inject constructor(
    private val financeEngine: FinanceEngine
) {

    fun startBusiness(
        character: Character,
        name: String,
        industry: BusinessIndustry,
        initialInvestment: Int,
        rng: GameRandom? = null
    ): BusinessResult {
        if (!canStartBusiness(character)) {
            return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        }
        if (character.businesses.size >= MAX_BUSINESSES) {
            return BusinessResult.Failed(BusinessFailure.MAX_BUSINESSES)
        }
        if (initialInvestment < minInvestment(character)) {
            return BusinessResult.Failed(BusinessFailure.INVALID_INVESTMENT)
        }
        if (character.stats.money < initialInvestment) {
            return BusinessResult.Failed(BusinessFailure.INSUFFICIENT_FUNDS)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val smartsFactor = 0.5f + (character.stats.smarts.coerceIn(0, 100) / 100f) * 0.5f
        val industryFactor = industryRevenueFactor(industry)
        val startingRevenue = (initialInvestment * 0.90f * smartsFactor * industryFactor)
            .roundToInt()
            .coerceAtLeast(1_000)
        val startingValuation = (initialInvestment * (0.95f + smartsFactor * 0.4f))
            .roundToInt()
            .coerceAtLeast(initialInvestment)
        val employees = (initialInvestment / employeeCapitalPerHead(character))
            .coerceIn(1, 50)
        val initialBurn = (startingRevenue * 0.75f).roundToInt()

        val business = Business(
            id = activeRng.nextUuid(),
            name = name.trim().ifEmpty { defaultName(industry) },
            industry = industry,
            valuation = startingValuation,
            revenue = startingRevenue,
            employeeCount = employees,
            lastYearProfit = 0,
            stage = CompanyStage.BOOTSTRAP,
            annualBurn = initialBurn,
            equityShare = 100,
            teamMorale = 80,
            productQuality = (50 + (character.stats.smarts / 4)).coerceIn(50, 90),
            actionDoneThisYear = false,
            founderName = character.name,
            founderGeneration = character.generationNumber,
            lineageHistory = listOf(
                "${character.name} (Gen ${character.generationNumber}) founded the enterprise in ${character.currentCalendarYear()}"
            )
        )

        val withCash = financeEngine.applyBusinessInvestment(character, initialInvestment)
        val updated = withCash.copy(
            businesses = withCash.businesses + business,
            eventLog = EventLogCap.prepend(
                withCash.eventLog,
                "Founded ${business.name} (${industryLabel(industry)}) with ${formatMoney(initialInvestment, character.countryCode)}."
            )
        )
        return BusinessResult.Success(
            character = if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            business = business,
            message = "Founded ${business.name}",
            cashDelta = -initialInvestment
        )
    }

    fun launchProductService(
        character: Character,
        businessId: String,
        rng: GameRandom? = null
    ): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        if (business.actionDoneThisYear) return BusinessResult.Failed(BusinessFailure.ACTION_ALREADY_DONE)

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val successScore = (business.productQuality * 0.45f) +
            (business.teamMorale * 0.35f) +
            (character.stats.smarts * 0.20f)
        val isHit = activeRng.nextFloat() < (successScore / 100f).coerceIn(0.20f, 0.90f)

        val updatedBusiness = if (isHit) {
            val revenueBoost = (business.revenue * (0.25f + activeRng.nextFloat() * 0.20f)).roundToInt()
            val valuationBoost = (business.valuation * (0.20f + activeRng.nextFloat() * 0.25f)).roundToInt()
            business.copy(
                revenue = business.revenue + revenueBoost,
                valuation = business.valuation + valuationBoost,
                productQuality = (business.productQuality + 6).coerceAtMost(100),
                teamMorale = (business.teamMorale + 8).coerceAtMost(100),
                actionDoneThisYear = true
            )
        } else {
            business.copy(
                productQuality = (business.productQuality + 2).coerceAtMost(100),
                teamMorale = (business.teamMorale - 10).coerceAtLeast(10),
                actionDoneThisYear = true
            )
        }

        val logText = if (isHit) {
            "${business.name} launched a breakthrough product! Customer adoption and revenue surged."
        } else {
            "${business.name} launched a new release to mixed reviews and operational bugs. Morale took a hit."
        }

        val updated = character.copy(
            businesses = character.businesses.map { if (it.id == businessId) updatedBusiness else it },
            eventLog = EventLogCap.prepend(character.eventLog, logText)
        )
        return BusinessResult.Success(
            character = if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            business = updatedBusiness,
            message = logText
        )
    }

    fun scaleExpand(
        character: Character,
        businessId: String,
        rng: GameRandom? = null
    ): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        if (business.actionDoneThisYear) return BusinessResult.Failed(BusinessFailure.ACTION_ALREADY_DONE)

        val cost = scaleCost(character, business.stage)
        if (character.stats.money < cost) {
            return BusinessResult.Failed(BusinessFailure.INSUFFICIENT_FUNDS)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val withCash = financeEngine.applyBusinessInvestment(character, cost)
        val hires = when (business.stage) {
            CompanyStage.BOOTSTRAP -> activeRng.nextInt(1, 3)
            CompanyStage.SEED -> activeRng.nextInt(2, 5)
            CompanyStage.GROWTH, CompanyStage.EXPANSION, CompanyStage.ENTERPRISE -> activeRng.nextInt(4, 10)
        }
        val newEmployees = business.employeeCount + hires
        val newRevenue = (business.revenue * (1.35f + activeRng.nextFloat() * 0.18f)).roundToInt()
        val newValuation = (business.valuation * (1.22f + activeRng.nextFloat() * 0.15f)).roundToInt()
        val newBurn = calculateAnnualBurn(business.copy(employeeCount = newEmployees, revenue = newRevenue), character.countryCode)
        val newStage = computeNextStage(newValuation, newRevenue, business.stage, character.countryCode)

        val updatedBusiness = business.copy(
            employeeCount = newEmployees,
            revenue = newRevenue,
            valuation = newValuation,
            annualBurn = newBurn,
            stage = newStage,
            teamMorale = (business.teamMorale + 5).coerceAtMost(100),
            actionDoneThisYear = true
        )

        val logText = "${business.name} scaled operations and hired key talent for ${formatMoney(cost, character.countryCode)}."
        val updated = withCash.copy(
            businesses = withCash.businesses.map { if (it.id == businessId) updatedBusiness else it },
            eventLog = EventLogCap.prepend(withCash.eventLog, logText)
        )
        return BusinessResult.Success(
            character = if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            business = updatedBusiness,
            message = logText,
            cashDelta = -cost
        )
    }

    fun pivotBusiness(
        character: Character,
        businessId: String,
        newIndustry: BusinessIndustry
    ): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        if (business.industry == newIndustry) return BusinessResult.Failed(BusinessFailure.CANNOT_PIVOT)
        if (business.actionDoneThisYear) return BusinessResult.Failed(BusinessFailure.ACTION_ALREADY_DONE)

        val cost = pivotCost(character)
        if (character.stats.money < cost) {
            return BusinessResult.Failed(BusinessFailure.INSUFFICIENT_FUNDS)
        }

        val withCash = financeEngine.applyBusinessInvestment(character, cost)
        val updatedBusiness = business.copy(
            industry = newIndustry,
            productQuality = 55,
            teamMorale = (business.teamMorale + 15).coerceIn(40, 95),
            actionDoneThisYear = true
        )

        val logText = "${business.name} pivoted into ${industryLabel(newIndustry)} for ${formatMoney(cost, character.countryCode)}."
        val updated = withCash.copy(
            businesses = withCash.businesses.map { if (it.id == businessId) updatedBusiness else it },
            eventLog = EventLogCap.prepend(withCash.eventLog, logText)
        )
        return BusinessResult.Success(
            character = updated,
            business = updatedBusiness,
            message = logText,
            cashDelta = -cost
        )
    }

    fun raiseCapital(
        character: Character,
        businessId: String,
        rng: GameRandom? = null
    ): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        if (business.actionDoneThisYear) return BusinessResult.Failed(BusinessFailure.ACTION_ALREADY_DONE)
        if (business.equityShare < 25 || business.stage == CompanyStage.ENTERPRISE) {
            return BusinessResult.Failed(BusinessFailure.CANNOT_RAISE_CAPITAL)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val dilution = 15
        val newEquity = business.equityShare - dilution
        val valuationBoost = (business.valuation * (1.50f + activeRng.nextFloat() * 0.40f)).roundToInt()
        val founderLiquidity = ((valuationBoost * 0.04f).roundToInt())
            .coerceAtLeast(EconomyScaler.scaleAmount(15_000, character.countryCode))
        val nextStage = when (business.stage) {
            CompanyStage.BOOTSTRAP -> CompanyStage.SEED
            CompanyStage.SEED -> CompanyStage.GROWTH
            CompanyStage.GROWTH -> CompanyStage.EXPANSION
            CompanyStage.EXPANSION -> CompanyStage.ENTERPRISE
            CompanyStage.ENTERPRISE -> CompanyStage.ENTERPRISE
        }

        val withCash = financeEngine.applyBusinessSale(character, founderLiquidity)
        val updatedBusiness = business.copy(
            valuation = valuationBoost,
            equityShare = newEquity,
            stage = nextStage,
            teamMorale = 95,
            actionDoneThisYear = true
        )

        val logText = "${business.name} closed a funding round! Valuation jumped to ${formatMoney(valuationBoost, character.countryCode)}. Sold $dilution% equity for ${formatMoney(founderLiquidity, character.countryCode)} in founder liquidity."
        val updated = withCash.copy(
            businesses = withCash.businesses.map { if (it.id == businessId) updatedBusiness else it },
            eventLog = EventLogCap.prepend(withCash.eventLog, logText)
        )
        return BusinessResult.Success(
            character = if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            business = updatedBusiness,
            message = logText,
            cashDelta = founderLiquidity
        )
    }

    /**
     * Resolves a funding pitch from [BusinessPitchMoment] with [pitchScore] (0..1).
     * High pitch quality lowers equity dilution (`10%` vs `18%`) and yields stronger valuation lift.
     */
    fun raiseCapitalWithPitch(
        character: Character,
        businessId: String,
        pitchScore: Float,
        isAutoResolve: Boolean = false,
        rng: GameRandom? = null
    ): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        if (business.actionDoneThisYear) return BusinessResult.Failed(BusinessFailure.ACTION_ALREADY_DONE)
        if (business.equityShare < 25 || business.stage == CompanyStage.ENTERPRISE) {
            return BusinessResult.Failed(BusinessFailure.CANNOT_RAISE_CAPITAL)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val s = pitchScore.coerceIn(0f, 1f)
        if (!isAutoResolve && s < 0.28f) {
            val updatedBusiness = business.copy(
                actionDoneThisYear = true,
                teamMorale = (business.teamMorale - 4).coerceIn(10, 100)
            )
            val msg = "Investors passed on your pitch for ${business.name} this year — sharpen traction and try next year."
            val updated = character.copy(
                businesses = character.businesses.map { if (it.id == businessId) updatedBusiness else it },
                eventLog = EventLogCap.prepend(character.eventLog, msg)
            )
            return BusinessResult.Success(
                character = if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
                business = updatedBusiness,
                message = msg,
                cashDelta = 0
            )
        }

        val dilution = when {
            isAutoResolve -> if (s >= 0.60f) 16 else 18
            s >= 0.80f -> 10
            s >= 0.55f -> 13
            else -> 17
        }.coerceAtMost((business.equityShare - 5).coerceAtLeast(5))
        val newEquity = business.equityShare - dilution
        val multiple = (1.28f + s * 0.72f + activeRng.nextFloat() * 0.08f).coerceIn(1.25f, 2.10f)
        val valuationBoost = (business.valuation * multiple).roundToInt()
        val payoutRate = (0.030f + s * 0.025f).coerceIn(0.028f, 0.060f)
        val founderLiquidity = (valuationBoost * payoutRate).roundToInt()
            .coerceAtLeast(EconomyScaler.scaleAmount(15_000, character.countryCode))
        val nextStage = when (business.stage) {
            CompanyStage.BOOTSTRAP -> CompanyStage.SEED
            CompanyStage.SEED -> CompanyStage.GROWTH
            CompanyStage.GROWTH -> CompanyStage.EXPANSION
            CompanyStage.EXPANSION -> CompanyStage.ENTERPRISE
            CompanyStage.ENTERPRISE -> CompanyStage.ENTERPRISE
        }

        val withCash = financeEngine.applyBusinessSale(character, founderLiquidity)
        val updatedBusiness = business.copy(
            valuation = valuationBoost,
            equityShare = newEquity,
            stage = nextStage,
            teamMorale = (85 + (s * 15f).roundToInt()).coerceIn(65, 100),
            actionDoneThisYear = true
        )

        val logText = if (isAutoResolve) {
            "${business.name} closed a standard investor round ($dilution% dilution). Valuation: ${formatMoney(valuationBoost, character.countryCode)}, payout ${formatMoney(founderLiquidity, character.countryCode)}."
        } else {
            "${business.name} nailed the pitch ($dilution% dilution)! Valuation jumped to ${formatMoney(valuationBoost, character.countryCode)} with ${formatMoney(founderLiquidity, character.countryCode)} in founder liquidity."
        }
        val updated = withCash.copy(
            businesses = withCash.businesses.map { if (it.id == businessId) updatedBusiness else it },
            eventLog = EventLogCap.prepend(withCash.eventLog, logText)
        )
        return BusinessResult.Success(
            character = if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
            business = updatedBusiness,
            message = logText,
            cashDelta = founderLiquidity
        )
    }

    fun sellBusiness(character: Character, businessId: String): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) {
            return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        }

        val netProceeds = ((business.valuation * (business.equityShare / 100f))).roundToInt()
            .coerceAtLeast(1_000)
        val withCash = financeEngine.applyBusinessSale(character, netProceeds)
        val updated = withCash.copy(
            businesses = withCash.businesses.filterNot { it.id == businessId },
            eventLog = EventLogCap.prepend(
                withCash.eventLog,
                "Sold ${business.name} (${business.equityShare}% stake) for ${formatMoney(netProceeds, character.countryCode)}."
            )
        )
        return BusinessResult.Success(
            character = updated,
            business = business,
            message = "Sold ${business.name}",
            cashDelta = netProceeds
        )
    }

    fun liquidateBusiness(character: Character, businessId: String): BusinessResult {
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)

        val liquidationPayout = ((business.valuation * 0.20f) * (business.equityShare / 100f)).roundToInt()
            .coerceAtLeast(500)
        val withCash = financeEngine.applyBusinessSale(character, liquidationPayout)
        val updated = withCash.copy(
            businesses = withCash.businesses.filterNot { it.id == businessId },
            eventLog = EventLogCap.prepend(
                withCash.eventLog,
                "Liquidated ${business.name}. Shut down operations and recovered ${formatMoney(liquidationPayout, character.countryCode)} from residual assets."
            )
        )
        return BusinessResult.Success(
            character = updated,
            business = business,
            message = "Liquidated ${business.name}",
            cashDelta = liquidationPayout
        )
    }

    /** Cost to onboard a living adult family member or trusted ally into a company leadership role. */
    fun hireFamilyCost(character: Character): Int =
        EconomyScaler.scaleAmount(HIRE_FAMILY_BONUS_KENYA, character.countryCode)

    /**
     * Appoints a living adult family member/friend into an executive/advisor role at [businessId],
     * lifting company morale, product quality, and annual revenue synergy (+5% per ally, up to 3).
     */
    fun hireFamilyMember(
        character: Character,
        businessId: String,
        personId: String
    ): BusinessResult {
        if (!character.alive) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        val business = character.businesses.find { it.id == businessId }
            ?: return BusinessResult.Failed(BusinessFailure.NOT_FOUND)
        if (business.actionDoneThisYear) return BusinessResult.Failed(BusinessFailure.ACTION_ALREADY_DONE)
        if (business.familyEmployeeIds.size >= MAX_FAMILY_HIRES) {
            return BusinessResult.Failed(BusinessFailure.CANNOT_RAISE_CAPITAL)
        }
        val personIndex = character.family.indexOfFirst { it.id == personId }
        if (personIndex == -1) return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        val person = character.family[personIndex]
        if (!person.alive || person.age < MIN_BUSINESS_AGE || person.id in business.familyEmployeeIds) {
            return BusinessResult.Failed(BusinessFailure.INELIGIBLE)
        }
        val onboardingCost = hireFamilyCost(character)
        if (character.stats.money < onboardingCost) {
            return BusinessResult.Failed(BusinessFailure.INSUFFICIENT_FUNDS)
        }

        val withCash = financeEngine.applyBusinessInvestment(character, onboardingCost)
        val updatedPerson = person.copy(
            occupation = if (person.occupation.isBlank()) "Advisor at ${business.name}" else person.occupation,
            relationshipLevel = clampRelationshipLevel(person.relationshipLevel + 10),
            interactedThisYear = true
        )
        val updatedFamily = withCash.family.toMutableList().apply { set(personIndex, updatedPerson) }
        val updatedBiz = business.copy(
            employeeCount = (business.employeeCount + 1).coerceAtMost(250),
            teamMorale = (business.teamMorale + 8).coerceIn(0, 100),
            productQuality = (business.productQuality + 5).coerceIn(0, 100),
            familyEmployeeIds = business.familyEmployeeIds + person.id,
            actionDoneThisYear = true
        )
        val logText = "Appointed ${person.name} to a leadership role at ${business.name} (+5% team synergy, +10 bond)."
        val updated = withCash.copy(
            family = updatedFamily,
            businesses = withCash.businesses.map { if (it.id == businessId) updatedBiz else it },
            eventLog = EventLogCap.prepend(withCash.eventLog, logText)
        )
        return BusinessResult.Success(
            character = updated,
            business = updatedBiz,
            message = logText,
            cashDelta = -onboardingCost
        )
    }

    /**
     * Yearly P&L, burn rate, valuation drift from economic climate & tax policy,
     * family synergy, compliance audits from DoubleLife/Politics exposure, and stage updates.
     */
    fun processBusinessYear(character: Character, rng: GameRandom? = null): Character {
        if (character.businesses.isEmpty()) return character

        val activeRng = rng ?: GameRandom.forCharacter(character)
        var money = character.stats.money
        var happiness = character.stats.happiness
        var politicsState = character.politics
        val updatedFamily = character.family.toMutableList()
        val climate = character.economicState.climate
        val marketModifier = character.economicState.marketModifier
        val taxPolicy = character.politics.activeTaxPolicy
        val doubleLifeRisk = character.doubleLife.activeSecret?.exposureRisk ?: 0
        val updatedBusinesses = mutableListOf<Business>()
        var log = character.eventLog

        val policyMultiplier = EconomyScaler.policyBusinessRevenueMultiplier(taxPolicy)
        for (business in character.businesses) {
            val activeFamilyCount = business.familyEmployeeIds.count { fid ->
                updatedFamily.any { it.id == fid && it.alive }
            }
            val familySynergy = 1f + (activeFamilyCount.coerceAtMost(MAX_FAMILY_HIRES) * 0.05f)
            val annualBurn = calculateAnnualBurn(business, character.countryCode, climate)
            var profit = (calculateYearlyProfit(business, annualBurn, climate, activeRng) * policyMultiplier * familySynergy)
                .roundToInt()

            // Cross-domain audit/scandal exposure when running an active secret or embattled office
            val auditRiskTriggered = (doubleLifeRisk >= 55 && activeRng.nextFloat() < 0.25f) ||
                (politicsState.currentOffice != null && politicsState.scandalHeat >= 50 && activeRng.nextFloat() < 0.30f)
            var auditNotice: String? = null
            if (auditRiskTriggered) {
                val fine = (business.revenue * 0.08f).roundToInt().coerceAtLeast(500)
                profit -= fine
                if (politicsState.currentOffice != null) {
                    politicsState = politicsState.copy(
                        scandalHeat = (politicsState.scandalHeat + 6).coerceAtMost(100)
                    )
                }
                auditNotice = "Tax and compliance regulators fined ${business.name} ${formatMoney(fine, character.countryCode)} during an audit."
            }

            val playerProfitShare = (profit * (business.equityShare / 100f)).roundToInt()
            money += playerProfitShare

            val valuationDrift = valuationMultiplier(climate, marketModifier, taxPolicy, activeRng)
            val newValuation = (business.valuation * valuationDrift)
                .roundToInt()
                .coerceAtLeast(1_000)
            val climateDemand = when (climate) {
                EconomicClimate.BOOM -> 0.06f
                EconomicClimate.STEADY -> 0f
                EconomicClimate.INFLATION_SURGE -> -0.02f
                EconomicClimate.RECESSION -> -0.07f
            }
            val qualityDemand = ((business.productQuality - 55) * 0.001f).coerceIn(0f, 0.03f)
            val matureHeadwind = if (business.employeeCount >= 12) -0.025f else 0f
            val revenueDrift = 0.91f + activeRng.nextFloat() * 0.16f + climateDemand + qualityDemand + matureHeadwind +
                if (profit >= 0) 0.03f else -0.06f
            val newRevenue = (business.revenue * revenueDrift * policyMultiplier * familySynergy)
                .roundToInt()
                .coerceAtLeast(500)
            val headCostForGrowth = EconomyScaler.scaleAmount(22_000, character.countryCode)
            val employeeDelta = when {
                profit < 0 && business.employeeCount > 1 -> {
                    activeRng.nextFloat()
                    -1
                }
                profit > headCostForGrowth && newRevenue > annualBurn * 1.15f && activeRng.nextFloat() < 0.45f -> 1
                else -> 0
            }
            val newEmployees = (business.employeeCount + employeeDelta).coerceIn(1, 200)

            val newMorale = if (profit >= 0) {
                (business.teamMorale + 4).coerceAtMost(100)
            } else {
                (business.teamMorale - 7).coerceAtLeast(15)
            }
            val newStage = computeNextStage(newValuation, newRevenue, business.stage, character.countryCode)

            // Drift bonds with hired family allies based on company health
            if (activeFamilyCount > 0) {
                val bondDelta = if (profit >= 0) 2 else -2
                business.familyEmployeeIds.forEach { fid ->
                    val idx = updatedFamily.indexOfFirst { it.id == fid && it.alive }
                    if (idx != -1) {
                        val emp = updatedFamily[idx]
                        updatedFamily[idx] = emp.copy(
                            relationshipLevel = clampRelationshipLevel(emp.relationshipLevel + bondDelta)
                        )
                    }
                }
            }

            val updatedBiz = business.copy(
                valuation = newValuation,
                revenue = newRevenue,
                employeeCount = newEmployees,
                lastYearProfit = profit,
                annualBurn = annualBurn,
                teamMorale = newMorale,
                stage = newStage,
                actionDoneThisYear = false
            )
            updatedBusinesses += updatedBiz

            val profitLabel = if (profit >= 0) {
                "profit of ${formatMoney(profit, character.countryCode)}"
            } else {
                "loss of ${formatMoney(-profit, character.countryCode)}"
            }
            log = EventLogCap.prepend(
                log,
                "${business.name} posted a $profitLabel."
            )
            if (auditNotice != null) {
                log = EventLogCap.prepend(log, auditNotice)
            }
        }

        if (money < 0) {
            happiness = clampStat(happiness - BUSINESS_DEBT_HAPPINESS_PENALTY)
            money = 0
        }

        val updated = character.copy(
            businesses = updatedBusinesses,
            family = updatedFamily,
            politics = politicsState,
            stats = character.stats.copy(money = money, happiness = happiness),
            eventLog = log
        )
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    fun canStartBusiness(character: Character): Boolean =
        character.alive &&
            character.age >= MIN_BUSINESS_AGE &&
            !character.criminalRecord.currentlyIncarcerated &&
            !character.criminalRecord.awaitingTrial

    fun minInvestment(character: Character): Int =
        EconomyScaler.scaleAmount(MIN_INVESTMENT_KENYA, character.countryCode)

    fun investmentTiers(character: Character): List<Int> = listOf(
        EconomyScaler.scaleAmount(INVESTMENT_SMALL_KENYA, character.countryCode),
        EconomyScaler.scaleAmount(INVESTMENT_MEDIUM_KENYA, character.countryCode),
        EconomyScaler.scaleAmount(INVESTMENT_LARGE_KENYA, character.countryCode)
    )

    fun scaleCost(character: Character, stage: CompanyStage): Int =
        EconomyScaler.scaleAmount(25_000, character.countryCode) * (stage.ordinal + 1)

    fun pivotCost(character: Character): Int =
        EconomyScaler.scaleAmount(15_000, character.countryCode)

    fun applyBusinessEffects(
        character: Character,
        valuationDelta: Int,
        revenueDelta: Int
    ): Character {
        if (character.businesses.isEmpty()) return character
        if (valuationDelta == 0 && revenueDelta == 0) return character
        val updated = character.businesses.map { business ->
            business.copy(
                valuation = (business.valuation + valuationDelta).coerceAtLeast(1_000),
                revenue = (business.revenue + revenueDelta).coerceAtLeast(500)
            )
        }
        return character.copy(businesses = updated)
    }

    fun calculateAnnualBurn(
        business: Business,
        countryCode: String,
        climate: EconomicClimate = EconomicClimate.STEADY
    ): Int {
        // Bootstrap owner-operated micro firms rely on sweat equity rather than corporate payroll overhead
        val employeeHeadCost = if (business.stage == CompanyStage.BOOTSTRAP && business.employeeCount <= 2) {
            EconomyScaler.scaleAmount(10_000, countryCode)
        } else {
            EconomyScaler.scaleAmount(22_000, countryCode)
        }
        val payroll = business.employeeCount * employeeHeadCost
        val overhead = (business.revenue * 0.32f).roundToInt()
        val climateBurnFactor = when (climate) {
            EconomicClimate.BOOM -> 1.05f
            EconomicClimate.STEADY -> 1.0f
            EconomicClimate.INFLATION_SURGE -> 1.18f
            EconomicClimate.RECESSION -> 0.95f
        }
        return ((payroll + overhead) * climateBurnFactor).roundToInt().coerceAtLeast(employeeHeadCost)
    }

    private fun computeNextStage(
        valuation: Int,
        revenue: Int,
        currentStage: CompanyStage,
        countryCode: String
    ): CompanyStage {
        val seedThreshold = EconomyScaler.scaleAmount(120_000, countryCode)
        val growthThreshold = EconomyScaler.scaleAmount(450_000, countryCode)
        val expansionThreshold = EconomyScaler.scaleAmount(1_800_000, countryCode)
        val enterpriseThreshold = EconomyScaler.scaleAmount(8_000_000, countryCode)

        return when {
            valuation >= enterpriseThreshold || revenue >= enterpriseThreshold / 5 -> CompanyStage.ENTERPRISE
            valuation >= expansionThreshold || revenue >= expansionThreshold / 5 -> CompanyStage.EXPANSION
            valuation >= growthThreshold || revenue >= growthThreshold / 5 -> CompanyStage.GROWTH
            valuation >= seedThreshold || revenue >= seedThreshold / 5 -> CompanyStage.SEED
            else -> currentStage
        }
    }

    private fun calculateYearlyProfit(
        business: Business,
        annualBurn: Int,
        climate: EconomicClimate,
        rng: GameRandom
    ): Int {
        val baseMargin = when (climate) {
            EconomicClimate.BOOM -> 0.22f + rng.nextFloat() * 0.12f
            EconomicClimate.STEADY -> 0.10f + rng.nextFloat() * 0.12f
            EconomicClimate.INFLATION_SURGE -> 0.02f + rng.nextFloat() * 0.08f
            EconomicClimate.RECESSION -> -0.08f + rng.nextFloat() * 0.10f
        }
        val qualityBoost = ((business.productQuality - 50) / 100f) * 0.10f
        val moraleBoost = ((business.teamMorale - 50) / 100f) * 0.08f
        val netRevenue = (business.revenue * (1f + qualityBoost + moraleBoost)).roundToInt()
        val profit = netRevenue - annualBurn + (business.revenue * baseMargin).roundToInt()
        val noise = rng.nextInt(-business.revenue / 25, business.revenue / 20 + 1)
        return profit + noise
    }

    private fun valuationMultiplier(
        climate: EconomicClimate,
        marketModifier: Float,
        policy: TaxPolicyType? = null,
        rng: GameRandom
    ): Float {
        val climateBoost = when (climate) {
            EconomicClimate.BOOM -> 1.08f
            EconomicClimate.STEADY -> 1.0f
            EconomicClimate.INFLATION_SURGE -> 0.95f
            EconomicClimate.RECESSION -> 0.88f
        }
        val policyBoost = when (policy) {
            TaxPolicyType.TAX_CUTS -> 1.06f
            TaxPolicyType.WEALTH_TAX -> 0.96f
            null -> 1.0f
        }
        val noise = 0.94f + rng.nextFloat() * 0.14f
        return (climateBoost * policyBoost * marketModifier.coerceIn(0.8f, 1.2f) * noise).coerceIn(0.72f, 1.40f)
    }

    private fun industryRevenueFactor(industry: BusinessIndustry): Float = when (industry) {
        BusinessIndustry.TECH -> 1.15f
        BusinessIndustry.REAL_ESTATE -> 1.05f
        BusinessIndustry.ENTERTAINMENT -> 1.10f
        BusinessIndustry.RETAIL -> 0.95f
        BusinessIndustry.FOOD -> 0.90f
    }

    private fun employeeCapitalPerHead(character: Character): Int =
        EconomyScaler.scaleAmount(50_000, character.countryCode).coerceAtLeast(10_000)

    private fun defaultName(industry: BusinessIndustry): String = when (industry) {
        BusinessIndustry.TECH -> "Nova Tech"
        BusinessIndustry.RETAIL -> "Corner Market Co."
        BusinessIndustry.FOOD -> "Home Kitchen Ltd"
        BusinessIndustry.REAL_ESTATE -> "Horizon Properties"
        BusinessIndustry.ENTERTAINMENT -> "Spotlight Media"
    }

    fun industryLabel(industry: BusinessIndustry): String = when (industry) {
        BusinessIndustry.TECH -> "Tech"
        BusinessIndustry.RETAIL -> "Retail"
        BusinessIndustry.FOOD -> "Food"
        BusinessIndustry.REAL_ESTATE -> "Real Estate"
        BusinessIndustry.ENTERTAINMENT -> "Entertainment"
    }

    companion object {
        const val REQUIRES_BUSINESS_TAG = "requires_business"
        const val MAX_BUSINESSES = 3
        const val MIN_BUSINESS_AGE = 18
        const val MIN_INVESTMENT_KENYA = 50_000
        const val INVESTMENT_SMALL_KENYA = 50_000
        const val INVESTMENT_MEDIUM_KENYA = 150_000
        const val INVESTMENT_LARGE_KENYA = 500_000
        const val MAX_FAMILY_HIRES = 3
        const val HIRE_FAMILY_BONUS_KENYA = 10_000
        private const val BUSINESS_DEBT_HAPPINESS_PENALTY = 5
    }
}
