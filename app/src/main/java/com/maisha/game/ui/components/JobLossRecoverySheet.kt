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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ComebackActionType
import com.maisha.game.data.model.GapExplanationReason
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
import com.maisha.game.util.formatMoney

/**
 * Prompt 56 Job Loss, Runway Meter & Comeback Board sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobLossRecoverySheet(
    character: Character,
    onSelectGapExplanation: (GapExplanationReason) -> Unit,
    onComebackAction: (ComebackActionType) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val unemp = character.career.unemploymentState
    val profile = CountryCatalog.workProfileFor(character.countryCode)
    val runwayMonths = unemp.savingsRunwayMonths.coerceIn(0, 60)
    val runwayTone = when {
        runwayMonths >= 12 -> Tone.POSITIVE
        runwayMonths >= 5 -> Tone.WARM
        else -> Tone.DANGER
    }

    SheetScaffold(
        title = stringResource(R.string.jobloss_sheet_title),
        subtitle = unemp.lastRoleTitle?.let {
            stringResource(R.string.jobloss_subtitle_fmt, it, character.career.unemploymentGapYears)
        } ?: stringResource(R.string.jobloss_subtitle_default),
        leadingIcon = AppIcons.Career,
        tone = runwayTone,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // 1. Cash Runway & Benefits Summary Card
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = runwayTone,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.jobloss_runway_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.jobloss_runway_months_fmt, runwayMonths),
                        style = TabularFigures,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.resolve(runwayTone).accent
                    )
                }
                LinearProgressIndicator(
                    progress = { (runwayMonths / 24f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = tokens.resolve(runwayTone).accent,
                    trackColor = tokens.surfaceSunken
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (unemp.annualUnemploymentBenefitScaled > 0 && unemp.benefitsYearsRemaining > 0) {
                        StatusPill(
                            label = stringResource(
                                R.string.jobloss_ui_active_fmt,
                                formatMoney(unemp.annualUnemploymentBenefitScaled, character.countryCode),
                                unemp.benefitsYearsRemaining
                            ),
                            tone = Tone.POSITIVE
                        )
                    } else {
                        StatusPill(
                            label = stringResource(R.string.jobloss_ui_none_fmt, profile.noticeWeeks),
                            tone = Tone.WARNING
                        )
                    }
                    StatusPill(
                        label = stringResource(R.string.jobloss_stigma_fmt, unemp.stigmaLevel),
                        tone = if (unemp.stigmaLevel > 15) Tone.DANGER else Tone.INFO
                    )
                }
            }
        }

        if (unemp.severancePaidScaled > 0) {
            InlineBanner(
                message = stringResource(
                    R.string.jobloss_severance_banner_fmt,
                    formatMoney(unemp.severancePaidScaled, character.countryCode)
                ),
                severity = BannerSeverity.INFO
            )
        }

        // 2. Interview Gap Explanation Chips
        Text(
            text = stringResource(R.string.jobloss_gap_explain_title),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GapExplanationReason.entries.forEach { reason ->
                FilterChip(
                    selected = unemp.gapExplanationReason == reason,
                    onClick = { onSelectGapExplanation(reason) },
                    label = { Text(reason.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        // 3. Comeback Board ActionCards
        Text(
            text = stringResource(R.string.jobloss_comeback_board_title),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkSecondary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionCard(
                icon = AppIcons.Performance,
                title = stringResource(R.string.comeback_btn_retrain),
                description = stringResource(R.string.comeback_desc_retrain),
                enabled = !unemp.retrainedThisGap,
                trailingBadge = "RESKILL",
                accent = ActionCardAccent.GOLD,
                onClick = { onComebackAction(ComebackActionType.RETRAIN_SUBSIDIZED) }
            )
            ActionCard(
                icon = AppIcons.Wealth,
                title = stringResource(R.string.comeback_btn_bridge_gig),
                description = stringResource(R.string.comeback_desc_bridge_gig),
                trailingBadge = "CASH",
                onClick = { onComebackAction(ComebackActionType.BRIDGE_GIG) }
            )
            ActionCard(
                icon = AppIcons.Career,
                title = stringResource(R.string.comeback_btn_returnship),
                description = stringResource(R.string.comeback_desc_returnship),
                enabled = character.career.currentJob == null,
                trailingBadge = "RE-ENTRY",
                onClick = { onComebackAction(ComebackActionType.RETURNSHIP) }
            )
            ActionCard(
                icon = AppIcons.Relationship,
                title = stringResource(R.string.comeback_btn_boomerang),
                description = stringResource(R.string.comeback_desc_boomerang),
                enabled = character.career.currentJob == null && character.career.boomerangEmployerIds.isNotEmpty(),
                trailingBadge = "ALUMNI",
                onClick = { onComebackAction(ComebackActionType.BOOMERANG_OFFER) }
            )
            ActionCard(
                icon = AppIcons.Career,
                title = stringResource(R.string.comeback_btn_pivot),
                description = stringResource(R.string.comeback_desc_pivot),
                enabled = character.career.currentJob == null,
                trailingBadge = "50% XP",
                onClick = { onComebackAction(ComebackActionType.PIVOT_NEW_PATH) }
            )
            ActionCard(
                icon = AppIcons.Wealth,
                title = stringResource(R.string.comeback_btn_startup),
                description = stringResource(R.string.comeback_desc_startup),
                trailingBadge = "FOUNDER",
                onClick = { onComebackAction(ComebackActionType.LAUNCH_BUSINESS_FROM_SEVERANCE) }
            )
            if (unemp.isActive) {
                ActionCard(
                    icon = AppIcons.CourtGavel,
                    title = stringResource(R.string.comeback_btn_wrongful_claim),
                    description = stringResource(R.string.comeback_desc_wrongful_claim),
                    enabled = !unemp.wrongfulDismissalClaimFiled,
                    trailingBadge = "LEGAL",
                    accent = ActionCardAccent.RISK,
                    onClick = { onComebackAction(ComebackActionType.FILE_WRONGFUL_DISMISSAL) }
                )
                ActionCard(
                    icon = AppIcons.UnderworldHeat,
                    title = stringResource(R.string.comeback_btn_whistleblower),
                    description = stringResource(R.string.comeback_desc_whistleblower),
                    enabled = !unemp.whistleblowerClaimFiled,
                    trailingBadge = "ETHICS",
                    accent = ActionCardAccent.RISK,
                    onClick = { onComebackAction(ComebackActionType.FILE_WHISTLEBLOWER_CLAIM) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
