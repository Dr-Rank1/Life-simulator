// app/src/main/java/com/maisha/game/data/model/PersonalFinance.kt
package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/**
 * Breakdown of a character's annual cash flow computed during yearly progression.
 * All amounts are scaled in local currency units.
 */
@Serializable
data class AnnualCashFlow(
    val salaryIncome: Int = 0,
    val bonusIncome: Int = 0,
    val commissionIncome: Int = 0,
    val overtimeIncome: Int = 0,
    val allowanceIncome: Int = 0,
    val thirteenthMonthIncome: Int = 0,
    val severanceIncome: Int = 0,
    val unemploymentBenefitIncome: Int = 0,
    val partTimeIncome: Int = 0,
    val sideHustleIncome: Int = 0,
    val rentalIncome: Int = 0,
    val investmentDividends: Int = 0,
    val pensionIncome: Int = 0,
    val businessProfits: Int = 0,
    val socialMediaIncome: Int = 0,
    val otherIncome: Int = 0,
    val grossIncome: Int = 0,
    val incomeTax: Int = 0,
    val pensionEmployeeContribution: Int = 0,
    val employerPensionMatch: Int = 0,
    val employerInsuranceValue: Int = 0,
    val equityVestingValue: Int = 0,
    val livingCost: Int = 0,
    val mortgagePayments: Int = 0,
    val studentLoanPayment: Int = 0,
    val creditLinePayment: Int = 0,
    val assetUpkeep: Int = 0,
    val childSupport: Int = 0,
    val petUpkeep: Int = 0,
    val otherExpenses: Int = 0,
    val totalDeductions: Int = 0,
    val netCashFlow: Int = 0
)

/**
 * Standard credit score tiers (300 to 850 range).
 * Governs mortgage qualification, loan approval, down-payment requirements, and interest rates.
 */
@Serializable
enum class CreditRatingTier(val minScore: Int, val maxScore: Int) {
    EXCELLENT(750, 850),
    GOOD(670, 749),
    FAIR(580, 669),
    POOR(300, 579);

    companion object {
        fun forScore(score: Int): CreditRatingTier = when {
            score >= 750 -> EXCELLENT
            score >= 670 -> GOOD
            score >= 580 -> FAIR
            else -> POOR
        }
    }
}

@Serializable
data class PortfolioAllocation(
    val indexEtfPercent: Int = 50,
    val equitiesPercent: Int = 25,
    val bondsPercent: Int = 20,
    val venturePercent: Int = 5
) {
    fun isValid(): Boolean =
        indexEtfPercent >= 0 &&
            equitiesPercent >= 0 &&
            bondsPercent >= 0 &&
            venturePercent >= 0 &&
            (indexEtfPercent + equitiesPercent + bondsPercent + venturePercent == 100)
}

/**
 * Persisted state of a character's personal financial standing and history.
 */
@Serializable
data class PersonalFinanceState(
    val creditScore: Int = 650,
    val juniorTrustBalance: Int = 0,
    val onTimePaymentStreak: Int = 0,
    val missedPaymentsCount: Int = 0,
    val lastCashFlow: AnnualCashFlow = AnnualCashFlow(),
    /** Active balance invested in the character's country-specific financial vehicle. */
    val countryInstrumentBalance: Int = 0,
    /** Id of the country vehicle (e.g. "sacco_chama_ke", "tbills_ng", "401k_us"). */
    val countryInstrumentId: String? = null,
    /** Outstanding mobile overdraft balance drawn (e.g. Fuliza in Kenya). */
    val mobileOverdraftUsed: Int = 0,
    /** Cumulative foreign remittances sent home to family abroad in resident currency. */
    val lifetimeRemittancesSent: Int = 0,
    /** Target allocation mix across diversified investment sleeves (must sum to 100%). */
    val portfolioAllocation: PortfolioAllocation = PortfolioAllocation(),
    /** Historical annual portfolio return percentages (latest up to 8 years). */
    val portfolioReturnHistory: List<Int> = emptyList(),
    /** Revolving personal credit line / credit card principal balance. */
    val creditLineBalance: Int = 0,
    /** Years since declaring bankruptcy; clears at 5 years. Null when never declared or recovered. */
    val yearsSinceBankruptcy: Int? = null,
    /** Cumulative credit line interest paid across life. */
    val totalCreditInterestPaid: Int = 0
)

/**
 * Single authoritative net-worth calculation shared by domain finance logic, slot summaries,
 * export metadata, and cloud-conflict previews.
 */
fun computeCharacterNetWorth(character: Character): Int {
    val assetValue = character.assets.sumOf { it.currentValue }
    val businessValue = character.businesses.sumOf { it.valuation }
    val totalMortgages = character.assets.sumOf { it.mortgageBalance.coerceAtLeast(0) }
    return character.stats.money +
        assetValue +
        businessValue +
        character.investmentPortfolioValue.coerceAtLeast(0) +
        character.savingsBalance.coerceAtLeast(0) +
        character.finance.juniorTrustBalance.coerceAtLeast(0) +
        character.finance.countryInstrumentBalance.coerceAtLeast(0) -
        character.finance.mobileOverdraftUsed.coerceAtLeast(0) -
        character.finance.creditLineBalance.coerceAtLeast(0) -
        character.education.studentLoanBalance.coerceAtLeast(0) -
        totalMortgages
}
