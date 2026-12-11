package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.domain.PromotionAdvisorAction
import com.maisha.game.domain.PromotionAdvisorChip
import com.maisha.game.domain.PromotionOddsProjection
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * University progress dashboard metrics:
 * - Circular degree progress ring (`progressPercent`)
 * - GPA trend badge + target honors standing
 * - Loan / scholarship status chip
 * - Compact year-by-year degree stepping path
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversityProgressOverview(
    character: Character,
    progressPercent: Int,
    programYears: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val education = character.education
    val gpa = education.gpa.coerceIn(0f, 4.0f)
    val clampedProgress = progressPercent.coerceIn(0, 100)
    val clampedYears = programYears.coerceAtLeast(1)

    val (trendLabelRes, trendTone) = when {
        gpa >= 3.20f -> R.string.uni_gpa_trend_rising to Tone.POSITIVE
        gpa >= 2.30f -> R.string.uni_gpa_trend_steady to Tone.BRAND
        else -> R.string.uni_gpa_trend_dipping to Tone.DANGER
    }
    val targetHonorsRes = when {
        gpa >= 3.85f -> R.string.dossier_honors_summa
        gpa >= 3.50f -> R.string.dossier_honors_magna
        gpa >= 3.00f -> R.string.dossier_honors_cum_laude
        else -> R.string.dossier_honors_good
    }
    val (loanLabel, loanTone) = when {
        education.studentLoanBalance > 0 && education.stage == SchoolStage.UNIVERSITY -> {
            stringResource(R.string.uni_loan_status_deferred) to Tone.WARM
        }
        education.studentLoanBalance > 0 -> {
            stringResource(
                R.string.uni_loan_status_active_fmt,
                formatMoney(education.studentLoanBalance, character.countryCode)
            ) to Tone.DANGER
        }
        education.scholarshipActive -> {
            stringResource(R.string.uni_loan_status_scholarship) to Tone.POSITIVE
        }
        else -> {
            stringResource(R.string.uni_loan_status_debt_free) to Tone.POSITIVE
        }
    }

    val cdProgress = stringResource(
        R.string.uni_progress_cd_fmt,
        clampedProgress,
        education.currentGrade.coerceIn(1, clampedYears),
        clampedYears
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.surfaceSunken.copy(alpha = 0.72f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val currentYear = education.currentGrade.coerceIn(1, clampedYears)
            CircularRingGauge(
                progress = clampedProgress / 100f,
                centerValue = stringResource(R.string.uni_progress_pct_fmt, clampedProgress),
                centerLabel = stringResource(R.string.school_path_year_fmt, currentYear, clampedYears),
                accentColor = tokens.brand.accent,
                contentDescription = cdProgress,
                size = 88.dp,
                strokeWidth = 7.5.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.uni_progress_ring_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.brand.accent
                )
                Text(
                    text = stringResource(R.string.academic_dossier_gpa, gpa),
                    style = TabularFigures.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = stringResource(trendLabelRes),
                        tone = trendTone,
                        leadingIcon = AppIcons.MarketsChart
                    )
                    StatusPill(
                        label = loanLabel,
                        tone = loanTone,
                        leadingIcon = AppIcons.Money
                    )
                }
                Text(
                    text = stringResource(
                        R.string.uni_target_honors_fmt,
                        stringResource(targetHonorsRes)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        SchoolStagePath(
            stage = SchoolStage.UNIVERSITY,
            currentGrade = education.currentGrade.coerceAtLeast(1),
            countryCode = character.countryCode,
            kcpePassed = null,
            kcseGrade = null,
            universityYears = clampedYears
        )
    }
}

/**
 * Visual rank progress track (`Member -> Officer -> Captain`), Letter Jacket badge card,
 * and Next Rival Match card for [SchoolClubSectionCard].
 */
@Composable
fun ClubProgressAndRivalPanel(
    rank: ClubRank,
    skill: Int,
    hasLetterJacket: Boolean,
    rivalryDoneThisYear: Boolean,
    rivalMatchTitle: String,
    onChallengeRival: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val activeStep = when (rank) {
        ClubRank.MEMBER -> 0
        ClubRank.OFFICER -> 1
        ClubRank.CAPTAIN -> 2
    }
    val nextMilestoneLabel = when (rank) {
        ClubRank.MEMBER -> stringResource(R.string.club_track_next_officer_fmt, skill.coerceIn(0, 100))
        ClubRank.OFFICER -> stringResource(R.string.club_track_next_captain_fmt, skill.coerceIn(0, 100))
        ClubRank.CAPTAIN -> stringResource(R.string.club_track_max_rank)
    }

    val brandColor = tokens.brand.accent
    val positiveColor = tokens.positive.accent
    val trackColor = tokens.surfaceSunken
    val nodeSurface = tokens.surfaceElevated
    val hairlineColor = tokens.hairline

    val labels = listOf(
        stringResource(R.string.club_insignia_member),
        stringResource(R.string.club_insignia_officer),
        stringResource(R.string.club_insignia_captain)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 3-step Rank Progress Track
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surfaceSunken.copy(alpha = 0.72f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.club_track_header),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                StatusPill(
                    label = nextMilestoneLabel,
                    tone = if (rank == ClubRank.CAPTAIN) Tone.WARM else Tone.BRAND
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .drawWithCache {
                        val pad = 16.dp.toPx()
                        onDrawBehind {
                            val cy = size.height / 2f
                            val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                            val stepW = usable / 2f
                            drawLine(
                                color = trackColor,
                                start = Offset(pad, cy),
                                end = Offset(size.width - pad, cy),
                                strokeWidth = 5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            val fillX = when (rank) {
                                ClubRank.MEMBER -> pad + usable * ((skill.coerceIn(0, 40) / 40f) * 0.5f)
                                ClubRank.OFFICER -> pad + usable * (0.5f + ((skill.coerceIn(40, 70) - 40) / 30f) * 0.5f)
                                ClubRank.CAPTAIN -> size.width - pad
                            }
                            if (fillX > pad) {
                                drawLine(
                                    color = positiveColor,
                                    start = Offset(pad, cy),
                                    end = Offset(fillX, cy),
                                    strokeWidth = 5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            for (i in 0..2) {
                                val x = pad + stepW * i
                                when {
                                    i == activeStep -> {
                                        drawCircle(
                                            color = brandColor.copy(alpha = 0.24f),
                                            radius = 11.dp.toPx(),
                                            center = Offset(x, cy)
                                        )
                                        drawCircle(
                                            color = brandColor,
                                            radius = 6.5.dp.toPx(),
                                            center = Offset(x, cy)
                                        )
                                        drawCircle(
                                            color = nodeSurface,
                                            radius = 2.5.dp.toPx(),
                                            center = Offset(x, cy)
                                        )
                                    }
                                    i < activeStep -> {
                                        drawCircle(
                                            color = positiveColor,
                                            radius = 5.5.dp.toPx(),
                                            center = Offset(x, cy)
                                        )
                                    }
                                    else -> {
                                        drawCircle(
                                            color = nodeSurface,
                                            radius = 5.dp.toPx(),
                                            center = Offset(x, cy)
                                        )
                                        drawCircle(
                                            color = hairlineColor,
                                            radius = 5.dp.toPx(),
                                            center = Offset(x, cy),
                                            style = Stroke(width = 1.5.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                    }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEachIndexed { idx, label ->
                    val color = when {
                        idx == activeStep -> tokens.brand.accent
                        idx < activeStep -> tokens.positive.accent
                        else -> tokens.inkTertiary
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == activeStep) FontWeight.Bold else FontWeight.Medium,
                        color = color,
                        textAlign = when (idx) {
                            0 -> TextAlign.Start
                            2 -> TextAlign.End
                            else -> TextAlign.Center
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Letter Jacket badge & Next Rival Match cards side-by-side
        val canChallengeRival = !rivalryDoneThisYear && skill >= 25
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val jacketTone = if (hasLetterJacket) Tone.WARM else Tone.NEUTRAL
            val jacketColors = tokens.resolve(jacketTone)
            LedgeCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                variant = if (hasLetterJacket) LedgeCardVariant.TINTED else LedgeCardVariant.FLAT,
                tone = jacketTone,
                hasLedge = false,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.LicenseBadge,
                            contentDescription = null,
                            tint = jacketColors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.label_club_letter_jacket),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (hasLetterJacket) {
                            stringResource(R.string.club_letter_jacket_earned)
                        } else {
                            stringResource(R.string.club_letter_jacket_locked_fmt, skill.coerceIn(0, 55), 55)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasLetterJacket) jacketColors.onContainer else tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val rivalTone = when {
                canChallengeRival -> Tone.BRAND
                rivalryDoneThisYear -> Tone.POSITIVE
                else -> Tone.MUTED
            }
            val rivalColors = tokens.resolve(rivalTone)
            LedgeCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                variant = if (canChallengeRival) LedgeCardVariant.TINTED else LedgeCardVariant.FLAT,
                tone = rivalTone,
                hasLedge = canChallengeRival,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(10.dp),
                onClick = if (canChallengeRival) onChallengeRival else null,
                contentDescription = if (canChallengeRival) {
                    stringResource(R.string.club_rival_match_ready, rivalMatchTitle)
                } else {
                    rivalMatchTitle
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Achievements,
                            contentDescription = null,
                            tint = rivalColors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.club_rival_match_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = when {
                            canChallengeRival -> rivalMatchTitle
                            rivalryDoneThisYear -> stringResource(R.string.club_rival_match_done)
                            else -> stringResource(R.string.club_rival_match_locked)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canChallengeRival) rivalColors.accent else tokens.inkSecondary,
                        fontWeight = if (canChallengeRival) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Interactive "What should I do this year?" advisor chip row derived from
 * [PromotionOddsProjection.advisorOptions].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerAdvisorPanel(
    projection: PromotionOddsProjection,
    onAdvisorAction: (PromotionAdvisorAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    if (projection.isAtTopRank) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceSunken.copy(alpha = 0.72f))
            .border(BorderStroke(0.5.dp, tokens.hairline), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = AppIcons.Smarts,
                contentDescription = null,
                tint = tokens.brand.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.career_advisor_header),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
        }

        if (projection.advisorOptions.isEmpty()) {
            Text(
                text = stringResource(R.string.career_advisor_on_track),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                projection.advisorOptions.take(3).forEach { chip ->
                    AdvisorActionChip(
                        chip = chip,
                        onClick = { onAdvisorAction(chip.action) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvisorActionChip(
    chip: PromotionAdvisorChip,
    onClick: () -> Unit
) {
    val label = when (chip.action) {
        PromotionAdvisorAction.ASK_PROMOTION_NOW ->
            stringResource(R.string.career_advisor_ask_promo, chip.projectedOddsPercent)
        PromotionAdvisorAction.WORK_HARDER ->
            stringResource(R.string.career_advisor_work_hard_fmt, chip.deltaOddsPercent)
        PromotionAdvisorAction.KISS_UP_BOSS ->
            stringResource(R.string.career_advisor_kiss_up_fmt, chip.deltaOddsPercent)
        PromotionAdvisorAction.SET_EFFORT_GRIND ->
            stringResource(R.string.career_advisor_set_grind_fmt, chip.deltaOddsPercent)
        PromotionAdvisorAction.SEEK_MENTOR_ADVOCACY ->
            stringResource(R.string.career_advisor_seek_mentor_fmt, chip.deltaOddsPercent)
    }
    val (tone, icon) = when (chip.action) {
        PromotionAdvisorAction.ASK_PROMOTION_NOW -> Tone.POSITIVE to AppIcons.Career
        PromotionAdvisorAction.WORK_HARDER -> Tone.BRAND to AppIcons.Performance
        PromotionAdvisorAction.KISS_UP_BOSS -> Tone.WARM to AppIcons.Relationship
        PromotionAdvisorAction.SET_EFFORT_GRIND -> Tone.WARNING to AppIcons.Performance
        PromotionAdvisorAction.SEEK_MENTOR_ADVOCACY -> Tone.INFO to AppIcons.Advice
    }
    TagChip(
        label = label,
        tone = tone,
        leadingIcon = icon,
        enabled = chip.availableThisYear,
        onClick = onClick
    )
}

/**
 * Pension Dashboard rendered when a character is retired, replacing the plain card
 * while preserving the exact `Retired` title string expected by [StageGatingUiTest].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RetiredPensionDashboardCard(
    pensionAmount: Int,
    countryCode: String,
    age: Int,
    jobHistoryCount: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val warmColors = tokens.resolve(Tone.WARM)
    val monthlyEstimate = (pensionAmount / 12).coerceAtLeast(0)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.WARM,
        hasLedge = true,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(warmColors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Sunrise,
                        contentDescription = null,
                        tint = warmColors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_retired),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.retired_dashboard_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = stringResource(R.string.retired_years_enjoyed_fmt, age),
                    tone = Tone.WARM
                )
            }

            // Projected / Active Annual Pension Well
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surfaceElevated)
                    .border(BorderStroke(1.dp, tokens.hairline), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.retired_annual_pension_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (pensionAmount > 0) {
                            stringResource(
                                R.string.format_annual_pension,
                                formatMoney(pensionAmount, countryCode)
                            )
                        } else {
                            stringResource(R.string.retired_pension_empty)
                        },
                        style = TabularFigures.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.positive.accent
                        )
                    )
                }
                if (monthlyEstimate > 0) {
                    StatusPill(
                        label = stringResource(
                            R.string.retired_monthly_pension_fmt,
                            formatMoney(monthlyEstimate, countryCode)
                        ),
                        tone = Tone.POSITIVE,
                        leadingIcon = AppIcons.Money
                    )
                }
            }

            Text(
                text = stringResource(R.string.empty_retired_message),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = "${stringResource(R.string.retired_lifetime_roles_label)}: $jobHistoryCount",
                    tone = Tone.NEUTRAL,
                    leadingIcon = AppIcons.Career
                )
            }
        }
    }
}
