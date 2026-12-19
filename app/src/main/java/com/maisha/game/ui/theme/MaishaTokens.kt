package com.maisha.game.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic tone roles shared across all reusable components in `ui/kit/`.
 * Components accept [Tone] rather than raw colors so light and dark themes
 * remain coherent across screens.
 */
enum class Tone {
    NEUTRAL,
    BRAND,
    POSITIVE,
    WARNING,
    DANGER,
    INFO,
    MUTED,
    WARM
}

/**
 * Resolved color bundle for a [Tone] in the active light or dark theme.
 */
@Immutable
data class ToneColors(
    val container: Color,
    val onContainer: Color,
    val border: Color,
    val accent: Color,
    val pressed: Color,
    val ledge: Color,
    val onAccent: Color
)

@Immutable
data class PastelColors(
    val container: Color,
    val onContainer: Color,
    val border: Color
)

@Immutable
data class MaishaPastelColors(
    val mint: PastelColors,
    val honey: PastelColors,
    val azure: PastelColors,
    val rose: PastelColors,
    val lavender: PastelColors,
    val coral: PastelColors,
    val teal: PastelColors
)

@Immutable
data class MaishaStatColors(
    val health: Color,
    val happiness: Color,
    val smarts: Color,
    val looks: Color,
    val karma: Color,
    val energy: Color,
    val stress: Color,
    val relationship: Color,
    val condition: Color,
    val performance: Color
)

/**
 * Warm-sunrise design token palette backing light and dark themes in `ui/kit/`.
 */
@Immutable
data class MaishaKitTokens(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSunken: Color,
    val hairline: Color,
    val outlineStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val sunriseStart: Color,
    val sunriseMid: Color,
    val sunriseEnd: Color,
    val heroBannerStart: Color,
    val heroBannerEnd: Color,
    val heroGoldBadge: Color,
    val accentPink: Color,
    val scrim: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val neutral: ToneColors,
    val brand: ToneColors,
    val positive: ToneColors,
    val warning: ToneColors,
    val danger: ToneColors,
    val info: ToneColors,
    val muted: ToneColors,
    val warm: ToneColors,
    val stats: MaishaStatColors,
    val pastels: MaishaPastelColors
) {
    val outline: Color get() = hairline
    val brandSoft: Color get() = brand.container
    val cash: Color get() = positive.accent

    fun resolve(tone: Tone): ToneColors = when (tone) {
        Tone.NEUTRAL -> neutral
        Tone.BRAND -> brand
        Tone.POSITIVE -> positive
        Tone.WARNING -> warning
        Tone.DANGER -> danger
        Tone.INFO -> info
        Tone.MUTED -> muted
        Tone.WARM -> warm
    }
}

val LightMaishaKitTokens = MaishaKitTokens(
    isDark = false,
    canvas = Color(0xFFFBF8F3),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF4EFE6),
    surfaceSunken = Color(0xFFECE5D8),
    hairline = Color(0xFFDED4C4),
    outlineStrong = Color(0xFFB8ACA0),
    inkPrimary = Color(0xFF1C1917),
    inkSecondary = Color(0xFF57534E),
    inkTertiary = Color(0xFF68615B),
    sunriseStart = Color(0xFFC2410C),
    sunriseMid = Color(0xFFC84B0A),
    sunriseEnd = Color(0xFFD97706),
    heroBannerStart = Color(0xFF1E3A8A),
    heroBannerEnd = Color(0xFF2563EB),
    heroGoldBadge = Color(0xFFFCD34D),
    accentPink = Color(0xFFDB2777),
    scrim = Color(0xAA1C1917),
    shimmerBase = Color(0xFFE7DFD2),
    shimmerHighlight = Color(0xFFFBF8F3),
    neutral = ToneColors(
        container = Color(0xFFFFFFFF),
        onContainer = Color(0xFF1C1917),
        border = Color(0xFFDED4C4),
        accent = Color(0xFF57534E),
        pressed = Color(0xFFF4EFE6),
        ledge = Color(0xFFD0C4B0),
        onAccent = Color.White
    ),
    brand = ToneColors(
        container = Color(0xFFFFF4EC),
        onContainer = Color(0xFF9A3412),
        border = Color(0xFFFDBA74),
        accent = Color(0xFFC84B0A),
        pressed = Color(0xFF9A3412),
        ledge = Color(0xFF9A3412),
        onAccent = Color.White
    ),
    positive = ToneColors(
        container = Color(0xFFECFDF5),
        onContainer = Color(0xFF065F46),
        border = Color(0xFFA7F3D0),
        accent = Color(0xFF047857),
        pressed = Color(0xFF065F46),
        ledge = Color(0xFF065F46),
        onAccent = Color.White
    ),
    warning = ToneColors(
        container = Color(0xFFFFFBEB),
        onContainer = Color(0xFF92400E),
        border = Color(0xFFFDE68A),
        accent = Color(0xFFD97706),
        pressed = Color(0xFFB45309),
        ledge = Color(0xFF92400E),
        onAccent = Color(0xFF1C1917)
    ),
    danger = ToneColors(
        container = Color(0xFFFEF2F2),
        onContainer = Color(0xFF991B1B),
        border = Color(0xFFFECACA),
        accent = Color(0xFFDC2626),
        pressed = Color(0xFFB91C1C),
        ledge = Color(0xFF991B1B),
        onAccent = Color.White
    ),
    info = ToneColors(
        container = Color(0xFFF0FDFA),
        onContainer = Color(0xFF115E59),
        border = Color(0xFF99F6E4),
        accent = Color(0xFF0F766E),
        pressed = Color(0xFF115E59),
        ledge = Color(0xFF115E59),
        onAccent = Color.White
    ),
    muted = ToneColors(
        container = Color(0xFFF4EFE6),
        onContainer = Color(0xFF57534E),
        border = Color(0xFFDED4C4),
        accent = Color(0xFF68615B),
        pressed = Color(0xFFE7DFD2),
        ledge = Color(0xFFC4B8A5),
        onAccent = Color.White
    ),
    warm = ToneColors(
        container = Color(0xFFFFF9EB),
        onContainer = Color(0xFF854D0E),
        border = Color(0xFFFCD34D),
        accent = Color(0xFFF59E0B),
        pressed = Color(0xFFD97706),
        ledge = Color(0xFFB45309),
        onAccent = Color(0xFF1C1917)
    ),
    stats = MaishaStatColors(
        health = Color(0xFFDC2626),
        happiness = Color(0xFFD97706),
        smarts = Color(0xFF2563EB),
        looks = Color(0xFFDB2777),
        karma = Color(0xFF7C3AED),
        energy = Color(0xFF047857),
        stress = Color(0xFFC84B0A),
        relationship = Color(0xFFE11D48),
        condition = Color(0xFF0F766E),
        performance = Color(0xFF2563EB)
    ),
    pastels = MaishaPastelColors(
        mint = PastelColors(Color(0xFFECFDF5), Color(0xFF065F46), Color(0xFFA7F3D0)),
        honey = PastelColors(Color(0xFFFFFBEB), Color(0xFF92400E), Color(0xFFFDE68A)),
        azure = PastelColors(Color(0xFFEFF6FF), Color(0xFF1E40AF), Color(0xFFBFDBFE)),
        rose = PastelColors(Color(0xFFFFF1F2), Color(0xFF9F1239), Color(0xFFFECDD3)),
        lavender = PastelColors(Color(0xFFF5F3FF), Color(0xFF5B21B6), Color(0xFFDDD6FE)),
        coral = PastelColors(Color(0xFFFEF2F2), Color(0xFF991B1B), Color(0xFFFECACA)),
        teal = PastelColors(Color(0xFFF0F9FF), Color(0xFF115E59), Color(0xFFBAE6FD))
    )
)

val DarkMaishaKitTokens = MaishaKitTokens(
    isDark = true,
    canvas = Color(0xFF161412),
    surface = Color(0xFF211D19),
    surfaceElevated = Color(0xFF2B2621),
    surfaceSunken = Color(0xFF110F0D),
    hairline = Color(0xFF3E362E),
    outlineStrong = Color(0xFF5C5045),
    inkPrimary = Color(0xFFF5F2EC),
    inkSecondary = Color(0xFFC7BFB3),
    inkTertiary = Color(0xFF9B9285),
    sunriseStart = Color(0xFFEA580C),
    sunriseMid = Color(0xFFF97316),
    sunriseEnd = Color(0xFFFBBF24),
    heroBannerStart = Color(0xFF1E293B),
    heroBannerEnd = Color(0xFF1D4ED8),
    heroGoldBadge = Color(0xFFFBBF24),
    accentPink = Color(0xFFF472B6),
    scrim = Color(0xCC0C0A09),
    shimmerBase = Color(0xFF2B2621),
    shimmerHighlight = Color(0xFF3E362E),
    neutral = ToneColors(
        container = Color(0xFF211D19),
        onContainer = Color(0xFFF5F2EC),
        border = Color(0xFF3E362E),
        accent = Color(0xFFC7BFB3),
        pressed = Color(0xFF2B2621),
        ledge = Color(0xFF110F0D),
        onAccent = Color(0xFF161412)
    ),
    brand = ToneColors(
        container = Color(0xFF361E12),
        onContainer = Color(0xFFFDBA74),
        border = Color(0xFF9A3412),
        accent = Color(0xFFFB923C),
        pressed = Color(0xFFEA580C),
        ledge = Color(0xFF9A3412),
        onAccent = Color(0xFF1C1917)
    ),
    positive = ToneColors(
        container = Color(0xFF112D24),
        onContainer = Color(0xFF6EE7B7),
        border = Color(0xFF065F46),
        accent = Color(0xFF34D399),
        pressed = Color(0xFF059669),
        ledge = Color(0xFF065F46),
        onAccent = Color(0xFF06291F)
    ),
    warning = ToneColors(
        container = Color(0xFF352711),
        onContainer = Color(0xFFFDE68A),
        border = Color(0xFF92400E),
        accent = Color(0xFFFBBF24),
        pressed = Color(0xFFD97706),
        ledge = Color(0xFF92400E),
        onAccent = Color(0xFF271804)
    ),
    danger = ToneColors(
        container = Color(0xFF3A1818),
        onContainer = Color(0xFFFCA5A5),
        border = Color(0xFF991B1B),
        accent = Color(0xFFEF4444),
        pressed = Color(0xFFDC2626),
        ledge = Color(0xFF991B1B),
        onAccent = Color(0xFF161412)
    ),
    info = ToneColors(
        container = Color(0xFF122C2B),
        onContainer = Color(0xFF5EEAD4),
        border = Color(0xFF115E59),
        accent = Color(0xFF2DD4BF),
        pressed = Color(0xFF0D9488),
        ledge = Color(0xFF115E59),
        onAccent = Color(0xFF072624)
    ),
    muted = ToneColors(
        container = Color(0xFF2B2621),
        onContainer = Color(0xFFC7BFB3),
        border = Color(0xFF3E362E),
        accent = Color(0xFF9B9285),
        pressed = Color(0xFF211D19),
        ledge = Color(0xFF110F0D),
        onAccent = Color(0xFF161412)
    ),
    warm = ToneColors(
        container = Color(0xFF342812),
        onContainer = Color(0xFFFDE047),
        border = Color(0xFFA16207),
        accent = Color(0xFFFBBF24),
        pressed = Color(0xFFD97706),
        ledge = Color(0xFF854D0E),
        onAccent = Color(0xFF1C1917)
    ),
    stats = MaishaStatColors(
        health = Color(0xFFF87171),
        happiness = Color(0xFFFBBF24),
        smarts = Color(0xFF60A5FA),
        looks = Color(0xFFF472B6),
        karma = Color(0xFFA78BFA),
        energy = Color(0xFF34D399),
        stress = Color(0xFFFB923C),
        relationship = Color(0xFFFB7185),
        condition = Color(0xFF2DD4BF),
        performance = Color(0xFF60A5FA)
    ),
    pastels = MaishaPastelColors(
        mint = PastelColors(Color(0xFF112D24), Color(0xFF6EE7B7), Color(0xFF065F46)),
        honey = PastelColors(Color(0xFF352711), Color(0xFFFDE68A), Color(0xFF92400E)),
        azure = PastelColors(Color(0xFF172542), Color(0xFF93C5FD), Color(0xFF1E40AF)),
        rose = PastelColors(Color(0xFF3B1822), Color(0xFFFDA4AF), Color(0xFF9F1239)),
        lavender = PastelColors(Color(0xFF271E3E), Color(0xFFC4B5FD), Color(0xFF5B21B6)),
        coral = PastelColors(Color(0xFF3A1818), Color(0xFFFCA5A5), Color(0xFF991B1B)),
        teal = PastelColors(Color(0xFF122C2B), Color(0xFF5EEAD4), Color(0xFF115E59))
    )
)

val LocalKitTokens = staticCompositionLocalOf { LightMaishaKitTokens }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Convenience accessor inside Compose UI for semantic kit tokens. */
object MaishaKitTheme {
    val tokens: MaishaKitTokens
        @androidx.compose.runtime.Composable
        @androidx.compose.runtime.ReadOnlyComposable
        get() = LocalKitTokens.current
}
