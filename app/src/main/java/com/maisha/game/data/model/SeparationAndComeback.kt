package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Distinct ways a formal employment chapter can end (Prompt 56). */
@Serializable
enum class SeparationType {
    LAYOFF,
    FIRED_FOR_CAUSE,
    RESIGNATION,
    COMPANY_CLOSURE,
    CONTRACT_END,
    RETIREMENT
}

/** Explanations selectable during comeback interviews to cushion CV employment gap stigma. */
@Serializable
enum class GapExplanationReason {
    CAREGIVING,
    RETRAINING,
    LAYOFF_WAVE,
    SABBATICAL_RESET
}

/** Comeback pathways after job separation preventing any career dead-end. */
@Serializable
enum class ComebackActionType {
    RETRAIN_SUBSIDIZED,
    BRIDGE_GIG,
    RETURNSHIP,
    BOOMERANG_OFFER,
    PIVOT_NEW_PATH,
    LAUNCH_BUSINESS_FROM_SEVERANCE,
    FILE_WRONGFUL_DISMISSAL,
    FILE_WHISTLEBLOWER_CLAIM
}

/** Persisted post-separation unemployment, runway, UI benefits & comeback tracking (Prompt 56). */
@Serializable
data class UnemploymentState(
    val isActive: Boolean = false,
    val lastSeparationType: SeparationType? = null,
    val lastEmployerId: String? = null,
    val lastEmployerName: String? = null,
    val lastRoleTitle: String? = null,
    val lastRoleLevel: Int = 1,
    val lastPathId: String? = null,
    val lastRoleXp: Int = 0,
    val severancePaidScaled: Int = 0,
    val annualUnemploymentBenefitScaled: Int = 0,
    val benefitsYearsRemaining: Int = 0,
    val benefitsContinuationMonths: Int = 0,
    val savingsRunwayMonths: Int = 0,
    val stigmaLevel: Int = 0,
    val gapExplanationReason: GapExplanationReason? = null,
    val wrongfulDismissalClaimFiled: Boolean = false,
    val whistleblowerClaimFiled: Boolean = false,
    val retrainedThisGap: Boolean = false
)
