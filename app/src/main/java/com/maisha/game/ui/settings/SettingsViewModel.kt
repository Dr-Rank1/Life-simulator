// app/src/main/java/com/maisha/game/ui/settings/SettingsViewModel.kt
package com.maisha.game.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maisha.game.R
import com.maisha.game.data.AchievementRepository
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.CollectionsRepository
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.data.local.ImportSaveResult
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDecodeResult
import com.maisha.game.data.local.MaishaSaveDocument
import com.maisha.game.data.local.SaveSlotMetadata
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.notifications.NotificationScheduler
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.performance.PerformanceTierMonitor
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.ui.theme.isSystemReducedMotionEnabled
import com.maisha.game.util.LocaleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject

@Immutable
data class PendingImportPreview(
    val targetSlotId: Int,
    val document: MaishaSaveDocument,
    val metadata: SaveSlotMetadata
)

@Immutable
data class SettingsUiState(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.70f,
    val sfxVolume: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val language: String = LocaleManager.LANG_EN,
    val showResetConfirm: Boolean = false,
    val resetComplete: Boolean = false,
    val requestNotificationPermission: Boolean = false,
    val preferIsoFlagFallback: Boolean = false,
    val slots: List<SlotSummary> = emptyList(),
    val selectedDataSlotId: Int = 0,
    val dataTransferStatus: String? = null,
    val pendingImportPreview: PendingImportPreview? = null,
    val performanceTierSetting: PerformanceTierSetting = PerformanceTierSetting.AUTO,
    val resolvedPerformanceTier: PerformanceTier = PerformanceTier.HIGH,
    val reduceMotion: Boolean = false,
    val systemAnimatorScaleZero: Boolean = false,
    val gyroParallaxEnabled: Boolean = false,
    val textScaleMultiplier: Float = 1.0f,
    val hapticIntensity: Float = 1.0f,
    val allowViolenceAndCrime: Boolean = true,
    val allowMatureRomance: Boolean = true,
    val allowSubstanceUse: Boolean = true,
    val allowDeathAndSelfHarm: Boolean = true,
    val adPersonalizationConsent: Boolean = false,
    val underAgeAdRestricted: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val characterRepository: CharacterRepository,
    private val autosaveCoordinator: SlotAutosaveCoordinator,
    private val achievementRepository: AchievementRepository,
    private val notificationScheduler: NotificationScheduler,
    private val performanceTierMonitor: PerformanceTierMonitor,
    private val dailyLifeRepository: DailyLifeRepository,
    private val collectionsRepository: CollectionsRepository
) : ViewModel() {

    constructor(
        context: Context,
        settingsRepository: SettingsRepository,
        characterRepository: CharacterRepository,
        autosaveCoordinator: SlotAutosaveCoordinator,
        achievementRepository: AchievementRepository,
        notificationScheduler: NotificationScheduler,
        performanceTierMonitor: PerformanceTierMonitor
    ) : this(
        context = context,
        settingsRepository = settingsRepository,
        characterRepository = characterRepository,
        autosaveCoordinator = autosaveCoordinator,
        achievementRepository = achievementRepository,
        notificationScheduler = notificationScheduler,
        performanceTierMonitor = performanceTierMonitor,
        dailyLifeRepository = DailyLifeRepository(context),
        collectionsRepository = CollectionsRepository(context)
    )

    private val _uiState = MutableStateFlow(SettingsUiState())
    private val systemNotificationsEnabled = MutableStateFlow(true)
    private val systemAnimatorZeroFlow = MutableStateFlow(isSystemReducedMotionEnabled(context))

    private data class SettingsPrefsSnapshot(
        val sound: Boolean,
        val haptics: Boolean,
        val notificationsPref: Boolean,
        val language: String,
        val systemEnabled: Boolean,
        val flagFallback: Boolean,
        val reduceMotion: Boolean,
        val systemAnimatorZero: Boolean
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(
            settingsRepository.soundEnabled,
            settingsRepository.hapticsEnabled,
            settingsRepository.notificationsEnabled,
            settingsRepository.language
        ) { sound, haptics, notificationsPref, language ->
            Quadruple(sound, haptics, notificationsPref, language)
        },
        settingsRepository.flagEmojiFallbackPreferred,
        systemNotificationsEnabled,
        settingsRepository.reduceMotion,
        systemAnimatorZeroFlow
    ) { quad, flagFallback, systemEnabled, reduceMotion, systemAnimatorZero ->
        SettingsPrefsSnapshot(
            sound = quad.first,
            haptics = quad.second,
            notificationsPref = quad.third,
            language = quad.fourth,
            systemEnabled = systemEnabled,
            flagFallback = flagFallback,
            reduceMotion = reduceMotion,
            systemAnimatorZero = systemAnimatorZero
        )
    }.combine(_uiState) { prefs, local ->
        local.copy(
            soundEnabled = prefs.sound,
            hapticsEnabled = prefs.haptics,
            notificationsEnabled = prefs.notificationsPref && prefs.systemEnabled,
            language = prefs.language,
            preferIsoFlagFallback = prefs.flagFallback,
            reduceMotion = prefs.reduceMotion,
            systemAnimatorScaleZero = prefs.systemAnimatorZero
        )
    }.combine(characterRepository.getAllSlots()) { state, slots ->
        state.copy(slots = slots)
    }.combine(
        combine(
            performanceTierMonitor.selectedSetting,
            performanceTierMonitor.resolvedTier
        ) { setting, resolved -> setting to resolved }
    ) { state, (setting, resolved) ->
        state.copy(
            performanceTierSetting = setting,
            resolvedPerformanceTier = resolved
        )
    }.combine(
        combine(
            settingsRepository.textScaleMultiplier,
            settingsRepository.hapticIntensity,
            settingsRepository.contentComfort
        ) { textScale, hapticIntensity, comfort ->
            Triple(textScale, hapticIntensity, comfort)
        }
    ) { state, (textScale, hapticIntensity, comfort) ->
        state.copy(
            textScaleMultiplier = textScale,
            hapticIntensity = hapticIntensity,
            allowViolenceAndCrime = comfort.allowViolenceAndCrime,
            allowMatureRomance = comfort.allowMatureRomance,
            allowSubstanceUse = comfort.allowSubstanceUse,
            allowDeathAndSelfHarm = comfort.allowDeathAndSelfHarm
        )
    }.combine(
        combine(
            settingsRepository.musicEnabled,
            settingsRepository.musicVolume,
            settingsRepository.sfxVolume
        ) { musicEnabled, musicVolume, sfxVolume ->
            Triple(musicEnabled, musicVolume, sfxVolume)
        }
    ) { state, (musicEnabled, musicVolume, sfxVolume) ->
        state.copy(
            musicEnabled = musicEnabled,
            musicVolume = musicVolume,
            sfxVolume = sfxVolume
        )
    }.combine(
        combine(
            settingsRepository.adPersonalizationConsent,
            settingsRepository.underAgeAdRestricted,
            settingsRepository.gyroParallaxEnabled
        ) { consent, underAge, gyro ->
            Triple(consent, underAge, gyro)
        }
    ) { state, (consent, underAge, gyro) ->
        state.copy(
            adPersonalizationConsent = consent,
            underAgeAdRestricted = underAge,
            gyroParallaxEnabled = gyro
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsUiState()
    )

    fun refreshSystemNotificationState() {
        systemNotificationsEnabled.value = settingsRepository.areSystemNotificationsEnabled()
        systemAnimatorZeroFlow.value = isSystemReducedMotionEnabled(context)
    }

    fun onReduceMotionChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReduceMotion(enabled) }
    }

    fun onGyroParallaxChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setGyroParallaxEnabled(enabled) }
    }

    fun onTextScaleSelected(multiplier: Float) {
        viewModelScope.launch { settingsRepository.setTextScaleMultiplier(multiplier) }
    }

    fun onHapticIntensityChanged(intensity: Float) {
        viewModelScope.launch { settingsRepository.setHapticIntensity(intensity) }
    }

    fun onAllowViolenceAndCrimeChanged(allowed: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowViolenceAndCrime(allowed) }
    }

    fun onAllowMatureRomanceChanged(allowed: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowMatureRomance(allowed) }
    }

    fun onAllowSubstanceUseChanged(allowed: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowSubstanceUse(allowed) }
    }

    fun onAllowDeathAndSelfHarmChanged(allowed: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowDeathAndSelfHarm(allowed) }
    }

    fun onAdPersonalizationConsentChanged(consented: Boolean) {
        viewModelScope.launch { settingsRepository.setAdPersonalizationConsent(consented) }
    }

    fun onUnderAgeAdRestrictedChanged(restricted: Boolean) {
        viewModelScope.launch { settingsRepository.setUnderAgeAdRestricted(restricted) }
    }

    fun onSoundChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun onMusicChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMusicEnabled(enabled) }
    }

    fun onMusicVolumeChanged(volume: Float) {
        viewModelScope.launch { settingsRepository.setMusicVolume(volume) }
    }

    fun onSfxVolumeChanged(volume: Float) {
        viewModelScope.launch { settingsRepository.setSfxVolume(volume) }
    }

    fun onHapticsChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun onNotificationsChanged(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                settingsRepository.setNotificationsEnabled(true)
                if (settingsRepository.areSystemNotificationsEnabled()) {
                    notificationScheduler.scheduleDailyReminder()
                } else {
                    _uiState.update { it.copy(requestNotificationPermission = true) }
                }
            } else {
                settingsRepository.setNotificationsEnabled(false)
                notificationScheduler.cancelAll()
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(requestNotificationPermission = false) }
        refreshSystemNotificationState()
        viewModelScope.launch {
            if (granted) {
                settingsRepository.setNotificationsEnabled(true)
                notificationScheduler.scheduleDailyReminder()
            } else {
                settingsRepository.setNotificationsEnabled(false)
                notificationScheduler.cancelAll()
            }
        }
    }

    fun onLanguageSelected(languageCode: String) {
        viewModelScope.launch { settingsRepository.setLanguage(languageCode) }
    }

    fun onFlagFallbackChanged(preferred: Boolean) {
        viewModelScope.launch { settingsRepository.setFlagEmojiFallbackPreferred(preferred) }
    }

    fun onPerformanceTierSettingSelected(setting: PerformanceTierSetting) {
        viewModelScope.launch { settingsRepository.setPerformanceTierSetting(setting) }
    }

    fun onReplayGuidedTour() {
        viewModelScope.launch {
            settingsRepository.resetGuidedTourTips()
            _uiState.update {
                it.copy(dataTransferStatus = context.getString(R.string.msg_guided_tour_reset))
            }
        }
    }

    fun onSelectDataSlot(slotId: Int) {
        if (slotId !in 0 until MAX_SLOTS) return
        _uiState.update { it.copy(selectedDataSlotId = slotId) }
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
                    it.copy(dataTransferStatus = context.getString(R.string.msg_export_failed, slotId + 1))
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
                    dataTransferStatus = if (written) {
                        context.getString(R.string.msg_export_success, slotId + 1)
                    } else {
                        context.getString(R.string.msg_export_failed, slotId + 1)
                    }
                )
            }
        }
    }

    fun onImportSlotFromUri(slotId: Int, uri: Uri) {
        if (slotId !in 0 until MAX_SLOTS) return
        viewModelScope.launch {
            val rawJson = withContext(Dispatchers.IO) {
                runCatching { readUtf8Bounded(uri, MAX_IMPORT_BYTES) }.getOrNull()
            }
            if (rawJson == null) {
                _uiState.update {
                    it.copy(dataTransferStatus = context.getString(R.string.msg_import_failed))
                }
                return@launch
            }
            handleImportRawJson(slotId, rawJson)
        }
    }

    suspend fun handleImportRawJson(slotId: Int, rawJson: String) {
        when (val decoded = MaishaSaveCodec.decode(rawJson)) {
            is MaishaSaveDecodeResult.InvalidFormat -> {
                _uiState.update {
                    it.copy(dataTransferStatus = context.getString(R.string.msg_import_invalid))
                }
            }
            is MaishaSaveDecodeResult.UnsupportedVersion -> {
                _uiState.update {
                    it.copy(
                        dataTransferStatus = context.getString(
                            R.string.msg_import_unsupported_version,
                            decoded.version
                        )
                    )
                }
            }
            is MaishaSaveDecodeResult.Success -> {
                val existing = withContext(Dispatchers.IO) { characterRepository.loadGame(slotId) }
                if (existing is SavedGameLoadResult.NotFound) {
                    applyImport(slotId, decoded.document)
                } else {
                    _uiState.update {
                        it.copy(
                            pendingImportPreview = PendingImportPreview(
                                targetSlotId = slotId,
                                document = decoded.document,
                                metadata = MaishaSaveCodec.metadataFor(
                                    decoded.document.character,
                                    decoded.document.lastSavedAtMillis
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    fun onConfirmImport() {
        val preview = _uiState.value.pendingImportPreview ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingImportPreview = null) }
            applyImport(preview.targetSlotId, preview.document)
        }
    }

    fun onDismissImportConfirm() {
        _uiState.update { it.copy(pendingImportPreview = null) }
    }

    fun onDataTransferStatusDismissed() {
        _uiState.update { it.copy(dataTransferStatus = null) }
    }

    private suspend fun applyImport(slotId: Int, document: MaishaSaveDocument) {
        autosaveCoordinator.cancelPendingSlot(slotId)
        when (characterRepository.importDocument(slotId, document)) {
            is ImportSaveResult.Imported -> {
                _uiState.update {
                    it.copy(
                        dataTransferStatus = context.getString(
                            R.string.msg_import_success,
                            document.character.name,
                            slotId + 1
                        )
                    )
                }
            }
            is ImportSaveResult.UnsupportedVersion,
            is ImportSaveResult.InvalidFile,
            ImportSaveResult.DatabaseUnavailable -> {
                _uiState.update {
                    it.copy(dataTransferStatus = context.getString(R.string.msg_import_failed))
                }
            }
        }
    }

    private fun readUtf8Bounded(uri: Uri, maxBytes: Int): String? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > maxBytes) return@use null
                output.write(buffer, 0, count)
            }
            output.toString(Charsets.UTF_8.name())
        }
    }

    fun onResetAllDataRequested() {
        _uiState.update { it.copy(showResetConfirm = true) }
    }

    fun onDismissResetConfirm() {
        _uiState.update { it.copy(showResetConfirm = false) }
    }

    fun onConfirmResetAllData() {
        viewModelScope.launch {
            autosaveCoordinator.cancelAllPending()
            characterRepository.clearAllSlots()
            achievementRepository.clearAllProgress()
            dailyLifeRepository.clearAll()
            collectionsRepository.clearAll()
            settingsRepository.resetToDefaults()
            notificationScheduler.cancelAll()
            refreshSystemNotificationState()
            _uiState.update { it.copy(showResetConfirm = false, resetComplete = true) }
        }
    }

    fun onResetCompleteHandled() {
        _uiState.update { it.copy(resetComplete = false) }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    companion object {
        private const val MAX_IMPORT_BYTES = 10 * 1024 * 1024
    }
}
