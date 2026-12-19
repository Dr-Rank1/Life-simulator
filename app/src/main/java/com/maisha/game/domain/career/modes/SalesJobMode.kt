package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.SalesLead
import com.maisha.game.data.model.SalesModeState
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Sales & Business Development signature JobMode:
 * - Pipeline leads, annual quota tracking, scaled commission payouts, key accounts
 * - Economic downturns cut buyer budgets & conversion odds while booming quarters boost deal size
 */
object SalesJobMode : JobMode {
    override val id: JobModeId = JobModeId.SALES
    override val displayTitle: String = "Revenue & Pipeline Desk"
    override val consequenceFlag: String = "jobmode_sales"
    override val maxActionsPerYear: Int = 3

    private val accountPrefixes = listOf(
        "Metro Logistics Group",
        "Acacia Retail Holdings",
        "Harborview Foods",
        "NorthStar Telecom",
        "Crescent Microfinance",
        "Horizon Manufacturing"
    )

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.sales
        val level = character.career.currentJob?.level ?: 1
        val climateDealMult = when (character.economicState.climate) {
            EconomicClimate.BOOM -> 1.25f
            EconomicClimate.STEADY -> 1.0f
            EconomicClimate.INFLATION_SURGE -> 0.92f
            EconomicClimate.RECESSION -> 0.68f
        }
        val climateProbShift = when (character.economicState.climate) {
            EconomicClimate.BOOM -> 12
            EconomicClimate.STEADY -> 0
            EconomicClimate.INFLATION_SURGE -> -6
            EconomicClimate.RECESSION -> -16
        }
        val quota = EconomyScaler.scaleAmount((320_000 + level * 140_000), character.countryCode)
        val leads = accountPrefixes.shuffled(rng.asKotlinRandom()).take(rng.nextInt(3, 5)).mapIndexed { idx, acct ->
            val rawDeal = (rng.nextInt(90, 260) * 1_000 * climateDealMult).roundToInt()
            SalesLead(
                id = "lead_${character.age}_$idx",
                accountName = acct,
                potentialDealScaled = EconomyScaler.scaleAmount(rawDeal, character.countryCode),
                probabilityPct = (rng.nextInt(42, 72) + climateProbShift).coerceIn(18, 92),
                isKeyAccount = idx == 0
            )
        }
        val nextSales = (current ?: SalesModeState()).copy(
            annualQuotaScaled = quota,
            closedSalesScaled = 0,
            pipelineLeads = leads
        )
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    sales = nextSales
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val s = character.career.jobModeState.sales ?: SalesModeState()
        val attainment = if (s.annualQuotaScaled > 0) ((s.closedSalesScaled * 100f) / s.annualQuotaScaled).roundToInt() else 0
        return "Quota $attainment% · ${s.keyAccountsCount} key accounts · Trust ${s.clientTrust}%"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val s = character.career.jobModeState.sales ?: SalesModeState()
        val attainment = if (s.annualQuotaScaled > 0) ((s.closedSalesScaled * 100f) / s.annualQuotaScaled).roundToInt().coerceIn(0, 100) else 0
        return listOf(
            JobModeMeter("sales_quota", "Annual Quota Attainment", attainment, subtitle = "${formatMoney(s.closedSalesScaled, character.countryCode)} / ${formatMoney(s.annualQuotaScaled, character.countryCode)}"),
            JobModeMeter("sales_trust", "Client Relationship Trust", s.clientTrust),
            JobModeMeter("sales_key", "Key Account Book", (s.keyAccountsCount * 15).coerceIn(0, 100), subtitle = "${s.keyAccountsCount} accounts")
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val s = character.career.jobModeState.sales ?: SalesModeState()
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val openLead = s.pipelineLeads.firstOrNull { it.closedWon == null }
        return buildList {
            if (openLead != null) {
                add(
                    JobModeDeskAction(
                        id = "PITCH_LEAD:${openLead.id}",
                        label = "Pitch Closing Deal: ${openLead.accountName}",
                        subtitle = "${formatMoney(openLead.potentialDealScaled, character.countryCode)} · ~${openLead.probabilityPct}% close",
                        energyCost = 14,
                        timeHours = 10,
                        tag = if (openLead.isKeyAccount) "KEY ACCT" else "PIPELINE",
                        enabled = hasBudget
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "PROSPECT_OUTBOUND",
                    label = "Cold Prospect & Qualify New Leads",
                    subtitle = "Adds fresh enterprise prospect + boosts close readiness",
                    energyCost = 12,
                    timeHours = 8,
                    tag = "PROSPECT",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "KEY_ACCOUNT_ENTERTAINMENT",
                    label = "Client Hospitality & Account Review",
                    subtitle = "+12 Client Trust & warms open leads (+14% close odds)",
                    energyCost = 14,
                    timeHours = 8,
                    tag = "ETHICS",
                    enabled = hasBudget
                )
            )
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val s = character.career.jobModeState.sales ?: SalesModeState()
        return when {
            actionId.startsWith("PITCH_LEAD:") -> {
                val leadId = actionId.removePrefix("PITCH_LEAD:")
                val lead = s.pipelineLeads.firstOrNull { it.id == leadId && it.closedWon == null }
                    ?: return JobModeOutcome(character, "Lead already settled.")
                val salesSkill = character.career.competencies[CompetencyType.SALES] ?: 40
                val negSkill = character.career.competencies[CompetencyType.NEGOTIATION] ?: 40
                val odds = ((lead.probabilityPct + (salesSkill - 40) * 0.35f + (negSkill - 40) * 0.25f) / 100f)
                    .coerceIn(0.18f, 0.94f)
                val won = rng.nextFloat() < odds
                val commission = if (won) ((lead.potentialDealScaled * s.commissionRatePct) / 100f).roundToInt() else 0
                val nextLeads = s.pipelineLeads.map {
                    if (it.id == lead.id) it.copy(closedWon = won) else it
                }
                val nextSales = s.copy(
                    pipelineLeads = nextLeads,
                    closedSalesScaled = s.closedSalesScaled + if (won) lead.potentialDealScaled else 0,
                    keyAccountsCount = s.keyAccountsCount + if (won && lead.isKeyAccount) 1 else 0
                )
                val msg = if (won) {
                    "Closed ${lead.accountName} (+${formatMoney(commission, character.countryCode)} commission)!"
                } else {
                    "${lead.accountName} deferred budget this quarter."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + if (won) 7f else -2f).coerceIn(0f, 100f),
                            reputation = (character.career.reputation + if (won) 3 else -1).coerceIn(0, 100),
                            yearlyCommissionEarned = character.career.yearlyCommissionEarned + commission,
                            jobModeState = character.career.jobModeState.copy(sales = nextSales)
                        ),
                        stats = character.stats.copy(
                            money = character.stats.money + commission,
                            happiness = clampStat(character.stats.happiness + if (won) 5 else -2)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "PROSPECT_OUTBOUND" -> {
                val freshDeal = EconomyScaler.scaleAmount(rng.nextInt(120, 220) * 1_000, character.countryCode)
                val freshLead = SalesLead(
                    id = "lead_extra_${character.age}_${rng.nextInt(100, 999)}",
                    accountName = "Regional Partner #${s.pipelineLeads.size + 1}",
                    potentialDealScaled = freshDeal,
                    probabilityPct = if (character.economicState.climate == EconomicClimate.RECESSION) 40 else 58,
                    isKeyAccount = true
                )
                val nextSales = s.copy(pipelineLeads = s.pipelineLeads + freshLead)
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(sales = nextSales))
                    ),
                    message = "Qualified new enterprise prospect (${formatMoney(freshDeal, character.countryCode)} pipeline)."
                )
            }

            else -> {
                val boostedLeads = s.pipelineLeads.map {
                    if (it.closedWon == null) it.copy(probabilityPct = (it.probabilityPct + 14).coerceAtMost(95)) else it
                }
                val nextSales = s.copy(
                    clientTrust = (s.clientTrust + 12).coerceIn(0, 100),
                    pipelineLeads = boostedLeads
                )
                val msg = "Hosted transparent client executive briefing (+12 trust, +14% pipeline close odds)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 2).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(sales = nextSales)
                        )
                    ),
                    message = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val s = character.career.jobModeState.sales ?: return character
        val metQuota = s.closedSalesScaled >= s.annualQuotaScaled
        val perfShift = if (metQuota) 6f else if (character.economicState.climate == EconomicClimate.RECESSION) -2f else -5f
        return character.copy(
            career = character.career.copy(
                performance = (character.career.performance + perfShift).coerceIn(0f, 100f),
                reputation = (character.career.reputation + if (metQuota) 4 else -1).coerceIn(0, 100)
            )
        )
    }
}
