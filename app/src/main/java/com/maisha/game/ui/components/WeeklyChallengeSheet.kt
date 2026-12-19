// app/src/main/java/com/maisha/game/ui/components/WeeklyChallengeSheet.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import com.maisha.game.ui.theme.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import com.maisha.game.ui.theme.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.domain.ChallengeRequirement
import com.maisha.game.domain.RequirementUnit
import com.maisha.game.domain.WeeklyChallengeProgress
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Rich ModalBottomSheet showcasing the active Weekly Challenge:
 * - Time remaining countdown
 * - Active challenge header and description
 * - Requirement checklist with individual live progress bars
 * - Scaled reward preview (cash, karma, happiness, ribbon, title)
 * - Tactile claim action button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyChallengeSheet(
    progress: WeeklyChallengeProgress,
    countryCode: String,
    onClaim: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val challenge = progress.challenge
    val reward = challenge.reward
    val scaledCash = EconomyScaler.scaleAmount(reward.cashKenya, countryCode)
    val formattedCash = formatMoney(scaledCash, countryCode)

    SheetScaffold(
        title = resolveChallengeTitleString(challenge.titleKey),
        subtitle = progress.formattedTimeRemaining(),
        leadingIcon = AppIcons.Achievements,
        tone = Tone.WARM,
        context = MaishaContext.LEGACY,
        sheetState = sheetState,
        onDismiss = onDismiss,
        modifier = modifier,
        bottomBar = {
            when {
                progress.isClaimed -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaishaKitTheme.tokens.surfaceSunken,
                            disabledContentColor = MaishaKitTheme.tokens.inkSecondary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.challenge_claimed_button),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
                progress.isAllCompleted -> {
                    Button(
                        onClick = onClaim,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaishaKitTheme.tokens.positive.accent,
                            contentColor = Color.White
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.challenge_claim_button),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaishaKitTheme.tokens.surfaceElevated,
                            disabledContentColor = MaishaKitTheme.tokens.inkSecondary
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Complete All Objectives (${progress.completedCount}/${progress.totalCount})",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = stringResource(R.string.section_weekly_challenge),
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.Achievements
                )
                StatusPill(
                    label = progress.formattedTimeRemaining(),
                    tone = Tone.NEUTRAL,
                    leadingIcon = Icons.Rounded.Timer
                )
            }

            // Challenge Description
            Text(
                text = resolveChallengeDescString(challenge.descriptionKey),
                style = MaterialTheme.typography.bodyMedium,
                color = MaishaKitTheme.tokens.inkSecondary,
                lineHeight = 20.sp
            )

            // Overall Progress Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.honey.container),
                border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${progress.completedCount} of ${progress.totalCount} objectives completed",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Text(
                            text = "${(progress.overallFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (progress.isAllCompleted) MaishaKitTheme.tokens.positive.pressed else MaishaKitTheme.tokens.warning.accent
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progress.overallFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progress.isAllCompleted) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.warning.accent,
                        trackColor = MaishaKitTheme.tokens.surfaceElevated
                    )
                }
            }

            // Section: Checklist Objectives
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.challenge_checklist_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )

                progress.requirements.forEachIndexed { index, req ->
                    RequirementChecklistRow(
                        index = index + 1,
                        req = req
                    )
                }
            }

            // Section: Completion Rewards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.challenge_rewards_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.mint.container),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.mint.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Cash bonus
                        RewardRow(
                            icon = AppIcons.Money,
                            iconTint = MaishaKitTheme.tokens.positive.accent,
                            text = stringResource(R.string.challenge_reward_cash, formattedCash),
                            highlight = true
                        )

                        // Silk Ribbon
                        RewardRow(
                            icon = AppIcons.Achievements,
                            iconTint = MaishaKitTheme.tokens.warning.accent,
                            text = stringResource(R.string.challenge_reward_ribbon, resolveRibbonName(reward.ribbonKey)),
                            highlight = false
                        )

                        // Karma & Happiness
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            RewardRow(
                                icon = AppIcons.Looks,
                                iconTint = MaishaKitTheme.tokens.warning.accent,
                                text = stringResource(R.string.challenge_reward_karma, reward.karmaBonus),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                            RewardRow(
                                icon = AppIcons.Happiness,
                                iconTint = MaishaKitTheme.tokens.warning.accent,
                                text = stringResource(R.string.challenge_reward_happiness, reward.happinessBonus),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Unlockable Title (if defined)
                        if (reward.titleKey.isNotBlank()) {
                            RewardRow(
                                icon = AppIcons.HeirCrown,
                                iconTint = MaishaKitTheme.tokens.warning.accent,
                                text = stringResource(R.string.challenge_reward_title_label, resolveTitleName(reward.titleKey)),
                                highlight = false
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun RequirementChecklistRow(
    index: Int,
    req: ChallengeRequirement,
    modifier: Modifier = Modifier
) {
    val isDone = req.isCompleted
    val title = resolveRequirementTitleString(req.titleKey)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDone) MaishaKitTheme.tokens.positive.container else MaishaKitTheme.tokens.surfaceSunken),
        border = BorderStroke(1.dp, if (isDone) MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.45f) else MaishaKitTheme.tokens.hairline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Checkmark or Number Badge
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isDone) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaishaKitTheme.tokens.surface,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                // Requirement Title
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isDone) FontWeight.Bold else FontWeight.Medium,
                    color = MaishaKitTheme.tokens.inkPrimary,
                    modifier = Modifier.weight(1f)
                )

                // Current / Target readout
                Text(
                    text = formatRequirementProgress(req),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDone) MaishaKitTheme.tokens.positive.pressed else MaishaKitTheme.tokens.inkSecondary,
                    fontSize = 11.sp
                )
            }

            // Requirement Sub-progress bar
            LinearProgressIndicator(
                progress = { req.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (isDone) MaishaKitTheme.tokens.positive.accent else TealPrimary,
                trackColor = MaishaKitTheme.tokens.surfaceSunken
            )
        }
    }
}

private fun formatRequirementProgress(req: ChallengeRequirement): String = when (req.unit) {
    RequirementUnit.CURRENCY -> "${req.current} / ${req.target}"
    RequirementUnit.PERCENT -> "${req.current}% / ${req.target}%"
    RequirementUnit.LEVEL -> "Lvl ${req.current} / ${req.target}"
    RequirementUnit.COUNT -> "${req.current} / ${req.target}"
}

@Composable
private fun RewardRow(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) MaishaKitTheme.tokens.inkPrimary else MaishaKitTheme.tokens.inkSecondary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun resolveChallengeDescString(key: String): String = when (key) {
    "challenge_medical_desc" -> stringResource(R.string.challenge_medical_desc)
    "challenge_legal_desc" -> stringResource(R.string.challenge_legal_desc)
    "challenge_adopt_desc" -> stringResource(R.string.challenge_adopt_desc)
    "challenge_renovate_desc" -> stringResource(R.string.challenge_renovate_desc)
    "challenge_expunge_desc" -> stringResource(R.string.challenge_expunge_desc)
    "challenge_scholar_desc" -> stringResource(R.string.challenge_scholar_desc)
    "challenge_teen_job_desc" -> stringResource(R.string.challenge_teen_job_desc)
    "challenge_portfolio_desc" -> stringResource(R.string.challenge_portfolio_desc)
    else -> key
}

@Composable
fun resolveRequirementTitleString(key: String): String = when (key) {
    "req_medical_degree_title" -> stringResource(R.string.req_medical_degree_title)
    "req_medical_track_title" -> stringResource(R.string.req_medical_track_title)
    "req_medical_health_title" -> stringResource(R.string.req_medical_health_title)
    "req_law_degree_title" -> stringResource(R.string.req_law_degree_title)
    "req_legal_track_title" -> stringResource(R.string.req_legal_track_title)
    "req_legal_smarts_title" -> stringResource(R.string.req_legal_smarts_title)
    "req_adopt_child_title" -> stringResource(R.string.req_adopt_child_title)
    "req_adopt_bond_title" -> stringResource(R.string.req_adopt_bond_title)
    "req_own_home_title" -> stringResource(R.string.req_own_home_title)
    "req_renovate_home_title" -> stringResource(R.string.req_renovate_home_title)
    "req_net_worth_100k_title" -> stringResource(R.string.req_net_worth_100k_title)
    "req_expunged_record_title" -> stringResource(R.string.req_expunged_record_title)
    "req_high_karma_title" -> stringResource(R.string.req_high_karma_title)
    "req_employed_title" -> stringResource(R.string.req_employed_title)
    "req_high_gpa_title" -> stringResource(R.string.req_high_gpa_title)
    "req_scholar_smarts_title" -> stringResource(R.string.req_scholar_smarts_title)
    "req_academic_honors_title" -> stringResource(R.string.req_academic_honors_title)
    "req_work_hustle_title" -> stringResource(R.string.req_work_hustle_title)
    "req_youth_savings_title" -> stringResource(R.string.req_youth_savings_title)
    "req_pass_grades_title" -> stringResource(R.string.req_pass_grades_title)
    "req_portfolio_100k_title" -> stringResource(R.string.req_portfolio_100k_title)
    "req_net_worth_250k_title" -> stringResource(R.string.req_net_worth_250k_title)
    "req_hold_savings_title" -> stringResource(R.string.req_hold_savings_title)
    else -> key
}

@Composable
fun resolveRibbonName(key: String): String = when (key) {
    "ribbon_healer" -> "Caduceus Silk Ribbon"
    "ribbon_counsel" -> "Golden Scales Ribbon"
    "ribbon_guardian" -> "Warm Hearth Ribbon"
    "ribbon_mogul" -> "Grand Manor Ribbon"
    "ribbon_redeemed" -> "Phoenix Feather Ribbon"
    "ribbon_valedictorian" -> "Laurel Wreath Ribbon"
    "ribbon_hustler" -> "Copper Shilling Ribbon"
    "ribbon_investor" -> "Bull Market Ribbon"
    else -> key.replace("ribbon_", "").replace("_", " ").replaceFirstChar { it.uppercase() }
}

@Composable
fun resolveTitleName(key: String): String = when (key) {
    "title_master_healer" -> stringResource(R.string.title_master_healer)
    "title_legal_ace" -> stringResource(R.string.title_legal_ace)
    "title_devoted_guardian" -> stringResource(R.string.title_devoted_guardian)
    "title_property_mogul" -> stringResource(R.string.title_property_mogul)
    "title_redeemed_soul" -> stringResource(R.string.title_redeemed_soul)
    "title_valedictorian" -> stringResource(R.string.title_valedictorian)
    "title_young_entrepreneur" -> stringResource(R.string.title_young_entrepreneur)
    "title_master_investor" -> stringResource(R.string.title_master_investor)
    else -> key
}
