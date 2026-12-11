package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.RiskChip
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

/**
 * Visual action zones organizing player choices on the Actions tab.
 */
enum class ActionZoneType(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val tone: Tone
) {
    CARE(
        titleRes = R.string.action_zone_care_title,
        subtitleRes = R.string.action_zone_care_subtitle,
        tone = Tone.POSITIVE
    ),
    EARN(
        titleRes = R.string.action_zone_earn_title,
        subtitleRes = R.string.action_zone_earn_subtitle,
        tone = Tone.BRAND
    ),
    GROW(
        titleRes = R.string.action_zone_grow_title,
        subtitleRes = R.string.action_zone_grow_subtitle,
        tone = Tone.WARM
    ),
    LIVE(
        titleRes = R.string.action_zone_live_title,
        subtitleRes = R.string.action_zone_live_subtitle,
        tone = Tone.INFO
    ),
    RISK(
        titleRes = R.string.action_zone_risk_title,
        subtitleRes = R.string.action_zone_risk_subtitle,
        tone = Tone.DANGER
    )
}

/**
 * Odds expressed cleanly in plain language for high-risk or destructive confirmation sheets.
 */
enum class ActionOddsTier(@StringRes val labelRes: Int, val tone: Tone) {
    LIKELY(R.string.action_odds_likely, Tone.POSITIVE),
    COIN_FLIP(R.string.action_odds_coin_flip, Tone.WARNING),
    LONG_SHOT(R.string.action_odds_long_shot, Tone.DANGER),
    SEVERE_RISK(R.string.action_odds_severe, Tone.DANGER);

    companion object {
        fun fromSuccessPercent(percent: Int): ActionOddsTier = when {
            percent >= 70 -> LIKELY
            percent >= 45 -> COIN_FLIP
            percent >= 25 -> LONG_SHOT
            else -> SEVERE_RISK
        }
    }
}

@Immutable
data class ActionConfirmSpec(
    val title: String,
    val subtitle: String,
    val description: String,
    val confirmLabel: String,
    val oddsTier: ActionOddsTier,
    val riskLevel: ActivityRiskLevel,
    val isDestructive: Boolean = false,
    val leadingIcon: ImageVector = AppIcons.UnderworldHeat
)

/**
 * Illustrated pure-vector Canvas header tile for an action zone ([CARE], [EARN], [GROW], [LIVE], [RISK])
 * or the primary Prison Yard zone. Allocates all gradients and geometry inside `drawWithCache`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZoneHeaderTile(
    zone: ActionZoneType,
    optionCount: Int,
    modifier: Modifier = Modifier,
    customTitle: String? = null,
    customSubtitle: String? = null,
    highlightBadge: String? = null,
    isPrisonPrimary: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(zone.tone)
    val title = customTitle ?: stringResource(zone.titleRes)
    val subtitle = customSubtitle ?: stringResource(zone.subtitleRes)
    val icon = when {
        isPrisonPrimary -> AppIcons.forActionCategory(ActionCategoryIcon.PRISON)
        zone == ActionZoneType.CARE -> AppIcons.Health
        zone == ActionZoneType.EARN -> AppIcons.forActionCategory(ActionCategoryIcon.SIDE_HUSTLES)
        zone == ActionZoneType.GROW -> AppIcons.forActionCategory(ActionCategoryIcon.SKILLS_MASTERY)
        zone == ActionZoneType.LIVE -> AppIcons.forActionCategory(ActionCategoryIcon.RELOCATION)
        else -> AppIcons.forActionCategory(ActionCategoryIcon.CRIME)
    }

    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(BorderStroke(1.dp, toneColors.border), shape)
            .drawWithCache {
                val grad = Brush.linearGradient(
                    colors = listOf(
                        toneColors.container,
                        tokens.surface
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                val accentColor = toneColors.accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                val accentSoft = toneColors.accent.copy(alpha = if (tokens.isDark) 0.12f else 0.07f)
                val w = size.width
                val h = size.height
                val motifPath = Path().apply {
                    when (zone) {
                        ActionZoneType.CARE -> {
                            // Rolling hills + sunrise arc
                            moveTo(w * 0.56f, h)
                            cubicTo(w * 0.68f, h * 0.35f, w * 0.84f, h * 0.50f, w, h * 0.24f)
                            lineTo(w, h)
                            close()
                        }
                        ActionZoneType.EARN -> {
                            // Rising chart steps
                            moveTo(w * 0.60f, h * 0.86f)
                            lineTo(w * 0.72f, h * 0.62f)
                            lineTo(w * 0.82f, h * 0.68f)
                            lineTo(w * 0.96f, h * 0.26f)
                        }
                        ActionZoneType.GROW -> {
                            // Ascending leaf / flame curve
                            moveTo(w * 0.64f, h)
                            quadraticTo(w * 0.74f, h * 0.34f, w * 0.95f, h * 0.18f)
                            quadraticTo(w * 0.92f, h * 0.72f, w * 0.64f, h)
                            close()
                        }
                        ActionZoneType.LIVE -> {
                            // Horizon flight/compass arc
                            moveTo(w * 0.54f, h * 0.82f)
                            quadraticTo(w * 0.76f, h * 0.14f, w * 0.96f, h * 0.44f)
                        }
                        ActionZoneType.RISK -> {
                            // Jagged risk chevron band
                            moveTo(w * 0.62f, h)
                            lineTo(w * 0.74f, h * 0.36f)
                            lineTo(w * 0.83f, h * 0.62f)
                            lineTo(w * 0.96f, h * 0.18f)
                            lineTo(w, h)
                            close()
                        }
                    }
                }
                val ringCenter = Offset(w * 0.88f, h * 0.32f)
                val ringRadius = h * 0.48f
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)

                onDrawBehind {
                    drawRect(brush = grad)
                    drawCircle(color = accentSoft, radius = ringRadius * 1.15f, center = ringCenter)
                    drawCircle(color = accentColor, radius = ringRadius * 0.62f, center = ringCenter)
                    if (zone == ActionZoneType.EARN || zone == ActionZoneType.LIVE) {
                        drawPath(path = motifPath, color = accentColor, style = stroke)
                    } else {
                        drawPath(path = motifPath, color = accentColor)
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { heading() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(toneColors.accent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = toneColors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!highlightBadge.isNullOrBlank()) {
                        StatusPill(
                            label = highlightBadge,
                            tone = zone.tone
                        )
                    } else if (optionCount > 0) {
                        StatusPill(
                            label = pluralStringResource(R.plurals.actions_zone_count, optionCount, optionCount),
                            tone = Tone.NEUTRAL
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Modal bottom confirmation sheet for destructive or risky actions.
 * Uses [SheetScaffold] (`Column + verticalScroll` + sticky CTA bar) and explicitly states the odds in words.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionConfirmSheet(
    spec: ActionConfirmSpec,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = spec.title,
        subtitle = spec.subtitle,
        leadingIcon = spec.leadingIcon,
        tone = if (spec.isDestructive || spec.riskLevel >= ActivityRiskLevel.HIGH) Tone.DANGER else Tone.WARNING,
        onDismiss = onDismiss,
        bottomBar = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = spec.confirmLabel,
                    onClick = onConfirm,
                    variant = if (spec.isDestructive || spec.riskLevel >= ActivityRiskLevel.HIGH) {
                        LedgeButtonVariant.DANGER
                    } else {
                        LedgeButtonVariant.PRIMARY
                    },
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
                LedgeButton(
                    text = stringResource(R.string.btn_cancel),
                    onClick = onDismiss,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }
        }
    ) {
        ActionConfirmSheetBody(spec = spec)
    }
}

/**
 * Interior body of [ActionConfirmSheet], extracted for clean screenshot tests & previews.
 */
@Composable
fun ActionConfirmSheetContent(
    spec: ActionConfirmSpec,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffoldContent(
        title = spec.title,
        subtitle = spec.subtitle,
        leadingIcon = spec.leadingIcon,
        tone = if (spec.isDestructive || spec.riskLevel >= ActivityRiskLevel.HIGH) Tone.DANGER else Tone.WARNING,
        onDismiss = onDismiss,
        bottomBar = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = spec.confirmLabel,
                    onClick = onConfirm,
                    variant = if (spec.isDestructive || spec.riskLevel >= ActivityRiskLevel.HIGH) {
                        LedgeButtonVariant.DANGER
                    } else {
                        LedgeButtonVariant.PRIMARY
                    },
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
                LedgeButton(
                    text = stringResource(R.string.btn_cancel),
                    onClick = onDismiss,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }
        }
    ) {
        ActionConfirmSheetBody(spec = spec)
    }
}

@Composable
private fun ActionConfirmSheetBody(spec: ActionConfirmSpec) {
    val tokens = MaishaKitTheme.tokens
    val oddsText = stringResource(spec.oddsTier.labelRes)
    val oddsCd = stringResource(R.string.action_confirm_cd_fmt, spec.description, oddsText)

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = spec.oddsTier.tone,
        hasLedge = false,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = oddsCd }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.action_odds_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                StatusPill(
                    label = oddsText,
                    tone = spec.oddsTier.tone
                )
            }
            RiskChip(riskLevel = spec.riskLevel)
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    LedgeCard(
        variant = LedgeCardVariant.SUNKEN,
        tone = Tone.NEUTRAL,
        hasLedge = false,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = spec.description,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.inkPrimary
        )
    }
}
