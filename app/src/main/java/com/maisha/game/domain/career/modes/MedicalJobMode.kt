package com.maisha.game.domain.career.modes

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.CareerLicense
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.MedicalCaseCard
import com.maisha.game.data.model.MedicalModeState
import com.maisha.game.data.model.MedicalStage
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Medical signature JobMode:
 * - Internship -> Residency -> Attending -> Private Practice progression
 * - 3 to 5 clinical case cards per year shaped by analytical/empathy/resilience competencies
 * - Malpractice risk, specialisation exams, on-call fatigue vs reputation
 */
object MedicalJobMode : JobMode {
    override val id: JobModeId = JobModeId.MEDICAL
    override val displayTitle: String = "Clinical Practice Desk"
    override val consequenceFlag: String = "jobmode_medical"
    override val maxActionsPerYear: Int = 3

    private data class CaseTemplate(
        val title: String,
        val acuity: String,
        val hint: String,
        val competency: CompetencyType,
        val complexity: Int
    )

    private val caseTemplates = listOf(
        CaseTemplate("Febrile Respiratory Triage", "Acute", "Distinguish viral pneumonia from atypical bacterial etiology", CompetencyType.ANALYTICAL, 46),
        CaseTemplate("Pediatric Electrolyte Crisis", "Urgent", "Balance fluid titration with family bedside reassurance", CompetencyType.CARE_EMPATHY, 54),
        CaseTemplate("Post-Op Cardiac Arrhythmia", "Critical", "Rapid ECG interpretation under ICU time pressure", CompetencyType.RESILIENCE, 68),
        CaseTemplate("Chronic Endocrine Workup", "Consult", "Unpack multi-symptom lab panels cleanly", CompetencyType.ANALYTICAL, 42),
        CaseTemplate("Trauma Bay Stabilization", "Critical", "Airway priority and surgical team coordination", CompetencyType.TECHNICAL, 72),
        CaseTemplate("Rural Outreach Diagnostic Clinic", "Community", "Limited diagnostics, patient history is key", CompetencyType.CARE_EMPATHY, 48),
        CaseTemplate("High-Risk Obstetric Consult", "Urgent", "Preventive monitoring to protect mother and newborn", CompetencyType.ORGANISATION, 62)
    )

    override fun setupYear(character: Character, rng: GameRandom): Character {
        val current = character.career.jobModeState.medical
        val jobLevel = character.career.currentJob?.level ?: 1
        val derivedStage = when {
            current?.privatePracticeOpen == true -> MedicalStage.PRIVATE_PRACTICE
            jobLevel >= 5 && (current?.specExamsPassed ?: 0) >= 1 -> MedicalStage.ATTENDING
            jobLevel >= 2 || (current?.yearsInStage ?: 0) >= 1 -> current?.stage ?: MedicalStage.RESIDENCY
            else -> MedicalStage.INTERNSHIP
        }
        val deckSize = rng.nextInt(3, 6) // 3 to 5 cards
        val picked = caseTemplates.shuffled(rng.asKotlinRandom()).take(deckSize).mapIndexed { idx, tpl ->
            MedicalCaseCard(
                id = "med_case_${character.age}_$idx",
                title = tpl.title,
                acuity = tpl.acuity,
                diagnosisHint = tpl.hint,
                requiredCompetency = tpl.competency,
                complexity = (tpl.complexity + (jobLevel * 2)).coerceIn(35, 88)
            )
        }
        val nextState = (current ?: MedicalModeState()).copy(
            stage = current?.stage ?: derivedStage,
            onCallLoad = when (derivedStage) {
                MedicalStage.INTERNSHIP -> 68
                MedicalStage.RESIDENCY -> 62
                MedicalStage.ATTENDING -> 38
                MedicalStage.PRIVATE_PRACTICE -> 24
            },
            annualCaseDeck = picked
        )
        return character.copy(
            career = character.career.copy(
                jobModeState = character.career.jobModeState.copy(
                    activeModeId = id,
                    medical = nextState
                )
            )
        )
    }

    override fun stageSubtitle(character: Character): String {
        val med = character.career.jobModeState.medical ?: MedicalModeState()
        val stageName = when (med.stage) {
            MedicalStage.INTERNSHIP -> "Medical Intern (Year ${med.yearsInStage + 1})"
            MedicalStage.RESIDENCY -> "Resident Physician (Year ${med.yearsInStage + 1}/3)"
            MedicalStage.ATTENDING -> "Attending Specialist"
            MedicalStage.PRIVATE_PRACTICE -> "Private Practice Principal"
        }
        return "$stageName · ${med.patientsTreated} patients treated"
    }

    override fun metersFor(character: Character): List<JobModeMeter> {
        val med = character.career.jobModeState.medical ?: MedicalModeState()
        return listOf(
            JobModeMeter("med_rep", "Clinical Reputation", character.career.reputation),
            JobModeMeter("med_malpractice", "Malpractice Exposure", med.malpracticeRisk, invertPolarity = true),
            JobModeMeter("med_oncall", "On-Call Pressure", med.onCallLoad, invertPolarity = true),
            JobModeMeter("med_exams", "Board Spec Exams", med.specExamsPassed, max = 2)
        )
    }

    override fun availableActions(character: Character): List<JobModeDeskAction> {
        val med = character.career.jobModeState.medical ?: MedicalModeState()
        val jobLevel = character.career.currentJob?.level ?: 1
        val hasBudget = character.career.jobModeState.actionsUsedThisYear < maxActionsPerYear

        return buildList {
            med.annualCaseDeck.firstOrNull { !it.resolved }?.let { nextCase ->
                add(
                    JobModeDeskAction(
                        id = "TREAT_CASE:${nextCase.id}",
                        label = "Diagnose & Treat: ${nextCase.title}",
                        subtitle = "${nextCase.acuity} (${nextCase.requiredCompetency.name.lowercase()})",
                        energyCost = 14,
                        timeHours = 10,
                        tag = nextCase.acuity,
                        enabled = hasBudget
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "NIGHT_ON_CALL",
                    label = "Cover Extra On-Call Rotation",
                    subtitle = "Sharpens acute instincts & boosts pay, adds fatigue",
                    energyCost = 18,
                    timeHours = 14,
                    tag = "SHIFT",
                    enabled = hasBudget
                )
            )
            if (med.stage == MedicalStage.RESIDENCY && med.specExamsPassed == 0) {
                add(
                    JobModeDeskAction(
                        id = "SIT_SPEC_EXAM",
                        label = "Sit Medical Specialisation Board",
                        subtitle = "Qualifies Residency -> Attending advancement",
                        energyCost = 20,
                        timeHours = 16,
                        tag = "EXAM",
                        enabled = hasBudget
                    )
                )
            }
            if ((med.stage == MedicalStage.ATTENDING || jobLevel >= 5) && !med.privatePracticeOpen) {
                val startupFee = EconomyScaler.scaleAmount(280_000, character.countryCode)
                add(
                    JobModeDeskAction(
                        id = "OPEN_PRIVATE_CLINIC",
                        label = "Open Private Clinic",
                        subtitle = "Setup cost ${formatMoney(startupFee, character.countryCode)} · boosts autonomy & fee income",
                        energyCost = 16,
                        timeHours = 12,
                        tag = "PRACTICE",
                        enabled = hasBudget && character.stats.money >= startupFee
                    )
                )
            }
            add(
                JobModeDeskAction(
                    id = "PEER_MORBIDITY_REVIEW",
                    label = "Audit Charts & Risk Protocol",
                    subtitle = "Cuts malpractice exposure (-8) and builds clinical rigor",
                    energyCost = 10,
                    timeHours = 6,
                    tag = "SAFETY",
                    enabled = hasBudget
                )
            )
        }
    }

    override fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome {
        val med = character.career.jobModeState.medical ?: MedicalModeState()
        return when {
            actionId.startsWith("TREAT_CASE:") -> {
                val caseId = actionId.removePrefix("TREAT_CASE:")
                val card = med.annualCaseDeck.firstOrNull { it.id == caseId && !it.resolved }
                    ?: return JobModeOutcome(character, "Clinical case already closed.")
                val compScore = character.career.competencies[card.requiredCompetency] ?: 40
                val stageBonus = when (med.stage) {
                    MedicalStage.INTERNSHIP -> 0
                    MedicalStage.RESIDENCY -> 8
                    MedicalStage.ATTENDING -> 15
                    MedicalStage.PRIVATE_PRACTICE -> 18
                }
                val winChance = ((compScore + stageBonus + (character.stats.smarts / 4) - (card.complexity * 0.65f)) / 100f)
                    .coerceIn(0.32f, 0.94f)
                val success = rng.nextFloat() < winChance
                val nextDeck = med.annualCaseDeck.map {
                    if (it.id == card.id) it.copy(resolved = true, outcomeWon = success) else it
                }
                val feeReward = if (med.privatePracticeOpen && success) EconomyScaler.scaleAmount(32_000, character.countryCode) else 0
                val nextMed = med.copy(
                    annualCaseDeck = nextDeck,
                    patientsTreated = med.patientsTreated + 1,
                    malpracticeRisk = (med.malpracticeRisk + if (success) -2 else 11).coerceIn(0, 100)
                )
                val msg = if (success) {
                    "Successfully resolved ${card.title} (+Performance, +Reputation)."
                } else {
                    "Complications arose during ${card.title}; malpractice risk increased."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + if (success) 6f else -5f).coerceIn(0f, 100f),
                            reputation = (character.career.reputation + if (success) 3 else -4).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(medical = nextMed)
                        ),
                        stats = character.stats.copy(
                            money = character.stats.money + feeReward,
                            happiness = clampStat(character.stats.happiness + if (success) 3 else -4),
                            karma = clampStat(character.stats.karma + if (success) 2 else 0)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "NIGHT_ON_CALL" -> {
                val overtimeBonus = EconomyScaler.scaleAmount(45_000, character.countryCode)
                val nextMed = med.copy(
                    patientsTreated = med.patientsTreated + 2,
                    onCallLoad = (med.onCallLoad + 10).coerceIn(0, 100)
                )
                val msg = "Covered overnight acute rotation (+${formatMoney(overtimeBonus, character.countryCode)}, +4 perf, +9 stress)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 4f).coerceIn(0f, 100f),
                            stress = (character.career.stress + 9f).coerceIn(0f, 100f),
                            yearlyOvertimeEarned = character.career.yearlyOvertimeEarned + overtimeBonus,
                            jobModeState = character.career.jobModeState.copy(medical = nextMed)
                        ),
                        stats = character.stats.copy(money = character.stats.money + overtimeBonus)
                    ),
                    message = msg,
                    triggeredNarrativeLog = "Worked extra overnight hospital on-call shifts."
                )
            }

            actionId == "SIT_SPEC_EXAM" -> {
                val analytical = character.career.competencies[CompetencyType.ANALYTICAL] ?: 40
                val passOdds = ((character.stats.smarts * 0.55f + analytical * 0.45f) / 100f).coerceIn(0.40f, 0.95f)
                val passed = rng.nextFloat() < passOdds
                val nextStage = if (passed && med.yearsInStage >= 1) MedicalStage.ATTENDING else med.stage
                val nextMed = med.copy(
                    specExamsPassed = if (passed) med.specExamsPassed + 1 else med.specExamsPassed,
                    stage = nextStage
                )
                val msg = if (passed) {
                    "Passed the Medical Specialisation Board exam!"
                } else {
                    "Narrowly missed the board passing score; keep reviewing clinical cases."
                }
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            acquiredLicenses = if (passed) character.career.acquiredLicenses + CareerLicense.MEDICAL_BOARD else character.career.acquiredLicenses,
                            reputation = (character.career.reputation + if (passed) 8 else 0).coerceIn(0, 100),
                            jobModeState = character.career.jobModeState.copy(medical = nextMed)
                        ),
                        stats = character.stats.copy(happiness = clampStat(character.stats.happiness + if (passed) 8 else -4))
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            actionId == "OPEN_PRIVATE_CLINIC" -> {
                val fee = EconomyScaler.scaleAmount(280_000, character.countryCode)
                if (character.stats.money < fee) {
                    return JobModeOutcome(character, "Insufficient savings to open your clinic.")
                }
                val nextMed = med.copy(
                    stage = MedicalStage.PRIVATE_PRACTICE,
                    privatePracticeOpen = true,
                    onCallLoad = 20
                )
                val msg = "Opened your own Private Medical Practice (-${formatMoney(fee, character.countryCode)})!"
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            reputation = (character.career.reputation + 10).coerceIn(0, 100),
                            stress = (character.career.stress - 6f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(medical = nextMed)
                        ),
                        stats = character.stats.copy(
                            money = character.stats.money - fee,
                            happiness = clampStat(character.stats.happiness + 8)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }

            else -> {
                val nextMed = med.copy(malpracticeRisk = (med.malpracticeRisk - 8).coerceIn(0, 100))
                val msg = "Completed clinical morbidity audit (-8% malpractice risk)."
                JobModeOutcome(
                    character = character.copy(
                        career = character.career.copy(
                            performance = (character.career.performance + 2f).coerceIn(0f, 100f),
                            jobModeState = character.career.jobModeState.copy(medical = nextMed)
                        )
                    ),
                    message = msg,
                    triggeredNarrativeLog = msg
                )
            }
        }
    }

    override fun settleYear(character: Character, rng: GameRandom): Character {
        val med = character.career.jobModeState.medical ?: return character
        val unresolvedCount = med.annualCaseDeck.count { !it.resolved }
        var nextStage = med.stage
        var yearsInStage = med.yearsInStage + 1
        var logLine: String? = null

        // Realistic medical training progression: Internship (1y) -> Residency (3y) -> Attending (with spec exam)
        if (med.stage == MedicalStage.INTERNSHIP && yearsInStage >= 1) {
            nextStage = MedicalStage.RESIDENCY
            yearsInStage = 0
            logLine = "Completed medical internship and advanced to Residency."
        } else if (med.stage == MedicalStage.RESIDENCY && yearsInStage >= 3 && med.specExamsPassed >= 1) {
            nextStage = MedicalStage.ATTENDING
            yearsInStage = 0
            logLine = "Graduated Residency as an Attending Physician."
        }

        // Private practice annual clinical net profit dividend
        val practiceNet = if (med.privatePracticeOpen) {
            EconomyScaler.scaleAmount((110_000 + character.career.reputation * 1_600), character.countryCode)
        } else {
            0
        }

        // Malpractice review risk if malpractice exposure > 38
        var fine = 0
        var repHit = 0
        if (med.malpracticeRisk > 38 && rng.nextFloat() < ((med.malpracticeRisk - 25) / 100f).coerceIn(0.10f, 0.55f)) {
            fine = EconomyScaler.scaleAmount(140_000, character.countryCode).coerceAtMost((character.stats.money * 0.45).roundToInt().coerceAtLeast(1_000))
            repHit = -8
            logLine = "Faced a clinical malpractice board inquiry (-${formatMoney(fine, character.countryCode)} settlement)."
        }

        // High on-call load quietly pressures burnout stress
        val extraStress = if (med.onCallLoad >= 60) 4f else 0f
        val nextMed = med.copy(
            stage = nextStage,
            yearsInStage = yearsInStage,
            malpracticeRisk = (med.malpracticeRisk + unresolvedCount - 1).coerceIn(4, 95)
        )
        var working = character.copy(
            career = character.career.copy(
                stress = (character.career.stress + extraStress).coerceIn(0f, 100f),
                reputation = (character.career.reputation + repHit).coerceIn(0, 100),
                jobModeState = character.career.jobModeState.copy(medical = nextMed)
            ),
            stats = character.stats.copy(money = (character.stats.money + practiceNet - fine).coerceAtLeast(0))
        )
        if (logLine != null) {
            working = working.copy(
                eventLog = com.maisha.game.domain.EventLogCap.prepend(working.eventLog, logLine)
            )
        }
        return working
    }
}
