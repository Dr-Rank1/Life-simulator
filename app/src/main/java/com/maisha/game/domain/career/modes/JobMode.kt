package com.maisha.game.domain.career.modes

import com.maisha.game.data.CareerGraphCatalog
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.JobModeDeskAction
import com.maisha.game.data.model.JobModeDeskCard
import com.maisha.game.data.model.JobModeDeskSnapshot
import com.maisha.game.data.model.JobModeFeatureFlags
import com.maisha.game.data.model.JobModeId
import com.maisha.game.data.model.JobModeMeter
import com.maisha.game.data.model.JobModeOutcome
import com.maisha.game.data.model.JobModeState
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.GameRandom

/**
 * Pure-Kotlin plugin contract for signature profession mechanics attached to a [com.maisha.game.data.model.CareerPath].
 * Roles without an attached mode (or with their mode switched off via [JobModeFeatureFlags]) keep running
 * standard [com.maisha.game.domain.CareerEngine] mechanics identically.
 */
interface JobMode {
    val id: JobModeId
    val displayTitle: String
    val consequenceFlag: String
    val maxActionsPerYear: Int get() = 3

    fun setupYear(character: Character, rng: GameRandom): Character
    fun availableActions(character: Character): List<JobModeDeskAction>
    fun performAction(character: Character, actionId: String, rng: GameRandom): JobModeOutcome
    fun settleYear(character: Character, rng: GameRandom): Character
    fun metersFor(character: Character): List<JobModeMeter>
    fun stageSubtitle(character: Character): String
}

object JobModeRegistry {
    private val modes: Map<JobModeId, JobMode> = listOf(
        MedicalJobMode,
        LegalJobMode,
        SoftwareJobMode,
        EducationJobMode,
        SalesJobMode,
        TradesJobMode,
        AgricultureJobMode,
        TransportJobMode
    ).associateBy { it.id }

    private val pathToModeId: Map<String, JobModeId> = mapOf(
        // Prompt 52: Medical, Legal, Software
        "healthcare_medicine" to JobModeId.MEDICAL,
        "healthcare_nursing" to JobModeId.MEDICAL,
        "healthcare_pharmacy_dental" to JobModeId.MEDICAL,
        "healthcare_emergency_ems" to JobModeId.MEDICAL,
        "law_practice" to JobModeId.LEGAL,
        "law_social_advocacy" to JobModeId.LEGAL,
        "tech_software" to JobModeId.SOFTWARE,
        "tech_cloud_infra" to JobModeId.SOFTWARE,
        "tech_product_management" to JobModeId.SOFTWARE,
        // Prompt 53 paths registered cleanly once implemented
        "edu_schooling" to JobModeId.EDUCATION,
        "edu_higher_library" to JobModeId.EDUCATION,
        "edu_coaching_sports" to JobModeId.EDUCATION,
        "retail_b2b_sales" to JobModeId.SALES,
        "retail_store_ops" to JobModeId.SALES,
        "retail_growth_marketing" to JobModeId.SALES,
        "trades_construction" to JobModeId.TRADES,
        "trades_electrical" to JobModeId.TRADES,
        "trades_automotive_mech" to JobModeId.TRADES,
        "trades_plumbing_sanitation" to JobModeId.TRADES,
        "retail_personal_grooming" to JobModeId.TRADES,
        "hosp_food_beverage" to JobModeId.TRADES,
        "mfg_artisan_textiles" to JobModeId.TRADES,
        "agri_farming_estates" to JobModeId.AGRICULTURE,
        "agri_maritime_fisheries" to JobModeId.AGRICULTURE,
        "agri_culinary_brewing" to JobModeId.AGRICULTURE,
        "transport_aviation" to JobModeId.TRANSPORT,
        "transport_heavy_freight" to JobModeId.TRANSPORT,
        "transport_passenger_transit" to JobModeId.TRANSPORT
    )

    fun allConsequenceFlags(): Set<String> = modes.values.map { it.consequenceFlag }.toSet()

    fun byId(modeId: JobModeId): JobMode? = modes[modeId]

    fun modeIdForPath(
        pathId: String?,
        jobId: String? = null,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): JobModeId? {
        if (!pathId.isNullOrBlank()) {
            catalog.pathById(pathId)?.jobModeId?.let { return it }
            pathToModeId[pathId]?.let { return it }
        }
        val cleanJobId = jobId?.substringBefore('@')
        if (!cleanJobId.isNullOrBlank()) {
            val mappedPath = catalog.mappingForJobId(cleanJobId)?.pathId
            if (mappedPath != null) {
                catalog.pathById(mappedPath)?.jobModeId?.let { return it }
                pathToModeId[mappedPath]?.let { return it }
            }
            when (cleanJobId) {
                "doctor", "nurse", "pharmacist", "dentist" -> return JobModeId.MEDICAL
                "lawyer", "judge", "prosecutor" -> return JobModeId.LEGAL
                "software_developer", "backend_engineer", "data_scientist" -> return JobModeId.SOFTWARE
                "teacher", "librarian", "professor" -> return JobModeId.EDUCATION
                "salesperson", "marketing_manager", "shop_attendant" -> return JobModeId.SALES
                "mechanic", "electrician", "plumber", "construction_worker", "chef", "hairdresser", "boulanger", "baker_de", "textile_weaver", "batik_artisan" -> return JobModeId.TRADES
                "farmer", "rice_farmer_jp", "rice_farmer_ph", "coffee_harvester", "palm_plantation_worker", "vigneron", "north_sea_fisher" -> return JobModeId.AGRICULTURE
                "driver", "delivery_driver", "trucker", "taxi_driver", "bus_driver", "black_cab_driver", "jeepney_driver", "angkot_driver", "auto_rickshaw_driver", "ice_road_driver", "metro_driver_fr", "seafarer" -> return JobModeId.TRANSPORT
            }
        }
        return null
    }
}

object JobModeEngine {
    /** Global toggleable feature flags for instant rollback of any signature JobMode. */
    @Volatile
    var featureFlags: JobModeFeatureFlags = JobModeFeatureFlags()

    fun resolveModeId(
        character: Character,
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): JobModeId? {
        val job = character.career.currentJob ?: return null
        val modeId = JobModeRegistry.modeIdForPath(
            pathId = character.career.pathId,
            jobId = job.id,
            catalog = catalog
        ) ?: return null
        return if (flags.isEnabled(modeId)) modeId else null
    }

    fun resolveMode(
        character: Character,
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): JobMode? = resolveModeId(character, flags, catalog)?.let(JobModeRegistry::byId)

    fun isModeActiveAndEnabled(
        character: Character,
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Boolean = resolveMode(character, flags, catalog) != null

    /** Initializes or refreshes the active JobMode state when hired, promoted, or switching tracks. */
    fun syncModeOnHireOrPromotion(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val stripped = stripModeConsequenceFlags(character)
        val mode = resolveMode(stripped, flags, catalog)
            ?: return stripped.copy(career = stripped.career.copy(jobModeState = JobModeState()))
        val initialized = mode.setupYear(
            stripped.addConsequenceFlag(mode.consequenceFlag),
            rng
        )
        return initialized.copy(
            career = initialized.career.copy(
                jobModeState = initialized.career.jobModeState.copy(
                    activeModeId = mode.id,
                    maxActionsPerYear = mode.maxActionsPerYear
                )
            )
        )
    }

    /** Clears transient JobMode flags and current action state on job exit/retirement. */
    fun clearModeOnSeparation(character: Character): Character {
        val stripped = stripModeConsequenceFlags(character)
        return stripped.copy(career = stripped.career.copy(jobModeState = JobModeState()))
    }

    fun prepareYearDesk(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val mode = resolveMode(character, flags, catalog) ?: return stripModeIfDisabled(character, flags, catalog)
        val flagged = character.addConsequenceFlag(mode.consequenceFlag)
        val prepared = mode.setupYear(flagged, rng)
        return prepared.copy(
            career = prepared.career.copy(
                jobModeState = prepared.career.jobModeState.copy(
                    activeModeId = mode.id,
                    actionsUsedThisYear = 0,
                    maxActionsPerYear = mode.maxActionsPerYear,
                    energySpentThisYear = 0,
                    hoursLoggedThisYear = 0
                )
            )
        )
    }

    fun settleYearMode(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character),
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): Character {
        val mode = resolveMode(character, flags, catalog) ?: return stripModeIfDisabled(character, flags, catalog)
        return mode.settleYear(character, rng)
    }

    fun describeDeskSnapshot(
        character: Character,
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): JobModeDeskSnapshot? {
        val mode = resolveMode(character, flags, catalog) ?: return null
        val prepared = if (character.career.jobModeState.activeModeId != mode.id) {
            mode.setupYear(character, GameRandom.forCharacter(character))
        } else {
            character
        }
        val state = prepared.career.jobModeState
        val actions = mode.availableActions(prepared)
        val extraCards = state.sales?.pipelineLeads?.map { lead ->
            JobModeDeskCard(
                id = lead.id,
                title = lead.accountName,
                subtitle = if (lead.isKeyAccount) "Key Account · ~${lead.probabilityPct}% odds" else "Pipeline Lead · ~${lead.probabilityPct}% odds",
                badge = when (lead.closedWon) {
                    true -> "Won"
                    false -> "Deferred"
                    null -> "Open"
                },
                toneTag = when (lead.closedWon) {
                    true -> "POSITIVE"
                    false -> "DANGER"
                    null -> "BRAND"
                }
            )
        }.orEmpty()
        return JobModeDeskSnapshot(
            modeId = mode.id,
            modeTitle = mode.displayTitle,
            stageSubtitle = mode.stageSubtitle(prepared),
            actionsRemaining = (state.maxActionsPerYear - state.actionsUsedThisYear).coerceAtLeast(0),
            maxActionsPerYear = state.maxActionsPerYear,
            meters = mode.metersFor(prepared),
            actions = actions,
            medicalCases = state.medical?.annualCaseDeck.orEmpty(),
            legalCases = state.legal?.annualCaseload.orEmpty(),
            softwareIncidents = state.software?.activeIncidents.orEmpty(),
            deskCards = extraCards,
            recentOutcomeNote = state.recentOutcomeNote
        )
    }

    fun performDeskAction(
        character: Character,
        actionId: String,
        rng: GameRandom = GameRandom.forCharacter(character),
        flags: JobModeFeatureFlags = featureFlags,
        catalog: CareerGraphCatalog = DefaultCareerGraphCatalog
    ): JobModeOutcome {
        val mode = resolveMode(character, flags, catalog)
            ?: return JobModeOutcome(character, "Profession Work Desk is inactive or disabled.")
        val prepared = if (character.career.jobModeState.activeModeId != mode.id) {
            syncModeOnHireOrPromotion(character, rng, flags, catalog)
        } else {
            character
        }
        val state = prepared.career.jobModeState
        if (state.actionsUsedThisYear >= state.maxActionsPerYear) {
            return JobModeOutcome(prepared, "Annual Work Desk action capacity (${state.maxActionsPerYear}/yr) reached.")
        }
        val actionMeta = mode.availableActions(prepared).firstOrNull { it.id == actionId }
            ?: return JobModeOutcome(prepared, "Work Desk action is no longer available this year.")
        if (!actionMeta.enabled) {
            return JobModeOutcome(prepared, "${actionMeta.label} is not unlocked yet.")
        }
        if (prepared.career.energyLevel < actionMeta.energyCost) {
            return JobModeOutcome(prepared, "Not enough energy (${actionMeta.energyCost} required).")
        }

        val outcome = mode.performAction(prepared, actionId, rng)
        val updatedChar = outcome.character
        val nextState = updatedChar.career.jobModeState.copy(
            activeModeId = mode.id,
            actionsUsedThisYear = updatedChar.career.jobModeState.actionsUsedThisYear + 1,
            energySpentThisYear = updatedChar.career.jobModeState.energySpentThisYear + actionMeta.energyCost,
            hoursLoggedThisYear = updatedChar.career.jobModeState.hoursLoggedThisYear + actionMeta.timeHours,
            recentOutcomeNote = outcome.message
        )
        val finalized = updatedChar.copy(
            career = updatedChar.career.copy(
                jobModeState = nextState,
                energyLevel = (updatedChar.career.energyLevel - actionMeta.energyCost).coerceIn(0, 100)
            ),
            eventLog = if (outcome.triggeredNarrativeLog != null) {
                EventLogCap.prepend(updatedChar.eventLog, outcome.triggeredNarrativeLog)
            } else {
                updatedChar.eventLog
            }
        )
        return outcome.copy(character = finalized)
    }

    private fun stripModeIfDisabled(
        character: Character,
        flags: JobModeFeatureFlags,
        catalog: CareerGraphCatalog
    ): Character {
        val rawModeId = JobModeRegistry.modeIdForPath(
            pathId = character.career.pathId,
            jobId = character.career.currentJob?.id,
            catalog = catalog
        )
        return if (rawModeId != null && !flags.isEnabled(rawModeId)) {
            stripModeConsequenceFlags(character)
        } else {
            character
        }
    }

    private fun stripModeConsequenceFlags(character: Character): Character {
        var working = character
        for (flag in JobModeRegistry.allConsequenceFlags()) {
            if (working.hasConsequenceFlag(flag)) {
                working = working.removeConsequenceFlag(flag)
            }
        }
        return working
    }
}
