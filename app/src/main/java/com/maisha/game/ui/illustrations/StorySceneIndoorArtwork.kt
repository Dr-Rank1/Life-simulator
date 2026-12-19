package com.maisha.game.ui.illustrations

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
import com.maisha.game.ui.components.CountryMotifStyle
import com.maisha.game.ui.theme.AssetPaintPalettes
import com.maisha.game.ui.theme.StorySceneComposerPalettes

/** Draws indoor settings from the 30-setting scene library (back wall, furniture, lighting accents). */
internal fun DrawScope.drawIndoorSettingLayers(
    spec: SceneSpec,
    accent: Color,
    darkTheme: Boolean
) {
    val w = size.width
    val h = size.height

    when (spec.setting) {
        StorySceneSetting.HOME_INTERIOR -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            drawFramedWindow(w * 0.62f, h * 0.14f, w * 0.24f, h * 0.34f, spec.timeOfDay, darkTheme)
            // Sofa & low coffee table
            drawRoundRect(lerp(accent, StorySceneComposerPalettes.wallTrim(darkTheme), 0.55f), Offset(w * 0.10f, h * 0.56f), Size(w * 0.42f, h * 0.22f), CornerRadius(12f, 12f))
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.16f, h * 0.72f), Size(w * 0.28f, h * 0.08f), CornerRadius(6f, 6f))
            // Floor lamp & warm wall art
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.20f, h * 0.20f), Size(w * 0.14f, h * 0.16f), style = Stroke(3f))
            drawRect(accent.copy(alpha = 0.28f), Offset(w * 0.21f, h * 0.21f), Size(w * 0.12f, h * 0.14f))
        }

        StorySceneSetting.KITCHEN -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorTileLight(darkTheme), accent, spec.countryMotif, darkTheme, checkeredFloor = true)
            // Upper cabinets & backsplash
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.06f, h * 0.14f), Size(w * 0.44f, h * 0.18f), CornerRadius(6f, 6f))
            drawFramedWindow(w * 0.64f, h * 0.14f, w * 0.24f, h * 0.28f, spec.timeOfDay, darkTheme)
            // Countertop, kettle & stove hood
            drawRect(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(w * 0.06f, h * 0.54f), Size(w * 0.88f, h * 0.26f))
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.06f, h * 0.52f), Size(w * 0.88f, h * 0.04f))
            drawCircle(accent, w * 0.032f, Offset(w * 0.34f, h * 0.47f))
        }

        StorySceneSetting.CLASSROOM -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            // Chalkboard with crisp trim & chalk tray
            drawRoundRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.18f, h * 0.14f), Size(w * 0.64f, h * 0.32f), CornerRadius(6f, 6f))
            drawRect(StorySceneComposerPalettes.chalkboard(darkTheme), Offset(w * 0.20f, h * 0.16f), Size(w * 0.60f, h * 0.27f))
            drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.26f, h * 0.24f), Offset(w * 0.54f, h * 0.24f), 2.5f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.40f), Offset(w * 0.26f, h * 0.31f), Offset(w * 0.44f, h * 0.31f), 2f, StrokeCap.Round)
            // Student desks
            for (c in 0..2) {
                val dx = w * (0.14f + c * 0.28f)
                drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(dx, h * 0.60f), Size(w * 0.20f, h * 0.05f), CornerRadius(4f, 4f))
                drawRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(dx + w * 0.03f, h * 0.65f), Size(w * 0.025f, h * 0.16f))
                drawRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(dx + w * 0.145f, h * 0.65f), Size(w * 0.025f, h * 0.16f))
            }
        }

        StorySceneSetting.EXAM_HALL -> {
            drawRoomShell(StorySceneComposerPalettes.wallCool(darkTheme), StorySceneComposerPalettes.floorTileLight(darkTheme), accent, spec.countryMotif, darkTheme)
            // High arched windows + central wall clock
            drawFramedWindow(w * 0.10f, h * 0.12f, w * 0.16f, h * 0.36f, spec.timeOfDay, darkTheme)
            drawFramedWindow(w * 0.74f, h * 0.12f, w * 0.16f, h * 0.36f, spec.timeOfDay, darkTheme)
            drawCircle(Color.White.copy(alpha = 0.90f), minOf(w, h) * 0.075f, Offset(w * 0.50f, h * 0.24f))
            drawCircle(StorySceneComposerPalettes.woodDark(darkTheme), minOf(w, h) * 0.075f, Offset(w * 0.50f, h * 0.24f), style = Stroke(3f))
            drawLine(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.19f), 2.5f)
            drawLine(StorySceneComposerPalettes.coralAwning(darkTheme), Offset(w * 0.50f, h * 0.24f), Offset(w * 0.54f, h * 0.26f), 2f)
            // Neat exam rows & papers
            for (r in 0..2) {
                val dx = w * (0.12f + r * 0.29f)
                drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(dx, h * 0.58f), Size(w * 0.21f, h * 0.055f), CornerRadius(3f, 3f))
                drawRect(Color.White.copy(alpha = 0.88f), Offset(dx + w * 0.05f, h * 0.55f), Size(w * 0.10f, h * 0.03f))
            }
        }

        StorySceneSetting.LECTURE_HALL -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            // Tiered amphitheater benches + wide slide screen
            drawRect(Color.White.copy(alpha = 0.85f), Offset(w * 0.24f, h * 0.10f), Size(w * 0.52f, h * 0.30f))
            drawRect(accent.copy(alpha = 0.35f), Offset(w * 0.28f, h * 0.16f), Size(w * 0.22f, h * 0.16f))
            for (tier in 0..2) {
                val y = h * (0.50f + tier * 0.11f)
                drawRoundRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * (0.06f + tier * 0.03f), y), Size(w * (0.88f - tier * 0.06f), h * 0.065f), CornerRadius(4f, 4f))
            }
        }

        StorySceneSetting.DORM -> {
            drawRoomShell(StorySceneComposerPalettes.wallCool(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            drawFramedWindow(w * 0.42f, h * 0.14f, w * 0.22f, h * 0.28f, spec.timeOfDay, darkTheme)
            // Twin bunk frame on left & study desk right
            drawRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.06f, h * 0.22f), Size(w * 0.28f, h * 0.58f), style = Stroke(3.5f))
            drawRoundRect(accent.copy(alpha = 0.72f), Offset(w * 0.07f, h * 0.32f), Size(w * 0.26f, h * 0.07f), CornerRadius(5f, 5f))
            drawRoundRect(accent.copy(alpha = 0.52f), Offset(w * 0.07f, h * 0.62f), Size(w * 0.26f, h * 0.07f), CornerRadius(5f, 5f))
            // Posters & study desk
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.66f, h * 0.56f), Size(w * 0.28f, h * 0.055f), CornerRadius(4f, 4f))
            drawRect(StorySceneComposerPalettes.brassGold(darkTheme), Offset(w * 0.72f, h * 0.22f), Size(w * 0.12f, h * 0.16f))
        }

        StorySceneSetting.OPEN_PLAN_OFFICE -> {
            drawRoomShell(StorySceneComposerPalettes.wallCool(darkTheme), StorySceneComposerPalettes.floorTileLight(darkTheme), accent, spec.countryMotif, darkTheme)
            // Wide glass curtain wall overlooking city
            drawFramedWindow(w * 0.08f, h * 0.10f, w * 0.84f, h * 0.38f, spec.timeOfDay, darkTheme, mullions = 4)
            // Desk partitions & monitors
            for (c in 0..1) {
                val dx = w * (0.12f + c * 0.44f)
                drawRoundRect(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(dx, h * 0.56f), Size(w * 0.34f, h * 0.055f), CornerRadius(4f, 4f))
                drawRoundRect(StorySceneComposerPalettes.phoneBezel, Offset(dx + w * 0.10f, h * 0.42f), Size(w * 0.14f, h * 0.10f), CornerRadius(4f, 4f))
                drawRect(accent.copy(alpha = 0.65f), Offset(dx + w * 0.11f, h * 0.43f), Size(w * 0.12f, h * 0.07f))
            }
        }

        StorySceneSetting.MEETING_ROOM -> {
            drawRoomShell(StorySceneComposerPalettes.wallCool(darkTheme), StorySceneComposerPalettes.floorTileAlt(darkTheme), accent, spec.countryMotif, darkTheme)
            // Presentation board with bar graph
            drawRoundRect(Color.White.copy(alpha = 0.90f), Offset(w * 0.24f, h * 0.14f), Size(w * 0.52f, h * 0.30f), CornerRadius(6f, 6f))
            for (b in 0..3) {
                val bh = h * (0.08f + ((b + spec.variantSeed) % 3) * 0.05f)
                drawRect(accent, Offset(w * (0.31f + b * 0.10f), h * 0.39f - bh), Size(w * 0.06f, bh))
            }
            // Long boardroom table
            drawRoundRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.14f, h * 0.62f), Size(w * 0.72f, h * 0.14f), CornerRadius(14f, 14f))
        }

        StorySceneSetting.WORKSHOP -> {
            drawRoomShell(StorySceneComposerPalettes.wallConcrete(darkTheme), StorySceneComposerPalettes.asphalt(darkTheme), accent, spec.countryMotif, darkTheme)
            // Pegboard wall with tools
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.30f), CornerRadius(6f, 6f))
            for (t in 0..5) {
                val tx = w * (0.20f + t * 0.11f)
                drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(tx, h * 0.20f), Offset(tx, h * 0.36f), 4f, StrokeCap.Round)
            }
            // Workbench & vice
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.12f, h * 0.58f), Size(w * 0.76f, h * 0.08f))
            drawRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.24f, h * 0.50f), Size(w * 0.09f, h * 0.08f))
        }

        StorySceneSetting.CLINIC -> {
            drawRoomShell(StorySceneComposerPalettes.wallClinical(darkTheme), StorySceneComposerPalettes.floorTileLight(darkTheme), accent, spec.countryMotif, darkTheme)
            drawFramedWindow(w * 0.66f, h * 0.14f, w * 0.22f, h * 0.28f, spec.timeOfDay, darkTheme)
            // Exam table + heartbeat chart on wall (never a red cross)
            drawRoundRect(StorySceneComposerPalettes.medicalTeal(darkTheme), Offset(w * 0.14f, h * 0.54f), Size(w * 0.48f, h * 0.16f), CornerRadius(8f, 8f))
            drawRoundRect(Color.White.copy(alpha = 0.88f), Offset(w * 0.18f, h * 0.16f), Size(w * 0.32f, h * 0.20f), CornerRadius(6f, 6f))
            val pulse = Path().apply {
                moveTo(w * 0.21f, h * 0.26f)
                lineTo(w * 0.28f, h * 0.26f)
                lineTo(w * 0.32f, h * 0.19f)
                lineTo(w * 0.36f, h * 0.32f)
                lineTo(w * 0.40f, h * 0.26f)
                lineTo(w * 0.47f, h * 0.26f)
            }
            drawPath(pulse, StorySceneComposerPalettes.medicalTeal(darkTheme), style = Stroke(3f, cap = StrokeCap.Round))
        }

        StorySceneSetting.HOSPITAL_WARD -> {
            drawRoomShell(StorySceneComposerPalettes.wallClinical(darkTheme), StorySceneComposerPalettes.floorTileAlt(darkTheme), accent, spec.countryMotif, darkTheme)
            drawFramedWindow(w * 0.10f, h * 0.12f, w * 0.26f, h * 0.34f, spec.timeOfDay, darkTheme)
            // Privacy curtain + hospital bed + vital monitor
            drawRect(StorySceneComposerPalettes.medicalTeal(darkTheme).copy(alpha = 0.28f), Offset(w * 0.72f, h * 0.08f), Size(w * 0.22f, h * 0.68f))
            drawRoundRect(Color.White.copy(alpha = 0.88f), Offset(w * 0.26f, h * 0.56f), Size(w * 0.42f, h * 0.18f), CornerRadius(8f, 8f))
            drawRoundRect(StorySceneComposerPalettes.phoneBezel, Offset(w * 0.54f, h * 0.34f), Size(w * 0.14f, h * 0.12f), CornerRadius(4f, 4f))
            drawLine(StorySceneComposerPalettes.medicalTeal(darkTheme), Offset(w * 0.56f, h * 0.40f), Offset(w * 0.66f, h * 0.39f), 2.5f)
        }

        StorySceneSetting.COURTROOM -> {
            drawRoomShell(StorySceneComposerPalettes.woodDark(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            // Judge bench & civic seal crest
            drawCircle(StorySceneComposerPalettes.brassGold(darkTheme).copy(alpha = 0.75f), minOf(w, h) * 0.11f, Offset(w * 0.50f, h * 0.25f), style = Stroke(4f))
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.18f, h * 0.42f), Size(w * 0.64f, h * 0.24f), CornerRadius(6f, 6f))
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.10f, h * 0.72f), Size(w * 0.80f, h * 0.08f))
        }

        StorySceneSetting.POLICE_STATION -> {
            drawRoomShell(StorySceneComposerPalettes.wallConcrete(darkTheme), StorySceneComposerPalettes.floorTileAlt(darkTheme), accent, spec.countryMotif, darkTheme)
            // Security glass counter + side cell bars + bulletin board
            drawRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.10f, h * 0.16f), Size(w * 0.30f, h * 0.26f))
            drawRoundRect(StorySceneComposerPalettes.indigoPanel(darkTheme), Offset(w * 0.16f, h * 0.56f), Size(w * 0.52f, h * 0.22f), CornerRadius(6f, 6f))
            for (b in 0..4) {
                val bx = w * (0.72f + b * 0.05f)
                drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(bx, h * 0.10f), Offset(bx, h * 0.76f), 4f)
            }
        }

        StorySceneSetting.BANK -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorTileLight(darkTheme), accent, spec.countryMotif, darkTheme, checkeredFloor = true)
            // Vault door circle + marble columns & teller window
            drawCircle(StorySceneComposerPalettes.metalSteel(darkTheme), minOf(w, h) * 0.17f, Offset(w * 0.76f, h * 0.44f))
            drawCircle(StorySceneComposerPalettes.brassGold(darkTheme), minOf(w, h) * 0.11f, Offset(w * 0.76f, h * 0.44f), style = Stroke(3.5f))
            drawRect(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(w * 0.12f, h * 0.12f), Size(w * 0.07f, h * 0.64f))
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.24f, h * 0.52f), Size(w * 0.36f, h * 0.24f))
        }

        StorySceneSetting.SHOP -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            // Storefront display shelves & checkout counter
            for (s in 0..2) {
                val sy = h * (0.20f + s * 0.12f)
                drawRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.10f, sy), Size(w * 0.44f, h * 0.03f))
                for (box in 0..3) {
                    drawRoundRect(
                        if ((box + s) % 2 == 0) accent.copy(alpha = 0.72f) else StorySceneComposerPalettes.coralAwning(darkTheme).copy(alpha = 0.75f),
                        Offset(w * (0.14f + box * 0.095f), sy - h * 0.07f),
                        Size(w * 0.065f, h * 0.065f),
                        CornerRadius(3f, 3f)
                    )
                }
            }
            drawRoundRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.62f, h * 0.54f), Size(w * 0.30f, h * 0.24f), CornerRadius(6f, 6f))
        }

        StorySceneSetting.RESTAURANT -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            drawFramedWindow(w * 0.62f, h * 0.12f, w * 0.26f, h * 0.34f, spec.timeOfDay, darkTheme)
            // Warm hanging pendant lights + café table & plates
            for (p in 0..1) {
                val px = w * (0.28f + p * 0.22f)
                drawLine(StorySceneComposerPalettes.woodDark(darkTheme), Offset(px, 0f), Offset(px, h * 0.18f), 2f)
                drawCircle(StorySceneComposerPalettes.brassGold(darkTheme), w * 0.045f, Offset(px, h * 0.20f))
            }
            drawRoundRect(Color.White.copy(alpha = 0.90f), Offset(w * 0.18f, h * 0.58f), Size(w * 0.36f, h * 0.12f), CornerRadius(10f, 10f))
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.34f, h * 0.70f), Size(w * 0.04f, h * 0.14f))
        }

        StorySceneSetting.COMMUNITY_HALL -> {
            drawRoomShell(StorySceneComposerPalettes.wallWarm(darkTheme), StorySceneComposerPalettes.floorWood(darkTheme), accent, spec.countryMotif, darkTheme)
            // Festive country motif bunting across ceiling + podium & seating
            drawBuntingStrand(w, h * 0.14f, accent, StorySceneComposerPalettes.brassGold(darkTheme))
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.40f, h * 0.48f), Size(w * 0.20f, h * 0.28f), CornerRadius(6f, 6f))
            drawRect(accent.copy(alpha = 0.35f), Offset(w * 0.12f, h * 0.62f), Size(w * 0.22f, h * 0.14f))
            drawRect(accent.copy(alpha = 0.35f), Offset(w * 0.66f, h * 0.62f), Size(w * 0.22f, h * 0.14f))
        }

        StorySceneSetting.PARTY -> {
            drawRoomShell(StorySceneComposerPalettes.wallStage(darkTheme), StorySceneComposerPalettes.floorTileAlt(darkTheme), accent, spec.countryMotif, darkTheme)
            // String lights + confetti streamers + mirror orb
            drawBuntingStrand(w, h * 0.12f, StorySceneComposerPalettes.neonRose, StorySceneComposerPalettes.neonAmber)
            drawCircle(AssetPaintPalettes.AlloyRim, minOf(w, h) * 0.10f, Offset(w * 0.50f, h * 0.22f))
            drawCircle(StorySceneComposerPalettes.neonCyan.copy(alpha = 0.28f), minOf(w, h) * 0.26f, Offset(w * 0.26f, h * 0.55f))
            drawCircle(StorySceneComposerPalettes.neonRose.copy(alpha = 0.24f), minOf(w, h) * 0.24f, Offset(w * 0.74f, h * 0.52f))
        }

        StorySceneSetting.STAGE -> {
            drawRoomShell(StorySceneComposerPalettes.wallStage(darkTheme), StorySceneComposerPalettes.woodDark(darkTheme), accent, spec.countryMotif, darkTheme)
            // Velvet side curtains + bright spotlight cones
            drawRect(StorySceneComposerPalettes.curtainVelvet(darkTheme), Offset.Zero, Size(w * 0.14f, h * 0.78f))
            drawRect(StorySceneComposerPalettes.curtainVelvet(darkTheme), Offset(w * 0.86f, 0f), Size(w * 0.14f, h * 0.78f))
            val beam = Path().apply {
                moveTo(w * 0.35f, 0f)
                lineTo(w * 0.65f, 0f)
                lineTo(w * 0.76f, h * 0.80f)
                lineTo(w * 0.24f, h * 0.80f)
                close()
            }
            drawPath(beam, Brush.verticalGradient(listOf(StorySceneComposerPalettes.creamHighlight.copy(alpha = 0.35f), Color.Transparent)))
            drawRoundRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.18f, h * 0.72f), Size(w * 0.64f, h * 0.10f), CornerRadius(6f, 6f))
        }

        else -> Unit
    }
}

private fun DrawScope.drawRoomShell(
    wallColor: Color,
    floorColor: Color,
    accent: Color,
    motif: CountryMotifStyle,
    darkTheme: Boolean,
    checkeredFloor: Boolean = false
) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(wallColor, lerp(wallColor, Color.Black, if (darkTheme) 0.25f else 0.06f))), Offset.Zero, Size(w, h * 0.75f))
    // Subtle cultural motif band along wall dado rail
    drawRect(accent.copy(alpha = 0.09f), Offset(0f, h * 0.44f), Size(w, h * 0.10f))
    drawMotifDotsOrWave(motif, accent, w, h * 0.49f)
    drawRect(floorColor, Offset(0f, h * 0.74f), Size(w, h * 0.26f))
    if (checkeredFloor) {
        val alt = StorySceneComposerPalettes.floorTileAlt(darkTheme)
        val tileW = w / 8f
        for (c in 0..7 step 2) {
            drawRect(alt.copy(alpha = 0.45f), Offset(c * tileW, h * 0.74f), Size(tileW, h * 0.26f))
        }
    }
    drawLine(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(0f, h * 0.74f), Offset(w, h * 0.74f), 3f)
}

private fun DrawScope.drawFramedWindow(
    x: Float,
    y: Float,
    ww: Float,
    wh: Float,
    timeOfDay: SceneTimeOfDay,
    darkTheme: Boolean,
    mullions: Int = 2
) {
    val skyColors = StorySceneComposerPalettes.skyRamp(timeOfDay.ordinal, darkTheme)
    drawRoundRect(Brush.verticalGradient(skyColors), Offset(x, y), Size(ww, wh), CornerRadius(6f, 6f))
    drawRoundRect(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(x, y), Size(ww, wh), CornerRadius(6f, 6f), style = Stroke(3.5f))
    for (i in 1 until mullions) {
        val mx = x + ww * (i.toFloat() / mullions)
        drawLine(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(mx, y), Offset(mx, y + wh), 2.5f)
    }
    drawLine(StorySceneComposerPalettes.wallTrim(darkTheme), Offset(x, y + wh * 0.52f), Offset(x + ww, y + wh * 0.52f), 2.5f)
}

private fun DrawScope.drawBuntingStrand(w: Float, y: Float, c1: Color, c2: Color) {
    drawLine(Color.White.copy(alpha = 0.55f), Offset(0f, y), Offset(w, y), 2f)
    val count = 10
    val step = w / count
    for (i in 0 until count) {
        val px = i * step + step * 0.15f
        val flag = Path().apply {
            moveTo(px, y)
            lineTo(px + step * 0.65f, y)
            lineTo(px + step * 0.32f, y + step * 0.42f)
            close()
        }
        drawPath(flag, if (i % 2 == 0) c1.copy(alpha = 0.80f) else c2.copy(alpha = 0.80f))
    }
}

private fun DrawScope.drawMotifDotsOrWave(motif: CountryMotifStyle, accent: Color, w: Float, cy: Float) {
    val tint = accent.copy(alpha = 0.16f)
    when (motif) {
        CountryMotifStyle.SEIGAIHA_WAVES, CountryMotifStyle.COMPASS_MERIDIAN -> {
            val step = w / 8f
            for (i in 0..8) {
                drawCircle(tint, step * 0.36f, Offset(i * step, cy), style = Stroke(1.8f))
            }
        }
        else -> {
            val step = w / 10f
            for (i in 0..10) {
                drawCircle(tint, 3.5f, Offset(i * step, cy))
            }
        }
    }
}
