// app/src/main/java/com/maisha/game/ui/components/LeftNavRail.kt
package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaMotion
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.icons.rounded.AccountBalanceWallet
import com.maisha.game.ui.theme.icons.rounded.Explore
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.Work
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

private data class NavRailItem(
    val tab: MainTab,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

private val railTabs = listOf(
    NavRailItem(MainTab.LIFE, R.string.nav_life, Icons.Rounded.Favorite),
    NavRailItem(MainTab.FAMILY, R.string.nav_people, Icons.Rounded.Groups),
    NavRailItem(MainTab.CAREER, R.string.nav_career, Icons.Rounded.Work),
    NavRailItem(MainTab.ASSETS, R.string.nav_assets, Icons.Rounded.AccountBalanceWallet),
    NavRailItem(MainTab.ACTIONS, R.string.nav_actions, Icons.Rounded.Explore)
)

/**
 * High-contrast left-side vertical navigation rail for tablet & landscape screens (`>= 600.dp`).
 * Uses [MaishaKitTheme.tokens] for Light/Dark parity and surfaces actionable tab count badges.
 */
@Composable
fun LeftNavRail(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    disabledTabs: ImmutableSet<MainTab> = persistentSetOf(),
    tabBadges: ImmutableMap<MainTab, Int> = persistentMapOf(),
    onAgeUp: (() -> Unit)? = null,
    ageUpEnabled: Boolean = true,
    isAgingUp: Boolean = false,
    currentAge: Int = 0,
    yearCompletedSegments: Int = 0,
    yearTotalSegments: Int = 0,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val borderColor = tokens.hairline
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Column(
        modifier = modifier
            .widthIn(min = 68.dp, max = 84.dp)
            .fillMaxHeight()
            .background(tokens.surface)
            .drawBehind {
                val strokePx = 1.dp.toPx()
                val edgeX = if (isRtl) strokePx / 2f else size.width - strokePx / 2f
                drawLine(
                    color = borderColor,
                    start = Offset(edgeX, 0f),
                    end = Offset(edgeX, size.height),
                    strokeWidth = strokePx
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .semantics { isTraversalGroup = true },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        railTabs.forEach { item ->
            val selected = selectedTab == item.tab
            val disabled = item.tab in disabledTabs
            val label = stringResource(item.labelRes)
            val toneColors = tokens.resolve(item.tab.semanticTone())
            val badgeCount = if (disabled) 0 else (tabBadges[item.tab] ?: 0)
            val actionableDesc = if (badgeCount > 0) {
                stringResource(R.string.life_dock_tab_actionable_cd_fmt, label, badgeCount)
            } else {
                label
            }

            val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
            val context = LocalContext.current
            val view = LocalView.current
            val onTabClick = remember(item.tab, onTabSelected, feedbackManager, context, view) {
                {
                    feedbackManager?.trigger(GameFeedbackEvent.TAB_SWITCH, context, view)
                    onTabSelected(item.tab)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(vertical = 2.dp)
                    .semantics(mergeDescendants = true) {
                        role = Role.Tab
                        this.selected = selected
                        contentDescription = actionableDesc
                        if (disabled) disabled()
                    }
                    .clickable(enabled = !disabled, onClick = onTabClick),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(4.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                            .background(toneColors.accent)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) toneColors.container
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            MorphingNavTabIcon(
                                tab = item.tab,
                                filledIcon = item.icon,
                                selected = selected && !disabled,
                                iconTint = when {
                                    disabled -> tokens.inkTertiary.copy(alpha = 0.55f)
                                    selected -> toneColors.accent
                                    else -> toneColors.accent.copy(alpha = 0.78f)
                                },
                                duotoneAccent = toneColors.accent,
                                size = 22.dp
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = badgeCount > 0,
                            enter = if (LocalReducedMotion.current) fadeIn(snap()) else {
                                scaleIn(
                                    initialScale = 0.4f,
                                    animationSpec = MaishaMotion.springSpec()
                                ) + fadeIn(tween(MaishaMotion.DURATION_MICRO_MS))
                            },
                            exit = if (LocalReducedMotion.current) fadeOut(snap()) else {
                                scaleOut(targetScale = 0.5f, animationSpec = tween(MaishaMotion.DURATION_MICRO_MS)) +
                                    fadeOut(tween(MaishaMotion.DURATION_MICRO_MS))
                            },
                            modifier = Modifier.offset(x = 4.dp, y = (-2).dp)
                        ) {
                            DockActionBadge(
                                count = badgeCount,
                                containerColor = toneColors.accent,
                                contentColor = toneColors.onAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = label,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                        color = when {
                            disabled -> tokens.inkTertiary.copy(alpha = 0.55f)
                            selected -> toneColors.accent
                            else -> tokens.inkSecondary
                        }
                    )
                }
            }
        }

        if (onAgeUp != null) {
            Spacer(modifier = Modifier.height(8.dp))
            CenterAgeUpTrigger(
                onClick = onAgeUp,
                enabled = ageUpEnabled,
                isLoading = isAgingUp,
                currentAge = currentAge,
                yearCompletedSegments = yearCompletedSegments,
                yearTotalSegments = yearTotalSegments,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            )
        }
    }
}
