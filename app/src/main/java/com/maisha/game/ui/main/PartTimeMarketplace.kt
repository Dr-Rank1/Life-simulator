package com.maisha.game.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PartTimeDemand
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.domain.CareerEngine
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

@Composable
fun PartTimeEnergyHeader(
    character: Character,
    showStudentHints: Boolean,
    canRest: Boolean,
    onRestStudentEnergy: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.WARM,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(
                title = stringResource(R.string.section_part_time_marketplace),
                subtitle = stringResource(R.string.jobs_hustles_energy, character.career.energyLevel),
                icon = AppIcons.Career,
                tone = Tone.WARM
            )

            StatBar(
                label = stringResource(R.string.life_stat_short_energy),
                value = character.career.energyLevel,
                icon = AppIcons.NavActions
            )

            if (showStudentHints) {
                Text(
                    text = stringResource(R.string.jobs_hustles_balance_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
                Text(
                    text = stringResource(R.string.jobs_hustles_year_end_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
            }

            if (canRest) {
                LedgeButton(
                    text = stringResource(R.string.btn_rest_energy),
                    onClick = onRestStudentEnergy,
                    variant = LedgeButtonVariant.SECONDARY,
                    tone = Tone.POSITIVE,
                    size = LedgeButtonSize.SMALL,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ActivePartTimeManagementCard(
    character: Character,
    careerEngine: CareerEngine,
    onQuitPartTimeJob: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val active = character.career.activePartTimeJob ?: return
    val hours = character.career.partTimeHoursWorked
        .takeIf { it > 0 }
        ?: careerEngine.partTimeHoursEstimate(active)
    val earnings = character.career.partTimeEarningsCollected

    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
                label = stringResource(R.string.section_active_hustle),
                tone = Tone.POSITIVE
            )
            Text(
                text = partTimeMarketplaceTitle(active),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Text(
                text = stringResource(
                    R.string.active_hustle_earnings,
                    formatMoney(earnings, character.countryCode)
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.positive.accent
            )
            Text(
                text = stringResource(R.string.active_hustle_hours, hours),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
            Text(
                text = stringResource(
                    R.string.active_hustle_energy_left,
                    character.career.energyLevel
                ),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkTertiary
            )
            Spacer(modifier = Modifier.height(4.dp))
            LedgeButton(
                text = stringResource(R.string.btn_quit_part_time_prominent),
                onClick = onQuitPartTimeJob,
                variant = LedgeButtonVariant.DANGER,
                size = LedgeButtonSize.SMALL,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartTimeJobMarketCard(
    character: Character,
    careerEngine: CareerEngine,
    job: PartTimeJob,
    onApply: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val available = careerEngine.isPartTimeListingAvailable(character, job)
    val (minPay, maxPay) = careerEngine.partTimePayoutRange(job, character.countryCode)
    val energyCost = careerEngine.partTimeEnergyCost(job)
    val hours = careerEngine.partTimeHoursEstimate(job)
    val requirement = careerEngine.partTimeRequirementHint(character, job)
    val usedThisYear = character.career.partTimeWorkedThisYear

    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = if (available) LedgeCardVariant.RAISED else LedgeCardVariant.FLAT,
        tone = if (available) Tone.NEUTRAL else Tone.MUTED,
        hasLedge = available,
        contentPadding = PaddingValues(14.dp),
        onClick = { if (available) onApply() },
        enabled = available
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = partTimeMarketplaceTitle(job),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (available) tokens.inkPrimary else tokens.inkTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(
                    R.string.part_time_wage_range,
                    formatMoney(minPay, character.countryCode),
                    formatMoney(maxPay, character.countryCode)
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.warm.accent
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.part_time_energy_badge, energyCost),
                    tone = Tone.WARNING
                )
                StatusPill(
                    label = stringResource(R.string.part_time_hours_badge, hours),
                    tone = Tone.INFO
                )
                StatusPill(
                    label = partTimeDemandMarketplaceLabel(job.demand),
                    tone = Tone.BRAND
                )
                if (usedThisYear) {
                    StatusPill(
                        label = stringResource(R.string.action_used_this_year),
                        tone = Tone.MUTED
                    )
                }
            }

            Text(
                text = if (available) {
                    stringResource(R.string.part_time_req_ok, requirement)
                } else if (usedThisYear) {
                    stringResource(R.string.msg_part_time_already)
                } else {
                    stringResource(R.string.part_time_req_locked, requirement)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (available) tokens.brand.accent else tokens.danger.accent
            )

            LedgeButton(
                text = stringResource(R.string.btn_apply_part_time),
                onClick = onApply,
                enabled = available,
                variant = LedgeButtonVariant.PRIMARY,
                tone = Tone.POSITIVE,
                size = LedgeButtonSize.SMALL,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun partTimeMarketplaceTitle(job: PartTimeJob): String = when (job) {
    PartTimeJob.RETAIL -> stringResource(R.string.part_time_retail)
    PartTimeJob.FAST_FOOD -> stringResource(R.string.part_time_fast_food)
    PartTimeJob.BARISTA -> stringResource(R.string.part_time_barista)
    PartTimeJob.BABYSITTING -> stringResource(R.string.part_time_babysitting)
    PartTimeJob.TUTORING -> stringResource(R.string.part_time_tutoring)
    PartTimeJob.FREELANCE_CODER -> stringResource(R.string.part_time_freelance_coder)
}

@Composable
private fun partTimeDemandMarketplaceLabel(demand: PartTimeDemand): String = when (demand) {
    PartTimeDemand.HIGH -> stringResource(R.string.part_time_demand_high)
    PartTimeDemand.MEDIUM -> stringResource(R.string.part_time_demand_medium)
    PartTimeDemand.LOW -> stringResource(R.string.part_time_demand_low)
}
