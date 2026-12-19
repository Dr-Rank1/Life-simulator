// app/src/main/java/com/maisha/game/ui/components/FameSocialMediaBoard.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.FameTier
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.SocialMediaEngine
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt
import com.maisha.game.ui.theme.MaishaKitTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FameSocialMediaBoard(
    character: Character,
    careerEngine: CareerEngine,
    onCreateAccount: () -> Unit,
    onPostContent: () -> Unit,
    onBrandSponsorship: () -> Unit,
    onCreatorCollab: () -> Unit,
    onDigitalDetox: () -> Unit,
    onMonetizeAds: () -> Unit,
    onHandleDrama: (Boolean) -> Unit,
    onTrainTalent: (TalentTraining) -> Unit,
    onSignEndorsement: () -> Unit,
    onDropEndorsement: () -> Unit,
    onLeaveCareerTrack: () -> Unit,
    onStartCareerTrack: (CareerTrack) -> Unit,
    onPracticeCareerTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val social = character.socialMedia
    val career = character.career
    val countryCode = character.countryCode

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: Social Media & Creator Progression Hub
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.honey.container),
            border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                FadingCardArtwork(
                    drawableName = "img_job_media",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 128.dp, height = 96.dp),
                    maxAlpha = 0.22f,
                    scale = 1.15f
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                // Header: Fame Tier, Followers & Verified Badge
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.BrandSponsor,
                                contentDescription = null,
                                tint = MaishaKitTheme.tokens.warning.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = fameTierLabel(social.fameTier),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.inkPrimary
                                )
                                if (social.isVerified) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = TealPrimary.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.label_verified_creator),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = TealPrimary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (social.hasAccount) {
                                    stringResource(R.string.format_followers_count, formatFollowerNumber(social.followers))
                                } else {
                                    stringResource(R.string.label_no_social_account)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.inkTertiary
                            )
                        }
                    }

                    // Fame Rating Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaishaKitTheme.tokens.canvas,
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                    ) {
                        Text(
                            text = stringResource(R.string.format_career_fame, career.fame),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (social.hasAccount) {
                    // 5-Tier Fame Milestone Stepper & Next Tier Progress
                    FameTierMilestoneStepper(
                        currentTier = social.fameTier,
                        followers = social.followers,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Audience Trust & Organic Momentum
                    val isMomentumActive = social.reputation >= 85 && social.followers >= 1_000
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.label_creator_reputation)}: ${social.reputation}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.inkSecondary
                            )
                            if (isMomentumActive) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_momentum_active),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.positive.accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = if (social.reputation >= 60) "High Goodwill" else "Mixed Trust",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaishaKitTheme.tokens.inkTertiary
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { social.reputation / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (social.reputation >= 60) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent,
                            trackColor = MaishaKitTheme.tokens.hairline
                        )

                        if (isMomentumActive) {
                            Text(
                                text = stringResource(R.string.desc_momentum_active),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaishaKitTheme.tokens.positive.accent
                            )
                        }
                    }

                    // Burnout Alert Meter & Hazard Zones
                    val burnout = social.creatorBurnout
                    val burnoutStatusText = when {
                        burnout >= 80 -> stringResource(R.string.label_burnout_critical)
                        burnout >= 50 -> stringResource(R.string.label_burnout_strained)
                        else -> stringResource(R.string.label_burnout_healthy)
                    }
                    val burnoutStatusColor = when {
                        burnout >= 80 -> MaishaKitTheme.tokens.danger.accent
                        burnout >= 50 -> MaishaKitTheme.tokens.warning.accent
                        else -> TealPrimary
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.label_creator_burnout)}: $burnout% ($burnoutStatusText)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (burnout >= 80) FontWeight.Bold else FontWeight.Normal,
                                color = burnoutStatusColor
                            )
                            Text(
                                text = if (burnout >= 80) "Penalty Risk!" else "Normal",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = burnoutStatusColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { burnout / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = burnoutStatusColor,
                            trackColor = MaishaKitTheme.tokens.hairline
                        )

                        if (burnout >= 80) {
                            Text(
                                text = stringResource(R.string.desc_burnout_critical),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaishaKitTheme.tokens.danger.accent
                            )
                        }
                    }

                    // Online Drama Resolution Banner
                    if (social.dramaActive) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dialog_drama_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.danger.accent
                                )
                                Text(
                                    text = stringResource(R.string.dialog_drama_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaishaKitTheme.tokens.inkTertiary
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onHandleDrama(true) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                                    ) {
                                        Text(stringResource(R.string.btn_apologize_humble))
                                    }
                                    OutlinedButton(
                                        onClick = { onHandleDrama(false) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent)
                                    ) {
                                        Text(stringResource(R.string.btn_double_down), color = MaishaKitTheme.tokens.danger.accent)
                                    }
                                }
                            }
                        }
                    }

                    // Strategic Creator Actions Flow
                    val estimatedBrandPayout = estimateBrandPayout(social.followers, social.reputation, countryCode)
                    val partnerName = brandPartnerNameFor(social.fameTier)

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Post Viral Update
                        Button(
                            onClick = onPostContent,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                        ) {
                            Icon(AppIcons.Looks, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_post_viral))
                        }

                        // 2. Brand Sponsorship Deal (if >= 5k followers)
                        if (social.followers >= SocialMediaEngine.SPONSORSHIP_MIN_FOLLOWERS) {
                            OutlinedButton(
                                onClick = onBrandSponsorship,
                                enabled = !social.brandDealDoneThisYear,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent)
                            ) {
                                Icon(AppIcons.BrandSponsor, contentDescription = null, tint = MaishaKitTheme.tokens.warning.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${stringResource(R.string.btn_brand_sponsorship)} (${formatMoney(estimatedBrandPayout, countryCode)})",
                                    color = MaishaKitTheme.tokens.warning.accent
                                )
                            }
                        }

                        // 3. Creator Collaboration
                        OutlinedButton(
                            onClick = onCreatorCollab,
                            enabled = !social.collabDoneThisYear,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TealPrimary)
                        ) {
                            Icon(AppIcons.CreatorCollab, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_creator_collab), color = TealPrimary)
                        }

                        // 4. Digital Detox Retreat
                        OutlinedButton(
                            onClick = onDigitalDetox,
                            enabled = !social.detoxDoneThisYear,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (burnout >= 50) MaishaKitTheme.tokens.warning.accent else MaishaKitTheme.tokens.hairline)
                        ) {
                            Icon(AppIcons.DigitalDetox, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_digital_detox))
                        }

                        // 5. Monetize Ad Share (if >= 100k followers)
                        if (social.followers >= SocialMediaEngine.MONETIZATION_FOLLOWER_THRESHOLD) {
                            OutlinedButton(
                                onClick = onMonetizeAds,
                                enabled = !social.monetizedThisYear,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaishaKitTheme.tokens.positive.accent)
                            ) {
                                Icon(AppIcons.Money, contentDescription = null, tint = MaishaKitTheme.tokens.positive.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_monetize_ads), color = MaishaKitTheme.tokens.positive.accent)
                            }
                        }
                    }
                } else {
                    // Create Account CTA
                    Button(
                        onClick = onCreateAccount,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(AppIcons.Looks, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_create_social_account))
                    }
                }
                }
            }
        }

        // Section 2: Talent & Celebrity Tracks (Athleticism & Music)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.lavender.container),
            border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.lavender.border)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                FadingCardArtwork(
                    drawableName = "img_achievement_career",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 120.dp, height = 90.dp),
                    maxAlpha = 0.20f,
                    scale = 1.12f
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                Text(
                    text = stringResource(R.string.label_talent_celebrity_tracks),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )

                // Athleticism Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.label_athleticism)}: ${career.athleticism}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkSecondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { career.athleticism / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = TealPrimary,
                        trackColor = MaishaKitTheme.tokens.hairline
                    )
                }

                // Musical Talent Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.label_musical_talent)}: ${career.musicalTalent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkSecondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { career.musicalTalent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaishaKitTheme.tokens.warning.accent,
                        trackColor = MaishaKitTheme.tokens.hairline
                    )
                }

                // Practice & Drill Buttons
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTrainTalent(TalentTraining.GYM_SESSION) },
                        enabled = !career.gymTrainedThisYear,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.btn_gym_session))
                    }

                    OutlinedButton(
                        onClick = { onTrainTalent(TalentTraining.MUSIC_LESSON) },
                        enabled = !career.musicTrainedThisYear,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.btn_music_lesson))
                    }

                    OutlinedButton(
                        onClick = {
                            val training = if (career.careerTrack == CareerTrack.PRO_SPORTS) {
                                TalentTraining.EXHIBITION_MATCH
                            } else {
                                TalentTraining.STREET_BUSK
                            }
                            onTrainTalent(training)
                        },
                        enabled = !career.talentGigDoneThisYear,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            if (career.careerTrack == CareerTrack.PRO_SPORTS) {
                                stringResource(R.string.btn_exhibition_match)
                            } else {
                                stringResource(R.string.btn_street_busk)
                            }
                        )
                    }
                }

                // Pro Track Progression Card
                if (career.careerTrack == CareerTrack.PRO_SPORTS || career.careerTrack == CareerTrack.ENTERTAINMENT) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaishaKitTheme.tokens.canvas,
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = careerEngine.trackStageLabel(career.careerTrack, career.trackLevel),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.inkPrimary
                                )
                                Text(
                                    text = stringResource(R.string.format_practice_progress, career.trackProgress),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaishaKitTheme.tokens.inkTertiary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onPracticeCareerTrack,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Text(stringResource(R.string.btn_train_track))
                            }
                        }
                    }
                } else if (character.age >= 16) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onStartCareerTrack(CareerTrack.PRO_SPORTS) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.btn_start_pro_sports))
                        }
                        OutlinedButton(
                            onClick = { onStartCareerTrack(CareerTrack.ENTERTAINMENT) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.btn_start_entertainment))
                        }
                    }
                }
                }
            }
        }
    }
}

/**
 * Visual 5-Tier Fame Stepper & Follower Target Tracker
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FameTierMilestoneStepper(
    currentTier: FameTier,
    followers: Int,
    modifier: Modifier = Modifier
) {
    val tiers = listOf(
        FameTier.UNKNOWN to 0,
        FameTier.LOCAL to SocialMediaEngine.LOCAL_FOLLOWERS,
        FameTier.REGIONAL to SocialMediaEngine.REGIONAL_FOLLOWERS,
        FameTier.NATIONAL to SocialMediaEngine.NATIONAL_FOLLOWERS,
        FameTier.GLOBAL to SocialMediaEngine.GLOBAL_FOLLOWERS
    )
    val currentIndex = currentTier.ordinal

    val nextTierPair = tiers.getOrNull(currentIndex + 1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaishaKitTheme.tokens.canvas)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tiers.forEachIndexed { index, (tier, _) ->
                val isCompleted = index < currentIndex
                val isCurrent = index == currentIndex

                val nodeBg = when {
                    isCurrent -> MaishaKitTheme.tokens.warning.accent
                    isCompleted -> TealPrimary
                    else -> MaishaKitTheme.tokens.hairline
                }
                val textColor = when {
                    isCurrent || isCompleted -> MaishaKitTheme.tokens.surface
                    else -> MaishaKitTheme.tokens.inkTertiary
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(nodeBg)
                        .then(
                            if (isCurrent) Modifier.border(2.dp, MaishaKitTheme.tokens.inkPrimary, CircleShape) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }

                if (index < tiers.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .padding(horizontal = 2.dp)
                            .background(
                                if (index < currentIndex) TealPrimary else MaishaKitTheme.tokens.hairline
                            )
                    )
                }
            }
        }

        // Progress Text to Next Tier
        if (nextTierPair != null) {
            val (nextTier, threshold) = nextTierPair
            val progressShare = (followers.toFloat() / threshold).coerceIn(0f, 1f)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.format_next_tier_progress,
                        formatFollowerNumber(followers),
                        formatFollowerNumber(threshold),
                        fameTierLabel(nextTier)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkTertiary
                )
                Text(
                    text = "${(progressShare * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.warning.accent
                )
            }
        } else {
            Text(
                text = stringResource(R.string.label_max_tier_reached),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaishaKitTheme.tokens.warning.accent
            )
        }
    }
}

private fun formatFollowerNumber(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format("%.1fK", count / 1_000f)
    else -> count.toString()
}

private fun estimateBrandPayout(followers: Int, reputation: Int, countryCode: String): Int {
    val f = followers.coerceAtLeast(SocialMediaEngine.SPONSORSHIP_MIN_FOLLOWERS)
    val repMult = (reputation / 75f).coerceIn(0.6f, 1.5f)
    val base = (f * 0.15f * repMult).roundToInt()
    return EconomyScaler.scaleAmount(base.coerceIn(15_000, 5_000_000), countryCode)
}

private fun brandPartnerNameFor(tier: FameTier): String = when (tier) {
    FameTier.UNKNOWN, FameTier.LOCAL -> "Local Streetwear Boutique"
    FameTier.REGIONAL -> "Pulse Energy Drinks"
    FameTier.NATIONAL -> "Apex Audio Tech"
    FameTier.GLOBAL -> "Luxe Global Haute Couture"
}

@Composable
fun fameTierLabel(tier: FameTier): String = when (tier) {
    FameTier.UNKNOWN -> stringResource(R.string.tier_unknown)
    FameTier.LOCAL -> stringResource(R.string.tier_local)
    FameTier.REGIONAL -> stringResource(R.string.tier_regional)
    FameTier.NATIONAL -> stringResource(R.string.tier_national)
    FameTier.GLOBAL -> stringResource(R.string.tier_global)
}
