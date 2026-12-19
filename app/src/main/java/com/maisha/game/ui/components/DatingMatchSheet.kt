// app/src/main/java/com/maisha/game/ui/components/DatingMatchSheet.kt
package com.maisha.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Person
import com.maisha.game.ui.avatar.ProceduralAvatarPortrait
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Swipeable dating card stack inside [SheetScaffoldContent].
 *
 * Swiping right asks out the candidate (`onStartDating`); swiping left passes to the next candidate.
 * Accessible `>= 48dp` Pass / Ask Out [LedgeButton]s remain available alongside swipe gestures,
 * displaying Looks, Smarts, Drama (`crazy`), occupation, salary tier, and a compatibility hint.
 */
@Composable
fun DatingMatchSheet(
    prospects: List<Person>,
    playerCountryCode: String,
    dateFeeLabel: String,
    onStartDating: (Person) -> Unit,
    onDismiss: () -> Unit,
    playerSmarts: Int = 55,
    playerLooks: Int = 55
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 96.dp.toPx() } }

    var currentIndex by remember { mutableIntStateOf(0) }
    val currentProspect = prospects.getOrNull(currentIndex)
    val nextProspect = prospects.getOrNull(currentIndex + 1)

    val subtitle = if (currentProspect != null) {
        stringResource(R.string.dating_match_counter, currentIndex + 1, prospects.size)
    } else {
        stringResource(R.string.dating_match_empty_title)
    }

    SheetScaffoldContent(
        title = stringResource(R.string.dating_match_title),
        subtitle = subtitle,
        leadingIcon = Icons.Rounded.Favorite,
        tone = Tone.BRAND,
        context = com.maisha.game.ui.theme.MaishaContext.ROMANCE,
        onDismiss = onDismiss
    ) {
        if (currentProspect == null) {
            EmptyState(
                title = stringResource(R.string.dating_match_no_more_title),
                body = stringResource(R.string.dating_match_no_more_body),
                icon = Icons.Rounded.Favorite,
                tone = Tone.WARM,
                vectorIllustration = { JuaMascot(pose = JuaPose.THINK, size = 56.dp) },
                ctaLabel = stringResource(R.string.btn_done),
                onCtaClick = onDismiss
            )
            return@SheetScaffoldContent
        }

        var dragOffsetX by remember(currentProspect.id) { mutableFloatStateOf(0f) }
        val animatedOffsetX by animateFloatAsState(
            targetValue = dragOffsetX,
            animationSpec = if (reducedMotion) {
                snap()
            } else {
                spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)
            },
            label = "datingCardSwipeX"
        )

        val compatSpec = datingCompatibilityHint(
            prospect = currentProspect,
            playerSmarts = playerSmarts,
            playerLooks = playerLooks
        )

        // Stacked deck container (next card peeks below the active swipeable card)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (nextProspect != null) {
                LedgeCard(
                    variant = LedgeCardVariant.FLAT,
                    tone = Tone.NEUTRAL,
                    hasLedge = false,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 14.dp)
                        .padding(top = 12.dp)
                        .offset { IntOffset(0, with(density) { 10.dp.roundToPx() }) }
                        .alpha(0.75f)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Active draggable candidate card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dating_swipe_card")
                    .graphicsLayer {
                        translationX = animatedOffsetX
                        rotationZ = (animatedOffsetX / 28f).coerceIn(-12f, 12f)
                    }
                    .pointerInput(currentProspect.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                when {
                                    dragOffsetX >= swipeThresholdPx -> {
                                        dragOffsetX = 0f
                                        onStartDating(currentProspect)
                                    }
                                    dragOffsetX <= -swipeThresholdPx -> {
                                        dragOffsetX = 0f
                                        currentIndex += 1
                                    }
                                    else -> dragOffsetX = 0f
                                }
                            },
                            onDragCancel = { dragOffsetX = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            dragOffsetX += dragAmount
                        }
                    }
            ) {
                DatingCandidateCard(
                    prospect = currentProspect,
                    playerCountryCode = playerCountryCode,
                    compatSpec = compatSpec
                )

                // Swipe intent overlay stamps
                val intentProgress = (abs(animatedOffsetX) / swipeThresholdPx).coerceIn(0f, 1f)
                if (intentProgress > 0.12f) {
                    val isAsking = animatedOffsetX > 0f
                    val stampTone = if (isAsking) Tone.POSITIVE else Tone.DANGER
                    val stampColors = tokens.resolve(stampTone)
                    Box(
                        modifier = Modifier
                            .align(if (isAsking) Alignment.TopStart else Alignment.TopEnd)
                            .padding(16.dp)
                            .alpha(intentProgress)
                            .clip(RoundedCornerShape(10.dp))
                            .background(stampColors.container)
                            .border(BorderStroke(1.5.dp, stampColors.accent), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (isAsking) R.string.dating_swipe_ask_stamp else R.string.dating_swipe_pass_stamp
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = stampColors.accent
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.dating_swipe_hint),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.inkSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        // Accessible Pass & Ask Out Button Row (>= 48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LedgeButton(
                text = stringResource(R.string.btn_pass_match),
                onClick = { currentIndex += 1 },
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.MEDIUM,
                tone = Tone.NEUTRAL,
                leadingIcon = Icons.Rounded.Close,
                modifier = Modifier.weight(0.95f)
            )
            LedgeButton(
                text = "${stringResource(R.string.btn_ask_out)} · $dateFeeLabel",
                onClick = { onStartDating(currentProspect) },
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                tone = Tone.BRAND,
                leadingIcon = Icons.Rounded.Favorite,
                modifier = Modifier.weight(1.35f)
            )
        }
    }
}

@Composable
private fun DatingCandidateCard(
    prospect: Person,
    playerCountryCode: String,
    compatSpec: DatingCompatibilitySpec
) {
    val tokens = MaishaKitTheme.tokens
    val mood = remember(prospect.relationshipLevel, prospect.crazy) {
        when {
            prospect.relationshipLevel >= 70 -> Expression.HAPPY
            prospect.crazy >= 70 -> Expression.SURPRISED
            else -> Expression.NEUTRAL
        }
    }

    val occupationText = prospect.occupation.takeIf { it.isNotBlank() && it != "Unemployed" }
        ?: stringResource(R.string.dating_occupation_unemployed)

    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = Tone.BRAND,
        hasLedge = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DatingGradientPortraitPlate(
                compatibilityScore = compatSpec.scorePercent,
                compatTone = compatSpec.tone,
                portraitSize = 104.dp
            ) {
                ProceduralAvatarPortrait(
                    config = prospect.avatarConfig,
                    age = prospect.age,
                    expression = mood,
                    useCachedBitmap = false
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountryFlag(countryCode = prospect.countryCode, size = 18.dp)
                Text(
                    text = "${prospect.name}, ${prospect.age}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = stringResource(
                    R.string.format_prospect_from_country,
                    countryDisplayName(prospect.countryCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            // Occupation & Finance pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                TagChip(
                    label = occupationText,
                    tone = Tone.INFO,
                    leadingIcon = AppIcons.Career,
                    modifier = Modifier.weight(1f, fill = false)
                )
                StatusPill(
                    label = stringResource(
                        R.string.dating_salary_fmt,
                        formatMoney(prospect.stats.money, playerCountryCode)
                    ),
                    tone = Tone.POSITIVE,
                    leadingIcon = AppIcons.Money
                )
            }

            // Looks, Smarts & Drama StatBars
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBar(
                    label = stringResource(R.string.stat_looks),
                    value = prospect.stats.looks,
                    icon = AppIcons.Looks
                )
                StatBar(
                    label = stringResource(R.string.stat_smarts),
                    value = prospect.stats.smarts,
                    icon = AppIcons.Smarts
                )
                StatBar(
                    label = stringResource(R.string.dating_drama_label),
                    value = prospect.crazy,
                    icon = AppIcons.UnderworldHeat,
                    invertPolarity = true
                )
            }

            // Compatibility Hint
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = compatSpec.tone,
                hasLedge = false,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val compatColors = tokens.resolve(compatSpec.tone)
                    Icon(
                        imageVector = AppIcons.SparkMatch,
                        contentDescription = null,
                        tint = compatColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dating_compat_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = compatColors.onContainer
                        )
                        Text(
                            text = compatSpec.headline,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
