// app/src/main/java/com/maisha/game/ui/slots/SlotPickerScreen.kt
package com.maisha.game.ui.slots

import android.text.format.DateFormat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.maisha.game.ui.theme.icons.filled.BrokenImage
import com.maisha.game.ui.theme.icons.filled.CloudSync
import com.maisha.game.ui.theme.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.maisha.game.R
import com.maisha.game.data.local.SaveSlotMetadata
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.FadingCardArtwork
import com.maisha.game.ui.components.countryDisplayName
import com.maisha.game.ui.theme.CardCoralBg
import com.maisha.game.ui.theme.CardLavenderBg
import com.maisha.game.ui.theme.CardLavenderBorder
import com.maisha.game.ui.theme.CardMintBg
import com.maisha.game.ui.theme.CardMintBorder
import com.maisha.game.ui.theme.CardTealBg
import com.maisha.game.ui.theme.CardTealBorder
import com.maisha.game.ui.theme.CoralNegative
import com.maisha.game.ui.theme.CreamBg
import com.maisha.game.ui.theme.CreamMuted
import com.maisha.game.ui.theme.CrimsonDanger
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.EmeraldCashBright
import com.maisha.game.ui.theme.GoldAccent
import com.maisha.game.ui.theme.Hairline
import com.maisha.game.ui.theme.HeroForestEnd
import com.maisha.game.ui.theme.HeroForestStart
import com.maisha.game.ui.theme.InkPrimary
import com.maisha.game.ui.theme.MaishaRadius
import com.valentinilk.shimmer.shimmer
import com.maisha.game.ui.theme.MaishaSpacing
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.ObsidianBg
import com.maisha.game.ui.theme.OutlineInk
import com.maisha.game.ui.theme.PaperWhite
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.SteelSecondary
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import java.util.Calendar
import java.util.Date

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
    modifier: Modifier = Modifier
) {
    val timeOfDayBrush = remember { timeOfDayBackgroundBrush() }
    val rootModifier = modifier
        .fillMaxSize()
        .background(timeOfDayBrush)
        .windowInsetsPadding(WindowInsets.safeDrawing)

    if (uiState.isLoading) {
        Column(
            modifier = rootModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLoadingIndicator()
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
        modifier = rootModifier.padding(horizontal = MaishaSpacing.md, vertical = MaishaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(listOf(HeroForestStart, HeroForestEnd)))
        ) {
            FadingCardArtwork(
                drawableName = "img_onboarding_world",
                maxAlpha = 0.22f,
                scale = 1.12f,
                leftFadeEndFraction = 0.42f,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 160.dp, height = 84.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.screen_slot_picker_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.screen_slot_picker_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                IconButton(
                    onClick = onSyncCloud,
                    enabled = !uiState.isCloudSyncing
                ) {
                    if (uiState.isCloudSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = stringResource(R.string.content_desc_cloud_sync),
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.content_desc_settings),
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        uiState.statusMessage?.let { status ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardTealBg,
                border = BorderStroke(1.dp, CardTealBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary,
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

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.slots, key = { it.slotId }) { slot ->
                val onContinueSlot = remember(slot.slotId, onContinue) { { onContinue(slot.slotId) } }
                val onViewSummarySlot = remember(slot.slotId, onViewSummary) { { onViewSummary(slot.slotId) } }
                val onStartNewLifeSlot = remember(slot.slotId, onStartNewLife) { { onStartNewLife(slot.slotId) } }
                val onRestoreBackupSlot = remember(slot.slotId, onRestoreBackup) { { onRestoreBackup(slot.slotId) } }
                val onClearCorruptedSlotCb = remember(slot.slotId, onClearCorruptedSlot) { { onClearCorruptedSlot(slot.slotId) } }
                SlotCard(
                    slot = slot,
                    onContinue = onContinueSlot,
                    onViewSummary = onViewSummarySlot,
                    onStartNewLife = onStartNewLifeSlot,
                    onRestoreBackup = onRestoreBackupSlot,
                    onClearCorrupted = onClearCorruptedSlotCb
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

    uiState.pendingCloudConflict?.let { conflict ->
        CloudConflictChooserDialog(
            conflict = conflict,
            onKeepDevice = onKeepDeviceSaveConflict,
            onUseCloud = onUseCloudSaveConflict,
            onDismiss = onDismissCloudConflict
        )
    }
}

@Composable
fun DatabaseUnavailableScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = MaishaSpacing.md, vertical = MaishaSpacing.lg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.BrokenImage,
            contentDescription = null,
            tint = CoralNegative,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.database_unavailable_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = CoralNegative
        )
        Text(
            text = stringResource(R.string.database_unavailable_message),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = stringResource(R.string.database_unavailable_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        Button(
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Text(stringResource(R.string.btn_open_settings_reset_data))
        }
    }
}

@Composable
private fun SlotCard(
    slot: SlotSummary,
    onContinue: () -> Unit,
    onViewSummary: () -> Unit,
    onStartNewLife: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCorrupted: () -> Unit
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
            onContinue = onContinue,
            onViewSummary = onViewSummary,
            onStartNewLife = onStartNewLife
        )
    }
}

@Composable
private fun OccupiedSlotCard(
    slot: SlotSummary,
    onContinue: () -> Unit,
    onViewSummary: () -> Unit,
    onStartNewLife: () -> Unit
) {
    val countryCode = slot.countryCode
    val jobLabel = when {
        slot.isRetired -> stringResource(R.string.label_retired)
        !slot.jobTitle.isNullOrBlank() -> slot.jobTitle
        else -> stringResource(R.string.career_unemployed)
    }
    val netWorthLabel = slot.netWorth?.let { worth ->
        formatMoney(worth, countryCode ?: "XX")
    }

    val isAlive = slot.alive == true
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isAlive) CardMintBg else CardLavenderBg
        ),
        border = BorderStroke(1.dp, if (isAlive) CardMintBorder else CardLavenderBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = if (isAlive) "img_nav_life" else "img_asset_heirloom_watch",
                maxAlpha = 0.20f,
                scale = 1.12f,
                leftFadeEndFraction = 0.44f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 132.dp, height = 104.dp)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarImage(
                    config = slot.avatarConfig ?: AvatarConfig.DEFAULT,
                    size = 64.dp,
                    age = slot.age ?: 18,
                    forPlayerCharacter = true,
                    seed = slot.name ?: "slot-${slot.slotId}",
                    useCachedBitmap = true
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.format_slot_number, slot.slotId + 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (slot.alive == true) {
                            slot.name.orEmpty()
                        } else {
                            stringResource(R.string.format_slot_deceased, slot.name.orEmpty())
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (slot.age != null) {
                        Text(
                            text = if (slot.alive == true) {
                                stringResource(R.string.format_age, slot.age)
                            } else {
                                stringResource(
                                    R.string.format_died_at_age,
                                    stringResource(R.string.format_age, slot.age)
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (slot.alive == true) EmeraldCash else CoralNegative,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (countryCode != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            CountryFlag(countryCode = countryCode, size = 18.dp)
                            Text(
                                text = countryDisplayName(countryCode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!slot.isEmpty && slot.generationNumber != null && slot.generationNumber > 1) {
                        Text(
                            text = stringResource(
                                R.string.format_generation_number,
                                slot.generationNumber
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (netWorthLabel != null) {
                    Text(
                        text = stringResource(R.string.format_slot_net_worth, netWorthLabel),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = stringResource(R.string.format_slot_job, jobLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (slot.alive == true) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldCash,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.btn_continue),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onViewSummary,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            stringResource(R.string.btn_view_summary),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Button(
                        onClick = onStartNewLife,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text(
                            stringResource(R.string.btn_new_life),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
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
    val dashColor = TealPrimary.copy(alpha = 0.75f)
    val cornerRadius = 16.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(CardTealBg.copy(alpha = 0.60f))
            .drawBehind {
                val stroke = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
                drawRoundRect(
                    color = dashColor,
                    style = stroke,
                    cornerRadius = CornerRadius(cornerRadius.toPx())
                )
            }
    ) {
        FadingCardArtwork(
            drawableName = "img_onboarding_welcome",
            maxAlpha = 0.22f,
            scale = 1.12f,
            leftFadeEndFraction = 0.44f,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 136.dp, height = 104.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.format_slot_number, slotId + 1),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.slot_empty),
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Button(
                onClick = onStartNewLife,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldCash)
            ) {
                Text(
                    text = stringResource(R.string.btn_create_new_life),
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun CorruptedSlotCard(
    slot: SlotSummary,
    onRestoreBackup: () -> Unit,
    onClearCorrupted: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(containerColor = CardCoralBg),
        border = BorderStroke(1.5.dp, CrimsonDanger),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.BrokenImage,
                    contentDescription = null,
                    tint = CrimsonDanger,
                    modifier = Modifier.size(44.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = CrimsonDanger,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.slot_corrupted_warning_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonDanger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.format_slot_number, slot.slotId + 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelSecondary
                    )
                    Text(
                        text = stringResource(R.string.slot_save_data_issue),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CrimsonDanger,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.slot_could_not_load),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary,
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
                            color = EmeraldCash,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (slot.hasBackup) {
                Button(
                    onClick = onRestoreBackup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldCash,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_restore_backup),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (slot.hasBackup) {
                OutlinedButton(
                    onClick = onClearCorrupted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonDanger)
                ) {
                    Text(
                        text = stringResource(R.string.btn_clear_and_start_fresh),
                        color = CrimsonDanger,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onClearCorrupted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonDanger,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.btn_clear_and_start_fresh),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudConflictChooserDialog(
    conflict: CloudConflictState,
    onKeepDevice: () -> Unit,
    onUseCloud: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaishaRadius.cardShape,
            color = PaperWhite,
            border = BorderStroke(1.dp, CardTealBorder)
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
                    color = InkPrimary
                )
                Text(
                    text = stringResource(R.string.dialog_cloud_conflict_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelSecondary
                )

                SaveConflictOptionCard(
                    heading = stringResource(R.string.conflict_source_device),
                    metadata = conflict.localMetadata,
                    isDamaged = conflict.localIsDamaged,
                    accentColor = RoyalIndigo,
                    actionLabel = stringResource(R.string.btn_keep_device_save),
                    onAction = onKeepDevice
                )

                SaveConflictOptionCard(
                    heading = stringResource(R.string.conflict_source_cloud),
                    metadata = conflict.cloudMetadata,
                    isDamaged = false,
                    accentColor = EmeraldCash,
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
    accentColor: Color,
    actionLabel: String,
    onAction: () -> Unit
) {
    val context = LocalContext.current
    val lastPlayedText = remember(metadata.lastPlayedMillis, context) {
        if (metadata.lastPlayedMillis <= 0L) {
            null
        } else {
            val d = Date(metadata.lastPlayedMillis)
            "${DateFormat.getMediumDateFormat(context).format(d)} ${DateFormat.getTimeFormat(context).format(d)}"
        }
    } ?: stringResource(R.string.conflict_last_played_unknown)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CreamBg),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            if (isDamaged) {
                Text(
                    text = stringResource(R.string.conflict_damaged_save_tag),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonDanger,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(R.string.conflict_field_name, metadata.name),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.format_age, metadata.age),
                style = MaterialTheme.typography.bodySmall,
                color = SteelSecondary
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
                    color = SteelSecondary,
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
                color = InkPrimary
            )
            Text(
                text = stringResource(R.string.conflict_field_last_played, lastPlayedText),
                style = MaterialTheme.typography.labelSmall,
                color = SteelSecondary
            )
            Button(
                onClick = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = actionLabel,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun currentHourOfDay(): Int =
    Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

private fun isDaytimeHour(hour: Int = currentHourOfDay()): Boolean =
    hour in 6..17

private fun timeOfDayBackgroundBrush(): Brush {
    return Brush.verticalGradient(
        colors = listOf(CreamBg, PaperWhite, CreamMuted)
    )
}

@Preview(showBackground = true, widthDp = 360, name = "Slot picker mixed states")
@Composable
private fun SlotPickerScreenPreview() {
    MaishaTheme {
        SlotPickerScreen(
            uiState = SlotPickerUiState(
                isLoading = false,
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
                        isRetired = false
                    ),
                    SlotSummary(
                        slotId = 1,
                        name = "Broken Save",
                        age = 22,
                        alive = true,
                        isEmpty = false,
                        isCorrupted = true,
                        countryCode = "NG"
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
