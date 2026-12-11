// app/src/main/java/com/maisha/game/data/model/AncestryRecord.kt (new)
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * One deceased generation in a slot's legacy chain, stored in [Character.ancestryHistory].
 *
 * @property ageAtDeath Always set when built by [com.maisha.game.domain.LegacyEngine.buildAncestryEntry].
 * @property cause Human-readable death summary; nullable for forward-compatible records.
 */
@Immutable
@Serializable
data class AncestryEntry(
    val generationNumber: Int,
    val characterName: String,
    val countryCode: String,
    val relocatedTo: List<String> = emptyList(),
    val ageAtDeath: Int? = null,
    val cause: String? = null,
    val birthYear: Int = 0,
    val deathYear: Int = 0,
    val peakNetWorth: Int = 0,
    val finalNetWorth: Int = 0,
    val childrenCount: Int = 0,
    val headlineOccupation: String? = null,
    val dominantTraits: List<String> = emptyList(),
    val ribbonName: String? = null,
    val heirloomsHeldCount: Int = 0,
    val estateAssetsHeldCount: Int = 0
)
