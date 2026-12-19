package com.maisha.game.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class LeaveActionType {
    ANNUAL_LEAVE,
    PARENTAL_LEAVE,
    SICK_LEAVE,
    UNPAID_SABBATICAL
}

@Serializable
data class SatisfactionDriver(
    val id: String,
    val label: String,
    val delta: Int,
    val explanation: String
)

@Serializable
data class WorkLifeEffectNote(
    val domain: String,
    val deltaSummary: String,
    val explanation: String
)

@Serializable
data class WeeklyTimeBreakdown(
    val workHours: Int = 40,
    val commuteHours: Int = 5,
    val familyPersonalHours: Int = 56,
    val sleepRestHours: Int = 67
) {
    val totalHours: Int get() = workHours + commuteHours + familyPersonalHours + sleepRestHours
}

/** Persisted Work-Life, Commute & Job Satisfaction summary (Prompt 55). */
@Serializable
data class WorkLifeState(
    val weeklyHoursWorked: Int = 40,
    val commuteHoursPerWeek: Int = 5,
    val annualCommuteCostScaled: Int = 0,
    val leaveDaysRemaining: Int = 20,
    val leaveTakenThisYear: Boolean = false,
    val sabbaticalsTaken: Int = 0,
    val lowSatisfactionStreakYears: Int = 0,
    val quitRiskPct: Int = 4,
    val topSatisfactionDrivers: List<SatisfactionDriver> = emptyList(),
    val activeCrossEffects: List<WorkLifeEffectNote> = emptyList(),
    val weeklyBreakdown: WeeklyTimeBreakdown = WeeklyTimeBreakdown()
)
