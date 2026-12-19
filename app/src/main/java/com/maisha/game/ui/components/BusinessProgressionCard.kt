// app/src/main/java/com/maisha/game/ui/components/BusinessProgressionCard.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import com.maisha.game.ui.theme.MaishaKitTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessProgressionCard(
    business: Business,
    countryCode: String,
    onLaunchProduct: (String) -> Unit,
    onScaleTeam: (String) -> Unit,
    onPivot: (Business) -> Unit,
    onRaiseCapital: (Business) -> Unit,
    onSellBusiness: (Business) -> Unit,
    onLiquidateBusiness: (Business) -> Unit,
    canHireFamily: Boolean = false,
    onHireFamily: (Business) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val founderStake = (business.valuation.toLong() * business.equityShare / 100).toInt()
    val scaleCost = EconomyScaler.scaleAmount(25_000, countryCode) * (business.stage.ordinal + 1)
    val liquidationEstimate = (business.valuation * 0.18f).toInt().coerceAtLeast(1_000)

    val isProfitable = business.revenue >= business.annualBurn
    val netCashflow = business.revenue - business.annualBurn

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.teal.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.teal.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_achievement_wealth",
                maxAlpha = 0.20f,
                scale = 1.12f,
                leftFadeEndFraction = 0.44f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 132.dp, height = 104.dp)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Header: Company Name, Industry & Founder Stake Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(TealPrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Rocket,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = business.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (business.founderName.isNotBlank()) {
                                "${businessIndustryText(business.industry)} · ${stringResource(R.string.estate_business_founder_fmt, business.founderGeneration, business.founderName)}"
                            } else {
                                businessIndustryText(business.industry)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(
                            R.string.format_founder_equity_share,
                            business.equityShare,
                            formatMoney(founderStake, countryCode)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Milestone Stepper: 5 Company Stages
            CompanyStageMilestoneStepper(
                currentStage = business.stage,
                modifier = Modifier.fillMaxWidth()
            )

            // Comparative Financial Flow: Revenue vs. Burn & Valuation
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaishaKitTheme.tokens.surface,
                border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_annual_revenue),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.inkTertiary
                            )
                            Text(
                                text = stringResource(
                                    R.string.format_annual_rev_metric,
                                    formatMoney(business.revenue, countryCode)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.positive.accent
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.label_net_cashflow),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.inkTertiary
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isProfitable) MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f) else MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (isProfitable) {
                                        "+${formatMoney(netCashflow, countryCode)}"
                                    } else {
                                        "-${formatMoney(-netCashflow, countryCode)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isProfitable) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.label_burn_rate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.inkTertiary
                            )
                            Text(
                                text = stringResource(
                                    R.string.format_annual_burn_metric,
                                    formatMoney(business.annualBurn, countryCode)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.danger.accent
                            )
                        }
                    }

                    // Proportional Visual Bar for Revenue vs Burn
                    val totalFlow = (business.revenue + business.annualBurn).coerceAtLeast(1).toFloat()
                    val revenueShare = (business.revenue.toFloat() / totalFlow).coerceIn(0.05f, 0.95f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaishaKitTheme.tokens.hairline)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(revenueShare)
                                .height(8.dp)
                                .background(MaishaKitTheme.tokens.positive.accent)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f - revenueShare)
                                .height(8.dp)
                                .background(MaishaKitTheme.tokens.danger.accent)
                        )
                    }

                    // Valuation & Status Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isProfitable) {
                                stringResource(R.string.label_cashflow_profitable)
                            } else {
                                stringResource(R.string.label_cashflow_burning)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isProfitable) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "${stringResource(R.string.label_enterprise_valuation)}: ${formatMoney(business.valuation, countryCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary
                        )
                    }
                }
            }

            // Operations, Morale & Product Quality Gauges
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Morale Row
                val moraleLabel = when {
                    business.teamMorale >= 75 -> stringResource(R.string.label_morale_inspired)
                    business.teamMorale >= 50 -> stringResource(R.string.label_morale_stable)
                    business.teamMorale >= 25 -> stringResource(R.string.label_morale_strained)
                    else -> stringResource(R.string.label_morale_crisis)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.label_team_morale)}: ${business.teamMorale}% ($moraleLabel)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                    Text(
                        text = stringResource(R.string.format_business_employees, business.employeeCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { business.teamMorale / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (business.teamMorale >= 50) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent,
                    trackColor = MaishaKitTheme.tokens.hairline
                )

                // Product Quality Row
                val qualityLabel = when {
                    business.productQuality >= 80 -> stringResource(R.string.label_quality_leader)
                    business.productQuality >= 60 -> stringResource(R.string.label_quality_high)
                    business.productQuality >= 40 -> stringResource(R.string.label_quality_standard)
                    else -> stringResource(R.string.label_quality_mvp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.label_product_quality)}: ${business.productQuality}% ($qualityLabel)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                    val profitColor = if (business.lastYearProfit >= 0) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent
                    val profitText = if (business.lastYearProfit >= 0) {
                        stringResource(R.string.format_business_profit, formatMoney(business.lastYearProfit, countryCode))
                    } else {
                        stringResource(R.string.format_business_loss, formatMoney(-business.lastYearProfit, countryCode))
                    }
                    Text(
                        text = profitText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = profitColor
                    )
                }
                LinearProgressIndicator(
                    progress = { business.productQuality / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = TealPrimary,
                    trackColor = MaishaKitTheme.tokens.hairline
                )
            }

            // Action Done Banner if taken this year
            if (business.actionDoneThisYear) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaishaKitTheme.tokens.canvas,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.msg_business_action_done),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Interactive Decision Cards & Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Launch Product / Service
                    Button(
                        onClick = { onLaunchProduct(business.id) },
                        enabled = !business.actionDoneThisYear,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(AppIcons.Rocket, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_launch_product))
                    }

                    // 2. Scale Operations
                    OutlinedButton(
                        onClick = { onScaleTeam(business.id) },
                        enabled = !business.actionDoneThisYear,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TealPrimary)
                    ) {
                        Icon(AppIcons.Career, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(R.string.btn_scale_expand)} (${formatMoney(scaleCost, countryCode)})",
                            color = TealPrimary
                        )
                    }

                    // 3. Raise Capital (if equity >= 25% and not ENTERPRISE)
                    if (business.equityShare >= 25 && business.stage != CompanyStage.ENTERPRISE) {
                        OutlinedButton(
                            onClick = { onRaiseCapital(business) },
                            enabled = !business.actionDoneThisYear,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent)
                        ) {
                            Icon(AppIcons.Money, contentDescription = null, tint = MaishaKitTheme.tokens.warning.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_raise_capital), color = MaishaKitTheme.tokens.warning.accent)
                        }
                    }

                    // 4. Pivot Industry
                    OutlinedButton(
                        onClick = { onPivot(business) },
                        enabled = !business.actionDoneThisYear,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(AppIcons.Travel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_pivot_business))
                    }

                    // 4b. Hire Family / Ally
                    if (canHireFamily && business.familyEmployeeIds.size < 3) {
                        OutlinedButton(
                            onClick = { onHireFamily(business) },
                            enabled = !business.actionDoneThisYear,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TealPrimary)
                        ) {
                            Icon(AppIcons.Family, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_hire_family_business), color = TealPrimary)
                        }
                    }

                    // 5. Sell / Exit Business
                    OutlinedButton(
                        onClick = { onSellBusiness(business) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.positive.accent)
                    ) {
                        Text(
                            text = stringResource(R.string.format_founder_cashout, formatMoney(founderStake, countryCode)),
                            color = MaishaKitTheme.tokens.positive.accent
                        )
                    }

                    // 6. Liquidate Residual
                    OutlinedButton(
                        onClick = { onLiquidateBusiness(business) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent)
                    ) {
                        Text(
                            text = stringResource(R.string.format_liquidation_recovery, formatMoney(liquidationEstimate, countryCode)),
                            color = MaishaKitTheme.tokens.danger.accent
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * 5-Node Visual Company Stage Stepper (BOOTSTRAP -> SEED -> GROWTH -> EXPANSION -> ENTERPRISE)
 */
@Composable
private fun CompanyStageMilestoneStepper(
    currentStage: CompanyStage,
    modifier: Modifier = Modifier
) {
    val stages = CompanyStage.entries
    val currentIndex = currentStage.ordinal

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaishaKitTheme.tokens.canvas)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { index, stage ->
                val isCompleted = index < currentIndex
                val isCurrent = index == currentIndex

                val nodeBg = when {
                    isCurrent -> MaishaKitTheme.tokens.warning.accent
                    isCompleted -> TealPrimary
                    else -> MaishaKitTheme.tokens.hairline
                }
                val textColor = when {
                    isCurrent || isCompleted -> MaishaKitTheme.tokens.surface
                    else -> MaishaKitTheme.tokens.inkTertiary
                }

                // Node Circle
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(nodeBg)
                        .then(
                            if (isCurrent) Modifier.border(2.dp, MaishaKitTheme.tokens.inkPrimary, CircleShape) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }

                // Connecting line between nodes
                if (index < stages.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .padding(horizontal = 2.dp)
                            .background(
                                if (index < currentIndex) TealPrimary else MaishaKitTheme.tokens.hairline
                            )
                    )
                }
            }
        }

        // Current Stage Title Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_stage_stepper_step, currentIndex + 1),
                style = MaterialTheme.typography.labelSmall,
                color = MaishaKitTheme.tokens.inkTertiary
            )
            Text(
                text = stageLabel(currentStage),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaishaKitTheme.tokens.warning.accent
            )
        }
    }
}

@Composable
fun stageLabel(stage: CompanyStage): String = when (stage) {
    CompanyStage.BOOTSTRAP -> stringResource(R.string.stage_bootstrap)
    CompanyStage.SEED -> stringResource(R.string.stage_seed)
    CompanyStage.GROWTH -> stringResource(R.string.stage_growth)
    CompanyStage.EXPANSION -> stringResource(R.string.stage_expansion)
    CompanyStage.ENTERPRISE -> stringResource(R.string.stage_enterprise)
}

@Composable
fun businessIndustryText(industry: BusinessIndustry): String = when (industry) {
    BusinessIndustry.TECH -> stringResource(R.string.industry_tech)
    BusinessIndustry.RETAIL -> stringResource(R.string.industry_retail)
    BusinessIndustry.FOOD -> stringResource(R.string.industry_food)
    BusinessIndustry.REAL_ESTATE -> stringResource(R.string.industry_real_estate)
    BusinessIndustry.ENTERTAINMENT -> stringResource(R.string.industry_entertainment)
}
