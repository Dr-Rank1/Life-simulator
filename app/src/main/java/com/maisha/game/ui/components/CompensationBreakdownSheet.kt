package com.maisha.game.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.SalaryBandPosition
import com.maisha.game.domain.career.CompensationEngine
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Prompt 50 Compensation & Equity sheet:
 * - Stacked bar breaking down Base, Bonus/Comm/OT, Allowances/13th Month, Pension Match, Insurance & Equity
 * - Salary Band min-mid-max range marker with tier badge
 * - Gross vs Take-Home tax & pension summary
 * - Vesting timeline for EquityGrants with 1-click Cash Out
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CompensationBreakdownSheet(
    character: Character,
    onCashOutEquityGrant: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val comp = remember(character.career, character.countryCode) {
        CompensationEngine.computeTotalCompensation(character)
    }

    SheetScaffold(
        title = stringResource(R.string.comp_sheet_title),
        subtitle = stringResource(R.string.comp_sheet_subtitle),
        leadingIcon = AppIcons.Wealth,
        tone = Tone.POSITIVE,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // Gross vs Net Take-Home Header Card
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.POSITIVE,
            hasLedge = false,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(
                        R.string.comp_take_home_fmt,
                        formatMoney(comp.netTakeHome, character.countryCode)
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.positive.accent
                )
                Text(
                    text = stringResource(
                        R.string.comp_gross_fmt,
                        formatMoney(comp.grossCashCompensation, character.countryCode),
                        formatMoney(comp.incomeTax, character.countryCode),
                        formatMoney(comp.employeePensionContribution, character.countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(
                        R.string.comp_total_pkg_fmt,
                        formatMoney(comp.totalPackageValue, character.countryCode)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.brand.accent
                )
            }
        }

        // Stacked Component Bar
        val variableCash = comp.annualBonus + comp.commission + comp.overtime
        val allowancesAnd13th = comp.allowancesTotal + comp.thirteenthMonthPay
        val nonCashBenefits = comp.employerPensionMatch + comp.insuranceValue + comp.vestedEquityValue
        val pkgTotal = comp.totalPackageValue.coerceAtLeast(1).toFloat()

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(tokens.surfaceSunken)
            ) {
                val slices = listOf(
                    comp.baseSalary to tokens.brand.accent,
                    variableCash to tokens.positive.accent,
                    allowancesAnd13th to tokens.info.accent,
                    nonCashBenefits to tokens.warning.accent
                ).filter { it.first > 0 }
                slices.forEach { (amount, color) ->
                    Box(
                        modifier = Modifier
                            .weight((amount / pkgTotal).coerceAtLeast(0.04f))
                            .fillMaxHeight()
                            .background(color)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(label = "Base ${formatMoney(comp.baseSalary, character.countryCode)}", tone = Tone.BRAND)
                if (variableCash > 0) {
                    StatusPill(label = "Bonus/Var ${formatMoney(variableCash, character.countryCode)}", tone = Tone.POSITIVE)
                }
                if (allowancesAnd13th > 0) {
                    val label = if (comp.thirteenthMonthPay > 0) {
                        "Allow + 13th ${formatMoney(allowancesAnd13th, character.countryCode)}"
                    } else {
                        "Allowances ${formatMoney(allowancesAnd13th, character.countryCode)}"
                    }
                    StatusPill(label = label, tone = Tone.INFO)
                }
                if (comp.employerPensionMatch > 0) {
                    StatusPill(label = "Pension Match ${formatMoney(comp.employerPensionMatch, character.countryCode)}", tone = Tone.WARM)
                }
                if (comp.insuranceValue > 0) {
                    StatusPill(label = "Health Ins ${formatMoney(comp.insuranceValue, character.countryCode)}", tone = Tone.NEUTRAL)
                }
            }
        }

        // Salary Band Position Marker
        comp.band?.let { band ->
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.BRAND,
                hasLedge = false,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.comp_band_header_fmt, band.roleLevel),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        StatusPill(
                            label = "${bandTierLabel(band.tier)} (${band.positionPct}%)",
                            tone = Tone.BRAND
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(tokens.surfaceSunken)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.weight((band.positionPct / 100f).coerceIn(0.01f, 0.99f)))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(tokens.brand.accent)
                            )
                            Spacer(modifier = Modifier.weight((1f - band.positionPct / 100f).coerceIn(0.01f, 0.99f)))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Min ${formatMoney(band.minSalary, character.countryCode)}",
                            style = TabularFigures.copy(fontSize = 11.sp, color = tokens.inkSecondary)
                        )
                        Text(
                            text = "Mid ${formatMoney(band.midSalary, character.countryCode)}",
                            style = TabularFigures.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.inkPrimary)
                        )
                        Text(
                            text = "Max ${formatMoney(band.maxSalary, character.countryCode)}",
                            style = TabularFigures.copy(fontSize = 11.sp, color = tokens.inkSecondary)
                        )
                    }
                }
            }
        }

        // Equity Grants & Vesting Timeline
        Text(
            text = stringResource(R.string.comp_equity_header),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        if (character.career.equityGrants.isEmpty()) {
            InlineBanner(
                message = "No active equity or share-option grants at current employer. Growth and tech employers award vesting grants.",
                severity = BannerSeverity.INFO
            )
        } else {
            character.career.equityGrants.forEach { grant ->
                val vestFraction = if (grant.totalUnits > 0) (grant.vestedUnits.toFloat() / grant.totalUnits).coerceIn(0f, 1f) else 0f
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, if (grant.worthless) tokens.danger.border else tokens.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = grant.employerName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                label = when {
                                    grant.worthless -> "Worthless"
                                    grant.yearsServed < grant.cliffYears -> "${grant.cliffYears}y Cliff"
                                    else -> "${grant.vestedUnits}/${grant.totalUnits} vested"
                                },
                                tone = when {
                                    grant.worthless -> Tone.DANGER
                                    grant.availableToCashOutUnits > 0 -> Tone.POSITIVE
                                    else -> Tone.INFO
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(tokens.surfaceSunken)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(vestFraction.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (grant.worthless) tokens.danger.accent else tokens.positive.accent)
                            )
                        }
                        Text(
                            text = "Served ${grant.yearsServed}/${grant.vestingYears} yrs · Available to cash: ${formatMoney(grant.availableCashOutValue, character.countryCode)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                        if (grant.availableCashOutValue > 0 && !grant.worthless) {
                            LedgeButton(
                                text = stringResource(
                                    R.string.comp_cash_out_btn_fmt,
                                    formatMoney(grant.availableCashOutValue, character.countryCode)
                                ),
                                onClick = { onCashOutEquityGrant(grant.id) },
                                variant = LedgeButtonVariant.PRIMARY,
                                tone = Tone.POSITIVE,
                                size = LedgeButtonSize.SMALL,
                                fillMaxWidth = true
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun bandTierLabel(pos: SalaryBandPosition): String = when (pos) {
    SalaryBandPosition.NEW_HIRE -> "New Hire"
    SalaryBandPosition.LOWER_MID -> "Lower Mid"
    SalaryBandPosition.MIDPOINT -> "Midpoint"
    SalaryBandPosition.UPPER_MID -> "Upper Mid"
    SalaryBandPosition.TOP_OF_BAND -> "Top of Band"
}
