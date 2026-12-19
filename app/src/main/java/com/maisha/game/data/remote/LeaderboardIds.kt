package com.maisha.game.data.remote

/**
 * Placeholder leaderboard IDs for Google Play Games Services.
 *
 * Replace these with real IDs from your Google Play Console once the
 * leaderboards have been configured.
 */
object LeaderboardIds {
    /** Highest net worth achieved */
    const val NET_WORTH = "CgkI_placeholder_networth"
    /** Longest life (oldest age reached) */
    const val LONGEST_LIFE = "CgkI_placeholder_longestlife"
    /** Most generations played */
    const val GENERATIONS = "CgkI_placeholder_generations"
    /** Highest happiness ever recorded */
    const val HAPPINESS = "CgkI_placeholder_happiness"
    /** Daily Life UTC challenge Life Score leaderboard */
    const val DAILY_LIFE = "CgkI_placeholder_dailylife"

    /** Cloud save snapshot name */
    const val SNAPSHOT_NAME = "maisha_life_save"

    fun isConfigured(leaderboardId: String): Boolean =
        leaderboardId.isNotBlank() && !leaderboardId.contains("placeholder", ignoreCase = true)

    fun anyConfigured(): Boolean = listOf(
        NET_WORTH,
        LONGEST_LIFE,
        GENERATIONS,
        HAPPINESS,
        DAILY_LIFE
    ).any(::isConfigured)
}
