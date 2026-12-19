package com.maisha.game.domain.career

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.NamePool
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EquityGrant
import com.maisha.game.data.model.FreelanceClient
import com.maisha.game.data.model.FreelanceState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.GigWorkType
import com.maisha.game.data.model.LeapRunwayAssessment
import com.maisha.game.data.model.SeparationType
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.BusinessResult
import com.maisha.game.domain.EventLogCap
import com.maisha.game.data.CountryCatalog
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine for Freelancing, Independent Consulting, Gig Bridging,
 * The Leap into Startup via [BusinessEngine], and Intrapreneurship spin-outs (Prompt 57).
 */
object FreelanceAndLeapEngine {

    private val clientSuffixes = listOf("Group", "Digital", "Holdings", "Supply", "Partners", "Labs")

    /** Evaluates cash runway & explicit risk warning before leaping from salary to self-employment. */
    fun computeLeapRunway(
        character: Character,
        proposedCapitalScaled: Int = 0
    ): LeapRunwayAssessment {
        val monthlyBurn = EconomyScaler.scaleAmount(24_000, character.countryCode).coerceAtLeast(1)
        val remainingCash = (character.stats.money - proposedCapitalScaled).coerceAtLeast(0)
        val runwayMonths = (remainingCash / monthlyBurn).coerceIn(0, 60)
        val minRec = EconomyScaler.scaleAmount(180_000, character.countryCode)
        val (tier, statement) = when {
            runwayMonths >= 12 -> "LOW RISK" to "Healthy $runwayMonths-month runway cushions slow early months."
            runwayMonths >= 5 -> "MODERATE RISK" to "$runwayMonths-month runway — prioritize retainers early to avoid cash crunch."
            else -> "HIGH RISK" to "Critical $runwayMonths-month runway — bridge gigs or side income strongly advised before quitting."
        }
        return LeapRunwayAssessment(
            liquidSavings = remainingCash,
            monthlyBurnScaled = monthlyBurn,
            runwayMonths = runwayMonths,
            riskTier = tier,
            riskStatement = statement,
            recommendedMinCapital = minRec
        )
    }

    /** Transitions character into independent freelance consulting (requires experience >= 2 or rep >= 50). */
    fun enterFreelanceMode(
        character: Character,
        fieldLabel: String? = null,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val canStartDirect = character.career.yearsAtCurrentJob >= 2 ||
            character.career.jobHistory.isNotEmpty() ||
            character.career.reputation >= 50
        if (!canStartDirect) {
            return character to "Build >=2y experience or 50 reputation (or bridge gigs first) before consulting."
        }
        val separated = if (character.career.currentJob != null) {
            SeparationAndComebackEngine.separateFromJob(character, SeparationType.RESIGNATION, reasonNote = "Left for independent consulting", rng = rng)
        } else {
            character
        }
        val dayRate = EconomyScaler.scaleAmount(18_000 + character.career.reputation * 320, separated.countryCode)
        val seedClient = generateClient(separated, rng)
        val label = fieldLabel ?: (separated.career.unemploymentState.lastRoleTitle ?: "Independent Specialist")
        val log = "Launched independent practice in $label with anchor client ${seedClient.name} (${formatMoney(dayRate, separated.countryCode)}/day)."
        val updated = separated.copy(
            career = separated.career.copy(
                isInformalWork = false,
                unemploymentState = com.maisha.game.data.model.UnemploymentState(),
                unemploymentGapYears = 0,
                freelanceState = FreelanceState(
                    isFreelancing = true,
                    fieldLabel = label,
                    dayRateScaled = dayRate,
                    utilisationPct = 58,
                    clients = listOf(seedClient),
                    portfolioStrength = (separated.career.reputation + 10).coerceIn(30, 90),
                    freelancerReputation = separated.career.reputation
                )
            ),
            eventLog = EventLogCap.prepend(separated.eventLog, log)
        )
        return updated to log
    }

    /** Low-barrier zero-benefit gig shift paying quickly while building gig rating. */
    fun workGigShift(
        character: Character,
        gigType: GigWorkType,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        if (character.career.energyLevel < 12) {
            return character to "Need 12 energy for a bridging gig shift."
        }
        val f = character.career.freelanceState
        val ratingMult = (0.75f + (f.gigRatingPct / 200f)).coerceIn(0.75f, 1.25f)
        val variance = rng.nextDouble(0.85, 1.20)
        val payout = EconomyScaler.scaleAmount((gigType.basePayoutKenya * ratingMult * variance).roundToInt(), character.countryCode)
        val nextRating = (f.gigRatingPct + if (rng.nextFloat() < 0.78f) 2 else -1).coerceIn(35, 100)
        val log = "Worked ${gigType.title} gig (+${formatMoney(payout, character.countryCode)}, ${nextRating}% gig rating, no benefits)."
        val updated = character.copy(
            career = character.career.copy(
                energyLevel = (character.career.energyLevel - 12).coerceIn(0, 100),
                freelanceState = f.copy(
                    gigRatingPct = nextRating,
                    completedGigsCount = f.completedGigsCount + 1
                )
            ),
            stats = character.stats.copy(money = character.stats.money + payout),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        )
        return updated to log
    }

    /** Pitches a new freelance retainer client; adds monthly cash flow & utilization. */
    fun pitchNewClient(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val f = character.career.freelanceState
        if (!f.isFreelancing) return character to "Start freelancing mode first."
        if (f.clients.size >= 5) return character to "Client roster is at healthy 5-client max capacity."
        val climatePenalty = if (character.economicState.climate == EconomicClimate.RECESSION) -0.18f else 0f
        val odds = (0.45f + f.portfolioStrength / 220f + climatePenalty).coerceIn(0.22f, 0.90f)
        if (rng.nextFloat() < odds) {
            val client = generateClient(character, rng)
            val updated = character.copy(
                career = character.career.copy(
                    freelanceState = f.copy(
                        clients = f.clients + client,
                        utilisationPct = (f.utilisationPct + 12).coerceIn(20, 100),
                        portfolioStrength = (f.portfolioStrength + 5).coerceAtMost(100)
                    )
                ),
                eventLog = EventLogCap.prepend(character.eventLog, "Signed freelance client ${client.name}!")
            )
            return updated to "Signed retainer with ${client.name}!"
        }
        return character to "Client prospect passed this cycle due to budget timing."
    }

    /** Collects overdue client receivables or nudges slow invoices. */
    fun collectReceivables(character: Character): Pair<Character, String> {
        val f = character.career.freelanceState
        if (f.pendingReceivablesScaled <= 0) return character to "No overdue client invoices pending."
        val paid = f.pendingReceivablesScaled
        val updated = character.copy(
            career = character.career.copy(
                freelanceState = f.copy(pendingReceivablesScaled = 0)
            ),
            stats = character.stats.copy(money = character.stats.money + paid),
            eventLog = EventLogCap.prepend(character.eventLog, "Collected ${formatMoney(paid, character.countryCode)} in pending freelance invoices.")
        )
        return updated to "Collected ${formatMoney(paid, character.countryCode)}!"
    }

    /** Player-directed voluntary retirement savings while self-employed. */
    fun contributeVoluntaryPension(
        character: Character,
        amountScaled: Int
    ): Pair<Character, String> {
        val f = character.career.freelanceState
        if (amountScaled <= 0 || character.stats.money < amountScaled) {
            return character to "Insufficient cash for voluntary pension deposit."
        }
        val taxAdvantaged = CountryCatalog.financeProfileFor(character.countryCode)
            .primaryInstrument.isRetirementTaxAdvantaged
        val creditedPoolAmount = if (taxAdvantaged) (amountScaled * 1.10).roundToInt() else amountScaled
        val matchSuffix = if (taxAdvantaged) " (+10% statutory tax-advantaged match)" else ""
        val updated = character.copy(
            career = character.career.copy(
                accumulatedPensionPool = character.career.accumulatedPensionPool + creditedPoolAmount,
                freelanceState = f.copy(
                    voluntaryPensionContributedScaled = f.voluntaryPensionContributedScaled + amountScaled
                )
            ),
            stats = character.stats.copy(money = character.stats.money - amountScaled),
            eventLog = EventLogCap.prepend(
                character.eventLog,
                "Contributed ${formatMoney(amountScaled, character.countryCode)} to private pension pool$matchSuffix."
            )
        )
        return updated to "Deposited ${formatMoney(creditedPoolAmount, character.countryCode)} into retirement pool$matchSuffix."
    }

    /**
     * Yearly tick for active freelancers: feast-and-famine utilisation (recessions hit freelancers harder
     * than formal salaried workers), invoicing delays, and self-employed income taxes.
     */
    fun tickFreelanceYear(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Character {
        val f = character.career.freelanceState
        if (!f.isFreelancing || !character.alive) return character

        val climateHit = when (character.economicState.climate) {
            EconomicClimate.RECESSION -> -22 // Downturn hits freelancers harder
            EconomicClimate.INFLATION_SURGE -> -8
            EconomicClimate.STEADY -> 0
            EconomicClimate.BOOM -> 14
        }
        val noise = rng.nextInt(-10, 12)
        val effectiveUtil = (f.utilisationPct + climateHit + noise).coerceIn(15, 98)

        val clientRetainerGross = f.clients.sumOf { it.monthlyRetainerScaled * 12 }
        val dayBillingGross = ((f.dayRateScaled * 180) * (effectiveUtil / 100.0)).roundToInt()
        val gross = ((clientRetainerGross + dayBillingGross) * 0.65).roundToInt()
        val delayedInvoice = if (rng.nextFloat() < 0.25f) (gross * 0.22f).roundToInt() else 0
        val collectedCash = (gross - delayedInvoice + f.pendingReceivablesScaled).coerceAtLeast(0)
        val tax = FinanceEngine.calculateIncomeTax(collectedCash, character.countryCode)
        val netPayout = (collectedCash - tax).coerceAtLeast(0)

        // Renewals suffer in recessions
        val keptClients = f.clients.filter {
            val dropOdds = if (character.economicState.climate == EconomicClimate.RECESSION) 0.35f else 0.12f
            rng.nextFloat() > dropOdds
        }

        val poolReturnRate = if (CountryCatalog.financeProfileFor(character.countryCode).primaryInstrument.isRetirementTaxAdvantaged) {
            0.052
        } else {
            0.042
        }
        val compoundedPool = if (character.career.accumulatedPensionPool > 0) {
            (character.career.accumulatedPensionPool * (1.0 + poolReturnRate)).roundToInt()
        } else 0
        val log = "Freelance year (${effectiveUtil}% util.): netted ${formatMoney(netPayout, character.countryCode)} after ${formatMoney(tax, character.countryCode)} tax."
        return character.copy(
            career = character.career.copy(
                reputation = (character.career.reputation + if (effectiveUtil >= 65) 3 else -1).coerceIn(0, 100),
                accumulatedPensionPool = compoundedPool,
                freelanceState = f.copy(
                    utilisationPct = effectiveUtil,
                    clients = keptClients,
                    pendingReceivablesScaled = delayedInvoice,
                    lastYearFreelanceNetScaled = netPayout,
                    portfolioStrength = (f.portfolioStrength + 2).coerceAtMost(100)
                )
            ),
            stats = character.stats.copy(
                money = character.stats.money + netPayout,
                happiness = clampStat(character.stats.happiness + if (effectiveUtil >= 65) 3 else -3)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        )
    }

    /** Takes The Leap straight into launching a startup using [BusinessEngine.startBusiness] cleanly. */
    fun takeLeapToStartup(
        character: Character,
        businessName: String,
        industry: BusinessIndustry,
        investmentScaled: Int,
        businessEngine: BusinessEngine = BusinessEngine(FinanceEngine()),
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val base = if (character.career.currentJob != null) {
            SeparationAndComebackEngine.separateFromJob(character, SeparationType.RESIGNATION, reasonNote = "Left employment to found $businessName", rng = rng)
        } else character

        return when (val result = businessEngine.startBusiness(base, businessName, industry, investmentScaled)) {
            is BusinessResult.Success -> {
                val clean = result.character.copy(
                    career = result.character.career.copy(
                        freelanceState = base.career.freelanceState.copy(isFreelancing = false),
                        unemploymentState = com.maisha.game.data.model.UnemploymentState()
                    )
                )
                clean to "Took the Leap and launched $businessName (${formatMoney(investmentScaled, character.countryCode)})!"
            }
            is BusinessResult.Failed -> {
                character to "Startup launch blocked (${result.reason.name.lowercase().replace('_', ' ')})."
            }
        }
    }

    /** Intrapreneurship spin-out converting an approved [PITCH_PROJECT] into a venture + founder equity. */
    fun spinOutInternalVenture(
        character: Character,
        ventureName: String,
        industry: BusinessIndustry = BusinessIndustry.TECH,
        businessEngine: BusinessEngine = BusinessEngine(FinanceEngine()),
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        if (!character.career.internalVentureSeeded) {
            return character to "Pitch a winning workplace project first (Workplace Roster -> Pitch Project) to seed a spin-out."
        }
        val minInv = businessEngine.minInvestment(character)
        val investorCash = minInv.coerceAtMost(character.stats.money)
        if (character.stats.money < investorCash || investorCash <= 0) {
            return character to "Insufficient savings (${formatMoney(minInv, character.countryCode)}) for spin-out seed share."
        }
        val spinEquity = EquityGrant(
            id = "spinout_${rng.nextUuid()}",
            employerId = character.career.currentEmployerId ?: "spinout",
            employerName = ventureName,
            industryId = "technology",
            totalUnits = 1_000,
            grantYear = character.birthYear + character.age,
            cliffYears = 0,
            vestedUnits = 500,
            currentUnitValueCash = EconomyScaler.scaleAmount(600_000, character.countryCode)
        )
        val withEquity = character.copy(
            career = character.career.copy(
                internalVentureSeeded = false,
                equityGrants = character.career.equityGrants + spinEquity
            )
        )
        return takeLeapToStartup(withEquity, ventureName, industry, investorCash, businessEngine, rng)
    }

    private fun generateClient(character: Character, rng: GameRandom): FreelanceClient {
        val kRng = rng.asKotlinRandom()
        val first = NamePool.randomFullName(if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE, character.countryCode, kRng).substringAfterLast(' ')
        val suffix = clientSuffixes[rng.nextInt(clientSuffixes.size)]
        val monthly = EconomyScaler.scaleAmount(rng.nextInt(32, 78) * 1_000, character.countryCode)
        return FreelanceClient(
            id = "cl_${rng.nextUuid()}",
            name = "$first $suffix",
            monthlyRetainerScaled = monthly
        )
    }
}
