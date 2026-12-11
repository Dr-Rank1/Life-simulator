package com.maisha.game.ui.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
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
    val invertPolarity: Boolean = false,
    val onClick: (() -> Unit)? = null,
    val floatingDeltaOverlay: (@Composable BoxScope.() -> Unit)? = null
)

/**
 * Circular ring gauge displaying an icon, bold Fredoka tabular value (`0..100`),
 * semantic threshold color via [Tone], and an optional animated delta pip.
 *
 * Uses `drawWithCache` so arc stroke geometry never allocates inside `DrawScope`.
 * Numbers roll only when [value] changes and obey [LocalReducedMotion].
 *
 * @param label Short metric caption rendered beneath the ring (e.g., `"Health"`).
 * @param value Current metric value clamped to `0..100`.
 * @param icon Vector glyph rendered inside the center ring.
 * @param delta Optional recent turn delta (`+5`, `-3`); displays a delta pip when non-zero.
 * @param invertPolarity Inverts threshold coloring for hazard metrics such as Stress or Heat.
 * @param tone Optional semantic [Tone] override; defaults to threshold-driven tone.
 * @param size Outer diameter of the circular ring gauge (minimum `48.dp` clickable target).
 * @param onClick Optional click handler turning the orb into an accessible 48dp+ button.
 * @param floatingDeltaOverlay Optional floating delta overlay anchored directly to this orb.
 */
@Composable
fun StatOrb(
    label: String,
    value: Int,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    delta: Int = 0,
    invertPolarity: Boolean = false,
    tone: Tone? = null,
    size: Dp = 54.dp,
    onClick: (() -> Unit)? = null,
    floatingDeltaOverlay: (@Composable BoxScope.() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val clamped = value.coerceIn(0, 100)
    val resolvedTone = tone ?: statThresholdTone(clamped, invertPolarity)
    val toneColors = tokens.resolve(resolvedTone)
    val trackColor = tokens.surfaceSunken

    val animatedValue by animateIntAsState(
        targetValue = clamped,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_STANDARD_MS,
            reducedMotion = reducedMotion
        ),
        label = "statOrbValue"
    )
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_EMPHASIS_MS,
            reducedMotion = reducedMotion
        ),
        label = "statOrbSweep"
    )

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
                        val strokeWidth = 5.dp.toPx()
                        val strokeStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        val inset = strokeWidth / 2f + 1.dp.toPx()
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = toneColors.accent,
                        modifier = Modifier.size((size.value * 0.28f).dp)
                    )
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

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.inkSecondary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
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
                    invertPolarity = item.invertPolarity,
                    size = orbSize,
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
                    invertPolarity = item.invertPolarity,
                    size = orbSize,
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
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(tokens.surfaceSunken)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(toneColors.accent)
            )
        }
    }
}

/**
 * Animated integer roll rendering localized currency with tabular numerals (`tnum`)
 * so rolling digits never shift horizontal layout width. Obeys [LocalReducedMotion].
 */
@Composable
fun RollingMoneyText(
    amount: Int,
    countryCode: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    formatter: (Int, String) -> String = { value, code -> formatMoney(value, code) }
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedAmount by animateIntAsState(
        targetValue = amount,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_STANDARD_MS,
            reducedMotion = reducedMotion
        ),
        label = "rollingMoneyAmount"
    )
    Text(
        text = formatter(animatedAmount, countryCode),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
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
