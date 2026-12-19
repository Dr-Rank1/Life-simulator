package com.maisha.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Expression
import com.maisha.game.ui.kit.statThresholdTone
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.PeopleCareerVisualPalettes
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dual-ring bond meter housing an NPC avatar with live mood expression in its centre
 * plus a compact mood expression accent dot along the lower perimeter.
 */
@Composable
fun DualRingBondAvatarFrame(
    bondLevel: Int,
    roleTone: Tone,
    mood: Expression,
    size: Dp,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 3.dp,
    alpha: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val safeBond = bondLevel.coerceIn(0, 100)
    val bondColors = tokens.resolve(statThresholdTone(safeBond))
    val roleColors = tokens.resolve(roleTone)
    val trackColor = tokens.surfaceSunken
    val innerTrack = roleColors.accent.copy(alpha = 0.28f)
    val moodDotColor = when (mood) {
        Expression.HAPPY -> tokens.positive.accent
        Expression.ANGRY -> tokens.danger.accent
        Expression.SAD -> tokens.info.accent
        Expression.SURPRISED -> tokens.warm.accent
        Expression.NEUTRAL -> tokens.brand.accent
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { this.alpha = alpha }
            .drawWithCache {
                val outerStrokePx = ringWidth.toPx()
                val innerStrokePx = (outerStrokePx * 0.52f).coerceAtLeast(1.2f)
                val outerInset = outerStrokePx * 0.5f
                val innerInset = outerStrokePx + innerStrokePx * 1.1f
                val outerSize = Size(this.size.width - outerInset * 2f, this.size.height - outerInset * 2f)
                val innerSize = Size(this.size.width - innerInset * 2f, this.size.height - innerInset * 2f)
                val sweep = (safeBond / 100f) * 360f
                val outerStroke = Stroke(width = outerStrokePx, cap = StrokeCap.Round)
                val innerStroke = Stroke(width = innerStrokePx)

                onDrawBehind {
                    drawCircle(color = roleColors.container, radius = this.size.minDimension * 0.44f)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(outerInset, outerInset),
                        size = outerSize,
                        style = outerStroke
                    )
                    if (sweep > 0f) {
                        drawArc(
                            color = bondColors.accent,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(outerInset, outerInset),
                            size = outerSize,
                            style = outerStroke
                        )
                    }
                    drawArc(
                        color = roleColors.accent,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(innerInset, innerInset),
                        size = innerSize,
                        style = innerStroke
                    )
                    drawArc(
                        color = innerTrack,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(innerInset - innerStrokePx, innerInset - innerStrokePx),
                        size = Size(innerSize.width + innerStrokePx * 2f, innerSize.height + innerStrokePx * 2f),
                        style = innerStroke
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size - (ringWidth * 3.2f))
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
            content = content
        )
        // Mini mood pip on the ring perimeter reinforcing the central mood expression
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size((size * 0.22f).coerceIn(9.dp, 16.dp))
                .clip(CircleShape)
                .background(tokens.surfaceElevated)
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(moodDotColor)
        )
    }
}

/**
 * Pure Canvas flame vector gauge indicating NPC drama (`person.crazy` 0..100).
 * Scales from quiet ember at low drama to an intense dual-tongue flame at high drama.
 */
@Composable
fun DramaFlameGauge(
    drama: Int,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val tokens = MaishaKitTheme.tokens
    val safeDrama = drama.coerceIn(0, 100)
    val outerColor = when {
        safeDrama >= 70 -> tokens.danger.accent
        safeDrama >= 35 -> tokens.warm.accent
        else -> tokens.inkTertiary.copy(alpha = 0.55f)
    }
    val innerColor = when {
        safeDrama >= 70 -> PeopleCareerVisualPalettes.HeirCrownGold
        safeDrama >= 35 -> PeopleCareerVisualPalettes.HeirCrownHighlight
        else -> tokens.surfaceSunken
    }
    val cdText = stringResource(R.string.person_drama_flame_cd_fmt, safeDrama)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cdText }
    ) {
        val w = this.size.width
        val h = this.size.height
        val intensity = (0.48f + (safeDrama / 100f) * 0.52f).coerceIn(0.48f, 1f)
        val topY = h * (1f - intensity) + h * 0.06f
        val baseY = h * 0.90f

        val outerPath = Path().apply {
            moveTo(w * 0.56f, topY)
            cubicTo(w * 0.80f, h * 0.30f, w * 0.88f, h * 0.64f, w * 0.50f, baseY)
            cubicTo(w * 0.14f, h * 0.66f, w * 0.18f, h * 0.38f, w * 0.28f, h * 0.28f)
            lineTo(w * 0.40f, h * 0.44f)
            quadraticTo(w * 0.44f, h * 0.24f, w * 0.56f, topY)
            close()
        }
        drawPath(path = outerPath, color = outerColor)

        val innerTopY = topY + (baseY - topY) * 0.38f
        val innerPath = Path().apply {
            moveTo(w * 0.53f, innerTopY)
            cubicTo(w * 0.68f, h * 0.54f, w * 0.70f, h * 0.76f, w * 0.50f, h * 0.84f)
            cubicTo(w * 0.31f, h * 0.76f, w * 0.33f, h * 0.54f, w * 0.53f, innerTopY)
            close()
        }
        drawPath(path = innerPath, color = if (safeDrama >= 30) innerColor else tokens.surfaceElevated.copy(alpha = 0.7f))
    }
}

/**
 * Die-cut vinyl sticker chip for personality traits and relationship badges.
 */
@Composable
fun StickerPersonalityTag(
    label: String,
    tone: Tone,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    tiltDegrees: Float = 0f
) {
    val tokens = MaishaKitTheme.tokens
    val colors = tokens.resolve(tone)
    val stickerShape = RoundedCornerShape(10.dp)
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val effectiveTilt = if (skipMotion) 0f else tiltDegrees

    Box(
        modifier = modifier.graphicsLayer {
            rotationZ = effectiveTilt
        }
    ) {
        // Subtle sticker drop ledge for die-cut peel depth
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 1.dp, y = 1.5.dp)
                .clip(stickerShape)
                .background(tokens.hairline.copy(alpha = 0.75f))
        )
        Surface(
            shape = stickerShape,
            color = colors.container,
            border = BorderStroke(1.5.dp, tokens.surfaceElevated)
        ) {
            Row(
                modifier = Modifier
                    .border(0.75.dp, colors.border.copy(alpha = 0.75f), stickerShape)
                    .padding(horizontal = 8.dp, vertical = 3.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = colors.onContainer,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Gradient backdrop plate + Compatibility Ring + high-match sparkles for [DatingMatchSheet].
 */
@Composable
fun DatingGradientPortraitPlate(
    compatibilityScore: Int,
    compatTone: Tone,
    portraitSize: Dp = 104.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val compatColors = tokens.resolve(compatTone)
    val safeScore = compatibilityScore.coerceIn(0, 100)
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val highMatch = safeScore >= 72
    val cdRing = stringResource(R.string.dating_compat_ring_cd_fmt, safeScore)

    val sparkleScale = if (highMatch && !skipMotion) {
        val transition = rememberInfiniteTransition(label = "datingSparklePulse")
        val anim by transition.animateFloat(
            initialValue = 0.75f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "datingSparkleScale"
        )
        anim
    } else {
        1f
    }

    val ringSweep = remember(safeScore, skipMotion) { Animatable(if (skipMotion) (safeScore / 100f) * 360f else 0f) }
    LaunchedEffect(safeScore, skipMotion) {
        val target = (safeScore / 100f) * 360f
        if (skipMotion) {
            ringSweep.snapTo(target)
        } else {
            ringSweep.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    val plateSize = portraitSize + 44.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = cdRing }
    ) {
        Box(
            modifier = Modifier
                .size(plateSize)
                .drawWithCache {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val plateRadius = size.minDimension * 0.48f
                    val ringRadius = (portraitSize.toPx() * 0.5f) + 6.dp.toPx()
                    val ringStrokePx = 5.dp.toPx()
                    val ringSize = Size(ringRadius * 2f, ringRadius * 2f)
                    val ringTopLeft = Offset(cx - ringRadius, cy - ringRadius)
                    val plateBrush = Brush.radialGradient(
                        colors = listOf(
                            compatColors.container.copy(alpha = 0.92f),
                            tokens.brand.container.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = plateRadius
                    )
                    val starColor = PeopleCareerVisualPalettes.HeirCrownGold
                    val starHighlight = PeopleCareerVisualPalettes.HeirCrownHighlight
                    val trackColor = tokens.surfaceSunken
                    val sparklePath = Path()

                    onDrawBehind {
                        drawCircle(brush = plateBrush, radius = plateRadius, center = Offset(cx, cy))
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = ringStrokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = compatColors.accent,
                            startAngle = -90f,
                            sweepAngle = ringSweep.value,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = ringStrokePx, cap = StrokeCap.Round)
                        )
                        // Tick notches at cardinal positions
                        for (i in 0..3) {
                            val angleRad = Math.toRadians((-90 + i * 90).toDouble())
                            val innerR = ringRadius - ringStrokePx * 0.7f
                            val outerR = ringRadius + ringStrokePx * 0.7f
                            drawLine(
                                color = tokens.surfaceElevated,
                                start = Offset(
                                    cx + (cos(angleRad) * innerR).toFloat(),
                                    cy + (sin(angleRad) * innerR).toFloat()
                                ),
                                end = Offset(
                                    cx + (cos(angleRad) * outerR).toFloat(),
                                    cy + (sin(angleRad) * outerR).toFloat()
                                ),
                                strokeWidth = 1.5f
                            )
                        }

                        if (highMatch) {
                            val sparkleAnchors = listOf(
                                Triple(-132f, ringRadius + 10.dp.toPx(), 6.dp.toPx()),
                                Triple(-44f, ringRadius + 11.dp.toPx(), 7.dp.toPx()),
                                Triple(-160f, ringRadius + 14.dp.toPx(), 4.5.dp.toPx()),
                                Triple(-22f, ringRadius + 13.dp.toPx(), 4.dp.toPx())
                            )
                            sparkleAnchors.forEachIndexed { idx, (deg, rDist, baseR) ->
                                val rad = Math.toRadians(deg.toDouble())
                                val sx = cx + (cos(rad) * rDist).toFloat()
                                val sy = cy + (sin(rad) * rDist).toFloat()
                                val r = baseR * if (idx % 2 == 0) sparkleScale else (2f - sparkleScale).coerceIn(0.75f, 1.2f)
                                sparklePath.reset()
                                sparklePath.moveTo(sx, sy - r)
                                sparklePath.lineTo(sx + r * 0.28f, sy - r * 0.28f)
                                sparklePath.lineTo(sx + r, sy)
                                sparklePath.lineTo(sx + r * 0.28f, sy + r * 0.28f)
                                sparklePath.lineTo(sx, sy + r)
                                sparklePath.lineTo(sx - r * 0.28f, sy + r * 0.28f)
                                sparklePath.lineTo(sx - r, sy)
                                sparklePath.lineTo(sx - r * 0.28f, sy - r * 0.28f)
                                sparklePath.close()
                                drawPath(
                                    path = sparklePath,
                                    color = if (idx % 2 == 0) starColor else starHighlight
                                )
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(portraitSize)
                    .clip(CircleShape)
                    .background(tokens.brand.container)
                    .border(2.5.dp, compatColors.accent, CircleShape),
                contentAlignment = Alignment.Center,
                content = content
            )
            // Compatibility percentage pill overlapping bottom center of ring
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = compatColors.accent,
                border = BorderStroke(1.5.dp, tokens.surfaceElevated),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Text(
                    text = stringResource(R.string.dating_compat_score_badge_fmt, safeScore),
                    style = TabularFigures.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = tokens.surfaceElevated
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

enum class DeskPropKind {
    SUPERVISOR_LAMP,
    MENTOR_BOOK_MUG,
    RIVAL_FLASH_NOTES,
    COWORKER_LAPTOP
}

/**
 * Small desk prop vector emblem rendered on org chart coworker cards.
 */
@Composable
fun DeskPropBadge(
    kind: DeskPropKind,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val tokens = MaishaKitTheme.tokens
    val dangerAccent = tokens.danger.accent
    val surfaceSunken = tokens.surfaceSunken

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Desk ledge
        drawRoundRect(
            color = PeopleCareerVisualPalettes.SignpostWood.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.06f, h * 0.72f),
            size = Size(w * 0.88f, h * 0.16f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        when (kind) {
            DeskPropKind.SUPERVISOR_LAMP -> {
                // Brass executive desk lamp + nameplate
                drawRoundRect(
                    color = PeopleCareerVisualPalettes.DeskBrass,
                    topLeft = Offset(w * 0.18f, h * 0.64f),
                    size = Size(w * 0.34f, h * 0.10f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawLine(
                    color = PeopleCareerVisualPalettes.DeskBrass,
                    start = Offset(w * 0.34f, h * 0.64f),
                    end = Offset(w * 0.56f, h * 0.30f),
                    strokeWidth = (w * 0.07f).coerceAtLeast(1.6f),
                    cap = StrokeCap.Round
                )
                val shade = Path().apply {
                    moveTo(w * 0.42f, h * 0.26f)
                    lineTo(w * 0.76f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.40f)
                    lineTo(w * 0.50f, h * 0.40f)
                    close()
                }
                drawPath(shade, PeopleCareerVisualPalettes.DeskBrass)
                drawCircle(
                    color = PeopleCareerVisualPalettes.DeskGlow,
                    radius = w * 0.10f,
                    center = Offset(w * 0.67f, h * 0.46f)
                )
            }
            DeskPropKind.MENTOR_BOOK_MUG -> {
                // Stacked blue book + ceramic mug
                drawRoundRect(
                    color = PeopleCareerVisualPalettes.DeskBookSpine,
                    topLeft = Offset(w * 0.14f, h * 0.48f),
                    size = Size(w * 0.42f, h * 0.24f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawLine(
                    color = PeopleCareerVisualPalettes.DeskMugCeramic,
                    start = Offset(w * 0.18f, h * 0.60f),
                    end = Offset(w * 0.52f, h * 0.60f),
                    strokeWidth = 1.6f
                )
                drawRoundRect(
                    color = PeopleCareerVisualPalettes.DeskMugCeramic,
                    topLeft = Offset(w * 0.62f, h * 0.42f),
                    size = Size(w * 0.24f, h * 0.30f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawCircle(
                    color = PeopleCareerVisualPalettes.DeskMugCeramic,
                    radius = w * 0.06f,
                    center = Offset(w * 0.87f, h * 0.56f),
                    style = Stroke(width = 1.6f)
                )
            }
            DeskPropKind.RIVAL_FLASH_NOTES -> {
                // Tilted red note + sharp red mug
                rotate(degrees = -10f, pivot = Offset(w * 0.35f, h * 0.55f)) {
                    drawRoundRect(
                        color = PeopleCareerVisualPalettes.SignpostPlaque,
                        topLeft = Offset(w * 0.18f, h * 0.34f),
                        size = Size(w * 0.34f, h * 0.36f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawLine(
                        color = dangerAccent,
                        start = Offset(w * 0.24f, h * 0.46f),
                        end = Offset(w * 0.46f, h * 0.58f),
                        strokeWidth = 2f
                    )
                }
                drawRoundRect(
                    color = dangerAccent,
                    topLeft = Offset(w * 0.60f, h * 0.44f),
                    size = Size(w * 0.24f, h * 0.28f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            DeskPropKind.COWORKER_LAPTOP -> {
                // Compact open laptop + small coffee mug
                drawRoundRect(
                    color = PeopleCareerVisualPalettes.DeskLaptopSlate,
                    topLeft = Offset(w * 0.16f, h * 0.30f),
                    size = Size(w * 0.44f, h * 0.36f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = surfaceSunken,
                    topLeft = Offset(w * 0.21f, h * 0.35f),
                    size = Size(w * 0.34f, h * 0.25f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
                drawRoundRect(
                    color = PeopleCareerVisualPalettes.DeskMugCeramic,
                    topLeft = Offset(w * 0.66f, h * 0.46f),
                    size = Size(w * 0.20f, h * 0.26f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
    }
}

/**
 * Heraldic crest shield badge for school & college clubs.
 */
@Composable
fun ClubShieldBadge(
    clubName: String,
    tone: Tone,
    categorySeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val tokens = MaishaKitTheme.tokens
    val colors = tokens.resolve(tone)
    val rimColor = PeopleCareerVisualPalettes.HeirCrownGold
    val highlight = tokens.surfaceElevated
    val cd = stringResource(R.string.club_shield_cd_fmt, clubName, clubName.take(1).uppercase())

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val shield = Path().apply {
                    moveTo(w * 0.14f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.50f)
                    cubicTo(w * 0.86f, h * 0.72f, w * 0.66f, h * 0.84f, w * 0.50f, h * 0.92f)
                    cubicTo(w * 0.34f, h * 0.84f, w * 0.14f, h * 0.72f, w * 0.14f, h * 0.50f)
                    close()
                }
                val chevron = Path().apply {
                    moveTo(w * 0.18f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.40f)
                    lineTo(w * 0.82f, h * 0.54f)
                    lineTo(w * 0.82f, h * 0.64f)
                    lineTo(w * 0.50f, h * 0.50f)
                    lineTo(w * 0.18f, h * 0.64f)
                    close()
                }
                val emblemMode = (categorySeed and 0x7FFFFFFF) % 3

                onDrawBehind {
                    drawPath(shield, colors.container)
                    drawPath(chevron, colors.accent.copy(alpha = 0.25f))
                    drawPath(shield, rimColor, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
                    when (emblemMode) {
                        0 -> drawCircle(
                            color = colors.accent,
                            radius = w * 0.10f,
                            center = Offset(w * 0.50f, h * 0.32f)
                        )
                        1 -> drawLine(
                            color = colors.accent,
                            start = Offset(w * 0.50f, h * 0.20f),
                            end = Offset(w * 0.50f, h * 0.78f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        else -> drawRect(
                            color = colors.accent,
                            topLeft = Offset(w * 0.41f, h * 0.23f),
                            size = Size(w * 0.18f, h * 0.18f)
                        )
                    }
                    drawLine(
                        color = highlight.copy(alpha = 0.45f),
                        start = Offset(w * 0.22f, h * 0.18f),
                        end = Offset(w * 0.78f, h * 0.18f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = clubName.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = colors.onContainer
        )
    }
}

/**
 * Chenille Varsity Letter Jacket patch badge for captaincy & lettering cards.
 */
@Composable
fun VarsityJacketPatch(
    letter: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val tokens = MaishaKitTheme.tokens
    val cd = stringResource(R.string.varsity_patch_cd)
    val safeLetter = letter.trim().take(1).ifBlank { "M" }.uppercase()

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val octagon = Path().apply {
                    moveTo(w * 0.24f, h * 0.08f)
                    lineTo(w * 0.76f, h * 0.08f)
                    lineTo(w * 0.92f, h * 0.28f)
                    lineTo(w * 0.92f, h * 0.74f)
                    lineTo(w * 0.76f, h * 0.92f)
                    lineTo(w * 0.24f, h * 0.92f)
                    lineTo(w * 0.08f, h * 0.74f)
                    lineTo(w * 0.08f, h * 0.28f)
                    close()
                }
                val outerStroke = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round)
                val innerStroke = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                onDrawBehind {
                    // Felt drop base
                    drawPath(octagon, PeopleCareerVisualPalettes.VarsityChenilleFill)
                    drawPath(octagon, PeopleCareerVisualPalettes.VarsityChenilleBorder, style = outerStroke)
                    drawPath(octagon, tokens.surfaceElevated, style = innerStroke)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = safeLetter,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.48f).sp
            ),
            color = PeopleCareerVisualPalettes.VarsityChenilleBorder
        )
    }
}
