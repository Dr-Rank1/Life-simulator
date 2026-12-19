package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Relative pay tier inside the current role level's compensation band. */
@Serializable
enum class SalaryBandPosition {
    NEW_HIRE,
    LOWER_MID,
    MIDPOINT,
    UPPER_MID,
    TOP_OF_BAND
}

/** Role-level salary band showing min, midpoint, max and character position (0..100%). */
@Serializable
data class SalaryBand(
    val roleLevel: Int = 1,
    val minSalary: Int = 0,
    val midSalary: Int = 0,
    val maxSalary: Int = 0,
    val positionPct: Int = 50,
    val tier: SalaryBandPosition = SalaryBandPosition.MIDPOINT
)

/** Equity / share-option grant with cliff and multi-year vesting tied to employer health. */
@Serializable
data class EquityGrant(
    val id: String,
    val employerId: String,
    val employerName: String,
    val industryId: String,
    val totalUnits: Int,
    val grantYear: Int,
    val cliffYears: Int = 1,
    val vestingYears: Int = 4,
    val yearsServed: Int = 0,
    val vestedUnits: Int = 0,
    val strikeValuePerUnitKenya: Int = 12_000,
    val currentUnitValueCash: Int = 0,
    val cashedOutUnits: Int = 0,
    val worthless: Boolean = false,
    val forfeitUnvested: Boolean = false
) {
    val availableToCashOutUnits: Int
        get() = (vestedUnits - cashedOutUnits).coerceAtLeast(0)

    val availableCashOutValue: Int
        get() = if (worthless || totalUnits <= 0) 0 else availableToCashOutUnits * currentUnitValueCash
}

/** Complete annualized compensation, deductions, equity & benefits package breakdown. */
@Serializable
data class TotalCompensationBreakdown(
    val baseSalary: Int = 0,
    val annualBonus: Int = 0,
    val commission: Int = 0,
    val overtime: Int = 0,
    val housingAllowance: Int = 0,
    val transportAllowance: Int = 0,
    val mealAllowance: Int = 0,
    val thirteenthMonthPay: Int = 0,
    val vestedEquityValue: Int = 0,
    val employerPensionMatch: Int = 0,
    val insuranceValue: Int = 0,
    val grossCashCompensation: Int = 0,
    val totalPackageValue: Int = 0,
    val incomeTax: Int = 0,
    val employeePensionContribution: Int = 0,
    val netTakeHome: Int = 0,
    val customary13thMonthApplied: Boolean = false,
    val band: SalaryBand? = null
) {
    val allowancesTotal: Int
        get() = housingAllowance + transportAllowance + mealAllowance
}

/** Respectful pay-equity / pay-transparency workplace situation types. */
@Serializable
enum class PayEquityEventType {
    PAY_TRANSPARENCY_AUDIT,
    GENDER_PAY_DISPARITY,
    AGE_PAY_COMPRESSION
}
