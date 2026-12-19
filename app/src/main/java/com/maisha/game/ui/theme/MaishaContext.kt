package com.maisha.game.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.maisha.game.ui.kit.MedallionShape

/**
 * Domain identity contexts for Maisha sheets, hero strips, and top-level screens.
 *
 * Every context pairs a non-inverted Light & Dark tonal ramp, procedural pattern,
 * surface recipe, medallion geometry, and bespoke 3-layer Canvas header artwork so
 * every screen and sheet reads as one intentional object while retaining the unified
 * [com.maisha.game.ui.kit.SheetScaffold] anatomy.
 */
enum class MaishaContext(
    val pattern: MaishaPatternType,
    val surfaceRecipe: MaishaSurface,
    val medallionShape: MedallionShape,
    val medallionTone: Tone
) {
    /** Clinical teal, heartbeat ECG waveform (explicitly no red cross). */
    HEALTH(
        pattern = MaishaPatternType.WAVES,
        surfaceRecipe = MaishaSurface.GLASS,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.INFO
    ),

    /** Steel blue, precision blueprint grid and skyline pillars. */
    CAREER(
        pattern = MaishaPatternType.STRIPES,
        surfaceRecipe = MaishaSurface.METAL,
        medallionShape = MedallionShape.ROUNDED_SQUARE,
        medallionTone = Tone.INFO
    ),

    /** Emerald ledger green with gold coin stacks and vault arcs. */
    FINANCE(
        pattern = MaishaPatternType.HEX,
        surfaceRecipe = MaishaSurface.ENAMEL,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.POSITIVE
    ),

    /** Deep rose with soft layered hearts and warm vignette. */
    ROMANCE(
        pattern = MaishaPatternType.DOTS,
        surfaceRecipe = MaishaSurface.ENAMEL,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.DANGER
    ),

    /** Noir ink skyline with warm amber neon highlights and edge glow. */
    CRIME(
        pattern = MaishaPatternType.CHEVRON,
        surfaceRecipe = MaishaSurface.METAL,
        medallionShape = MedallionShape.ROUNDED_SQUARE,
        medallionTone = Tone.WARNING
    ),

    /** Desaturated cold concrete masonry and vertical steel cell bars. */
    PRISON(
        pattern = MaishaPatternType.STRIPES,
        surfaceRecipe = MaishaSurface.STONE,
        medallionShape = MedallionShape.ROUNDED_SQUARE,
        medallionTone = Tone.MUTED
    ),

    /** Academic indigo graph paper grid and chalk geometry curves. */
    EDUCATION(
        pattern = MaishaPatternType.LATTICE,
        surfaceRecipe = MaishaSurface.PAPER,
        medallionShape = MedallionShape.ROUNDED_SQUARE,
        medallionTone = Tone.BRAND
    ),

    /** Sunset coral sky horizon, radiant orb, and calm layered waves. */
    LEISURE(
        pattern = MaishaPatternType.SUNBURST,
        surfaceRecipe = MaishaSurface.CLOTH,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.WARM
    ),

    /** Civic navy colonnade framed by ceremonial gold dome arches. */
    POLITICS(
        pattern = MaishaPatternType.BUNTING,
        surfaceRecipe = MaishaSurface.ENAMEL,
        medallionShape = MedallionShape.ROUNDED_SQUARE,
        medallionTone = Tone.BRAND
    ),

    /** Warm burnished copper growth bars and interlocking gear contours. */
    BUSINESS(
        pattern = MaishaPatternType.DIAMOND,
        surfaceRecipe = MaishaSurface.METAL,
        medallionShape = MedallionShape.ROUNDED_SQUARE,
        medallionTone = Tone.WARNING
    ),

    /** Marquee gold crossed theater spotlight beams and starlight sparkles. */
    FAME(
        pattern = MaishaPatternType.SUNBURST,
        surfaceRecipe = MaishaSurface.ENAMEL,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.WARM
    ),

    /** Warm honey hearth arch and botanical family leaf sprays. */
    FAMILY(
        pattern = MaishaPatternType.WEAVE,
        surfaceRecipe = MaishaSurface.CLOTH,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.WARM
    ),

    /** High-altitude sky blue with curved dotted flight routes and pins. */
    RELOCATION(
        pattern = MaishaPatternType.CONTOUR_LINES,
        surfaceRecipe = MaishaSurface.GLASS,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.INFO
    ),

    /** Carved chiseled stone, gilded shield crest, and laurel sprays. */
    LEGACY(
        pattern = MaishaPatternType.SCALES,
        surfaceRecipe = MaishaSurface.STONE,
        medallionShape = MedallionShape.CIRCLE,
        medallionTone = Tone.WARM
    );

    fun palette(darkTheme: Boolean): MaishaContextPalette = when (this) {
        HEALTH -> if (darkTheme) HEALTH_DARK else HEALTH_LIGHT
        CAREER -> if (darkTheme) CAREER_DARK else CAREER_LIGHT
        FINANCE -> if (darkTheme) FINANCE_DARK else FINANCE_LIGHT
        ROMANCE -> if (darkTheme) ROMANCE_DARK else ROMANCE_LIGHT
        CRIME -> if (darkTheme) CRIME_DARK else CRIME_LIGHT
        PRISON -> if (darkTheme) PRISON_DARK else PRISON_LIGHT
        EDUCATION -> if (darkTheme) EDUCATION_DARK else EDUCATION_LIGHT
        LEISURE -> if (darkTheme) LEISURE_DARK else LEISURE_LIGHT
        POLITICS -> if (darkTheme) POLITICS_DARK else POLITICS_LIGHT
        BUSINESS -> if (darkTheme) BUSINESS_DARK else BUSINESS_LIGHT
        FAME -> if (darkTheme) FAME_DARK else FAME_LIGHT
        FAMILY -> if (darkTheme) FAMILY_DARK else FAMILY_LIGHT
        RELOCATION -> if (darkTheme) RELOCATION_DARK else RELOCATION_LIGHT
        LEGACY -> if (darkTheme) LEGACY_DARK else LEGACY_LIGHT
    }

    companion object {
        private val HEALTH_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF0A5C57),
            bannerEnd = Color(0xFF0F766E),
            scrimWash = Color(0xD9053E3A),
            accent = Color(0xFF0D9488),
            secondaryAccent = Color(0xFF5EEAD4),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFCCFBF1),
            cardTint = Color(0xFFF0FDFA),
            cardBorder = Color(0xFF99F6E4),
            edgeGlow = Color(0xFF5EEAD4)
        )
        private val HEALTH_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF052422),
            bannerEnd = Color(0xFF0B3F3B),
            scrimWash = Color(0xE0031918),
            accent = Color(0xFF2DD4BF),
            secondaryAccent = Color(0xFF99F6E4),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFCCFBF1),
            cardTint = Color(0xFF0C2624),
            cardBorder = Color(0xFF1D5B56),
            edgeGlow = Color(0xFF2DD4BF)
        )

        private val CAREER_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF1E3A5F),
            bannerEnd = Color(0xFF2B5282),
            scrimWash = Color(0xD9142844),
            accent = Color(0xFF2563EB),
            secondaryAccent = Color(0xFF93C5FD),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFDBEAFE),
            cardTint = Color(0xFFEFF6FF),
            cardBorder = Color(0xFFBFDBFE),
            edgeGlow = Color(0xFF93C5FD)
        )
        private val CAREER_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF0B1628),
            bannerEnd = Color(0xFF152C4E),
            scrimWash = Color(0xE0070F1C),
            accent = Color(0xFF60A5FA),
            secondaryAccent = Color(0xFFBAE6FD),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFDBEAFE),
            cardTint = Color(0xFF101D33),
            cardBorder = Color(0xFF264573),
            edgeGlow = Color(0xFF60A5FA)
        )

        private val FINANCE_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF064E3B),
            bannerEnd = Color(0xFF047857),
            scrimWash = Color(0xD904382A),
            accent = Color(0xFF059669),
            secondaryAccent = Color(0xFFFDE68A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFD1FAE5),
            cardTint = Color(0xFFECFDF5),
            cardBorder = Color(0xFFA7F3D0),
            edgeGlow = Color(0xFFFBBF24)
        )
        private val FINANCE_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF041D17),
            bannerEnd = Color(0xFF083D2E),
            scrimWash = Color(0xE002140F),
            accent = Color(0xFF34D399),
            secondaryAccent = Color(0xFFFBBF24),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFD1FAE5),
            cardTint = Color(0xFF0B261E),
            cardBorder = Color(0xFF1C5A46),
            edgeGlow = Color(0xFF34D399)
        )

        private val ROMANCE_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF881337),
            bannerEnd = Color(0xFFBE185D),
            scrimWash = Color(0xD96D0E2B),
            accent = Color(0xFFE11D48),
            secondaryAccent = Color(0xFFFBCFE8),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFCE7F3),
            cardTint = Color(0xFFFFF1F2),
            cardBorder = Color(0xFFFECDD3),
            edgeGlow = Color(0xFFFDA4AF)
        )
        private val ROMANCE_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF2C0716),
            bannerEnd = Color(0xFF4F0E29),
            scrimWash = Color(0xE01E050F),
            accent = Color(0xFFFB7185),
            secondaryAccent = Color(0xFFF9A8D4),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFCE7F3),
            cardTint = Color(0xFF2A0D19),
            cardBorder = Color(0xFF6B1E3D),
            edgeGlow = Color(0xFFFB7185)
        )

        private val CRIME_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF111827),
            bannerEnd = Color(0xFF1F2937),
            scrimWash = Color(0xE00B101B),
            accent = Color(0xFFD97706),
            secondaryAccent = Color(0xFFFBBF24),
            onBanner = Color(0xFFFFFBEB),
            onBannerMuted = Color(0xFFFDE68A),
            cardTint = Color(0xFFFAF6EE),
            cardBorder = Color(0xFFEADBC0),
            edgeGlow = Color(0xFFF59E0B)
        )
        private val CRIME_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF060810),
            bannerEnd = Color(0xFF121726),
            scrimWash = Color(0xEB04050B),
            accent = Color(0xFFF59E0B),
            secondaryAccent = Color(0xFFFDE047),
            onBanner = Color(0xFFFFFBEB),
            onBannerMuted = Color(0xFFFDE68A),
            cardTint = Color(0xFF131722),
            cardBorder = Color(0xFF4E3914),
            edgeGlow = Color(0xFFFFA500)
        )

        private val PRISON_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF334155),
            bannerEnd = Color(0xFF475569),
            scrimWash = Color(0xD9242E3D),
            accent = Color(0xFF64748B),
            secondaryAccent = Color(0xFFCBD5E1),
            onBanner = Color(0xFFF8FAFC),
            onBannerMuted = Color(0xFFE2E8F0),
            cardTint = Color(0xFFF4F6F8),
            cardBorder = Color(0xFFCBD5E1),
            edgeGlow = Color(0xFF94A3B8)
        )
        private val PRISON_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF181E27),
            bannerEnd = Color(0xFF28313F),
            scrimWash = Color(0xE010141B),
            accent = Color(0xFF94A3B8),
            secondaryAccent = Color(0xFFCBD5E1),
            onBanner = Color(0xFFF8FAFC),
            onBannerMuted = Color(0xFFE2E8F0),
            cardTint = Color(0xFF191F27),
            cardBorder = Color(0xFF384454),
            edgeGlow = Color(0xFF94A3B8)
        )

        private val EDUCATION_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF312E81),
            bannerEnd = Color(0xFF4338CA),
            scrimWash = Color(0xD9232161),
            accent = Color(0xFF4F46E5),
            secondaryAccent = Color(0xFFE0E7FF),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFE0E7FF),
            cardTint = Color(0xFFEEF2FF),
            cardBorder = Color(0xFFC7D2FE),
            edgeGlow = Color(0xFFA5B4FC)
        )
        private val EDUCATION_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF121038),
            bannerEnd = Color(0xFF231E5C),
            scrimWash = Color(0xE00B0A24),
            accent = Color(0xFF818CF8),
            secondaryAccent = Color(0xFFC7D2FE),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFE0E7FF),
            cardTint = Color(0xFF141338),
            cardBorder = Color(0xFF332F7D),
            edgeGlow = Color(0xFF818CF8)
        )

        private val LEISURE_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF9A3412),
            bannerEnd = Color(0xFFC2410C),
            scrimWash = Color(0xD97C2D12),
            accent = Color(0xFFEA580C),
            secondaryAccent = Color(0xFFFED7AA),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFFEDD5),
            cardTint = Color(0xFFFFF7ED),
            cardBorder = Color(0xFFFED7AA),
            edgeGlow = Color(0xFFFDBA74)
        )
        private val LEISURE_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF361208),
            bannerEnd = Color(0xFF5E200E),
            scrimWash = Color(0xE0240B05),
            accent = Color(0xFFFB923C),
            secondaryAccent = Color(0xFFFDA4AF),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFFEDD5),
            cardTint = Color(0xFF2A130C),
            cardBorder = Color(0xFF7C321D),
            edgeGlow = Color(0xFFFB923C)
        )

        private val POLITICS_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF0F172A),
            bannerEnd = Color(0xFF1E3A8A),
            scrimWash = Color(0xD90B1120),
            accent = Color(0xFF1D4ED8),
            secondaryAccent = Color(0xFFFBBF24),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFFF3F6FC),
            cardBorder = Color(0xFFBFDBFE),
            edgeGlow = Color(0xFFFBBF24)
        )
        private val POLITICS_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF060B18),
            bannerEnd = Color(0xFF10224E),
            scrimWash = Color(0xE0040812),
            accent = Color(0xFFFBBF24),
            secondaryAccent = Color(0xFF93C5FD),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFF0E162B),
            cardBorder = Color(0xFF2B4378),
            edgeGlow = Color(0xFFF59E0B)
        )

        private val BUSINESS_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF6B2F12),
            bannerEnd = Color(0xFF92400E),
            scrimWash = Color(0xD94E210B),
            accent = Color(0xFFB45309),
            secondaryAccent = Color(0xFFFDE68A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFFFEF8F2),
            cardBorder = Color(0xFFF5CBA7),
            edgeGlow = Color(0xFFF59E0B)
        )
        private val BUSINESS_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF291107),
            bannerEnd = Color(0xFF471E0C),
            scrimWash = Color(0xE01C0B04),
            accent = Color(0xFFD97706),
            secondaryAccent = Color(0xFFFCD34D),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFF23130A),
            cardBorder = Color(0xFF663418),
            edgeGlow = Color(0xFFD97706)
        )

        private val FAME_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF613B05),
            bannerEnd = Color(0xFF854D0E),
            scrimWash = Color(0xD9482B03),
            accent = Color(0xFFCA8A04),
            secondaryAccent = Color(0xFFFEF08A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF9C3),
            cardTint = Color(0xFFFEFCE8),
            cardBorder = Color(0xFFFDE047),
            edgeGlow = Color(0xFFFEF08A)
        )
        private val FAME_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF211404),
            bannerEnd = Color(0xFF402806),
            scrimWash = Color(0xE0160D02),
            accent = Color(0xFFFACC15),
            secondaryAccent = Color(0xFFFEF08A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF9C3),
            cardTint = Color(0xFF221A07),
            cardBorder = Color(0xFF6B4F0E),
            edgeGlow = Color(0xFFFACC15)
        )

        private val FAMILY_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF713F12),
            bannerEnd = Color(0xFFA16207),
            scrimWash = Color(0xD9532D0A),
            accent = Color(0xFFD97706),
            secondaryAccent = Color(0xFFFDE68A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFFFFFBEB),
            cardBorder = Color(0xFFFDE68A),
            edgeGlow = Color(0xFFFBBF24)
        )
        private val FAMILY_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF281606),
            bannerEnd = Color(0xFF48290C),
            scrimWash = Color(0xE01B0F04),
            accent = Color(0xFFFBBF24),
            secondaryAccent = Color(0xFFFDE68A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFF24180A),
            cardBorder = Color(0xFF6B4416),
            edgeGlow = Color(0xFFF59E0B)
        )

        private val RELOCATION_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF064E75),
            bannerEnd = Color(0xFF0369A1),
            scrimWash = Color(0xD9043B59),
            accent = Color(0xFF0284C7),
            secondaryAccent = Color(0xFFE0F2FE),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFE0F2FE),
            cardTint = Color(0xFFF0F9FF),
            cardBorder = Color(0xFFBAE6FD),
            edgeGlow = Color(0xFF7DD3FC)
        )
        private val RELOCATION_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF051C2B),
            bannerEnd = Color(0xFF0A3652),
            scrimWash = Color(0xE003121C),
            accent = Color(0xFF38BDF8),
            secondaryAccent = Color(0xFFBAE6FD),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFE0F2FE),
            cardTint = Color(0xFF0A202F),
            cardBorder = Color(0xFF1A5276),
            edgeGlow = Color(0xFF38BDF8)
        )

        private val LEGACY_LIGHT = MaishaContextPalette(
            bannerStart = Color(0xFF3F3B36),
            bannerEnd = Color(0xFF57534E),
            scrimWash = Color(0xD92C2925),
            accent = Color(0xFFD97706),
            secondaryAccent = Color(0xFFFDE68A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFFFAF8F4),
            cardBorder = Color(0xFFD6D3CD),
            edgeGlow = Color(0xFFFBBF24)
        )
        private val LEGACY_DARK = MaishaContextPalette(
            bannerStart = Color(0xFF191714),
            bannerEnd = Color(0xFF2B2722),
            scrimWash = Color(0xE0110F0D),
            accent = Color(0xFFF59E0B),
            secondaryAccent = Color(0xFFFDE68A),
            onBanner = Color(0xFFFFFFFF),
            onBannerMuted = Color(0xFFFEF3C7),
            cardTint = Color(0xFF1E1C18),
            cardBorder = Color(0xFF4D463A),
            edgeGlow = Color(0xFFF59E0B)
        )
    }
}

/** Resolved color palette for a [MaishaContext] under a specific light/dark polarity. */
@Immutable
data class MaishaContextPalette(
    val bannerStart: Color,
    val bannerEnd: Color,
    val scrimWash: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val onBanner: Color,
    val onBannerMuted: Color,
    val cardTint: Color,
    val cardBorder: Color,
    val edgeGlow: Color
)

/** Ambient domain context provided by [com.maisha.game.ui.kit.SheetScaffold] and tab hosts. */
val LocalMaishaContext = staticCompositionLocalOf<MaishaContext?> { null }

/**
 * Deterministic fallback so no sheet ever falls back to a generic un-themed header
 * even if a call site omits [MaishaContext].
 */
fun resolveDefaultContext(
    tone: Tone,
    leadingIcon: ImageVector? = null
): MaishaContext {
    when (leadingIcon) {
        AppIcons.Health,
        AppIcons.HealthClinic,
        AppIcons.HealthHospital,
        AppIcons.MindBody,
        AppIcons.Condition,
        AppIcons.DigitalDetox -> return MaishaContext.HEALTH

        AppIcons.PrisonBars,
        AppIcons.Handcuffs,
        AppIcons.PrisonEscape -> return MaishaContext.PRISON

        AppIcons.HeistMask,
        AppIcons.UnderworldHeat,
        AppIcons.CrimePickpocket,
        AppIcons.CrimeShoplift,
        AppIcons.CrimeFraud,
        AppIcons.CourtGavel -> return MaishaContext.CRIME

        AppIcons.Education,
        AppIcons.Exam,
        AppIcons.SchoolClub,
        AppIcons.SkillCraft,
        AppIcons.TradeSkill,
        AppIcons.Smarts -> return MaishaContext.EDUCATION

        AppIcons.BusinessBuilding -> return MaishaContext.BUSINESS

        AppIcons.GovernmentSeal,
        AppIcons.VoteBallot,
        AppIcons.Megaphone -> return MaishaContext.POLITICS

        AppIcons.BrandSponsor,
        AppIcons.CreatorCollab -> return MaishaContext.FAME

        AppIcons.Relationship,
        AppIcons.SetUpDate,
        AppIcons.SparkMatch -> return MaishaContext.ROMANCE

        AppIcons.Family,
        AppIcons.NavFamily,
        AppIcons.Childhood,
        AppIcons.AdoptionPets,
        AppIcons.Philanthropy -> return MaishaContext.FAMILY

        AppIcons.RelocationCompass,
        AppIcons.Travel -> return MaishaContext.RELOCATION

        AppIcons.Money,
        AppIcons.Wealth,
        AppIcons.BankVault,
        AppIcons.MarketsChart,
        AppIcons.CreditCard,
        AppIcons.Remittance,
        AppIcons.RealEstate -> return MaishaContext.FINANCE

        AppIcons.Peaceful,
        AppIcons.Sunrise,
        AppIcons.Dice -> return MaishaContext.LEISURE

        AppIcons.Achievements,
        AppIcons.BucketGoal,
        AppIcons.HeirCrown,
        AppIcons.WillDocument,
        AppIcons.Tombstone,
        AppIcons.HeirloomGem -> return MaishaContext.LEGACY

        AppIcons.Career,
        AppIcons.LicenseBadge,
        AppIcons.SideHustle,
        AppIcons.Performance,
        AppIcons.MilitaryShield -> return MaishaContext.CAREER
    }

    return when (tone) {
        Tone.INFO -> MaishaContext.HEALTH
        Tone.POSITIVE -> MaishaContext.FINANCE
        Tone.DANGER -> MaishaContext.CRIME
        Tone.WARNING -> MaishaContext.BUSINESS
        Tone.WARM -> MaishaContext.FAMILY
        Tone.MUTED -> MaishaContext.PRISON
        Tone.BRAND, Tone.NEUTRAL -> MaishaContext.CAREER
    }
}
