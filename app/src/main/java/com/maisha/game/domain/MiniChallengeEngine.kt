package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrimeTarget
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.util.clampRelationshipLevel
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

// 1. Exam & Academic Focus Check + Answerable Trivia/Logic Questions
enum class ExamFocusTactic {
    ANALYTICAL_PRECISION,
    INSTINCTIVE_SPEED,
    HIGH_STAKES_SHORTCUT
}

data class ExamQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val category: String
)

data class ExamFocusChallenge(
    val examTitle: String,
    val subjectSummary: String,
    val basePreparedness: Int,
    val baseSmarts: Int,
    val baseStress: Int,
    val question: ExamQuestion? = null,
    val sprintQuestions: List<ExamQuestion> = listOfNotNull(question)
)

data class ExamFocusResult(
    val scoreDelta: Float,
    val stressDelta: Int,
    val panicReduced: Boolean,
    val consequenceFlag: String? = null,
    val outcomeMessage: String
)

// 2. Push-Your-Luck Crime & Risk Escalation
enum class PushLuckAction {
    PUSH_LUCK,
    CASH_OUT
}

data class CrimePushLuckSession(
    val crimeType: CrimeType? = null,
    val target: CrimeTarget? = null,
    val stage: Int = 1,
    val maxStages: Int = 3,
    val currentLoot: Int,
    val nextStageLoot: Int,
    val currentBustChance: Float,
    val accumulatedHeat: Int
)

sealed class PushLuckStepResult {
    data class PushedSuccess(val updatedSession: CrimePushLuckSession, val message: String) : PushLuckStepResult()
    data class CashedOut(val character: Character, val moneyGained: Int, val message: String) : PushLuckStepResult()
    data class Busted(val character: Character, val message: String) : PushLuckStepResult()
}

// 3. Negotiation & Persuasion Mini-Check
enum class NegotiationType {
    SALARY_RAISE,
    PROMOTION,
    JOB_OFFER,
    PRENUP,
    CONFRONT_BULLY,
    EXPULSION_APPEAL
}

enum class NegotiationTactics {
    VALUE_METRICS,
    CHARISMA_EMPATHY,
    ASSERTIVE_LEVERAGE
}

data class NegotiationParty(
    val name: String,
    val roleTitle: String,
    val relationshipLevel: Int,
    val resistanceLevel: Int,
    val avatarSeed: String = ""
)

data class NegotiationChallenge(
    val type: NegotiationType,
    val party: NegotiationParty,
    val subjectLabel: String,
    val baselineRewardLabel: String
)

data class NegotiationOutcome(
    val success: Boolean,
    val character: Character,
    val bonusReward: Int = 0,
    val relationshipDelta: Int = 0,
    val message: String
)

// 4. Turn-Based Prison Break Tactical Grid Mini-Game
data class GridCellPos(val row: Int, val col: Int)

data class PrisonBreakGuard(
    val row: Int,
    val col: Int,
    val minCol: Int,
    val maxCol: Int,
    val dir: Int = 1
)

data class PrisonBreakSession(
    val gridSize: Int = 4,
    val playerPos: GridCellPos = GridCellPos(3, 0),
    val exitPos: GridCellPos = GridCellPos(0, 3),
    val blockedCells: List<GridCellPos> = listOf(GridCellPos(1, 1), GridCellPos(2, 2)),
    val guards: List<PrisonBreakGuard> = listOf(
        PrisonBreakGuard(row = 1, col = 2, minCol = 0, maxCol = 3, dir = 1),
        PrisonBreakGuard(row = 2, col = 1, minCol = 0, maxCol = 3, dir = -1)
    ),
    val turnsRemaining: Int = 10,
    val movesTaken: Int = 0,
    val statusMessage: String = "Slip from Cell (3,0) to the Exit Gate without crossing a patrol guard."
)

sealed class PrisonBreakStepResult {
    data class Continue(val session: PrisonBreakSession) : PrisonBreakStepResult()
    data class Escaped(val character: Character, val message: String) : PrisonBreakStepResult()
    data class Caught(val character: Character, val message: String) : PrisonBreakStepResult()
}

@Singleton
class MiniChallengeEngine @Inject constructor(
    private val crimeEngine: CrimeEngine
) {
    constructor() : this(CrimeEngine())

    /**
     * Picks up to [count] distinct exam trivia/logic questions tailored to [age] for Exam Sprint Moments.
     */
    fun pickExamSprintQuestions(
        age: Int,
        seed: Int? = null,
        count: Int = 2,
        rng: GameRandom = GameRandom.unseeded()
    ): List<ExamQuestion> {
        val bank = if (age < 15) JUNIOR_EXAM_QUESTIONS else SENIOR_EXAM_QUESTIONS
        val resolvedSeed = seed ?: rng.nextInt()
        val startIdx = (resolvedSeed and Int.MAX_VALUE) % bank.size
        val targetCount = count.coerceIn(1, bank.size)
        return (0 until targetCount).map { offset -> bank[(startIdx + offset) % bank.size] }
    }

    /** Looks up a question by [id] across both junior and senior question banks. */
    fun findExamQuestion(id: String): ExamQuestion? =
        JUNIOR_EXAM_QUESTIONS.find { it.id == id } ?: SENIOR_EXAM_QUESTIONS.find { it.id == id }

    /**
     * Picks a cross-cultural, non-country-biased trivia or logic question tailored to the learner's age tier.
     */
    fun pickExamQuestion(
        age: Int,
        seed: Int? = null,
        rng: GameRandom = GameRandom.unseeded()
    ): ExamQuestion {
        val bank = if (age < 15) JUNIOR_EXAM_QUESTIONS else SENIOR_EXAM_QUESTIONS
        val resolvedSeed = seed ?: rng.nextInt()
        val index = (resolvedSeed and Int.MAX_VALUE) % bank.size
        return bank[index]
    }

    /**
     * Evaluates the player's exam mental tactic + optional interactive exam question accuracy
     * against their stats, study effort, and preparedness.
     */
    fun evaluateExamFocus(
        character: Character,
        tactic: ExamFocusTactic,
        rapidResponseBonus: Boolean = false,
        questionCorrect: Boolean? = null,
        rng: GameRandom? = null
    ): ExamFocusResult {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val smartsFactor = character.stats.smarts / 100f
        val effortBoost = when (character.education.plannedStudyEffort) {
            StudyEffort.HARD -> 4f
            StudyEffort.NORMAL -> 2f
            StudyEffort.SLACK -> -2f
        }
        val questionScoreDelta = when (questionCorrect) {
            true -> 8f
            false -> -4f
            null -> 0f
        }
        val questionStressDelta = when (questionCorrect) {
            true -> -6
            false -> 4
            null -> 0
        }
        val questionPrefix = when (questionCorrect) {
            true -> "Correct question response (+8% score)! "
            false -> "Missed exam question (-4% score). "
            null -> ""
        }

        val base = when (tactic) {
            ExamFocusTactic.ANALYTICAL_PRECISION -> {
                val scoreBoost = 8f + smartsFactor * 6f + effortBoost + (if (rapidResponseBonus) 3f else 0f)
                ExamFocusResult(
                    scoreDelta = scoreBoost,
                    stressDelta = -15,
                    panicReduced = true,
                    outcomeMessage = "Analytical focus applied: Methodical problem-solving yielded steady marks and calmed exam panic."
                )
            }
            ExamFocusTactic.INSTINCTIVE_SPEED -> {
                val misreadChance = if (character.stats.smarts < 40) 0.25f else 0.05f
                val misread = activeRng.nextFloat() < misreadChance
                if (misread) {
                    ExamFocusResult(
                        scoreDelta = -4f,
                        stressDelta = 5,
                        panicReduced = false,
                        outcomeMessage = "Instinctive rush caused a misread on tricky logic questions (-4% score)."
                    )
                } else {
                    val scoreBoost = 12f + smartsFactor * 6f + effortBoost + (if (rapidResponseBonus) 5f else 0f)
                    ExamFocusResult(
                        scoreDelta = scoreBoost,
                        stressDelta = -6,
                        panicReduced = true,
                        outcomeMessage = "Rapid-fire instincts paid off! Finished with time to spare and high accuracy (+${scoreBoost.roundToInt()}% score)."
                    )
                }
            }
            ExamFocusTactic.HIGH_STAKES_SHORTCUT -> {
                val successChance = (smartsFactor * 0.70f + 0.20f).coerceIn(0.25f, 0.85f)
                val success = activeRng.nextFloat() < successChance
                if (success) {
                    val scoreBoost = 22f + (if (rapidResponseBonus) 4f else 0f)
                    ExamFocusResult(
                        scoreDelta = scoreBoost,
                        stressDelta = -20,
                        panicReduced = true,
                        outcomeMessage = "High-stakes gamble hit! You recalled a shortcut formula that cracked the hardest problem (+${scoreBoost.roundToInt()}% score)."
                    )
                } else {
                    ExamFocusResult(
                        scoreDelta = -14f,
                        stressDelta = 20,
                        panicReduced = false,
                        consequenceFlag = "examShortcutScrutiny",
                        outcomeMessage = "Shortcut backfired under proctor scrutiny! You panicked and lost precious time (-14% score)."
                    )
                }
            }
        }
        return base.copy(
            scoreDelta = base.scoreDelta + questionScoreDelta,
            stressDelta = base.stressDelta + questionStressDelta,
            outcomeMessage = questionPrefix + base.outcomeMessage
        )
    }

    /**
     * Initializes a multi-step Push-Your-Luck crime session.
     */
    fun startCrimePushLuck(
        character: Character,
        crimeType: CrimeType?,
        target: CrimeTarget? = null
    ): CrimePushLuckSession {
        val baseReward = when {
            target != null -> EconomyScaler.scaleAmount(target.baseReward, character.countryCode)
            crimeType != null -> crimeEngine.moneyReward(crimeType, character.countryCode)
            else -> 500
        }

        val smartsFactor = character.stats.smarts / 100f * 0.20f
        val heatPenalty = character.criminalRecord.heatLevel / 100f * 0.20f
        val attemptsPenalty = character.criminalRecord.crimeAttemptsThisYear * 0.10f

        val baseBustChance = when {
            target != null -> (target.difficulty * 0.45f - smartsFactor + heatPenalty + attemptsPenalty).coerceIn(0.12f, 0.40f)
            crimeType != null -> (1.0f - crimeEngine.successChance(character, crimeType, 0) + 0.05f).coerceIn(0.10f, 0.35f)
            else -> 0.20f
        }

        val initialLoot = (baseReward * 0.75f).roundToInt().coerceAtLeast(100)
        val nextLoot = (initialLoot * 1.8f).roundToInt()

        return CrimePushLuckSession(
            crimeType = crimeType,
            target = target,
            stage = 1,
            maxStages = 3,
            currentLoot = initialLoot,
            nextStageLoot = nextLoot,
            currentBustChance = baseBustChance,
            accumulatedHeat = 8
        )
    }

    /**
     * Resolves a step in the push-your-luck crime session:
     * - CASH_OUT: Pockets current accumulated loot and cleanly escapes with moderate heat.
     * - PUSH_LUCK: Rolls risk against current bust chance for higher loot multiplier.
     */
    fun resolvePushLuckStep(
        character: Character,
        session: CrimePushLuckSession,
        action: PushLuckAction,
        rng: GameRandom? = null,
        nerveTimingBonus: Boolean = false
    ): PushLuckStepResult {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        if (action == PushLuckAction.CASH_OUT) {
            val updatedHeat = (character.criminalRecord.heatLevel + session.accumulatedHeat).coerceIn(0, 100)
            val updated = character.copy(
                stats = character.stats.copy(
                    money = character.stats.money + session.currentLoot,
                    happiness = clampStat(character.stats.happiness + 5)
                ),
                criminalRecord = character.criminalRecord.copy(
                    heatLevel = updatedHeat,
                    casedTarget = null
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Clean getaway! Slipped away with ${formatMoney(session.currentLoot, character.countryCode)}."
                )
            )
            val message = "Clean getaway! You pocketed ${formatMoney(session.currentLoot, character.countryCode)}."
            return PushLuckStepResult.CashedOut(
                if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
                session.currentLoot,
                message
            )
        }

        // PUSH_LUCK: Check detection roll (steady nerve timing shaves up to 6% detection chance)
        val effectiveBustChance = if (nerveTimingBonus) {
            (session.currentBustChance - 0.06f).coerceAtLeast(0.06f)
        } else {
            session.currentBustChance
        }
        val busted = activeRng.nextFloat() < effectiveBustChance
        if (busted) {
            val crimeToArrest = session.crimeType ?: CrimeType.FRAUD
            val arrested = crimeEngine.processArrest(character, crimeToArrest)
            val finalHeat = (arrested.criminalRecord.heatLevel + 35).coerceIn(0, 100)
            val updated = arrested.copy(
                criminalRecord = arrested.criminalRecord.copy(
                    heatLevel = finalHeat,
                    casedTarget = null
                ),
                eventLog = EventLogCap.prepend(
                    arrested.eventLog,
                    "Greed was your downfall! Cornered by police while pushing for extra loot."
                )
            )
            return PushLuckStepResult.Busted(
                if (rng == null) GameRandom.stamp(updated, activeRng) else updated,
                "Busted by police while pushing for the extra score!"
            )
        }

        // Successfully pushed to next stage!
        val nextStage = session.stage + 1
        val newCurrentLoot = session.nextStageLoot
        val multiplier = if (nextStage >= session.maxStages) 1.5f else 1.8f
        val newNextLoot = (newCurrentLoot * multiplier).roundToInt()
        val newBustChance = (session.currentBustChance + 0.22f).coerceAtMost(0.85f)
        val newHeat = session.accumulatedHeat + 14

        val updatedSession = session.copy(
            stage = nextStage,
            currentLoot = newCurrentLoot,
            nextStageLoot = newNextLoot,
            currentBustChance = newBustChance,
            accumulatedHeat = newHeat
        )

        val stageName = if (nextStage >= session.maxStages) "Final Jackpot" else "Round $nextStage"
        return PushLuckStepResult.PushedSuccess(
            updatedSession,
            "Success! Secured the $stageName stash: ${formatMoney(newCurrentLoot, character.countryCode)}."
        )
    }

    /**
     * Estimates win odds (5..95%) for the negotiation counter-offer slider UI.
     */
    fun estimateNegotiationSuccessChance(
        character: Character,
        challenge: NegotiationChallenge,
        tactic: NegotiationTactics,
        requestedAskPercent: Int = 8,
        rapportBoosted: Boolean = false
    ): Int {
        val effectiveResistance = (challenge.party.resistanceLevel - if (rapportBoosted) 10 else 0).coerceIn(0, 100)
        val askPenalty = ((requestedAskPercent.coerceIn(4, 25) - 8) * 1.8f)
        val margin = when (challenge.type) {
            NegotiationType.SALARY_RAISE, NegotiationType.PROMOTION -> {
                val perf = character.career.performance
                val bossRel = challenge.party.relationshipLevel + if (rapportBoosted) 6 else 0
                when (tactic) {
                    NegotiationTactics.VALUE_METRICS ->
                        (perf * 0.65f + character.stats.smarts * 0.25f - effectiveResistance * 0.20f - askPenalty) - 50f
                    NegotiationTactics.CHARISMA_EMPATHY ->
                        (bossRel * 0.70f + character.stats.looks * 0.20f + character.stats.karma * 0.15f - effectiveResistance * 0.25f - askPenalty) - 48f
                    NegotiationTactics.ASSERTIVE_LEVERAGE ->
                        (perf * 0.85f - effectiveResistance * 0.35f - askPenalty) - 55f
                }
            }
            NegotiationType.JOB_OFFER -> {
                val comm = character.career.competencies[com.maisha.game.data.model.CompetencyType.NEGOTIATION]
                    ?: character.stats.smarts
                val rep = character.career.reputation
                when (tactic) {
                    NegotiationTactics.VALUE_METRICS ->
                        (rep * 0.50f + comm * 0.45f - effectiveResistance * 0.25f - askPenalty) - 48f
                    NegotiationTactics.CHARISMA_EMPATHY ->
                        (character.stats.looks * 0.30f + comm * 0.45f + rep * 0.20f - effectiveResistance * 0.22f - askPenalty) - 46f
                    NegotiationTactics.ASSERTIVE_LEVERAGE ->
                        (rep * 0.65f + comm * 0.25f - effectiveResistance * 0.40f - askPenalty) - 52f
                }
            }
            NegotiationType.PRENUP -> {
                val rel = challenge.party.relationshipLevel + if (rapportBoosted) 8 else 0
                (rel * 0.6f - effectiveResistance * 0.45f)
            }
            NegotiationType.CONFRONT_BULLY -> (character.stats.smarts * 0.4f + character.stats.health * 0.3f - 30f)
            NegotiationType.EXPULSION_APPEAL -> (character.stats.smarts * 0.5f + character.stats.karma * 0.3f - 30f)
        }
        return (55 + (margin * 2.2f).roundToInt()).coerceIn(8, 95)
    }

    /**
     * Evaluates a player's interactive pitch in a high-stakes negotiation
     * (salary raise, promotion, prenup, or bully confrontation), honoring the chosen
     * [requestedAskPercent] counter-offer slider value and optional [rapportBoosted] warmup.
     */
    fun evaluateNegotiation(
        character: Character,
        challenge: NegotiationChallenge,
        tactic: NegotiationTactics,
        requestedAskPercent: Int = 8,
        rapportBoosted: Boolean = false,
        rng: GameRandom? = null
    ): NegotiationOutcome {
        val activeRng = rng ?: GameRandom.forCharacter(character)
        val party = challenge.party
        val clampedAsk = requestedAskPercent.coerceIn(4, 25)
        val effectiveResistance = (party.resistanceLevel - if (rapportBoosted) 10 else 0).coerceIn(0, 100)
        val askPenalty = ((clampedAsk - 8) * 1.8f)

        val outcome = when (challenge.type) {
            NegotiationType.SALARY_RAISE, NegotiationType.PROMOTION -> {
                val currentJob = character.career.currentJob
                val baseSalary = currentJob?.baseSalary ?: 10_000
                val perf = character.career.performance
                val bossRel = party.relationshipLevel + if (rapportBoosted) 6 else 0
                val strictness = effectiveResistance

                when (tactic) {
                    NegotiationTactics.VALUE_METRICS -> {
                        val score = perf * 0.65f + character.stats.smarts * 0.25f - strictness * 0.20f - askPenalty
                        val success = score >= 50f
                        if (success) {
                            val askFraction = (if (requestedAskPercent == 8) 8 else clampedAsk) / 100f
                            val bump = (baseSalary * askFraction).roundToInt().coerceAtLeast(100)
                            val updatedJob = currentJob?.copy(baseSalary = baseSalary + bump)
                            val updated = character.copy(
                                career = character.career.copy(
                                    currentJob = updatedJob,
                                    askPromotionDoneThisYear = true,
                                    bossRelationship = clampBoss(bossRel + 3)
                                ),
                                stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 6)),
                                eventLog = EventLogCap.prepend(
                                    character.eventLog,
                                    "Metrics-driven raise approved ($clampedAsk%): +${formatMoney(bump, character.countryCode)}/year based on deliverables."
                                )
                            )
                            NegotiationOutcome(
                                success = true,
                                character = updated,
                                bonusReward = bump,
                                relationshipDelta = 3,
                                message = "Metrics pitch succeeded! Raise ($clampedAsk%) approved: +${formatMoney(bump, character.countryCode)}/year."
                            )
                        } else {
                            val updated = character.copy(
                                career = character.career.copy(
                                    askPromotionDoneThisYear = true,
                                    stress = clampStress(character.career.stress + 4f)
                                ),
                                stats = character.stats.copy(happiness = clampStat(character.stats.happiness - 2))
                            )
                            NegotiationOutcome(
                                success = false,
                                character = updated,
                                message = "${party.name} reviewed the $clampedAsk% proposal against quarterly metrics and declined."
                            )
                        }
                    }
                    NegotiationTactics.CHARISMA_EMPATHY -> {
                        val score = bossRel * 0.70f + character.stats.looks * 0.20f + character.stats.karma * 0.15f - strictness * 0.25f - askPenalty
                        val success = score >= 48f
                        if (success) {
                            val effectivePercent = if (requestedAskPercent == 8) 6 else clampedAsk
                            val bump = (baseSalary * (effectivePercent / 100f)).roundToInt().coerceAtLeast(100)
                            val updatedJob = currentJob?.copy(baseSalary = baseSalary + bump)
                            val updated = character.copy(
                                career = character.career.copy(
                                    currentJob = updatedJob,
                                    askPromotionDoneThisYear = true,
                                    bossRelationship = clampBoss(bossRel + 8)
                                ),
                                stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 8)),
                                eventLog = EventLogCap.prepend(
                                    character.eventLog,
                                    "${party.name} appreciated your dedication and granted a $effectivePercent% raise (+${formatMoney(bump, character.countryCode)}/year)."
                                )
                            )
                            NegotiationOutcome(
                                success = true,
                                character = updated,
                                bonusReward = bump,
                                relationshipDelta = 8,
                                message = "Charisma appeal resonated! +${formatMoney(bump, character.countryCode)}/year ($effectivePercent%) and warmer rapport."
                            )
                        } else {
                            val updated = character.copy(career = character.career.copy(askPromotionDoneThisYear = true))
                            NegotiationOutcome(
                                success = false,
                                character = updated,
                                message = "${party.name} smiled sympathetically but passed on a $clampedAsk% adjustment this cycle."
                            )
                        }
                    }
                    NegotiationTactics.ASSERTIVE_LEVERAGE -> {
                        val score = perf * 0.85f - strictness * 0.35f - askPenalty
                        val success = score >= 55f
                        if (success) {
                            val effectivePercent = if (requestedAskPercent == 8) 14 else clampedAsk.coerceAtLeast(10)
                            val bump = (baseSalary * (effectivePercent / 100f)).roundToInt().coerceAtLeast(100)
                            val updatedJob = currentJob?.copy(baseSalary = baseSalary + bump)
                            val updated = character.copy(
                                career = character.career.copy(
                                    currentJob = updatedJob,
                                    askPromotionDoneThisYear = true,
                                    bossRelationship = clampBoss(bossRel - 2)
                                ),
                                stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 10)),
                                eventLog = EventLogCap.prepend(
                                    character.eventLog,
                                    "Hard bargaining paid off! Won a $effectivePercent% raise of +${formatMoney(bump, character.countryCode)}/year."
                                )
                            )
                            NegotiationOutcome(
                                success = true,
                                character = updated,
                                bonusReward = bump,
                                relationshipDelta = -2,
                                message = "Bold leverage won! +${formatMoney(bump, character.countryCode)}/year ($effectivePercent%)."
                            )
                        } else {
                            val updated = character.copy(
                                career = character.career.copy(
                                    askPromotionDoneThisYear = true,
                                    bossRelationship = clampBoss(bossRel - 10),
                                    stress = clampStress(character.career.stress + 8f)
                                ),
                                stats = character.stats.copy(happiness = clampStat(character.stats.happiness - 5))
                            )
                            NegotiationOutcome(
                                success = false,
                                character = updated,
                                relationshipDelta = -10,
                                message = "Bold stance for $clampedAsk% backfired! ${party.name} resented the ultimatum (-10 Boss Rapport)."
                            )
                        }
                    }
                }
            }

            NegotiationType.JOB_OFFER -> {
                val targetOfferId = party.avatarSeed
                val offer = character.career.pendingOffers.firstOrNull { it.id == targetOfferId }
                val baseSalary = offer?.baseSalary ?: character.career.currentJob?.baseSalary ?: 50_000
                val chance = estimateNegotiationSuccessChance(character, challenge, tactic, clampedAsk, rapportBoosted)
                val succeeded = (chance + activeRng.nextInt(-8, 9)) >= 60
                if (succeeded && offer != null) {
                    val bump = (baseSalary * (clampedAsk / 100f)).roundToInt().coerceAtLeast(100)
                    val updatedOffer = offer.copy(
                        baseSalary = baseSalary + bump,
                        negotiated = true
                    )
                    val updated = character.copy(
                        career = character.career.copy(
                            pendingOffers = character.career.pendingOffers.map {
                                if (it.id == offer.id) updatedOffer else it
                            }
                        ),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 4)),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            "Negotiated +$clampedAsk% higher base offer at ${offer.employer.name} (${formatMoney(updatedOffer.baseSalary, character.countryCode)}/yr)."
                        )
                    )
                    NegotiationOutcome(
                        success = true,
                        character = updated,
                        bonusReward = bump,
                        relationshipDelta = 2,
                        message = "Offer raised by $clampedAsk% (+${formatMoney(bump, character.countryCode)}/yr)!"
                    )
                } else {
                    val walkedAway = clampedAsk >= 18 && tactic == NegotiationTactics.ASSERTIVE_LEVERAGE
                    val updatedOffers = if (walkedAway && offer != null) {
                        character.career.pendingOffers.filterNot { it.id == offer.id }
                    } else if (offer != null) {
                        character.career.pendingOffers.map {
                            if (it.id == offer.id) it.copy(negotiated = true) else it
                        }
                    } else {
                        character.career.pendingOffers
                    }
                    val updated = character.copy(
                        career = character.career.copy(pendingOffers = updatedOffers),
                        eventLog = EventLogCap.prepend(
                            character.eventLog,
                            if (walkedAway) "Employer withdrew the offer over aggressive $clampedAsk% counter demands."
                            else "Employer held firm on their initial offer for ${party.name}."
                        )
                    )
                    NegotiationOutcome(
                        success = false,
                        character = updated,
                        message = if (walkedAway) "Aggressive ask caused the employer to pull the offer." else "${party.name} held firm on the original offer."
                    )
                }
            }

            NegotiationType.PRENUP -> {
                val crazy = party.resistanceLevel
                val love = party.relationshipLevel

                when (tactic) {
                    NegotiationTactics.CHARISMA_EMPATHY -> {
                        // Gentle romantic framing: protects both partners equally
                        val success = love >= 45 || crazy <= 70
                        if (success) {
                            NegotiationOutcome(
                                success = true,
                                character = character,
                                relationshipDelta = 5,
                                message = "${party.name} felt reassured by your loving framing and agreed to sign the prenuptial agreement."
                            )
                        } else {
                            val targetKey = party.avatarSeed.ifEmpty { party.name }
                            val updatedPartner = updateFamilyMemberRelationship(character, targetKey, -15)
                            NegotiationOutcome(
                                success = false,
                                character = updatedPartner,
                                relationshipDelta = -15,
                                message = "${party.name} was still uneasy and refused to sign."
                            )
                        }
                    }
                    NegotiationTactics.VALUE_METRICS -> {
                        // Objective legal & financial transparency
                        val success = crazy <= 55 && character.stats.smarts >= 50
                        if (success) {
                            NegotiationOutcome(
                                success = true,
                                character = character,
                                relationshipDelta = 0,
                                message = "${party.name} recognized the practical business wisdom and signed the prenuptial agreement."
                            )
                        } else {
                            val targetKey = party.avatarSeed.ifEmpty { party.name }
                            val updatedPartner = updateFamilyMemberRelationship(character, targetKey, -12)
                            NegotiationOutcome(
                                success = false,
                                character = updatedPartner,
                                relationshipDelta = -12,
                                message = "${party.name} found the cold legal metrics unromantic and refused to sign."
                            )
                        }
                    }
                    NegotiationTactics.ASSERTIVE_LEVERAGE -> {
                        // Non-negotiable condition
                        val success = crazy <= 30 && love >= 65
                        if (success) {
                            NegotiationOutcome(
                                success = true,
                                character = character,
                                relationshipDelta = -5,
                                message = "${party.name} reluctantly conceded and signed the prenuptial agreement."
                            )
                        } else {
                            val targetKey = party.avatarSeed.ifEmpty { party.name }
                            val updatedPartner = updateFamilyMemberRelationship(character, targetKey, -25)
                            NegotiationOutcome(
                                success = false,
                                character = updatedPartner,
                                relationshipDelta = -25,
                                message = "${party.name} was deeply offended by the ultimatum and called off marriage plans!"
                            )
                        }
                    }
                }
            }

            NegotiationType.CONFRONT_BULLY -> {
                val health = character.stats.health
                val smarts = character.stats.smarts

                when (tactic) {
                    NegotiationTactics.CHARISMA_EMPATHY -> {
                        val win = smarts >= 50 || character.stats.karma >= 55 || activeRng.nextFloat() < 0.50f
                        if (win) {
                            val updated = character.addConsequenceFlag("befriendedBully")
                            NegotiationOutcome(
                                success = true,
                                character = updated.copy(
                                    stats = updated.stats.copy(karma = clampStat(updated.stats.karma + 8))
                                ),
                                relationshipDelta = 25,
                                message = "You disarmed ${party.name} with empathy and shared snacks. The bullying has completely stopped."
                            )
                        } else {
                            NegotiationOutcome(
                                success = false,
                                character = character,
                                relationshipDelta = -5,
                                message = "${party.name} laughed off your peace offering: \"Save the tears for someone who cares!\""
                            )
                        }
                    }
                    NegotiationTactics.ASSERTIVE_LEVERAGE -> {
                        val win = health >= 55 || activeRng.nextFloat() < 0.55f
                        if (win) {
                            val updated = character.addConsequenceFlag("stoodUpToBully")
                            NegotiationOutcome(
                                success = true,
                                character = updated.copy(
                                    education = updated.education.copy(
                                        schoolReputation = clampStat(updated.education.schoolReputation + 10)
                                    )
                                ),
                                relationshipDelta = -10,
                                message = "You stood firm and stared down ${party.name}. They backed off and word spread of your courage (+10 Reputation)."
                            )
                        } else {
                            NegotiationOutcome(
                                success = false,
                                character = character.copy(
                                    stats = character.stats.copy(health = clampStat(character.stats.health - 4))
                                ),
                                relationshipDelta = -8,
                                message = "The confrontation turned physical and ${party.name} shoved you into lockers (-4 Health)."
                            )
                        }
                    }
                    NegotiationTactics.VALUE_METRICS -> {
                        // Documented incident report to staff
                        NegotiationOutcome(
                            success = true,
                            character = character.copy(
                                education = character.education.copy(
                                    schoolReputation = clampStat(character.education.schoolReputation + 2)
                                )
                            ),
                            relationshipDelta = -15,
                            message = "You presented documented incident times to the guidance counselor. Staff issued ${party.name} a formal warning."
                        )
                    }
                }
            }

            else -> {
                // Default fallback outcome
                NegotiationOutcome(
                    success = true,
                    character = character,
                    message = "Resolution concluded."
                )
            }
        }
        return if (rng == null) {
            outcome.copy(character = GameRandom.stamp(outcome.character, activeRng))
        } else {
            outcome
        }
    }

    /**
     * Initializes a turn-based 4x4 stealth prison break puzzle where smarts/athleticism grant extra moves.
     */
    fun startPrisonBreakSession(character: Character): PrisonBreakSession {
        val smartsBonus = if (character.stats.smarts >= 65) 2 else 0
        val athleteBonus = if (character.career.athleticism >= 60 || character.stats.health >= 75) 1 else 0
        val turns = 9 + smartsBonus + athleteBonus
        return PrisonBreakSession(turnsRemaining = turns)
    }

    /**
     * Advances one move (orthogonal step or Wait on current tile) in the prison break grid.
     * Guards patrol 1 step per turn along their corridors.
     */
    fun stepPrisonBreak(
        character: Character,
        session: PrisonBreakSession,
        targetRow: Int,
        targetCol: Int
    ): PrisonBreakStepResult {
        if (targetRow !in 0 until session.gridSize || targetCol !in 0 until session.gridSize) {
            return PrisonBreakStepResult.Continue(session)
        }
        val dest = GridCellPos(targetRow, targetCol)
        val dist = kotlin.math.abs(dest.row - session.playerPos.row) + kotlin.math.abs(dest.col - session.playerPos.col)
        if (dist > 1 || dest in session.blockedCells) {
            return PrisonBreakStepResult.Continue(
                session.copy(statusMessage = "Move 1 square orthogonally (or tap your tile to Wait) and avoid cellblock bars.")
            )
        }

        val guardWasOnDest = session.guards.any { it.row == dest.row && it.col == dest.col }
        if (guardWasOnDest) {
            val caught = crimeEngine.resolvePrisonEscapeOutcome(character, escaped = false)
            return PrisonBreakStepResult.Caught(caught, "You walked straight into a guard patrol (+4 years added)!")
        }

        if (dest == session.exitPos) {
            val escaped = crimeEngine.resolvePrisonEscapeOutcome(character, escaped = true)
            return PrisonBreakStepResult.Escaped(escaped, "Slipped past the patrols through the maintenance gate! You're free!")
        }

        val movedGuards = session.guards.map { guard ->
            var nextCol = guard.col + guard.dir
            var nextDir = guard.dir
            if (nextCol > guard.maxCol || nextCol < guard.minCol) {
                nextDir = -guard.dir
                nextCol = guard.col + nextDir
            }
            guard.copy(col = nextCol.coerceIn(guard.minCol, guard.maxCol), dir = nextDir)
        }

        if (movedGuards.any { it.row == dest.row && it.col == dest.col }) {
            val caught = crimeEngine.resolvePrisonEscapeOutcome(character, escaped = false)
            return PrisonBreakStepResult.Caught(caught, "A patrolling guard spotlighted you in the corridor (+4 years added)!")
        }

        val nextTurns = session.turnsRemaining - 1
        if (nextTurns <= 0) {
            val caught = crimeEngine.resolvePrisonEscapeOutcome(character, escaped = false)
            return PrisonBreakStepResult.Caught(caught, "Lockdown sirens sounded before you reached the exit (+4 years added)!")
        }

        val actionWord = if (dist == 0) "Held position in shadows." else "Moved quietly across the yard."
        return PrisonBreakStepResult.Continue(
            session.copy(
                playerPos = dest,
                guards = movedGuards,
                turnsRemaining = nextTurns,
                movesTaken = session.movesTaken + 1,
                statusMessage = "$actionWord $nextTurns turns before lockdown sweep."
            )
        )
    }

    private fun updateFamilyMemberRelationship(character: Character, targetKey: String, delta: Int): Character {
        val memberIndex = character.family.indexOfFirst { it.id == targetKey || it.name == targetKey }
        if (memberIndex == -1) return character
        val member = character.family[memberIndex]
        val updatedMember = member.copy(
            relationshipLevel = clampRelationshipLevel(member.relationshipLevel + delta)
        ).coerceRelationship()
        return character.copy(family = character.family.replaceAt(memberIndex, updatedMember))
    }

    private fun <T> List<T>.replaceAt(index: Int, item: T): List<T> =
        toMutableList().apply { set(index, item) }.toList()

    private fun clampBoss(value: Int): Int = value.coerceIn(-100, 100)
    private fun clampStress(value: Float): Float = value.coerceIn(0f, 100f)

    companion object {
        private val JUNIOR_EXAM_QUESTIONS = listOf(
            ExamQuestion("jq1", "If a bus carries 18 students and 7 get off at Stop A while 5 board, how many remain?", listOf("14", "16", "20", "12"), 1, "Math"),
            ExamQuestion("jq2", "Which gas makes up most of Earth's atmosphere?", listOf("Oxygen", "Carbon Dioxide", "Nitrogen", "Hydrogen"), 2, "Science"),
            ExamQuestion("jq3", "What is 15% of 200?", listOf("25", "30", "35", "15"), 1, "Math"),
            ExamQuestion("jq4", "All squares are rectangles, and shape X is a square. Therefore:", listOf("X is a circle", "X is a rectangle", "X has 3 sides", "X has curved edges"), 1, "Logic"),
            ExamQuestion("jq5", "Water freezes at what temperature in degrees Celsius at sea level?", listOf("0 C", "10 C", "32 C", "-10 C"), 0, "Science"),
            ExamQuestion("jq6", "Complete the pattern: 3, 6, 12, 24, ___", listOf("36", "48", "30", "42"), 1, "Logic"),
            ExamQuestion("jq7", "A triangle with all three sides of equal length is called:", listOf("Scalene", "Isosceles", "Equilateral", "Obtuse"), 2, "Geometry"),
            ExamQuestion("jq8", "Plants convert sunlight into chemical energy primarily through:", listOf("Respiration", "Photosynthesis", "Fermentation", "Evaporation"), 1, "Biology")
        )

        private val SENIOR_EXAM_QUESTIONS = listOf(
            ExamQuestion("sq1", "If compound interest doubles a fund every 9 years (Rule of 72), roughly what is the annual yield?", listOf("6%", "8%", "9%", "12%"), 1, "Finance"),
            ExamQuestion("sq2", "A bag has 4 red balls and 6 blue balls. Probability of drawing a red ball is:", listOf("2/3", "4/6", "2/5", "3/5"), 2, "Probability"),
            ExamQuestion("sq3", "During rising inflation, holding only idle zero-interest cash typically decreases:", listOf("Nominal balance", "Purchasing power", "Exchange rate parity", "Tax brackets"), 1, "Economics"),
            ExamQuestion("sq4", "Which data structure retrieves elements in First-In, First-Out (FIFO) order?", listOf("Stack", "Binary Tree", "Queue", "Hash Set"), 2, "Computing"),
            ExamQuestion("sq5", "If Supply stays constant while Demand sharply increases, market equilibrium price tends to:", listOf("Rise", "Fall", "Stay identical", "Drop to zero"), 0, "Economics"),
            ExamQuestion("sq6", "Complete the sequence: 2, 5, 11, 23, 47, ___", listOf("92", "94", "95", "96"), 2, "Logic"),
            ExamQuestion("sq7", "In controlled scientific trials, a placebo group helps isolate the impact of:", listOf("Instrument error", "Psychological expectation", "Sample size", "Measurement units"), 1, "Methodology"),
            ExamQuestion("sq8", "If 3 machines assemble 3 units in 3 minutes, how long do 100 machines take for 100 units?", listOf("100 min", "3 min", "30 min", "1 min"), 1, "Logic")
        )
    }
}
