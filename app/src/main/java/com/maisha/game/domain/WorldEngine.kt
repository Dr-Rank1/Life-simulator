package com.maisha.game.domain

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.WorldEvent
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldModifierProvider
import com.maisha.game.data.model.WorldModifiers
import com.maisha.game.data.model.WorldModifiersReadOnly
import com.maisha.game.data.model.WorldScope
import com.maisha.game.data.model.WorldState
import com.maisha.game.util.clampStat
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Bounds persisted recent world headlines cleanly to protect save-row compactness. */
object WorldStateCap {
    const val MAX_HEADLINES = 6
    const val MAX_HEADLINES_PER_YEAR = 2
}

/**
 * Pure-Kotlin mapper grouping universal and country-specific [JobPool] job IDs
 * into macro [WorldJobSector] buckets so world waves shape hiring without hardcoding country rules.
 */
object WorldSectorCatalog {

    private val jobIdToSector: Map<String, WorldJobSector> = mapOf(
        "software_developer" to WorldJobSector.TECH,
        "engineer" to WorldJobSector.TECH,
        "scientist" to WorldJobSector.TECH,
        "cloud_systems_specialist" to WorldJobSector.TECH,
        "principal_chartered_engineer" to WorldJobSector.TECH,
        "oil_field_technician" to WorldJobSector.TECH,
        "mpesa_agent" to WorldJobSector.FINANCE,
        "nurse" to WorldJobSector.HEALTHCARE,
        "pharmacist" to WorldJobSector.HEALTHCARE,
        "doctor" to WorldJobSector.HEALTHCARE,
        "dentist" to WorldJobSector.HEALTHCARE,
        "paramedic" to WorldJobSector.HEALTHCARE,
        "chief_surgeon" to WorldJobSector.HEALTHCARE,
        "accountant" to WorldJobSector.FINANCE,
        "bank_teller" to WorldJobSector.FINANCE,
        "banker" to WorldJobSector.FINANCE,
        "project_manager" to WorldJobSector.FINANCE,
        "managing_director" to WorldJobSector.FINANCE,
        "lawyer" to WorldJobSector.FINANCE,
        "senior_trial_partner" to WorldJobSector.FINANCE,
        "construction_worker" to WorldJobSector.TRADES_TRANSIT,
        "factory_worker" to WorldJobSector.TRADES_TRANSIT,
        "warehouse_worker" to WorldJobSector.TRADES_TRANSIT,
        "farmer" to WorldJobSector.TRADES_TRANSIT,
        "driver" to WorldJobSector.TRADES_TRANSIT,
        "delivery_driver" to WorldJobSector.TRADES_TRANSIT,
        "trucker" to WorldJobSector.TRADES_TRANSIT,
        "taxi_driver" to WorldJobSector.TRADES_TRANSIT,
        "bus_driver" to WorldJobSector.TRADES_TRANSIT,
        "mechanic" to WorldJobSector.TRADES_TRANSIT,
        "electrician" to WorldJobSector.TRADES_TRANSIT,
        "plumber" to WorldJobSector.TRADES_TRANSIT,
        "airline_captain" to WorldJobSector.TRADES_TRANSIT,
        "master_diagnostic_tech" to WorldJobSector.TRADES_TRANSIT,
        "industrial_electrical_lead" to WorldJobSector.TRADES_TRANSIT,
        "commercial_site_foreman" to WorldJobSector.TRADES_TRANSIT,
        "matatu_conductor" to WorldJobSector.TRADES_TRANSIT,
        "boda_boda_rider" to WorldJobSector.TRADES_TRANSIT,
        "tea_estate_plucker" to WorldJobSector.TRADES_TRANSIT,
        "danfo_conductor" to WorldJobSector.TRADES_TRANSIT,
        "okada_rider" to WorldJobSector.TRADES_TRANSIT,
        "minibus_taxi_conductor" to WorldJobSector.TRADES_TRANSIT,
        "mine_driller" to WorldJobSector.TRADES_TRANSIT,
        "wine_farm_worker" to WorldJobSector.TRADES_TRANSIT,
        "microbus_driver" to WorldJobSector.TRADES_TRANSIT,
        "maquiladora_operator" to WorldJobSector.TRADES_TRANSIT,
        "teacher" to WorldJobSector.PUBLIC_SERVICE,
        "librarian" to WorldJobSector.PUBLIC_SERVICE,
        "professor" to WorldJobSector.PUBLIC_SERVICE,
        "social_worker" to WorldJobSector.PUBLIC_SERVICE,
        "civil_servant" to WorldJobSector.PUBLIC_SERVICE,
        "diplomat" to WorldJobSector.PUBLIC_SERVICE,
        "police_officer" to WorldJobSector.PUBLIC_SERVICE,
        "firefighter" to WorldJobSector.PUBLIC_SERVICE,
        "military_private" to WorldJobSector.PUBLIC_SERVICE,
        "military_sergeant" to WorldJobSector.PUBLIC_SERVICE,
        "military_general" to WorldJobSector.PUBLIC_SERVICE,
        "hr_officer" to WorldJobSector.FINANCE,
        "marketing_manager" to WorldJobSector.MEDIA_CREATOR,
        "journalist" to WorldJobSector.MEDIA_CREATOR,
        "photographer" to WorldJobSector.MEDIA_CREATOR,
        "session_musician" to WorldJobSector.MEDIA_CREATOR,
        "nollywood_extra" to WorldJobSector.MEDIA_CREATOR,
        "mariachi_musician" to WorldJobSector.MEDIA_CREATOR,
        "brand_ambassador" to WorldJobSector.MEDIA_CREATOR,
        "professional_streamer" to WorldJobSector.MEDIA_CREATOR,
        "content_creator" to WorldJobSector.MEDIA_CREATOR,
        "shop_attendant" to WorldJobSector.SERVICES_HOSPITALITY,
        "cashier" to WorldJobSector.SERVICES_HOSPITALITY,
        "waiter" to WorldJobSector.SERVICES_HOSPITALITY,
        "bartender" to WorldJobSector.SERVICES_HOSPITALITY,
        "receptionist" to WorldJobSector.SERVICES_HOSPITALITY,
        "call_centre_agent" to WorldJobSector.SERVICES_HOSPITALITY,
        "cleaner" to WorldJobSector.SERVICES_HOSPITALITY,
        "salesperson" to WorldJobSector.SERVICES_HOSPITALITY,
        "hairdresser" to WorldJobSector.SERVICES_HOSPITALITY,
        "hotel_clerk" to WorldJobSector.SERVICES_HOSPITALITY,
        "chef" to WorldJobSector.SERVICES_HOSPITALITY,
        "executive_head_chef" to WorldJobSector.SERVICES_HOSPITALITY,
        "taqueria_cook" to WorldJobSector.SERVICES_HOSPITALITY,
        "safari_guide" to WorldJobSector.SERVICES_HOSPITALITY,
        "safari_ranger" to WorldJobSector.SERVICES_HOSPITALITY,
        "market_trader_ng" to WorldJobSector.SERVICES_HOSPITALITY,
        "cancun_tour_guide" to WorldJobSector.SERVICES_HOSPITALITY,
        "martial_arts_instructor" to WorldJobSector.SERVICES_HOSPITALITY
    )

    fun sectorFor(jobId: String): WorldJobSector {
        val baseId = jobId.substringBefore('@')
        jobIdToSector[baseId]?.let { return it }
        return when {
            baseId.contains("tech") || baseId.contains("engineer") || baseId.contains("dev") ||
                baseId.contains("it_") || baseId.contains("cloud") || baseId.contains("software") -> WorldJobSector.TECH
            baseId.contains("doc") || baseId.contains("nurse") || baseId.contains("medic") ||
                baseId.contains("pharma") || baseId.contains("surgeon") -> WorldJobSector.HEALTHCARE
            baseId.contains("bank") || baseId.contains("finance") || baseId.contains("account") ||
                baseId.contains("law") || baseId.contains("manager") -> WorldJobSector.FINANCE
            baseId.contains("media") || baseId.contains("music") || baseId.contains("stream") ||
                baseId.contains("creator") || baseId.contains("actor") || baseId.contains("film") -> WorldJobSector.MEDIA_CREATOR
            baseId.contains("civil") || baseId.contains("teacher") || baseId.contains("prof") ||
                baseId.contains("military") || baseId.contains("police") -> WorldJobSector.PUBLIC_SERVICE
            baseId.contains("driver") || baseId.contains("rider") || baseId.contains("farm") ||
                baseId.contains("mech") || baseId.contains("rail") || baseId.contains("pilot") -> WorldJobSector.TRADES_TRANSIT
            else -> WorldJobSector.SERVICES_HOSPITALITY
        }
    }
}

/**
 * Authored offline catalog of 68 global and country-scoped [WorldEvent] blueprints across
 * 1990–2150+. Politics and shocks stay strictly fictional and generic.
 */
object WorldCatalog {

    private val ALL_COUNTRIES = setOf(
        "KE", "NG", "ZA", "EG", "US", "CA", "GB", "FR",
        "DE", "IN", "JP", "PH", "ID", "BR", "MX"
    )
    private val AFRICA = setOf("KE", "NG", "ZA", "EG")
    private val MOBILE_PIONEERS = setOf("KE", "NG", "ZA", "EG", "IN", "PH", "ID")
    private val SOUTH_ASIA_SEA = setOf("IN", "PH", "ID")
    private val AMERICAS = setOf("US", "CA", "BR", "MX")
    private val LATAM = setOf("BR", "MX")
    private val EUROPE_JP = setOf("GB", "FR", "DE", "JP")
    private val G7_CORE = setOf("US", "CA", "GB", "FR", "DE", "JP")
    private val EMERGING_CORE = setOf("KE", "NG", "ZA", "EG", "IN", "PH", "ID", "BR", "MX")

    val ALL_EVENTS: List<WorldEvent> = listOf(
        // === GLOBAL EVENTS (18) ===
        WorldEvent(
            id = "global_era_feature_phones",
            yearStart = 1990,
            yearEnd = 2006,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_feature_phones",
            detailKey = "world_d_global_feature_phones",
            eraTitleKey = "world_era_feature_phones",
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.06f, WorldJobSector.SERVICES_HOSPITALITY to 0.05f),
            weight = 1.6f,
            priorityEra = true
        ),
        WorldEvent(
            id = "global_era_early_web",
            yearStart = 1996,
            yearEnd = 2005,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_early_web",
            detailKey = "world_d_global_early_web",
            eraTitleKey = "world_era_early_web",
            linkedClimateBias = EconomicClimate.BOOM,
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.14f, WorldJobSector.FINANCE to 0.06f),
            weight = 1.4f,
            priorityEra = true
        ),
        WorldEvent(
            id = "global_era_smartphones",
            yearStart = 2009,
            yearEnd = 2023,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_smartphones",
            detailKey = "world_d_global_smartphones",
            eraTitleKey = "world_era_smartphone_rush",
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.15f, WorldJobSector.MEDIA_CREATOR to 0.12f),
            weight = 1.5f,
            priorityEra = true
        ),
        WorldEvent(
            id = "global_era_ai_tools",
            yearStart = 2024,
            yearEnd = 2042,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_ai_tools",
            detailKey = "world_d_global_ai_tools",
            eraTitleKey = "world_era_ai_shift",
            inflationDelta = -0.02f,
            sectorJobBias = mapOf(
                WorldJobSector.TECH to 0.18f,
                WorldJobSector.HEALTHCARE to 0.06f,
                WorldJobSector.SERVICES_HOSPITALITY to -0.05f
            ),
            weight = 1.7f,
            priorityEra = true
        ),
        WorldEvent(
            id = "global_era_clean_grid",
            yearStart = 2032,
            yearEnd = 2060,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_clean_grid",
            detailKey = "world_d_global_clean_grid",
            eraTitleKey = "world_era_clean_energy",
            inflationDelta = -0.04f,
            vehiclePriceDelta = -0.06f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.10f, WorldJobSector.TECH to 0.10f),
            moodDelta = 1,
            weight = 1.5f,
            priorityEra = true
        ),
        WorldEvent(
            id = "global_era_bio_frontier",
            yearStart = 2046,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_bio_frontier",
            detailKey = "world_d_global_bio_frontier",
            eraTitleKey = "world_era_bio_frontier",
            healthRiskDelta = -0.10f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.16f, WorldJobSector.TECH to 0.12f),
            moodDelta = 2,
            weight = 1.6f,
            priorityEra = true
        ),
        WorldEvent(
            id = "global_boom_trade",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_global_trade_boom",
            detailKey = "world_d_global_trade_boom",
            linkedClimateBias = EconomicClimate.BOOM,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.10f, WorldJobSector.TRADES_TRANSIT to 0.08f),
            propertyPriceDelta = 0.08f,
            moodDelta = 1
        ),
        WorldEvent(
            id = "global_bust_credit_chill",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_global_credit_chill",
            detailKey = "world_d_global_credit_chill",
            linkedClimateBias = EconomicClimate.RECESSION,
            inflationDelta = -0.03f,
            propertyPriceDelta = -0.10f,
            vehiclePriceDelta = -0.08f,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to -0.12f, WorldJobSector.SERVICES_HOSPITALITY to -0.06f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "global_inflation_shipping",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_global_shipping_squeeze",
            detailKey = "world_d_global_shipping_squeeze",
            linkedClimateBias = EconomicClimate.INFLATION_SURGE,
            inflationDelta = 0.12f,
            vehiclePriceDelta = 0.08f,
            moodDelta = -1
        ),
        WorldEvent(
            id = "global_climate_harvest_dip",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_global_harvest_dip",
            detailKey = "world_d_global_harvest_dip",
            inflationDelta = 0.08f,
            healthRiskDelta = 0.03f,
            moodDelta = -1
        ),
        WorldEvent(
            id = "global_energy_crude_jump",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.ENERGY_SHOCK,
            headlineKey = "world_h_global_fuel_jump",
            detailKey = "world_d_global_fuel_jump",
            linkedClimateBias = EconomicClimate.INFLATION_SURGE,
            inflationDelta = 0.10f,
            vehiclePriceDelta = -0.07f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to -0.05f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "global_power_storage_drop",
            yearStart = 2016,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.INFRASTRUCTURE_POWER,
            headlineKey = "world_h_global_battery_drop",
            detailKey = "world_d_global_battery_drop",
            inflationDelta = -0.05f,
            vehiclePriceDelta = -0.05f,
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.08f, WorldJobSector.TRADES_TRANSIT to 0.06f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "global_housing_yield_shift",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.HOUSING_CYCLE,
            headlineKey = "world_h_global_housing_cycle",
            detailKey = "world_d_global_housing_cycle",
            propertyPriceDelta = 0.14f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.06f, WorldJobSector.FINANCE to 0.05f)
        ),
        WorldEvent(
            id = "global_health_flu_wave",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.PUBLIC_HEALTH,
            headlineKey = "world_h_global_flu_wave",
            detailKey = "world_d_global_flu_wave",
            healthRiskDelta = 0.12f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.10f, WorldJobSector.SERVICES_HOSPITALITY to -0.05f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "global_health_clinic_push",
            yearStart = 1995,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.PUBLIC_HEALTH,
            headlineKey = "world_h_global_clinic_push",
            detailKey = "world_d_global_clinic_push",
            healthRiskDelta = -0.08f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.08f, WorldJobSector.PUBLIC_SERVICE to 0.05f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "global_strike_port_slowdown",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.LABOR_STRIKE,
            headlineKey = "world_h_global_port_strike",
            detailKey = "world_d_global_port_strike",
            inflationDelta = 0.07f,
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to -0.04f, WorldJobSector.PUBLIC_SERVICE to 0.04f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "global_election_civic_forum",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.ELECTION_SEASON,
            headlineKey = "world_h_global_election_forum",
            detailKey = "world_d_global_election_forum",
            sectorJobBias = mapOf(WorldJobSector.MEDIA_CREATOR to 0.08f, WorldJobSector.PUBLIC_SERVICE to 0.06f)
        ),
        WorldEvent(
            id = "global_remote_work_boom",
            yearStart = 2020,
            yearEnd = 2160,
            scope = WorldScope.GLOBAL,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_global_remote_work",
            detailKey = "world_d_global_remote_work",
            propertyPriceDelta = 0.06f,
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.12f, WorldJobSector.MEDIA_CREATOR to 0.09f),
            moodDelta = 1
        ),

        // === COUNTRY-SCOPED EVENTS (50) — EVERY 15 COUNTRIES COVERED ACROSS DECADES ===
        // --- Tech Eras (10) ---
        WorldEvent(
            id = "ce_sim_payg_boom",
            yearStart = 1994,
            yearEnd = 2008,
            scope = WorldScope.COUNTRY,
            scopedCountries = MOBILE_PIONEERS,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_sim_payg",
            detailKey = "world_d_ce_sim_payg",
            eraTitleKey = "world_era_feature_phones",
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to 0.07f, WorldJobSector.TRADES_TRANSIT to 0.05f),
            moodDelta = 1,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_dialup_desktop_wave",
            yearStart = 1990,
            yearEnd = 2005,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE + LATAM,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_dialup_wave",
            detailKey = "world_d_ce_dialup_wave",
            eraTitleKey = "world_era_early_web",
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.12f, WorldJobSector.FINANCE to 0.06f),
            moodDelta = 1,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_mobile_money_boom_af",
            yearStart = 2007,
            yearEnd = 2024,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_mobile_money_boom",
            detailKey = "world_d_ce_mobile_money_boom",
            eraTitleKey = "world_era_mobile_money_boom",
            linkedClimateBias = EconomicClimate.BOOM,
            inflationDelta = -0.03f,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.14f, WorldJobSector.SERVICES_HOSPITALITY to 0.10f),
            moodDelta = 2,
            weight = 1.8f,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_mobile_money_boom_qr",
            yearStart = 2012,
            yearEnd = 2027,
            scope = WorldScope.COUNTRY,
            scopedCountries = SOUTH_ASIA_SEA + LATAM,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_qr_wallet_boom",
            detailKey = "world_d_ce_qr_wallet_boom",
            eraTitleKey = "world_era_mobile_money_boom",
            linkedClimateBias = EconomicClimate.BOOM,
            inflationDelta = -0.02f,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.12f, WorldJobSector.SERVICES_HOSPITALITY to 0.10f),
            moodDelta = 2,
            weight = 1.7f,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_fintech_tap_era",
            yearStart = 2010,
            yearEnd = 2024,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_fintech_tap",
            detailKey = "world_d_ce_fintech_tap",
            eraTitleKey = "world_era_smartphone_rush",
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.14f, WorldJobSector.FINANCE to 0.08f, WorldJobSector.MEDIA_CREATOR to 0.08f),
            moodDelta = 1,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_local_cloud_hubs",
            yearStart = 2023,
            yearEnd = 2045,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + LATAM + SOUTH_ASIA_SEA,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_cloud_ai_hubs",
            detailKey = "world_d_ce_cloud_ai_hubs",
            eraTitleKey = "world_era_ai_shift",
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.18f, WorldJobSector.MEDIA_CREATOR to 0.08f),
            moodDelta = 1,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_robotics_lab_boom",
            yearStart = 2024,
            yearEnd = 2048,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_robotics_ai",
            detailKey = "world_d_ce_robotics_ai",
            eraTitleKey = "world_era_ai_shift",
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.18f, WorldJobSector.TRADES_TRANSIT to 0.06f, WorldJobSector.SERVICES_HOSPITALITY to -0.05f),
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_microgrid_tech_era",
            yearStart = 2031,
            yearEnd = 2065,
            scope = WorldScope.COUNTRY,
            scopedCountries = EMERGING_CORE,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_solar_microgrid",
            detailKey = "world_d_ce_solar_microgrid",
            eraTitleKey = "world_era_clean_energy",
            inflationDelta = -0.05f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.12f, WorldJobSector.TECH to 0.10f),
            moodDelta = 2,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_quantum_med_corridor",
            yearStart = 2040,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE + setOf("IN", "BR"),
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_biotech_corridor",
            detailKey = "world_d_ce_biotech_corridor",
            eraTitleKey = "world_era_bio_frontier",
            healthRiskDelta = -0.08f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.15f, WorldJobSector.TECH to 0.12f),
            moodDelta = 2,
            priorityEra = true
        ),
        WorldEvent(
            id = "ce_smart_agriculture_net",
            yearStart = 2036,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA + LATAM,
            category = WorldCategory.TECH_ERA,
            headlineKey = "world_h_ce_agritech_wave",
            detailKey = "world_d_ce_agritech_wave",
            eraTitleKey = "world_era_bio_frontier",
            inflationDelta = -0.06f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.10f, WorldJobSector.TECH to 0.08f),
            moodDelta = 1,
            priorityEra = true
        ),

        // --- Boom & Bust Cycles (9) ---
        WorldEvent(
            id = "ce_commodity_export_rally",
            yearStart = 1995,
            yearEnd = 2040,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + LATAM + setOf("ID"),
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_commodity_boom",
            detailKey = "world_d_ce_commodity_boom",
            linkedClimateBias = EconomicClimate.BOOM,
            propertyPriceDelta = 0.09f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.10f, WorldJobSector.FINANCE to 0.08f),
            moodDelta = 2
        ),
        WorldEvent(
            id = "ce_manufacturing_golden_run",
            yearStart = 1990,
            yearEnd = 2006,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_factory_expansion",
            detailKey = "world_d_ce_factory_expansion",
            linkedClimateBias = EconomicClimate.BOOM,
            vehiclePriceDelta = -0.04f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.12f, WorldJobSector.FINANCE to 0.06f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_textile_export_corridor",
            yearStart = 1994,
            yearEnd = 2035,
            scope = WorldScope.COUNTRY,
            scopedCountries = SOUTH_ASIA_SEA + setOf("EG"),
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_textile_exports",
            detailKey = "world_d_ce_textile_exports",
            linkedClimateBias = EconomicClimate.BOOM,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.11f, WorldJobSector.SERVICES_HOSPITALITY to 0.08f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_banking_freeze_slump",
            yearStart = 2007,
            yearEnd = 2022,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE + LATAM,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_credit_freeze",
            detailKey = "world_d_ce_credit_freeze",
            linkedClimateBias = EconomicClimate.RECESSION,
            propertyPriceDelta = -0.14f,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to -0.14f, WorldJobSector.TRADES_TRANSIT to -0.06f, WorldJobSector.PUBLIC_SERVICE to 0.05f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_currency_import_pinch",
            yearStart = 2014,
            yearEnd = 2045,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA + LATAM,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_import_pinch",
            detailKey = "world_d_ce_import_pinch",
            linkedClimateBias = EconomicClimate.INFLATION_SURGE,
            inflationDelta = 0.14f,
            vehiclePriceDelta = 0.12f,
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_consumer_retail_surge",
            yearStart = 2000,
            yearEnd = 2035,
            scope = WorldScope.COUNTRY,
            scopedCountries = EMERGING_CORE,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_retail_surge",
            detailKey = "world_d_ce_retail_surge",
            linkedClimateBias = EconomicClimate.BOOM,
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to 0.12f, WorldJobSector.MEDIA_CREATOR to 0.08f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_silver_care_expansion",
            yearStart = 2025,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_silver_care",
            detailKey = "world_d_ce_silver_care",
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.16f, WorldJobSector.SERVICES_HOSPITALITY to 0.07f),
            healthRiskDelta = -0.05f
        ),
        WorldEvent(
            id = "ce_civic_recession_relief",
            yearStart = 2028,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = ALL_COUNTRIES,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_smallbiz_grants",
            detailKey = "world_d_ce_smallbiz_grants",
            linkedClimateBias = EconomicClimate.STEADY,
            inflationDelta = -0.04f,
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to 0.08f, WorldJobSector.PUBLIC_SERVICE to 0.06f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_future_automation_dividend",
            yearStart = 2042,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = ALL_COUNTRIES,
            category = WorldCategory.BOOM_BUST,
            headlineKey = "world_h_ce_automation_dividend",
            detailKey = "world_d_ce_automation_dividend",
            inflationDelta = -0.06f,
            sectorJobBias = mapOf(WorldJobSector.MEDIA_CREATOR to 0.10f, WorldJobSector.TECH to 0.12f),
            moodDelta = 2
        ),

        // --- Droughts, Monsoons & Floods (7) ---
        WorldEvent(
            id = "ce_savannah_dry_season",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA,
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_prolonged_drought",
            detailKey = "world_d_ce_prolonged_drought",
            inflationDelta = 0.11f,
            healthRiskDelta = 0.06f,
            sectorJobBias = mapOf(WorldJobSector.PUBLIC_SERVICE to 0.05f, WorldJobSector.TRADES_TRANSIT to -0.04f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_monsoon_flood_strain",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = SOUTH_ASIA_SEA,
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_monsoon_floods",
            detailKey = "world_d_ce_monsoon_floods",
            inflationDelta = 0.09f,
            healthRiskDelta = 0.08f,
            vehiclePriceDelta = 0.05f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.07f, WorldJobSector.TRADES_TRANSIT to 0.05f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_basin_heat_drought",
            yearStart = 1992,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AMERICAS,
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_basin_drought",
            detailKey = "world_d_ce_basin_drought",
            inflationDelta = 0.08f,
            healthRiskDelta = 0.04f,
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_river_flood_storm",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = EUROPE_JP,
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_river_floods",
            detailKey = "world_d_ce_river_floods",
            propertyPriceDelta = -0.05f,
            healthRiskDelta = 0.05f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.08f, WorldJobSector.PUBLIC_SERVICE to 0.05f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_bumper_harvest_rain",
            yearStart = 1998,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA + LATAM,
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_bumper_harvest",
            detailKey = "world_d_ce_bumper_harvest",
            inflationDelta = -0.07f,
            healthRiskDelta = -0.04f,
            moodDelta = 2
        ),
        WorldEvent(
            id = "ce_winter_freeze_storms",
            yearStart = 1995,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = setOf("US", "CA", "GB", "FR", "DE", "JP"),
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_freeze_gales",
            detailKey = "world_d_ce_freeze_gales",
            inflationDelta = 0.06f,
            healthRiskDelta = 0.06f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.07f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_sponge_city_parks",
            yearStart = 2029,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = setOf("ID", "PH", "IN", "BR", "MX", "KE", "NG"),
            category = WorldCategory.CLIMATE_WEATHER,
            headlineKey = "world_h_ce_flood_parks",
            detailKey = "world_d_ce_flood_parks",
            healthRiskDelta = -0.06f,
            propertyPriceDelta = 0.05f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.07f),
            moodDelta = 1
        ),

        // --- Fuel Shocks & Power Outages (9) ---
        WorldEvent(
            id = "ce_fuel_tariff_spike_af",
            yearStart = 1990,
            yearEnd = 2050,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA,
            category = WorldCategory.ENERGY_SHOCK,
            headlineKey = "world_h_ce_pump_shock",
            detailKey = "world_d_ce_pump_shock",
            inflationDelta = 0.13f,
            vehiclePriceDelta = -0.06f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to -0.05f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_diesel_freight_shock",
            yearStart = 1990,
            yearEnd = 2050,
            scope = WorldScope.COUNTRY,
            scopedCountries = AMERICAS + EUROPE_JP,
            category = WorldCategory.ENERGY_SHOCK,
            headlineKey = "world_h_ce_diesel_surge",
            detailKey = "world_d_ce_diesel_surge",
            inflationDelta = 0.11f,
            vehiclePriceDelta = -0.08f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to -0.04f, WorldJobSector.TECH to 0.05f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_maritime_fuel_crunch",
            yearStart = 1995,
            yearEnd = 2055,
            scope = WorldScope.COUNTRY,
            scopedCountries = SOUTH_ASIA_SEA,
            category = WorldCategory.ENERGY_SHOCK,
            headlineKey = "world_h_ce_commuter_fuel_hike",
            detailKey = "world_d_ce_commuter_fuel_hike",
            inflationDelta = 0.12f,
            vehiclePriceDelta = -0.06f,
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_ev_transit_discount",
            yearStart = 2026,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = EUROPE_JP + setOf("US", "CA", "KE", "IN", "BR"),
            category = WorldCategory.ENERGY_SHOCK,
            headlineKey = "world_h_ce_ev_rebates",
            detailKey = "world_d_ce_ev_rebates",
            inflationDelta = -0.05f,
            vehiclePriceDelta = -0.07f,
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.08f, WorldJobSector.TRADES_TRANSIT to 0.07f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_grid_load_shedding",
            yearStart = 1998,
            yearEnd = 2042,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA,
            category = WorldCategory.INFRASTRUCTURE_POWER,
            headlineKey = "world_h_ce_power_outages",
            detailKey = "world_d_ce_power_outages",
            inflationDelta = 0.06f,
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to -0.06f, WorldJobSector.TRADES_TRANSIT to 0.08f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_peak_grid_brownouts",
            yearStart = 2000,
            yearEnd = 2045,
            scope = WorldScope.COUNTRY,
            scopedCountries = AMERICAS + EUROPE_JP,
            category = WorldCategory.INFRASTRUCTURE_POWER,
            headlineKey = "world_h_ce_grid_brownouts",
            detailKey = "world_d_ce_grid_brownouts",
            inflationDelta = 0.05f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.08f, WorldJobSector.TECH to 0.04f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_solar_rooftop_wave",
            yearStart = 2022,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA + LATAM,
            category = WorldCategory.INFRASTRUCTURE_POWER,
            headlineKey = "world_h_ce_rooftop_solar",
            detailKey = "world_d_ce_rooftop_solar",
            inflationDelta = -0.05f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.10f, WorldJobSector.TECH to 0.08f),
            moodDelta = 2
        ),
        WorldEvent(
            id = "ce_metro_rail_upgrade",
            yearStart = 2015,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE + LATAM,
            category = WorldCategory.INFRASTRUCTURE_POWER,
            headlineKey = "world_h_ce_rail_modernization",
            detailKey = "world_d_ce_rail_modernization",
            propertyPriceDelta = 0.08f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.10f, WorldJobSector.PUBLIC_SERVICE to 0.05f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_fusion_substation_test",
            yearStart = 2044,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = ALL_COUNTRIES,
            category = WorldCategory.INFRASTRUCTURE_POWER,
            headlineKey = "world_h_ce_nextgen_grid",
            detailKey = "world_d_ce_nextgen_grid",
            inflationDelta = -0.07f,
            sectorJobBias = mapOf(WorldJobSector.TECH to 0.12f, WorldJobSector.TRADES_TRANSIT to 0.08f),
            moodDelta = 2
        ),

        // --- Housing Booms & Public Health & Strikes & Civic Elections (15) ---
        WorldEvent(
            id = "ce_urban_housing_boom_em",
            yearStart = 2005,
            yearEnd = 2050,
            scope = WorldScope.COUNTRY,
            scopedCountries = EMERGING_CORE,
            category = WorldCategory.HOUSING_CYCLE,
            headlineKey = "world_h_ce_periurban_boom",
            detailKey = "world_d_ce_periurban_boom",
            propertyPriceDelta = 0.22f,
            inflationDelta = 0.05f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.12f, WorldJobSector.FINANCE to 0.06f)
        ),
        WorldEvent(
            id = "ce_metro_rent_squeeze",
            yearStart = 2010,
            yearEnd = 2055,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE,
            category = WorldCategory.HOUSING_CYCLE,
            headlineKey = "world_h_ce_rent_squeeze",
            detailKey = "world_d_ce_rent_squeeze",
            propertyPriceDelta = 0.25f,
            inflationDelta = 0.09f,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.06f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_rate_cooldown_housing",
            yearStart = 1991,
            yearEnd = 2015,
            scope = WorldScope.COUNTRY,
            scopedCountries = EUROPE_JP + AMERICAS,
            category = WorldCategory.HOUSING_CYCLE,
            headlineKey = "world_h_ce_mortgage_dip",
            detailKey = "world_d_ce_mortgage_dip",
            propertyPriceDelta = -0.10f,
            sectorJobBias = mapOf(WorldJobSector.FINANCE to 0.05f, WorldJobSector.TRADES_TRANSIT to 0.05f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_prefab_housing_act",
            yearStart = 2028,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = ALL_COUNTRIES,
            category = WorldCategory.HOUSING_CYCLE,
            headlineKey = "world_h_ce_modular_homes",
            detailKey = "world_d_ce_modular_homes",
            propertyPriceDelta = -0.09f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to 0.11f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_clinic_vaccine_drive",
            yearStart = 1990,
            yearEnd = 2045,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA + LATAM,
            category = WorldCategory.PUBLIC_HEALTH,
            headlineKey = "world_h_ce_clinic_outreach",
            detailKey = "world_d_ce_clinic_outreach",
            healthRiskDelta = -0.10f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.12f, WorldJobSector.PUBLIC_SERVICE to 0.06f),
            moodDelta = 2
        ),
        WorldEvent(
            id = "ce_respiratory_health_wave",
            yearStart = 2002,
            yearEnd = 2050,
            scope = WorldScope.COUNTRY,
            scopedCountries = G7_CORE + LATAM,
            category = WorldCategory.PUBLIC_HEALTH,
            headlineKey = "world_h_ce_winter_health_wave",
            detailKey = "world_d_ce_winter_health_wave",
            healthRiskDelta = 0.14f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.14f, WorldJobSector.SERVICES_HOSPITALITY to -0.06f),
            moodDelta = -2
        ),
        WorldEvent(
            id = "ce_telehealth_checkups_wave",
            yearStart = 2022,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = ALL_COUNTRIES,
            category = WorldCategory.PUBLIC_HEALTH,
            headlineKey = "world_h_ce_telehealth_wave",
            detailKey = "world_d_ce_telehealth_wave",
            healthRiskDelta = -0.08f,
            sectorJobBias = mapOf(WorldJobSector.HEALTHCARE to 0.10f, WorldJobSector.TECH to 0.06f),
            moodDelta = 1
        ),
        WorldEvent(
            id = "ce_clean_water_initiative",
            yearStart = 2020,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA + SOUTH_ASIA_SEA,
            category = WorldCategory.PUBLIC_HEALTH,
            headlineKey = "world_h_ce_clean_water",
            detailKey = "world_d_ce_clean_water",
            healthRiskDelta = -0.09f,
            sectorJobBias = mapOf(WorldJobSector.PUBLIC_SERVICE to 0.08f, WorldJobSector.HEALTHCARE to 0.06f),
            moodDelta = 2
        ),
        WorldEvent(
            id = "ce_rail_bus_union_strike",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = EUROPE_JP + AFRICA,
            category = WorldCategory.LABOR_STRIKE,
            headlineKey = "world_h_ce_transit_strike",
            detailKey = "world_d_ce_transit_strike",
            inflationDelta = 0.06f,
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to -0.05f, WorldJobSector.PUBLIC_SERVICE to 0.04f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_dock_warehouse_strike",
            yearStart = 1992,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AMERICAS + SOUTH_ASIA_SEA,
            category = WorldCategory.LABOR_STRIKE,
            headlineKey = "world_h_ce_factory_strike",
            detailKey = "world_d_ce_factory_strike",
            inflationDelta = 0.07f,
            vehiclePriceDelta = 0.06f,
            sectorJobBias = mapOf(WorldJobSector.TRADES_TRANSIT to -0.05f),
            moodDelta = -1
        ),
        WorldEvent(
            id = "ce_four_day_work_pilot",
            yearStart = 2029,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = EUROPE_JP + AMERICAS + setOf("ZA", "NG"),
            category = WorldCategory.LABOR_STRIKE,
            headlineKey = "world_h_ce_four_day_pilot",
            detailKey = "world_d_ce_four_day_pilot",
            sectorJobBias = mapOf(WorldJobSector.SERVICES_HOSPITALITY to 0.08f, WorldJobSector.MEDIA_CREATOR to 0.07f),
            moodDelta = 2
        ),
        WorldEvent(
            id = "ce_election_season_af",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AFRICA,
            category = WorldCategory.ELECTION_SEASON,
            headlineKey = "world_h_ce_civic_election_season",
            detailKey = "world_d_ce_civic_election_season",
            sectorJobBias = mapOf(WorldJobSector.PUBLIC_SERVICE to 0.09f, WorldJobSector.MEDIA_CREATOR to 0.09f)
        ),
        WorldEvent(
            id = "ce_election_season_am",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = AMERICAS,
            category = WorldCategory.ELECTION_SEASON,
            headlineKey = "world_h_ce_civic_ballot_budget",
            detailKey = "world_d_ce_civic_ballot_budget",
            sectorJobBias = mapOf(WorldJobSector.MEDIA_CREATOR to 0.08f, WorldJobSector.PUBLIC_SERVICE to 0.08f)
        ),
        WorldEvent(
            id = "ce_election_season_eu_jp",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = EUROPE_JP,
            category = WorldCategory.ELECTION_SEASON,
            headlineKey = "world_h_ce_parliament_election",
            detailKey = "world_d_ce_parliament_election",
            sectorJobBias = mapOf(WorldJobSector.PUBLIC_SERVICE to 0.08f, WorldJobSector.MEDIA_CREATOR to 0.07f)
        ),
        WorldEvent(
            id = "ce_election_season_asia",
            yearStart = 1990,
            yearEnd = 2160,
            scope = WorldScope.COUNTRY,
            scopedCountries = SOUTH_ASIA_SEA,
            category = WorldCategory.ELECTION_SEASON,
            headlineKey = "world_h_ce_national_vote",
            detailKey = "world_d_ce_national_vote",
            sectorJobBias = mapOf(WorldJobSector.PUBLIC_SERVICE to 0.09f, WorldJobSector.MEDIA_CREATOR to 0.08f, WorldJobSector.TRADES_TRANSIT to 0.04f)
        )
    )

    fun scopedEventsForCountry(countryCode: String): List<WorldEvent> =
        ALL_EVENTS.filter { it.scope == WorldScope.COUNTRY && countryCode in it.scopedCountries }

    fun eligibleEventsFor(year: Int, countryCode: String): List<WorldEvent> =
        ALL_EVENTS.filter { it.matches(year, countryCode) }
}

/**
 * Pure-Kotlin world timeline simulation shaping inflation, asset prices, sector hiring,
 * health risk, mood, Era titles, and yearly headlines across decades and countries.
 *
 * Linked directly to [Character.economicState] (rather than running a duplicate economic cycle)
 * and exposed to [FinanceEngine], [CareerEngine], and [MortalityEngine] via [WorldModifierProvider].
 */
@Singleton
class WorldEngine(
    var worldEnabled: Boolean = true
) : WorldModifierProvider {

    @Inject
    constructor() : this(worldEnabled = true)

    override fun modifiersFor(character: Character): WorldModifiersReadOnly {
        if (!worldEnabled || !character.worldState.enabled) return WorldModifiers.NEUTRAL
        return character.worldState.modifiers
    }

    /**
     * Initializes [WorldState] for a newborn or migrated character in calendar [birthYear]
     * under [eraPreset] using deterministic [rng].
     */
    fun initialWorldState(
        birthYear: Int,
        countryCode: String,
        eraPreset: WorldEraPreset = WorldEraPreset.TODAY,
        rng: GameRandom = GameRandom.seeded(birthYear.toLong()),
        enabledOverride: Boolean? = null
    ): WorldState {
        val activeEnabled = enabledOverride ?: worldEnabled
        if (!activeEnabled) {
            return WorldState(enabled = false, eraPreset = eraPreset)
        }
        val picks = pickEventsForYear(
            year = birthYear,
            countryCode = countryCode,
            previousActiveIds = emptyList(),
            rng = rng,
            maxHeadlines = 1
        )
        val eraTitle = resolveEraTitleKey(birthYear, countryCode, picks)
        val mods = synthesizeModifiers(picks)
        val headlines = picks.map { it.toHeadline(birthYear, countryCode, eraTitle) }
        return WorldState(
            enabled = true,
            eraPreset = eraPreset,
            activeEraTitleKey = eraTitle,
            activeEventIds = picks.map { it.id },
            modifiers = mods,
            recentHeadlines = headlines
        )
    }

    /**
     * Advances the world layer by one calendar year during [GameEngine.ageUp].
     * Reads [Character.economicState] climate when blending macro pressure (no duplicate cycle),
     * rolls 1–2 non-repeating headlines, clamps active modifiers, and applies bounded mood impact.
     */
    fun tickYear(
        character: Character,
        rng: GameRandom,
        worldEnabledOverride: Boolean? = null
    ): Character {
        val activeEnabled = worldEnabledOverride ?: (worldEnabled && character.worldState.enabled)
        if (!activeEnabled) {
            return character.copy(
                worldState = character.worldState.copy(
                    enabled = false,
                    modifiers = WorldModifiers.NEUTRAL
                )
            )
        }

        val year = character.currentCalendarYear()
        val desiredCount = if (character.age < 6) 1 else WorldStateCap.MAX_HEADLINES_PER_YEAR
        val picks = pickEventsForYear(
            year = year,
            countryCode = character.countryCode,
            previousActiveIds = character.worldState.activeEventIds,
            rng = rng,
            maxHeadlines = desiredCount
        )
        val eraTitle = resolveEraTitleKey(year, character.countryCode, picks)
        val climateAligned = blendWithEconomicClimate(
            base = synthesizeModifiers(picks),
            climate = character.economicState.climate
        )
        val newHeadlines = picks.map { it.toHeadline(year, character.countryCode, eraTitle) }
        val combinedHistory = (newHeadlines + character.worldState.recentHeadlines)
            .distinctBy { "${it.id}_${it.year}" }
            .take(WorldStateCap.MAX_HEADLINES)

        val updatedWorld = character.worldState.copy(
            enabled = true,
            activeEraTitleKey = eraTitle,
            activeEventIds = picks.map { it.id },
            modifiers = climateAligned,
            recentHeadlines = combinedHistory
        )

        val applyMoodShift = character.age >= 3 && climateAligned.moodDelta != 0
        val nextHappiness = if (applyMoodShift) {
            clampStat(character.stats.happiness + climateAligned.moodDelta)
        } else {
            character.stats.happiness
        }
        val headlineLog = newHeadlines.firstOrNull()?.let { primary ->
            if (character.age >= 12) {
                EventLogCap.prepend(
                    character.eventLog,
                    "World watch ($year): ${headlineLogSummary(primary)}"
                )
            } else {
                character.eventLog
            }
        } ?: character.eventLog

        return character.copy(
            stats = character.stats.copy(happiness = nextHappiness),
            worldState = updatedWorld,
            eventLog = headlineLog
        )
    }

    /** Returns an optional macro-economic climate hint from the active world events, or null. */
    fun resolveClimateBias(character: Character, rng: GameRandom): EconomicClimate? {
        if (!worldEnabled || !character.worldState.enabled) return null
        val activeEvents = WorldCatalog.ALL_EVENTS.filter { it.id in character.worldState.activeEventIds }
        val biases = activeEvents.mapNotNull { it.linkedClimateBias }
        if (biases.isEmpty()) return null
        return if (rng.nextFloat() < 0.45f) biases[rng.nextInt(biases.size)] else null
    }

    /** Returns the active era string resource key (`world_era_*`) if world layer is enabled. */
    fun resolveActiveEraTitleKey(character: Character): String? {
        if (!worldEnabled || !character.worldState.enabled) return null
        return character.worldState.activeEraTitleKey
            ?: resolveEraTitleKey(character.currentCalendarYear(), character.countryCode, emptyList())
    }

    private fun pickEventsForYear(
        year: Int,
        countryCode: String,
        previousActiveIds: List<String>,
        rng: GameRandom,
        maxHeadlines: Int
    ): List<WorldEvent> {
        val eligible = WorldCatalog.eligibleEventsFor(year, countryCode)
        if (eligible.isEmpty()) return emptyList()

        val previousSet = previousActiveIds.toSet()
        // Prefer rotating non-era events so headlines stay fresh year after year.
        val freshPool = eligible.filterNot { it.id in previousSet && !it.priorityEra }
            .ifEmpty { eligible }

        val first = weightedPick(freshPool, rng) ?: return emptyList()
        if (maxHeadlines <= 1 || freshPool.size <= 1) return listOf(first)

        val remainingPool = freshPool.filterNot {
            it.id == first.id || (it.category == first.category && freshPool.size > 4)
        }.ifEmpty { freshPool.filterNot { it.id == first.id } }

        // Prefer mixing global + country-scoped events when two headlines appear in one year.
        val complementary = remainingPool.filter { it.scope != first.scope }
            .ifEmpty { remainingPool }
        val second = weightedPick(complementary, rng)
        return listOfNotNull(first, second)
    }

    private fun weightedPick(pool: List<WorldEvent>, rng: GameRandom): WorldEvent? {
        if (pool.isEmpty()) return null
        val total = pool.sumOf { it.weight.toDouble().coerceAtLeast(0.1) }
        var roll = rng.nextDouble(0.0, total)
        for (ev in pool) {
            roll -= ev.weight.toDouble().coerceAtLeast(0.1)
            if (roll <= 0.0) return ev
        }
        return pool.last()
    }

    private fun resolveEraTitleKey(
        year: Int,
        countryCode: String,
        picks: List<WorldEvent>
    ): String {
        val pickedEra = picks.firstOrNull { !it.eraTitleKey.isNullOrBlank() }?.eraTitleKey
        if (pickedEra != null) return pickedEra
        val matchingPriorityEra = WorldCatalog.ALL_EVENTS
            .filter { it.priorityEra && !it.eraTitleKey.isNullOrBlank() && it.matches(year, countryCode) }
            .maxByOrNull { event ->
                val scopeScore = if (event.scope == WorldScope.COUNTRY) 10 else 0
                val specificity = (100 - (event.yearEnd - event.yearStart)).coerceAtLeast(0)
                scopeScore + specificity
            }
        return matchingPriorityEra?.eraTitleKey ?: when {
            year < 2005 -> "world_era_feature_phones"
            year < 2018 -> "world_era_mobile_money_boom"
            year < 2024 -> "world_era_smartphone_rush"
            year < 2036 -> "world_era_ai_shift"
            year < 2050 -> "world_era_clean_energy"
            else -> "world_era_bio_frontier"
        }
    }

    private fun synthesizeModifiers(events: List<WorldEvent>): WorldModifiers {
        if (events.isEmpty()) return WorldModifiers.NEUTRAL
        var inflation = 1.0f
        var healthRisk = 1.0f
        var mood = 0
        var property = 1.0f
        var vehicle = 1.0f
        val sectorMap = mutableMapOf<WorldJobSector, Float>()

        events.forEach { ev ->
            inflation += ev.inflationDelta
            healthRisk += ev.healthRiskDelta
            mood += ev.moodDelta
            property += ev.propertyPriceDelta
            vehicle += ev.vehiclePriceDelta
            ev.sectorJobBias.forEach { (sector, delta) ->
                sectorMap[sector] = (sectorMap[sector] ?: 0f) + delta
            }
        }
        return WorldModifiers(
            inflationIndex = inflation,
            sectorJobBias = sectorMap,
            healthRiskMultiplier = healthRisk,
            moodDelta = mood,
            propertyPriceMultiplier = property,
            vehiclePriceMultiplier = vehicle
        ).clamped()
    }

    /** Links macro-climate feedback lightly without duplicating [FinanceEngine]'s economic state machine. */
    private fun blendWithEconomicClimate(
        base: WorldModifiers,
        climate: EconomicClimate
    ): WorldModifiers {
        val climateInflationBias = when (climate) {
            EconomicClimate.BOOM -> 0.02f
            EconomicClimate.INFLATION_SURGE -> 0.05f
            EconomicClimate.RECESSION -> -0.04f
            EconomicClimate.STEADY -> 0f
        }
        val climatePropertyBias = when (climate) {
            EconomicClimate.BOOM -> 0.04f
            EconomicClimate.RECESSION -> -0.04f
            EconomicClimate.INFLATION_SURGE -> 0.02f
            EconomicClimate.STEADY -> 0f
        }
        return base.copy(
            inflationIndex = base.inflationIndex + climateInflationBias,
            propertyPriceMultiplier = base.propertyPriceMultiplier + climatePropertyBias
        ).clamped()
    }

    private fun WorldEvent.toHeadline(
        year: Int,
        characterCountryCode: String,
        activeEraKey: String
    ): WorldHeadline = WorldHeadline(
        id = id,
        year = year,
        countryCode = if (scope == WorldScope.COUNTRY) characterCountryCode else null,
        scope = scope,
        category = category,
        headlineKey = headlineKey,
        detailKey = detailKey,
        eraTitleKey = eraTitleKey ?: activeEraKey,
        inflationIndex = (1.0f + inflationDelta).coerceIn(
            WorldModifiers.MIN_INFLATION_INDEX,
            WorldModifiers.MAX_INFLATION_INDEX
        ),
        propertyPriceMultiplier = (1.0f + propertyPriceDelta).coerceIn(
            WorldModifiers.MIN_PROPERTY_MULT,
            WorldModifiers.MAX_PROPERTY_MULT
        ),
        vehiclePriceMultiplier = (1.0f + vehiclePriceDelta).coerceIn(
            WorldModifiers.MIN_VEHICLE_MULT,
            WorldModifiers.MAX_VEHICLE_MULT
        ),
        healthRiskMultiplier = (1.0f + healthRiskDelta).coerceIn(
            WorldModifiers.MIN_HEALTH_RISK_MULT,
            WorldModifiers.MAX_HEALTH_RISK_MULT
        ),
        moodDelta = moodDelta.coerceIn(WorldModifiers.MIN_MOOD_DELTA, WorldModifiers.MAX_MOOD_DELTA),
        sectorJobBias = sectorJobBias
    )

    private fun headlineLogSummary(headline: WorldHeadline): String {
        val raw = headline.headlineKey
            .removePrefix("world_h_ce_")
            .removePrefix("world_h_global_")
            .removePrefix("world_h_")
            .replace('_', ' ')
            .replaceFirstChar { it.uppercase() }
        val pctCost = ((headline.inflationIndex - 1.0f) * 100f).roundToInt()
        return if (pctCost != 0) "$raw (cost drift ${if (pctCost > 0) "+" else ""}$pctCost%)" else raw
    }
}
