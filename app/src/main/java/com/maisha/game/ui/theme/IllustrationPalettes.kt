package com.maisha.game.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Shared procedural illustration, avatar, backdrop, diorama, and share-card palettes.
 * Keeps all hex Color literals inside `ui/theme/`.
 */
object AvatarPalettes {
    val skinTones = listOf(
        Color(0xFFFFDBAC), Color(0xFFFFE0BD), Color(0xFFE8B88A), Color(0xFFD4A574),
        Color(0xFFC68642), Color(0xFF8D5524), Color(0xFF6B4423), Color(0xFF4A2912)
    )
    val hairColors = listOf(
        Color(0xFF1A1A1A), Color(0xFF4A3728), Color(0xFF8B6914),
        Color(0xFFB8860B), Color(0xFF6B4423), Color(0xFF808080)
    )
    val outfitColors = listOf(
        Color(0xFF1A8A8A), Color(0xFF2E5AAC), Color(0xFFE85D5D), Color(0xFFF4B942),
        Color(0xFF7E57C2), Color(0xFF4CAF50), Color(0xFFCE93D8), Color(0xFF455A64)
    )
    val seniorGrey = Color(0xFFB0B0B0)

    val BackdropTop = Color(0xFF243247)
    val BackdropBottom = Color(0xFF111827)
    val InnerRing = Color(0xFFF8FAFC).copy(alpha = 0.16f)
    val SeniorSlate = Color(0xFF94A3B8)
    val DarkSlate = Color(0xFF1E293B)
    val DeepPupil = Color(0xFF0F172A)
    val BrowLightFallback = Color(0xFF475569)
    val TearDrop = Color(0xFF38BDF8).copy(alpha = 0.85f)
    val CatchlightSecondary = Color.White.copy(alpha = 0.75f)
    val CheekBlushCenter = Color(0xFFF43F5E).copy(alpha = 0.16f)
    val Freckle = Color(0xFF78350F).copy(alpha = 0.32f)
    val BeautyMark = Color(0xFF29150B)
    val GrinInterior = Color(0xFF881337)
    val Tongue = Color(0xFFFB7185)
    val SurprisedInterior = Color(0xFF4C0519)
    val SheenWhite = Color.White.copy(alpha = 0.16f)
    val OnesieButtonWhite = Color.White.copy(alpha = 0.85f)
    val SunglassesFill = Color(0xFF0F172A).copy(alpha = 0.88f)
    val SunglassesFrame = Color(0xFF0F172A)
    val TortoiseFrame = Color(0xFF451A03)
    val LensSlash = Color.White.copy(alpha = 0.30f)
    val BeanieBody = Color(0xFF0F172A)
    val BeanieBrim = Color(0xFF1E293B)
    val EarringGold = Color(0xFFF59E0B)
    val EarringHighlight = Color.White.copy(alpha = 0.9f)
    val PinPetal = Color(0xFFF43F5E)
    val PinCore = Color(0xFFFDE047)
    val ShoulderShadowBottom = Color.Black.copy(alpha = 0.16f)
}

object StageBackdropPalettes {
    // Light theme warm-sunrise daylight washes
    val LightChildhoodGradient = listOf(Color(0xFFFFF4E0), Color(0xFFFDEBD2), Color(0xFFFBF8F3))
    val LightChildhoodSunOuter = Color(0xFFF59E0B).copy(alpha = 0.22f)
    val LightChildhoodSunInner = Color(0xFFEA580C).copy(alpha = 0.18f)
    val LightChildhoodHill = Color(0xFF059669).copy(alpha = 0.16f)
    val LightChildhoodBubble1 = Color(0xFF0D9488).copy(alpha = 0.22f)
    val LightChildhoodBubble2 = Color(0xFFEA580C).copy(alpha = 0.20f)
    val LightChildhoodBubble3 = Color(0xFFF59E0B).copy(alpha = 0.26f)

    val LightCampusGradient = listOf(Color(0xFFFEF3E2), Color(0xFFF5F3FF), Color(0xFFFBF8F3))
    val LightCampusCol = Color(0xFF4F46E5).copy(alpha = 0.11f)
    val LightCampusArch = Color(0xFFEA580C).copy(alpha = 0.12f)
    val LightCampusCap = Color(0xFF4338CA).copy(alpha = 0.22f)

    val LightSkylineGradient = listOf(Color(0xFFECFEFF), Color(0xFFEFFBF5), Color(0xFFFBF8F3))
    val LightSkylineTower = Color(0xFF059669).copy(alpha = 0.11f)
    val LightSkylineSpire = Color(0xFF059669).copy(alpha = 0.24f)
    val LightSkylineTrend = Color(0xFFEA580C).copy(alpha = 0.34f)

    val LightElderhoodGradient = listOf(Color(0xFFFEF3C7), Color(0xFFFFEDD5), Color(0xFFFBF8F3))
    val LightElderhoodSun = Color(0xFFF59E0B).copy(alpha = 0.24f)
    val LightElderhoodRay = Color(0xFFEA580C).copy(alpha = 0.12f)
    val LightElderhoodHorizon = Color(0xFFD97706).copy(alpha = 0.28f)

    val LightPrisonGradient = listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFFF1F5F9))
    val LightPrisonBar = Color(0xFF334155).copy(alpha = 0.20f)
    val LightPrisonBarHighlight = Color.White.copy(alpha = 0.35f)
    val LightPrisonCrossBracket = Color(0xFF475569).copy(alpha = 0.25f)

    val LightHospitalGradient = listOf(Color(0xFFE6FFFA), Color(0xFFF0FDFA), Color(0xFFFBF8F3))
    val LightHospitalCross = Color(0xFF0D9488).copy(alpha = 0.14f)
    val LightHospitalPulse = Color(0xFFDC2626).copy(alpha = 0.30f)

    // Dark theme warm-espresso dusk washes
    val ChildhoodGradient = listOf(Color(0xFF281C15), Color(0xFF201815), Color(0xFF161412))
    val ChildhoodSunOuter = Color(0xFFFBBF24).copy(alpha = 0.16f)
    val ChildhoodSunInner = Color(0xFFF97316).copy(alpha = 0.24f)
    val ChildhoodHill = Color(0xFF34D399).copy(alpha = 0.14f)
    val ChildhoodBubble1 = Color(0xFF2DD4BF).copy(alpha = 0.22f)
    val ChildhoodBubble2 = Color(0xFFFB923C).copy(alpha = 0.22f)
    val ChildhoodBubble3 = Color(0xFFFBBF24).copy(alpha = 0.24f)

    val CampusGradient = listOf(Color(0xFF211C28), Color(0xFF1B1921), Color(0xFF161412))
    val CampusCol = Color(0xFF818CF8).copy(alpha = 0.12f)
    val CampusArch = Color(0xFFFB923C).copy(alpha = 0.12f)
    val CampusCap = Color(0xFFA5B4FC).copy(alpha = 0.24f)

    val SkylineGradient = listOf(Color(0xFF142420), Color(0xFF171E1B), Color(0xFF161412))
    val SkylineTower = Color(0xFF34D399).copy(alpha = 0.12f)
    val SkylineSpire = Color(0xFF34D399).copy(alpha = 0.22f)
    val SkylineTrend = Color(0xFFFB923C).copy(alpha = 0.34f)

    val ElderhoodGradient = listOf(Color(0xFF2A1D12), Color(0xFF201814), Color(0xFF161412))
    val ElderhoodSun = Color(0xFFFBBF24).copy(alpha = 0.20f)
    val ElderhoodRay = Color(0xFFF97316).copy(alpha = 0.10f)
    val ElderhoodHorizon = Color(0xFFF59E0B).copy(alpha = 0.24f)

    val PrisonGradient = listOf(Color(0xFF141820), Color(0xFF1A1E28), Color(0xFF161412))
    val PrisonBar = Color(0xFF94A3B8).copy(alpha = 0.22f)
    val PrisonBarHighlight = Color(0xFFF8FAFC).copy(alpha = 0.12f)
    val PrisonCrossBracket = Color(0xFF273040).copy(alpha = 0.65f)

    val HospitalGradient = listOf(Color(0xFF122624), Color(0xFF161C1B), Color(0xFF161412))
    val HospitalCross = Color(0xFF2DD4BF).copy(alpha = 0.14f)
    val HospitalPulse = Color(0xFFEF4444).copy(alpha = 0.40f)

    val Stroke2f = Stroke(width = 2f)
    val Stroke2_5f = Stroke(width = 2.5f)
}

object StorySceneColorPalettes {
    fun careerTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF1F1D2B), Color(0xFF2B221B), Color(0xFFFB923C))
    } else {
        Triple(Color(0xFFFFEDE0), Color(0xFFFDE6D0), Color(0xFFEA580C))
    }

    fun educationTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF182232), Color(0xFF1A282D), Color(0xFF2DD4BF))
    } else {
        Triple(Color(0xFFE6F4FA), Color(0xFFECFDF5), Color(0xFF0D9488))
    }

    fun financeTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF112821), Color(0xFF1A261E), Color(0xFF34D399))
    } else {
        Triple(Color(0xFFE1FBF0), Color(0xFFF3FBF2), Color(0xFF059669))
    }

    fun relationshipTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF2D1922), Color(0xFF261A1D), Color(0xFFF472B6))
    } else {
        Triple(Color(0xFFFFEBF2), Color(0xFFFFF4EA), Color(0xFFDB2777))
    }

    fun healthTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF132628), Color(0xFF241B1C), Color(0xFFEF4444))
    } else {
        Triple(Color(0xFFE6FAFC), Color(0xFFFEF2F2), Color(0xFFDC2626))
    }

    fun crimeTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF17131D), Color(0xFF291619), Color(0xFFEF4444))
    } else {
        Triple(Color(0xFFEAE3EC), Color(0xFFFBE7EA), Color(0xFF991B1B))
    }

    fun milestoneTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF2C2212), Color(0xFF231D15), Color(0xFFFBBF24))
    } else {
        Triple(Color(0xFFFFF4CC), Color(0xFFFFF0D4), Color(0xFFD97706))
    }

    fun lifeTriple(darkTheme: Boolean): Triple<Color, Color, Color> = if (darkTheme) {
        Triple(Color(0xFF291D14), Color(0xFF211C17), Color(0xFFF59E0B))
    } else {
        Triple(Color(0xFFFFF2DB), Color(0xFFFDF5E8), Color(0xFFEA580C))
    }

    fun eraWash(eraIndex: Int, darkTheme: Boolean): Color = when (eraIndex) {
        0 -> if (darkTheme) Color(0xFF3B2430) else Color(0xFFFFE5EC)
        1 -> if (darkTheme) Color(0xFF1C2D36) else Color(0xFFE0F7FA)
        2 -> if (darkTheme) Color(0xFF24201B) else Color(0xFFFFF8E1)
        else -> if (darkTheme) Color(0xFF362112) else Color(0xFFFFE4B5)
    }

    fun baseSurface(darkTheme: Boolean): Color =
        if (darkTheme) DarkMaishaKitTokens.canvas else LightMaishaKitTokens.canvas
}

object DioramaPalettes {
    fun skyTop(isDark: Boolean): Color = if (isDark) Color(0xFF1E2235) else Color(0xFFFDE6C8)
    fun skyBottom(isDark: Boolean): Color = if (isDark) Color(0xFF332620) else Color(0xFFFFF5E6)
    fun hill(isDark: Boolean): Color = if (isDark) Color(0xFF283328) else Color(0xFFCDE2B8)
    fun lawn(isDark: Boolean): Color = if (isDark) Color(0xFF1E2D1E) else Color(0xFF9AC57E)
    fun road(isDark: Boolean): Color = if (isDark) Color(0xFF2C2926) else Color(0xFFD6CEC2)
    fun water(isDark: Boolean): Color = if (isDark) Color(0xFF173D4A) else Color(0xFF7EC8D9)
    fun wall(isDark: Boolean): Color = if (isDark) Color(0xFFDFD5C5) else Color(0xFFFFFBF4)
    fun wallShadow(isDark: Boolean): Color = if (isDark) Color(0xFFB5A897) else Color(0xFFE7DCCC)
    fun windowGlow(isDark: Boolean): Color = if (isDark) Color(0xFFFCD34D) else Color(0xFFBAE6FD)
    fun jet(isDark: Boolean): Color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    fun boatHull(isDark: Boolean): Color = if (isDark) Color(0xFFF3EFE6) else Color.White
}

object ShareCardPalettes {
    val DarkBackgroundGradient = listOf(
        Color(0xFF161310),
        Color(0xFF221B15),
        Color(0xFF1B1612),
        Color(0xFF110E0B)
    )
    val LightBackgroundGradient = listOf(
        Color(0xFFFFFCF7),
        Color(0xFFFBF3E4),
        Color(0xFFF6ECDC),
        Color(0xFFFFFBF4)
    )
}

object MonumentPalettes {
    val DarkStoneGradient = listOf(Color(0xFF2B241E), Color(0xFF1B1714))
    val LightStoneGradient = listOf(Color(0xFF312A24), Color(0xFF1F1A16))
    val StoneCaption = Color(0xFFD6CFC7)
    val StoneTitle = Color(0xFFFFFBF4)
    val StoneSubtitle = Color(0xFFE7DFD5)
    val SplashRidgeDark = Color(0xFF432111)
    val SplashRidgeLight = Color(0xFFD97706).copy(alpha = 0.24f)
    val MilitaryOlive = Color(0xFF556B2F)
    val QuestBannerBg = Color(0xFF131922)
    val QuestBannerIcon = Color(0xFF6EE7B7)
    val MarriageConfettiLight = Color(0xFFFFF0F5)
}

/** Atmospheric time-of-day state for [com.maisha.game.ui.components.StageBackdropCanvas] v2. */
enum class HeroTimeOfDay {
    DAWN,
    NOON,
    GOLDEN_HOUR,
    NIGHT
}

/** Seasonal climate phase deterministically resolved from `(countryCode, age)`. */
enum class HeroSeason {
    SPRING,
    SUMMER,
    AUTUMN,
    WINTER,
    DRY,
    WET
}

/** Light weather overlay particles (capped <= 40, static on PerformanceTier.LOW). */
enum class HeroWeather {
    CLEAR,
    RAIN,
    DUST_HAZE,
    SNOW,
    HEAT_SHIMMER
}

/** Regional flora profile mapped to each of the 15 countries in [com.maisha.game.data.CountryCatalog]. */
enum class VegetationStyle {
    ACACIA_SAVANNA,
    TROPICAL_PALM,
    DATE_PALM_OASIS,
    BANYAN_TEMPERATE,
    CHERRY_PINE,
    CYPRESS_BROADLEAF
}

/** Secular architectural skyline accent per region. */
enum class SkylineAccentStyle {
    MODERN_TOWERS,
    TIERED_ROOFS,
    CIVIC_ARCH_CLOCK,
    COASTAL_GANTRY,
    HILLSIDE_TERRACES,
    DESERT_OBELISK,
    VERANDA_GABLES
}

@androidx.compose.runtime.Immutable
data class HeroScenePalette(
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val celestialCore: Color,
    val celestialHalo: Color,
    val cloudFar: Color,
    val cloudMid: Color,
    val cloudNear: Color,
    val skylineFar: Color,
    val skylineAccent: Color,
    val foliagePrimary: Color,
    val foliageSecondary: Color,
    val propPrimary: Color,
    val propSecondary: Color,
    val propHighlight: Color,
    val groundTop: Color,
    val groundBottom: Color,
    val weatherParticle: Color,
    val avatarShadow: Color,
    val ambientPortraitTint: Color,
    val lowHealthVignette: Color
)

object HeroScenePalettes {
    private val EQUATORIAL_CODES = setOf("KE", "NG", "ID", "PH", "BR")

    fun seasonFor(countryCode: String, age: Int): HeroSeason {
        val code = countryCode.uppercase()
        return if (code in EQUATORIAL_CODES) {
            if ((age / 2) % 2 == 0) HeroSeason.DRY else HeroSeason.WET
        } else {
            when (age.coerceAtLeast(0) % 4) {
                0 -> HeroSeason.SPRING
                1 -> HeroSeason.SUMMER
                2 -> HeroSeason.AUTUMN
                else -> HeroSeason.WINTER
            }
        }
    }

    fun vegetationFor(countryCode: String): VegetationStyle = when (countryCode.uppercase()) {
        "KE", "ZA" -> VegetationStyle.ACACIA_SAVANNA
        "NG", "BR", "ID", "PH", "MX" -> VegetationStyle.TROPICAL_PALM
        "EG" -> VegetationStyle.DATE_PALM_OASIS
        "IN" -> VegetationStyle.BANYAN_TEMPERATE
        "JP" -> VegetationStyle.CHERRY_PINE
        else -> VegetationStyle.CYPRESS_BROADLEAF
    }

    fun skylineFor(countryCode: String): SkylineAccentStyle = when (countryCode.uppercase()) {
        "JP" -> SkylineAccentStyle.TIERED_ROOFS
        "GB", "FR" -> SkylineAccentStyle.CIVIC_ARCH_CLOCK
        "NG", "PH", "ID" -> SkylineAccentStyle.COASTAL_GANTRY
        "BR", "MX" -> SkylineAccentStyle.HILLSIDE_TERRACES
        "EG" -> SkylineAccentStyle.DESERT_OBELISK
        "IN" -> SkylineAccentStyle.VERANDA_GABLES
        else -> SkylineAccentStyle.MODERN_TOWERS
    }

    fun weatherFor(
        countryCode: String,
        season: HeroSeason,
        age: Int,
        isHospitalOrInterior: Boolean
    ): HeroWeather {
        if (isHospitalOrInterior) return HeroWeather.CLEAR
        val code = countryCode.uppercase()
        return when (season) {
            HeroSeason.WET -> HeroWeather.RAIN
            HeroSeason.DRY -> if (code == "EG" || code == "KE" || code == "NG") HeroWeather.DUST_HAZE else HeroWeather.HEAT_SHIMMER
            HeroSeason.WINTER -> if (code in setOf("US", "CA", "GB", "FR", "DE", "JP")) HeroWeather.SNOW else HeroWeather.CLEAR
            HeroSeason.SUMMER -> if (code in setOf("EG", "IN", "ZA", "US", "MX") && age % 3 == 0) HeroWeather.HEAT_SHIMMER else HeroWeather.CLEAR
            HeroSeason.AUTUMN -> if (code in setOf("GB", "FR", "DE", "US", "CA") && age % 3 == 1) HeroWeather.RAIN else HeroWeather.CLEAR
            HeroSeason.SPRING -> if (age % 4 == 2) HeroWeather.RAIN else HeroWeather.CLEAR
        }
    }

    fun resolve(
        timeOfDay: HeroTimeOfDay,
        season: HeroSeason,
        darkTheme: Boolean,
        vegetation: VegetationStyle,
        isPrison: Boolean = false,
        isHospital: Boolean = false,
        health: Int = 100
    ): HeroScenePalette {
        val lowHealthFactor = ((35 - health).coerceIn(0, 35)) / 35f

        val (skyTopRaw, skyMidRaw, skyHorizonRaw, celCore, celHalo) = when {
            isPrison -> if (darkTheme) {
                SkyQuad(Color(0xFF0E131B), Color(0xFF1A222E), Color(0xFF283242), Color(0xFFCBD5E1), Color(0x3394A3B8))
            } else {
                SkyQuad(Color(0xFFCBD5E1), Color(0xFFE2E8F0), Color(0xFFF1F5F9), Color(0xFFF8FAFC), Color(0x4D94A3B8))
            }
            isHospital -> if (darkTheme) {
                SkyQuad(Color(0xFF0B2222), Color(0xFF12302E), Color(0xFF1A3D39), Color(0xFF99F6E4), Color(0x332DD4BF))
            } else {
                SkyQuad(Color(0xFFD5F7F3), Color(0xFFE6FFFA), Color(0xFFF4FCFA), Color(0xFFFFFFFF), Color(0x552DD4BF))
            }
            timeOfDay == HeroTimeOfDay.NIGHT || (darkTheme && timeOfDay == HeroTimeOfDay.NOON) -> SkyQuad(
                Color(0xFF0C142B), Color(0xFF162447), Color(0xFF24345C), Color(0xFFF8FAFC), Color(0x3893C5FD)
            )
            timeOfDay == HeroTimeOfDay.DAWN -> if (darkTheme) {
                SkyQuad(Color(0xFF23182B), Color(0xFF3A2434), Color(0xFF4D2E2A), Color(0xFFFDBA74), Color(0x40FB923C))
            } else {
                SkyQuad(Color(0xFFFDE6D8), Color(0xFFFFF0DD), Color(0xFFFFF8EE), Color(0xFFFFEDD5), Color(0x66FB923C))
            }
            timeOfDay == HeroTimeOfDay.GOLDEN_HOUR -> if (darkTheme) {
                SkyQuad(Color(0xFF1E1728), Color(0xFF39231B), Color(0xFF4C2C18), Color(0xFFFBBF24), Color(0x4DF59E0B))
            } else {
                SkyQuad(Color(0xFFFEE5BE), Color(0xFFFFD6A8), Color(0xFFFFF3DF), Color(0xFFFEF08A), Color(0x70F59E0B))
            }
            else -> { // Daylight NOON
                SkyQuad(Color(0xFFDDF3FD), Color(0xFFEBF9FF), Color(0xFFFBF8F2), Color(0xFFFFFBEB), Color(0x70FBBF24))
            }
        }

        val cloudBase = if (darkTheme || timeOfDay == HeroTimeOfDay.NIGHT) {
            Color(0xFFCBD5E1)
        } else {
            Color(0xFFFFFFFF)
        }

        val foliageA: Color
        val foliageB: Color
        when {
            isPrison -> {
                foliageA = Color(0xFF64748B).copy(alpha = 0.25f)
                foliageB = Color(0xFF475569).copy(alpha = 0.30f)
            }
            season == HeroSeason.AUTUMN -> {
                foliageA = if (darkTheme) Color(0xFFB45309).copy(alpha = 0.45f) else Color(0xFFD97706).copy(alpha = 0.48f)
                foliageB = if (darkTheme) Color(0xFF9A3412).copy(alpha = 0.40f) else Color(0xFFEA580C).copy(alpha = 0.40f)
            }
            season == HeroSeason.WINTER -> {
                foliageA = if (darkTheme) Color(0xFF475569).copy(alpha = 0.48f) else Color(0xFF94A3B8).copy(alpha = 0.48f)
                foliageB = if (darkTheme) Color(0xFF64748B).copy(alpha = 0.36f) else Color(0xFFCBD5E1).copy(alpha = 0.65f)
            }
            season == HeroSeason.SPRING && vegetation == VegetationStyle.CHERRY_PINE -> {
                foliageA = if (darkTheme) Color(0xFFBE185D).copy(alpha = 0.44f) else Color(0xFFF472B6).copy(alpha = 0.48f)
                foliageB = if (darkTheme) Color(0xFF15803D).copy(alpha = 0.40f) else Color(0xFF22C55E).copy(alpha = 0.36f)
            }
            season == HeroSeason.DRY -> {
                foliageA = if (darkTheme) Color(0xFF65A30D).copy(alpha = 0.36f) else Color(0xFF84CC16).copy(alpha = 0.42f)
                foliageB = if (darkTheme) Color(0xFFA16207).copy(alpha = 0.38f) else Color(0xFFCA8A04).copy(alpha = 0.36f)
            }
            else -> { // WET / SUMMER / SPRING green
                foliageA = if (darkTheme) Color(0xFF15803D).copy(alpha = 0.48f) else Color(0xFF16A34A).copy(alpha = 0.42f)
                foliageB = if (darkTheme) Color(0xFF047857).copy(alpha = 0.44f) else Color(0xFF0D9488).copy(alpha = 0.36f)
            }
        }

        val groundTop = when {
            isPrison -> if (darkTheme) Color(0xFF1E242E) else Color(0xFFCBD5E1)
            isHospital -> if (darkTheme) Color(0xFF102A28) else Color(0xFFE0F2FE)
            season == HeroSeason.WINTER -> if (darkTheme) Color(0xFF27313E) else Color(0xFFE2E8F0)
            season == HeroSeason.DRY -> if (darkTheme) Color(0xFF2F281B) else Color(0xFFE7DEC8)
            season == HeroSeason.AUTUMN -> if (darkTheme) Color(0xFF2C2118) else Color(0xFFEAD7BF)
            else -> if (darkTheme) Color(0xFF192820) else Color(0xFFD7ECD5)
        }
        val groundBottom = if (darkTheme) Color(0xFF141210) else Color(0xFFFBF8F2)

        val skylineFar = when {
            isPrison -> if (darkTheme) Color(0xFF334155).copy(alpha = 0.55f) else Color(0xFF64748B).copy(alpha = 0.35f)
            darkTheme || timeOfDay == HeroTimeOfDay.NIGHT -> Color(0xFF1E293B).copy(alpha = 0.65f)
            else -> Color(0xFF334155).copy(alpha = 0.18f)
        }
        val skylineAccent = when {
            isPrison -> Color(0xFF94A3B8).copy(alpha = 0.42f)
            timeOfDay == HeroTimeOfDay.GOLDEN_HOUR -> Color(0xFFD97706).copy(alpha = if (darkTheme) 0.42f else 0.32f)
            darkTheme || timeOfDay == HeroTimeOfDay.NIGHT -> Color(0xFF38BDF8).copy(alpha = 0.32f)
            else -> Color(0xFF0F766E).copy(alpha = 0.24f)
        }

        val weatherParticle = when (season) {
            HeroSeason.WET, HeroSeason.AUTUMN -> if (darkTheme) Color(0xFF93C5FD) else Color(0xFF0284C7)
            HeroSeason.WINTER -> Color(0xFFFFFFFF)
            else -> if (darkTheme) Color(0xFFFDE68A) else Color(0xFFD97706)
        }

        val ambientTint = when {
            lowHealthFactor > 0.05f -> Color(0xFF64748B).copy(alpha = 0.14f * lowHealthFactor)
            isPrison -> Color(0xFF475569).copy(alpha = 0.14f)
            isHospital -> Color(0xFF2DD4BF).copy(alpha = 0.10f)
            timeOfDay == HeroTimeOfDay.NIGHT -> Color(0xFF1E3A8A).copy(alpha = 0.12f)
            timeOfDay == HeroTimeOfDay.GOLDEN_HOUR -> Color(0xFFF59E0B).copy(alpha = 0.11f)
            timeOfDay == HeroTimeOfDay.DAWN -> Color(0xFFFB923C).copy(alpha = 0.09f)
            else -> Color(0xFFFEF3C7).copy(alpha = 0.06f)
        }

        val washDesat = Color(0xFF6B7280)
        val desatMix = lowHealthFactor * 0.45f
        val skyTop = androidx.compose.ui.graphics.lerp(skyTopRaw, washDesat, desatMix)
        val skyMid = androidx.compose.ui.graphics.lerp(skyMidRaw, washDesat, desatMix)
        val skyHorizon = androidx.compose.ui.graphics.lerp(skyHorizonRaw, washDesat, desatMix)

        return HeroScenePalette(
            skyTop = skyTop,
            skyMid = skyMid,
            skyHorizon = skyHorizon,
            celestialCore = celCore,
            celestialHalo = celHalo,
            cloudFar = cloudBase.copy(alpha = if (darkTheme) 0.14f else 0.42f),
            cloudMid = cloudBase.copy(alpha = if (darkTheme) 0.18f else 0.58f),
            cloudNear = cloudBase.copy(alpha = if (darkTheme) 0.22f else 0.72f),
            skylineFar = skylineFar,
            skylineAccent = skylineAccent,
            foliagePrimary = foliageA,
            foliageSecondary = foliageB,
            propPrimary = if (darkTheme) Color(0xFFCBD5E1).copy(alpha = 0.36f) else Color(0xFF1E293B).copy(alpha = 0.26f),
            propSecondary = if (darkTheme) Color(0xFF64748B).copy(alpha = 0.45f) else Color(0xFF475569).copy(alpha = 0.20f),
            propHighlight = celCore.copy(alpha = 0.55f),
            groundTop = groundTop,
            groundBottom = groundBottom,
            weatherParticle = weatherParticle,
            avatarShadow = Color.Black.copy(alpha = if (darkTheme) 0.42f else 0.20f),
            ambientPortraitTint = ambientTint,
            lowHealthVignette = Color(0xFF7F1D1D).copy(alpha = 0.38f * lowHealthFactor)
        )
    }

    private data class SkyQuad(
        val top: Color,
        val mid: Color,
        val horizon: Color,
        val core: Color,
        val halo: Color
    )
}

/** Economic prestige band driving [com.maisha.game.ui.illustrations.IllustratedAssetPlate] borders & finish. */
enum class AssetTierBand {
    BASIC,
    STANDARD,
    PREMIUM,
    LUXURY
}

/** Palette swatches and structural tones for procedural Asset Vector Library (Prompt 34). */
object AssetPaintPalettes {
    data class PaintSwatch(
        val nameKey: String,
        val bodyLight: Color,
        val bodyDark: Color,
        val outline: Color,
        val accentTrim: Color
    )

    val swatches: List<PaintSwatch> = listOf(
        PaintSwatch("sapphire", Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFF1E3A8A), Color(0xFF93C5FD)),
        PaintSwatch("emerald", Color(0xFF10B981), Color(0xFF047857), Color(0xFF064E3B), Color(0xFF6EE7B7)),
        PaintSwatch("crimson", Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFF7F1D1D), Color(0xFFFCA5A5)),
        PaintSwatch("pearl", Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155), Color(0xFFFFFFFF)),
        PaintSwatch("terracotta", Color(0xFFEA580C), Color(0xFF9A3412), Color(0xFF431407), Color(0xFFFDBA74)),
        PaintSwatch("ochre", Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFF78350F), Color(0xFFFDE68A)),
        PaintSwatch("obsidian", Color(0xFF475569), Color(0xFF1E293B), Color(0xFF090D16), Color(0xFF94A3B8)),
        PaintSwatch("ivory", Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF713F12), Color(0xFFFFFBEB))
    )

    fun swatchFor(index: Int): PaintSwatch {
        val safe = ((index % swatches.size) + swatches.size) % swatches.size
        return swatches[safe]
    }

    val GlassLightTop = Color(0xFFBAE6FD)
    val GlassLightBottom = Color(0xFF38BDF8)
    val GlassDarkTop = Color(0xFF1E3A8A)
    val GlassDarkBottom = Color(0xFF0F172A)
    val WarmWindowGlow = Color(0xFFFDE68A)
    val TireRubber = Color(0xFF1E293B)
    val AlloyRim = Color(0xFFCBD5E1)
    val RoofSlateTop = Color(0xFF64748B)
    val RoofSlateBottom = Color(0xFF334155)
    val RoofTileTop = Color(0xFFC2410C)
    val RoofTileBottom = Color(0xFF7C2D12)
    val WoodTimber = Color(0xFF92400E)
    val WoodTimberDark = Color(0xFF451A03)
    val TurfLight = Color(0xFF86EFAC).copy(alpha = 0.35f)
    val TurfDark = Color(0xFF065F46).copy(alpha = 0.35f)
    val SeaWaterTop = Color(0xFF38BDF8).copy(alpha = 0.45f)
    val SeaWaterBottom = Color(0xFF0284C7).copy(alpha = 0.65f)
    val DustSmudge = Color(0xFF92400E).copy(alpha = 0.32f)
    val ScratchDark = Color(0xFF1E293B).copy(alpha = 0.45f)
    val TransitDanfoYellow = Color(0xFFFACC15)
    val TransitDanfoDark = Color(0xFFCA8A04)
    val TransitLondonRed = Color(0xFFDC2626)
    val TransitLondonDark = Color(0xFF991B1B)
    val TransitRailSilver = Color(0xFFE2E8F0)
    val TransitRailBlue = Color(0xFF0284C7)

    fun floorPlateColors(band: AssetTierBand, darkTheme: Boolean): Pair<Color, Color> = when (band) {
        AssetTierBand.BASIC -> if (darkTheme) Color(0xFF232730) to Color(0xFF171A21) else Color(0xFFF1F5F9) to Color(0xFFE2E8F0)
        AssetTierBand.STANDARD -> if (darkTheme) Color(0xFF1B2B3A) to Color(0xFF121E29) else Color(0xFFE0F2FE) to Color(0xFFBAE6FD)
        AssetTierBand.PREMIUM -> if (darkTheme) Color(0xFF183029) to Color(0xFF10211C) else Color(0xFFD1FAE5) to Color(0xFFA7F3D0)
        AssetTierBand.LUXURY -> if (darkTheme) Color(0xFF332613) to Color(0xFF1F170B) else Color(0xFFFEF3C7) to Color(0xFFFDE68A)
    }

    fun tierBorderColor(band: AssetTierBand, darkTheme: Boolean): Color = when (band) {
        AssetTierBand.BASIC -> if (darkTheme) Color(0xFF475569) else Color(0xFF94A3B8)
        AssetTierBand.STANDARD -> if (darkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
        AssetTierBand.PREMIUM -> if (darkTheme) Color(0xFF34D399) else Color(0xFF059669)
        AssetTierBand.LUXURY -> if (darkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
    }
}

/** Palette ramps, architectural fills, prop inks, and mood grading washes for Prompt 36 Story Scenes v2. */
object StorySceneComposerPalettes {
    fun skyRamp(timeIndex: Int, darkTheme: Boolean): List<Color> = when (timeIndex) {
        // DAWN
        0 -> if (darkTheme) {
            listOf(Color(0xFF1E1B3A), Color(0xFF4C1D42), Color(0xFF7C3A30))
        } else {
            listOf(Color(0xFFFDE68A), Color(0xFFFCA5A5), Color(0xFFE0E7FF))
        }
        // MORNING
        1 -> if (darkTheme) {
            listOf(Color(0xFF0F2942), Color(0xFF1E3A5F), Color(0xFF2B4C70))
        } else {
            listOf(Color(0xFFBAE6FD), Color(0xFFE0F2FE), Color(0xFFFEF3C7))
        }
        // AFTERNOON
        2 -> if (darkTheme) {
            listOf(Color(0xFF132238), Color(0xFF1E304A), Color(0xFF2B3A52))
        } else {
            listOf(Color(0xFF7DD3FC), Color(0xFFBAE6FD), Color(0xFFFDE68A))
        }
        // DUSK
        3 -> if (darkTheme) {
            listOf(Color(0xFF1B1438), Color(0xFF581C47), Color(0xFF9A3412))
        } else {
            listOf(Color(0xFFFDBA74), Color(0xFFF472B6), Color(0xFFA78BFA))
        }
        // NIGHT
        else -> if (darkTheme) {
            listOf(Color(0xFF070B19), Color(0xFF0F172A), Color(0xFF1E293B))
        } else {
            listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))
        }
    }

    fun wallWarm(darkTheme: Boolean) = if (darkTheme) Color(0xFF282220) else Color(0xFFFBF5EB)
    fun wallTrim(darkTheme: Boolean) = if (darkTheme) Color(0xFF3F3530) else Color(0xFFE6D7C3)
    fun wallCool(darkTheme: Boolean) = if (darkTheme) Color(0xFF1B2432) else Color(0xFFEAF2F8)
    fun wallClinical(darkTheme: Boolean) = if (darkTheme) Color(0xFF14282A) else Color(0xFFE6FAF8)
    fun wallConcrete(darkTheme: Boolean) = if (darkTheme) Color(0xFF22272F) else Color(0xFFCBD5E1)
    fun wallStage(darkTheme: Boolean) = if (darkTheme) Color(0xFF1B1124) else Color(0xFF311B3D)
    fun floorWood(darkTheme: Boolean) = if (darkTheme) Color(0xFF332318) else Color(0xFFC2956B)
    fun floorTileLight(darkTheme: Boolean) = if (darkTheme) Color(0xFF1F2937) else Color(0xFFE2E8F0)
    fun floorTileAlt(darkTheme: Boolean) = if (darkTheme) Color(0xFF161E2B) else Color(0xFFCBD5E1)
    fun woodDark(darkTheme: Boolean) = if (darkTheme) Color(0xFF5C3820) else Color(0xFF78350F)
    fun woodLight(darkTheme: Boolean) = if (darkTheme) Color(0xFF7C4A2B) else Color(0xFFB45309)
    fun chalkboard(darkTheme: Boolean) = if (darkTheme) Color(0xFF132E24) else Color(0xFF16523C)
    fun medicalTeal(darkTheme: Boolean) = if (darkTheme) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    fun brassGold(darkTheme: Boolean) = if (darkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
    fun coralAwning(darkTheme: Boolean) = if (darkTheme) Color(0xFFB91C1C) else Color(0xFFEF4444)
    fun indigoPanel(darkTheme: Boolean) = if (darkTheme) Color(0xFF312E81) else Color(0xFF4F46E5)
    val neonAmber = Color(0xFFF59E0B)
    val neonCyan = Color(0xFF22D3EE)
    val neonRose = Color(0xFFF43F5E)
    val creamHighlight = Color(0xFFFEF3C7)
    fun grassGreen(darkTheme: Boolean) = if (darkTheme) Color(0xFF1D4029) else Color(0xFF4ADE80)
    fun hillGreen(darkTheme: Boolean) = if (darkTheme) Color(0xFF163020) else Color(0xFF86EFAC)
    fun asphalt(darkTheme: Boolean) = if (darkTheme) Color(0xFF161922) else Color(0xFF475569)
    fun soilBrown(darkTheme: Boolean) = if (darkTheme) Color(0xFF452815) else Color(0xFF92400E)
    fun oceanWater(darkTheme: Boolean) = if (darkTheme) Color(0xFF0C4A6E) else Color(0xFF0EA5E9)
    fun beachSand(darkTheme: Boolean) = if (darkTheme) Color(0xFF57472C) else Color(0xFFFDE68A)
    fun metalSteel(darkTheme: Boolean) = if (darkTheme) Color(0xFF475569) else Color(0xFF94A3B8)
    fun curtainVelvet(darkTheme: Boolean) = if (darkTheme) Color(0xFF7F1D1D) else Color(0xFF991B1B)
    val phoneBezel = Color(0xFF1E293B)
    val phoneScreen = Color(0xFFECFDF5)
    val phoneScreenInk = Color(0xFF065F46)
    fun npcSilhouette(darkTheme: Boolean) = if (darkTheme) Color(0xFF090D16).copy(alpha = 0.58f) else Color(0xFF1E293B).copy(alpha = 0.28f)

    fun moodOverlayColor(moodIndex: Int, darkTheme: Boolean): Color = when (moodIndex) {
        // WARM_JOY
        0 -> Color(0xFFF59E0B).copy(alpha = if (darkTheme) 0.14f else 0.16f)
        // COOL_FEAR
        1 -> Color(0xFF1D4ED8).copy(alpha = if (darkTheme) 0.24f else 0.18f)
        // SEPIA_MEMORY
        2 -> Color(0xFF92400E).copy(alpha = if (darkTheme) 0.22f else 0.20f)
        // CRISP_FOCUS
        3 -> Color(0xFF0284C7).copy(alpha = if (darkTheme) 0.10f else 0.08f)
        // TENSE_NOIR
        else -> Color(0xFF0F172A).copy(alpha = if (darkTheme) 0.30f else 0.24f)
    }

    /** 5x4 color matrix rows for mood grading via ColorFilter.colorMatrix. */
    fun moodColorMatrixValues(moodIndex: Int): FloatArray = when (moodIndex) {
        // WARM_JOY: golden saturation bump
        0 -> floatArrayOf(
            1.08f, 0.03f, 0f, 0f, 8f,
            0.02f, 1.03f, 0f, 0f, 4f,
            0f, 0f, 0.90f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
        // COOL_FEAR: desaturated blue steel
        1 -> floatArrayOf(
            0.82f, 0.05f, 0.05f, 0f, -8f,
            0.04f, 0.92f, 0.06f, 0f, -2f,
            0.06f, 0.08f, 1.12f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
        // SEPIA_MEMORY: authentic vintage amber sepia blend
        2 -> floatArrayOf(
            0.76f, 0.32f, 0.10f, 0f, 12f,
            0.22f, 0.68f, 0.08f, 0f, 4f,
            0.10f, 0.24f, 0.56f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
        // CRISP_FOCUS: clean balanced clarity
        3 -> floatArrayOf(
            1.02f, 0f, 0f, 0f, 2f,
            0f, 1.02f, 0f, 0f, 2f,
            0f, 0f, 1.04f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f
        )
        // TENSE_NOIR: high-contrast twilight
        else -> floatArrayOf(
            0.90f, 0.05f, 0.05f, 0f, -12f,
            0.04f, 0.88f, 0.05f, 0f, -10f,
            0.05f, 0.05f, 0.96f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        )
    }
}

/** Outfits, country school uniforms, unlocked background plates & frames for Prompt 32. */
object AvatarWardrobePalettes {
    data class UniformScheme(
        val tunic: Color,
        val collar: Color,
        val tie: Color
    )

    fun countryUniform(countryCode: String): UniformScheme = when (countryCode.uppercase()) {
        "KE" -> UniformScheme(Color(0xFF1E3A8A), Color(0xFFFFFFFF), Color(0xFFDC2626))
        "JP" -> UniformScheme(Color(0xFF0F172A), Color(0xFFF8FAFC), Color(0xFFB91C1C))
        "GB", "ZA", "IN" -> UniformScheme(Color(0xFF064E3B), Color(0xFFF8FAFC), Color(0xFFFBBF24))
        "NG", "EG" -> UniformScheme(Color(0xFF1D4ED8), Color(0xFFF1F5F9), Color(0xFF059669))
        "BR", "MX", "PH", "ID" -> UniformScheme(Color(0xFF0F766E), Color(0xFFFEF3C7), Color(0xFFEA580C))
        else -> UniformScheme(Color(0xFF334155), Color(0xFFF8FAFC), Color(0xFF2563EB))
    }

    val SuitCharcoal = Color(0xFF1E293B)
    val SuitShirt = Color(0xFFF8FAFC)
    val SuitTie = Color(0xFFB91C1C)
    val ScrubsTeal = Color(0xFF0D9488)
    val ScrubsTrim = Color(0xFF99F6E4)
    val HiVisAmber = Color(0xFFFACC15)
    val HiVisStripe = Color(0xFFE2E8F0)
    val ApronCream = Color(0xFFFAF5EC)
    val ApronUnder = Color(0xFF7C2D12)
    val GraduationBlack = Color(0xFF111827)
    val GraduationGold = Color(0xFFF59E0B)
    val WeddingIvory = Color(0xFFFFFBEB)
    val WeddingAccent = Color(0xFFF472B6)
    val PrisonOrange = Color(0xFFEA580C)
    val PrisonStripe = Color(0xFF431407)
    val CardiganHeather = Color(0xFF78350F)
    val CardiganShirt = Color(0xFFFDE68A)

    fun plateColors(plateId: String?): Pair<Color, Color>? = when (plateId) {
        "plate_bronze", "frame_bronze" -> Color(0xFFFAF1E4) to Color(0xFFD9B282)
        "plate_silver", "frame_silver" -> Color(0xFFF1F5F9) to Color(0xFFCBD5E1)
        "plate_gold", "frame_gold" -> Color(0xFFFFFBEB) to Color(0xFFFDE68A)
        "plate_laurel", "frame_laurel" -> Color(0xFFECFDF5) to Color(0xFFA7F3D0)
        "plate_dynasty", "frame_family_crest", "frame_jade_dynasty" -> Color(0xFFF5F3FF) to Color(0xFFDDD6FE)
        else -> null
    }
}

/** Layered metallic medal, Dynasty laurel, and foil shimmer tokens for Prompt 38. */
object MedalPalettes {
    data class MedalPalette(
        val rimDark: Color,
        val rimMid: Color,
        val rimHighlight: Color,
        val faceLight: Color,
        val faceDark: Color,
        val glyphTint: Color,
        val ribbonPrimary: Color,
        val ribbonEdge: Color,
        val laurelTint: Color
    )

    val Bronze = MedalPalette(
        rimDark = Color(0xFF7C3F19),
        rimMid = Color(0xFFB46331),
        rimHighlight = Color(0xFFE7AD82),
        faceLight = Color(0xFFD99564),
        faceDark = Color(0xFF8C4820),
        glyphTint = Color(0xFF431E09),
        ribbonPrimary = Color(0xFF991B1B),
        ribbonEdge = Color(0xFFF59E0B),
        laurelTint = Color(0xFFB46331)
    )

    val Silver = MedalPalette(
        rimDark = Color(0xFF475569),
        rimMid = Color(0xFF94A3B8),
        rimHighlight = Color(0xFFF8FAFC),
        faceLight = Color(0xFFE2E8F0),
        faceDark = Color(0xFF64748B),
        glyphTint = Color(0xFF1E293B),
        ribbonPrimary = Color(0xFF1D4ED8),
        ribbonEdge = Color(0xFFE2E8F0),
        laurelTint = Color(0xFF94A3B8)
    )

    val Gold = MedalPalette(
        rimDark = Color(0xFF92400E),
        rimMid = Color(0xFFF59E0B),
        rimHighlight = Color(0xFFFEF08A),
        faceLight = Color(0xFFFDE047),
        faceDark = Color(0xFFD97706),
        glyphTint = Color(0xFF451A03),
        ribbonPrimary = Color(0xFFB91C1C),
        ribbonEdge = Color(0xFFFEF08A),
        laurelTint = Color(0xFFFACC15)
    )

    val Platinum = MedalPalette(
        rimDark = Color(0xFF0F766E),
        rimMid = Color(0xFF5EEAD4),
        rimHighlight = Color(0xFFF0FDFA),
        faceLight = Color(0xFFCCFBF1),
        faceDark = Color(0xFF0D9488),
        glyphTint = Color(0xFF134E4A),
        ribbonPrimary = Color(0xFF0F172A),
        ribbonEdge = Color(0xFF5EEAD4),
        laurelTint = Color(0xFF99F6E4)
    )

    val Dynasty = MedalPalette(
        rimDark = Color(0xFF5B21B6),
        rimMid = Color(0xFFF59E0B),
        rimHighlight = Color(0xFFFFFBEB),
        faceLight = Color(0xFFFEF3C7),
        faceDark = Color(0xFFB45309),
        glyphTint = Color(0xFF4C1D95),
        ribbonPrimary = Color(0xFF6D28D9),
        ribbonEdge = Color(0xFFFCD34D),
        laurelTint = Color(0xFFFBBF24)
    )

    val SilhouetteLightFill = Color(0xFFD6D3CD)
    val SilhouetteDarkFill = Color(0xFF2B2D36)
    val SilhouetteLightStroke = Color(0xFF9C968E)
    val SilhouetteDarkStroke = Color(0xFF525666)
    val SpecularHighlight = Color(0xFFFFFFFF)
    val FoilGoldCore = Color(0xFFFEF3C7)
    val FoilGoldEdge = Color(0xFFF59E0B)
    val SpineShadowDark = Color(0xFF090B10)
}

/** Semantic & visual palettes for Prompt 40 People, Family Tree, Workplace, Clubs & Career Road. */
object PeopleCareerVisualPalettes {
    val HeirCrownGold = Color(0xFFF59E0B)
    val HeirCrownHighlight = Color(0xFFFEF08A)
    val VineLeafLush = Color(0xFF16A34A)
    val VineLeafMid = Color(0xFF65A30D)
    val VineLeafMuted = Color(0xFF94A3B8)
    val DeceasedWreathSage = Color(0xFF64748B)
    val DeceasedWreathLeaf = Color(0xFF94A3B8)

    val CareerRoadAsphalt = Color(0xFF334155)
    val CareerRoadStripe = Color(0xFFCBD5E1)
    val SignpostWood = Color(0xFF92400E)
    val SignpostPlaque = Color(0xFFFEF3C7)

    val SchoolArchStone = Color(0xFFD6C7B2)
    val SchoolArchKeystone = Color(0xFFB45309)

    val DeskBrass = Color(0xFFD97706)
    val DeskGlow = Color(0xFFFEF08A)
    val DeskMugCeramic = Color(0xFFE2E8F0)
    val DeskBookSpine = Color(0xFF2563EB)
    val DeskLaptopSlate = Color(0xFF475569)

    val VarsityChenilleFill = Color(0xFFB91C1C)
    val VarsityChenilleBorder = Color(0xFFFDE047)
}

/** Procedural palettes for Prompt 39 Tombstone, Birth Announcement Creation & Polaroid Slot Cards. */
object MemorialAndCreationPalettes {
    val DuskSkyTopLight = Color(0xFF312E5B)
    val DuskSkyMidLight = Color(0xFF6B4E71)
    val DuskSkyHorizonLight = Color(0xFFE7A17A)
    val DuskSkyTopDark = Color(0xFF13152A)
    val DuskSkyMidDark = Color(0xFF281F3D)
    val DuskSkyHorizonDark = Color(0xFF5C3A47)

    val StoneSurfaceLight = Color(0xFFE4E0D8)
    val StoneSurfaceDark = Color(0xFF2E3138)
    val StoneCrackLight = Color(0xFF7D7870)
    val StoneCrackDark = Color(0xFF14161A)
    val StoneBevelHighlight = Color(0xFFFFFFFF)
    val StoneChiselShadow = Color(0xFF1F2329)

    val MossDeep = Color(0xFF2D5A36)
    val MossFresh = Color(0xFF4F8A49)
    val MossTip = Color(0xFF84B56C)

    val MemorialGrassDeep = Color(0xFF2F5E38)
    val MemorialGrassBlade = Color(0xFF4E8C54)
    val MemorialPetalRose = Color(0xFFF472B6)
    val MemorialPetalLavender = Color(0xFFA78BFA)
    val MemorialPetalGold = Color(0xFFFBBF24)

    val CandleWaxLight = Color(0xFFFDF7EC)
    val CandleWaxDark = Color(0xFFD6CFC2)
    val CandleFlameOuter = Color(0xFFF97316)
    val CandleFlameCore = Color(0xFFFEF08A)
    val FireflyGlow = Color(0xFFFDE047)

    val WristbandTeal = Color(0xFF0F766E)
    val WristbandInk = Color(0xFFFFFFFF)
    val BirthStampInk = Color(0xFFB91C1C)
    val BlanketWeaveTint = Color(0xFF7DD3FC)

    val PolaroidPaperLight = Color(0xFFFAF7F0)
    val PolaroidPaperDark = Color(0xFF23252C)
    val PolaroidTapeAmber = Color(0xFFEAB308)
    val DeceasedRibbonBlack = Color(0xFF18181B)
    val DeceasedRibbonEdge = Color(0xFF52525B)
}

/** Sunbird mascot Jua palette (East-African Scarlet/Gold-chested sunbird motif). */
object JuaMascotPalettes {
    val FeatherTeal = Color(0xFF0F766E)
    val FeatherEmerald = Color(0xFF10B981)
    val WingSlate = Color(0xFF1E293B)
    val ChestGold = Color(0xFFF59E0B)
    val ChestHighlight = Color(0xFFFDE047)
    val BellyWarm = Color(0xFFFEF3C7)
    val BeakDark = Color(0xFF334155)
    val CheekBlush = Color(0xFFFB7185)
    val SparkleGold = Color(0xFFFACC15)
    val ThoughtCloud = Color(0xFF94A3B8)
    val DropBlue = Color(0xFF38BDF8)
    val WhiteHighlight = Color(0xFFFFFFFF)
}

/** Prompt 42 navigation chrome palette (Year Ring, top bar glass gloss & coin gain sparkles). */
object NavChromePalettes {
    val YearRingTrackLight = Color(0xFFE7E2D8)
    val YearRingTrackDark = Color(0xFF31343D)
    val YearRingCompleteGold = Color(0xFFF59E0B)
    val CoinSparkleGold = Color(0xFFF59E0B)
    val CoinSparkleHighlight = Color(0xFFFEF08A)
    val TopBarGlossLight = Color(0x73FFFFFF)
    val TopBarGlossDark = Color(0x28FFFFFF)
}

/** Money-delta accents for the always-dark outcome toast (readable on both ink and elevated surfaces). */
object OutcomeBannerPalette {
    val Gain = Color(0xFF6EE7B7)
    val Loss = Color(0xFFFCA5A5)
}

