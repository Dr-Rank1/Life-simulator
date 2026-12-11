// app/src/main/java/com/maisha/game/data/model/EventChoice.kt
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Player pick for a [LifeEvent]. Engine hooks read optional effect fields in [com.maisha.game.domain.GameEngine.applyChoice].
 */
@Immutable
@Serializable
data class EventChoice(
    val label: String,
    val statEffects: Map<String, Int> = emptyMap(),
    val resultText: String,
    val gpaEffect: Float = 0f,
    val siblingRelationshipEffect: Int = 0,
    val universityCourse: String? = null,
    val performanceEffect: Int = 0,
    val conditionEffect: Int = 0,
    val targetAssetType: String? = null,
    val familyRelationshipEffect: Int = 0,
    val spouseRelationshipEffect: Int = 0,
    val childRelationshipEffect: Int = 0,
    val triggersHaveChild: Boolean = false,
    val triggersCrime: String? = null,
    val triggersIllnessRoll: Boolean = false,
    val triggersExpulsion: Boolean = false,
    val triggersDropout: Boolean = false,
    val doctorCareTier: String? = null,
    val relocateToCountry: String? = null,
    /** Forces asset condition to this value (0–100) instead of applying [conditionEffect] delta. */
    val forceConditionValue: Int? = null,
    /** Forces or rolls macro-economic shift: `boom`, `bust`, or `random`. */
    val economicShift: String? = null,
    /** Prison-only: positive boosts parole chance; negative marks bad behavior. */
    val paroleEffect: Int = 0,
    /** Grants a catalog heirloom id (see [com.maisha.game.data.AssetCatalog]). */
    val grantHeirloom: String? = null,
    /** Delta applied to [SocialMediaState.followers] when the player has an account. */
    val followerEffect: Int = 0,
    /** Delta applied to each owned business valuation. */
    val businessValuationEffect: Int = 0,
    /** Delta applied to each owned business annual revenue. */
    val businessRevenueEffect: Int = 0,
    /**
     * Immediate portfolio return percentage (e.g. -50 crash, +100 double).
     * Applied only when [Character.investmentPortfolioValue] > 0.
     */
    val portfolioReturnPercent: Int? = null,
    /**
     * University major id (e.g. `COMPUTER_SCIENCE`) for enrollment events.
     * Used with optional [universityFunding].
     */
    val universityMajor: String? = null,
    /**
     * Funding mode for university enrollment: `CASH`, `LOAN`, or `SCHOLARSHIP`.
     */
    val universityFunding: String? = null,
    /**
     * Exam prompt choice: `STUDY_HARD`, `STUDY_NORMAL`, `CRAM`, or `CHEAT`.
     * Handled by [com.maisha.game.domain.EducationEngine.resolveExamWithPrepChoice].
     */
    val examPrepAction: String? = null,
    /**
     * Expulsion hearing: `MERCY` (probation) or `DEFIANT` (expulsion).
     * Handled by [com.maisha.game.domain.EducationEngine.resolveExpulsionHearing].
     */
    val expulsionHearingAction: String? = null,
    /**
     * Starts a [CareerTrack] by name (e.g. `SOFTWARE`) after graduation offers.
     */
    val careerTrackStart: String? = null,
    /**
     * Office politics choice: [OfficePoliticsAction] name
     * (e.g. `CONFRONT_BOSS`, `EMBEZZLE`, `WHISTLEBLOW`).
     */
    val officePoliticsAction: String? = null,
    /**
     * Fame / paparazzi dilemma: [FameEventAction] name
     * (e.g. `POSE_FOR_CAMERAS`, `ACCEPT_ENDORSEMENT_OFFER`).
     */
    val fameEventAction: String? = null,
    /** Multi-year consequence flag to persist on character state. */
    val setsConsequenceFlag: String? = null,
    /** Consequence flag to clear/redeem on character state. */
    val clearsConsequenceFlag: String? = null,
    /** Delta applied to [EducationState.parentalTrust] (0–100 scale). */
    val parentalTrustEffect: Int = 0,
    /** Childhood aptitude name (e.g. `ATHLETICS`, `TECH_TINKERING`) to boost score by 15. */
    val aptitudeBoost: String? = null,
    /** Schema 2.0: pure-Kotlin condition expressions gating this choice (e.g. `skill:GUITAR>=3`, `trait:SMOOTH_TALKER`). */
    val requires: List<String> = emptyList(),
    /** Schema 2.0: optional prerequisite event ID required for this choice. */
    @SerialName("requires_event")
    val requiresEvent: String? = null,
    /** Schema 2.0: direct karma delta clamped to 0..100 (added atop any `statEffects["karma"]`). */
    val karmaEffect: Int = 0,
    /** Schema 2.0: direct skill XP grants keyed by [SkillType] name (e.g. `{"GUITAR": 5}`). */
    val skillXp: Map<String, Int> = emptyMap(),
    /** Schema 2.0: weighted outcomes with conditional probability modifiers. */
    val outcomes: List<EventOutcome> = emptyList(),
    /** Schema 2.0: when true and [outcomes] is non-empty, UI surfaces an odds risk word (`Safe`, `Risky`, `Long shot`). */
    val visibleOdds: Boolean = false,
    /** Schema 2.0: delayed follow-up consequences stored on [Character.pendingEvents]. */
    val schedules: List<ScheduledEventSpec> = emptyList(),
    /** Schema 2.0: relationship delta routed automatically to [LifeEvent.target]. */
    val relationshipEffect: Int = 0
)

/**
 * Schema 2.0 weighted outcome branch inside [EventChoice.outcomes].
 */
@Immutable
@Serializable
data class EventOutcome(
    val id: String? = null,
    val weight: Int = 1,
    val resultText: String,
    /** Conditional weight adjustments, e.g. `"+10 if skill:PROGRAMMING>=2"`. */
    val modifiers: List<String> = emptyList(),
    val statEffects: Map<String, Int> = emptyMap(),
    val karmaEffect: Int = 0,
    val skillXp: Map<String, Int> = emptyMap(),
    val gpaEffect: Float = 0f,
    val siblingRelationshipEffect: Int = 0,
    val performanceEffect: Int = 0,
    val conditionEffect: Int = 0,
    val targetAssetType: String? = null,
    val familyRelationshipEffect: Int = 0,
    val spouseRelationshipEffect: Int = 0,
    val childRelationshipEffect: Int = 0,
    val triggersHaveChild: Boolean = false,
    val triggersCrime: String? = null,
    val triggersIllnessRoll: Boolean = false,
    val triggersExpulsion: Boolean = false,
    val triggersDropout: Boolean = false,
    val doctorCareTier: String? = null,
    val relocateToCountry: String? = null,
    val forceConditionValue: Int? = null,
    val economicShift: String? = null,
    val paroleEffect: Int = 0,
    val grantHeirloom: String? = null,
    val followerEffect: Int = 0,
    val businessValuationEffect: Int = 0,
    val businessRevenueEffect: Int = 0,
    val portfolioReturnPercent: Int? = null,
    val universityMajor: String? = null,
    val universityFunding: String? = null,
    val examPrepAction: String? = null,
    val expulsionHearingAction: String? = null,
    val careerTrackStart: String? = null,
    val officePoliticsAction: String? = null,
    val fameEventAction: String? = null,
    val setsConsequenceFlag: String? = null,
    val clearsConsequenceFlag: String? = null,
    val parentalTrustEffect: Int = 0,
    val aptitudeBoost: String? = null,
    val schedules: List<ScheduledEventSpec> = emptyList(),
    val relationshipEffect: Int = 0
)

/**
 * Schema 2.0 declarative definition of a delayed consequence event inside [EventChoice.schedules]
 * or [EventOutcome.schedules].
 */
@Immutable
@Serializable
data class ScheduledEventSpec(
    val eventId: String,
    /** Inclusive delay range in years `[minYears, maxYears]` (or `[exactYears]`). */
    val afterYears: List<Int> = listOf(1, 1),
    val probability: Float = 1.0f,
    /** Spoiler-free hint surfaced under Dossier -> Loose threads while pending. */
    val hint: String? = null
) {
    val minYears: Int
        get() = (afterYears.firstOrNull() ?: 1).coerceAtLeast(1)

    val maxYears: Int
        get() = (afterYears.getOrElse(1) { minYears }).coerceAtLeast(minYears)
}

/**
 * Persisted delayed consequence awaiting trigger age on [Character.pendingEvents].
 */
@Immutable
@Serializable
data class PendingScheduledEvent(
    val eventId: String,
    val triggerAge: Int,
    val sourceEventId: String = "",
    val probability: Float = 1.0f,
    val hint: String? = null
)
