package com.maisha.game.ui.kit

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.maisha.game.ui.components.MaishaButtonPulseDots
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.feedback.HapticType
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.SurfaceAssetCache
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.shiftOklabLightness

/**
 * Visual hierarchy variants for [LedgeButton].
 */
enum class LedgeButtonVariant {
    /** High-emphasis filled CTA with warm 3D ledge. */
    PRIMARY,

    /** Raised secondary surface button with semantic border and subtle ledge. */
    SECONDARY,

    /** High-emphasis destructive CTA styled with danger accent and ledge. */
    DANGER,

    /** Low-emphasis flat text/icon button without a 3D ledge. */
    GHOST
}

/**
 * Height tiers for [LedgeButton]. All sizes enforce a >= 48dp touch target.
 */
enum class LedgeButtonSize(
    val minHeight: Dp,
    val horizontalPadding: Dp,
    val fontSizeSp: Float,
    val iconSize: Dp,
    val cornerRadius: Dp
) {
    SMALL(
        minHeight = 48.dp,
        horizontalPadding = 12.dp,
        fontSizeSp = 12.5f,
        iconSize = 15.dp,
        cornerRadius = 11.dp
    ),
    MEDIUM(
        minHeight = 48.dp,
        horizontalPadding = 14.dp,
        fontSizeSp = 13.5f,
        iconSize = 17.dp,
        cornerRadius = 12.dp
    ),
    LARGE(
        minHeight = 52.dp,
        horizontalPadding = 18.dp,
        fontSizeSp = 14.5f,
        iconSize = 18.dp,
        cornerRadius = 14.dp
    )
}

/**
 * Tactile 3D physical button reusing the `AgeUpButton` spring squash physics and haptic feedback.
 * Supports primary, secondary, danger, and ghost variants, three accessible size tiers (>= 48dp),
 * loading state, disabled state, semantic [Tone], and reduced-motion compliance.
 *
 * @param text Visible button label (supports up to 2 lines cleanly at font scale 1.3).
 * @param onClick Invoked when pressed and released within bounds.
 * @param variant Visual role of the button.
 * @param size Button sizing tier (all maintain >= 48dp minimum touch target height).
 * @param tone Optional semantic [Tone] override; defaults cleanly per [variant].
 * @param leadingIcon Optional vector icon rendered before [text].
 * @param fillMaxWidth When true, stretches horizontally to fill available width.
 * @param enabled Controls interactive availability.
 * @param loading Displays an inline progress spinner and temporarily disables clicks.
 * @param hapticType Haptic cue dispatched on pointer down.
 * @param contentDescription Optional accessibility description (defaults to [text]).
 */
@Composable
fun LedgeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: LedgeButtonVariant = LedgeButtonVariant.PRIMARY,
    size: LedgeButtonSize = LedgeButtonSize.MEDIUM,
    tone: Tone? = null,
    leadingIcon: ImageVector? = null,
    fillMaxWidth: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    hapticType: HapticType = HapticType.LIGHT_TAP,
    contentDescription: String? = null,
    surfaceRecipe: MaishaSurface? = null
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val resolvedTone = tone ?: when (variant) {
        LedgeButtonVariant.PRIMARY -> Tone.BRAND
        LedgeButtonVariant.SECONDARY -> Tone.NEUTRAL
        LedgeButtonVariant.DANGER -> Tone.DANGER
        LedgeButtonVariant.GHOST -> Tone.NEUTRAL
    }
    val resolvedRecipe = surfaceRecipe ?: when (variant) {
        LedgeButtonVariant.PRIMARY, LedgeButtonVariant.DANGER -> MaishaSurface.ENAMEL
        LedgeButtonVariant.SECONDARY -> MaishaSurface.PAPER
        LedgeButtonVariant.GHOST -> null
    }
    val toneColors = tokens.resolve(resolvedTone)
    val reducedMotion = LocalReducedMotion.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current

    var pressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val canPress = enabled && !loading
    val hasLedge = variant != LedgeButtonVariant.GHOST
    val ledgeDp = if (hasLedge) 4.dp else 0.dp
    val shape = RoundedCornerShape(size.cornerRadius)
    val loadingStateLabel = stringResource(R.string.kit_loading_label)

    val scale by animateFloatAsState(
        targetValue = if (pressed && canPress) 0.96f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "ledgeButtonScale"
    )

    val lipColor = when {
        !hasLedge -> Color.Transparent
        !canPress -> tokens.muted.ledge
        else -> toneColors.ledge
    }

    val faceBrush = when {
        variant == LedgeButtonVariant.GHOST -> {
            val ghostBg = if (pressed && canPress) tokens.surfaceElevated else Color.Transparent
            Brush.verticalGradient(listOf(ghostBg, ghostBg))
        }
        !canPress -> Brush.verticalGradient(listOf(tokens.muted.container, tokens.surfaceSunken))
        variant == LedgeButtonVariant.SECONDARY -> {
            val top = (if (pressed) toneColors.pressed else toneColors.container).shiftOklabLightness(0.05f)
            val bottom = (if (pressed) tokens.surfaceElevated else tokens.surface).shiftOklabLightness(-0.04f)
            Brush.verticalGradient(listOf(top, bottom))
        }
        pressed -> Brush.verticalGradient(
            listOf(toneColors.pressed.shiftOklabLightness(0.03f), toneColors.ledge)
        )
        else -> Brush.verticalGradient(
            listOf(toneColors.accent.shiftOklabLightness(0.04f), toneColors.pressed.shiftOklabLightness(-0.03f))
        )
    }

    val contentColor = when {
        !canPress -> tokens.inkTertiary
        variant == LedgeButtonVariant.SECONDARY -> {
            if (resolvedTone == Tone.NEUTRAL) tokens.inkPrimary else toneColors.onContainer
        }
        variant == LedgeButtonVariant.GHOST -> {
            if (resolvedTone == Tone.NEUTRAL) tokens.inkPrimary else toneColors.accent
        }
        else -> toneColors.onAccent
    }

    val borderStroke = when {
        isFocused && canPress -> BorderStroke(2.5.dp, tokens.inkPrimary)
        variant == LedgeButtonVariant.GHOST -> null
        !canPress -> BorderStroke(1.dp, tokens.hairline)
        variant == LedgeButtonVariant.SECONDARY -> BorderStroke(1.25.dp, toneColors.border)
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    }

    val pressOffset = if (pressed && canPress && ledgeDp > 0.dp) 3.dp else 0.dp

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = size.minHeight)
            .scale(scale)
            .then(
                if (hasLedge && canPress && !pressed) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = shape,
                        spotColor = toneColors.accent.copy(alpha = 0.35f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(if (ledgeDp > 0.dp) Modifier.background(lipColor) else Modifier)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                val cd = contentDescription ?: text
                this.contentDescription = cd
                if (!canPress) {
                    disabled()
                } else {
                    this.onClick(label = cd) {
                        onClick()
                        true
                    }
                }
                if (loading) {
                    stateDescription = loadingStateLabel
                }
            }
            .kitSwitchFocusTarget(
                enabled = canPress,
                onFocusedChanged = { isFocused = it },
                onActivate = onClick
            )
            .pointerInput(canPress, onClick, hapticType) {
                if (!canPress) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    feedbackManager?.triggerHaptic(view, hapticType)
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            onClick()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
            .padding(
                top = pressOffset,
                bottom = (ledgeDp - pressOffset).coerceAtLeast(0.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = (size.minHeight - ledgeDp).coerceAtLeast(44.dp))
                .clip(shape)
                .background(faceBrush)
                .drawWithCache {
                    val grainBrush = if (!lowTier && resolvedRecipe == MaishaSurface.PAPER) {
                        SurfaceAssetCache.grainShaderBrush()
                    } else {
                        null
                    }
                    val area = this.size
                    val enamelBrush = if (resolvedRecipe == MaishaSurface.ENAMEL && canPress && !pressed) {
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (tokens.isDark) 0.14f else 0.24f),
                            0.46f to Color.White.copy(alpha = 0f),
                            endY = area.height * 0.48f
                        )
                    } else {
                        null
                    }
                    val rimPx = 1.dp.toPx()
                    val rimColor = Color.White.copy(
                        alpha = when {
                            variant == LedgeButtonVariant.GHOST -> 0f
                            tokens.isDark -> 0.16f
                            else -> 0.35f
                        }
                    )
                    onDrawBehind {
                        if (grainBrush != null) {
                            drawRect(grainBrush, alpha = 0.04f, blendMode = BlendMode.Overlay)
                        }
                        if (enamelBrush != null) {
                            drawRect(enamelBrush, size = Size(area.width, area.height * 0.48f))
                        }
                        if (rimColor.alpha > 0f) {
                            drawLine(
                                color = rimColor,
                                start = Offset(rimPx * 2f, rimPx * 0.6f),
                                end = Offset(area.width - rimPx * 2f, rimPx * 0.6f),
                                strokeWidth = rimPx
                            )
                        }
                    }
                }
                .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
                .padding(horizontal = size.horizontalPadding, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (loading) {
                    MaishaButtonPulseDots(color = contentColor)
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(size.iconSize)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = size.fontSizeSp.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
