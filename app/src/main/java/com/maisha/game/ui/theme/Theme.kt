package com.maisha.game.ui.theme

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.maisha.game.performance.PerformanceTier
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme

val LocalPerformanceTier = staticCompositionLocalOf { PerformanceTier.HIGH }

/** Consistent spacing scale — prefer these over ad-hoc dp in new UI. */
object MaishaSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

object MaishaRadius {
    val card = 16.dp
    val button = 14.dp
    val ageUp = 22.dp
    val sheet = 24.dp
    val avatar = 20.dp
    val cardShape = RoundedCornerShape(card)
    val buttonShape = RoundedCornerShape(button)
    val ageUpShape = RoundedCornerShape(ageUp)
}

object MaishaElevation {
    val none = 0.dp
    val card = 1.dp
    val raised = 2.dp
    val dialog = 8.dp
}

object MaishaBorder {
    val hairline = BorderStroke(1.dp, HairlineBorder)
    val elevated = BorderStroke(1.dp, SlateNavyElevated)
}

@Composable
fun MaishaTheme(
    performanceTier: PerformanceTier = PerformanceTier.HIGH,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = true
                insetsController.isAppearanceLightNavigationBars = true
            }
        }
    }

    val colorScheme = rememberDynamicColorScheme(
        seedColor = RoyalIndigo,
        isDark = false,
        isAmoled = false,
        style = PaletteStyle.TonalSpot,
        modifyColorScheme = { scheme ->
            scheme.copy(
                primary = RoyalIndigo,
                onPrimary = Color.White,
                primaryContainer = CardAzureBg,
                onPrimaryContainer = RoyalIndigoLip,
                secondary = EmeraldCash,
                onSecondary = Color.White,
                secondaryContainer = CardMintBg,
                onSecondaryContainer = EmeraldCashLip,
                tertiary = TealPrimary,
                onTertiary = Color.White,
                tertiaryContainer = CardTealBg,
                onTertiaryContainer = TealLight,
                background = ObsidianBg,
                onBackground = OffWhitePrimary,
                surface = SlateNavyCard,
                onSurface = OffWhitePrimary,
                surfaceVariant = SlateNavyMuted,
                onSurfaceVariant = SteelSecondary,
                error = CrimsonDanger,
                onError = Color.White,
                outline = HairlineBorder,
                outlineVariant = SlateNavyElevated
            )
        }
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaishaTypography
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onBackground,
            LocalPerformanceTier provides performanceTier,
            content = content
        )
    }
}

