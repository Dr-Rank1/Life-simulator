package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Macroeconomic hiring climate per country and Career 2.0 industry. */
@Serializable
data class IndustryMarketHeat(
    val industryId: String,
    val hiringHeat: Int = 55,
    val wageIndex: Float = 1.0f,
    val competition: Int = 50
)

/** Per-country snapshot of industry labor markets updated annually from economy + WorldEngine. */
@Serializable
data class MarketState(
    val countryCode: String = "XX",
    val lastUpdatedYear: Int = 2026,
    val byIndustry: Map<String, IndustryMarketHeat> = emptyMap()
)

@Serializable
enum class ApplicationStage {
    APPLIED,
    SCREENED,
    INTERVIEW,
    OFFER,
    REJECTED,
    WITHDRAWN
}

/** Open or resolved job application progressing through multi-stage screening/interview/offer. */
@Serializable
data class JobApplication(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val industryId: String,
    val employer: EmployerProfile,
    val roleLevel: Int = 1,
    val appliedYear: Int,
    val stage: ApplicationStage = ApplicationStage.APPLIED,
    val isReferral: Boolean = false,
    val isHeadhunter: Boolean = false,
    val offeredBaseSalary: Int = 0,
    val offeredBonusPct: Int = 5,
    val employerFlexibility: Int = 12,
    val negotiated: Boolean = false,
    val interviewScore: Int = 0,
    val failureReason: String? = null
)

/** Formal job offer ready for comparison, negotiation, and acceptance. */
@Serializable
data class JobOffer(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val roleLevel: Int = 1,
    val industryId: String,
    val employer: EmployerProfile,
    val baseSalary: Int,
    val bonusPct: Int = 5,
    val estimatedBenefitsCash: Int = 0,
    val remotePolicy: RemotePolicy = RemotePolicy.ON_SITE,
    val commuteSummary: String = "Local commute",
    val employerFlexibility: Int = 12,
    val negotiated: Boolean = false,
    val fromHeadhunter: Boolean = false,
    val isBoomerang: Boolean = false,
    val noticeWeeksRequired: Int = 4,
    val expiresInYears: Int = 1
)

/** Current-employer retention counter-offer triggered when a high performer resigns for an external offer. */
@Serializable
data class CounterOffer(
    val offerIdTarget: String,
    val employerName: String,
    val matchingSalary: Int,
    val matchingBonusPct: Int = 8,
    val titleBump: String? = null
)

/** Professional relationship built from colleagues, mentors, and managers; strength decays over idle years. */
@Serializable
data class NetworkContact(
    val id: String,
    val name: String,
    val roleTitle: String,
    val employerName: String,
    val industryId: String,
    val employerId: String? = null,
    val strength: Int = 55,
    val isMentor: Boolean = false,
    val lastContactYear: Int = 2026
)

@Serializable
enum class ResignationMode {
    AMICABLE_NOTICE,
    IMMEDIATE_WALKOUT
}

/** Structured CV timeline entry persisted across the character's career. */
@Serializable
data class CareerHistoryEntry(
    val employerId: String? = null,
    val employerName: String,
    val jobTitle: String,
    val industryId: String? = null,
    val roleLevel: Int = 1,
    val startYear: Int,
    val endYear: Int? = null,
    val separationReason: String = "Active"
)
