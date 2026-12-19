package com.maisha.game.ui.celebration

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.RarityTier
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MedalPalettes
import com.maisha.game.ui.theme.Tone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class MedalTier {
    BRONZE,
    SILVER,
    GOLD,
    PLATINUM,
    DYNASTY
}

fun medalTierFor(rarity: RarityTier): MedalTier = when (rarity) {
    RarityTier.COMMON -> MedalTier.BRONZE
    RarityTier.UNCOMMON -> MedalTier.SILVER
    RarityTier.RARE -> MedalTier.GOLD
    RarityTier.EPIC -> MedalTier.PLATINUM
    RarityTier.LEGENDARY -> MedalTier.DYNASTY
}

@StringRes
fun medalTierLabelRes(tier: MedalTier): Int = when (tier) {
    MedalTier.BRONZE -> R.string.medal_tier_bronze
    MedalTier.SILVER -> R.string.medal_tier_silver
    MedalTier.GOLD -> R.string.medal_tier_gold
    MedalTier.PLATINUM -> R.string.medal_tier_platinum
    MedalTier.DYNASTY -> R.string.medal_tier_dynasty
}

private fun paletteForTier(tier: MedalTier): MedalPalettes.MedalPalette = when (tier) {
    MedalTier.BRONZE -> MedalPalettes.Bronze
    MedalTier.SILVER -> MedalPalettes.Silver
    MedalTier.GOLD -> MedalPalettes.Gold
    MedalTier.PLATINUM -> MedalPalettes.Platinum
    MedalTier.DYNASTY -> MedalPalettes.Dynasty
}

/**
 * Pure Compose Canvas metallic medal badge with twin banner ribbons, beveled coin rim,
 * Dynasty laurel branches, locked album silhouette mode, and one-shot first-reveal shine sweep.
 * Zero per-frame DrawScope allocations (`drawWithCache`).
 */
@Composable
fun MedalBadgeArt(
    tier: MedalTier,
    unlocked: Boolean = true,
    categoryIcon: ImageVector? = null,
    playRevealShine: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    contentDescription: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val reducedMotion = LocalReducedMotion.current
    val skipMotion = lowTier || reducedMotion
    val palette = paletteForTier(tier)
    val isDark = tokens.isDark

    val shineProgress = remember(tier, unlocked, playRevealShine, skipMotion) {
        Animatable(if (unlocked && playRevealShine && !skipMotion) 0f else 1f)
    }
    LaunchedEffect(tier, unlocked, playRevealShine, skipMotion) {
        if (unlocked && playRevealShine && !skipMotion) {
            shineProgress.snapTo(0f)
            shineProgress.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
        } else {
            shineProgress.snapTo(1f)
        }
    }

    val cdModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .testTag("medal_art_${tier.name.lowercase()}")
            .then(cdModifier)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val minDim = minOf(w, h)
                val cx = w * 0.5f
                val cy = if (unlocked) h * 0.43f else h * 0.5f
                val coinRadius = minDim * (if (tier == MedalTier.DYNASTY && unlocked) 0.31f else 0.34f)
                val innerRadius = coinRadius * 0.78f

                val silhouetteFill = if (isDark) MedalPalettes.SilhouetteDarkFill else MedalPalettes.SilhouetteLightFill
                val silhouetteStrokeCol = if (isDark) MedalPalettes.SilhouetteDarkStroke else MedalPalettes.SilhouetteLightStroke
                val silhouetteDash = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                val silhouetteStroke = Stroke(width = 1.6.dp.toPx(), pathEffect = silhouetteDash, cap = StrokeCap.Round)
                val grooveStroke = Stroke(width = 1.1.dp.toPx())
                val tickStroke = 1.1.dp.toPx()

                // Twin downward ribbon tails
                val tailTopY = cy + coinRadius * 0.58f
                val tailBottomY = h * 0.96f
                val leftTailPath = Path().apply {
                    moveTo(cx - coinRadius * 0.55f, tailTopY)
                    lineTo(cx - coinRadius * 0.04f, tailTopY)
                    lineTo(cx - coinRadius * 0.14f, tailBottomY)
                    lineTo(cx - coinRadius * 0.42f, tailBottomY - coinRadius * 0.20f)
                    lineTo(cx - coinRadius * 0.70f, tailBottomY)
                    close()
                }
                val rightTailPath = Path().apply {
                    moveTo(cx + coinRadius * 0.04f, tailTopY)
                    lineTo(cx + coinRadius * 0.55f, tailTopY)
                    lineTo(cx + coinRadius * 0.70f, tailBottomY)
                    lineTo(cx + coinRadius * 0.42f, tailBottomY - coinRadius * 0.20f)
                    lineTo(cx + coinRadius * 0.14f, tailBottomY)
                    close()
                }

                // Milled perimeter notch ticks
                val tickCount = if (lowTier || !unlocked) 0 else 24
                val tickStarts = Array(tickCount) { idx ->
                    val angle = (idx.toFloat() / tickCount.toFloat()) * (PI.toFloat() * 2f)
                    Offset(cx + cos(angle) * (coinRadius * 0.85f), cy + sin(angle) * (coinRadius * 0.85f))
                }
                val tickEnds = Array(tickCount) { idx ->
                    val angle = (idx.toFloat() / tickCount.toFloat()) * (PI.toFloat() * 2f)
                    Offset(cx + cos(angle) * (coinRadius * 0.96f), cy + sin(angle) * (coinRadius * 0.96f))
                }

                // Dynasty symmetrical laurel leaves + apex star
                val laurelPaths = if (tier == MedalTier.DYNASTY && unlocked) {
                    val paths = ArrayList<Path>(11)
                    val leafLen = coinRadius * 0.34f
                    val leafW = coinRadius * 0.15f
                    val anglesDeg = floatArrayOf(115f, 140f, 165f, 190f, 215f)
                    anglesDeg.forEach { deg ->
                        listOf(-1f, 1f).forEach { side ->
                            val rad = (deg * side) * (PI / 180.0)
                            val baseAngle = (if (side < 0) 90.0 - deg else 90.0 + deg) * (PI / 180.0)
                            val anchorR = coinRadius * 1.15f
                            val ax = cx + (cos(baseAngle) * anchorR).toFloat()
                            val ay = cy + (sin(baseAngle) * anchorR).toFloat()
                            val nx = -sin(baseAngle).toFloat() * side
                            val ny = cos(baseAngle).toFloat() * side
                            val p = Path().apply {
                                val tipX = ax + nx * leafLen
                                val tipY = ay + ny * leafLen
                                val px = cos(rad).toFloat() * leafW
                                val py = sin(rad).toFloat() * leafW
                                moveTo(ax, ay)
                                quadraticTo(
                                    (ax + tipX) * 0.5f + px,
                                    (ay + tipY) * 0.5f + py,
                                    tipX,
                                    tipY
                                )
                                quadraticTo(
                                    (ax + tipX) * 0.5f - px,
                                    (ay + tipY) * 0.5f - py,
                                    ax,
                                    ay
                                )
                                close()
                            }
                            paths.add(p)
                        }
                    }
                    // Apex diamond star
                    val starY = cy - coinRadius * 1.18f
                    val sr = coinRadius * 0.16f
                    paths.add(
                        Path().apply {
                            moveTo(cx, starY - sr)
                            lineTo(cx + sr * 0.72f, starY)
                            lineTo(cx, starY + sr)
                            lineTo(cx - sr * 0.72f, starY)
                            close()
                        }
                    )
                    paths
                } else {
                    emptyList()
                }

                val rimBrush = Brush.linearGradient(
                    colors = listOf(palette.rimHighlight, palette.rimMid, palette.rimDark),
                    start = Offset(cx - coinRadius, cy - coinRadius),
                    end = Offset(cx + coinRadius, cy + coinRadius)
                )
                val faceBrush = Brush.radialGradient(
                    colors = listOf(palette.faceLight, palette.faceDark),
                    center = Offset(cx - coinRadius * 0.24f, cy - coinRadius * 0.28f),
                    radius = coinRadius * 1.25f
                )
                val specularBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        MedalPalettes.SpecularHighlight.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(coinRadius * 0.9f, coinRadius * 0.9f)
                )
                val coinClip = Path().apply {
                    addOval(Rect(center = Offset(cx, cy), radius = coinRadius))
                }

                onDrawBehind {
                    if (!unlocked) {
                        drawCircle(
                            color = silhouetteFill,
                            radius = coinRadius,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = silhouetteStrokeCol,
                            radius = coinRadius,
                            center = Offset(cx, cy),
                            style = silhouetteStroke
                        )
                        drawCircle(
                            color = silhouetteStrokeCol.copy(alpha = 0.35f),
                            radius = innerRadius,
                            center = Offset(cx, cy),
                            style = grooveStroke
                        )
                        return@onDrawBehind
                    }

                    // Ribbon tails
                    drawPath(path = leftTailPath, color = palette.ribbonPrimary)
                    drawPath(path = rightTailPath, color = palette.ribbonPrimary)
                    drawPath(path = leftTailPath, color = palette.ribbonEdge.copy(alpha = 0.55f), style = grooveStroke)
                    drawPath(path = rightTailPath, color = palette.ribbonEdge.copy(alpha = 0.55f), style = grooveStroke)

                    // Dynasty laurel foliage
                    laurelPaths.forEach { leafPath ->
                        drawPath(path = leafPath, color = palette.laurelTint)
                    }

                    // Metallic coin rim & milled edge
                    drawCircle(brush = rimBrush, radius = coinRadius, center = Offset(cx, cy))
                    for (i in 0 until tickCount) {
                        drawLine(
                            color = palette.rimDark.copy(alpha = 0.38f),
                            start = tickStarts[i],
                            end = tickEnds[i],
                            strokeWidth = tickStroke
                        )
                    }

                    // Inner metallic medallion face
                    drawCircle(brush = faceBrush, radius = innerRadius, center = Offset(cx, cy))
                    drawCircle(
                        color = palette.rimHighlight.copy(alpha = 0.65f),
                        radius = innerRadius,
                        center = Offset(cx, cy),
                        style = grooveStroke
                    )

                    // Static top-left specular gleam arc
                    drawArc(
                        color = MedalPalettes.SpecularHighlight.copy(alpha = 0.42f),
                        startAngle = 205f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(cx - innerRadius * 0.84f, cy - innerRadius * 0.84f),
                        size = Size(innerRadius * 1.68f, innerRadius * 1.68f),
                        style = grooveStroke
                    )

                    // One-shot first-reveal diagonal shine sweep
                    val t = shineProgress.value
                    if (playRevealShine && !skipMotion && t > 0.01f && t < 0.99f) {
                        clipPath(coinClip) {
                            val sweepX = cx - coinRadius * 1.6f + t * (coinRadius * 3.2f)
                            rotate(degrees = 26f, pivot = Offset(sweepX, cy)) {
                                drawRect(
                                    brush = specularBrush,
                                    topLeft = Offset(sweepX - coinRadius * 0.35f, cy - coinRadius * 1.4f),
                                    size = Size(coinRadius * 0.7f, coinRadius * 2.8f)
                                )
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (categoryIcon != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = if (unlocked) -size.toPx() * 0.07f else 0f
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = if (unlocked) {
                        palette.glyphTint
                    } else if (isDark) {
                        MedalPalettes.SilhouetteDarkStroke
                    } else {
                        MedalPalettes.SilhouetteLightStroke
                    },
                    modifier = Modifier.size(size * 0.34f)
                )
            }
        }
    }
}

/**
 * Pure Compose Canvas circular sticker-album completion ring (`0..100%`) with rounded stroke cap
 * and perimeter segment ticks. Replaces flat progress bars cleanly on album headers.
 */
@Composable
fun CompletionRingBadge(
    percent: Int,
    unlockedCount: Int,
    totalCount: Int,
    tone: Tone = Tone.WARM,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val clampedPercent = percent.coerceIn(0, 100)
    val toneColors = tokens.resolve(tone)
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val reducedMotion = LocalReducedMotion.current
    val skipMotion = lowTier || reducedMotion

    val animatedProgress = remember(clampedPercent, skipMotion) {
        Animatable(if (skipMotion) clampedPercent / 100f else 0f)
    }
    LaunchedEffect(clampedPercent, skipMotion) {
        val target = clampedPercent / 100f
        if (skipMotion) {
            animatedProgress.snapTo(target)
        } else {
            animatedProgress.animateTo(target, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
    }

    val cd = stringResource(
        R.string.album_completion_cd_fmt,
        clampedPercent,
        unlockedCount,
        totalCount
    )
    val trackColor = tokens.hairline
    val glowColor = toneColors.accent.copy(alpha = 0.18f)
    val fillStart = toneColors.accent
    val fillEnd = tokens.positive.accent

    Box(
        modifier = modifier
            .size(size)
            .testTag("album_completion_ring")
            .semantics { contentDescription = cd }
            .drawWithCache {
                val strokeW = 7.dp.toPx()
                val glowW = 12.dp.toPx()
                val pad = strokeW * 0.85f
                val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
                val arcTopLeft = Offset(pad, pad)
                val trackStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                val progressStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                val glowStroke = Stroke(width = glowW, cap = StrokeCap.Round)
                val progressBrush = Brush.sweepGradient(
                    colors = listOf(fillStart, fillEnd, fillStart),
                    center = Offset(this.size.width / 2f, this.size.height / 2f)
                )

                onDrawBehind {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = trackStroke
                    )
                    val sweep = (animatedProgress.value.coerceIn(0f, 1f)) * 360f
                    if (sweep > 0.5f) {
                        if (!lowTier) {
                            drawArc(
                                color = glowColor,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = glowStroke
                            )
                        }
                        drawArc(
                            brush = progressBrush,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = progressStroke
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clampedPercent%",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.inkPrimary
            )
            Text(
                text = "$unlockedCount/$totalCount",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary
            )
        }
    }
}

/**
 * Custom Canvas rounded progress strip replacing bare LinearProgressIndicator inside sticker slots.
 */
@Composable
fun AlbumProgressStrip(
    fraction: Float,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .drawBehind {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius
                )
                if (clamped > 0.01f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset.Zero,
                        size = Size((size.width * clamped).coerceAtLeast(size.height), size.height),
                        cornerRadius = radius
                    )
                }
            }
    )
}

/**
 * Applies a subtle page-curl rotation & edge spine shadow across HorizontalPager album sheets.
 */
fun Modifier.albumPageCurl(
    pageOffset: Float,
    lowTier: Boolean,
    reducedMotion: Boolean
): Modifier = if (lowTier || reducedMotion) {
    this
} else {
    val shadowCol = MedalPalettes.SpineShadowDark
    this
        .graphicsLayer {
            val clamped = pageOffset.coerceIn(-1f, 1f)
            cameraDistance = 16f * density
            rotationY = clamped * -6f
            alpha = 1f - abs(clamped) * 0.12f
        }
        .drawWithCache {
            val edgeShadow = Brush.horizontalGradient(
                colors = listOf(shadowCol.copy(alpha = 0.14f), Color.Transparent),
                startX = 0f,
                endX = 18.dp.toPx()
            )
            onDrawWithContent {
                drawContent()
                if (abs(pageOffset) > 0.02f) {
                    drawRect(brush = edgeShadow, topLeft = Offset.Zero, size = Size(18.dp.toPx(), size.height))
                }
            }
        }
}
