// app/src/main/java/com/maisha/game/ui/slots/SlotPickerViewModel.kt
package com.maisha.game.ui.slots

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.CollectionsRepository
import com.maisha.game.data.local.DAILY_SLOT_ID
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDocument
import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.local.RestoreBackupResult
import com.maisha.game.data.local.SaveSlotMetadata
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.remote.CloudSaveGateway
import com.maisha.game.data.remote.CloudSnapshotFetchResult
import com.maisha.game.data.remote.CloudSnapshotPushResult
import com.maisha.game.domain.AdClock
import com.maisha.game.domain.DailyLifeEngine
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.SystemAdClock
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import javax.inject.Inject

@Immutable
data class CloudConflictState(
    val slotId: Int,
    val localMetadata: SaveSlotMetadata,
    val cloudMetadata: SaveSlotMetadata,
    val cloudDocument: MaishaSaveDocument,
    val localIsDamaged: Boolean = false
)

@Immutable
data class DailyLifeTileUiState(
    val dayNumber: Int,
    val utcDateIso: String,
    val countryCode: String,
    val characterName: String,
    val avatarConfig: AvatarConfig,
    val activeAge: Int? = null,
    val completedToday: Boolean = false,
    val todayScore: Int? = null,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val bestScore: Int = 0,
    val bestScoreDayNumber: Int = 0,
    val freezeAvailableThisWeek: Boolean = true,
    val countdownText: String = "0h 0m"
)

@Immutable
data class SlotPickerUiState(
    val slots: List<SlotSummary> = emptyList(),
    val dailyTile: DailyLifeTileUiState? = null,
    val equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    val collectionsPercent: Int = 0,
    val isLoading: Boolean = true,
    val isDatabaseUnavailable: Boolean = false,
    val pendingOverwriteSlotId: Int? = null,
    val pendingClearCorruptedSlotId: Int? = null,
    val pendingDeleteSlotId: Int? = null,
    val isCloudSyncing: Boolean = false,
    val pendingCloudConflict: CloudConflictState? = null,
    val statusMessage: String? = null,
    val navigateToLife: Int? = null,
    val navigateToCreation: Int? = null,
    val navigateToSummary: Int? = null,
    val legacyPerksSnapshot: LegacyPerksSnapshot = LegacyPerksSnapshot()
)

@HiltViewModel
class SlotPickerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val characterRepository: CharacterRepository,
    private val autosaveCoordinator: SlotAutosaveCoordinator,
    private val cloudSaveGateway: CloudSaveGateway,
    private val metaBonusRepository: MetaBonusRepository,
    private val dailyLifeRepository: DailyLifeRepository,
    private val collectionsRepository: CollectionsRepository,
    private val clock: AdClock
) : ViewModel() {

    constructor(
        context: Context,
        characterRepository: CharacterRepository,
        autosaveCoordinator: SlotAutosaveCoordinator,
        cloudSaveGateway: CloudSaveGateway
    ) : this(
        context = context,
        characterRepository = characterRepository,
        autosaveCoordinator = autosaveCoordinator,
        cloudSaveGateway = cloudSaveGateway,
        metaBonusRepository = MetaBonusRepository(context),
        dailyLifeRepository = DailyLifeRepository(context),
        collectionsRepository = CollectionsRepository(context),
        clock = SystemAdClock
    )

    private val _uiState = MutableStateFlow(SlotPickerUiState())
    val uiState: StateFlow<SlotPickerUiState> = _uiState.asStateFlow()

    private val pendingConflictQueue = ArrayDeque<CloudConflictState>()
    private var launchSyncChecked = false

    init {
        viewModelScope.launch {
            combine(
                dailyLifeRepository.streakStateFlow,
                dailyLifeRepository.activeRunFlow,
                collectionsRepository.summaryFlow
            ) { streak, activeRun, collections ->
                val utcDate = dailyLifeRepository.currentUtcDate()
                val profile = DailyLifeEngine.generateDailyProfile(utcDate)
                val todayRun = activeRun?.takeIf { it.utcDateIso == profile.utcDateIso }
                val tile = DailyLifeTileUiState(
                    dayNumber = profile.dayNumber,
                    utcDateIso = profile.utcDateIso,
                    countryCode = profile.character.countryCode,
                    characterName = profile.character.name,
                    avatarConfig = profile.character.avatarConfig,
                    activeAge = todayRun?.character?.age,
                    completedToday = todayRun?.completed == true,
                    todayScore = todayRun?.lifeScore?.totalScore,
                    currentStreak = streak.currentStreak,
                    bestStreak = streak.bestStreak,
                    bestScore = streak.bestScore,
                    bestScoreDayNumber = streak.bestScoreDayNumber,
                    freezeAvailableThisWeek = streak.hasFreezeAvailable(utcDate),
                    countdownText = DailyLifeEngine.formatCountdown(
                        DailyLifeEngine.millisUntilNextUtcDay(clock.nowMillis())
                    )
                )
                Triple(tile, collections.equippedFrameId, collections.overallPercent)
            }.collect { (tile, frameId, overallPct) ->
                _uiState.update {
                    it.copy(
                        dailyTile = tile,
                        equippedFrameId = frameId,
                        collectionsPercent = overallPct
                    )
                }
            }
        }
        viewModelScope.launch {
            metaBonusRepository.legacyPerksFlow.collect { perks ->
                _uiState.update { it.copy(legacyPerksSnapshot = perks) }
            }
        }
        viewModelScope.launch {
            autosaveCoordinator.flushAllPending()
            if (!characterRepository.isDatabaseAvailable) {
                _uiState.update {
                    it.copy(isLoading = false, isDatabaseUnavailable = true)
                }
                return@launch
            }
            characterRepository.getAllSlots().collect { slots ->
                _uiState.update { it.copy(slots = slots, isLoading = false) }
            }
        }
    }

    fun onPlayDailyLife() {
        viewModelScope.launch {
            val run = dailyLifeRepository.startOrResumeToday()
            if (run.completed) {
                _uiState.update { it.copy(navigateToSummary = DAILY_SLOT_ID) }
            } else {
                _uiState.update { it.copy(navigateToLife = DAILY_SLOT_ID) }
            }
        }
    }

    fun onUnlockFamilyPerk(perkId: String) {
        viewModelScope.launch {
            metaBonusRepository.unlockPerk(perkId)
        }
    }

    fun onToggleFamilyPerk(perkId: String) {
        viewModelScope.launch {
            metaBonusRepository.toggleActivePerk(perkId)
        }
    }

    fun onContinue(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        _uiState.update { it.copy(navigateToLife = slotId) }
    }

    fun onViewSummary(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        _uiState.update { it.copy(navigateToSummary = slotId) }
    }

    fun onStartNewLife(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        val slot = _uiState.value.slots.find { it.slotId == slotId } ?: return
        if (slot.isCorrupted) return
        if (slot.isEmpty) {
            _uiState.update { it.copy(navigateToCreation = slotId) }
        } else {
            _uiState.update { it.copy(pendingOverwriteSlotId = slotId) }
        }
    }

    fun onRestoreBackup(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        viewModelScope.launch {
            autosaveCoordinator.cancelPendingSlot(slotId)
            when (characterRepository.restoreBackup(slotId)) {
                is RestoreBackupResult.Restored -> {
                    _uiState.update {
                        it.copy(
                            statusMessage = context.getString(R.string.msg_backup_restored, slotId + 1)
                        )
                    }
                }
                RestoreBackupResult.NoBackup,
                RestoreBackupResult.CorruptedBackup,
                RestoreBackupResult.DatabaseUnavailable -> {
                    _uiState.update {
                        it.copy(
                            statusMessage = context.getString(R.string.msg_backup_restore_failed, slotId + 1)
                        )
                    }
                }
            }
        }
    }

    fun onClearCorruptedSlot(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        _uiState.update { it.copy(pendingClearCorruptedSlotId = slotId) }
    }

    fun onConfirmClearCorrupted() {
        val slotId = _uiState.value.pendingClearCorruptedSlotId ?: return
        viewModelScope.launch {
            autosaveCoordinator.cancelPendingSlot(slotId)
            characterRepository.clearSlot(slotId)
            _uiState.update {
                it.copy(
                    pendingClearCorruptedSlotId = null,
                    navigateToCreation = slotId
                )
            }
        }
    }

    fun onDismissClearCorrupted() {
        _uiState.update { it.copy(pendingClearCorruptedSlotId = null) }
    }

    fun onConfirmOverwrite() {
        val slotId = _uiState.value.pendingOverwriteSlotId ?: return
        viewModelScope.launch {
            autosaveCoordinator.cancelPendingSlot(slotId)
            characterRepository.clearSlot(slotId)
            _uiState.update {
                it.copy(
                    pendingOverwriteSlotId = null,
                    navigateToCreation = slotId
                )
            }
        }
    }

    fun onDismissOverwrite() {
        _uiState.update { it.copy(pendingOverwriteSlotId = null) }
    }

    fun onDeleteSlotRequested(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        val slot = _uiState.value.slots.find { it.slotId == slotId } ?: return
        if (slot.isEmpty) return
        _uiState.update { it.copy(pendingDeleteSlotId = slotId) }
    }

    fun onConfirmDeleteSlot() {
        val slotId = _uiState.value.pendingDeleteSlotId ?: return
        val deletedName = _uiState.value.slots.find { it.slotId == slotId }?.name.orEmpty()
        viewModelScope.launch {
            autosaveCoordinator.cancelPendingSlot(slotId)
            characterRepository.clearSlot(slotId)
            _uiState.update {
                it.copy(
                    pendingDeleteSlotId = null,
                    statusMessage = if (deletedName.isNotBlank()) {
                        context.getString(R.string.msg_slot_deleted_named, deletedName)
                    } else {
                        context.getString(R.string.msg_slot_deleted_generic, slotId + 1)
                    }
                )
            }
        }
    }

    fun onDismissDeleteSlot() {
        _uiState.update { it.copy(pendingDeleteSlotId = null) }
    }

    fun suggestedExportFileName(slotId: Int): String {
        val rawName = uiState.value.slots.find { it.slotId == slotId }?.name.orEmpty()
        val safeName = rawName.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
        val suffix = if (safeName.isNotEmpty()) "_$safeName" else ""
        return "maisha_slot_${slotId + 1}$suffix.maisha"
    }

    fun onExportSlotToUri(slotId: Int, uri: Uri) {
        if (slotId !in 0 until MAX_SLOTS) return
        viewModelScope.launch {
            autosaveCoordinator.flushAllPending()
            val payload = withContext(Dispatchers.IO) {
                characterRepository.exportSlotJson(slotId)
            }
            if (payload == null) {
                _uiState.update {
                    it.copy(statusMessage = context.getString(R.string.msg_export_failed, slotId + 1))
                }
                return@launch
            }
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Null output stream")
                }.isSuccess
            }
            _uiState.update {
                it.copy(
                    statusMessage = if (written) {
                        context.getString(R.string.msg_export_success, slotId + 1)
                    } else {
                        context.getString(R.string.msg_export_failed, slotId + 1)
                    }
                )
            }
        }
    }

    fun checkCloudSyncOnLaunch(activity: Activity) {
        if (launchSyncChecked) return
        launchSyncChecked = true
        viewModelScope.launch {
            if (cloudSaveGateway.isSignedIn(activity)) {
                runCloudSync(activity, userInitiated = false)
            }
        }
    }

    fun onSyncCloud(activity: Activity) {
        if (_uiState.value.isCloudSyncing) return
        viewModelScope.launch {
            runCloudSync(activity, userInitiated = true)
        }
    }

    private suspend fun runCloudSync(activity: Activity, userInitiated: Boolean) {
        _uiState.update { it.copy(isCloudSyncing = true) }
        autosaveCoordinator.flushAllPending()

        if (!cloudSaveGateway.isSignedIn(activity)) {
            _uiState.update {
                it.copy(
                    isCloudSyncing = false,
                    statusMessage = if (userInitiated) {
                        context.getString(R.string.msg_cloud_not_signed_in)
                    } else {
                        it.statusMessage
                    }
                )
            }
            return
        }

        val discoveredConflicts = mutableListOf<CloudConflictState>()
        var anySyncFailure = false

        for (slotId in 0 until MAX_SLOTS) {
            val localLoad = characterRepository.loadGame(slotId)
            when (val fetch = cloudSaveGateway.fetchSlotSnapshot(activity, slotId)) {
                is CloudSnapshotFetchResult.NotSignedIn -> {
                    _uiState.update {
                        it.copy(
                            isCloudSyncing = false,
                            statusMessage = if (userInitiated) {
                                context.getString(R.string.msg_cloud_not_signed_in)
                            } else {
                                it.statusMessage
                            }
                        )
                    }
                    return
                }
                is CloudSnapshotFetchResult.Found -> {
                    val cloudDoc = fetch.document
                    val cloudMeta = MaishaSaveCodec.metadataFor(cloudDoc.character, cloudDoc.lastSavedAtMillis)
                    when (localLoad) {
                        is SavedGameLoadResult.Success -> {
                            if (MaishaSaveCodec.snapshotsDiffer(localLoad.game, cloudDoc)) {
                                discoveredConflicts += CloudConflictState(
                                    slotId = slotId,
                                    localMetadata = MaishaSaveCodec.metadataFor(
                                        localLoad.game.character,
                                        localLoad.game.lastSavedAtMillis
                                    ),
                                    cloudMetadata = cloudMeta,
                                    cloudDocument = cloudDoc,
                                    localIsDamaged = false
                                )
                            }
                        }
                        SavedGameLoadResult.Corrupted -> {
                            val summary = _uiState.value.slots.find { it.slotId == slotId }
                            discoveredConflicts += CloudConflictState(
                                slotId = slotId,
                                localMetadata = SaveSlotMetadata(
                                    name = summary?.name ?: context.getString(R.string.slot_save_data_issue),
                                    age = summary?.age ?: 0,
                                    countryCode = summary?.countryCode ?: "XX",
                                    netWorth = 0,
                                    lastPlayedMillis = summary?.lastSavedAtMillis ?: 0L
                                ),
                                cloudMetadata = cloudMeta,
                                cloudDocument = cloudDoc,
                                localIsDamaged = true
                            )
                        }
                        SavedGameLoadResult.NotFound -> {
                            // Local slot is empty while cloud has a snapshot: non-destructive restore.
                            characterRepository.importDocument(slotId, cloudDoc)
                        }
                    }
                }
                CloudSnapshotFetchResult.NotFound -> {
                    if (localLoad is SavedGameLoadResult.Success) {
                        val payload = characterRepository.exportSlotJson(slotId)
                        if (payload != null) {
                            when (val push = cloudSaveGateway.pushSlotSnapshot(activity, slotId, payload, allowOverwrite = false)) {
                                is CloudSnapshotPushResult.ConflictDetected -> {
                                    val cloudDoc = push.serverDocument
                                    discoveredConflicts += CloudConflictState(
                                        slotId = slotId,
                                        localMetadata = MaishaSaveCodec.metadataFor(
                                            localLoad.game.character,
                                            localLoad.game.lastSavedAtMillis
                                        ),
                                        cloudMetadata = MaishaSaveCodec.metadataFor(
                                            cloudDoc.character,
                                            cloudDoc.lastSavedAtMillis
                                        ),
                                        cloudDocument = cloudDoc,
                                        localIsDamaged = false
                                    )
                                }
                                is CloudSnapshotPushResult.Error -> anySyncFailure = true
                                else -> Unit
                            }
                        }
                    }
                }
                is CloudSnapshotFetchResult.Error -> anySyncFailure = true
            }
        }

        if (discoveredConflicts.isNotEmpty()) {
            pendingConflictQueue.clear()
            pendingConflictQueue.addAll(discoveredConflicts.drop(1))
            _uiState.update {
                it.copy(
                    isCloudSyncing = false,
                    pendingCloudConflict = discoveredConflicts.first()
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isCloudSyncing = false,
                    statusMessage = when {
                        anySyncFailure && userInitiated -> context.getString(R.string.msg_cloud_sync_error)
                        userInitiated -> context.getString(R.string.msg_cloud_sync_up_to_date)
                        else -> it.statusMessage
                    }
                )
            }
        }
    }

    fun onResolveCloudConflictKeepDevice(activity: Activity?) {
        val conflict = _uiState.value.pendingCloudConflict ?: return
        viewModelScope.launch {
            if (activity != null) {
                val json = characterRepository.exportSlotJson(conflict.slotId)
                if (json != null) {
                    cloudSaveGateway.pushSlotSnapshot(
                        activity = activity,
                        slotId = conflict.slotId,
                        documentJson = json,
                        allowOverwrite = true
                    )
                }
            }
            val nextConflict = pendingConflictQueue.removeFirstOrNull()
            _uiState.update {
                it.copy(
                    pendingCloudConflict = nextConflict,
                    statusMessage = context.getString(R.string.msg_cloud_kept_device)
                )
            }
        }
    }

    fun onResolveCloudConflictUseCloud() {
        val conflict = _uiState.value.pendingCloudConflict ?: return
        viewModelScope.launch {
            autosaveCoordinator.cancelPendingSlot(conflict.slotId)
            characterRepository.importDocument(conflict.slotId, conflict.cloudDocument)
            val nextConflict = pendingConflictQueue.removeFirstOrNull()
            _uiState.update {
                it.copy(
                    pendingCloudConflict = nextConflict,
                    statusMessage = context.getString(R.string.msg_cloud_restored_slot, conflict.slotId + 1)
                )
            }
        }
    }

    fun onDismissCloudConflict() {
        pendingConflictQueue.clear()
        _uiState.update { it.copy(pendingCloudConflict = null) }
    }

    fun onStatusMessageDismissed() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun onNavigationHandled() {
        _uiState.update {
            it.copy(
                navigateToLife = null,
                navigateToCreation = null,
                navigateToSummary = null
            )
        }
    }

    fun formatLastPlayed(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return context.getString(R.string.conflict_last_played_unknown)
        val date = Date(timestampMillis)
        val dateStr = DateFormat.getMediumDateFormat(context).format(date)
        val timeStr = DateFormat.getTimeFormat(context).format(date)
        return "$dateStr $timeStr"
    }

    fun formatSlotNumber(slotId: Int): String =
        context.getString(R.string.format_slot_number, slotId + 1)

    fun formatSlotDisplayName(slot: SlotSummary): String = when {
        slot.isCorrupted -> context.getString(R.string.slot_save_data_issue)
        slot.isEmpty -> context.getString(R.string.slot_empty)
        slot.alive == true -> slot.name.orEmpty()
        else -> context.getString(R.string.format_slot_deceased, slot.name.orEmpty())
    }

    fun formatSlotAgeLabel(slot: SlotSummary): String? {
        if (slot.isEmpty || slot.age == null) return null
        val age = context.getString(R.string.format_age, slot.age)
        return if (slot.alive == true) {
            age
        } else {
            context.getString(R.string.format_died_at_age, age)
        }
    }

    fun formatOverwriteDialogBody(slotId: Int, slot: SlotSummary?): String {
        val saveName = if (slot?.name != null) {
            context.getString(R.string.format_slot_named_save, slot.name)
        } else {
            context.getString(R.string.dialog_overwrite_existing_save)
        }
        return context.getString(R.string.dialog_overwrite_slot_body, slotId + 1, saveName)
    }
}
