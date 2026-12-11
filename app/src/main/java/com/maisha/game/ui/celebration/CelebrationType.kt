// app/src/main/java/com/maisha/game/ui/celebration/CelebrationType.kt
package com.maisha.game.ui.celebration

/** Visual intensity tier for celebrations — confetti reserved strictly for major milestones. */
enum class CelebrationScale {
    SMALL_SPARKLE,
    FULL_CONFETTI
}

enum class CelebrationType {
    MARRIAGE,
    CHILD_BORN,
    ACHIEVEMENT,
    GRADUATION,
    PROMOTION,
    YEAR_QUEST,
    AGE_MILESTONE_18,
    AGE_MILESTONE_50,
    AGE_MILESTONE_75,
    AGE_MILESTONE_100,
    LIFE_MILESTONE,
    BUCKET_LIST,
    FAME_TIER,
    STAT_MILESTONE
}

/**
 * Scales visual celebration weight: life milestones & unlocked achievements earn full confetti,
 * while progression/stat milestones render a compact non-blocking sparkle badge.
 */
fun CelebrationType.celebrationScale(): CelebrationScale = when (this) {
    CelebrationType.PROMOTION,
    CelebrationType.YEAR_QUEST,
    CelebrationType.BUCKET_LIST,
    CelebrationType.FAME_TIER,
    CelebrationType.STAT_MILESTONE -> CelebrationScale.SMALL_SPARKLE

    CelebrationType.MARRIAGE,
    CelebrationType.CHILD_BORN,
    CelebrationType.ACHIEVEMENT,
    CelebrationType.GRADUATION,
    CelebrationType.AGE_MILESTONE_18,
    CelebrationType.AGE_MILESTONE_50,
    CelebrationType.AGE_MILESTONE_75,
    CelebrationType.AGE_MILESTONE_100,
    CelebrationType.LIFE_MILESTONE -> CelebrationScale.FULL_CONFETTI
}
