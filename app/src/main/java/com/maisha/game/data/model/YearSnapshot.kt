package com.maisha.game.data.model

import kotlinx.serialization.Serializable

/**
 * End-of-year character state snapshot captured once per age-up.
 * Bounded to [com.maisha.game.domain.YearSnapshotCap.MAX_ENTRIES] entries on [Character].
 */
@Serializable
data class YearSnapshot(
    val age: Int,
    val netWorth: Int,
    val cash: Int,
    val health: Int,
    val happiness: Int,
    val smarts: Int
)
