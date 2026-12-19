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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Job Board listing card built on [LedgeCard] & [MaishaKitTheme.tokens] with:
 * - Bold arcade stamps (`HIRING NOW`, `COMPETITIVE`, `FAST TRACK`, `ON PROBATION`)
 * - Tabular annual salary & role track icon medallion
 * - Requirement checklist pills (Education, Smarts, Entry Tier)
 * - Accessible [LedgeButton] Apply / Locked CTA (`>= 48dp` target)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobOpportunityCard(
    character: Character,
    job: Job,
    countryCode: String,
    isEligible: Boolean,
    ineligibilityReason: String?,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val degreeMet = character.education.stage.ordinal >= job.minEducation.ordinal ||
        job.isMilitary ||
        (job.skillBypass != null &&
            (character.skills.firstOrNull { it.type == job.skillBypass }?.level ?: 0) >= job.minSkillLevel)
    val degreeLabel = when (job.minEducation) {
        SchoolStage.UNIVERSITY -> stringResource(
            R.string.job_opp_badge_degree,
            stringResource(R.string.edu_req_university)
        )
        SchoolStage.SECONDARY -> stringResource(
            R.string.job_opp_badge_degree,
            stringResource(R.string.edu_req_secondary)
        )
        else -> stringResource(R.string.job_opp_badge_degree_none)
    }

    val minSmarts = when (job.minEducation) {
        SchoolStage.UNIVERSITY -> 55
        SchoolStage.SECONDARY -> 35
        else -> 20
    }
    val smartsMet = character.stats.smarts >= minSmarts
    val smartsLabel = stringResource(R.string.job_opp_badge_smarts, minSmarts)

    val cardTone = if (isEligible) Tone.BRAND else Tone.MUTED
    val iconColors = tokens.resolve(if (isEligible) Tone.BRAND else Tone.MUTED)

    val (stampText, stampTone) = when {
        !isEligible -> stringResource(R.string.stamp_probation) to Tone.DANGER
        job.level >= 4 -> stringResource(R.string.stamp_competitive) to Tone.WARM
        character.stats.smarts >= 75 -> stringResource(R.string.stamp_fast_track) to Tone.INFO
        else -> stringResource(R.string.stamp_hiring_now) to Tone.POSITIVE
    }

    LedgeCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isEligible) 1f else 0.78f),
        variant = if (isEligible) LedgeCardVariant.RAISED else LedgeCardVariant.FLAT,
        tone = cardTone,
        hasLedge = isEligible,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Icon medallion, Title, Arcade Stamp + full-width Salary line
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(iconColors.container)
                            .border(BorderStroke(1.dp, iconColors.border), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (job.isMilitary) AppIcons.MilitaryShield else AppIcons.Career,
                            contentDescription = null,
                            tint = iconColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    ArcadeStampPlate(
                        text = stampText,
                        tone = stampTone
                    )
                }

                Text(
                    text = stringResource(
                        R.string.dating_salary_fmt,
                        formatMoney(job.baseSalary, countryCode)
                    ),
                    style = TabularFigures.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isEligible) tokens.positive.accent else tokens.inkSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 54.dp)
                )
            }

            // Requirements Checklist Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RequirementPill(
                    label = degreeLabel,
                    met = degreeMet
                )
                RequirementPill(
                    label = smartsLabel,
                    met = smartsMet
                )
                RequirementPill(
                    label = stringResource(
                        R.string.job_opp_badge_exp,
                        stringResource(R.string.career_tier_entry)
                    ),
                    met = true
                )
            }

            // Optional ineligibility explanation
            if (!isEligible && !ineligibilityReason.isNullOrBlank()) {
                val dangerColors = tokens.resolve(Tone.DANGER)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(dangerColors.container)
                        .border(BorderStroke(1.dp, dangerColors.border), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = dangerColors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = ineligibilityReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = dangerColors.onContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Prompt 47: Employer offer profile preview (6-axis culture radar, health meter, benefits & size)
            val previewEmployer = EmployerEngine.previewEmployerForListing(character, job)
            EmployerProfileCard(
                employer = previewEmployer,
                countryCode = countryCode,
                compact = true
            )

            // Apply / Locked CTA (>= 48dp touch target)
            LedgeButton(
                text = stringResource(
                    if (isEligible) R.string.job_opp_apply_btn else R.string.job_opp_locked_btn
                ),
                onClick = onApply,
                variant = if (isEligible) LedgeButtonVariant.PRIMARY else LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.MEDIUM,
                tone = if (isEligible) Tone.POSITIVE else Tone.MUTED,
                leadingIcon = if (isEligible) AppIcons.Career else Icons.Rounded.Lock,
                enabled = isEligible,
                fillMaxWidth = true
            )
        }
    }
}

@Composable
private fun ArcadeStampPlate(
    text: String,
    tone: Tone
) {
    val tokens = MaishaKitTheme.tokens
    val colors = tokens.resolve(tone)
    Box(
        modifier = Modifier
            .graphicsLayer { rotationZ = -3.5f }
            .clip(RoundedCornerShape(6.dp))
            .background(colors.container)
            .border(BorderStroke(1.5.dp, colors.accent), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp
            ),
            fontWeight = FontWeight.ExtraBold,
            color = colors.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RequirementPill(
    label: String,
    met: Boolean
) {
    StatusPill(
        label = label,
        tone = if (met) Tone.POSITIVE else Tone.DANGER,
        leadingIcon = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.Lock
    )
}
