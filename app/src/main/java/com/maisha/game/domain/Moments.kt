package com.maisha.game.domain

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.JobInterviewSession
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Short skill-based "Moments" that make key life scenes playable.
 *
 * The UI layer only draws and collects raw input (timings, picks, taps) as [MomentInput] data.
 * Everything else — scoring against stats and traits, auto-resolve, and effect decisions — is
 * pure Kotlin in this file so it stays unit-testable and free of Android/Compose imports.
 */
enum class MomentKind(
    /** Hard ceiling for how long the interactive scene may run (every Moment is 20 seconds or less). */
    val maxDurationMs: Int,
    /** True when real money, a year's action, or arrest risk rides on the result. */
    val highStakes: Boolean,
    /** DataStore tip id used to show the first-time tutorial card exactly once. */
    val tipId: String
) {
    JOB_INTERVIEW(maxDurationMs = 20_000, highStakes = false, tipId = "moment_job_interview"),
    DRIVING_TEST(maxDurationMs = 18_000, highStakes = true, tipId = "moment_driving_test"),
    EXAM_SPRINT(maxDurationMs = 20_000, highStakes = false, tipId = "moment_exam_sprint"),
    HAGGLE(maxDurationMs = 15_000, highStakes = false, tipId = "moment_haggle"),
    DATING_BANTER(maxDurationMs = 18_000, highStakes = false, tipId = "moment_dating_banter"),
    BUSINESS_PITCH(maxDurationMs = 20_000, highStakes = true, tipId = "moment_business_pitch"),
    HEIST_NERVE(maxDurationMs = 6_000, highStakes = true, tipId = "moment_heist_nerve");

    companion object {
        val ALL_TIP_IDS: Set<String> = entries.map { it.tipId }.toSet()
    }
}

/** Coarse performance band derived from a Moment score for feedback and celebratory copy. */
enum class MomentTier {
    STUMBLE,
    DECENT,
    STRONG,
    FLAWLESS;

    companion object {
        fun fromScore(score: Float): MomentTier = when {
            score >= 0.85f -> FLAWLESS
            score >= 0.65f -> STRONG
            score >= 0.40f -> DECENT
            else -> STUMBLE
        }
    }
}

/** Scored outcome of one Moment; [score] is always within `0..1`. */
data class MomentResult(
    val kind: MomentKind,
    val score: Float,
    val autoResolved: Boolean = false
) {
    val tier: MomentTier get() = MomentTier.fromScore(score)
}

/** Raw data collected by the UI. Contains no scoring logic. */
sealed interface MomentInput {
    val kind: MomentKind
}

/** One interview answer: [choiceScore] is the existing `InterviewChoice.scoreDelta` (-25..25). */
data class InterviewPick(val choiceScore: Int, val elapsedMs: Long, val timeLimitMs: Long)

data class InterviewInput(val picks: List<InterviewPick>) : MomentInput {
    override val kind: MomentKind get() = MomentKind.JOB_INTERVIEW
}

/** One road gate: the player's lane when the obstacle crossed, versus the blocked lane. */
data class DrivingGate(val blockedLane: Int, val playerLane: Int)

data class DrivingInput(val gates: List<DrivingGate>, val laneChanges: Int) : MomentInput {
    override val kind: MomentKind get() = MomentKind.DRIVING_TEST
}

/** One exam sprint answer; a timeout is reported as `correct = false, elapsedMs = limitMs`. */
data class ExamSprintAnswer(val correct: Boolean, val elapsedMs: Long, val limitMs: Long)

data class ExamSprintInput(val answers: List<ExamSprintAnswer>) : MomentInput {
    override val kind: MomentKind get() = MomentKind.EXAM_SPRINT
}

/** One haggle offer: slider [markerPos] when stopped versus the seller's sweet spot (all in `0..1`). */
data class HaggleRound(val markerPos: Float, val sweetCenter: Float, val sweetHalfWidth: Float)

data class HaggleInput(val rounds: List<HaggleRound>) : MomentInput {
    override val kind: MomentKind get() = MomentKind.HAGGLE
}

/** One banter line picked by the player; [chemistryDelta] comes from [BanterCatalog]. */
data class BanterPick(val chemistryDelta: Int)

data class BanterInput(val picks: List<BanterPick>) : MomentInput {
    override val kind: MomentKind get() = MomentKind.DATING_BANTER
}

/** One pitch argument placed on the stack (bottom to top order is the list order). */
data class PitchArgument(val strength: Int, val isFoundation: Boolean)

data class PitchInput(val stack: List<PitchArgument>) : MomentInput {
    override val kind: MomentKind get() = MomentKind.BUSINESS_PITCH
}

/** Heist nerve tap: [offset] is the normalised distance from the steady zone centre (`0` perfect, `1` worst). */
data class NerveInput(val offset: Float) : MomentInput {
    override val kind: MomentKind get() = MomentKind.HEIST_NERVE
}

/** Pure-Kotlin contract implemented by every Moment. */
interface Moment<I : MomentInput> {
    val kind: MomentKind

    /** Scores raw [input] against the character's stats and traits. */
    fun score(character: Character, input: I): MomentResult

    /** Stats-only outcome for the Auto-resolve button; slightly worse than a typical manual attempt. */
    fun autoResolve(character: Character): MomentResult
}

object MomentTuning {
    /** Weight of raw player skill in a manual score. */
    const val SKILL_WEIGHT = 0.70f

    /** Weight of the stats baseline in a manual score. */
    const val BASELINE_WEIGHT = 0.30f

    /** Skill level of a typical casual player; auto-resolve is anchored on this value. */
    const val TYPICAL_SKILL = 0.60f

    /** Auto-resolve multiplier that makes it slightly worse than a typical manual attempt. */
    const val AUTO_FACTOR = 0.92f

    /** Score shift per helpful (+) or harmful (-) trait, capped at [TRAIT_CAP] either way. */
    const val TRAIT_STEP = 0.04f
    const val TRAIT_CAP = 0.08f

    const val INTERVIEW_QUESTION_TIME_MS = 8_000L
    const val EXAM_QUESTION_TIME_MS = 6_000L
    const val EXAM_SPRINT_QUESTIONS = 3
    const val DRIVING_GATE_COUNT = 6
    const val DRIVING_GATE_MS = 2_400L
    const val HAGGLE_ROUNDS = 3
    const val BANTER_ROUNDS = 4
    const val BANTER_START_CHEMISTRY = 30
    const val PITCH_MAX_ARGUMENTS = 5
    const val PITCH_TIME_MS = 20_000L
    const val NERVE_SWEEP_MS = 1_800L
}

/**
 * Shared "skill + stats + traits" blend used by every Moment so scoring rules stay consistent.
 */
abstract class StatBlendMoment<I : MomentInput>(final override val kind: MomentKind) : Moment<I> {

    /** Normalised raw player skill in `0..1` extracted from [input]. */
    protected abstract fun skill(input: I): Float

    /** Normalised stat suitability in `0..1` for this scene. */
    protected abstract fun baseline(character: Character): Float

    protected open val helpfulTraits: Set<String> = emptySet()
    protected open val harmfulTraits: Set<String> = emptySet()

    final override fun score(character: Character, input: I): MomentResult {
        val raw = MomentTuning.SKILL_WEIGHT * clamp01(skill(input)) +
            MomentTuning.BASELINE_WEIGHT * clamp01(baseline(character)) +
            traitBonus(character)
        return MomentResult(kind, clamp01(raw))
    }

    final override fun autoResolve(character: Character): MomentResult {
        val typical = MomentTuning.SKILL_WEIGHT * MomentTuning.TYPICAL_SKILL +
            MomentTuning.BASELINE_WEIGHT * clamp01(baseline(character)) +
            traitBonus(character)
        return MomentResult(kind, clamp01(typical * MomentTuning.AUTO_FACTOR), autoResolved = true)
    }

    /** Net trait shift: +[MomentTuning.TRAIT_STEP] per helpful trait, - per harmful trait, capped. */
    fun traitBonus(character: Character): Float {
        val held = character.traits.map { it.trim().uppercase() }.toSet()
        val plus = helpfulTraits.count { it in held }
        val minus = harmfulTraits.count { it in held }
        return ((plus - minus) * MomentTuning.TRAIT_STEP)
            .coerceIn(-MomentTuning.TRAIT_CAP, MomentTuning.TRAIT_CAP)
    }

    protected fun stat(value: Int): Float = clamp01(value / 100f)

    protected fun speedFactor(elapsedMs: Long, limitMs: Long): Float {
        if (limitMs <= 0L) return 0f
        return clamp01(1f - elapsedMs.toFloat() / limitMs.toFloat())
    }
}

internal fun clamp01(value: Float): Float = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)

/** Job interview: answer picks scored by quality and speed against a per-question timer. */
object JobInterviewMoment : StatBlendMoment<InterviewInput>(MomentKind.JOB_INTERVIEW) {
    override val helpfulTraits = setOf("SMOOTH_TALKER", "CHARISMATIC", "AMBITIOUS")
    override val harmfulTraits = setOf("SHORT_FUSE", "CYNIC", "IMPULSIVE")

    override fun skill(input: InterviewInput): Float {
        if (input.picks.isEmpty()) return 0f
        return input.picks.map { pick ->
            val quality = clamp01((pick.choiceScore + 25) / 50f)
            quality * (0.80f + 0.20f * speedFactor(pick.elapsedMs, pick.timeLimitMs))
        }.average().toFloat()
    }

    override fun baseline(character: Character): Float =
        stat(character.stats.smarts) * 0.5f + stat(character.stats.happiness) * 0.25f +
            stat(character.stats.looks) * 0.25f
}

/** Driving test: swipe between lanes to dodge blocked lanes without wobbling. */
object DrivingTestMoment : StatBlendMoment<DrivingInput>(MomentKind.DRIVING_TEST) {
    override val helpfulTraits = setOf("STOIC", "PERFECTIONIST", "PARANOID")
    override val harmfulTraits = setOf("IMPULSIVE", "DARING", "DAYDREAMER")

    override fun skill(input: DrivingInput): Float {
        if (input.gates.isEmpty()) return 0f
        val cleared = input.gates.count { it.playerLane != it.blockedLane }
        val clearRate = cleared.toFloat() / input.gates.size
        val extraChanges = (input.laneChanges - input.gates.size).coerceAtLeast(0)
        val smoothness = clamp01(1f - extraChanges.toFloat() / input.gates.size)
        return clearRate * 0.85f + smoothness * 0.15f * clearRate
    }

    override fun baseline(character: Character): Float =
        stat(character.stats.smarts) * 0.4f + stat(character.stats.health) * 0.4f +
            stat(character.stats.happiness) * 0.2f
}

/** Exam sprint: quick-fire questions rewarded for accuracy and speed. */
object ExamSprintMoment : StatBlendMoment<ExamSprintInput>(MomentKind.EXAM_SPRINT) {
    override val helpfulTraits = setOf("QUICK_LEARNER", "BOOKWORM", "PERFECTIONIST", "CURIOUS")
    override val harmfulTraits = setOf("DAYDREAMER", "IMPULSIVE")

    override fun skill(input: ExamSprintInput): Float {
        if (input.answers.isEmpty()) return 0f
        return input.answers.map { answer ->
            if (answer.correct) 0.65f + 0.35f * speedFactor(answer.elapsedMs, answer.limitMs) else 0f
        }.average().toFloat()
    }

    override fun baseline(character: Character): Float =
        stat(character.stats.smarts) * 0.75f + stat(character.stats.happiness) * 0.25f
}

/** Haggle: stop a sweeping offer slider inside the seller's sweet spot before patience runs out. */
object HaggleMoment : StatBlendMoment<HaggleInput>(MomentKind.HAGGLE) {
    const val PATIENCE_COST_PER_MISS = 34
    override val helpfulTraits = setOf("SMOOTH_TALKER", "CHARISMATIC", "HUSTLER", "FRUGAL")
    override val harmfulTraits = setOf("IMPULSIVE", "GENEROUS")

    /** Seller patience remaining (0..100) after [misses] clumsy offers. */
    fun patienceRemaining(rounds: List<HaggleRound>): Int {
        val misses = rounds.count { abs(it.markerPos - it.sweetCenter) > it.sweetHalfWidth }
        return (100 - misses * PATIENCE_COST_PER_MISS).coerceIn(0, 100)
    }

    override fun skill(input: HaggleInput): Float {
        if (input.rounds.isEmpty()) return 0f
        val patience = patienceRemaining(input.rounds)
        if (patience <= 0) return 0f
        val accuracy = input.rounds.map { round ->
            val distance = abs(round.markerPos - round.sweetCenter)
            if (distance <= round.sweetHalfWidth) {
                1f - 0.25f * (distance / round.sweetHalfWidth.coerceAtLeast(0.01f))
            } else {
                (0.45f - (distance - round.sweetHalfWidth) * 1.5f).coerceAtLeast(0f)
            }
        }.average().toFloat()
        return accuracy * (patience / 100f)
    }

    override fun baseline(character: Character): Float =
        stat(character.stats.smarts) * 0.4f + stat(character.stats.looks) * 0.2f +
            stat(character.stats.karma) * 0.1f + stat(character.stats.happiness) * 0.3f
}

/** One banter line choice with its chemistry impact; UI text is paired by index in the UI layer. */
data class BanterLine(val id: String, val chemistryDelta: Int)

object BanterCatalog {
    /** Four rounds with three lines each: warm, neutral, and cringe. */
    val ROUNDS: List<List<BanterLine>> = listOf(
        listOf(BanterLine("r1a", 20), BanterLine("r1b", 8), BanterLine("r1c", -14)),
        listOf(BanterLine("r2a", 18), BanterLine("r2b", 6), BanterLine("r2c", -12)),
        listOf(BanterLine("r3a", 22), BanterLine("r3b", 4), BanterLine("r3c", -16)),
        listOf(BanterLine("r4a", 16), BanterLine("r4b", 7), BanterLine("r4c", -10))
    )
}

/** Dating banter: pick lines to fill the chemistry meter. */
object DatingBanterMoment : StatBlendMoment<BanterInput>(MomentKind.DATING_BANTER) {
    override val helpfulTraits = setOf("SMOOTH_TALKER", "CHARISMATIC", "EMPATH")
    override val harmfulTraits = setOf("SHORT_FUSE", "CYNIC", "DRAMATIC")

    /** Chemistry meter value after [picks], clamped `0..100`. */
    fun chemistry(picks: List<BanterPick>): Int =
        (MomentTuning.BANTER_START_CHEMISTRY + picks.sumOf { it.chemistryDelta }).coerceIn(0, 100)

    override fun skill(input: BanterInput): Float =
        if (input.picks.isEmpty()) 0f else chemistry(input.picks) / 100f

    override fun baseline(character: Character): Float =
        stat(character.stats.looks) * 0.4f + stat(character.stats.happiness) * 0.3f +
            stat(character.stats.smarts) * 0.3f
}

/** Strength/foundation values for the pitch argument pool; UI text pairs by [id]. */
data class PitchOption(val id: String, val argument: PitchArgument)

object PitchCatalog {
    val POOL: List<PitchOption> = listOf(
        PitchOption("traction", PitchArgument(strength = 5, isFoundation = true)),
        PitchOption("margins", PitchArgument(strength = 5, isFoundation = true)),
        PitchOption("market", PitchArgument(strength = 4, isFoundation = true)),
        PitchOption("team", PitchArgument(strength = 4, isFoundation = true)),
        PitchOption("vision", PitchArgument(strength = 3, isFoundation = false)),
        PitchOption("endorsement", PitchArgument(strength = 2, isFoundation = false)),
        PitchOption("hype", PitchArgument(strength = 1, isFoundation = false))
    )
}

/** Business pitch: stack arguments, foundations first, before the investor loses interest. */
object BusinessPitchMoment : StatBlendMoment<PitchInput>(MomentKind.BUSINESS_PITCH) {
    override val helpfulTraits = setOf("AMBITIOUS", "CHARISMATIC", "HUSTLER", "PERFECTIONIST")
    override val harmfulTraits = setOf("DAYDREAMER", "IMPULSIVE")

    override fun skill(input: PitchInput): Float {
        val stack = input.stack.take(MomentTuning.PITCH_MAX_ARGUMENTS)
        if (stack.isEmpty()) return 0f
        var foundationBelow = false
        var total = 0f
        stack.forEach { arg ->
            val supported = arg.isFoundation || foundationBelow
            total += if (supported) arg.strength.toFloat() else arg.strength * 0.4f
            if (arg.isFoundation) foundationBelow = true
        }
        val topPossible = PitchCatalog.POOL.map { it.argument.strength }.sortedDescending()
            .take(MomentTuning.PITCH_MAX_ARGUMENTS).sum().toFloat()
        val wobble = if (!stack.first().isFoundation) 0.15f else 0f
        return clamp01(total / topPossible - wobble)
    }

    override fun baseline(character: Character): Float =
        stat(character.stats.smarts) * 0.5f + stat(character.stats.looks) * 0.2f +
            stat(character.stats.happiness) * 0.3f
}

/** Heist nerve: tap while the sweeping marker is inside the steady zone to cool your hands. */
object HeistNerveMoment : StatBlendMoment<NerveInput>(MomentKind.HEIST_NERVE) {
    /** Offset reported by the accessible "Hold steady" alternative (a fair, not perfect, read). */
    const val ACCESSIBLE_OFFSET = 0.35f
    override val helpfulTraits = setOf("HARDENED", "STOIC", "DARING", "PARANOID")
    override val harmfulTraits = setOf("IMPULSIVE", "SHORT_FUSE")

    override fun skill(input: NerveInput): Float = 1f - clamp01(input.offset)

    override fun baseline(character: Character): Float =
        stat(character.stats.health) * 0.3f + stat(character.stats.smarts) * 0.4f +
            stat(character.stats.happiness) * 0.3f
}

/** Deterministic course/pattern generation so UI scenes are reproducible from a seed. */
object MomentSeeds {
    private fun mix(seed: Long): Long {
        var z = seed + -0x61c8864680b583ebL
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** Returns [size] values in `0 until bound` derived from [seed]. */
    fun pattern(seed: Long, size: Int, bound: Int): List<Int> {
        var state = seed
        return List(size) {
            state = mix(state)
            ((state ushr 1) % bound).toInt()
        }
    }

    /** Returns [size] values in `0..1` derived from [seed]. */
    fun fractions(seed: Long, size: Int): List<Float> {
        var state = seed
        return List(size) {
            state = mix(state)
            ((state ushr 11) % 10_000L) / 10_000f
        }
    }

    /** Driving course: blocked lane (0..2) per gate with no immediate repeats. */
    fun drivingCourse(seed: Long): List<Int> {
        val raw = pattern(seed, MomentTuning.DRIVING_GATE_COUNT, 3).toMutableList()
        for (i in 1 until raw.size) {
            if (raw[i] == raw[i - 1]) raw[i] = (raw[i] + 1) % 3
        }
        return raw
    }

    /** Haggle sweet-spot centres, kept away from the slider ends. */
    fun haggleCentres(seed: Long): List<Float> =
        fractions(seed, MomentTuning.HAGGLE_ROUNDS).map { 0.2f + it * 0.6f }
}

/** Decision helpers that turn a [MomentResult] into gameplay outcomes. */
object MomentEngine {
    const val INTERVIEW_PASS_SCORE = 0.50f
    const val DRIVING_PASS_SCORE = 0.50f
    const val BANTER_ACCEPT_SCORE = 0.50f
    const val NERVE_BONUS_SCORE = 0.60f
    const val MIN_HAGGLE_SCORE = 0.15f
    const val MAX_HAGGLE_DISCOUNT_PERCENT = 18

    /** Looks up the Moment implementation for [kind]. */
    fun auto(kind: MomentKind, character: Character): MomentResult = when (kind) {
        MomentKind.JOB_INTERVIEW -> JobInterviewMoment.autoResolve(character)
        MomentKind.DRIVING_TEST -> DrivingTestMoment.autoResolve(character)
        MomentKind.EXAM_SPRINT -> ExamSprintMoment.autoResolve(character)
        MomentKind.HAGGLE -> HaggleMoment.autoResolve(character)
        MomentKind.DATING_BANTER -> DatingBanterMoment.autoResolve(character)
        MomentKind.BUSINESS_PITCH -> BusinessPitchMoment.autoResolve(character)
        MomentKind.HEIST_NERVE -> HeistNerveMoment.autoResolve(character)
    }

    /** Scores any [input] with the matching Moment. */
    fun score(character: Character, input: MomentInput): MomentResult = when (input) {
        is InterviewInput -> JobInterviewMoment.score(character, input)
        is DrivingInput -> DrivingTestMoment.score(character, input)
        is ExamSprintInput -> ExamSprintMoment.score(character, input)
        is HaggleInput -> HaggleMoment.score(character, input)
        is BanterInput -> DatingBanterMoment.score(character, input)
        is PitchInput -> BusinessPitchMoment.score(character, input)
        is NerveInput -> HeistNerveMoment.score(character, input)
    }

    fun interviewPassed(result: MomentResult): Boolean = result.score >= INTERVIEW_PASS_SCORE

    /** Extra starting performance for a standout interview. */
    fun interviewStartingPerformanceBonus(result: MomentResult): Int = when (result.tier) {
        MomentTier.FLAWLESS -> 8
        MomentTier.STRONG -> 4
        else -> 0
    }

    /**
     * Concludes [session] from a scored interview. Picks (if any) fill [JobInterviewSession.accumulatedScore];
     * an auto-resolve keeps the session's existing accumulated score.
     */
    fun concludeInterview(
        session: JobInterviewSession,
        input: InterviewInput?,
        result: MomentResult
    ): JobInterviewSession {
        val passed = interviewPassed(result)
        return session.copy(
            currentQuestionIndex = session.questions.size,
            accumulatedScore = input?.picks?.sumOf { it.choiceScore } ?: session.accumulatedScore,
            isConcluded = true,
            isHired = passed,
            finalFeedbackKey = if (passed) "interview_hired_body" else "interview_rejected_body"
        )
    }

    fun drivingPassed(result: MomentResult): Boolean = result.score >= DRIVING_PASS_SCORE

    fun drivingHappinessDelta(passed: Boolean): Int = if (passed) 4 else -2

    /** Negotiated discount (0..[MAX_HAGGLE_DISCOUNT_PERCENT]%) scaled by [result]. */
    fun haggleDiscountPercent(result: MomentResult): Int {
        if (result.score < MIN_HAGGLE_SCORE) return 0
        return (result.score * MAX_HAGGLE_DISCOUNT_PERCENT).roundToInt()
            .coerceIn(0, MAX_HAGGLE_DISCOUNT_PERCENT)
    }

    /** Converts a scored exam sprint into the existing [ExamFocusResult] shape. */
    fun examSprintResult(result: MomentResult): ExamFocusResult {
        val s = result.score
        val scoreDelta = -8f + 32f * s
        val stressDelta = (12f - 32f * s).roundToInt()
        val panicReduced = s >= 0.5f
        val message = when (result.tier) {
            MomentTier.FLAWLESS -> "Exam sprint nailed! Fast, accurate recall boosted your marks (+${scoreDelta.roundToInt()}% score)."
            MomentTier.STRONG -> "Solid exam sprint — steady answers earned good marks (+${scoreDelta.roundToInt()}% score)."
            MomentTier.DECENT -> "Exam sprint was mixed; you held on to a modest result (${scoreDelta.roundToInt()}% score)."
            MomentTier.STUMBLE -> "Exam sprint went sideways and nerves took over (${scoreDelta.roundToInt()}% score)."
        }
        return ExamFocusResult(
            scoreDelta = scoreDelta,
            stressDelta = stressDelta,
            panicReduced = panicReduced,
            outcomeMessage = if (result.autoResolved) "Revised on autopilot. $message" else message
        )
    }

    /** Whether the banter went well enough for a yes; auto-resolve uses [roll] (`0..1`) against a stat chance. */
    fun banterAccepted(result: MomentResult, roll: Float): Boolean =
        if (result.autoResolved) roll < 0.25f + 0.70f * result.score else result.score >= BANTER_ACCEPT_SCORE

    fun banterRelationshipBonus(result: MomentResult): Int =
        ((result.score - BANTER_ACCEPT_SCORE) * 30f).roundToInt().coerceAtLeast(0)

    fun banterHappinessDelta(accepted: Boolean): Int = if (accepted) 3 else -1

    /** True when steady nerves shave the detection chance on the next heist push. */
    fun nerveBonusActive(result: MomentResult): Boolean = result.score >= NERVE_BONUS_SCORE
}
