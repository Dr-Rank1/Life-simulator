package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.LegalCase
import com.maisha.game.data.model.LegalModeState
import com.maisha.game.data.model.LegalPracticeTrack
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney

/**
 * Legal signature JobMode:
 * - Supports Litigation, Corporate, Prosecutor, and Judge tracks
 * - Prep effort raises trial win odds; balances billable hours vs pro bono karma & bar standing
 * - Ethics rulings and partner-track points
 */
object LegalJobMode : JobMode {
    override val id: JobModeId = JobModeId.LEGAL
    override val displayTitle: String = "Chambers & Caseload Desk"
    override val consequenceFlag: String = "jobmode_legal"
    override val maxActionsPerYear: Int = 3

    private data class LegalMatterTemplate(
        val title: String,
        val area: String,
        val complexity: Int,
        val proBono: Boolean = false
    )

    private val mattersByTrack = mapOf(
        LegalPracticeTrack.LITIGATION to listOf(
            LegalMatterTemplate("Commercial Breach Dispute", "Civil Trial", 58),
            LegalMatterTemplate("Wrongful Dismissal Defense", "Employment", 46),
            LegalMatterTemplate("Community Housing Injunction", "Public Interest", 50, proBono = true),
            LegalMatterTemplate("High-Stakes Appellate Motion", "Appellate", 66)
        ),
        LegalPracticeTrack.CORPORATE to listOf(
            LegalMatterTemplate("Cross-Border Merger Closing", "M&A", 64),
            LegalMatterTemplate("IP Licensing Restructuring", "Tech Counsel", 48),
            LegalMatterTemplate("SME Microfinance Charter", "Advisory", 40, proBono = true),
            LegalMatterTemplate("Syndicated Credit Facility", "Capital Markets", 62)
        ),
        LegalPracticeTrack.PROSECUTOR to listOf(
            LegalMatterTemplate("Municipal Fraud Indictment", "Economic Crime", 62),
            LegalMatterTemplate("Environmental Dumping Case", "Public Safety", 52),
            LegalMatterTemplate("Evidentiary Suppression Hearing", "Procedural", 55),
            LegalMatterTemplate("Consumer Scams Prosecution", "Consumer Fraud", 48)
        ),
        LegalPracticeTrack.JUDGE to listOf(
            LegalMatterTemplate("Constitutional Petition Ruling", "Bench Trial", 66),
            LegalMatterTemplate("High Court Commercial Docket", "Chambers", 56),
            LegalMatterTemplate("Sentencing Proportionality Review", "Appeals", 52),
            LegalMatterTemplate("Legal Aid Mediation Order", "Access to Justice", 44, proBono = true)
        )
    )

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val track = resolveTrack(character)
        val current = character.career.jobModeState.legal ?: LegalModeState(track = track)
        val pool = mattersByTrack.getValue(track).shuffled(rng.asKotlinRandom()).take(rng.nextInt(3, 5))
        val caseload = pool.mapIndexed { idx, tpl ->
            LegalCase(
                id = "legal_${character.age}_$idx",
                title = tpl.title,
                area = tpl.area,
                complexity = tpl.complexity,
                prepLevel = 32 + ((character.career.competencies[CompetencyType.ANALYTICAL] ?: 35) / 5),
                isProBono = tpl.proBono
            )
        }
        val nextLegal = current.copy(
            track = track,
            billableHoursThisYear = 0,
            proBonoCasesThisYear = 0,
            annualCaseload = caseload
        )
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    legal = nextLegal
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val legal = character.career.jobModeState.legal ?: LegalModeState(track = resolveTrack(character))
        val label = when (legal.track) {
            LegalPracticeTrack.LITIGATION -> "Litigation Track · ${legal.partnerPoints} partner pts"
            LegalPracticeTrack.CORPORATE -> "Corporate Counsel · ${legal.partnerPoints} partner pts"
            LegalPracticeTrack.PROSECUTOR -> "Public Prosecutor · ${legal.casesWon} convictions"
            LegalPracticeTrack.JUDGE -> "Judicial Bench · ${legal.casesWon} rulings upheld"
        }
        return "$label · Bar Standing ${legal.barStanding}%"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val legal = character.career.jobModeState.legal ?: LegalModeState()
        val thirdMetric = when (legal.track) {
            LegalPracticeTrack.JUDGE, LegalPracticeTrack.PROSECUTOR -> JobModeMeter("legal_rep", "Judicial/Public Standing", character.career.reputation)
            else -> JobModeMeter("legal_partner", "Partner Track Points", legal.partnerPoints)
        }
        return listOf(
            JobModeMeter("legal_bar", "Bar & Ethics Standing", legal.barStanding),
            JobModeMeter("legal_billables", "Billable Load", (legal.billableHoursThisYear / 22).coerceIn(0, 100), subtitle = "${legal.billableHoursThisYear}h"),
            thirdMetric
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val legal = character.career.jobModeState.legal ?: LegalModeState()
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear
        val openCase = legal.annualCaseload.firstOrNull { !it.resolved }

        return buildList {
            if (openCase != null) {
                add(
                    JobModeDeskAction(
                        id = "PREP_CASE:${openCase.id}",
                        label = "Research & Brief: ${openCase.title}",
                        subtitle = "Prep ${openCase.prepLevel}% -> boosts win odds (+28% prep)",
                        energyCost = 10,
                        timeHours = 8,
                        tag = "PREP",
                        enabled = hasBudget
                    )
                )
                add(
                    JobModeDeskAction(
                        id = "ARGUE_CASE:${openCase.id}",
                        label = if (legal.track == LegalPracticeTrack.JUDGE) "Issue Verdict: ${openCase.title}" else "Try in Court: ${openCase.title}",
                        subtitle = "${openCase.area}${if (openCase.isProBono) " (Pro Bono)" else ""}",
                        energyCost = 15,
                        timeHours = 10,
                        tag = if (openCase.isProBono) "PRO BONO" else "TRIAL",
                        enabled = hasBudget
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "ETHICS_UPHOLD",
                    label = "Decline Conflicted Brief (Ethics)",
                    subtitle = "Protects Bar Standing (+6) and Karma (+4)",
                    energyCost = 8,
                    timeHours = 4,
                    tag = "ETHICS",
                    enabled = hasBudget
                )
            )
            add(
                JobModeDeskAction(
                    id = "ETHICS_BILLABLE_PUSH",
                    label = "Aggressive Retainer Billing Push",
                    subtitle = "+550 billable hrs & fee bonus, -4 Bar Standing",
                    energyCost = 16,
                    timeHours = 14,
                    tag = "FEES",
                    enabled = hasBudget
                )
            )
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val legal = character.career.jobModeState.legal ?: LegalModeState(track = resolveTrack(character))
        return when {
            actionId.startsWith("PREP_CASE:") -> {
                val idTarget = actionId.removePrefix("PREP_CASE:")
                val target = legal.annualCaseload.firstOrNull { it.id == idTarget && !it.resolved }
                    ?: return JobModeOutcome(character, "Case file closed.")
                val nextCaseload = legal.annualCaseload.map {
                    if (it.id == target.id) it.copy(prepLevel = (it.prepLevel + 28).coerceAtMost(100)) else it
                }
                val nextLegal = legal.copy(
                    annualCaseload = nextCaseload,
                    billableHoursThisYear = legal.billableHoursThisYear + 320
                )
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(jobModeState = character.career.jobModeState.copy(legal = nextLegal))
                    ),
                    message = "Prepared brief for ${target.title} (+28% win readiness)."
                )
            }

            actionId.startsWith("ARGUE_CASE:") -> {
                val idTarget = actionId.removePrefix("ARGUE_CASE:")
                val target = legal.annualCaseload.firstOrNull { it.id == idTarget && !it.resolved }
                    ?: return JobModeOutcome(character, "Matter already concluded.")
                val comm = character.career.competencies[CompetencyType.COMMUNICATION] ?: 40
                val neg = character.career.competencies[CompetencyType.NEGOTIATION] ?: 40
                val odds = ((target.prepLevel * 0.65f + (comm + neg) * 0.25f - target.complexity * 0.35f) / 100f)
                    .coerceIn(0.30f, 0.94f)
                val won = rng.nextFloat() < odds
                val nextCaseload = legal.annualCaseload.map {
                    if (it.id == target.id) it.copy(resolved = true, won = won) else it
                }
                val bonusFee = if (won && !target.isProBono && legal.track != LegalPracticeTrack.JUDGE) {
                    EconomyScaler.scaleAmount(65_000, character.countryCode)
                } else {
                    0
                }
                val nextLegal = legal.copy(
                    annualCaseload = nextCaseload,
                    billableHoursThisYear = legal.billableHoursThisYear + if (target.isProBono) 180 else 480,
                    proBonoCasesThisYear = legal.proBonoCasesThisYear + if (target.isProBono) 1 else 0,
                    partnerPoints = (legal.partnerPoints + if (won) 12 else 3).coerceIn(0, 100),
                    casesWon = legal.casesWon + if (won) 1 else 0,
                    casesLost = legal.casesLost + if (!won) 1 else 0
                )
                val msg = if (won) {
                    "Prevailed on ${target.title}!${if (bonusFee > 0) " (+${formatMoney(bonusFee, character.countryCode)})" else ""}"
                } else {
                    "Adverse outcome in ${target.title}; reviewed record for appeal."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + if (won) 7f else -4f).coerceIn(0f, 100f),
                            reputation = (character.career.reputation + if (won) 4 else -2 + if (target.isProBono) 3 else 0).coerceIn(0, 100),
                            yearlyCommissionEarned = character.career.yearlyCommissionEarned + bonusFee,
                            jobModeState = character.career.jobModeState.copy(legal = nextLegal)
                        ),
                        stats = character.stats.copy(
                            money = character.stats.money + bonusFee,
                            karma = clampStat(character.stats.karma + if (target.isProBono) 6 else 0),
                            happiness = clampStat(character.stats.happiness + if (won) 4 else -3)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "ETHICS_UPHOLD" -> {
                val nextLegal = legal.copy(
                    barStanding = (legal.barStanding + 6).coerceIn(0, 100),
                    ethicsRulingsResolved = legal.ethicsRulingsResolved + 1
                )
                val msg = "Upheld strict legal ethics by declining a conflicted retainer (+6 Bar Standing, +4 Karma)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 4).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(legal = nextLegal)
                        ),
                        stats = character.stats.copy(karma = clampStat(character.stats.karma + 4))
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            else -> {
                val pushFee = EconomyScaler.scaleAmount(85_000, character.countryCode)
                val nextLegal = legal.copy(
                    billableHoursThisYear = legal.billableHoursThisYear + 550,
                    partnerPoints = (legal.partnerPoints + 9).coerceIn(0, 100),
                    barStanding = (legal.barStanding - 4).coerceIn(0, 100),
                    ethicsRulingsResolved = legal.ethicsRulingsResolved + 1
                )
                val msg = "Closed heavy billable retainer sprint (+${formatMoney(pushFee, character.countryCode)}, -4 Bar Standing)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            stress = (character.career.stress + 7f).coerceIn(0f, 100f),
                            yearlyOvertimeEarned = character.career.yearlyOvertimeEarned + pushFee,
                            jobModeState = character.career.jobModeState.copy(legal = nextLegal)
                        ),
                        stats = character.stats.copy(money = character.stats.money + pushFee)
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val legal = character.career.jobModeState.legal ?: return character
        val unresolvedCount = legal.annualCaseload.count { !it.resolved }
        val barDelta = if (unresolvedCount >= 2) -3 else 1
        val perfBonus = if (legal.billableHoursThisYear >= 1200) 4f else 0f
        return character.copy(
            career = character.career.copy(
                performance = (character.career.performance + perfBonus).coerceIn(0f, 100f),
                jobModeState = character.career.jobModeState.copy(
                    legal = legal.copy(barStanding = (legal.barStanding + barDelta).coerceIn(20, 100))
                )
            )
        )
    }

    private fun resolveTrack(character: Character): LegalPracticeTrack {
        val branch = character.career.branchId?.lowercase().orEmpty()
        val title = character.career.currentJob?.title?.lowercase().orEmpty()
        return when {
            branch.contains("judge") || title.contains("judge") || title.contains("magistrate") -> LegalPracticeTrack.JUDGE
            branch.contains("prosecutor") || title.contains("prosecutor") -> LegalPracticeTrack.PROSECUTOR
            branch.contains("corporate") || title.contains("counsel") -> LegalPracticeTrack.CORPORATE
            else -> LegalPracticeTrack.LITIGATION
        }
    }
}
