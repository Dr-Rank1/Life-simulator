package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/** Outer shield silhouette seeded by surname & generation progression. */
@Serializable
enum class CrestShieldShape {
    HEATER,
    CLASSIC,
    DIAMOND,
    ROUNDEL
}

/** Field division pattern rendered inside the family heraldic crest. */
@Serializable
enum class CrestDivision {
    PER_PALE,
    CHEVRON,
    QUARTERED,
    SALTIRE,
    BANDED
}

/** Central heraldic charge driven by dominant family traits and archetype. */
@Serializable
enum class CrestCharge {
    STAR_BOOK,
    COMPASS,
    OLIVE_BRANCH,
    CROWN_LION,
    WHEAT_SHEAF,
    NORTH_STAR
}

/**
 * Deterministic Canvas specification for a dynasty's heraldic crest, computed from
 * surname, dominant traits, and generation count (`1..6+` visual evolution tiers).
 */
@Immutable
@Serializable
data class FamilyCrestSpec(
    val surname: String,
    val generationCount: Int,
    val shieldShape: CrestShieldShape,
    val division: CrestDivision,
    val primaryCharge: CrestCharge,
    val secondaryCharge: CrestCharge? = null,
    val primaryColorArgb: Long,
    val secondaryColorArgb: Long,
    val accentGoldArgb: Long,
    val evolutionTier: Int,
    val tierKey: String
)

/**
 * Passive generational buffs granted by rare or antique [AssetType.HEIRLOOM] items.
 * Stacked totals are tightly capped in [com.maisha.game.data.HeirloomLoreCatalog].
 */
@Immutable
@Serializable
data class HeirloomBuff(
    val luckNudge: Float = 0f,
    val studySmartsBonus: Int = 0,
    val studyGpaBonus: Float = 0f,
    val careerBonus: Float = 0f,
    val relationshipDecayDelta: Int = 0,
    val healthRiskDelta: Float = 0f,
    val livingExpenseDelta: Float = 0f,
    val standingBonus: Int = 0
)

/** Lore, buff, and provenance metadata for one catalog heirloom item. */
@Immutable
data class HeirloomSpec(
    val catalogId: String,
    val storyKey: String,
    val buffKey: String,
    val buff: HeirloomBuff
)

/** Purchaseable/unlockable generational buff bought with Legacy Points after deaths (max 3 active). */
@Immutable
data class FamilyPerk(
    val id: String,
    val costPoints: Int,
    val nameKey: String,
    val descKey: String,
    val summaryKey: String,
    val starterMoneyKenya: Int = 0,
    val starterTrustKenya: Int = 0,
    val smartsBonus: Int = 0,
    val healthBonus: Int = 0,
    val happinessBonus: Int = 0,
    val looksBonus: Int = 0,
    val standingBonus: Int = 0,
    val gpaBonus: Float = 0f,
    val careerBonus: Float = 0f,
    val relationshipDecayDelta: Int = 0,
    val healthRiskDelta: Float = 0f,
    val assetUpkeepMultiplierDelta: Float = 0f,
    val estateTaxReliefPercent: Int = 0,
    val tuitionDiscountFraction: Float = 0f,
    val heirloomAppreciationBonus: Float = 0f
)
