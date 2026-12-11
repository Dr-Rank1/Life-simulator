package com.maisha.game.ui.kit

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import kotlinx.collections.immutable.persistentListOf

@Preview(
    name = "Kit Surface & Buttons - Light 360dp 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true
)
@Preview(
    name = "Kit Surface & Buttons - Dark 360dp 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun KitSurfaceAndButtonsPreview() {
    val isDark = android.content.res.Configuration.UI_MODE_NIGHT_YES ==
        (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK)
    MaishaTheme(darkTheme = isDark, reducedMotion = true) {
        val tokens = MaishaKitTheme.tokens
        Column(
            modifier = Modifier
                .background(tokens.canvas)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LedgeCard(variant = LedgeCardVariant.RAISED, tone = Tone.BRAND, onClick = {}) {
                Text("Sunrise Career Boost")
            }
            LedgeCard(variant = LedgeCardVariant.TINTED, tone = Tone.POSITIVE) {
                Text("Savings Dividend Ready")
            }
            LedgeCard(variant = LedgeCardVariant.SUNKEN) {
                Text("Sunken Summary Well")
            }
            LedgeButton(
                text = "Take Leap",
                onClick = {},
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.LARGE,
                fillMaxWidth = true
            )
            LedgeButton(
                text = "Declare Bankruptcy",
                onClick = {},
                variant = LedgeButtonVariant.DANGER,
                size = LedgeButtonSize.SMALL
            )
        }
    }
}

@Preview(
    name = "Kit Stats, Chips & Patterns - Light 360dp 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true
)
@Preview(
    name = "Kit Stats, Chips & Patterns - Dark 360dp 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun KitStatsChipsAndPatternsPreview() {
    val isDark = android.content.res.Configuration.UI_MODE_NIGHT_YES ==
        (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK)
    MaishaTheme(darkTheme = isDark, reducedMotion = true) {
        val tokens = MaishaKitTheme.tokens
        Column(
            modifier = Modifier
                .background(tokens.canvas)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatOrbRow(
                items = persistentListOf(
                    StatOrbData("hp", "Health", 84, AppIcons.Health, delta = 4),
                    StatOrbData("sm", "Smarts", 64, AppIcons.Smarts, delta = -2),
                    StatOrbData("st", "Stress", 28, AppIcons.UnderworldHeat, invertPolarity = true)
                )
            )
            StatBar(label = "Savings Target", value = 72, icon = AppIcons.BankVault, delta = 6)
            ListRow(
                title = "Clinic Checkup",
                subtitle = "Routine preventive visit",
                icon = AppIcons.HealthClinic,
                tone = Tone.POSITIVE,
                trailingContent = { RiskChip(ActivityRiskLevel.SAFE) },
                onClick = {}
            )
            EmptyState(
                title = "No Active Ventures",
                body = "Start a side business or learn a trade certification.",
                ctaLabel = "Browse Trades",
                onCtaClick = {}
            )
            LockedState(
                title = "Property Mortgage",
                unlockRequirement = "Age 18 & Credit 580+",
                progress = 0.65f,
                progressLabel = "520 / 580"
            )
            InlineBanner(
                severity = BannerSeverity.WARNING,
                message = "High debt service ratio may lower credit rating."
            )
            SkeletonCard(animated = false)
        }
    }
}

@Preview(
    name = "Kit SheetScaffold - Light 360dp 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true
)
@Preview(
    name = "Kit SheetScaffold - Dark 360dp 1.3x",
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun KitSheetScaffoldPreview() {
    val isDark = android.content.res.Configuration.UI_MODE_NIGHT_YES ==
        (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK)
    MaishaTheme(darkTheme = isDark, reducedMotion = true) {
        val tokens = MaishaKitTheme.tokens
        Column(modifier = Modifier.background(tokens.surface)) {
            SheetScaffoldContent(
                title = "Market Portfolio",
                subtitle = "Allocate funds safely across asset classes",
                leadingIcon = AppIcons.MarketsChart,
                tone = Tone.BRAND,
                onDismiss = {},
                bottomBar = {
                    LedgeButton(
                        text = "Rebalance Portfolio",
                        onClick = {},
                        fillMaxWidth = true
                    )
                }
            ) {
                InlineBanner(
                    severity = BannerSeverity.INFO,
                    message = "Diversified bonds cushion recession shocks."
                )
                StatBar(label = "Index ETF", value = 60, icon = AppIcons.MarketsChart)
            }
        }
    }
}
