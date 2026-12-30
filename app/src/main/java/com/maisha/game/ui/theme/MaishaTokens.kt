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
    canvas = Color(0xFFF6F5F1),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEFEDE7),
    surfaceSunken = Color(0xFFE7E4DC),
    hairline = Color(0xFFE2DFD7),
    outlineStrong = Color(0xFFC8C3B8),
    inkPrimary = Color(0xFF111318),
    inkSecondary = Color(0xFF4B5563),
    inkTertiary = Color(0xFF525866),
    sunriseStart = Color(0xFF111827),
    sunriseMid = Color(0xFF1E293B),
    sunriseEnd = Color(0xFF334155),
    heroBannerStart = Color(0xFF0F172A),
    heroBannerEnd = Color(0xFF1E293B),
    heroGoldBadge = Color(0xFFF59E0B),
    accentPink = Color(0xFFE11D48),
    scrim = Color(0xB30B0F17),
    shimmerBase = Color(0xFFE7E4DC),
    shimmerHighlight = Color(0xFFF6F5F1),
    neutral = ToneColors(
        container = Color(0xFFFFFFFF),
        onContainer = Color(0xFF111318),
        border = Color(0xFFE2DFD7),
        accent = Color(0xFF4B5563),
        pressed = Color(0xFFEFEDE7),
        ledge = Color(0xFFD1CEC5),
        onAccent = Color.White
    ),
    brand = ToneColors(
        container = Color(0xFFFFF3EB),
        onContainer = Color(0xFF9A3412),
        border = Color(0xFFFED7AA),
        accent = Color(0xFFC2410C),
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
        onAccent = Color(0xFF111318)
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
        container = Color(0xFFF0F9FF),
        onContainer = Color(0xFF0C4A6E),
        border = Color(0xFFBAE6FD),
        accent = Color(0xFF0369A1),
        pressed = Color(0xFF075985),
        ledge = Color(0xFF075985),
        onAccent = Color.White
    ),
    muted = ToneColors(
        container = Color(0xFFEFEDE7),
        onContainer = Color(0xFF4B5563),
        border = Color(0xFFE2DFD7),
        accent = Color(0xFF6B7280),
        pressed = Color(0xFFE7E4DC),
        ledge = Color(0xFFC8C3B8),
        onAccent = Color.White
    ),
    warm = ToneColors(
        container = Color(0xFFFFFBEB),
        onContainer = Color(0xFF854D0E),
        border = Color(0xFFFDE68A),
        accent = Color(0xFFD97706),
        pressed = Color(0xFFB45309),
        ledge = Color(0xFF92400E),
        onAccent = Color(0xFF111318)
    ),
    stats = MaishaStatColors(
        health = Color(0xFFEF4444),
        happiness = Color(0xFFF59E0B),
        smarts = Color(0xFF3B82F6),
        looks = Color(0xFFEC4899),
        karma = Color(0xFF8B5CF6),
        energy = Color(0xFF10B981),
        stress = Color(0xFFF97316),
        relationship = Color(0xFFF43F5E),
        condition = Color(0xFF14B8A6),
        performance = Color(0xFF3B82F6)
    ),
    pastels = MaishaPastelColors(
        mint = PastelColors(Color(0xFFF8F9FA), Color(0xFF065F46), Color(0xFFE2DFD7)),
        honey = PastelColors(Color(0xFFF8F9FA), Color(0xFF92400E), Color(0xFFE2DFD7)),
        azure = PastelColors(Color(0xFFF8F9FA), Color(0xFF1E40AF), Color(0xFFE2DFD7)),
        rose = PastelColors(Color(0xFFF8F9FA), Color(0xFF9F1239), Color(0xFFE2DFD7)),
        lavender = PastelColors(Color(0xFFF8F9FA), Color(0xFF5B21B6), Color(0xFFE2DFD7)),
        coral = PastelColors(Color(0xFFF8F9FA), Color(0xFF991B1B), Color(0xFFE2DFD7)),
        teal = PastelColors(Color(0xFFF8F9FA), Color(0xFF115E59), Color(0xFFE2DFD7))
    )
)

val DarkMaishaKitTokens = MaishaKitTokens(
    isDark = true,
    canvas = Color(0xFF0D1117),
    surface = Color(0xFF151B23),
    surfaceElevated = Color(0xFF1E2633),
    surfaceSunken = Color(0xFF090C10),
    hairline = Color(0xFF283240),
    outlineStrong = Color(0xFF3B4758),
    inkPrimary = Color(0xFFF3F6FA),
    inkSecondary = Color(0xFFA8B3C4),
    inkTertiary = Color(0xFF8C98AA),
    sunriseStart = Color(0xFF0F172A),
    sunriseMid = Color(0xFF1E293B),
    sunriseEnd = Color(0xFF334155),
    heroBannerStart = Color(0xFF0B1120),
    heroBannerEnd = Color(0xFF17223B),
    heroGoldBadge = Color(0xFFFBBF24),
    accentPink = Color(0xFFF472B6),
    scrim = Color(0xD905070B),
    shimmerBase = Color(0xFF1E2633),
    shimmerHighlight = Color(0xFF2C3647),
    neutral = ToneColors(
        container = Color(0xFF151B23),
        onContainer = Color(0xFFF3F6FA),
        border = Color(0xFF283240),
        accent = Color(0xFFA8B3C4),
        pressed = Color(0xFF1E2633),
        ledge = Color(0xFF090C10),
        onAccent = Color(0xFF0D1117)
    ),
    brand = ToneColors(
        container = Color(0xFF2B1A12),
        onContainer = Color(0xFFFDBA74),
        border = Color(0xFF7C2D12),
        accent = Color(0xFFF97316),
        pressed = Color(0xFFEA580C),
        ledge = Color(0xFF9A3412),
        onAccent = Color(0xFF0D1117)
    ),
    positive = ToneColors(
        container = Color(0xFF0E2921),
        onContainer = Color(0xFF6EE7B7),
        border = Color(0xFF065F46),
        accent = Color(0xFF10B981),
        pressed = Color(0xFF059669),
        ledge = Color(0xFF065F46),
        onAccent = Color(0xFF042219)
    ),
    warning = ToneColors(
        container = Color(0xFF2A200D),
        onContainer = Color(0xFFFDE68A),
        border = Color(0xFF92400E),
        accent = Color(0xFFFBBF24),
        pressed = Color(0xFFD97706),
        ledge = Color(0xFF92400E),
        onAccent = Color(0xFF1C1404)
    ),
    danger = ToneColors(
        container = Color(0xFF2D1417),
        onContainer = Color(0xFFFCA5A5),
        border = Color(0xFF991B1B),
        accent = Color(0xFFEF4444),
        pressed = Color(0xFFDC2626),
        ledge = Color(0xFF991B1B),
        onAccent = Color(0xFF0D1117)
    ),
    info = ToneColors(
        container = Color(0xFF0F2436),
        onContainer = Color(0xFF7DD3FC),
        border = Color(0xFF075985),
        accent = Color(0xFF38BDF8),
        pressed = Color(0xFF0284C7),
        ledge = Color(0xFF075985),
        onAccent = Color(0xFF071A29)
    ),
    muted = ToneColors(
        container = Color(0xFF1E2633),
        onContainer = Color(0xFFA8B3C4),
        border = Color(0xFF283240),
        accent = Color(0xFF7B8799),
        pressed = Color(0xFF151B23),
        ledge = Color(0xFF090C10),
        onAccent = Color(0xFF0D1117)
    ),
    warm = ToneColors(
        container = Color(0xFF2A210F),
        onContainer = Color(0xFFFDE047),
        border = Color(0xFF854D0E),
        accent = Color(0xFFFBBF24),
        pressed = Color(0xFFD97706),
        ledge = Color(0xFF854D0E),
        onAccent = Color(0xFF111318)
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
        mint = PastelColors(Color(0xFF151B23), Color(0xFF6EE7B7), Color(0xFF283240)),
        honey = PastelColors(Color(0xFF151B23), Color(0xFFFDE68A), Color(0xFF283240)),
        azure = PastelColors(Color(0xFF151B23), Color(0xFF93C5FD), Color(0xFF283240)),
        rose = PastelColors(Color(0xFF151B23), Color(0xFFFDA4AF), Color(0xFF283240)),
        lavender = PastelColors(Color(0xFF151B23), Color(0xFFC4B5FD), Color(0xFF283240)),
        coral = PastelColors(Color(0xFF151B23), Color(0xFFFCA5A5), Color(0xFF283240)),
        teal = PastelColors(Color(0xFF151B23), Color(0xFF5EEAD4), Color(0xFF283240))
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
