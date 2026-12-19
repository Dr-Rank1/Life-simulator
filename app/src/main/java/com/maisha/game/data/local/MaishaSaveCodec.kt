package com.maisha.game.data.local

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.computeCharacterNetWorth
import com.maisha.game.domain.career.CareerGraphService
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.domain.career.JobMarketEngine
import com.maisha.game.domain.career.WorkYearEngine
import com.maisha.game.util.SerializationUtils
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/**
 * Versioned portable snapshot used by rolling slot backups, Play Games cloud snapshots,
 * and Storage Access Framework `.maisha` export/import files.
 */
@Serializable
data class MaishaSaveDocument(
    val format: String = FORMAT_MAGIC,
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val lastSavedAtMillis: Long = 0L,
    val character: Character,
    val triggeredEventIds: Set<String> = emptySet()
) {
    companion object {
        const val FORMAT_MAGIC = "maisha_slot_save"
        const val CURRENT_FORMAT_VERSION = 1
    }
}

/** Concise comparison metadata rendered in conflict choosers and import confirmations. */
data class SaveSlotMetadata(
    val name: String,
    val age: Int,
    val countryCode: String,
    val netWorth: Int,
    val lastPlayedMillis: Long
)

sealed class MaishaSaveDecodeResult {
    data class Success(val document: MaishaSaveDocument) : MaishaSaveDecodeResult()
    data class UnsupportedVersion(val version: Int) : MaishaSaveDecodeResult()
    data class InvalidFormat(val reason: String) : MaishaSaveDecodeResult()
}

internal object MaishaSaveCodec {

    private const val MAX_EXPORT_BYTES = 10 * 1024 * 1024

    fun encode(
        character: Character,
        triggeredEventIds: Set<String>,
        savedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val normalized = MaishaSaveDocument(
            format = MaishaSaveDocument.FORMAT_MAGIC,
            formatVersion = MaishaSaveDocument.CURRENT_FORMAT_VERSION,
            lastSavedAtMillis = savedAtMillis,
            character = character,
            triggeredEventIds = triggeredEventIds
        )
        return SerializationUtils.json.encodeToString(normalized)
    }

    fun decode(rawJson: String): MaishaSaveDecodeResult {
        if (rawJson.isBlank()) {
            return MaishaSaveDecodeResult.InvalidFormat("Empty save file")
        }
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_EXPORT_BYTES) {
            return MaishaSaveDecodeResult.InvalidFormat("Save file exceeds maximum supported size")
        }
        val doc = runCatching {
            SerializationUtils.json.decodeFromString<MaishaSaveDocument>(rawJson)
        }.getOrElse { err ->
            return MaishaSaveDecodeResult.InvalidFormat(err.message ?: "Malformed JSON")
        }
        if (doc.format != MaishaSaveDocument.FORMAT_MAGIC) {
            return MaishaSaveDecodeResult.InvalidFormat("Unexpected format header: ${doc.format}")
        }
        if (doc.formatVersion !in 1..MaishaSaveDocument.CURRENT_FORMAT_VERSION) {
            return MaishaSaveDecodeResult.UnsupportedVersion(doc.formatVersion)
        }
        if (doc.character.name.isBlank() || doc.character.age < 0) {
            return MaishaSaveDecodeResult.InvalidFormat("Invalid character identity or age")
        }
        val migratedCareer = CareerGraphService.migrateCareerState(
            doc.character.career,
            doc.character.countryCode
        )
        val withMigratedCareer = if (migratedCareer != doc.character.career) {
            doc.character.copy(career = migratedCareer)
        } else {
            doc.character
        }
        val normalizedChar = JobMarketEngine.ensureCvTimelineSynced(
            WorkYearEngine.ensureAnnualGoalsInitialized(
                EmployerEngine.ensureEmployerInitialized(
                    CompetencyEngine.ensureCompetenciesInitialized(withMigratedCareer)
                )
            )
        )
        val migratedDoc = if (normalizedChar != doc.character) {
            doc.copy(character = normalizedChar)
        } else {
            doc
        }
        return MaishaSaveDecodeResult.Success(migratedDoc)
    }

    fun metadataFor(character: Character, savedAtMillis: Long): SaveSlotMetadata = SaveSlotMetadata(
        name = character.name,
        age = character.age,
        countryCode = character.countryCode,
        netWorth = computeCharacterNetWorth(character),
        lastPlayedMillis = savedAtMillis
    )

    fun snapshotsDiffer(localGame: SavedGame, cloudDoc: MaishaSaveDocument): Boolean =
        localGame.character != cloudDoc.character ||
            localGame.triggeredEventIds != cloudDoc.triggeredEventIds
}
