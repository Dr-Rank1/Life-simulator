package com.maisha.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CatalogAsset
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CreditRatingTier
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.ui.illustrations.AssetDetailLevel
import com.maisha.game.ui.illustrations.AssetPaintSwatchPicker
import com.maisha.game.ui.illustrations.IllustratedAssetPlate
import com.maisha.game.ui.illustrations.resolveArchetypeForCatalog
import com.maisha.game.ui.illustrations.resolveAssetTierBand
import com.maisha.game.ui.illustrations.resolveDefaultPaintVariantForCatalogId
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.kit.PriceChip
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Wealth Shop item card with country-scaled pricing, affordability progress meter,
 * cash buy CTA, and optional mortgage configurator launch for residential real estate.
 */
@Composable
fun WealthShopAssetCard(
    item: CatalogAsset,
    character: Character,
    financeEngine: FinanceEngine,
    prestigeBadge: String? = null,
    onBuyCash: () -> Unit,
    onConfigureMortgage: (() -> Unit)? = null,
    onPaintSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val countryCode = character.countryCode
    val scaledPrice = remember(item.purchasePrice, item.type, countryCode, character.worldState) {
        financeEngine.effectivePurchasePrice(character, item)
    }
    val scaledUpkeep = remember(item.monthlyUpkeep, countryCode) {
        EconomyScaler.scaleAmount(item.monthlyUpkeep, countryCode)
    }
    val ageUnlocked = character.age >= 18
    val canAffordCash = ageUnlocked && character.stats.money >= scaledPrice
    val affordability = remember(character, scaledPrice) {
        financeEngine.estimateAffordability(character, scaledPrice)
    }
    val archetype = remember(item.id, item.type, item.name, item.purchasePrice) {
        resolveArchetypeForCatalog(item.id, item.type, item.name, item.purchasePrice)
    }
    val tierBand = remember(item.purchasePrice, item.type, item.isHeirloom) {
        resolveAssetTierBand(item.purchasePrice, item.type, item.isHeirloom)
    }
    var selectedPaint by remember(item.id) {
        mutableIntStateOf(resolveDefaultPaintVariantForCatalogId(item.id))
    }

    val (affordLabel, affordFraction, affordTone) = when (affordability) {
        FinanceEngine.AffordabilityEstimate.CanAffordNow -> Triple(
            stringResource(R.string.shop_afford_now),
            1f,
            Tone.POSITIVE
        )
        is FinanceEngine.AffordabilityEstimate.YearsNeeded -> Triple(
            if (affordability.years == 1) {
                stringResource(R.string.shop_afford_year_one)
            } else {
                stringResource(R.string.shop_afford_years_fmt, affordability.years)
            },
            affordability.progressFraction.coerceIn(0.06f, 0.99f),
            Tone.BRAND
        )
        is FinanceEngine.AffordabilityEstimate.CashFlowNegativeOrZero -> Triple(
            stringResource(R.string.shop_afford_stalled),
            affordability.progressFraction.coerceIn(0.04f, 0.95f),
            Tone.WARNING
        )
    }

    LedgeCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (ageUnlocked) 1f else 0.72f),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IllustratedAssetPlate(
                archetype = archetype,
                tierBand = tierBand,
                paintIndex = selectedPaint,
                detail = AssetDetailLevel.CARD_120,
                condition = 100,
                countryCode = countryCode,
                catalogId = item.id,
                height = 128.dp,
                showConditionBadge = false,
                showTierBadge = true,
                contentDescriptionText = item.name
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(8.dp))
                PriceChip(
                    formattedPrice = formatMoney(scaledPrice, countryCode),
                    affordable = canAffordCash
                )
            }
            val upkeepFmt = stringResource(R.string.format_upkeep_monthly, "__AMT__")
            val upkeepParts = remember(upkeepFmt) { upkeepFmt.split("__AMT__", limit = 2) }
            val upkeepPrefix = upkeepParts.getOrNull(0).orEmpty().trim()
            val upkeepSuffix = upkeepParts.getOrNull(1).orEmpty().trim()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (upkeepPrefix.isNotEmpty()) {
                    Text(
                        text = upkeepPrefix,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
                MoneyText(
                    amount = scaledUpkeep,
                    countryCode = countryCode,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkSecondary,
                    enableSparkle = false
                )
                if (upkeepSuffix.isNotEmpty()) {
                    Text(
                        text = upkeepSuffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
            }

            if (item.type != AssetType.HEIRLOOM && item.type != AssetType.LAND) {
                AssetPaintSwatchPicker(
                    selectedIndex = selectedPaint,
                    onSelect = { idx ->
                        selectedPaint = idx
                        onPaintSelected(idx)
                    }
                )
            }

            if (prestigeBadge != null) {
                StatusPill(label = prestigeBadge, tone = Tone.POSITIVE)
            }

            // Affordability meter
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = affordLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.resolve(affordTone).accent
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(tokens.surfaceSunken)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(affordFraction)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(tokens.resolve(affordTone).accent)
                    )
                }
            }

            if (!ageUnlocked) {
                AgeLockChip(requiredAge = 18, unlocked = false)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgeButton(
                        text = stringResource(R.string.btn_buy),
                        onClick = onBuyCash,
                        variant = if (canAffordCash) LedgeButtonVariant.PRIMARY else LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        enabled = canAffordCash,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.type == AssetType.HOUSE && onConfigureMortgage != null) {
                        LedgeButton(
                            text = stringResource(R.string.btn_buy_mortgage),
                            onClick = onConfigureMortgage,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive mortgage calculator bottom sheet backed by [SheetScaffold] with
 * credit-gated down payment slider, term length slider (10..30 yrs), live APR, and yearly instalment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MortgageConfiguratorSheet(
    item: CatalogAsset,
    character: Character,
    financeEngine: FinanceEngine,
    onConfirmMortgage: (downPaymentPercent: Int, termYears: Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scaledPrice = remember(item.purchasePrice, item.type, character.countryCode, character.worldState) {
        financeEngine.effectivePurchasePrice(character, item)
    }
    val minDown = remember(character.finance.creditScore) {
        financeEngine.minDownPaymentPercentForCredit(character.finance.creditScore)
    }
    var downPaymentPct by remember(minDown) { mutableFloatStateOf(minDown.toFloat().coerceAtLeast(20f)) }
    var termYearsFloat by remember { mutableFloatStateOf(30f) }

    val chosenDownPct = downPaymentPct.roundToInt().coerceIn(minDown, 95)
    val chosenTermYears = termYearsFloat.roundToInt().coerceIn(10, 30)
    val quote = remember(character, scaledPrice, chosenDownPct, chosenTermYears) {
        financeEngine.calculateMortgageQuote(
            character = character,
            scaledPurchasePrice = scaledPrice,
            downPaymentPercent = chosenDownPct,
            termYears = chosenTermYears
        )
    }
    val tierLabel = when (CreditRatingTier.forScore(character.finance.creditScore)) {
        CreditRatingTier.EXCELLENT -> stringResource(R.string.credit_tier_excellent)
        CreditRatingTier.GOOD -> stringResource(R.string.credit_tier_good)
        CreditRatingTier.FAIR -> stringResource(R.string.credit_tier_fair)
        CreditRatingTier.POOR -> stringResource(R.string.credit_tier_poor)
    }
    val canFinance = quote.creditEligible && character.stats.money >= quote.downPaymentAmount && character.age >= 18

    SheetScaffold(
        title = stringResource(R.string.mortgage_sheet_title),
        subtitle = "${item.name} · ${formatMoney(scaledPrice, character.countryCode)}",
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
        tone = Tone.BRAND,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = sheetState,
        onDismiss = onDismiss,
        modifier = modifier,
        bottomBar = {
            LedgeButton(
                text = stringResource(
                    R.string.mortgage_confirm_cta,
                    formatMoney(quote.downPaymentAmount, character.countryCode)
                ),
                onClick = { onConfirmMortgage(quote.chosenDownPaymentPercent, quote.termYears) },
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                enabled = canFinance,
                fillMaxWidth = true
            )
        }
    ) {
        if (!quote.creditEligible) {
            InlineBanner(
                severity = BannerSeverity.ERROR,
                message = stringResource(R.string.mortgage_credit_too_low)
            )
        }

        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = if (quote.creditEligible) Tone.INFO else Tone.DANGER
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(
                        R.string.mortgage_apr_fmt,
                        quote.effectiveApr * 100.0,
                        tierLabel
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(
                        R.string.mortgage_annual_payment_fmt,
                        formatMoney(quote.annualPayment, character.countryCode)
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.brand.accent
                )
                Text(
                    text = stringResource(
                        R.string.mortgage_principal_fmt,
                        formatMoney(quote.principalAmount, character.countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
        }

        // Down payment % slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(
                    R.string.mortgage_down_payment_fmt,
                    quote.chosenDownPaymentPercent,
                    formatMoney(quote.downPaymentAmount, character.countryCode)
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Text(
                text = stringResource(R.string.mortgage_min_down_fmt, minDown, tierLabel),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkTertiary
            )
            Slider(
                value = downPaymentPct.coerceIn(minDown.toFloat(), 95f),
                onValueChange = { downPaymentPct = it },
                valueRange = minDown.toFloat()..95f,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.brand.accent,
                    activeTrackColor = tokens.brand.accent
                )
            )
        }

        // Repayment term slider (10..30 years)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.mortgage_term_fmt, chosenTermYears),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Slider(
                value = termYearsFloat,
                onValueChange = { termYearsFloat = it },
                valueRange = 10f..30f,
                steps = 3,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.info.accent,
                    activeTrackColor = tokens.info.accent
                )
            )
        }
    }
}
