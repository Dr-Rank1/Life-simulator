package com.maisha.game.ui.collections

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Expression
import com.maisha.game.domain.CollectionCatalogEntry
import com.maisha.game.domain.CollectionCategory
import com.maisha.game.domain.CollectionEntryStatus
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.CollectionsSnapshot
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.ui.achievements.rarityLabelRes
import com.maisha.game.ui.achievements.rarityToneFor
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.MaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreen(
    uiState: CollectionsUiState,
    onBack: () -> Unit,
    onEquipFrame: (String) -> Unit,
    onDismissStatus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val categories = uiState.categories
    val pagerState = rememberPagerState(pageCount = { categories.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = tokens.canvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_collections_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back)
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
        if (uiState.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppLoadingIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LedgeCard(
                variant = LedgeCardVariant.RAISED,
                tone = Tone.WARM,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvatarImage(
                        config = AvatarConfig.DEFAULT,
                        size = 56.dp,
                        age = 24,
                        expression = Expression.HAPPY,
                        frameId = uiState.equippedFrameId,
                        useCachedBitmap = true
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.collections_overall_fmt,
                                uiState.totalUnlocked,
                                uiState.totalPossible,
                                uiState.overallPercent
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = MaishaFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        LinearProgressIndicator(
                            progress = { (uiState.overallPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = tokens.warm.accent,
                            trackColor = tokens.inkTertiary.copy(alpha = 0.22f)
                        )
                    }
                }
            }

            uiState.statusMessage?.let { msg ->
                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = Tone.POSITIVE,
                    hasLedge = false,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.positive.onContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onDismissStatus,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dismiss_notice), maxLines = 1)
                        }
                    }
                }
            }

            if (categories.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage.coerceIn(0, categories.lastIndex),
                    edgePadding = 12.dp,
                    containerColor = tokens.surfaceElevated,
                    contentColor = tokens.brand.accent
                ) {
                    categories.forEachIndexed { index, summary ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            modifier = Modifier.heightIn(min = 48.dp),
                            text = {
                                Text(
                                    text = "${stringResource(collectionCategoryLabelRes(summary.category))} (${summary.completionPercent}%)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                ) { page ->
                    val summary = categories[page]
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(collectionCategoryLabelRes(summary.category)),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            StatusPill(
                                label = stringResource(
                                    R.string.collections_progress_fmt,
                                    summary.unlockedCount,
                                    summary.totalCount,
                                    summary.completionPercent
                                ),
                                tone = if (summary.completionPercent >= 100) Tone.POSITIVE else Tone.INFO
                            )
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(summary.items, key = { "${it.entry.category.name}_${it.entry.id}" }) { item ->
                                CollectionItemCard(
                                    status = item,
                                    isEquippedFrame = summary.category == CollectionCategory.PORTRAIT_FRAMES &&
                                        uiState.equippedFrameId == item.entry.id,
                                    onEquipFrame = onEquipFrame
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionItemCard(
    status: CollectionEntryStatus,
    isEquippedFrame: Boolean,
    onEquipFrame: (String) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val entry = status.entry
    val unlocked = status.unlocked
    val tone = if (unlocked) rarityToneFor(entry.rarity) else Tone.MUTED

    LedgeCard(
        variant = if (unlocked) LedgeCardVariant.TINTED else LedgeCardVariant.SUNKEN,
        tone = tone,
        hasLedge = unlocked,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.85f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(
                    label = stringResource(rarityLabelRes(entry.rarity)),
                    tone = rarityToneFor(entry.rarity)
                )
                if (isEquippedFrame) {
                    StatusPill(
                        label = stringResource(R.string.collections_equipped_tag),
                        tone = Tone.POSITIVE
                    )
                } else {
                    StatusPill(
                        label = stringResource(
                            if (unlocked) R.string.collections_unlocked_tag else R.string.collections_locked_tag
                        ),
                        tone = if (unlocked) Tone.POSITIVE else Tone.MUTED,
                        leadingIcon = if (unlocked) null else Icons.Filled.Lock
                    )
                }
            }

            if (entry.category == CollectionCategory.PORTRAIT_FRAMES) {
                val frameSpec = CollectionsCatalog.frameSpecOrDefault(entry.id)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarImage(
                        config = AvatarConfig.DEFAULT,
                        size = 40.dp,
                        age = 24,
                        expression = Expression.HAPPY,
                        frameId = entry.id,
                        useCachedBitmap = true
                    )
                    Column {
                        Text(
                            text = resolveEntryLabel(entry),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val hintText = resolveStringKeyOrFallback(frameSpec.unlockHintKey, "")
                        if (hintText.isNotBlank()) {
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (unlocked && !isEquippedFrame) {
                    LedgeButton(
                        text = stringResource(R.string.collections_btn_equip),
                        onClick = { onEquipFrame(entry.id) },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        tone = Tone.WARM,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("equip_frame_${entry.id}")
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entry.countryCode?.let { code ->
                        CountryFlag(countryCode = code, size = 24.dp)
                    }
                    Text(
                        text = resolveEntryLabel(entry),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveEntryLabel(entry: CollectionCatalogEntry): String =
    resolveStringKeyOrFallback(entry.labelKey, entry.fallbackLabel)

@Composable
private fun resolveStringKeyOrFallback(key: String, fallback: String): String {
    if (key.isBlank()) return fallback
    val context = LocalContext.current
    val resId = context.resources.getIdentifier(key, "string", context.packageName)
    return if (resId != 0) stringResource(resId) else fallback
}

@StringRes
private fun collectionCategoryLabelRes(category: CollectionCategory): Int = when (category) {
    CollectionCategory.RIBBONS -> R.string.collections_cat_ribbons
    CollectionCategory.TITLES -> R.string.collections_cat_titles
    CollectionCategory.PORTRAIT_FRAMES -> R.string.collections_cat_frames
    CollectionCategory.HEIRLOOMS -> R.string.collections_cat_heirlooms
    CollectionCategory.COUNTRIES -> R.string.collections_cat_countries
    CollectionCategory.CAREERS -> R.string.collections_cat_careers
    CollectionCategory.ENDINGS -> R.string.collections_cat_endings
}

@Preview(showBackground = true, widthDp = 360, name = "Collections Screen")
@Composable
private fun CollectionsScreenPreview() {
    val summary = CollectionsCatalog.summarize(
        CollectionsSnapshot(
            unlockedRibbonIds = setOf("LOADED", "ribbon_healer", "ribbon_daily_contender"),
            unlockedTitleKeys = setOf("archetype_scholar", "archetype_healer"),
            unlockedFrameIds = setOf(DailyStreakState.DEFAULT_FRAME_ID, "frame_sunrise_brass"),
            equippedFrameId = "frame_sunrise_brass",
            discoveredHeirloomIds = setOf("heirloom_pocket_watch"),
            livedCountryCodes = setOf("KE", "JP", "CA"),
            heldCareerIds = setOf("teacher", "software_developer", "track_SOFTWARE"),
            unlockedDeathCauses = setOf("OLD_AGE")
        )
    )
    MaishaTheme {
        CollectionsScreen(
            uiState = CollectionsUiState(
                isLoading = false,
                totalUnlocked = summary.totalUnlocked,
                totalPossible = summary.totalPossible,
                overallPercent = summary.overallPercent,
                equippedFrameId = summary.equippedFrameId,
                categories = summary.categories
            ),
            onBack = {},
            onEquipFrame = {}
        )
    }
}
