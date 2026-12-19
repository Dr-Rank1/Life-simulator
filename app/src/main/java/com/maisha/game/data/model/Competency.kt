package com.maisha.game.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class CompetencyType {
    TECHNICAL,
    ANALYTICAL,
    COMMUNICATION,
    LEADERSHIP,
    CREATIVITY,
    SALES,
    FINANCE,
    MANUAL_TRADE,
    CARE_EMPATHY,
    ORGANISATION,
    NEGOTIATION,
    RESILIENCE
}

@Serializable
enum class CompetencyLevelTier {
    NOVICE,
    DEVELOPING,
    COMPETENT,
    PROFICIENT,
    MASTER;

    companion object {
        fun forScore(score: Int): CompetencyLevelTier = when {
            score >= 85 -> MASTER
            score >= 65 -> PROFICIENT
            score >= 45 -> COMPETENT
            score >= 25 -> DEVELOPING
            else -> NOVICE
        }
    }
}

@Serializable
enum class TrainingActionType {
    COURSE,
    CERTIFICATION,
    STRETCH_ASSIGNMENT,
    MENTOR_SESSION,
    SELF_STUDY,
    CONFERENCE
}

data class CompetencyGap(
    val type: CompetencyType,
    val current: Int,
    val required: Int
) {
    val deficit: Int get() = (required - current).coerceAtLeast(0)
    val isMet: Boolean get() = current >= required
}

data class RoleFitReport(
    val fitScore: Int,
    val gaps: List<CompetencyGap>,
    val requirementsCount: Int
) {
    val hasRequirements: Boolean get() = requirementsCount > 0
}
