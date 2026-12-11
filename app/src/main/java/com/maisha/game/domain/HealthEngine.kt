// app/src/main/java/com/maisha/game/domain/HealthEngine.kt (modified — yearsUntreated increment)
package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.CareTier
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifestyleOption
import com.maisha.game.data.model.LifestyleState
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.CountryCatalog
import com.maisha.game.util.clampStat
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

sealed class DoctorResult {
    data class Treated(val character: Character) : DoctorResult()
    data class Failed(val character: Character) : DoctorResult()
}

@Singleton
class HealthEngine @Inject constructor() {

    /**
     * Random new illness if health is low enough and no untreated condition exists.
     *
     * @return A new [HealthCondition] or null if roll fails or character already has untreated illness.
     */
    fun rollForIllness(character: Character, rng: GameRandom = GameRandom.unseeded()): HealthCondition? {
        if (character.age < 3) return null
        if (character.activeConditions.any { !it.treated && !it.isChronic }) {
            return null
        }
        rollForChronicIllness(character, rng)?.let { return it }
        if (character.activeConditions.any { !it.treated }) {
            return null
        }
        val chance = illnessChance(character.stats.health, character.stats.happiness)
        if (rng.nextFloat() >= chance) return null

        val severity = when {
            character.stats.health < 30 -> if (rng.nextFloat() < 0.35f) 2 else 3
            character.stats.health < 55 -> if (rng.nextFloat() < 0.70f) 1 else 2
            else -> if (rng.nextFloat() < 0.82f) 1 else 2
        }.coerceIn(1, 3)

        return HealthCondition(
            id = rng.nextUuid(),
            name = illnessName(severity, rng),
            severity = severity
        )
    }

    /** Appends [condition] to [Character.activeConditions] and logs onset; no-op if id already present. */
    fun addCondition(character: Character, condition: HealthCondition): Character {
        if (character.activeConditions.any { it.id == condition.id }) return character
        return character.copy(
            activeConditions = character.activeConditions + condition,
            eventLog = EventLogCap.prepend(character.eventLog, "Fell ill with ${condition.name}.")
        )
    }

    /**
     * Yearly drain from untreated conditions: reduces health and increments [HealthCondition.yearsUntreated].
     */
    fun applyUntreatedConditions(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): Character {
        val draining = character.activeConditions.filter { condition ->
            !condition.treated || (condition.isChronic && condition.treated)
        }
        if (draining.isEmpty()) return character

        val totalDrain = draining.sumOf { condition ->
            if (condition.isChronic && condition.treated) {
                CHRONIC_MANAGED_DRAIN
            } else {
                severityDrain(condition.severity, rng)
            }
        }
        val updatedHealth = clampStat(character.stats.health - totalDrain)
        val updatedConditions = character.activeConditions.map { condition ->
            if (!condition.treated) {
                condition.copy(yearsUntreated = condition.yearsUntreated + 1)
            } else {
                condition
            }
        }
        return character.copy(
            stats = character.stats.copy(health = updatedHealth),
            activeConditions = updatedConditions
        )
    }

    /**
     * Late-life chronic illness roll (diabetes, hypertension, asthma).
     * Chronic conditions remain after treatment but with reduced yearly drain.
     */
    fun rollForChronicIllness(
        character: Character,
        rng: GameRandom = GameRandom.unseeded()
    ): HealthCondition? {
        if (character.age < CHRONIC_MIN_AGE) return null
        if (character.activeConditions.any { it.isChronic }) return null
        val chance = when {
            character.age >= 55 && character.stats.health < 60 -> 0.14f
            character.age >= 45 && character.stats.health < 70 -> 0.08f
            character.age >= 35 -> 0.04f
            else -> 0f
        }
        if (rng.nextFloat() >= chance) return null

        return HealthCondition(
            id = rng.nextUuid(),
            name = chronicIllnessName(rng),
            severity = 2,
            isChronic = true
        )
    }

    private fun chronicIllnessName(rng: GameRandom): String = listOf(
        "Type 2 diabetes",
        "Hypertension",
        "Asthma",
        "Arthritis"
    ).pickRandom(rng)

    /**
     * Estimates recovery probability percentage (1-99%) for a given condition and care tier.
     */
    fun calculateRecoveryOdds(
        character: Character,
        condition: HealthCondition,
        careTier: CareTier
    ): Int {
        val chance = treatmentSuccessChance(
            condition.name,
            condition.severity,
            careTier,
            character.lifestyle.hasHealthInsurance,
            character.stats.smarts,
            character.stats.health,
            character.age
        )
        return (chance * 100).roundToInt().coerceIn(1, 99)
    }

    /**
     * Pays for treatment of [conditionId]; deducts cost first, then rolls success by severity and care tier.
     *
     * @return [DoctorResult.Failed] if condition missing, already treated, or insufficient funds.
     */
    fun visitDoctor(
        character: Character,
        conditionId: String,
        careTier: CareTier = CareTier.PUBLIC_CLINIC,
        rng: GameRandom? = null
    ): DoctorResult {
        val index = character.activeConditions.indexOfFirst { it.id == conditionId }
        if (index == -1) return DoctorResult.Failed(character)

        val condition = character.activeConditions[index]
        if (condition.treated) return DoctorResult.Failed(character)

        val cost = treatmentCost(character, condition.severity, careTier)
        if (character.stats.money < cost) {
            return DoctorResult.Failed(character)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val successChance = treatmentSuccessChance(
            condition.name,
            condition.severity,
            careTier,
            character.lifestyle.hasHealthInsurance,
            character.stats.smarts,
            character.stats.health,
            character.age
        )
        val afterPayment = character.copy(
            stats = character.stats.copy(money = character.stats.money - cost)
        )

        return if (activeRng.nextFloat() < successChance) {
            val treatedCondition = condition.copy(treated = true)
            val updatedConditions = afterPayment.activeConditions.toMutableList().apply {
                this[index] = treatedCondition
            }
            val facility = when (careTier) {
                CareTier.PRIVATE_HOSPITAL -> CountryCatalog.flavorFor(character.countryCode).privateHospitalName
                CareTier.PUBLIC_CLINIC -> "public clinic"
                CareTier.ALTERNATIVE_MEDICINE -> "holistic wellness center"
                CareTier.MENTAL_WELLNESS -> "mental wellness clinic"
            }
            val recoveryMessage = if (condition.isChronic) {
                "Your ${condition.name} is now managed with ongoing care at $facility."
            } else {
                "Recovered from ${condition.name} after treatment at $facility."
            }
            var treatedChar = afterPayment.copy(
                activeConditions = updatedConditions,
                eventLog = EventLogCap.prepend(
                    afterPayment.eventLog,
                    recoveryMessage
                )
            )
            when (careTier) {
                CareTier.ALTERNATIVE_MEDICINE -> {
                    treatedChar = treatedChar.copy(
                        stats = treatedChar.stats.copy(
                            happiness = clampStat(treatedChar.stats.happiness + 5),
                            karma = clampStat(treatedChar.stats.karma + 4)
                        )
                    )
                }
                CareTier.MENTAL_WELLNESS -> {
                    treatedChar = treatedChar.copy(
                        stats = treatedChar.stats.copy(
                            happiness = clampStat(treatedChar.stats.happiness + 12)
                        )
                    )
                }
                CareTier.PUBLIC_CLINIC, CareTier.PRIVATE_HOSPITAL -> {}
            }
            DoctorResult.Treated(if (rng == null) GameRandom.stamp(treatedChar, activeRng) else treatedChar)
        } else {
            val failFacility = when (careTier) {
                CareTier.PRIVATE_HOSPITAL -> "hospital"
                CareTier.PUBLIC_CLINIC -> "clinic"
                CareTier.ALTERNATIVE_MEDICINE -> "holistic practice"
                CareTier.MENTAL_WELLNESS -> "therapy session"
            }
            var failChar = afterPayment.copy(
                eventLog = EventLogCap.prepend(
                    afterPayment.eventLog,
                    "Treatment for ${condition.name} at the $failFacility did not fully work."
                )
            )
            when (careTier) {
                CareTier.ALTERNATIVE_MEDICINE -> {
                    failChar = failChar.copy(
                        stats = failChar.stats.copy(
                            happiness = clampStat(failChar.stats.happiness + 3),
                            karma = clampStat(failChar.stats.karma + 2)
                        )
                    )
                }
                CareTier.MENTAL_WELLNESS -> {
                    failChar = failChar.copy(
                        stats = failChar.stats.copy(
                            happiness = clampStat(failChar.stats.happiness + 6)
                        )
                    )
                }
                CareTier.PUBLIC_CLINIC, CareTier.PRIVATE_HOSPITAL -> {}
            }
            DoctorResult.Failed(if (rng == null) GameRandom.stamp(failChar, activeRng) else failChar)
        }
    }

    /**
     * Backward-compatible overload accepting a boolean for private care.
     */
    fun visitDoctor(
        character: Character,
        conditionId: String,
        usePrivateCare: Boolean,
        rng: GameRandom? = null
    ): DoctorResult = visitDoctor(
        character,
        conditionId,
        if (usePrivateCare) CareTier.PRIVATE_HOSPITAL else CareTier.PUBLIC_CLINIC,
        rng
    )

    /** Convenience wrapper: treats the first untreated condition, if any. */
    fun visitFirstUntreatedCondition(
        character: Character,
        careTier: CareTier = CareTier.PUBLIC_CLINIC,
        rng: GameRandom? = null
    ): DoctorResult {
        val condition = character.activeConditions.firstOrNull { !it.treated }
            ?: return DoctorResult.Failed(character)
        return visitDoctor(character, condition.id, careTier, rng)
    }

    /** Backward-compatible wrapper for first untreated condition with boolean private care. */
    fun visitFirstUntreatedCondition(
        character: Character,
        usePrivateCare: Boolean,
        rng: GameRandom? = null
    ): DoctorResult = visitFirstUntreatedCondition(
        character,
        if (usePrivateCare) CareTier.PRIVATE_HOSPITAL else CareTier.PUBLIC_CLINIC,
        rng
    )

    /**
     * Yearly health loop: illness roll, untreated drain, lifestyle billing/benefits, chronic stress.
     * Active military deployments may add combat injuries or PTSD.
     */
    fun processHealthProgression(
        character: Character,
        rng: GameRandom? = null
    ): Character {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        var updated = character
        rollForIllness(updated, activeRng)?.let { condition ->
            updated = addCondition(updated, condition)
        }
        if (updated.career.isDeployed) {
            updated = applyDeploymentHazards(updated, activeRng)
        }
        updated = applyUntreatedConditions(updated, activeRng)
        updated = applyLifestyleCosts(updated)
        updated = applyLifestyleBenefits(updated)
        updated = applyChronicStress(updated)
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    /**
     * Combat-year injuries: physical trauma and PTSD rolls while [CareerState.isDeployed].
     */
    fun applyDeploymentHazards(
        character: Character,
        rng: GameRandom? = null
    ): Character {
        if (!character.career.isDeployed) return character
        val activeRng = rng ?: GameRandom.forCharacter(character)
        var updated = character
        if (activeRng.nextFloat() < DEPLOYMENT_INJURY_CHANCE) {
            val injury = HealthCondition(
                id = activeRng.nextUuid(),
                name = deploymentInjuryName(activeRng),
                severity = if (activeRng.nextFloat() < 0.4f) 3 else 2
            )
            updated = addCondition(updated, injury)
            updated = updated.copy(
                stats = updated.stats.copy(
                    health = clampStat(updated.stats.health - DEPLOYMENT_INJURY_HEALTH_HIT)
                )
            )
        }
        if (activeRng.nextFloat() < DEPLOYMENT_PTSD_CHANCE &&
            updated.activeConditions.none { it.name.equals(PTSD_CONDITION_NAME, ignoreCase = true) }
        ) {
            val ptsd = HealthCondition(
                id = activeRng.nextUuid(),
                name = PTSD_CONDITION_NAME,
                severity = 2
            )
            updated = addCondition(updated, ptsd)
            updated = updated.copy(
                stats = updated.stats.copy(
                    happiness = clampStat(updated.stats.happiness - DEPLOYMENT_PTSD_HAPPINESS_HIT)
                )
            )
        }
        return if (rng == null) GameRandom.stamp(updated, activeRng) else updated
    }

    private fun deploymentInjuryName(rng: GameRandom): String = listOf(
        "Combat injury",
        "Shrapnel wounds",
        "Blast trauma",
        "Field injury"
    ).pickRandom(rng)

    /**
     * Work-effort stress from [CareerEngine.workYear] or [CareerEngine.applyWorkEffort].
     * [WorkEffort.GRIND] doubles the penalty versus normal effort.
     */
    fun applyWorkEffortStress(
        character: Character,
        effort: WorkEffort,
        extraMultiplier: Float = 1f
    ): Character {
        if (character.career.currentJob == null || effort == WorkEffort.COAST) return character
        val effortMultiplier = when (effort) {
            WorkEffort.GRIND -> 2f
            WorkEffort.NORMAL -> 1f
            WorkEffort.COAST -> 0f
        }
        val multiplier = effortMultiplier * extraMultiplier.coerceAtLeast(1f)
        val healthDrain = (WORK_EFFORT_STRESS_HEALTH * multiplier).roundToInt()
        val happinessDrain = (WORK_EFFORT_STRESS_HAPPINESS * multiplier).roundToInt()
        return character.copy(
            stats = character.stats.copy(
                health = clampStat(character.stats.health - healthDrain),
                happiness = clampStat(character.stats.happiness - happinessDrain)
            )
        )
    }

    /** Enables or disables a recurring lifestyle subscription. */
    fun setLifestyleOption(
        character: Character,
        option: LifestyleOption,
        enabled: Boolean
    ): Character {
        if (enabled) {
            val yearlyCost = when (option) {
                LifestyleOption.GYM -> scaledLifestyleCost(GYM_YEARLY_COST, character.countryCode)
                LifestyleOption.DIET -> scaledLifestyleCost(DIET_YEARLY_COST, character.countryCode)
                LifestyleOption.THERAPIST -> scaledLifestyleCost(THERAPIST_YEARLY_COST, character.countryCode)
                LifestyleOption.HEALTH_INSURANCE -> scaledLifestyleCost(HEALTH_INSURANCE_YEARLY_COST, character.countryCode)
            }
            if (option == LifestyleOption.HEALTH_INSURANCE && character.age < 18) {
                return character
            }
            if (character.stats.money < yearlyCost) {
                return character
            }
        }

        val lifestyle = when (option) {
            LifestyleOption.GYM -> character.lifestyle.copy(hasGymMembership = enabled)
            LifestyleOption.DIET -> character.lifestyle.copy(isVegan = enabled)
            LifestyleOption.THERAPIST -> character.lifestyle.copy(hasTherapist = enabled)
            LifestyleOption.HEALTH_INSURANCE -> character.lifestyle.copy(hasHealthInsurance = enabled)
        }
        val logLine = when (option) {
            LifestyleOption.GYM -> if (enabled) "Joined a gym membership." else "Cancelled gym membership."
            LifestyleOption.DIET -> if (enabled) "Started a premium diet plan." else "Stopped premium diet plan."
            LifestyleOption.THERAPIST -> if (enabled) "Started seeing a therapist." else "Stopped therapy sessions."
            LifestyleOption.HEALTH_INSURANCE ->
                if (enabled) "Bought health insurance." else "Cancelled health insurance."
        }
        return character.copy(
            lifestyle = lifestyle,
            eventLog = EventLogCap.prepend(character.eventLog, logLine)
        )
    }

    fun yearlyLifestyleCost(lifestyle: LifestyleState, countryCode: String): Int {
        var total = 0
        if (lifestyle.hasGymMembership) total += scaledLifestyleCost(GYM_YEARLY_COST, countryCode)
        if (lifestyle.isVegan) total += scaledLifestyleCost(DIET_YEARLY_COST, countryCode)
        if (lifestyle.hasTherapist) total += scaledLifestyleCost(THERAPIST_YEARLY_COST, countryCode)
        if (lifestyle.hasHealthInsurance) {
            total += scaledLifestyleCost(HEALTH_INSURANCE_YEARLY_COST, countryCode)
        }
        return total
    }

    private fun scaledLifestyleCost(baseAmount: Int, countryCode: String): Int =
        com.maisha.game.data.EconomyScaler.scaleAmount(baseAmount, countryCode)

    private fun applyLifestyleCosts(character: Character): Character {
        val lifestyle = character.lifestyle
        if (!lifestyle.hasGymMembership && !lifestyle.isVegan &&
            !lifestyle.hasTherapist && !lifestyle.hasHealthInsurance
        ) {
            return character
        }

        var remaining = character.stats.money
        var nextLifestyle = lifestyle
        val cancelled = mutableListOf<String>()
        val country = character.countryCode

        fun tryBill(enabled: Boolean, cost: Int, cancel: (LifestyleState) -> LifestyleState, label: String) {
            if (!enabled) return
            if (remaining >= cost) {
                remaining -= cost
            } else {
                nextLifestyle = cancel(nextLifestyle)
                cancelled += label
            }
        }

        tryBill(
            lifestyle.hasGymMembership,
            scaledLifestyleCost(GYM_YEARLY_COST, country),
            { it.copy(hasGymMembership = false) },
            "gym membership"
        )
        tryBill(
            nextLifestyle.isVegan,
            scaledLifestyleCost(DIET_YEARLY_COST, country),
            { it.copy(isVegan = false) },
            "premium diet"
        )
        tryBill(
            nextLifestyle.hasTherapist,
            scaledLifestyleCost(THERAPIST_YEARLY_COST, country),
            { it.copy(hasTherapist = false) },
            "therapy"
        )
        tryBill(
            nextLifestyle.hasHealthInsurance,
            scaledLifestyleCost(HEALTH_INSURANCE_YEARLY_COST, country),
            { it.copy(hasHealthInsurance = false) },
            "health insurance"
        )

        var updated = character.copy(
            stats = character.stats.copy(money = remaining.coerceAtLeast(0)),
            lifestyle = nextLifestyle
        )
        if (cancelled.isNotEmpty()) {
            updated = updated.copy(
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Could not afford ${cancelled.joinToString(" and ")}; subscription ended."
                )
            )
        }
        return updated
    }

    private fun applyLifestyleBenefits(character: Character): Character {
        val lifestyle = character.lifestyle
        var healthBonus = 0
        var looksBonus = 0
        var happinessBonus = 0
        if (lifestyle.hasGymMembership) {
            healthBonus += GYM_HEALTH_BONUS
            looksBonus += GYM_LOOKS_BONUS
        }
        if (lifestyle.isVegan) {
            healthBonus += DIET_HEALTH_BONUS
            looksBonus += DIET_LOOKS_BONUS
        }
        if (lifestyle.hasTherapist) {
            happinessBonus += THERAPIST_HAPPINESS_BONUS
        }
        if (healthBonus == 0 && looksBonus == 0 && happinessBonus == 0 &&
            !lifestyle.hasGymMembership
        ) {
            return character
        }

        return character.copy(
            stats = character.stats.copy(
                health = clampStat(character.stats.health + healthBonus),
                looks = clampStat(character.stats.looks + looksBonus),
                happiness = clampStat(character.stats.happiness + happinessBonus)
            ),
            career = if (lifestyle.hasGymMembership) {
                character.career.copy(
                    athleticism = (character.career.athleticism + 2).coerceIn(0, 100)
                )
            } else {
                character.career
            }
        )
    }

    private fun applyChronicStress(character: Character): Character {
        if (character.age < 6) return character

        var healthDrain = 0
        var happinessDrain = 0

        if (character.age >= 18 && character.stats.money < 0) {
            healthDrain += DEBT_STRESS_HEALTH
            happinessDrain += DEBT_STRESS_HAPPINESS
        }

        character.career.currentJob?.let { job ->
            if (isDemandingJob(job)) {
                healthDrain += DEMANDING_JOB_STRESS_HEALTH
                happinessDrain += DEMANDING_JOB_STRESS_HAPPINESS
            }
        }

        if (character.lifestyle.hasTherapist) {
            healthDrain = (healthDrain * THERAPIST_STRESS_RELIEF).roundToInt()
            happinessDrain = (happinessDrain * THERAPIST_STRESS_RELIEF).roundToInt()
        }

        if (healthDrain == 0 && happinessDrain == 0) return character

        return character.copy(
            stats = character.stats.copy(
                health = clampStat(character.stats.health - healthDrain),
                happiness = clampStat(character.stats.happiness - happinessDrain)
            )
        )
    }

    private fun isDemandingJob(job: Job): Boolean {
        if (job.level >= DEMANDING_JOB_LEVEL) return true
        return job.id in DEMANDING_JOB_IDS ||
            job.title.contains("CEO", ignoreCase = true) ||
            job.title.contains("Surgeon", ignoreCase = true)
    }

    private fun illnessChance(health: Int, happiness: Int): Float {
        val normalized = (100 - health).coerceIn(0, 100) / 100f
        val moodPenalty = ((50 - happiness).coerceAtLeast(0) / 100f) * LOW_HAPPINESS_ILLNESS_BONUS
        return (BASE_ILLNESS_CHANCE + normalized * 0.22f + moodPenalty).coerceIn(0.02f, 0.34f)
    }

    private fun severityDrain(severity: Int, rng: GameRandom): Int = when (severity) {
        1 -> rng.nextInt(2, 5)
        2 -> rng.nextInt(4, 8)
        else -> rng.nextInt(6, 12)
    }

    private fun treatmentCost(
        character: Character,
        severity: Int,
        careTier: CareTier
    ): Int {
        if (character.age < 3) return 0 // Free pediatric healthcare during infancy
        val base = when (careTier) {
            CareTier.PUBLIC_CLINIC -> when (severity) {
                1 -> 2_000
                2 -> 6_000
                else -> 12_000
            }
            CareTier.PRIVATE_HOSPITAL -> when (severity) {
                1 -> 8_000
                2 -> 20_000
                else -> 45_000
            }
            CareTier.ALTERNATIVE_MEDICINE -> when (severity) {
                1 -> 1_000
                2 -> 3_000
                else -> 6_000
            }
            CareTier.MENTAL_WELLNESS -> when (severity) {
                1 -> 4_000
                2 -> 10_000
                else -> 18_000
            }
        }
        val scaled = EconomyScaler.scaleAmount(base, character.countryCode)
        return if (character.lifestyle.hasHealthInsurance && careTier != CareTier.ALTERNATIVE_MEDICINE) {
            (scaled * INSURANCE_COPAY_FRACTION).roundToInt().coerceAtLeast(1)
        } else {
            scaled
        }
    }

    private fun treatmentCost(
        character: Character,
        severity: Int,
        privateCare: Boolean
    ): Int = treatmentCost(
        character,
        severity,
        if (privateCare) CareTier.PRIVATE_HOSPITAL else CareTier.PUBLIC_CLINIC
    )

    fun estimateTreatmentCost(
        character: Character,
        severity: Int,
        careTier: CareTier
    ): Int = treatmentCost(character, severity, careTier)

    fun estimateTreatmentCost(
        character: Character,
        severity: Int,
        privateCare: Boolean
    ): Int = treatmentCost(character, severity, privateCare)

    private fun treatmentSuccessChance(
        conditionName: String,
        severity: Int,
        careTier: CareTier,
        insured: Boolean,
        smarts: Int,
        health: Int,
        age: Int
    ): Float {
        if (age < 3) return 0.95f // Infancy protection: pediatric care has high cure rate
        val isMental = conditionName.equals(PTSD_CONDITION_NAME, ignoreCase = true) ||
            conditionName.contains("stress", ignoreCase = true) ||
            conditionName.contains("depression", ignoreCase = true) ||
            conditionName.contains("burnout", ignoreCase = true)

        val base = when (careTier) {
            CareTier.PUBLIC_CLINIC -> when (severity) {
                1 -> 0.62f
                2 -> 0.48f
                else -> 0.35f
            }
            CareTier.PRIVATE_HOSPITAL -> when (severity) {
                1 -> 0.94f
                2 -> 0.88f
                else -> 0.80f
            }
            CareTier.ALTERNATIVE_MEDICINE -> when (severity) {
                1 -> 0.52f
                2 -> 0.38f
                else -> 0.25f
            }
            CareTier.MENTAL_WELLNESS -> {
                if (isMental) {
                    when (severity) {
                        1 -> 0.88f
                        2 -> 0.80f
                        else -> 0.72f
                    }
                } else {
                    when (severity) {
                        1 -> 0.55f
                        2 -> 0.42f
                        else -> 0.30f
                    }
                }
            }
        }
        val insuranceBoost = if (insured && careTier != CareTier.ALTERNATIVE_MEDICINE) 0.06f else 0f
        val smartsBoost = (smarts / 100f) * 0.05f
        val resilienceBoost = (health / 100f) * 0.04f
        return (base + insuranceBoost + smartsBoost + resilienceBoost).coerceIn(0.10f, 0.98f)
    }

    private fun treatmentSuccessChance(
        severity: Int,
        privateCare: Boolean,
        insured: Boolean,
        smarts: Int,
        health: Int
    ): Float = treatmentSuccessChance(
        "",
        severity,
        if (privateCare) CareTier.PRIVATE_HOSPITAL else CareTier.PUBLIC_CLINIC,
        insured,
        smarts,
        health,
        18
    )

    private fun illnessName(severity: Int, rng: GameRandom): String {
        val minor = listOf("Common cold", "Mild flu", "Stomach bug", POOR_EYESIGHT_CONDITION)
        val moderate = listOf("Typhoid", "Malaria", "Persistent infection")
        val serious = listOf("Severe pneumonia", "Complicated malaria", "Major infection")
        return when (severity) {
            1 -> minor.pickRandom(rng)
            2 -> moderate.pickRandom(rng)
            else -> serious.pickRandom(rng)
        }
    }

    enum class VitalityTier {
        PEAK,
        STABLE,
        COMPROMISED,
        CRITICAL
    }

    fun getVitalityTier(health: Int): VitalityTier = when {
        health >= 80 -> VitalityTier.PEAK
        health >= 50 -> VitalityTier.STABLE
        health >= 30 -> VitalityTier.COMPROMISED
        else -> VitalityTier.CRITICAL
    }

    fun expectedAnnualDrain(condition: HealthCondition): Int {
        if (condition.isChronic && condition.treated) return CHRONIC_MANAGED_DRAIN
        return when (condition.severity) {
            1 -> 3
            2 -> 6
            else -> 9
        }
    }

    fun totalAnnualDrain(character: Character): Int {
        val draining = character.activeConditions.filter { !it.treated || (it.isChronic && it.treated) }
        return draining.sumOf { expectedAnnualDrain(it) }
    }

    companion object {
        const val HEALTH_TAG = "health"
        const val CRIME_TAG = "crime"
        const val POOR_EYESIGHT_CONDITION = "Poor Eyesight"
        const val PTSD_CONDITION_NAME = "PTSD"
        private const val DEPLOYMENT_INJURY_CHANCE = 0.28f
        private const val DEPLOYMENT_PTSD_CHANCE = 0.18f
        private const val DEPLOYMENT_INJURY_HEALTH_HIT = 12
        private const val DEPLOYMENT_PTSD_HAPPINESS_HIT = 10
        private const val BASE_ILLNESS_CHANCE = 0.035f
        private const val LOW_HAPPINESS_ILLNESS_BONUS = 0.10f

        const val GYM_YEARLY_COST = 24_000
        const val DIET_YEARLY_COST = 42_000
        const val THERAPIST_YEARLY_COST = 60_000
        const val HEALTH_INSURANCE_YEARLY_COST = 36_000
        private const val INSURANCE_COPAY_FRACTION = 0.35

        private const val GYM_HEALTH_BONUS = 3
        private const val GYM_LOOKS_BONUS = 2
        private const val DIET_HEALTH_BONUS = 2
        private const val DIET_LOOKS_BONUS = 1
        private const val THERAPIST_HAPPINESS_BONUS = 3
        private const val THERAPIST_STRESS_RELIEF = 0.5f

        private const val HIGH_DEBT_MONEY_THRESHOLD = 10_000
        private const val DEBT_STRESS_HEALTH = 2
        private const val DEBT_STRESS_HAPPINESS = 3
        private const val DEMANDING_JOB_LEVEL = 3
        private const val DEMANDING_JOB_STRESS_HEALTH = 2
        private const val DEMANDING_JOB_STRESS_HAPPINESS = 2
        private const val WORK_EFFORT_STRESS_HEALTH = 2
        private const val CHRONIC_MIN_AGE = 35
        private const val CHRONIC_MANAGED_DRAIN = 1
        private const val WORK_EFFORT_STRESS_HAPPINESS = 1

        private val DEMANDING_JOB_IDS = setOf(
            "software_developer",
            "engineer",
            "nurse"
        )
    }
}
