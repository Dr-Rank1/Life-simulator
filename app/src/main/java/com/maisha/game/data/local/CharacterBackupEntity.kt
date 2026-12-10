package com.maisha.game.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Rolling last-known-good snapshot captured prior to each valid age-up advance per save slot.
 * Never overwritten by a corrupted primary save row.
 */
@Entity(tableName = "character_save_backup")
data class CharacterBackupEntity(
    @PrimaryKey val slotId: Int,
    val name: String,
    val age: Int,
    val countryCode: String,
    val netWorth: Int,
    val backedUpAtMillis: Long,
    val payloadJson: String
)
