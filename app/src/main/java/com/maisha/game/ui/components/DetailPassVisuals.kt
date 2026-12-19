package com.maisha.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.domain.DeathCause
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.MemorialAndCreationPalettes
import com.maisha.game.ui.theme.PeopleCareerVisualPalettes
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.maishaSurface
import kotlin.math.abs

/**
 * Dusk twilight backdrop strip + drifting fireflies behind an arched Tombstone monument header.
 */
@Composable
fun TombstoneDuskBackdrop(
    deathCause: DeathCause,
    ageAtDeath: Int,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val fireflyAlpha = if (!skipMotion) {
        val transition = rememberInfiniteTransition(label = "tombstoneFireflies")
        val pulse by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "fireflyPulse"
        )
        pulse
    } else {
        0.65f
    }

    val skyColors = if (tokens.isDark) {
        listOf(
            MemorialAndCreationPalettes.DuskSkyTopDark,
            MemorialAndCreationPalettes.DuskSkyMidDark,
            MemorialAndCreationPalettes.DuskSkyHorizonDark.copy(alpha = 0.72f),
            Color.Transparent
        )
    } else {
        listOf(
            MemorialAndCreationPalettes.DuskSkyTopLight.copy(alpha = 0.24f),
            MemorialAndCreationPalettes.DuskSkyMidLight.copy(alpha = 0.16f),
            MemorialAndCreationPalettes.DuskSkyHorizonLight.copy(alpha = 0.14f),
            Color.Transparent
        )
    }

    Box(
        modifier = modifier
            .drawBehind {
                drawRect(brush = Brush.verticalGradient(colors = skyColors))
                // Top atmospheric moonlight / horizon glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MemorialAndCreationPalettes.FireflyGlow.copy(alpha = if (tokens.isDark) 0.16f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = (size.width * 0.42f).coerceAtLeast(1f)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 0.42f
                )
                // Fireflies for dusk ambiance (extra abundant for peaceful Old Age / youth twilight)
                val fireflyPositions = when {
                    deathCause == DeathCause.OLD_AGE || ageAtDeath < 35 -> listOf(
                        Offset(0.10f, 0.18f), Offset(0.18f, 0.36f),
                        Offset(0.84f, 0.16f), Offset(0.91f, 0.34f),
                        Offset(0.76f, 0.26f)
                    )
                    else -> listOf(
                        Offset(0.12f, 0.22f), Offset(0.88f, 0.20f)
                    )
                }
                fireflyPositions.forEachIndexed { idx, frac ->
                    val alphaScale = if (idx % 2 == 0) fireflyAlpha else (1.3f - fireflyAlpha).coerceIn(0.3f, 0.9f)
                    val pt = Offset(size.width * frac.x, size.height * frac.y)
                    drawCircle(
                        color = MemorialAndCreationPalettes.FireflyGlow.copy(alpha = 0.25f * alphaScale),
                        radius = 7.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = MemorialAndCreationPalettes.FireflyGlow.copy(alpha = 0.85f * alphaScale),
                        radius = 2.dp.toPx(),
                        center = pt
                    )
                }
            },
        content = content
    )
}

/**
 * Stone texture + top lighting + deterministic cracks + age-progressive moss overlay for tombstones.
 */
@Composable
fun Modifier.tombstoneStoneDetail(
    seedKey: String,
    yearsSinceDeath: Int,
    cornerRadiusTop: Dp = 44.dp,
    cornerRadiusBottom: Dp = 18.dp
): Modifier {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val safeYears = yearsSinceDeath.coerceAtLeast(0)
    val mossRatio = (safeYears / 20f).coerceIn(0f, 1f)
    val seedHash = remember(seedKey) { abs(seedKey.hashCode()) }
    val baseStoneColor = if (tokens.isDark) {
        MemorialAndCreationPalettes.StoneSurfaceDark
    } else {
        MemorialAndCreationPalettes.StoneSurfaceLight
    }
    val crackColor = if (tokens.isDark) {
        MemorialAndCreationPalettes.StoneCrackDark.copy(alpha = 0.65f)
    } else {
        MemorialAndCreationPalettes.StoneCrackLight.copy(alpha = 0.42f)
    }
    val topLight = MemorialAndCreationPalettes.StoneBevelHighlight.copy(alpha = if (tokens.isDark) 0.14f else 0.45f)

    return this
        .maishaSurface(
            recipe = MaishaSurface.STONE,
            tokens = tokens,
            tone = Tone.NEUTRAL,
            cornerRadius = cornerRadiusBottom,
            lowTier = lowTier,
            customBaseColor = baseStoneColor,
            includeOuterShadow = false
        )
        .drawWithCache {
            val w = size.width
            val h = size.height
            val crackPath = Path().apply {
                // Upper-right & lower-left hairline mineral stress cracks
                val sx = w * (0.76f + (seedHash % 11) * 0.01f)
                moveTo(sx, h * 0.10f)
                lineTo(sx - w * 0.04f, h * 0.18f)
                lineTo(sx - w * 0.02f, h * 0.24f)
                lineTo(sx - w * 0.06f, h * 0.31f)

                val lx = w * 0.14f
                moveTo(lx, h * 0.68f)
                lineTo(lx + w * 0.05f, h * 0.74f)
                lineTo(lx + w * 0.03f, h * 0.81f)
            }
            val topLightBrush = Brush.verticalGradient(
                0f to topLight,
                0.24f to Color.Transparent,
                startY = 0f,
                endY = (h * 0.26f).coerceAtLeast(1f)
            )
            onDrawBehind {
                // Top stone bevel highlight
                drawRect(brush = topLightBrush)
                // Hairline cracks
                drawPath(
                    path = crackPath,
                    color = crackColor,
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Moss tufts growing up corners & cracks proportionally with yearsSinceDeath
                if (mossRatio > 0.01f) {
                    val baseR = 14.dp.toPx() * (0.45f + 0.85f * mossRatio)
                    val patches = listOf(
                        Triple(0.08f, 0.94f, baseR * 1.15f),
                        Triple(0.16f, 0.96f, baseR * 0.88f),
                        Triple(0.84f, 0.95f, baseR * 1.10f),
                        Triple(0.92f, 0.93f, baseR * 0.95f),
                        Triple(0.07f, 0.85f, baseR * 0.65f * mossRatio),
                        Triple(0.91f, 0.82f, baseR * 0.62f * mossRatio)
                    )
                    patches.forEach { (fx, fy, radius) ->
                        val c = Offset(w * fx, h * fy)
                        drawCircle(
                            color = MemorialAndCreationPalettes.MossDeep.copy(alpha = 0.78f),
                            radius = radius,
                            center = c
                        )
                        drawCircle(
                            color = MemorialAndCreationPalettes.MossFresh.copy(alpha = 0.82f),
                            radius = radius * 0.66f,
                            center = Offset(c.x + radius * 0.14f, c.y - radius * 0.16f)
                        )
                    }
                    if (mossRatio >= 0.45f) {
                        val edgeMoss = Offset(w * 0.75f, h * 0.16f)
                        drawCircle(
                            color = MemorialAndCreationPalettes.MossTip.copy(alpha = 0.65f * mossRatio),
                            radius = 6.dp.toPx() * mossRatio,
                            center = edgeMoss
                        )
                    }
                }
            }
        }
}

/**
 * Engraved serif chisel text effect with subtle light-catch bevel and crisp accessible contrast.
 */
@Composable
fun EngravedStoneText(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    fontWeight: FontWeight = FontWeight.Bold,
    fontStyle: FontStyle = FontStyle.Normal,
    maxLines: Int = Int.MAX_VALUE
) {
    val tokens = MaishaKitTheme.tokens
    val bevelColor = if (tokens.isDark) {
        MemorialAndCreationPalettes.StoneBevelHighlight.copy(alpha = 0.16f)
    } else {
        MemorialAndCreationPalettes.StoneBevelHighlight.copy(alpha = 0.72f)
    }
    Box(modifier = modifier) {
        Text(
            text = text,
            style = style.copy(fontFamily = FontFamily.Serif),
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            color = bevelColor,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .offset(y = 0.9.dp)
                .clearAndSetSemantics {}
        )
        Text(
            text = text,
            style = style.copy(fontFamily = FontFamily.Serif),
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Bottom memorial ground strip varying flowers, grass, and flickering candle by [deathCause] and [ageAtDeath].
 */
@Composable
fun TombstoneSurroundingsPlinth(
    deathCause: DeathCause,
    ageAtDeath: Int,
    yearsSinceDeath: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val candleFlicker = if (!skipMotion) {
        val transition = rememberInfiniteTransition(label = "memorialCandle")
        val anim by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "candleFlicker"
        )
        anim
    } else {
        1f
    }

    val isYoungLife = ageAtDeath < 35
    val flowerCount = when {
        isYoungLife -> 7
        deathCause == DeathCause.OLD_AGE -> 5
        deathCause == DeathCause.ILLNESS -> 4
        deathCause == DeathCause.HEALTH_FAILURE -> 3
        else -> 2
    }
    val showCandle = deathCause != DeathCause.ACCIDENT || !isYoungLife
    val waxColor = if (tokens.isDark) {
        MemorialAndCreationPalettes.CandleWaxDark
    } else {
        MemorialAndCreationPalettes.CandleWaxLight
    }
    val cd = stringResource(R.string.tombstone_moss_age_cd_fmt, yearsSinceDeath.coerceAtLeast(0))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .semantics { contentDescription = cd }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val grassPath = Path()
                val candleX = w * 0.86f
                val flamePath = Path()
                val flowerColors = listOf(
                    MemorialAndCreationPalettes.MemorialPetalRose,
                    MemorialAndCreationPalettes.MemorialPetalLavender,
                    MemorialAndCreationPalettes.MemorialPetalGold
                )

                onDrawBehind {
                    // Ground turf plinth strip
                    drawRoundRect(
                        color = MemorialAndCreationPalettes.MemorialGrassDeep.copy(alpha = 0.28f),
                        topLeft = Offset(0f, h * 0.72f),
                        size = Size(w, h * 0.28f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    // Grass blades across plinth
                    val tuftCount = 14
                    for (i in 0 until tuftCount) {
                        val bx = w * (0.04f + (i.toFloat() / tuftCount) * 0.78f)
                        val bladeH = 8.dp.toPx() + (i % 3) * 2.5.dp.toPx()
                        grassPath.reset()
                        grassPath.moveTo(bx, h * 0.86f)
                        grassPath.quadraticTo(bx - 3.dp.toPx(), h * 0.86f - bladeH * 0.6f, bx - 5.dp.toPx(), h * 0.86f - bladeH)
                        drawPath(
                            grassPath,
                            color = MemorialAndCreationPalettes.MemorialGrassBlade,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Wildflowers (abundant for a young life)
                    for (f in 0 until flowerCount) {
                        val fx = w * (0.10f + f * (0.64f / flowerCount.coerceAtLeast(1)))
                        val fy = h * (0.48f + (f % 2) * 0.08f)
                        drawLine(
                            color = MemorialAndCreationPalettes.MemorialGrassDeep,
                            start = Offset(fx, h * 0.86f),
                            end = Offset(fx, fy),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val petalC = flowerColors[(f + ageAtDeath) % flowerColors.size]
                        for (p in 0..3) {
                            val angle = p * 90.0
                            val rad = Math.toRadians(angle)
                            drawCircle(
                                color = petalC,
                                radius = 2.6.dp.toPx(),
                                center = Offset(
                                    fx + kotlin.math.cos(rad).toFloat() * 3.dp.toPx(),
                                    fy + kotlin.math.sin(rad).toFloat() * 3.dp.toPx()
                                )
                            )
                        }
                        drawCircle(
                            color = MemorialAndCreationPalettes.CandleFlameCore,
                            radius = 1.8.dp.toPx(),
                            center = Offset(fx, fy)
                        )
                    }
                    // Flickering candle at pedestal corner
                    if (showCandle) {
                        drawRoundRect(
                            color = waxColor,
                            topLeft = Offset(candleX - 3.5.dp.toPx(), h * 0.48f),
                            size = Size(7.dp.toPx(), h * 0.40f),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                        val fScale = candleFlicker
                        drawCircle(
                            color = MemorialAndCreationPalettes.CandleFlameOuter.copy(alpha = 0.22f * fScale),
                            radius = 10.dp.toPx() * fScale,
                            center = Offset(candleX, h * 0.34f)
                        )
                        flamePath.reset()
                        flamePath.moveTo(candleX, h * 0.46f - 10.dp.toPx() * fScale)
                        flamePath.cubicTo(
                            candleX + 4.dp.toPx(), h * 0.38f,
                            candleX + 3.5.dp.toPx(), h * 0.47f,
                            candleX, h * 0.48f
                        )
                        flamePath.cubicTo(
                            candleX - 3.5.dp.toPx(), h * 0.47f,
                            candleX - 4.dp.toPx(), h * 0.38f,
                            candleX, h * 0.46f - 10.dp.toPx() * fScale
                        )
                        flamePath.close()
                        drawPath(flamePath, MemorialAndCreationPalettes.CandleFlameOuter)
                        drawCircle(
                            color = MemorialAndCreationPalettes.CandleFlameCore,
                            radius = 1.8.dp.toPx(),
                            center = Offset(candleX, h * 0.42f)
                        )
                    }
                }
            }
    )
}

/**
 * Hospital newborn wristband strip + optional perforation detail for Birth Announcement Creation.
 */
@Composable
fun HospitalWristbandStrip(
    birthYear: Int,
    modifier: Modifier = Modifier
) {
    val label = stringResource(R.string.birth_wristband_tag_fmt, birthYear)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MemorialAndCreationPalettes.WristbandTeal)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(MemorialAndCreationPalettes.WristbandInk.copy(alpha = 0.55f))
                )
            }
        }
        Text(
            text = label,
            style = TabularFigures.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            ),
            color = MemorialAndCreationPalettes.WristbandInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .width(if (idx % 2 == 0) 2.dp else 4.dp)
                        .height(10.dp)
                        .background(MemorialAndCreationPalettes.WristbandInk.copy(alpha = 0.85f))
                )
            }
        }
    }
}

/**
 * Tilted inked "BORN IN COUNTRY" official stamp badge.
 */
@Composable
fun BornInCountryStamp(
    countryName: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val stampText = stringResource(R.string.birth_stamp_born_in_fmt, countryName.uppercase())
    val stampColor = if (tokens.isDark) tokens.warm.accent else MemorialAndCreationPalettes.BirthStampInk
    Surface(
        modifier = modifier.graphicsLayer { rotationZ = -4.5f },
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, stampColor.copy(alpha = 0.88f))
    ) {
        Box(
            modifier = Modifier
                .padding(2.dp)
                .border(0.75.dp, stampColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = stampText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp
                ),
                color = stampColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Quilted pastel baby-blanket pattern backdrop framing the infant portrait in Character Creation.
 */
@Composable
fun BabyBlanketPortraitFrame(
    size: Dp,
    onClick: () -> Unit,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val stripeColor = MemorialAndCreationPalettes.BlanketWeaveTint.copy(alpha = if (tokens.isDark) 0.16f else 0.24f)
    val stitchColor = tokens.surfaceElevated.copy(alpha = 0.55f)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.warm.container.copy(alpha = 0.8f))
            .drawBehind {
                val step = 12.dp.toPx()
                var x = 0f
                while (x < this.size.width) {
                    drawLine(stripeColor, Offset(x, 0f), Offset(x, this.size.height), strokeWidth = 5.dp.toPx())
                    x += step * 2f
                }
                var y = 0f
                while (y < this.size.height) {
                    drawLine(stripeColor, Offset(0f, y), Offset(this.size.width, y), strokeWidth = 5.dp.toPx())
                    y += step * 2f
                }
                drawRoundRect(
                    color = stitchColor,
                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                    size = Size(this.size.width - 6.dp.toPx(), this.size.height - 6.dp.toPx()),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                )
            }
            .border(2.dp, tokens.warm.accent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(tokens.surfaceElevated)
                .border(2.dp, tokens.warm.border, CircleShape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Interactive flip-to-reveal trait card for [CharacterCreationScreen].
 */
@Composable
fun CreationTraitFlipCard(
    traitId: String,
    isFlipped: Boolean,
    onToggleFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val rotationDeg by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = if (skipMotion) {
            snap()
        } else {
            tween(durationMillis = 360, easing = FastOutSlowInEasing)
        },
        label = "traitFlipY"
    )
    val traitName = TraitUiHelper.traitDisplayName(traitId)
    val traitDesc = TraitUiHelper.traitDescription(traitId)
    val traitTone = TraitUiHelper.traitTone(traitId)
    val traitColors = tokens.resolve(traitTone)
    val showingBack = rotationDeg > 90f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                rotationY = rotationDeg
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleFlip)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(12.dp),
        color = if (showingBack) traitColors.container else tokens.surfaceElevated,
        border = BorderStroke(1.2.dp, traitColors.border)
    ) {
        if (!showingBack) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(traitColors.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TraitUiHelper.traitIcon(traitId),
                        contentDescription = null,
                        tint = traitColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = traitName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.creation_trait_tap_flip),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = traitName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = traitColors.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.creation_trait_tap_back),
                        style = MaterialTheme.typography.labelSmall,
                        color = traitColors.onContainer.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
                Text(
                    text = traitDesc.ifBlank { traitName },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Polaroid print frame with masking tape strip across top center and black mourning corner ribbon for deceased lives.
 */
@Composable
fun PolaroidSlotFrame(
    isAlive: Boolean,
    modifier: Modifier = Modifier,
    frameTiltDegrees: Float = -1.6f,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val effectiveTilt = if (skipMotion) 0f else frameTiltDegrees
    val paperBg = if (tokens.isDark) {
        MemorialAndCreationPalettes.PolaroidPaperDark
    } else {
        MemorialAndCreationPalettes.PolaroidPaperLight
    }
    val cdDeceased = stringResource(R.string.slot_polaroid_deceased_cd)

    Box(
        modifier = modifier
            .padding(top = 6.dp)
            .graphicsLayer { rotationZ = effectiveTilt }
            .then(if (!isAlive) Modifier.semantics { contentDescription = cdDeceased } else Modifier),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = paperBg,
            border = BorderStroke(1.dp, tokens.outlineStrong.copy(alpha = 0.45f)),
            shadowElevation = if (LocalPerformanceTier.current == PerformanceTier.LOW) 0.dp else 3.dp
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .drawWithCache {
                            val monoPaint = if (!isAlive) {
                                Paint().apply {
                                    colorFilter = ColorFilter.colorMatrix(
                                        ColorMatrix().apply { setToSaturation(0.16f) }
                                    )
                                }
                            } else {
                                null
                            }
                            val photoRect = Rect(Offset.Zero, size)
                            onDrawWithContent {
                                if (monoPaint != null) {
                                    drawIntoCanvas { canvas ->
                                        canvas.saveLayer(photoRect, monoPaint)
                                        this@onDrawWithContent.drawContent()
                                        canvas.restore()
                                    }
                                } else {
                                    drawContent()
                                }
                            }
                        }
                        .alpha(if (isAlive) 1f else 0.78f),
                    contentAlignment = Alignment.Center,
                    content = content
                )
                // Black corner mourning ribbon across top-right corner of deceased snapshots
                if (!isAlive) {
                    Canvas(
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.TopEnd)
                    ) {
                        val ribbon = Path().apply {
                            moveTo(size.width * 0.25f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height * 0.75f)
                            close()
                        }
                        drawPath(ribbon, MemorialAndCreationPalettes.DeceasedRibbonBlack)
                        drawLine(
                            color = MemorialAndCreationPalettes.DeceasedRibbonEdge,
                            start = Offset(size.width * 0.25f, 0f),
                            end = Offset(size.width, size.height * 0.75f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
        }
        // Angled translucent masking tape strip holding Polaroid to cork/canvas
        Box(
            modifier = Modifier
                .offset(y = (-5).dp)
                .width(26.dp)
                .height(9.dp)
                .graphicsLayer { rotationZ = 3f }
                .clip(RoundedCornerShape(2.dp))
                .background(MemorialAndCreationPalettes.PolaroidTapeAmber.copy(alpha = 0.62f))
                .border(0.5.dp, MemorialAndCreationPalettes.PolaroidTapeAmber.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
        )
    }
}

/**
 * Heraldic shield badge showing dynasty generation count on Slot Cards & Share headers.
 */
@Composable
fun CrestGenerationBadge(
    generationNumber: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val gen = generationNumber.coerceAtLeast(1)
    val label = stringResource(R.string.format_generation_short, gen)
    val cd = stringResource(R.string.slot_crest_gen_cd_fmt, gen)

    Box(
        modifier = modifier
            .heightIn(min = 24.dp)
            .semantics { contentDescription = cd }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val shield = Path().apply {
                    moveTo(2.dp.toPx(), 2.dp.toPx())
                    lineTo(w - 2.dp.toPx(), 2.dp.toPx())
                    lineTo(w - 2.dp.toPx(), h * 0.64f)
                    lineTo(w * 0.5f, h - 1.dp.toPx())
                    lineTo(2.dp.toPx(), h * 0.64f)
                    close()
                }
                val bg = tokens.warm.container
                val rim = PeopleCareerVisualPalettes.HeirCrownGold
                val stroke = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(shield, bg)
                    drawPath(shield, rim, style = stroke)
                }
            }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TabularFigures.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = tokens.warm.onContainer,
            maxLines = 1
        )
    }
}
