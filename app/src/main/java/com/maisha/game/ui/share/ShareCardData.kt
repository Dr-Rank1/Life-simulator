// app/src/main/java/com/maisha/game/ui/share/ShareCardData.kt (modified — 4 share templates, curves, highlights, dynasty)
package com.maisha.game.ui.share

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.AvatarOutfitStyle
import com.maisha.game.data.model.FamilyCrestSpec
import com.maisha.game.data.model.Person
import com.maisha.game.domain.DeathCause
import com.maisha.game.domain.LifeCurvePoint
import com.maisha.game.domain.LifeHighlight
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.MilestonePin

/**
 * Available `1080x1920` story share templates rendered offscreen via [com.maisha.game.util.ComposableToImage].
 */
enum class ShareCardTemplate {
    TOMBSTONE,
    LIFE_CURVE,
    HIGHLIGHTS,
    DYNASTY_TREE
}

@Immutable
data class ShareAchievementBadge(
    @StringRes val titleRes: Int,
    val emoji: String,
    val category: AchievementCategory
)

@Immutable
data class ShareCardData(
    val characterName: String,
    val avatarConfig: AvatarConfig,
    val birthYear: Int,
    val deathYear: Int,
    val ageAtDeath: Int,
    val countryCode: String = "XX",
    val deathCauseLabel: String,
    val topStatLabel: String,
    val topStatValue: Int,
    val netWorthFormatted: String,
    val careerHeadline: String,
    val careerJobId: String? = null,
    val topAssetType: AssetType? = null,
    val topAssetSummary: String? = null,
    val familySummary: String,
    val closestBondSummary: String = "",
    val legacySentence: String = "",
    val achievementBadges: List<ShareAchievementBadge>,
    val ribbon: LifeRibbon = LifeRibbon.MEDIOCRE,
    val epitaph: String = "",
    val legacyStamp: String = "",
    val generationNumber: Int = 1,
    val curvePoints: List<LifeCurvePoint> = emptyList(),
    val milestonePins: List<MilestonePin> = emptyList(),
    val highlights: List<LifeHighlight> = emptyList(),
    val ancestryHistory: List<AncestryEntry> = emptyList(),
    val keyFamilyMembers: List<Person> = emptyList(),
    val crestSpec: FamilyCrestSpec? = null,
    val frameId: String? = null,
    val backgroundPlateId: String? = null,
    val outfitStyle: AvatarOutfitStyle? = null,
    val deathCause: DeathCause = DeathCause.OLD_AGE,
    val yearsSinceDeath: Int = 0
)

object ShareCardDimensions {
    /** 9:16 portrait — optimized for Instagram/WhatsApp stories. */
    const val WIDTH_PX = 1080
    const val HEIGHT_PX = 1920
}
