package com.maisha.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

const val GUIDED_TOUR_TOTAL_STEPS = 4

/**
 * The four sequential non-blocking first-life coach marks stored in `seen_tip_ids`.
 */
enum class GuidedTourStep(val tipId: String, val stepNumber: Int) {
    AGE_UP(OnboardingTips.TOUR_AGE_UP, 1),
    STAT_ORBS(OnboardingTips.TOUR_STAT_ORBS, 2),
    ACTIONS_TAB(OnboardingTips.TOUR_ACTIONS_TAB, 3),
    FIRST_EVENT(OnboardingTips.TOUR_FIRST_EVENT, 4)
}

/**
 * Resolves the active coach mark to show on the main Life screen (`AGE_UP` -> `STAT_ORBS` -> `ACTIONS_TAB`).
 * Returns `null` once all three are seen or while tips/life state are inactive.
 */
fun resolveLifeTabTourStep(
    seenTipIds: Set<String>,
    tipsLoaded: Boolean,
    isAlive: Boolean,
    awaitingTrial: Boolean
): GuidedTourStep? {
    if (!tipsLoaded || !isAlive || awaitingTrial) return null
    return when {
        OnboardingTips.TOUR_AGE_UP !in seenTipIds -> GuidedTourStep.AGE_UP
        OnboardingTips.TOUR_STAT_ORBS !in seenTipIds -> GuidedTourStep.STAT_ORBS
        OnboardingTips.TOUR_ACTIONS_TAB !in seenTipIds -> GuidedTourStep.ACTIONS_TAB
        else -> null
    }
}

/**
 * Tactile, non-blocking guided tour coach mark built on [LedgeCard].
 * Never blocks back navigation or primary game actions, never repeats once marked seen,
 * and always provides a `Skip tour` escape hatch (>= 48dp touch targets).
 */
@Composable
fun GuidedTourCoachCard(
    step: GuidedTourStep,
    onAdvance: () -> Unit,
    onSkipTour: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val (titleRes, bodyRes, icon) = when (step) {
        GuidedTourStep.AGE_UP -> Triple(
            R.string.tour_age_up_title,
            R.string.tour_age_up_body,
            AppIcons.Sunrise
        )
        GuidedTourStep.STAT_ORBS -> Triple(
            R.string.tour_stat_orbs_title,
            R.string.tour_stat_orbs_body,
            AppIcons.Health
        )
        GuidedTourStep.ACTIONS_TAB -> Triple(
            R.string.tour_actions_tab_title,
            R.string.tour_actions_tab_body,
            AppIcons.NavActions
        )
        GuidedTourStep.FIRST_EVENT -> Triple(
            R.string.tour_first_event_title,
            R.string.tour_first_event_body,
            AppIcons.Dice
        )
    }
    val isLastOnLifeOrEvent = step == GuidedTourStep.ACTIONS_TAB || step == GuidedTourStep.FIRST_EVENT

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.BRAND,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tokens.brand.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.brand.onAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                StatusPill(
                    label = stringResource(
                        R.string.tour_step_badge,
                        step.stepNumber,
                        GUIDED_TOUR_TOTAL_STEPS
                    ),
                    tone = Tone.BRAND
                )
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary,
            modifier = Modifier.padding(top = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = onSkipTour,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.tour_skip),
                    color = tokens.inkSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            LedgeButton(
                text = stringResource(
                    if (isLastOnLifeOrEvent) R.string.tour_got_it else R.string.tour_next
                ),
                onClick = onAdvance,
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.SMALL
            )
        }
    }
}
