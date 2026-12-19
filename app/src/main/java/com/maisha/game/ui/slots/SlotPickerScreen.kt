package com.maisha.game.ui.slots

import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.ui.platform.testTag
import com.maisha.game.ui.theme.icons.rounded.EmojiEvents
import com.maisha.game.ui.theme.icons.rounded.Schedule
import com.maisha.game.ui.theme.icons.rounded.Shield
import com.maisha.game.ui.theme.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.maisha.game.R
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.local.SaveSlotMetadata
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Expression
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.avatar.resolveOutfitForState
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.CrestGenerationBadge
import com.maisha.game.ui.components.FamilyPerksSheet
import com.maisha.game.ui.components.InlineOfflineFlavorNotice
import com.maisha.game.ui.components.JuaMascot
import com.maisha.game.ui.components.JuaPose
import com.maisha.game.ui.components.MaishaButtonPulseDots
import com.maisha.game.ui.components.PolaroidSlotFrame
import com.maisha.game.ui.components.StageBackdropCanvas
import com.maisha.game.ui.components.StageBackdropType
import com.maisha.game.ui.components.countryDisplayName
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.splash.MaishaSunriseMark
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.filled.BrokenImage
import com.maisha.game.ui.theme.icons.filled.CloudSync
import com.maisha.game.ui.theme.icons.filled.Restore
import com.maisha.game.ui.theme.icons.filled.Upload
import com.maisha.game.util.formatMoney
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlotPickerScreen(
    uiState: SlotPickerUiState,
    onContinue: (Int) -> Unit,
    onViewSummary: (Int) -> Unit,
    onStartNewLife: (Int) -> Unit,
    onConfirmOverwrite: () -> Unit,
    onDismissOverwrite: () -> Unit,
    onClearCorruptedSlot: (Int) -> Unit,
    onConfirmClearCorrupted: () -> Unit,
    onDismissClearCorrupted: () -> Unit,
    onOpenSettings: () -> Unit,
    onRestoreBackup: (Int) -> Unit = {},
    onSyncCloud: () -> Unit = {},
    onKeepDeviceSaveConflict: () -> Unit = {},
    onUseCloudSaveConflict: () -> Unit = {},
    onDismissCloudConflict: () -> Unit = {},
    onStatusMessageDismissed: () -> Unit = {},
    onDeleteSlot: (Int) -> Unit = {},
    onConfirmDeleteSlot: () -> Unit = {},
    onDismissDeleteSlot: () -> Unit = {},
    suggestedExportFileName: (Int) -> String = { "maisha_slot_${it + 1}.maisha" },
    onExportSlotToUri: (Int, Uri) -> Unit = { _, _ -> },
    legacyPerksSnapshot: LegacyPerksSnapshot = LegacyPerksSnapshot(),
    onUnlockFamilyPerk: (String) -> Unit = {},
    onToggleFamilyPerk: (String) -> Unit = {},
    onPlayDailyLife: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    var pendingExportSlotId by remember { mutableStateOf<Int?>(null) }
    var inspectedAliveSummarySlot by remember { mutableStateOf<SlotSummary?>(null) }
    var showFamilyPerksSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val slotId = pendingExportSlotId
        pendingExportSlotId = null
        if (uri != null && slotId != null) {
            onExportSlotToUri(slotId, uri)
        }
    }

    val onRequestExportSlot: (Int) -> Unit = remember(suggestedExportFileName) {
        { slotId ->
            pendingExportSlotId = slotId
            exportLauncher.launch(suggestedExportFileName(slotId))
        }
    }

    val rootModifier = modifier
        .fillMaxSize()
        .background(tokens.canvas)
        .windowInsetsPadding(WindowInsets.safeDrawing)

    if (uiState.isLoading) {
        Column(
            modifier = rootModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLoadingIndicator(includeSkeletonList = true)
        }
        return
    }

    if (uiState.isDatabaseUnavailable) {
        DatabaseUnavailableScreen(
            onOpenSettings = onOpenSettings,
            modifier = rootModifier
        )
        return
    }

    Column(
        modifier = rootModifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Warm Sunrise Top Chrome (open header bar instead of heavy boxed card)
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MaishaSunriseMark(
                        progressProvider = { 1f },
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.screen_slot_picker_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = LocalMaishaFontFamily.current,
                            fontWeight = FontWeight.Black,
                            color = tokens.inkPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.screen_slot_picker_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onSyncCloud,
                    enabled = !uiState.isCloudSyncing,
                    modifier = Modifier.size(48.dp)
                ) {
                    if (uiState.isCloudSyncing) {
                        MaishaButtonPulseDots(color = tokens.brand.accent)
                    } else {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = stringResource(R.string.content_desc_cloud_sync),
                            tint = tokens.inkPrimary
                        )
                    }
                }
                IconButton(
                    onClick = { showFamilyPerksSheet = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.HeirCrown,
                        contentDescription = stringResource(R.string.family_perks_title),
                        tint = tokens.warm.accent
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.content_desc_settings),
                        tint = tokens.inkPrimary
                    )
                }
            }
            HorizontalDivider(color = tokens.hairline)
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = tokens.warm.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.collections_btn_open),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    StatusPill(
                        label = "${uiState.collectionsPercent}%",
                        tone = Tone.WARM
                    )
                }
                TextButton(
                    onClick = onOpenCollections,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("slot_picker_collections_btn")
                ) {
                    Text(
                        text = stringResource(R.string.btn_continue),
                        maxLines = 1
                    )
                }
            }
            HorizontalDivider(color = tokens.hairline.copy(alpha = 0.65f))
        }

        uiState.statusMessage?.let { status ->
            if (status.contains("offline", ignoreCase = true) ||
                status.contains("network", ignoreCase = true) ||
                status.contains("internet", ignoreCase = true)
            ) {
                InlineOfflineFlavorNotice(
                    body = status,
                    onDismiss = onStatusMessageDismissed
                )
            } else {
                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = Tone.INFO,
                    hasLedge = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.info.onContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = onStatusMessageDismissed,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dismiss_notice), maxLines = 1)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            uiState.dailyTile?.let { daily ->
                item(key = "daily_life_tile") {
                    DailyLifeCard(
                        daily = daily,
                        equippedFrameId = uiState.equippedFrameId,
                        onPlayDailyLife = onPlayDailyLife
                    )
                }
            }
            items(uiState.slots, key = { it.slotId }) { slot ->
                val onContinueSlot = remember(slot.slotId, onContinue) { { onContinue(slot.slotId) } }
                val onSummarySlot = remember(slot, onViewSummary) {
                    {
                        if (slot.alive == true) {
                            inspectedAliveSummarySlot = slot
                        } else {
                            onViewSummary(slot.slotId)
                        }
                    }
                }
                val onStartNewLifeSlot = remember(slot.slotId, onStartNewLife) { { onStartNewLife(slot.slotId) } }
                val onRestoreBackupSlot = remember(slot.slotId, onRestoreBackup) { { onRestoreBackup(slot.slotId) } }
                val onClearCorruptedSlotCb = remember(slot.slotId, onClearCorruptedSlot) { { onClearCorruptedSlot(slot.slotId) } }
                val onExportSlotCb = remember(slot.slotId, onRequestExportSlot) { { onRequestExportSlot(slot.slotId) } }
                val onDeleteSlotCb = remember(slot.slotId, onDeleteSlot) { { onDeleteSlot(slot.slotId) } }

                SlotCard(
                    slot = slot,
                    equippedFrameId = uiState.equippedFrameId,
                    onContinue = onContinueSlot,
                    onSummary = onSummarySlot,
                    onStartNewLife = onStartNewLifeSlot,
                    onRestoreBackup = onRestoreBackupSlot,
                    onClearCorrupted = onClearCorruptedSlotCb,
                    onExport = onExportSlotCb,
                    onDelete = onDeleteSlotCb
                )
            }
        }
    }

    uiState.pendingOverwriteSlotId?.let { slotId ->
        val slot = uiState.slots.find { it.slotId == slotId }
        val saveLabel = if (slot?.name != null) {
            stringResource(R.string.format_slot_named_save, slot.name)
        } else {
            stringResource(R.string.dialog_overwrite_existing_save)
        }
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_overwrite_slot_title),
            description = stringResource(R.string.dialog_overwrite_slot_body, slotId + 1, saveLabel),
            confirmLabel = stringResource(R.string.btn_overwrite),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirmOverwrite,
            onDismiss = onDismissOverwrite
        )
    }

    uiState.pendingClearCorruptedSlotId?.let { slotId ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_clear_corrupted_title),
            description = stringResource(R.string.dialog_clear_corrupted_body, slotId + 1),
            confirmLabel = stringResource(R.string.btn_clear_and_start_fresh),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirmClearCorrupted,
            onDismiss = onDismissClearCorrupted
        )
    }

    // Named Delete Confirmation Sheet (SheetScaffold)
    uiState.pendingDeleteSlotId?.let { slotId ->
        val targetSlot = uiState.slots.find { it.slotId == slotId }
        val targetName = targetSlot?.name?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.format_slot_number, slotId + 1)
        SheetScaffold(
            title = stringResource(R.string.dialog_delete_slot_title, targetName),
            subtitle = stringResource(R.string.format_slot_number, slotId + 1),
            leadingIcon = Icons.Filled.Delete,
            tone = Tone.DANGER,
            context = com.maisha.game.ui.theme.MaishaContext.CRIME,
            onDismiss = onDismissDeleteSlot,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            bottomBar = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LedgeButton(
                        text = stringResource(R.string.btn_cancel),
                        onClick = onDismissDeleteSlot,
                        variant = LedgeButtonVariant.SECONDARY,
                        modifier = Modifier.weight(1f)
                    )
                    LedgeButton(
                        text = stringResource(R.string.btn_delete_named_slot, targetName),
                        onClick = onConfirmDeleteSlot,
                        variant = LedgeButtonVariant.DANGER,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        ) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.DANGER,
                hasLedge = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.dialog_delete_slot_body, targetName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.danger.onContainer
                )
            }
        }
    }

    // Live Snapshot Summary Sheet for alive saves (deceased saves navigate to TombstoneSummary)
    inspectedAliveSummarySlot?.let { slot ->
        AliveSlotSummarySheet(
            slot = slot,
            equippedFrameId = uiState.equippedFrameId,
            onDismiss = { inspectedAliveSummarySlot = null },
            onContinue = {
                inspectedAliveSummarySlot = null
                onContinue(slot.slotId)
            },
            onExport = {
                inspectedAliveSummarySlot = null
                onRequestExportSlot(slot.slotId)
            }
        )
    }

    uiState.pendingCloudConflict?.let { conflict ->
        CloudConflictChooserDialog(
            conflict = conflict,
            onKeepDevice = onKeepDeviceSaveConflict,
            onUseCloud = onUseCloudSaveConflict,
            onDismiss = onDismissCloudConflict
        )
    }

    if (showFamilyPerksSheet) {
        FamilyPerksSheet(
            snapshot = legacyPerksSnapshot,
            onUnlockPerk = onUnlockFamilyPerk,
            onToggleActivePerk = onToggleFamilyPerk,
            onDismiss = { showFamilyPerksSheet = false }
        )
    }
}

@Composable
fun DatabaseUnavailableScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.BrokenImage,
            contentDescription = null,
            tint = tokens.danger.accent,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.database_unavailable_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.danger.accent,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.database_unavailable_message),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.inkPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = stringResource(R.string.database_unavailable_hint),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        LedgeButton(
            text = stringResource(R.string.btn_open_settings_reset_data),
            onClick = onOpenSettings,
            variant = LedgeButtonVariant.PRIMARY,
            fillMaxWidth = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLifeCard(
    daily: DailyLifeTileUiState,
    equippedFrameId: String,
    onPlayDailyLife: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val ctaLabel = when {
        daily.completedToday -> stringResource(R.string.daily_life_btn_view_summary)
        daily.activeAge != null -> stringResource(R.string.daily_life_btn_continue, daily.activeAge)
        else -> stringResource(R.string.daily_life_btn_start)
    }

    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = Tone.WARM,
        hasLedge = false,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_life_slot_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarImage(
                    config = daily.avatarConfig,
                    size = 46.dp,
                    age = daily.activeAge ?: 18,
                    forPlayerCharacter = true,
                    expression = if (daily.completedToday) Expression.HAPPY else Expression.NEUTRAL,
                    frameId = equippedFrameId,
                    useCachedBitmap = true
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = tokens.warm.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.daily_life_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = LocalMaishaFontFamily.current,
                            fontWeight = FontWeight.Black,
                            color = tokens.inkPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        StatusPill(
                            label = stringResource(R.string.daily_life_badge_fmt, daily.dayNumber),
                            tone = Tone.WARM
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CountryFlag(countryCode = daily.countryCode, size = 18.dp)
                        Text(
                            text = stringResource(
                                R.string.daily_life_subtitle_fmt,
                                daily.characterName,
                                countryDisplayName(daily.countryCode)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                JuaMascot(
                    pose = if (daily.currentStreak > 0 || daily.completedToday) {
                        JuaPose.CELEBRATE
                    } else {
                        JuaPose.WAVE
                    },
                    size = 32.dp
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.daily_life_streak_fmt, daily.currentStreak),
                    tone = if (daily.currentStreak > 0) Tone.POSITIVE else Tone.NEUTRAL
                )
                StatusPill(
                    label = stringResource(
                        if (daily.freezeAvailableThisWeek) {
                            R.string.daily_life_freeze_ready
                        } else {
                            R.string.daily_life_freeze_used
                        }
                    ),
                    tone = if (daily.freezeAvailableThisWeek) Tone.INFO else Tone.MUTED,
                    leadingIcon = Icons.Rounded.Shield
                )
                StatusPill(
                    label = stringResource(R.string.daily_life_countdown_fmt, daily.countdownText),
                    tone = Tone.NEUTRAL,
                    leadingIcon = Icons.Rounded.Schedule
                )
            }

            Text(
                text = if (daily.bestScore > 0) {
                    stringResource(
                        R.string.daily_life_personal_best_fmt,
                        numberFmt.format(daily.bestScore),
                        daily.bestScoreDayNumber.coerceAtLeast(1)
                    )
                } else {
                    stringResource(R.string.daily_life_no_best_yet)
                },
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkSecondary
            )

            LedgeButton(
                text = ctaLabel,
                onClick = onPlayDailyLife,
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                tone = if (daily.completedToday) Tone.POSITIVE else Tone.WARM,
                leadingIcon = AppIcons.Sunrise,
                fillMaxWidth = true,
                modifier = Modifier.testTag("daily_life_cta_btn")
            )
        }
    }
}

@Composable
private fun SlotCard(
    slot: SlotSummary,
    equippedFrameId: String,
    onContinue: () -> Unit,
    onSummary: () -> Unit,
    onStartNewLife: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCorrupted: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    when {
        slot.isCorrupted -> CorruptedSlotCard(
            slot = slot,
            onRestoreBackup = onRestoreBackup,
            onClearCorrupted = onClearCorrupted
        )
        slot.isEmpty -> EmptySlotCard(slotId = slot.slotId, onStartNewLife = onStartNewLife)
        else -> OccupiedSlotCard(
            slot = slot,
            equippedFrameId = equippedFrameId,
            onContinue = onContinue,
            onSummary = onSummary,
            onStartNewLife = onStartNewLife,
            onExport = onExport,
            onDelete = onDelete
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OccupiedSlotCard(
    slot: SlotSummary,
    equippedFrameId: String,
    onContinue: () -> Unit,
    onSummary: () -> Unit,
    onStartNewLife: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val countryCode = slot.countryCode ?: "XX"
    val isAlive = slot.alive == true
    val stageType = remember(slot.age, slot.isRetired) {
        resolveSlotBackdropType(slot)
    }
    val jobLabel = when {
        slot.isRetired -> stringResource(R.string.label_retired)
        !slot.jobTitle.isNullOrBlank() -> slot.jobTitle
        else -> stringResource(R.string.career_unemployed)
    }
    val netWorthLabel = slot.netWorth?.let { worth ->
        formatMoney(worth, countryCode)
    }
    val lastPlayedLabel = remember(slot.lastSavedAtMillis, context) {
        formatSlotLastPlayed(context, slot.lastSavedAtMillis)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = if (isAlive) Tone.POSITIVE else Tone.NEUTRAL,
        hasLedge = false,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Polaroid header with tape strip, stage backdrop portrait, crest gen badge & overflow menu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp))
        ) {
            StageBackdropCanvas(
                stageType = stageType,
                darkTheme = tokens.isDark,
                countryCode = slot.countryCode ?: "KE",
                age = slot.age ?: 18,
                health = if (isAlive) 85 else 20,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PolaroidSlotFrame(
                    isAlive = isAlive,
                    frameTiltDegrees = if ((slot.slotId and 1) == 0) -1.8f else 1.5f
                ) {
                    val slotOutfit = resolveOutfitForState(
                        age = slot.age ?: 18,
                        countryCode = slot.countryCode ?: "KE",
                        presetId = slot.avatarConfig?.outfitPresetId
                    )
                    AvatarImage(
                        config = slot.avatarConfig ?: AvatarConfig.DEFAULT,
                        size = 46.dp,
                        age = slot.age ?: 18,
                        forPlayerCharacter = true,
                        expression = if (isAlive) Expression.HAPPY else Expression.NEUTRAL,
                        seed = slot.name ?: "slot-${slot.slotId}",
                        useCachedBitmap = true,
                        frameId = equippedFrameId,
                        outfitStyle = slotOutfit,
                        countryCode = slot.countryCode ?: "KE",
                        backgroundPlateId = slot.avatarConfig?.backgroundPlateId ?: equippedFrameId,
                        generationNumber = (slot.generationNumber ?: 1).coerceAtLeast(1)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(
                            label = stringResource(
                                if (isAlive) R.string.slot_status_alive else R.string.slot_status_deceased
                            ),
                            tone = if (isAlive) Tone.POSITIVE else Tone.MUTED
                        )
                        CrestGenerationBadge(
                            generationNumber = (slot.generationNumber ?: 1).coerceAtLeast(1)
                        )
                    }
                    Text(
                        text = stringResource(R.string.format_slot_number, slot.slotId + 1),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                }

                Box {
                    IconButton(
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            menuExpanded = true
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(
                                R.string.cd_slot_menu,
                                slot.name ?: stringResource(R.string.format_slot_number, slot.slotId + 1)
                            ),
                            tint = tokens.inkPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.btn_continue)) },
                            enabled = isAlive,
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Sunrise,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onContinue()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.btn_slot_menu_summary)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Exam,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSummary()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.btn_slot_menu_export)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Upload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onExport()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.btn_slot_menu_delete),
                                    color = tokens.danger.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = tokens.danger.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = tokens.hairline)

        // Character Identity, Age, Country Flag, Net Worth, Last Played & Primary Action
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = slot.name.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = LocalMaishaFontFamily.current,
                    fontWeight = FontWeight.Black,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                slot.age?.let { age ->
                    Text(
                        text = if (isAlive) {
                            stringResource(R.string.format_age, age)
                        } else {
                            stringResource(
                                R.string.format_died_at_age,
                                stringResource(R.string.format_age, age)
                            )
                        },
                        style = TabularFigures.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isAlive) tokens.positive.accent else tokens.danger.accent
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountryFlag(countryCode = countryCode, size = 18.dp)
                Text(
                    text = countryDisplayName(countryCode),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "·",
                    color = tokens.inkTertiary
                )
                Text(
                    text = jobLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (netWorthLabel != null) {
                    TagChip(
                        label = stringResource(R.string.format_slot_net_worth, netWorthLabel),
                        leadingIcon = AppIcons.Money,
                        tone = Tone.NEUTRAL
                    )
                }
                TagChip(
                    label = stringResource(R.string.slot_last_played_fmt, lastPlayedLabel),
                    tone = Tone.MUTED
                )
            }

            if (isAlive) {
                LedgeButton(
                    text = stringResource(R.string.btn_continue),
                    onClick = onContinue,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgeButton(
                        text = stringResource(R.string.btn_view_summary),
                        onClick = onSummary,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.weight(1f)
                    )
                    LedgeButton(
                        text = stringResource(R.string.btn_new_life),
                        onClick = onStartNewLife,
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySlotCard(
    slotId: Int,
    onStartNewLife: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = Tone.WARM,
        hasLedge = false,
        onClick = onStartNewLife,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(tokens.surface),
                contentAlignment = Alignment.Center
            ) {
                JuaMascot(
                    pose = JuaPose.WAVE,
                    size = 44.dp
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.format_slot_number, slotId + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.warm.onContainer
                )
                Text(
                    text = stringResource(R.string.slot_new_life_headline),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = LocalMaishaFontFamily.current,
                    fontWeight = FontWeight.Black,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.slot_new_life_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LedgeButton(
            text = stringResource(R.string.btn_create_new_life),
            leadingIcon = AppIcons.Sunrise,
            onClick = onStartNewLife,
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.MEDIUM,
            fillMaxWidth = true
        )
    }
}

@Composable
private fun CorruptedSlotCard(
    slot: SlotSummary,
    onRestoreBackup: () -> Unit,
    onClearCorrupted: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = Tone.DANGER,
        hasLedge = false,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.BrokenImage,
                    contentDescription = null,
                    tint = tokens.danger.accent,
                    modifier = Modifier.size(40.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = tokens.danger.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.slot_corrupted_warning_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.danger.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.format_slot_number, slot.slotId + 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                    Text(
                        text = stringResource(R.string.slot_save_data_issue),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.danger.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.slot_could_not_load),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.danger.onContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (slot.hasBackup && !slot.backupName.isNullOrBlank() && slot.backupAge != null) {
                        Text(
                            text = stringResource(
                                R.string.format_slot_backup_available,
                                slot.backupName,
                                slot.backupAge
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.positive.accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (slot.hasBackup) {
                LedgeButton(
                    text = stringResource(R.string.btn_restore_backup),
                    leadingIcon = Icons.Filled.Restore,
                    onClick = onRestoreBackup,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
                LedgeButton(
                    text = stringResource(R.string.btn_clear_and_start_fresh),
                    onClick = onClearCorrupted,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            } else {
                LedgeButton(
                    text = stringResource(R.string.btn_clear_and_start_fresh),
                    onClick = onClearCorrupted,
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AliveSlotSummarySheet(
    slot: SlotSummary,
    equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
    onExport: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val countryCode = slot.countryCode ?: "XX"
    val lastPlayed = remember(slot.lastSavedAtMillis, context) {
        formatSlotLastPlayed(context, slot.lastSavedAtMillis)
    }

    SheetScaffold(
        title = slot.name ?: stringResource(R.string.format_slot_number, slot.slotId + 1),
        subtitle = stringResource(
            R.string.format_age,
            slot.age ?: 0
        ) + " · " + countryDisplayName(countryCode),
        onDismiss = onDismiss,
        tone = Tone.POSITIVE,
        context = com.maisha.game.ui.theme.MaishaContext.LEGACY,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.btn_slot_menu_export),
                    leadingIcon = Icons.Filled.Upload,
                    onClick = onExport,
                    variant = LedgeButtonVariant.SECONDARY,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.btn_continue),
                    onClick = onContinue,
                    variant = LedgeButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            StageBackdropCanvas(
                stageType = resolveSlotBackdropType(slot),
                darkTheme = tokens.isDark,
                countryCode = slot.countryCode ?: "KE",
                age = slot.age ?: 18,
                health = if (resolveSlotBackdropType(slot) == StageBackdropType.HOSPITAL) 20 else 85,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarImage(
                    config = slot.avatarConfig ?: AvatarConfig.DEFAULT,
                    size = 64.dp,
                    age = slot.age ?: 18,
                    forPlayerCharacter = true,
                    seed = slot.name ?: "slot-${slot.slotId}",
                    useCachedBitmap = true,
                    frameId = equippedFrameId,
                    outfitStyle = resolveOutfitForState(
                        age = slot.age ?: 18,
                        countryCode = slot.countryCode ?: "KE",
                        presetId = slot.avatarConfig?.outfitPresetId
                    ),
                    countryCode = slot.countryCode ?: "KE",
                    backgroundPlateId = slot.avatarConfig?.backgroundPlateId ?: equippedFrameId,
                    generationNumber = (slot.generationNumber ?: 1).coerceAtLeast(1)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPill(
                        label = stringResource(R.string.slot_status_alive),
                        tone = Tone.POSITIVE
                    )
                    Text(
                        text = stringResource(
                            R.string.format_generation_number,
                            (slot.generationNumber ?: 1).coerceAtLeast(1)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        slot.netWorth?.let { worth ->
            SummaryDetailRow(
                label = stringResource(R.string.label_net_worth),
                value = formatMoney(worth, countryCode)
            )
        }
        SummaryDetailRow(
            label = stringResource(R.string.nav_career),
            value = when {
                slot.isRetired -> stringResource(R.string.label_retired)
                !slot.jobTitle.isNullOrBlank() -> slot.jobTitle
                else -> stringResource(R.string.career_unemployed)
            }
        )
        SummaryDetailRow(
            label = stringResource(R.string.slot_last_played_label),
            value = lastPlayed
        )
    }
}

@Composable
private fun SummaryDetailRow(label: String, value: String) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
    }
}

@Composable
private fun CloudConflictChooserDialog(
    conflict: CloudConflictState,
    onKeepDevice: () -> Unit,
    onUseCloud: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaishaRadius.cardShape,
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.hairline)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_cloud_conflict_title, conflict.slotId + 1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.dialog_cloud_conflict_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )

                SaveConflictOptionCard(
                    heading = stringResource(R.string.conflict_source_device),
                    metadata = conflict.localMetadata,
                    isDamaged = conflict.localIsDamaged,
                    tone = Tone.INFO,
                    actionLabel = stringResource(R.string.btn_keep_device_save),
                    onAction = onKeepDevice
                )

                SaveConflictOptionCard(
                    heading = stringResource(R.string.conflict_source_cloud),
                    metadata = conflict.cloudMetadata,
                    isDamaged = false,
                    tone = Tone.POSITIVE,
                    actionLabel = stringResource(R.string.btn_use_cloud_save),
                    onAction = onUseCloud
                )

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text(text = stringResource(R.string.btn_cancel))
                }
            }
        }
    }
}

@Composable
private fun SaveConflictOptionCard(
    heading: String,
    metadata: SaveSlotMetadata,
    isDamaged: Boolean,
    tone: Tone,
    actionLabel: String,
    onAction: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    val context = LocalContext.current
    val lastPlayedText = remember(metadata.lastPlayedMillis, context) {
        formatSlotLastPlayed(context, metadata.lastPlayedMillis)
    }

    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = tone,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = toneColors.accent
            )
            if (isDamaged) {
                Text(
                    text = stringResource(R.string.conflict_damaged_save_tag),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.danger.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(R.string.conflict_field_name, metadata.name),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.format_age, metadata.age),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CountryFlag(countryCode = metadata.countryCode, size = 16.dp)
                Text(
                    text = stringResource(
                        R.string.conflict_field_country,
                        countryDisplayName(metadata.countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(
                    R.string.conflict_field_net_worth,
                    formatMoney(metadata.netWorth, metadata.countryCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkPrimary
            )
            Text(
                text = stringResource(R.string.conflict_field_last_played, lastPlayedText),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary
            )
            LedgeButton(
                text = actionLabel,
                onClick = onAction,
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.SMALL,
                fillMaxWidth = true
            )
        }
    }
}

private fun resolveSlotBackdropType(slot: SlotSummary): StageBackdropType {
    val age = slot.age ?: 18
    return when {
        age < 13 -> StageBackdropType.INFANCY_CHILDHOOD
        age in 13..22 -> StageBackdropType.SCHOOL_CAMPUS
        slot.isRetired || age >= 60 -> StageBackdropType.ELDERHOOD
        else -> StageBackdropType.CAREER_SKYLINE
    }
}

private fun formatSlotLastPlayed(
    context: android.content.Context,
    timestampMillis: Long
): String {
    if (timestampMillis <= 0L) return context.getString(R.string.conflict_last_played_unknown)
    val d = Date(timestampMillis)
    return "${DateFormat.getMediumDateFormat(context).format(d)} ${DateFormat.getTimeFormat(context).format(d)}"
}

@Preview(showBackground = true, widthDp = 360, name = "Slot picker light")
@Composable
private fun SlotPickerScreenPreview() {
    MaishaTheme {
        SlotPickerScreen(
            uiState = SlotPickerUiState(
                isLoading = false,
                dailyTile = DailyLifeTileUiState(
                    dayNumber = 345,
                    utcDateIso = "2026-12-18",
                    countryCode = "JP",
                    characterName = "Haruto Sato",
                    avatarConfig = AvatarConfig.DEFAULT,
                    currentStreak = 4,
                    bestStreak = 9,
                    bestScore = 8420,
                    bestScoreDayNumber = 312,
                    freezeAvailableThisWeek = true,
                    countdownText = "11h 40m"
                ),
                slots = listOf(
                    SlotSummary(
                        slotId = 0,
                        name = "Amina Okello",
                        age = 34,
                        alive = true,
                        isEmpty = false,
                        countryCode = "KE",
                        avatarConfig = AvatarConfig.DEFAULT,
                        generationNumber = 2,
                        netWorth = 1_250_000,
                        jobTitle = "Software Engineer",
                        isRetired = false,
                        lastSavedAtMillis = 1_700_000_000_000L
                    ),
                    SlotSummary(
                        slotId = 1,
                        name = "Mateo Silva",
                        age = 81,
                        alive = false,
                        isEmpty = false,
                        countryCode = "BR",
                        generationNumber = 3,
                        netWorth = 850_000,
                        isRetired = true,
                        lastSavedAtMillis = 1_699_000_000_000L
                    ),
                    SlotSummary(
                        slotId = 2,
                        name = null,
                        age = null,
                        alive = null,
                        isEmpty = true
                    )
                )
            ),
            onContinue = {},
            onViewSummary = {},
            onStartNewLife = {},
            onConfirmOverwrite = {},
            onDismissOverwrite = {},
            onClearCorruptedSlot = {},
            onConfirmClearCorrupted = {},
            onDismissClearCorrupted = {},
            onOpenSettings = {}
        )
    }
}
