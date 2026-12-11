// app/src/main/java/com/maisha/game/ui/components/BottomNav.kt
package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.maisha.game.ui.theme.icons.rounded.AccountBalanceWallet
import com.maisha.game.ui.theme.icons.rounded.Explore
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.AccentPink
import com.maisha.game.ui.theme.AmberWarning
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.EmeraldCashBright
import com.maisha.game.ui.theme.EmeraldCashLip
import com.maisha.game.ui.theme.EmeraldCashPressed
import com.maisha.game.ui.theme.HairlineBorder
import com.maisha.game.ui.theme.OffWhitePrimary
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.SlateNavyCard
import com.maisha.game.ui.theme.SlateNavyElevated
import com.maisha.game.ui.theme.SlateNavyMuted
import com.maisha.game.ui.theme.SteelTertiary
import com.maisha.game.ui.theme.TealPrimary

enum class MainTab {
    LIFE,
    CAREER,
    ASSETS,
    FAMILY,
    ACTIONS
}

/**
 * Modern high-craft 4-tab docked action bar with a prominent center emerald + Age button.
 * Flanking tabs: Career, Assets, People (Family), Actions.
 */
@Composable
fun ActionDockWithCenterAge(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onAgeUp: () -> Unit,
    ageUpEnabled: Boolean,
    isAgingUp: Boolean,
    currentAge: Int,
    disabledTabs: ImmutableSet<MainTab> = persistentSetOf(),
    showTopBorder: Boolean = true,
    containerColor: Color = SlateNavyCard,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        border = if (showTopBorder) BorderStroke(1.dp, HairlineBorder) else null,
        tonalElevation = if (containerColor == Color.Transparent) 0.dp else 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tab 1: Career (CAREER)
            val onSelectCareer = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.CAREER) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.CAREER)
                }
            }
            DockActionTab(
                tab = MainTab.CAREER,
                label = stringResource(R.string.nav_career),
                icon = Icons.Rounded.Work,
                selected = selectedTab == MainTab.CAREER,
                disabled = MainTab.CAREER in disabledTabs,
                onSelect = onSelectCareer,
                modifier = Modifier.weight(1f)
            )

            // Tab 2: Assets (ASSETS)
            val onSelectAssets = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.ASSETS) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.ASSETS)
                }
            }
            DockActionTab(
                tab = MainTab.ASSETS,
                label = stringResource(R.string.nav_assets),
                icon = Icons.Rounded.AccountBalanceWallet,
                selected = selectedTab == MainTab.ASSETS,
                disabled = MainTab.ASSETS in disabledTabs,
                onSelect = onSelectAssets,
                modifier = Modifier.weight(1f)
            )

            // Center tactile emerald + Age trigger
            CenterAgeUpTrigger(
                onClick = onAgeUp,
                enabled = ageUpEnabled,
                isLoading = isAgingUp,
                currentAge = currentAge,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            // Tab 3: People (FAMILY)
            val onSelectFamily = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.FAMILY) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.FAMILY)
                }
            }
            DockActionTab(
                tab = MainTab.FAMILY,
                label = stringResource(R.string.nav_people),
                icon = Icons.Rounded.Groups,
                selected = selectedTab == MainTab.FAMILY,
                disabled = MainTab.FAMILY in disabledTabs,
                onSelect = onSelectFamily,
                modifier = Modifier.weight(1f)
            )

            // Tab 4: Actions (ACTIONS)
            val onSelectActions = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.ACTIONS) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.ACTIONS)
                }
            }
            DockActionTab(
                tab = MainTab.ACTIONS,
                label = stringResource(R.string.nav_actions),
                icon = Icons.Rounded.Explore,
                selected = selectedTab == MainTab.ACTIONS,
                disabled = MainTab.ACTIONS in disabledTabs,
                onSelect = onSelectActions,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockActionTab(
    tab: MainTab,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    disabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabAccent = when (tab) {
        MainTab.CAREER -> RoyalIndigo
        MainTab.ASSETS -> AmberWarning
        MainTab.FAMILY -> AccentPink
        MainTab.ACTIONS -> TealPrimary
        MainTab.LIFE -> EmeraldCash
    }
    val pillBg = when {
        disabled -> SlateNavyMuted.copy(alpha = 0.45f)
        selected -> tabAccent.copy(alpha = 0.16f)
        else -> lerp(SlateNavyCard, tabAccent, 0.065f)
    }
    val pillBorder = when {
        disabled -> HairlineBorder.copy(alpha = 0.4f)
        selected -> tabAccent.copy(alpha = 0.75f)
        else -> tabAccent.copy(alpha = 0.22f)
    }
    val iconTintColor = when {
        disabled -> SteelTertiary
        selected -> tabAccent
        else -> tabAccent.copy(alpha = 0.85f)
    }
    val labelTintColor = when {
        disabled -> SteelTertiary
        selected -> tabAccent
        else -> OffWhitePrimary.copy(alpha = 0.78f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(pillBg)
            .border(
                width = if (selected) 1.25.dp else 1.dp,
                color = pillBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !disabled,
                onClick = onSelect
            )
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTintColor,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            color = labelTintColor,
            textAlign = TextAlign.Center
        )

        if (selected) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tabAccent)
            )
        }
    }
}

/**
 * Tactile 3D physical center + Age button with emerald gradient, press scale physics, and haptic feedback.
 */
@Composable
fun CenterAgeUpTrigger(
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
    currentAge: Int,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val canPress = enabled && !isLoading
    val feedbackManager = LocalFeedbackManager.current
    val view = LocalView.current

    val scale by animateFloatAsState(
        targetValue = if (pressed && canPress) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "centerAgeScale"
    )

    val buttonBrush = when {
        !canPress -> Brush.verticalGradient(listOf(SlateNavyElevated, SlateNavyMuted))
        pressed -> Brush.verticalGradient(listOf(EmeraldCashPressed, EmeraldCashLip))
        else -> Brush.verticalGradient(listOf(EmeraldCashBright, EmeraldCash, EmeraldCashPressed))
    }
    val lipColor = if (canPress) EmeraldCashLip else SlateNavyMuted
    val contentColor = if (canPress) Color.White else SteelTertiary

    Box(
        modifier = modifier
            .widthIn(min = 58.dp, max = 92.dp)
            .height(54.dp)
            .scale(scale)
            .shadow(
                elevation = if (canPress && !pressed) 6.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = EmeraldCash.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(lipColor)
            .semantics { role = Role.Button }
            .pointerInput(canPress, onClick) {
                if (!canPress) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    feedbackManager.triggerHaptic(view, HapticType.SUCCESS)
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            onClick()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(top = if (pressed && canPress) 3.dp else 0.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(buttonBrush)
                .border(
                    width = 1.dp,
                    color = if (canPress) Color.White.copy(alpha = 0.30f) else HairlineBorder,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.btn_age_center),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = contentColor,
                        fontSize = 13.5.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "Yr ${currentAge + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = if (canPress) Color.White.copy(alpha = 0.90f) else SteelTertiary,
                        fontSize = 9.5.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Backward-compatible bottom nav fallback delegating to ActionDockWithCenterAge.
 */
@Composable
fun MaishaBottomNav(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    disabledTabs: ImmutableSet<MainTab> = persistentSetOf(),
    modifier: Modifier = Modifier
) {
    ActionDockWithCenterAge(
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        onAgeUp = {},
        ageUpEnabled = false,
        isAgingUp = false,
        currentAge = 0,
        disabledTabs = disabledTabs,
        modifier = modifier
    )
}


