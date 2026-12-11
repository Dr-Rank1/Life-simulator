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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PrisonActivity
import com.maisha.game.data.model.PrisonGang
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.LockedState
import com.maisha.game.ui.kit.RiskChip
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
 * Standard [SheetScaffold] host for [PrisonYardBoard] (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrisonYardBoardSheet(
    character: Character,
    crimeEngine: CrimeEngine,
    onPerformActivity: (PrisonActivity) -> Unit,
    onDismiss: () -> Unit
) {
    val facilityName = crimeEngine.prisonFacilityName(character.criminalRecord.totalSentenceYears)
    SheetScaffold(
        title = stringResource(R.string.act_cat_prison_title),
        subtitle = stringResource(R.string.prison_facility_label, facilityName),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.PRISON),
        tone = Tone.DANGER,
        onDismiss = onDismiss
    ) {
        PrisonYardBoard(
            character = character,
            crimeEngine = crimeEngine,
            onPerformActivity = onPerformActivity
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrisonYardBoard(
    character: Character,
    crimeEngine: CrimeEngine,
    onPerformActivity: (PrisonActivity) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val dangerColors = tokens.resolve(Tone.DANGER)
    val record = character.criminalRecord
    val facilityName = crimeEngine.prisonFacilityName(record.totalSentenceYears)
    val gangLabel = crimeEngine.gangLabel(record.prisonGang)
    val totalSentence = record.totalSentenceYears.coerceAtLeast(1)
    val sentenceProgressPct = ((record.yearsServed.toFloat() / totalSentence) * 100).toInt().coerceIn(0, 100)
    val isParoleEligible = crimeEngine.paroleEligible(record)
    val paroleOdds = (crimeEngine.paroleChance(record) * 100).toInt()
    val escapeOdds = (crimeEngine.calculateEscapeChance(character) * 100).toInt()
    val paroleOddsTier = ActionOddsTier.fromSuccessPercent(paroleOdds)
    val escapeOddsTier = ActionOddsTier.fromSuccessPercent(escapeOdds)

    val standingStatus = when {
        record.cellblockStanding >= 75 -> stringResource(R.string.label_standing_status_respected)
        record.cellblockStanding >= 40 -> stringResource(R.string.label_standing_status_neutral)
        else -> stringResource(R.string.label_standing_status_targeted)
    }

    val standingTone = when {
        record.cellblockStanding >= 75 -> Tone.POSITIVE
        record.cellblockStanding >= 40 -> Tone.BRAND
        else -> Tone.DANGER
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.DANGER,
            hasLedge = true,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(dangerColors.container)
                            .border(BorderStroke(1.dp, dangerColors.border), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.PrisonBars,
                            contentDescription = null,
                            tint = dangerColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.prison_yard_dashboard_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.prison_facility_label, facilityName),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }

                StatBar(
                    label = stringResource(
                        R.string.prison_sentence_tracker,
                        record.yearsServed,
                        record.totalSentenceYears,
                        record.yearsRemaining
                    ),
                    value = sentenceProgressPct,
                    icon = AppIcons.PrisonBars
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.prison_cellblock_respect, record.cellblockStanding),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(label = standingStatus, tone = standingTone)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = when {
                                record.totalSentenceYears >= 15 -> "Max Security"
                                record.totalSentenceYears >= 5 -> "Med Security"
                                else -> "Min Security"
                            },
                            tone = when {
                                record.totalSentenceYears >= 15 -> Tone.DANGER
                                record.totalSentenceYears >= 5 -> Tone.WARNING
                                else -> Tone.BRAND
                            }
                        )
                        StatusPill(
                            label = stringResource(R.string.prison_crew_affiliation, gangLabel),
                            tone = if (record.prisonGang != PrisonGang.NONE) Tone.WARM else Tone.NEUTRAL
                        )
                        StatusPill(
                            label = stringResource(R.string.prison_inmate_rivalry, record.inmateRivalryHeat),
                            tone = if (record.inmateRivalryHeat >= 50) Tone.DANGER else Tone.NEUTRAL
                        )
                    }
                }

                if (record.inmateRivalryHeat >= 50) {
                    InlineBanner(
                        message = stringResource(R.string.label_rivalry_heat_alert),
                        severity = BannerSeverity.ERROR
                    )
                }
            }
        }

        SectionHeader(
            title = stringResource(R.string.act_cat_prison_title),
            icon = AppIcons.PrisonBars,
            tone = Tone.BRAND
        )

        val dailyWorkPay = EconomyScaler.scaleAmount(500, character.countryCode)
        PrisonRoutineRow(
            title = stringResource(R.string.btn_prison_labor_action),
            subtitle = "+${formatMoney(dailyWorkPay, character.countryCode)} · +Respect",
            icon = AppIcons.Money,
            enabled = !record.prisonJobDoneThisYear,
            usedThisYear = record.prisonJobDoneThisYear,
            onClick = { onPerformActivity(PrisonActivity.WORK_DETAIL) }
        )

        PrisonRoutineRow(
            title = stringResource(R.string.btn_prison_law_library),
            subtitle = "+Smarts · +Parole",
            icon = AppIcons.Smarts,
            enabled = true,
            onClick = { onPerformActivity(PrisonActivity.LIBRARY) }
        )

        PrisonRoutineRow(
            title = stringResource(R.string.btn_yard_iron_workout),
            subtitle = "+Health · +Respect",
            icon = AppIcons.Health,
            enabled = true,
            onClick = { onPerformActivity(PrisonActivity.EXERCISE) }
        )

        PrisonRoutineRow(
            title = stringResource(R.string.btn_quiet_good_behavior),
            subtitle = "+2 Parole Credit",
            icon = AppIcons.Condition,
            enabled = true,
            onClick = { onPerformActivity(PrisonActivity.GOOD_BEHAVIOR) }
        )

        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.WARM,
            hasLedge = true,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.prison_gang_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = if (record.prisonGang == PrisonGang.NONE) {
                                stringResource(R.string.prison_gang_desc)
                            } else {
                                stringResource(R.string.prison_crew_affiliation, gangLabel)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                    RiskChip(riskLevel = ActivityRiskLevel.HIGH)
                }

                LedgeButton(
                    text = stringResource(R.string.btn_align_yard_crew),
                    onClick = { onPerformActivity(PrisonActivity.PRISON_YARD_GANG) },
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (isParoleEligible) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.POSITIVE,
                hasLedge = true,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                AppIcons.CourtGavel,
                                contentDescription = null,
                                tint = tokens.positive.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.prison_parole_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                        }
                        StatusPill(
                            label = stringResource(paroleOddsTier.labelRes),
                            tone = paroleOddsTier.tone
                        )
                    }
                    Text(
                        text = stringResource(R.string.parole_status_eligible),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    LedgeButton(
                        text = stringResource(R.string.btn_petition_parole_board),
                        onClick = { onPerformActivity(PrisonActivity.PAROLE_HEARING_APPEAL) },
                        variant = LedgeButtonVariant.PRIMARY,
                        tone = Tone.POSITIVE,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            val minRequired = (record.totalSentenceYears * 0.33f).toInt().coerceAtLeast(1)
            val remainingYears = (minRequired - record.yearsServed).coerceAtLeast(0)
            LockedState(
                title = stringResource(R.string.prison_parole_title),
                unlockRequirement = stringResource(R.string.parole_status_ineligible, remainingYears),
                progress = record.yearsServed.toFloat() / minRequired.toFloat(),
                tone = Tone.WARNING
            )
        }

        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.DANGER,
            hasLedge = true,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            AppIcons.PrisonEscape,
                            contentDescription = null,
                            tint = tokens.danger.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.prison_escape_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.danger.accent
                        )
                    }
                    StatusPill(
                        label = stringResource(escapeOddsTier.labelRes),
                        tone = escapeOddsTier.tone
                    )
                }

                Text(
                    text = stringResource(R.string.desc_breakout_danger),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )

                LedgeButton(
                    text = stringResource(R.string.btn_escape_breakout),
                    onClick = { onPerformActivity(PrisonActivity.PRISON_ESCAPE_ATTEMPT) },
                    leadingIcon = AppIcons.PrisonEscape,
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PrisonRoutineRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    usedThisYear: Boolean = false,
    onClick: () -> Unit
) {
    ActionCard(
        icon = icon,
        title = title,
        description = subtitle,
        outcomePromise = subtitle,
        usedThisYear = usedThisYear,
        enabled = enabled,
        accent = ActionCardAccent.CARE,
        onClick = onClick
    )
}
