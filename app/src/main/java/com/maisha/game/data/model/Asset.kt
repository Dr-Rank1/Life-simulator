// app/src/main/java/com/maisha/game/data/model/Asset.kt
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class AssetType {
    HOUSE,
    CAR,
    MOTORBIKE,
    BOAT,
    PRIVATE_JET,
    LAND,
    HEIRLOOM
}

/**
 * One ownership or stewardship event in an heirloom or family-estate asset's provenance chain.
 */
@Immutable
@Serializable
data class ProvenanceEntry(
    val generation: Int,
    val ownerName: String,
    val year: Int,
    val countryCode: String = "XX",
    val note: String = ""
)

object ProvenanceCap {
    const val MAX_ENTRIES = 20

    fun append(existing: List<ProvenanceEntry>, entry: ProvenanceEntry): List<ProvenanceEntry> =
        (existing + entry).takeLast(MAX_ENTRIES)
}

/**
 * Ownable property, vehicle, land plot, or generational heirloom.
 * [condition] affects [currentValue] via [com.maisha.game.domain.FinanceEngine.recalculateValue].
 * Heirlooms skip degradation and appreciate over time.
 * Assets flagged [isHeirloom] or [isFamilyEstate] are preserved across generations rather than liquidated on death.
 */
@Immutable
@Serializable
data class Asset(
    val id: String,
    /** [com.maisha.game.data.AssetCatalog] id when bought or granted; used for per-item art & lore. */
    val catalogId: String? = null,
    val type: AssetType,
    val name: String,
    val purchasePrice: Int,
    val currentValue: Int,
    val condition: Int = 100,
    val monthlyUpkeep: Int,
    val isHeirloom: Boolean = false,
    /** [Character.generationNumber] when this heirloom or estate entered the family. */
    val generationAcquired: Int = 1,
    /** True when this home or land plot is shared persistent family estate preserved across generations. */
    val isFamilyEstate: Boolean = false,
    /** Optional narrative note on the ancestral estate / farmstead history. */
    val familyHistoryNote: String = "",
    /** Chronological ownership provenance across generations. */
    val provenance: List<ProvenanceEntry> = emptyList(),
    /** True when this real-estate or land asset is leased to a tenant. */
    val isRentedOut: Boolean = false,
    /** Tenant satisfaction 0–100 when [isRentedOut]; null when vacant. */
    val tenantHappiness: Int? = null,
    /** Home upgrades (0–3): boosts value and tenant appeal. */
    val renovationLevel: Int = 0,
    /** Outstanding mortgage principal; 0 means fully owned. */
    val mortgageBalance: Int = 0,
    /** Fixed annual mortgage payment (principal + interest); 0 when no mortgage. */
    val annualMortgagePayment: Int = 0,
    /** Fixed annual mortgage interest rate (e.g. 0.08 for 8%). */
    val mortgageInterestRate: Double = 0.08,
    /** Preventative maintenance / servicing performed this year. */
    val servicedThisYear: Boolean = false,
    /** Parametric body/facade paint swatch index (0..7) chosen at purchase; -1 falls back deterministically. */
    val paintVariant: Int = -1
) {
    /** True when this asset stays in the family across generations instead of being liquidated on death. */
    fun isPreservedAcrossGenerations(): Boolean = isHeirloom || isFamilyEstate
}
