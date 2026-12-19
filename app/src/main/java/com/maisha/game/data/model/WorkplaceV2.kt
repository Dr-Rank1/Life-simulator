package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Structural reporting tier within an employer's living org chart. */
@Serializable
enum class TeamHierarchyTier {
    SKIP_LEVEL,
    SUPERVISOR,
    PEER,
    DIRECT_REPORT
}

/** Named promotion rival competition tracking decision-maker alignment and loss fallout. */
@Serializable
data class RivalContention(
    val rivalPersonId: String,
    val rivalName: String,
    val rivalRoleTitle: String,
    val targetLevel: Int,
    val playerScore: Int,
    val rivalScore: Int,
    val playerWon: Boolean,
    val resolvedResponse: String? = null
)

/** Management track actions unlocked at Role Level 5+. */
@Serializable
enum class ManagerReportAction {
    HIRE_REPORT,
    COACH,
    PROMOTE_REPORT,
    DISCIPLINE,
    FIRE_REPORT,
    DELEGATE,
    RESOLVE_CONFLICT
}

/** Director+ strategic corporate decisions reusing BusinessEngine scaling formulas. */
@Serializable
enum class ExecDecisionType {
    EXPAND_DIVISION,
    COST_RESTRUCTURE,
    ACQUIRE_COMPETITOR,
    STRATEGIC_PIVOT
}

@Serializable
data class ExecStrategicDecision(
    val id: String,
    val type: ExecDecisionType,
    val title: String,
    val costScaled: Int,
    val durationYears: Int = 2,
    val yearsRemaining: Int = 2,
    val expectedUpsidePct: Int = 18,
    val completed: Boolean = false,
    val outcomeSummary: String? = null
)

/** Persisted state for Management Track (L5+) and Executive Layer (Director+ / L7+). */
@Serializable
data class ManagementState(
    val teamMorale: Int = 68,
    val teamDelivery: Int = 66,
    val departmentBudgetScaled: Int = 0,
    val boardRapport: Int = 60,
    val activeExecDecisions: List<ExecStrategicDecision> = emptyList(),
    val protegeGraduations: Int = 0,
    val legacyMentorshipPoints: Int = 0,
    /** Cooldown keys per person/action already performed this year (resets once per age-up). */
    val managementActionsDoneThisYear: Set<String> = emptySet(),
    val execActionsDoneThisYear: Int = 0,
    val totalHiresMade: Int = 0,
    val totalFiringsMade: Int = 0,
    val totalReportPromotions: Int = 0,
    val delegatedWorkloadActive: Boolean = false
)
