package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Low-barrier bridging gig types (zero statutory benefits; rated quality drives payouts). */
@Serializable
enum class GigWorkType(val title: String, val basePayoutKenya: Int) {
    TRANSPORT("Local Transport Rider", 22_000),
    DELIVERY("Parcel & Food Delivery", 18_000),
    TUTORING("Evening Study Tutoring", 25_000),
    MICRO_TASKS("Digital Micro-Tasks", 16_000)
}

@Serializable
data class FreelanceClient(
    val id: String,
    val name: String,
    val monthlyRetainerScaled: Int,
    val isRetainer: Boolean = true,
    val invoicingDelayYears: Int = 0,
    val renewalYearsRemaining: Int = 2
)

/** Self-directed Freelance / Consulting + Gig state (Prompt 57). */
@Serializable
data class FreelanceState(
    val isFreelancing: Boolean = false,
    val fieldLabel: String = "Independent Consulting",
    val dayRateScaled: Int = 0,
    val utilisationPct: Int = 55,
    val clients: List<FreelanceClient> = emptyList(),
    val pendingReceivablesScaled: Int = 0,
    val portfolioStrength: Int = 40,
    val freelancerReputation: Int = 50,
    val gigRatingPct: Int = 78,
    val completedGigsCount: Int = 0,
    val lastYearFreelanceNetScaled: Int = 0,
    val voluntaryPensionContributedScaled: Int = 0
)

/** Runway analysis computed before leaping from salary to Freelance / Startup. */
data class LeapRunwayAssessment(
    val liquidSavings: Int,
    val monthlyBurnScaled: Int,
    val runwayMonths: Int,
    val riskTier: String,
    val riskStatement: String,
    val recommendedMinCapital: Int
)

/** Late-career options, Golden Handshake farewell & Career Legacy summary (Prompt 58). */
@Serializable
data class CareerLegacyState(
    val peakRoleTitle: String? = null,
    val peakRoleLevel: Int = 1,
    val awardsWon: List<String> = emptyList(),
    val publicationsOrPatents: Int = 0,
    val phasedRetirementActive: Boolean = false,
    val consultingAfterRetirementActive: Boolean = false,
    val unretireCount: Int = 0,
    val goldenHandshakeScaled: Int = 0,
    val farewellMentoredNames: List<String> = emptyList(),
    val pendingRetirementFarewell: Boolean = false,
    val ageBiasContestedCount: Int = 0
)

/** Retirement planner output reconciled against [com.maisha.game.domain.FinanceEngine.applyPension]. */
data class RetirementProjection(
    val ageNow: Int,
    val targetRetireAge: Int,
    val baseAnnualPension: Int,
    val earlyOrDelayAdjustmentPct: Int,
    val projectedAnnualPension: Int,
    val estimatedAnnualLivingCost: Int,
    val annualSurplusOrGap: Int,
    val hasGapWarning: Boolean,
    val note: String
)
