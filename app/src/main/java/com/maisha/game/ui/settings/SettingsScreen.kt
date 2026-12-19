package com.maisha.game.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.BuildConfig
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.ui.components.AdFreeThankYouBanner
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.CountryFlagWithName
import com.maisha.game.ui.components.InlineOfflineFlavorNotice
import com.maisha.game.ui.kit.ContextHeaderBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.fontFamilyForLanguageTag
import com.maisha.game.ui.theme.icons.filled.Download
import com.maisha.game.ui.theme.icons.filled.Flag
import com.maisha.game.ui.theme.icons.filled.MusicNote
import com.maisha.game.ui.theme.icons.filled.Upload
import com.maisha.game.ui.theme.icons.filled.Vibration
import com.maisha.game.ui.theme.icons.rounded.Security
import com.maisha.game.ui.theme.icons.rounded.Shield
import com.maisha.game.ui.theme.icons.rounded.WarningAmber
import com.maisha.game.util.LocaleManager
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Organised Settings screen using Warm Sunrise kit tokens across six clear sections:
 * **Sound**, **Appearance**, **Gameplay**, **Data**, **About**, and **Privacy**,
 * with a concise one-line description beneath every toggle.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onResetAllDataRequested: () -> Unit,
    onConfirmResetAllData: () -> Unit,
    onDismissResetConfirm: () -> Unit,
    onFlagFallbackChanged: (Boolean) -> Unit,
    preferIsoFlagFallback: Boolean = false,
    onSelectDataSlot: (Int) -> Unit = {},
    suggestedExportFileName: (Int) -> String = { "maisha_slot_${it + 1}.maisha" },
    onExportSlotToUri: (Int, Uri) -> Unit = { _, _ -> },
    onImportSlotFromUri: (Int, Uri) -> Unit = { _, _ -> },
    onConfirmImport: () -> Unit = {},
    onDismissImportConfirm: () -> Unit = {},
    onDataTransferStatusDismissed: () -> Unit = {},
    onPerformanceTierSelected: (PerformanceTierSetting) -> Unit = {},
    onReduceMotionChanged: (Boolean) -> Unit = {},
    onGyroParallaxChanged: (Boolean) -> Unit = {},
    onTextScaleSelected: (Float) -> Unit = {},
    onHapticIntensityChanged: (Float) -> Unit = {},
    onMusicChanged: (Boolean) -> Unit = {},
    onMusicVolumeChanged: (Float) -> Unit = {},
    onSfxVolumeChanged: (Float) -> Unit = {},
    onAllowViolenceAndCrimeChanged: (Boolean) -> Unit = {},
    onAllowMatureRomanceChanged: (Boolean) -> Unit = {},
    onAllowSubstanceUseChanged: (Boolean) -> Unit = {},
    onAllowDeathAndSelfHarmChanged: (Boolean) -> Unit = {},
    onAdPersonalizationConsentChanged: (Boolean) -> Unit = {},
    onUnderAgeAdRestrictedChanged: (Boolean) -> Unit = {},
    onReplayGuidedTour: () -> Unit = {},
    onOpenKitGallery: (() -> Unit)? = null,
    isAdFree: Boolean = false,
    isOfflineFlavor: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    var regionsExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val privacyPolicyUrl = BuildConfig.PRIVACY_POLICY_URL
    val privacyPolicyAvailable = privacyPolicyUrl.isNotBlank() &&
        !privacyPolicyUrl.contains("REPLACE-WITH-HOSTED")

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            onExportSlotToUri(uiState.selectedDataSlotId, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportSlotFromUri(uiState.selectedDataSlotId, uri)
        }
    }

    if (uiState.showResetConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.settings_reset_all_data),
            description = stringResource(R.string.settings_reset_warning),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirmResetAllData,
            onDismiss = onDismissResetConfirm
        )
    }

    uiState.pendingImportPreview?.let { preview ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_import_overwrite_title, preview.targetSlotId + 1),
            description = stringResource(
                R.string.dialog_import_overwrite_body,
                preview.metadata.name,
                preview.metadata.age,
                formatMoney(preview.metadata.netWorth, preview.metadata.countryCode),
                preview.targetSlotId + 1
            ),
            confirmLabel = stringResource(R.string.btn_import_confirm),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirmImport,
            onDismiss = onDismissImportConfirm
        )
    }

    val scrollState = rememberScrollState()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = tokens.canvas,
        topBar = {
            ContextHeaderBanner(
                context = MaishaContext.CAREER,
                title = stringResource(R.string.settings_screen_title),
                subtitle = stringResource(R.string.settings_banner_subtitle),
                leadingIcon = AppIcons.SettingsAppearance,
                scrollOffsetPx = scrollState.value.toFloat(),
                expandedHeight = 70.dp,
                collapsedHeight = 48.dp,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isAdFree) {
                AdFreeThankYouBanner()
            }
            if (isOfflineFlavor) {
                InlineOfflineFlavorNotice()
            }
            // 1. Sound (Music, Effects, Haptics)
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_sound),
                tone = Tone.WARM
            ) {
                SettingsToggleRow(
                    label = stringResource(R.string.settings_music_toggle),
                    description = stringResource(R.string.settings_music_desc),
                    checked = uiState.musicEnabled,
                    onCheckedChange = onMusicChanged,
                    thumbIcon = Icons.Filled.MusicNote
                )
                SettingsSliderRow(
                    title = stringResource(R.string.settings_music_volume_title),
                    description = stringResource(
                        if (uiState.musicEnabled) R.string.settings_music_volume_desc
                        else R.string.settings_music_volume_disabled
                    ),
                    value = uiState.musicVolume,
                    enabled = uiState.musicEnabled,
                    valueLabel = stringResource(
                        R.string.settings_haptic_intensity_value,
                        (uiState.musicVolume.coerceIn(0f, 1f) * 100f).roundToInt()
                    ),
                    contentDescriptionText = stringResource(
                        R.string.settings_music_volume_cd,
                        (uiState.musicVolume.coerceIn(0f, 1f) * 100f).roundToInt()
                    ),
                    onValueChange = onMusicVolumeChanged
                )
                HorizontalDivider(color = tokens.hairline)
                SettingsToggleRow(
                    label = stringResource(R.string.settings_sound_effects_toggle),
                    description = stringResource(R.string.settings_sound_desc),
                    checked = uiState.soundEnabled,
                    onCheckedChange = onSoundChanged,
                    thumbIcon = Icons.Filled.MusicNote
                )
                SettingsSliderRow(
                    title = stringResource(R.string.settings_effects_volume_title),
                    description = stringResource(
                        if (uiState.soundEnabled) R.string.settings_effects_volume_desc
                        else R.string.settings_effects_volume_disabled
                    ),
                    value = uiState.sfxVolume,
                    enabled = uiState.soundEnabled,
                    valueLabel = stringResource(
                        R.string.settings_haptic_intensity_value,
                        (uiState.sfxVolume.coerceIn(0f, 1f) * 100f).roundToInt()
                    ),
                    contentDescriptionText = stringResource(
                        R.string.settings_effects_volume_cd,
                        (uiState.sfxVolume.coerceIn(0f, 1f) * 100f).roundToInt()
                    ),
                    onValueChange = onSfxVolumeChanged
                )
                HorizontalDivider(color = tokens.hairline)
                SettingsToggleRow(
                    label = stringResource(R.string.settings_haptics),
                    description = stringResource(R.string.settings_haptics_desc),
                    checked = uiState.hapticsEnabled,
                    onCheckedChange = onHapticsChanged,
                    thumbIcon = Icons.Filled.Vibration
                )
                val intensityPct = (uiState.hapticIntensity.coerceIn(0f, 1f) * 100f).roundToInt()
                SettingsSliderRow(
                    title = stringResource(R.string.settings_haptic_intensity_title),
                    description = stringResource(
                        if (uiState.hapticsEnabled) R.string.settings_haptic_intensity_desc
                        else R.string.settings_haptic_intensity_disabled
                    ),
                    value = uiState.hapticIntensity,
                    enabled = uiState.hapticsEnabled,
                    valueLabel = stringResource(R.string.settings_haptic_intensity_value, intensityPct),
                    contentDescriptionText = stringResource(R.string.settings_haptic_intensity_cd, intensityPct),
                    onValueChange = onHapticIntensityChanged
                )
            }

            // 2. Appearance
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_appearance),
                tone = Tone.INFO
            ) {
                Text(
                    text = stringResource(R.string.settings_visual_quality_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_visual_quality_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerformanceTierSetting.entries.forEach { option ->
                        val labelRes = when (option) {
                            PerformanceTierSetting.AUTO -> R.string.settings_visual_quality_auto
                            PerformanceTierSetting.HIGH -> R.string.settings_visual_quality_high
                            PerformanceTierSetting.BATTERY_SAVER -> R.string.settings_visual_quality_battery_saver
                        }
                        FilterChip(
                            selected = uiState.performanceTierSetting == option,
                            onClick = { onPerformanceTierSelected(option) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                StatusPill(
                    label = stringResource(
                        if (uiState.resolvedPerformanceTier == PerformanceTier.LOW) {
                            R.string.settings_visual_quality_active_low
                        } else {
                            R.string.settings_visual_quality_active_high
                        }
                    ),
                    tone = if (uiState.resolvedPerformanceTier == PerformanceTier.LOW) Tone.INFO else Tone.BRAND
                )

                HorizontalDivider(color = tokens.hairline, modifier = Modifier.padding(vertical = 4.dp))

                SettingsToggleRow(
                    label = stringResource(R.string.settings_reduce_motion_title),
                    description = stringResource(
                        if (uiState.systemAnimatorScaleZero) {
                            R.string.settings_reduce_motion_system_desc
                        } else {
                            R.string.settings_reduce_motion_desc
                        }
                    ),
                    checked = uiState.reduceMotion || uiState.systemAnimatorScaleZero,
                    onCheckedChange = onReduceMotionChanged,
                    thumbIcon = AppIcons.Sunrise
                )

                SettingsToggleRow(
                    label = stringResource(R.string.settings_gyro_parallax_title),
                    description = stringResource(R.string.settings_gyro_parallax_desc),
                    checked = uiState.gyroParallaxEnabled && !(uiState.reduceMotion || uiState.systemAnimatorScaleZero),
                    enabled = !(uiState.reduceMotion || uiState.systemAnimatorScaleZero) &&
                        uiState.resolvedPerformanceTier != PerformanceTier.LOW,
                    onCheckedChange = onGyroParallaxChanged,
                    thumbIcon = AppIcons.RelocationCompass
                )

                HorizontalDivider(color = tokens.hairline, modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(R.string.settings_text_size_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_text_size_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                val textScaleOptions = listOf(
                    0.85f to R.string.settings_text_size_compact,
                    1.0f to R.string.settings_text_size_default,
                    1.25f to R.string.settings_text_size_large,
                    1.5f to R.string.settings_text_size_xl,
                    2.0f to R.string.settings_text_size_huge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    textScaleOptions.forEach { (scale, labelRes) ->
                        val selected = abs(uiState.textScaleMultiplier - scale) < 0.05f
                        FilterChip(
                            selected = selected,
                            onClick = { onTextScaleSelected(scale) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_text_size_preview),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkPrimary
                )

                HorizontalDivider(color = tokens.hairline, modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_language_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LocaleManager.supportedLanguages.forEach { language ->
                        FilterChip(
                            selected = uiState.language == language.code,
                            onClick = { onLanguageSelected(language.code) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = {
                                Text(
                                    text = stringResource(language.labelRes),
                                    fontFamily = fontFamilyForLanguageTag(language.code)
                                )
                            }
                        )
                    }
                }

                HorizontalDivider(color = tokens.hairline, modifier = Modifier.padding(vertical = 4.dp))

                SettingsToggleRow(
                    label = stringResource(R.string.settings_flag_fallback),
                    description = stringResource(R.string.settings_flag_fallback_desc),
                    checked = preferIsoFlagFallback,
                    onCheckedChange = onFlagFallbackChanged,
                    thumbIcon = Icons.Filled.Flag
                )

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_regions_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_regions_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                    TextButton(
                        onClick = { regionsExpanded = !regionsExpanded },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (regionsExpanded) R.string.settings_regions_collapse
                                else R.string.settings_regions_expand
                            )
                        )
                        Icon(
                            imageVector = if (regionsExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (regionsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CountryCatalog.all().forEach { country ->
                            CountryFlagWithName(
                                countryCode = country.code,
                                displayName = country.displayName,
                                preferIsoFallback = preferIsoFlagFallback
                            )
                        }
                    }
                }
            }

            // 3. Gameplay
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_gameplay),
                tone = Tone.POSITIVE
            ) {
                SettingsToggleRow(
                    label = stringResource(R.string.settings_notifications),
                    description = stringResource(R.string.settings_notifications_desc),
                    checked = uiState.notificationsEnabled,
                    onCheckedChange = onNotificationsChanged,
                    thumbIcon = Icons.Filled.Notifications
                )
                HorizontalDivider(color = tokens.hairline)
                Text(
                    text = stringResource(R.string.settings_replay_tour_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_replay_tour_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                LedgeButton(
                    text = stringResource(R.string.btn_replay_guided_tour),
                    leadingIcon = AppIcons.Sunrise,
                    onClick = onReplayGuidedTour,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    fillMaxWidth = true
                )
            }

            // 3b. Content comfort
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_content),
                tone = Tone.WARM
            ) {
                Text(
                    text = stringResource(R.string.settings_content_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                SettingsToggleRow(
                    label = stringResource(R.string.settings_content_violence_title),
                    description = stringResource(R.string.settings_content_violence_desc),
                    checked = uiState.allowViolenceAndCrime,
                    onCheckedChange = onAllowViolenceAndCrimeChanged,
                    thumbIcon = AppIcons.CourtGavel
                )
                HorizontalDivider(color = tokens.hairline)
                SettingsToggleRow(
                    label = stringResource(R.string.settings_content_romance_title),
                    description = stringResource(R.string.settings_content_romance_desc),
                    checked = uiState.allowMatureRomance,
                    onCheckedChange = onAllowMatureRomanceChanged,
                    thumbIcon = AppIcons.Relationship
                )
                HorizontalDivider(color = tokens.hairline)
                SettingsToggleRow(
                    label = stringResource(R.string.settings_content_substance_title),
                    description = stringResource(R.string.settings_content_substance_desc),
                    checked = uiState.allowSubstanceUse,
                    onCheckedChange = onAllowSubstanceUseChanged,
                    thumbIcon = Icons.Rounded.WarningAmber
                )
                HorizontalDivider(color = tokens.hairline)
                SettingsToggleRow(
                    label = stringResource(R.string.settings_content_death_title),
                    description = stringResource(R.string.settings_content_death_desc),
                    checked = uiState.allowDeathAndSelfHarm,
                    onCheckedChange = onAllowDeathAndSelfHarmChanged,
                    thumbIcon = AppIcons.Tombstone
                )
            }

            // 4. Data
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_data),
                tone = Tone.NEUTRAL
            ) {
                Text(
                    text = stringResource(R.string.settings_export_import_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_export_import_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (slotId in 0 until MAX_SLOTS) {
                        val slot = uiState.slots.find { it.slotId == slotId }
                        val chipLabel = when {
                            slot == null || slot.isEmpty -> stringResource(
                                R.string.settings_slot_chip_empty,
                                slotId + 1
                            )
                            slot.isCorrupted -> stringResource(
                                R.string.settings_slot_chip_damaged,
                                slotId + 1
                            )
                            else -> stringResource(
                                R.string.settings_slot_chip_occupied,
                                slotId + 1,
                                slot.name.orEmpty(),
                                slot.age ?: 0
                            )
                        }
                        FilterChip(
                            selected = uiState.selectedDataSlotId == slotId,
                            onClick = { onSelectDataSlot(slotId) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = {
                                Text(
                                    text = chipLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                val selectedSlot = uiState.slots.find { it.slotId == uiState.selectedDataSlotId }
                val canExportSelected = selectedSlot != null &&
                    !selectedSlot.isEmpty &&
                    !selectedSlot.isCorrupted

                LedgeButton(
                    text = stringResource(R.string.btn_export_slot),
                    leadingIcon = Icons.Filled.Upload,
                    onClick = {
                        exportLauncher.launch(suggestedExportFileName(uiState.selectedDataSlotId))
                    },
                    enabled = canExportSelected,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )

                LedgeButton(
                    text = stringResource(R.string.btn_import_slot),
                    leadingIcon = Icons.Filled.Download,
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )

                uiState.dataTransferStatus?.let { status ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.surfaceElevated,
                        border = BorderStroke(1.dp, tokens.hairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(
                                onClick = onDataTransferStatusDismissed,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(text = stringResource(R.string.dismiss_notice), maxLines = 1)
                            }
                        }
                    }
                }

                HorizontalDivider(color = tokens.hairline, modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(R.string.settings_reset_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                LedgeButton(
                    text = stringResource(R.string.settings_reset_all_data),
                    onClick = onResetAllDataRequested,
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }

            // 5. About
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_about),
                tone = Tone.NEUTRAL
            ) {
                Text(
                    text = stringResource(R.string.play_store_app_name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.brand.accent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                Text(
                    text = stringResource(R.string.settings_developer_credits),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                HorizontalDivider(color = tokens.hairline, modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = stringResource(R.string.settings_send_feedback_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                LedgeButton(
                    text = stringResource(R.string.settings_send_feedback),
                    onClick = {
                        val shareIntent = com.maisha.game.feedback.FeedbackReportExporter
                            .createShareChooserIntent(context, uiState)
                        runCatching { context.startActivity(shareIntent) }
                    },
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }

            // 6. Privacy
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_privacy),
                tone = Tone.INFO
            ) {
                Text(
                    text = stringResource(R.string.settings_privacy_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                SettingsToggleRow(
                    label = stringResource(R.string.settings_ad_consent_title),
                    description = stringResource(R.string.settings_ad_consent_desc),
                    checked = uiState.adPersonalizationConsent,
                    onCheckedChange = onAdPersonalizationConsentChanged,
                    thumbIcon = Icons.Rounded.Security
                )
                SettingsToggleRow(
                    label = stringResource(R.string.settings_ad_under_age_title),
                    description = stringResource(R.string.settings_ad_under_age_desc),
                    checked = uiState.underAgeAdRestricted,
                    onCheckedChange = onUnderAgeAdRestrictedChanged,
                    thumbIcon = Icons.Rounded.Shield
                )
                if (privacyPolicyAvailable) {
                    Text(
                        text = stringResource(R.string.settings_privacy_policy),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.info.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl))
                                )
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            }

            if (BuildConfig.DEBUG && onOpenKitGallery != null) {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_developer),
                    tone = Tone.BRAND
                ) {
                    Text(
                        text = stringResource(R.string.settings_open_kit_gallery_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    LedgeButton(
                        text = stringResource(R.string.settings_open_kit_gallery),
                        onClick = onOpenKitGallery,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    tone: Tone = Tone.NEUTRAL,
    content: @Composable () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = tone,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                modifier = Modifier.semantics { heading() }
            )
            content()
        }
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    description: String,
    value: Float,
    enabled: Boolean,
    valueLabel: String,
    contentDescriptionText: String,
    onValueChange: (Float) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val pct = (value.coerceIn(0f, 1f) * 100f).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                label = valueLabel,
                tone = if (enabled) Tone.WARM else Tone.MUTED
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary
        )
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            steps = 9,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = tokens.brand.accent,
                activeTrackColor = tokens.brand.accent,
                inactiveTrackColor = tokens.surfaceSunken
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics {
                    contentDescription = contentDescriptionText
                    stateDescription = "$pct%"
                }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    thumbIcon: ImageVector,
    enabled: Boolean = true
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) tokens.inkPrimary else tokens.inkTertiary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) tokens.inkSecondary else tokens.inkTertiary,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.brand.onAccent,
                checkedTrackColor = tokens.brand.accent
            ),
            thumbContent = {
                Icon(
                    imageVector = thumbIcon,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        )
    }
}
