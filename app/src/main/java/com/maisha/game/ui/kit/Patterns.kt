package com.maisha.game.ui.kit

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import androidx.compose.material.icons.Icons

/**
 * Standardized section header with heading semantics, optional semantic icon,
 * subtitle, and an optional >= 48dp action trigger on the trailing edge.
 *
 * @param title Section title text.
 * @param subtitle Optional muted supporting line beneath [title].
 * @param icon Optional icon rendered before [title].
 * @param tone Semantic [Tone] accent applied to the leading icon and action label.
 * @param actionLabel Optional right-aligned text action label.
 * @param onActionClick Click callback for [actionLabel].
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: Tone = Tone.NEUTRAL,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    val accentColor = if (tone == Tone.NEUTRAL) tokens.brand.accent else toneColors.accent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = actionLabel
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Tactile row pattern combining a 40dp semantic [Tone] icon medallion, bold title,
 * wrapping subtitle, trailing chip slots or chevron, and optional `LedgeCard` shell.
 *
 * @param title Primary row label.
 * @param subtitle Optional supporting description (supports 2 lines cleanly at fontScale 1.3).
 * @param icon Optional leading icon inside a tinted 40dp medallion.
 * @param tone Semantic [Tone] driving the medallion and optional card accent.
 * @param variant Surface style when rendered standalone ([LedgeCardVariant.RAISED] or [FLAT]).
 * @param enabled Controls clickability and disabled alpha semantics.
 * @param showChevron Whether to render a trailing chevron when interactive.
 * @param trailingContent Optional trailing composable slot (e.g. [RiskChip], [PriceChip]).
 * @param onClick Optional tap handler; enforces >= 48dp touch target, spring press, and haptic.
 * @param contentDescription Optional accessibility label (defaults to combining title and subtitle).
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: Tone = Tone.NEUTRAL,
    variant: LedgeCardVariant = LedgeCardVariant.RAISED,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    contentDescription: String? = null
) {
    val resolvedChevron = showChevron ?: (onClick != null)
    val tokens = MaishaKitTheme.tokens
    val effectiveTone = if (enabled) tone else Tone.MUTED
    val toneColors = tokens.resolve(effectiveTone)
    val medallionBg = if (tone == Tone.NEUTRAL && enabled) tokens.brand.container else toneColors.container
    val medallionIconTint = if (tone == Tone.NEUTRAL && enabled) tokens.brand.accent else toneColors.accent
    val medallionBorder = if (tone == Tone.NEUTRAL && enabled) tokens.brand.border else toneColors.border

    val defaultCd = if (subtitle.isNullOrBlank()) title else "$title, $subtitle"
    val resolvedCd = contentDescription ?: defaultCd
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    var pressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && enabled) 0.988f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 120),
        label = "listRowScale"
    )
    val rowBg = when {
        pressed && enabled && onClick != null -> tokens.surfaceElevated
        variant == LedgeCardVariant.TINTED && tone != Tone.NEUTRAL -> toneColors.container.copy(alpha = 0.25f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(rowBg)
            .then(
                if (isFocused) {
                    Modifier.border(BorderStroke(1.5.dp, tokens.brand.accent), RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            this.contentDescription = resolvedCd
                            if (!enabled) {
                                disabled()
                            } else {
                                this.onClick(label = resolvedCd) {
                                    onClick()
                                    true
                                }
                            }
                        }
                        .kitSwitchFocusTarget(
                            enabled = enabled,
                            onFocusedChanged = { isFocused = it },
                            onActivate = onClick
                        )
                        .then(
                            if (enabled) {
                                Modifier.pointerInput(enabled, onClick) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        pressed = true
                                        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                        try {
                                            val up = waitForUpOrCancellation()
                                            if (up != null) onClick()
                                        } finally {
                                            pressed = false
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                } else {
                    Modifier.semantics(mergeDescendants = true) {
                        this.contentDescription = resolvedCd
                    }
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(medallionBg)
                        .border(BorderStroke(1.dp, medallionBorder), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = medallionIconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) tokens.inkPrimary else tokens.inkTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled) tokens.inkSecondary else tokens.inkTertiary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailingContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = trailingContent
                )
            }

            if (resolvedChevron) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (enabled) tokens.inkTertiary else tokens.muted.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = tokens.hairline.copy(alpha = 0.55f),
            modifier = Modifier.padding(start = if (icon != null) 52.dp else 6.dp)
        )
    }
}

/**
 * Pure-vector empty state card showcasing the warm sunrise illustration slot,
 * concise heading and body text, and an optional [LedgeButton] call to action.
 *
 * @param title Primary headline.
 * @param body Supportive guidance explaining how to populate this section.
 * @param icon Vector glyph rendered inside the default sunrise medallion when [vectorIllustration] is null.
 * @param tone Semantic [Tone] applied to tinting and CTA styling.
 * @param vectorIllustration Optional custom pure-vector slot replacing the default sunrise badge.
 * @param ctaLabel Optional primary CTA label.
 * @param onCtaClick Callback for [ctaLabel].
 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Sunrise,
    tone: Tone = Tone.WARM,
    vectorIllustration: (@Composable () -> Unit)? = null,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)

    LedgeCard(
        modifier = modifier,
        variant = LedgeCardVariant.TINTED,
        tone = tone,
        hasLedge = false,
        contentPadding = PaddingValues(20.dp),
        contentDescription = "$title. $body"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (vectorIllustration != null) {
                vectorIllustration()
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    tokens.sunriseEnd.copy(alpha = 0.25f),
                                    toneColors.container
                                )
                            )
                        )
                        .border(BorderStroke(1.5.dp, toneColors.border), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = toneColors.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary,
                textAlign = TextAlign.Center
            )

            if (!ctaLabel.isNullOrBlank() && onCtaClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                LedgeButton(
                    text = ctaLabel,
                    onClick = onCtaClick,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL,
                    tone = tone
                )
            }
        }
    }
}

/**
 * Sunken gate card clearly communicating what unlocks a gated feature and optional
 * progress toward that unlock condition.
 *
 * @param title Name of the gated feature.
 * @param unlockRequirement Human-readable requirement (e.g. `"Age 18 or High School Diploma"`).
 * @param progress Optional normalized progress `0f..1f` toward unlocking.
 * @param progressLabel Optional formatted progress counter (e.g. `"14 / 18 yrs"`).
 * @param icon Leading icon (defaults to [AppIcons.Lock]).
 * @param tone Semantic [Tone] accent (defaults to [Tone.WARNING]).
 */
@Composable
fun LockedState(
    title: String,
    unlockRequirement: String,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    progressLabel: String? = null,
    icon: ImageVector = AppIcons.Lock,
    tone: Tone = Tone.WARNING
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val toneColors = tokens.resolve(tone)
    val clampedProgress = progress?.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress ?: 0f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "lockedStateProgress"
    )

    val unlocksLine = stringResource(R.string.kit_locked_unlocks_fmt, unlockRequirement)
    val headerCd = stringResource(R.string.kit_locked_header_cd, title)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.surfaceSunken.copy(alpha = 0.45f))
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$headerCd. $unlocksLine"
                if (progressLabel != null) {
                    stateDescription = progressLabel
                }
            },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(toneColors.container)
                        .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = toneColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = unlocksLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!progressLabel.isNullOrBlank()) {
                    StatusPill(
                        label = progressLabel,
                        tone = tone
                    )
                }
            }

            if (clampedProgress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(tokens.hairline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(toneColors.accent)
                    )
                }
            }
        HorizontalDivider(color = tokens.hairline.copy(alpha = 0.6f))
    }
}
