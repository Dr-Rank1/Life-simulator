// app/src/main/java/com/maisha/game/ui/components/LeftNavRail.kt
package com.maisha.game.ui.components

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.maisha.game.ui.theme.icons.rounded.AccountBalanceWallet
import com.maisha.game.ui.theme.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.Work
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import com.maisha.game.ui.theme.AccentPink
import com.maisha.game.ui.theme.AmberWarning
import com.maisha.game.ui.theme.DeepSlate
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.HairlineBorder
import com.maisha.game.ui.theme.InkSecondary
import com.maisha.game.ui.theme.InkTertiary
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.TealPrimary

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
 * High-contrast left-side vertical navigation rail.
 * Anchors the primary game tabs along a 58dp docked vertical spine.
 */
@Composable
fun LeftNavRail(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    disabledTabs: ImmutableSet<MainTab> = persistentSetOf(),
    onAgeUp: (() -> Unit)? = null,
    ageUpEnabled: Boolean = true,
    isAgingUp: Boolean = false,
    currentAge: Int = 0,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(min = 64.dp, max = 80.dp)
            .fillMaxHeight()
            .background(DeepSlate)
            .drawBehind {
                // Subtle 1dp right border anchoring the HUD rail
                drawLine(
                    color = HairlineBorder,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        railTabs.forEach { item ->
            val selected = selectedTab == item.tab
            val disabled = item.tab in disabledTabs
            val label = stringResource(item.labelRes)
            val tabAccent = when (item.tab) {
                MainTab.LIFE -> EmeraldCash
                MainTab.FAMILY -> AccentPink
                MainTab.CAREER -> RoyalIndigo
                MainTab.ASSETS -> AmberWarning
                MainTab.ACTIONS -> TealPrimary
            }

            val onTabClick = remember(item.tab, onTabSelected) { { onTabSelected(item.tab) } }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(vertical = 2.dp)
                    .semantics { role = Role.Tab }
                    .clickable(enabled = !disabled, onClick = onTabClick),
                contentAlignment = Alignment.Center
            ) {
                // Active indicator pill on the far-left edge
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(4.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                            .background(tabAccent)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    // Soft highlight box behind icon when active
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) tabAccent.copy(alpha = 0.16f)
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = label,
                            tint = when {
                                disabled -> InkTertiary
                                selected -> tabAccent
                                else -> tabAccent.copy(alpha = 0.72f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                        color = when {
                            disabled -> InkTertiary
                            selected -> tabAccent
                            else -> InkSecondary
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            )
        }
    }
}
