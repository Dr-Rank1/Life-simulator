package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.TradesModeState
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Trades & Artisan Craft signature JobMode (builder, electrician, mechanic, plumber, chef, tailor, hairdresser):
 * - Client word-of-mouth reputation, tool & kit upkeep, seasonal demand cycles
 * - Apprentice mentorship + toggling between employed shop vs working on own independent account
 */
object TradesJobMode : JobMode {
    override val id: JobModeId = JobModeId.TRADES
    override val displayTitle: String = "Workshop & Trade Desk"
    override val consequenceFlag: String = "jobmode_trades"
    override val maxActionsPerYear: Int = 3

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.trades
        val craftLabel = character.career.currentJob?.title ?: "Skilled Craft"
        val demand = when (character.economicState.climate) {
            EconomicClimate.BOOM -> rng.nextInt(78, 96)
            EconomicClimate.STEADY -> rng.nextInt(60, 82)
            EconomicClimate.INFLATION_SURGE -> rng.nextInt(52, 74)
            EconomicClimate.RECESSION -> rng.nextInt(32, 56)
        }
        val nextTrades = (current ?: TradesModeState(craftLabel = craftLabel)).copy(
            craftLabel = craftLabel,
            seasonalDemandPct = demand,
            jobsCompletedThisYear = 0
        )
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    trades = nextTrades
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val t = character.career.jobModeState.trades ?: TradesModeState()
        val modeTag = if (t.isIndependentOwner) "Own Account" else "Shop / Crew Employee"
        return "${t.craftLabel} · $modeTag · ${t.apprenticesTrained} apprentices trained"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val t = character.career.jobModeState.trades ?: TradesModeState()
        return listOf(
            JobModeMeter("trades_rep", "Client & Guild Reputation", t.clientReputation),
            JobModeMeter("trades_tools", "Tools & Equipment Health", t.toolCondition),
            JobModeMeter("trades_demand", "Seasonal Job Demand", t.seasonalDemandPct)
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val t = character.career.jobModeState.trades ?: TradesModeState()
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val upkeepCost = EconomyScaler.scaleAmount(24_000, character.countryCode)
        return buildList {
            add(
                JobModeDeskAction(
                    id = "CLIENT_COMMISSION",
                    label = if (t.isIndependentOwner) "Complete Direct Client Contract" else "Pick Up High-Skill Shop Order",
                    subtitle = "Fee scaled by seasonal demand & tool health · +Client Rep",
                    energyCost = 14,
                    timeHours = 12,
                    tag = "WORK",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "SERVICE_TOOLS",
                    label = "Maintain Tools & Calibrate Kit",
                    subtitle = "Cost ${formatMoney(upkeepCost, character.countryCode)} · +25 tool condition",
                    energyCost = 8,
                    timeHours = 5,
                    tag = "UPKEEP",
                    enabled = hasBudget && character.stats.money >= upkeepCost
                )
            )
            add(
                JobModeDeskAction(
                    id = "TRAIN_APPRENTICE",
                    label = "Train Workshop Apprentice",
                    subtitle = "+5 Reputation, +3 Karma & boosts apprentice tally",
                    energyCost = 10,
                    timeHours = 8,
                    tag = "MENTOR",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "TOGGLE_INDEPENDENT",
                    label = if (t.isIndependentOwner) "Take Stable Crew Position" else "Work on Your Own Account",
                    subtitle = if (t.isIndependentOwner) "Trades solo upside for steadier demand shield" else "Higher job payouts (+55%), higher demand sensitivity",
                    energyCost = 8,
                    timeHours = 4,
                    tag = "STATUS",
                    enabled = hasBudget && (t.isIndependentOwner || t.clientReputation >= 55)
                )
            )
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val t = character.career.jobModeState.trades ?: TradesModeState()
        return when (actionId) {
            "CLIENT_COMMISSION" -> {
                val craftSkill = character.career.competencies[CompetencyType.MANUAL_TRADE] ?: 45
                val mult = (t.seasonalDemandPct / 70f) * (if (t.toolCondition >= 50) 1f else 0.72f) * (if (t.isIndependentOwner) 1.55f else 1.0f)
                val baseFee = EconomyScaler.scaleAmount((38_000 + craftSkill * 450), character.countryCode)
                val fee = (baseFee * mult).roundToInt().coerceAtLeast(100)
                val nextTrades = t.copy(
                    clientReputation = (t.clientReputation + 5).coerceIn(0, 100),
                    toolCondition = (t.toolCondition - 8).coerceIn(10, 100),
                    jobsCompletedThisYear = t.jobsCompletedThisYear + 1
                )
                val msg = "Delivered craft job cleanly (+${formatMoney(fee, character.countryCode)}, +5 client rep)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 5f).coerceIn(0f, 100f),
                            reputation = (character.career.reputation + 3).coerceIn(0, 100),
                            yearlyOvertimeEarned = character.career.yearlyOvertimeEarned + fee,
                            jobModeState = character.career.jobModeState.copy(trades = nextTrades)
                        ),
                        stats = character.stats.copy(money = character.stats.money + fee)
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            "SERVICE_TOOLS" -> {
                val cost = EconomyScaler.scaleAmount(24_000, character.countryCode)
                if (character.stats.money < cost) return JobModeOutcome(character, "Cannot afford equipment maintenance.")
                val nextTrades = t.copy(toolCondition = (t.toolCondition + 25).coerceIn(0, 100))
                val msg = "Serviced tools & workshop gear (-${formatMoney(cost, character.countryCode)}, kit at ${nextTrades.toolCondition}%)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(trades = nextTrades)),
                        stats = character.stats.copy(money = character.stats.money - cost)
                    ),
                    message = msg
                )
            }

            "TRAIN_APPRENTICE" -> {
                val nextTrades = t.copy(
                    apprenticesTrained = t.apprenticesTrained + 1,
                    clientReputation = (t.clientReputation + 4).coerceIn(0, 100)
                )
                val msg = "Trained an apprentice in foundational craft standards (+4 rep, +3 karma)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 4).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(trades = nextTrades)
                        ),
                        stats = character.stats.copy(
                            karma = clampStat(character.stats.karma + 3),
                            happiness = clampStat(character.stats.happiness + 3)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            else -> {
                val nextIndependent = !t.isIndependentOwner
                val nextTrades = t.copy(isIndependentOwner = nextIndependent)
                val msg = if (nextIndependent) {
                    "Launched independent client book in ${t.craftLabel}."
                } else {
                    "Joined established shop crew for steady bookings."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(trades = nextTrades))
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val t = character.career.jobModeState.trades ?: return character
        val nextTools = (t.toolCondition - 9).coerceIn(15, 100)
        val demandHit = if (character.economicState.climate == EconomicClimate.RECESSION && t.isIndependentOwner) -4f else 2f
        return character.copy(
            career = character.career.copy(
                performance = (character.career.performance + demandHit).coerceIn(0f, 100f),
                jobModeState = character.career.jobModeState.copy(
                    trades = t.copy(toolCondition = nextTools)
                )
            )
        )
    }
}
