package com.maisha.game.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Verifies WCAG 2.1 contrast invariants across both Light and Dark [MaishaKitTokens]
 * and enforces the Prompt 2 token hygiene guarantees:
 * - No legacy backwards-named aliases anywhere in `src/main/java`.
 * - No hardcoded `Color(0x...)` literals outside `ui/theme/`.
 */
class ContrastAndTokenAuditTest {

    @Test
    fun lightAndDarkTokens_passWcagContrastForEveryInkAndAccentPair() {
        val failures = mutableListOf<String>()
        listOf("Light" to LightMaishaKitTokens, "Dark" to DarkMaishaKitTokens).forEach { (themeName, tokens) ->
            val surfaces = listOf(
                "canvas" to tokens.canvas,
                "surface" to tokens.surface,
                "surfaceElevated" to tokens.surfaceElevated,
                "surfaceSunken" to tokens.surfaceSunken
            )
            val inks = listOf(
                "inkPrimary" to tokens.inkPrimary,
                "inkSecondary" to tokens.inkSecondary,
                "inkTertiary" to tokens.inkTertiary
            )
            for ((inkName, ink) in inks) {
                for ((surfName, surf) in surfaces) {
                    val ratio = contrastRatio(ink, surf)
                    val required = if (inkName == "inkPrimary" && surfName == "canvas") 7.0 else 4.5
                    if (ratio < required) {
                        failures += "$themeName $inkName on $surfName = ${"%.2f".format(ratio)} (required >= $required)"
                    }
                }
            }

            val tones = listOf(
                "neutral" to tokens.neutral,
                "brand" to tokens.brand,
                "positive" to tokens.positive,
                "warning" to tokens.warning,
                "danger" to tokens.danger,
                "info" to tokens.info,
                "muted" to tokens.muted,
                "warm" to tokens.warm
            )
            for ((toneName, tone) in tones) {
                val containerRatio = contrastRatio(tone.onContainer, tone.container)
                if (containerRatio < 4.5) {
                    failures += "$themeName $toneName.onContainer on container = ${"%.2f".format(containerRatio)} (required >= 4.5)"
                }
                val accentRatio = contrastRatio(tone.onAccent, tone.accent)
                if (accentRatio < 4.5) {
                    failures += "$themeName $toneName.onAccent on accent = ${"%.2f".format(accentRatio)} (required >= 4.5)"
                }
            }

            val pastels = listOf(
                "mint" to tokens.pastels.mint,
                "honey" to tokens.pastels.honey,
                "azure" to tokens.pastels.azure,
                "rose" to tokens.pastels.rose,
                "lavender" to tokens.pastels.lavender,
                "coral" to tokens.pastels.coral,
                "teal" to tokens.pastels.teal
            )
            for ((pastelName, pastel) in pastels) {
                val ratio = contrastRatio(pastel.onContainer, pastel.container)
                if (ratio < 4.5) {
                    failures += "$themeName pastel.$pastelName.onContainer on container = ${"%.2f".format(ratio)} (required >= 4.5)"
                }
            }
        }
        assertTrue(
            "WCAG contrast failures:\n${failures.joinToString("\n")}",
            failures.isEmpty()
        )
    }

    @Test
    fun sourceTree_hasNoLegacyColorAliasesOrColorLiteralsOutsideTheme() {
        val mainJavaDir = File("src/main/java/com/maisha/game").let {
            if (it.exists()) it else File("app/src/main/java/com/maisha/game")
        }
        assertTrue("Expected main source dir at ${mainJavaDir.absolutePath}", mainJavaDir.isDirectory)

        val legacyRegex = Regex(
            """\b(ObsidianBg|SlateNavyCard|SlateNavyElevated|SlateNavyMuted|OffWhitePrimary|SteelSecondary|SteelTertiary|NavyDeep|NavySurface|NavyElevated|NavyMid|DeepSlate|DeepSlateCard|PaperWhite|CreamBg|CreamMuted|SurfaceMuted|HairlineBorder|BorderCardSlate|SlateDivider|DividerDark|OutlineInk|HairlineSoft|LifeGreen|LifeGreenPressed|LifeGreenSoft|GoldAccent|GoldMuted|CoralNegative|TextPrimary|TextSecondary|TextMuted|SuccessGreen|AccentPink|TealLight|HeroForestStart|HeroForestEnd|HeroGoldBadge|CardMintBg|CardMintBorder|CardHoneyBg|CardHoneyBorder|CardAzureBg|CardAzureBorder|CardRoseBg|CardRoseBorder|CardLavenderBg|CardLavenderBorder|CardCoralBg|CardCoralBorder|CardTealBg|CardTealBorder)\b"""
        )
        val hexLiteralRegex = Regex("""Color\(0x""")
        val legacyHits = mutableListOf<String>()
        val hexHits = mutableListOf<String>()

        mainJavaDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val isThemeFile = file.parentFile?.name == "theme"
                file.readLines().forEachIndexed { idx, rawLine ->
                    val trimmed = rawLine.trim()
                    if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
                    val codeOnly = rawLine.substringBefore("//")
                    if (legacyRegex.containsMatchIn(codeOnly)) {
                        legacyHits += "${file.name}:${idx + 1}: $trimmed"
                    }
                    if (!isThemeFile && hexLiteralRegex.containsMatchIn(codeOnly)) {
                        hexHits += "${file.name}:${idx + 1}: $trimmed"
                    }
                }
            }

        assertTrue(
            "Legacy color aliases still referenced:\n${legacyHits.joinToString("\n")}",
            legacyHits.isEmpty()
        )
        assertTrue(
            "Hardcoded Color(0x...) literals found outside ui/theme/:\n${hexHits.joinToString("\n")}",
            hexHits.isEmpty()
        )
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val brighter = max(l1, l2)
        val darker = min(l1, l2)
        return (brighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }
}
