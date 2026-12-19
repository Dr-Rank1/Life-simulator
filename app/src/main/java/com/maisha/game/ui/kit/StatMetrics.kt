package com.maisha.game.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.rememberShouldRunIdleAnimation
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.collections.immutable.ImmutableList

/**
 * Resolves the semantic [Tone] for a 0..100 stat reading using Maisha threshold bands.
 * When [invertPolarity] is true (e.g., Stress or Heat), lower values resolve as [Tone.POSITIVE].
 */
fun statThresholdTone(value: Int, invertPolarity: Boolean = false): Tone {
    val clamped = value.coerceIn(0, 100)
    return if (!invertPolarity) {
        when {
            clamped >= 70 -> Tone.POSITIVE
            clamped >= 40 -> Tone.WARNING
            else -> Tone.DANGER
        }
    } else {
        when {
            clamped <= 30 -> Tone.POSITIVE
            clamped <= 65 -> Tone.WARNING
            else -> Tone.DANGER
        }
    }
}

/**
 * Returns the localized qualitative TalkBack/colour-blind condition word for a 0..100 stat reading
 * (e.g. `"good"` / `"fair"` / `"low"`, or `"calm"` / `"elevated"` / `"high"` when inverted).
 */
@Composable
fun statConditionLabel(
    value: Int,
    invertPolarity: Boolean = false,
    toneOverride: Tone? = null
): String {
    val resolvedTone = toneOverride ?: statThresholdTone(value.coerceIn(0, 100), invertPolarity)
    val labelRes = if (!invertPolarity) {
        when (resolvedTone) {
            Tone.POSITIVE -> R.string.kit_stat_condition_good
            Tone.WARNING -> R.string.kit_stat_condition_fair
            Tone.DANGER -> R.string.kit_stat_condition_low
            else -> R.string.kit_stat_condition_fair
        }
    } else {
        when (resolvedTone) {
            Tone.POSITIVE -> R.string.kit_stat_condition_calm
            Tone.WARNING -> R.string.kit_stat_condition_elevated
            Tone.DANGER -> R.string.kit_stat_condition_high
            else -> R.string.kit_stat_condition_elevated
        }
    }
    return stringResource(labelRes)
}

/**
 * Immutable data payload for rendering one orb inside [StatOrbRow].
 */
@Immutable
data class StatOrbData(
    val id: String,
    val label: String,
    val value: Int,
    val icon: ImageVector,
    val delta: Int = 0,
    val previousYearDelta: Int = 0,
    val invertPolarity: Boolean = false,
    val animateWave: Boolean = false,
    val onClick: (() -> Unit)? = null,
    val floatingDeltaOverlay: (@Composable BoxScope.() -> Unit)? = null
)

/**
 * Enamel glass sphere stat gauge displaying a radial dome gradient, rim highlight, liquid fill
 * level with optional gentle wave motion (~30 fps on hero only; static horizontal fill on Low tier
 * and list surfaces), threshold color ramp, duotone icon, and tabular Fredoka numeral (`tnum`).
 *
 * Excellence (`>= 85`, or `<= 15` when inverted) emits a soft outer halo glow; critical readings
 * (`< 25`, or `> 75` when inverted) show a slow red warning pulse (static ring under Reduce motion).
 *
 * Uses `drawWithCache` + pre-allocated `Path` translations so DrawScope allocates zero objects per frame.
 */
@Composable
fun StatOrb(
    label: String,
    value: Int,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    delta: Int = 0,
    previousYearDelta: Int = 0,
    invertPolarity: Boolean = false,
    tone: Tone? = null,
    size: Dp = 54.dp,
    animateWave: Boolean = false,
    onClick: (() -> Unit)? = null,
    floatingDeltaOverlay: (@Composable BoxScope.() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val tier = LocalPerformanceTier.current
    val staticMode = reducedMotion || tier == PerformanceTier.LOW
    val clamped = value.coerceIn(0, 100)
    val resolvedTone = tone ?: statThresholdTone(clamped, invertPolarity)
    val toneColors = tokens.resolve(resolvedTone)

    val isHighExcellence = (!invertPolarity && clamped >= 85) || (invertPolarity && clamped <= 15)
    val isCriticalLow = (!invertPolarity && clamped < 25) || (invertPolarity && clamped > 75)

    val animatedValue by animateIntAsState(
        targetValue = clamped,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_STANDARD_MS,
            reducedMotion = reducedMotion
        ),
        label = "statOrbValue"
    )
    val animatedLevel by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_EMPHASIS_MS,
            reducedMotion = reducedMotion
        ),
        label = "statOrbLevel"
    )

    val waveIdleAllowed = if (animateWave && !staticMode) {
        rememberShouldRunIdleAnimation(layerKey = "stat_orb_liquid_wave")
    } else {
        false
    }
    val pulseIdleAllowed = if (isCriticalLow && !staticMode) {
        rememberShouldRunIdleAnimation(layerKey = "stat_orb_critical_pulse")
    } else {
        false
    }

    val wavePhaseState: State<Float>? = if (waveIdleAllowed) {
        val transition = rememberInfiniteTransition(label = "statOrbWave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        )
    } else {
        null
    }

    val criticalPulseState: State<Float>? = if (pulseIdleAllowed) {
        val transition = rememberInfiniteTransition(label = "statOrbPulse")
        transition.animateFloat(
            initialValue = 0.36f,
            targetValue = 0.94f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "criticalRingAlpha"
        )
    } else {
        null
    }

    val formattedDelta = if (delta > 0) "+$delta" else "$delta"
    val conditionLabel = statConditionLabel(clamped, invertPolarity, resolvedTone)
    val orbCd = if (delta != 0) {
        stringResource(R.string.kit_stat_orb_delta_cd_v2_fmt, label, clamped, conditionLabel, formattedDelta)
    } else {
        stringResource(R.string.kit_stat_orb_cd_v2_fmt, label, clamped, conditionLabel)
    }
    val deltaTone = if (delta == 0) {
        Tone.NEUTRAL
    } else if ((!invertPolarity && delta > 0) || (invertPolarity && delta < 0)) {
        Tone.POSITIVE
    } else {
        Tone.DANGER
    }
    val deltaColors = tokens.resolve(deltaTone)

    val baseFillColor = if (invertPolarity) {
        lerp(tokens.surfaceSunken, toneColors.accent, 0.25f)
    } else {
        tokens.surfaceSunken
    }
    val liquidTopColor = lerp(toneColors.accent, Color.White, if (tokens.isDark) 0.14f else 0.18f)
    val liquidBottomColor = lerp(toneColors.accent, Color.Black, if (tokens.isDark) 0.26f else 0.18f)
    val rimHighlightColor = Color.White.copy(alpha = if (tokens.isDark) 0.26f else 0.54f)
    val centerScrimColor = tokens.surface.copy(alpha = if (tokens.isDark) 0.84f else 0.86f)
    val centerEdgeColor = tokens.surface.copy(alpha = 0f)
    val outerTrackColor = tokens.hairline
    val criticalRingColor = tokens.danger.accent
    val highlightGlowColor = toneColors.accent

    val clickableMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(clickableMod)
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                if (onClick != null) role = Role.Button
                contentDescription = orbCd
            }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val strokeWidth = 2.25.dp.toPx()
                        val ringInset = strokeWidth / 2f + 1.5.dp.toPx()
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        val sphereRadius = ((minOf(this.size.width, this.size.height) / 2f) - ringInset - 1.dp.toPx())
                            .coerceAtLeast(8f)
                        val diameter = sphereRadius * 2f

                        val circlePath = Path().apply {
                            addOval(
                                Rect(
                                    left = center.x - sphereRadius,
                                    top = center.y - sphereRadius,
                                    right = center.x + sphereRadius,
                                    bottom = center.y + sphereRadius
                                )
                            )
                        }

                        val amplitude = if (clamped in 6..94) sphereRadius * 0.085f else 0f
                        val steps = 36
                        val totalWidth = diameter * 3f
                        val wavePath = Path().apply {
                            moveTo(-diameter, 0f)
                            for (i in 0..steps) {
                                val t = i.toFloat() / steps
                                val x = -diameter + totalWidth * t
                                val y = sin(t * 3f * 2.0 * PI).toFloat() * amplitude
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            lineTo(totalWidth - diameter, diameter * 1.45f)
                            lineTo(-diameter, diameter * 1.45f)
                            close()
                        }
                        val waveCrestPath = Path().apply {
                            for (i in 0..steps) {
                                val t = i.toFloat() / steps
                                val x = -diameter + totalWidth * t
                                val y = sin(t * 3f * 2.0 * PI).toFloat() * amplitude
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                        }

                        val domeBrush = Brush.radialGradient(
                            colors = listOf(
                                lerp(baseFillColor, Color.White, if (tokens.isDark) 0.08f else 0.25f),
                                baseFillColor,
                                lerp(baseFillColor, Color.Black, if (tokens.isDark) 0.28f else 0.10f)
                            ),
                            center = Offset(center.x - sphereRadius * 0.28f, center.y - sphereRadius * 0.30f),
                            radius = sphereRadius * 1.35f
                        )
                        val liquidBrush = Brush.verticalGradient(
                            colors = listOf(liquidTopColor, toneColors.accent, liquidBottomColor),
                            startY = -amplitude,
                            endY = diameter * 1.05f
                        )
                        val specularBrush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.34f else 0.62f),
                                Color.Transparent
                            ),
                            center = Offset(center.x - sphereRadius * 0.32f, center.y - sphereRadius * 0.42f),
                            radius = sphereRadius * 0.68f
                        )
                        val haloBrush = Brush.radialGradient(
                            colors = listOf(
                                highlightGlowColor.copy(alpha = 0.36f),
                                highlightGlowColor.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = sphereRadius * 1.42f
                        )
                        val centerContrastBrush = Brush.radialGradient(
                            colors = listOf(centerScrimColor, centerScrimColor, centerEdgeColor),
                            center = center,
                            radius = sphereRadius * 0.68f
                        )
                        val crestStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                        val borderStroke = Stroke(width = strokeWidth)
                        val warningStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        val rimInnerRadius = (sphereRadius - 1.25.dp.toPx()).coerceAtLeast(4f)
                        val topArcSize = Size(rimInnerRadius * 2f, rimInnerRadius * 2f)
                        val topArcOffset = Offset(center.x - rimInnerRadius, center.y - rimInnerRadius)

                        onDrawBehind {
                            if (isHighExcellence) {
                                drawCircle(
                                    brush = haloBrush,
                                    radius = sphereRadius * 1.38f,
                                    center = center
                                )
                            } else if (isCriticalLow) {
                                val ringAlpha = criticalPulseState?.value ?: 0.85f
                                drawCircle(
                                    color = criticalRingColor.copy(alpha = ringAlpha),
                                    radius = sphereRadius + 2.2.dp.toPx(),
                                    center = center,
                                    style = warningStroke
                                )
                            }

                            drawCircle(
                                brush = domeBrush,
                                radius = sphereRadius,
                                center = center
                            )

                            val level = animatedLevel.coerceIn(0f, 1f)
                            if (level > 0.005f) {
                                val rawPhase = wavePhaseState?.value ?: 0f
                                val quantized = ((rawPhase * 60f).toInt() / 60f)
                                val shiftX = if (waveIdleAllowed) -quantized * diameter else 0f
                                val topAnchorY = (center.y - sphereRadius) + diameter * (1f - level)
                                clipPath(circlePath) {
                                    translate(left = shiftX, top = topAnchorY) {
                                        drawPath(path = wavePath, brush = liquidBrush)
                                        if (clamped in 5..95) {
                                            drawPath(
                                                path = waveCrestPath,
                                                color = Color.White.copy(alpha = 0.42f),
                                                style = crestStroke
                                            )
                                        }
                                    }
                                }
                            }

                            drawCircle(
                                brush = centerContrastBrush,
                                radius = sphereRadius * 0.68f,
                                center = center
                            )

                            drawCircle(
                                brush = specularBrush,
                                radius = sphereRadius * 0.96f,
                                center = center
                            )
                            drawArc(
                                color = rimHighlightColor,
                                startAngle = 210f,
                                sweepAngle = 120f,
                                useCenter = false,
                                topLeft = topArcOffset,
                                size = topArcSize,
                                style = crestStroke
                            )
                            drawCircle(
                                color = if (isCriticalLow) criticalRingColor.copy(alpha = 0.72f) else outerTrackColor,
                                radius = sphereRadius,
                                center = center,
                                style = borderStroke
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size((size.value * 0.30f).dp)
                                .clip(CircleShape)
                                .background(toneColors.accent.copy(alpha = 0.16f))
                        )
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = toneColors.onContainer,
                            modifier = Modifier.size((size.value * 0.27f).dp)
                        )
                    }
                    val innerDensity = LocalDensity.current
                    val clampedRingDensity = remember(innerDensity) {
                        Density(
                            density = innerDensity.density,
                            fontScale = innerDensity.fontScale.coerceAtMost(1.38f)
                        )
                    }
                    CompositionLocalProvider(LocalDensity provides clampedRingDensity) {
                        Text(
                            text = "$animatedValue",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Black,
                            color = tokens.inkPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = delta != 0 && floatingDeltaOverlay == null,
                enter = if (reducedMotion) fadeIn(snap()) else fadeIn(tween(180)),
                exit = if (reducedMotion) fadeOut(snap()) else fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(deltaColors.accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = formattedDelta,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = deltaColors.onAccent,
                        maxLines = 1
                    )
                }
            }

            if (floatingDeltaOverlay != null) {
                Box(modifier = Modifier.align(Alignment.TopCenter)) {
                    floatingDeltaOverlay()
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (previousYearDelta != 0) {
                val trendGood = (!invertPolarity && previousYearDelta > 0) ||
                    (invertPolarity && previousYearDelta < 0)
                val trendColor = if (trendGood) tokens.positive.accent else tokens.danger.accent
                Text(
                    text = if (previousYearDelta > 0) "\u25B2" else "\u25BC",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    fontWeight = FontWeight.Bold,
                    color = trendColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Balanced horizontal row of [StatOrb] items sized cleanly for `360dp` viewports,
 * wrapping into a 3+2 flow row when font scaling exceeds 1.45x so captions never clip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatOrbRow(
    items: ImmutableList<StatOrbData>,
    modifier: Modifier = Modifier,
    orbSize: Dp = 54.dp
) {
    val isLargeScale = LocalDensity.current.fontScale >= 1.45f
    if (isLargeScale) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            maxItemsInEachRow = 3,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                StatOrb(
                    label = item.label,
                    value = item.value,
                    icon = item.icon,
                    delta = item.delta,
                    previousYearDelta = item.previousYearDelta,
                    invertPolarity = item.invertPolarity,
                    size = orbSize,
                    animateWave = item.animateWave,
                    onClick = item.onClick,
                    floatingDeltaOverlay = item.floatingDeltaOverlay,
                    modifier = Modifier.widthIn(min = 84.dp)
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                StatOrb(
                    label = item.label,
                    value = item.value,
                    icon = item.icon,
                    delta = item.delta,
                    previousYearDelta = item.previousYearDelta,
                    invertPolarity = item.invertPolarity,
                    size = orbSize,
                    animateWave = item.animateWave,
                    onClick = item.onClick,
                    floatingDeltaOverlay = item.floatingDeltaOverlay,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Compact circular ring orb used inside collapsed top bars and goal pills.
 * Draws the semantic threshold ring and center vector glyph with zero DrawScope allocations.
 */
@Composable
fun MiniStatOrb(
    label: String,
    value: Int,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    invertPolarity: Boolean = false,
    tone: Tone? = null,
    size: Dp = 24.dp,
    floatingDeltaOverlay: (@Composable BoxScope.() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val clamped = value.coerceIn(0, 100)
    val resolvedTone = tone ?: statThresholdTone(clamped, invertPolarity)
    val toneColors = tokens.resolve(resolvedTone)
    val trackColor = tokens.surfaceSunken

    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "miniOrbSweep"
    )
    val conditionLabel = statConditionLabel(clamped, invertPolarity, resolvedTone)
    val cd = stringResource(R.string.kit_stat_orb_cd_v2_fmt, label, clamped, conditionLabel)

    Box(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) {
                contentDescription = cd
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val strokeWidth = 2.75.dp.toPx()
                    val strokeStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    val inset = strokeWidth / 2f + 0.5.dp.toPx()
                    val arcTopLeft = Offset(inset, inset)
                    val arcSize = Size(
                        width = (this.size.width - inset * 2f).coerceAtLeast(1f),
                        height = (this.size.height - inset * 2f).coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = strokeStyle
                        )
                        if (animatedSweep > 0.5f) {
                            drawArc(
                                color = toneColors.accent,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = strokeStyle
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size((size.value * 0.46f).dp)
            )
        }

        if (floatingDeltaOverlay != null) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                floatingDeltaOverlay()
            }
        }
    }
}

/**
 * Reusable linear stat progress bar with semantic threshold [Tone], leading vector icon,
 * animated Fredoka tabular percentage readout, and optional delta chip.
 *
 * @param label Metric title.
 * @param value Value clamped to `0..100`.
 * @param icon Metric vector icon.
 * @param delta Optional change indicator (`+5`, `-4`).
 * @param invertPolarity Inverts threshold coloring when lower readings are healthier.
 * @param tone Optional semantic [Tone] override.
 */
@Composable
fun StatBar(
    label: String,
    value: Int,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    delta: Int = 0,
    invertPolarity: Boolean = false,
    tone: Tone? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val clamped = value.coerceIn(0, 100)
    val resolvedTone = tone ?: statThresholdTone(clamped, invertPolarity)
    val toneColors = tokens.resolve(resolvedTone)

    val animatedValue by animateIntAsState(
        targetValue = clamped,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "kitStatBarValue"
    )
    val animatedFraction by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "kitStatBarFraction"
    )
    val formattedDelta = if (delta > 0) "+$delta" else "$delta"
    val conditionLabel = statConditionLabel(clamped, invertPolarity, resolvedTone)
    val barCd = if (delta != 0) {
        stringResource(R.string.kit_stat_orb_delta_cd_v2_fmt, label, clamped, conditionLabel, formattedDelta)
    } else {
        stringResource(R.string.kit_stat_orb_cd_v2_fmt, label, clamped, conditionLabel)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = barCd
            },
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (delta != 0) {
                DeltaChip(
                    delta = delta,
                    invertPolarity = invertPolarity
                )
            }
            Text(
                text = "$animatedValue% · $conditionLabel",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Black,
                color = toneColors.onContainer,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(tokens.surfaceSunken)
        ) {
            val fillTop = lerp(toneColors.accent, Color.White, 0.16f)
            val fillBottom = lerp(toneColors.accent, Color.Black, 0.14f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                    .height(9.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
            )
        }
    }
}

/**
 * Reusable pure-Canvas trend sparkline for stats, net worth, and cash history.
 * Renders a smooth gradient area wash under the stroke, start/end anchor dots, and
 * obeys [LocalReducedMotion] and [PerformanceTier]. Zero per-frame DrawScope allocations.
 */
/** Alias exposing the unified [StatSparkline] across cash, net worth, and stat sheets. */
@Composable
fun MaishaSparkline(
    values: ImmutableList<Float>,
    tone: Tone = Tone.BRAND,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    contentDescriptionText: String? = null
) = StatSparkline(
    values = values,
    tone = tone,
    modifier = modifier,
    height = height,
    contentDescriptionText = contentDescriptionText
)

@Composable
fun StatSparkline(
    values: ImmutableList<Float>,
    tone: Tone = Tone.BRAND,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    contentDescriptionText: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val skipMotion = reducedMotion || lowTier
    val toneColors = tokens.resolve(tone)
    val accent = toneColors.accent
    val guideColor = tokens.hairline

    val reveal = remember(values, skipMotion) { Animatable(if (skipMotion) 1f else 0f) }
    LaunchedEffect(values, skipMotion) {
        if (skipMotion) {
            reveal.snapTo(1f)
        } else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceSunken.copy(alpha = 0.55f))
            .then(
                if (contentDescriptionText != null) {
                    Modifier.semantics { contentDescription = contentDescriptionText }
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val padH = 10.dp.toPx()
                val padV = 8.dp.toPx()
                val plotW = (size.width - padH * 2f).coerceAtLeast(4f)
                val plotH = (size.height - padV * 2f).coerceAtLeast(4f)

                val minV = values.minOrNull() ?: 0f
                val maxV = values.maxOrNull() ?: 100f
                val span = (maxV - minV).let { if (it < 4f) 10f else it }
                val baseMin = if (maxV - minV < 4f) ((minV + maxV) * 0.5f - span * 0.5f) else minV

                val linePath = Path()
                val areaPath = Path()
                var lastPt = Offset(padH + plotW * 0.5f, padV + plotH * 0.5f)
                if (values.size >= 2) {
                    values.forEachIndexed { idx, v ->
                        val x = padH + (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * plotW
                        val normY = ((v - baseMin) / span).coerceIn(0f, 1f)
                        val y = padV + (1f - normY) * plotH
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            areaPath.moveTo(x, padV + plotH)
                            areaPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            areaPath.lineTo(x, y)
                        }
                        lastPt = Offset(x, y)
                    }
                    areaPath.lineTo(lastPt.x, padV + plotH)
                    areaPath.close()
                } else if (values.size == 1) {
                    val v = values[0]
                    val normY = ((v - baseMin) / span).coerceIn(0f, 1f)
                    val y = padV + (1f - normY) * plotH
                    linePath.moveTo(padH, y)
                    linePath.lineTo(padH + plotW, y)
                    areaPath.moveTo(padH, padV + plotH)
                    areaPath.lineTo(padH, y)
                    areaPath.lineTo(padH + plotW, y)
                    areaPath.lineTo(padH + plotW, padV + plotH)
                    areaPath.close()
                    lastPt = Offset(padH + plotW, y)
                }

                val fillBrush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.02f)),
                    startY = padV,
                    endY = padV + plotH
                )
                val lineGlowStroke = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                val lineStroke = Stroke(width = 2.25.dp.toPx(), cap = StrokeCap.Round)

                onDrawBehind {
                    drawLine(
                        color = guideColor,
                        start = Offset(padH, padV + plotH * 0.5f),
                        end = Offset(padH + plotW, padV + plotH * 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                    if (values.isNotEmpty()) {
                        val rightClip = padH + plotW * reveal.value.coerceIn(0f, 1f) + 6f
                        clipRect(left = 0f, top = 0f, right = rightClip, bottom = size.height) {
                            drawPath(path = areaPath, brush = fillBrush)
                            drawPath(path = linePath, color = accent.copy(alpha = 0.22f), style = lineGlowStroke)
                            drawPath(path = linePath, color = accent, style = lineStroke)
                            drawCircle(color = tokens.surface, radius = 4.5.dp.toPx(), center = lastPt)
                            drawCircle(color = accent, radius = 3.dp.toPx(), center = lastPt)
                        }
                    }
                }
            }
    )
}

/**
 * Formats [amount] with raised small currency superscript, display-weight tabular numerals (`tnum`),
 * compact `1M+` notation (with interactive exact-amount popover on tap), danger coloring for
 * negative amounts, smooth integer roll animation, and a subtle golden sparkle on large gains.
 */
@Composable
fun MoneyText(
    amount: Int,
    countryCode: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = FontWeight.ExtraBold,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    compactAtMillion: Boolean = true,
    showPositiveSign: Boolean = false,
    usePositiveColor: Boolean = false,
    enableSparkle: Boolean = true,
    revealExactOnTap: Boolean = true,
    customFormatter: ((Int, String) -> String)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val tier = LocalPerformanceTier.current
    val animatedAmount by animateIntAsState(
        targetValue = amount,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_STANDARD_MS,
            reducedMotion = reducedMotion
        ),
        label = "moneyTextAmount"
    )

    var prevTargetAmount by remember { mutableIntStateOf(amount) }
    val sparkleProgress = remember { Animatable(0f) }
    LaunchedEffect(amount, reducedMotion, tier, enableSparkle) {
        val delta = amount - prevTargetAmount
        val threshold = maxOf(1_000, abs(prevTargetAmount) / 4)
        prevTargetAmount = amount
        if (enableSparkle && !reducedMotion && tier != PerformanceTier.LOW && delta >= threshold) {
            sparkleProgress.snapTo(0.01f)
            sparkleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            sparkleProgress.snapTo(0f)
        }
    }

    val isCompacted = compactAtMillion &&
        customFormatter == null &&
        abs(animatedAmount.toLong()) >= 1_000_000L

    val exactString = remember(animatedAmount, countryCode, showPositiveSign) {
        val formatted = formatMoney(abs(animatedAmount), countryCode)
        when {
            animatedAmount < 0 -> "-$formatted"
            showPositiveSign && animatedAmount > 0 -> "+$formatted"
            else -> formatted
        }
    }
    val displayString = remember(animatedAmount, countryCode, isCompacted, showPositiveSign, customFormatter) {
        if (customFormatter != null) {
            customFormatter(animatedAmount, countryCode)
        } else if (isCompacted) {
            val compact = formatCompactMoney(animatedAmount, countryCode)
            if (showPositiveSign && animatedAmount > 0) "+$compact" else compact
        } else {
            exactString
        }
    }

    val currencySymbol = remember(countryCode) {
        CountryCatalog.getCountry(countryCode).currencySymbol
    }
    val baseFontSize = if (style.fontSize.isSpecified) style.fontSize else 15.sp
    val styledMoney = remember(displayString, currencySymbol, baseFontSize) {
        val symIdx = if (currencySymbol.isNotEmpty()) displayString.indexOf(currencySymbol) else -1
        buildAnnotatedString {
            if (symIdx >= 0) {
                if (symIdx > 0) {
                    append(displayString.substring(0, symIdx))
                }
                withStyle(
                    SpanStyle(
                        fontSize = (baseFontSize.value * 0.68f).sp,
                        fontWeight = FontWeight.SemiBold,
                        baselineShift = BaselineShift(0.24f)
                    )
                ) {
                    append(currencySymbol)
                }
                val after = displayString.substring(symIdx + currencySymbol.length).trimStart()
                if (after.isNotEmpty()) {
                    append("\u2009")
                    append(after)
                }
            } else {
                append(displayString)
            }
        }
    }

    val resolvedColor = when {
        amount < 0 -> tokens.danger.accent
        color != Color.Unspecified -> color
        usePositiveColor -> tokens.positive.accent
        else -> tokens.inkPrimary
    }
    val sparkleColor = tokens.warm.accent

    var showExactPopover by remember { mutableStateOf(false) }
    val exactLabel = stringResource(R.string.money_exact_amount_fmt, exactString)
    val moneyCd = if (isCompacted) {
        stringResource(R.string.money_exact_tap_cd, displayString, exactString)
    } else {
        exactString
    }

    Box(
        modifier = modifier
            .then(
                if (isCompacted && revealExactOnTap) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showExactPopover = true }
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                onDrawBehind {
                    val p = sparkleProgress.value
                    if (p > 0.01f && p < 0.99f) {
                        val alpha = (1f - p).coerceIn(0f, 1f)
                        val anchorX = size.width
                        val anchorY = size.height * 0.35f
                        val radius = (1.8.dp.toPx() * (1f - p * 0.35f)).coerceAtLeast(1f)
                        val spread = 14.dp.toPx() * p
                        drawCircle(
                            color = sparkleColor.copy(alpha = alpha),
                            radius = radius,
                            center = Offset((anchorX - spread * 0.3f).coerceAtLeast(0f), (anchorY - spread).coerceAtLeast(0f))
                        )
                        drawCircle(
                            color = sparkleColor.copy(alpha = alpha * 0.85f),
                            radius = radius * 0.85f,
                            center = Offset((anchorX + spread * 0.2f).coerceAtMost(size.width), (anchorY - spread * 0.45f).coerceAtLeast(0f))
                        )
                        drawCircle(
                            color = sparkleColor.copy(alpha = alpha * 0.75f),
                            radius = radius * 0.75f,
                            center = Offset((anchorX - spread * 0.8f).coerceAtLeast(0f), (anchorY + spread * 0.4f).coerceAtMost(size.height))
                        )
                    }
                }
            }
            .semantics { contentDescription = moneyCd }
    ) {
        Text(
            text = styledMoney,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = resolvedColor,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow
        )
        if (isCompacted && revealExactOnTap) {
            DropdownMenu(
                expanded = showExactPopover,
                onDismissRequest = { showExactPopover = false }
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairline)
                ) {
                    Text(
                        text = exactLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = resolvedColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Animated integer roll rendering localized currency with raised small symbol and tabular numerals (`tnum`).
 * Delegates directly to [MoneyText].
 */
@Composable
fun RollingMoneyText(
    amount: Int,
    countryCode: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    compactAtMillion: Boolean = true,
    revealExactOnTap: Boolean = false,
    formatter: ((Int, String) -> String)? = null
) {
    MoneyText(
        amount = amount,
        countryCode = countryCode,
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        compactAtMillion = compactAtMillion,
        revealExactOnTap = revealExactOnTap,
        customFormatter = formatter
    )
}

/**
 * Animated integer counter rendered with tabular numerals (`tnum`), obeying [LocalReducedMotion].
 */
@Composable
fun RollingIntText(
    value: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    fontWeight: FontWeight? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_STANDARD_MS,
            reducedMotion = reducedMotion
        ),
        label = "rollingIntValue"
    )
    Text(
        text = "$prefix$animated$suffix",
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        modifier = modifier
    )
}
