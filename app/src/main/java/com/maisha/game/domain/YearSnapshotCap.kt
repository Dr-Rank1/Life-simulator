package com.maisha.game.domain

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.data.model.computeCharacterNetWorth

/**
 * Bounds serialized [Character.yearSnapshots] growth across long lives.
 * Keeps at most one snapshot per [YearSnapshot.age] in chronological order, capped at [MAX_ENTRIES].
 */
object YearSnapshotCap {
    const val MAX_ENTRIES = 120

    fun captureFrom(character: Character): YearSnapshot = YearSnapshot(
        age = character.age,
        netWorth = computeCharacterNetWorth(character),
        cash = character.stats.money,
        health = character.stats.health,
        happiness = character.stats.happiness,
        smarts = character.stats.smarts
    )

    fun recordYear(character: Character): List<YearSnapshot> =
        append(character.yearSnapshots, captureFrom(character))

    fun append(existing: List<YearSnapshot>, snapshot: YearSnapshot): List<YearSnapshot> =
        trim(existing.filterNot { it.age == snapshot.age } + snapshot)

    fun trim(snapshots: List<YearSnapshot>): List<YearSnapshot> {
        if (snapshots.isEmpty()) return emptyList()
        val deduped = snapshots
            .sortedBy { it.age }
            .fold(mutableListOf<YearSnapshot>()) { acc, entry ->
                if (acc.isNotEmpty() && acc.last().age == entry.age) {
                    acc[acc.lastIndex] = entry
                } else {
                    acc.add(entry)
                }
                acc
            }
        return if (deduped.size <= MAX_ENTRIES) deduped else deduped.takeLast(MAX_ENTRIES)
    }
}
