package com.maisha.game.ui.illustrations

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.maisha.game.ui.theme.AssetPaintPalettes

internal fun DrawScope.drawVehicleVector(
    archetype: AssetIllustrationArchetype,
    countryCode: String,
    swatch: AssetPaintPalettes.PaintSwatch,
    detail: AssetDetailLevel,
    darkTheme: Boolean
) {
    val w = size.width
    val h = size.height
    val showMid = detail != AssetDetailLevel.THUMBNAIL_56
    val showHigh = detail == AssetDetailLevel.HERO_220
    val strokeW = (w * 0.013f).coerceIn(1.2f, 3.2f)
    val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glassBrush = Brush.verticalGradient(
        colors = if (darkTheme) {
            listOf(AssetPaintPalettes.GlassDarkTop, AssetPaintPalettes.GlassDarkBottom)
        } else {
            listOf(AssetPaintPalettes.GlassLightTop, AssetPaintPalettes.GlassLightBottom)
        }
    )

    when (archetype) {
        AssetIllustrationArchetype.BICYCLE -> {
            drawGroundShadow(w * 0.50f, h * 0.78f, w * 0.34f, h * 0.07f)
            val wy = h * 0.65f
            val wr = (minOf(w, h) * 0.145f)
            val leftWx = w * 0.31f
            val rightWx = w * 0.69f
            drawBicycleWheel(leftWx, wy, wr, outline, showMid)
            drawBicycleWheel(rightWx, wy, wr, outline, showMid)
            val frame = Path().apply {
                moveTo(leftWx, wy)
                lineTo(w * 0.45f, h * 0.46f)
                lineTo(w * 0.62f, h * 0.46f)
                lineTo(w * 0.50f, wy)
                close()
            }
            drawPath(frame, swatch.bodyLight, style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Seat post & fork
            drawLine(swatch.outline, Offset(w * 0.45f, h * 0.46f), Offset(w * 0.42f, h * 0.39f), strokeW * 1.2f, StrokeCap.Round)
            drawLine(AssetPaintPalettes.TireRubber, Offset(w * 0.38f, h * 0.39f), Offset(w * 0.46f, h * 0.39f), strokeW * 1.8f, StrokeCap.Round)
            drawLine(swatch.outline, Offset(rightWx, wy), Offset(w * 0.60f, h * 0.38f), strokeW * 1.3f, StrokeCap.Round)
            drawLine(AssetPaintPalettes.TireRubber, Offset(w * 0.57f, h * 0.37f), Offset(w * 0.65f, h * 0.39f), strokeW * 1.5f, StrokeCap.Round)
            if (showHigh) {
                drawCircle(AssetPaintPalettes.AlloyRim, wr * 0.24f, Offset(w * 0.50f, wy))
            }
        }

        AssetIllustrationArchetype.MOTORBIKE -> {
            drawGroundShadow(w * 0.50f, h * 0.78f, w * 0.36f, h * 0.08f)
            val wy = h * 0.66f
            val wr = (minOf(w, h) * 0.14f)
            drawWheel(w * 0.30f, wy, wr, showMid, outline)
            drawWheel(w * 0.70f, wy, wr, showMid, outline)

            // Engine & chassis frame
            drawRoundRect(
                color = AssetPaintPalettes.AlloyRim,
                topLeft = Offset(w * 0.43f, h * 0.56f),
                size = Size(w * 0.16f, h * 0.11f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Tank & sleek tail body
            val tank = Path().apply {
                moveTo(w * 0.27f, h * 0.51f)
                lineTo(w * 0.44f, h * 0.49f)
                lineTo(w * 0.58f, h * 0.41f)
                lineTo(w * 0.66f, h * 0.45f)
                lineTo(w * 0.62f, h * 0.56f)
                lineTo(w * 0.30f, h * 0.56f)
                close()
            }
            val bodyBrush = Brush.verticalGradient(listOf(swatch.bodyLight, swatch.bodyDark), startY = h * 0.40f, endY = h * 0.60f)
            drawPath(tank, bodyBrush)
            drawPath(tank, swatch.outline, style = outline)
            // Seat
            drawRoundRect(
                color = AssetPaintPalettes.TireRubber,
                topLeft = Offset(w * 0.28f, h * 0.47f),
                size = Size(w * 0.20f, h * 0.055f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Front fork & headlight
            drawLine(AssetPaintPalettes.AlloyRim, Offset(w * 0.62f, h * 0.41f), Offset(w * 0.70f, wy), strokeW * 1.4f, StrokeCap.Round)
            drawCircle(AssetPaintPalettes.WarmWindowGlow, wr * 0.32f, Offset(w * 0.69f, h * 0.43f))
            if (showMid) {
                drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.50f, h * 0.44f), Offset(w * 0.61f, h * 0.44f), strokeW, StrokeCap.Round)
            }
            if (showHigh) {
                // Exhaust chrome pipe
                drawRoundRect(
                    color = AssetPaintPalettes.AlloyRim,
                    topLeft = Offset(w * 0.22f, h * 0.61f),
                    size = Size(w * 0.25f, h * 0.045f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        AssetIllustrationArchetype.HATCHBACK,
        AssetIllustrationArchetype.SEDAN,
        AssetIllustrationArchetype.SUV,
        AssetIllustrationArchetype.PICKUP,
        AssetIllustrationArchetype.SPORTS_CAR -> {
            drawCarSilhouette(
                archetype = archetype,
                swatch = swatch,
                glassBrush = glassBrush,
                outline = outline,
                strokeW = strokeW,
                showMid = showMid,
                showHigh = showHigh
            )
        }

        AssetIllustrationArchetype.MINIBUS,
        AssetIllustrationArchetype.MASS_TRANSIT_LOCAL -> {
            drawTransitVehicle(
                isCountryLocal = archetype == AssetIllustrationArchetype.MASS_TRANSIT_LOCAL,
                countryCode = countryCode,
                swatch = swatch,
                glassBrush = glassBrush,
                outline = outline,
                strokeW = strokeW,
                showMid = showMid,
                showHigh = showHigh
            )
        }

        AssetIllustrationArchetype.SPEEDBOAT,
        AssetIllustrationArchetype.YACHT -> {
            drawWatercraft(
                isYacht = archetype == AssetIllustrationArchetype.YACHT,
                swatch = swatch,
                glassBrush = glassBrush,
                outline = outline,
                strokeW = strokeW,
                showMid = showMid,
                showHigh = showHigh
            )
        }

        AssetIllustrationArchetype.PRIVATE_JET -> {
            drawPrivateJet(
                swatch = swatch,
                glassBrush = glassBrush,
                outline = outline,
                strokeW = strokeW,
                showMid = showMid,
                showHigh = showHigh
            )
        }

        else -> Unit
    }
}

private fun DrawScope.drawCarSilhouette(
    archetype: AssetIllustrationArchetype,
    swatch: AssetPaintPalettes.PaintSwatch,
    glassBrush: Brush,
    outline: Stroke,
    strokeW: Float,
    showMid: Boolean,
    showHigh: Boolean
) {
    val w = size.width
    val h = size.height
    drawGroundShadow(w * 0.50f, h * 0.77f, w * 0.42f, h * 0.085f)

    val roofTop = when (archetype) {
        AssetIllustrationArchetype.SUV -> h * 0.31f
        AssetIllustrationArchetype.SPORTS_CAR -> h * 0.41f
        AssetIllustrationArchetype.PICKUP -> h * 0.34f
        else -> h * 0.35f
    }
    val beltY = h * 0.53f
    val bottomY = h * 0.70f

    val bodyPath = Path().apply {
        moveTo(w * 0.12f, bottomY)
        lineTo(w * 0.11f, h * 0.56f)
        when (archetype) {
            AssetIllustrationArchetype.HATCHBACK -> {
                lineTo(w * 0.21f, roofTop)
                lineTo(w * 0.57f, roofTop)
                lineTo(w * 0.73f, beltY)
                lineTo(w * 0.88f, h * 0.56f)
            }
            AssetIllustrationArchetype.SUV -> {
                lineTo(w * 0.17f, roofTop)
                lineTo(w * 0.65f, roofTop)
                lineTo(w * 0.76f, beltY)
                lineTo(w * 0.89f, h * 0.55f)
            }
            AssetIllustrationArchetype.PICKUP -> {
                lineTo(w * 0.13f, beltY)
                lineTo(w * 0.41f, beltY)
                lineTo(w * 0.43f, roofTop)
                lineTo(w * 0.68f, roofTop)
                lineTo(w * 0.77f, beltY)
                lineTo(w * 0.89f, h * 0.56f)
            }
            AssetIllustrationArchetype.SPORTS_CAR -> {
                lineTo(w * 0.26f, beltY)
                lineTo(w * 0.38f, roofTop)
                lineTo(w * 0.62f, roofTop)
                lineTo(w * 0.78f, beltY)
                lineTo(w * 0.91f, h * 0.59f)
            }
            else -> { // SEDAN
                lineTo(w * 0.24f, beltY)
                lineTo(w * 0.34f, roofTop)
                lineTo(w * 0.62f, roofTop)
                lineTo(w * 0.75f, beltY)
                lineTo(w * 0.89f, h * 0.57f)
            }
        }
        lineTo(w * 0.89f, bottomY)
        close()
    }

    val bodyBrush = Brush.verticalGradient(listOf(swatch.bodyLight, swatch.bodyDark), startY = roofTop, endY = bottomY)
    drawPath(bodyPath, bodyBrush)
    drawPath(bodyPath, swatch.outline, style = outline)

    // Cabin glazing
    val windowPath = Path().apply {
        val wTop = roofTop + h * 0.035f
        val wBot = beltY - h * 0.01f
        when (archetype) {
            AssetIllustrationArchetype.PICKUP -> {
                moveTo(w * 0.45f, wTop)
                lineTo(w * 0.65f, wTop)
                lineTo(w * 0.73f, wBot)
                lineTo(w * 0.45f, wBot)
                close()
            }
            AssetIllustrationArchetype.HATCHBACK -> {
                moveTo(w * 0.23f, wTop)
                lineTo(w * 0.55f, wTop)
                lineTo(w * 0.69f, wBot)
                lineTo(w * 0.19f, wBot)
                close()
            }
            AssetIllustrationArchetype.SUV -> {
                moveTo(w * 0.20f, wTop)
                lineTo(w * 0.62f, wTop)
                lineTo(w * 0.72f, wBot)
                lineTo(w * 0.17f, wBot)
                close()
            }
            else -> {
                moveTo(w * 0.36f, wTop)
                lineTo(w * 0.60f, wTop)
                lineTo(w * 0.71f, wBot)
                lineTo(w * 0.28f, wBot)
                close()
            }
        }
    }
    drawPath(windowPath, glassBrush)
    drawPath(windowPath, swatch.outline, style = Stroke(width = strokeW * 0.75f))

    if (showMid) {
        // Belt trim & headlight / taillight
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(w * 0.16f, h * 0.57f),
            end = Offset(w * 0.85f, h * 0.57f),
            strokeWidth = strokeW * 0.9f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = AssetPaintPalettes.WarmWindowGlow,
            topLeft = Offset(w * 0.83f, h * 0.59f),
            size = Size(w * 0.055f, h * 0.045f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = swatch.accentTrim,
            topLeft = Offset(w * 0.115f, h * 0.59f),
            size = Size(w * 0.04f, h * 0.04f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        if (archetype == AssetIllustrationArchetype.SUV) {
            // Roof rails
            drawLine(AssetPaintPalettes.AlloyRim, Offset(w * 0.20f, roofTop - h * 0.02f), Offset(w * 0.62f, roofTop - h * 0.02f), strokeW * 1.1f, StrokeCap.Round)
        } else if (archetype == AssetIllustrationArchetype.SPORTS_CAR) {
            // Rear aero spoiler
            drawLine(swatch.outline, Offset(w * 0.12f, beltY - h * 0.02f), Offset(w * 0.20f, beltY), strokeW * 1.3f, StrokeCap.Round)
        }
    }

    if (showHigh) {
        // Door seam & rocker highlight
        drawLine(swatch.outline.copy(alpha = 0.45f), Offset(w * 0.49f, beltY), Offset(w * 0.49f, bottomY - h * 0.02f), strokeW * 0.7f)
        drawLine(Color.White.copy(alpha = 0.48f), Offset(w * 0.37f, roofTop + h * 0.02f), Offset(w * 0.58f, roofTop + h * 0.02f), strokeW * 0.8f, StrokeCap.Round)
    }

    val wheelR = if (archetype == AssetIllustrationArchetype.SUV || archetype == AssetIllustrationArchetype.PICKUP) {
        minOf(w, h) * 0.118f
    } else {
        minOf(w, h) * 0.105f
    }
    drawWheel(w * 0.28f, bottomY, wheelR, showMid, outline)
    drawWheel(w * 0.72f, bottomY, wheelR, showMid, outline)
}

private fun DrawScope.drawTransitVehicle(
    isCountryLocal: Boolean,
    countryCode: String,
    swatch: AssetPaintPalettes.PaintSwatch,
    glassBrush: Brush,
    outline: Stroke,
    strokeW: Float,
    showMid: Boolean,
    showHigh: Boolean
) {
    val w = size.width
    val h = size.height
    drawGroundShadow(w * 0.50f, h * 0.78f, w * 0.44f, h * 0.085f)
    val upper = countryCode.uppercase()

    // Country-specific silhouette cues from CountryCatalog.commonTransportMode
    if (isCountryLocal && upper == "IN") {
        // Three-wheeler auto-rickshaw silhouette
        val bottomY = h * 0.70f
        val body = Path().apply {
            moveTo(w * 0.23f, bottomY)
            lineTo(w * 0.23f, h * 0.44f)
            quadraticTo(w * 0.30f, h * 0.30f, w * 0.56f, h * 0.31f)
            lineTo(w * 0.71f, h * 0.47f)
            lineTo(w * 0.77f, bottomY)
            close()
        }
        val canopyBrush = Brush.verticalGradient(listOf(AssetPaintPalettes.TransitDanfoYellow, swatch.bodyDark), startY = h * 0.30f, endY = bottomY)
        drawPath(body, canopyBrush)
        drawPath(body, swatch.outline, style = outline)
        drawRoundRect(glassBrush, Offset(w * 0.55f, h * 0.35f), Size(w * 0.14f, h * 0.15f), CornerRadius(4f, 4f))
        drawWheel(w * 0.31f, bottomY, minOf(w, h) * 0.095f, showMid, outline)
        drawWheel(w * 0.69f, bottomY, minOf(w, h) * 0.095f, showMid, outline)
        return
    }

    val (paintTop, paintBottom) = when {
        !isCountryLocal -> swatch.bodyLight to swatch.bodyDark
        upper == "NG" -> AssetPaintPalettes.TransitDanfoYellow to AssetPaintPalettes.TransitDanfoDark
        upper == "GB" -> AssetPaintPalettes.TransitLondonRed to AssetPaintPalettes.TransitLondonDark
        upper in listOf("JP", "FR", "DE", "EG", "MX", "CN") -> AssetPaintPalettes.TransitRailSilver to AssetPaintPalettes.TransitRailBlue
        upper in listOf("US", "CA") -> AssetPaintPalettes.TransitDanfoYellow to AssetPaintPalettes.RoofTileTop
        else -> swatch.bodyLight to swatch.bodyDark
    }

    val topY = if (isCountryLocal && upper == "GB") h * 0.24f else h * 0.31f
    val bottomY = h * 0.70f
    val boxLeft = w * 0.12f
    val boxRight = w * 0.88f
    val bodyBrush = Brush.verticalGradient(listOf(paintTop, paintBottom), startY = topY, endY = bottomY)

    val coachPath = Path().apply {
        moveTo(boxLeft, bottomY)
        lineTo(boxLeft, topY + h * 0.05f)
        quadraticTo(boxLeft, topY, boxLeft + w * 0.05f, topY)
        lineTo(boxRight - w * 0.08f, topY)
        lineTo(boxRight, topY + h * 0.14f)
        lineTo(boxRight, bottomY)
        close()
    }
    drawPath(coachPath, bodyBrush)
    drawPath(coachPath, swatch.outline, style = outline)

    // Upper & lower window band
    val winRows = if (isCountryLocal && upper == "GB") 2 else 1
    for (r in 0 until winRows) {
        val wy = topY + h * (0.06f + r * 0.16f)
        val wh = h * 0.11f
        for (i in 0..3) {
            val wx = boxLeft + w * (0.06f + i * 0.165f)
            drawRoundRect(
                brush = glassBrush,
                topLeft = Offset(wx, wy),
                size = Size(w * 0.13f, wh),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }

    if (showMid) {
        // Distinctive racing stripe (matatu / danfo / jeepney) or rail pinstripe
        drawRect(
            color = swatch.accentTrim.copy(alpha = 0.82f),
            topLeft = Offset(boxLeft + strokeW, h * 0.56f),
            size = Size((boxRight - boxLeft) - strokeW * 2f, h * 0.045f)
        )
        drawRoundRect(
            color = AssetPaintPalettes.WarmWindowGlow,
            topLeft = Offset(boxRight - w * 0.055f, h * 0.61f),
            size = Size(w * 0.045f, h * 0.045f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }

    if (showHigh && isCountryLocal && (upper == "KE" || upper == "PH")) {
        // Roof carrier rack on matatu / jeepney
        drawLine(AssetPaintPalettes.AlloyRim, Offset(boxLeft + w * 0.08f, topY - h * 0.03f), Offset(boxRight - w * 0.18f, topY - h * 0.03f), strokeW * 1.1f, StrokeCap.Round)
    }

    val wheelR = minOf(w, h) * 0.10f
    drawWheel(w * 0.27f, bottomY, wheelR, showMid, outline)
    drawWheel(w * 0.72f, bottomY, wheelR, showMid, outline)
}

private fun DrawScope.drawWatercraft(
    isYacht: Boolean,
    swatch: AssetPaintPalettes.PaintSwatch,
    glassBrush: Brush,
    outline: Stroke,
    strokeW: Float,
    showMid: Boolean,
    showHigh: Boolean
) {
    val w = size.width
    val h = size.height
    val waterY = h * 0.70f

    // Water band & wake
    val waterBrush = Brush.verticalGradient(listOf(AssetPaintPalettes.SeaWaterTop, AssetPaintPalettes.SeaWaterBottom), startY = waterY - h * 0.03f, endY = h * 0.90f)
    drawRoundRect(waterBrush, Offset(w * 0.06f, waterY), Size(w * 0.88f, h * 0.14f), CornerRadius(18f, 18f))

    // Superstructure / deck
    val hullTopY = h * 0.54f
    val cabinPath = Path().apply {
        if (isYacht) {
            moveTo(w * 0.24f, hullTopY)
            lineTo(w * 0.30f, h * 0.33f)
            lineTo(w * 0.62f, h * 0.33f)
            lineTo(w * 0.74f, hullTopY)
        } else {
            moveTo(w * 0.28f, hullTopY)
            lineTo(w * 0.40f, h * 0.40f)
            lineTo(w * 0.60f, h * 0.40f)
            lineTo(w * 0.70f, hullTopY)
        }
        close()
    }
    drawPath(cabinPath, Brush.verticalGradient(listOf(Color.White, swatch.bodyLight)))
    drawPath(cabinPath, swatch.outline, style = Stroke(width = strokeW * 0.85f))

    // Hull
    val hull = Path().apply {
        moveTo(w * 0.12f, hullTopY)
        lineTo(w * 0.88f, hullTopY - h * 0.03f)
        lineTo(w * 0.77f, waterY + h * 0.02f)
        lineTo(w * 0.18f, waterY + h * 0.02f)
        close()
    }
    val hullBrush = Brush.verticalGradient(listOf(swatch.bodyLight, swatch.bodyDark), startY = hullTopY, endY = waterY)
    drawPath(hull, hullBrush)
    drawPath(hull, swatch.outline, style = outline)

    if (showMid) {
        drawRoundRect(glassBrush, Offset(w * 0.36f, if (isYacht) h * 0.37f else h * 0.43f), Size(w * 0.24f, h * 0.07f), CornerRadius(6f, 6f))
        if (isYacht) {
            drawCircle(AssetPaintPalettes.WarmWindowGlow, minOf(w, h) * 0.025f, Offset(w * 0.34f, h * 0.61f))
            drawCircle(AssetPaintPalettes.WarmWindowGlow, minOf(w, h) * 0.025f, Offset(w * 0.44f, h * 0.61f))
            drawCircle(AssetPaintPalettes.WarmWindowGlow, minOf(w, h) * 0.025f, Offset(w * 0.54f, h * 0.61f))
        }
    }
    if (showHigh) {
        drawLine(Color.White.copy(alpha = 0.75f), Offset(w * 0.14f, waterY + h * 0.05f), Offset(w * 0.44f, waterY + h * 0.05f), strokeW * 1.1f, StrokeCap.Round)
    }
}

private fun DrawScope.drawPrivateJet(
    swatch: AssetPaintPalettes.PaintSwatch,
    glassBrush: Brush,
    outline: Stroke,
    strokeW: Float,
    showMid: Boolean,
    showHigh: Boolean
) {
    val w = size.width
    val h = size.height
    drawGroundShadow(w * 0.50f, h * 0.80f, w * 0.40f, h * 0.075f)

    // Swept vertical tail fin
    val tail = Path().apply {
        moveTo(w * 0.16f, h * 0.47f)
        lineTo(w * 0.11f, h * 0.22f)
        lineTo(w * 0.24f, h * 0.22f)
        lineTo(w * 0.32f, h * 0.46f)
        close()
    }
    drawPath(tail, Brush.verticalGradient(listOf(swatch.bodyLight, swatch.bodyDark)))
    drawPath(tail, swatch.outline, style = outline)

    // Sleek fuselage
    val fuselage = Path().apply {
        moveTo(w * 0.16f, h * 0.53f)
        lineTo(w * 0.22f, h * 0.43f)
        lineTo(w * 0.76f, h * 0.43f)
        quadraticTo(w * 0.92f, h * 0.46f, w * 0.92f, h * 0.51f)
        quadraticTo(w * 0.88f, h * 0.57f, w * 0.73f, h * 0.57f)
        lineTo(w * 0.18f, h * 0.55f)
        close()
    }
    drawPath(fuselage, Brush.verticalGradient(listOf(Color.White, AssetPaintPalettes.AlloyRim)))
    drawPath(fuselage, swatch.outline, style = outline)

    // Main swept wing
    val wing = Path().apply {
        moveTo(w * 0.43f, h * 0.52f)
        lineTo(w * 0.28f, h * 0.69f)
        lineTo(w * 0.43f, h * 0.69f)
        lineTo(w * 0.63f, h * 0.53f)
        close()
    }
    drawPath(wing, Brush.verticalGradient(listOf(swatch.bodyLight, swatch.bodyDark)))
    drawPath(wing, swatch.outline, style = outline)

    if (showMid) {
        // Cockpit windscreen & cheatline
        drawRoundRect(glassBrush, Offset(w * 0.74f, h * 0.45f), Size(w * 0.11f, h * 0.048f), CornerRadius(5f, 5f))
        drawLine(swatch.bodyDark, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.73f, h * 0.50f), strokeW * 1.1f, StrokeCap.Round)
    }
    if (showHigh) {
        for (i in 0..4) {
            drawCircle(glassBrush, minOf(w, h) * 0.018f, Offset(w * (0.36f + i * 0.068f), h * 0.47f))
        }
    }
}

private fun DrawScope.drawBicycleWheel(cx: Float, cy: Float, r: Float, outline: Stroke, showMid: Boolean) {
    drawCircle(AssetPaintPalettes.TireRubber, r, Offset(cx, cy), style = Stroke(width = outline.width * 1.7f))
    drawCircle(AssetPaintPalettes.AlloyRim, r * 0.20f, Offset(cx, cy))
    if (showMid) {
        val spStroke = outline.width * 0.55f
        drawLine(AssetPaintPalettes.AlloyRim, Offset(cx - r * 0.7f, cy), Offset(cx + r * 0.7f, cy), spStroke)
        drawLine(AssetPaintPalettes.AlloyRim, Offset(cx, cy - r * 0.7f), Offset(cx, cy + r * 0.7f), spStroke)
    }
}

private fun DrawScope.drawWheel(cx: Float, cy: Float, r: Float, showMid: Boolean, outline: Stroke) {
    drawCircle(AssetPaintPalettes.TireRubber, r, Offset(cx, cy))
    drawCircle(AssetPaintPalettes.AlloyRim, r * 0.54f, Offset(cx, cy))
    if (showMid) {
        drawCircle(AssetPaintPalettes.TireRubber, r * 0.22f, Offset(cx, cy))
    }
    drawCircle(Color.Black.copy(alpha = 0.35f), r, Offset(cx, cy), style = Stroke(width = outline.width * 0.6f))
}

internal fun DrawScope.drawGroundShadow(cx: Float, cy: Float, rx: Float, ry: Float) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(cx, cy),
            radius = rx
        ),
        topLeft = Offset(cx - rx, cy - ry * 0.6f),
        size = Size(rx * 2f, ry * 1.2f)
    )
}
