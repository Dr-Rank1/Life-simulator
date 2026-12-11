package com.maisha.game.ui.kit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.WarningAmber
import com.valentinilk.shimmer.shimmer

/**
 * Semantic alert severity tiers for [InlineBanner].
 */
enum class BannerSeverity {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * Inline status/alert banner supporting `info`, `success`, `warning`, and `error` severities,
 * optional title, optional inline CTA, and >= 48dp dismiss button.
 *
 * @param message Primary body text shown inside the banner.
 * @param severity Semantic severity resolving [Tone] colors and vector glyph.
 * @param title Optional heading; defaults to a localized severity label when null.
 * @param actionLabel Optional inline CTA label.
 * @param onActionClick Click callback for [actionLabel].
 * @param onDismiss Optional callback showing a 48dp close button on the trailing edge.
 */
@Composable
fun InlineBanner(
    message: String,
    modifier: Modifier = Modifier,
    severity: BannerSeverity = BannerSeverity.INFO,
    title: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val tone = when (severity) {
        BannerSeverity.INFO -> Tone.INFO
        BannerSeverity.SUCCESS -> Tone.POSITIVE
        BannerSeverity.WARNING -> Tone.WARNING
        BannerSeverity.ERROR -> Tone.DANGER
    }
    val icon: ImageVector = when (severity) {
        BannerSeverity.INFO -> Icons.Rounded.Info
        BannerSeverity.SUCCESS -> Icons.Rounded.CheckCircle
        BannerSeverity.WARNING -> Icons.Rounded.WarningAmber
        BannerSeverity.ERROR -> Icons.Rounded.WarningAmber
    }
    val defaultTitle = stringResource(
        when (severity) {
            BannerSeverity.INFO -> R.string.kit_banner_info_title
            BannerSeverity.SUCCESS -> R.string.kit_banner_success_title
            BannerSeverity.WARNING -> R.string.kit_banner_warning_title
            BannerSeverity.ERROR -> R.string.kit_banner_error_title
        }
    )
    val resolvedTitle = title ?: defaultTitle
    val toneColors = tokens.resolve(tone)
    val dismissCd = stringResource(R.string.kit_banner_dismiss_cd)
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(toneColors.container)
            .border(BorderStroke(1.dp, toneColors.border), shape)
            .semantics(mergeDescendants = false) {
                contentDescription = "$resolvedTitle: $message"
            }
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(toneColors.accent)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = if (onDismiss != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = toneColors.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkPrimary
                )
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
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = toneColors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = dismissCd }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = dismissCd,
                        tint = tokens.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Shimmering loading placeholder powered by `compose-shimmer` (`Modifier.shimmer()`).
 * Automatically falls back to a calm static surface when [animated] is false or
 * system reduced-motion is active.
 *
 * @param cornerRadius Corner radius applied to the placeholder bar.
 * @param tone Semantic [Tone] backing surface selection (defaults to [Tone.MUTED]).
 * @param animated Enables shimmer sweep while loading; automatically disabled under reduced-motion.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    tone: Tone = Tone.MUTED,
    animated: Boolean = true
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val loadingCd = stringResource(R.string.kit_skeleton_loading_cd)
    val shouldAnimate = animated && !reducedMotion
    val bgColor = if (tone == Tone.MUTED) tokens.shimmerBase else tokens.resolve(tone).container
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .then(if (shouldAnimate) Modifier.shimmer() else Modifier)
            .clip(shape)
            .background(bgColor)
            .semantics { contentDescription = loadingCd }
    )
}

/**
 * Convenience multi-line card placeholder built from [Skeleton] blocks inside a [LedgeCard].
 */
@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    LedgeCard(
        modifier = modifier,
        variant = LedgeCardVariant.FLAT,
        tone = Tone.NEUTRAL,
        hasLedge = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Skeleton(
                modifier = Modifier.size(40.dp),
                cornerRadius = 12.dp,
                animated = animated
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Skeleton(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(14.dp),
                    animated = animated
                )
                Skeleton(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(10.dp),
                    animated = animated
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Skeleton(
                modifier = Modifier
                    .width(52.dp)
                    .height(22.dp),
                cornerRadius = 99.dp,
                animated = animated
            )
        }
    }
}
