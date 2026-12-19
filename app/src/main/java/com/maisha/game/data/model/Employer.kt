package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Organisational scale of an employer. */
@Serializable
enum class EmployerSizeBand(
    val headcountLabel: String,
    val benefitBaseScore: Int,
    val stabilityBias: Int
) {
    MICRO("1–10 staff", 25, -14),
    SMALL("11–50 staff", 42, -6),
    MEDIUM("51–250 staff", 58, 0),
    LARGE("251–2,500 staff", 74, 8),
    MULTINATIONAL("2,500+ global", 88, 12),
    PUBLIC_BODY("Public & Civic", 72, 22)
}

/** Health insurance tier provided by an employer. */
@Serializable
enum class HealthCoverTier {
    NONE,
    BASIC,
    STANDARD,
    COMPREHENSIVE
}

/** Workplace attendance policy. */
@Serializable
enum class RemotePolicy {
    ON_SITE,
    HYBRID,
    REMOTE
}

/** Annual bonus / variable pay structure. */
@Serializable
enum class BonusStyle {
    NONE,
    FLAT_ANNUAL,
    PERFORMANCE_TIED,
    PROFIT_SHARE,
    EQUITY_HEAVY
}

/** Six culture axes scored 0..100 shaping compensation, stress, growth, and risk. */
@Serializable
data class CompanyCulture(
    val pay: Int = 50,
    val stability: Int = 50,
    val growth: Int = 50,
    val workLife: Int = 50,
    val ethics: Int = 50,
    val prestige: Int = 50
) {
    fun clamped(): CompanyCulture = copy(
        pay = pay.coerceIn(0, 100),
        stability = stability.coerceIn(0, 100),
        growth = growth.coerceIn(0, 100),
        workLife = workLife.coerceIn(0, 100),
        ethics = ethics.coerceIn(0, 100),
        prestige = prestige.coerceIn(0, 100)
    )

    fun axisValues(): List<Pair<String, Int>> = listOf(
        "Pay" to pay.coerceIn(0, 100),
        "Stability" to stability.coerceIn(0, 100),
        "Growth" to growth.coerceIn(0, 100),
        "Work-life" to workLife.coerceIn(0, 100),
        "Ethics" to ethics.coerceIn(0, 100),
        "Prestige" to prestige.coerceIn(0, 100)
    )
}

/**
 * Total benefits package attached to an employer.
 * Monetary allowance amounts are stored in Kenya base units and scaled dynamically
 * via [com.maisha.game.data.EconomyScaler] for the character's country.
 */
@Serializable
data class BenefitsPackage(
    val healthCover: HealthCoverTier = HealthCoverTier.BASIC,
    val pensionMatchPct: Int = 4,
    val paidLeaveDays: Int = 20,
    val parentalLeaveWeeks: Int = 8,
    val remotePolicy: RemotePolicy = RemotePolicy.ON_SITE,
    val housingAllowanceKenya: Int = 0,
    val transportAllowanceKenya: Int = 0,
    val mealAllowanceKenya: Int = 0,
    val bonusStyle: BonusStyle = BonusStyle.FLAT_ANNUAL,
    val trainingBudgetKenya: Int = 0
)

/** Major corporate shocks that reshape an employer's trajectory and player outcomes. */
@Serializable
enum class CorporateEventType {
    ACQUISITION,
    MERGER,
    RESTRUCTURING,
    SCANDAL,
    IPO,
    RELOCATION,
    BANKRUPTCY,
    NEW_CEO
}

/**
 * Persistent employer profile with city, age, financial health, 6-axis culture, and benefits.
 */
@Serializable
data class EmployerProfile(
    val id: String,
    val name: String,
    val industryId: String,
    val worldSector: WorldJobSector = WorldJobSector.SERVICES_HOSPITALITY,
    val sizeBand: EmployerSizeBand = EmployerSizeBand.MEDIUM,
    val countryCode: String = "XX",
    val city: String = "Capital City",
    val ageYears: Int = 12,
    val reputation: Int = 55,
    val financialHealth: Int = 62,
    val culture: CompanyCulture = CompanyCulture(),
    val benefits: BenefitsPackage = BenefitsPackage(),
    val isSharedCountryPool: Boolean = false,
    val hiringFrozen: Boolean = false,
    val isBankrupt: Boolean = false,
    val ipoCompleted: Boolean = false,
    val acquiredByName: String? = null,
    val lastCorporateEvent: CorporateEventType? = null,
    val lastCorporateEventYear: Int? = null,
    val lastCorporateEventSummary: String? = null
)

/** Pure-Kotlin outcome descriptor returned when a corporate event hits the player's employer. */
data class CorporateEventOutcome(
    val eventType: CorporateEventType,
    val employerId: String,
    val employerName: String,
    val headline: String,
    val playerLaidOff: Boolean = false,
    val equityWindfallCash: Int = 0,
    val severanceCash: Int = 0,
    val benefitCutApplied: Boolean = false
)
