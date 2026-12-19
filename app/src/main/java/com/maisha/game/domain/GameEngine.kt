// app/src/main/java/com/maisha/game/domain/GameEngine.kt (modified — notification nudge hooks)
package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.model.AgingDetails
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.BenefactorFavorType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ClubPracticeIntensity
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.ExamType
import com.maisha.game.data.model.EyewearStyle
import com.maisha.game.data.model.FacialHairStyle
import com.maisha.game.data.model.FeudAction
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.LifestyleOption
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Achievement
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.ageStageFor
import com.maisha.game.data.model.AgeStage
import com.maisha.game.notifications.NotificationScheduler
import com.maisha.game.notifications.NudgeType
import com.maisha.game.util.clampRelationshipLevel
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import javax.inject.Inject
import javax.inject.Singleton

sealed class AgeUpResult {
    data object NoEvent : AgeUpResult()
    data class SingleEvent(val event: LifeEvent) : AgeUpResult()
    data class MultipleEvents(val events: List<LifeEvent>) : AgeUpResult()
}

data class FamilyInteractionResult(
    val character: Character,
    val messageKey: String,
    val messageArgs: List<String> = emptyList()
)

sealed class StudySessionResult {
    data class Success(val character: Character) : StudySessionResult()
    data object Ineligible : StudySessionResult()
}

data class AgeUpOutcome(
    val character: Character,
    val result: AgeUpResult,
    val newlyUnlockedAchievements: List<Achievement> = emptyList(),
    val relationshipDecayNotices: List<com.maisha.game.data.model.RelationshipDecayNotice> = emptyList(),
    val newFriendName: String? = null,
    val newlyUnlockedMilestones: List<MilestoneUnlock> = emptyList(),
    val fameTierUp: Boolean = false,
    val completedBucketGoals: Int = 0
)

/**
 * Orchestrates the yearly life loop and player actions by delegating to domain engines.
 *
 * Single entry point for age-up sequencing; keeps Android out of pure engine logic.
 */
@Singleton
class GameEngine @Inject constructor(
    private val eventRepository: EventRepository,
    private val educationEngine: EducationEngine,
    private val careerEngine: CareerEngine,
    private val financeEngine: FinanceEngine,
    private val relationshipEngine: RelationshipEngine,
    private val mortalityEngine: MortalityEngine,
    private val crimeEngine: CrimeEngine,
    private val healthEngine: HealthEngine,
    private val achievementEngine: AchievementEngine,
    private val notificationScheduler: NotificationScheduler,
    private val relocationEngine: RelocationEngine,
    private val socialMediaEngine: SocialMediaEngine,
    private val skillEngine: SkillEngine,
    private val businessEngine: BusinessEngine,
    private val politicsEngine: PoliticsEngine,
    private val legacyEngine: LegacyEngine,
    private val milestoneEngine: MilestoneEngine,
    private val bucketListEngine: BucketListEngine,
    private val leisureEngine: LeisureEngine,
    private val miniChallengeEngine: MiniChallengeEngine,
    private val doubleLifeEngine: DoubleLifeEngine,
    private val socialEcosystemEngine: SocialEcosystemEngine,
    private val worldEngine: WorldEngine = WorldEngine()
) {
    constructor(
        eventRepository: EventRepository,
        educationEngine: EducationEngine,
        careerEngine: CareerEngine,
        financeEngine: FinanceEngine,
        relationshipEngine: RelationshipEngine,
        mortalityEngine: MortalityEngine,
        crimeEngine: CrimeEngine,
        healthEngine: HealthEngine,
        achievementEngine: AchievementEngine,
        notificationScheduler: NotificationScheduler,
        relocationEngine: RelocationEngine,
        socialMediaEngine: SocialMediaEngine,
        skillEngine: SkillEngine,
        businessEngine: BusinessEngine,
        politicsEngine: PoliticsEngine,
        legacyEngine: LegacyEngine,
        milestoneEngine: MilestoneEngine,
        bucketListEngine: BucketListEngine,
        leisureEngine: LeisureEngine,
        miniChallengeEngine: MiniChallengeEngine,
        doubleLifeEngine: DoubleLifeEngine,
        socialEcosystemEngine: SocialEcosystemEngine
    ) : this(
        eventRepository,
        educationEngine,
        careerEngine,
        financeEngine,
        relationshipEngine,
        mortalityEngine,
        crimeEngine,
        healthEngine,
        achievementEngine,
        notificationScheduler,
        relocationEngine,
        socialMediaEngine,
        skillEngine,
        businessEngine,
        politicsEngine,
        legacyEngine,
        milestoneEngine,
        bucketListEngine,
        leisureEngine,
        miniChallengeEngine,
        doubleLifeEngine,
        socialEcosystemEngine,
        WorldEngine()
    )

    suspend fun ensureEventsLoaded() {
        eventRepository.ensureLoaded()
    }

    /**
     * Advances one in-game year: runs education/career (unless incarcerated), finance, relationships, health,
     * friends, prison, then career/exam/random events, mortality last, achievements only if still alive.
     *
     * @param triggeredEventIds One-time event ids already consumed in this slot.
     * @param achievementProgress Global unlock state for [AchievementEngine.checkAchievements].
     * @return [AgeUpOutcome] with optional pending events and newly unlocked achievements.
     */
    fun ageUp(
        character: Character,
        triggeredEventIds: Set<String>,
        achievementProgress: List<AchievementProgress>,
        slotId: Int,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        worldEnabled: Boolean? = null
    ): AgeUpOutcome {
        if (!character.alive) {
            return AgeUpOutcome(character, AgeUpResult.NoEvent)
        }

        val rng = GameRandom.forCharacter(character)
        val preStage = character.education.stage
        val previousAge = character.age
        val nextAge = character.age + 1
        var updatedCharacter = character.copy(
            age = nextAge,
            yearsInCurrentCountry = character.yearsInCurrentCountry + 1,
            criminalRecord = crimeEngine.coolDownYear(character).criminalRecord,
            career = character.career.copy(
                sideHustleDoneThisYear = false,
                workEffortThisYear = null,
                partTimeWorkedThisYear = false,
                energyRestedThisYear = false
            ),
            eventLog = EventLogCap.ensureAgeHeader(character.eventLog, nextAge)
        )
        updatedCharacter = applyAvatarVisualEvolution(updatedCharacter, previousAge, rng)
        updatedCharacter = socialMediaEngine.resetYearlyFlags(updatedCharacter)
        if (updatedCharacter.lifestyle.socializedThisYear) {
            updatedCharacter = updatedCharacter.copy(
                lifestyle = updatedCharacter.lifestyle.copy(socializedThisYear = false)
            )
        }
        val immigrationTick = relocationEngine.tickImmigrationYear(updatedCharacter)
        updatedCharacter = immigrationTick.character
        var decayNotices = emptyList<com.maisha.game.data.model.RelationshipDecayNotice>()

        val incarceratedAtYearStart = updatedCharacter.criminalRecord.currentlyIncarcerated
        if (incarceratedAtYearStart) {
            // Reset passion yearly toggle cleanly while skipping school/career progression.
            if (updatedCharacter.education.passionPracticedThisYear) {
                updatedCharacter = updatedCharacter.copy(
                    education = updatedCharacter.education.copy(passionPracticedThisYear = false)
                )
            }
        } else {
            updatedCharacter = educationEngine.tickSchoolYear(updatedCharacter, rng)
            updatedCharacter = educationEngine.enrollIfEligible(updatedCharacter, rng)
            updatedCharacter = processEducationProgression(updatedCharacter, preStage, rng)
            updatedCharacter = careerEngine.finishStudentWorkYear(updatedCharacter, rng)
            updatedCharacter = processCareerProgression(updatedCharacter, rng)
            updatedCharacter = careerEngine.tickFameAndTalentYear(updatedCharacter, rng)
            if (previousAge == 17 && nextAge == 18) {
                updatedCharacter = educationEngine.evaluateAge18Crossroads(updatedCharacter)
            }
        }

        updatedCharacter = processFinanceProgression(updatedCharacter, rng, worldEnabled)
        updatedCharacter = businessEngine.processBusinessYear(updatedCharacter, rng)
        val governanceTick = politicsEngine.tickGovernance(updatedCharacter, rng)
        updatedCharacter = governanceTick.character

        updatedCharacter = applyCultureShockPenalty(updatedCharacter)

        val tickResult = relationshipEngine.tickFamilyYear(updatedCharacter, rng)
        var familyLog = updatedCharacter.eventLog
        for (line in tickResult.autonomousEvents) {
            familyLog = EventLogCap.prepend(familyLog, line)
        }
        updatedCharacter = updatedCharacter.copy(
            family = tickResult.family,
            stats = tickResult.stats,
            eventLog = familyLog
        )
        decayNotices = tickResult.decayNotices
        updatedCharacter = relationshipEngine.tickPetsYear(updatedCharacter, rng).character
        updatedCharacter = relationshipEngine.applySpouseRelationshipEffect(
            updatedCharacter,
            netWorth = financeEngine.calculateNetWorth(updatedCharacter)
        )

        updatedCharacter = processHealthProgression(updatedCharacter, rng)
        updatedCharacter = applyAvatarHealthVisuals(updatedCharacter)

        var newFriendName: String? = null
        if (!incarceratedAtYearStart) {
            relationshipEngine.generateFriendshipOpportunity(updatedCharacter, rng)?.let { friend ->
                updatedCharacter = updatedCharacter.copy(
                    family = updatedCharacter.family + friend,
                    eventLog = EventLogCap.prepend(
                        updatedCharacter.eventLog,
                        "You made a new friend: ${friend.name}."
                    )
                )
                newFriendName = friend.name
            }
        }

        if (incarceratedAtYearStart) {
            updatedCharacter = crimeEngine.serveYear(updatedCharacter, rng)
        }

        val (characterWithScheduleTick, dueScheduledEvents) = consumeDuePendingEvents(
            character = updatedCharacter,
            triggeredEventIds = triggeredEventIds,
            contentComfort = contentComfort,
            rng = rng
        )
        updatedCharacter = characterWithScheduleTick

        val (characterAfterEvents, result) = if (governanceTick.impeachmentEvent != null) {
            updatedCharacter to AgeUpResult.SingleEvent(governanceTick.impeachmentEvent)
        } else if (dueScheduledEvents.isNotEmpty()) {
            val extra = if (!incarceratedAtYearStart && dueScheduledEvents.size == 1 && rng.nextFloat() < 0.35f) {
                rollEvents(updatedCharacter, triggeredEventIds + dueScheduledEvents.map { it.id }, contentComfort, rng).take(1)
            } else {
                emptyList()
            }
            updatedCharacter to (dueScheduledEvents + extra).toAgeUpResult()
        } else if (incarceratedAtYearStart) {
            updatedCharacter to rollEvents(updatedCharacter, triggeredEventIds, contentComfort, rng).toAgeUpResult()
        } else {
            resolveStatPressureEvent(updatedCharacter)
                ?: resolveCareerEvent(updatedCharacter, contentComfort, rng)
                ?: resolveNewsEvent(updatedCharacter, rng)
                ?: resolveFameEvent(updatedCharacter, rng)
                ?: resolveExpulsionHearingEvent(updatedCharacter)
                ?: resolveGraduationCareerEvent(updatedCharacter)
                ?: resolveUniversityEnrollmentEvent(updatedCharacter)
                ?: resolveExamEvent(updatedCharacter, rng)
                ?: (updatedCharacter to rollEvents(updatedCharacter, triggeredEventIds, contentComfort, rng).toAgeUpResult())
        }

        val depth = applyGamifyDepthSystems(
            beforeYear = character,
            afterYear = characterAfterEvents,
            rng = rng
        )
        val outcome = finalizeYear(depth.character, result, achievementProgress, rng)
        scheduleNotificationNudges(slotId, outcome)
        return outcome.copy(
            relationshipDecayNotices = decayNotices,
            newFriendName = newFriendName,
            newlyUnlockedMilestones = depth.milestones,
            fameTierUp = depth.fameTierUp,
            completedBucketGoals = depth.completedBucketGoals
        )
    }

    private data class GamifyDepthResult(
        val character: Character,
        val milestones: List<MilestoneUnlock>,
        val fameTierUp: Boolean,
        val completedBucketGoals: Int
    )

    private fun applyGamifyDepthSystems(
        beforeYear: Character,
        afterYear: Character,
        rng: GameRandom
    ): GamifyDepthResult {
        var updated = afterYear.copy(skillShowcaseDoneThisYear = false)
        val fameBefore = updated.socialMedia.fameTier
        updated = socialMediaEngine.syncFameTier(updated)
        val fameTierUp = updated.socialMedia.fameTier.ordinal > fameBefore.ordinal

        val netWorth = financeEngine.calculateNetWorth(updated)
        val completedBefore = updated.bucketList.count { it.completed }
        updated = bucketListEngine.evaluate(updated, netWorth)
        val completedBucketGoals = updated.bucketList.count { it.completed } - completedBefore

        val milestones = milestoneEngine.checkNewUnlocks(beforeYear, updated, netWorth)
        updated = milestoneEngine.applyUnlocks(updated, milestones)

        val (doubleLifeUpdated, _) = doubleLifeEngine.ageUpDoubleLife(updated, rng)
        updated = doubleLifeUpdated

        val socialEcosystemResult = socialEcosystemEngine.ageUpSocialEcosystem(updated, rng)
        updated = socialEcosystemResult.character

        updated = TraitEngine.applyLifecycleEvolution(beforeYear, updated, rng)

        return GamifyDepthResult(updated, milestones, fameTierUp, completedBucketGoals)
    }

    private fun scheduleNotificationNudges(slotId: Int, outcome: AgeUpOutcome) {
        val character = outcome.character
        if (!character.alive) return

        if (character.activeConditions.any { !it.treated && it.yearsUntreated >= 2 }) {
            notificationScheduler.scheduleContextualNudge(
                slotId = slotId,
                nudgeType = NudgeType.UNTREATED_CONDITION,
                delayHours = 4L
            )
        }

        when (outcome.result) {
            is AgeUpResult.SingleEvent, is AgeUpResult.MultipleEvents -> {
                notificationScheduler.scheduleContextualNudge(
                    slotId = slotId,
                    nudgeType = NudgeType.PENDING_LIFE_DECISION,
                    delayHours = 6L
                )
            }
            AgeUpResult.NoEvent -> Unit
        }
    }

    private fun processHealthProgression(
        character: Character,
        rng: GameRandom
    ): Character = healthEngine.processHealthProgression(character, rng)

    private fun applyCultureShockPenalty(character: Character): Character {
        if (!careerEngine.isCultureShockActive(character)) return character
        return character.copy(
            stats = character.stats.copy(
                happiness = com.maisha.game.util.clampStat(
                    character.stats.happiness - CULTURE_SHOCK_HAPPINESS_PENALTY
                )
            )
        )
    }

    private fun finalizeYear(
        character: Character,
        result: AgeUpResult,
        achievementProgress: List<AchievementProgress>,
        rng: GameRandom
    ): AgeUpOutcome {
        val (finalCharacter, finalResult) = when (val death = mortalityEngine.checkDeath(character, rng)) {
            is DeathResult.Died -> {
                val deadCharacter = mortalityEngine.applyDeath(
                    character,
                    death.cause,
                    death.ageAtDeath
                )
                deadCharacter to AgeUpResult.NoEvent
            }
            DeathResult.Alive -> character to result
        }
        val recordedCharacter = GameRandom.stamp(
            finalCharacter.copy(
                yearSnapshots = YearSnapshotCap.recordYear(finalCharacter)
            ),
            rng
        )
        val newlyUnlocked = if (recordedCharacter.alive) {
            achievementEngine.checkAchievements(recordedCharacter, achievementProgress)
        } else {
            emptyList()
        }
        return AgeUpOutcome(recordedCharacter, finalResult, newlyUnlocked)
    }

    fun parseDeathCause(character: Character): DeathCause? =
        mortalityEngine.parseDeathCause(character)

    /** Picks a starter event for age 0 from JSON pool, respecting [triggeredEventIds] and [contentComfort]. */
    fun introEventsForNewborn(
        triggeredEventIds: Set<String>,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        rng: GameRandom = GameRandom.unseeded()
    ): AgeUpResult {
        val event = eventRepository.pickRandomEligibleEvents(
            age = 0,
            usedIds = triggeredEventIds,
            contentComfort = contentComfort,
            count = 1,
            random = rng.asKotlinRandom()
        ).firstOrNull() ?: return AgeUpResult.NoEvent
        return AgeUpResult.SingleEvent(event)
    }

    sealed class VolunteerResult {
        data class Success(val character: Character) : VolunteerResult()
        data object Ineligible : VolunteerResult()
    }

    sealed class DonationResult {
        data class Success(val character: Character, val karmaGained: Int) : DonationResult()
        data object InsufficientFunds : DonationResult()
        data object InvalidAmount : DonationResult()
    }

    /**
     * Volunteer work: raises hidden karma at the cost of happiness and health effort.
     */
    fun volunteer(character: Character): VolunteerResult {
        if (!character.alive || character.criminalRecord.currentlyIncarcerated) {
            return VolunteerResult.Ineligible
        }
        val updated = character.copy(
            stats = character.stats.copy(
                karma = clampStat(character.stats.karma + VOLUNTEER_KARMA_GAIN),
                happiness = clampStat(character.stats.happiness - VOLUNTEER_HAPPINESS_COST),
                health = clampStat(character.stats.health - VOLUNTEER_HEALTH_COST)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "You volunteered at a soup kitchen. Tired, but lighter in spirit."
            )
        )
        return VolunteerResult.Success(updated)
    }

    /**
     * Donates [amount] cash; karma gain scales with share of net worth given.
     */
    fun donateToCharity(character: Character, amount: Int): DonationResult {
        if (amount <= 0) return DonationResult.InvalidAmount
        if (character.stats.money < amount) return DonationResult.InsufficientFunds
        val netWorth = financeEngine.calculateNetWorth(character).coerceAtLeast(1)
        val share = amount.toFloat() / netWorth
        val karmaGained = (share * DONATION_KARMA_SCALE).toInt()
            .coerceIn(DONATION_KARMA_MIN, DONATION_KARMA_MAX)
        val updated = character.copy(
            stats = character.stats.copy(
                money = character.stats.money - amount,
                karma = clampStat(character.stats.karma + karmaGained),
                happiness = clampStat(character.stats.happiness + 2)
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "You donated ${formatMoney(amount, character.countryCode)} to charity."
            )
        )
        return DonationResult.Success(updated, karmaGained)
    }

    fun donationTiers(countryCode: String): List<Int> = DONATION_TIERS_KENYA.map {
        EconomyScaler.scaleAmount(it, countryCode)
    }

    fun leisureCost(activity: LeisureActivity, countryCode: String): Int =
        leisureEngine.cost(activity, countryCode)

    fun performLeisure(character: Character, activity: LeisureActivity): LeisureResult =
        leisureEngine.perform(character, activity)

    /**
     * Applies a player [choice] from a [LifeEvent]: study/work effort, relationship deltas, crime, doctor,
     * relocation, assets, GPA, university enrollment, and flat stat effects.
     */
    fun applyChoice(
        character: Character,
        choice: EventChoice,
        event: LifeEvent,
        rng: GameRandom? = null
    ): Character {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val effectiveChoice = if (choice.outcomes.isNotEmpty()) {
            EventOutcomeResolver.materializeChoice(choice, character, activeRng)
        } else {
            choice
        }
        val updated = applyResolvedChoice(character, effectiveChoice, event, activeRng)
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    private fun applyResolvedChoice(
        character: Character,
        choice: EventChoice,
        event: LifeEvent,
        rng: GameRandom
    ): Character {
        var updatedCharacter = character

        if (choice.relationshipEffect != 0) {
            updatedCharacter = applyTargetRelationshipEffect(
                updatedCharacter,
                event,
                choice.relationshipEffect
            )
        }

        if (EventRepository.STUDY_EFFORT_TAG in event.tags) {
            val effort = studyEffortFromChoice(choice)
            updatedCharacter = educationEngine.applyStudyEffort(updatedCharacter, effort, rng)
        }

        if (EventRepository.WORK_EFFORT_TAG in event.tags) {
            val effort = workEffortFromChoice(choice)
            updatedCharacter = careerEngine.applyWorkEffort(updatedCharacter, effort, rng)
        }

        if (choice.siblingRelationshipEffect != 0) {
            updatedCharacter = applySiblingRelationshipEffect(
                updatedCharacter,
                choice.siblingRelationshipEffect
            )
        }

        if (choice.familyRelationshipEffect != 0) {
            updatedCharacter = applyFamilyRelationshipEffect(
                updatedCharacter,
                choice.familyRelationshipEffect
            )
        }

        if (choice.spouseRelationshipEffect != 0) {
            updatedCharacter = relationshipEngine.applySpouseRelationshipEffect(
                updatedCharacter,
                choice.spouseRelationshipEffect
            )
        }

        if (choice.childRelationshipEffect != 0) {
            updatedCharacter = applyChildRelationshipEffect(
                updatedCharacter,
                choice.childRelationshipEffect
            )
        }

        if (choice.triggersHaveChild) {
            when (val birth = relationshipEngine.haveChild(updatedCharacter, rng)) {
                is HaveChildResult.Success -> updatedCharacter = birth.character
                HaveChildResult.NeedSpouse,
                HaveChildResult.InsufficientFunds -> Unit
            }
        }

        if (choice.triggersCrime != null) {
            updatedCharacter = applyCrimeChoice(updatedCharacter, choice.triggersCrime, rng)
        }

        if (choice.triggersIllnessRoll) {
            healthEngine.rollForIllness(updatedCharacter, rng)?.let { condition ->
                updatedCharacter = healthEngine.addCondition(updatedCharacter, condition)
            }
        }

        if (choice.doctorCareTier != null) {
            var doctorCharacter = updatedCharacter
            if (doctorCharacter.activeConditions.none { !it.treated }) {
                healthEngine.rollForIllness(doctorCharacter, rng)?.let { condition ->
                    doctorCharacter = healthEngine.addCondition(doctorCharacter, condition)
                }
            }
            val usePrivate = choice.doctorCareTier.equals("private", ignoreCase = true)
            updatedCharacter = when (
                val doctorResult = healthEngine.visitFirstUntreatedCondition(
                    doctorCharacter,
                    usePrivate,
                    rng
                )
            ) {
                is DoctorResult.Treated -> doctorResult.character
                is DoctorResult.Failed -> doctorResult.character
            }
        }

        if (choice.performanceEffect != 0) {
            updatedCharacter = careerEngine.applyPerformanceEffect(
                updatedCharacter,
                choice.performanceEffect
            )
        }

        if (choice.paroleEffect != 0) {
            updatedCharacter = crimeEngine.applyPrisonChoiceEffect(
                updatedCharacter,
                choice.paroleEffect
            )
        }

        if (choice.relocateToCountry != null) {
            val destination = com.maisha.game.data.CountryCatalog.getCountry(choice.relocateToCountry)
            updatedCharacter = relocationEngine.relocate(updatedCharacter, destination, rng = rng)
        }

        if (FlavorInterpolator.HOLIDAY_TAG in event.tags) {
            updatedCharacter = updatedCharacter.copy(lastHolidayAge = updatedCharacter.age)
        }

        if (choice.conditionEffect != 0) {
            updatedCharacter = if (choice.targetAssetType != null) {
                runCatching {
                    financeEngine.applyConditionToAssetType(
                        updatedCharacter,
                        AssetType.valueOf(choice.targetAssetType),
                        choice.conditionEffect
                    )
                }.getOrDefault(updatedCharacter)
            } else {
                financeEngine.applyConditionToFirstAsset(updatedCharacter, choice.conditionEffect)
            }
        }

        if (choice.forceConditionValue != null) {
            updatedCharacter = if (choice.targetAssetType != null) {
                runCatching {
                    financeEngine.setAssetConditionByType(
                        updatedCharacter,
                        AssetType.valueOf(choice.targetAssetType),
                        choice.forceConditionValue
                    )
                }.getOrDefault(updatedCharacter)
            } else {
                financeEngine.applyConditionToFirstAsset(
                    updatedCharacter,
                    choice.forceConditionValue - (updatedCharacter.assets.firstOrNull()?.condition ?: 0)
                )
            }
        }

        updatedCharacter = educationEngine.applyGpaEffect(updatedCharacter, choice.gpaEffect)

        if (choice.examPrepAction != null) {
            val prepChoice = runCatching {
                com.maisha.game.data.model.ExamPrepChoice.valueOf(choice.examPrepAction)
            }.getOrNull()
            if (prepChoice != null) {
                updatedCharacter = educationEngine.resolveExamWithPrepChoice(
                    updatedCharacter,
                    prepChoice,
                    rng
                )
            }
        }

        if (choice.expulsionHearingAction != null) {
            val hearingChoice = runCatching {
                com.maisha.game.data.model.ExpulsionHearingChoice.valueOf(choice.expulsionHearingAction)
            }.getOrNull()
            if (hearingChoice != null) {
                updatedCharacter = educationEngine.resolveExpulsionHearing(
                    updatedCharacter,
                    hearingChoice,
                    rng
                )
                if (hearingChoice == com.maisha.game.data.model.ExpulsionHearingChoice.DEFIANT) {
                    updatedCharacter = relationshipEngine.applyExpulsionFamilyEffect(updatedCharacter)
                }
            }
        }

        if (choice.universityMajor != null) {
            val major = runCatching {
                com.maisha.game.data.model.UniversityMajor.valueOf(choice.universityMajor)
            }.getOrNull()
            val funding = runCatching {
                com.maisha.game.data.model.UniversityFunding.valueOf(
                    choice.universityFunding ?: "LOAN"
                )
            }.getOrDefault(com.maisha.game.data.model.UniversityFunding.LOAN)
            if (major != null) {
                when (
                    val enrolled = educationEngine.enrollInUniversity(
                        updatedCharacter,
                        major,
                        funding,
                        rng = rng
                    )
                ) {
                    is EducationEngine.UniversityEnrollResult.Success ->
                        updatedCharacter = enrolled.character
                    EducationEngine.UniversityEnrollResult.ScholarshipDenied,
                    EducationEngine.UniversityEnrollResult.InsufficientFunds -> {
                        val fallback = educationEngine.enrollInUniversity(
                            updatedCharacter,
                            major,
                            com.maisha.game.data.model.UniversityFunding.LOAN,
                            rng = rng
                        )
                        if (fallback is EducationEngine.UniversityEnrollResult.Success) {
                            val reason = when (enrolled) {
                                EducationEngine.UniversityEnrollResult.ScholarshipDenied ->
                                    "Scholarship denied — enrolled on a student loan instead."
                                else ->
                                    "Not enough cash — enrolled on a student loan instead."
                            }
                            updatedCharacter = fallback.character.copy(
                                eventLog = EventLogCap.prepend(
                                    fallback.character.eventLog,
                                    reason
                                )
                            )
                        }
                    }
                    else -> Unit
                }
            }
        } else if (choice.universityCourse != null) {
            updatedCharacter = educationEngine.applyToUniversity(
                updatedCharacter,
                choice.universityCourse,
                rng = rng
            )
        }

        if (choice.careerTrackStart != null) {
            val track = runCatching {
                com.maisha.game.data.model.CareerTrack.valueOf(choice.careerTrackStart)
            }.getOrNull()
            if (track != null && track != com.maisha.game.data.model.CareerTrack.NONE) {
                updatedCharacter = careerEngine.startCareerTrack(updatedCharacter, track)
            }
            updatedCharacter = educationEngine.clearPendingCareerTrackOffer(updatedCharacter)
        }

        if (choice.officePoliticsAction != null) {
            val politics = runCatching {
                com.maisha.game.data.model.OfficePoliticsAction.valueOf(choice.officePoliticsAction)
            }.getOrNull()
            if (politics != null) {
                updatedCharacter = careerEngine.applyOfficePoliticsAction(updatedCharacter, politics)
            }
        }
        if (choice.fameEventAction != null) {
            val fameAction = runCatching {
                com.maisha.game.data.model.FameEventAction.valueOf(choice.fameEventAction)
            }.getOrNull()
            if (fameAction != null) {
                updatedCharacter = careerEngine.applyFameEventAction(updatedCharacter, fameAction)
            }
        }

        if (choice.triggersExpulsion && choice.expulsionHearingAction == null) {
            updatedCharacter = educationEngine.processExpulsion(updatedCharacter)
            updatedCharacter = relationshipEngine.applyExpulsionFamilyEffect(updatedCharacter)
        }

        if (choice.triggersDropout) {
            updatedCharacter = educationEngine.processDropout(updatedCharacter)
        }

        if (choice.economicShift != null) {
            updatedCharacter = financeEngine.applyEconomicShift(
                updatedCharacter,
                forced = choice.economicShift,
                rng = rng
            ).character
        }

        if (choice.portfolioReturnPercent != null) {
            updatedCharacter = financeEngine.applyPortfolioReturn(
                updatedCharacter,
                choice.portfolioReturnPercent
            )
        }

        if (choice.grantHeirloom != null) {
            updatedCharacter = financeEngine.grantHeirloom(updatedCharacter, choice.grantHeirloom, rng)
        }

        if (choice.followerEffect != 0 && updatedCharacter.socialMedia.hasAccount) {
            val newFollowers = (updatedCharacter.socialMedia.followers + choice.followerEffect)
                .coerceAtLeast(0)
            val isVerified = updatedCharacter.socialMedia.isVerified ||
                newFollowers >= SocialMediaEngine.VERIFIED_FOLLOWER_THRESHOLD
            updatedCharacter = updatedCharacter.copy(
                socialMedia = updatedCharacter.socialMedia.copy(
                    followers = newFollowers,
                    isVerified = isVerified
                )
            )
        }

        if (choice.businessValuationEffect != 0 || choice.businessRevenueEffect != 0) {
            updatedCharacter = businessEngine.applyBusinessEffects(
                updatedCharacter,
                choice.businessValuationEffect,
                choice.businessRevenueEffect
            )
        }

        if (choice.setsConsequenceFlag != null) {
            updatedCharacter = updatedCharacter.addConsequenceFlag(choice.setsConsequenceFlag)
        }
        if (choice.clearsConsequenceFlag != null) {
            updatedCharacter = updatedCharacter.removeConsequenceFlag(choice.clearsConsequenceFlag)
        }
        if (choice.parentalTrustEffect != 0) {
            updatedCharacter = updatedCharacter.copy(
                education = updatedCharacter.education.copy(
                    parentalTrust = (updatedCharacter.education.parentalTrust + choice.parentalTrustEffect)
                        .coerceIn(0, 100)
                )
            )
        }
        if (choice.aptitudeBoost != null) {
            val aptitude = runCatching {
                com.maisha.game.data.model.ChildhoodAptitude.valueOf(choice.aptitudeBoost)
            }.getOrNull()
            if (aptitude != null) {
                val current = updatedCharacter.education.childhoodAptitude
                val targetApt = if (current == com.maisha.game.data.model.ChildhoodAptitude.NONE) aptitude else current
                updatedCharacter = updatedCharacter.copy(
                    education = updatedCharacter.education.copy(
                        childhoodAptitude = targetApt,
                        aptitudeScore = (updatedCharacter.education.aptitudeScore + 15).coerceIn(0, 100)
                    )
                )
            }
        }

        if (choice.skillXp.isNotEmpty()) {
            updatedCharacter = skillEngine.grantSkillXpMap(updatedCharacter, choice.skillXp)
        }

        if (choice.schedules.isNotEmpty()) {
            updatedCharacter = enqueueScheduledEvents(updatedCharacter, event.id, choice.schedules, rng)
        }

        for (tag in event.tags) {
            if (tag.startsWith("add_trait_")) {
                val traitId = tag.removePrefix("add_trait_").uppercase()
                updatedCharacter = TraitEngine.grantTrait(updatedCharacter, traitId)
            } else if (tag.startsWith("remove_trait_")) {
                val traitId = tag.removePrefix("remove_trait_").uppercase()
                updatedCharacter = TraitEngine.loseTrait(updatedCharacter, traitId)
            }
        }

        val combinedStatEffects = if (choice.karmaEffect == 0) {
            choice.statEffects
        } else {
            choice.statEffects.toMutableMap().apply {
                this["karma"] = (this["karma"] ?: 0) + choice.karmaEffect
            }
        }
        val resolvedLogText = FlavorInterpolator.interpolate(choice.resultText, updatedCharacter, event)
        val updatedStats = updatedCharacter.stats.applyEffects(combinedStatEffects)
        val updatedLog = EventLogCap.prepend(updatedCharacter.eventLog, resolvedLogText)
        return updatedCharacter.copy(stats = updatedStats, eventLog = updatedLog)
    }

    private fun consumeDuePendingEvents(
        character: Character,
        triggeredEventIds: Set<String>,
        contentComfort: ContentComfortSettings,
        rng: GameRandom
    ): Pair<Character, List<LifeEvent>> {
        if (character.pendingEvents.isEmpty()) return character to emptyList()
        val (dueSpecs, remaining) = character.pendingEvents.partition { it.triggerAge <= character.age }
        if (dueSpecs.isEmpty()) return character to emptyList()

        val triggered = dueSpecs.mapNotNull { spec ->
            val p = spec.probability.coerceIn(0f, 1f)
            if (p < 1f && rng.nextFloat() > p) {
                null
            } else {
                eventRepository.resolveScheduledEvent(
                    pending = spec,
                    character = character,
                    usedIds = triggeredEventIds,
                    contentComfort = contentComfort
                )
            }
        }
        return character.copy(pendingEvents = remaining) to triggered
    }

    private fun enqueueScheduledEvents(
        character: Character,
        sourceEventId: String,
        specs: List<com.maisha.game.data.model.ScheduledEventSpec>,
        rng: GameRandom
    ): Character {
        if (specs.isEmpty()) return character
        val nextList = character.pendingEvents.toMutableList()
        for (spec in specs) {
            val minDelay = spec.minYears
            val maxDelay = spec.maxYears
            val delay = if (minDelay >= maxDelay) {
                minDelay
            } else {
                rng.nextInt(minDelay, maxDelay + 1)
            }
            val candidate = PendingScheduledEvent(
                eventId = spec.eventId,
                triggerAge = character.age + delay,
                sourceEventId = sourceEventId,
                probability = spec.probability.coerceIn(0f, 1f),
                hint = spec.hint
            )
            nextList.removeAll { it.eventId == candidate.eventId && it.sourceEventId == candidate.sourceEventId }
            nextList += candidate
        }
        return character.copy(pendingEvents = nextList)
    }

    private fun applyTargetRelationshipEffect(
        character: Character,
        event: LifeEvent,
        delta: Int
    ): Character {
        if (delta == 0) return character
        val resolved = TargetRoleResolver.resolveForEvent(character, event) ?: return character
        resolved.person?.let { targetPerson ->
            val index = character.family.indexOfFirst { it.id == targetPerson.id }
            if (index >= 0) {
                val updated = targetPerson.copy(
                    relationshipLevel = clampRelationshipLevel(targetPerson.relationshipLevel + delta)
                ).coerceRelationship()
                return character.copy(family = character.family.replaceAt(index, updated))
            }
        }
        if (resolved.canonicalRole == TargetRoleResolver.ROLE_BOSS) {
            val updatedBossRel = clampRelationshipLevel(character.career.bossRelationship + delta)
            val updatedRoster = character.career.workplaceRoster.map { member ->
                if (member.isSupervisor) {
                    member.copy(relationshipLevel = clampRelationshipLevel(member.relationshipLevel + delta))
                } else {
                    member
                }
            }
            return character.copy(
                career = character.career.copy(
                    bossRelationship = updatedBossRel,
                    workplaceRoster = updatedRoster
                )
            )
        }
        resolved.workplacePerson?.let { coworker ->
            val updatedRoster = character.career.workplaceRoster.map { member ->
                if (member.id == coworker.id) {
                    member.copy(relationshipLevel = clampRelationshipLevel(member.relationshipLevel + delta))
                } else {
                    member
                }
            }
            return character.copy(career = character.career.copy(workplaceRoster = updatedRoster))
        }
        if (resolved.canonicalRole == TargetRoleResolver.ROLE_RIVAL && character.socialEcosystem.activeFeuds.isNotEmpty()) {
            val feuds = character.socialEcosystem.activeFeuds.mapIndexed { idx, feud ->
                if (idx == 0) feud.copy(intensity = (feud.intensity - delta).coerceIn(0, 100)) else feud
            }
            return character.copy(socialEcosystem = character.socialEcosystem.copy(activeFeuds = feuds))
        }
        return character
    }

    /** Delegates to [CareerEngine]; rejects immediately if incarcerated. */
    fun applyForJob(character: Character, jobId: String): Pair<Character, CareerResult> {
        if (character.criminalRecord.currentlyIncarcerated) {
            return character to CareerResult.Rejected
        }
        return careerEngine.applyForJob(character, jobId)
    }

    /** Delegates to [CareerEngine.quitJob]. */
    fun quitJob(character: Character): Character {
        return careerEngine.quitJob(character)
    }

    /** Delegates to [CareerEngine.retire]. */
    fun retire(character: Character): RetirementResult {
        return careerEngine.retire(character)
    }

    /** Delegates to [CareerEngine.executeSideHustle]. */
    fun executeSideHustle(
        character: Character,
        hustleType: com.maisha.game.data.model.HustleType
    ): SideHustleResult = careerEngine.executeSideHustle(character, hustleType)

    /** Delegates to [RelationshipEngine.adoptPet]. */
    fun adoptPet(
        character: Character,
        species: com.maisha.game.data.model.PetSpecies,
        name: String
    ): AdoptPetResult = relationshipEngine.adoptPet(character, species, name)

    fun throwParty(character: Character, budget: Int): PartyResult =
        relationshipEngine.throwParty(character, budget)

    fun takeDrivingTest(character: Character): DrivingTestResult =
        educationEngine.takeDrivingTest(character)

    fun createSocialMediaAccount(character: Character): SocialMediaResult =
        socialMediaEngine.createAccount(character)

    fun deleteSocialMediaAccount(character: Character): SocialMediaResult =
        socialMediaEngine.deleteAccount(character)

    fun postSocialMediaContent(character: Character): SocialMediaResult =
        socialMediaEngine.postContent(character)

    fun monetizeSocialMediaAccount(character: Character): SocialMediaResult =
        socialMediaEngine.monetizeAccount(character)

    fun acceptBrandSponsorship(character: Character): SocialMediaResult =
        socialMediaEngine.acceptBrandSponsorship(character)

    fun collaborateWithCreator(character: Character): SocialMediaResult =
        socialMediaEngine.collaborateWithCreator(character)

    fun takeDigitalDetox(character: Character): SocialMediaResult =
        socialMediaEngine.takeDigitalDetox(character)

    fun handleSocialDrama(character: Character, apologize: Boolean): SocialMediaResult =
        socialMediaEngine.handleDrama(character, apologize)

    fun practiceSkill(
        character: Character,
        skillType: com.maisha.game.data.model.SkillType
    ): SkillResult = skillEngine.practiceSkill(character, skillType)

    fun takeMasterclass(
        character: Character,
        skillType: com.maisha.game.data.model.SkillType
    ): SkillResult = skillEngine.takeMasterclass(character, skillType)

    fun showcaseSkill(
        character: Character,
        skillType: com.maisha.game.data.model.SkillType
    ): SkillResult = skillEngine.showcaseSkill(character, skillType)

    fun masterclassCost(character: Character): Int = skillEngine.masterclassCost(character)

    fun adoptBucketGoal(character: Character, templateId: String): BucketAdoptResult =
        bucketListEngine.adopt(character, templateId)

    fun availableBucketTemplates(character: Character): List<BucketTemplate> =
        bucketListEngine.availableTemplates(character)

    fun startBusiness(
        character: Character,
        name: String,
        industry: com.maisha.game.data.model.BusinessIndustry,
        initialInvestment: Int
    ): BusinessResult = businessEngine.startBusiness(character, name, industry, initialInvestment)

    fun sellBusiness(character: Character, businessId: String): BusinessResult =
        businessEngine.sellBusiness(character, businessId)

    fun launchProductService(character: Character, businessId: String): BusinessResult =
        businessEngine.launchProductService(character, businessId)

    fun scaleExpandBusiness(character: Character, businessId: String): BusinessResult =
        businessEngine.scaleExpand(character, businessId)

    fun pivotBusiness(
        character: Character,
        businessId: String,
        newIndustry: com.maisha.game.data.model.BusinessIndustry
    ): BusinessResult = businessEngine.pivotBusiness(character, businessId, newIndustry)

    fun raiseCapital(character: Character, businessId: String): BusinessResult =
        businessEngine.raiseCapital(character, businessId)

    fun liquidateBusiness(character: Character, businessId: String): BusinessResult =
        businessEngine.liquidateBusiness(character, businessId)

    fun hireFamilyMemberIntoBusiness(
        character: Character,
        businessId: String,
        personId: String
    ): BusinessResult = businessEngine.hireFamilyMember(character, businessId, personId)

    fun previewAnnualCashFlow(character: Character) =
        financeEngine.computeAnnualCashFlow(character)

    fun businessInvestmentTiers(character: Character): List<Int> =
        businessEngine.investmentTiers(character)

    /** Voluntary school leave — delegates to [EducationEngine.processDropout]. */
    fun dropOut(character: Character): Character {
        return educationEngine.processDropout(character)
    }

    /** Delegates to [CareerEngine.getEligibleJobs]. */
    fun getEligibleJobs(character: Character) = careerEngine.getEligibleJobs(character)

    fun renewVisa(character: Character): VisaRenewalResult =
        relocationEngine.renewVisa(character)

    fun applyForCitizenship(character: Character): CitizenshipApplicationResult =
        relocationEngine.applyForCitizenship(character)

    fun relocateToCountry(character: Character, countryCode: String): Character {
        val destination = com.maisha.game.data.CountryCatalog.getCountry(countryCode)
        return relocationEngine.relocate(character, destination, chargeFee = true)
    }

    fun canRelocate(character: Character): Boolean = relocationEngine.canRelocate(character)

    fun relocationFee(character: Character): Int = relocationEngine.relocationFee(character)

    fun canAffordRelocation(character: Character): Boolean = relocationEngine.canAffordRelocation(character)

    fun launchCampaign(
        character: Character,
        office: com.maisha.game.data.model.PoliticalOffice,
        investment: Int
    ): CampaignResult = politicsEngine.launchCampaign(character, office, investment)

    fun startCampaignRun(
        character: Character,
        office: com.maisha.game.data.model.PoliticalOffice,
        agenda: com.maisha.game.data.model.CampaignAgenda,
        investment: Int
    ): CampaignResult = politicsEngine.startCampaignRun(character, office, agenda, investment)

    fun holdCampaignRally(character: Character): CampaignResult =
        politicsEngine.holdCampaignRally(character)

    fun fundraiseCampaign(character: Character): CampaignResult =
        politicsEngine.fundraiseCampaign(character)

    fun resolveElection(character: Character): CampaignResult =
        politicsEngine.resolveElection(character)

    fun deliverStateAddress(character: Character): CampaignResult =
        politicsEngine.deliverStateAddress(character)

    fun enactSignatureReform(
        character: Character,
        agenda: com.maisha.game.data.model.CampaignAgenda
    ): CampaignResult = politicsEngine.enactSignatureReform(character, agenda)

    fun handlePoliticalScandal(character: Character, coverUp: Boolean): CampaignResult =
        politicsEngine.handlePoliticalScandal(character, coverUp)

    fun resignFromPoliticalOffice(character: Character, reason: String): Character =
        politicsEngine.resignFromOffice(character, reason)

    fun passTaxPolicy(
        character: Character,
        type: com.maisha.game.data.model.TaxPolicyType
    ): FinanceEngine.TaxPolicyResult = financeEngine.passTaxPolicy(character, type)

    fun rentOutProperty(character: Character, assetId: String): FinanceEngine.RentalResult =
        financeEngine.rentOutProperty(character, assetId)

    fun evictTenant(character: Character, assetId: String): FinanceEngine.RentalResult =
        financeEngine.evictTenant(character, assetId)

    /** Delegates to [FinanceEngine.purchaseAsset]. */
    fun purchaseAsset(character: Character, catalogId: String, paintVariant: Int = -1): PurchaseResult {
        return financeEngine.purchaseAsset(character, catalogId, paintVariant = paintVariant)
    }

    /** Delegates to [FinanceEngine.purchaseWithMortgage]. */
    fun purchaseWithMortgage(
        character: Character,
        catalogId: String,
        downPaymentPercent: Int = 20,
        termYears: Int = 30,
        paintVariant: Int = -1
    ): FinanceEngine.MortgagePurchaseResult =
        financeEngine.purchaseWithMortgage(character, catalogId, downPaymentPercent, termYears, paintVariant = paintVariant)

    /** Delegates to [FinanceEngine.sellAsset]. */
    fun investFunds(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.investFunds(character, amount)

    fun withdrawFunds(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.withdrawFunds(character, amount)

    fun depositSavings(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.depositSavings(character, amount)

    fun withdrawSavings(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.withdrawSavings(character, amount)

    fun depositJuniorTrust(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.depositJuniorTrust(character, amount)

    fun depositCountryInstrument(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.depositCountryInstrument(character, amount)

    fun withdrawCountryInstrument(character: Character, amount: Int): FinanceEngine.InvestmentResult =
        financeEngine.withdrawCountryInstrument(character, amount)

    fun remitMoneyHome(character: Character, amount: Int): FinanceEngine.RemittanceResult =
        financeEngine.remitMoneyHome(character, amount)

    fun setLivingStandard(
        character: Character,
        standard: com.maisha.game.data.model.LivingStandard
    ): Character = financeEngine.setLivingStandard(character, standard)

    fun setPortfolioAllocation(
        character: Character,
        allocation: com.maisha.game.data.model.PortfolioAllocation
    ): Character = financeEngine.setPortfolioAllocation(character, allocation)

    fun takeLicenseExam(
        character: Character,
        license: com.maisha.game.data.model.CareerLicense
    ): LicenseExamResult = careerEngine.takeLicenseExam(character, license)

    fun earnAdultSecondaryDiploma(character: Character): AdultEducationResult =
        educationEngine.earnAdultSecondaryDiploma(character)

    fun earnTradeCertificate(
        character: Character,
        certificate: com.maisha.game.data.model.TradeCertificate
    ): AdultEducationResult = educationEngine.earnTradeCertificate(character, certificate)

    fun setPlannedWorkEffort(character: Character, effort: WorkEffort): Character =
        careerEngine.setPlannedWorkEffort(character, effort)

    fun selectCareerBranch(character: Character, branchId: String): Character =
        careerEngine.selectCareerBranch(character, branchId)

    fun trainCompetency(
        character: Character,
        action: com.maisha.game.data.model.TrainingActionType,
        focusCompetency: com.maisha.game.data.model.CompetencyType? = null
    ): com.maisha.game.domain.career.TrainingResult =
        careerEngine.trainCompetency(character, action, focusCompetency)

    fun performOfficeAction(
        character: Character,
        action: com.maisha.game.data.model.OfficeAction
    ): OfficeActionResult = careerEngine.performOfficeAction(character, action)

    fun workHarder(character: Character): OfficeActionResult =
        careerEngine.workHarder(character)

    fun slackOff(character: Character): OfficeActionResult =
        careerEngine.slackOff(character)

    fun askForPromotion(character: Character): OfficeActionResult =
        careerEngine.askForPromotion(character)

    fun ensureWorkplaceRoster(character: Character): Character =
        careerEngine.ensureWorkplaceRoster(character)

    fun handleWorkplaceAction(
        character: Character,
        personId: String,
        action: com.maisha.game.data.model.WorkplaceAction
    ): Pair<Character, WorkplaceActionResult> =
        careerEngine.handleWorkplaceAction(character, personId, action)

    fun workPipDeliverable(character: Character): Pair<Character, WorkplaceActionResult> =
        careerEngine.workPipDeliverable(character)

    fun rebutPipWithHR(character: Character): Pair<Character, WorkplaceActionResult> =
        careerEngine.rebutPipWithHR(character)

    fun leadClubStrategy(character: Character): ClubActivityResult =
        educationEngine.leadClubStrategy(character)

    fun mentorClubJunior(character: Character): ClubActivityResult =
        educationEngine.mentorClubJunior(character)

    fun setPlannedStudyEffort(character: Character, effort: StudyEffort): Character =
        educationEngine.setPlannedStudyEffort(character, effort)

    fun practicePassion(
        character: Character,
        chosenTrack: com.maisha.game.data.model.ChildhoodAptitude? = null
    ): ChildhoodAptitudeResult = educationEngine.practicePassion(character, chosenTrack)

    fun performStudySession(character: Character): StudySessionResult {
        if (!educationEngine.isEnrolled(character) ||
            character.criminalRecord.currentlyIncarcerated ||
            character.criminalRecord.awaitingTrial
        ) {
            return StudySessionResult.Ineligible
        }
        val activeRng = GameRandom.forCharacter(character)
        val stage = character.education.stage
        val withEffort = educationEngine.setPlannedStudyEffort(character, StudyEffort.HARD)
        val updated = when (stage) {
            SchoolStage.UNIVERSITY -> {
                val traitMod = TraitEngine.modifiersFor(withEffort)
                val smartsDelta = EffortResolver.studySmartsDelta(StudyEffort.HARD) + traitMod.studySmartsDelta
                val happinessDelta = EffortResolver.studyHappinessDelta(StudyEffort.HARD)
                withEffort.copy(
                    stats = withEffort.stats.copy(
                        smarts = clampStat(withEffort.stats.smarts + smartsDelta),
                        happiness = clampStat(withEffort.stats.happiness + happinessDelta)
                    ),
                    eventLog = EventLogCap.prepend(
                        withEffort.eventLog,
                        "You crammed hard for upcoming exams."
                    )
                )
            }
            else -> educationEngine.applyStudyEffort(withEffort, StudyEffort.HARD, activeRng)
        }
        return StudySessionResult.Success(GameRandom.stamp(updated, activeRng))
    }

    fun joinSchoolClub(character: Character, club: com.maisha.game.data.model.SchoolClub): Character =
        educationEngine.joinSchoolClub(character, club)

    fun performClubActivity(
        character: Character,
        intensity: ClubPracticeIntensity = ClubPracticeIntensity.NORMAL
    ): ClubActivityResult =
        educationEngine.performClubActivity(character, intensity)

    fun claimClubMajorEvent(character: Character): ClubActivityResult =
        educationEngine.claimClubMajorEvent(character)

    fun hostClubFundraiser(character: Character): ClubActivityResult =
        educationEngine.hostClubFundraiser(character)

    fun challengeRivalSchool(character: Character): ClubActivityResult =
        educationEngine.challengeRivalSchool(character)

    fun leaveSchoolClub(character: Character): Character =
        educationEngine.leaveSchoolClub(character, fired = false)

    fun enrollInUniversity(
        character: Character,
        major: com.maisha.game.data.model.UniversityMajor,
        funding: com.maisha.game.data.model.UniversityFunding
    ): EducationEngine.UniversityEnrollResult =
        educationEngine.enrollInUniversity(character, major, funding)

    fun performCampusJob(character: Character): EducationEngine.UniversityActionResult =
        educationEngine.performCampusJob(character)

    fun performInternship(character: Character): EducationEngine.UniversityActionResult =
        educationEngine.performInternship(character)

    fun performCampusMixer(character: Character): EducationEngine.UniversityActionResult =
        educationEngine.performCampusMixer(character)

    fun performProfessorOfficeHours(character: Character): EducationEngine.UniversityActionResult =
        educationEngine.performProfessorOfficeHours(character)

    fun performExamAllNighter(character: Character): EducationEngine.UniversityActionResult =
        educationEngine.performExamAllNighter(character)

    fun performCampusRivalryPrank(character: Character): EducationEngine.UniversityActionResult =
        educationEngine.performCampusRivalryPrank(character)

    fun repayStudentLoan(
        character: Character,
        amount: Int
    ): FinanceEngine.StudentLoanRepayResult =
        financeEngine.repayStudentLoan(character, amount)

    fun drawCreditLine(
        character: Character,
        amount: Int
    ): FinanceEngine.CreditActionResult =
        financeEngine.drawCreditLine(character, amount)

    fun repayCreditLine(
        character: Character,
        amount: Int
    ): FinanceEngine.CreditActionResult =
        financeEngine.repayCreditLine(character, amount)

    fun declareBankruptcy(character: Character): FinanceEngine.CreditActionResult =
        financeEngine.declareBankruptcy(character)

    fun payOffMortgage(character: Character, assetId: String): Character =
        financeEngine.payOffMortgage(character, assetId)

    fun resolveExpulsionHearing(
        character: Character,
        choice: com.maisha.game.data.model.ExpulsionHearingChoice
    ): Character = educationEngine.resolveExpulsionHearing(character, choice)

    fun serveDetention(character: Character): SchoolDisciplineResult =
        educationEngine.serveDetention(character)

    fun apologizeToPrincipal(character: Character): SchoolDisciplineResult =
        educationEngine.apologizeToPrincipal(character)

    fun performSchoolActivity(
        character: Character,
        activity: com.maisha.game.data.model.SchoolActivity,
        targetPersonId: String? = null
    ): SchoolActionResult = educationEngine.performSchoolActivity(character, activity, targetPersonId)

    fun availableSchoolActivities(character: Character): List<com.maisha.game.data.model.SchoolActivity> =
        educationEngine.availableSchoolActivities(character)

    fun handleSchoolPersonInteraction(
        character: Character,
        personId: String,
        action: com.maisha.game.data.model.SchoolPersonAction
    ): SchoolInteractionResult = educationEngine.handleSchoolPersonInteraction(character, personId, action)

    fun schoolGiftCost(character: Character): Int = educationEngine.schoolGiftCost(character)

    fun performExamPrepAction(
        character: Character,
        choice: com.maisha.game.data.model.ExamPrepChoice
    ): ExamPrepResult = educationEngine.performExamPrepAction(character, choice)

    fun examPreparednessPercent(character: Character): Int =
        educationEngine.examPreparednessPercent(character)

    fun refreshExamSchedule(character: Character): Character =
        educationEngine.refreshExamSchedule(character)

    fun calculateExamPassChance(character: Character): Float =
        educationEngine.calculateExamPassChance(character)

    fun exploreChildhoodAptitude(
        character: Character,
        aptitude: com.maisha.game.data.model.ChildhoodAptitude
    ): ChildhoodAptitudeResult = educationEngine.exploreChildhoodAptitude(character, aptitude)

    fun joinSchoolClique(
        character: Character,
        targetClique: com.maisha.game.data.model.SchoolClique
    ): SchoolActionResult = educationEngine.joinClique(character, targetClique)

    fun mingleWithSchoolClique(character: Character): SchoolActionResult =
        educationEngine.mingleWithClique(character)

    fun requestCurfewExtension(character: Character): Pair<Character, String> =
        educationEngine.requestCurfewExtension(character)

    fun startCareerTrack(character: Character, track: com.maisha.game.data.model.CareerTrack): Character {
        val started = careerEngine.startCareerTrack(character, track)
        return if (
            started.career.careerTrack == track &&
            started.education.pendingCareerTrackOffer
        ) {
            educationEngine.clearPendingCareerTrackOffer(started)
        } else {
            started
        }
    }

    fun practiceCareerTrack(character: Character): CareerTrackPracticeResult =
        careerEngine.practiceCareerTrack(character)

    fun trainTalent(
        character: Character,
        training: com.maisha.game.data.model.TalentTraining
    ): TalentTrainingResult = careerEngine.trainTalent(character, training)

    fun signEndorsementDeal(character: Character): EndorsementResult =
        careerEngine.signEndorsementDeal(character)

    fun dropEndorsementDeal(character: Character): Character =
        careerEngine.dropEndorsementDeal(character)

    fun leaveCareerTrack(character: Character): Character =
        careerEngine.leaveCareerTrack(character)

    fun performPrisonActivity(
        character: Character,
        activity: com.maisha.game.data.model.PrisonActivity
    ): PrisonActivityResult = crimeEngine.performPrisonActivity(character, activity)

    fun updateWill(character: Character, will: Map<String, Int>?): Character {
        if (will == null) {
            return character.copy(will = null)
        }
        require(legacyEngine.isValidWill(character, will)) {
            "Will shares must total exactly 100% among living beneficiaries and optional charity."
        }
        val estateNetWorth = calculateNetWorth(character)
        val grudgeThreshold = EconomyScaler.scaleAmount(WILL_GRUDGE_MIN_NET_WORTH_KENYA, character.countryCode)
        val charityPct = (will[LegacyEngine.WILL_CHARITY_KEY] ?: 0).coerceIn(0, 100)
        if (estateNetWorth < grudgeThreshold) {
            val withCharityLog = if (charityPct > 0) {
                character.copy(
                    will = will,
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "Updated your will: pledged $charityPct% to civic charity."
                    )
                )
            } else {
                character.copy(will = will)
            }
            return withCharityLog
        }

        val disinheritedNames = mutableListOf<String>()
        val updatedFamily = character.family.map { person ->
            val isAdultHeir = person.alive && (
                person.relation == RelationType.SPOUSE ||
                    (person.relation == RelationType.CHILD && person.age >= 18)
                )
            val share = will[person.id] ?: 0
            if (isAdultHeir && share == 0) {
                disinheritedNames += person.name
                val updatedMilestones = RelationshipMilestoneCap.trim(
                    person.milestones + RelationshipMilestone.fromKind(
                        age = character.age,
                        kind = MilestoneKind.GRUDGE,
                        subjectName = character.name
                    )
                )
                person.copy(
                    relationshipLevel = clampRelationshipLevel(
                        person.relationshipLevel - WILL_DISINHERIT_BOND_PENALTY
                    ),
                    milestones = updatedMilestones
                ).coerceRelationship()
            } else {
                person
            }
        }
        var updatedLog = character.eventLog
        if (disinheritedNames.isNotEmpty()) {
            updatedLog = EventLogCap.prepend(
                updatedLog,
                "${disinheritedNames.joinToString(", ")} discovered they were excluded from your will and grew resentful."
            )
        }
        return character.copy(
            will = will,
            family = updatedFamily,
            eventLog = updatedLog
        )
    }

    fun willBeneficiaries(character: Character) = legacyEngine.willBeneficiaries(character)

    fun sellAsset(character: Character, assetId: String): Character {
        return financeEngine.sellAsset(character, assetId)
    }

    /** Marks or unmarks a home or land parcel as preserved ancestral Family Estate. */
    fun designateFamilyEstate(character: Character, assetId: String): Character =
        financeEngine.designateFamilyEstate(character, assetId)

    /** Pure-Kotlin Generations Sustained score used for leaderboard updates. */
    fun generationsSustainedScore(character: Character): Int =
        legacyEngine.generationsSustainedScore(character)

    /** Delegates to [FinanceEngine.repairAsset]. */
    fun repairAsset(character: Character, assetId: String): RepairResult {
        return financeEngine.repairAsset(character, assetId)
    }

    fun prepayMortgagePrincipal(character: Character, assetId: String, amount: Int): Character =
        financeEngine.prepayMortgagePrincipal(character, assetId, amount)

    fun serviceAsset(character: Character, assetId: String): Character =
        financeEngine.serviceAsset(character, assetId)

    /** Delegates to [FinanceEngine.calculateNetWorth]. */
    fun calculateNetWorth(character: Character): Int {
        return financeEngine.calculateNetWorth(character)
    }

    /** Delegates to [RelationshipEngine.progressRelationship]. */
    fun interactWithFamilyMember(
        character: Character,
        personId: String,
        interactionType: InteractionType,
        giftTier: GiftTier? = null
    ): FamilyInteractionResult {
        return relationshipEngine.progressRelationship(character, personId, interactionType, giftTier)
    }

    /** Delegates to [RelationshipEngine.findDatingProspects]. */
    fun findDatingProspects(character: Character) =
        relationshipEngine.findDatingProspects(character)

    fun findMatchmakerCandidates(
        character: Character,
        minAge: Int,
        maxAge: Int,
        wealthTier: Int
    ) = relationshipEngine.findMatchmakerCandidates(character, minAge, maxAge, wealthTier)

    fun matchmakerCost(character: Character): Int =
        relationshipEngine.matchmakerCost(character)

    /** Delegates to [RelationshipEngine.startDating]. */
    fun startDating(character: Character, prospect: Person): StartDatingResult =
        relationshipEngine.startDating(character, prospect)

    fun makeRelationshipExclusive(character: Character, personId: String) =
        relationshipEngine.makeRelationshipExclusive(character, personId)

    /** Delegates to [RelationshipEngine.proposeMarriage]. */
    fun proposeMarriage(
        character: Character,
        personId: String,
        signPrenup: Boolean = false,
        venueTier: com.maisha.game.data.model.WeddingVenueTier = com.maisha.game.data.model.WeddingVenueTier.LOCAL_VENUE
    ) = relationshipEngine.proposeMarriage(character, personId, signPrenup, venueTier)

    /** Delegates to [RelationshipEngine.adoptChild]. */
    fun adoptChild(character: Character): AdoptChildResult =
        relationshipEngine.adoptChild(character)

    /** Delegates to [CareerEngine.workPartTime]. */
    fun workPartTime(character: Character, job: com.maisha.game.data.model.PartTimeJob): PartTimeJobResult =
        careerEngine.workPartTime(character, job)

    fun quitPartTimeJob(character: Character): QuitPartTimeResult =
        careerEngine.quitPartTimeJob(character)

    fun restToRecoverEnergy(character: Character): StudentEnergyRestResult =
        careerEngine.restToRecoverEnergy(character)

    /** Delegates to [FinanceEngine.renovateAsset]. */
    fun renovateAsset(character: Character, assetId: String): RenovateResult =
        financeEngine.renovateAsset(character, assetId)

    /** Delegates to [FinanceEngine.setPortfolioStrategy]. */
    fun setPortfolioStrategy(
        character: Character,
        strategy: com.maisha.game.data.model.PortfolioStrategy
    ): Character = financeEngine.setPortfolioStrategy(character, strategy)

    /** Delegates to [CrimeEngine.requestExpungement]. */
    fun requestExpungement(character: Character): ExpungementResult =
        crimeEngine.requestExpungement(character)

    /** Delegates to [RelationshipEngine.breakUpOrDivorce]. */
    fun breakUpOrDivorce(character: Character, personId: String): BreakUpResult =
        relationshipEngine.breakUpOrDivorce(character, personId)

    /** Delegates to [RelationshipEngine.haveChild]. */
    fun haveChild(character: Character): HaveChildResult =
        relationshipEngine.haveChild(character)

    fun seekFriendship(character: Character): SeekFriendshipResult =
        relationshipEngine.seekFriendship(character)

    fun careForPet(character: Character, petId: String, action: PetCareAction): PetCareResult =
        relationshipEngine.careForPet(character, petId, action)

    fun firstDateCost(character: Character): Int = relationshipEngine.firstDateCost(character)

    fun childHospitalCost(character: Character): Int = relationshipEngine.childHospitalCost(character)

    fun divorceSettlementCost(character: Character): Int =
        relationshipEngine.divorceSettlementCost(character)

    fun dateNightCost(character: Character): Int = relationshipEngine.dateNightCost(character)

    fun seekFriendshipCost(character: Character): Int =
        relationshipEngine.seekFriendshipCost(character)

    fun petFeedCost(character: Character): Int = relationshipEngine.petFeedCost(character)

    fun petVetCost(character: Character): Int = relationshipEngine.petVetCost(character)

    fun canSeekFriendship(character: Character): Boolean =
        relationshipEngine.canSeekFriendship(character)

    /** Delegates to [RelationshipEngine.applyLegacyFamilyMilestones]. */
    fun applyLegacyFamilyMilestones(character: Character): Character =
        relationshipEngine.applyLegacyFamilyMilestones(character)

    /** Delegates to [CrimeEngine.attemptCrime]. */
    fun attemptCrime(character: Character, crimeType: com.maisha.game.data.model.CrimeType): CrimeResult =
        crimeEngine.attemptCrime(character, crimeType)

    fun attemptTargetedCrime(character: Character, target: com.maisha.game.data.model.CrimeTarget): CrimeResult =
        crimeEngine.attemptTargetedCrime(character, target)

    fun startCrimePushLuck(
        character: Character,
        crimeType: com.maisha.game.data.model.CrimeType?,
        target: com.maisha.game.data.model.CrimeTarget? = null
    ): CrimePushLuckSession = miniChallengeEngine.startCrimePushLuck(character, crimeType, target)

    fun resolvePushLuckStep(
        character: Character,
        session: CrimePushLuckSession,
        action: PushLuckAction
    ): PushLuckStepResult = miniChallengeEngine.resolvePushLuckStep(character, session, action)

    fun pickExamQuestion(age: Int, seed: Int? = null): ExamQuestion =
        miniChallengeEngine.pickExamQuestion(age, seed)

    fun evaluateExamFocus(
        character: Character,
        tactic: ExamFocusTactic,
        rapidResponseBonus: Boolean = false,
        questionCorrect: Boolean? = null
    ): ExamFocusResult = miniChallengeEngine.evaluateExamFocus(character, tactic, rapidResponseBonus, questionCorrect)

    fun pickExamSprintQuestions(age: Int, seed: Int? = null, count: Int = MomentTuning.EXAM_SPRINT_QUESTIONS): List<ExamQuestion> =
        miniChallengeEngine.pickExamSprintQuestions(age, seed, count)

    // --- Moments (skill-based scenes): decisions are pure in MomentEngine, effects delegate to engines ---

    /** Result of concluding a [MomentKind.JOB_INTERVIEW] Moment. */
    data class InterviewMomentOutcome(
        val session: com.maisha.game.data.model.JobInterviewSession,
        val character: Character,
        val result: CareerResult
    )

    fun drivingTestEligibility(character: Character): DrivingTestResult? =
        educationEngine.drivingTestEligibility(character)

    fun datingEligibility(character: Character): StartDatingResult? =
        relationshipEngine.datingEligibility(character)

    fun completeInterviewMoment(
        character: Character,
        session: com.maisha.game.data.model.JobInterviewSession,
        input: InterviewInput?,
        result: MomentResult
    ): InterviewMomentOutcome {
        val concluded = MomentEngine.concludeInterview(session, input, result)
        val (updated, careerResult) = careerEngine.hireFromInterview(
            character,
            concluded,
            startingPerformanceBonus = MomentEngine.interviewStartingPerformanceBonus(result)
        )
        return InterviewMomentOutcome(concluded, updated, careerResult)
    }

    fun completeDrivingMoment(character: Character, result: MomentResult): DrivingTestResult {
        val passed = MomentEngine.drivingPassed(result)
        return educationEngine.finalizeDrivingTest(
            character = character,
            passed = passed,
            happinessDelta = MomentEngine.drivingHappinessDelta(passed)
        )
    }

    fun completeExamSprintMoment(result: MomentResult): ExamFocusResult =
        MomentEngine.examSprintResult(result)

    fun completeHaggleMoment(
        character: Character,
        catalogId: String,
        result: MomentResult,
        paintVariant: Int = -1
    ): PurchaseResult =
        financeEngine.purchaseAssetWithDiscount(
            character = character,
            assetCatalogId = catalogId,
            discountPercent = MomentEngine.haggleDiscountPercent(result),
            paintVariant = paintVariant
        )

    fun completeDatingBanterMoment(character: Character, prospect: Person, result: MomentResult): StartDatingResult {
        val roll = GameRandom.forCharacter(character).nextFloat()
        val accepted = MomentEngine.banterAccepted(result, roll)
        return relationshipEngine.finalizeDatingBanter(
            character = character,
            prospect = prospect,
            accepted = accepted,
            relationshipBonus = if (accepted) MomentEngine.banterRelationshipBonus(result) else 0,
            happinessDelta = MomentEngine.banterHappinessDelta(accepted)
        )
    }

    fun completePitchMoment(character: Character, businessId: String, result: MomentResult): BusinessResult =
        businessEngine.raiseCapitalWithPitch(character, businessId, result.score, result.autoResolved)

    fun resolvePushLuckStepWithNerve(
        character: Character,
        session: CrimePushLuckSession,
        action: PushLuckAction,
        nerveBonus: Boolean
    ): PushLuckStepResult = miniChallengeEngine.resolvePushLuckStep(
        character = character,
        session = session,
        action = action,
        nerveTimingBonus = nerveBonus
    )

    fun estimateNegotiationSuccessChance(
        character: Character,
        challenge: NegotiationChallenge,
        tactic: NegotiationTactics,
        requestedAskPercent: Int = 8,
        rapportBoosted: Boolean = false
    ): Int = miniChallengeEngine.estimateNegotiationSuccessChance(
        character, challenge, tactic, requestedAskPercent, rapportBoosted
    )

    fun evaluateNegotiation(
        character: Character,
        challenge: NegotiationChallenge,
        tactic: NegotiationTactics,
        requestedAskPercent: Int = 8,
        rapportBoosted: Boolean = false
    ): NegotiationOutcome = miniChallengeEngine.evaluateNegotiation(
        character, challenge, tactic, requestedAskPercent, rapportBoosted
    )

    fun startPrisonBreakSession(character: Character): PrisonBreakSession =
        miniChallengeEngine.startPrisonBreakSession(character)

    fun stepPrisonBreak(
        character: Character,
        session: PrisonBreakSession,
        targetRow: Int,
        targetCol: Int
    ): PrisonBreakStepResult = miniChallengeEngine.stepPrisonBreak(character, session, targetRow, targetCol)

    fun caseCrimeTarget(character: Character, target: com.maisha.game.data.model.CrimeTarget): Character =
        crimeEngine.caseTarget(character, target)

    fun layLowCrime(character: Character): Character =
        crimeEngine.layLow(character)

    fun bribeInformantCrime(character: Character): Character =
        crimeEngine.bribeInformant(character)

    /** Delegates to [CrimeEngine.goToTrial]. */
    fun postBail(character: Character): CrimeEngine.BailResult =
        crimeEngine.postBail(character)

    fun goToTrial(
        character: Character,
        lawyerTier: com.maisha.game.data.model.LawyerTier,
        strategy: com.maisha.game.data.model.TrialDefenseStrategy =
            com.maisha.game.data.model.TrialDefenseStrategy.PLEAD_NOT_GUILTY
    ): TrialResult = crimeEngine.goToTrial(
        character = character,
        lawyerTier = lawyerTier,
        netWorth = financeEngine.calculateNetWorth(character),
        strategy = strategy
    )

    fun lawyerFee(
        character: Character,
        lawyerTier: com.maisha.game.data.model.LawyerTier
    ): Int = crimeEngine.lawyerFee(
        lawyerTier = lawyerTier,
        netWorth = financeEngine.calculateNetWorth(character)
    )

    fun canAffordLawyer(
        character: Character,
        lawyerTier: com.maisha.game.data.model.LawyerTier
    ): Boolean = crimeEngine.canAffordLawyer(
        character = character,
        lawyerTier = lawyerTier,
        netWorth = financeEngine.calculateNetWorth(character)
    )

    /** Delegates to [HealthEngine.visitDoctor]. */
    fun visitDoctor(
        character: Character,
        conditionId: String,
        usePrivateCare: Boolean
    ): DoctorResult = healthEngine.visitDoctor(character, conditionId, usePrivateCare)

    /** Delegates to [HealthEngine.visitDoctor] with [CareTier]. */
    fun visitDoctor(
        character: Character,
        conditionId: String,
        careTier: com.maisha.game.data.model.CareTier
    ): DoctorResult = healthEngine.visitDoctor(character, conditionId, careTier)

    /** Toggles a recurring lifestyle subscription on or off. */
    fun setLifestyleOption(
        character: Character,
        option: LifestyleOption,
        enabled: Boolean
    ): Character = healthEngine.setLifestyleOption(character, option, enabled)

    private fun applyCrimeChoice(
        character: Character,
        crimeTypeName: String,
        rng: GameRandom
    ): Character {
        val crimeType = runCatching {
            com.maisha.game.data.model.CrimeType.valueOf(crimeTypeName.uppercase())
        }.getOrNull() ?: return character
        return when (val result = crimeEngine.attemptCrime(character, crimeType, rng)) {
            is CrimeResult.Success -> result.character.copy(
                eventLog = EventLogCap.prepend(
                    result.character.eventLog,
                    "Got away with ${crimeType.name.lowercase()} and gained " +
                        "${formatMoney(result.moneyGained, result.character.countryCode)}."
                )
            )
            is CrimeResult.Caught -> result.character
        }
    }

    /**
     * Organic avatar changes: senior graying/wrinkles, teen style shifts, adult facial hair.
     */
    private fun applyAvatarVisualEvolution(
        character: Character,
        previousAge: Int,
        rng: GameRandom
    ): Character {
        val previousStage = ageStageFor(previousAge)
        val stage = ageStageFor(character.age)
        var config = character.avatarConfig

        if (previousStage != AgeStage.SENIOR && stage == AgeStage.SENIOR) {
            config = config.copy(
                hairColor = AvatarConfig.GRAY_HAIR_COLOR_INDEX,
                agingDetails = AgingDetails.WRINKLES_AND_GRAYING
            )
        }

        if (previousStage == AgeStage.CHILD && stage == AgeStage.TEEN &&
            rng.nextFloat() < TEEN_HAIRSTYLE_CHANGE_CHANCE
        ) {
            config = config.copy(hairStyle = rng.nextInt(AvatarConfig.HAIR_STYLE_COUNT))
        }

        if (character.gender == Gender.MALE &&
            config.facialHair == null &&
            stage in listOf(AgeStage.TEEN, AgeStage.ADULT) &&
            character.age >= FACIAL_HAIR_MIN_AGE &&
            rng.nextFloat() < FACIAL_HAIR_GROWTH_CHANCE
        ) {
            config = config.copy(facialHair = FacialHairStyle.entries.pickRandom(rng))
        }

        return if (config == character.avatarConfig) character
        else character.copy(avatarConfig = config)
    }

    /** Equips glasses when the character has untreated Poor Eyesight. */
    private fun applyAvatarHealthVisuals(character: Character): Character {
        val hasPoorEyesight = character.activeConditions.any {
            !it.treated &&
                it.name.equals(HealthEngine.POOR_EYESIGHT_CONDITION, ignoreCase = true)
        }
        if (!hasPoorEyesight) return character
        if (character.avatarConfig.eyewear != null) return character
        return character.copy(
            avatarConfig = character.avatarConfig.copy(eyewear = EyewearStyle.GLASSES)
        )
    }

    private fun processEducationProgression(
        character: Character,
        preStage: SchoolStage,
        rng: GameRandom
    ): Character {
        val stage = character.education.stage
        if (character.education.expelled) return character

        return when (stage) {
            SchoolStage.PRIMARY, SchoolStage.SECONDARY -> {
                if (preStage == stage) {
                    educationEngine.advanceGrade(character, character.education.plannedStudyEffort, rng)
                } else {
                    character
                }
            }
            SchoolStage.UNIVERSITY -> educationEngine.advanceUniversityYear(character, rng)
            else -> character
        }
    }

    private fun processCareerProgression(
        character: Character,
        rng: GameRandom
    ): Character {
        val afterWork = when {
            character.career.isRetired -> character
            character.career.currentJob == null -> {
                var idle = if (character.age >= CareerEngine.MIN_JOB_AGE) {
                    val marketRng = GameRandom.seeded(
                        character.rngSeed xor (character.age.toLong() * 0x9E3779B97F4A7C15UL.toLong())
                    )
                    com.maisha.game.domain.career.JobMarketEngine.tickNetworkAndMarketYear(character, marketRng)
                } else character
                idle = com.maisha.game.domain.career.CountryWorkEngine.tickCountryCareerSystemsYear(idle)
                idle = com.maisha.game.domain.career.SeparationAndComebackEngine.tickUnemployedYear(idle)
                com.maisha.game.domain.career.FreelanceAndLeapEngine.tickFreelanceYear(idle, rng)
            }
            else -> careerEngine.workYear(character, character.career.plannedWorkEffort, rng)
        }
        return careerEngine.tickCareerTrackYear(afterWork)
    }

    private fun processFinanceProgression(
        character: Character,
        rng: GameRandom,
        worldEnabledOverride: Boolean? = null
    ): Character {
        val withWorld = worldEngine.tickYear(
            character = character,
            rng = rng,
            worldEnabledOverride = worldEnabledOverride
        )
        val climateHint = worldEngine.resolveClimateBias(withWorld, rng)
        var updated = financeEngine.applyEconomicShift(
            character = withWorld,
            rng = rng,
            worldClimateBias = climateHint
        ).character
        updated = financeEngine.applyPortfolioMarketTick(updated, rng)
        updated = financeEngine.applySavingsInterest(updated, rng)
        updated = financeEngine.tickCountryInstrument(updated)
        updated = financeEngine.unlockJuniorTrustAtAge18(updated)
        updated = financeEngine.applyPension(updated)
        updated = financeEngine.applyPetUpkeep(updated)
        if (updated.assets.isNotEmpty()) {
            updated = financeEngine.applyUpkeep(updated)
            updated = financeEngine.collectRent(updated, rng)
            updated = financeEngine.payMortgages(updated)
            updated = financeEngine.degradeAssets(updated, rng)
        }
        updated = financeEngine.applyCostOfLiving(updated)
        updated = financeEngine.tickStudentLoan(updated, rng)
        updated = financeEngine.tickCreditScoreAndCashFlow(updated)
        return updated
    }

    private fun resolveStatPressureEvent(character: Character): Pair<Character, AgeUpResult>? {
        val stats = character.stats
        return when {
            stats.health < 30 -> {
                character to AgeUpResult.SingleEvent(
                    LifeEvent(
                        id = "stat_health_warning_${character.age}",
                        minAge = character.age,
                        maxAge = character.age,
                        text = "Your poor health is starting to affect daily life. Even simple tasks feel heavier this year.",
                        choices = listOf(
                            EventChoice(
                                label = "Rest and recover",
                                statEffects = mapOf("health" to 6, "happiness" to 1),
                                resultText = "You slow down and let your body recover."
                            ),
                            EventChoice(
                                label = "Push through anyway",
                                statEffects = mapOf("health" to -4, "happiness" to -2),
                                performanceEffect = -4,
                                resultText = "You force yourself onward, but your body pays for it."
                            )
                        ),
                        tags = listOf("stats_system", "one_time")
                    )
                )
            }
            stats.happiness < 30 -> {
                character to AgeUpResult.SingleEvent(
                    LifeEvent(
                        id = "stat_happiness_warning_${character.age}",
                        minAge = character.age,
                        maxAge = character.age,
                        text = "Your low mood colors everything this year. Relationships and motivation both feel harder to maintain.",
                        choices = listOf(
                            EventChoice(
                                label = "Reach out to someone",
                                statEffects = mapOf("happiness" to 5),
                                familyRelationshipEffect = 5,
                                resultText = "Talking helps more than you expected."
                            ),
                            EventChoice(
                                label = "Bottle it up",
                                statEffects = mapOf("happiness" to -3, "health" to -2),
                                resultText = "You keep it to yourself and feel even heavier."
                            )
                        ),
                        tags = listOf("stats_system", "one_time")
                    )
                )
            }
            stats.smarts >= 85 && character.education.stage == SchoolStage.SECONDARY -> {
                character to AgeUpResult.SingleEvent(
                    LifeEvent(
                        id = "stat_smarts_opportunity_${character.age}",
                        minAge = character.age,
                        maxAge = character.age,
                        text = "Teachers notice how sharp you are and suggest extra academic opportunities.",
                        choices = listOf(
                            EventChoice(
                                label = "Take the challenge",
                                statEffects = mapOf("smarts" to 3, "happiness" to -1),
                                gpaEffect = 0.15f,
                                resultText = "The extra pressure is real, but you grow from it."
                            ),
                            EventChoice(
                                label = "Stay balanced",
                                statEffects = mapOf("happiness" to 3),
                                resultText = "You pass on the pressure and protect your peace."
                            )
                        ),
                        tags = listOf("stats_system", "one_time")
                    )
                )
            }
            stats.looks >= 85 && character.age >= 16 -> {
                character to AgeUpResult.SingleEvent(
                    LifeEvent(
                        id = "stat_looks_opportunity_${character.age}",
                        minAge = character.age,
                        maxAge = character.age,
                        text = "Your looks attract extra attention this year, opening a few social doors.",
                        choices = listOf(
                            EventChoice(
                                label = "Lean into it",
                                statEffects = mapOf("happiness" to 4),
                                followerEffect = 150,
                                resultText = "The attention boosts your confidence and your profile."
                            ),
                            EventChoice(
                                label = "Keep a low profile",
                                statEffects = mapOf("smarts" to 1),
                                resultText = "You stay grounded and avoid the noise."
                            )
                        ),
                        tags = listOf("stats_system", "one_time")
                    )
                )
            }
            else -> null
        }
    }

    private fun resolveFameEvent(
        character: Character,
        rng: GameRandom
    ): Pair<Character, AgeUpResult>? {
        val event = careerEngine.buildFameEvent(character, rng) ?: return null
        return character to AgeUpResult.SingleEvent(event)
    }

    private fun resolveCareerEvent(
        character: Character,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        rng: GameRandom
    ): Pair<Character, AgeUpResult>? {
        if (character.career.currentJob == null) return null

        val jobTitle = character.career.currentJob!!.title

        val (afterCorp, corpOutcome) = com.maisha.game.domain.career.EmployerEngine.evaluateActiveEmployerCorporateEvent(
            character = character,
            rng = rng
        )
        if (corpOutcome != null) {
            val event = com.maisha.game.domain.career.EmployerEngine.buildCorporateLifeEvent(afterCorp, corpOutcome)
            return afterCorp to AgeUpResult.SingleEvent(event)
        }

        if (careerEngine.shouldTriggerDownsizing(character, rng)) {
            val (afterDownsizing, formerTitle) = careerEngine.applyDownsizing(character)
            val event = careerEngine.buildDownsizingEvent(afterDownsizing, formerTitle)
            return afterDownsizing to AgeUpResult.SingleEvent(event)
        }

        val (afterFiring, wasFired) = careerEngine.evaluateFiring(character)
        if (wasFired) {
            val event = careerEngine.buildFiringEvent(afterFiring, jobTitle, rng)
            return afterFiring to AgeUpResult.SingleEvent(event)
        }

        val (afterPromotion, wasPromoted) = careerEngine.evaluatePromotion(character, rng)
        if (wasPromoted) {
            val event = careerEngine.buildPromotionEvent(afterPromotion)
            return afterPromotion to AgeUpResult.SingleEvent(event)
        }

        careerEngine.buildJobFlavorEvent(character, rng)?.let { event ->
            if (ContentSafetyCatalog.isEventAllowed(event, contentComfort)) {
                return character to AgeUpResult.SingleEvent(event)
            }
        }

        careerEngine.buildOfficePoliticsEvent(character, rng)?.let { event ->
            if (ContentSafetyCatalog.isEventAllowed(event, contentComfort)) {
                return character to AgeUpResult.SingleEvent(event)
            }
        }

        return null
    }

    private fun resolveNewsEvent(
        character: Character,
        rng: GameRandom
    ): Pair<Character, AgeUpResult>? {
        val event = careerEngine.buildNewsEvent(character, rng) ?: return null
        return character to AgeUpResult.SingleEvent(event)
    }

    private fun resolveUniversityEnrollmentEvent(character: Character): Pair<Character, AgeUpResult>? {
        val event = educationEngine.buildUniversityEnrollmentEvent(character) ?: return null
        return character to AgeUpResult.SingleEvent(event)
    }

    private fun resolveGraduationCareerEvent(character: Character): Pair<Character, AgeUpResult>? {
        val event = educationEngine.buildGraduationCareerEvent(character) ?: return null
        return character to AgeUpResult.SingleEvent(event)
    }

    private fun resolveExpulsionHearingEvent(character: Character): Pair<Character, AgeUpResult>? {
        val event = educationEngine.buildExpulsionHearingEvent(character) ?: return null
        return character to AgeUpResult.SingleEvent(event)
    }

    private fun resolveExamEvent(
        character: Character,
        rng: GameRandom
    ): Pair<Character, AgeUpResult>? {
        val scheduled = educationEngine.refreshExamSchedule(character)
        val prompt = educationEngine.buildExamPromptEvent(scheduled, rng) ?: return null
        return scheduled to AgeUpResult.SingleEvent(prompt)
    }

    private fun applySiblingRelationshipEffect(
        character: Character,
        delta: Int
    ): Character {
        val siblingIndex = character.family.indexOfFirst { it.relation == RelationType.SIBLING }
        if (siblingIndex == -1) return character
        val sibling = character.family[siblingIndex]
        val updatedSibling = sibling.copy(
            relationshipLevel = clampRelationshipLevel(sibling.relationshipLevel + delta)
        ).coerceRelationship()
        return character.copy(
            family = character.family.replaceAt(siblingIndex, updatedSibling)
        )
    }

    private fun applyFamilyRelationshipEffect(
        character: Character,
        delta: Int
    ): Character {
        if (character.family.isEmpty()) return character
        val memberIndex = character.family.indexOfFirst {
            it.relation == RelationType.MOTHER || it.relation == RelationType.FATHER
        }.let { if (it >= 0) it else 0 }
        val member = character.family[memberIndex]
        val updatedMember = member.copy(
            relationshipLevel = clampRelationshipLevel(member.relationshipLevel + delta)
        ).coerceRelationship()
        return character.copy(
            family = character.family.replaceAt(memberIndex, updatedMember)
        )
    }

    private fun applyChildRelationshipEffect(
        character: Character,
        delta: Int
    ): Character {
        if (character.family.none { it.relation == RelationType.CHILD }) return character
        val updatedFamily = character.family.map { person ->
            if (person.relation == RelationType.CHILD && person.alive) {
                person.copy(
                    relationshipLevel = clampRelationshipLevel(person.relationshipLevel + delta)
                ).coerceRelationship()
            } else {
                person
            }
        }
        return character.copy(family = updatedFamily)
    }

    private fun studyEffortFromChoice(choice: EventChoice): StudyEffort {
        return when {
            choice.label.contains("slack", ignoreCase = true) ||
                choice.label.contains("coast", ignoreCase = true) -> StudyEffort.SLACK
            choice.label.contains("hard", ignoreCase = true) ||
                choice.label.contains("grind", ignoreCase = true) -> StudyEffort.HARD
            else -> StudyEffort.NORMAL
        }
    }

    private fun workEffortFromChoice(choice: EventChoice): WorkEffort {
        return when {
            choice.label.contains("coast", ignoreCase = true) ||
                choice.label.contains("slack", ignoreCase = true) -> WorkEffort.COAST
            choice.label.contains("grind", ignoreCase = true) ||
                choice.label.contains("hard", ignoreCase = true) -> WorkEffort.GRIND
            else -> WorkEffort.NORMAL
        }
    }

    private fun rollEvents(
        character: Character,
        triggeredEventIds: Set<String>,
        contentComfort: ContentComfortSettings = ContentComfortSettings(),
        rng: GameRandom = GameRandom.unseeded()
    ): List<LifeEvent> {
        // Target ~50% random-event years; career/exam events add on top for ~40-60% total dialog rate.
        val eventCount = when (rng.nextFloat()) {
            in 0f..0.50f -> 0
            in 0.50f..0.85f -> 1
            else -> 2
        }
        if (eventCount == 0) return emptyList()

        val pickedEvents = mutableListOf<LifeEvent>()

        if (relocationEngine.shouldOfferRelocation(character, triggeredEventIds, rng)) {
            val destinations = relocationEngine.getRelocationOpportunities(character, rng)
            if (destinations.isNotEmpty()) {
                pickedEvents.add(
                    relocationEngine.buildRelocationOpportunityEvent(character, destinations)
                )
                if (pickedEvents.size >= eventCount) return pickedEvents
            }
        }

        val remainingCount = eventCount - pickedEvents.size
        if (remainingCount > 0) {
            pickedEvents.addAll(
                eventRepository.pickRandomEligibleEvents(
                    age = character.age,
                    usedIds = triggeredEventIds,
                    character = character,
                    contentComfort = contentComfort,
                    count = remainingCount,
                    random = rng.asKotlinRandom()
                )
            )
        }

        return pickedEvents
    }

    private fun List<LifeEvent>.toAgeUpResult(): AgeUpResult = when (size) {
        0 -> AgeUpResult.NoEvent
        1 -> AgeUpResult.SingleEvent(first())
        else -> AgeUpResult.MultipleEvents(this)
    }

    fun canAdoptSecret(character: Character, type: com.maisha.game.data.model.SecretIdentityType): Pair<Boolean, String?> =
        doubleLifeEngine.canAdoptSecret(character, type)

    fun adoptSecret(
        character: Character,
        type: com.maisha.game.data.model.SecretIdentityType,
        codename: String,
        coverStory: String? = null
    ): Character = doubleLifeEngine.adoptSecret(character, type, codename, coverStory)

    fun plantDoubleLifeAlibi(character: Character): DoubleLifeActionResult =
        doubleLifeEngine.plantAlibi(character)

    fun scrubDoubleLifeTracks(character: Character): DoubleLifeActionResult =
        doubleLifeEngine.scrubTracks(character)

    fun exploitDoubleLife(character: Character): DoubleLifeActionResult =
        doubleLifeEngine.exploitSecret(character)

    fun comeCleanDoubleLife(character: Character): Character =
        doubleLifeEngine.comeClean(character)

    fun resolveSecretConfrontation(
        character: Character,
        choice: com.maisha.game.data.model.ConfrontationChoice
    ): ConfrontationResolution = doubleLifeEngine.resolveConfrontation(character, choice)

    fun resolveFeudAction(character: Character, feudId: String, action: FeudAction): FeudActionResult =
        socialEcosystemEngine.resolveFeudAction(character, feudId, action)

    fun callInBenefactorFavor(
        character: Character,
        allianceId: String,
        favorType: BenefactorFavorType
    ): BenefactorFavorResult =
        socialEcosystemEngine.callInBenefactorFavor(character, allianceId, favorType)

    fun reconcileRivalry(character: Character, personId: String): RivalryResolutionResult =
        socialEcosystemEngine.reconcileRivalry(character, personId)

    private fun List<Person>.replaceAt(index: Int, person: Person): List<Person> =
        toMutableList().apply { this[index] = person }

    companion object {
        const val WILL_GRUDGE_MIN_NET_WORTH_KENYA = 35_000
        const val WILL_DISINHERIT_BOND_PENALTY = 12
        private const val CULTURE_SHOCK_HAPPINESS_PENALTY = 10
        private const val TEEN_HAIRSTYLE_CHANGE_CHANCE = 0.35f
        private const val FACIAL_HAIR_GROWTH_CHANCE = 0.12f
        private const val VOLUNTEER_KARMA_GAIN = 5
        private const val VOLUNTEER_HAPPINESS_COST = 3
        private const val VOLUNTEER_HEALTH_COST = 2
        private const val DONATION_KARMA_SCALE = 40f
        private const val DONATION_KARMA_MIN = 1
        private const val DONATION_KARMA_MAX = 15
        private val DONATION_TIERS_KENYA = listOf(100, 1_000, 10_000)
        private const val FACIAL_HAIR_MIN_AGE = 16
    }
}
