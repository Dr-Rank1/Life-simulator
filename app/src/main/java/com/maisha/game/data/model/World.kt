package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/** Geographic reach of a [WorldEvent]. */
@Serializable
enum class WorldScope {
    GLOBAL,
    COUNTRY
}

/** Career sector bucket used to bias hiring and job demand from active world trends. */
@Serializable
enum class WorldJobSector {
    TECH,
    HEALTHCARE,
    FINANCE,
    TRADES_TRANSIT,
    SERVICES_HOSPITALITY,
    PUBLIC_SERVICE,
    MEDIA_CREATOR
}

/** Thematic families of fictional, timeless-to-future world headlines and cycles. */
@Serializable
enum class WorldCategory {
    TECH_ERA,
    BOOM_BUST,
    CLIMATE_WEATHER,
    ENERGY_SHOCK,
    INFRASTRUCTURE_POWER,
    HOUSING_CYCLE,
    PUBLIC_HEALTH,
    LABOR_STRIKE,
    ELECTION_SEASON
}

/** Starting historical or forward calendar era preset selectable at character creation. */
@Serializable
enum class WorldEraPreset {
    BORN_1990,
    TODAY,
    NEAR_FUTURE;

    /** Resolves concrete calendar birth year relative to [currentCalendarYear]. */
    fun resolveBirthYear(currentCalendarYear: Int): Int = when (this) {
        BORN_1990 -> 1990
        TODAY -> currentCalendarYear
        NEAR_FUTURE -> currentCalendarYear + 12
    }
}

/**
 * Single read-only interface exposing bounded world-layer multipliers and sector hiring biases
 * to [com.maisha.game.domain.FinanceEngine], [com.maisha.game.domain.CareerEngine],
 * and [com.maisha.game.domain.MortalityEngine].
 */
interface WorldModifiersReadOnly {
    val inflationIndex: Float
    val sectorJobBias: Map<WorldJobSector, Float>
    val healthRiskMultiplier: Float
    val moodDelta: Int
    val propertyPriceMultiplier: Float
    val vehiclePriceMultiplier: Float

    fun sectorBias(sector: WorldJobSector): Float =
        sectorJobBias[sector]?.coerceIn(WorldModifiers.MIN_SECTOR_BIAS, WorldModifiers.MAX_SECTOR_BIAS) ?: 0f

    fun isNeutral(): Boolean =
        inflationIndex == 1.0f &&
            sectorJobBias.isEmpty() &&
            healthRiskMultiplier == 1.0f &&
            moodDelta == 0 &&
            propertyPriceMultiplier == 1.0f &&
            vehiclePriceMultiplier == 1.0f
}

/** Read-only provider bridge allowing domain engines to stay decoupled from [WorldEngine] internals. */
fun interface WorldModifierProvider {
    fun modifiersFor(character: Character): WorldModifiersReadOnly
}

/** Default pass-through provider reading persisted [Character.activeWorldModifiers]. */
object DefaultWorldModifierProvider : WorldModifierProvider {
    override fun modifiersFor(character: Character): WorldModifiersReadOnly =
        character.activeWorldModifiers()
}

/** Bounded, serializable snapshot of world modifiers active for a character's current year. */
@Immutable
@Serializable
data class WorldModifiers(
    override val inflationIndex: Float = 1.0f,
    override val sectorJobBias: Map<WorldJobSector, Float> = emptyMap(),
    override val healthRiskMultiplier: Float = 1.0f,
    override val moodDelta: Int = 0,
    override val propertyPriceMultiplier: Float = 1.0f,
    override val vehiclePriceMultiplier: Float = 1.0f
) : WorldModifiersReadOnly {

    /** Enforces strict global bounds so stacked events never break economy or mortality balance. */
    fun clamped(): WorldModifiers = copy(
        inflationIndex = inflationIndex.coerceIn(MIN_INFLATION_INDEX, MAX_INFLATION_INDEX),
        sectorJobBias = sectorJobBias.mapValues { (_, v) ->
            v.coerceIn(MIN_SECTOR_BIAS, MAX_SECTOR_BIAS)
        }.filterValues { kotlin.math.abs(it) >= 0.005f },
        healthRiskMultiplier = healthRiskMultiplier.coerceIn(MIN_HEALTH_RISK_MULT, MAX_HEALTH_RISK_MULT),
        moodDelta = moodDelta.coerceIn(MIN_MOOD_DELTA, MAX_MOOD_DELTA),
        propertyPriceMultiplier = propertyPriceMultiplier.coerceIn(MIN_PROPERTY_MULT, MAX_PROPERTY_MULT),
        vehiclePriceMultiplier = vehiclePriceMultiplier.coerceIn(MIN_VEHICLE_MULT, MAX_VEHICLE_MULT)
    )

    companion object {
        const val MIN_INFLATION_INDEX = 0.85f
        const val MAX_INFLATION_INDEX = 1.35f
        const val MIN_SECTOR_BIAS = -0.25f
        const val MAX_SECTOR_BIAS = 0.30f
        const val MIN_HEALTH_RISK_MULT = 0.85f
        const val MAX_HEALTH_RISK_MULT = 1.30f
        const val MIN_MOOD_DELTA = -5
        const val MAX_MOOD_DELTA = 5
        const val MIN_PROPERTY_MULT = 0.75f
        const val MAX_PROPERTY_MULT = 1.45f
        const val MIN_VEHICLE_MULT = 0.80f
        const val MAX_VEHICLE_MULT = 1.35f

        val NEUTRAL = WorldModifiers()
    }
}

/** Persisted headline entry rendered on the Life Hub row and tappable detail sheet. */
@Immutable
@Serializable
data class WorldHeadline(
    val id: String,
    val year: Int,
    val countryCode: String? = null,
    val scope: WorldScope = WorldScope.GLOBAL,
    val category: WorldCategory = WorldCategory.BOOM_BUST,
    val headlineKey: String,
    val detailKey: String,
    val eraTitleKey: String? = null,
    val enrichmentLine: String? = null,
    val inflationIndex: Float = 1.0f,
    val propertyPriceMultiplier: Float = 1.0f,
    val vehiclePriceMultiplier: Float = 1.0f,
    val healthRiskMultiplier: Float = 1.0f,
    val moodDelta: Int = 0,
    val sectorJobBias: Map<WorldJobSector, Float> = emptyMap()
)

/** Authoring blueprint for one offline global or country-scoped world event. */
@Immutable
data class WorldEvent(
    val id: String,
    val yearStart: Int,
    val yearEnd: Int,
    val scope: WorldScope,
    val scopedCountries: Set<String> = emptySet(),
    val category: WorldCategory,
    val headlineKey: String,
    val detailKey: String,
    val eraTitleKey: String? = null,
    val linkedClimateBias: EconomicClimate? = null,
    val inflationDelta: Float = 0f,
    val sectorJobBias: Map<WorldJobSector, Float> = emptyMap(),
    val healthRiskDelta: Float = 0f,
    val moodDelta: Int = 0,
    val propertyPriceDelta: Float = 0f,
    val vehiclePriceDelta: Float = 0f,
    val weight: Float = 1.0f,
    val priorityEra: Boolean = false
) {
    init {
        require(yearEnd >= yearStart) { "WorldEvent $id has yearEnd < yearStart" }
        require(
            scope == WorldScope.GLOBAL && scopedCountries.isEmpty() ||
                scope == WorldScope.COUNTRY && scopedCountries.isNotEmpty()
        ) {
            "WorldEvent $id scope $scope does not match scopedCountries=$scopedCountries"
        }
    }

    fun matches(year: Int, countryCode: String): Boolean =
        year in yearStart..yearEnd &&
            (scope == WorldScope.GLOBAL || countryCode in scopedCountries || countryCode == "XX")
}

/** Persisted per-character world-layer snapshot (Prompt 18). */
@Immutable
@Serializable
data class WorldState(
    val enabled: Boolean = true,
    val eraPreset: WorldEraPreset = WorldEraPreset.TODAY,
    val activeEraTitleKey: String? = null,
    val activeEventIds: List<String> = emptyList(),
    val modifiers: WorldModifiers = WorldModifiers.NEUTRAL,
    val recentHeadlines: List<WorldHeadline> = emptyList()
)
