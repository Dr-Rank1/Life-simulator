package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.CompetencyGap
import com.maisha.game.data.model.CompetencyLevelTier
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.DefaultWorldModifierProvider
import com.maisha.game.data.model.Role
import com.maisha.game.data.model.RoleFitReport
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.TradeCertificate
import com.maisha.game.data.model.TrainingActionType
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldModifierProvider
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

sealed class TrainingResult {
    data class Success(
        val character: Character,
        val gainedCompetencies: Map<CompetencyType, Int>,
        val xpGained: Int,
        val passedExam: Boolean? = null,
        val message: String
    ) : TrainingResult()

    data class Failed(val reason: TrainingFailure, val updatedCharacter: Character? = null, val message: String) : TrainingResult()
}

enum class TrainingFailure {
    INELIGIBLE,
    MAX_TRAININGS_REACHED,
    CERTIFICATION_ALREADY_SAT,
    INSUFFICIENT_ENERGY,
    INSUFFICIENT_FUNDS,
    REQUIRES_EMPLOYMENT,
    EXAM_FAILED
}

data class TrainingOptionSpec(
    val action: TrainingActionType,
    val baseCostKenya: Int,
    val energyCost: Int,
    val baseGain: Int,
    val baseXp: Int,
    val requiresJob: Boolean = false
)

/**
 * Pure-Kotlin engine managing the 12 workplace competencies, weighted role fit,
 * path/industry XP (with cross-path transferable credit), capped training actions with
 * diminishing returns, inactivity decay, and WorldEngine obsolescence pressure.
 */
object CompetencyEngine {

    const val MAX_TRAININGS_PER_YEAR = 3
    const val MIN_TRAINING_AGE = 16
    private const val DORMANT_DECAY_YEARS = 2
    private const val MIN_COMPETENCY_FLOOR = 12

    fun levelTier(score: Int): CompetencyLevelTier = CompetencyLevelTier.forScore(score.coerceIn(0, 100))

    fun seedCompetencies(character: Character): Map<CompetencyType, Int> {
        val smarts = character.stats.smarts.coerceIn(0, 100)
        val health = character.stats.health.coerceIn(0, 100)
        val looks = character.stats.looks.coerceIn(0, 100)
        val base = (12 + (smarts * 0.22f)).roundToInt()

        val scores = CompetencyType.entries.associateWith { type ->
            when (type) {
                CompetencyType.ANALYTICAL -> base + (smarts * 0.16f).roundToInt()
                CompetencyType.COMMUNICATION -> base + (looks * 0.10f).roundToInt() + 2
                CompetencyType.RESILIENCE -> base + (health * 0.14f).roundToInt()
                CompetencyType.TECHNICAL -> base + (smarts * 0.12f).roundToInt() - 2
                else -> base
            }
        }.toMutableMap()

        fun bump(type: CompetencyType, delta: Int) {
            scores[type] = ((scores[type] ?: base) + delta).coerceIn(5, 88)
        }

        // Education stage & GPA
        when (character.education.stage) {
            SchoolStage.SECONDARY -> {
                bump(CompetencyType.COMMUNICATION, 4)
                bump(CompetencyType.ORGANISATION, 4)
            }
            SchoolStage.UNIVERSITY -> {
                bump(CompetencyType.ANALYTICAL, 8)
                bump(CompetencyType.COMMUNICATION, 6)
                bump(CompetencyType.ORGANISATION, 6)
            }
            SchoolStage.GRADUATED -> {
                val gpaBonus = (character.education.gpa * 3f).roundToInt().coerceIn(4, 14)
                bump(CompetencyType.ANALYTICAL, gpaBonus)
                bump(CompetencyType.COMMUNICATION, 8)
                bump(CompetencyType.ORGANISATION, 8)
            }
            else -> Unit
        }

        when (character.education.universityMajor) {
            UniversityMajor.COMPUTER_SCIENCE -> {
                bump(CompetencyType.TECHNICAL, 18)
                bump(CompetencyType.ANALYTICAL, 12)
            }
            UniversityMajor.ENGINEERING -> {
                bump(CompetencyType.TECHNICAL, 16)
                bump(CompetencyType.MANUAL_TRADE, 8)
                bump(CompetencyType.ANALYTICAL, 12)
            }
            UniversityMajor.MEDICINE -> {
                bump(CompetencyType.CARE_EMPATHY, 16)
                bump(CompetencyType.ANALYTICAL, 14)
                bump(CompetencyType.RESILIENCE, 10)
            }
            UniversityMajor.NURSING -> {
                bump(CompetencyType.CARE_EMPATHY, 20)
                bump(CompetencyType.RESILIENCE, 10)
                bump(CompetencyType.ORGANISATION, 8)
            }
            UniversityMajor.LAW -> {
                bump(CompetencyType.NEGOTIATION, 16)
                bump(CompetencyType.COMMUNICATION, 14)
                bump(CompetencyType.ANALYTICAL, 12)
            }
            UniversityMajor.BUSINESS -> {
                bump(CompetencyType.FINANCE, 18)
                bump(CompetencyType.SALES, 12)
                bump(CompetencyType.LEADERSHIP, 10)
            }
            UniversityMajor.COMMUNICATIONS -> {
                bump(CompetencyType.COMMUNICATION, 18)
                bump(CompetencyType.CREATIVITY, 14)
                bump(CompetencyType.SALES, 8)
            }
            null -> Unit
        }

        // Childhood aptitudes & passion
        val aptitudeBoost = (character.education.aptitudeScore / 5).coerceIn(0, 18)
        when (character.education.childhoodAptitude) {
            ChildhoodAptitude.ATHLETICS -> {
                bump(CompetencyType.RESILIENCE, 8 + aptitudeBoost)
                bump(CompetencyType.LEADERSHIP, 5 + aptitudeBoost / 2)
            }
            ChildhoodAptitude.ARTS_MUSIC -> {
                bump(CompetencyType.CREATIVITY, 10 + aptitudeBoost)
                bump(CompetencyType.COMMUNICATION, 5 + aptitudeBoost / 2)
            }
            ChildhoodAptitude.TECH_TINKERING -> {
                bump(CompetencyType.TECHNICAL, 10 + aptitudeBoost)
                bump(CompetencyType.ANALYTICAL, 6 + aptitudeBoost / 2)
            }
            ChildhoodAptitude.ACADEMICS -> {
                bump(CompetencyType.ANALYTICAL, 10 + aptitudeBoost)
                bump(CompetencyType.ORGANISATION, 6 + aptitudeBoost / 2)
            }
            ChildhoodAptitude.STREET_HUSTLE -> {
                bump(CompetencyType.SALES, 9 + aptitudeBoost)
                bump(CompetencyType.NEGOTIATION, 9 + aptitudeBoost)
            }
            ChildhoodAptitude.NONE -> Unit
        }

        // School clubs
        when (character.education.schoolClub) {
            SchoolClub.DEBATE -> {
                bump(CompetencyType.COMMUNICATION, 8)
                bump(CompetencyType.NEGOTIATION, 7)
            }
            SchoolClub.FOOTBALL -> {
                bump(CompetencyType.RESILIENCE, 8)
                bump(CompetencyType.LEADERSHIP, 6)
            }
            SchoolClub.DRAMA, SchoolClub.MUSIC -> bump(CompetencyType.CREATIVITY, 10)
            SchoolClub.CODING -> bump(CompetencyType.TECHNICAL, 10)
            null -> Unit
        }

        // Skills
        character.skills.forEach { skill ->
            val bonus = (skill.level / 5).coerceIn(0, 18)
            when (skill.type) {
                SkillType.PROGRAMMING -> {
                    bump(CompetencyType.TECHNICAL, bonus)
                    bump(CompetencyType.ANALYTICAL, bonus / 2)
                }
                SkillType.WRITING -> {
                    bump(CompetencyType.COMMUNICATION, bonus)
                    bump(CompetencyType.CREATIVITY, bonus / 2)
                }
                SkillType.COOKING -> {
                    bump(CompetencyType.MANUAL_TRADE, bonus)
                    bump(CompetencyType.CREATIVITY, bonus / 2)
                }
                SkillType.GUITAR -> bump(CompetencyType.CREATIVITY, bonus)
                SkillType.MARTIAL_ARTS -> {
                    bump(CompetencyType.RESILIENCE, bonus)
                    bump(CompetencyType.LEADERSHIP, bonus / 2)
                }
            }
        }

        // Hobbies / athleticism & musicalTalent
        if (character.career.athleticism >= 50) bump(CompetencyType.RESILIENCE, 6)
        if (character.career.musicalTalent >= 50) bump(CompetencyType.CREATIVITY, 6)

        // Traits
        character.traits.forEach { rawTrait ->
            when (rawTrait.uppercase()) {
                "QUICK_LEARNER", "BOOKWORM", "CURIOUS" -> {
                    bump(CompetencyType.ANALYTICAL, 7)
                    bump(CompetencyType.TECHNICAL, 5)
                }
                "SMOOTH_TALKER", "CHARISMATIC", "DRAMATIC" -> {
                    bump(CompetencyType.COMMUNICATION, 8)
                    bump(CompetencyType.SALES, 7)
                    bump(CompetencyType.NEGOTIATION, 6)
                }
                "EMPATH", "PEACEMAKER", "LOYAL" -> {
                    bump(CompetencyType.CARE_EMPATHY, 9)
                    bump(CompetencyType.LEADERSHIP, 4)
                }
                "PERFECTIONIST", "WORKAHOLIC" -> {
                    bump(CompetencyType.ORGANISATION, 8)
                    bump(CompetencyType.ANALYTICAL, 5)
                }
                "RESILIENT", "STOIC", "HARDENED" -> bump(CompetencyType.RESILIENCE, 10)
                "HUSTLER", "AMBITIOUS", "DARING" -> {
                    bump(CompetencyType.LEADERSHIP, 7)
                    bump(CompetencyType.SALES, 6)
                    bump(CompetencyType.NEGOTIATION, 5)
                }
                "FRUGAL" -> bump(CompetencyType.FINANCE, 9)
                "GREENTHUMB" -> bump(CompetencyType.MANUAL_TRADE, 8)
                "DAYDREAMER" -> bump(CompetencyType.CREATIVITY, 9)
            }
        }

        // Credentials & Track
        character.education.tradeCertificates.forEach { cert ->
            when (cert) {
                TradeCertificate.AUTOMOTIVE_TECH,
                TradeCertificate.ELECTRICAL_SYSTEMS,
                TradeCertificate.CONSTRUCTION_FOREMAN -> {
                    bump(CompetencyType.MANUAL_TRADE, 12)
                    bump(CompetencyType.TECHNICAL, 6)
                }
                TradeCertificate.CULINARY_ARTS -> {
                    bump(CompetencyType.MANUAL_TRADE, 10)
                    bump(CompetencyType.CREATIVITY, 8)
                }
                TradeCertificate.IT_CLOUD_BOOTCAMP -> {
                    bump(CompetencyType.TECHNICAL, 12)
                    bump(CompetencyType.ANALYTICAL, 8)
                }
            }
        }
        character.career.acquiredLicenses.forEach { lic ->
            when (lic) {
                CareerLicense.MEDICAL_BOARD -> bump(CompetencyType.CARE_EMPATHY, 10)
                CareerLicense.BAR_EXAM -> bump(CompetencyType.NEGOTIATION, 10)
                CareerLicense.ENGINEERING_CHARTER -> bump(CompetencyType.TECHNICAL, 10)
                CareerLicense.FLIGHT_COMMERCIAL -> bump(CompetencyType.RESILIENCE, 10)
                CareerLicense.EXECUTIVE_MBA -> {
                    bump(CompetencyType.LEADERSHIP, 10)
                    bump(CompetencyType.FINANCE, 10)
                }
            }
        }
        when (character.career.careerTrack) {
            CareerTrack.SOFTWARE -> bump(CompetencyType.TECHNICAL, 8 + character.career.trackLevel * 4)
            CareerTrack.MEDICAL -> bump(CompetencyType.CARE_EMPATHY, 8 + character.career.trackLevel * 4)
            CareerTrack.LEGAL -> bump(CompetencyType.NEGOTIATION, 8 + character.career.trackLevel * 4)
            CareerTrack.CORPORATE -> bump(CompetencyType.FINANCE, 8 + character.career.trackLevel * 4)
            CareerTrack.ENTERTAINMENT -> bump(CompetencyType.CREATIVITY, 8 + character.career.trackLevel * 4)
            CareerTrack.PRO_SPORTS -> bump(CompetencyType.RESILIENCE, 8 + character.career.trackLevel * 4)
            CareerTrack.NONE -> Unit
        }
        val levelBonus = ((character.career.currentJob?.level ?: 1) - 1).coerceAtLeast(0) * 3
        if (levelBonus > 0) {
            bump(CompetencyType.LEADERSHIP, levelBonus / 2)
            bump(CompetencyType.ORGANISATION, levelBonus / 2)
        }

        return scores
    }

    fun ensureCompetenciesInitialized(character: Character): Character {
        val existing = character.career.competencies
        if (character.career.competenciesSeeded && existing.size == CompetencyType.entries.size) {
            return character
        }
        val seeded = seedCompetencies(character)
        val merged = CompetencyType.entries.associateWith { type ->
            existing[type] ?: seeded[type] ?: 25
        }
        return character.copy(
            career = character.career.copy(
                competencies = merged,
                competenciesSeeded = true
            )
        )
    }

    fun competencyMap(character: Character): Map<CompetencyType, Int> {
        val existing = character.career.competencies
        return if (character.career.competenciesSeeded && existing.size == CompetencyType.entries.size) {
            existing
        } else {
            val seeded = seedCompetencies(character)
            CompetencyType.entries.associateWith { existing[it] ?: seeded[it] ?: 25 }
        }
    }

    fun computeRoleFit(
        character: Character,
        role: Role?,
        overrideScores: Map<CompetencyType, Int>? = null
    ): RoleFitReport {
        val scores = overrideScores ?: competencyMap(character)
        val reqs = role?.requiredCompetencies.orEmpty()
        if (reqs.isEmpty()) {
            val generalAvg = scores.values.average().roundToInt().coerceIn(0, 100)
            return RoleFitReport(fitScore = generalAvg, gaps = emptyList(), requirementsCount = 0)
        }
        var weightedSum = 0.0
        var totalWeight = 0.0
        val gaps = mutableListOf<CompetencyGap>()
        reqs.forEach { (key, target) ->
            val type = runCatching { CompetencyType.valueOf(key.uppercase()) }.getOrNull() ?: return@forEach
            val weight = target.coerceAtLeast(10).toDouble()
            val actual = (scores[type] ?: 0).coerceIn(0, 100)
            val ratio = (actual.toDouble() / weight).coerceIn(0.10, 1.20)
            weightedSum += ratio * weight
            totalWeight += weight
            if (actual < target) {
                gaps += CompetencyGap(type = type, current = actual, required = target)
            }
        }
        if (totalWeight <= 0.0) {
            return RoleFitReport(fitScore = 60, gaps = emptyList(), requirementsCount = 0)
        }
        val fitPercent = ((weightedSum / totalWeight) * 85.0).roundToInt().coerceIn(5, 100)
        return RoleFitReport(
            fitScore = fitPercent,
            gaps = gaps.sortedByDescending { it.deficit },
            requirementsCount = reqs.size
        )
    }

    fun effectivePathXp(
        career: CareerState,
        pathId: String,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Int {
        val direct = career.pathXp[pathId] ?: 0
        val targetIndustry = catalog.pathById(pathId)?.industryId
        var transferable = 0
        career.pathXp.forEach { (otherPathId, xp) ->
            if (otherPathId != pathId && xp > 0) {
                val otherIndustry = catalog.pathById(otherPathId)?.industryId
                transferable += if (targetIndustry != null && otherIndustry == targetIndustry) {
                    (xp * 0.50f).roundToInt()
                } else {
                    (xp * 0.20f).roundToInt()
                }
            }
        }
        return direct + transferable
    }

    fun performanceFitModifier(
        character: Character,
        role: Role?
    ): Int {
        if (role == null) return 0
        val fit = computeRoleFit(character, role).fitScore
        return when {
            fit >= 90 -> 6
            fit >= 78 -> 4
            fit >= 65 -> 2
            fit >= 50 -> 0
            fit >= 35 -> -3
            else -> -6
        }
    }

    fun hireChanceFitDelta(
        character: Character,
        role: Role?
    ): Float {
        if (role == null) return 0f
        val fit = computeRoleFit(character, role).fitScore
        val xpBonus = role.pathId.let { pathId ->
            (effectivePathXp(character.career, pathId) / 250f).coerceIn(0f, 0.08f)
        }
        val fitDelta = ((fit - 60) / 100f * 0.30f).coerceIn(-0.14f, 0.14f)
        return fitDelta + xpBonus
    }

    fun promotionThresholdFitShift(
        character: Character,
        role: Role?
    ): Float {
        if (role == null) return 0f
        val fit = computeRoleFit(character, role).fitScore
        return when {
            fit >= 85 -> 6f
            fit >= 72 -> 3f
            fit < 45 -> -6f
            fit < 58 -> -3f
            else -> 0f
        }
    }

    fun optionSpec(action: TrainingActionType): TrainingOptionSpec = when (action) {
        TrainingActionType.COURSE -> TrainingOptionSpec(
            action = action,
            baseCostKenya = 12_000,
            energyCost = 22,
            baseGain = 8,
            baseXp = 35
        )
        TrainingActionType.CERTIFICATION -> TrainingOptionSpec(
            action = action,
            baseCostKenya = 18_000,
            energyCost = 25,
            baseGain = 14,
            baseXp = 55
        )
        TrainingActionType.STRETCH_ASSIGNMENT -> TrainingOptionSpec(
            action = action,
            baseCostKenya = 0,
            energyCost = 28,
            baseGain = 10,
            baseXp = 50,
            requiresJob = true
        )
        TrainingActionType.MENTOR_SESSION -> TrainingOptionSpec(
            action = action,
            baseCostKenya = 0,
            energyCost = 14,
            baseGain = 6,
            baseXp = 30
        )
        TrainingActionType.SELF_STUDY -> TrainingOptionSpec(
            action = action,
            baseCostKenya = 0,
            energyCost = 12,
            baseGain = 5,
            baseXp = 22
        )
        TrainingActionType.CONFERENCE -> TrainingOptionSpec(
            action = action,
            baseCostKenya = 15_000,
            energyCost = 18,
            baseGain = 6,
            baseXp = 35
        )
    }

    fun trainingCost(character: Character, action: TrainingActionType): Int {
        val base = optionSpec(action).baseCostKenya
        if (base <= 0) return 0
        return EconomyScaler.scaleAmount(base, character.countryCode)
    }

    fun canTrain(
        character: Character,
        action: TrainingActionType
    ): Boolean {
        if (!character.alive ||
            character.criminalRecord.currentlyIncarcerated ||
            character.criminalRecord.awaitingTrial
        ) {
            return false
        }
        if (character.age < MIN_TRAINING_AGE) return false
        val spec = optionSpec(action)
        if (spec.requiresJob && character.career.currentJob == null) return false
        if (character.career.trainingActionsUsedThisYear >= MAX_TRAININGS_PER_YEAR) return false
        if (action == TrainingActionType.CERTIFICATION && character.career.certificationExamDoneThisYear) return false
        if (character.career.energyLevel < spec.energyCost) return false
        return true
    }

    fun performTraining(
        character: Character,
        action: TrainingActionType,
        focusCompetency: CompetencyType? = null,
        rng: GameRandom? = null,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        worldModifierProvider: WorldModifierProvider = DefaultWorldModifierProvider
    ): TrainingResult {
        val seededChar = ensureCompetenciesInitialized(character)
        val spec = optionSpec(action)
        if (!seededChar.alive ||
            seededChar.criminalRecord.currentlyIncarcerated ||
            seededChar.criminalRecord.awaitingTrial ||
            seededChar.age < MIN_TRAINING_AGE
        ) {
            return TrainingResult.Failed(TrainingFailure.INELIGIBLE, message = "Training unavailable right now.")
        }
        if (spec.requiresJob && seededChar.career.currentJob == null) {
            return TrainingResult.Failed(TrainingFailure.REQUIRES_EMPLOYMENT, message = "Requires an active job for stretch assignments.")
        }
        if (seededChar.career.trainingActionsUsedThisYear >= MAX_TRAININGS_PER_YEAR) {
            return TrainingResult.Failed(TrainingFailure.MAX_TRAININGS_REACHED, message = "Reached this year's training limit.")
        }
        if (action == TrainingActionType.CERTIFICATION && seededChar.career.certificationExamDoneThisYear) {
            return TrainingResult.Failed(TrainingFailure.CERTIFICATION_ALREADY_SAT, message = "Already sat a competency exam this year.")
        }
        if (seededChar.career.energyLevel < spec.energyCost) {
            return TrainingResult.Failed(TrainingFailure.INSUFFICIENT_ENERGY, message = "Not enough energy to train.")
        }
        val fee = trainingCost(seededChar, action)
        if (seededChar.stats.money < fee) {
            return TrainingResult.Failed(TrainingFailure.INSUFFICIENT_FUNDS, message = "Insufficient funds for training.")
        }

        val activeRng = rng ?: GameRandom.forCharacter(seededChar)
        val role = seededChar.career.roleId?.let(catalog::roleById)
        val targetTypes = resolveTrainingTargets(action, focusCompetency, role)
        val scores = competencyMap(seededChar).toMutableMap()
        val idleMap = seededChar.career.competencyIdleYears.toMutableMap()

        val learnerBonus = if (seededChar.hasTrait("QUICK_LEARNER")) 1.18f else 1.0f
        val eraBias = worldObsolescenceBoostFactor(seededChar, role, catalog, worldModifierProvider)
        val activeEmployer = seededChar.career.currentEmployerId?.let { seededChar.career.employersById[it] }
        val employerGrowthMult = EmployerEngine.competencyGrowthMultiplier(activeEmployer)

        var passedExam: Boolean? = null
        val appliedGainFactor = if (action == TrainingActionType.CERTIFICATION) {
            val fit = computeRoleFit(seededChar, role).fitScore
            val odds = (0.42f + seededChar.stats.smarts / 240f + fit / 280f).coerceIn(0.35f, 0.94f)
            val passed = activeRng.nextFloat() < odds
            passedExam = passed
            if (passed) 1.0f else 0.25f
        } else {
            1.0f
        }

        val gains = mutableMapOf<CompetencyType, Int>()
        targetTypes.forEachIndexed { idx, compType ->
            val current = scores[compType] ?: 25
            val weightScale = if (idx == 0) 1.0f else 0.55f
            val rawGain = spec.baseGain * weightScale * learnerBonus * appliedGainFactor * eraBias * employerGrowthMult
            val diminishingScale = if (current >= 70) {
                (1f - ((current - 70f) / 38f)).coerceIn(0.22f, 1.0f)
            } else {
                1.0f
            }
            val finalGain = (rawGain * diminishingScale).roundToInt().coerceAtLeast(1)
            val updatedScore = (current + finalGain).coerceIn(0, 100)
            val actualGain = updatedScore - current
            if (actualGain > 0) {
                scores[compType] = updatedScore
                gains[compType] = actualGain
            }
            idleMap[compType] = 0
        }

        val baseXpAward = if (passedExam == false) (spec.baseXp / 3) else spec.baseXp
        val xpAward = (baseXpAward * employerGrowthMult).roundToInt().coerceAtLeast(1)
        val activePath = seededChar.career.pathId
        val updatedPathXp = seededChar.career.pathXp.toMutableMap()
        if (!activePath.isNullOrBlank()) {
            updatedPathXp[activePath] = (updatedPathXp[activePath] ?: 0) + xpAward
        }

        val certUsed = seededChar.career.certificationExamDoneThisYear || action == TrainingActionType.CERTIFICATION
        val nextEnergy = (seededChar.career.energyLevel - spec.energyCost).coerceIn(0, 100)
        val happinessDelta = when {
            passedExam == false -> -3
            action == TrainingActionType.CONFERENCE -> 2
            else -> 1
        }
        val msg = when {
            passedExam == true -> "Passed competency certification! Gained expertise and $xpAward career XP."
            passedExam == false -> "Missed the certification pass mark, though practice still sharpened your edge."
            fee > 0 -> "Completed ${trainingLabel(action)} (${formatMoney(fee, seededChar.countryCode)}): +$xpAward XP."
            else -> "Completed ${trainingLabel(action)}: +$xpAward XP."
        }

        val updated = seededChar.copy(
            stats = seededChar.stats.copy(
                money = seededChar.stats.money - fee,
                happiness = clampStat(seededChar.stats.happiness + happinessDelta),
                smarts = if (action == TrainingActionType.COURSE || action == TrainingActionType.SELF_STUDY) {
                    clampStat(seededChar.stats.smarts + 1)
                } else {
                    seededChar.stats.smarts
                }
            ),
            career = seededChar.career.copy(
                competencies = scores,
                competenciesSeeded = true,
                pathXp = updatedPathXp,
                roleXp = seededChar.career.roleXp + xpAward,
                energyLevel = nextEnergy,
                trainingActionsUsedThisYear = seededChar.career.trainingActionsUsedThisYear + 1,
                certificationExamDoneThisYear = certUsed,
                competencyIdleYears = idleMap
            ),
            eventLog = EventLogCap.prepend(seededChar.eventLog, msg)
        )
        val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
        return TrainingResult.Success(
            character = stamped,
            gainedCompetencies = gains,
            xpGained = xpAward,
            passedExam = passedExam,
            message = msg
        )
    }

    /**
     * Yearly update: resets training caps, credits active path/industry XP & competency usage,
     * applies inactivity decay (`>= 2` idle years), and executes the obsolescence hook.
     */
    fun tickCompetenciesYear(
        character: Character,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog,
        worldModifierProvider: WorldModifierProvider = DefaultWorldModifierProvider
    ): Character {
        val seeded = ensureCompetenciesInitialized(character)
        val scores = competencyMap(seeded).toMutableMap()
        val idleMap = seeded.career.competencyIdleYears.toMutableMap()

        val activeRole = seeded.career.roleId?.let(catalog::roleById)
        val activeIndustry = seeded.career.industryId?.let(catalog::industryById)
        val activePathId = seeded.career.pathId
        val activeTags = activeRole?.requiredCompetencies?.keys
            ?.mapNotNull { runCatching { CompetencyType.valueOf(it.uppercase()) }.getOrNull() }
            ?.toSet()
            .orEmpty()

        val updatedPathXp = seeded.career.pathXp.toMutableMap()
        val updatedIndustryYears = seeded.career.industryYears.toMutableMap()
        var roleXp = seeded.career.roleXp

        val agingTags = activeIndustry?.agingCompetencyTags
            ?.mapNotNull { runCatching { CompetencyType.valueOf(it.uppercase()) }.getOrNull() }
            ?.toSet()
            .orEmpty()
        val techShiftActive = seeded.worldState.enabled &&
            seeded.worldState.recentHeadlines.any { it.category == WorldCategory.TECH_ERA }
        val sectorBias = activeIndustry?.let {
            worldModifierProvider.modifiersFor(seeded).sectorBias(it.worldSector)
        } ?: 0f
        val obsolescenceUnderway = techShiftActive || sectorBias < 0f

        val activeEmployer = seeded.career.currentEmployerId?.let { seeded.career.employersById[it] }
        val employerGrowthMult = EmployerEngine.competencyGrowthMultiplier(activeEmployer)
        val highGrowthEmployer = (activeEmployer?.culture?.growth ?: 50) >= 72

        if (seeded.career.currentJob != null && !seeded.career.isRetired) {
            roleXp += ((15 + (seeded.career.performance / 12f).roundToInt().coerceIn(0, 10)) * employerGrowthMult)
                .roundToInt()
                .coerceAtLeast(5)
            if (!activePathId.isNullOrBlank()) {
                updatedPathXp[activePathId] = (updatedPathXp[activePathId] ?: 0) +
                    (18 * employerGrowthMult).roundToInt().coerceAtLeast(6)
            }
            val indId = seeded.career.industryId
            if (!indId.isNullOrBlank()) {
                updatedIndustryYears[indId] = (updatedIndustryYears[indId] ?: 0) + 1
            }
            activeTags.forEach { comp ->
                idleMap[comp] = 0
                val erodesWithoutTraining = comp in agingTags &&
                    obsolescenceUnderway &&
                    seeded.career.trainingActionsUsedThisYear == 0
                if (!erodesWithoutTraining && (scores[comp] ?: 0) < 92) {
                    val activeBump = if (highGrowthEmployer) 2 else 1
                    scores[comp] = ((scores[comp] ?: 25) + activeBump).coerceAtMost(100)
                }
            }
        }

        // Aging/obsolescence + dormant inactivity decay
        CompetencyType.entries.forEach { comp ->
            if (comp in activeTags && seeded.career.currentJob != null && !seeded.career.isRetired) {
                if (comp in agingTags && obsolescenceUnderway) {
                    // Rapid industry shifts erode un-renewed legacy tech edge unless kept sharp
                    val obsHit = if (seeded.career.trainingActionsUsedThisYear == 0) 1 else 0
                    if (obsHit > 0) {
                        scores[comp] = ((scores[comp] ?: 25) - obsHit).coerceAtLeast(MIN_COMPETENCY_FLOOR)
                    }
                }
            } else {
                val idle = (idleMap[comp] ?: 0) + 1
                idleMap[comp] = idle
                if (idle >= DORMANT_DECAY_YEARS) {
                    val decay = if (comp in agingTags && techShiftActive) 2 else 1
                    scores[comp] = ((scores[comp] ?: 25) - decay).coerceAtLeast(MIN_COMPETENCY_FLOOR)
                }
            }
        }

        return seeded.copy(
            career = seeded.career.copy(
                competencies = scores,
                competenciesSeeded = true,
                pathXp = updatedPathXp,
                industryYears = updatedIndustryYears,
                roleXp = roleXp,
                trainingActionsUsedThisYear = 0,
                certificationExamDoneThisYear = false,
                competencyIdleYears = idleMap
            )
        )
    }

    private fun worldObsolescenceBoostFactor(
        character: Character,
        role: Role?,
        catalog: CareerGraphCatalog,
        provider: WorldModifierProvider
    ): Float {
        if (role == null) return 1.0f
        val path = catalog.pathById(role.pathId) ?: return 1.0f
        val industry = catalog.industryById(path.industryId) ?: return 1.0f
        val bias = provider.modifiersFor(character).sectorBias(industry.worldSector)
        return (1.0f + bias * 0.4f).coerceIn(0.85f, 1.20f)
    }

    private fun resolveTrainingTargets(
        action: TrainingActionType,
        focus: CompetencyType?,
        role: Role?
    ): List<CompetencyType> {
        val roleReqPrimary = role?.requiredCompetencies?.entries
            ?.sortedByDescending { it.value }
            ?.mapNotNull { runCatching { CompetencyType.valueOf(it.key.uppercase()) }.getOrNull() }
            ?: listOf(CompetencyType.TECHNICAL, CompetencyType.ANALYTICAL)

        val primary = focus ?: when (action) {
            TrainingActionType.MENTOR_SESSION -> CompetencyType.LEADERSHIP
            TrainingActionType.CONFERENCE -> CompetencyType.COMMUNICATION
            else -> roleReqPrimary.firstOrNull() ?: CompetencyType.TECHNICAL
        }
        val secondary = when (action) {
            TrainingActionType.COURSE -> roleReqPrimary.firstOrNull { it != primary } ?: CompetencyType.ORGANISATION
            TrainingActionType.CERTIFICATION -> CompetencyType.ANALYTICAL
            TrainingActionType.STRETCH_ASSIGNMENT -> CompetencyType.LEADERSHIP
            TrainingActionType.MENTOR_SESSION -> CompetencyType.CARE_EMPATHY
            TrainingActionType.SELF_STUDY -> CompetencyType.RESILIENCE
            TrainingActionType.CONFERENCE -> CompetencyType.NEGOTIATION
        }
        return if (primary == secondary) listOf(primary) else listOf(primary, secondary)
    }

    fun trainingLabel(action: TrainingActionType): String = when (action) {
        TrainingActionType.COURSE -> "Professional Course"
        TrainingActionType.CERTIFICATION -> "Competency Certification"
        TrainingActionType.STRETCH_ASSIGNMENT -> "Stretch Assignment"
        TrainingActionType.MENTOR_SESSION -> "Mentor Coaching Session"
        TrainingActionType.SELF_STUDY -> "Self-Study Sprint"
        TrainingActionType.CONFERENCE -> "Industry Conference"
    }
}
