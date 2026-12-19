// app/src/main/java/com/maisha/game/ui/main/AssetsScreen.kt
package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.AssetCatalog
import com.maisha.game.ui.kit.RollingMoneyText
import com.maisha.game.data.CatalogAsset
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.IllustrationCatalog
import com.maisha.game.data.local.OnboardingTips
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CommunityStandingTier
import com.maisha.game.data.model.CreditRatingTier
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.LivingStandard
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PortfolioAllocation
import com.maisha.game.data.model.PortfolioStrategy
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.EstateTaxCatalog
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameEngine
import com.maisha.game.domain.LegacyEngine
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.LeisureActivity
import com.maisha.game.ui.components.AllocationDonutCard
import com.maisha.game.ui.components.CashFlowWaterfallCard
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.ConfirmableActionHost
import com.maisha.game.ui.components.CountryFinanceSheet
import com.maisha.game.ui.components.CountryInstrumentWalletCard
import com.maisha.game.ui.components.CreditScoreGaugeCard
import com.maisha.game.ui.components.DismissibleTipCard
import com.maisha.game.ui.components.DynastyVaultStoreSheet
import com.maisha.game.ui.components.MortgageConfiguratorSheet
import com.maisha.game.ui.components.MyPlaceDioramaCard
import com.maisha.game.ui.components.NetWorthHistoryChartCard
import com.maisha.game.ui.components.RemittanceSheet
import com.maisha.game.ui.components.StatBar
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.WealthShopAssetCard
import com.maisha.game.ui.components.rememberConfirmableAction
import com.maisha.game.ui.illustrations.AssetDetailLevel
import com.maisha.game.ui.illustrations.AssetIllustrationView
import com.maisha.game.ui.illustrations.IllustratedAssetPlate
import com.maisha.game.ui.illustrations.resolveArchetypeForOwnedAsset
import com.maisha.game.ui.illustrations.resolveAssetTierBand
import com.maisha.game.ui.illustrations.resolvePaintVariantForOwnedAsset
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.DesignedEmptyState
import com.maisha.game.ui.kit.DesignedStateScene
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.ListRow
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

private enum class AssetsCategory { ALL, OVERVIEW, OWNED, SHOP, MARKETS, ESTATE }
private enum class AssetSheet {
    NONE, REAL_ESTATE, VEHICLES, MARKETS, LIVING_STANDARD, CASH_FLOW_LEDGER, DEBT_LIABILITIES,
    STORE, COUNTRY_FINANCE, REMITTANCE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssetsScreen(
    character: Character,
    netWorth: Int,
    uiState: LifeUiState,
    snackbarHostState: SnackbarHostState,
    onPurchaseAsset: (String) -> Unit,
    onSelectShopAssetPaint: (String, Int) -> Unit = { _, _ -> },
    onPurchaseWithMortgage: (String, Int, Int) -> Unit = { _, _, _ -> },
    onSellAsset: (String) -> Unit,
    onRepairAsset: (String) -> Unit,
    onRenovateAsset: (String) -> Unit,
    onRentOutProperty: (String) -> Unit,
    onEvictTenant: (String) -> Unit,
    onDesignateFamilyEstate: (String) -> Unit = {},
    onSaveWill: (Map<String, Int>?) -> Unit,
    willBeneficiaries: List<Person>,
    onInvestFunds: (Int) -> Unit,
    onWithdrawFunds: (Int) -> Unit,
    onDepositSavings: (Int) -> Unit,
    onWithdrawSavings: (Int) -> Unit,
    onSetLivingStandard: (LivingStandard) -> Unit,
    onSetPortfolioStrategy: (PortfolioStrategy) -> Unit,
    onSetPortfolioAllocation: (PortfolioAllocation) -> Unit = {},
    onAssetsMessageDismissed: () -> Unit,
    onDismissAssetsMarketsTip: () -> Unit = {},
    onPerformLeisure: (LeisureActivity) -> Unit = {},
    onPayMortgage: (String) -> Unit = {},
    onPrepayMortgagePrincipal: (String, Int) -> Unit = { _, _ -> },
    onServiceAsset: (String) -> Unit = {},
    onDepositJuniorTrust: (Int) -> Unit = {},
    onRepayStudentLoan: (Int) -> Unit = {},
    onDrawCreditLine: (Int) -> Unit = {},
    onRepayCreditLine: (Int) -> Unit = {},
    onDeclareBankruptcy: () -> Unit = {},
    billingProducts: Map<String, com.android.billingclient.api.ProductDetails> = emptyMap(),
    isBillingConnected: Boolean = false,
    isBillingAvailable: Boolean = true,
    isAdFree: Boolean = false,
    isCreatorPass: Boolean = false,
    onPurchaseProduct: (String) -> Unit = {},
    onDepositCountryInstrument: (Int) -> Unit = {},
    onWithdrawCountryInstrument: (Int) -> Unit = {},
    onSendRemittance: (Int) -> Unit = {},
    carMakeCatalog: com.maisha.game.data.content.CarMakeCatalog =
        com.maisha.game.data.content.FallbackCarMakeCatalog,
    streetCatalog: com.maisha.game.data.content.StreetCatalog =
        com.maisha.game.data.content.FallbackStreetCatalog,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val pendingRepair = rememberConfirmableAction<Asset>()
    val pendingRenovate = rememberConfirmableAction<Asset>()
    val pendingRentOut = rememberConfirmableAction<Asset>()
    val pendingEvict = rememberConfirmableAction<Asset>()
    val pendingInvest = rememberConfirmableAction<Int>()
    val pendingWithdraw = rememberConfirmableAction<Int>()
    val pendingSavingsDeposit = rememberConfirmableAction<Int>()
    val pendingSavingsWithdraw = rememberConfirmableAction<Int>()
    val pendingJuniorTrustDeposit = rememberConfirmableAction<Int>()
    val financeEngine = remember { FinanceEngine() }
    val cashFlow = remember(character) { financeEngine.computeAnnualCashFlow(character) }
    val isPrestigeEligible = character.socialEcosystem.currentStandingTier == CommunityStandingTier.PILLAR_OF_SOCIETY ||
        character.socialEcosystem.currentStandingTier == CommunityStandingTier.WELL_RESPECTED

    var activeAssetSheet by rememberSaveable { mutableStateOf(AssetSheet.NONE) }
    var selectedAssetForAction by remember { mutableStateOf<Asset?>(null) }
    var mortgageTargetItem by remember { mutableStateOf<CatalogAsset?>(null) }
    var showWillEditor by remember { mutableStateOf(false) }
    var showInvestDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showSavingsDepositDialog by remember { mutableStateOf(false) }
    var showSavingsWithdrawDialog by remember { mutableStateOf(false) }
    var showJuniorTrustDialog by remember { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableIntStateOf(0) }
    var shopTypeFilter by rememberSaveable { mutableStateOf("ALL") }

    val category = AssetsCategory.entries.getOrElse(selectedCategory) { AssetsCategory.ALL }
    fun show(cat: AssetsCategory): Boolean =
        category == AssetsCategory.ALL || category == cat

    val chipLabels = listOf(
        stringResource(R.string.chip_assets_all),
        stringResource(R.string.chip_assets_overview),
        stringResource(R.string.chip_assets_owned),
        stringResource(R.string.chip_assets_shop),
        stringResource(R.string.chip_assets_markets),
        stringResource(R.string.chip_assets_estate)
    )
    val shopCatalog = remember(character.countryCode, shopTypeFilter, carMakeCatalog, streetCatalog) {
        AssetCatalog.withPropertyListings(
            character.countryCode,
            carMakeCatalog,
            streetCatalog
        ).filter { item ->
            when (shopTypeFilter) {
                "HOUSE" -> item.type == AssetType.HOUSE
                "LAND" -> item.type == AssetType.LAND
                "CAR" -> item.type == AssetType.CAR
                "MOTORBIKE" -> item.type == AssetType.MOTORBIKE
                "HEIRLOOM" -> item.type == AssetType.HEIRLOOM
                else -> true
            }
        }
    }
    val livingCost = remember(character) { financeEngine.estimateAnnualCostOfLiving(character) }

    LaunchedEffect(uiState.assetsMessage) {
        uiState.assetsMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onAssetsMessageDismissed()
        }
    }

    ConfirmableActionHost(
        state = pendingRepair,
        onConfirmed = { asset -> onRepairAsset(asset.id) }
    ) { asset, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_repair_asset_title),
            description = stringResource(
                R.string.dialog_repair_asset_body,
                asset.name,
                formatMoney(financeEngine.calculateRepairCost(asset, character.countryCode), character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_repair),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingRenovate,
        onConfirmed = { asset -> onRenovateAsset(asset.id) }
    ) { asset, onConfirm, onDismiss ->
        val nextLevel = asset.renovationLevel + 1
        val cost = financeEngine.calculateRenovationCost(asset, character.countryCode)
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_renovate_asset_title),
            description = stringResource(
                R.string.dialog_renovate_asset_body,
                asset.name,
                nextLevel,
                formatMoney(cost, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_renovate),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingRentOut,
        onConfirmed = { asset -> onRentOutProperty(asset.id) }
    ) { asset, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_rent_out_title),
            description = stringResource(
                R.string.dialog_rent_out_body,
                asset.name,
                formatMoney(financeEngine.estimateYearlyRent(asset), character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_rent_out),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingEvict,
        onConfirmed = { asset -> onEvictTenant(asset.id) }
    ) { asset, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_evict_title),
            description = stringResource(
                R.string.dialog_evict_body,
                asset.name,
                formatMoney(financeEngine.evictionFee(character), character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_evict_tenant),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingInvest,
        onConfirmed = { amount -> onInvestFunds(amount) }
    ) { amount, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_invest_title),
            description = stringResource(
                R.string.dialog_invest_body,
                formatMoney(amount, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_deposit),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingWithdraw,
        onConfirmed = { amount -> onWithdrawFunds(amount) }
    ) { amount, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_withdraw_title),
            description = stringResource(
                R.string.dialog_withdraw_body,
                formatMoney(amount, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_withdraw),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingSavingsDeposit,
        onConfirmed = { amount -> onDepositSavings(amount) }
    ) { amount, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_savings_deposit_title),
            description = stringResource(
                R.string.dialog_savings_deposit_body,
                formatMoney(amount, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_deposit),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingSavingsWithdraw,
        onConfirmed = { amount -> onWithdrawSavings(amount) }
    ) { amount, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_savings_withdraw_title),
            description = stringResource(
                R.string.dialog_savings_withdraw_body,
                formatMoney(amount, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_withdraw),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    ConfirmableActionHost(
        state = pendingJuniorTrustDeposit,
        onConfirmed = { amount -> onDepositJuniorTrust(amount) }
    ) { amount, onConfirm, onDismiss ->
        ConfirmActionDialog(
            title = stringResource(R.string.junior_trust_title),
            description = stringResource(
                R.string.junior_trust_deposit_prompt_fmt,
                formatMoney(amount, character.countryCode)
            ),
            confirmLabel = stringResource(R.string.btn_deposit),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }

    val assetsListState = rememberLazyListState()
    val bannerState = com.maisha.game.ui.kit.rememberContextBannerCollapseState()
    val assetsContext = com.maisha.game.ui.theme.MaishaContext.FINANCE
    CompositionLocalProvider(com.maisha.game.ui.theme.LocalMaishaContext provides assetsContext) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.canvas)
                .nestedScroll(
                    bannerState.createNestedScroll {
                        assetsListState.firstVisibleItemIndex == 0 && assetsListState.firstVisibleItemScrollOffset == 0
                    }
                )
                .semantics { isTraversalGroup = true }
        ) {
            com.maisha.game.ui.kit.ContextHeaderBanner(
                context = assetsContext,
                title = stringResource(R.string.screen_assets),
                subtitle = formatMoney(netWorth, character.countryCode),
                leadingIcon = AppIcons.NavAssets,
                scrollOffsetPx = bannerState.scrollOffsetPx,
                collapseRangePx = bannerState.collapseRangePx,
                expandedHeight = 96.dp,
                collapsedHeight = 56.dp
            )
            LazyColumn(
                state = assetsListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .semantics { traversalIndex = 0f },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            item(key = "finance_summary_card") {
                FinanceSummaryCard(
                    character = character,
                    netWorth = netWorth,
                    cashFlow = cashFlow,
                    onOpenStore = { activeAssetSheet = AssetSheet.STORE },
                    onOpenCountryFinance = { activeAssetSheet = AssetSheet.COUNTRY_FINANCE },
                    onOpenRemittance = { activeAssetSheet = AssetSheet.REMITTANCE },
                    onOpenLedger = { activeAssetSheet = AssetSheet.CASH_FLOW_LEDGER },
                    onOpenBanking = { activeAssetSheet = AssetSheet.MARKETS },
                    onOpenDebt = { activeAssetSheet = AssetSheet.DEBT_LIABILITIES },
                    onOpenInvestments = { activeAssetSheet = AssetSheet.MARKETS },
                    onOpenJuniorTrust = { showJuniorTrustDialog = true }
                )
            }

            if (character.age < 16) {
                item(key = "dependent_minor") {
                    LedgeCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = LedgeCardVariant.TINTED,
                        tone = Tone.INFO
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.forAssetCategory(AssetCategoryIcon.BANKING_SAVINGS),
                                contentDescription = null,
                                tint = tokens.info.accent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.assets_minor_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.assets_minor_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                            StatusPill(
                                label = stringResource(R.string.assets_blocked_minor_chip),
                                tone = Tone.MUTED,
                                leadingIcon = AppIcons.Lock
                            )
                            if (character.stats.money > 0 && character.alive) {
                                LedgeButton(
                                    text = stringResource(R.string.junior_trust_save_button),
                                    onClick = { showJuniorTrustDialog = true },
                                    variant = LedgeButtonVariant.PRIMARY,
                                    size = LedgeButtonSize.SMALL,
                                    leadingIcon = AppIcons.Money,
                                    fillMaxWidth = true
                                )
                            }
                        }
                    }
                }

                item(key = "minor_net_worth_history") {
                    val milestonePins = remember(character.unlockedMilestoneIds, character.age, character.eventLog.size) {
                        LifeArchetypeEngine.extractMilestonePins(character)
                    }
                    NetWorthHistoryChartCard(
                        snapshots = character.yearSnapshots,
                        currentAge = character.age,
                        currentNetWorth = netWorth,
                        currentCash = character.stats.money,
                        countryCode = character.countryCode,
                        milestonePins = milestonePins
                    )
                }

                item(key = "minor_locked_assets") {
                    LedgeCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = LedgeCardVariant.RAISED,
                        tone = Tone.NEUTRAL
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(
                                title = stringResource(R.string.screen_assets),
                                icon = AppIcons.forAssetCategory(AssetCategoryIcon.OVERVIEW),
                                tone = Tone.MUTED
                            )
                            ListRow(
                                title = stringResource(R.string.asset_cat_real_estate),
                                subtitle = stringResource(R.string.asset_cat_real_estate_desc),
                                icon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
                                tone = Tone.MUTED,
                                variant = LedgeCardVariant.FLAT,
                                enabled = false,
                                trailingContent = { AgeLockChip(requiredAge = 18, unlocked = false) }
                            )
                            ListRow(
                                title = stringResource(R.string.asset_cat_vehicles),
                                subtitle = stringResource(R.string.asset_cat_vehicles_desc),
                                icon = AppIcons.forAssetCategory(AssetCategoryIcon.VEHICLES),
                                tone = Tone.MUTED,
                                variant = LedgeCardVariant.FLAT,
                                enabled = false,
                                trailingContent = { AgeLockChip(requiredAge = 18, unlocked = false) }
                            )
                            ListRow(
                                title = stringResource(R.string.asset_cat_credit_debt),
                                subtitle = stringResource(R.string.debt_sheet_subtitle),
                                icon = AppIcons.forAssetCategory(AssetCategoryIcon.CREDIT_DEBT),
                                tone = Tone.MUTED,
                                variant = LedgeCardVariant.FLAT,
                                enabled = false,
                                trailingContent = { AgeLockChip(requiredAge = 18, unlocked = false) }
                            )
                        }
                    }
                }
            } else {
                val houses = character.assets.filter { it.type == AssetType.HOUSE }
                val vehicles = character.assets.filter {
                    it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE ||
                        it.type == AssetType.BOAT || it.type == AssetType.PRIVATE_JET
                }
                val propertyEquity = houses.sumOf { (it.currentValue - it.mortgageBalance).coerceAtLeast(0) }
                val vehicleUpkeep = vehicles.sumOf { it.monthlyUpkeep * 12 }
                val canOwnEstateOrVehicle = character.age >= 18

                item(key = "assets_filter_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chipLabels.forEachIndexed { idx, label ->
                            TagChip(
                                label = label,
                                tone = Tone.BRAND,
                                selected = selectedCategory == idx,
                                onClick = { selectedCategory = idx }
                            )
                        }
                    }
                }

                character.finance.yearsSinceBankruptcy?.let { yrs ->
                    item(key = "bankruptcy_banner") {
                        InlineBanner(
                            message = stringResource(R.string.bankruptcy_banner_active, yrs),
                            severity = BannerSeverity.WARNING
                        )
                    }
                }

                if (show(AssetsCategory.OVERVIEW) || show(AssetsCategory.OWNED) || show(AssetsCategory.ESTATE)) {
                    item(key = "my_place_diorama") {
                        MyPlaceDioramaCard(
                            character = character,
                            onSelectAsset = { asset -> selectedAssetForAction = asset },
                            onBrowseHomes = {
                                if (canOwnEstateOrVehicle) {
                                    activeAssetSheet = AssetSheet.REAL_ESTATE
                                }
                            }
                        )
                    }
                }

                if (show(AssetsCategory.OVERVIEW)) {
                    item(key = "drill_assets_group") {
                        LedgeCard(
                            modifier = Modifier.fillMaxWidth(),
                            variant = LedgeCardVariant.RAISED,
                            tone = Tone.NEUTRAL
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader(
                                    title = stringResource(R.string.screen_assets),
                                    subtitle = stringResource(R.string.wealth_dashboard_subtitle),
                                    icon = AppIcons.forAssetCategory(AssetCategoryIcon.OVERVIEW),
                                    tone = Tone.BRAND
                                )

                                ListRow(
                                    title = stringResource(R.string.asset_cat_real_estate),
                                    subtitle = if (houses.isNotEmpty()) {
                                        stringResource(
                                            R.string.asset_owned_summary_fmt,
                                            houses.size,
                                            formatMoney(propertyEquity, character.countryCode)
                                        )
                                    } else {
                                        stringResource(R.string.asset_cat_real_estate_desc)
                                    },
                                    icon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
                                    tone = Tone.POSITIVE,
                                    variant = LedgeCardVariant.FLAT,
                                    enabled = canOwnEstateOrVehicle,
                                    trailingContent = {
                                        if (!canOwnEstateOrVehicle) {
                                            AgeLockChip(requiredAge = 18, unlocked = false)
                                        } else if (houses.isNotEmpty()) {
                                            StatusPill(label = "${houses.size}", tone = Tone.POSITIVE)
                                        }
                                    },
                                    onClick = { if (canOwnEstateOrVehicle) activeAssetSheet = AssetSheet.REAL_ESTATE }
                                )

                                ListRow(
                                    title = stringResource(R.string.asset_cat_vehicles),
                                    subtitle = if (vehicles.isNotEmpty()) {
                                        stringResource(
                                            R.string.asset_vehicle_summary_fmt,
                                            vehicles.size,
                                            formatMoney(vehicleUpkeep, character.countryCode)
                                        )
                                    } else {
                                        stringResource(R.string.asset_cat_vehicles_desc)
                                    },
                                    icon = AppIcons.forAssetCategory(AssetCategoryIcon.VEHICLES),
                                    tone = Tone.INFO,
                                    variant = LedgeCardVariant.FLAT,
                                    enabled = canOwnEstateOrVehicle,
                                    trailingContent = {
                                        if (!canOwnEstateOrVehicle) {
                                            AgeLockChip(requiredAge = 18, unlocked = false)
                                        } else if (vehicles.isNotEmpty()) {
                                            StatusPill(label = "${vehicles.size}", tone = Tone.INFO)
                                        }
                                    },
                                    onClick = { if (canOwnEstateOrVehicle) activeAssetSheet = AssetSheet.VEHICLES }
                                )

                                ListRow(
                                    title = stringResource(R.string.asset_cat_markets),
                                    subtitle = stringResource(
                                        R.string.asset_portfolio_summary_fmt,
                                        formatMoney(character.investmentPortfolioValue, character.countryCode),
                                        formatMoney(character.savingsBalance, character.countryCode)
                                    ),
                                    icon = AppIcons.forAssetCategory(AssetCategoryIcon.MARKETS),
                                    tone = Tone.WARM,
                                    variant = LedgeCardVariant.FLAT,
                                    onClick = { activeAssetSheet = AssetSheet.MARKETS }
                                )

                                ListRow(
                                    title = stringResource(R.string.asset_cat_living),
                                    subtitle = stringResource(
                                        R.string.asset_living_summary_fmt,
                                        character.lifestyle.livingStandard.name,
                                        formatMoney(livingCost, character.countryCode)
                                    ),
                                    icon = AppIcons.forAssetCategory(AssetCategoryIcon.LIVING_STANDARD),
                                    tone = Tone.BRAND,
                                    variant = LedgeCardVariant.FLAT,
                                    onClick = { activeAssetSheet = AssetSheet.LIVING_STANDARD }
                                )

                                if (character.age >= 18) {
                                    val creditLimit = financeEngine.calculateCreditLimit(character)
                                    val creditUsed = character.finance.creditLineBalance
                                    val totalObligations = creditUsed + character.education.studentLoanBalance +
                                        character.assets.sumOf { it.mortgageBalance }
                                    ListRow(
                                        title = stringResource(R.string.asset_cat_credit_debt),
                                        subtitle = stringResource(
                                            R.string.credit_limit_apr_format,
                                            formatMoney(creditLimit, character.countryCode),
                                            financeEngine.creditAprPercent(character.finance.creditScore)
                                        ),
                                        icon = AppIcons.forAssetCategory(AssetCategoryIcon.CREDIT_DEBT),
                                        tone = if (totalObligations > 0) Tone.DANGER else Tone.INFO,
                                        variant = LedgeCardVariant.FLAT,
                                        trailingContent = {
                                            if (creditUsed > 0) {
                                                StatusPill(
                                                    label = formatMoney(creditUsed, character.countryCode),
                                                    tone = Tone.DANGER
                                                )
                                            }
                                        },
                                        onClick = { activeAssetSheet = AssetSheet.DEBT_LIABILITIES }
                                    )
                                }

                                if (willBeneficiaries.isNotEmpty() && character.alive) {
                                    ListRow(
                                        title = stringResource(R.string.asset_cat_will),
                                        subtitle = if (character.will != null) {
                                            stringResource(R.string.will_on_file)
                                        } else {
                                            stringResource(R.string.asset_cat_will_desc)
                                        },
                                        icon = AppIcons.forAssetCategory(AssetCategoryIcon.ESTATE_WILL),
                                        tone = if (character.will != null) Tone.POSITIVE else Tone.NEUTRAL,
                                        variant = LedgeCardVariant.FLAT,
                                        trailingContent = {
                                            if (character.will != null) {
                                                StatusPill(
                                                    label = stringResource(R.string.asset_will_on_file_badge),
                                                    tone = Tone.POSITIVE
                                                )
                                            }
                                        },
                                        onClick = { showWillEditor = true }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "country_wallet_card") {
                        CountryInstrumentWalletCard(
                            character = character,
                            onOpenWallet = { activeAssetSheet = AssetSheet.COUNTRY_FINANCE }
                        )
                    }

                    item(key = "net_worth_line_chart") {
                        val milestonePins = remember(character.unlockedMilestoneIds, character.age, character.eventLog.size) {
                            LifeArchetypeEngine.extractMilestonePins(character)
                        }
                        NetWorthHistoryChartCard(
                            snapshots = character.yearSnapshots,
                            currentAge = character.age,
                            currentNetWorth = netWorth,
                            currentCash = character.stats.money,
                            countryCode = character.countryCode,
                            milestonePins = milestonePins
                        )
                    }

                    item(key = "allocation_donut_chart") {
                        AllocationDonutCard(
                            character = character,
                            netWorth = netWorth,
                            countryCode = character.countryCode
                        )
                    }

                    item(key = "cash_flow_waterfall_chart") {
                        CashFlowWaterfallCard(
                            cashFlow = cashFlow,
                            countryCode = character.countryCode,
                            onOpenFullLedger = { activeAssetSheet = AssetSheet.CASH_FLOW_LEDGER }
                        )
                    }

                    item(key = "credit_score_gauge_card") {
                        CreditScoreGaugeCard(
                            character = character,
                            financeEngine = financeEngine
                        )
                    }
                }

                if (show(AssetsCategory.MARKETS)) {
                    if (category == AssetsCategory.MARKETS) {
                        item(key = "markets_country_wallet") {
                            CountryInstrumentWalletCard(
                                character = character,
                                onOpenWallet = { activeAssetSheet = AssetSheet.COUNTRY_FINANCE }
                            )
                        }
                    }

                    if (uiState.tipsLoaded && OnboardingTips.ASSETS_MARKETS !in uiState.seenTipIds) {
                        item(key = "markets_tip") {
                            DismissibleTipCard(
                                text = stringResource(R.string.tip_assets_markets),
                                onDismiss = onDismissAssetsMarketsTip
                            )
                        }
                    }

                    item(key = "savings_card") {
                        SavingsAccountCard(
                            savingsBalance = character.savingsBalance,
                            lastInterestPercent = character.lastSavingsInterestPercent,
                            countryCode = character.countryCode,
                            canDeposit = character.stats.money > 0 && character.alive,
                            canWithdraw = character.savingsBalance > 0 && character.alive,
                            onDeposit = { showSavingsDepositDialog = true },
                            onWithdraw = { showSavingsWithdrawDialog = true }
                        )
                    }

                    item(key = "investment_portfolio_card") {
                        InvestmentPortfolioCard(
                            portfolioValue = character.investmentPortfolioValue,
                            lastReturnPercent = character.lastPortfolioReturnPercent,
                            countryCode = character.countryCode,
                            currentStrategy = character.lifestyle.portfolioStrategy,
                            canDeposit = character.stats.money > 0 && character.alive,
                            canWithdraw = character.investmentPortfolioValue > 0 && character.alive,
                            onDeposit = { showInvestDialog = true },
                            onWithdraw = { showWithdrawDialog = true },
                            onSetStrategy = onSetPortfolioStrategy,
                            allocation = character.finance.portfolioAllocation,
                            returnHistory = character.finance.portfolioReturnHistory,
                            onSetAllocation = onSetPortfolioAllocation
                        )
                    }
                }

                if (show(AssetsCategory.ESTATE) && willBeneficiaries.isNotEmpty() && character.alive) {
                    item(key = "estate_planning_card") {
                        LedgeCard(
                            modifier = Modifier.fillMaxWidth(),
                            variant = LedgeCardVariant.RAISED,
                            tone = Tone.NEUTRAL
                        ) {
                            SectionHeader(
                                title = stringResource(R.string.section_estate_planning),
                                icon = AppIcons.forAssetCategory(AssetCategoryIcon.ESTATE_WILL),
                                tone = Tone.BRAND
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LedgeButton(
                                text = stringResource(R.string.btn_last_will),
                                onClick = { showWillEditor = true },
                                variant = LedgeButtonVariant.PRIMARY,
                                size = LedgeButtonSize.SMALL,
                                fillMaxWidth = true
                            )
                            if (character.will != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusPill(
                                    label = stringResource(R.string.will_on_file),
                                    tone = Tone.POSITIVE
                                )
                            }
                        }
                    }
                }

                if (show(AssetsCategory.OWNED)) {
                    item(key = "owned_assets_header") {
                        SectionHeader(
                            title = stringResource(R.string.section_owned_count, character.assets.size),
                            icon = AppIcons.forAssetCategory(AssetCategoryIcon.OVERVIEW),
                            tone = Tone.POSITIVE
                        )
                    }

                    if (character.assets.isEmpty()) {
                        item(key = "empty_owned_assets") {
                            DesignedEmptyState(scene = DesignedStateScene.NO_ASSETS)
                        }
                    } else {
                        itemsIndexed(character.assets, key = { idx, asset -> "${asset.id}_$idx" }) { _, asset ->
                            OwnedAssetCard(
                                asset = asset,
                                countryCode = character.countryCode,
                                currentGeneration = character.generationNumber,
                                repairCost = financeEngine.calculateRepairCost(asset, character.countryCode),
                                renovationCost = financeEngine.calculateRenovationCost(asset, character.countryCode),
                                yearlyYield = financeEngine.estimateYearlyRent(asset),
                                onInspect = { selectedAssetForAction = asset },
                                onLifestyleAction = onPerformLeisure,
                                onSell = { onSellAsset(asset.id) },
                                onRepair = { pendingRepair.request(asset) },
                                onRenovate = { pendingRenovate.request(asset) },
                                onRentOut = { pendingRentOut.request(asset) },
                                onEvict = { pendingEvict.request(asset) }
                            )
                        }
                    }
                }

                if (show(AssetsCategory.SHOP)) {
                    item(key = "shop_header_and_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(
                                title = stringResource(R.string.section_shop),
                                icon = AppIcons.forAssetCategory(AssetCategoryIcon.REAL_ESTATE),
                                tone = Tone.BRAND
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ALL" to R.string.chip_shop_all,
                                    "HOUSE" to R.string.chip_shop_house,
                                    "LAND" to R.string.chip_shop_land,
                                    "CAR" to R.string.chip_shop_car,
                                    "MOTORBIKE" to R.string.chip_shop_motorbike,
                                    "HEIRLOOM" to R.string.chip_shop_heirloom
                                ).forEach { (key, labelRes) ->
                                    TagChip(
                                        label = stringResource(labelRes),
                                        tone = Tone.POSITIVE,
                                        selected = shopTypeFilter == key,
                                        onClick = { shopTypeFilter = key }
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(shopCatalog, key = { idx, catalogItem -> "shop_${catalogItem.id}_$idx" }) { _, catalogItem ->
                        WealthShopAssetCard(
                            item = catalogItem,
                            character = character,
                            financeEngine = financeEngine,
                            prestigeBadge = if (catalogItem.type == AssetType.HOUSE && isPrestigeEligible) {
                                stringResource(R.string.label_prestige_mortgage)
                            } else null,
                            onBuyCash = { onPurchaseAsset(catalogItem.id) },
                            onConfigureMortgage = if (catalogItem.type == AssetType.HOUSE) {
                                { mortgageTargetItem = catalogItem }
                            } else null,
                            onPaintSelected = { paintIdx -> onSelectShopAssetPaint(catalogItem.id, paintIdx) }
                        )
                    }
                }
            }

            item(key = "assets_bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
    }

    if (showInvestDialog) {
        PortfolioTransferDialog(
            title = stringResource(R.string.dialog_invest_title),
            maxAmount = character.stats.money,
            countryCode = character.countryCode,
            confirmLabel = stringResource(R.string.btn_deposit),
            onDismiss = { showInvestDialog = false },
            onConfirm = { amount ->
                showInvestDialog = false
                pendingInvest.request(amount)
            }
        )
    }

    if (showWithdrawDialog) {
        PortfolioTransferDialog(
            title = stringResource(R.string.dialog_withdraw_title),
            maxAmount = character.investmentPortfolioValue,
            countryCode = character.countryCode,
            confirmLabel = stringResource(R.string.btn_withdraw),
            onDismiss = { showWithdrawDialog = false },
            onConfirm = { amount ->
                showWithdrawDialog = false
                pendingWithdraw.request(amount)
            }
        )
    }

    if (showSavingsDepositDialog) {
        PortfolioTransferDialog(
            title = stringResource(R.string.dialog_savings_deposit_title),
            maxAmount = character.stats.money,
            countryCode = character.countryCode,
            confirmLabel = stringResource(R.string.btn_deposit),
            onDismiss = { showSavingsDepositDialog = false },
            onConfirm = { amount ->
                showSavingsDepositDialog = false
                pendingSavingsDeposit.request(amount)
            }
        )
    }

    if (showSavingsWithdrawDialog) {
        PortfolioTransferDialog(
            title = stringResource(R.string.dialog_savings_withdraw_title),
            maxAmount = character.savingsBalance,
            countryCode = character.countryCode,
            confirmLabel = stringResource(R.string.btn_withdraw),
            onDismiss = { showSavingsWithdrawDialog = false },
            onConfirm = { amount ->
                showSavingsWithdrawDialog = false
                pendingSavingsWithdraw.request(amount)
            }
        )
    }

    if (showJuniorTrustDialog) {
        PortfolioTransferDialog(
            title = stringResource(R.string.junior_trust_title),
            maxAmount = character.stats.money,
            countryCode = character.countryCode,
            confirmLabel = stringResource(R.string.btn_deposit),
            onDismiss = { showJuniorTrustDialog = false },
            onConfirm = { amount ->
                showJuniorTrustDialog = false
                pendingJuniorTrustDeposit.request(amount)
            }
        )
    }

    if (showWillEditor) {
        WillEditorDialog(
            beneficiaries = willBeneficiaries,
            initialWill = character.will,
            netWorth = netWorth,
            countryCode = character.countryCode,
            activePerkIds = character.activeFamilyPerkIds,
            preservedAssetsCount = character.assets.count { it.isPreservedAcrossGenerations() },
            ownedAssets = character.assets,
            onDismiss = { showWillEditor = false },
            onSave = { will ->
                onSaveWill(will)
                showWillEditor = false
            },
            onClear = {
                onSaveWill(null)
                showWillEditor = false
            }
        )
    }

    mortgageTargetItem?.let { item ->
        MortgageConfiguratorSheet(
            item = item,
            character = character,
            financeEngine = financeEngine,
            onConfirmMortgage = { downPct, termYears ->
                mortgageTargetItem = null
                onPurchaseWithMortgage(item.id, downPct, termYears)
            },
            onDismiss = { mortgageTargetItem = null }
        )
    }

    when (activeAssetSheet) {
        AssetSheet.REAL_ESTATE -> {
            val realEstateCatalog = remember(character.countryCode, carMakeCatalog, streetCatalog) {
                AssetCatalog.withPropertyListings(character.countryCode, carMakeCatalog, streetCatalog)
                    .filter { it.type == AssetType.HOUSE }
            }
            RealEstateMarketSheet(
                character = character,
                financeEngine = financeEngine,
                isPrestigeEligible = isPrestigeEligible,
                realEstateCatalog = realEstateCatalog,
                onSelectOwnedHouse = { house ->
                    activeAssetSheet = AssetSheet.NONE
                    selectedAssetForAction = house
                },
                onBuyCash = { item ->
                    activeAssetSheet = AssetSheet.NONE
                    onPurchaseAsset(item.id)
                },
                onConfigureMortgage = { item ->
                    activeAssetSheet = AssetSheet.NONE
                    mortgageTargetItem = item
                },
                onSelectShopAssetPaint = onSelectShopAssetPaint,
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.VEHICLES -> {
            val vehiclesCatalog = remember(character.countryCode, carMakeCatalog, streetCatalog) {
                AssetCatalog.withPropertyListings(character.countryCode, carMakeCatalog, streetCatalog)
                    .filter {
                        it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE ||
                            it.type == AssetType.BOAT || it.type == AssetType.PRIVATE_JET
                    }
            }
            VehiclesMarketSheet(
                character = character,
                financeEngine = financeEngine,
                vehiclesCatalog = vehiclesCatalog,
                onSelectOwnedVehicle = { vehicle ->
                    activeAssetSheet = AssetSheet.NONE
                    selectedAssetForAction = vehicle
                },
                onBuyCash = { item ->
                    activeAssetSheet = AssetSheet.NONE
                    onPurchaseAsset(item.id)
                },
                onSelectShopAssetPaint = onSelectShopAssetPaint,
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.MARKETS -> {
            MarketsSheet(
                character = character,
                onOpenSavingsDeposit = { showSavingsDepositDialog = true },
                onOpenSavingsWithdraw = { showSavingsWithdrawDialog = true },
                onOpenInvestDeposit = { showInvestDialog = true },
                onOpenInvestWithdraw = { showWithdrawDialog = true },
                onSetPortfolioStrategy = onSetPortfolioStrategy,
                onSetPortfolioAllocation = onSetPortfolioAllocation,
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.LIVING_STANDARD -> {
            LivingStandardSheet(
                character = character,
                livingCost = livingCost,
                onSelect = onSetLivingStandard,
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.CASH_FLOW_LEDGER -> {
            CashFlowLedgerSheet(
                character = character,
                cashFlow = cashFlow,
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.DEBT_LIABILITIES -> {
            DebtLiabilitiesSheet(
                character = character,
                financeEngine = financeEngine,
                onPayMortgage = { id ->
                    activeAssetSheet = AssetSheet.NONE
                    onPayMortgage(id)
                },
                onPrepayMortgagePrincipal = { id, amount ->
                    activeAssetSheet = AssetSheet.NONE
                    onPrepayMortgagePrincipal(id, amount)
                },
                onRepayStudentLoan = { amount ->
                    activeAssetSheet = AssetSheet.NONE
                    onRepayStudentLoan(amount)
                },
                onDrawCreditLine = onDrawCreditLine,
                onRepayCreditLine = onRepayCreditLine,
                onDeclareBankruptcy = {
                    activeAssetSheet = AssetSheet.NONE
                    onDeclareBankruptcy()
                },
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.STORE -> {
            DynastyVaultStoreSheet(
                character = character,
                billingProducts = billingProducts,
                isBillingConnected = isBillingConnected,
                isBillingAvailable = isBillingAvailable,
                isAdFree = isAdFree,
                isCreatorPass = isCreatorPass,
                onPurchaseProduct = onPurchaseProduct,
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.COUNTRY_FINANCE -> {
            CountryFinanceSheet(
                character = character,
                onDeposit = { amount ->
                    activeAssetSheet = AssetSheet.NONE
                    onDepositCountryInstrument(amount)
                },
                onWithdraw = { amount ->
                    activeAssetSheet = AssetSheet.NONE
                    onWithdrawCountryInstrument(amount)
                },
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.REMITTANCE -> {
            RemittanceSheet(
                character = character,
                onSendRemittance = { amount ->
                    activeAssetSheet = AssetSheet.NONE
                    onSendRemittance(amount)
                },
                onDismiss = { activeAssetSheet = AssetSheet.NONE }
            )
        }
        AssetSheet.NONE -> Unit
    }

    selectedAssetForAction?.let { asset ->
        SelectedAssetDetailSheet(
            asset = asset,
            character = character,
            financeEngine = financeEngine,
            onPayMortgage = onPayMortgage,
            onPrepayMortgagePrincipal = onPrepayMortgagePrincipal,
            onServiceAsset = onServiceAsset,
            onRequestRenovate = { pendingRenovate.request(it) },
            onRequestEvict = { pendingEvict.request(it) },
            onRequestRentOut = { pendingRentOut.request(it) },
            onRequestRepair = { pendingRepair.request(it) },
            onPerformLeisure = onPerformLeisure,
            onSellAsset = onSellAsset,
            onDesignateFamilyEstate = onDesignateFamilyEstate,
            onDismiss = { selectedAssetForAction = null }
        )
    }
}

@Composable
internal fun LivingStandardCard(
    character: Character,
    estimatedCost: Int,
    onSelect: (LivingStandard) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.section_living_standard),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.brand.accent
            )
            Text(
                text = stringResource(
                    R.string.format_living_cost_estimate,
                    formatMoney(estimatedCost, character.countryCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LivingStandard.entries.forEach { standard ->
                    val label = when (standard) {
                        LivingStandard.FRUGAL -> stringResource(R.string.living_standard_frugal)
                        LivingStandard.MODEST -> stringResource(R.string.living_standard_modest)
                        LivingStandard.COMFORTABLE -> stringResource(R.string.living_standard_comfortable)
                        LivingStandard.LUXURY -> stringResource(R.string.living_standard_luxury)
                    }
                    TagChip(
                        label = label,
                        tone = Tone.BRAND,
                        selected = character.lifestyle.livingStandard == standard,
                        enabled = character.alive,
                        onClick = { onSelect(standard) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SavingsAccountCard(
    savingsBalance: Int,
    lastInterestPercent: Int,
    countryCode: String,
    canDeposit: Boolean,
    canWithdraw: Boolean,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val interestLabel = if (savingsBalance <= 0) {
        stringResource(R.string.savings_no_interest_yet)
    } else {
        stringResource(R.string.format_savings_interest, lastInterestPercent)
    }
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.INFO
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.section_savings),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.info.accent
            )
            Text(
                text = formatMoney(savingsBalance, countryCode),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.inkPrimary
            )
            Text(
                text = interestLabel,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.positive.accent
            )
            Text(
                text = stringResource(R.string.savings_desc),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.btn_deposit),
                    onClick = onDeposit,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL,
                    enabled = canDeposit,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.btn_withdraw),
                    onClick = onWithdraw,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    enabled = canWithdraw,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InvestmentPortfolioCard(
    portfolioValue: Int,
    lastReturnPercent: Int,
    countryCode: String,
    currentStrategy: PortfolioStrategy,
    canDeposit: Boolean,
    canWithdraw: Boolean,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onSetStrategy: (PortfolioStrategy) -> Unit,
    allocation: PortfolioAllocation = PortfolioAllocation(),
    returnHistory: List<Int> = emptyList(),
    onSetAllocation: (PortfolioAllocation) -> Unit = {}
) {
    val tokens = MaishaKitTheme.tokens
    val returnColor = when {
        lastReturnPercent > 0 -> tokens.positive.accent
        lastReturnPercent < 0 -> tokens.danger.accent
        else -> tokens.inkSecondary
    }
    val returnLabel = when {
        portfolioValue <= 0 -> stringResource(R.string.portfolio_no_return_yet)
        lastReturnPercent > 0 -> stringResource(R.string.format_portfolio_return_pos, lastReturnPercent)
        lastReturnPercent < 0 -> stringResource(R.string.format_portfolio_return_neg, lastReturnPercent)
        else -> stringResource(R.string.format_portfolio_return_flat)
    }

    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.WARM
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.section_investment_portfolio),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.brand.accent
            )
            Text(
                text = formatMoney(portfolioValue, countryCode),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.inkPrimary
            )
            Text(
                text = returnLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = returnColor
            )
            if (returnHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    returnHistory.forEach { pct ->
                        val frac = (kotlin.math.abs(pct) / 45f).coerceIn(0.18f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((28 * frac).dp)
                                .background(
                                    color = if (pct >= 0) tokens.positive.accent else tokens.danger.accent,
                                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                )
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            ) {
                if (allocation.indexEtfPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(allocation.indexEtfPercent.toFloat())
                            .height(8.dp)
                            .background(tokens.info.accent, RoundedCornerShape(2.dp))
                    )
                }
                if (allocation.equitiesPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(allocation.equitiesPercent.toFloat())
                            .height(8.dp)
                            .background(tokens.positive.accent, RoundedCornerShape(2.dp))
                    )
                }
                if (allocation.bondsPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(allocation.bondsPercent.toFloat())
                            .height(8.dp)
                            .background(tokens.warm.accent, RoundedCornerShape(2.dp))
                    )
                }
                if (allocation.venturePercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(allocation.venturePercent.toFloat())
                            .height(8.dp)
                            .background(tokens.danger.accent, RoundedCornerShape(2.dp))
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.format_portfolio_sleeves,
                    allocation.indexEtfPercent,
                    allocation.equitiesPercent,
                    allocation.bondsPercent,
                    allocation.venturePercent
                ),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val safeMix = PortfolioAllocation(25, 10, 65, 0)
                val coreMix = PortfolioAllocation(60, 20, 15, 5)
                val ventureMix = PortfolioAllocation(20, 45, 5, 30)
                TagChip(
                    label = stringResource(R.string.sleeve_safe_bonds),
                    tone = Tone.INFO,
                    selected = allocation == safeMix,
                    onClick = { onSetAllocation(safeMix) }
                )
                TagChip(
                    label = stringResource(R.string.sleeve_index_core),
                    tone = Tone.POSITIVE,
                    selected = allocation == coreMix,
                    onClick = { onSetAllocation(coreMix) }
                )
                TagChip(
                    label = stringResource(R.string.sleeve_venture_tilt),
                    tone = Tone.DANGER,
                    selected = allocation == ventureMix,
                    onClick = { onSetAllocation(ventureMix) }
                )
            }
            Text(
                text = stringResource(R.string.section_portfolio_strategy),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PortfolioStrategy.entries.forEach { strategy ->
                    val label = when (strategy) {
                        PortfolioStrategy.CONSERVATIVE -> stringResource(R.string.portfolio_conservative)
                        PortfolioStrategy.BALANCED -> stringResource(R.string.portfolio_balanced)
                        PortfolioStrategy.AGGRESSIVE -> stringResource(R.string.portfolio_aggressive)
                    }
                    TagChip(
                        label = label,
                        tone = Tone.BRAND,
                        selected = strategy == currentStrategy,
                        onClick = { if (strategy != currentStrategy) onSetStrategy(strategy) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.btn_deposit),
                    onClick = onDeposit,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL,
                    enabled = canDeposit,
                    modifier = Modifier.weight(1f)
                )
                LedgeButton(
                    text = stringResource(R.string.btn_withdraw),
                    onClick = onWithdraw,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    enabled = canWithdraw,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PortfolioTransferDialog(
    title: String,
    maxAmount: Int,
    countryCode: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    if (maxAmount <= 0) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var sliderValue by remember(maxAmount) { mutableFloatStateOf(maxAmount / 2f) }
    val amount = sliderValue.toInt().coerceIn(1, maxAmount)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = tokens.inkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = formatMoney(amount, countryCode),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.warm.accent
                )
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 1f..maxAmount.toFloat()
                )
                Text(
                    text = stringResource(
                        R.string.format_transfer_max,
                        formatMoney(maxAmount, countryCode)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(amount) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
internal fun WillEditorDialog(
    beneficiaries: List<Person>,
    initialWill: Map<String, Int>?,
    netWorth: Int,
    countryCode: String,
    activePerkIds: List<String> = emptyList(),
    preservedAssetsCount: Int = 0,
    ownedAssets: List<Asset> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Map<String, Int>) -> Unit,
    onClear: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val shares = remember(beneficiaries, initialWill) {
        mutableStateMapOf<String, Int>().apply {
            beneficiaries.forEach { person ->
                put(person.id, initialWill?.get(person.id) ?: 0)
            }
            put(LegacyEngine.WILL_CHARITY_KEY, initialWill?.get(LegacyEngine.WILL_CHARITY_KEY) ?: 0)
            if (initialWill == null && beneficiaries.isNotEmpty()) {
                val even = 100 / beneficiaries.size
                val remainder = 100 - even * beneficiaries.size
                beneficiaries.forEachIndexed { index, person ->
                    put(person.id, even + if (index == 0) remainder else 0)
                }
            }
        }
    }
    val total = shares.values.sum()
    val canSave = total == 100
    val charityPct = (shares[LegacyEngine.WILL_CHARITY_KEY] ?: 0).coerceIn(0, 100)
    val grossEstateCash = netWorth.coerceAtLeast(0)
    val estCharity = ((grossEstateCash.toLong() * charityPct) / 100L).toInt().coerceIn(0, grossEstateCash)
    val taxableBase = (grossEstateCash - estCharity).coerceAtLeast(0)
    val exemption = EstateTaxCatalog.scaledExemption(countryCode)
    val effectiveRate = EstateTaxCatalog.effectiveRatePercent(countryCode, activePerkIds)
    val estTax = EstateTaxCatalog.calculateTax(taxableBase, countryCode, activePerkIds)
    val estNetHeirs = (taxableBase - estTax).coerceAtLeast(0)
    val countryName = CountryCatalog.getCountry(countryCode).displayName
    val grudgeThreshold = EconomyScaler.scaleAmount(GameEngine.WILL_GRUDGE_MIN_NET_WORTH_KENYA, countryCode)
    val hasExcludedAdultHeir = netWorth >= grudgeThreshold && beneficiaries.any { person ->
        (person.relation == RelationType.SPOUSE || (person.relation == RelationType.CHILD && person.age >= 18)) &&
            (shares[person.id] ?: 0) == 0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_will_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_will_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                beneficiaries.forEach { person ->
                    val share = shares[person.id] ?: 0
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = willRelationLabel(person),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkTertiary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { shares[person.id] = (share - 5).coerceAtLeast(0) },
                                    enabled = share > 0
                                ) { Text("−") }
                                Text(
                                    text = stringResource(R.string.format_will_percent, share),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                TextButton(
                                    onClick = { shares[person.id] = (share + 5).coerceAtMost(100) },
                                    enabled = share < 100
                                ) { Text("+") }
                            }
                        }
                        if (share > 0 && beneficiaries.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { shares[person.id] = 0 },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.will_disinherit_action),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.danger.accent
                                    )
                                }
                            }
                        }
                    }
                }

                // Civic Philanthropy Charity Row (tax-exempt bequest)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Philanthropy,
                            contentDescription = null,
                            tint = tokens.positive.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.will_charity_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.positive.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                shares[LegacyEngine.WILL_CHARITY_KEY] = (charityPct - 5).coerceAtLeast(0)
                            },
                            enabled = charityPct > 0
                        ) { Text("−") }
                        Text(
                            text = stringResource(R.string.format_will_percent, charityPct),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.positive.accent,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        TextButton(
                            onClick = {
                                shares[LegacyEngine.WILL_CHARITY_KEY] = (charityPct + 5).coerceAtMost(100)
                            },
                            enabled = charityPct < 100
                        ) { Text("+") }
                    }
                }

                Text(
                    text = stringResource(R.string.format_will_total, total),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSave) tokens.positive.accent else tokens.danger.accent
                )

                LedgeCard(variant = LedgeCardVariant.SUNKEN, tone = Tone.NEUTRAL) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (estCharity > 0) {
                            Text(
                                text = stringResource(
                                    R.string.will_charity_preview_fmt,
                                    charityPct,
                                    formatMoney(estCharity, countryCode)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.positive.accent
                            )
                        }
                        Text(
                            text = if (estTax > 0) {
                                stringResource(
                                    R.string.will_tax_preview_fmt,
                                    countryName,
                                    effectiveRate,
                                    formatMoney(exemption, countryCode),
                                    formatMoney(estTax, countryCode)
                                )
                            } else {
                                stringResource(
                                    R.string.will_tax_exempt_note_fmt,
                                    countryName,
                                    formatMoney(exemption, countryCode)
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (estTax > 0) tokens.warning.onContainer else tokens.inkSecondary
                        )
                        Text(
                            text = stringResource(
                                R.string.will_net_heirs_preview_fmt,
                                formatMoney(estNetHeirs, countryCode)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        if (preservedAssetsCount > 0) {
                            Text(
                                text = pluralStringResource(R.plurals.will_estate_preserved_fmt, preservedAssetsCount, preservedAssetsCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.warm.onContainer
                            )
                        }
                    }
                }

                if (hasExcludedAdultHeir) {
                    InlineBanner(
                        message = stringResource(R.string.will_disinherit_warning),
                        severity = BannerSeverity.WARNING
                    )
                }

                if (ownedAssets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.will_assets_preview_title, ownedAssets.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ownedAssets.take(6).forEach { asset ->
                                val thumbArchetype = resolveArchetypeForOwnedAsset(asset)
                                val thumbPaint = resolvePaintVariantForOwnedAsset(asset)
                                val preserved = asset.isPreservedAcrossGenerations()
                                LedgeCard(
                                    variant = LedgeCardVariant.FLAT,
                                    tone = if (preserved) Tone.WARM else Tone.NEUTRAL,
                                    hasLedge = false,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.size(42.dp)) {
                                            AssetIllustrationView(
                                                archetype = thumbArchetype,
                                                detail = AssetDetailLevel.THUMBNAIL_56,
                                                paintIndex = thumbPaint,
                                                condition = asset.condition,
                                                countryCode = countryCode,
                                                catalogId = asset.catalogId.orEmpty()
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = asset.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stringResource(
                                                    if (preserved) R.string.will_asset_preserved
                                                    else R.string.will_asset_liquidated
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (preserved) tokens.warm.onContainer else tokens.inkSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(shares.toMap()) }, enabled = canSave) {
                Text(stringResource(R.string.btn_save_will))
            }
        },
        dismissButton = {
            Row {
                if (initialWill != null) {
                    TextButton(onClick = onClear) {
                        Text(stringResource(R.string.btn_clear_will))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        }
    )
}

@Composable
private fun willRelationLabel(person: Person): String = when (person.relation) {
    RelationType.SPOUSE -> if (person.isMarried) {
        stringResource(R.string.relation_spouse)
    } else {
        stringResource(R.string.relation_partner_dating)
    }
    RelationType.CHILD -> stringResource(R.string.relation_child)
    RelationType.GRANDCHILD -> stringResource(R.string.relation_grandchild)
    else -> person.relation.name
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnedAssetCard(
    asset: Asset,
    countryCode: String,
    currentGeneration: Int,
    repairCost: Int,
    renovationCost: Int,
    yearlyYield: Int,
    onInspect: () -> Unit,
    onLifestyleAction: (LeisureActivity) -> Unit = {},
    onSell: () -> Unit,
    onRepair: () -> Unit,
    onRenovate: () -> Unit,
    onRentOut: () -> Unit,
    onEvict: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val isHeirloom = asset.isHeirloom
    val generationsHeld = (currentGeneration - asset.generationAcquired).coerceAtLeast(0)
    val delta = asset.currentValue - asset.purchasePrice
    val percent = if (asset.purchasePrice > 0) ((delta.toDouble() / asset.purchasePrice) * 100).toInt() else 0
    val equity = (asset.currentValue - asset.mortgageBalance).coerceAtLeast(0)

    LedgeCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isHeirloom) {
                    Modifier.shadow(8.dp, RoundedCornerShape(16.dp), spotColor = tokens.warm.accent.copy(alpha = 0.35f))
                } else Modifier
            ),
        variant = if (isHeirloom) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED,
        tone = if (isHeirloom) Tone.WARM else Tone.NEUTRAL,
        onClick = onInspect,
        contentDescription = asset.name
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val ownedArchetype = remember(asset) { resolveArchetypeForOwnedAsset(asset) }
            val ownedTierBand = remember(asset) {
                resolveAssetTierBand(asset.purchasePrice, asset.type, asset.isHeirloom)
            }
            val ownedPaint = remember(asset) { resolvePaintVariantForOwnedAsset(asset) }
            IllustratedAssetPlate(
                archetype = ownedArchetype,
                tierBand = ownedTierBand,
                paintIndex = ownedPaint,
                detail = AssetDetailLevel.CARD_120,
                condition = asset.condition,
                countryCode = countryCode,
                catalogId = asset.catalogId.orEmpty(),
                height = if (isHeirloom) 114.dp else 124.dp,
                showConditionBadge = !isHeirloom,
                showTierBadge = true,
                contentDescriptionText = asset.name
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isHeirloom) {
                        HeirloomBadge()
                        Text(
                            text = if (generationsHeld > 0) {
                                pluralStringResource(R.plurals.format_heirloom_generations, generationsHeld, generationsHeld)
                            } else {
                                stringResource(R.string.label_heirloom_new)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.warm.accent
                        )
                    } else {
                        Text(
                            text = asset.type.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkTertiary
                        )
                    }
                }
                MoneyText(
                    amount = asset.currentValue,
                    countryCode = countryCode,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.warm.accent,
                    enableSparkle = false
                )
                if (delta > 0) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.content_desc_asset_value_up),
                        tint = tokens.positive.accent,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (delta < 0) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.content_desc_asset_value_down),
                        tint = tokens.danger.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (asset.mortgageBalance > 0) {
                    StatusPill(
                        label = stringResource(R.string.format_asset_equity, formatMoney(equity, countryCode)),
                        tone = Tone.POSITIVE
                    )
                    StatusPill(
                        label = stringResource(R.string.format_asset_mortgage, formatMoney(asset.mortgageBalance, countryCode)),
                        tone = Tone.WARNING
                    )
                } else if (asset.type == AssetType.HOUSE && !isHeirloom) {
                    StatusPill(
                        label = stringResource(R.string.my_place_mortgage_paid_badge),
                        tone = Tone.POSITIVE
                    )
                }
                if (asset.type == AssetType.LAND) {
                    StatusPill(
                        label = stringResource(R.string.estate_badge_land),
                        tone = Tone.POSITIVE
                    )
                }
                if (asset.isFamilyEstate && !isHeirloom) {
                    StatusPill(
                        label = stringResource(R.string.estate_badge_preserved),
                        tone = Tone.WARM,
                        leadingIcon = AppIcons.HeirCrown
                    )
                }
                if (delta != 0) {
                    val isGain = delta > 0
                    val pillText = if (isGain) {
                        stringResource(R.string.format_appreciated, percent, formatMoney(delta, countryCode))
                    } else {
                        stringResource(R.string.format_depreciated, percent, formatMoney(-delta, countryCode))
                    }
                    StatusPill(
                        label = pillText,
                        tone = if (isGain) Tone.POSITIVE else Tone.DANGER
                    )
                }
            }

            if (asset.mortgageBalance > 0 && asset.currentValue > 0) {
                val equityFraction = (equity.toFloat() / asset.currentValue).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.asset_home_equity_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary
                        )
                        Text(
                            text = stringResource(R.string.asset_equity_percent_owned_fmt, (equityFraction * 100).toInt()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.positive.accent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.surfaceSunken)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(equityFraction)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(tokens.positive.accent)
                        )
                    }
                }
            }

            if (!isHeirloom) {
                StatBar(
                    type = StatType.CONDITION,
                    value = asset.condition,
                    label = stringResource(R.string.stat_condition),
                    barColorOverride = when {
                        asset.condition >= 70 -> tokens.positive.accent
                        asset.condition >= 40 -> tokens.warning.accent
                        else -> tokens.danger.accent
                    }
                )
                Text(
                    text = stringResource(R.string.format_upkeep_monthly, formatMoney(asset.monthlyUpkeep, countryCode)),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )

                if (asset.condition < FinanceEngine.REPAIR_UI_THRESHOLD) {
                    LedgeButton(
                        text = stringResource(R.string.btn_repair_with_cost, formatMoney(repairCost, countryCode)),
                        onClick = onRepair,
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }
                if (asset.type == AssetType.HOUSE && asset.condition >= FinanceEngine.RENOVATE_MIN_CONDITION && asset.renovationLevel < 3) {
                    LedgeButton(
                        text = stringResource(R.string.btn_renovate_with_cost, formatMoney(renovationCost, countryCode)),
                        onClick = onRenovate,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }
                if (asset.type == AssetType.HOUSE || asset.type == AssetType.LAND) {
                    if (asset.isRentedOut) {
                        StatusPill(
                            label = stringResource(R.string.format_yearly_yield, formatMoney(yearlyYield, countryCode)),
                            tone = Tone.POSITIVE
                        )
                        LedgeButton(
                            text = stringResource(R.string.btn_evict_tenant),
                            onClick = onEvict,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            fillMaxWidth = true
                        )
                    } else {
                        LedgeButton(
                            text = stringResource(R.string.btn_rent_out),
                            onClick = onRentOut,
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL,
                            fillMaxWidth = true
                        )
                    }
                }
                if (asset.type == AssetType.BOAT) {
                    LedgeButton(
                        text = stringResource(R.string.btn_yacht_day),
                        onClick = { onLifestyleAction(LeisureActivity.YACHT_DAY) },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        leadingIcon = AppIcons.Travel,
                        fillMaxWidth = true
                    )
                }
                if (asset.type == AssetType.PRIVATE_JET) {
                    LedgeButton(
                        text = stringResource(R.string.btn_private_jet_trip),
                        onClick = { onLifestyleAction(LeisureActivity.PRIVATE_JET_TRIP) },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        leadingIcon = AppIcons.Travel,
                        fillMaxWidth = true
                    )
                }
                LedgeButton(
                    text = stringResource(R.string.btn_sell),
                    onClick = onSell,
                    variant = LedgeButtonVariant.DANGER,
                    size = LedgeButtonSize.SMALL,
                    fillMaxWidth = true
                )
            } else {
                Text(
                    text = stringResource(R.string.heirloom_no_upkeep),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun HeirloomBadge() {
    StatusPill(
        label = stringResource(R.string.label_heirloom),
        tone = Tone.WARM,
        leadingIcon = AppIcons.forAssetCategory(AssetCategoryIcon.HEIRLOOMS)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinanceSummaryCard(
    character: Character,
    netWorth: Int,
    cashFlow: AnnualCashFlow,
    onOpenStore: () -> Unit,
    onOpenCountryFinance: () -> Unit,
    onOpenRemittance: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenBanking: () -> Unit,
    onOpenDebt: () -> Unit,
    onOpenInvestments: () -> Unit,
    onOpenJuniorTrust: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val creditTier = CreditRatingTier.forScore(character.finance.creditScore)
    val creditTone = when (creditTier) {
        CreditRatingTier.EXCELLENT -> Tone.POSITIVE
        CreditRatingTier.GOOD -> Tone.INFO
        CreditRatingTier.FAIR -> Tone.WARNING
        CreditRatingTier.POOR -> Tone.DANGER
    }
    val climateName = when (character.economicState.climate) {
        EconomicClimate.BOOM -> stringResource(R.string.climate_boom)
        EconomicClimate.STEADY -> stringResource(R.string.climate_steady)
        EconomicClimate.INFLATION_SURGE -> stringResource(R.string.climate_inflation)
        EconomicClimate.RECESSION -> stringResource(R.string.climate_recession)
    }
    val climateTone = when (character.economicState.climate) {
        EconomicClimate.BOOM -> Tone.POSITIVE
        EconomicClimate.STEADY -> Tone.INFO
        EconomicClimate.INFLATION_SURGE -> Tone.WARNING
        EconomicClimate.RECESSION -> Tone.DANGER
    }
    val tierStr = when (creditTier) {
        CreditRatingTier.EXCELLENT -> stringResource(R.string.credit_tier_excellent)
        CreditRatingTier.GOOD -> stringResource(R.string.credit_tier_good)
        CreditRatingTier.FAIR -> stringResource(R.string.credit_tier_fair)
        CreditRatingTier.POOR -> stringResource(R.string.credit_tier_poor)
    }

    val isLargeScale = LocalDensity.current.fontScale >= 1.45f

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.finance_net_worth).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary,
                        letterSpacing = 0.8.sp
                    )
                    RollingMoneyText(
                        amount = netWorth,
                        countryCode = character.countryCode,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary
                    )
                }
                StatusPill(label = climateName, tone = climateTone)
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.surface)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.finance_liquid_cash),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                    RollingMoneyText(
                        amount = character.stats.money,
                        countryCode = character.countryCode,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                }
                Column(horizontalAlignment = if (isLargeScale) Alignment.Start else Alignment.End) {
                    Text(
                        text = stringResource(R.string.finance_net_cash_flow),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                    val isPositive = cashFlow.netCashFlow >= 0
                    val flowColor = if (isPositive) tokens.positive.accent else tokens.danger.accent
                    val formattedFlow = if (isPositive) {
                        stringResource(R.string.finance_cash_flow_positive, formatMoney(cashFlow.netCashFlow, character.countryCode))
                    } else {
                        stringResource(R.string.finance_cash_flow_negative, formatMoney(-cashFlow.netCashFlow, character.countryCode))
                    }
                    Text(
                        text = formattedFlow,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = flowColor
                    )
                }
            }

            if (character.age >= 16) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.credit_score_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "${character.finance.creditScore}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.resolve(creditTone).accent
                        )
                    }
                    StatusPill(label = tierStr, tone = creditTone)
                }
            }

            if (character.finance.juniorTrustBalance > 0 || (character.age < 18 && character.stats.money > 0)) {
                val trustTitle = stringResource(R.string.junior_trust_title)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.warm.container)
                        .border(1.dp, tokens.warm.border, RoundedCornerShape(10.dp))
                        .clickable(enabled = character.age < 18, onClick = onOpenJuniorTrust)
                        .semantics {
                            role = Role.Button
                            contentDescription = trustTitle
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.forAssetCategory(AssetCategoryIcon.BANKING_SAVINGS),
                            contentDescription = null,
                            tint = tokens.warm.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = trustTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                    }
                    Text(
                        text = formatMoney(character.finance.juniorTrustBalance, character.countryCode),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.warm.accent
                    )
                }
            }

            if (isLargeScale) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinanceQuickActionButtons(
                        character = character,
                        onOpenStore = onOpenStore,
                        onOpenCountryFinance = onOpenCountryFinance,
                        onOpenRemittance = onOpenRemittance,
                        onOpenLedger = onOpenLedger,
                        onOpenBanking = onOpenBanking,
                        onOpenDebt = onOpenDebt,
                        onOpenInvestments = onOpenInvestments
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinanceQuickActionButtons(
                        character = character,
                        onOpenStore = onOpenStore,
                        onOpenCountryFinance = onOpenCountryFinance,
                        onOpenRemittance = onOpenRemittance,
                        onOpenLedger = onOpenLedger,
                        onOpenBanking = onOpenBanking,
                        onOpenDebt = onOpenDebt,
                        onOpenInvestments = onOpenInvestments
                    )
                }
            }
        }
    }
}

@Composable
private fun FinanceQuickActionButtons(
    character: Character,
    onOpenStore: () -> Unit,
    onOpenCountryFinance: () -> Unit,
    onOpenRemittance: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenBanking: () -> Unit,
    onOpenDebt: () -> Unit,
    onOpenInvestments: () -> Unit
) {
    FinanceQuickActionButton(
        label = stringResource(R.string.finance_action_store),
        icon = AppIcons.forAssetCategory(AssetCategoryIcon.VAULT_STORE),
        tone = Tone.WARM,
        onClick = onOpenStore
    )
    if (character.age >= 16) {
        FinanceQuickActionButton(
            label = CountryCatalog.financeProfileFor(character.countryCode).primaryInstrument.localName,
            icon = AppIcons.forAssetCategory(AssetCategoryIcon.BANKING_SAVINGS),
            tone = Tone.INFO,
            onClick = onOpenCountryFinance
        )
        if (character.isLivingAbroad() || character.countryCode != character.birthCountryCode) {
            FinanceQuickActionButton(
                label = stringResource(R.string.finance_action_remittance),
                icon = AppIcons.forAssetCategory(AssetCategoryIcon.REMITTANCE),
                tone = Tone.BRAND,
                onClick = onOpenRemittance
            )
        }
        FinanceQuickActionButton(
            label = stringResource(R.string.finance_action_ledger),
            icon = AppIcons.forAssetCategory(AssetCategoryIcon.MARKETS),
            tone = Tone.POSITIVE,
            onClick = onOpenLedger
        )
        FinanceQuickActionButton(
            label = stringResource(R.string.finance_action_banking),
            icon = AppIcons.forAssetCategory(AssetCategoryIcon.BANKING_SAVINGS),
            tone = Tone.INFO,
            onClick = onOpenBanking
        )
        if (character.age >= 18) {
            FinanceQuickActionButton(
                label = stringResource(R.string.finance_action_debt),
                icon = AppIcons.forAssetCategory(AssetCategoryIcon.CREDIT_DEBT),
                tone = Tone.DANGER,
                onClick = onOpenDebt
            )
        }
        FinanceQuickActionButton(
            label = stringResource(R.string.finance_action_invest),
            icon = AppIcons.MarketsChart,
            tone = Tone.WARM,
            onClick = onOpenInvestments
        )
    }
}

@Composable
private fun FinanceQuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tone: Tone,
    onClick: () -> Unit
) {
    TagChip(
        label = label,
        tone = tone,
        leadingIcon = icon,
        onClick = onClick
    )
}
