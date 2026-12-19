package com.maisha.game.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PublicSectorEntryRoute {
    EXAM,
    INTERVIEW,
    POSTING
}

@Serializable
enum class ApprenticeshipSystem {
    NONE,
    LEARNERSHIP,
    DUAL_TRAINING,
    GUILD_APPRENTICESHIP
}

@Serializable
enum class UnemploymentSupportLevel {
    NONE,
    LIMITED,
    GENEROUS
}

@Serializable
enum class UnionStrength {
    LOW,
    MODERATE,
    STRONG
}

/**
 * Data-driven country labour culture, entry pathways, protections, and norms (Prompt 54).
 * Covers all 15 roster countries plus neutral fallback `"XX"`.
 */
@Serializable
data class CountryWorkProfile(
    val countryCode: String,
    val informalEconomySharePct: Int,
    val typicalInformalRoles: List<String>,
    val publicSectorEntryRoute: PublicSectorEntryRoute,
    val publicExamName: String? = null,
    val requiresTeacherPosting: Boolean = false,
    val apprenticeshipSystem: ApprenticeshipSystem,
    val apprenticeshipName: String? = null,
    val nationalServiceRequired: Boolean = false,
    val nationalServiceName: String? = null,
    val nationalServiceYears: Int = 0,
    val standardWeeklyHours: Int,
    val overtimeNormLabel: String,
    val annualLeaveDays: Int,
    val noticeWeeks: Int,
    val severanceWeeksPerYear: Int,
    val unemploymentSupportLevel: UnemploymentSupportLevel,
    val unemploymentReplacementPct: Int,
    val unemploymentMaxYears: Int,
    val unionStrength: UnionStrength,
    val typicalBenefits: List<String>,
    val commonMigrationRoutes: List<String>,
    val majorIndustries: List<String>,
    val typicalSchoolLeaverJobs: List<String>,
    val cultureSummaryPlainText: String
)

@Serializable
data class CountryWorkProfileListFile(
    val profiles: List<CountryWorkProfile> = emptyList()
)
