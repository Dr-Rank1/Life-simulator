package com.maisha.game.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Non-composable semantic accent constants for stat mappings and pure-Kotlin/unit-test helpers.
 * All Composable UI must read theme-aware surfaces, inks, and tones via [MaishaTheme.colors]
 * (or [MaishaKitTheme.tokens]).
 */
val EmeraldCash = LightMaishaKitTokens.positive.accent
val CrimsonDanger = LightMaishaKitTokens.danger.accent
val AmberWarning = LightMaishaKitTokens.warning.accent
val RoyalIndigo = Color(0xFF2563EB)
val TealPrimary = LightMaishaKitTokens.info.accent

// Semantic Stat Accent Constants (non-theme helpers & unit tests)
val StatHealth = LightMaishaKitTokens.stats.health
val StatHappiness = LightMaishaKitTokens.stats.happiness
val StatSmarts = LightMaishaKitTokens.stats.smarts
val StatLooks = LightMaishaKitTokens.stats.looks
val StatKarma = LightMaishaKitTokens.stats.karma
val StatMoney = EmeraldCash
val StatRelationship = LightMaishaKitTokens.stats.relationship
val StatCondition = LightMaishaKitTokens.stats.condition
val StatPerformance = LightMaishaKitTokens.stats.performance
