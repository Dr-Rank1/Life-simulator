package com.maisha.game.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.CareerCategoryIcon
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.Psychology
import com.maisha.game.ui.theme.icons.rounded.WbSunny
import kotlinx.collections.immutable.persistentListOf

/**
 * Debug-only showcase displaying every component in `com.maisha.game.ui.kit`
 * with live theme (light/dark), reduced-motion, loading, and sheet toggles.
 * Only reachable when `BuildConfig.DEBUG` is true.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitGalleryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var darkTheme by remember { mutableStateOf(false) }
    var reducedMotion by remember { mutableStateOf(false) }
    var loadingButtons by remember { mutableStateOf(false) }
    var showSampleSheet by remember { mutableStateOf(false) }
    var statSample by remember { mutableIntStateOf(78) }
    var lastDelta by remember { mutableIntStateOf(4) }
    val backCd = stringResource(R.string.content_desc_back)

    MaishaTheme(darkTheme = darkTheme, reducedMotion = reducedMotion) {
        val tokens = MaishaKitTheme.tokens
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = tokens.canvas,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.kit_gallery_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = backCd }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = backCd
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = tokens.surfaceElevated,
                        titleContentColor = tokens.inkPrimary,
                        navigationIconContentColor = tokens.inkPrimary
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = Tone.WARM,
                    hasLedge = true
                ) {
                    val darkLabel = stringResource(R.string.kit_gallery_dark_theme)
                    val motionLabel = stringResource(R.string.kit_gallery_reduced_motion)
                    val loadingLabel = stringResource(R.string.kit_gallery_loading_buttons)

                    GalleryToggleRow(
                        label = darkLabel,
                        checked = darkTheme,
                        onCheckedChange = { darkTheme = it }
                    )
                    GalleryToggleRow(
                        label = motionLabel,
                        checked = reducedMotion,
                        onCheckedChange = { reducedMotion = it }
                    )
                    GalleryToggleRow(
                        label = loadingLabel,
                        checked = loadingButtons,
                        onCheckedChange = { loadingButtons = it }
                    )
                }

                KitGalleryShowcaseSections(
                    statValue = statSample,
                    statDelta = lastDelta,
                    loadingButtons = loadingButtons,
                    onAdjustStat = { delta ->
                        lastDelta = delta
                        statSample = (statSample + delta).coerceIn(0, 100)
                    },
                    onOpenSheetPreview = { showSampleSheet = true }
                )
            }
        }

        if (showSampleSheet) {
            SheetScaffold(
                title = stringResource(R.string.kit_gallery_sheet_title),
                subtitle = stringResource(R.string.kit_gallery_sheet_subtitle),
                leadingIcon = AppIcons.Sunrise,
                tone = Tone.BRAND,
                onDismiss = { showSampleSheet = false },
                bottomBar = {
                    LedgeButton(
                        text = stringResource(R.string.kit_gallery_sheet_confirm),
                        onClick = { showSampleSheet = false },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.MEDIUM,
                        fillMaxWidth = true
                    )
                }
            ) {
                Text(
                    text = stringResource(R.string.kit_gallery_sheet_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkPrimary
                )
                ListRow(
                    title = "Morning Shift",
                    subtitle = "Earn income without commuting delay",
                    icon = AppIcons.Career,
                    tone = Tone.POSITIVE,
                    trailingContent = { RiskChip(ActivityRiskLevel.LOW) },
                    onClick = {}
                )
            }
        }
    }
}

@Composable
private fun GalleryToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Reusable core kit showcase sections used by [KitGalleryScreen], Compose Previews,
 * and light/dark screenshot tests.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KitGalleryShowcaseSections(
    statValue: Int = 78,
    statDelta: Int = 4,
    loadingButtons: Boolean = false,
    skeletonAnimated: Boolean = false,
    onAdjustStat: (Int) -> Unit = {},
    onOpenSheetPreview: () -> Unit = {}
) {
    val tokens = MaishaKitTheme.tokens

    SectionHeader(
        title = "LedgeCard Variants",
        subtitle = "Flat, raised, tinted, and sunken surface hierarchy",
        icon = AppIcons.Sunrise,
        tone = Tone.BRAND
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LedgeCard(variant = LedgeCardVariant.FLAT, hasLedge = false) {
            Text("Flat card (no ledge)", fontWeight = FontWeight.Bold)
            Text("Clean surface outline for low-emphasis blocks.", style = MaterialTheme.typography.bodySmall)
        }
        LedgeCard(variant = LedgeCardVariant.RAISED, tone = Tone.NEUTRAL, onClick = {}) {
            Text("Raised clickable card (ledge)", fontWeight = FontWeight.Bold)
            Text("Press for AgeUp spring squash & haptic response.", style = MaterialTheme.typography.bodySmall)
        }
        LedgeCard(variant = LedgeCardVariant.TINTED, tone = Tone.POSITIVE, onClick = {}) {
            Text("Tinted positive card (ledge)", fontWeight = FontWeight.Bold)
            Text("Semantic container accent with tone-matched lip.", style = MaterialTheme.typography.bodySmall)
        }
        LedgeCard(variant = LedgeCardVariant.SUNKEN, hasLedge = false) {
            Text("Sunken card well", fontWeight = FontWeight.Bold)
            Text("Recessed container for grouped status items.", style = MaterialTheme.typography.bodySmall)
        }
    }

    SectionHeader(
        title = "LedgeButton Variants & Sizes",
        subtitle = "3D physical controls (>= 48dp touch targets)",
        icon = AppIcons.NavActions,
        tone = Tone.POSITIVE
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LedgeButton(
            text = stringResource(R.string.kit_gallery_open_sheet_cta),
            onClick = onOpenSheetPreview,
            variant = LedgeButtonVariant.PRIMARY,
            size = LedgeButtonSize.LARGE,
            leadingIcon = AppIcons.Sunrise,
            fillMaxWidth = true,
            loading = loadingButtons
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedgeButton(
                text = "Secondary",
                onClick = {},
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.MEDIUM,
                loading = loadingButtons
            )
            LedgeButton(
                text = "Danger",
                onClick = {},
                variant = LedgeButtonVariant.DANGER,
                size = LedgeButtonSize.SMALL,
                loading = loadingButtons
            )
            LedgeButton(
                text = "Ghost",
                onClick = {},
                variant = LedgeButtonVariant.GHOST,
                size = LedgeButtonSize.SMALL
            )
            LedgeButton(
                text = "Disabled",
                onClick = {},
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.SMALL,
                enabled = false
            )
        }
    }

    SectionHeader(
        title = "StatOrb, StatOrbRow & StatBar",
        subtitle = "Threshold colors + rolling tabular numerals",
        icon = AppIcons.Performance,
        tone = Tone.INFO
    )
    LedgeCard(variant = LedgeCardVariant.RAISED, hasLedge = true) {
        val orbItems = persistentListOf(
            StatOrbData("health", "Health", statValue, Icons.Rounded.Favorite, delta = statDelta),
            StatOrbData("happy", "Happy", 62, Icons.Rounded.WbSunny, delta = -3),
            StatOrbData("smarts", "Smarts", 88, Icons.Rounded.Psychology),
            StatOrbData("stress", "Stress", 32, AppIcons.UnderworldHeat, invertPolarity = true)
        )
        StatOrbRow(items = orbItems)
        Spacer(modifier = Modifier.height(12.dp))
        StatBar(
            label = "Career Mastery",
            value = statValue,
            icon = AppIcons.Career,
            delta = statDelta
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LedgeButton(
                text = "+10 Health",
                onClick = { onAdjustStat(10) },
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.SMALL,
                tone = Tone.POSITIVE
            )
            LedgeButton(
                text = "-15 Health",
                onClick = { onAdjustStat(-15) },
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.SMALL,
                tone = Tone.DANGER
            )
        }
    }

    SectionHeader(
        title = "Semantic Chips",
        subtitle = "Shared anatomy across risk, locks, prices, deltas, and tags",
        icon = Icons.Rounded.Star,
        tone = Tone.WARM
    )
    var selectedFilter by remember { mutableStateOf(true) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RiskChip(ActivityRiskLevel.SAFE)
        RiskChip(ActivityRiskLevel.MODERATE)
        RiskChip(ActivityRiskLevel.UNDERWORLD)
        AgeLockChip(requiredAge = 18, unlocked = false)
        PriceChip(formattedPrice = "$1,250", affordable = true)
        PriceChip(formattedPrice = "$95,000", affordable = false)
        DeltaChip(delta = 8)
        DeltaChip(delta = -12)
        StatusPill(label = "Verified", tone = Tone.INFO, leadingIcon = AppIcons.LicenseBadge)
        TagChip(
            label = "Filter Tag",
            tone = Tone.BRAND,
            selected = selectedFilter,
            onClick = { selectedFilter = !selectedFilter }
        )
    }

    SectionHeader(
        title = "Rows, States & Banners",
        subtitle = "ListRow, EmptyState, LockedState, InlineBanner, Skeleton",
        actionLabel = "Action",
        onActionClick = {}
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ListRow(
            title = "Start a Business",
            subtitle = "Launch a neighborhood venture with family talent",
            icon = AppIcons.BusinessBuilding,
            tone = Tone.BRAND,
            trailingContent = { PriceChip("$5,000", affordable = true) },
            onClick = {}
        )
        EmptyState(
            title = "No Investments Yet",
            body = "Open a savings vault or allocate funds into national bonds.",
            icon = AppIcons.Sunrise,
            tone = Tone.WARM,
            ctaLabel = "Explore Markets",
            onCtaClick = {}
        )
        LockedState(
            title = "Executive Board License",
            unlockRequirement = "Age 21+ and University Degree",
            progress = 0.72f,
            progressLabel = "18 / 21",
            tone = Tone.WARNING
        )
        InlineBanner(
            severity = BannerSeverity.INFO,
            message = "Inflation ticked up this year; household expenses rose modestly."
        )
        InlineBanner(
            severity = BannerSeverity.SUCCESS,
            message = "You completed the annual career milestone cleanly.",
            onDismiss = {}
        )
        InlineBanner(
            severity = BannerSeverity.WARNING,
            message = "Untreated eye strain may worsen without a clinic visit.",
            actionLabel = "Book Clinic",
            onActionClick = {}
        )
        InlineBanner(
            severity = BannerSeverity.ERROR,
            message = "Revolving credit line exceeded grace limit."
        )
        SkeletonCard(animated = skeletonAnimated)
    }

    SectionHeader(
        title = "Audited Category Vectors",
        subtitle = "Actions, Career & Assets geometric icons",
        icon = AppIcons.HeirloomGem,
        tone = Tone.INFO
    )
    LedgeCard(variant = LedgeCardVariant.FLAT, hasLedge = false) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ActionCategoryIcon.entries.forEach { category ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(tokens.brand.container, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.forActionCategory(category),
                        contentDescription = category.name,
                        tint = tokens.brand.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            CareerCategoryIcon.entries.forEach { category ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(tokens.positive.container, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.forCareerCategory(category),
                        contentDescription = category.name,
                        tint = tokens.positive.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            AssetCategoryIcon.entries.forEach { category ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(tokens.warm.container, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.forAssetCategory(category),
                        contentDescription = category.name,
                        tint = tokens.warm.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
}
