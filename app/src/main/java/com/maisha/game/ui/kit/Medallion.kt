package com.maisha.game.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaContext
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.maishaSurface

/** Plate geometry variants for [Medallion]. */
enum class MedallionShape {
    CIRCLE,
    ROUNDED_SQUARE
}

/** Standard size ladder for [Medallion] matching Prompt 35 (`32, 40, 56, 72dp`). */
enum class MedallionSize(
    val containerDp: Dp,
    val iconDp: Dp,
    val squareRadiusDp: Dp,
    val badgeContainerDp: Dp,
    val badgeIconDp: Dp
) {
    SM(containerDp = 32.dp, iconDp = 16.dp, squareRadiusDp = 9.dp, badgeContainerDp = 14.dp, badgeIconDp = 9.dp),
    MD(containerDp = 40.dp, iconDp = 20.dp, squareRadiusDp = 12.dp, badgeContainerDp = 16.dp, badgeIconDp = 10.dp),
    LG(containerDp = 56.dp, iconDp = 28.dp, squareRadiusDp = 16.dp, badgeContainerDp = 20.dp, badgeIconDp = 12.dp),
    XL(containerDp = 72.dp, iconDp = 36.dp, squareRadiusDp = 20.dp, badgeContainerDp = 24.dp, badgeIconDp = 14.dp)
}

/** Visual state of a [Medallion]. */
enum class MedallionState {
    /** Active semantic tone plate with crisp duotone icon and subtle top highlight. */
    NORMAL,

    /** Desaturated muted plate with subtle opacity reduction and corner padlock badge. */
    LOCKED,

    /** Active plate with sunrise sparkle dot indicator at top-end corner. */
    NEW,

    /** Emphasized selection ring and luminous enamel halo. */
    SELECTED
}

/**
 * Reusable icon medallion plate with tonal OKLab gradient, 1dp inner highlight, outer ring,
 * duotone icon center with specular highlight dot, and state badges ([NORMAL], [LOCKED], [NEW], [SELECTED]).
 */
@Composable
fun Medallion(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: MedallionSize = MedallionSize.MD,
    shape: MedallionShape = MedallionShape.CIRCLE,
    tone: Tone = Tone.BRAND,
    state: MedallionState = MedallionState.NORMAL,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val effectiveTone = if (state == MedallionState.LOCKED) Tone.MUTED else tone
    val toneColors = tokens.resolve(effectiveTone)
    val contextPalette = if (state != MedallionState.LOCKED && (tone == Tone.NEUTRAL || tone == Tone.BRAND)) {
        LocalMaishaContext.current?.palette(tokens.isDark)
    } else {
        null
    }
    val plateColor = if (contextPalette != null) {
        lerp(toneColors.container, contextPalette.cardTint, 0.55f)
    } else {
        toneColors.container
    }
    val iconTint = if (state == MedallionState.LOCKED) {
        tokens.inkTertiary
    } else if (contextPalette != null) {
        lerp(toneColors.accent, contextPalette.accent, 0.55f)
    } else {
        toneColors.accent
    }
    val cornerRadius = when (shape) {
        MedallionShape.CIRCLE -> size.containerDp / 2f
        MedallionShape.ROUNDED_SQUARE -> size.squareRadiusDp
    }
    val clipShape = when (shape) {
        MedallionShape.CIRCLE -> CircleShape
        MedallionShape.ROUNDED_SQUARE -> RoundedCornerShape(size.squareRadiusDp)
    }

    val ringColor = when (state) {
        MedallionState.SELECTED -> contextPalette?.accent ?: toneColors.accent
        MedallionState.NEW -> (contextPalette?.accent ?: toneColors.accent).copy(alpha = 0.72f)
        MedallionState.LOCKED -> tokens.hairline
        MedallionState.NORMAL -> if (contextPalette != null) {
            lerp(toneColors.border, contextPalette.cardBorder, 0.68f)
        } else {
            toneColors.border
        }
    }

    val lockedLabel = stringResource(R.string.medallion_state_locked)
    val newLabel = stringResource(R.string.medallion_state_new)
    val selectedLabel = stringResource(R.string.medallion_state_selected)
    val stateText = when (state) {
        MedallionState.LOCKED -> lockedLabel
        MedallionState.NEW -> newLabel
        MedallionState.SELECTED -> selectedLabel
        MedallionState.NORMAL -> null
    }

    val containerModifier = modifier
        .then(if (onClick != null) Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp) else Modifier)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    enabled = state != MedallionState.LOCKED,
                    role = Role.Button,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
        .semantics {
            if (contentDescription != null) {
                this.contentDescription = contentDescription
            }
            if (stateText != null) {
                this.stateDescription = stateText
            }
            if (state == MedallionState.LOCKED && onClick != null) {
                disabled()
            }
        }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        if (state == MedallionState.SELECTED) {
            Box(
                modifier = Modifier
                    .size(size.containerDp + 6.dp)
                    .border(2.5.dp, toneColors.accent, clipShape)
                    .padding(2.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(size.containerDp)
                .alpha(if (state == MedallionState.LOCKED) 0.65f else 1f)
                .maishaSurface(
                    recipe = if (state == MedallionState.LOCKED) MaishaSurface.STONE else MaishaSurface.ENAMEL,
                    tone = effectiveTone,
                    tokens = tokens,
                    lowTier = lowTier,
                    cornerRadius = cornerRadius,
                    customBaseColor = plateColor,
                    borderColorOverride = ringColor,
                    includeOuterShadow = state != MedallionState.LOCKED
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle duotone tinted core glow + highlight dot behind the center vector
            val highlightTint = if (tokens.isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.55f)
            Canvas(modifier = Modifier.size(size.iconDp)) {
                if (state != MedallionState.LOCKED && !lowTier) {
                    drawCircle(
                        color = highlightTint,
                        radius = this.size.minDimension * 0.10f,
                        center = Offset(this.size.width * 0.78f, this.size.height * 0.22f)
                    )
                }
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(size.iconDp)
            )
        }

        if (state == MedallionState.LOCKED) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(size.badgeContainerDp)
                    .clip(CircleShape)
                    .background(tokens.surfaceElevated)
                    .border(1.dp, tokens.hairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Lock,
                    contentDescription = null,
                    tint = tokens.inkSecondary,
                    modifier = Modifier.size(size.badgeIconDp)
                )
            }
        } else if (state == MedallionState.NEW) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(size.badgeContainerDp)
                    .clip(CircleShape)
                    .background(tokens.sunriseStart)
                    .border(1.5.dp, tokens.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.SparkMatch,
                    contentDescription = null,
                    tint = tokens.brand.onAccent,
                    modifier = Modifier.size(size.badgeIconDp)
                )
            }
        }
    }
}
