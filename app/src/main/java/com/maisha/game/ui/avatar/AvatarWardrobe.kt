package com.maisha.game.ui.avatar

import androidx.annotation.StringRes
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.maisha.game.R
import com.maisha.game.data.model.AvatarOutfitStyle
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.ui.theme.AvatarPalettes
import com.maisha.game.ui.theme.AvatarWardrobePalettes

/** User-selectable Wardrobe options in [com.maisha.game.ui.components.CharacterDossierSheet]. */
enum class WardrobeOutfitOption(
    val presetId: String?,
    val style: AvatarOutfitStyle?,
    @StringRes val labelRes: Int
) {
    AUTO(null, null, R.string.wardrobe_outfit_auto),
    CASUAL("casual", AvatarOutfitStyle.CASUAL, R.string.wardrobe_outfit_casual),
    SCHOOL_UNIFORM("school_uniform", AvatarOutfitStyle.SCHOOL_UNIFORM, R.string.wardrobe_outfit_school),
    WORK_SUIT("suit", AvatarOutfitStyle.WORK_SUIT, R.string.wardrobe_outfit_suit),
    WORK_SCRUBS("scrubs", AvatarOutfitStyle.WORK_SCRUBS, R.string.wardrobe_outfit_scrubs),
    WORK_HI_VIS("hi_vis", AvatarOutfitStyle.WORK_HI_VIS, R.string.wardrobe_outfit_hivis),
    WORK_APRON("apron", AvatarOutfitStyle.WORK_APRON, R.string.wardrobe_outfit_apron),
    GRADUATION_GOWN("graduation", AvatarOutfitStyle.GRADUATION_GOWN, R.string.wardrobe_outfit_graduation),
    WEDDING_ATTIRE("wedding", AvatarOutfitStyle.WEDDING_ATTIRE, R.string.wardrobe_outfit_wedding),
    PRISON_UNIFORM("prison", AvatarOutfitStyle.PRISON_UNIFORM, R.string.wardrobe_outfit_prison),
    RETIREMENT_CARDIGAN("cardigan", AvatarOutfitStyle.RETIREMENT_CARDIGAN, R.string.wardrobe_outfit_cardigan);

    companion object {
        fun fromPresetId(id: String?): WardrobeOutfitOption =
            entries.find { it.presetId == id } ?: AUTO
    }
}

/** Age-protection validator shared across Wardrobe picker and procedural portrait rendering. */
fun isOutfitAllowedForAge(style: AvatarOutfitStyle, age: Int): Boolean = when {
    age <= 2 -> style == AvatarOutfitStyle.INFANT_ONESIE
    age < 14 -> style in setOf(
        AvatarOutfitStyle.CASUAL,
        AvatarOutfitStyle.SCHOOL_UNIFORM,
        AvatarOutfitStyle.WORK_APRON
    )
    age < 18 -> style != AvatarOutfitStyle.INFANT_ONESIE &&
        style != AvatarOutfitStyle.WEDDING_ATTIRE &&
        style != AvatarOutfitStyle.RETIREMENT_CARDIGAN
    else -> style != AvatarOutfitStyle.INFANT_ONESIE
}

/** Resolves a character's effective [AvatarOutfitStyle] from state + country + optional user preset. */
fun resolveOutfitForState(
    age: Int,
    countryCode: String,
    incarcerated: Boolean = false,
    jobTitle: String? = null,
    isMarried: Boolean = false,
    schoolStage: SchoolStage? = null,
    isGraduating: Boolean = false,
    isWeddingYear: Boolean = false,
    presetId: String? = null
): AvatarOutfitStyle {
    if (age <= 2) return AvatarOutfitStyle.INFANT_ONESIE
    if (incarcerated) return AvatarOutfitStyle.PRISON_UNIFORM

    val requested = WardrobeOutfitOption.fromPresetId(presetId).style
    if (requested != null && isOutfitAllowedForAge(requested, age)) {
        return requested
    }

    if (isGraduating && isOutfitAllowedForAge(AvatarOutfitStyle.GRADUATION_GOWN, age)) {
        return AvatarOutfitStyle.GRADUATION_GOWN
    }
    if (isWeddingYear && isOutfitAllowedForAge(AvatarOutfitStyle.WEDDING_ATTIRE, age)) {
        return AvatarOutfitStyle.WEDDING_ATTIRE
    }
    if ((age in 5..17 || schoolStage == SchoolStage.PRIMARY || schoolStage == SchoolStage.SECONDARY) &&
        isOutfitAllowedForAge(AvatarOutfitStyle.SCHOOL_UNIFORM, age) &&
        jobTitle.isNullOrBlank()
    ) {
        return AvatarOutfitStyle.SCHOOL_UNIFORM
    }
    if (!jobTitle.isNullOrBlank() && age >= 14) {
        val lower = jobTitle.lowercase()
        val inferred = when {
            listOf("doctor", "nurse", "surgeon", "medic", "vet", "dentist", "clinic", "pharm").any { it in lower } ->
                AvatarOutfitStyle.WORK_SCRUBS
            listOf("engineer", "mechanic", "builder", "driver", "electric", "pilot", "factory", "worker", "construct").any { it in lower } ->
                AvatarOutfitStyle.WORK_HI_VIS
            listOf("chef", "cook", "baker", "barista", "farmer", "shopkeeper", "artisan").any { it in lower } ->
                AvatarOutfitStyle.WORK_APRON
            else -> AvatarOutfitStyle.WORK_SUIT
        }
        if (isOutfitAllowedForAge(inferred, age)) return inferred
    }
    if (age >= 65 && jobTitle.isNullOrBlank()) {
        return AvatarOutfitStyle.RETIREMENT_CARDIGAN
    }
    if (isMarried && age == 26 && jobTitle.isNullOrBlank()) {
        return AvatarOutfitStyle.WEDDING_ATTIRE
    }
    return AvatarOutfitStyle.CASUAL
}

/** Convenience resolver reading a live [Character] record without mutating game state. */
fun resolveCharacterOutfitStyle(character: Character, ageOverride: Int? = null): AvatarOutfitStyle {
    val age = ageOverride ?: character.age
    val recentYearLogs = character.eventLog.takeLast(6)
    val graduatedNow = recentYearLogs.any {
        "graduat" in it.lowercase() || "diploma" in it.lowercase()
    }
    val marriedNow = recentYearLogs.any {
        "married" in it.lowercase() || "wedding" in it.lowercase()
    }
    val isMarried = character.family.any { it.relation == RelationType.SPOUSE && it.alive }
    return resolveOutfitForState(
        age = age,
        countryCode = character.countryCode,
        incarcerated = character.criminalRecord.currentlyIncarcerated,
        jobTitle = character.career.currentJob?.title,
        isMarried = isMarried,
        schoolStage = character.education.stage,
        isGraduating = graduatedNow,
        isWeddingYear = marriedNow,
        presetId = character.avatarConfig.outfitPresetId
    )
}

/** Renders the unlockable backdrop plate inside the circular portrait viewport (`100x100` space). */
internal fun DrawScope.drawPortraitBackgroundPlate(
    plateId: String?,
    defaultBrush: Brush,
    generationNumber: Int
) {
    val platePair = AvatarWardrobePalettes.plateColors(plateId)
    if (platePair == null) {
        drawCircle(brush = defaultBrush, radius = 50f, center = Offset(50f, 50f))
        return
    }
    val bgBrush = Brush.verticalGradient(listOf(platePair.first, platePair.second))
    drawCircle(brush = bgBrush, radius = 50f, center = Offset(50f, 50f))
    val motifColor = lerp(platePair.second, Color.Black, 0.20f).copy(alpha = 0.22f)

    when (plateId) {
        "plate_bronze", "frame_bronze" -> {
            for (y in 20..80 step 12) {
                drawLine(motifColor, Offset(10f, y.toFloat()), Offset(90f, y.toFloat()), 1.4f)
            }
        }
        "plate_silver", "frame_silver" -> {
            drawCircle(Color.White.copy(alpha = 0.40f), 26f, Offset(50f, 34f))
        }
        "plate_gold", "frame_gold" -> {
            for (i in 0..7) {
                val angle = i * (Math.PI / 4.0)
                val ex = (50f + Math.cos(angle) * 44f).toFloat()
                val ey = (50f + Math.sin(angle) * 44f).toFloat()
                drawLine(Color.White.copy(alpha = 0.45f), Offset(50f, 50f), Offset(ex, ey), 2f)
            }
        }
        "plate_laurel", "frame_laurel" -> {
            drawCircle(motifColor, 36f, Offset(50f, 52f), style = Stroke(3.2f))
        }
        "plate_dynasty", "frame_family_crest", "frame_jade_dynasty" -> {
            val crest = Path().apply {
                moveTo(50f, 18f)
                lineTo(66f, 24f)
                lineTo(64f, 44f)
                lineTo(50f, 58f)
                lineTo(36f, 44f)
                lineTo(34f, 24f)
                close()
            }
            drawPath(crest, motifColor)
            if (generationNumber >= 2) {
                drawPath(crest, Color.White.copy(alpha = 0.30f), style = Stroke(1.4f))
            }
        }
    }
}

/** Draws rich wardrobe garments in `100x100` normalized avatar space using [shouldersPath]. */
internal fun DrawScope.drawOutfitCollarAndTorso(
    shouldersPath: Path,
    collarPath: Path,
    onesieBibPath: Path,
    style: AvatarOutfitStyle,
    countryCode: String,
    casualOutfitColor: Color,
    casualLight20: Color,
    casualLight35: Color,
    shoulderShadowBrush: Brush
) {
    when (style) {
        AvatarOutfitStyle.INFANT_ONESIE -> {
            drawPath(shouldersPath, casualOutfitColor)
            drawPath(shouldersPath, shoulderShadowBrush)
            drawPath(onesieBibPath, casualLight35, style = Stroke(2.4f, cap = StrokeCap.Round))
            drawCircle(AvatarPalettes.OnesieButtonWhite, 1.3f, Offset(50f, 89f))
            drawCircle(AvatarPalettes.OnesieButtonWhite, 1.3f, Offset(50f, 94f))
        }

        AvatarOutfitStyle.SCHOOL_UNIFORM -> {
            val uniform = AvatarWardrobePalettes.countryUniform(countryCode)
            drawPath(shouldersPath, uniform.tunic)
            drawPath(shouldersPath, shoulderShadowBrush)
            // Crisp shirt V-insert + collar & tie
            val vShirt = Path().apply {
                moveTo(41f, 74f)
                lineTo(59f, 74f)
                lineTo(50f, 92f)
                close()
            }
            drawPath(vShirt, uniform.collar)
            drawLine(uniform.tie, Offset(50f, 78f), Offset(50f, 98f), 3.4f, StrokeCap.Round)
        }

        AvatarOutfitStyle.WORK_SUIT -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.SuitCharcoal)
            drawPath(shouldersPath, shoulderShadowBrush)
            val shirt = Path().apply {
                moveTo(42f, 74f)
                lineTo(58f, 74f)
                lineTo(50f, 95f)
                close()
            }
            drawPath(shirt, AvatarWardrobePalettes.SuitShirt)
            drawLine(AvatarWardrobePalettes.SuitTie, Offset(50f, 77f), Offset(50f, 98f), 3.0f, StrokeCap.Round)
        }

        AvatarOutfitStyle.WORK_SCRUBS -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.ScrubsTeal)
            drawPath(shouldersPath, shoulderShadowBrush)
            drawLine(AvatarWardrobePalettes.ScrubsTrim, Offset(40f, 74f), Offset(50f, 88f), 2.2f, StrokeCap.Round)
            drawLine(AvatarWardrobePalettes.ScrubsTrim, Offset(60f, 74f), Offset(50f, 88f), 2.2f, StrokeCap.Round)
            // Lanyard clip tag
            drawRoundRect(Color.White, Offset(59f, 85f), Size(7f, 9f), CornerRadius(1.5f, 1.5f))
        }

        AvatarOutfitStyle.WORK_HI_VIS -> {
            drawPath(shouldersPath, casualOutfitColor)
            drawPath(shouldersPath, AvatarWardrobePalettes.HiVisAmber.copy(alpha = 0.88f))
            // Reflective chest bands
            drawLine(AvatarWardrobePalettes.HiVisStripe, Offset(24f, 86f), Offset(76f, 86f), 2.6f)
            drawLine(AvatarWardrobePalettes.HiVisStripe, Offset(20f, 94f), Offset(80f, 94f), 2.6f)
        }

        AvatarOutfitStyle.WORK_APRON -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.ApronUnder)
            val bib = Path().apply {
                moveTo(35f, 78f)
                lineTo(65f, 78f)
                lineTo(72f, 100f)
                lineTo(28f, 100f)
                close()
            }
            drawPath(bib, AvatarWardrobePalettes.ApronCream)
            drawLine(AvatarWardrobePalettes.ApronCream, Offset(38f, 74f), Offset(38f, 82f), 2.4f)
            drawLine(AvatarWardrobePalettes.ApronCream, Offset(62f, 74f), Offset(62f, 82f), 2.4f)
        }

        AvatarOutfitStyle.GRADUATION_GOWN -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.GraduationBlack)
            drawPath(shouldersPath, shoulderShadowBrush)
            // Gold academic stole left & right
            drawLine(AvatarWardrobePalettes.GraduationGold, Offset(39f, 75f), Offset(43f, 100f), 4.5f, StrokeCap.Round)
            drawLine(AvatarWardrobePalettes.GraduationGold, Offset(61f, 75f), Offset(57f, 100f), 4.5f, StrokeCap.Round)
        }

        AvatarOutfitStyle.WEDDING_ATTIRE -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.WeddingIvory)
            drawPath(shouldersPath, shoulderShadowBrush)
            drawPath(collarPath, AvatarWardrobePalettes.GraduationGold, style = Stroke(2.0f, cap = StrokeCap.Round))
            drawCircle(AvatarWardrobePalettes.WeddingAccent, 2.5f, Offset(37f, 85f))
        }

        AvatarOutfitStyle.PRISON_UNIFORM -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.PrisonOrange)
            drawPath(shouldersPath, shoulderShadowBrush)
            drawLine(AvatarWardrobePalettes.PrisonStripe, Offset(36f, 78f), Offset(64f, 78f), 2.0f)
            drawRoundRect(Color.White.copy(alpha = 0.88f), Offset(58f, 85f), Size(10f, 5f), CornerRadius(1f, 1f))
        }

        AvatarOutfitStyle.RETIREMENT_CARDIGAN -> {
            drawPath(shouldersPath, AvatarWardrobePalettes.CardiganHeather)
            drawPath(shouldersPath, shoulderShadowBrush)
            val vShirt = Path().apply {
                moveTo(41f, 74f)
                lineTo(59f, 74f)
                lineTo(50f, 94f)
                close()
            }
            drawPath(vShirt, AvatarWardrobePalettes.CardiganShirt)
            drawCircle(AvatarWardrobePalettes.CardiganShirt, 1.3f, Offset(50f, 92f))
            drawCircle(AvatarWardrobePalettes.CardiganShirt, 1.3f, Offset(50f, 97f))
        }

        AvatarOutfitStyle.CASUAL -> {
            drawPath(shouldersPath, casualOutfitColor)
            drawPath(shouldersPath, shoulderShadowBrush)
            drawPath(collarPath, casualLight20, style = Stroke(2.2f, cap = StrokeCap.Round))
        }
    }
}
