package com.maisha.game.domain.career

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.LeaveActionType
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RemotePolicy
import com.maisha.game.data.model.SatisfactionDriver
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorkLifeEffectNote
import com.maisha.game.data.model.WorkLifeState
import com.maisha.game.data.model.WeeklyTimeBreakdown
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Work-Life, Commute & Job Satisfaction engine (Prompt 55).
 * Decouples [CareerState.jobSatisfaction] from [CareerState.performance], models country commute costs
 * and hours, applies explicit cross-system health/relationship/sleep effects, and handles leave/sabbaticals.
 */
object WorkLifeEngine {

    private val physicalKeywords = listOf(
        "electrician", "mechanic", "plumber", "construction", "miner", "driller",
        "farmer", "fisher", "lumberjack", "carpenter", "welder", "trucker", "driver", "porter"
    )

    private val nightShiftKeywords = listOf(
        "bpo", "night", "emt", "paramedic", "nurse", "doctor", "security", "bartender"
    )

    fun evaluateWorkLifeSnapshot(
        character: Character,
        effort: WorkEffort = character.career.plannedWorkEffort,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Pair<Int, WorkLifeState> {
        val job = character.career.currentJob ?: return character.career.jobSatisfaction to WorkLifeState()
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        val employer = character.career.currentEmployerId?.let { character.career.employersById[it] }
        val remotePolicy = employer?.benefits?.remotePolicy ?: RemotePolicy.ON_SITE
        val plan = character.career.yearPlan

        // 1. Weekly hours worked shaped by country norms, YearPlan allocation & planned effort
        val effortDelta = when (effort) {
            WorkEffort.COAST -> -4
            WorkEffort.NORMAL -> 0
            WorkEffort.GRIND -> 10
        }
        val planExtra = ((plan.coreDuties + plan.stretchProjects) - 5) * 2
        val weeklyHours = (profile.standardWeeklyHours + effortDelta + planExtra).coerceIn(24, 68)

        // 2. Commute hours & annual transit cost from remote policy, vehicle ownership, & CountryCatalog mode
        val ownsCar = character.assets.any { it.type == AssetType.CAR && !it.isRentedOut }
        val rawCommuteHours = when (remotePolicy) {
            RemotePolicy.REMOTE -> 0
            RemotePolicy.HYBRID -> if (ownsCar) 3 else 4
            RemotePolicy.ON_SITE -> if (ownsCar) 5 else 8
        }
        val baseFareKenya = when (remotePolicy) {
            RemotePolicy.REMOTE -> 0
            RemotePolicy.HYBRID -> if (ownsCar) 34_000 else 22_000
            RemotePolicy.ON_SITE -> if (ownsCar) 62_000 else 38_000
        }
        val commuteCost = EconomyScaler.scaleAmount(baseFareKenya, character.countryCode)

        // Week-in-life donut breakdown adding cleanly to 168h
        val sleepHours = when {
            weeklyHours >= 56 -> 44
            weeklyHours >= 48 -> 49
            else -> 54
        }
        val familyHours = (168 - weeklyHours - rawCommuteHours - sleepHours).coerceAtLeast(16)
        val normalizedSleep = 168 - weeklyHours - rawCommuteHours - familyHours
        val donut = WeeklyTimeBreakdown(
            workHours = weeklyHours,
            commuteHours = rawCommuteHours,
            familyPersonalHours = familyHours,
            sleepRestHours = normalizedSleep
        )

        // 3. Job Satisfaction Drivers (separate from Performance!)
        val drivers = mutableListOf<SatisfactionDriver>()

        val band = CompensationEngine.computeSalaryBand(job, character, catalog)
        val payRatio = job.baseSalary.toFloat() / band.midSalary.coerceAtLeast(1).toFloat()
        val payDelta = when {
            payRatio >= 1.15f -> 14
            payRatio >= 0.95f -> 6
            payRatio <= 0.80f -> -16
            else -> -6
        }
        drivers.add(
            SatisfactionDriver(
                id = "pay_fairness",
                label = if (payDelta >= 0) "Fair Market Pay" else "Underpaid vs Market",
                delta = payDelta,
                explanation = if (payDelta >= 0) {
                    "Pay sits at ${(payRatio * 100).roundToInt()}% of band midpoint (+$payDelta)."
                } else {
                    "Pay trails similar roles (${(payRatio * 100).roundToInt()}% of midpoint, $payDelta)."
                }
            )
        )

        val safety = employer?.culture?.ethics ?: 55
        val cultureDelta = ((safety - 52) / 3).coerceIn(-14, 14)
        drivers.add(
            SatisfactionDriver(
                id = "culture",
                label = if (cultureDelta >= 0) "Supportive Team Culture" else "Tense Workplace Culture",
                delta = cultureDelta,
                explanation = if (cultureDelta >= 0) {
                    "Healthy ethics & team work-life cohesion (+$cultureDelta)."
                } else {
                    "Low cultural cohesion weighs on morale ($cultureDelta)."
                }
            )
        )

        val autonomyScore = (employer?.culture?.workLife ?: 50) + when (remotePolicy) {
            RemotePolicy.REMOTE -> 16
            RemotePolicy.HYBRID -> 8
            RemotePolicy.ON_SITE -> 0
        }
        val autonomyDelta = ((autonomyScore - 55) / 4).coerceIn(-10, 12)
        drivers.add(
            SatisfactionDriver(
                id = "autonomy",
                label = if (autonomyDelta >= 0) "Autonomy & Flexibility" else "Micromanaged Routine",
                delta = autonomyDelta,
                explanation = "${remotePolicy.name.lowercase().replace('_', '-')} policy with ${employer?.culture?.workLife ?: 50}% work-life score (${if (autonomyDelta >= 0) "+" else ""}$autonomyDelta)."
            )
        )

        val recognitionDelta = when {
            character.career.annualRaiseFreezeYears > 0 -> -10
            character.career.lastPerformanceReview?.rating?.name == "EXCEEDS" -> 9
            character.career.promotionsEarned > 0 && character.career.yearsAtCurrentJob == 0 -> 10
            else -> 2
        }
        drivers.add(
            SatisfactionDriver(
                id = "recognition",
                label = if (recognitionDelta >= 0) "Recognition & Growth" else "Pay Freeze / Stalled",
                delta = recognitionDelta,
                explanation = if (character.career.annualRaiseFreezeYears > 0) {
                    "Company raise freeze dulled reward recognition (-10)."
                } else {
                    "Reviews and role trajectory feel visible (+$recognitionDelta)."
                }
            )
        )

        val loadPenalty = -((weeklyHours + rawCommuteHours - 46).coerceAtLeast(0) * 0.85f).roundToInt()
        if (loadPenalty != 0) {
            drivers.add(
                SatisfactionDriver(
                    id = "workload",
                    label = "Overwork & Commute Load",
                    delta = loadPenalty,
                    explanation = "${weeklyHours}h work + ${rawCommuteHours}h ${CountryCatalog.flavorFor(character.countryCode).commonTransportMode} commute ($loadPenalty)."
                )
            )
        }

        val sortedTop3 = drivers.sortedByDescending { kotlin.math.abs(it.delta) }.take(3)
        val satisfaction = (56 + drivers.sumOf { it.delta }).coerceIn(8, 100)

        // 4. Cross-System Effects (explicit, small, visible in UI)
        val effects = mutableListOf<WorkLifeEffectNote>()
        if (weeklyHours >= 52) {
            effects.add(
                WorkLifeEffectNote(
                    domain = "Family & Relationships",
                    deltaSummary = "-2 Bond",
                    explanation = "Long ${weeklyHours}h workweek trimmed quality evenings with spouse/children."
                )
            )
        }
        val titleLower = job.title.lowercase()
        val idLower = job.id.lowercase()
        val isPhysical = physicalKeywords.any { it in titleLower || it in idLower } ||
            JobModeEngine.resolveModeId(character, catalog = catalog) in setOf(JobModeId.TRADES, JobModeId.AGRICULTURE)
        val isNight = nightShiftKeywords.any { it in titleLower || it in idLower }

        if (isPhysical) {
            effects.add(
                WorkLifeEffectNote(
                    domain = "Physical Wear",
                    deltaSummary = if (character.career.workLifeState.leaveTakenThisYear) "0 Health" else "-1 Health",
                    explanation = "Hands-on physical duties carry minor joint & strain wear without recovery breaks."
                )
            )
        } else if (weeklyHours >= 46 && remotePolicy != RemotePolicy.ON_SITE) {
            effects.add(
                WorkLifeEffectNote(
                    domain = "Sedentary Posture",
                    deltaSummary = "-1 Health",
                    explanation = "Desk-bound remote schedules gently tax posture and stamina."
                )
            )
        }
        if (isNight || weeklyHours >= 55) {
            effects.add(
                WorkLifeEffectNote(
                    domain = "Sleep & Mood",
                    deltaSummary = "-2 Mood",
                    explanation = "Late rotas or heavy overtime trimmed deep sleep cycles."
                )
            )
        }
        if (rawCommuteHours >= 6) {
            effects.add(
                WorkLifeEffectNote(
                    domain = "Commute",
                    deltaSummary = "-${formatMoney(commuteCost, character.countryCode)}/yr",
                    explanation = "${rawCommuteHours}h/wk commuting by ${CountryCatalog.flavorFor(character.countryCode).commonTransportMode}."
                )
            )
        }

        val leavePool = (profile.annualLeaveDays + (employer?.benefits?.paidLeaveDays ?: 0)).coerceIn(10, 40)
        val quitRiskPct = when {
            satisfaction < 22 -> 42
            satisfaction < 35 -> 24
            satisfaction < 50 -> 10
            else -> 3
        }

        return satisfaction to character.career.workLifeState.copy(
            weeklyHoursWorked = weeklyHours,
            commuteHoursPerWeek = rawCommuteHours,
            annualCommuteCostScaled = commuteCost,
            leaveDaysRemaining = if (character.career.workLifeState.leaveTakenThisYear) {
                character.career.workLifeState.leaveDaysRemaining.coerceAtMost(leavePool)
            } else {
                leavePool
            },
            quitRiskPct = quitRiskPct,
            topSatisfactionDrivers = sortedTop3,
            activeCrossEffects = effects,
            weeklyBreakdown = donut
        )
    }

    /** Applies annual Work-Life satisfaction, commute cost, cross-system family/health effects, and burnout relief. */
    fun tickWorkLifeYear(
        character: Character,
        effort: WorkEffort = character.career.workEffortThisYear ?: WorkEffort.NORMAL,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        if (character.career.currentJob == null) return character
        val job = character.career.currentJob ?: return character
        val (satisfaction, wl) = evaluateWorkLifeSnapshot(character, effort, catalog)

        var familyUpdated = character.family
        var healthDelta = 0
        var happinessDelta = when {
            satisfaction >= 74 -> 2
            satisfaction < 30 -> -4
            else -> 0
        }
        var stressDelta = if (satisfaction >= 72) -4f else if (satisfaction < 32) 4f else 0f

        wl.activeCrossEffects.forEach { eff ->
            when (eff.domain) {
                "Family & Relationships" -> {
                    familyUpdated = familyUpdated.map { member ->
                        if (member.alive && (member.relation == RelationType.SPOUSE || member.relation == RelationType.CHILD)) {
                            member.copy(relationshipLevel = (member.relationshipLevel - 2).coerceAtLeast(5))
                        } else {
                            member
                        }
                    }
                }
                "Physical Wear", "Sedentary Posture" -> {
                    if ("-1 Health" in eff.deltaSummary) healthDelta -= 1
                }
                "Sleep & Mood" -> happinessDelta -= 2
            }
        }

        val lowStreak = if (satisfaction < 30) wl.lowSatisfactionStreakYears + 1 else 0
        val nextWl = wl.copy(
            lowSatisfactionStreakYears = lowStreak,
            leaveTakenThisYear = false
        )

        val transitSpend = if (character.career.currentEmployerId != null && !job.isMilitary && !character.career.isDeployed && wl.annualCommuteCostScaled > 0) {
            wl.annualCommuteCostScaled.coerceAtMost(character.stats.money / 10)
        } else 0

        var updated = character.copy(
            family = familyUpdated,
            career = character.career.copy(
                jobSatisfaction = satisfaction,
                workLifeState = nextWl,
                stress = (character.career.stress + stressDelta).coerceIn(0f, 100f)
            ),
            stats = character.stats.copy(
                money = (character.stats.money - transitSpend).coerceAtLeast(0),
                health = clampStat(character.stats.health + healthDelta),
                happiness = clampStat(character.stats.happiness + happinessDelta)
            )
        )

        if (wl.weeklyHoursWorked >= 52 && familyUpdated.any { it.alive && (it.relation == RelationType.SPOUSE || it.relation == RelationType.CHILD) }) {
            updated = updated.copy(
                eventLog = EventLogCap.prepend(
                    updated.eventLog,
                    "Overwork (${wl.weeklyHoursWorked}h/wk) strained family & parenting time (-2 bond)."
                )
            )
        }
        return updated
    }

    /** Player-triggered leave / parental / sick / sabbatical action restoring energy, health, & mood. */
    fun takeLeaveAction(
        character: Character,
        action: LeaveActionType
    ): Pair<Character, String> {
        val job = character.career.currentJob ?: return character to "Requires active employment."
        val wl = character.career.workLifeState
        if (wl.leaveTakenThisYear && action != LeaveActionType.UNPAID_SABBATICAL) {
            return character to "Already utilized formal leave block this year."
        }
        return when (action) {
            LeaveActionType.ANNUAL_LEAVE -> {
                if (wl.leaveDaysRemaining < 5) return character to "Not enough annual leave days remaining."
                val msg = "Took paid annual leave (+22 energy, -12 stress, +6 happiness)."
                val updated = character.copy(
                    career = character.career.copy(
                        energyLevel = (character.career.energyLevel + 22).coerceIn(0, 100),
                        stress = (character.career.stress - 12f).coerceIn(0f, 100f),
                        jobSatisfaction = (character.career.jobSatisfaction + 6).coerceIn(0, 100),
                        workLifeState = wl.copy(
                            leaveDaysRemaining = (wl.leaveDaysRemaining - 10).coerceAtLeast(0),
                            leaveTakenThisYear = true
                        )
                    ),
                    stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 6)),
                    eventLog = EventLogCap.prepend(character.eventLog, msg)
                )
                updated to msg
            }

            LeaveActionType.PARENTAL_LEAVE -> {
                val hasYoungChild = character.family.any { it.alive && it.relation == RelationType.CHILD && it.age <= 3 }
                if (!hasYoungChild) return character to "Parental leave applies when caring for children age 0-3."
                val boostedFamily = character.family.map {
                    if (it.alive && it.relation == RelationType.CHILD && it.age <= 3) {
                        it.copy(relationshipLevel = (it.relationshipLevel + 10).coerceAtMost(100))
                    } else it
                }
                val msg = "Took protected parental leave (+10 child bond, +20 energy, -14 stress)."
                val updated = character.copy(
                    family = boostedFamily,
                    career = character.career.copy(
                        energyLevel = (character.career.energyLevel + 20).coerceIn(0, 100),
                        stress = (character.career.stress - 14f).coerceIn(0f, 100f),
                        jobSatisfaction = (character.career.jobSatisfaction + 8).coerceIn(0, 100),
                        workLifeState = wl.copy(leaveTakenThisYear = true)
                    ),
                    stats = character.stats.copy(happiness = clampStat(character.stats.happiness + 7)),
                    eventLog = EventLogCap.prepend(character.eventLog, msg)
                )
                updated to msg
            }

            LeaveActionType.SICK_LEAVE -> {
                val msg = "Took medical recovery leave (+6 health, +18 energy, -8 stress)."
                val updated = character.copy(
                    career = character.career.copy(
                        energyLevel = (character.career.energyLevel + 18).coerceIn(0, 100),
                        stress = (character.career.stress - 8f).coerceIn(0f, 100f),
                        workLifeState = wl.copy(leaveTakenThisYear = true)
                    ),
                    stats = character.stats.copy(
                        health = clampStat(character.stats.health + 6),
                        happiness = clampStat(character.stats.happiness + 3)
                    ),
                    eventLog = EventLogCap.prepend(character.eventLog, msg)
                )
                updated to msg
            }

            LeaveActionType.UNPAID_SABBATICAL -> {
                if (character.career.yearsAtCurrentJob < 3 && wl.sabbaticalsTaken == 0) {
                    // allow at 3y+ or reset cleanly
                    if (character.career.yearsAtCurrentJob < 2) {
                        return character to "Unpaid sabbatical typically requires >= 2 years tenure."
                    }
                }
                val unpaidFee = (job.baseSalary * 0.25f).roundToInt().coerceAtMost(character.stats.money / 2)
                val msg = "Took an unpaid sabbatical recharge (+35 energy, -22 stress, +10 satisfaction)."
                val updated = character.copy(
                    career = character.career.copy(
                        energyLevel = 100,
                        stress = (character.career.stress - 22f).coerceIn(0f, 100f),
                        jobSatisfaction = (character.career.jobSatisfaction + 10).coerceIn(0, 100),
                        workLifeState = wl.copy(
                            sabbaticalsTaken = wl.sabbaticalsTaken + 1,
                            leaveTakenThisYear = true
                        )
                    ),
                    stats = character.stats.copy(
                        money = (character.stats.money - unpaidFee).coerceAtLeast(0),
                        health = clampStat(character.stats.health + 6),
                        happiness = clampStat(character.stats.happiness + 10)
                    ),
                    eventLog = EventLogCap.prepend(character.eventLog, msg)
                )
                updated to msg
            }
        }
    }
}
