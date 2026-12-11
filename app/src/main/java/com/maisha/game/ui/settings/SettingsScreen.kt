// app/src/main/java/com/maisha/game/ui/settings/SettingsScreen.kt
package com.maisha.game.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.maisha.game.ui.theme.icons.filled.Download
import com.maisha.game.ui.theme.icons.filled.Flag
import com.maisha.game.ui.theme.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import com.maisha.game.ui.theme.icons.filled.Upload
import com.maisha.game.ui.theme.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.BuildConfig
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.MAX_SLOTS
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.CountryFlagWithName
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.FadingCardArtwork
import com.maisha.game.ui.theme.CardTealBg
import com.maisha.game.ui.theme.CardTealBorder
import com.maisha.game.ui.theme.CoralNegative
import com.maisha.game.ui.theme.CreamBg
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.HeroForestStart
import com.maisha.game.ui.theme.InkPrimary
import com.maisha.game.ui.theme.PaperWhite
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.LocaleManager
import com.maisha.game.util.formatMoney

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
    onOpenKitGallery: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CreamBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_screen_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = HeroForestStart,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsSectionCard(title = stringResource(R.string.settings_section_preferences)) {
                SettingsToggleRow(
                    label = stringResource(R.string.settings_sound),
                    checked = uiState.soundEnabled,
                    onCheckedChange = onSoundChanged,
                    thumbIcon = Icons.Filled.MusicNote
                )
                SettingsToggleRow(
                    label = stringResource(R.string.settings_haptics),
                    checked = uiState.hapticsEnabled,
                    onCheckedChange = onHapticsChanged,
                    thumbIcon = Icons.Filled.Vibration
                )
                SettingsToggleRow(
                    label = stringResource(R.string.settings_notifications),
                    checked = uiState.notificationsEnabled,
                    onCheckedChange = onNotificationsChanged,
                    thumbIcon = Icons.Filled.Notifications
                )

                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LocaleManager.supportedLanguages.forEach { language ->
                        FilterChip(
                            selected = uiState.language == language.code,
                            onClick = { onLanguageSelected(language.code) },
                            label = { Text(stringResource(language.labelRes)) }
                        )
                    }
                }

                SettingsToggleRow(
                    label = stringResource(R.string.settings_flag_fallback),
                    checked = preferIsoFlagFallback,
                    onCheckedChange = onFlagFallbackChanged,
                    thumbIcon = Icons.Filled.Flag
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_regions_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.settings_regions_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { regionsExpanded = !regionsExpanded }) {
                        Text(
                            text = stringResource(
                                if (regionsExpanded) R.string.settings_regions_collapse
                                else R.string.settings_regions_expand
                            )
                        )
                    }
                }
                if (regionsExpanded) {
                    CountryCatalog.all().forEach { country ->
                        CountryFlagWithName(
                            countryCode = country.code,
                            displayName = country.displayName,
                            preferIsoFallback = preferIsoFlagFallback
                        )
                    }
                }
            }

            SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                Text(
                    text = stringResource(R.string.settings_visual_quality_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_visual_quality_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Text(
                    text = stringResource(
                        if (uiState.resolvedPerformanceTier == PerformanceTier.LOW) {
                            R.string.settings_visual_quality_active_low
                        } else {
                            R.string.settings_visual_quality_active_high
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (uiState.resolvedPerformanceTier == PerformanceTier.LOW) {
                        TealPrimary
                    } else {
                        RoyalIndigo
                    }
                )
            }

            SettingsSectionCard(title = stringResource(R.string.settings_section_data)) {
                Text(
                    text = stringResource(R.string.settings_export_import_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary
                )
                Text(
                    text = stringResource(R.string.settings_export_import_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

                Button(
                    onClick = {
                        exportLauncher.launch(suggestedExportFileName(uiState.selectedDataSlotId))
                    },
                    enabled = canExportSelected,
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
                        imageVector = Icons.Filled.Upload,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_export_slot),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoyalIndigo)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = RoyalIndigo,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_import_slot),
                        color = RoyalIndigo,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }

                uiState.dataTransferStatus?.let { status ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = PaperWhite,
                        border = BorderStroke(1.dp, CardTealBorder)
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
                                color = InkPrimary,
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

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(R.string.settings_reset_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onResetAllDataRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralNegative)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_all_data),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            SettingsSectionCard(title = stringResource(R.string.settings_section_about)) {
                Text(
                    text = stringResource(R.string.play_store_app_name),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                if (privacyPolicyAvailable) {
                    Text(
                        text = stringResource(R.string.settings_privacy_policy),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TealPrimary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl))
                                )
                            }
                            .padding(vertical = 4.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.settings_developer_credits),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (BuildConfig.DEBUG && onOpenKitGallery != null) {
                SettingsSectionCard(title = stringResource(R.string.settings_section_developer)) {
                    Text(
                        text = stringResource(R.string.settings_open_kit_gallery_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenKitGallery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_open_kit_gallery),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardTealBg
        ),
        border = BorderStroke(1.dp, CardTealBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_empty_actions",
                maxAlpha = 0.14f,
                scale = 1.12f,
                leftFadeEndFraction = 0.45f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 116.dp, height = 84.dp)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                content()
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    thumbIcon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
