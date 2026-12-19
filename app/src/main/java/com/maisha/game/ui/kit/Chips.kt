package com.maisha.game.ui.kit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

/**
 * Shared single chip anatomy supporting both read-only metadata pills and clickable >= 48dp tags.
 */
@Composable
private fun KitChipBase(
    label: String,
    tone: Tone,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentDescription: String = label
) {
    val tokens = MaishaKitTheme.tokens
    val effectiveTone = if (enabled) tone else Tone.MUTED
    val toneColors = tokens.resolve(effectiveTone)
    val contextPalette = if (effectiveTone == Tone.NEUTRAL) {
        LocalMaishaContext.current?.palette(tokens.isDark)
    } else {
        null
    }
    val shape = RoundedCornerShape(99.dp)

    val background = when {
        selected && contextPalette != null -> contextPalette.bannerEnd
        selected -> toneColors.accent
        contextPalette != null -> lerp(toneColors.container, contextPalette.cardTint, 0.65f)
        else -> toneColors.container
    }
    val foreground = when {
        !enabled -> tokens.inkTertiary
        selected && contextPalette != null -> contextPalette.onBanner
        selected -> toneColors.onAccent
        contextPalette != null -> tokens.inkPrimary
        else -> toneColors.onContainer
    }
    val iconColor = when {
        !enabled -> tokens.inkTertiary
        selected && contextPalette != null -> contextPalette.secondaryAccent
        selected -> toneColors.onAccent
        contextPalette != null -> contextPalette.accent
        tone == Tone.NEUTRAL -> tokens.inkSecondary
        else -> toneColors.accent
    }
    val borderColor = when {
        selected && contextPalette != null -> contextPalette.edgeGlow
        selected -> toneColors.pressed
        contextPalette != null -> lerp(toneColors.border, contextPalette.cardBorder, 0.72f)
        else -> toneColors.border
    }

    val interactiveModifier = if (onClick != null) {
        Modifier
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.selected = selected
                this.contentDescription = contentDescription
                if (!enabled) disabled()
            }
    } else {
        Modifier.semantics(mergeDescendants = true) {
            this.contentDescription = contentDescription
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(interactiveModifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(background)
                .border(BorderStroke(1.dp, borderColor), shape)
                .padding(horizontal = 10.dp, vertical = if (onClick != null) 8.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = foreground,
                maxLines = if (LocalDensity.current.fontScale >= 1.45f) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Semantic risk indicator chip mapped from [ActivityRiskLevel].
 */
@Composable
fun RiskChip(
    riskLevel: ActivityRiskLevel,
    modifier: Modifier = Modifier
) {
    val labelRes = when (riskLevel) {
        ActivityRiskLevel.SAFE -> R.string.kit_risk_safe
        ActivityRiskLevel.LOW -> R.string.kit_risk_low
        ActivityRiskLevel.MODERATE -> R.string.kit_risk_moderate
        ActivityRiskLevel.HIGH -> R.string.kit_risk_high
        ActivityRiskLevel.UNDERWORLD -> R.string.kit_risk_underworld
    }
    val tone = when (riskLevel) {
        ActivityRiskLevel.SAFE -> Tone.POSITIVE
        ActivityRiskLevel.LOW -> Tone.INFO
        ActivityRiskLevel.MODERATE -> Tone.WARNING
        ActivityRiskLevel.HIGH, ActivityRiskLevel.UNDERWORLD -> Tone.DANGER
    }
    val icon = when (riskLevel) {
        ActivityRiskLevel.SAFE -> AppIcons.Peaceful
        ActivityRiskLevel.LOW -> AppIcons.NavActions
        ActivityRiskLevel.MODERATE -> AppIcons.UnderworldHeat
        ActivityRiskLevel.HIGH -> AppIcons.UnderworldHeat
        ActivityRiskLevel.UNDERWORLD -> AppIcons.HeistMask
    }
    val label = stringResource(labelRes)
    KitChipBase(
        label = label,
        tone = tone,
        leadingIcon = icon,
        contentDescription = label,
        modifier = modifier
    )
}

/**
 * Age-gate badge showing the minimum required age and locked/unlocked semantic tint.
 */
@Composable
fun AgeLockChip(
    requiredAge: Int,
    unlocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val label = stringResource(R.string.kit_age_lock_fmt, requiredAge)
    val cd = stringResource(
        if (unlocked) R.string.kit_age_lock_cd_unlocked else R.string.kit_age_lock_cd_locked,
        requiredAge
    )
    KitChipBase(
        label = label,
        tone = if (unlocked) Tone.POSITIVE else Tone.MUTED,
        leadingIcon = if (unlocked) Icons.Rounded.CheckCircle else AppIcons.Lock,
        contentDescription = cd,
        modifier = modifier
    )
}

/**
 * Currency price pill tinted [Tone.NEUTRAL] when affordable or [Tone.DANGER] when short on cash.
 */
@Composable
fun PriceChip(
    formattedPrice: String,
    affordable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cd = stringResource(
        if (affordable) R.string.kit_price_cd_affordable else R.string.kit_price_cd_unaffordable,
        formattedPrice
    )
    KitChipBase(
        label = formattedPrice,
        tone = if (affordable) Tone.NEUTRAL else Tone.DANGER,
        leadingIcon = AppIcons.Money,
        contentDescription = cd,
        modifier = modifier
    )
}

/**
 * Signed numeric change pill (`+N` / `-N`) formatted with Fredoka tabular numerals.
 */
@Composable
fun DeltaChip(
    delta: Int,
    modifier: Modifier = Modifier,
    formattedDelta: String? = null,
    invertPolarity: Boolean = false
) {
    val text = formattedDelta ?: if (delta > 0) "+$delta" else "$delta"
    val tone = when {
        delta == 0 -> Tone.NEUTRAL
        (!invertPolarity && delta > 0) || (invertPolarity && delta < 0) -> Tone.POSITIVE
        else -> Tone.DANGER
    }
    val trendIcon = when {
        delta > 0 -> Icons.Rounded.KeyboardArrowUp
        delta < 0 -> Icons.Rounded.KeyboardArrowDown
        else -> null
    }
    KitChipBase(
        label = text,
        tone = tone,
        leadingIcon = trendIcon,
        contentDescription = text,
        modifier = modifier
    )
}

/**
 * General-purpose tag/filter chip. When [onClick] is supplied, enforces a 48dp touch target.
 */
@Composable
fun TagChip(
    label: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    leadingIcon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentDescription: String = label
) {
    KitChipBase(
        label = label,
        tone = tone,
        leadingIcon = leadingIcon,
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

/**
 * Compact status indicator badge using the unified chip anatomy.
 */
@Composable
fun StatusPill(
    label: String,
    tone: Tone = Tone.INFO,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentDescription: String = label
) {
    KitChipBase(
        label = label,
        tone = tone,
        leadingIcon = leadingIcon,
        contentDescription = contentDescription,
        modifier = modifier
    )
}
