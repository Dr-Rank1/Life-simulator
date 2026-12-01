package com.maisha.game.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.ui.theme.AppIcons

/**
 * Crisp geometric vector icon renderer matching the theme accent palette.
 */
@Composable
fun MaishaIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null
) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint
    )
}

@Composable
fun MaishaStatIcon(
    type: StatType,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    contentDescription: String? = null
) {
    Icon(
        imageVector = statVectorFor(type),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = type.color()
    )
}

@Composable
fun MaishaNavIcon(
    tab: MainTab,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null
) {
    Icon(
        imageVector = AppIcons.forMainTab(tab),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint
    )
}

private fun statVectorFor(type: StatType): ImageVector = when (type) {
    StatType.HEALTH -> Icons.Rounded.Favorite
    StatType.HAPPINESS -> Icons.Rounded.WbSunny
    StatType.SMARTS -> Icons.Rounded.Psychology
    StatType.LOOKS -> Icons.Rounded.AutoAwesome
    StatType.MONEY, StatType.NET_WORTH -> Icons.Rounded.AccountBalanceWallet
    StatType.RELATIONSHIP -> Icons.Rounded.Diversity3
    StatType.CONDITION -> Icons.Rounded.LocalHospital
    StatType.PERFORMANCE -> Icons.AutoMirrored.Rounded.TrendingUp
    StatType.FOLLOWERS -> Icons.Rounded.Campaign
    StatType.SKILL -> Icons.Rounded.School
    StatType.KARMA -> Icons.Rounded.Balance
    StatType.ENERGY -> Icons.Rounded.Bolt
    StatType.STRESS -> Icons.Rounded.WarningAmber
}
