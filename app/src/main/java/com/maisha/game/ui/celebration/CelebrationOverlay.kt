// app/src/main/java/com/maisha/game/ui/celebration/CelebrationOverlay.kt
package com.maisha.game.ui.celebration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.LottieSparkleBurst
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaKitTokens
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.MonumentPalettes
import com.maisha.game.ui.theme.buildKonfettiParties
import nl.dionsegijn.konfetti.compose.KonfettiView
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal const val FULL_PARTICLE_COUNT = 54
internal const val LOW_TIER_PARTICLE_COUNT = 12
private const val ANIMATION_MS = 1_800
private const val SPARKLE_DISMISS_MS = 1_150L
private const val AUTO_DISMISS_POST_BURST_MS = 550L

private enum class ConfettiShape {
    STRIP,
    CIRCLE,
    DIAMOND,
    STAR
}

private data class Particle(
    val originX: Float,
    val originY: Float,
    val velocityX: Float,
    val velocityY: Float,
    val color: Color,
    val width: Float,
    val height: Float,
    val initialRotation: Float,
    val rotationSpeed: Float,
    val shape: ConfettiShape
)

/**
 * Canonical mapping from [CelebrationType] to [GameFeedbackEvent] defined in `docs/FEEDBACK_MAP.md`.
 */
fun feedbackEventForCelebration(type: CelebrationType): GameFeedbackEvent = when (type) {
    CelebrationType.CHILD_BORN -> GameFeedbackEvent.BABY_MILESTONE
    CelebrationType.MARRIAGE -> GameFeedbackEvent.WEDDING_BELL
    CelebrationType.GRADUATION -> GameFeedbackEvent.GRADUATION_CHEER
    CelebrationType.PROMOTION,
    CelebrationType.FAME_TIER -> GameFeedbackEvent.CAREER_PROMOTION
    CelebrationType.YEAR_QUEST,
    CelebrationType.BUCKET_LIST,
    CelebrationType.STAT_MILESTONE -> GameFeedbackEvent.STAT_MILESTONE
    CelebrationType.AGE_MILESTONE_18,
    CelebrationType.AGE_MILESTONE_50,
    CelebrationType.AGE_MILESTONE_75,
    CelebrationType.AGE_MILESTONE_100,
    CelebrationType.LIFE_MILESTONE -> GameFeedbackEvent.LIFE_MILESTONE
    CelebrationType.ACHIEVEMENT -> GameFeedbackEvent.ACHIEVEMENT_UNLOCK
}

@Composable
fun CelebrationOverlay(
    type: CelebrationType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleTier = type.celebrationScale()
    if (scaleTier == CelebrationScale.SMALL_SPARKLE) {
        SparkleMilestoneOverlay(
            type = type,
            onDismiss = onDismiss,
            modifier = modifier
        )
    } else {
        FullConfettiOverlay(
            type = type,
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

/**
 * Compact, non-blocking floating sparkle badge used for stat, career promotion, fame tier,
 * and quest milestones so minor rewards feel crisp without blocking screen flow.
 */
@Composable
private fun SparkleMilestoneOverlay(
    type: CelebrationType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    var visible by remember(type) { mutableStateOf(reducedMotion) }
    var dismissed by remember(type) { mutableStateOf(false) }

    LaunchedEffect(type, reducedMotion) {
        visible = true
        delay(if (reducedMotion) 950L else SPARKLE_DISMISS_MS)
        if (!dismissed) onDismiss()
    }

    if (dismissed) return

    val banner = stringResource(bannerRes(type))
    val sparkColor = tokens.warm.accent
    val pillScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = MaishaMotion.springSpec(reducedMotion = reducedMotion),
        label = "sparkleScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 64.dp, start = 20.dp, end = 20.dp)
            .testTag("celebration_small_sparkle"),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .scale(pillScale)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    dismissed = true
                    onDismiss()
                },
            shape = RoundedCornerShape(99.dp),
            color = tokens.warm.container.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, tokens.warm.border),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(sparkColor.copy(alpha = 0.16f))
                        .drawWithCache {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension * 0.44f
                            val rayAngles = FloatArray(6) { idx -> (idx * 60f) * (PI.toFloat() / 180f) }
                            val cosA = FloatArray(6) { i -> cos(rayAngles[i]) }
                            val sinA = FloatArray(6) { i -> sin(rayAngles[i]) }
                            val rayColor = sparkColor.copy(alpha = 0.6f)
                            onDrawBehind {
                                for (i in 0 until 6) {
                                    drawLine(
                                        color = rayColor,
                                        start = Offset(center.x + cosA[i] * radius * 0.45f, center.y + sinA[i] * radius * 0.45f),
                                        end = Offset(center.x + cosA[i] * radius, center.y + sinA[i] * radius),
                                        strokeWidth = 2f
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LottieSparkleBurst(
                        triggerKey = type,
                        modifier = Modifier.size(44.dp)
                    )
                    Icon(
                        imageVector = AppIcons.Achievements,
                        contentDescription = null,
                        tint = sparkColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.warm.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun FullConfettiOverlay(
    type: CelebrationType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val tier = LocalPerformanceTier.current
    val tokens = MaishaKitTheme.tokens
    val particleCount = if (tier == PerformanceTier.LOW) LOW_TIER_PARTICLE_COUNT else FULL_PARTICLE_COUNT
    val progressAnim = remember(type, reducedMotion) { Animatable(if (reducedMotion) 0.28f else 0f) }
    var dismissed by remember(type) { mutableStateOf(false) }
    val palette = remember(type, tokens) { paletteFor(type, tokens) }
    val banner = stringResource(bannerRes(type))

    LaunchedEffect(type, reducedMotion) {
        if (reducedMotion) {
            progressAnim.snapTo(0.28f)
            delay(950L)
            if (!dismissed) onDismiss()
        } else {
            progressAnim.snapTo(0f)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = ANIMATION_MS,
                    easing = LinearEasing
                )
            )
            delay(AUTO_DISMISS_POST_BURST_MS)
            if (!dismissed) onDismiss()
        }
    }

    if (dismissed) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("celebration_full_confetti")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                dismissed = true
                onDismiss()
            },
        contentAlignment = Alignment.Center
    ) {
        if (!reducedMotion && tier != PerformanceTier.LOW) {
            val parties = remember(type, palette) {
                buildKonfettiParties(colors = palette, grand = true)
            }
            KonfettiView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("confetti_emitter_canvas"),
                parties = parties
            )
        } else {
            ConfettiEmitter(
                type = type,
                palette = palette,
                particleCount = particleCount,
                progressProvider = { progressAnim.value },
                modifier = Modifier.fillMaxSize()
            )
        }
        val bannerScale by animateFloatAsState(
            targetValue = if (progressAnim.value > 0.02f || reducedMotion) 1f else 0.72f,
            animationSpec = MaishaMotion.springSpec(reducedMotion = reducedMotion),
            label = "celebrationBannerScale"
        )
        Text(
            text = banner,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                shadow = Shadow(
                    color = tokens.canvas.copy(alpha = 0.85f),
                    offset = Offset(0f, 2f),
                    blurRadius = 8f
                )
            ),
            color = palette.first(),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .scale(bannerScale)
                .padding(horizontal = 24.dp)
        )
    }
}

/**
 * Typed confetti emitter capped at [FULL_PARTICLE_COUNT] (54) on Standard/High devices and
 * [LOW_TIER_PARTICLE_COUNT] (12) on Low-tier hardware. Zero per-frame allocations in draw pass.
 */
@Composable
internal fun ConfettiEmitter(
    type: CelebrationType,
    palette: List<Color>,
    particleCount: Int,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val cappedCount = particleCount.coerceIn(1, FULL_PARTICLE_COUNT)
    val allowedShapes = remember(type) { shapesFor(type) }
    val particles = remember(type, palette, cappedCount, allowedShapes) {
        val rng = Random(type.ordinal * 7919 + cappedCount * 31)
        List(cappedCount) { idx ->
            val angle = rng.nextFloat() * (Math.PI * 2).toFloat()
            val speed = rng.nextFloat() * 5.8f + 1.4f
            val horizontalBias = rng.nextFloat() * 2.2f - 1.1f
            val verticalBoost = rng.nextFloat() * 4.8f + 1.6f
            val sizeBase = with(density) { (4f + rng.nextFloat() * 5.5f).dp.toPx() }
            Particle(
                originX = 0.14f + rng.nextFloat() * 0.72f,
                originY = 0.04f + rng.nextFloat() * 0.16f,
                velocityX = cos(angle) * speed * horizontalBias,
                velocityY = sin(angle).coerceAtLeast(0.08f) * speed + verticalBoost,
                color = palette[idx % palette.size],
                width = sizeBase * (0.85f + rng.nextFloat() * 0.85f),
                height = sizeBase * (0.38f + rng.nextFloat() * 0.52f),
                initialRotation = rng.nextFloat() * 360f,
                rotationSpeed = rng.nextFloat() * 680f - 340f,
                shape = allowedShapes[idx % allowedShapes.size]
            )
        }
    }

    val starRadiusPx = with(density) { 5.dp.toPx() }
    val diamondPath = remember(starRadiusPx) {
        Path().apply {
            moveTo(0f, -starRadiusPx)
            lineTo(starRadiusPx * 0.65f, 0f)
            lineTo(0f, starRadiusPx)
            lineTo(-starRadiusPx * 0.65f, 0f)
            close()
        }
    }
    val starPath = remember(starRadiusPx) {
        Path().apply {
            val outer = starRadiusPx
            val inner = starRadiusPx * 0.42f
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) outer else inner
                val theta = (i * PI / 4.0).toFloat()
                val px = cos(theta) * r
                val py = sin(theta) * r
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
    }

    Box(modifier = modifier.testTag("confetti_emitter_canvas")) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val age = progressProvider().coerceIn(0f, 1f)
            val alpha = (1f - age * age).coerceIn(0f, 1f)
            if (alpha <= 0.02f) return@Canvas

            for (i in particles.indices) {
                val p = particles[i]
                val driftScaleX = w * (0.10f + (p.originX * 0.04f))
                val driftScaleY = h * (0.12f + abs(p.originY) * 0.03f)
                val x = (p.originX * w) + p.velocityX * age * driftScaleX
                val y = (p.originY * h) + p.velocityY * age * driftScaleY +
                    0.5f * 9.8f * age * age * h * 0.022f
                val rotation = p.initialRotation + p.rotationSpeed * age
                if (y < h + 60f) {
                    rotate(degrees = rotation, pivot = Offset(x, y)) {
                        when (p.shape) {
                            ConfettiShape.STRIP -> drawRect(
                                color = p.color,
                                topLeft = Offset(x - p.width / 2f, y - p.height / 2f),
                                size = Size(p.width, p.height),
                                alpha = alpha
                            )
                            ConfettiShape.CIRCLE -> drawCircle(
                                color = p.color,
                                radius = p.width * 0.42f,
                                center = Offset(x, y),
                                alpha = alpha
                            )
                            ConfettiShape.DIAMOND -> translate(left = x, top = y) {
                                drawPath(path = diamondPath, color = p.color, alpha = alpha)
                            }
                            ConfettiShape.STAR -> translate(left = x, top = y) {
                                drawPath(path = starPath, color = p.color, alpha = alpha)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shapesFor(type: CelebrationType): List<ConfettiShape> = when (type) {
    CelebrationType.MARRIAGE, CelebrationType.CHILD_BORN ->
        listOf(ConfettiShape.CIRCLE, ConfettiShape.STAR, ConfettiShape.STRIP)
    CelebrationType.ACHIEVEMENT, CelebrationType.LIFE_MILESTONE, CelebrationType.AGE_MILESTONE_100 ->
        listOf(ConfettiShape.STAR, ConfettiShape.DIAMOND, ConfettiShape.STRIP)
    else ->
        listOf(ConfettiShape.STRIP, ConfettiShape.DIAMOND, ConfettiShape.CIRCLE)
}

private fun paletteFor(type: CelebrationType, tokens: MaishaKitTokens): List<Color> = when (type) {
    CelebrationType.MARRIAGE -> listOf(tokens.accentPink, tokens.warning.accent, MonumentPalettes.MarriageConfettiLight)
    CelebrationType.CHILD_BORN -> listOf(tokens.accentPink, tokens.info.accent, tokens.stats.happiness)
    CelebrationType.ACHIEVEMENT -> listOf(tokens.warning.accent, tokens.info.accent, tokens.stats.smarts)
    CelebrationType.GRADUATION -> listOf(tokens.stats.smarts, tokens.warning.accent, tokens.info.accent)
    CelebrationType.PROMOTION -> listOf(tokens.warning.accent, tokens.positive.accent, tokens.stats.smarts)
    CelebrationType.YEAR_QUEST -> listOf(tokens.info.accent, tokens.warning.accent, tokens.positive.accent)
    CelebrationType.AGE_MILESTONE_18 -> listOf(tokens.info.accent, tokens.stats.happiness, tokens.warning.accent)
    CelebrationType.AGE_MILESTONE_50 -> listOf(tokens.warning.accent, tokens.stats.health, tokens.info.accent)
    CelebrationType.AGE_MILESTONE_75 -> listOf(tokens.warning.accent, tokens.positive.accent, tokens.info.accent)
    CelebrationType.AGE_MILESTONE_100 -> listOf(tokens.warning.accent, tokens.accentPink, tokens.stats.smarts)
    CelebrationType.LIFE_MILESTONE -> listOf(tokens.positive.accent, tokens.warning.accent, tokens.info.accent)
    CelebrationType.BUCKET_LIST -> listOf(tokens.warning.accent, tokens.info.accent, tokens.stats.happiness)
    CelebrationType.FAME_TIER -> listOf(tokens.warning.accent, tokens.accentPink, tokens.stats.looks)
    CelebrationType.STAT_MILESTONE -> listOf(tokens.warning.accent, tokens.info.accent, tokens.positive.accent)
}

private fun bannerRes(type: CelebrationType): Int = when (type) {
    CelebrationType.MARRIAGE -> R.string.celebration_marriage
    CelebrationType.CHILD_BORN -> R.string.celebration_child_born
    CelebrationType.ACHIEVEMENT -> R.string.celebration_achievement
    CelebrationType.GRADUATION -> R.string.celebration_graduation
    CelebrationType.PROMOTION -> R.string.celebration_promotion
    CelebrationType.YEAR_QUEST -> R.string.celebration_year_quest
    CelebrationType.AGE_MILESTONE_18 -> R.string.celebration_age_18
    CelebrationType.AGE_MILESTONE_50 -> R.string.celebration_age_50
    CelebrationType.AGE_MILESTONE_75 -> R.string.celebration_age_75
    CelebrationType.AGE_MILESTONE_100 -> R.string.celebration_age_100
    CelebrationType.LIFE_MILESTONE -> R.string.celebration_life_milestone
    CelebrationType.BUCKET_LIST -> R.string.celebration_bucket_list
    CelebrationType.FAME_TIER -> R.string.celebration_fame_tier
    CelebrationType.STAT_MILESTONE -> R.string.celebration_stat_milestone
}
