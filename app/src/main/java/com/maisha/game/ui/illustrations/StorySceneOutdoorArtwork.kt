package com.maisha.game.ui.illustrations

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.maisha.game.ui.theme.AssetPaintPalettes
import com.maisha.game.ui.theme.HeroWeather
import com.maisha.game.ui.theme.StorySceneComposerPalettes

/** Draws outdoor settings from the 30-setting scene library + NPC silhouettes, local props, and weather. */
internal fun DrawScope.drawOutdoorSettingLayers(
    spec: SceneSpec,
    accent: Color,
    darkTheme: Boolean
) {
    val w = size.width
    val h = size.height

    val skyRamp = StorySceneComposerPalettes.skyRamp(spec.timeOfDay.ordinal, darkTheme)
    drawRect(Brush.verticalGradient(skyRamp), Offset.Zero, Size(w, h * 0.72f))

    // Celestial disc (sun/moon by time of day)
    val orbCenter = Offset(w * (0.20f + (spec.variantSeed % 3) * 0.25f), h * 0.24f)
    val orbColor = if (spec.timeOfDay == SceneTimeOfDay.NIGHT) Color.White.copy(alpha = 0.85f) else StorySceneComposerPalettes.creamHighlight
    drawCircle(orbColor.copy(alpha = 0.22f), minOf(w, h) * 0.16f, orbCenter)
    drawCircle(orbColor, minOf(w, h) * 0.08f, orbCenter)

    when (spec.setting) {
        StorySceneSetting.PLAYGROUND -> {
            drawRect(StorySceneComposerPalettes.grassGreen(darkTheme), Offset(0f, h * 0.68f), Size(w, h * 0.32f))
            // Slide & swing set
            drawLine(accent, Offset(w * 0.16f, h * 0.70f), Offset(w * 0.28f, h * 0.36f), 6f, StrokeCap.Round)
            drawLine(StorySceneComposerPalettes.coralAwning(darkTheme), Offset(w * 0.28f, h * 0.36f), Offset(w * 0.44f, h * 0.68f), 6f, StrokeCap.Round)
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.62f, h * 0.36f), Offset(w * 0.86f, h * 0.36f), 5f)
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.66f, h * 0.36f), Offset(w * 0.60f, h * 0.72f), 4f)
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.82f, h * 0.36f), Offset(w * 0.88f, h * 0.72f), 4f)
        }

        StorySceneSetting.SCHOOL_GATE -> {
            drawRect(StorySceneComposerPalettes.hillGreen(darkTheme), Offset(0f, h * 0.60f), Size(w, h * 0.14f))
            drawRect(StorySceneComposerPalettes.asphalt(darkTheme), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
            // Brick/stone gate arch & fence
            drawRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.22f, h * 0.28f), Size(w * 0.08f, h * 0.46f))
            drawRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(w * 0.70f, h * 0.28f), Size(w * 0.08f, h * 0.46f))
            drawRoundRect(accent, Offset(w * 0.20f, h * 0.20f), Size(w * 0.60f, h * 0.09f), CornerRadius(6f, 6f))
        }

        StorySceneSetting.MARKET_STALL -> {
            drawRect(StorySceneComposerPalettes.soilBrown(darkTheme), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
            // Two striped awnings + produce tables
            for (s in 0..1) {
                val sx = w * (0.10f + s * 0.44f)
                drawRoundRect(
                    if (s == 0) StorySceneComposerPalettes.coralAwning(darkTheme) else accent,
                    Offset(sx, h * 0.28f),
                    Size(w * 0.36f, h * 0.12f),
                    CornerRadius(6f, 6f)
                )
                drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(sx + w * 0.04f, h * 0.40f), Size(w * 0.03f, h * 0.34f))
                drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(sx + w * 0.29f, h * 0.40f), Size(w * 0.03f, h * 0.34f))
                drawRect(StorySceneComposerPalettes.woodLight(darkTheme), Offset(sx + w * 0.02f, h * 0.60f), Size(w * 0.32f, h * 0.10f))
            }
        }

        StorySceneSetting.STREET_AT_NIGHT -> {
            drawRect(StorySceneComposerPalettes.asphalt(darkTheme), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
            // City silhouettes + street lamp cones & wet asphalt neon reflection
            for (b in 0..4) {
                val bh = h * (0.28f + ((b + spec.variantSeed) % 3) * 0.09f)
                drawRect(StorySceneComposerPalettes.wallConcrete(darkTheme).copy(alpha = 0.45f), Offset(w * (0.04f + b * 0.20f), h * 0.72f - bh), Size(w * 0.17f, bh))
            }
            for (l in listOf(0.24f, 0.76f)) {
                drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * l, h * 0.22f), Offset(w * l, h * 0.72f), 4f)
                drawCircle(StorySceneComposerPalettes.neonAmber.copy(alpha = 0.32f), minOf(w, h) * 0.14f, Offset(w * l, h * 0.24f))
                drawCircle(StorySceneComposerPalettes.neonAmber, 5f, Offset(w * l, h * 0.24f))
            }
            drawLine(StorySceneComposerPalettes.neonAmber.copy(alpha = 0.35f), Offset(w * 0.18f, h * 0.84f), Offset(w * 0.82f, h * 0.84f), 3f)
        }

        StorySceneSetting.BUS_STOP -> {
            drawRect(StorySceneComposerPalettes.hillGreen(darkTheme), Offset(0f, h * 0.62f), Size(w, h * 0.12f))
            drawRect(StorySceneComposerPalettes.asphalt(darkTheme), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            // Glass shelter & transit pole
            drawRoundRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.14f, h * 0.34f), Size(w * 0.44f, h * 0.05f), CornerRadius(4f, 4f))
            drawRect(AssetPaintPalettes.GlassLightTop.copy(alpha = 0.35f), Offset(w * 0.16f, h * 0.39f), Size(w * 0.40f, h * 0.32f))
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.16f, h * 0.39f), Offset(w * 0.16f, h * 0.74f), 4f)
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.56f, h * 0.39f), Offset(w * 0.56f, h * 0.74f), 4f)
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.68f, h * 0.28f), Offset(w * 0.68f, h * 0.74f), 3.5f)
            drawCircle(accent, 9f, Offset(w * 0.68f, h * 0.28f))
        }

        StorySceneSetting.PRISON_YARD -> {
            drawRect(StorySceneComposerPalettes.wallConcrete(darkTheme), Offset(0f, h * 0.36f), Size(w, h * 0.36f))
            drawRect(StorySceneComposerPalettes.asphalt(darkTheme), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
            // Guard tower & chain-link fence lines
            drawRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.74f, h * 0.14f), Size(w * 0.16f, h * 0.22f))
            for (x in 1..11) {
                drawLine(StorySceneComposerPalettes.metalSteel(darkTheme).copy(alpha = 0.55f), Offset(w * (x / 12f), h * 0.32f), Offset(w * (x / 12f), h * 0.72f), 1.8f)
            }
            drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(0f, h * 0.34f), Offset(w, h * 0.34f), 3f)
        }

        StorySceneSetting.AIRPORT -> {
            drawRect(StorySceneComposerPalettes.asphalt(darkTheme), Offset(0f, h * 0.70f), Size(w, h * 0.30f))
            // Terminal glass & air traffic control tower
            drawRect(AssetPaintPalettes.GlassLightBottom.copy(alpha = 0.45f), Offset(w * 0.08f, h * 0.42f), Size(w * 0.52f, h * 0.28f))
            drawRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.72f, h * 0.18f), Size(w * 0.07f, h * 0.52f))
            drawRoundRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.67f, h * 0.12f), Size(w * 0.17f, h * 0.09f), CornerRadius(4f, 4f))
        }

        StorySceneSetting.BEACH -> {
            drawRect(StorySceneComposerPalettes.oceanWater(darkTheme), Offset(0f, h * 0.54f), Size(w, h * 0.22f))
            drawRect(StorySceneComposerPalettes.beachSand(darkTheme), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            // Leaning palm trunk & fronds
            val trunk = Path().apply {
                moveTo(w * 0.14f, h * 0.80f)
                quadraticTo(w * 0.22f, h * 0.48f, w * 0.28f, h * 0.26f)
            }
            drawPath(trunk, StorySceneComposerPalettes.woodDark(darkTheme), style = Stroke(7f, cap = StrokeCap.Round))
            drawCircle(StorySceneComposerPalettes.grassGreen(darkTheme), w * 0.07f, Offset(w * 0.23f, h * 0.24f))
            drawCircle(StorySceneComposerPalettes.grassGreen(darkTheme), w * 0.07f, Offset(w * 0.33f, h * 0.26f))
        }

        StorySceneSetting.VILLAGE_PATH -> {
            drawRect(StorySceneComposerPalettes.hillGreen(darkTheme), Offset(0f, h * 0.56f), Size(w, h * 0.20f))
            drawRect(StorySceneComposerPalettes.soilBrown(darkTheme), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            // Acacia / mango tree canopy + homestead roof silhouettes
            drawRect(StorySceneComposerPalettes.woodDark(darkTheme), Offset(w * 0.20f, h * 0.36f), Size(w * 0.04f, h * 0.28f))
            drawOval(StorySceneComposerPalettes.grassGreen(darkTheme), Offset(w * 0.08f, h * 0.22f), Size(w * 0.28f, h * 0.16f))
            drawRoundRect(StorySceneComposerPalettes.wallWarm(darkTheme), Offset(w * 0.64f, h * 0.46f), Size(w * 0.22f, h * 0.22f), CornerRadius(4f, 4f))
            val roof = Path().apply {
                moveTo(w * 0.60f, h * 0.46f)
                lineTo(w * 0.75f, h * 0.30f)
                lineTo(w * 0.90f, h * 0.46f)
                close()
            }
            drawPath(roof, StorySceneComposerPalettes.woodLight(darkTheme))
        }

        StorySceneSetting.FARM -> {
            drawRect(StorySceneComposerPalettes.hillGreen(darkTheme), Offset(0f, h * 0.54f), Size(w, h * 0.20f))
            drawRect(StorySceneComposerPalettes.soilBrown(darkTheme), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            // Barn & crop rows
            drawRect(StorySceneComposerPalettes.coralAwning(darkTheme), Offset(w * 0.66f, h * 0.40f), Size(w * 0.24f, h * 0.24f))
            for (r in 0..3) {
                drawLine(StorySceneComposerPalettes.grassGreen(darkTheme), Offset(w * 0.06f, h * (0.78f + r * 0.05f)), Offset(w * 0.58f, h * (0.78f + r * 0.05f)), 4f)
            }
        }

        StorySceneSetting.STADIUM -> {
            drawRect(StorySceneComposerPalettes.grassGreen(darkTheme), Offset(0f, h * 0.70f), Size(w, h * 0.30f))
            // Curved stand tiers + tall floodlight towers
            drawRoundRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * 0.14f, h * 0.44f), Size(w * 0.72f, h * 0.26f), CornerRadius(18f, 18f))
            for (f in listOf(0.12f, 0.88f)) {
                drawLine(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(w * f, h * 0.16f), Offset(w * f, h * 0.68f), 4f)
                drawRoundRect(StorySceneComposerPalettes.creamHighlight, Offset(w * f - 14f, h * 0.14f), Size(28f, 10f), CornerRadius(3f, 3f))
            }
        }

        else -> Unit
    }
}

/** Background NPC silhouettes distinct from the foreground speaker avatar. */
internal fun DrawScope.drawNpcSlotSilhouettes(
    slots: List<NpcSlotPlacement>,
    darkTheme: Boolean
) {
    if (slots.isEmpty()) return
    val w = size.width
    val h = size.height
    val ink = StorySceneComposerPalettes.npcSilhouette(darkTheme)
    slots.take(2).forEachIndexed { idx, slot ->
        val cx = if (slot.side < 0) w * (0.14f + idx * 0.09f) else w * (0.86f - idx * 0.09f)
        val r = minOf(w, h) * 0.07f * slot.scale
        val shoulderTop = h * 0.58f
        drawCircle(ink, r, Offset(cx, shoulderTop - r * 1.15f))
        drawOval(ink, Offset(cx - r * 1.65f, shoulderTop), Size(r * 3.3f, r * 3.2f))
    }
}

/** Localized props layer including P34 local transport and mobile money app phone screen. */
internal fun DrawScope.drawScenePropsLayer(
    spec: SceneSpec,
    accent: Color,
    darkTheme: Boolean
) {
    val w = size.width
    val h = size.height
    spec.props.take(3).forEachIndexed { idx, prop ->
        when (prop) {
            SceneProp.LOCAL_TRANSPORT -> {
                val swatch = AssetPaintPalettes.swatchFor(spec.variantSeed)
                val tw = w * 0.24f
                val th = h * 0.30f
                val tx = if (idx == 0) w * 0.68f else w * 0.10f
                val ty = h * 0.62f
                translate(left = tx, top = ty) {
                    drawVehicleSlice(tw, th, spec.countryCode, swatch, darkTheme)
                }
            }

            SceneProp.MONEY_APP_PHONE -> {
                val pw = (w * 0.20f).coerceIn(62f, 122f)
                val ph = (h * 0.36f).coerceIn(54f, 88f)
                val px = w * 0.75f
                val py = h * 0.50f
                drawRoundRect(StorySceneComposerPalettes.phoneBezel, Offset(px, py), Size(pw, ph), CornerRadius(9f, 9f))
                drawRoundRect(StorySceneComposerPalettes.phoneScreen, Offset(px + 4f, py + 5f), Size(pw - 8f, ph - 10f), CornerRadius(6f, 6f))
                val label = spec.moneyAppLabel.take(10)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = StorySceneComposerPalettes.phoneScreenInk.toArgb()
                    textSize = (ph * 0.17f).coerceIn(8.5f, 15f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    px + pw / 2f,
                    py + ph * 0.56f,
                    textPaint
                )
            }

            SceneProp.BOOKS_STACK -> {
                val bx = w * 0.12f
                val by = h * 0.68f
                drawRoundRect(accent, Offset(bx, by), Size(w * 0.11f, h * 0.05f), CornerRadius(3f, 3f))
                drawRoundRect(StorySceneComposerPalettes.brassGold(darkTheme), Offset(bx + 4f, by - h * 0.05f), Size(w * 0.10f, h * 0.05f), CornerRadius(3f, 3f))
            }

            SceneProp.LAPTOP -> {
                val lx = w * 0.16f
                val ly = h * 0.62f
                drawRoundRect(StorySceneComposerPalettes.metalSteel(darkTheme), Offset(lx, ly), Size(w * 0.14f, h * 0.11f), CornerRadius(4f, 4f))
                drawRect(StorySceneComposerPalettes.phoneScreen.copy(alpha = 0.78f), Offset(lx + 4f, ly + 4f), Size(w * 0.14f - 8f, h * 0.08f))
            }

            SceneProp.COFFEE_MUG -> {
                drawRoundRect(Color.White.copy(alpha = 0.90f), Offset(w * 0.24f, h * 0.64f), Size(w * 0.045f, h * 0.075f), CornerRadius(4f, 4f))
            }

            SceneProp.MEDICAL_CHART -> {
                drawRoundRect(Color.White.copy(alpha = 0.90f), Offset(w * 0.14f, h * 0.56f), Size(w * 0.08f, h * 0.16f), CornerRadius(4f, 4f))
            }

            else -> {
                drawCircle(accent.copy(alpha = 0.55f), minOf(w, h) * 0.032f, Offset(w * 0.16f, h * 0.70f))
            }
        }
    }
}

private fun DrawScope.drawVehicleSlice(
    targetW: Float,
    targetH: Float,
    countryCode: String,
    swatch: AssetPaintPalettes.PaintSwatch,
    darkTheme: Boolean
) {
    val scaleX = (targetW / size.width.coerceAtLeast(1f)).coerceAtLeast(0.05f)
    val scaleY = (targetH / size.height.coerceAtLeast(1f)).coerceAtLeast(0.05f)
    scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
        drawVehicleVector(
            archetype = AssetIllustrationArchetype.MASS_TRANSIT_LOCAL,
            countryCode = countryCode,
            swatch = swatch,
            detail = AssetDetailLevel.THUMBNAIL_56,
            darkTheme = darkTheme
        )
    }
}

internal fun DrawScope.drawSceneWeatherParticles(weather: HeroWeather, darkTheme: Boolean) {
    val w = size.width
    val h = size.height
    when (weather) {
        HeroWeather.RAIN -> {
            val dropColor = if (darkTheme) StorySceneComposerPalettes.neonCyan.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.48f)
            for (i in 0..17) {
                val rx = w * ((i * 59 % 100) / 100f)
                val ry = h * ((i * 37 % 76) / 100f)
                drawLine(dropColor, Offset(rx, ry), Offset(rx - 5f, ry + 14f), 2f, StrokeCap.Round)
            }
        }
        HeroWeather.SNOW -> {
            val flake = Color.White.copy(alpha = 0.72f)
            for (i in 0..17) {
                drawCircle(flake, 2.5f + (i % 2), Offset(w * ((i * 43 % 96) / 100f), h * ((i * 29 % 75) / 100f)))
            }
        }
        HeroWeather.DUST_HAZE -> {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, StorySceneComposerPalettes.creamHighlight.copy(alpha = 0.16f))))
        }
        else -> Unit
    }
}
