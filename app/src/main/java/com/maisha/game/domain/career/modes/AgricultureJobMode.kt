package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.AgriProduct
import com.maisha.game.data.model.AgricultureModeState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Agriculture & Food Production signature JobMode:
 * - Crop / product cycle, weather risk linked to WorldEngine CLIMATE_WEATHER headlines & EconomicState
 * - Co-op membership price floor, irrigation resilience, value-added processing & export
 */
object AgricultureJobMode : JobMode {
    override val id: JobModeId = JobModeId.AGRICULTURE
    override val displayTitle: String = "Harvest & Co-op Desk"
    override val consequenceFlag: String = "jobmode_agriculture"
    override val maxActionsPerYear: Int = 3

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.agriculture
        val hasWeatherShock = character.worldState.recentHeadlines.any {
            it.category == WorldCategory.CLIMATE_WEATHER
        }
        val weatherBase = if (hasWeatherShock) rng.nextInt(38, 66) else rng.nextInt(14, 34)
        val base = current ?: AgricultureModeState(
            activeProduct = if (character.career.pathId == "agri_maritime_fisheries") {
                AgriProduct.DAIRY_FISHERIES
            } else {
                AgriProduct.STAPLE_GRAIN
            }
        )
        val effectiveWeather = (weatherBase - (base.irrigationResilience / 4)).coerceIn(6, 75)
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    agriculture = base.copy(
                        weatherRiskPct = effectiveWeather,
                        plantedThisYear = false
                    )
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val ag = character.career.jobModeState.agriculture ?: AgricultureModeState()
        val orgLabel = if (ag.cooperativeMember) "Co-op Member" else "Contract Grower"
        return "${ag.activeProduct.label} · $orgLabel · Weather risk ${ag.weatherRiskPct}%"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val ag = character.career.jobModeState.agriculture ?: AgricultureModeState()
        return listOf(
            JobModeMeter("ag_soil", "Soil & Stock Vitality", ag.soilHealth),
            JobModeMeter("ag_irrig", "Climate & Irrigation Shield", ag.irrigationResilience),
            JobModeMeter("ag_weather", "Seasonal Weather Risk", ag.weatherRiskPct, invertPolarity = true)
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val ag = character.career.jobModeState.agriculture ?: AgricultureModeState()
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val inputInflation = when (character.economicState.climate) {
            EconomicClimate.INFLATION_SURGE -> 1.30f
            EconomicClimate.RECESSION -> 0.85f
            else -> character.worldState.modifiers.inflationIndex
        }
        val inputCost = EconomyScaler.scaleAmount((ag.activeProduct.inputCostKenya * inputInflation).roundToInt(), character.countryCode)
        val nextProduct = AgriProduct.entries[(AgriProduct.entries.indexOf(ag.activeProduct) + 1) % AgriProduct.entries.size]

        return buildList {
            if (!ag.plantedThisYear) {
                add(
                    JobModeDeskAction(
                        id = "INVEST_SEASON_INPUTS",
                        label = "Fund Season Inputs (${ag.activeProduct.label})",
                        subtitle = "Cost ${formatMoney(inputCost, character.countryCode)} · locks full harvest cycle",
                        energyCost = 14,
                        timeHours = 12,
                        tag = "SEASON",
                        enabled = hasBudget && character.stats.money >= inputCost
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "ROTATE_CROP:${nextProduct.name}",
                    label = "Shift to ${nextProduct.label}",
                    subtitle = "Diversifies price upside and boosts soil balance (+8)",
                    energyCost = 10,
                    timeHours = 6,
                    tag = "CROP MIX",
                    enabled = hasBudget
                )
            )
            if (!ag.cooperativeMember) {
                add(
                    JobModeDeskAction(
                        id = "JOIN_COOP",
                        label = "Join Agricultural Marketing Co-op",
                        subtitle = "Stabilizes market floor during downturns & pools export scale",
                        energyCost = 10,
                        timeHours = 6,
                        tag = "CO-OP",
                        enabled = hasBudget
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "IRRIGATION_UPGRADE",
                    label = "Build Water Harvesting & Soil Terrace",
                    subtitle = "+18 climate shield · trims weather harvest loss risk",
                    energyCost = 12,
                    timeHours = 10,
                    tag = "RESILIENCE",
                    enabled = hasBudget
                )
            )
            if ((character.career.currentJob?.level ?: 1) >= 4 && !ag.exportProcessingEnabled) {
                add(
                    JobModeDeskAction(
                        id = "UNLOCK_EXPORT_PROCESSING",
                        label = "Launch Value-Add Packaging & Export",
                        subtitle = "+35% annual harvest margin via regional grading contracts",
                        energyCost = 14,
                        timeHours = 10,
                        tag = "EXPORT",
                        enabled = hasBudget
                    )
                )
            }
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val ag = character.career.jobModeState.agriculture ?: AgricultureModeState()
        return when {
            actionId == "INVEST_SEASON_INPUTS" -> {
                val mult = if (character.economicState.climate == EconomicClimate.INFLATION_SURGE) 1.30f else 1.0f
                val inputCost = EconomyScaler.scaleAmount((ag.activeProduct.inputCostKenya * mult).roundToInt(), character.countryCode)
                if (character.stats.money < inputCost) return JobModeOutcome(character, "Insufficient capital for seasonal inputs.")
                val nextAg = ag.copy(plantedThisYear = true, soilHealth = (ag.soilHealth + 4).coerceAtMost(100))
                val msg = "Funded certified inputs for ${ag.activeProduct.label} (-${formatMoney(inputCost, character.countryCode)})."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(agriculture = nextAg)),
                        stats = character.stats.copy(money = character.stats.money - inputCost)
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId.startsWith("ROTATE_CROP:") -> {
                val target = AgriProduct.valueOf(actionId.removePrefix("ROTATE_CROP:"))
                val nextAg = ag.copy(activeProduct = target, soilHealth = (ag.soilHealth + 8).coerceAtMost(100))
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(agriculture = nextAg))
                    ),
                    message = "Transitioned production focus to ${target.label} (+8 soil vitality)."
                )
            }

            actionId == "JOIN_COOP" -> {
                val nextAg = ag.copy(cooperativeMember = true)
                val msg = "Joined producers' cooperative for collective pricing and input bulk buying."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 4).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(agriculture = nextAg)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "IRRIGATION_UPGRADE" -> {
                val nextIrrig = (ag.irrigationResilience + 18).coerceAtMost(100)
                val nextAg = ag.copy(
                    irrigationResilience = nextIrrig,
                    weatherRiskPct = (ag.weatherRiskPct - 6).coerceIn(5, 75)
                )
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(agriculture = nextAg))
                    ),
                    message = "Upgraded water storage & drip resilience (+18 irrigation shield)."
                )
            }

            else -> {
                val nextAg = ag.copy(exportProcessingEnabled = true)
                val msg = "Certified value-added processing line for export contracts!"
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 6).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(agriculture = nextAg)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val ag = character.career.jobModeState.agriculture ?: return character
        val weatherHit = rng.nextFloat() < (ag.weatherRiskPct / 100f)
        val yieldMult = when {
            weatherHit && ag.cooperativeMember -> 0.78f
            weatherHit -> 0.52f
            character.economicState.climate == EconomicClimate.RECESSION && !ag.cooperativeMember -> 0.74f
            character.economicState.climate == EconomicClimate.BOOM -> 1.24f
            else -> 1.0f
        }
        val exportMult = if (ag.exportProcessingEnabled) 1.35f else 1.0f
        val plantedBonus = if (ag.plantedThisYear) 1.0f else 0.35f
        val revenue = EconomyScaler.scaleAmount(
            (ag.activeProduct.baseYieldValueKenya * yieldMult * exportMult * plantedBonus).roundToInt(),
            character.countryCode
        )
        val logText = if (weatherHit) {
            "Unpredictable weather trimmed harvest margin; settled ${formatMoney(revenue, character.countryCode)}."
        } else {
            "Settled seasonal ${ag.activeProduct.label} harvest (+${formatMoney(revenue, character.countryCode)})."
        }
        return character.copy(
            career = character.career.copy(
                performance = (character.career.performance + if (weatherHit) -4f else 4f).coerceIn(0f, 100f),
                jobModeState = character.career.jobModeState.copy(
                    agriculture = ag.copy(
                        soilHealth = (ag.soilHealth - if (ag.plantedThisYear) 3 else 0).coerceIn(25, 100)
                    )
                )
            ),
            stats = character.stats.copy(money = character.stats.money + revenue),
            eventLog = EventLogCap.prepend(character.eventLog, logText)
        )
    }
}
