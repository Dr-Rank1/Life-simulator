// app/src/main/java/com/maisha/game/ui/achievements/AchievementsScreen.kt
package com.maisha.game.ui.achievements

import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import com.maisha.game.data.model.Achievement
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.RarityTier
import com.maisha.game.domain.AchievementProgressUnit
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.celebration.AlbumProgressStrip
import com.maisha.game.ui.celebration.CompletionRingBadge
import com.maisha.game.ui.celebration.MedalBadgeArt
import com.maisha.game.ui.celebration.albumPageCurl
import com.maisha.game.ui.celebration.medalTierFor
import com.maisha.game.ui.celebration.medalTierLabelRes
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.EmptyStateCard
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.illustrations.EmptyStateIllustration
import com.maisha.game.ui.kit.ContextHeaderBanner
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.AccountBalance
import com.maisha.game.ui.theme.icons.rounded.Diversity3
import com.maisha.game.ui.theme.icons.rounded.Gavel
import com.maisha.game.ui.theme.icons.rounded.HourglassBottom
import com.maisha.game.ui.theme.icons.rounded.Public
import com.maisha.game.ui.theme.icons.rounded.School
import com.maisha.game.ui.theme.icons.rounded.Work
import com.maisha.game.util.achievementDescription
import com.maisha.game.util.formatMoney
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    uiState: AchievementsUiState,
    onBack: () -> Unit,
    formatUnlockDate: (Long?) -> String?,
    modifier: Modifier = Modifier,
    onOpenCollections: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val reducedMotion = LocalReducedMotion.current
    val categories = AchievementCategory.entries
    val pagerState = rememberPagerState(pageCount = { categories.size })
    val scope = rememberCoroutineScope()

    val unlockedCount = uiState.items.count { it.progress.unlocked }
    val totalCount = uiState.items.size
    val overallPercent = if (totalCount > 0) ((unlockedCount * 100f) / totalCount).toInt().coerceIn(0, 100) else 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = tokens.canvas,
        topBar = {
            ContextHeaderBanner(
                context = MaishaContext.LEGACY,
                title = stringResource(R.string.screen_achievements),
                subtitle = if (totalCount > 0) "$unlockedCount / $totalCount" else null,
                leadingIcon = AppIcons.Achievements,
                expandedHeight = 96.dp,
                collapsedHeight = 56.dp,
                onBack = onBack,
                trailingContent = if (onOpenCollections != null) {
                    {
                        val bannerOnText = MaishaContext.LEGACY.palette(tokens.isDark).onBanner
                        TextButton(
                            onClick = onOpenCollections,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("achievements_open_collections_btn")
                        ) {
                            Icon(
                                imageVector = AppIcons.Sunrise,
                                contentDescription = null,
                                tint = MaishaContext.LEGACY.palette(tokens.isDark).secondaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.collections_btn_open),
                                maxLines = 1,
                                color = bannerOnText,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                } else {
                    null
                }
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

        if (uiState.items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyStateCard(
                    illustration = EmptyStateIllustration.ACHIEVEMENTS,
                    title = stringResource(R.string.empty_achievements_title),
                    message = stringResource(R.string.empty_achievements_message)
                )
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
                    CompletionRingBadge(
                        percent = overallPercent,
                        unlockedCount = unlockedCount,
                        totalCount = totalCount,
                        tone = Tone.WARM
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.album_completion_fmt, overallPercent),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "$unlockedCount / $totalCount · ${stringResource(R.string.album_tap_to_flip)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                edgePadding = 12.dp,
                containerColor = tokens.surfaceElevated,
                contentColor = tokens.brand.accent
            ) {
                categories.forEachIndexed { index, category ->
                    val count = uiState.items.count {
                        it.achievement.category == category && it.progress.unlocked
                    }
                    val total = uiState.items.count { it.achievement.category == category }
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = {
                            Text(
                                text = "${stringResource(categoryLabelRes(category))} ($count/$total)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (pagerState.currentPage == index) {
                                    tokens.inkPrimary
                                } else {
                                    tokens.inkSecondary
                                }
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
                val category = categories[page]
                val categoryItems = uiState.items.filter { it.achievement.category == category }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .albumPageCurl(
                            pageOffset = pageOffset,
                            lowTier = lowTier,
                            reducedMotion = reducedMotion
                        )
                ) {
                    if (categoryItems.isEmpty()) {
                        EmptyStateCard(
                            illustration = EmptyStateIllustration.ACHIEVEMENTS,
                            title = stringResource(categoryLabelRes(category)),
                            message = stringResource(R.string.empty_achievements_message),
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(categoryItems, key = { it.achievement.id }) { item ->
                                val unlocked = item.progress.unlocked
                                val isSecret = !unlocked &&
                                    item.achievement.category == AchievementCategory.MISCHIEF
                                AchievementTrophyCard(
                                    item = item,
                                    unlockDate = formatUnlockDate(item.progress.unlockedAt),
                                    title = if (isSecret) {
                                        stringResource(R.string.achievement_secret_title)
                                    } else {
                                        stringResource(item.achievement.titleRes)
                                    },
                                    description = if (isSecret) {
                                        stringResource(R.string.achievement_secret_description)
                                    } else {
                                        achievementDescription(
                                            context,
                                            item.achievement,
                                            uiState.displayCountryCode
                                        )
                                    },
                                    countryCode = uiState.displayCountryCode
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
private fun AchievementTrophyCard(
    item: AchievementListItem,
    unlockDate: String?,
    title: String,
    description: String,
    countryCode: String
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val view = LocalView.current
    val feedbackManager = LocalFeedbackManager.current
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val unlocked = item.progress.unlocked
    val showProgress = !unlocked &&
        item.progressFraction != null &&
        item.progressTarget != null &&
        item.progressCurrent != null

    val rarityTone = rarityToneFor(item.achievement.rarity)
    val warmColors = tokens.resolve(Tone.WARM)
    val medalTier = medalTierFor(item.achievement.rarity)
    val categoryIcon = when (item.achievement.category) {
        AchievementCategory.CAREER -> Icons.Rounded.Work
        AchievementCategory.EDUCATION -> Icons.Rounded.School
        AchievementCategory.FAMILY -> Icons.Rounded.Diversity3
        AchievementCategory.WEALTH -> Icons.Rounded.AccountBalance
        AchievementCategory.LONGEVITY -> Icons.Rounded.HourglassBottom
        AchievementCategory.MISCHIEF -> Icons.Rounded.Gavel
        AchievementCategory.WORLDLY -> Icons.Rounded.Public
    }

    var flipped by remember(item.achievement.id) { mutableStateOf(false) }
    val rotationYAnim by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = if (skipMotion) snap() else tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "achievementStickerFlip"
    )
    val showBack = rotationYAnim > 90f
    val dashedSlotColor = tokens.hairline

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_sticker_card_${item.achievement.id}")
            .graphicsLayer {
                rotationY = rotationYAnim
                cameraDistance = 12f * density
            }
            .clickable {
                flipped = !flipped
                feedbackManager.trigger(GameFeedbackEvent.CARD_FLIP, context, view)
            }
            .alpha(if (unlocked) 1f else 0.92f),
        shape = MaishaRadius.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) warmColors.container else tokens.surfaceSunken
        ),
        border = if (unlocked) {
            BorderStroke(1.2.dp, warmColors.border)
        } else {
            null
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (unlocked) 3.dp else 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!unlocked) {
                        Modifier.drawBehind {
                            val strokePx = 1.2.dp.toPx()
                            val cornerPx = 16.dp.toPx()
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
        ) {
            if (!showBack) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MedalBadgeArt(
                                tier = medalTier,
                                unlocked = unlocked,
                                categoryIcon = categoryIcon,
                                size = 54.dp
                            )
                            if (!unlocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = tokens.inkSecondary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(16.dp)
                                        .background(
                                            tokens.surfaceElevated,
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(1.dp)
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.End) {
                            StatusPill(
                                label = stringResource(rarityLabelRes(item.achievement.rarity)),
                                tone = rarityTone
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (unlocked) warmColors.accent else tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (showProgress) {
                        val fraction = (item.progressFraction ?: 0f).coerceIn(0f, 1f)
                        AlbumProgressStrip(
                            fraction = fraction,
                            accentColor = tokens.brand.accent,
                            trackColor = tokens.inkTertiary.copy(alpha = 0.20f)
                        )
                        Text(
                            text = progressLabel(
                                unit = item.progressUnit,
                                current = item.progressCurrent ?: 0,
                                target = item.progressTarget ?: 1,
                                countryCode = countryCode
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.brand.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (unlocked && unlockDate != null) {
                        Text(
                            text = unlockDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.brand.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationY = 180f }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = stringResource(medalTierLabelRes(medalTier)),
                            tone = rarityTone
                        )
                        StatusPill(
                            label = stringResource(categoryLabelRes(item.achievement.category)),
                            tone = Tone.NEUTRAL
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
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
}

@Composable
private fun progressLabel(
    unit: AchievementProgressUnit,
    current: Int,
    target: Int,
    countryCode: String
): String {
    val safeTarget = target.coerceAtLeast(1)
    val percent = ((current.toFloat() / safeTarget.toFloat()) * 100f).toInt().coerceIn(0, 100)
    return when (unit) {
        AchievementProgressUnit.MONEY -> stringResource(
            R.string.format_achievement_progress_money,
            formatMoney(current, countryCode),
            formatMoney(safeTarget, countryCode),
            percent
        )
        AchievementProgressUnit.COUNT -> stringResource(
            R.string.format_achievement_progress_count,
            current.coerceAtLeast(0),
            safeTarget,
            percent
        )
    }
}

@StringRes
fun rarityLabelRes(rarity: RarityTier): Int = when (rarity) {
    RarityTier.COMMON -> R.string.rarity_common
    RarityTier.UNCOMMON -> R.string.rarity_uncommon
    RarityTier.RARE -> R.string.rarity_rare
    RarityTier.EPIC -> R.string.rarity_epic
    RarityTier.LEGENDARY -> R.string.rarity_legendary
}

fun rarityToneFor(rarity: RarityTier): Tone = when (rarity) {
    RarityTier.COMMON -> Tone.NEUTRAL
    RarityTier.UNCOMMON -> Tone.POSITIVE
    RarityTier.RARE -> Tone.INFO
    RarityTier.EPIC -> Tone.BRAND
    RarityTier.LEGENDARY -> Tone.WARM
}

@StringRes
private fun categoryLabelRes(category: AchievementCategory): Int = when (category) {
    AchievementCategory.CAREER -> R.string.achievement_category_career
    AchievementCategory.EDUCATION -> R.string.achievement_category_education
    AchievementCategory.FAMILY -> R.string.achievement_category_family
    AchievementCategory.WEALTH -> R.string.achievement_category_wealth
    AchievementCategory.LONGEVITY -> R.string.achievement_category_longevity
    AchievementCategory.MISCHIEF -> R.string.achievement_category_mischief
    AchievementCategory.WORLDLY -> R.string.achievement_category_worldly
}

@Preview(showBackground = true, widthDp = 360, name = "Trophy Room WEALTH")
@Composable
private fun AchievementsWealthTabPreview() {
    val wealthItems = listOf(
        AchievementListItem(
            achievement = Achievement(
                id = "six_figures",
                titleRes = R.string.achievement_six_figures_title,
                descriptionRes = R.string.achievement_six_figures_description,
                category = AchievementCategory.WEALTH,
                iconName = "coins",
                rarity = RarityTier.UNCOMMON
            ),
            progress = AchievementProgress("six_figures", unlocked = true, unlockedAt = 1L)
        ),
        AchievementListItem(
            achievement = Achievement(
                id = "first_million",
                titleRes = R.string.achievement_first_million_title,
                descriptionRes = R.string.achievement_first_million_description,
                category = AchievementCategory.WEALTH,
                iconName = "million",
                rarity = RarityTier.RARE
            ),
            progress = AchievementProgress("first_million"),
            progressFraction = 0.5f,
            progressCurrent = 500_000,
            progressTarget = 1_000_000,
            progressUnit = AchievementProgressUnit.MONEY
        ),
        AchievementListItem(
            achievement = Achievement(
                id = "ten_millionaire",
                titleRes = R.string.achievement_ten_millionaire_title,
                descriptionRes = R.string.achievement_ten_millionaire_description,
                category = AchievementCategory.WEALTH,
                iconName = "million",
                rarity = RarityTier.LEGENDARY
            ),
            progress = AchievementProgress("ten_millionaire"),
            progressFraction = 0.1f,
            progressCurrent = 1_000_000,
            progressTarget = 10_000_000,
            progressUnit = AchievementProgressUnit.MONEY
        )
    )
    MaishaTheme {
        AchievementsScreen(
            uiState = AchievementsUiState(
                isLoading = false,
                items = wealthItems,
                displayCountryCode = "US",
                bestNetWorth = 500_000,
                bestAge = 40
            ),
            onBack = {},
            onOpenCollections = {},
            formatUnlockDate = { "Jan 1, 2026" }
        )
    }
}
