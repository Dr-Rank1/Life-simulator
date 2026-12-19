package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.AssetCatalog
import com.maisha.game.data.CatalogAsset
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.ui.components.heirloomBuffRes
import com.maisha.game.ui.components.heirloomStoryRes
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.LivingStandard
import com.maisha.game.data.model.PortfolioAllocation
import com.maisha.game.data.model.PortfolioStrategy
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.LeisureActivity
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.WealthShopAssetCard
import com.maisha.game.ui.illustrations.AssetDetailLevel
import com.maisha.game.ui.illustrations.IllustratedAssetPlate
import com.maisha.game.ui.illustrations.resolveArchetypeForOwnedAsset
import com.maisha.game.ui.illustrations.resolveAssetTierBand
import com.maisha.game.ui.illustrations.resolvePaintVariantForOwnedAsset
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.ListRow
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RealEstateMarketSheet(
    character: Character,
    financeEngine: FinanceEngine,
    isPrestigeEligible: Boolean,
    realEstateCatalog: List<CatalogAsset>,
    onSelectOwnedHouse: (Asset) -> Unit,
    onBuyCash: (CatalogAsset) -> Unit,
    onConfigureMortgage: (CatalogAsset) -> Unit,
    onSelectShopAssetPaint: (String, Int) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val houses = remember(character.assets) { character.assets.filter { it.type == AssetType.HOUSE } }
    SheetScaffold(
        title = stringResource(R.string.asset_cat_real_estate),
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
        tone = Tone.POSITIVE,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        Text(
            text = stringResource(R.string.asset_real_estate_owned_header),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        if (houses.isEmpty()) {
            Text(
                text = stringResource(R.string.asset_real_estate_empty),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        } else {
            houses.forEach { house ->
                val statusRes = when {
                    house.mortgageBalance > 0 -> R.string.asset_real_estate_status_mortgage
                    house.isRentedOut -> R.string.asset_real_estate_status_rented
                    else -> R.string.asset_real_estate_status_owned
                }
                ListRow(
                    title = house.name,
                    subtitle = stringResource(
                        R.string.asset_real_estate_row_mortgage_fmt,
                        formatMoney(house.currentValue, character.countryCode),
                        formatMoney((house.currentValue - house.mortgageBalance).coerceAtLeast(0), character.countryCode)
                    ),
                    icon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
                    tone = if (house.mortgageBalance == 0) Tone.POSITIVE else Tone.WARNING,
                    trailingContent = {
                        StatusPill(
                            label = stringResource(statusRes),
                            tone = if (house.mortgageBalance == 0) Tone.POSITIVE else Tone.WARNING
                        )
                    },
                    onClick = { onSelectOwnedHouse(house) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.asset_real_estate_market),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        realEstateCatalog.forEach { item ->
            WealthShopAssetCard(
                item = item,
                character = character,
                financeEngine = financeEngine,
                prestigeBadge = if (isPrestigeEligible) stringResource(R.string.label_prestige_mortgage) else null,
                onBuyCash = { onBuyCash(item) },
                onConfigureMortgage = { onConfigureMortgage(item) },
                onPaintSelected = { paint -> onSelectShopAssetPaint(item.id, paint) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VehiclesMarketSheet(
    character: Character,
    financeEngine: FinanceEngine,
    vehiclesCatalog: List<CatalogAsset>,
    onSelectOwnedVehicle: (Asset) -> Unit,
    onBuyCash: (CatalogAsset) -> Unit,
    onSelectShopAssetPaint: (String, Int) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val vehicles = remember(character.assets) {
        character.assets.filter {
            it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE ||
                it.type == AssetType.BOAT || it.type == AssetType.PRIVATE_JET
        }
    }
    SheetScaffold(
        title = stringResource(R.string.asset_cat_vehicles),
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.VEHICLES),
        tone = Tone.INFO,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        Text(
            text = stringResource(R.string.asset_vehicles_owned_header),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        if (vehicles.isEmpty()) {
            Text(
                text = stringResource(R.string.asset_vehicles_empty),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        } else {
            vehicles.forEach { vehicle ->
                val icon = when (vehicle.type) {
                    AssetType.BOAT -> AppIcons.forAssetCategory(AssetCategoryIcon.WATERCRAFT)
                    AssetType.PRIVATE_JET -> AppIcons.forAssetCategory(AssetCategoryIcon.AIRCRAFT)
                    else -> AppIcons.forAssetCategory(AssetCategoryIcon.VEHICLES)
                }
                ListRow(
                    title = vehicle.name,
                    subtitle = stringResource(
                        R.string.asset_vehicles_row_fmt,
                        formatMoney(vehicle.currentValue, character.countryCode),
                        vehicle.condition
                    ),
                    icon = icon,
                    tone = Tone.INFO,
                    onClick = { onSelectOwnedVehicle(vehicle) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.asset_vehicles_dealerships),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        vehiclesCatalog.forEach { item ->
            WealthShopAssetCard(
                item = item,
                character = character,
                financeEngine = financeEngine,
                onBuyCash = { onBuyCash(item) },
                onPaintSelected = { paint -> onSelectShopAssetPaint(item.id, paint) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarketsSheet(
    character: Character,
    onOpenSavingsDeposit: () -> Unit,
    onOpenSavingsWithdraw: () -> Unit,
    onOpenInvestDeposit: () -> Unit,
    onOpenInvestWithdraw: () -> Unit,
    onSetPortfolioStrategy: (PortfolioStrategy) -> Unit,
    onSetPortfolioAllocation: (PortfolioAllocation) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.asset_cat_markets),
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.MARKETS),
        tone = Tone.BRAND,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        SavingsAccountCard(
            savingsBalance = character.savingsBalance,
            lastInterestPercent = character.lastSavingsInterestPercent,
            countryCode = character.countryCode,
            canDeposit = character.stats.money > 0 && character.alive,
            canWithdraw = character.savingsBalance > 0 && character.alive,
            onDeposit = onOpenSavingsDeposit,
            onWithdraw = onOpenSavingsWithdraw
        )
        InvestmentPortfolioCard(
            portfolioValue = character.investmentPortfolioValue,
            lastReturnPercent = character.lastPortfolioReturnPercent,
            countryCode = character.countryCode,
            currentStrategy = character.lifestyle.portfolioStrategy,
            canDeposit = character.stats.money > 0 && character.alive,
            canWithdraw = character.investmentPortfolioValue > 0 && character.alive,
            onDeposit = onOpenInvestDeposit,
            onWithdraw = onOpenInvestWithdraw,
            onSetStrategy = onSetPortfolioStrategy,
            allocation = character.finance.portfolioAllocation,
            returnHistory = character.finance.portfolioReturnHistory,
            onSetAllocation = onSetPortfolioAllocation
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LivingStandardSheet(
    character: Character,
    livingCost: Int,
    onSelect: (LivingStandard) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.asset_cat_living),
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.LIVING_STANDARD),
        tone = Tone.WARM,
        context = com.maisha.game.ui.theme.MaishaContext.LEISURE,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        LivingStandardCard(
            character = character,
            estimatedCost = livingCost,
            onSelect = onSelect
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SelectedAssetDetailSheet(
    asset: Asset,
    character: Character,
    financeEngine: FinanceEngine,
    onPayMortgage: (String) -> Unit,
    onPrepayMortgagePrincipal: (String, Int) -> Unit,
    onServiceAsset: (String) -> Unit,
    onRequestRenovate: (Asset) -> Unit,
    onRequestEvict: (Asset) -> Unit,
    onRequestRentOut: (Asset) -> Unit,
    onRequestRepair: (Asset) -> Unit,
    onPerformLeisure: (LeisureActivity) -> Unit,
    onSellAsset: (String) -> Unit,
    onDesignateFamilyEstate: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    SheetScaffold(
        title = asset.name,
        subtitle = asset.type.name.lowercase().replaceFirstChar { it.uppercase() },
        leadingIcon = when (asset.type) {
            AssetType.HOUSE, AssetType.LAND -> AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE)
            AssetType.BOAT -> AppIcons.forAssetCategory(AssetCategoryIcon.WATERCRAFT)
            AssetType.PRIVATE_JET -> AppIcons.forAssetCategory(AssetCategoryIcon.AIRCRAFT)
            AssetType.HEIRLOOM -> AppIcons.forAssetCategory(AssetCategoryIcon.HEIRLOOMS)
            else -> AppIcons.forAssetCategory(AssetCategoryIcon.VEHICLES)
        },
        tone = Tone.BRAND,
        context = if (asset.type == AssetType.HEIRLOOM) {
            com.maisha.game.ui.theme.MaishaContext.LEGACY
        } else {
            com.maisha.game.ui.theme.MaishaContext.FINANCE
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        val detailArchetype = remember(asset) { resolveArchetypeForOwnedAsset(asset) }
        val detailTierBand = remember(asset) {
            resolveAssetTierBand(asset.purchasePrice, asset.type, asset.isHeirloom)
        }
        val detailPaint = remember(asset) { resolvePaintVariantForOwnedAsset(asset) }
        IllustratedAssetPlate(
            archetype = detailArchetype,
            tierBand = detailTierBand,
            paintIndex = detailPaint,
            detail = AssetDetailLevel.HERO_220,
            condition = asset.condition,
            countryCode = character.countryCode,
            catalogId = asset.catalogId.orEmpty(),
            height = 128.dp,
            showConditionBadge = true,
            showTierBadge = true,
            contentDescriptionText = asset.name
        )

        LedgeCard(variant = LedgeCardVariant.SUNKEN, tone = Tone.NEUTRAL) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.asset_value_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.inkSecondary
                    )
                    MoneyText(
                        amount = asset.currentValue,
                        countryCode = character.countryCode,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.warm.accent
                    )
                }
                val equityVal = (asset.currentValue - asset.mortgageBalance).coerceAtLeast(0)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.asset_equity_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.inkSecondary
                    )
                    MoneyText(
                        amount = equityVal,
                        countryCode = character.countryCode,
                        style = MaterialTheme.typography.titleSmall,
                        usePositiveColor = true
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.asset_action_condition_upkeep_fmt,
                    asset.condition,
                    formatMoney(asset.monthlyUpkeep * 12, character.countryCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
            if (asset.type == AssetType.HOUSE && asset.mortgageBalance == 0) {
                StatusPill(
                    label = stringResource(R.string.my_place_mortgage_paid_badge),
                    tone = Tone.POSITIVE
                )
            }
            if (asset.isFamilyEstate && !asset.isHeirloom) {
                StatusPill(
                    label = stringResource(R.string.estate_badge_preserved),
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.HeirCrown
                )
            }
        }

        if (asset.isHeirloom) {
            val heirloomSpec = remember(asset) { HeirloomLoreCatalog.specForAsset(asset) }
            if (heirloomSpec != null) {
                LedgeCard(variant = LedgeCardVariant.TINTED, tone = Tone.WARM, hasLedge = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.estate_story_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.warm.accent
                        )
                        Text(
                            text = stringResource(heirloomStoryRes(heirloomSpec.storyKey)),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.estate_buff_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.positive.accent
                        )
                        StatusPill(
                            label = stringResource(heirloomBuffRes(heirloomSpec.buffKey)),
                            tone = Tone.POSITIVE,
                            leadingIcon = AppIcons.HeirloomGem
                        )
                    }
                }
            }
        }

        if (asset.provenance.isNotEmpty() || asset.familyHistoryNote.isNotBlank()) {
            LedgeCard(variant = LedgeCardVariant.SUNKEN, tone = Tone.NEUTRAL) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.estate_provenance_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.brand.accent
                    )
                    if (asset.familyHistoryNote.isNotBlank()) {
                        Text(
                            text = asset.familyHistoryNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                    asset.provenance.forEach { entry ->
                        Text(
                            text = stringResource(
                                R.string.estate_provenance_row_fmt,
                                entry.generation,
                                entry.ownerName,
                                entry.year,
                                entry.note
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkPrimary
                        )
                    }
                }
            }
        }

        if (asset.mortgageBalance > 0) {
            ListRow(
                title = stringResource(R.string.btn_pay_mortgage),
                subtitle = stringResource(
                    R.string.asset_action_mortgage_balance_fmt,
                    formatMoney(asset.mortgageBalance, character.countryCode),
                    formatMoney(asset.annualMortgagePayment, character.countryCode)
                ),
                icon = AppIcons.Money,
                tone = Tone.POSITIVE,
                enabled = character.stats.money >= asset.mortgageBalance,
                onClick = {
                    val id = asset.id
                    onDismiss()
                    onPayMortgage(id)
                }
            )

            val prepayChunk = minOf(asset.mortgageBalance / 4, character.stats.money).coerceAtLeast(1_000)
            if (character.stats.money >= prepayChunk && prepayChunk < asset.mortgageBalance) {
                ListRow(
                    title = stringResource(R.string.btn_prepay_mortgage_principal, formatMoney(prepayChunk, character.countryCode)),
                    subtitle = stringResource(R.string.desc_prepay_mortgage_principal),
                    icon = AppIcons.Money,
                    tone = Tone.WARM,
                    onClick = {
                        val id = asset.id
                        onDismiss()
                        onPrepayMortgagePrincipal(id, prepayChunk)
                    }
                )
            }
        }

        if (asset.type == AssetType.BOAT) {
            ListRow(
                title = stringResource(R.string.leisure_yacht_day_title),
                subtitle = stringResource(R.string.leisure_yacht_day_desc),
                icon = AppIcons.Travel,
                tone = Tone.INFO,
                onClick = {
                    onDismiss()
                    onPerformLeisure(LeisureActivity.YACHT_DAY)
                }
            )
        }

        if (asset.type == AssetType.PRIVATE_JET) {
            ListRow(
                title = stringResource(R.string.leisure_private_jet_title),
                subtitle = stringResource(R.string.leisure_private_jet_desc),
                icon = AppIcons.Travel,
                tone = Tone.WARM,
                onClick = {
                    onDismiss()
                    onPerformLeisure(LeisureActivity.PRIVATE_JET_TRIP)
                }
            )
        }

        if (!asset.isHeirloom && !asset.servicedThisYear) {
            val serviceFee = (financeEngine.calculateRepairCost(asset, character.countryCode) * 0.4f).toInt().coerceAtLeast(1_500)
            ListRow(
                title = stringResource(R.string.btn_service_asset, formatMoney(serviceFee, character.countryCode)),
                subtitle = stringResource(R.string.desc_service_asset),
                icon = AppIcons.Condition,
                tone = Tone.INFO,
                enabled = character.stats.money >= serviceFee,
                onClick = {
                    val id = asset.id
                    onDismiss()
                    onServiceAsset(id)
                }
            )
        }

        if (asset.type == AssetType.HOUSE || asset.type == AssetType.LAND) {
            val isEstate = asset.isFamilyEstate
            ListRow(
                title = stringResource(
                    if (isEstate) R.string.estate_btn_remove_designate else R.string.estate_btn_designate
                ),
                subtitle = stringResource(R.string.estate_designate_hint),
                icon = AppIcons.HeirCrown,
                tone = Tone.WARM,
                onClick = {
                    val id = asset.id
                    onDismiss()
                    onDesignateFamilyEstate(id)
                }
            )
            if (asset.type == AssetType.HOUSE) {
                val renovationCost = financeEngine.calculateRenovationCost(asset, character.countryCode)
                if (asset.renovationLevel < 3 && asset.condition >= FinanceEngine.RENOVATE_MIN_CONDITION) {
                    ListRow(
                        title = stringResource(R.string.btn_renovate_with_cost, formatMoney(renovationCost, character.countryCode)),
                        subtitle = stringResource(R.string.asset_action_renovate_upgrade_fmt, asset.renovationLevel + 1),
                        icon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
                        tone = Tone.BRAND,
                        enabled = character.stats.money >= renovationCost,
                        onClick = {
                            onDismiss()
                            onRequestRenovate(asset)
                        }
                    )
                }
            }
            if (asset.isRentedOut) {
                ListRow(
                    title = stringResource(R.string.btn_evict_tenant),
                    subtitle = stringResource(R.string.asset_action_tenant_satisfaction_fmt, asset.tenantHappiness ?: 0),
                    icon = AppIcons.Family,
                    tone = Tone.DANGER,
                    onClick = {
                        onDismiss()
                        onRequestEvict(asset)
                    }
                )
            } else {
                val yield = financeEngine.estimateYearlyRent(asset)
                ListRow(
                    title = stringResource(R.string.btn_rent_out),
                    subtitle = stringResource(R.string.asset_action_est_yield_fmt, formatMoney(yield, character.countryCode)),
                    icon = AppIcons.Family,
                    tone = Tone.POSITIVE,
                    onClick = {
                        onDismiss()
                        onRequestRentOut(asset)
                    }
                )
            }
        }

        if (asset.condition < FinanceEngine.REPAIR_UI_THRESHOLD) {
            val repairCost = financeEngine.calculateRepairCost(asset, character.countryCode)
            ListRow(
                title = stringResource(R.string.btn_repair_with_cost, formatMoney(repairCost, character.countryCode)),
                icon = AppIcons.Condition,
                tone = Tone.INFO,
                enabled = character.stats.money >= repairCost,
                onClick = {
                    onDismiss()
                    onRequestRepair(asset)
                }
            )
        }

        if (!asset.isHeirloom) {
            ListRow(
                title = stringResource(R.string.btn_sell),
                subtitle = stringResource(
                    R.string.asset_action_est_proceeds_fmt,
                    formatMoney((asset.currentValue - asset.mortgageBalance).coerceAtLeast(0), character.countryCode)
                ),
                icon = AppIcons.Money,
                tone = Tone.DANGER,
                onClick = {
                    val id = asset.id
                    onDismiss()
                    onSellAsset(id)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CashFlowLedgerSheet(
    character: Character,
    cashFlow: AnnualCashFlow,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val isPositive = cashFlow.netCashFlow >= 0
    val netTone = if (isPositive) Tone.POSITIVE else Tone.DANGER
    val accent = tokens.resolve(netTone).accent

    SheetScaffold(
        title = stringResource(R.string.ledger_title),
        subtitle = stringResource(R.string.ledger_subtitle),
        leadingIcon = AppIcons.MarketsChart,
        tone = netTone,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        LedgeCard(variant = LedgeCardVariant.TINTED, tone = netTone, hasLedge = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ledger_net_total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = if (isPositive) {
                        stringResource(R.string.finance_cash_flow_positive, formatMoney(cashFlow.netCashFlow, character.countryCode))
                    } else {
                        stringResource(R.string.finance_cash_flow_negative, formatMoney(-cashFlow.netCashFlow, character.countryCode))
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
        }

        LedgeCard(variant = LedgeCardVariant.FLAT, tone = Tone.POSITIVE, hasLedge = false) {
            Text(
                text = stringResource(R.string.ledger_section_income),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.positive.accent
            )
            Spacer(modifier = Modifier.height(6.dp))
            LedgerRow(stringResource(R.string.ledger_salary), formatMoney(cashFlow.salaryIncome, character.countryCode), isIncome = true)
            if (cashFlow.bonusIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_bonus), formatMoney(cashFlow.bonusIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.commissionIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_commission), formatMoney(cashFlow.commissionIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.overtimeIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_overtime), formatMoney(cashFlow.overtimeIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.allowanceIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_allowances), formatMoney(cashFlow.allowanceIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.thirteenthMonthIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_thirteenth_month), formatMoney(cashFlow.thirteenthMonthIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.severanceIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_severance), formatMoney(cashFlow.severanceIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.unemploymentBenefitIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_unemployment_benefit), formatMoney(cashFlow.unemploymentBenefitIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.partTimeIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_part_time), formatMoney(cashFlow.partTimeIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.rentalIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_rental), formatMoney(cashFlow.rentalIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.investmentDividends > 0) {
                LedgerRow(stringResource(R.string.ledger_dividends), formatMoney(cashFlow.investmentDividends, character.countryCode), isIncome = true)
            }
            if (cashFlow.pensionIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_pension), formatMoney(cashFlow.pensionIncome, character.countryCode), isIncome = true)
            }
            if (cashFlow.businessProfits > 0) {
                LedgerRow(stringResource(R.string.ledger_business), formatMoney(cashFlow.businessProfits, character.countryCode), isIncome = true)
            }
            if (cashFlow.socialMediaIncome > 0) {
                LedgerRow(stringResource(R.string.ledger_social_media), formatMoney(cashFlow.socialMediaIncome, character.countryCode), isIncome = true)
            }
            LedgerRow(stringResource(R.string.ledger_gross_total), formatMoney(cashFlow.grossIncome, character.countryCode), isIncome = true, isTotal = true)
        }

        LedgeCard(variant = LedgeCardVariant.FLAT, tone = Tone.DANGER, hasLedge = false) {
            Text(
                text = stringResource(R.string.ledger_section_deductions),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.danger.accent
            )
            Spacer(modifier = Modifier.height(6.dp))
            LedgerRow(stringResource(R.string.ledger_tax), formatMoney(cashFlow.incomeTax, character.countryCode), isIncome = false)
            if (cashFlow.pensionEmployeeContribution > 0) {
                LedgerRow(stringResource(R.string.ledger_pension_deduct), formatMoney(cashFlow.pensionEmployeeContribution, character.countryCode), isIncome = false)
            }
            LedgerRow(stringResource(R.string.ledger_living), formatMoney(cashFlow.livingCost, character.countryCode), isIncome = false)
            if (cashFlow.mortgagePayments > 0) {
                LedgerRow(stringResource(R.string.ledger_mortgage), formatMoney(cashFlow.mortgagePayments, character.countryCode), isIncome = false)
            }
            if (cashFlow.studentLoanPayment > 0) {
                LedgerRow(stringResource(R.string.ledger_student_loan), formatMoney(cashFlow.studentLoanPayment, character.countryCode), isIncome = false)
            }
            if (cashFlow.assetUpkeep > 0) {
                LedgerRow(stringResource(R.string.ledger_upkeep), formatMoney(cashFlow.assetUpkeep, character.countryCode), isIncome = false)
            }
            if (cashFlow.childSupport > 0) {
                LedgerRow(stringResource(R.string.ledger_child_support), formatMoney(cashFlow.childSupport, character.countryCode), isIncome = false)
            }
            if (cashFlow.petUpkeep > 0) {
                LedgerRow(stringResource(R.string.ledger_pet_upkeep), formatMoney(cashFlow.petUpkeep, character.countryCode), isIncome = false)
            }
            LedgerRow(stringResource(R.string.ledger_deductions_total), formatMoney(cashFlow.totalDeductions, character.countryCode), isIncome = false, isTotal = true)
        }

        if (cashFlow.employerPensionMatch > 0 || cashFlow.employerInsuranceValue > 0 || cashFlow.equityVestingValue > 0) {
            LedgeCard(variant = LedgeCardVariant.FLAT, tone = Tone.BRAND, hasLedge = false) {
                Text(
                    text = stringResource(R.string.ledger_section_benefits_noncash),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.brand.accent
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (cashFlow.employerPensionMatch > 0) {
                    LedgerRow(stringResource(R.string.ledger_employer_pension_match), formatMoney(cashFlow.employerPensionMatch, character.countryCode), isIncome = true)
                }
                if (cashFlow.employerInsuranceValue > 0) {
                    LedgerRow(stringResource(R.string.ledger_employer_insurance), formatMoney(cashFlow.employerInsuranceValue, character.countryCode), isIncome = true)
                }
                if (cashFlow.equityVestingValue > 0) {
                    LedgerRow(stringResource(R.string.ledger_vested_equity), formatMoney(cashFlow.equityVestingValue, character.countryCode), isIncome = true)
                }
            }
        }
    }
}

@Composable
private fun LedgerRow(
    label: String,
    amount: String,
    isIncome: Boolean,
    isTotal: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val valueColor = when {
        isTotal && isIncome -> tokens.positive.accent
        isTotal -> tokens.danger.accent
        isIncome -> tokens.positive.accent
        else -> tokens.inkSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isTotal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Normal,
            color = tokens.inkPrimary
        )
        Text(
            text = (if (isIncome) "+" else "-") + amount,
            style = if (isTotal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtLiabilitiesSheet(
    character: Character,
    financeEngine: FinanceEngine = remember { FinanceEngine() },
    onPayMortgage: (String) -> Unit,
    onPrepayMortgagePrincipal: (String, Int) -> Unit,
    onRepayStudentLoan: (Int) -> Unit,
    onDrawCreditLine: (Int) -> Unit = {},
    onRepayCreditLine: (Int) -> Unit = {},
    onDeclareBankruptcy: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val mortgagedHouses = character.assets.filter { it.mortgageBalance > 0 }
    val hasStudentLoan = character.education.studentLoanBalance > 0
    val creditLimit = financeEngine.calculateCreditLimit(character)
    val creditBalance = character.finance.creditLineBalance.coerceAtLeast(0)
    val availableCredit = (creditLimit - creditBalance).coerceAtLeast(0)
    val creditApr = financeEngine.creditAprPercent(character.finance.creditScore)
    val utilizationPct = if (creditLimit > 0) ((creditBalance.toFloat() / creditLimit) * 100f).toInt().coerceIn(0, 100) else 0
    val canBankrupt = financeEngine.canDeclareBankruptcy(character)
    var confirmBankruptcy by remember { mutableStateOf(false) }

    if (confirmBankruptcy) {
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_bankruptcy_title),
            description = stringResource(R.string.dialog_bankruptcy_body),
            confirmLabel = stringResource(R.string.btn_declare_bankruptcy),
            severity = ConfirmSeverity.WARNING,
            onConfirm = {
                confirmBankruptcy = false
                onDeclareBankruptcy()
            },
            onDismiss = { confirmBankruptcy = false }
        )
    }

    SheetScaffold(
        title = stringResource(R.string.debt_sheet_title),
        subtitle = stringResource(R.string.debt_sheet_subtitle),
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.CREDIT_DEBT),
        tone = if (creditBalance > 0 || mortgagedHouses.isNotEmpty()) Tone.DANGER else Tone.INFO,
        context = com.maisha.game.ui.theme.MaishaContext.FINANCE,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        character.finance.yearsSinceBankruptcy?.let { yrs ->
            InlineBanner(
                message = stringResource(R.string.bankruptcy_banner_active, yrs),
                severity = BannerSeverity.WARNING
            )
        }

        if (character.age >= 18) {
            val utilTone = when {
                utilizationPct >= 70 -> Tone.DANGER
                utilizationPct >= 30 -> Tone.WARNING
                else -> Tone.POSITIVE
            }
            val utilColor = tokens.resolve(utilTone).accent
            LedgeCard(variant = LedgeCardVariant.TINTED, tone = Tone.INFO, hasLedge = false) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.credit_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    StatusPill(label = "$creditApr% APR", tone = utilTone)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.credit_balance_used,
                        formatMoney(creditBalance, character.countryCode),
                        utilizationPct
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (utilizationPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = utilColor,
                    trackColor = tokens.surfaceSunken
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.credit_limit_apr_format,
                        formatMoney(creditLimit, character.countryCode),
                        creditApr
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )

                val drawSmall = minOf(availableCredit, (creditLimit / 4).coerceAtLeast(1_000))
                val drawMed = minOf(availableCredit, (creditLimit / 2).coerceAtLeast(drawSmall))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (drawSmall > 0) {
                        LedgeButton(
                            text = stringResource(R.string.credit_borrow_btn, formatMoney(drawSmall, character.countryCode)),
                            onClick = { onDrawCreditLine(drawSmall) },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (drawMed > drawSmall) {
                        LedgeButton(
                            text = stringResource(R.string.credit_borrow_btn, formatMoney(drawMed, character.countryCode)),
                            onClick = { onDrawCreditLine(drawMed) },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (creditBalance > 0) {
                    val payChunk = minOf(creditBalance, maxOf(creditBalance / 2, 1_000))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.credit_repay_btn, formatMoney(payChunk, character.countryCode)),
                            onClick = { onRepayCreditLine(payChunk) },
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL,
                            enabled = character.stats.money >= payChunk,
                            modifier = Modifier.weight(1f)
                        )
                        LedgeButton(
                            text = stringResource(R.string.credit_pay_full_btn),
                            onClick = { onRepayCreditLine(creditBalance) },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            enabled = character.stats.money >= creditBalance,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (canBankrupt) {
            LedgeCard(variant = LedgeCardVariant.TINTED, tone = Tone.DANGER, hasLedge = false) {
                Text(
                    text = stringResource(R.string.bankruptcy_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.danger.accent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.bankruptcy_section_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LedgeButton(
                    text = stringResource(R.string.btn_declare_bankruptcy),
                    onClick = { confirmBankruptcy = true },
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.SMALL,
                    fillMaxWidth = true
                )
            }
        }

        if (mortgagedHouses.isEmpty() && !hasStudentLoan && creditBalance == 0) {
            EmptyState(
                title = stringResource(R.string.debt_free_title),
                body = stringResource(R.string.debt_no_liabilities),
                icon = AppIcons.Sunrise,
                tone = Tone.POSITIVE
            )
        }

        mortgagedHouses.forEach { house ->
            LedgeCard(variant = LedgeCardVariant.TINTED, tone = Tone.WARNING, hasLedge = false) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = house.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPill(
                        label = stringResource(R.string.debt_mortgage_rate, house.mortgageInterestRate * 100),
                        tone = Tone.WARNING
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.debt_mortgage_balance, formatMoney(house.mortgageBalance, character.countryCode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                Text(
                    text = stringResource(R.string.debt_mortgage_annual, formatMoney(house.annualMortgagePayment, character.countryCode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkTertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val prepayChunk = minOf(house.mortgageBalance / 4, character.stats.money).coerceAtLeast(1_000)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (character.stats.money >= 1_000 && prepayChunk <= house.mortgageBalance) {
                        LedgeButton(
                            text = stringResource(R.string.debt_prepay_fmt, formatMoney(prepayChunk, character.countryCode)),
                            onClick = { onPrepayMortgagePrincipal(house.id, prepayChunk) },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LedgeButton(
                        text = stringResource(R.string.debt_payoff_button),
                        onClick = { onPayMortgage(house.id) },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        enabled = character.stats.money >= house.mortgageBalance,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (hasStudentLoan) {
            LedgeCard(variant = LedgeCardVariant.FLAT, tone = Tone.NEUTRAL, hasLedge = false) {
                Text(
                    text = stringResource(R.string.debt_student_loan_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.debt_student_loan_balance,
                        formatMoney(character.education.studentLoanBalance, character.countryCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                val repayChunk = minOf(character.education.studentLoanBalance / 4, character.stats.money).coerceAtLeast(500)
                if (character.stats.money >= 500) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LedgeButton(
                        text = stringResource(R.string.debt_repay_amount_fmt, formatMoney(repayChunk, character.countryCode)),
                        onClick = { onRepayStudentLoan(repayChunk) },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }
            }
        }
    }
}
