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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import com.maisha.game.ui.theme.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.PromotionOddsProjection
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Corporate / Active Career Hero Card displaying:
 * - Role medallion, job title, company name & tenure badge
 * - Current salary in tabular Fredoka numerals + effort trajectory chip
 * - [CareerSixRankRoad] across Entry -> Mid -> Senior -> Lead -> Director -> Executive
 * - [SalarySparkline] trajectory across progression rungs
 * - Next-rank requirements checklist chips & live Promotion Odds meter
 * - Performance & Workplace Stress linear [StatBar]s with semantic thresholds
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerHeroCard(
    character: Character,
    job: Job,
    promoReady: Boolean,
    modifier: Modifier = Modifier,
    projection: PromotionOddsProjection? = null
) {
    val tokens = MaishaKitTheme.tokens
    val resolvedProjection = projection ?: remember(
        character.career,
        character.education.stage,
        character.stats.smarts
    ) {
        CareerEngine(HealthEngine(), RelocationEngine()).projectPromotionOdds(character)
    }

    val companyName = character.career.companyName ?: stringResource(R.string.career_company_unknown)
    val performance = character.career.performance.toInt().coerceIn(0, 100)
    val stress = character.career.stress.toInt().coerceIn(0, 100)
    val maxLevel = JobLadder.maxLevel(job.id).coerceAtLeast(1)

    val (roleIcon, roleTone) = resolveRoleBadge(job)
    val heroTone = if (promoReady) Tone.WARM else roleTone
    val heroColors = tokens.resolve(heroTone)

    val effortPill = when {
        promoReady -> stringResource(R.string.career_projected_raise_promo) to Tone.WARM
        character.career.plannedWorkEffort == WorkEffort.GRIND ->
            stringResource(R.string.career_projected_raise_grind) to Tone.WARNING
        character.career.plannedWorkEffort == WorkEffort.COAST ->
            stringResource(R.string.career_projected_raise_coast) to Tone.MUTED
        else -> stringResource(R.string.career_projected_raise_normal) to Tone.BRAND
    }

    val perfLabel = when {
        performance >= 85 -> stringResource(R.string.performance_state_stellar)
        performance >= 65 -> stringResource(R.string.performance_state_strong)
        performance >= 40 -> stringResource(R.string.performance_state_satisfactory)
        else -> stringResource(R.string.performance_state_at_risk)
    }
    val stressLabel = when {
        stress >= 80 -> stringResource(R.string.burnout_warning_critical)
        stress >= 55 -> stringResource(R.string.burnout_warning_elevated)
        else -> stringResource(R.string.burnout_warning_calm)
    }

    val activeTierIndex = if (maxLevel <= 1) {
        0
    } else if (job.level >= maxLevel && maxLevel >= 5) {
        5
    } else {
        (((job.level - 1) * 5) / (maxLevel - 1)).coerceIn(0, 5)
    }

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = heroTone,
        hasLedge = true,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: role badge + job title/company + tenure
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(heroColors.container)
                            .border(BorderStroke(1.dp, heroColors.border), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = roleIcon,
                            contentDescription = null,
                            tint = heroColors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = companyName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                StatusPill(
                    label = stringResource(
                        R.string.format_tenure_years,
                        character.career.yearsAtCurrentJob.coerceAtLeast(1)
                    ),
                    tone = Tone.NEUTRAL
                )
            }

            // Annual Salary + Effort Trajectory Pill
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.dating_salary_fmt,
                        formatMoney(job.baseSalary, character.countryCode)
                    ),
                    style = TabularFigures.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.positive.accent
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                StatusPill(
                    label = effortPill.first,
                    tone = effortPill.second,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            // 6-Rank Corporate Road
            CareerSixRankRoad(
                activeTierIndex = activeTierIndex,
                currentLevel = job.level,
                maxLevel = maxLevel
            )

            // Salary Sparkline across career levels / years
            SalarySparkline(
                job = job,
                career = character.career,
                countryCode = character.countryCode
            )

            // Next-Rank Requirements Checklist Chips + Promotion Odds Meter
            if (!resolvedProjection.isAtTopRank) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceSunken.copy(alpha = 0.65f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.career_next_rank_header),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val perfReqTone = if (resolvedProjection.performanceMet) Tone.POSITIVE else Tone.NEUTRAL
                        StatusPill(
                            label = stringResource(
                                R.string.career_req_perf_fmt,
                                resolvedProjection.currentPerformance,
                                resolvedProjection.effectivePerformanceThreshold
                            ),
                            tone = perfReqTone,
                            leadingIcon = if (resolvedProjection.performanceMet) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            }
                        )
                        StatusPill(
                            label = stringResource(R.string.career_req_boss),
                            tone = if (resolvedProjection.bossStandingMet) Tone.POSITIVE else Tone.DANGER,
                            leadingIcon = if (resolvedProjection.bossStandingMet) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            }
                        )
                        StatusPill(
                            label = stringResource(R.string.career_req_tenure),
                            tone = if (resolvedProjection.tenureMet) Tone.POSITIVE else Tone.MUTED,
                            leadingIcon = if (resolvedProjection.tenureMet) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            }
                        )
                        if (resolvedProjection.hasMentorAdvocate) {
                            StatusPill(
                                label = stringResource(R.string.career_req_mentor_boost),
                                tone = Tone.INFO,
                                leadingIcon = AppIcons.Advice
                            )
                        }
                    }

                    val promoOddsTone = when {
                        resolvedProjection.oddsPercent >= 75 -> Tone.POSITIVE
                        resolvedProjection.oddsPercent >= 40 -> Tone.WARM
                        else -> Tone.BRAND
                    }
                    StatBar(
                        label = stringResource(R.string.career_promo_odds_label),
                        value = resolvedProjection.oddsPercent,
                        icon = AppIcons.Career,
                        tone = promoOddsTone
                    )
                }
            } else {
                StatusPill(
                    label = stringResource(R.string.career_req_top_rank),
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.HeirCrown
                )
            }

            // Performance & Workplace Stress Meters
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBar(
                    label = "${stringResource(R.string.stat_performance)} · $perfLabel",
                    value = performance,
                    icon = AppIcons.Performance,
                    tone = when {
                        performance >= 75 -> Tone.POSITIVE
                        performance >= 45 -> Tone.BRAND
                        else -> Tone.DANGER
                    }
                )
                StatBar(
                    label = "${stringResource(R.string.stat_workplace_stress)} · $stressLabel",
                    value = stress,
                    icon = AppIcons.Condition,
                    invertPolarity = true
                )
            }
        }
    }
}

private fun resolveRoleBadge(job: Job): Pair<ImageVector, Tone> = when {
    job.isMilitary -> AppIcons.MilitaryShield to Tone.POSITIVE
    job.id.contains("doctor", ignoreCase = true) ||
        job.id.contains("nurse", ignoreCase = true) ||
        job.id.contains("surgeon", ignoreCase = true) -> AppIcons.HealthHospital to Tone.INFO
    job.id.contains("dev", ignoreCase = true) ||
        job.id.contains("engineer", ignoreCase = true) ||
        job.id.contains("tech", ignoreCase = true) -> AppIcons.Performance to Tone.BRAND
    job.id.contains("law", ignoreCase = true) ||
        job.id.contains("judge", ignoreCase = true) -> AppIcons.CourtGavel to Tone.WARM
    else -> AppIcons.Career to Tone.BRAND
}
