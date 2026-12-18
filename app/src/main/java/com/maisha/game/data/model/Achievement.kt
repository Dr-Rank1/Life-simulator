// app/src/main/java/com/maisha/game/data/model/Achievement.kt
package com.maisha.game.data.model

import androidx.annotation.StringRes

enum class RarityTier {
    COMMON,
    UNCOMMON,
    RARE,
    EPIC,
    LEGENDARY
}

data class Achievement(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val category: AchievementCategory,
    val iconName: String,
    val rarity: RarityTier = RarityTier.COMMON
)

enum class AchievementCategory {
    CAREER,
    EDUCATION,
    FAMILY,
    WEALTH,
    LONGEVITY,
    MISCHIEF,
    WORLDLY
}

data class AchievementProgress(
    val achievementId: String,
    val unlocked: Boolean = false,
    val unlockedAt: Long? = null
)
