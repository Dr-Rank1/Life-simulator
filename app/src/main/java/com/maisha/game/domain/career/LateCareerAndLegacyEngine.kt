package com.maisha.game.domain.career

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.RetirementProjection
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.CareerResult
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.RetirementResult
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Late Career, Phased Retirement, Country Retirement Planner, Golden Handshake StoryScene,
 * Unretiring, and Career Legacy awards engine (Prompt 58).
 */
object LateCareerAndLegacyEngine {

    private val delayedBonusCountries = setOf("DE", "FR", "GB", "US", "CA", "JP")

    /** Projects annual pension against country-scaled cost of living reusing country pension instruments. */
    fun projectRetirement(
        character: Character,
        targetRetireAge: Int = maxOf(character.age, 60)
    ): RetirementProjection {
        val currentSalary = character.career.currentJob?.baseSalary
            ?: EconomyScaler.scaleAmount(360_000, character.countryCode)
        val poolYield = (character.career.accumulatedPensionPool * 0.055f).roundToInt()
        val instrumentBoost = if (CountryCatalog.financeProfileFor(character.countryCode).primaryInstrument.isRetirementTaxAdvantaged) 1.08f else 1.0f
        val portfolioAnnuity = (character.investmentPortfolioValue * 0.04f).roundToInt()
        val businessDraw = character.businesses.sumOf { b ->
            (b.lastYearProfit.coerceAtLeast(0) * (b.equityShare / 100f) * 0.25f).roundToInt()
        }
        val basePension = ((currentSalary * 0.45f) + poolYield * instrumentBoost + portfolioAnnuity + businessDraw).roundToInt()

        val adjPct = when {
            targetRetireAge < 60 -> -18 // Early retirement discount
            targetRetireAge > 65 && character.countryCode in delayedBonusCountries ->
                ((targetRetireAge - 65) * 8).coerceAtMost(32)
            targetRetireAge > 65 -> ((targetRetireAge - 65) * 5).coerceAtMost(20)
            else -> 0
        }
        val projected = (basePension * (1f + adjPct / 100f)).roundToInt().coerceAtLeast(0)
        val livingCost = EconomyScaler.scaleAmount(235_000, character.countryCode)
        val surplusOrGap = projected - livingCost
        val hasGap = surplusOrGap < 0
        val note = when {
            hasGap -> "Gap Warning: projected pension falls ${formatMoney(-surplusOrGap, character.countryCode)}/yr below living costs. Delay retirement or top up pension."
            adjPct > 0 -> "Delayed retirement adds +$adjPct% bonus; comfortably covers estimated living costs."
            adjPct < 0 -> "Early retirement applies -18% discount, yet savings and pension cover baseline costs."
            else -> "Projected pension & pool match baseline retirement living expenses."
        }
        return RetirementProjection(
            ageNow = character.age,
            targetRetireAge = targetRetireAge,
            baseAnnualPension = basePension,
            earlyOrDelayAdjustmentPct = adjPct,
            projectedAnnualPension = projected,
            estimatedAnnualLivingCost = livingCost,
            annualSurplusOrGap = surplusOrGap,
            hasGapWarning = hasGap,
            note = note
        )
    }

    /** Ages 54+: switches into part-time Phased Retirement (-14 stress, continues pension accretion). */
    fun activatePhasedRetirement(character: Character): Pair<Character, String> {
        val job = character.career.currentJob ?: return character to "Requires active job."
        if (character.age < 54) return character to "Phased retirement opens from age 54."
        if (character.career.careerLegacy.phasedRetirementActive) return character to "Already in Phased Retirement."
        val phasedJob = job.copy(
            title = if ("Phased" in job.title) job.title else "${job.title} (Phased 60%)",
            baseSalary = (job.baseSalary * 0.68f).roundToInt().coerceAtLeast(100)
        )
        val msg = "Transitioned to 3-day Phased Retirement (-14 stress, keeps pension growing)."
        val updated = character.copy(
            career = character.career.copy(
                currentJob = phasedJob,
                stress = (character.career.stress - 14f).coerceIn(0f, 100f),
                jobSatisfaction = (character.career.jobSatisfaction + 10).coerceIn(0, 100),
                careerLegacy = character.career.careerLegacy.copy(phasedRetirementActive = true)
            ),
            stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 6)),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return updated to msg
    }

    /** Retires with Golden Handshake farewell StoryScene, protege send-off list & Career Legacy award. */
    fun retireWithGoldenHandshake(
        character: Character,
        careerEngine: CareerEngine,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): RetirementResult {
        if (!careerEngine.canRetire(character)) return RetirementResult.Ineligible
        val job = character.career.currentJob!!
        val tenure = character.career.yearsAtCurrentJob.coerceAtLeast(1)
        val mentored = character.career.workplaceRoster
            .filter { it.isProtege || it.isMentor || it.tier.name == "DIRECT_REPORT" }
            .map { it.name }
            .take(4)
        val handshake = EconomyScaler.scaleAmount((45_000 * tenure.coerceAtMost(10)) + (job.level * 25_000), character.countryCode)

        val baseResult = careerEngine.retire(character, rng)
        if (baseResult !is RetirementResult.Success) return baseResult

        val proj = projectRetirement(character, character.age)
        val adjustedPension = maxOf(baseResult.character.career.pensionAmount, proj.projectedAnnualPension)
        val newAwards = buildList {
            addAll(character.career.careerLegacy.awardsWon)
            if (character.career.reputation >= 65 && "Lifetime Industry Distinction" !in this) {
                add("Lifetime Industry Distinction")
            }
            if (character.career.managementState.protegeGraduations >= 1 && "Master Mentor Medal" !in this) {
                add("Master Mentor Medal")
            }
        }
        val legacyAfter = character.career.careerLegacy.copy(
            peakRoleTitle = listOfNotNull(character.career.careerLegacy.peakRoleTitle, job.title).firstOrNull(),
            peakRoleLevel = maxOf(character.career.careerLegacy.peakRoleLevel, job.level),
            awardsWon = newAwards,
            goldenHandshakeScaled = handshake,
            farewellMentoredNames = mentored,
            pendingRetirementFarewell = true,
            phasedRetirementActive = false
        )
        val finalized = baseResult.character.copy(
            career = baseResult.character.career.copy(
                pensionAmount = adjustedPension,
                careerLegacy = legacyAfter
            ),
            stats = baseResult.character.stats.copy(
                money = baseResult.character.stats.money + handshake
            ),
            eventLog = EventLogCap.prepend(
                baseResult.character.eventLog,
                "Farewell dinner with ${mentored.size} colleagues and ${formatMoney(handshake, character.countryCode)} Golden Handshake!"
            )
        )
        return RetirementResult.Success(finalized)
    }

    fun dismissRetirementFarewell(character: Character): Character =
        character.copy(
            career = character.career.copy(
                careerLegacy = character.career.careerLegacy.copy(pendingRetirementFarewell = false)
            )
        )

    /** Consulting or Mentorship shift post-retirement (complements fixed pension without unretiring). */
    fun postRetirementConsultingShift(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        if (!character.career.isRetired) return character to "Available after formal retirement."
        val fee = EconomyScaler.scaleAmount((65_000 + character.career.reputation * 900 + rng.nextInt(0, 20_000)), character.countryCode)
        val msg = "Completed advisory & board consulting mandate (+${formatMoney(fee, character.countryCode)})."
        val updated = character.copy(
            career = character.career.copy(
                careerLegacy = character.career.careerLegacy.copy(consultingAfterRetirementActive = true)
            ),
            stats = character.stats.copy(
                money = character.stats.money + fee,
                happiness = clampStat(character.stats.happiness + 4)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return updated to msg
    }

    /** Re-enters active workforce after retirement while retaining pension pool & legacy record. */
    fun unretireIntoAdvisoryRole(character: Character): Pair<Character, String> {
        if (!character.career.isRetired) return character to "Not currently retired."
        val salary = EconomyScaler.scaleAmount(320_000 + character.career.careerLegacy.peakRoleLevel * 90_000, character.countryCode)
        val comebackJob = Job(
            id = "senior_advisory_fellow",
            title = "Senior Advisory Fellow",
            minEducation = SchoolStage.NONE,
            baseSalary = salary,
            level = character.career.careerLegacy.peakRoleLevel.coerceIn(3, 8),
            performanceScore = 70
        )
        val msg = "Unretired cleanly as Senior Advisory Fellow (${formatMoney(salary, character.countryCode)}/yr)!"
        val updated = character.copy(
            career = character.career.copy(
                isRetired = false,
                currentJob = comebackJob,
                pathId = null,
                roleId = null,
                branchId = null,
                yearsAtCurrentJob = 0,
                performance = 70f,
                careerLegacy = character.career.careerLegacy.copy(
                    unretireCount = character.career.careerLegacy.unretireCount + 1,
                    pendingRetirementFarewell = false
                )
            ),
            stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 5)),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return updated to msg
    }

    /** Late-career skill refresh & age-bias protection action. */
    fun contestAgeBiasAndRefreshSkills(character: Character): Pair<Character, String> {
        val msg = "Refreshed modern domain credentials and stood firm against ageist sidelining (+4 Performance, +4 Reputation)."
        val updated = character.copy(
            career = character.career.copy(
                performance = (character.career.performance + 4f).coerceIn(0f, 100f),
                reputation = (character.career.reputation + 4).coerceIn(0, 100),
                careerLegacy = character.career.careerLegacy.copy(
                    ageBiasContestedCount = character.career.careerLegacy.ageBiasContestedCount + 1
                )
            ),
            stats = character.stats.copy(smarts = clampStat(character.stats.smarts + 2)),
            eventLog = EventLogCap.prepend(character.eventLog, msg)
        )
        return updated to msg
    }

    /** Tracks peak role, awards, & research/invention outputs yearly during active careers. */
    fun tickCareerLegacyYear(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val job = character.career.currentJob ?: return character
        val leg = character.career.careerLegacy
        val nextPeakLevel = maxOf(leg.peakRoleLevel, job.level)
        val nextPeakTitle = if (job.level >= leg.peakRoleLevel || leg.peakRoleTitle == null) job.title else leg.peakRoleTitle

        var nextPubs = leg.publicationsOrPatents
        if (character.career.performance >= 78f &&
            character.career.industryId in setOf("healthcare", "technology", "science_research", "law_justice") &&
            rng.nextFloat() < 0.16f
        ) {
            nextPubs++
        }

        val awards = leg.awardsWon.toMutableList()
        if (job.level >= 6 && character.career.reputation >= 70 && "Sector Excellence Award" !in awards) {
            awards.add("Sector Excellence Award")
        }

        return character.copy(
            career = character.career.copy(
                careerLegacy = leg.copy(
                    peakRoleLevel = nextPeakLevel,
                    peakRoleTitle = nextPeakTitle,
                    publicationsOrPatents = nextPubs,
                    awardsWon = awards
                )
            )
        )
    }
}
