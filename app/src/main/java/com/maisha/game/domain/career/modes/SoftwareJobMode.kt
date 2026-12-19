package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.SoftwareIncident
import com.maisha.game.data.model.SoftwareModeState
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney

/**
 * Software signature JobMode:
 * - Sprint velocity (features vs tech debt), stack aging tied to WorldEngine eras & TECH_ERA waves
 * - On-call incidents, open-source/side-project reputation, downturn layoff exposure
 */
object SoftwareJobMode : JobMode {
    override val id: JobModeId = JobModeId.SOFTWARE
    override val displayTitle: String = "Engineering Sprint Desk"
    override val consequenceFlag: String = "jobmode_software"
    override val maxActionsPerYear: Int = 3

    private val incidentTitles = listOf(
        "Database Lock Storm in Production",
        "Zero-Day Dependency Vulnerability",
        "Payment Webhook Latency Spike",
        "Memory Leak on Checkout Workers",
        "Regional CDN Failover Glitch"
    )

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.software
        val stackName = when {
            character.worldState.eraPreset == WorldEraPreset.NEAR_FUTURE -> "Edge AI / Quantum SDK"
            character.career.branchId?.contains("mobile") == true -> "Kotlin / Compose Multiplatform"
            character.career.branchId?.contains("data") == true -> "Python / Distributed ML"
            character.career.branchId?.contains("security") == true -> "Zero-Trust / Rust SecOps"
            else -> "Cloud Native / Kotlin"
        }
        val incCount = rng.nextInt(1, 3)
        val incidents = incidentTitles.shuffled(rng.asKotlinRandom()).take(incCount).mapIndexed { idx, title ->
            SoftwareIncident(
                id = "sw_inc_${character.age}_$idx",
                title = title,
                severity = if (idx == 0) "SEV-1" else "SEV-2"
            )
        }
        val climateRisk = when (character.economicState.climate) {
            EconomicClimate.RECESSION -> 26
            EconomicClimate.INFLATION_SURGE -> 14
            EconomicClimate.BOOM -> 4
            EconomicClimate.STEADY -> 10
        }
        val base = current ?: SoftwareModeState(primaryStack = stackName)
        val nextSw = base.copy(
            primaryStack = stackName,
            featuresShippedThisYear = 0,
            activeIncidents = incidents,
            layoffExposure = (climateRisk + (base.technicalDebt / 4) - (base.stackCurrency / 5)).coerceIn(2, 65)
        )
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    software = nextSw
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val sw = character.career.jobModeState.software ?: SoftwareModeState()
        return "${sw.primaryStack} · Currency ${sw.stackCurrency}% · OSS Rep ${sw.openSourceReputation}"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val sw = character.career.jobModeState.software ?: SoftwareModeState()
        return listOf(
            JobModeMeter("sw_stack", "Stack Currency", sw.stackCurrency),
            JobModeMeter("sw_debt", "Technical Debt", sw.technicalDebt, invertPolarity = true),
            JobModeMeter("sw_oss", "Open Source & Side Projects", sw.openSourceReputation),
            JobModeMeter("sw_layoff", "Layoff Exposure", sw.layoffExposure, invertPolarity = true)
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val sw = character.career.jobModeState.software ?: SoftwareModeState()
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val openIncident = sw.activeIncidents.firstOrNull { !it.resolved }

        return buildList {
            if (openIncident != null) {
                add(
                    JobModeDeskAction(
                        id = "RESOLVE_INCIDENT:${openIncident.id}",
                        label = "Triage On-Call: ${openIncident.title}",
                        subtitle = "${openIncident.severity} · restores reliability & performance (+5)",
                        energyCost = 14,
                        timeHours = 8,
                        tag = openIncident.severity,
                        enabled = hasBudget
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "SHIP_FEATURE",
                    label = "Ship Flagship Product Sprint",
                    subtitle = "Boosts delivery (+6 perf), adds +10 technical debt",
                    energyCost = 13,
                    timeHours = 12,
                    tag = "SPRINT",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "REFACTOR_DEBT",
                    label = "Pay Down Technical Debt",
                    subtitle = "Cuts debt (-16) & trims layoff exposure (-6%)",
                    energyCost = 10,
                    timeHours = 8,
                    tag = "QUALITY",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "MODERNIZE_STACK",
                    label = "Adopt New Era Architecture",
                    subtitle = "+20 stack currency & +3 Technical competence",
                    energyCost = 12,
                    timeHours = 10,
                    tag = "STACK",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "SHIP_OPEN_SOURCE",
                    label = "Release Open-Source Tooling / Side App",
                    subtitle = "+14 OSS reputation & potential micro-SaaS income",
                    energyCost = 14,
                    timeHours = 10,
                    tag = "OSS",
                    enabled = hasBudget
                )
            )
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val sw = character.career.jobModeState.software ?: SoftwareModeState()
        return when {
            actionId.startsWith("RESOLVE_INCIDENT:") -> {
                val targetId = actionId.removePrefix("RESOLVE_INCIDENT:")
                val target = sw.activeIncidents.firstOrNull { it.id == targetId && !it.resolved }
                    ?: return JobModeOutcome(character, "Incident already closed.")
                val nextInc = sw.activeIncidents.map {
                    if (it.id == target.id) it.copy(resolved = true) else it
                }
                val nextSw = sw.copy(
                    activeIncidents = nextInc,
                    onCallIncidentsResolved = sw.onCallIncidentsResolved + 1,
                    layoffExposure = (sw.layoffExposure - 3).coerceIn(2, 65)
                )
                val msg = "Resolved ${target.title} cleanly (+5 performance)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 5f).coerceIn(0f, 100f),
                            stress = (character.career.stress + 4f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(software = nextSw)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "SHIP_FEATURE" -> {
                val nextSw = sw.copy(
                    featuresShippedThisYear = sw.featuresShippedThisYear + 2,
                    technicalDebt = (sw.technicalDebt + 10).coerceIn(0, 100)
                )
                val msg = "Shipped milestone release (+6 performance, +10 technical debt)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 6f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(software = nextSw)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "REFACTOR_DEBT" -> {
                val nextSw = sw.copy(
                    technicalDebt = (sw.technicalDebt - 16).coerceIn(0, 100),
                    layoffExposure = (sw.layoffExposure - 6).coerceIn(2, 65)
                )
                val msg = "Refactored core services (-16 technical debt, -6% layoff exposure)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 2f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(software = nextSw)
                        )
                    ),
                    message = msg
                )
            }

            actionId == "MODERNIZE_STACK" -> {
                val comps = character.career.competencies.toMutableMap()
                comps[CompetencyType.TECHNICAL] = ((comps[CompetencyType.TECHNICAL] ?: 40) + 3).coerceAtMost(100)
                val nextSw = sw.copy(
                    stackCurrency = (sw.stackCurrency + 20).coerceIn(0, 100),
                    layoffExposure = (sw.layoffExposure - 5).coerceIn(2, 65)
                )
                val msg = "Mastered modern architecture patterns (+20% stack currency, +3 Technical)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            competencies = comps,
                            jobModeState = character.career.jobModeState.copy(software = nextSw)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            else -> {
                val sideIncome = if (rng.nextFloat() < 0.65f) EconomyScaler.scaleAmount(38_000, character.countryCode) else 0
                val nextSw = sw.copy(
                    openSourceReputation = (sw.openSourceReputation + 14).coerceIn(0, 100),
                    sideProjectsLaunched = sw.sideProjectsLaunched + 1
                )
                val msg = if (sideIncome > 0) {
                    "Launched open-source/side release earning ${formatMoney(sideIncome, character.countryCode)} (+14 OSS rep)."
                } else {
                    "Published open-source library (+14 OSS rep, +4 Career Reputation)."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 4).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(software = nextSw)
                        ),
                        stats = character.stats.copy(
                            money = character.stats.money + sideIncome,
                            happiness = clampStat(character.stats.happiness + 4)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val sw = character.career.jobModeState.software ?: return character
        val hasTechShift = character.worldState.recentHeadlines.any { it.category == WorldCategory.TECH_ERA }
        val eraDecay = when {
            character.worldState.eraPreset == WorldEraPreset.NEAR_FUTURE -> 9
            hasTechShift -> 8
            else -> 5
        }
        val unresolvedIncidents = sw.activeIncidents.count { !it.resolved }
        val nextCurrency = (sw.stackCurrency - eraDecay).coerceIn(10, 100)
        val nextDebt = (sw.technicalDebt + unresolvedIncidents * 4).coerceIn(0, 100)
        val downtimeLayoffShock = character.economicState.climate == EconomicClimate.RECESSION &&
            sw.layoffExposure >= 45 &&
            rng.nextFloat() < 0.20f

        var working = character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    software = sw.copy(
                        stackCurrency = nextCurrency,
                        technicalDebt = nextDebt
                    )
                ),
                performance = (character.career.performance - unresolvedIncidents * 3f).coerceIn(0f, 100f)
            )
        )
        if (downtimeLayoffShock) {
            working = working.copy(
                career = working.career.copy(
                    annualRaiseFreezeYears = maxOf(working.career.annualRaiseFreezeYears, 1)
                ),
                eventLog = EventLogCap.prepend(
                    working.eventLog,
                    "Tech sector downturn froze raises while ${working.career.companyName ?: "your org"} trimmed headcount."
                )
            )
        }
        return working
    }
}
