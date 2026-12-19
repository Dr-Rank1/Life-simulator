package com.maisha.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Local country financial instrument sheet styled as a clean generic bank wallet
 * on [SheetScaffold] (no third-party logos or brand colors).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CountryFinanceSheet(
    character: Character,
    onDeposit: (Int) -> Unit,
    onWithdraw: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profile = CountryCatalog.financeProfileFor(character.countryCode)
    val instrument = profile.primaryInstrument
    val minDeposit = EconomyScaler.scaleAmount(instrument.minimumDepositKenya, character.countryCode)
    val balance = character.finance.countryInstrumentBalance

    var selectedAmount by remember { mutableIntStateOf(minDeposit) }

    SheetScaffold(
        title = instrument.localName,
        subtitle = instrument.name,
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.BANKING_SAVINGS),
        tone = Tone.INFO,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = sheetState,
        onDismiss = onDismiss,
        modifier = modifier,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.country_finance_withdraw),
                    onClick = { onWithdraw(selectedAmount) },
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    enabled = balance >= selectedAmount && selectedAmount > 0,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.country_finance_deposit),
                    onClick = { onDeposit(selectedAmount) },
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.MEDIUM,
                    enabled = character.stats.money >= selectedAmount && selectedAmount >= minDeposit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        LedgeCard(
            variant = LedgeCardVariant.SUNKEN,
            tone = Tone.NEUTRAL
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CountryFlag(countryCode = character.countryCode, size = 22.dp)
                Text(
                    text = instrument.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkPrimary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.POSITIVE,
                hasLedge = false,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.country_finance_annual_yield),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
                Text(
                    text = "${(instrument.annualYieldPercent * 100).toInt()}% APY",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.positive.accent
                )
            }

            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.INFO,
                hasLedge = false,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (instrument.isRetirementTaxAdvantaged) {
                        stringResource(R.string.country_finance_tax_advantaged)
                    } else {
                        stringResource(R.string.country_finance_standard_tax)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
                Text(
                    text = instrument.riskLevel.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.info.accent
                )
            }
        }

        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.WARM
        ) {
            Text(
                text = stringResource(R.string.country_finance_invested_balance),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkSecondary
            )
            Text(
                text = formatMoney(balance, character.countryCode),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.inkPrimary
            )
            val projectedDividend = (balance * instrument.annualYieldPercent).toInt()
            if (projectedDividend > 0) {
                StatusPill(
                    label = "${stringResource(R.string.country_finance_projected_dividend)}: +${formatMoney(projectedDividend, character.countryCode)}",
                    tone = Tone.POSITIVE
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(
                    R.string.country_finance_tx_amount_fmt,
                    formatMoney(selectedAmount, character.countryCode)
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            val step1 = minDeposit
            val step2 = minDeposit * 5
            val step3 = minDeposit * 20
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(step1, step2, step3).forEach { amount ->
                    TagChip(
                        label = formatMoney(amount, character.countryCode),
                        tone = Tone.BRAND,
                        selected = selectedAmount == amount,
                        onClick = { selectedAmount = amount }
                    )
                }
            }
            if (balance == 0) {
                Text(
                    text = stringResource(
                        R.string.country_finance_min_deposit,
                        formatMoney(minDeposit, character.countryCode)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
            }
        }

        if (profile.mobileOverdraftFacility) {
            val maxLimit = EconomyScaler.scaleAmount(profile.mobileOverdraftLimitKenya, character.countryCode)
            val used = character.finance.mobileOverdraftUsed
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = if (used > 0) Tone.DANGER else Tone.WARM,
                hasLedge = false
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(tokens.warm.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Money,
                            contentDescription = null,
                            tint = tokens.warm.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.country_finance_overdraft_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.country_finance_overdraft_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                StatusPill(
                    label = stringResource(
                        R.string.country_finance_overdraft_used,
                        formatMoney(used, character.countryCode),
                        formatMoney(maxLimit, character.countryCode)
                    ),
                    tone = if (used > 0) Tone.DANGER else Tone.POSITIVE
                )
            }
        }
        Spacer(modifier = Modifier.size(4.dp))
    }
}
