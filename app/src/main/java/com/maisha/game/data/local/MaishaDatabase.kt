// app/src/main/java/com/maisha/game/data/local/MaishaDatabase.kt (modified — v8 achievements)
package com.maisha.game.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        CharacterEntity::class,
        CharacterBackupEntity::class,
        AchievementEntity::class,
        ProceduralCacheEntity::class
    ],
    version = 34,
    exportSchema = true
)
abstract class MaishaDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun achievementDao(): AchievementDao
    abstract fun proceduralCacheDao(): ProceduralCacheDao
}

