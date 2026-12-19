package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import com.maisha.game.R
import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.feedback.FeedbackCue
import com.maisha.game.feedback.HapticType
import com.maisha.game.feedback.SoundEffect
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalIsDarkTheme
import com.maisha.game.ui.theme.StorySceneColorPalettes
import com.maisha.game.ui.theme.Tone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The 8 canonical story scene categories mapped cleanly from [LifeEvent.tags] and choice effects.
 */
enum class StoryEventCategory(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val tone: Tone
) {
    CAREER(R.string.event_category_career, AppIcons.Career, Tone.BRAND),
    EDUCATION(R.string.event_category_education, AppIcons.Education, Tone.INFO),
    FINANCE(R.string.event_category_finance, AppIcons.Wealth, Tone.POSITIVE),
    RELATIONSHIP(R.string.event_category_relationships, AppIcons.Family, Tone.WARM),
    HEALTH(R.string.event_category_health, AppIcons.Health, Tone.DANGER),
    CRIME(R.string.event_category_crime, AppIcons.HeistMask, Tone.DANGER),
    MILESTONE(R.string.event_category_milestone, AppIcons.Achievements, Tone.WARM),
    LIFE(R.string.event_category_life, AppIcons.Sunrise, Tone.NEUTRAL)
}

/** Six distinct choice action types displayed as leading type icons on [StoryChoiceCard]. */
enum class ChoiceTypeIconKind(
    val icon: ImageVector,
    @StringRes val labelRes: Int
) {
    MONEY(AppIcons.Wealth, R.string.choice_type_money),
    PEOPLE(AppIcons.Family, R.string.choice_type_people),
    RISK(AppIcons.Dice, R.string.choice_type_risk),
    STUDY(AppIcons.Education, R.string.choice_type_study),
    WORK(AppIcons.Career, R.string.choice_type_work),
    LOVE(AppIcons.Relationship, R.string.choice_type_love)
}

/** Derives a choice's semantic [ChoiceTypeIconKind] from choice effects, label cues, event tags, and category. */
fun resolveChoiceTypeIconKind(
    choice: EventChoice,
    eventTags: List<String>,
    category: StoryEventCategory
): ChoiceTypeIconKind {
    val lower = choice.label.lowercase()
    val tagsLower = eventTags.map { it.lowercase() }
    val moneyDelta = choice.statEffects["money"] ?: 0
    val smartsDelta = choice.statEffects["smarts"] ?: 0
    val relDelta = listOf(
        choice.relationshipEffect,
        choice.familyRelationshipEffect,
        choice.childRelationshipEffect,
        choice.siblingRelationshipEffect
    ).firstOrNull { it != 0 } ?: 0

    return when {
        choice.triggersCrime != null ||
            choice.triggersExpulsion ||
            choice.triggersDropout ||
            isGambleChoice(choice) ||
            "risk" in lower ||
            "bribe" in lower ||
            "steal" in lower ||
            "snuck" in lower ||
            "sneak" in lower ||
            "fight" in lower -> ChoiceTypeIconKind.RISK

        choice.spouseRelationshipEffect != 0 ||
            "romance" in tagsLower ||
            "dating" in tagsLower ||
            "marriage" in tagsLower ||
            "kiss" in lower ||
            "date" in lower ||
            "flirt" in lower ||
            "marry" in lower ||
            "propose" in lower ||
            "love" in lower -> ChoiceTypeIconKind.LOVE

        moneyDelta != 0 ||
            choice.portfolioReturnPercent != null ||
            "invest" in lower ||
            "save" in lower ||
            "buy" in lower ||
            "loan" in lower ||
            "bank" in lower ||
            category == StoryEventCategory.FINANCE -> ChoiceTypeIconKind.MONEY

        choice.gpaEffect != 0f ||
            smartsDelta > 0 ||
            "study" in lower ||
            "exam" in lower ||
            "read" in lower ||
            "school" in lower ||
            "homework" in lower ||
            category == StoryEventCategory.EDUCATION -> ChoiceTypeIconKind.STUDY

        choice.performanceEffect != 0 ||
            "work" in lower ||
            "office" in lower ||
            "boss" in lower ||
            "overtime" in lower ||
            "apply" in lower ||
            "job" in lower ||
            category == StoryEventCategory.CAREER -> ChoiceTypeIconKind.WORK

        relDelta != 0 ||
            choice.parentalTrustEffect != 0 ||
            "friend" in lower ||
            "family" in lower ||
            "talk" in lower ||
            "visit" in lower ||
            "apolog" in lower ||
            category == StoryEventCategory.RELATIONSHIP -> ChoiceTypeIconKind.PEOPLE

        else -> ChoiceTypeIconKind.PEOPLE
    }
}

/**
 * Time-of-life atmospheric tint driving subtle sky warming/cooling on [StoryCategoryBackdropCanvas].
 */
enum class StoryLifeEra {
    CHILDHOOD,
    YOUTH,
    PRIME,
    ELDER
}

/**
 * Geometric textile/architectural vector pattern motifs keyed by country code.
 */
enum class CountryMotifStyle {
    AFRO_GEOMETRIC,
    ARABESQUE_STAR,
    SEIGAIHA_WAVES,
    LOTUS_ARCHES,
    BATIK_DIAMONDS,
    STEPPED_FRETS,
    COMPASS_MERIDIAN
}

@Immutable
internal data class ChoiceStatHint(
    val type: StatType,
    val delta: Int
)

fun resolveStoryLifeEra(age: Int): StoryLifeEra = when {
    age < 13 -> StoryLifeEra.CHILDHOOD
    age < 25 -> StoryLifeEra.YOUTH
    age < 60 -> StoryLifeEra.PRIME
    else -> StoryLifeEra.ELDER
}

fun resolveCountryMotif(countryCode: String): CountryMotifStyle = when (countryCode.uppercase()) {
    "KE", "NG", "ZA" -> CountryMotifStyle.AFRO_GEOMETRIC
    "EG" -> CountryMotifStyle.ARABESQUE_STAR
    "JP" -> CountryMotifStyle.SEIGAIHA_WAVES
    "IN" -> CountryMotifStyle.LOTUS_ARCHES
    "PH", "ID" -> CountryMotifStyle.BATIK_DIAMONDS
    "BR", "MX" -> CountryMotifStyle.STEPPED_FRETS
    else -> CountryMotifStyle.COMPASS_MERIDIAN
}

/**
 * Maps a [LifeEvent] into one of the 8 canonical [StoryEventCategory] values.
 */
fun resolveStoryEventCategory(event: LifeEvent): StoryEventCategory {
    val tags = event.tags.map { it.lowercase() }
    val hasCrimeChoice = event.choices.any { it.triggersCrime != null }
    val hasIllnessOrDoctorChoice = event.choices.any { it.triggersIllnessRoll || it.doctorCareTier != null }
    val hasRelationChoice = event.choices.any {
        it.familyRelationshipEffect != 0 ||
            it.spouseRelationshipEffect != 0 ||
            it.childRelationshipEffect != 0 ||
            it.siblingRelationshipEffect != 0
    }
    val hasMoneyChoice = event.choices.any { (it.statEffects["money"] ?: 0) != 0 || it.portfolioReturnPercent != null }

    return when {
        tags.any { it in MILESTONE_TAGS } || FlavorInterpolator.HOLIDAY_TAG in tags -> StoryEventCategory.MILESTONE
        tags.any { it in CRIME_TAGS } -> StoryEventCategory.CRIME
        tags.any { it in HEALTH_TAGS } -> StoryEventCategory.HEALTH
        tags.any { it in EDUCATION_TAGS || it.startsWith("requires_aptitude_") || it.startsWith("requires_clique_") } ->
            StoryEventCategory.EDUCATION
        tags.any { it in CAREER_TAGS } -> StoryEventCategory.CAREER
        tags.any { it in FINANCE_TAGS } -> StoryEventCategory.FINANCE
        tags.any { it in RELATIONSHIP_TAGS } -> StoryEventCategory.RELATIONSHIP
        tags.isNotEmpty() -> StoryEventCategory.LIFE
        hasCrimeChoice -> StoryEventCategory.CRIME
        hasIllnessOrDoctorChoice -> StoryEventCategory.HEALTH
        hasMoneyChoice -> StoryEventCategory.FINANCE
        hasRelationChoice -> StoryEventCategory.RELATIONSHIP
        else -> StoryEventCategory.LIFE
    }
}

/**
 * Maps each of the 8 event categories to an opening audio & haptic [FeedbackCue] for [com.maisha.game.feedback.FeedbackManager].
 */
fun feedbackCueForCategory(category: StoryEventCategory): FeedbackCue = when (category) {
    StoryEventCategory.MILESTONE -> FeedbackCue(sound = SoundEffect.ACHIEVEMENT_UNLOCK, haptic = HapticType.SUCCESS)
    StoryEventCategory.FINANCE -> FeedbackCue(sound = SoundEffect.MONEY_GAIN, haptic = HapticType.SUCCESS)
    StoryEventCategory.CAREER -> FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.LIGHT_TAP)
    StoryEventCategory.EDUCATION -> FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP)
    StoryEventCategory.RELATIONSHIP -> FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS)
    StoryEventCategory.HEALTH -> FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING)
    StoryEventCategory.CRIME -> FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.ERROR)
    StoryEventCategory.LIFE -> FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.LIGHT_TAP)
}

/**
 * Resolves the confirmation sound & haptic cue when selecting an [EventChoice].
 */
internal fun feedbackCueForChoiceOutcome(choice: EventChoice): FeedbackCue {
    val moneyDelta = choice.statEffects["money"] ?: 0
    val happinessDelta = choice.statEffects["happiness"] ?: 0
    val healthDelta = choice.statEffects["health"] ?: 0
    val isRiskyLabel = choice.triggersCrime != null ||
        choice.triggersExpulsion ||
        happinessDelta <= -5 ||
        healthDelta <= -5

    return when {
        moneyDelta > 0 -> FeedbackCue(SoundEffect.MONEY_GAIN, HapticType.SUCCESS)
        moneyDelta < 0 -> FeedbackCue(SoundEffect.PURCHASE, HapticType.LIGHT_TAP)
        happinessDelta >= 5 || healthDelta >= 5 -> FeedbackCue(SoundEffect.EVENT_POSITIVE, HapticType.SUCCESS)
        isRiskyLabel -> FeedbackCue(SoundEffect.EVENT_NEGATIVE, HapticType.WARNING)
        else -> FeedbackCue(SoundEffect.BUTTON_TAP, HapticType.LIGHT_TAP)
    }
}

internal fun isGambleChoice(choice: EventChoice): Boolean {
    if (choice.outcomes.isNotEmpty()) return true
    val lower = choice.label.lowercase()
    val explicitRefusal = "refuse to gamble" in lower || "avoid " in lower || "stay disciplined" in lower
    val keywordGamble = !explicitRefusal && (
        ("gamble" in lower) ||
            ("wager" in lower) ||
            ("bet on" in lower) ||
            ("lottery" in lower && "ticket" in lower && (choice.statEffects["money"] ?: 0) <= 0) ||
            ("roll the dice" in lower) ||
            ("try your luck" in lower) ||
            ("take a chance" in lower) ||
            ("mystery" in lower) ||
            ("double or nothing" in lower) ||
            ("spin the wheel" in lower) ||
            ("coin flip" in lower)
        )
    return keywordGamble ||
        choice.economicShift.equals("random", ignoreCase = true) ||
        (choice.triggersCrime != null && choice.statEffects.isEmpty())
}

internal fun resolveChoiceRiskLevel(choice: EventChoice): ActivityRiskLevel {
    val lower = choice.label.lowercase()
    val healthDelta = choice.statEffects["health"] ?: 0
    val happinessDelta = choice.statEffects["happiness"] ?: 0
    val karmaDelta = (choice.statEffects["karma"] ?: 0) + choice.karmaEffect
    val moneyDelta = choice.statEffects["money"] ?: 0

    return when {
        choice.triggersCrime != null ||
            "bribe" in lower ||
            "steal" in lower ||
            "heist" in lower ||
            "smuggl" in lower ||
            "embezzle" in lower -> ActivityRiskLevel.UNDERWORLD
        choice.triggersExpulsion ||
            choice.triggersDropout ||
            "fight" in lower ||
            "cheat" in lower ||
            "danger" in lower ||
            healthDelta <= -5 ||
            happinessDelta <= -6 ||
            karmaDelta <= -5 ||
            moneyDelta <= -20_000 -> ActivityRiskLevel.HIGH
        isGambleChoice(choice) ||
            choice.triggersIllnessRoll ||
            healthDelta < 0 ||
            happinessDelta in -5..-2 ||
            choice.performanceEffect < 0 ||
            choice.paroleEffect < 0 -> ActivityRiskLevel.MODERATE
        moneyDelta < 0 ||
            choice.parentalTrustEffect < 0 ||
            choice.gpaEffect < 0f -> ActivityRiskLevel.LOW
        else -> ActivityRiskLevel.SAFE
    }
}

internal fun buildNonMoneyChoiceStatHints(choice: EventChoice): List<ChoiceStatHint> {
    val hints = mutableListOf<ChoiceStatHint>()

    fun add(type: StatType, delta: Int) {
        if (delta != 0) hints += ChoiceStatHint(type = type, delta = delta)
    }

    var karmaTotal = choice.karmaEffect
    choice.statEffects.forEach { (key, delta) ->
        when (key.lowercase()) {
            "health" -> add(StatType.HEALTH, delta)
            "happiness" -> add(StatType.HAPPINESS, delta)
            "smarts" -> add(StatType.SMARTS, delta)
            "looks" -> add(StatType.LOOKS, delta)
            "karma" -> karmaTotal += delta
        }
    }
    if (karmaTotal != 0) add(StatType.KARMA, karmaTotal)

    val relDelta = listOf(
        choice.relationshipEffect,
        choice.familyRelationshipEffect,
        choice.spouseRelationshipEffect,
        choice.childRelationshipEffect,
        choice.siblingRelationshipEffect
    ).firstOrNull { it != 0 } ?: 0
    add(StatType.RELATIONSHIP, relDelta)
    add(StatType.PERFORMANCE, choice.performanceEffect)
    add(StatType.CONDITION, choice.conditionEffect)
    if (choice.followerEffect != 0) add(StatType.FOLLOWERS, choice.followerEffect)
    if (choice.gpaEffect != 0f) {
        val gpaTenths = (choice.gpaEffect * 10f).toInt()
        if (gpaTenths != 0) add(StatType.SMARTS, gpaTenths)
    }

    return hints.sortedByDescending { abs(it.delta) }.take(4)
}

/**
 * Illustrated offline Canvas backdrop for the top 40% of `StoryScene`.
 * Combines one geometric illustration per [StoryEventCategory], atmospheric tinting from
 * [StoryLifeEra], and a subtle repeating [CountryMotifStyle] textile/architectural pattern.
 *
 * All [Brush], [Path], and geometry coordinates are created inside [Modifier.drawWithCache] so
 * `onDrawBehind` executes with zero heap allocations per frame.
 */
@Composable
fun StoryCategoryBackdropCanvas(
    category: StoryEventCategory,
    age: Int,
    countryCode: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalIsDarkTheme.current
) {
    val era = resolveStoryLifeEra(age)
    val motif = resolveCountryMotif(countryCode)

    key(category, era, motif, darkTheme) {
        Spacer(
            modifier = modifier
                .clipToBounds()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val palette = StoryBackdropPalette.resolve(category, era, darkTheme)
                    val skyBrush = Brush.verticalGradient(palette.skyGradient)
                    val hazeBrush = Brush.radialGradient(
                        colors = listOf(palette.glow, Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.42f),
                        radius = (maxOf(w, h) * 0.65f).coerceAtLeast(1f)
                    )
                    val bottomScrim = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to palette.fadeTarget
                    )
                    val motifPath = buildMotifPath(motif, w, h)
                    val sceneGeometry = buildCategorySceneGeometry(category, w, h)

                    onDrawBehind {
                        drawRect(brush = skyBrush)
                        drawRect(brush = hazeBrush)
                        drawPath(path = motifPath, color = palette.motif, style = Stroke2f)
                        drawCategoryScene(sceneGeometry, palette)
                        drawRect(brush = bottomScrim)
                    }
                }
        )
    }
}

private data class StoryScenePalette(
    val skyGradient: List<Color>,
    val glow: Color,
    val motif: Color,
    val primaryShape: Color,
    val secondaryShape: Color,
    val accentStroke: Color,
    val highlightOrb: Color,
    val fadeTarget: Color
)

private object StoryBackdropPalette {
    fun resolve(category: StoryEventCategory, era: StoryLifeEra, darkTheme: Boolean): StoryScenePalette {
        val (baseTop, baseMid, accent) = when (category) {
            StoryEventCategory.CAREER -> StorySceneColorPalettes.careerTriple(darkTheme)
            StoryEventCategory.EDUCATION -> StorySceneColorPalettes.educationTriple(darkTheme)
            StoryEventCategory.FINANCE -> StorySceneColorPalettes.financeTriple(darkTheme)
            StoryEventCategory.RELATIONSHIP -> StorySceneColorPalettes.relationshipTriple(darkTheme)
            StoryEventCategory.HEALTH -> StorySceneColorPalettes.healthTriple(darkTheme)
            StoryEventCategory.CRIME -> StorySceneColorPalettes.crimeTriple(darkTheme)
            StoryEventCategory.MILESTONE -> StorySceneColorPalettes.milestoneTriple(darkTheme)
            StoryEventCategory.LIFE -> StorySceneColorPalettes.lifeTriple(darkTheme)
        }

        val eraWash = StorySceneColorPalettes.eraWash(era.ordinal, darkTheme)
        val eraFraction = when (era) {
            StoryLifeEra.CHILDHOOD -> 0.24f
            StoryLifeEra.YOUTH -> 0.20f
            StoryLifeEra.PRIME -> 0.12f
            StoryLifeEra.ELDER -> 0.28f
        }
        val baseSurface = StorySceneColorPalettes.baseSurface(darkTheme)
        val topTinted = lerp(baseTop, eraWash, eraFraction)
        val midTinted = lerp(baseMid, eraWash, eraFraction * 0.8f)

        return StoryScenePalette(
            skyGradient = listOf(topTinted, midTinted, lerp(midTinted, baseSurface, 0.45f)),
            glow = lerp(accent, eraWash, 0.35f).copy(alpha = if (darkTheme) 0.22f else 0.24f),
            motif = accent.copy(alpha = if (darkTheme) 0.14f else 0.11f),
            primaryShape = accent.copy(alpha = if (darkTheme) 0.16f else 0.14f),
            secondaryShape = accent.copy(alpha = if (darkTheme) 0.24f else 0.20f),
            accentStroke = accent.copy(alpha = if (darkTheme) 0.45f else 0.38f),
            highlightOrb = lerp(accent, Color.White, 0.35f).copy(alpha = if (darkTheme) 0.26f else 0.28f),
            fadeTarget = baseSurface
        )
    }
}

private fun buildMotifPath(motif: CountryMotifStyle, w: Float, h: Float): Path {
    val path = Path()
    val cols = 6
    val stepX = (w / cols).coerceAtLeast(36f)
    val stepY = stepX * 0.82f
    val maxRows = ((h * 0.78f) / stepY).toInt().coerceIn(2, 6)

    when (motif) {
        CountryMotifStyle.AFRO_GEOMETRIC -> {
            for (row in 0 until maxRows) {
                val y = 22f + row * stepY
                for (col in 0..cols) {
                    val x = col * stepX
                    path.moveTo(x, y)
                    path.lineTo(x + stepX * 0.5f, y - stepY * 0.36f)
                    path.lineTo(x + stepX, y)
                    path.lineTo(x + stepX * 0.5f, y + stepY * 0.36f)
                    path.close()
                }
            }
        }
        CountryMotifStyle.ARABESQUE_STAR -> {
            for (row in 0 until maxRows) {
                val cy = 32f + row * stepY
                val offset = if (row % 2 == 1) stepX * 0.5f else 0f
                for (col in 0..cols) {
                    val cx = col * stepX + offset
                    val r = stepX * 0.26f
                    path.moveTo(cx - r, cy)
                    path.lineTo(cx, cy - r)
                    path.lineTo(cx + r, cy)
                    path.lineTo(cx, cy + r)
                    path.close()
                    val rDiag = r * 0.72f
                    path.moveTo(cx - rDiag, cy - rDiag)
                    path.lineTo(cx + rDiag, cy - rDiag)
                    path.lineTo(cx + rDiag, cy + rDiag)
                    path.lineTo(cx - rDiag, cy + rDiag)
                    path.close()
                }
            }
        }
        CountryMotifStyle.SEIGAIHA_WAVES -> {
            val radius = stepX * 0.55f
            for (row in 0 until maxRows) {
                val cy = 36f + row * (stepY * 0.72f)
                val shift = if (row % 2 == 1) stepX * 0.5f else 0f
                for (col in -1..cols) {
                    val cx = col * stepX + shift
                    path.moveTo(cx - radius, cy)
                    path.quadraticTo(cx, cy - radius * 0.75f, cx + radius, cy)
                    path.moveTo(cx - radius * 0.6f, cy)
                    path.quadraticTo(cx, cy - radius * 0.45f, cx + radius * 0.6f, cy)
                }
            }
        }
        CountryMotifStyle.LOTUS_ARCHES -> {
            for (row in 0 until maxRows) {
                val baseY = 44f + row * stepY
                val shift = if (row % 2 == 1) stepX * 0.5f else 0f
                for (col in 0..cols) {
                    val cx = col * stepX + shift
                    val span = stepX * 0.46f
                    path.moveTo(cx - span, baseY)
                    path.cubicTo(
                        cx - span * 0.6f,
                        baseY - stepY * 0.52f,
                        cx + span * 0.6f,
                        baseY - stepY * 0.52f,
                        cx + span,
                        baseY
                    )
                }
            }
        }
        CountryMotifStyle.BATIK_DIAMONDS -> {
            for (i in 0..cols + 3) {
                val startX = i * stepX
                path.moveTo(startX, 0f)
                path.lineTo(startX - h * 0.5f, h * 0.85f)
                path.moveTo(startX - stepX, 0f)
                path.lineTo(startX - stepX + h * 0.5f, h * 0.85f)
            }
        }
        CountryMotifStyle.STEPPED_FRETS -> {
            for (row in 0 until maxRows) {
                val y = 28f + row * stepY
                path.moveTo(0f, y)
                for (col in 0 until cols) {
                    val x = col * stepX
                    path.lineTo(x + stepX * 0.35f, y)
                    path.lineTo(x + stepX * 0.35f, y - 12f)
                    path.lineTo(x + stepX * 0.70f, y - 12f)
                    path.lineTo(x + stepX * 0.70f, y)
                }
            }
        }
        CountryMotifStyle.COMPASS_MERIDIAN -> {
            val cy = h * 0.35f
            val cx = w * 0.82f
            for (ring in 1..4) {
                val r = ring * stepX * 0.48f
                path.moveTo(cx - r, cy)
                path.quadraticTo(cx, cy - r, cx + r, cy)
                path.quadraticTo(cx, cy + r, cx - r, cy)
            }
            for (row in 0 until maxRows) {
                val gy = 26f + row * stepY
                path.moveTo(0f, gy)
                path.lineTo(w * 0.45f, gy)
            }
        }
    }
    return path
}

private data class SceneGeometry(
    val filledPaths: List<Path> = emptyList(),
    val secondaryPaths: List<Path> = emptyList(),
    val strokePaths: List<Path> = emptyList(),
    val rects: List<Pair<Offset, Size>> = emptyList(),
    val lines: List<Pair<Offset, Offset>> = emptyList(),
    val circles: List<Pair<Offset, Float>> = emptyList()
)

private fun buildCategorySceneGeometry(
    category: StoryEventCategory,
    w: Float,
    h: Float
): SceneGeometry = when (category) {
    StoryEventCategory.CAREER -> {
        val towers = listOf(
            Offset(w * 0.04f, h * 0.46f) to Size(w * 0.14f, h * 0.54f),
            Offset(w * 0.16f, h * 0.32f) to Size(w * 0.16f, h * 0.68f),
            Offset(w * 0.34f, h * 0.52f) to Size(w * 0.15f, h * 0.48f),
            Offset(w * 0.52f, h * 0.36f) to Size(w * 0.17f, h * 0.64f),
            Offset(w * 0.71f, h * 0.48f) to Size(w * 0.14f, h * 0.52f),
            Offset(w * 0.86f, h * 0.28f) to Size(w * 0.14f, h * 0.72f)
        )
        val trend = Path().apply {
            moveTo(0f, h * 0.82f)
            lineTo(w * 0.30f, h * 0.68f)
            lineTo(w * 0.58f, h * 0.54f)
            lineTo(w, h * 0.34f)
        }
        val spires = listOf(
            Offset(w * 0.24f, h * 0.32f) to Offset(w * 0.24f, h * 0.18f),
            Offset(w * 0.93f, h * 0.28f) to Offset(w * 0.93f, h * 0.14f)
        )
        SceneGeometry(rects = towers, strokePaths = listOf(trend), lines = spires)
    }
    StoryEventCategory.EDUCATION -> {
        val pediment = Path().apply {
            moveTo(w * 0.06f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.94f, h * 0.38f)
            close()
        }
        val cap = Path().apply {
            moveTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.18f)
            lineTo(w * 0.98f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.30f)
            close()
        }
        val columns = (0..5).map { idx ->
            Offset(w * (0.14f + idx * 0.135f), h * 0.40f) to Size(10f, h * 0.58f)
        }
        SceneGeometry(filledPaths = listOf(pediment), secondaryPaths = listOf(cap), rects = columns)
    }
    StoryEventCategory.FINANCE -> {
        val coinStacks = listOf(
            Offset(w * 0.08f, h * 0.66f) to Size(w * 0.14f, h * 0.34f),
            Offset(w * 0.26f, h * 0.54f) to Size(w * 0.14f, h * 0.46f),
            Offset(w * 0.60f, h * 0.46f) to Size(w * 0.14f, h * 0.54f),
            Offset(w * 0.78f, h * 0.32f) to Size(w * 0.14f, h * 0.68f)
        )
        val arch = Path().apply {
            moveTo(w * 0.12f, h)
            cubicTo(w * 0.25f, h * 0.45f, w * 0.75f, h * 0.45f, w * 0.88f, h)
            close()
        }
        val growthLine = Path().apply {
            moveTo(0f, h * 0.85f)
            lineTo(w * 0.32f, h * 0.65f)
            lineTo(w * 0.62f, h * 0.52f)
            lineTo(w, h * 0.26f)
        }
        SceneGeometry(filledPaths = listOf(arch), rects = coinStacks, strokePaths = listOf(growthLine))
    }
    StoryEventCategory.RELATIONSHIP -> {
        val hill1 = Path().apply {
            moveTo(0f, h * 0.72f)
            cubicTo(w * 0.30f, h * 0.56f, w * 0.65f, h * 0.84f, w, h * 0.68f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val hill2 = Path().apply {
            moveTo(0f, h * 0.84f)
            cubicTo(w * 0.38f, h * 0.70f, w * 0.72f, h * 0.64f, w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val lanternOrbs = listOf(
            Offset(w * 0.20f, h * 0.34f) to h * 0.14f,
            Offset(w * 0.78f, h * 0.30f) to h * 0.18f,
            Offset(w * 0.50f, h * 0.22f) to h * 0.10f
        )
        SceneGeometry(filledPaths = listOf(hill1), secondaryPaths = listOf(hill2), circles = lanternOrbs)
    }
    StoryEventCategory.HEALTH -> {
        val cx = w * 0.80f
        val cy = h * 0.36f
        val arm = 24f
        val bar = 8f
        val crossVert = Offset(cx - bar / 2f, cy - arm) to Size(bar, arm * 2f)
        val crossHoriz = Offset(cx - arm, cy - bar / 2f) to Size(arm * 2f, bar)
        val pulse = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.26f, h * 0.72f)
            lineTo(w * 0.33f, h * 0.56f)
            lineTo(w * 0.40f, h * 0.86f)
            lineTo(w * 0.47f, h * 0.44f)
            lineTo(w * 0.54f, h * 0.76f)
            lineTo(w * 0.62f, h * 0.72f)
            lineTo(w, h * 0.72f)
        }
        val leafArc = Path().apply {
            moveTo(0f, h * 0.82f)
            cubicTo(w * 0.25f, h * 0.66f, w * 0.70f, h * 0.90f, w, h * 0.76f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        SceneGeometry(
            filledPaths = listOf(leafArc),
            rects = listOf(crossVert, crossHoriz),
            strokePaths = listOf(pulse),
            circles = listOf(Offset(cx, cy) to 38f)
        )
    }
    StoryEventCategory.CRIME -> {
        val spotlight = Path().apply {
            moveTo(w * 0.86f, 0f)
            lineTo(w * 0.28f, h)
            lineTo(w * 0.62f, h)
            close()
        }
        val bars = (0..7).map { i ->
            val x = w * (0.06f + i * 0.13f)
            Offset(x, 0f) to Offset(x, h)
        }
        val moon = listOf(Offset(w * 0.82f, h * 0.24f) to h * 0.16f)
        SceneGeometry(secondaryPaths = listOf(spotlight), lines = bars, circles = moon)
    }
    StoryEventCategory.MILESTONE -> {
        val centerX = w * 0.50f
        val baseY = h * 0.52f
        val rays = (-70..70 step 18).map { deg ->
            val rad = deg * PI / 180.0 - PI / 2.0
            Offset(centerX, baseY) to Offset(
                centerX + (w * 0.65f * cos(rad)).toFloat(),
                baseY + (w * 0.65f * sin(rad)).toFloat()
            )
        }
        val podium = Path().apply {
            moveTo(w * 0.15f, h)
            lineTo(w * 0.15f, h * 0.80f)
            lineTo(w * 0.36f, h * 0.80f)
            lineTo(w * 0.36f, h * 0.68f)
            lineTo(w * 0.64f, h * 0.68f)
            lineTo(w * 0.64f, h * 0.76f)
            lineTo(w * 0.85f, h * 0.76f)
            lineTo(w * 0.85f, h)
            close()
        }
        val stars = listOf(
            Offset(w * 0.20f, h * 0.30f) to 10f,
            Offset(w * 0.80f, h * 0.28f) to 12f,
            Offset(w * 0.50f, h * 0.52f) to h * 0.34f
        )
        SceneGeometry(filledPaths = listOf(podium), lines = rays, circles = stars)
    }
    StoryEventCategory.LIFE -> {
        val hillBack = Path().apply {
            moveTo(0f, h * 0.68f)
            cubicTo(w * 0.28f, h * 0.54f, w * 0.66f, h * 0.80f, w, h * 0.64f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val hillFront = Path().apply {
            moveTo(0f, h * 0.82f)
            cubicTo(w * 0.36f, h * 0.70f, w * 0.70f, h * 0.88f, w, h * 0.76f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        val breeze = Path().apply {
            moveTo(0f, h * 0.44f)
            cubicTo(w * 0.30f, h * 0.34f, w * 0.65f, h * 0.54f, w, h * 0.40f)
        }
        val sun = listOf(
            Offset(w * 0.18f, h * 0.28f) to h * 0.22f,
            Offset(w * 0.18f, h * 0.28f) to h * 0.13f
        )
        SceneGeometry(
            filledPaths = listOf(hillBack),
            secondaryPaths = listOf(hillFront),
            strokePaths = listOf(breeze),
            circles = sun
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCategoryScene(
    geometry: SceneGeometry,
    palette: StoryScenePalette
) {
    for ((center, radius) in geometry.circles) {
        drawCircle(color = palette.highlightOrb, radius = radius, center = center)
    }
    for (p in geometry.filledPaths) {
        drawPath(path = p, color = palette.primaryShape, style = Fill)
    }
    for ((topLeft, rectSize) in geometry.rects) {
        drawRect(color = palette.primaryShape, topLeft = topLeft, size = rectSize)
    }
    for (p in geometry.secondaryPaths) {
        drawPath(path = p, color = palette.secondaryShape, style = Fill)
    }
    for ((start, end) in geometry.lines) {
        drawLine(color = palette.accentStroke, start = start, end = end, strokeWidth = 2.5f)
    }
    for (p in geometry.strokePaths) {
        drawPath(path = p, color = palette.accentStroke, style = Stroke2_5f)
    }
}

private val Stroke2f = Stroke(width = 2f)
private val Stroke2_5f = Stroke(width = 2.5f, cap = StrokeCap.Round)

private val MILESTONE_TAGS = setOf("milestone", "graduation", "heritage", "birth", "achievement")
private val CRIME_TAGS = setOf(
    "crime", "prison", "requires_incarcerated", "underworld", "heist", "theft",
    "gang", "blackmail", "exposure", "secret", "scandal"
)
private val HEALTH_TAGS = setOf("health", "illness", "disease", "hospital", "clinic")
private val EDUCATION_TAGS = setOf("education", "school", "university", "exam", "study", "teen")
private val CAREER_TAGS = setOf(
    "career", "job", "requires_job", "workplace", "promotion", "salary",
    "requires_military", "requires_office", "politics", "gig", "work_effort"
)
private val FINANCE_TAGS = setOf(
    "finance", "windfall", "lottery", "inheritance", "requires_rental",
    "requires_portfolio", "requires_business"
)
private val RELATIONSHIP_TAGS = setOf(
    "relationship", "family", "romance", "dating", "marriage", "crush", "partner", "drama",
    "requires_spouse", "requires_married", "requires_child", "requires_parent",
    "requires_child_toddler", "requires_child_primary", "requires_child_teen",
    "requires_child_school_age", "requires_friend", "requires_best_friend",
    "requires_enemy", "requires_pet", "requires_mixed_heritage", "requires_mixed_heritage_child"
)
