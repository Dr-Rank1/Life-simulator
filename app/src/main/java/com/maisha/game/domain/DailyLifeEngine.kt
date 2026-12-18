package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.NamePool
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.WorldEraPreset
import kotlinx.serialization.Serializable
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.ln

@Serializable
data class DailyLifeScoreResult(
    val totalScore: Int,
    val yearsScore: Int,
    val wealthScore: Int,
    val happinessScore: Int,
    val legacyScore: Int
)

@Serializable
data class DailyStreakState(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedDateIso: String? = null,
    val freezeWeekId: String? = null,
    val freezeUsedInWeek: Boolean = false,
    val freezesUsedTotal: Int = 0,
    val totalCompleted: Int = 0,
    val bestScore: Int = 0,
    val bestScoreDayNumber: Int = 0,
    val completedDayNumbers: Set<Int> = emptySet(),
    val unlockedCosmeticIds: Set<String> = emptySet(),
    val equippedFrameId: String = DEFAULT_FRAME_ID
) {
    fun hasFreezeAvailable(utcDate: LocalDate): Boolean {
        val currentWeek = DailyLifeEngine.isoWeekId(utcDate)
        return freezeWeekId != currentWeek || !freezeUsedInWeek
    }

    companion object {
        const val DEFAULT_FRAME_ID = "frame_classic"
    }
}

enum class DailyCosmeticKind {
    PORTRAIT_FRAME,
    RIBBON
}

data class DailyCosmeticUnlock(
    val id: String,
    val kind: DailyCosmeticKind,
    val requiredStreak: Int,
    val titleKey: String
)

data class DailyCompletionOutcome(
    val updatedStreakState: DailyStreakState,
    val dayNumber: Int,
    val utcDateIso: String,
    val score: DailyLifeScoreResult,
    val isNewPersonalBest: Boolean,
    val usedWeeklyFreeze: Boolean,
    val newlyUnlockedCosmetics: List<DailyCosmeticUnlock>,
    val legacyPointsAwarded: Int
)

data class DailyChallengeProfile(
    val dayNumber: Int,
    val utcDateIso: String,
    val seed: Long,
    val character: Character,
    val archetype: StartingStatArchetype,
    val scenario: ScenarioPreset
)

/**
 * Pure-Kotlin Daily Life challenge generator, deterministic Life Score calculator,
 * UTC streak + forgiving weekly freeze tracker, and spoiler-free share text formatter.
 *
 * Every reward is strictly cosmetic (portrait frames, ribbons) or meta Legacy Points —
 * never pay-to-win cash or in-run stat advantages.
 */
object DailyLifeEngine {

    val DAILY_EPOCH: LocalDate = LocalDate.of(2025, 1, 1)

    val COSMETIC_MILESTONES: List<DailyCosmeticUnlock> = listOf(
        DailyCosmeticUnlock(
            id = "ribbon_daily_contender",
            kind = DailyCosmeticKind.RIBBON,
            requiredStreak = 1,
            titleKey = "ribbon_daily_contender"
        ),
        DailyCosmeticUnlock(
            id = "frame_sunrise_brass",
            kind = DailyCosmeticKind.PORTRAIT_FRAME,
            requiredStreak = 3,
            titleKey = "frame_sunrise_brass"
        ),
        DailyCosmeticUnlock(
            id = "frame_kente_gold",
            kind = DailyCosmeticKind.PORTRAIT_FRAME,
            requiredStreak = 7,
            titleKey = "frame_kente_gold"
        ),
        DailyCosmeticUnlock(
            id = "ribbon_daily_devotee",
            kind = DailyCosmeticKind.RIBBON,
            requiredStreak = 7,
            titleKey = "ribbon_daily_devotee"
        ),
        DailyCosmeticUnlock(
            id = "frame_cobalt_star",
            kind = DailyCosmeticKind.PORTRAIT_FRAME,
            requiredStreak = 14,
            titleKey = "frame_cobalt_star"
        ),
        DailyCosmeticUnlock(
            id = "frame_eternal_flame",
            kind = DailyCosmeticKind.PORTRAIT_FRAME,
            requiredStreak = 30,
            titleKey = "frame_eternal_flame"
        ),
        DailyCosmeticUnlock(
            id = "ribbon_daily_legend",
            kind = DailyCosmeticKind.RIBBON,
            requiredStreak = 30,
            titleKey = "ribbon_daily_legend"
        )
    )

    fun todayUtc(nowMillis: Long = System.currentTimeMillis()): LocalDate =
        Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC).toLocalDate()

    fun parseUtcDateOrNull(iso: String?): LocalDate? =
        iso?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun dayNumberFor(utcDate: LocalDate): Int =
        (ChronoUnit.DAYS.between(DAILY_EPOCH, utcDate) + 1L).coerceAtLeast(1L).toInt()

    fun millisUntilNextUtcDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val current = Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC)
        val nextMidnight = current.toLocalDate().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
        return (nextMidnight.toEpochMilli() - nowMillis).coerceAtLeast(0L)
    }

    fun isoWeekId(utcDate: LocalDate): String {
        val wf = WeekFields.ISO
        val weekBasedYear = utcDate.get(wf.weekBasedYear())
        val weekOfYear = utcDate.get(wf.weekOfWeekBasedYear())
        return "%04d-W%02d".format(Locale.US, weekBasedYear, weekOfYear)
    }

    /** Deterministic non-zero 64-bit seed derived strictly from [utcDate]. */
    fun seedForUtcDate(utcDate: LocalDate): Long {
        var z = (utcDate.toEpochDay().toULong() + 0x9E3779B97F4A7C15UL)
        z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9UL
        z = (z xor (z shr 27)) * 0x94D049BB133111EBUL
        z = z xor (z shr 31)
        val signed = z.toLong()
        return if (signed == 0L) 0x517CC1B727220A95L else signed
    }

    /**
     * Generates the single shared character & deterministic PRNG stream for [utcDate].
     * No user perks or Second Wind bonuses are applied so every player begins on equal footing.
     */
    fun generateDailyProfile(
        utcDate: LocalDate,
        familyGenerator: FamilyGenerator = FamilyGenerator(),
        worldEngine: WorldEngine = WorldEngine()
    ): DailyChallengeProfile {
        val dayNum = dayNumberFor(utcDate)
        val seed = seedForUtcDate(utcDate)
        val rng = GameRandom.seeded(seed)
        val kRand = rng.asKotlinRandom()

        val countries = CountryCatalog.all()
        val country = countries[rng.nextInt(countries.size)]
        val gender = if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
        val fullName = NamePool.randomFullName(gender, country.code, kRand)
        val avatar = AvatarConfig.random(kRand).copy(facialHair = null, eyewear = null)

        val selectableArchetypes = StartingStatArchetype.entries
        val archetype = selectableArchetypes[rng.nextInt(selectableArchetypes.size)]
        val scenarioOptions = listOf(
            ScenarioPreset.CLASSIC_BALANCED,
            ScenarioPreset.ORPHAN_FROM_SCRATCH,
            ScenarioPreset.HARDCORE_ECONOMY,
            ScenarioPreset.UNDERWORLD_HUSTLE
        )
        val scenario = scenarioOptions[rng.nextInt(scenarioOptions.size)]
        val eraOptions = WorldEraPreset.entries
        val eraPreset = eraOptions[rng.nextInt(eraOptions.size)]
        val birthYear = eraPreset.resolveBirthYear(utcDate.year)

        val initialTraits = TraitEngine.rollStartingTraits(rng)
        val family = familyGenerator.generateFamily(
            characterAge = 0,
            countryCode = country.code,
            rng = rng
        )
        val initialWorld = worldEngine.initialWorldState(
            birthYear = birthYear,
            countryCode = country.code,
            eraPreset = eraPreset,
            rng = rng
        )
        val birthLine = "Born in ${country.displayName} (Maisha Daily #$dayNum)."

        val rawCharacter = Character(
            name = fullName,
            age = 0,
            gender = gender,
            stats = archetype.buildInitialStats(),
            birthYear = birthYear,
            alive = true,
            countryCode = country.code,
            birthCountryCode = country.code,
            citizenships = listOf(country.code),
            avatarConfig = avatar,
            eventLog = listOf("── Age 0 ──", birthLine),
            family = family,
            traits = initialTraits,
            rngSeed = rng.seed,
            rngDrawCount = rng.drawCount,
            worldState = initialWorld
        )
        val styledCharacter = LifeArchetypeEngine.applyScenarioPreset(scenario, rawCharacter)

        return DailyChallengeProfile(
            dayNumber = dayNum,
            utcDateIso = utcDate.toString(),
            seed = seed,
            character = styledCharacter,
            archetype = archetype,
            scenario = scenario
        )
    }

    /**
     * Pure tested scoring formula combining:
     * - Years lived (`age * 45`, capped at `5,400`)
     * - Net worth normalized across currencies (`0..3,500`)
     * - Average & ending happiness (`0..2,000`)
     * - Legacy factors (children, milestones, promotions, businesses, positive karma; `0..2,500`)
     */
    fun computeLifeScore(character: Character, netWorth: Int): DailyLifeScoreResult {
        val cleanAge = character.age.coerceIn(0, 120)
        val yearsScore = cleanAge * 45

        val kenyaNormalizedWealth = EconomyScaler.convertCurrency(
            amount = netWorth,
            fromCountryCode = character.countryCode,
            toCountryCode = "KE"
        )
        val wealthScore = if (kenyaNormalizedWealth <= 0) {
            0
        } else {
            (ln(1.0 + kenyaNormalizedWealth.toDouble() / 25_000.0) * 480.0)
                .toInt()
                .coerceIn(0, 3_500)
        }

        val avgHappiness = if (character.yearSnapshots.isEmpty()) {
            character.stats.happiness.toDouble()
        } else {
            (character.yearSnapshots.sumOf { it.happiness } + character.stats.happiness).toDouble() /
                (character.yearSnapshots.size + 1)
        }
        val happinessScore = (avgHappiness.coerceIn(0.0, 100.0) * 20.0).toInt()

        val descendantCount = character.family.count { it.relation == RelationType.CHILD } +
            character.ancestryHistory.size
        val legacyRaw = (descendantCount * 150) +
            (character.unlockedMilestoneIds.size * 60) +
            (character.career.promotionsEarned * 80) +
            (character.businesses.size * 120) +
            (character.stats.karma.coerceAtLeast(0) * 4)
        val legacyScore = legacyRaw.coerceIn(0, 2_500)

        val total = (yearsScore + wealthScore + happinessScore + legacyScore).coerceAtLeast(0)
        return DailyLifeScoreResult(
            totalScore = total,
            yearsScore = yearsScore,
            wealthScore = wealthScore,
            happinessScore = happinessScore,
            legacyScore = legacyScore
        )
    }

    /**
     * Spoiler-free share text: e.g. `Maisha Daily #345 - Age 71 - Score 8,420`.
     */
    fun buildDailyShareText(dayNumber: Int, age: Int, score: Int): String {
        val cleanDay = dayNumber.coerceAtLeast(1)
        val cleanAge = age.coerceAtLeast(0)
        val formattedScore = NumberFormat.getIntegerInstance(Locale.US)
            .format(score.coerceAtLeast(0))
        return "Maisha Daily #$cleanDay - Age $cleanAge - Score $formattedScore"
    }

    /**
     * Applies a completed Daily Life run on [utcDate] to [state], advancing or resetting
     * the UTC streak, consuming the single forgiving weekly freeze on a 1-day gap when available,
     * unlocking cosmetic streak rewards, and computing meta Legacy Points earned.
     */
    fun applyDailyCompletion(
        state: DailyStreakState,
        utcDate: LocalDate,
        character: Character,
        netWorth: Int
    ): DailyCompletionOutcome {
        val dayNum = dayNumberFor(utcDate)
        val dateIso = utcDate.toString()
        val weekId = isoWeekId(utcDate)
        val score = computeLifeScore(character, netWorth)
        val isNewBest = score.totalScore > state.bestScore
        val nextBestScore = maxOf(state.bestScore, score.totalScore)
        val nextBestDay = if (isNewBest) dayNum else state.bestScoreDayNumber

        val alreadyCountedToday = state.lastCompletedDateIso == dateIso ||
            dayNum in state.completedDayNumbers
        if (alreadyCountedToday) {
            val updated = state.copy(
                bestScore = nextBestScore,
                bestScoreDayNumber = nextBestDay
            )
            return DailyCompletionOutcome(
                updatedStreakState = updated,
                dayNumber = dayNum,
                utcDateIso = dateIso,
                score = score,
                isNewPersonalBest = isNewBest,
                usedWeeklyFreeze = false,
                newlyUnlockedCosmetics = emptyList(),
                legacyPointsAwarded = 0
            )
        }

        val lastDate = parseUtcDateOrNull(state.lastCompletedDateIso)
        val sameWeekAsStored = state.freezeWeekId == weekId
        val freezeUsedInCurrentWeek = if (sameWeekAsStored) state.freezeUsedInWeek else false
        var usedFreeze = false

        val nextStreak = when {
            lastDate == null -> 1
            else -> {
                val gapDays = ChronoUnit.DAYS.between(lastDate, utcDate)
                when {
                    gapDays <= 0L -> state.currentStreak.coerceAtLeast(1)
                    gapDays == 1L -> state.currentStreak + 1
                    gapDays == 2L && !freezeUsedInCurrentWeek -> {
                        usedFreeze = true
                        state.currentStreak + 1
                    }
                    else -> 1
                }
            }
        }

        val nextFreezeUsedInWeek = freezeUsedInCurrentWeek || usedFreeze
        val newlyUnlocked = COSMETIC_MILESTONES.filter { milestone ->
            nextStreak >= milestone.requiredStreak && milestone.id !in state.unlockedCosmeticIds
        }
        val nextCosmetics = state.unlockedCosmeticIds + newlyUnlocked.map { it.id }
        val baseLegacyPoints = 15 + (nextStreak * 5).coerceAtMost(35)

        val updatedState = state.copy(
            currentStreak = nextStreak,
            bestStreak = maxOf(state.bestStreak, nextStreak),
            lastCompletedDateIso = dateIso,
            freezeWeekId = weekId,
            freezeUsedInWeek = nextFreezeUsedInWeek,
            freezesUsedTotal = state.freezesUsedTotal + if (usedFreeze) 1 else 0,
            totalCompleted = state.totalCompleted + 1,
            bestScore = nextBestScore,
            bestScoreDayNumber = nextBestDay,
            completedDayNumbers = (state.completedDayNumbers + dayNum),
            unlockedCosmeticIds = nextCosmetics
        )

        return DailyCompletionOutcome(
            updatedStreakState = updatedState,
            dayNumber = dayNum,
            utcDateIso = dateIso,
            score = score,
            isNewPersonalBest = isNewBest,
            usedWeeklyFreeze = usedFreeze,
            newlyUnlockedCosmetics = newlyUnlocked,
            legacyPointsAwarded = baseLegacyPoints
        )
    }

    /** Formats remaining millis until the next UTC day (e.g. `14h 22m`). */
    fun formatCountdown(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
    }
}
