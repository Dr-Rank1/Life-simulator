package com.maisha.game.ui.theme

import android.app.Activity
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.util.LocaleManager
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import java.util.Locale

val LocalPerformanceTier = staticCompositionLocalOf { PerformanceTier.HIGH }
val LocalGyroParallaxEnabled = staticCompositionLocalOf { false }

/** Returns true when system Developer Options animator duration scale is set to `0x`. */
fun isSystemReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
}.getOrDefault(false)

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
    val flat = 0.dp
    val none = flat
    val card = 1.dp
    val raised = 2.dp
    val overlay = 8.dp
    val dialog = overlay
    val ledgeStroke = 2.dp
    val ledgeOffset = 3.dp
}

object MaishaBorder {
    val hairline = BorderStroke(1.dp, LightMaishaKitTokens.hairline)
    val elevated = BorderStroke(1.dp, LightMaishaKitTokens.surfaceElevated)
}

/** Semantic accessors for the active Light/Dark token palette. */
object MaishaTheme {
    val colors: MaishaKitTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalKitTokens.current
}

@Composable
fun MaishaTheme(
    darkTheme: Boolean = false,
    performanceTier: PerformanceTier = PerformanceTier.HIGH,
    reducedMotion: Boolean? = null,
    textScaleMultiplier: Float = 1.0f,
    gyroParallaxEnabled: Boolean = false,
    idleAnimationRegistry: IdleAnimationRegistry? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current
    val currentDensity = LocalDensity.current
    val configLocale = if (!configuration.locales.isEmpty) configuration.locales[0] else Locale.getDefault()
    val activeLocale = remember(configLocale) { LocaleManager.currentLocale(configLocale) }
    val activeLang = remember(activeLocale) { LocaleManager.currentLanguageCode(activeLocale) }
    val activeFontFamily = remember(activeLang) { fontFamilyForLanguageTag(activeLang) }
    val activeTypography = remember(activeFontFamily) { buildMaishaTypography(activeFontFamily) }
    val activeLayoutDirection = remember(activeLocale, activeLang) {
        if (LocaleManager.isRtlLanguage(activeLang) ||
            TextUtils.getLayoutDirectionFromLocale(activeLocale) == View.LAYOUT_DIRECTION_RTL
        ) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    }
    val resolvedScale = remember(currentDensity, textScaleMultiplier) {
        if (textScaleMultiplier == 1.0f) {
            currentDensity
        } else {
            Density(
                density = currentDensity.density,
                fontScale = (currentDensity.fontScale * textScaleMultiplier).coerceIn(0.85f, 2.5f)
            )
        }
    }
    val systemAnimatorOff = remember(context) { isSystemReducedMotionEnabled(context) }
    val resolvedReducedMotion = (reducedMotion == true) || systemAnimatorOff
    val idleRegistry = idleAnimationRegistry ?: remember { IdleAnimationRegistry() }
    val kitTokens = if (darkTheme) DarkMaishaKitTokens else LightMaishaKitTokens

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val colorScheme = rememberDynamicColorScheme(
        seedColor = kitTokens.brand.accent,
        isDark = darkTheme,
        isAmoled = false,
        style = PaletteStyle.TonalSpot,
        modifyColorScheme = { scheme ->
            scheme.copy(
                primary = kitTokens.brand.accent,
                onPrimary = kitTokens.brand.onAccent,
                primaryContainer = kitTokens.brand.container,
                onPrimaryContainer = kitTokens.brand.onContainer,
                secondary = kitTokens.positive.accent,
                onSecondary = kitTokens.positive.onAccent,
                secondaryContainer = kitTokens.positive.container,
                onSecondaryContainer = kitTokens.positive.onContainer,
                tertiary = kitTokens.info.accent,
                onTertiary = kitTokens.info.onAccent,
                tertiaryContainer = kitTokens.info.container,
                onTertiaryContainer = kitTokens.info.onContainer,
                background = kitTokens.canvas,
                onBackground = kitTokens.inkPrimary,
                surface = kitTokens.surface,
                onSurface = kitTokens.inkPrimary,
                surfaceVariant = kitTokens.surfaceElevated,
                onSurfaceVariant = kitTokens.inkSecondary,
                error = kitTokens.danger.accent,
                onError = kitTokens.danger.onAccent,
                outline = kitTokens.hairline,
                outlineVariant = kitTokens.surfaceSunken
            )
        }
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = activeTypography
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onBackground,
            LocalLayoutDirection provides activeLayoutDirection,
            LocalMaishaFontFamily provides activeFontFamily,
            LocalPerformanceTier provides performanceTier,
            LocalGyroParallaxEnabled provides gyroParallaxEnabled,
            LocalKitTokens provides kitTokens,
            LocalIsDarkTheme provides darkTheme,
            LocalReducedMotion provides resolvedReducedMotion,
            LocalIdleAnimationRegistry provides idleRegistry,
            LocalDensity provides resolvedScale,
            content = content
        )
    }
}

