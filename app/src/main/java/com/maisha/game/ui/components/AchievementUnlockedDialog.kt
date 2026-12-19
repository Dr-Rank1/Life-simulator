// app/src/main/java/com/maisha/game/ui/components/AchievementUnlockedDialog.kt
package com.maisha.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.model.Achievement
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.achievements.rarityLabelRes
import com.maisha.game.ui.achievements.rarityToneFor
import com.maisha.game.ui.celebration.MedalBadgeArt
import com.maisha.game.ui.celebration.MedalTier
import com.maisha.game.ui.celebration.medalTierFor
import com.maisha.game.ui.celebration.medalTierLabelRes
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.rememberShouldRunIdleAnimation
import com.maisha.game.util.ComposableToImage
import com.maisha.game.util.ShareIntentHelper
import com.maisha.game.util.achievementDescription
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val EXIT_ANIMATION_MS = 260L
private const val RAY_ROTATION_DURATION_MS = 20_000

/**
 * Flagship queued achievement / medal unlock overlay with layered vector [MedalBadgeArt],
 * drop-bounce entrance, slow 20 s rotating sun rays (`HIGH`/`MEDIUM`), queue badge, and Share CTA.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AchievementUnlockedDialog(
    achievement: Achievement,
    countryCode: String,
    onDismiss: () -> Unit,
    characterName: String = "",
    queueRemaining: Int = 0,
    onShare: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val feedbackManager = LocalFeedbackManager.current
    val tokens = MaishaKitTheme.tokens
    val tier = LocalPerformanceTier.current
    val reducedMotion = LocalReducedMotion.current
    val skipMotion = reducedMotion || tier == PerformanceTier.LOW

    val medalTier = remember(achievement.rarity) { medalTierFor(achievement.rarity) }
    val medalTitle = stringResource(achievement.titleRes)
    val medalTierLabel = stringResource(medalTierLabelRes(medalTier))
    val resolvedDesc = remember(achievement.id, countryCode) {
        achievementDescription(context, achievement, countryCode)
    }

    var visible by remember(achievement.id, skipMotion) { mutableStateOf(skipMotion) }
    var pendingDismiss by remember(achievement.id) { mutableStateOf(false) }
    var shareUnavailableNotice by remember(achievement.id) { mutableStateOf(false) }

    val dropScale = remember(achievement.id, skipMotion) { Animatable(if (skipMotion) 1f else 0.55f) }
    val dropOffsetY = remember(achievement.id, skipMotion) { Animatable(if (skipMotion) 0f else -28f) }

    LaunchedEffect(achievement.id, skipMotion) {
        visible = true
        if (!skipMotion) {
            dropScale.snapTo(0.55f)
            dropOffsetY.snapTo(-28f)
            dropOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            dropScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.52f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            dropScale.snapTo(1f)
            dropOffsetY.snapTo(0f)
        }
    }

    LaunchedEffect(pendingDismiss, skipMotion) {
        if (pendingDismiss) {
            if (!skipMotion) {
                visible = false
                delay(EXIT_ANIMATION_MS)
            }
            onDismiss()
        }
    }

    val overlayCd = stringResource(R.string.unlock_overlay_cd_fmt, medalTierLabel, medalTitle)
    val shareCaption = stringResource(R.string.unlock_share_caption_fmt, medalTitle, medalTierLabel)

    Dialog(
        onDismissRequest = { pendingDismiss = true },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = if (skipMotion) {
                fadeIn(tween(1))
            } else {
                scaleIn(
                    initialScale = 0.85f,
                    animationSpec = tween(durationMillis = 300)
                ) + fadeIn(animationSpec = tween(durationMillis = 260))
            },
            exit = slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = tween(durationMillis = EXIT_ANIMATION_MS.toInt())
            ) + fadeOut(animationSpec = tween(durationMillis = EXIT_ANIMATION_MS.toInt()))
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("unlock_overlay_card")
                    .semantics { contentDescription = overlayCd },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = tokens.pastels.honey.container
                ),
                border = BorderStroke(1.5.dp, tokens.pastels.honey.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = stringResource(R.string.achievement_unlocked_title),
                            tone = Tone.WARM
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = stringResource(rarityLabelRes(achievement.rarity)),
                                tone = rarityToneFor(achievement.rarity)
                            )
                            if (queueRemaining > 0) {
                                StatusPill(
                                    label = stringResource(R.string.unlock_overlay_queue_more_fmt, queueRemaining),
                                    tone = Tone.INFO,
                                    modifier = Modifier.testTag("unlock_overlay_queue_counter")
                                )
                            }
                        }
                    }

                    // Flagship medal drop zone + rotating 20s radial rays
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RotatingSolarRayburst(modifier = Modifier.fillMaxSize())
                        MedalBadgeArt(
                            tier = medalTier,
                            unlocked = true,
                            categoryIcon = AppIcons.forAchievementCategory(achievement.category),
                            playRevealShine = !skipMotion,
                            size = 86.dp,
                            modifier = Modifier.graphicsLayer {
                                val offsetPx = with(density) { dropOffsetY.value.dp.toPx() }
                                translationY = offsetPx
                                scaleX = dropScale.value
                                scaleY = dropScale.value
                            }
                        )
                    }

                    StatusPill(
                        label = medalTierLabel,
                        tone = rarityToneFor(achievement.rarity)
                    )

                    Text(
                        text = medalTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = resolvedDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (shareUnavailableNotice) {
                        Text(
                            text = stringResource(R.string.unlock_share_unavailable),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.danger.accent,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                feedbackManager.trigger(GameFeedbackEvent.SECONDARY_TAP, context, view)
                                if (onShare != null) {
                                    onShare()
                                } else {
                                    val launched = runCatching {
                                        val bitmap = ComposableToImage.captureComposableAsBitmap(
                                            context = context,
                                            widthPx = 720,
                                            heightPx = 540,
                                            normalizeShareDensity = true
                                        ) {
                                            MaishaTheme(darkTheme = tokens.isDark, reducedMotion = true) {
                                                UnlockTrophyShareCardContent(
                                                    medalTier = medalTier,
                                                    tierLabel = medalTierLabel,
                                                    title = medalTitle,
                                                    description = resolvedDesc,
                                                    characterName = characterName,
                                                    categoryIcon = AppIcons.forAchievementCategory(achievement.category)
                                                )
                                            }
                                        }
                                        val uri = ComposableToImage.saveBitmapToCache(context, bitmap)
                                        ShareIntentHelper.shareImage(context, uri, shareCaption)
                                    }.isSuccess
                                    if (!launched) {
                                        shareUnavailableNotice = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("unlock_overlay_share_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, tokens.warm.border)
                        ) {
                            Icon(
                                imageVector = AppIcons.Share,
                                contentDescription = null,
                                tint = tokens.warm.onContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.unlock_overlay_share_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.warm.onContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                feedbackManager.trigger(GameFeedbackEvent.TAP_WARM, context, view)
                                pendingDismiss = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("unlock_overlay_dismiss_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.positive.accent,
                                contentColor = tokens.positive.onAccent
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.btn_nice),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockTrophyShareCardContent(
    medalTier: MedalTier,
    tierLabel: String,
    title: String,
    description: String,
    characterName: String,
    categoryIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.pastels.honey.container)
            .border(2.dp, tokens.pastels.honey.border, RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusPill(
            label = if (characterName.isNotBlank()) "$tierLabel · $characterName" else tierLabel,
            tone = Tone.WARM
        )
        MedalBadgeArt(
            tier = medalTier,
            unlocked = true,
            categoryIcon = categoryIcon,
            size = 92.dp
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = tokens.inkPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 20-second rotating radial solar rayburst behind the unlocked medal.
 * Static on [PerformanceTier.LOW] and [LocalReducedMotion]; zero per-frame DrawScope allocations.
 */
@Composable
private fun RotatingSolarRayburst(modifier: Modifier = Modifier) {
    val tier = LocalPerformanceTier.current
    val shouldAnimate = rememberShouldRunIdleAnimation(layerKey = "unlock_overlay_rays") &&
        tier != PerformanceTier.LOW
    val tokens = MaishaKitTheme.tokens
    val rayColor = tokens.warning.accent

    val rotation = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "unlockRayburst")
        val animRot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = RAY_ROTATION_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "unlockRayAngle"
        )
        animRot
    } else {
        0f
    }

    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .drawWithCache {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val outerR = size.minDimension * 0.50f
                val innerR = size.minDimension * 0.14f
                val rayCount = 12
                val halfSpread = (PI / 22.0).toFloat()
                val rayPaths = List(rayCount) { index ->
                    val angle = ((2.0 * PI * index) / rayCount).toFloat()
                    Path().apply {
                        moveTo(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR)
                        lineTo(
                            center.x + cos(angle - halfSpread) * outerR,
                            center.y + sin(angle - halfSpread) * outerR
                        )
                        lineTo(
                            center.x + cos(angle + halfSpread) * outerR,
                            center.y + sin(angle + halfSpread) * outerR
                        )
                        close()
                    }
                }
                val glowBrush = Brush.radialGradient(
                    colors = listOf(rayColor.copy(alpha = 0.28f), Color.Transparent),
                    center = center,
                    radius = outerR
                )
                onDrawBehind {
                    drawCircle(brush = glowBrush, radius = outerR, center = center)
                    rayPaths.forEachIndexed { idx, wedge ->
                        drawPath(
                            path = wedge,
                            color = rayColor,
                            alpha = if (idx % 2 == 0) 0.18f else 0.09f
                        )
                    }
                }
            }
    )
}
