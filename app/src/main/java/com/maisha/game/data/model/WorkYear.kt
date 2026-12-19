package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Yearly 10-point effort allocation across five work-life pillars. */
@Serializable
data class YearPlan(
    val coreDuties: Int = 4,
    val stretchProjects: Int = 1,
    val learning: Int = 1,
    val networking: Int = 1,
    val wellbeing: Int = 3
) {
    val totalPoints: Int
        get() = coreDuties + stretchProjects + learning + networking + wellbeing

    /** Maps custom slider weights onto legacy [WorkEffort] for backward compatibility. */
    fun effectiveWorkEffort(): WorkEffort = when {
        coreDuties + stretchProjects >= 7 || wellbeing <= 1 -> WorkEffort.GRIND
        wellbeing >= 4 && coreDuties + stretchProjects <= 4 -> WorkEffort.COAST
        else -> WorkEffort.NORMAL
    }

    fun clampedWithinBudget(budget: Int = DEFAULT_EFFORT_BUDGET): YearPlan {
        val raw = listOf(
            coreDuties.coerceAtLeast(0),
            stretchProjects.coerceAtLeast(0),
            learning.coerceAtLeast(0),
            networking.coerceAtLeast(0),
            wellbeing.coerceAtLeast(0)
        )
        val sum = raw.sum()
        if (sum <= budget) {
            return YearPlan(raw[0], raw[1], raw[2], raw[3], raw[4])
        }
        // Trim proportionally from lowest priority buckets down until sum == budget
        val mutable = raw.toMutableList()
        var excess = sum - budget
        var idx = 0
        while (excess > 0) {
            if (mutable[idx] > 0) {
                mutable[idx]--
                excess--
            }
            idx = (idx + 1) % mutable.size
        }
        return YearPlan(mutable[0], mutable[1], mutable[2], mutable[3], mutable[4])
    }

    companion object {
        const val DEFAULT_EFFORT_BUDGET = 10

        fun forEffort(effort: WorkEffort): YearPlan = when (effort) {
            WorkEffort.COAST -> YearPlan(coreDuties = 3, stretchProjects = 0, learning = 1, networking = 1, wellbeing = 5)
            WorkEffort.NORMAL -> YearPlan(coreDuties = 4, stretchProjects = 1, learning = 1, networking = 1, wellbeing = 3)
            WorkEffort.GRIND -> YearPlan(coreDuties = 5, stretchProjects = 3, learning = 1, networking = 1, wellbeing = 0)
        }
    }
}

/** Live predicted consequences shown while tuning the [YearPlan] sliders. */
data class YearPlanPrediction(
    val expectedPerfDelta: Int,
    val expectedCompetencyXp: Int,
    val burnoutRiskPct: Int,
    val relationshipDelta: Int
)

/** Types of employer-assigned role goals tracked during the working year. */
@Serializable
enum class WorkGoalMetric {
    SALES_QUOTA,
    PROJECTS_SHIPPED,
    PASS_RATE,
    PATIENTS_SEEN,
    SAFETY_RECORD,
    DEADLINES_MET
}

/** An annual employer goal evaluated at year-end performance review. */
@Serializable
data class WorkGoal(
    val id: String,
    val metric: WorkGoalMetric,
    val title: String,
    val targetLabel: String,
    val progressPct: Int = 0,
    val completed: Boolean = false
)

@Serializable
enum class ProjectStatus {
    ACTIVE,
    COMPLETED,
    FAILED
}

/** Multi-year optional stretch project with risk, visibility, competency and bonus rewards. */
@Serializable
data class StretchProject(
    val id: String,
    val title: String,
    val durationYears: Int = 2,
    val yearsCompleted: Int = 0,
    val riskPct: Int = 25,
    val visibilityReward: Int = 10,
    val competencyReward: Int = 6,
    val bonusCashKenya: Int = 45_000,
    val sharedWithPersonIds: List<String> = emptyList(),
    val creditAtRisk: Boolean = false,
    val status: ProjectStatus = ProjectStatus.ACTIVE
)

/** Annual performance calibration tiers. */
@Serializable
enum class PerformanceRating {
    EXCEEDS,
    MEETS,
    NEEDS_IMPROVEMENT,
    UNACCEPTABLE
}

/** Full year-end review summary including narrative drivers and optional unfair calibration appeal. */
@Serializable
data class PerformanceReview(
    val year: Int,
    val rating: PerformanceRating,
    val score: Int,
    val narrativeLines: List<String> = emptyList(),
    val raisePct: Int = 0,
    val bonusCash: Int = 0,
    val pipTriggered: Boolean = false,
    val promotionEligible: Boolean = false,
    val wasUnfairlyCalibrated: Boolean = false,
    val appealAttempted: Boolean = false,
    val appealSucceeded: Boolean? = null,
    val creditStealNote: String? = null,
    val supervisorStrictness: Int = 50,
    val supervisorCompetence: Int = 60
)
