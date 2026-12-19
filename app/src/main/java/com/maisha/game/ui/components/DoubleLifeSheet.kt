package com.maisha.game.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ConfrontationChoice
import com.maisha.game.data.model.SecretConfrontation
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Standard [SheetScaffold] host for maintaining a secret double life (`Column + verticalScroll`).
 * Adopts identities and confirms coming-clean inline so drill-down never exceeds two levels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoubleLifeSheet(
    character: Character,
    onAdoptSecret: (SecretIdentityType, String, String?) -> Unit,
    onPlantAlibi: () -> Unit,
    onScrubTracks: () -> Unit,
    onExploitSecret: () -> Unit,
    onComeClean: () -> Unit,
    onDismiss: () -> Unit
) {
    val secret = character.doubleLife.activeSecret
    SheetScaffold(
        title = stringResource(R.string.sheet_double_life_title),
        subtitle = stringResource(R.string.sheet_double_life_subtitle),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.DOUBLE_LIFE),
        tone = if (secret != null && secret.exposureRisk >= 75) Tone.DANGER else Tone.WARM,
        context = com.maisha.game.ui.theme.MaishaContext.CRIME,
        onDismiss = onDismiss
    ) {
        DoubleLifeBoard(
            character = character,
            onAdoptSecret = onAdoptSecret,
            onPlantAlibi = onPlantAlibi,
            onScrubTracks = onScrubTracks,
            onExploitSecret = onExploitSecret,
            onComeClean = onComeClean
        )
    }
}

@Composable
fun DoubleLifeBoard(
    character: Character,
    onAdoptSecret: (SecretIdentityType, String, String?) -> Unit,
    onPlantAlibi: () -> Unit,
    onScrubTracks: () -> Unit,
    onExploitSecret: () -> Unit,
    onComeClean: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val secret = character.doubleLife.activeSecret
    var adoptingType by remember { mutableStateOf<SecretIdentityType?>(null) }
    var confirmComeClean by remember { mutableStateOf(false) }

    val pendingAdopt = adoptingType

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when {
            pendingAdopt != null -> {
                var codename by remember(pendingAdopt) { mutableStateOf(pendingAdopt.title) }
                var coverStory by remember(pendingAdopt) { mutableStateOf(pendingAdopt.defaultCoverStory) }

                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = Tone.BRAND,
                    hasLedge = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.dialog_adopt_secret_title, pendingAdopt.title),
                            subtitle = stringResource(R.string.dialog_adopt_secret_prompt),
                            icon = AppIcons.forActionCategory(ActionCategoryIcon.DOUBLE_LIFE),
                            tone = Tone.BRAND
                        )

                        OutlinedTextField(
                            value = codename,
                            onValueChange = { codename = it },
                            label = { Text(stringResource(R.string.label_codename_field)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = coverStory,
                            onValueChange = { coverStory = it },
                            label = { Text(stringResource(R.string.label_cover_story_field)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LedgeButton(
                                text = stringResource(R.string.btn_cancel),
                                onClick = { adoptingType = null },
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1f)
                            )
                            LedgeButton(
                                text = stringResource(R.string.btn_initiate_double_life),
                                onClick = {
                                    onAdoptSecret(pendingAdopt, codename, coverStory)
                                    adoptingType = null
                                },
                                variant = LedgeButtonVariant.PRIMARY,
                                tone = Tone.BRAND,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    }
                }
            }

            confirmComeClean && secret != null -> {
                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = Tone.DANGER,
                    hasLedge = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.double_life_come_clean_confirm_title),
                            icon = Icons.Default.Warning,
                            tone = Tone.DANGER
                        )
                        StatusPill(
                            label = stringResource(R.string.action_odds_severe),
                            tone = Tone.DANGER
                        )
                        Text(
                            text = stringResource(R.string.double_life_come_clean_confirm_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LedgeButton(
                                text = stringResource(R.string.btn_cancel),
                                onClick = { confirmComeClean = false },
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1f)
                            )
                            LedgeButton(
                                text = stringResource(R.string.btn_come_clean),
                                onClick = {
                                    confirmComeClean = false
                                    onComeClean()
                                },
                                variant = LedgeButtonVariant.DANGER,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }
            }

            else -> {
                if (secret != null) {
                    ActiveSecretStatusCard(
                        secret = secret,
                        countryCode = character.countryCode,
                        onPlantAlibi = onPlantAlibi,
                        onScrubTracks = onScrubTracks,
                        onExploitSecret = onExploitSecret,
                        onRequestComeClean = { confirmComeClean = true }
                    )
                } else {
                    SectionHeader(
                        title = stringResource(R.string.label_available_identities),
                        icon = AppIcons.forActionCategory(ActionCategoryIcon.DOUBLE_LIFE),
                        tone = Tone.WARM
                    )

                    SecretIdentityType.entries.forEach { type ->
                        val isAgeMet = character.age >= type.minAge
                        AvailableIdentityCard(
                            type = type,
                            isEligible = isAgeMet,
                            onSelect = { adoptingType = type }
                        )
                    }
                }

                if (character.doubleLife.exposedHistory.isNotEmpty()) {
                    PastExposuresCard(character = character)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveSecretStatusCard(
    secret: SecretIdentity,
    countryCode: String,
    onPlantAlibi: () -> Unit,
    onScrubTracks: () -> Unit,
    onExploitSecret: () -> Unit,
    onRequestComeClean: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val tensionTone = when {
        secret.exposureRisk >= 75 -> Tone.DANGER
        secret.exposureRisk >= 45 -> Tone.WARNING
        else -> Tone.POSITIVE
    }

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = tensionTone,
        hasLedge = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(label = secret.type.title, tone = Tone.BRAND)
                StatusPill(
                    label = stringResource(R.string.double_life_exposure_fmt, secret.exposureRisk),
                    tone = tensionTone
                )
                if (secret.actionDoneThisYear) {
                    StatusPill(
                        label = stringResource(R.string.action_used_this_year),
                        tone = Tone.MUTED
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = secret.codename,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.label_cover_story, secret.coverStory),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }

            StatBar(
                label = stringResource(R.string.label_exposure_tension, secret.exposureRisk),
                value = secret.exposureRisk,
                icon = AppIcons.UnderworldHeat,
                invertPolarity = true
            )

            StatBar(
                label = stringResource(R.string.label_suspicion_level, secret.suspicionLevel),
                value = secret.suspicionLevel,
                icon = AppIcons.HeistMask,
                invertPolarity = true
            )

            StatBar(
                label = stringResource(R.string.label_alibi_strength, secret.alibiStrength),
                value = secret.alibiStrength,
                icon = AppIcons.GovernmentSeal
            )

            if (secret.annualPayoff > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.label_annual_payoff, formatMoney(secret.annualPayoff, countryCode)),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                    Text(
                        text = stringResource(R.string.label_total_earnings, formatMoney(secret.totalEarningsCollected, countryCode)),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.positive.accent
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.btn_plant_alibi),
                    onClick = onPlantAlibi,
                    enabled = !secret.actionDoneThisYear,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.btn_scrub_tracks),
                    onClick = onScrubTracks,
                    enabled = !secret.actionDoneThisYear,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.btn_exploit_secret),
                    onClick = onExploitSecret,
                    enabled = !secret.actionDoneThisYear,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.btn_come_clean),
                    onClick = onRequestComeClean,
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AvailableIdentityCard(
    type: SecretIdentityType,
    isEligible: Boolean,
    onSelect: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = if (isEligible) LedgeCardVariant.RAISED else LedgeCardVariant.FLAT,
        tone = if (isEligible) Tone.NEUTRAL else Tone.MUTED,
        hasLedge = isEligible,
        contentPadding = PaddingValues(14.dp),
        onClick = { if (isEligible) onSelect() },
        enabled = isEligible
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isEligible) tokens.inkPrimary else tokens.inkTertiary,
                    modifier = Modifier.weight(1f)
                )
                AgeLockChip(
                    requiredAge = type.minAge,
                    unlocked = isEligible
                )
            }

            Text(
                text = type.description,
                style = MaterialTheme.typography.bodySmall,
                color = if (isEligible) tokens.inkSecondary else tokens.inkTertiary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PastExposuresCard(character: Character) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = LedgeCardVariant.SUNKEN,
        tone = Tone.NEUTRAL,
        hasLedge = false,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.section_past_identities),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )
            character.doubleLife.exposedHistory.forEach { record ->
                Text(
                    text = stringResource(R.string.double_life_past_entry_fmt, record.yearExposed, record.codename, record.type.title),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = record.falloutSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
        }
    }
}

/**
 * Dramatic confrontation prompt triggered when a double life's cover cracks.
 */
@Composable
fun SecretConfrontationDialog(
    confrontation: SecretConfrontation,
    countryCode: String,
    onChoice: (ConfrontationChoice) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val dangerColors = tokens.resolve(Tone.DANGER)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(22.dp),
            color = tokens.surface,
            border = BorderStroke(1.5.dp, dangerColors.border),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(dangerColors.container)
                            .border(BorderStroke(1.dp, dangerColors.border), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = dangerColors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.dialog_confrontation_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dangerColors.accent
                        )
                        Text(
                            text = stringResource(R.string.label_confronted_by, confrontation.confrontedBy),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.inkPrimary
                        )
                    }
                }

                Text(
                    text = confrontation.triggerReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )

                ConfrontationChoiceCard(
                    title = stringResource(R.string.btn_choice_double_down),
                    description = stringResource(R.string.desc_choice_double_down),
                    tone = Tone.BRAND,
                    onClick = { onChoice(ConfrontationChoice.DOUBLE_DOWN) }
                )

                ConfrontationChoiceCard(
                    title = stringResource(R.string.btn_choice_bribe_silence, formatMoney(confrontation.silenceBribeCost, countryCode)),
                    description = stringResource(R.string.desc_choice_bribe_silence),
                    tone = Tone.WARM,
                    onClick = { onChoice(ConfrontationChoice.BRIBE_SILENCE) }
                )

                ConfrontationChoiceCard(
                    title = stringResource(R.string.btn_choice_cut_ties),
                    description = stringResource(R.string.desc_choice_cut_ties),
                    tone = Tone.WARNING,
                    onClick = { onChoice(ConfrontationChoice.CUT_TIES_VANISH) }
                )

                ConfrontationChoiceCard(
                    title = stringResource(R.string.btn_choice_confess),
                    description = stringResource(R.string.desc_choice_confess),
                    tone = Tone.DANGER,
                    onClick = { onChoice(ConfrontationChoice.CONFESS_FALLOUT) }
                )
            }
        }
    }
}

@Composable
private fun ConfrontationChoiceCard(
    title: String,
    description: String,
    tone: Tone,
    onClick: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = tone,
        hasLedge = true,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = toneColors.accent
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        }
    }
}
