package com.maisha.game.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.kit.PriceChip
import com.maisha.game.ui.kit.RiskChip
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.kit.kitSwitchFocusTarget
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight

enum class ActionCardAccent {
    DEFAULT,
    CARE,
    RISK,
    GOLD
}

/**
 * Unified tactile action card shared across the Actions tab and action sub-sheets.
 *
 * Renders:
 * - Semantic [Tone] icon medallion
 * - Title and optional single-line outcome promise (`+Health · -Energy`)
 * - Cost pips (energy pips + optional currency [PriceChip])
 * - [RiskChip], [AgeLockChip] / lock reason badge, and a "Used this year" [StatusPill]
 * - Uses [LedgeCard] 3D spring squash + haptic feedback with theme-neutral tokens for Light and Dark modes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActionCard(
    icon: ImageVector,
    title: String,
    description: String,
    metaLabel: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: ActionCardAccent = ActionCardAccent.DEFAULT,
    questHint: String? = null,
    riskLabel: String? = null,
    energyCost: Int? = null,
    @Suppress("UNUSED_PARAMETER") artworkName: String = CardArtworkCatalog.forActionTopic(title),
    outcomePromise: String? = null,
    cashCost: String? = null,
    cashAffordable: Boolean = true,
    riskLevel: ActivityRiskLevel? = null,
    requiredAge: Int? = null,
    ageUnlocked: Boolean = true,
    lockReason: String? = null,
    usedThisYear: Boolean = false,
    trailingBadge: String? = null,
    reasonTag: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val effectiveEnabled = enabled && lockReason == null && (requiredAge == null || ageUnlocked)
    val baseTone = when (accent) {
        ActionCardAccent.CARE -> Tone.POSITIVE
        ActionCardAccent.RISK -> Tone.DANGER
        ActionCardAccent.GOLD -> Tone.WARM
        ActionCardAccent.DEFAULT -> Tone.BRAND
    }
    val cardTone = when {
        !effectiveEnabled -> Tone.MUTED
        usedThisYear -> Tone.NEUTRAL
        accent == ActionCardAccent.DEFAULT -> Tone.NEUTRAL
        else -> baseTone
    }
    val medallionTone = if (effectiveEnabled) baseTone else Tone.MUTED
    val medallionColors = tokens.resolve(medallionTone)

    val resolvedPromise = outcomePromise ?: description.ifBlank { metaLabel ?: "" }
    val resolvedRiskLevel = riskLevel ?: riskLabel?.let(::parseRiskLevelLabel)
    val cdParts = buildList {
        add(title)
        if (resolvedPromise.isNotBlank()) add(resolvedPromise)
        if (usedThisYear) add(stringResource(R.string.action_used_this_year))
        if (lockReason != null) add(lockReason)
    }
    val cdJoined = cdParts.joinToString(". ")
    val reducedMotion = LocalReducedMotion.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && effectiveEnabled) 0.988f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "actionRowScale"
    )
    val rowBg = when {
        !effectiveEnabled -> Color.Transparent
        pressed || isFocused -> tokens.surfaceElevated
        accent == ActionCardAccent.RISK -> tokens.danger.container.copy(alpha = 0.24f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .scale(pressScale)
            .clip(RoundedCornerShape(10.dp))
            .background(rowBg)
            .then(
                if (isFocused) {
                    Modifier.border(BorderStroke(1.5.dp, tokens.brand.accent), RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = cdJoined
                if (!effectiveEnabled) {
                    disabled()
                } else {
                    this.onClick(label = cdJoined) {
                        onClick()
                        true
                    }
                }
            }
            .kitSwitchFocusTarget(
                enabled = effectiveEnabled,
                onFocusedChanged = { isFocused = it },
                onActivate = onClick
            )
            .then(
                if (effectiveEnabled) {
                    Modifier.pointerInput(effectiveEnabled, onClick) {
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
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val ctxPalette = if (effectiveEnabled && accent == ActionCardAccent.DEFAULT) {
                com.maisha.game.ui.theme.LocalMaishaContext.current?.palette(tokens.isDark)
            } else {
                null
            }
            val plateBg = if (ctxPalette != null) {
                androidx.compose.ui.graphics.lerp(medallionColors.container, ctxPalette.cardTint, 0.55f)
            } else {
                medallionColors.container
            }
            val plateBorder = if (ctxPalette != null) {
                androidx.compose.ui.graphics.lerp(medallionColors.border, ctxPalette.cardBorder, 0.72f)
            } else {
                medallionColors.border
            }
            val plateTint = if (ctxPalette != null) {
                androidx.compose.ui.graphics.lerp(medallionColors.accent, ctxPalette.accent, 0.65f)
            } else {
                medallionColors.accent
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(plateBg)
                    .border(BorderStroke(1.dp, plateBorder), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (!effectiveEnabled && lockReason != null) AppIcons.Lock else icon,
                    contentDescription = null,
                    tint = plateTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (effectiveEnabled) tokens.inkPrimary else tokens.inkTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!trailingBadge.isNullOrBlank()) {
                        StatusPill(
                            label = trailingBadge,
                            tone = if (accent == ActionCardAccent.RISK) Tone.DANGER else baseTone
                        )
                    }
                }

                if (!reasonTag.isNullOrBlank()) {
                    TagChip(
                        label = reasonTag,
                        tone = baseTone,
                        leadingIcon = AppIcons.Sunrise
                    )
                }

                if (resolvedPromise.isNotBlank()) {
                    Text(
                        text = resolvedPromise,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (effectiveEnabled) tokens.inkSecondary else tokens.inkTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!metaLabel.isNullOrBlank() && outcomePromise != null && metaLabel != resolvedPromise) {
                    Text(
                        text = metaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val hasMetadataRow = energyCost != null ||
                    cashCost != null ||
                    resolvedRiskLevel != null ||
                    requiredAge != null ||
                    lockReason != null ||
                    usedThisYear ||
                    !questHint.isNullOrBlank()

                if (hasMetadataRow) {
                    Spacer(modifier = Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (usedThisYear) {
                            StatusPill(
                                label = stringResource(R.string.action_used_this_year),
                                tone = Tone.MUTED,
                                leadingIcon = Icons.Rounded.CheckCircle
                            )
                        }
                        if (energyCost != null && energyCost > 0) {
                            EnergyCostPips(cost = energyCost)
                        }
                        if (!cashCost.isNullOrBlank()) {
                            PriceChip(
                                formattedPrice = cashCost,
                                affordable = cashAffordable
                            )
                        }
                        if (resolvedRiskLevel != null) {
                            RiskChip(riskLevel = resolvedRiskLevel)
                        }
                        if (requiredAge != null && !ageUnlocked) {
                            AgeLockChip(
                                requiredAge = requiredAge,
                                unlocked = false
                            )
                        }
                        if (!lockReason.isNullOrBlank()) {
                            StatusPill(
                                label = lockReason,
                                tone = Tone.MUTED,
                                leadingIcon = AppIcons.Lock
                            )
                        }
                        if (!questHint.isNullOrBlank()) {
                            StatusPill(
                                label = questHint,
                                tone = Tone.POSITIVE
                            )
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (effectiveEnabled) tokens.inkSecondary else tokens.inkTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = tokens.hairline.copy(alpha = 0.55f),
            modifier = Modifier.padding(start = 54.dp)
        )
    }
}

@Composable
internal fun EnergyCostPips(
    cost: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val warnColors = tokens.resolve(Tone.WARNING)
    val clamped = cost.coerceIn(1, 3)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(warnColors.container)
            .border(BorderStroke(1.dp, warnColors.border), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = AppIcons.NavActions,
            contentDescription = null,
            tint = warnColors.accent,
            modifier = Modifier.size(12.dp)
        )
        repeat(clamped) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(warnColors.accent)
            )
        }
        Spacer(modifier = Modifier.width(1.dp))
        Text(
            text = stringResource(R.string.action_cost_energy_fmt, clamped),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = warnColors.onContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun parseRiskLevelLabel(label: String): ActivityRiskLevel {
    val lower = label.lowercase()
    return when {
        "underworld" in lower -> ActivityRiskLevel.UNDERWORLD
        "high" in lower || "extreme" in lower -> ActivityRiskLevel.HIGH
        "mod" in lower || "med" in lower -> ActivityRiskLevel.MODERATE
        "low" in lower -> ActivityRiskLevel.LOW
        else -> ActivityRiskLevel.SAFE
    }
}
