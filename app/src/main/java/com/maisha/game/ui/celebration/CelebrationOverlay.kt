// app/src/main/java/com/maisha/game/ui/celebration/CelebrationOverlay.kt
package com.maisha.game.ui.celebration

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.AccentPink
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.GoldAccent
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.StatHappiness
import com.maisha.game.ui.theme.StatHealth
import com.maisha.game.ui.theme.StatLooks
import com.maisha.game.ui.theme.StatSmarts
import com.maisha.game.ui.theme.SuccessGreen
import com.maisha.game.ui.theme.TealLight
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val FULL_PARTICLE_COUNT = 18
private const val LOW_TIER_PARTICLE_COUNT = 10
private const val ANIMATION_MS = 1_800L
private const val SPARKLE_DISMISS_MS = 1_150L
private const val AUTO_DISMISS_MS = 2_400L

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
    val isStrip: Boolean,
    var age: Float = 0f
)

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
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val tier = LocalPerformanceTier.current
    val particleCount = if (tier == PerformanceTier.LOW) LOW_TIER_PARTICLE_COUNT else FULL_PARTICLE_COUNT
    var progress by remember(type) { mutableFloatStateOf(0f) }
    var dismissed by remember(type) { mutableStateOf(false) }
    val palette = remember(type) { paletteFor(type) }
    val banner = stringResource(bannerRes(type))
    val particles = remember(type, palette, particleCount) {
        List(particleCount) {
            val angle = Random.nextFloat() * (Math.PI * 2).toFloat()
            val speed = Random.nextFloat() * 6f + 1.2f
            val horizontalBias = Random.nextFloat() * 2.4f - 1.2f
            val verticalBoost = Random.nextFloat() * 5f + 1.5f
            val sizeBase = with(density) { (3.5f + Random.nextFloat() * 5f).dp.toPx() }
            Particle(
                originX = 0.12f + Random.nextFloat() * 0.76f,
                originY = -0.02f + Random.nextFloat() * 0.14f,
                velocityX = cos(angle) * speed * horizontalBias,
                velocityY = sin(angle).coerceAtLeast(0.05f) * speed + verticalBoost,
                color = palette[Random.nextInt(palette.size)],
                width = sizeBase * (0.8f + Random.nextFloat() * 0.9f),
                height = sizeBase * (0.35f + Random.nextFloat() * 0.55f),
                initialRotation = Random.nextFloat() * 360f,
                rotationSpeed = Random.nextFloat() * 720f - 360f,
                isStrip = Random.nextBoolean()
            )
        }
    }

    LaunchedEffect(type, reducedMotion) {
        if (reducedMotion) {
            progress = 0.35f
            delay(1_100L)
            if (!dismissed) onDismiss()
            return@LaunchedEffect
        }
        val startNanos = withFrameNanos { it }
        while (!dismissed) {
            val nowNanos = withFrameNanos { it }
            val elapsedMs = (nowNanos - startNanos) / 1_000_000L
            progress = (elapsedMs / ANIMATION_MS.toFloat()).coerceIn(0f, 1f)
            if (elapsedMs >= AUTO_DISMISS_MS) {
                onDismiss()
                break
            }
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
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                particles.forEach { p ->
                    p.age = progress
                    val driftScaleX = w * (0.10f + (p.originX * 0.04f))
                    val driftScaleY = h * (0.12f + abs(p.originY) * 0.03f)
                    val x = (p.originX * w) + p.velocityX * p.age * driftScaleX
                    val y = (p.originY * h) + p.velocityY * p.age * driftScaleY +
                        0.5f * 9.8f * p.age * p.age * h * 0.022f
                    val alpha = (1f - p.age * p.age).coerceIn(0f, 1f)
                    val rotation = p.initialRotation + p.rotationSpeed * p.age
                    if (alpha > 0.02f && y < h + 60f) {
                        rotate(degrees = rotation, pivot = Offset(x, y)) {
                            if (p.isStrip) {
                                drawRect(
                                    color = p.color.copy(alpha = alpha),
                                    topLeft = Offset(x - p.width / 2f, y - p.height / 2f),
                                    size = Size(p.width, p.height)
                                )
                            } else {
                                drawCircle(
                                    color = p.color.copy(alpha = alpha),
                                    radius = p.width * 0.45f,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = banner,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.45f),
                    offset = Offset(0f, 2f),
                    blurRadius = 8f
                )
            ),
            color = palette.first(),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )
    }
}

private fun paletteFor(type: CelebrationType): List<Color> = when (type) {
    CelebrationType.MARRIAGE -> listOf(AccentPink, GoldAccent, Color(0xFFFFF0F5))
    CelebrationType.CHILD_BORN -> listOf(AccentPink, TealLight, StatHappiness)
    CelebrationType.ACHIEVEMENT -> listOf(GoldAccent, TealLight, StatSmarts)
    CelebrationType.GRADUATION -> listOf(StatSmarts, GoldAccent, TealLight)
    CelebrationType.PROMOTION -> listOf(GoldAccent, SuccessGreen, StatSmarts)
    CelebrationType.YEAR_QUEST -> listOf(TealLight, GoldAccent, SuccessGreen)
    CelebrationType.AGE_MILESTONE_18 -> listOf(TealLight, StatHappiness, GoldAccent)
    CelebrationType.AGE_MILESTONE_50 -> listOf(GoldAccent, StatHealth, TealLight)
    CelebrationType.AGE_MILESTONE_75 -> listOf(GoldAccent, SuccessGreen, TealLight)
    CelebrationType.AGE_MILESTONE_100 -> listOf(GoldAccent, AccentPink, StatSmarts)
    CelebrationType.LIFE_MILESTONE -> listOf(SuccessGreen, GoldAccent, TealLight)
    CelebrationType.BUCKET_LIST -> listOf(GoldAccent, TealLight, StatHappiness)
    CelebrationType.FAME_TIER -> listOf(GoldAccent, AccentPink, StatLooks)
    CelebrationType.STAT_MILESTONE -> listOf(GoldAccent, TealLight, SuccessGreen)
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
