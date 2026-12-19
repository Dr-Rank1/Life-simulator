package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.TransportModeState
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Transport & Logistics signature JobMode:
 * - Vehicle ownership (owner-operator vs fleet employee), fuel & maintenance costs tied to WorldEngine ENERGY_SHOCK
 * - Licence points (0..12) and safety record vs high-speed route urgency
 */
object TransportJobMode : JobMode {
    override val id: JobModeId = JobModeId.TRANSPORT
    override val displayTitle: String = "Dispatch & Fleet Desk"
    override val consequenceFlag: String = "jobmode_transport"
    override val maxActionsPerYear: Int = 3

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.transport ?: TransportModeState()
        val hasFuelSpike = character.worldState.recentHeadlines.any {
            it.category == WorldCategory.ENERGY_SHOCK
        }
        val fuelPressure = when {
            hasFuelSpike || character.economicState.climate == EconomicClimate.INFLATION_SURGE -> 68
            character.economicState.climate == EconomicClimate.RECESSION -> 46
            else -> 30
        }
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    transport = current.copy(
                        fuelCostPressurePct = fuelPressure,
                        routesCompletedThisYear = 0
                    )
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val tr = character.career.jobModeState.transport ?: TransportModeState()
        val ownership = if (tr.vehicleOwned) "Owner-Operator" else "Fleet Driver / Crew"
        return "$ownership · Licence ${tr.licencePoints}/12 pts · ${tr.lifetimeRoutesCompleted} runs"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val tr = character.career.jobModeState.transport ?: TransportModeState()
        return listOf(
            JobModeMeter("tr_safety", "Dispatch Safety Record", tr.safetyRecord),
            JobModeMeter("tr_vehicle", "Vehicle & Mechanical Health", tr.vehicleCondition),
            JobModeMeter("tr_licence", "Clean Licence Points", tr.licencePoints, max = 12),
            JobModeMeter("tr_fuel", "Fuel Cost Pressure", tr.fuelCostPressurePct, invertPolarity = true)
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val tr = character.career.jobModeState.transport ?: TransportModeState()
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val maintCost = EconomyScaler.scaleAmount(28_000, character.countryCode)
        val rigPurchase = EconomyScaler.scaleAmount(450_000, character.countryCode)

        return buildList {
            add(
                JobModeDeskAction(
                    id = "EXPRESS_FREIGHT_RUN",
                    label = "Run Urgent Long-Haul Corridor",
                    subtitle = "High route bonus, stresses rig & risks speed/fatigue point",
                    energyCost = 16,
                    timeHours = 14,
                    tag = "EXPRESS",
                    enabled = hasBudget && tr.licencePoints >= 2
                )
            )
            add(
                JobModeDeskAction(
                    id = "COMPLIANT_CORRIDOR_RUN",
                    label = "Execute Scheduled Safety Route",
                    subtitle = "Steady pay net of fuel, builds safety (+4) cleanly",
                    energyCost = 11,
                    timeHours = 10,
                    tag = "SCHEDULED",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "FLEET_MAINTENANCE",
                    label = "Full Garage Servicing & Tyres",
                    subtitle = "Cost ${formatMoney(maintCost, character.countryCode)} · +24 vehicle health",
                    energyCost = 8,
                    timeHours = 6,
                    tag = "GARAGE",
                    enabled = hasBudget && character.stats.money >= maintCost
                )
            )
            add(
                JobModeDeskAction(
                    id = "DEFENSIVE_REFRESHER",
                    label = "Defensive Driving & Compliance Cert",
                    subtitle = "Restores +2 licence points & +6 safety score",
                    energyCost = 10,
                    timeHours = 6,
                    tag = "SAFETY",
                    enabled = hasBudget
                )
            )
            if (!tr.vehicleOwned) {
                add(
                    JobModeDeskAction(
                        id = "BUY_OWNER_RIG",
                        label = "Acquire Own Commercial Vehicle",
                        subtitle = "Cost ${formatMoney(rigPurchase, character.countryCode)} · unlocks +65% owner-operator margin",
                        energyCost = 10,
                        timeHours = 8,
                        tag = "OWN RIG",
                        enabled = hasBudget && character.stats.money >= rigPurchase
                    )
                )
            }
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val tr = character.career.jobModeState.transport ?: TransportModeState()
        val fuelDrag = (1.0f - (tr.fuelCostPressurePct / 220f)).coerceIn(0.60f, 0.96f)
        val climateMult = if (character.economicState.climate == EconomicClimate.RECESSION) 0.78f else 1.0f
        val ownerMult = if (tr.vehicleOwned) 1.65f else 1.0f

        return when (actionId) {
            "EXPRESS_FREIGHT_RUN" -> {
                val basePayout = EconomyScaler.scaleAmount(68_000, character.countryCode)
                val netPay = (basePayout * fuelDrag * climateMult * ownerMult).roundToInt()
                val infraction = rng.nextFloat() < (if (tr.vehicleCondition < 55) 0.42f else 0.22f)
                val fine = if (infraction) EconomyScaler.scaleAmount(22_000, character.countryCode) else 0
                val nextTr = tr.copy(
                    vehicleCondition = (tr.vehicleCondition - 11).coerceIn(10, 100),
                    licencePoints = (tr.licencePoints - if (infraction) 2 else 0).coerceIn(0, 12),
                    safetyRecord = (tr.safetyRecord - if (infraction) 8 else -2).coerceIn(10, 100),
                    routesCompletedThisYear = tr.routesCompletedThisYear + 1,
                    lifetimeRoutesCompleted = tr.lifetimeRoutesCompleted + 1
                )
                val msg = if (infraction) {
                    "Completed express run (+${formatMoney(netPay, character.countryCode)}) minus ${formatMoney(fine, character.countryCode)} ticket (-2 pts)."
                } else {
                    "Delivered express load on schedule (+${formatMoney(netPay, character.countryCode)}, +5 perf)."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 5f).coerceIn(0f, 100f),
                            yearlyOvertimeEarned = character.career.yearlyOvertimeEarned + netPay,
                            jobModeState = character.career.jobModeState.copy(transport = nextTr)
                        ),
                        stats = character.stats.copy(money = (character.stats.money + netPay - fine).coerceAtLeast(0))
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            "COMPLIANT_CORRIDOR_RUN" -> {
                val netPay = (EconomyScaler.scaleAmount(40_000, character.countryCode) * fuelDrag * climateMult * ownerMult).roundToInt()
                val nextTr = tr.copy(
                    vehicleCondition = (tr.vehicleCondition - 5).coerceIn(10, 100),
                    safetyRecord = (tr.safetyRecord + 4).coerceIn(0, 100),
                    routesCompletedThisYear = tr.routesCompletedThisYear + 1,
                    lifetimeRoutesCompleted = tr.lifetimeRoutesCompleted + 1
                )
                val msg = "Finished safe scheduled dispatch (+${formatMoney(netPay, character.countryCode)}, +4 safety)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 3f).coerceIn(0f, 100f),
                            yearlyOvertimeEarned = character.career.yearlyOvertimeEarned + netPay,
                            jobModeState = character.career.jobModeState.copy(transport = nextTr)
                        ),
                        stats = character.stats.copy(money = character.stats.money + netPay)
                    ),
                    message = msg
                )
            }

            "FLEET_MAINTENANCE" -> {
                val maintCost = EconomyScaler.scaleAmount(28_000, character.countryCode)
                if (character.stats.money < maintCost) return JobModeOutcome(character, "Insufficient cash for servicing.")
                val nextTr = tr.copy(vehicleCondition = (tr.vehicleCondition + 24).coerceIn(0, 100))
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(transport = nextTr)),
                        stats = character.stats.copy(money = character.stats.money - maintCost)
                    ),
                    message = "Serviced vehicle brakes, fluids & alignment (${nextTr.vehicleCondition}% condition)."
                )
            }

            "DEFENSIVE_REFRESHER" -> {
                val nextTr = tr.copy(
                    licencePoints = (tr.licencePoints + 2).coerceAtMost(12),
                    safetyRecord = (tr.safetyRecord + 6).coerceIn(0, 100)
                )
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 2).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(transport = nextTr)
                        )
                    ),
                    message = "Completed road safety refresher (+2 licence points, +6 safety score)."
                )
            }

            else -> {
                val rigPurchase = EconomyScaler.scaleAmount(450_000, character.countryCode)
                if (character.stats.money < rigPurchase) return JobModeOutcome(character, "Insufficient capital for commercial rig.")
                val nextTr = tr.copy(vehicleOwned = true, vehicleCondition = 95)
                val msg = "Purchased commercial vehicle to operate as an Owner-Operator!"
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 5).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(transport = nextTr)
                        ),
                        stats = character.stats.copy(
                            money = character.stats.money - rigPurchase,
                            happiness = clampStat(character.stats.happiness + 6)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val tr = character.career.jobModeState.transport ?: return character
        val wear = if (tr.vehicleOwned) 8 else 5
        val perfAdj = when {
            tr.licencePoints <= 3 -> -8f
            tr.safetyRecord >= 85 -> 3f
            else -> 0f
        }
        return character.copy(
            career = character.career.copy(
                performance = (character.career.performance + perfAdj).coerceIn(0f, 100f),
                jobModeState = character.career.jobModeState.copy(
                    transport = tr.copy(vehicleCondition = (tr.vehicleCondition - wear).coerceIn(15, 100))
                )
            )
        )
    }
}
