package com.maisha.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.JobModeId
import com.maisha.game.domain.career.modes.JobModeEngine
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobModeWorkDeskSheet(
    character: Character,
    onPerformAction: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val snapshot = JobModeEngine.describeDeskSnapshot(character) ?: return
    val tokens = MaishaKitTheme.tokens
    val sheetTone = when (snapshot.modeId) {
        JobModeId.MEDICAL, JobModeId.AGRICULTURE -> Tone.POSITIVE
        JobModeId.LEGAL, JobModeId.TRADES -> Tone.WARM
        JobModeId.SOFTWARE, JobModeId.SALES -> Tone.BRAND
        else -> Tone.INFO
    }

    SheetScaffold(
        title = snapshot.modeTitle,
        subtitle = snapshot.stageSubtitle,
        leadingIcon = AppIcons.Career,
        tone = sheetTone,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(
                        R.string.desk_actions_remaining_fmt,
                        snapshot.actionsRemaining,
                        snapshot.maxActionsPerYear
                    ),
                    tone = if (snapshot.actionsRemaining > 0) Tone.BRAND else Tone.MUTED
                )
                StatusPill(
                    label = stringResource(R.string.desk_energy_available_fmt, character.career.energyLevel),
                    tone = if (character.career.energyLevel >= 20) Tone.POSITIVE else Tone.DANGER
                )
            }

            snapshot.recentOutcomeNote?.let { note ->
                InlineBanner(
                    message = note,
                    severity = BannerSeverity.INFO
                )
            }

            Text(
                text = stringResource(R.string.desk_meters_title),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )

            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.NEUTRAL,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snapshot.meters.forEach { meter ->
                        val ratio = (meter.value.toFloat() / meter.max.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val barColor = when {
                            meter.invertPolarity && ratio >= 0.6f -> tokens.danger.accent
                            meter.invertPolarity -> tokens.warning.accent
                            ratio >= 0.65f -> tokens.positive.accent
                            else -> tokens.brand.accent
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = meter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = meter.subtitle ?: "${meter.value}/${meter.max}",
                                    style = TabularFigures,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.inkSecondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = barColor,
                                trackColor = tokens.surfaceSunken
                            )
                        }
                    }
                }
            }

            if (snapshot.medicalCases.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.desk_cases_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    snapshot.medicalCases.forEach { c ->
                        LedgeCard(
                            variant = if (c.resolved) LedgeCardVariant.FLAT else LedgeCardVariant.TINTED,
                            tone = when (c.outcomeWon) {
                                true -> Tone.POSITIVE
                                false -> Tone.DANGER
                                null -> Tone.INFO
                            },
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = c.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary
                                    )
                                    StatusPill(
                                        label = when (c.outcomeWon) {
                                            true -> "Resolved"
                                            false -> "Complicated"
                                            null -> c.acuity
                                        },
                                        tone = when (c.outcomeWon) {
                                            true -> Tone.POSITIVE
                                            false -> Tone.DANGER
                                            null -> Tone.WARM
                                        }
                                    )
                                }
                                Text(
                                    text = c.diagnosisHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (snapshot.legalCases.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.desk_caseload_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    snapshot.legalCases.forEach { matter ->
                        LedgeCard(
                            variant = if (matter.resolved) LedgeCardVariant.FLAT else LedgeCardVariant.TINTED,
                            tone = when (matter.won) {
                                true -> Tone.POSITIVE
                                false -> Tone.DANGER
                                null -> Tone.WARM
                            },
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = matter.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = "${matter.area} · Prep ${matter.prepLevel}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                                StatusPill(
                                    label = when (matter.won) {
                                        true -> "Won"
                                        false -> "Lost"
                                        null -> if (matter.isProBono) "Pro Bono" else "Pending"
                                    },
                                    tone = when (matter.won) {
                                        true -> Tone.POSITIVE
                                        false -> Tone.DANGER
                                        null -> Tone.INFO
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (snapshot.softwareIncidents.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.desk_incidents_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    snapshot.softwareIncidents.forEach { inc ->
                        LedgeCard(
                            variant = if (inc.resolved) LedgeCardVariant.FLAT else LedgeCardVariant.TINTED,
                            tone = if (inc.resolved) Tone.POSITIVE else Tone.DANGER,
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = inc.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.inkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    label = if (inc.resolved) "Mitigated" else inc.severity,
                                    tone = if (inc.resolved) Tone.POSITIVE else Tone.DANGER
                                )
                            }
                        }
                    }
                }
            }

            if (snapshot.deskCards.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    snapshot.deskCards.forEach { card ->
                        val cardTone = when (card.toneTag) {
                            "POSITIVE" -> Tone.POSITIVE
                            "DANGER" -> Tone.DANGER
                            "BRAND" -> Tone.BRAND
                            else -> Tone.INFO
                        }
                        LedgeCard(
                            variant = LedgeCardVariant.TINTED,
                            tone = cardTone,
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = card.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                                StatusPill(label = card.badge, tone = cardTone)
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.desk_actions_title),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                snapshot.actions.forEach { action ->
                    val hasEnergy = character.career.energyLevel >= action.energyCost
                    val canRun = action.enabled && hasEnergy && snapshot.actionsRemaining > 0
                    ActionCard(
                        icon = when (snapshot.modeId) {
                            JobModeId.MEDICAL -> AppIcons.Health
                            JobModeId.LEGAL -> AppIcons.CourtGavel
                            JobModeId.SOFTWARE -> AppIcons.Career
                            else -> AppIcons.Performance
                        },
                        title = action.label,
                        description = action.subtitle,
                        metaLabel = stringResource(R.string.desk_action_meta_fmt, action.timeHours),
                        energyCost = action.energyCost,
                        trailingBadge = action.tag,
                        enabled = canRun,
                        accent = if (canRun) ActionCardAccent.GOLD else ActionCardAccent.DEFAULT,
                        onClick = { onPerformAction(action.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
    }
}
