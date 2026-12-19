// app/src/main/java/com/maisha/game/domain/CrimeEngine.kt
package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrimeTarget
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.LawyerTier
import com.maisha.game.data.model.PrisonActivity
import com.maisha.game.data.model.PrisonGang
import com.maisha.game.data.model.TrialDefenseStrategy
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow
import kotlin.math.roundToInt

sealed class CrimeResult {
    data class Success(val character: Character, val moneyGained: Int) : CrimeResult()
    data class Caught(val character: Character) : CrimeResult()
}

sealed class TrialResult {
    data class Sentenced(val character: Character, val sentenceYears: Int) : TrialResult()
    data class Acquitted(val character: Character) : TrialResult()
    data object Ineligible : TrialResult()
}

sealed class PrisonActivityResult {
    data class Success(val character: Character) : PrisonActivityResult()
    data object Ineligible : PrisonActivityResult()
}

sealed class ExpungementResult {
    data class Success(val character: Character) : ExpungementResult()
    data class Denied(val character: Character) : ExpungementResult()
    data object Ineligible : ExpungementResult()
    data object InsufficientFunds : ExpungementResult()
}

@Singleton
class CrimeEngine @Inject constructor() {

    /**
     * Attempts a crime if the character is at least [MIN_CRIME_AGE], not incarcerated, and not awaiting trial.
     *
     * Success chance scales with smarts; failure routes through [processArrest].
     */
    fun attemptCrime(character: Character, crimeType: CrimeType, rng: GameRandom? = null): CrimeResult {
        val record = character.criminalRecord
        if (record.currentlyIncarcerated || record.awaitingTrial) {
            return CrimeResult.Caught(character)
        }
        if (character.age < MIN_CRIME_AGE) {
            return CrimeResult.Caught(character)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val attemptsSoFar = record.crimeAttemptsThisYear
        val chance = successChance(character, crimeType, attemptsSoFar)
        val result = if (activeRng.nextFloat() < chance) {
            val moneyGained = moneyReward(crimeType, character.countryCode, activeRng)
            val updatedHeat = (record.heatLevel + 8).coerceIn(0, 100)
            val updated = character.copy(
                stats = character.stats.copy(
                    money = character.stats.money + moneyGained
                ),
                criminalRecord = record.copy(heatLevel = updatedHeat)
            )
            CrimeResult.Success(updated, moneyGained)
        } else {
            val arrested = processArrest(character, crimeType)
            val updatedHeat = (arrested.criminalRecord.heatLevel + 30).coerceIn(0, 100)
            CrimeResult.Caught(arrested.copy(criminalRecord = arrested.criminalRecord.copy(heatLevel = updatedHeat)))
        }
        val recorded = recordCrimeAttempt(result)
        return if (rng == null) {
            when (recorded) {
                is CrimeResult.Success -> recorded.copy(character = GameRandom.stamp(recorded.character, activeRng))
                is CrimeResult.Caught -> recorded.copy(character = GameRandom.stamp(recorded.character, activeRng))
            }
        } else {
            recorded
        }
    }

    /**
     * Executes a specialized crime target (Burglary, GTA, Heist).
     * Success scales with smarts, notoriety, traits, and prior casing reconnaissance.
     */
    fun attemptTargetedCrime(
        character: Character,
        target: CrimeTarget,
        rng: GameRandom? = null
    ): CrimeResult {
        val record = character.criminalRecord
        val minAge = when (target.category) {
            "Armed Heist" -> 18
            else -> 16
        }
        if (record.currentlyIncarcerated || record.awaitingTrial || character.age < minAge) {
            return CrimeResult.Caught(character)
        }

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val smartsFactor = character.stats.smarts / 100f * 0.35f
        val notorietyFactor = (record.notoriety / 100f) * 0.15f
        val attemptPenalty = (record.crimeAttemptsThisYear * 0.15f)
        val heatPenalty = (record.heatLevel / 100f * 0.25f)
        val casedBonus = if (record.casedTarget == target) 0.20f else 0.0f
        val traitDelta = TraitEngine.modifiersFor(character).crimeSuccessDelta
        val chance = (1.0f - target.difficulty + smartsFactor + notorietyFactor + casedBonus - attemptPenalty - heatPenalty + traitDelta)
            .coerceIn(0.08f, 0.90f)

        val heatGain = when (target.category) {
            "Armed Heist" -> 30
            else -> 15
        }

        val result = if (activeRng.nextFloat() < chance) {
            val reward = EconomyScaler.scaleAmount(target.baseReward, character.countryCode)
            val updatedNotoriety = (record.notoriety + target.notorietyGain).coerceIn(0, 100)
            val updatedHeat = (record.heatLevel + heatGain).coerceIn(0, 100)
            val updated = character.copy(
                stats = character.stats.copy(
                    money = character.stats.money + reward,
                    happiness = clampStat(character.stats.happiness + 8)
                ),
                criminalRecord = record.copy(
                    notoriety = updatedNotoriety,
                    heatLevel = updatedHeat,
                    casedTarget = null
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Pulled off the ${target.category} target (${target.name.lowercase().replace('_', ' ')})! Scored ${formatMoney(reward, character.countryCode)}."
                )
            )
            CrimeResult.Success(updated, reward)
        } else {
            val arrested = processArrest(character, CrimeType.FRAUD)
            val updatedHeat = (arrested.criminalRecord.heatLevel + 40).coerceIn(0, 100)
            CrimeResult.Caught(
                arrested.copy(
                    criminalRecord = arrested.criminalRecord.copy(
                        heatLevel = updatedHeat,
                        casedTarget = null
                    ),
                    eventLog = EventLogCap.prepend(
                        arrested.eventLog,
                        "Caught during attempted ${target.category}! The police surrounded the scene."
                    )
                )
            )
        }
        val recorded = recordCrimeAttempt(result)
        return if (rng == null) {
            when (recorded) {
                is CrimeResult.Success -> recorded.copy(character = GameRandom.stamp(recorded.character, activeRng))
                is CrimeResult.Caught -> recorded.copy(character = GameRandom.stamp(recorded.character, activeRng))
            }
        } else {
            recorded
        }
    }

    /**
     * Cases out a specialized target in advance, mapping security to increase execution odds.
     */
    fun caseTarget(character: Character, target: CrimeTarget): Character {
        val record = character.criminalRecord
        val minAge = when (target.category) {
            "Armed Heist" -> 18
            else -> 16
        }
        if (record.currentlyIncarcerated || record.awaitingTrial || character.age < minAge) {
            return character
        }
        val updatedHeat = (record.heatLevel + 5).coerceIn(0, 100)
        return character.copy(
            criminalRecord = record.copy(
                casedTarget = target,
                heatLevel = updatedHeat
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Cased out the ${target.category} target (${target.name.lowercase().replace('_', ' ')}). Security rhythms mapped (+Planning bonus, +5 Heat)."
            )
        )
    }

    /**
     * Burns off police heat by staying off the streets in a safehouse.
     */
    fun layLow(character: Character): Character {
        val record = character.criminalRecord
        if (record.currentlyIncarcerated || record.awaitingTrial || record.heatActionDoneThisYear) {
            return character
        }
        val cooledHeat = (record.heatLevel - 35).coerceAtLeast(0)
        return character.copy(
            criminalRecord = record.copy(
                heatLevel = cooledHeat,
                heatActionDoneThisYear = true
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Laid low in a safehouse off the radar. Police heat cooled down (-35 Heat)."
            )
        )
    }

    /**
     * Bribes an underworld informant to scrub tips and misdirect police inquiries.
     */
    fun bribeInformant(character: Character): Character {
        val record = character.criminalRecord
        if (record.currentlyIncarcerated || record.awaitingTrial || record.heatActionDoneThisYear) {
            return character
        }
        val bribeCost = EconomyScaler.scaleAmount(12_000, character.countryCode)
        if (character.stats.money < bribeCost) return character

        val cooledHeat = (record.heatLevel - 60).coerceAtLeast(0)
        return character.copy(
            stats = character.stats.copy(money = character.stats.money - bribeCost),
            criminalRecord = record.copy(
                heatLevel = cooledHeat,
                heatActionDoneThisYear = true
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Bribed an underworld informant with ${formatMoney(bribeCost, character.countryCode)} to misdirect police investigations (-60 Heat)."
            )
        )
    }

    /**
     * Cools down heat and resets yearly crime limits at age-up.
     */
    fun coolDownYear(character: Character): Character {
        val record = character.criminalRecord
        val newHeat = (record.heatLevel - 20).coerceAtLeast(0)
        return character.copy(
            criminalRecord = record.copy(
                heatLevel = newHeat,
                heatActionDoneThisYear = false,
                crimeAttemptsThisYear = 0,
                prisonJobDoneThisYear = false,
                inmateRivalryHeat = (record.inmateRivalryHeat - 15).coerceAtLeast(0)
            )
        )
    }

    private fun recordCrimeAttempt(result: CrimeResult): CrimeResult {
        val bumped = { character: Character ->
            character.copy(
                criminalRecord = character.criminalRecord.copy(
                    crimeAttemptsThisYear = character.criminalRecord.crimeAttemptsThisYear + 1
                )
            )
        }
        return when (result) {
            is CrimeResult.Success -> CrimeResult.Success(bumped(result.character), result.moneyGained)
            is CrimeResult.Caught -> CrimeResult.Caught(bumped(result.character))
        }
    }

    /**
     * Records arrest and enters [CriminalRecord.awaitingTrial]; sentencing is deferred to [goToTrial].
     */
    fun processArrest(character: Character, crimeType: CrimeType): Character {
        val record = character.criminalRecord
        val newTimesArrested = record.timesArrested + 1
        val updatedRecord = record.copy(
            hasRecord = true,
            timesArrested = newTimesArrested,
            awaitingTrial = true,
            pendingCrimeType = crimeType.name,
            currentlyIncarcerated = false,
            yearsRemaining = 0,
            totalSentenceYears = 0,
            yearsServed = 0,
            negativePrisonEvents = 0,
            paroleBonus = 0,
            lastArrestAge = character.age
        )
        val logEntry = when (crimeType) {
            CrimeType.PICKPOCKET -> "Caught pickpocketing. Awaiting trial."
            CrimeType.SHOPLIFT -> "Caught shoplifting. Awaiting trial."
            CrimeType.FRAUD -> "Caught committing fraud. Awaiting trial."
        }
        return character.copy(
            criminalRecord = updatedRecord,
            career = character.career.currentJob?.let { job ->
                character.career.copy(
                    currentJob = null,
                    yearsAtCurrentJob = 0,
                    jobHistory = character.career.jobHistory + job.title
                )
            } ?: character.career,
            eventLog = EventLogCap.prepend(character.eventLog, logEntry),
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness - 12)
            )
        )
    }

    fun lawyerFee(lawyerTier: LawyerTier, netWorth: Int): Int = when (lawyerTier) {
        LawyerTier.PUBLIC_DEFENDER -> 0
        LawyerTier.AVERAGE -> (netWorth * AVERAGE_LAWYER_NET_WORTH_RATE).roundToInt().coerceAtLeast(AVERAGE_LAWYER_MIN_FEE)
        LawyerTier.EXPENSIVE -> (netWorth * EXPENSIVE_LAWYER_NET_WORTH_RATE).roundToInt().coerceAtLeast(EXPENSIVE_LAWYER_MIN_FEE)
    }

    fun canAffordLawyer(character: Character, lawyerTier: LawyerTier, netWorth: Int): Boolean =
        character.stats.money >= lawyerFee(lawyerTier, netWorth)

    sealed class BailResult {
        data class Success(val character: Character, val message: String) : BailResult()
        data object Ineligible : BailResult()
        data object InsufficientFunds : BailResult()
    }

    fun bailAmount(character: Character): Int {
        val record = character.criminalRecord
        val baseKenya = when (record.pendingCrimeType) {
            CrimeType.FRAUD.name -> 32_000
            CrimeType.SHOPLIFT.name -> 16_000
            CrimeType.PICKPOCKET.name -> 10_000
            else -> 18_000
        }
        val heatExtra = (record.heatLevel * 200) + (record.timesArrested * 4_000)
        return EconomyScaler.scaleAmount(baseKenya + heatExtra, character.countryCode)
    }

    fun canPostBail(character: Character): Boolean {
        val record = character.criminalRecord
        return character.alive &&
            record.awaitingTrial &&
            !record.bailPosted &&
            record.heatLevel < 90
    }

    fun postBail(character: Character): BailResult {
        if (!canPostBail(character)) return BailResult.Ineligible
        val fee = bailAmount(character)
        if (character.stats.money < fee) return BailResult.InsufficientFunds
        val record = character.criminalRecord
        val msg = "Posted ${formatMoney(fee, character.countryCode)} bail — defending case outside custody (+8% courtroom standing)."
        val updated = character.copy(
            stats = character.stats.copy(
                money = character.stats.money - fee,
                happiness = clampStat(character.stats.happiness + 5)
            ),
            criminalRecord = record.copy(
                bailPosted = true,
                heatLevel = (record.heatLevel - 20).coerceAtLeast(0)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return BailResult.Success(updated, msg)
    }

    /**
     * Resolves a pending trial with the chosen [lawyerTier] and tactical [strategy].
     * Public defenders are free but yield harsh sentences; expensive counsel + bail + tactics improve odds.
     */
    fun goToTrial(
        character: Character,
        lawyerTier: LawyerTier,
        netWorth: Int,
        strategy: TrialDefenseStrategy = TrialDefenseStrategy.PLEAD_NOT_GUILTY,
        rng: GameRandom? = null
    ): TrialResult {
        val record = character.criminalRecord
        if (!record.awaitingTrial || record.pendingCrimeType == null) return TrialResult.Ineligible

        val crimeType = runCatching {
            CrimeType.valueOf(record.pendingCrimeType)
        }.getOrNull() ?: return TrialResult.Ineligible

        val fee = lawyerFee(lawyerTier, netWorth)
        if (fee > character.stats.money) return TrialResult.Ineligible

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val maxSentence = maxSentenceYears(crimeType, record.timesArrested, activeRng)
        val acquittalChance = calculateAcquittalChance(character, lawyerTier, strategy)
        val roll = activeRng.nextFloat()
        val outcome = resolveTrialOutcome(lawyerTier, strategy, acquittalChance, roll, maxSentence)

        val afterFee = character.copy(
            stats = character.stats.copy(money = character.stats.money - fee)
        )

        val trialResult = when (outcome) {
            TrialOutcome.Acquitted -> TrialResult.Acquitted(
                afterFee.copy(
                    criminalRecord = clearedTrialState(record),
                    eventLog = EventLogCap.prepend(
                        afterFee.eventLog,
                        "Acquitted at trial (${strategy.label}) with ${lawyerLabel(lawyerTier)}."
                    ),
                    stats = afterFee.stats.copy(
                        happiness = clampStat(afterFee.stats.happiness + 6)
                    )
                )
            )
            is TrialOutcome.Sentenced -> {
                val sentence = outcome.years
                val incarcerated = sentence > 0
                TrialResult.Sentenced(
                    afterFee.copy(
                        criminalRecord = record.copy(
                            awaitingTrial = false,
                            pendingCrimeType = null,
                            bailPosted = false,
                            currentlyIncarcerated = incarcerated,
                            yearsRemaining = sentence,
                            totalSentenceYears = sentence,
                            yearsServed = 0,
                            negativePrisonEvents = 0,
                            paroleBonus = 0
                        ),
                        eventLog = EventLogCap.prepend(
                            afterFee.eventLog,
                            trialSentenceLog(crimeType, sentence, lawyerTier)
                        ),
                        stats = afterFee.stats.copy(
                            happiness = clampStat(afterFee.stats.happiness - if (incarcerated) 10 else 4)
                        )
                    ),
                    sentenceYears = sentence
                )
            }
        }
        return if (rng == null) {
            when (trialResult) {
                is TrialResult.Acquitted -> trialResult.copy(character = GameRandom.stamp(trialResult.character, activeRng))
                is TrialResult.Sentenced -> trialResult.copy(character = GameRandom.stamp(trialResult.character, activeRng))
                TrialResult.Ineligible -> trialResult
            }
        } else {
            trialResult
        }
    }

    /** Applies prison-event choice effects to parole eligibility and roll bonus. */
    fun applyPrisonChoiceEffect(character: Character, paroleEffect: Int): Character {
        if (!character.criminalRecord.currentlyIncarcerated || paroleEffect == 0) return character
        val record = character.criminalRecord
        return character.copy(
            criminalRecord = record.copy(
                negativePrisonEvents = if (paroleEffect < 0) {
                    record.negativePrisonEvents + 1
                } else {
                    record.negativePrisonEvents
                },
                paroleBonus = (record.paroleBonus + paroleEffect).coerceAtLeast(0)
            )
        )
    }

    /**
     * Advances incarceration by one year: parole roll, sentence decrement, happiness penalty, release log.
     */
    fun serveYear(character: Character, rng: GameRandom? = null): Character {
        val record = character.criminalRecord
        if (!record.currentlyIncarcerated) return character

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val yearsServed = record.yearsServed + 1
        val minServedForParole = (record.totalSentenceYears * PAROLE_MIN_SERVED_FRACTION)
            .roundToInt()
            .coerceAtLeast(1)
        val paroleEligible = yearsServed >= minServedForParole &&
            record.negativePrisonEvents == 0 &&
            record.totalSentenceYears > 0

        if (paroleEligible && activeRng.nextFloat() < paroleChance(record)) {
            val yearsLabel = if (yearsServed == 1) "1 year" else "$yearsServed years"
            val released = releaseFromPrison(
                character = character.copy(
                    criminalRecord = record.copy(yearsServed = yearsServed)
                ),
                logMessage = "Released on parole after $yearsLabel served."
            )
            return if (rng == null) GameRandom.stamp(released, activeRng) else released
        }

        val remaining = (record.yearsRemaining - 1).coerceAtLeast(0)
        val stillInside = remaining > 0
        val updatedRecord = record.copy(
            yearsServed = yearsServed,
            yearsRemaining = remaining,
            currentlyIncarcerated = stillInside,
            prisonJobDoneThisYear = false,
            inmateRivalryHeat = (record.inmateRivalryHeat - 10).coerceAtLeast(0)
        )

        if (!stillInside) {
            val released = releaseFromPrison(
                character.copy(criminalRecord = updatedRecord),
                logMessage = "Released from prison."
            )
            return if (rng == null) GameRandom.stamp(released, activeRng) else released
        }

        val served = character.copy(
            criminalRecord = updatedRecord,
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness - INCARCERATION_HAPPINESS_PENALTY)
            )
        )
        return if (rng == null) GameRandom.stamp(served, activeRng) else served
    }

    fun paroleEligible(record: CriminalRecord): Boolean {
        if (!record.currentlyIncarcerated || record.totalSentenceYears <= 0) return false
        val minServed = (record.totalSentenceYears * PAROLE_MIN_SERVED_FRACTION)
            .roundToInt()
            .coerceAtLeast(1)
        return record.yearsServed >= minServed && record.negativePrisonEvents == 0
    }

    fun paroleChance(record: CriminalRecord): Float =
        (PAROLE_BASE_CHANCE + record.paroleBonus * PAROLE_BONUS_PER_POINT).coerceAtMost(PAROLE_MAX_CHANCE)

    fun calculateTargetCrimeSuccessChance(character: Character, target: CrimeTarget): Float {
        val record = character.criminalRecord
        val smartsFactor = character.stats.smarts / 100f * 0.35f
        val notorietyFactor = (record.notoriety / 100f) * 0.15f
        val attemptPenalty = (record.crimeAttemptsThisYear * 0.15f)
        val heatPenalty = (record.heatLevel / 100f * 0.25f)
        val casedBonus = if (record.casedTarget == target) 0.20f else 0.0f
        return (1.0f - target.difficulty + smartsFactor + notorietyFactor + casedBonus - attemptPenalty - heatPenalty).coerceIn(0.08f, 0.90f)
    }

    fun calculateProsecutionStrength(character: Character): Float {
        val record = character.criminalRecord
        val baseFromHeat = (record.heatLevel / 100f) * 0.45f
        val arrestDrag = (record.timesArrested * 0.08f).coerceAtMost(0.30f)
        val crimeSeverity = when (record.pendingCrimeType) {
            CrimeType.FRAUD.name -> 0.35f
            CrimeType.SHOPLIFT.name -> 0.20f
            CrimeType.PICKPOCKET.name -> 0.15f
            else -> 0.25f
        }
        return (crimeSeverity + baseFromHeat + arrestDrag).coerceIn(0.20f, 0.95f)
    }

    fun calculateAcquittalChance(
        character: Character,
        tier: LawyerTier,
        strategy: TrialDefenseStrategy = TrialDefenseStrategy.PLEAD_NOT_GUILTY
    ): Float {
        val prosStrength = calculateProsecutionStrength(character)
        val smartsDefense = (character.stats.smarts / 100f) * 0.15f
        val karmaBonus = if (character.stats.karma >= 60) 0.10f else 0.0f
        val bailBonus = if (character.criminalRecord.bailPosted) 0.08f else 0.0f
        val strategyDelta = when (strategy) {
            TrialDefenseStrategy.PLEAD_NOT_GUILTY -> 0f
            TrialDefenseStrategy.CHALLENGE_EVIDENCE -> if (character.stats.smarts >= 60 && tier != LawyerTier.PUBLIC_DEFENDER) 0.14f else 0.03f
            TrialDefenseStrategy.PLEA_BARGAIN -> -0.12f
            TrialDefenseStrategy.CHARACTER_APPEAL -> if (character.stats.karma >= 55) 0.12f else -0.02f
        }
        val lawyerSkill = when (tier) {
            LawyerTier.PUBLIC_DEFENDER -> 0.10f
            LawyerTier.AVERAGE -> 0.40f
            LawyerTier.EXPENSIVE -> 0.75f
        }
        return (lawyerSkill + smartsDefense + karmaBonus + bailBonus + strategyDelta - prosStrength * 0.48f)
            .coerceIn(0.04f, 0.94f)
    }

    fun calculateEscapeChance(character: Character): Float {
        val record = character.criminalRecord
        val smartsFactor = (character.stats.smarts / 100f) * 0.35f
        val standingFactor = (record.cellblockStanding / 100f) * 0.25f
        val notorietyFactor = (record.notoriety / 100f) * 0.20f
        val gangBonus = if (record.prisonGang != PrisonGang.NONE) 0.15f else 0.0f
        val pastAttemptPenalty = (record.escapeAttemptsCount * 0.08f).coerceAtMost(0.24f)
        return (smartsFactor + standingFactor + notorietyFactor + gangBonus - pastAttemptPenalty).coerceIn(0.10f, 0.75f)
    }

    fun prisonFacilityName(sentenceYears: Int): String = when {
        sentenceYears >= 15 -> "Maximum Security Penitentiary"
        sentenceYears >= 5 -> "Medium Security Correctional Center"
        else -> "County Detention Facility"
    }

    fun gangLabel(gang: PrisonGang): String = when (gang) {
        PrisonGang.NONE -> "Independent Inmate"
        PrisonGang.YARD_SYNDICATE -> "Yard Syndicate"
        PrisonGang.LIFER_CREW -> "Lifer Crew"
        PrisonGang.BLOCK_BROTHERHOOD -> "Block Brotherhood"
    }

    fun performPrisonActivity(
        character: Character,
        activity: PrisonActivity,
        rng: GameRandom? = null
    ): PrisonActivityResult {
        if (!character.alive || !character.criminalRecord.currentlyIncarcerated) {
            return PrisonActivityResult.Ineligible
        }
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val record = character.criminalRecord
        val updated = when (activity) {
            PrisonActivity.WORK_DETAIL -> {
                val pay = EconomyScaler.scaleAmount(PRISON_WORK_PAY_KENYA, character.countryCode)
                val newStanding = (record.cellblockStanding + 4).coerceIn(0, 100)
                character.copy(
                    stats = character.stats.copy(
                        money = character.stats.money + pay,
                        happiness = clampStat(character.stats.happiness + 2)
                    ),
                    criminalRecord = record.copy(
                        cellblockStanding = newStanding,
                        prisonJobDoneThisYear = true
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "You worked prison detail and earned ${formatMoney(pay, character.countryCode)} (+4 Cellblock Respect)."
                    )
                )
            }
            PrisonActivity.LIBRARY -> {
                val newSmarts = clampStat(character.stats.smarts + 2)
                character.copy(
                    stats = character.stats.copy(
                        smarts = newSmarts,
                        happiness = clampStat(character.stats.happiness + 1)
                    ),
                    criminalRecord = record.copy(paroleBonus = record.paroleBonus + 1),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "You studied criminal law and case precedents in the prison library (+1 Parole Prep)."
                    )
                )
            }
            PrisonActivity.EXERCISE -> {
                val newHealth = clampStat(character.stats.health + 3)
                val newStanding = (record.cellblockStanding + 5).coerceIn(0, 100)
                character.copy(
                    stats = character.stats.copy(
                        health = newHealth,
                        happiness = clampStat(character.stats.happiness + 1)
                    ),
                    criminalRecord = record.copy(cellblockStanding = newStanding),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "You hit the iron weights in the yard (+5 Cellblock Respect, intimidation up)."
                    )
                )
            }
            PrisonActivity.GOOD_BEHAVIOR -> {
                val newHeat = (record.inmateRivalryHeat - 10).coerceAtLeast(0)
                character.copy(
                    criminalRecord = record.copy(
                        paroleBonus = record.paroleBonus + 2,
                        inmateRivalryHeat = newHeat
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness - 1)
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "You kept your head down, avoided prison drama, and earned good behavior credit (+2 Parole Points)."
                    )
                )
            }
            PrisonActivity.PRISON_YARD_GANG -> {
                val nextGang = when (record.prisonGang) {
                    PrisonGang.NONE -> PrisonGang.YARD_SYNDICATE
                    PrisonGang.YARD_SYNDICATE -> PrisonGang.LIFER_CREW
                    PrisonGang.LIFER_CREW -> PrisonGang.BLOCK_BROTHERHOOD
                    PrisonGang.BLOCK_BROTHERHOOD -> PrisonGang.BLOCK_BROTHERHOOD
                }
                val newNotoriety = (record.notoriety + 12).coerceIn(0, 100)
                val newStanding = (record.cellblockStanding + 18).coerceIn(0, 100)
                val newRivalry = (record.inmateRivalryHeat + 20).coerceIn(0, 100)
                character.copy(
                    criminalRecord = record.copy(
                        prisonGang = nextGang,
                        notoriety = newNotoriety,
                        cellblockStanding = newStanding,
                        inmateRivalryHeat = newRivalry,
                        paroleBonus = (record.paroleBonus - 1).coerceAtLeast(0)
                    ),
                    stats = character.stats.copy(
                        happiness = clampStat(character.stats.happiness + 4)
                    ),
                    eventLog = EventLogCap.prepend(
                        character.eventLog,
                        "Aligned with the ${gangLabel(nextGang)} in the prison yard (+18 Respect, +12 Notoriety, -1 Parole Bonus)."
                    )
                )
            }
            PrisonActivity.PRISON_ESCAPE_ATTEMPT -> {
                val escapeChance = calculateEscapeChance(character)
                resolvePrisonEscapeOutcome(character, escaped = activeRng.nextFloat() < escapeChance)
            }
            PrisonActivity.PAROLE_HEARING_APPEAL -> {
                if (paroleEligible(record)) {
                    val chance = paroleChance(record)
                    if (activeRng.nextFloat() < chance) {
                        releaseFromPrison(character, "Granted early parole by the board! You walked free.")
                    } else {
                        character.copy(
                            stats = character.stats.copy(happiness = clampStat(character.stats.happiness - 8)),
                            eventLog = EventLogCap.prepend(
                                character.eventLog,
                                "The parole board reviewed your case and denied early release. Try again next year."
                            )
                        )
                    }
                } else {
                    character.copy(
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "The parole board rejected your petition: you have not served the minimum sentence yet."
                        )
                    )
                }
            }
        }
        val stamped = if (rng == null) GameRandom.stamp(updated, activeRng) else updated
        return PrisonActivityResult.Success(stamped)
    }

    /** Applies the result of a prison breakout (either direct or via the tactical yard grid). */
    fun resolvePrisonEscapeOutcome(character: Character, escaped: Boolean): Character {
        val record = character.criminalRecord
        val newAttempts = record.escapeAttemptsCount + 1
        return if (escaped) {
            val released = releaseFromPrison(
                character,
                "Escaped from prison through a maintenance duct! You are now an active fugitive on the run."
            )
            released.copy(
                criminalRecord = released.criminalRecord.copy(
                    notoriety = (released.criminalRecord.notoriety + 35).coerceIn(0, 100),
                    heatLevel = 90,
                    escapeAttemptsCount = newAttempts
                ),
                stats = released.stats.copy(happiness = clampStat(released.stats.happiness + 25))
            )
        } else {
            val penaltyYears = 4
            character.copy(
                criminalRecord = record.copy(
                    yearsRemaining = record.yearsRemaining + penaltyYears,
                    totalSentenceYears = record.totalSentenceYears + penaltyYears,
                    negativePrisonEvents = record.negativePrisonEvents + 1,
                    escapeAttemptsCount = newAttempts,
                    inmateRivalryHeat = (record.inmateRivalryHeat + 15).coerceIn(0, 100)
                ),
                stats = character.stats.copy(
                    happiness = clampStat(character.stats.happiness - 20),
                    health = clampStat(character.stats.health - 10)
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Escape attempt failed! Guards trapped you at the perimeter fence (+4 years added to sentence)."
                )
            )
        }
    }

    private fun releaseFromPrison(character: Character, logMessage: String): Character {
        val record = character.criminalRecord
        val survivedPrison = record.yearsServed >= 1 || record.totalSentenceYears >= 1
        var released = character.copy(
            criminalRecord = record.copy(
                currentlyIncarcerated = false,
                yearsRemaining = 0,
                totalSentenceYears = 0,
                yearsServed = 0,
                negativePrisonEvents = 0,
                paroleBonus = 0
            ),
            stats = character.stats.copy(
                happiness = clampStat(character.stats.happiness + 4)
            )
        )
        if (survivedPrison && !released.hasTrait("HARDENED")) {
            released = TraitEngine.grantTrait(
                released,
                "HARDENED",
                "Surviving incarceration left you Hardened by experience."
            )
        }
        return released.copy(
            eventLog = EventLogCap.prepend(released.eventLog, logMessage)
        )
    }

    private fun clearedTrialState(record: CriminalRecord): CriminalRecord =
        record.copy(
            awaitingTrial = false,
            pendingCrimeType = null,
            bailPosted = false
        )

    private sealed class TrialOutcome {
        data object Acquitted : TrialOutcome()
        data class Sentenced(val years: Int) : TrialOutcome()
    }

    private fun resolveTrialOutcome(
        lawyerTier: LawyerTier,
        strategy: TrialDefenseStrategy,
        acquittalChance: Float,
        roll: Float,
        maxSentence: Int
    ): TrialOutcome {
        if (roll < acquittalChance) return TrialOutcome.Acquitted
        if (maxSentence <= 0) return TrialOutcome.Sentenced(0)

        val effectiveMax = if (strategy == TrialDefenseStrategy.PLEA_BARGAIN) {
            (maxSentence * 0.5f).roundToInt().coerceAtLeast(1)
        } else {
            maxSentence
        }
        return when (lawyerTier) {
            LawyerTier.PUBLIC_DEFENDER -> when {
                roll < acquittalChance + 0.10f -> TrialOutcome.Sentenced((effectiveMax * 0.75f).roundToInt().coerceAtLeast(1))
                else -> TrialOutcome.Sentenced(effectiveMax)
            }
            LawyerTier.AVERAGE -> when {
                roll < acquittalChance + 0.25f -> TrialOutcome.Sentenced((effectiveMax * 0.5f).roundToInt().coerceAtLeast(1))
                roll < acquittalChance + 0.50f -> TrialOutcome.Sentenced((effectiveMax * 0.75f).roundToInt().coerceAtLeast(1))
                else -> TrialOutcome.Sentenced(effectiveMax)
            }
            LawyerTier.EXPENSIVE -> when {
                roll < acquittalChance + 0.30f -> TrialOutcome.Sentenced((effectiveMax * 0.35f).roundToInt().coerceAtLeast(1))
                roll < acquittalChance + 0.55f -> TrialOutcome.Sentenced((effectiveMax * 0.6f).roundToInt().coerceAtLeast(1))
                else -> TrialOutcome.Sentenced(effectiveMax)
            }
        }
    }

    private fun trialSentenceLog(
        crimeType: CrimeType,
        sentence: Int,
        lawyerTier: LawyerTier
    ): String {
        val crimeLabel = when (crimeType) {
            CrimeType.PICKPOCKET -> "pickpocketing"
            CrimeType.SHOPLIFT -> "shoplifting"
            CrimeType.FRAUD -> "fraud"
        }
        return if (sentence > 0) {
            val sentenceLabel = if (sentence == 1) "1 year" else "$sentence years"
            "Found guilty of $crimeLabel. Sentenced to $sentenceLabel with ${lawyerLabel(lawyerTier)}."
        } else {
            "Found guilty of $crimeLabel but received no prison time with ${lawyerLabel(lawyerTier)}."
        }
    }

    private fun lawyerLabel(tier: LawyerTier): String = when (tier) {
        LawyerTier.PUBLIC_DEFENDER -> "a public defender"
        LawyerTier.AVERAGE -> "average legal counsel"
        LawyerTier.EXPENSIVE -> "expensive legal counsel"
    }

    internal fun successChance(
        character: Character,
        crimeType: CrimeType,
        priorAttemptsThisYear: Int = character.criminalRecord.crimeAttemptsThisYear
    ): Float {
        val smartsFactor = character.stats.smarts / 100f
        val base = when (crimeType) {
            CrimeType.PICKPOCKET -> 0.25f + smartsFactor * 0.45f
            CrimeType.SHOPLIFT -> 0.18f + smartsFactor * 0.50f
            CrimeType.FRAUD -> 0.12f + smartsFactor * 0.55f
        }
        val karmaPenalty = when {
            character.stats.karma < LOW_KARMA_THRESHOLD -> LOW_KARMA_CATCH_PENALTY
            character.stats.karma < MID_KARMA_THRESHOLD -> MID_KARMA_CATCH_PENALTY
            else -> 0f
        }
        val repeatRisk = REPEAT_ATTEMPT_RISK_BASE.pow(priorAttemptsThisYear)
        val heatPenalty = (character.criminalRecord.heatLevel / 100f * 0.20f)
        val traitDelta = TraitEngine.modifiersFor(character).crimeSuccessDelta
        return (base / repeatRisk - karmaPenalty - heatPenalty + traitDelta)
            .coerceIn(MIN_SUCCESS_CHANCE, MAX_SUCCESS_CHANCE)
    }

    internal fun moneyReward(
        crimeType: CrimeType,
        countryCode: String,
        rng: GameRandom = GameRandom.unseeded()
    ): Int {
        val base = when (crimeType) {
            CrimeType.PICKPOCKET -> rng.nextInt(500, 2_501)
            CrimeType.SHOPLIFT -> rng.nextInt(2_000, 8_001)
            CrimeType.FRAUD -> rng.nextInt(15_000, 45_001)
        }
        return com.maisha.game.data.EconomyScaler.scaleAmount(base, countryCode)
    }

    /** Maximum sentence before lawyer mitigation (used at trial). */
    fun maxSentenceYears(
        crimeType: CrimeType,
        timesArrested: Int,
        rng: GameRandom = GameRandom.unseeded()
    ): Int {
        val base = when (crimeType) {
            CrimeType.PICKPOCKET -> rng.nextInt(0, 2)
            CrimeType.SHOPLIFT -> rng.nextInt(1, 4)
            CrimeType.FRAUD -> rng.nextInt(3, 7)
        }
        val repeatBonus = (timesArrested - 1).coerceAtLeast(0)
        return (base + repeatBonus).coerceAtMost(MAX_SENTENCE_YEARS)
    }

    fun canRequestExpungement(character: Character): Boolean {
        val record = character.criminalRecord
        if (!record.hasRecord || record.recordExpunged) return false
        if (record.currentlyIncarcerated || record.awaitingTrial) return false
        val cleanYears = record.lastArrestAge?.let { character.age - it } ?: 0
        return cleanYears >= EXPUNGEMENT_MIN_CLEAN_YEARS
    }

    fun expungementFee(character: Character): Int =
        com.maisha.game.data.EconomyScaler.scaleAmount(EXPUNGEMENT_FEE_KENYA, character.countryCode)

    /** Clears criminal record for hiring after years clean and legal fees. */
    fun requestExpungement(character: Character, rng: GameRandom? = null): ExpungementResult {
        if (!canRequestExpungement(character)) return ExpungementResult.Ineligible
        val fee = expungementFee(character)
        if (character.stats.money < fee) return ExpungementResult.InsufficientFunds

        val activeRng = rng ?: GameRandom.forCharacter(character)
        val approved = character.stats.karma >= EXPUNGEMENT_MIN_KARMA &&
            activeRng.nextFloat() < expungementApprovalChance(character)
        if (!approved) {
            val deniedChar = character.copy(
                stats = character.stats.copy(money = character.stats.money - fee),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Your expungement petition was denied " +
                        "(${com.maisha.game.util.formatMoney(fee, character.countryCode)} in legal fees)."
                )
            )
            return ExpungementResult.Denied(
                if (rng == null) GameRandom.stamp(deniedChar, activeRng) else deniedChar
            )
        }

        val approvedChar = character.copy(
            stats = character.stats.copy(money = character.stats.money - fee),
            criminalRecord = character.criminalRecord.copy(
                hasRecord = false,
                recordExpunged = true
            ),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Your criminal record was expunged. A fresh start at last."
            )
        )
        return ExpungementResult.Success(
            if (rng == null) GameRandom.stamp(approvedChar, activeRng) else approvedChar
        )
    }

    private fun expungementApprovalChance(character: Character): Float {
        val cleanYears = character.criminalRecord.lastArrestAge?.let { character.age - it } ?: 0
        val yearsBonus = (cleanYears - EXPUNGEMENT_MIN_CLEAN_YEARS).coerceAtLeast(0) * 0.04f
        val karmaBonus = (character.stats.karma - 50).coerceAtLeast(0) / 100f * 0.2f
        return (EXPUNGEMENT_BASE_CHANCE + yearsBonus + karmaBonus).coerceIn(0.35f, 0.92f)
    }

    companion object {
        const val MIN_CRIME_AGE = 14
        const val REQUIRES_INCARCERATED_TAG = "requires_incarcerated"
        const val PRISON_TAG = "prison"

        private const val MAX_SENTENCE_YEARS = 6
        private const val INCARCERATION_HAPPINESS_PENALTY = 6
        private const val REPEAT_ATTEMPT_RISK_BASE = 1.4f
        private const val MIN_SUCCESS_CHANCE = 0.08f
        private const val MAX_SUCCESS_CHANCE = 0.80f
        private const val LOW_KARMA_THRESHOLD = 20
        private const val MID_KARMA_THRESHOLD = 40
        private const val LOW_KARMA_CATCH_PENALTY = 0.15f
        private const val MID_KARMA_CATCH_PENALTY = 0.08f
        private const val AVERAGE_LAWYER_NET_WORTH_RATE = 0.08
        private const val EXPENSIVE_LAWYER_NET_WORTH_RATE = 0.20
        private const val AVERAGE_LAWYER_MIN_FEE = 5_000
        private const val EXPENSIVE_LAWYER_MIN_FEE = 25_000
        private const val PAROLE_MIN_SERVED_FRACTION = 0.30
        private const val PAROLE_BASE_CHANCE = 0.12f
        private const val PAROLE_BONUS_PER_POINT = 0.04f
        private const val PAROLE_MAX_CHANCE = 0.50f
        private const val PRISON_WORK_PAY_KENYA = 1_500
        private const val EXPUNGEMENT_FEE_KENYA = 55_000
        private const val EXPUNGEMENT_MIN_CLEAN_YEARS = 7
        private const val EXPUNGEMENT_MIN_KARMA = 40
        private const val EXPUNGEMENT_BASE_CHANCE = 0.55f
    }
}
