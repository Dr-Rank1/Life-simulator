package com.maisha.game.data.remote

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.games.LeaderboardsClient
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.local.MaishaSaveDocument
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed class CloudSnapshotFetchResult {
    data class Found(
        val snapshotName: String,
        val document: MaishaSaveDocument,
        val hasPlayGamesInternalConflict: Boolean = false
    ) : CloudSnapshotFetchResult()

    data object NotFound : CloudSnapshotFetchResult()
    data object NotSignedIn : CloudSnapshotFetchResult()
    data class Error(val message: String?) : CloudSnapshotFetchResult()
}

sealed class CloudSnapshotPushResult {
    data object Saved : CloudSnapshotPushResult()
    data object NotSignedIn : CloudSnapshotPushResult()
    data class ConflictDetected(val serverDocument: MaishaSaveDocument) : CloudSnapshotPushResult()
    data class Error(val message: String?) : CloudSnapshotPushResult()
}

interface CloudSaveGateway {
    suspend fun isSignedIn(activity: Activity): Boolean
    suspend fun fetchSlotSnapshot(activity: Activity, slotId: Int): CloudSnapshotFetchResult
    suspend fun pushSlotSnapshot(
        activity: Activity,
        slotId: Int,
        documentJson: String,
        allowOverwrite: Boolean = false
    ): CloudSnapshotPushResult
}

/**
 * Service wrapper around Google Play Games Services v2 for cloud saves and leaderboards.
 *
 * Uses placeholder IDs from [LeaderboardIds]. Replace with real IDs from the Google Play Console.
 *
 * Call [initialize] once from [android.app.Application.onCreate] before using any other methods.
 */
@Singleton
class PlayGamesService @Inject constructor() : CloudSaveGateway {

    companion object {
        private const val TAG = "PlayGamesService"
        private const val SNAPSHOT_PREFIX = "maisha_slot_"

        /** Must be called once from Application.onCreate(). */
        fun initialize(context: Context) {
            PlayGamesSdk.initialize(context)
        }

        fun snapshotNameForSlot(slotId: Int): String = "$SNAPSHOT_PREFIX$slotId"
    }

    /** Obtains the snapshots client scoped to the given activity. */
    private fun snapshotsClient(activity: Activity): SnapshotsClient =
        PlayGames.getSnapshotsClient(activity)

    /** Obtains the leaderboard client scoped to the given activity. */
    private fun leaderboardsClient(activity: Activity): LeaderboardsClient =
        PlayGames.getLeaderboardsClient(activity)

    // ── Cloud Saves ──────────────────────────────────────────────────────

    override suspend fun isSignedIn(activity: Activity): Boolean {
        return try {
            PlayGames.getGamesSignInClient(activity).isAuthenticated().await().isAuthenticated
        } catch (e: Exception) {
            Log.w(TAG, "Play Games sign-in status unavailable", e)
            false
        }
    }

    override suspend fun fetchSlotSnapshot(activity: Activity, slotId: Int): CloudSnapshotFetchResult {
        if (!isSignedIn(activity)) return CloudSnapshotFetchResult.NotSignedIn
        val name = snapshotNameForSlot(slotId)
        val client = snapshotsClient(activity)
        return try {
            val result = client.open(name, false, SnapshotsClient.RESOLUTION_POLICY_MANUAL).await()
            if (result.isConflict) {
                val conflict = result.conflict ?: return CloudSnapshotFetchResult.Error("Missing conflict details")
                val serverDoc = runCatching {
                    val remoteBytes = conflict.conflictingSnapshot.snapshotContents.readFully()
                    decodeDocumentOrNull(String(remoteBytes, Charsets.UTF_8))
                }.getOrNull() ?: runCatching {
                    val baseBytes = conflict.snapshot.snapshotContents.readFully()
                    decodeDocumentOrNull(String(baseBytes, Charsets.UTF_8))
                }.getOrNull()
                runCatching { client.discardAndClose(conflict.snapshot).await() }
                runCatching { client.discardAndClose(conflict.conflictingSnapshot).await() }
                if (serverDoc != null) {
                    CloudSnapshotFetchResult.Found(
                        snapshotName = name,
                        document = serverDoc,
                        hasPlayGamesInternalConflict = true
                    )
                } else {
                    CloudSnapshotFetchResult.Error("Unreadable cloud snapshot conflict")
                }
            } else {
                val snapshot = result.data ?: return CloudSnapshotFetchResult.NotFound
                val doc = try {
                    val bytes = snapshot.snapshotContents.readFully()
                    decodeDocumentOrNull(String(bytes, Charsets.UTF_8))
                } finally {
                    runCatching { client.discardAndClose(snapshot).await() }
                }
                if (doc != null) {
                    CloudSnapshotFetchResult.Found(name, doc)
                } else {
                    CloudSnapshotFetchResult.Error("Unreadable cloud snapshot format")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch cloud snapshot $name", e)
            CloudSnapshotFetchResult.NotFound
        }
    }

    override suspend fun pushSlotSnapshot(
        activity: Activity,
        slotId: Int,
        documentJson: String,
        allowOverwrite: Boolean
    ): CloudSnapshotPushResult {
        if (!isSignedIn(activity)) return CloudSnapshotPushResult.NotSignedIn
        val name = snapshotNameForSlot(slotId)
        val client = snapshotsClient(activity)
        return try {
            val result = client.open(name, true, SnapshotsClient.RESOLUTION_POLICY_MANUAL).await()
            if (result.isConflict) {
                val conflict = result.conflict ?: return CloudSnapshotPushResult.Error("Missing conflict data")
                val serverDoc = runCatching {
                    val remoteBytes = conflict.conflictingSnapshot.snapshotContents.readFully()
                    decodeDocumentOrNull(String(remoteBytes, Charsets.UTF_8))
                }.getOrNull()
                if (!allowOverwrite && serverDoc != null) {
                    runCatching { client.discardAndClose(conflict.snapshot).await() }
                    runCatching { client.discardAndClose(conflict.conflictingSnapshot).await() }
                    return CloudSnapshotPushResult.ConflictDetected(serverDoc)
                }
                conflict.snapshot.snapshotContents.writeBytes(documentJson.toByteArray(Charsets.UTF_8))
                val metadata = SnapshotMetadataChange.Builder()
                    .setDescription("Maisha Slot ${slotId + 1}")
                    .build()
                client.resolveConflict(
                    conflict.conflictId,
                    conflict.conflictId,
                    metadata,
                    conflict.snapshot.snapshotContents
                ).await()
                CloudSnapshotPushResult.Saved
            } else {
                val snapshot = result.data ?: return CloudSnapshotPushResult.Error("Missing snapshot handle")
                if (!allowOverwrite) {
                    val existingDoc = runCatching {
                        val existingBytes = snapshot.snapshotContents.readFully()
                        if (existingBytes.isEmpty()) null
                        else decodeDocumentOrNull(String(existingBytes, Charsets.UTF_8))
                    }.getOrNull()
                    if (existingDoc != null) {
                        val localDoc = decodeDocumentOrNull(documentJson)
                        val differs = localDoc == null ||
                            existingDoc.character != localDoc.character ||
                            existingDoc.triggeredEventIds != localDoc.triggeredEventIds
                        if (differs) {
                            runCatching { client.discardAndClose(snapshot).await() }
                            return CloudSnapshotPushResult.ConflictDetected(existingDoc)
                        }
                    }
                }
                snapshot.snapshotContents.writeBytes(documentJson.toByteArray(Charsets.UTF_8))
                val metadataChange = SnapshotMetadataChange.Builder()
                    .setDescription("Maisha Slot ${slotId + 1}")
                    .build()
                client.commitAndClose(snapshot, metadataChange).await()
                CloudSnapshotPushResult.Saved
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to push cloud snapshot $name", e)
            CloudSnapshotPushResult.Error(e.message)
        }
    }

    /** Saves JSON data as a cloud snapshot. Returns true on success. */
    suspend fun saveSnapshot(activity: Activity, snapshotName: String, jsonData: String): Boolean {
        return try {
            val snapshotResult = snapshotsClient(activity)
                .open(snapshotName, /* createIfNotFound = */ true)
                .await()
            val snapshot = snapshotResult.data ?: return false
            snapshot.snapshotContents.writeBytes(jsonData.toByteArray(Charsets.UTF_8))
            val metadataChange = SnapshotMetadataChange.Builder()
                .setDescription("Maisha Life save")
                .build()
            snapshotsClient(activity)
                .commitAndClose(snapshot, metadataChange)
                .await()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save cloud snapshot $snapshotName", e)
            false
        }
    }

    /** Loads a snapshot by name and returns its JSON content, or null on error. */
    suspend fun loadSnapshot(activity: Activity, snapshotName: String): String? {
        return try {
            val snapshotResult = snapshotsClient(activity)
                .open(snapshotName, /* createIfNotFound = */ false)
                .await()
            val snapshot = snapshotResult.data ?: return null
            val bytes = snapshot.snapshotContents.readFully()
            String(bytes, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load cloud snapshot $snapshotName", e)
            null
        }
    }

    private fun decodeDocumentOrNull(raw: String): MaishaSaveDocument? =
        when (val decoded = MaishaSaveCodec.decode(raw)) {
            is MaishaSaveDecodeResult.Success -> decoded.document
            else -> null
        }

    // ── Leaderboards & Achievements ─────────────────────────────────────

    /** Submits a score when the leaderboard ID is real/configured; returns true if submitted. */
    fun submitScore(activity: Activity, leaderboardId: String, score: Long): Boolean {
        if (!LeaderboardIds.isConfigured(leaderboardId)) return false
        return try {
            leaderboardsClient(activity).submitScore(leaderboardId, score)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to submit leaderboard score for $leaderboardId", e)
            false
        }
    }

    /** Unlocks a Play Games achievement when its Play Console ID is configured; fails gracefully otherwise. */
    fun unlockAchievement(activity: Activity, achievementId: String): Boolean {
        if (!LeaderboardIds.isConfigured(achievementId)) return false
        return try {
            PlayGames.getAchievementsClient(activity).unlock(achievementId)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unlock Play Games achievement $achievementId", e)
            false
        }
    }

    /** Returns an intent that shows the Play Games leaderboard UI, or null if not configured or unavailable. */
    suspend fun getLeaderboardIntent(activity: Activity, leaderboardId: String): Intent? {
        if (!LeaderboardIds.isConfigured(leaderboardId)) return null
        return runCatching {
            leaderboardsClient(activity).getLeaderboardIntent(leaderboardId).await()
        }.onFailure { err ->
            Log.w(TAG, "Failed to open leaderboard $leaderboardId", err)
        }.getOrNull()
    }

    /** Returns an intent that shows all leaderboards, or null if none are configured or Play Games is unavailable. */
    suspend fun getAllLeaderboardsIntent(activity: Activity): Intent? {
        if (!LeaderboardIds.anyConfigured()) return null
        return runCatching {
            leaderboardsClient(activity).allLeaderboardsIntent.await()
        }.onFailure { err ->
            Log.w(TAG, "Failed to open Play Games leaderboards", err)
        }.getOrNull()
    }
}
