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

internal fun DrawScope.drawPropertyOrRelicVector(
    archetype: AssetIllustrationArchetype,
    catalogId: String,
    swatch: AssetPaintPalettes.PaintSwatch,
    detail: AssetDetailLevel,
    darkTheme: Boolean
) {
    val w = size.width
    val h = size.height
    val showMid = detail != AssetDetailLevel.THUMBNAIL_56
    val showHigh = detail == AssetDetailLevel.HERO_220
    val strokeW = (w * 0.012f).coerceIn(1.2f, 3.0f)
    val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glassBrush = Brush.verticalGradient(
        colors = if (darkTheme) {
            listOf(AssetPaintPalettes.GlassDarkTop, AssetPaintPalettes.GlassDarkBottom)
        } else {
            listOf(AssetPaintPalettes.GlassLightTop, AssetPaintPalettes.GlassLightBottom)
        }
    )
    val slateRoofBrush = Brush.verticalGradient(listOf(AssetPaintPalettes.RoofSlateTop, AssetPaintPalettes.RoofSlateBottom))
    val tileRoofBrush = Brush.verticalGradient(listOf(AssetPaintPalettes.RoofTileTop, AssetPaintPalettes.RoofTileBottom))
    val wallBrush = Brush.verticalGradient(
        colors = listOf(
            lerp(swatch.bodyLight, Color.White, if (darkTheme) 0.12f else 0.48f),
            lerp(swatch.bodyDark, Color.White, if (darkTheme) 0.04f else 0.25f)
        )
    )
    val turfColor = if (darkTheme) AssetPaintPalettes.TurfDark else AssetPaintPalettes.TurfLight

    when (archetype) {
        AssetIllustrationArchetype.RENTED_ROOM -> {
            drawGroundShadow(w * 0.50f, h * 0.80f, w * 0.36f, h * 0.07f)
            // Compact studio room / flat block
            drawBuildingBlock(w * 0.24f, h * 0.28f, w * 0.52f, h * 0.48f, wallBrush, slateRoofBrush, swatch.outline, outline, pitched = false)
            // Warm studio window & door + rooftop tank / AC cube
            drawRoundRect(glassBrush, Offset(w * 0.30f, h * 0.38f), Size(w * 0.22f, h * 0.15f), CornerRadius(3f, 3f))
            drawRoundRect(AssetPaintPalettes.WarmWindowGlow.copy(alpha = 0.72f), Offset(w * 0.32f, h * 0.40f), Size(w * 0.18f, h * 0.11f), CornerRadius(2f, 2f))
            drawDoor(w * 0.58f, h * 0.56f, w * 0.11f, h * 0.20f, swatch.bodyDark)
            if (showMid) {
                drawRoundRect(AssetPaintPalettes.AlloyRim, Offset(w * 0.62f, h * 0.39f), Size(w * 0.09f, h * 0.07f), CornerRadius(2f, 2f))
            }
            if (showHigh) {
                drawLine(swatch.outline, Offset(w * 0.28f, h * 0.56f), Offset(w * 0.54f, h * 0.56f), strokeW * 1.1f, StrokeCap.Round)
            }
        }

        AssetIllustrationArchetype.APARTMENT -> {
            drawGroundShadow(w * 0.50f, h * 0.82f, w * 0.40f, h * 0.075f)
            drawBuildingBlock(w * 0.22f, h * 0.18f, w * 0.56f, h * 0.60f, wallBrush, slateRoofBrush, swatch.outline, outline, pitched = false)
            for (floor in 0..2) {
                val wy = h * (0.24f + floor * 0.16f)
                for (col in 0..2) {
                    val wx = w * (0.27f + col * 0.16f)
                    drawRoundRect(
                        color = if ((floor + col) % 2 == 0) AssetPaintPalettes.WarmWindowGlow else AssetPaintPalettes.GlassLightBottom,
                        topLeft = Offset(wx, wy),
                        size = Size(w * 0.11f, h * 0.09f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
            drawDoor(w * 0.44f, h * 0.64f, w * 0.12f, h * 0.14f, swatch.bodyDark)
            if (showMid) {
                // Rooftop awning parapet line
                drawLine(swatch.accentTrim, Offset(w * 0.22f, h * 0.18f), Offset(w * 0.78f, h * 0.18f), strokeW * 1.4f)
            }
            if (showHigh) {
                drawRect(swatch.outline.copy(alpha = 0.45f), Offset(w * 0.26f, h * 0.49f), Size(w * 0.13f, h * 0.02f))
                drawRect(swatch.outline.copy(alpha = 0.45f), Offset(w * 0.59f, h * 0.33f), Size(w * 0.13f, h * 0.02f))
            }
        }

        AssetIllustrationArchetype.TOWNHOUSE -> {
            drawGroundShadow(w * 0.50f, h * 0.81f, w * 0.42f, h * 0.075f)
            drawRoundRect(turfColor, Offset(w * 0.12f, h * 0.74f), Size(w * 0.76f, h * 0.08f), CornerRadius(12f, 12f))
            drawBuildingBlock(w * 0.18f, h * 0.31f, w * 0.32f, h * 0.46f, wallBrush, tileRoofBrush, swatch.outline, outline, pitched = true)
            drawBuildingBlock(w * 0.50f, h * 0.34f, w * 0.32f, h * 0.43f, wallBrush, slateRoofBrush, swatch.outline, outline, pitched = true)
            drawDoor(w * 0.28f, h * 0.58f, w * 0.10f, h * 0.19f, swatch.bodyDark)
            drawDoor(w * 0.62f, h * 0.60f, w * 0.10f, h * 0.17f, swatch.bodyDark)
            drawWindowGrid(w * 0.23f, h * 0.39f, 2, 1, w * 0.20f, h * 0.12f, AssetPaintPalettes.WarmWindowGlow)
            drawWindowGrid(w * 0.55f, h * 0.41f, 2, 1, w * 0.20f, h * 0.12f, AssetPaintPalettes.GlassLightBottom, glassBrush)
        }

        AssetIllustrationArchetype.BUNGALOW -> {
            drawGroundShadow(w * 0.50f, h * 0.81f, w * 0.44f, h * 0.075f)
            drawRoundRect(turfColor, Offset(w * 0.10f, h * 0.74f), Size(w * 0.80f, h * 0.08f), CornerRadius(12f, 12f))
            drawBuildingBlock(w * 0.16f, h * 0.41f, w * 0.68f, h * 0.36f, wallBrush, tileRoofBrush, swatch.outline, outline, pitched = true)
            drawDoor(w * 0.44f, h * 0.57f, w * 0.12f, h * 0.20f, swatch.bodyDark)
            drawRoundRect(AssetPaintPalettes.WarmWindowGlow, Offset(w * 0.22f, h * 0.50f), Size(w * 0.14f, h * 0.13f), CornerRadius(3f, 3f))
            drawRoundRect(AssetPaintPalettes.WarmWindowGlow, Offset(w * 0.64f, h * 0.50f), Size(w * 0.14f, h * 0.13f), CornerRadius(3f, 3f))
            if (showMid) {
                // Chimney
                drawRect(AssetPaintPalettes.WoodTimber, Offset(w * 0.68f, h * 0.22f), Size(w * 0.07f, h * 0.13f))
            }
            if (showHigh) {
                // Garden shrubs
                drawCircle(swatch.accentTrim.copy(alpha = 0.75f), minOf(w, h) * 0.065f, Offset(w * 0.15f, h * 0.73f))
                drawCircle(swatch.accentTrim.copy(alpha = 0.75f), minOf(w, h) * 0.065f, Offset(w * 0.85f, h * 0.73f))
            }
        }

        AssetIllustrationArchetype.RURAL_HOMESTEAD,
        AssetIllustrationArchetype.LAND_PLOT -> {
            drawGroundShadow(w * 0.50f, h * 0.81f, w * 0.44f, h * 0.07f)
            // Rolling fertile plot mound
            val hill = Path().apply {
                moveTo(w * 0.08f, h * 0.78f)
                quadraticTo(w * 0.48f, h * 0.56f, w * 0.92f, h * 0.78f)
                close()
            }
            drawPath(hill, Brush.verticalGradient(listOf(swatch.accentTrim, turfColor)))
            if (archetype == AssetIllustrationArchetype.RURAL_HOMESTEAD) {
                drawBuildingBlock(w * 0.22f, h * 0.45f, w * 0.42f, h * 0.30f, wallBrush, tileRoofBrush, swatch.outline, outline, pitched = true)
                drawDoor(w * 0.38f, h * 0.58f, w * 0.10f, h * 0.17f, AssetPaintPalettes.WoodTimber)
            }
            // Fruit/shade tree
            val treeX = if (archetype == AssetIllustrationArchetype.LAND_PLOT) w * 0.48f else w * 0.76f
            drawRect(AssetPaintPalettes.WoodTimberDark, Offset(treeX - w * 0.02f, h * 0.53f), Size(w * 0.04f, h * 0.22f))
            drawCircle(swatch.bodyLight, minOf(w, h) * 0.12f, Offset(treeX, h * 0.46f))
            if (showHigh) {
                drawLine(AssetPaintPalettes.WoodTimber, Offset(w * 0.14f, h * 0.74f), Offset(w * 0.86f, h * 0.74f), strokeW)
            }
        }

        AssetIllustrationArchetype.VILLA -> {
            drawGroundShadow(w * 0.50f, h * 0.82f, w * 0.46f, h * 0.08f)
            drawRoundRect(turfColor, Offset(w * 0.08f, h * 0.74f), Size(w * 0.84f, h * 0.08f), CornerRadius(14f, 14f))
            // Main two-wing villa
            drawBuildingBlock(w * 0.14f, h * 0.38f, w * 0.72f, h * 0.39f, wallBrush, tileRoofBrush, swatch.outline, outline, pitched = true)
            drawRoundRect(glassBrush, Offset(w * 0.42f, h * 0.46f), Size(w * 0.16f, h * 0.31f), CornerRadius(12f, 12f))
            drawRoundRect(AssetPaintPalettes.WarmWindowGlow, Offset(w * 0.20f, h * 0.48f), Size(w * 0.14f, h * 0.14f), CornerRadius(4f, 4f))
            drawRoundRect(AssetPaintPalettes.WarmWindowGlow, Offset(w * 0.66f, h * 0.48f), Size(w * 0.14f, h * 0.14f), CornerRadius(4f, 4f))
            if (showMid) {
                // Courtyard arch trim
                drawArc(
                    color = swatch.bodyDark,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.41f, h * 0.45f),
                    size = Size(w * 0.18f, h * 0.12f),
                    style = Stroke(width = strokeW * 1.3f)
                )
            }
        }

        AssetIllustrationArchetype.MANSION -> {
            drawGroundShadow(w * 0.50f, h * 0.82f, w * 0.47f, h * 0.085f)
            drawRoundRect(turfColor, Offset(w * 0.06f, h * 0.75f), Size(w * 0.88f, h * 0.08f), CornerRadius(14f, 14f))
            // Side wings + grand portico center
            drawBuildingBlock(w * 0.10f, h * 0.42f, w * 0.80f, h * 0.36f, wallBrush, slateRoofBrush, swatch.outline, outline, pitched = true)
            drawBuildingBlock(w * 0.33f, h * 0.26f, w * 0.34f, h * 0.52f, wallBrush, slateRoofBrush, swatch.outline, outline, pitched = true)
            // Portico columns
            for (c in listOf(0.38f, 0.46f, 0.54f, 0.62f)) {
                drawLine(Color.White.copy(alpha = 0.85f), Offset(w * c, h * 0.44f), Offset(w * c, h * 0.77f), strokeW * 1.5f)
            }
            drawDoor(w * 0.45f, h * 0.60f, w * 0.10f, h * 0.18f, swatch.bodyDark)
            if (showHigh) {
                drawWindowGrid(w * 0.14f, h * 0.50f, 2, 1, w * 0.15f, h * 0.13f, AssetPaintPalettes.WarmWindowGlow)
                drawWindowGrid(w * 0.71f, h * 0.50f, 2, 1, w * 0.15f, h * 0.13f, AssetPaintPalettes.WarmWindowGlow)
            }
        }

        AssetIllustrationArchetype.PENTHOUSE -> {
            drawGroundShadow(w * 0.50f, h * 0.82f, w * 0.42f, h * 0.075f)
            drawBuildingBlock(w * 0.20f, h * 0.22f, w * 0.60f, h * 0.56f, wallBrush, slateRoofBrush, swatch.outline, outline, pitched = false)
            // Full-width glass terrace penthouses
            drawRoundRect(glassBrush, Offset(w * 0.24f, h * 0.26f), Size(w * 0.52f, h * 0.17f), CornerRadius(4f, 4f))
            drawRoundRect(glassBrush, Offset(w * 0.24f, h * 0.47f), Size(w * 0.52f, h * 0.13f), CornerRadius(4f, 4f))
            drawDoor(w * 0.44f, h * 0.64f, w * 0.12f, h * 0.14f, AssetPaintPalettes.WarmWindowGlow)
            if (showMid) {
                // Rooftop infinity railing + canopy
                drawLine(swatch.accentTrim, Offset(w * 0.22f, h * 0.18f), Offset(w * 0.78f, h * 0.18f), strokeW * 1.4f, StrokeCap.Round)
            }
            if (showHigh) {
                drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.27f, h * 0.30f), Offset(w * 0.42f, h * 0.40f), strokeW, StrokeCap.Round)
            }
        }

        AssetIllustrationArchetype.HEIRLOOM_RELIC -> {
            drawHeirloomRelic(catalogId, swatch, outline, strokeW, showMid, showHigh)
        }

        else -> Unit
    }
}

private fun DrawScope.drawBuildingBlock(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    wallBrush: Brush,
    roofBrush: Brush,
    outlineColor: Color,
    outline: Stroke,
    pitched: Boolean
) {
    drawRoundRect(wallBrush, Offset(x, y), Size(width, height), CornerRadius(4f, 4f))
    drawRoundRect(outlineColor, Offset(x, y), Size(width, height), CornerRadius(4f, 4f), style = outline)
    if (pitched) {
        val roof = Path().apply {
            moveTo(x - width * 0.06f, y + height * 0.04f)
            lineTo(x + width * 0.50f, (y - height * 0.26f).coerceAtLeast(size.height * 0.08f))
            lineTo(x + width * 1.06f, y + height * 0.04f)
            close()
        }
        drawPath(roof, roofBrush)
        drawPath(roof, outlineColor, style = outline)
    } else {
        drawRoundRect(roofBrush, Offset(x - width * 0.03f, y - height * 0.04f), Size(width * 1.06f, height * 0.07f), CornerRadius(3f, 3f))
    }
}

private fun DrawScope.drawDoor(x: Float, y: Float, w: Float, h: Float, fill: Color) {
    drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(3f, 3f))
    drawCircle(AssetPaintPalettes.WarmWindowGlow, minOf(w, h) * 0.12f, Offset(x + w * 0.78f, y + h * 0.54f))
}

private fun DrawScope.drawWindowGrid(
    x: Float,
    y: Float,
    cols: Int,
    rows: Int,
    gridW: Float,
    gridH: Float,
    color: Color,
    brush: Brush? = null
) {
    val cellW = gridW / cols * 0.78f
    val cellH = gridH / rows * 0.78f
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val tl = Offset(x + c * (gridW / cols), y + r * (gridH / rows))
            if (brush != null) {
                drawRoundRect(brush, tl, Size(cellW, cellH), CornerRadius(2f, 2f))
            } else {
                drawRoundRect(color, tl, Size(cellW, cellH), CornerRadius(2f, 2f))
            }
        }
    }
}

private fun DrawScope.drawHeirloomRelic(
    catalogId: String,
    swatch: AssetPaintPalettes.PaintSwatch,
    outline: Stroke,
    strokeW: Float,
    showMid: Boolean,
    showHigh: Boolean
) {
    val w = size.width
    val h = size.height
    drawGroundShadow(w * 0.50f, h * 0.80f, w * 0.30f, h * 0.07f)
    val cx = w * 0.50f
    val cy = h * 0.48f
    val r = minOf(w, h) * 0.25f

    when {
        catalogId.contains("gem") || catalogId.contains("ring") || catalogId.contains("locket") -> {
            val gem = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.9f, cy - r * 0.15f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.9f, cy - r * 0.15f)
                close()
            }
            drawPath(gem, Brush.verticalGradient(listOf(swatch.accentTrim, swatch.bodyDark)))
            drawPath(gem, swatch.outline, style = outline)
            if (showMid) {
                drawLine(Color.White.copy(alpha = 0.65f), Offset(cx - r * 0.45f, cy - r * 0.2f), Offset(cx + r * 0.45f, cy - r * 0.2f), strokeW)
            }
        }
        else -> {
            // Classic heirloom medallion / compass / pocket watch crown + dial
            drawCircle(
                color = AssetPaintPalettes.AlloyRim,
                radius = r * 0.25f,
                center = Offset(cx, cy - r * 1.15f),
                style = Stroke(width = strokeW * 1.4f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(AssetPaintPalettes.WarmWindowGlow, swatch.bodyDark)),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(swatch.outline, r, Offset(cx, cy), style = outline)
            drawCircle(Color.White.copy(alpha = 0.88f), r * 0.72f, Offset(cx, cy))
            if (showMid) {
                drawLine(swatch.outline, Offset(cx, cy), Offset(cx, cy - r * 0.48f), strokeW * 1.2f, StrokeCap.Round)
                drawLine(swatch.bodyDark, Offset(cx, cy), Offset(cx + r * 0.36f, cy + r * 0.15f), strokeW, StrokeCap.Round)
            }
            if (showHigh) {
                drawCircle(swatch.bodyDark, r * 0.08f, Offset(cx, cy))
            }
        }
    }
}
