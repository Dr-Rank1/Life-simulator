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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.feedback.HapticType
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.LocalMaishaContext
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaPatternType
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.maishaSurface

/**
 * Surface hierarchy variants for [LedgeCard].
 */
enum class LedgeCardVariant {
    /** Flush card with hairline outline and no 3D ledge. */
    FLAT,

    /** Elevated card with a tactile 3D bottom ledge extending Maisha's physical UI language. */
    RAISED,

    /** Semantically tinted container card with tone-matched border and optional 3D ledge. */
    TINTED,

    /** Recessed low-emphasis well without ledge for grouped metrics or secondary content. */
    SUNKEN
}

/**
 * Standard game card container with semantic [Tone] styling, optional 3D tactile bottom ledge,
 * spring squash physics matching `AgeUpButton`, and haptic feedback on tap.
 *
 * Nothing animates while idle; motion only triggers transiently during press gestures
 * and obeys [LocalReducedMotion].
 *
 * @param variant Surface style ([LedgeCardVariant]).
 * @param tone Semantic tone token controlling container, border, ledge, and foreground colors.
 * @param hasLedge Whether a 3D bottom lip is rendered beneath the card face.
 * @param cornerRadius Corner radius applied to both face and ledge.
 * @param contentPadding Inner padding applied to [content].
 * @param onClick Optional tap callback. When non-null, enforces a 48dp minimum touch target,
 * button semantics, spring squash, and haptic feedback.
 * @param enabled Whether taps are accepted when [onClick] is supplied.
 * @param contentDescription Optional accessibility description attached cleanly to semantics.
 * @param content Card body placed inside a vertical [ColumnScope].
 */
@Composable
fun LedgeCard(
    modifier: Modifier = Modifier,
    variant: LedgeCardVariant = LedgeCardVariant.RAISED,
    tone: Tone = Tone.NEUTRAL,
    hasLedge: Boolean = variant == LedgeCardVariant.RAISED || variant == LedgeCardVariant.TINTED,
    cornerRadius: Dp = MaishaRadius.card,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentDescription: String? = null,
    surfaceRecipe: MaishaSurface? = null,
    pattern: MaishaPatternType? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val contextPalette = LocalMaishaContext.current?.palette(tokens.isDark)
    val toneColors = tokens.resolve(tone)
    val resolvedRecipe = surfaceRecipe ?: LocalMaishaContext.current?.surfaceRecipe ?: when (variant) {
        LedgeCardVariant.TINTED -> MaishaSurface.ENAMEL
        LedgeCardVariant.SUNKEN -> MaishaSurface.CLOTH
        LedgeCardVariant.RAISED, LedgeCardVariant.FLAT -> MaishaSurface.PAPER
    }
    val reducedMotion = LocalReducedMotion.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current

    var pressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val isClickable = onClick != null && enabled
    val ledgeDp = 0.dp
    val shape = RoundedCornerShape(cornerRadius)

    val scale by animateFloatAsState(
        targetValue = if (pressed && isClickable) 0.97f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "ledgeCardScale"
    )

    val isEditorialFlat = onClick == null && (variant == LedgeCardVariant.FLAT || variant == LedgeCardVariant.RAISED) && tone == Tone.NEUTRAL

    val faceBackground: Color = when {
        isEditorialFlat -> Color.Transparent
        variant == LedgeCardVariant.FLAT -> {
            if (tone == Tone.NEUTRAL) tokens.surface
            else lerp(tokens.surface, toneColors.container, 0.32f)
        }
        variant == LedgeCardVariant.RAISED -> {
            if (tone == Tone.NEUTRAL) tokens.surface
            else lerp(tokens.surface, toneColors.container, 0.28f)
        }
        variant == LedgeCardVariant.TINTED -> toneColors.container.copy(alpha = if (tokens.isDark) 0.72f else 0.86f)
        else -> {
            if (tone == Tone.NEUTRAL) tokens.surfaceSunken.copy(alpha = 0.6f)
            else lerp(tokens.surfaceSunken, toneColors.container, 0.28f)
        }
    }

    val borderColor: Color = when {
        isEditorialFlat -> Color.Transparent
        variant == LedgeCardVariant.TINTED && tone != Tone.NEUTRAL -> toneColors.border.copy(alpha = 0.65f)
        onClick != null -> tokens.hairline.copy(alpha = 0.75f)
        else -> Color.Transparent
    }

    val ledgeColor: Color = when {
        ledgeDp <= 0.dp -> Color.Transparent
        !enabled && onClick != null -> tokens.muted.ledge
        tone == Tone.NEUTRAL -> {
            if (contextPalette != null) lerp(tokens.neutral.ledge, contextPalette.cardBorder, 0.65f)
            else tokens.neutral.ledge
        }
        else -> toneColors.border
    }

    val foregroundColor: Color = when {
        !enabled && onClick != null -> tokens.inkTertiary
        variant == LedgeCardVariant.TINTED && tone != Tone.NEUTRAL -> toneColors.onContainer
        else -> tokens.inkPrimary
    }

    val pressOffset = if (pressed && isClickable && ledgeDp > 0.dp) 2.dp else 0.dp

    val semanticsModifier = when {
        onClick != null -> Modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            if (contentDescription != null) {
                this.contentDescription = contentDescription
            }
            if (!enabled) {
                disabled()
            } else {
                this.onClick(label = contentDescription) {
                    onClick()
                    true
                }
            }
        }
        contentDescription != null -> Modifier.semantics {
            this.contentDescription = contentDescription
        }
        else -> Modifier
    }

    val gestureModifier = if (enabled && onClick != null) {
        Modifier
            .kitSwitchFocusTarget(
                enabled = true,
                onFocusedChanged = { isFocused = it },
                onActivate = onClick
            )
            .pointerInput(enabled, onClick) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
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
    } else {
        Modifier.kitSwitchFocusTarget(
            enabled = false,
            onFocusedChanged = { isFocused = false },
            onActivate = {}
        )
    }

    val shadowElevation = 0.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.heightIn(min = 48.dp) else Modifier)
            .scale(scale)
            .clip(shape)
            .then(semanticsModifier)
            .then(gestureModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isEditorialFlat) {
                        Modifier.background(Color.Transparent)
                    } else if (surfaceRecipe != null) {
                        Modifier.maishaSurface(
                            recipe = resolvedRecipe,
                            tone = tone,
                            tokens = tokens,
                            lowTier = lowTier,
                            cornerRadius = cornerRadius,
                            customBaseColor = null,
                            borderColorOverride = if (isFocused) tokens.brand.accent else borderColor,
                            includeOuterShadow = false,
                            pattern = pattern
                        )
                    } else {
                        Modifier
                            .clip(shape)
                            .background(faceBackground)
                            .then(
                                if (borderColor != Color.Transparent) {
                                    Modifier.border(BorderStroke(1.dp, borderColor), shape)
                                } else {
                                    Modifier
                                }
                            )
                    }
                )
                .then(
                    if (isFocused) {
                        Modifier.border(BorderStroke(2.5.dp, tokens.brand.accent), shape)
                    } else {
                        Modifier
                    }
                )
                .padding(
                    if (isEditorialFlat) PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    else contentPadding
                )
        ) {
            CompositionLocalProvider(LocalContentColor provides foregroundColor) {
                content()
            }
            if (isEditorialFlat && variant == LedgeCardVariant.RAISED) {
                androidx.compose.material3.HorizontalDivider(
                    thickness = 0.75.dp,
                    color = tokens.hairline.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}
