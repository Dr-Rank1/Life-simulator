package com.maisha.game.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.LeaveActionType
import com.maisha.game.data.model.WeeklyTimeBreakdown
import com.maisha.game.domain.career.WorkLifeEngine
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
 * Prompt 55 Work-Life, Commute & Job Satisfaction Dashboard:
 * - Week-in-Life Donut chart (Work, Commute, Family & Personal, Sleep & Rest)
 * - Job Satisfaction meter separate from performance, naming its 3 largest drivers
 * - Explicit cross-system health / relationship / sleep effect cards
 * - Paid Annual, Parental, Sick Leave & Unpaid Sabbatical controls
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkLifeBalanceSheet(
    character: Character,
    onLeaveAction: (LeaveActionType) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val (satisfaction, wl) = remember(character) {
        WorkLifeEngine.evaluateWorkLifeSnapshot(character)
    }
    val satTone = when {
        satisfaction >= 70 -> Tone.POSITIVE
        satisfaction >= 42 -> Tone.BRAND
        else -> Tone.DANGER
    }

    SheetScaffold(
        title = stringResource(R.string.worklife_sheet_title),
        subtitle = stringResource(
            R.string.worklife_sheet_subtitle_fmt,
            wl.weeklyHoursWorked,
            wl.commuteHoursPerWeek,
            CountryCatalog.flavorFor(character.countryCode).commonTransportMode
        ),
        leadingIcon = AppIcons.Health,
        tone = satTone,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // 1. Job Satisfaction Meter + 3 Biggest Drivers
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = satTone,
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
                        text = stringResource(R.string.worklife_satisfaction_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    StatusPill(
                        label = "$satisfaction% · ${stringResource(R.string.worklife_quit_risk_fmt, wl.quitRiskPct)}",
                        tone = satTone
                    )
                }
                LinearProgressIndicator(
                    progress = { (satisfaction / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = tokens.resolve(satTone).accent,
                    trackColor = tokens.surfaceSunken
                )

                Text(
                    text = stringResource(R.string.worklife_top_drivers_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                wl.topSatisfactionDrivers.forEach { driver ->
                    Text(
                        text = "• ${driver.label}: ${driver.explanation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkPrimary
                    )
                }
            }
        }

        // 2. Week-in-Life Donut
        LedgeCard(
            variant = LedgeCardVariant.RAISED,
            tone = Tone.NEUTRAL,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.worklife_donut_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    WeekDonutCanvas(
                        breakdown = wl.weeklyBreakdown,
                        modifier = Modifier.size(104.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DonutLegendLine(stringResource(R.string.worklife_legend_work_fmt, wl.weeklyBreakdown.workHours), tokens.brand.accent)
                        DonutLegendLine(stringResource(R.string.worklife_legend_commute_fmt, wl.weeklyBreakdown.commuteHours), tokens.warning.accent)
                        DonutLegendLine(stringResource(R.string.worklife_legend_family_fmt, wl.weeklyBreakdown.familyPersonalHours), tokens.positive.accent)
                        DonutLegendLine(stringResource(R.string.worklife_legend_sleep_fmt, wl.weeklyBreakdown.sleepRestHours), tokens.info.accent)
                    }
                }
                if (wl.annualCommuteCostScaled > 0) {
                    Text(
                        text = stringResource(
                            R.string.worklife_commute_cost_fmt,
                            formatMoney(wl.annualCommuteCostScaled, character.countryCode)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        // 3. Explicit Cross-System Effects
        if (wl.activeCrossEffects.isNotEmpty()) {
            Text(
                text = stringResource(R.string.worklife_cross_effects_title),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                wl.activeCrossEffects.forEach { eff ->
                    InlineBanner(
                        title = "${eff.domain} (${eff.deltaSummary})",
                        message = eff.explanation,
                        severity = if ("-2" in eff.deltaSummary) BannerSeverity.WARNING else BannerSeverity.INFO
                    )
                }
            }
        }

        // 4. Leave & Sabbatical Controls
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                label = stringResource(R.string.worklife_leave_pool_fmt, wl.leaveDaysRemaining),
                tone = Tone.POSITIVE
            )
            StatusPill(
                label = stringResource(R.string.worklife_sabbaticals_fmt, wl.sabbaticalsTaken),
                tone = Tone.INFO
            )
        }

        val canLeave = !wl.leaveTakenThisYear
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionCard(
                icon = AppIcons.Health,
                title = stringResource(R.string.worklife_btn_annual_leave),
                description = stringResource(R.string.worklife_desc_annual_leave),
                enabled = canLeave && wl.leaveDaysRemaining >= 5,
                trailingBadge = "10d",
                accent = if (canLeave) ActionCardAccent.CARE else ActionCardAccent.DEFAULT,
                onClick = { onLeaveAction(LeaveActionType.ANNUAL_LEAVE) }
            )
            ActionCard(
                icon = AppIcons.Family,
                title = stringResource(R.string.worklife_btn_parental_leave),
                description = stringResource(R.string.worklife_desc_parental_leave),
                enabled = canLeave,
                trailingBadge = "FAMILY",
                onClick = { onLeaveAction(LeaveActionType.PARENTAL_LEAVE) }
            )
            ActionCard(
                icon = AppIcons.Performance,
                title = stringResource(R.string.worklife_btn_sick_leave),
                description = stringResource(R.string.worklife_desc_sick_leave),
                enabled = canLeave,
                trailingBadge = "HEALTH",
                onClick = { onLeaveAction(LeaveActionType.SICK_LEAVE) }
            )
            ActionCard(
                icon = AppIcons.Career,
                title = stringResource(R.string.worklife_btn_sabbatical),
                description = stringResource(R.string.worklife_desc_sabbatical),
                enabled = character.career.yearsAtCurrentJob >= 2,
                trailingBadge = "RESET",
                onClick = { onLeaveAction(LeaveActionType.UNPAID_SABBATICAL) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun WeekDonutCanvas(
    breakdown: WeeklyTimeBreakdown,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val cWork = tokens.brand.accent
    val cCommute = tokens.warning.accent
    val cFamily = tokens.positive.accent
    val cSleep = tokens.info.accent
    val total = breakdown.totalHours.coerceAtLeast(1).toFloat()

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
            val segments = listOf(
                breakdown.workHours to cWork,
                breakdown.commuteHours to cCommute,
                breakdown.familyPersonalHours to cFamily,
                breakdown.sleepRestHours to cSleep
            )
            var startAngle = -90f
            segments.forEach { (hours, color) ->
                if (hours > 0) {
                    val sweep = (hours / total) * 360f
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
        }
        Text(
            text = "168h",
            style = TabularFigures,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
    }
}

@Composable
private fun DonutLegendLine(
    label: String,
    color: androidx.compose.ui.graphics.Color
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(10.dp)) {
            drawCircle(color = color)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.inkPrimary
        )
    }
}
