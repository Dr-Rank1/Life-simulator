package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/** Signature Career 2.0 profession gameplay modes (Prompts 52 & 53). */
@Serializable
enum class JobModeId {
    MEDICAL,
    LEGAL,
    SOFTWARE,
    EDUCATION,
    SALES,
    TRADES,
    AGRICULTURE,
    TRANSPORT
}

/** Per-mode rollback switches allowing individual profession modes to be toggled off cleanly. */
@Serializable
data class JobModeFeatureFlags(
    val enabledModes: Set<JobModeId> = JobModeId.entries.toSet()
) {
    fun isEnabled(modeId: JobModeId): Boolean = modeId in enabledModes
}

@Serializable
enum class MedicalStage {
    INTERNSHIP,
    RESIDENCY,
    ATTENDING,
    PRIVATE_PRACTICE
}

@Serializable
data class MedicalCaseCard(
    val id: String,
    val title: String,
    val acuity: String,
    val diagnosisHint: String,
    val requiredCompetency: CompetencyType = CompetencyType.ANALYTICAL,
    val complexity: Int = 50,
    val resolved: Boolean = false,
    val outcomeWon: Boolean? = null
)

@Serializable
data class MedicalModeState(
    val stage: MedicalStage = MedicalStage.INTERNSHIP,
    val yearsInStage: Int = 0,
    val specExamsPassed: Int = 0,
    val patientsTreated: Int = 0,
    val malpracticeRisk: Int = 10,
    val onCallLoad: Int = 40,
    val privatePracticeOpen: Boolean = false,
    val annualCaseDeck: List<MedicalCaseCard> = emptyList()
)

@Serializable
enum class LegalPracticeTrack {
    LITIGATION,
    CORPORATE,
    PROSECUTOR,
    JUDGE
}

@Serializable
data class LegalCase(
    val id: String,
    val title: String,
    val area: String,
    val complexity: Int = 50,
    val prepLevel: Int = 35,
    val isProBono: Boolean = false,
    val resolved: Boolean = false,
    val won: Boolean? = null
)

@Serializable
data class LegalModeState(
    val track: LegalPracticeTrack = LegalPracticeTrack.LITIGATION,
    val billableHoursThisYear: Int = 0,
    val proBonoCasesThisYear: Int = 0,
    val partnerPoints: Int = 0,
    val barStanding: Int = 82,
    val casesWon: Int = 0,
    val casesLost: Int = 0,
    val ethicsRulingsResolved: Int = 0,
    val annualCaseload: List<LegalCase> = emptyList()
)

@Serializable
data class SoftwareIncident(
    val id: String,
    val title: String,
    val severity: String,
    val resolved: Boolean = false
)

@Serializable
data class SoftwareModeState(
    val primaryStack: String = "Kotlin / Cloud",
    val stackCurrency: Int = 85,
    val featuresShippedThisYear: Int = 0,
    val technicalDebt: Int = 20,
    val openSourceReputation: Int = 20,
    val sideProjectsLaunched: Int = 0,
    val onCallIncidentsResolved: Int = 0,
    val layoffExposure: Int = 10,
    val activeIncidents: List<SoftwareIncident> = emptyList()
)

@Serializable
enum class EducationRoleTier {
    TEACHER,
    HEAD_OF_DEPT,
    PRINCIPAL,
    INSPECTOR
}

@Serializable
data class EducationModeState(
    val tier: EducationRoleTier = EducationRoleTier.TEACHER,
    val cohortSize: Int = 34,
    val classPassRate: Int = 72,
    val classroomDiscipline: Int = 68,
    val parentRelations: Int = 70,
    val postedCity: String = "Home District",
    val transfersCompleted: Int = 0
)

@Serializable
data class SalesLead(
    val id: String,
    val accountName: String,
    val potentialDealScaled: Int,
    val probabilityPct: Int = 45,
    val isKeyAccount: Boolean = false,
    val closedWon: Boolean? = null
)

@Serializable
data class SalesModeState(
    val annualQuotaScaled: Int = 400_000,
    val closedSalesScaled: Int = 0,
    val commissionRatePct: Int = 8,
    val keyAccountsCount: Int = 1,
    val clientTrust: Int = 66,
    val pipelineLeads: List<SalesLead> = emptyList()
)

@Serializable
data class TradesModeState(
    val craftLabel: String = "Field Craft",
    val clientReputation: Int = 62,
    val toolCondition: Int = 85,
    val seasonalDemandPct: Int = 72,
    val apprenticesTrained: Int = 0,
    val isIndependentOwner: Boolean = false,
    val jobsCompletedThisYear: Int = 0
)

@Serializable
enum class AgriProduct(val label: String, val baseYieldValueKenya: Int, val inputCostKenya: Int) {
    STAPLE_GRAIN("Staple Grains", 280_000, 95_000),
    SPECIALTY_BEANS("Specialty Coffee & Tea", 420_000, 155_000),
    HORTICULTURE_EXPORT("Export Horticulture", 520_000, 210_000),
    DAIRY_FISHERIES("Dairy & Fisheries", 360_000, 130_000)
}

@Serializable
data class AgricultureModeState(
    val activeProduct: AgriProduct = AgriProduct.STAPLE_GRAIN,
    val contractFarming: Boolean = true,
    val cooperativeMember: Boolean = false,
    val exportProcessingEnabled: Boolean = false,
    val weatherRiskPct: Int = 22,
    val irrigationResilience: Int = 35,
    val soilHealth: Int = 78,
    val plantedThisYear: Boolean = false
)

@Serializable
data class TransportModeState(
    val vehicleOwned: Boolean = false,
    val vehicleCondition: Int = 86,
    val safetyRecord: Int = 84,
    val licencePoints: Int = 12,
    val fuelCostPressurePct: Int = 35,
    val routesCompletedThisYear: Int = 0,
    val lifetimeRoutesCompleted: Int = 0
)

/** Unified persisted state for whichever signature [JobModeId] is attached to the character's role. */
@Serializable
data class JobModeState(
    val activeModeId: JobModeId? = null,
    val actionsUsedThisYear: Int = 0,
    val maxActionsPerYear: Int = 3,
    val energySpentThisYear: Int = 0,
    val hoursLoggedThisYear: Int = 0,
    val recentOutcomeNote: String? = null,
    val medical: MedicalModeState? = null,
    val legal: LegalModeState? = null,
    val software: SoftwareModeState? = null,
    val education: EducationModeState? = null,
    val sales: SalesModeState? = null,
    val trades: TradesModeState? = null,
    val agriculture: AgricultureModeState? = null,
    val transport: TransportModeState? = null
)

/** Generic UI card entry rendered for active profession queues/highlights across modes. */
data class JobModeDeskCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val toneTag: String = "INFO"
)

/** UI/domain descriptor for a yearly Work Desk action bounded by time & energy. */
data class JobModeDeskAction(
    val id: String,
    val label: String,
    val subtitle: String,
    val energyCost: Int = 12,
    val timeHours: Int = 6,
    val tag: String = "CORE",
    val enabled: Boolean = true
)

/** Read-only summary meter rendered in the Work Desk sheet. */
data class JobModeMeter(
    val id: String,
    val label: String,
    val value: Int,
    val max: Int = 100,
    val subtitle: String? = null,
    val invertPolarity: Boolean = false
)

data class JobModeOutcome(
    val character: Character,
    val message: String,
    val triggeredNarrativeLog: String? = null
)

data class JobModeDeskSnapshot(
    val modeId: JobModeId,
    val modeTitle: String,
    val stageSubtitle: String,
    val actionsRemaining: Int,
    val maxActionsPerYear: Int,
    val meters: List<JobModeMeter>,
    val actions: List<JobModeDeskAction>,
    val medicalCases: List<MedicalCaseCard> = emptyList(),
    val legalCases: List<LegalCase> = emptyList(),
    val softwareIncidents: List<SoftwareIncident> = emptyList(),
    val deskCards: List<JobModeDeskCard> = emptyList(),
    val recentOutcomeNote: String? = null
)
