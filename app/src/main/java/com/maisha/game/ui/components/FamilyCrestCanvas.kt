package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrestCharge
import com.maisha.game.data.model.CrestDivision
import com.maisha.game.data.model.CrestShieldShape
import com.maisha.game.data.model.FamilyCrestSpec
import com.maisha.game.domain.FamilyCrestResolver
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@StringRes
fun crestTierLabelRes(tier: Int): Int = when (tier) {
    1 -> R.string.crest_tier_1
    2 -> R.string.crest_tier_2
    3 -> R.string.crest_tier_3
    4 -> R.string.crest_tier_4
    else -> R.string.crest_tier_5
}

/**
 * Deterministic Canvas vector heraldic shield that evolves over generations.
 * All [Path] instances and coordinates are cached inside [drawWithCache] so scrolling
 * and share-card offscreen renders incur zero per-frame allocations.
 */
@Composable
fun FamilyCrestCanvas(
    spec: FamilyCrestSpec,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    val tierLabel = stringResource(crestTierLabelRes(spec.evolutionTier))
    val cd = stringResource(R.string.crest_cd_fmt, spec.surname, spec.generationCount, tierLabel)
    val primaryCol = Color(spec.primaryColorArgb)
    val secondaryCol = Color(spec.secondaryColorArgb)
    val goldCol = Color(spec.accentGoldArgb)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val padX = w * 0.14f
                val topY = if (spec.evolutionTier >= 4) h * 0.21f else h * 0.12f
                val bottomY = h * 0.90f
                val cx = w * 0.5f
                val shieldW = w - padX * 2f
                val shieldH = bottomY - topY

                val shieldPath = buildShieldPath(spec.shieldShape, padX, topY, shieldW, shieldH, cx, bottomY)
                val halfLeftPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(cx, 0f)
                    lineTo(cx, h)
                    lineTo(0f, h)
                    close()
                }
                val chevronPath = Path().apply {
                    moveTo(padX, bottomY - shieldH * 0.18f)
                    lineTo(cx, topY + shieldH * 0.34f)
                    lineTo(padX + shieldW, bottomY - shieldH * 0.18f)
                    lineTo(padX + shieldW, bottomY)
                    lineTo(padX, bottomY)
                    close()
                }
                val quarterTL = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(cx, 0f)
                    lineTo(cx, topY + shieldH * 0.48f)
                    lineTo(0f, topY + shieldH * 0.48f)
                    close()
                }
                val quarterBR = Path().apply {
                    moveTo(cx, topY + shieldH * 0.48f)
                    lineTo(w, topY + shieldH * 0.48f)
                    lineTo(w, h)
                    lineTo(cx, h)
                    close()
                }
                val saltirePath1 = Path().apply {
                    moveTo(padX - w * 0.04f, topY)
                    lineTo(padX + w * 0.14f, topY)
                    lineTo(padX + shieldW + w * 0.04f, bottomY)
                    lineTo(padX + shieldW - w * 0.14f, bottomY)
                    close()
                }
                val saltirePath2 = Path().apply {
                    moveTo(padX + shieldW - w * 0.14f, topY)
                    lineTo(padX + shieldW + w * 0.04f, topY)
                    lineTo(padX + w * 0.14f, bottomY)
                    lineTo(padX - w * 0.04f, bottomY)
                    close()
                }
                val bandedTopPath = Path().apply {
                    moveTo(padX, topY + shieldH * 0.28f)
                    lineTo(padX + shieldW, topY + shieldH * 0.28f)
                    lineTo(padX + shieldW, topY + shieldH * 0.50f)
                    lineTo(padX, topY + shieldH * 0.50f)
                    close()
                }
                val crownPath = if (spec.evolutionTier >= 4) {
                    val crownBaseY = topY - h * 0.02f
                    val crownPeakY = h * 0.04f
                    Path().apply {
                        moveTo(cx - shieldW * 0.24f, crownBaseY)
                        lineTo(cx - shieldW * 0.28f, crownPeakY + h * 0.04f)
                        lineTo(cx - shieldW * 0.12f, crownBaseY - h * 0.06f)
                        lineTo(cx, crownPeakY)
                        lineTo(cx + shieldW * 0.12f, crownBaseY - h * 0.06f)
                        lineTo(cx + shieldW * 0.28f, crownPeakY + h * 0.04f)
                        lineTo(cx + shieldW * 0.24f, crownBaseY)
                        close()
                    }
                } else null

                val starPath = if (spec.evolutionTier >= 3) {
                    buildStarPath(cx, topY + shieldH * 0.20f, w * 0.055f, w * 0.024f, points = 5)
                } else null

                val chargeCenter = Offset(
                    cx,
                    if (spec.secondaryCharge != null) topY + shieldH * 0.40f else topY + shieldH * 0.48f
                )
                val chargeRadius = shieldW * (if (spec.secondaryCharge != null) 0.22f else 0.26f)
                val primaryChargePath = buildChargePath(spec.primaryCharge, chargeCenter, chargeRadius)
                val secondaryChargePath = spec.secondaryCharge?.let { charge ->
                    buildChargePath(
                        charge = charge,
                        center = Offset(cx, topY + shieldH * 0.72f),
                        radius = shieldW * 0.14f
                    )
                }

                val borderStroke = Stroke(
                    width = (w * 0.038f).coerceAtLeast(1.8f),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )
                val innerTrimStroke = Stroke(width = (w * 0.016f).coerceAtLeast(1f))
                val chargeStroke = Stroke(
                    width = (w * 0.026f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                onDrawBehind {
                    // Subtle tier-5 sovereign aura behind shield
                    if (spec.evolutionTier >= 5) {
                        drawCircle(
                            color = goldCol.copy(alpha = 0.20f),
                            radius = w * 0.46f,
                            center = Offset(cx, topY + shieldH * 0.46f)
                        )
                    }

                    // Crown emblem (Tier 4+)
                    crownPath?.let { path ->
                        drawPath(path = path, color = goldCol)
                    }

                    // Shield fill + heraldic division clipped to shield silhouette
                    clipPath(shieldPath) {
                        drawPath(path = shieldPath, color = primaryCol)
                        when (spec.division) {
                            CrestDivision.PER_PALE -> drawPath(path = halfLeftPath, color = secondaryCol)
                            CrestDivision.CHEVRON -> drawPath(path = chevronPath, color = secondaryCol)
                            CrestDivision.QUARTERED -> {
                                drawPath(path = quarterTL, color = secondaryCol)
                                drawPath(path = quarterBR, color = secondaryCol)
                            }
                            CrestDivision.SALTIRE -> {
                                drawPath(path = saltirePath1, color = secondaryCol)
                                drawPath(path = saltirePath2, color = secondaryCol)
                            }
                            CrestDivision.BANDED -> {
                                drawPath(path = bandedTopPath, color = secondaryCol)
                            }
                        }
                        if (spec.evolutionTier >= 2) {
                            drawLine(
                                color = goldCol.copy(alpha = 0.28f),
                                start = Offset(padX, topY + shieldH * 0.18f),
                                end = Offset(padX + shieldW, topY + shieldH * 0.18f),
                                strokeWidth = innerTrimStroke.width
                            )
                        }
                    }

                    // Shield metallic outer rim (+ Tier 2+ inner trim)
                    drawPath(path = shieldPath, color = goldCol, style = borderStroke)

                    // Tier 3+ honor star above primary charge
                    starPath?.let { path ->
                        drawPath(path = path, color = goldCol)
                    }

                    // Primary Heraldic Charge
                    drawCharge(
                        charge = spec.primaryCharge,
                        path = primaryChargePath,
                        center = chargeCenter,
                        radius = chargeRadius,
                        color = goldCol,
                        stroke = chargeStroke
                    )

                    // Tier 2+ Secondary Trait Charge
                    if (spec.secondaryCharge != null && secondaryChargePath != null) {
                        drawCharge(
                            charge = spec.secondaryCharge,
                            path = secondaryChargePath,
                            center = Offset(cx, topY + shieldH * 0.72f),
                            radius = shieldW * 0.14f,
                            color = Color.White.copy(alpha = 0.92f),
                            stroke = chargeStroke
                        )
                    }

                    // Tier 2+ laurel dots on lower flanks (1 dot per extra tier)
                    val dotCount = (spec.evolutionTier - 1).coerceIn(0, 4)
                    for (i in 0 until dotCount) {
                        val yDot = topY + shieldH * (0.28f + i * 0.13f)
                        drawCircle(goldCol, radius = w * 0.022f, center = Offset(padX * 0.55f, yDot))
                        drawCircle(goldCol, radius = w * 0.022f, center = Offset(w - padX * 0.55f, yDot))
                    }
                }
            }
    )
}

/**
 * Full-width heraldry card combining [FamilyCrestCanvas], House name, evolution tier, and generation badge.
 */
@Composable
fun FamilyCrestHeaderCard(
    character: Character,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val spec = remember(
        character.name,
        character.traits,
        character.generationNumber,
        character.ancestryHistory
    ) {
        FamilyCrestResolver.resolveForCharacter(character)
    }
    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.WARM
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FamilyCrestCanvas(spec = spec, size = 76.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.crest_title_fmt, spec.surname),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = LocalMaishaFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.crest_subtitle_fmt,
                        stringResource(crestTierLabelRes(spec.evolutionTier))
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.padding(top = 2.dp))
                StatusPill(
                    label = stringResource(R.string.format_generation_short, spec.generationCount),
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.HeirCrown
                )
            }
        }
    }
}

private fun DrawScope.drawCharge(
    charge: CrestCharge,
    path: Path,
    center: Offset,
    radius: Float,
    color: Color,
    stroke: Stroke
) {
    when (charge) {
        CrestCharge.NORTH_STAR, CrestCharge.CROWN_LION -> drawPath(path = path, color = color)
        CrestCharge.COMPASS -> {
            drawCircle(color = color, radius = radius * 0.78f, center = center, style = stroke)
            drawPath(path = path, color = color)
        }
        CrestCharge.STAR_BOOK -> {
            drawPath(path = path, color = color.copy(alpha = 0.25f))
            drawPath(path = path, color = color, style = stroke)
            drawLine(
                color = color,
                start = Offset(center.x, center.y - radius * 0.55f),
                end = Offset(center.x, center.y + radius * 0.55f),
                strokeWidth = stroke.width
            )
        }
        CrestCharge.OLIVE_BRANCH, CrestCharge.WHEAT_SHEAF -> {
            drawPath(path = path, color = color, style = stroke)
            drawCircle(color = color, radius = radius * 0.14f, center = Offset(center.x, center.y - radius * 0.55f))
        }
    }
}

private fun buildShieldPath(
    shape: CrestShieldShape,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    cx: Float,
    bottom: Float
): Path = Path().apply {
    val right = left + width
    when (shape) {
        CrestShieldShape.HEATER -> {
            moveTo(left, top)
            lineTo(right, top)
            lineTo(right, top + height * 0.50f)
            quadraticTo(right - width * 0.08f, top + height * 0.84f, cx, bottom)
            quadraticTo(left + width * 0.08f, top + height * 0.84f, left, top + height * 0.50f)
            close()
        }
        CrestShieldShape.CLASSIC -> {
            moveTo(left + width * 0.08f, top + height * 0.08f)
            quadraticTo(cx, top - height * 0.04f, right - width * 0.08f, top + height * 0.08f)
            lineTo(right - width * 0.04f, top + height * 0.38f)
            lineTo(cx, bottom)
            lineTo(left + width * 0.04f, top + height * 0.38f)
            close()
        }
        CrestShieldShape.ROUNDEL -> {
            moveTo(left, top + height * 0.04f)
            lineTo(right, top + height * 0.04f)
            lineTo(right, top + height * 0.52f)
            cubicTo(right, bottom, left, bottom, left, top + height * 0.52f)
            close()
        }
        CrestShieldShape.DIAMOND -> {
            moveTo(cx, top)
            lineTo(right, top + height * 0.45f)
            lineTo(cx, bottom)
            lineTo(left, top + height * 0.45f)
            close()
        }
    }
}

private fun buildChargePath(charge: CrestCharge, center: Offset, radius: Float): Path = when (charge) {
    CrestCharge.NORTH_STAR -> buildStarPath(center.x, center.y, radius, radius * 0.42f, points = 4)
    CrestCharge.COMPASS -> buildStarPath(center.x, center.y, radius * 0.85f, radius * 0.25f, points = 4)
    CrestCharge.CROWN_LION -> Path().apply {
        moveTo(center.x - radius * 0.85f, center.y + radius * 0.45f)
        lineTo(center.x - radius * 0.92f, center.y - radius * 0.35f)
        lineTo(center.x - radius * 0.35f, center.y + radius * 0.02f)
        lineTo(center.x, center.y - radius * 0.62f)
        lineTo(center.x + radius * 0.35f, center.y + radius * 0.02f)
        lineTo(center.x + radius * 0.92f, center.y - radius * 0.35f)
        lineTo(center.x + radius * 0.85f, center.y + radius * 0.45f)
        close()
    }
    CrestCharge.STAR_BOOK -> Path().apply {
        moveTo(center.x - radius * 0.9f, center.y - radius * 0.55f)
        lineTo(center.x, center.y - radius * 0.35f)
        lineTo(center.x + radius * 0.9f, center.y - radius * 0.55f)
        lineTo(center.x + radius * 0.9f, center.y + radius * 0.55f)
        lineTo(center.x, center.y + radius * 0.38f)
        lineTo(center.x - radius * 0.9f, center.y + radius * 0.55f)
        close()
    }
    CrestCharge.OLIVE_BRANCH -> Path().apply {
        moveTo(center.x, center.y + radius * 0.72f)
        quadraticTo(center.x - radius * 0.15f, center.y, center.x, center.y - radius * 0.65f)
        moveTo(center.x, center.y + radius * 0.25f)
        lineTo(center.x - radius * 0.58f, center.y - radius * 0.05f)
        moveTo(center.x, center.y + radius * 0.25f)
        lineTo(center.x + radius * 0.58f, center.y - radius * 0.05f)
        moveTo(center.x, center.y - radius * 0.15f)
        lineTo(center.x - radius * 0.45f, center.y - radius * 0.42f)
        moveTo(center.x, center.y - radius * 0.15f)
        lineTo(center.x + radius * 0.45f, center.y - radius * 0.42f)
    }
    CrestCharge.WHEAT_SHEAF -> Path().apply {
        moveTo(center.x, center.y + radius * 0.75f)
        lineTo(center.x, center.y - radius * 0.65f)
        moveTo(center.x, center.y + radius * 0.38f)
        lineTo(center.x - radius * 0.52f, center.y - radius * 0.45f)
        moveTo(center.x, center.y + radius * 0.38f)
        lineTo(center.x + radius * 0.52f, center.y - radius * 0.45f)
        moveTo(center.x - radius * 0.30f, center.y + radius * 0.12f)
        lineTo(center.x + radius * 0.30f, center.y + radius * 0.12f)
    }
}

private fun buildStarPath(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    points: Int
): Path = Path().apply {
    val totalSteps = points * 2
    for (i in 0 until totalSteps) {
        val r = if (i % 2 == 0) outerR else innerR
        val angleRad = -PI / 2.0 + (i * PI / points)
        val x = cx + (r * cos(angleRad)).toFloat()
        val y = cy + (r * sin(angleRad)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
