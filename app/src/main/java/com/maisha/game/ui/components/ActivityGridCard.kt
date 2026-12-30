package com.maisha.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.MaishaKitTheme

/**
 * Risk tier for arcade activity tiles.
 */
enum class ActivityRiskLevel {
    SAFE,
    LOW,
    MODERATE,
    HIGH,
    UNDERWORLD
}

/**
 * Arcade-style 2-column activity tile featuring a bold icon medallion,
 * energy cost pips, risk rating chip, and spring squash physics on tap.
 */
@Composable
fun ActivityGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    energyCost: Int = 1,
    riskLevel: ActivityRiskLevel = ActivityRiskLevel.SAFE,
    trailingBadge: String? = null,
    questHint: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkName: String = CardArtworkCatalog.forActionTopic(title)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "activityCardScale"
    )

    val tokens = MaishaKitTheme.tokens
    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) tokens.surface else tokens.surfaceSunken
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = if (questHint != null) 1.5.dp else 1.dp,
            color = when {
                questHint != null -> tokens.warning.accent.copy(alpha = 0.7f)
                else -> tokens.hairline
            }
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Top Row: Clean Icon Medallion & Optional Alert Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconTint.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) iconTint else tokens.inkTertiary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                if (trailingBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = tokens.danger.accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = trailingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.danger.accent,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Title & Subtitle
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaishaKitTheme.tokens.inkPrimary else MaishaKitTheme.tokens.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom Row: Risk Chip & Quest Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RiskBadgeChip(riskLevel = riskLevel)

                if (questHint != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "QUEST",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaishaKitTheme.tokens.warning.accent,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun RiskBadgeChip(riskLevel: ActivityRiskLevel) {
    val (label, bg, fg) = when (riskLevel) {
        ActivityRiskLevel.SAFE -> Triple("Safe", MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f), MaishaKitTheme.tokens.positive.accent)
        ActivityRiskLevel.LOW -> Triple("Low Risk", TealPrimary.copy(alpha = 0.12f), TealPrimary)
        ActivityRiskLevel.MODERATE -> Triple("Moderate", MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.14f), MaishaKitTheme.tokens.warning.accent)
        ActivityRiskLevel.HIGH -> Triple("High Stakes", MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.14f), MaishaKitTheme.tokens.danger.accent)
        ActivityRiskLevel.UNDERWORLD -> Triple("Underworld", RoyalIndigo.copy(alpha = 0.16f), RoyalIndigo)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
