// app/src/main/java/com/maisha/game/ui/components/BottomNav.kt
package com.maisha.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import com.maisha.game.feedback.GameFeedbackEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.traversalIndex
import com.maisha.game.ui.kit.kitSwitchFocusTarget
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.AccountBalanceWallet
import com.maisha.game.ui.theme.icons.rounded.Explore
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.Work
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

enum class MainTab {
    LIFE,
    CAREER,
    ASSETS,
    FAMILY,
    ACTIONS
}

/**
 * Resolves semantic [Tone] tinting for each primary destination tab.
 */
internal fun MainTab.semanticTone(): Tone = when (this) {
    MainTab.LIFE -> Tone.POSITIVE
    MainTab.CAREER -> Tone.INFO
    MainTab.ASSETS -> Tone.WARNING
    MainTab.FAMILY -> Tone.DANGER
    MainTab.ACTIONS -> Tone.BRAND
}

/**
 * High-craft 4-tab docked action bar (`Career`, `Assets`, raised center `Age X`, `People`, `Actions`).
 * Uses warm-sunrise `MaishaKitTheme.tokens` for light/dark parity, supports actionable dot/count
 * badges derived from character state, and lets tapping an active tab return to [MainTab.LIFE].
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
    tabBadges: ImmutableMap<MainTab, Int> = persistentMapOf(),
    showTopBorder: Boolean = true,
    containerColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val resolvedContainer = containerColor ?: tokens.surface

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = resolvedContainer,
            tonalElevation = if (resolvedContainer == Color.Transparent) 0.dp else 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showTopBorder) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                }
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .navigationBarsPadding()
                )
            }
        }

        val baseDensity = LocalDensity.current
        val dockDensity = remember(baseDensity) {
            Density(
                density = baseDensity.density,
                fontScale = baseDensity.fontScale.coerceAtMost(1.28f)
            )
        }
        CompositionLocalProvider(LocalDensity provides dockDensity) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .semantics { isTraversalGroup = true },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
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
                badgeCount = tabBadges[MainTab.CAREER] ?: 0,
                onSelect = onSelectCareer,
                modifier = Modifier.weight(1f)
            )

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
                badgeCount = tabBadges[MainTab.ASSETS] ?: 0,
                onSelect = onSelectAssets,
                modifier = Modifier.weight(1f)
            )

            CenterAgeUpTrigger(
                onClick = onAgeUp,
                enabled = ageUpEnabled,
                isLoading = isAgingUp,
                currentAge = currentAge,
                modifier = Modifier
                    .weight(1.32f)
                    .padding(horizontal = 2.dp)
                    .offset(y = (-2).dp)
            )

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
                badgeCount = tabBadges[MainTab.FAMILY] ?: 0,
                onSelect = onSelectFamily,
                modifier = Modifier.weight(1f)
            )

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
                badgeCount = tabBadges[MainTab.ACTIONS] ?: 0,
                onSelect = onSelectActions,
                modifier = Modifier.weight(1f)
            )
        }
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
    badgeCount: Int,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tab.semanticTone())
    val showBadge = !disabled && badgeCount > 0
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val context = LocalContext.current
    val view = LocalView.current

    val pillBg = when {
        disabled -> tokens.surfaceSunken.copy(alpha = 0.65f)
        selected -> toneColors.container
        else -> lerp(tokens.surfaceElevated, toneColors.container, 0.28f)
    }
    val pillBorder = when {
        disabled -> tokens.hairline.copy(alpha = 0.45f)
        selected -> toneColors.accent.copy(alpha = 0.85f)
        else -> tokens.hairline
    }
    val iconTintColor = when {
        disabled -> tokens.inkTertiary.copy(alpha = 0.55f)
        selected -> toneColors.accent
        else -> toneColors.accent.copy(alpha = 0.85f)
    }
    val labelTintColor = when {
        disabled -> tokens.inkTertiary.copy(alpha = 0.55f)
        selected -> toneColors.onContainer
        else -> tokens.inkSecondary
    }
    val actionableDesc = if (showBadge) {
        stringResource(R.string.life_dock_tab_actionable_cd_fmt, label, badgeCount)
    } else {
        label
    }

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(pillBg)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = pillBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = actionableDesc
                if (disabled) disabled()
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !disabled,
                onClick = {
                    feedbackManager?.trigger(GameFeedbackEvent.TAB_SWITCH, context, view)
                    onSelect()
                }
            )
            .padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(20.dp)
            )
            if (showBadge) {
                DockActionBadge(
                    count = badgeCount,
                    containerColor = toneColors.accent,
                    contentColor = toneColors.onAccent,
                    modifier = Modifier.offset(x = 2.dp, y = (-3).dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 11.sp),
            fontSize = 10.sp,
            color = labelTintColor,
            textAlign = TextAlign.Center
        )

        if (selected) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(toneColors.accent)
            )
        }
    }
}

@Composable
internal fun DockActionBadge(
    count: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val text = if (count > 9) "9+" else count.toString()
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = if (text.length > 1) 4.dp else 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                lineHeight = 9.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Black,
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Tactile 3D raised center Age button displaying the upcoming age (e.g. `Age 17`),
 * reusing the emerald ledge & spring squash physics with reduced-motion and accessibility parity.
 */
@Composable
fun CenterAgeUpTrigger(
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
    currentAge: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val positiveColors = tokens.positive
    val reducedMotion = LocalReducedMotion.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current

    var pressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val canPress = enabled && !isLoading
    val nextAge = currentAge + 1
    val nextAgeLabel = stringResource(R.string.life_dock_age_next_fmt, nextAge)
    val resolvingLabel = stringResource(R.string.life_dock_age_resolving)
    val ageCd = stringResource(R.string.life_dock_age_cd_fmt, nextAge)

    val scale by animateFloatAsState(
        targetValue = if (pressed && canPress) 0.94f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "centerAgeScale"
    )

    val buttonBrush = when {
        !canPress -> Brush.verticalGradient(listOf(tokens.muted.container, tokens.surfaceSunken))
        pressed -> Brush.verticalGradient(listOf(positiveColors.pressed, positiveColors.ledge))
        else -> Brush.verticalGradient(listOf(positiveColors.accent, positiveColors.pressed))
    }
    val lipColor = if (canPress) positiveColors.ledge else tokens.muted.ledge
    val contentColor = if (canPress) positiveColors.onAccent else tokens.inkTertiary

    Box(
        modifier = modifier
            .widthIn(min = 72.dp, max = 108.dp)
            .heightIn(min = 60.dp)
            .scale(scale)
            .shadow(
                elevation = if (canPress && !pressed) 8.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = positiveColors.accent.copy(alpha = 0.48f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(lipColor)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = ageCd
                if (!canPress) {
                    disabled()
                    if (isLoading) stateDescription = resolvingLabel
                } else {
                    onClick(label = ageCd) {
                        onClick()
                        true
                    }
                }
            }
            .kitSwitchFocusTarget(
                enabled = canPress,
                onFocusedChanged = { isFocused = it },
                onActivate = onClick
            )
            .pointerInput(canPress, onClick) {
                if (!canPress) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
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
                .heightIn(min = 55.dp)
                .padding(top = if (pressed && canPress) 3.dp else 0.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(buttonBrush)
                .border(
                    width = if (isFocused && canPress) 2.5.dp else 1.dp,
                    color = when {
                        isFocused && canPress -> tokens.inkPrimary
                        canPress -> Color.White.copy(alpha = 0.30f)
                        else -> tokens.hairline
                    },
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = contentColor,
                    strokeWidth = 2.25.dp
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Sunrise,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = nextAgeLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Black,
                        color = contentColor,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Backward-compatible bottom nav fallback delegating to [ActionDockWithCenterAge].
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
