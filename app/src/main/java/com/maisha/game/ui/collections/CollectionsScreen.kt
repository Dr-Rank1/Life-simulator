package com.maisha.game.ui.collections

import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.achievements.rarityLabelRes
import com.maisha.game.ui.achievements.rarityToneFor
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.celebration.CompletionRingBadge
import com.maisha.game.ui.celebration.MedalBadgeArt
import com.maisha.game.ui.celebration.albumPageCurl
import com.maisha.game.ui.celebration.medalTierFor
import com.maisha.game.ui.celebration.medalTierLabelRes
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.icons.rounded.Public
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
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val reducedMotion = LocalReducedMotion.current
    val categories = uiState.categories
    val pagerState = rememberPagerState(pageCount = { categories.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = tokens.canvas,
        topBar = {
            com.maisha.game.ui.kit.ContextHeaderBanner(
                context = com.maisha.game.ui.theme.MaishaContext.LEGACY,
                title = stringResource(R.string.screen_collections_title),
                subtitle = stringResource(
                    R.string.collections_overall_fmt,
                    uiState.totalUnlocked,
                    uiState.totalPossible,
                    uiState.overallPercent
                ),
                leadingIcon = com.maisha.game.ui.theme.AppIcons.HeirloomGem,
                expandedHeight = 96.dp,
                collapsedHeight = 56.dp,
                onBack = onBack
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
                AppLoadingIndicator(includeSkeletonList = true)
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
                            fontFamily = LocalMaishaFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.album_tap_to_flip),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CompletionRingBadge(
                        percent = uiState.overallPercent,
                        unlockedCount = uiState.totalUnlocked,
                        totalCount = uiState.totalPossible,
                        tone = Tone.WARM,
                        size = 76.dp
                    )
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
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val summary = categories[page]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .albumPageCurl(
                                pageOffset = pageOffset,
                                lowTier = lowTier,
                                reducedMotion = reducedMotion
                            )
                    ) {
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
    val context = LocalContext.current
    val view = LocalView.current
    val feedbackManager = LocalFeedbackManager.current
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val entry = status.entry
    val unlocked = status.unlocked
    val tone = if (unlocked) rarityToneFor(entry.rarity) else Tone.MUTED
    val medalTier = medalTierFor(entry.rarity)

    var flipped by remember(entry.id, entry.category) { mutableStateOf(false) }
    val rotY by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = if (skipMotion) snap() else tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "collectionStickerFlip"
    )
    val showBack = rotY > 90f
    val dashedSlotColor = tokens.hairline

    LedgeCard(
        variant = if (unlocked) LedgeCardVariant.TINTED else LedgeCardVariant.SUNKEN,
        tone = tone,
        hasLedge = unlocked,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collection_sticker_card_${entry.id}")
            .graphicsLayer {
                rotationY = rotY
                cameraDistance = 12f * density
            }
            .then(
                if (!unlocked) {
                    Modifier.drawBehind {
                        val strokePx = 1.2.dp.toPx()
                        val cornerPx = 14.dp.toPx()
                        drawRoundRect(
                            color = dashedSlotColor,
                            style = Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            ),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clickable {
                flipped = !flipped
                feedbackManager.trigger(GameFeedbackEvent.CARD_FLIP, context, view)
            }
            .alpha(if (unlocked) 1f else 0.86f)
    ) {
        if (!showBack) {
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
                            useCachedBitmap = true,
                            modifier = Modifier.alpha(if (unlocked) 1f else 0.45f)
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
                        if (entry.countryCode != null) {
                            CountryFlag(
                                countryCode = entry.countryCode,
                                size = 28.dp,
                                modifier = Modifier.alpha(if (unlocked) 1f else 0.35f)
                            )
                        } else {
                            MedalBadgeArt(
                                tier = medalTier,
                                unlocked = unlocked,
                                categoryIcon = collectionCategoryIcon(entry.category),
                                size = 38.dp
                            )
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
        } else {
            val loreHint = if (entry.category == CollectionCategory.PORTRAIT_FRAMES) {
                val frameSpec = CollectionsCatalog.frameSpecOrDefault(entry.id)
                resolveStringKeyOrFallback(frameSpec.unlockHintKey, "")
            } else {
                ""
            }.ifBlank {
                stringResource(
                    if (unlocked) R.string.album_sticker_unlocked_hint else R.string.album_sticker_locked_hint
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        label = stringResource(medalTierLabelRes(medalTier)),
                        tone = rarityToneFor(entry.rarity)
                    )
                    StatusPill(
                        label = stringResource(collectionCategoryLabelRes(entry.category)),
                        tone = Tone.NEUTRAL
                    )
                }
                Text(
                    text = resolveEntryLabel(entry),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = loreHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.album_tap_to_front),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.brand.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun collectionCategoryIcon(category: CollectionCategory) = when (category) {
    CollectionCategory.RIBBONS -> AppIcons.Achievements
    CollectionCategory.TITLES -> AppIcons.Sunrise
    CollectionCategory.PORTRAIT_FRAMES -> AppIcons.NavLife
    CollectionCategory.HEIRLOOMS -> AppIcons.HeirloomGem
    CollectionCategory.COUNTRIES -> Icons.Rounded.Public
    CollectionCategory.CAREERS -> AppIcons.BusinessBuilding
    CollectionCategory.ENDINGS -> AppIcons.Tombstone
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
