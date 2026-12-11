package com.maisha.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.maisha.game.data.model.Character
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalIsDarkTheme
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.rememberShouldRunIdleAnimation

/**
 * Procedural life-stage and status backdrop types for the hero header.
 */
enum class StageBackdropType {
    INFANCY_CHILDHOOD,
    SCHOOL_CAMPUS,
    CAREER_SKYLINE,
    ELDERHOOD,
    PRISON,
    HOSPITAL
}

/**
 * Resolves the active backdrop type from the character's live state.
 */
fun resolveStageBackdrop(character: Character): StageBackdropType {
    return when {
        character.criminalRecord.currentlyIncarcerated -> StageBackdropType.PRISON
        character.stats.health < 25 -> StageBackdropType.HOSPITAL
        character.age < 13 -> StageBackdropType.INFANCY_CHILDHOOD
        character.education.stage.name != "NONE" &&
            (character.age in 13..22 || character.education.stage.name == "UNIVERSITY") -> StageBackdropType.SCHOOL_CAMPUS
        character.age >= 60 -> StageBackdropType.ELDERHOOD
        else -> StageBackdropType.CAREER_SKYLINE
    }
}

private object BackdropPalette {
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
    val LightPrisonBarHighlight = Color(0xFFFFFFFF).copy(alpha = 0.35f)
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

/**
 * Lightweight, 100% offline procedural Canvas scene backdrop adapting cleanly to both light
 * (warm sunrise daylight) and dark (warm espresso dusk) themes.
 * Caches all Brushes and Paths via [Modifier.drawWithCache] so DrawScope performs zero allocations per frame.
 */
@Composable
fun StageBackdropCanvas(
    stageType: StageBackdropType,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalIsDarkTheme.current
) {
    key(stageType, darkTheme) {
        Spacer(
            modifier = modifier.clipToBounds().drawWithCache {
                val w = size.width
                val h = size.height
                when (stageType) {
                    StageBackdropType.INFANCY_CHILDHOOD -> {
                        val grad = if (darkTheme) BackdropPalette.ChildhoodGradient else BackdropPalette.LightChildhoodGradient
                        val sunOut = if (darkTheme) BackdropPalette.ChildhoodSunOuter else BackdropPalette.LightChildhoodSunOuter
                        val sunIn = if (darkTheme) BackdropPalette.ChildhoodSunInner else BackdropPalette.LightChildhoodSunInner
                        val hill = if (darkTheme) BackdropPalette.ChildhoodHill else BackdropPalette.LightChildhoodHill
                        val b1Col = if (darkTheme) BackdropPalette.ChildhoodBubble1 else BackdropPalette.LightChildhoodBubble1
                        val b2Col = if (darkTheme) BackdropPalette.ChildhoodBubble2 else BackdropPalette.LightChildhoodBubble2
                        val b3Col = if (darkTheme) BackdropPalette.ChildhoodBubble3 else BackdropPalette.LightChildhoodBubble3
                        val brush = Brush.verticalGradient(grad)
                        val hillPath = Path().apply {
                            moveTo(0f, h * 0.65f)
                            cubicTo(w * 0.25f, h * 0.55f, w * 0.6f, h * 0.75f, w, h * 0.62f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        val sunCenter = Offset(w * 0.90f, h * 0.08f)
                        val b1 = Offset(w * 0.14f, h * 0.35f)
                        val b2 = Offset(w * 0.34f, h * 0.20f)
                        val b3 = Offset(w * 0.76f, h * 0.42f)
                        onDrawBehind {
                            drawRect(brush = brush)
                            drawCircle(sunOut, radius = h * 0.7f, center = sunCenter)
                            drawCircle(sunIn, radius = h * 0.42f, center = sunCenter)
                            drawPath(path = hillPath, color = hill)
                            drawCircle(b1Col, radius = 6f, center = b1)
                            drawCircle(b2Col, radius = 9f, center = b2)
                            drawCircle(b3Col, radius = 5f, center = b3)
                        }
                    }
                    StageBackdropType.SCHOOL_CAMPUS -> {
                        val grad = if (darkTheme) BackdropPalette.CampusGradient else BackdropPalette.LightCampusGradient
                        val col = if (darkTheme) BackdropPalette.CampusCol else BackdropPalette.LightCampusCol
                        val arch = if (darkTheme) BackdropPalette.CampusArch else BackdropPalette.LightCampusArch
                        val cap = if (darkTheme) BackdropPalette.CampusCap else BackdropPalette.LightCampusCap
                        val brush = Brush.verticalGradient(grad)
                        val colOffsets = Array(6) { i -> Offset(w * (0.15f + i * 0.14f), h * 0.25f) }
                        val colSize = Size(8f, h * 0.75f)
                        val archPath = Path().apply {
                            moveTo(w * 0.05f, h * 0.35f)
                            lineTo(w * 0.5f, h * 0.08f)
                            lineTo(w * 0.95f, h * 0.35f)
                            lineTo(w * 0.95f, h * 0.40f)
                            lineTo(w * 0.05f, h * 0.40f)
                            close()
                        }
                        val capPath = Path().apply {
                            moveTo(w * 0.85f, h * 0.22f)
                            lineTo(w * 0.92f, h * 0.17f)
                            lineTo(w * 0.99f, h * 0.22f)
                            lineTo(w * 0.92f, h * 0.27f)
                            close()
                        }
                        onDrawBehind {
                            drawRect(brush = brush)
                            for (pos in colOffsets) {
                                drawRect(color = col, topLeft = pos, size = colSize)
                            }
                            drawPath(path = archPath, color = arch)
                            drawPath(path = capPath, color = cap)
                        }
                    }
                    StageBackdropType.CAREER_SKYLINE -> {
                        val grad = if (darkTheme) BackdropPalette.SkylineGradient else BackdropPalette.LightSkylineGradient
                        val tower = if (darkTheme) BackdropPalette.SkylineTower else BackdropPalette.LightSkylineTower
                        val spire = if (darkTheme) BackdropPalette.SkylineSpire else BackdropPalette.LightSkylineSpire
                        val trend = if (darkTheme) BackdropPalette.SkylineTrend else BackdropPalette.LightSkylineTrend
                        val brush = Brush.verticalGradient(grad)
                        val towerSpecs = arrayOf(
                            floatArrayOf(0.02f, 0.22f, 0.48f),
                            floatArrayOf(0.18f, 0.16f, 0.32f),
                            floatArrayOf(0.32f, 0.20f, 0.55f),
                            floatArrayOf(0.50f, 0.18f, 0.38f),
                            floatArrayOf(0.66f, 0.22f, 0.60f),
                            floatArrayOf(0.85f, 0.14f, 0.42f)
                        )
                        val towerRects = Array(towerSpecs.size) { idx ->
                            val spec = towerSpecs[idx]
                            Offset(w * spec[0], h * spec[2]) to Size(w * spec[1], h * (1f - spec[2]))
                        }
                        val spires = towerSpecs.filter { it[2] < 0.45f }.map { spec ->
                            val cx = w * spec[0] + (w * spec[1]) / 2f
                            val y = h * spec[2]
                            Offset(cx, y) to Offset(cx, y - 14f)
                        }.toTypedArray()
                        val trendPath = Path().apply {
                            moveTo(0f, h * 0.85f)
                            lineTo(w * 0.35f, h * 0.72f)
                            lineTo(w * 0.65f, h * 0.58f)
                            lineTo(w, h * 0.40f)
                        }
                        onDrawBehind {
                            drawRect(brush = brush)
                            for ((tl, sz) in towerRects) {
                                drawRect(color = tower, topLeft = tl, size = sz)
                            }
                            for ((start, end) in spires) {
                                drawLine(color = spire, start = start, end = end, strokeWidth = 2.5f)
                            }
                            drawPath(path = trendPath, color = trend, style = BackdropPalette.Stroke2f)
                        }
                    }
                    StageBackdropType.ELDERHOOD -> {
                        val grad = if (darkTheme) BackdropPalette.ElderhoodGradient else BackdropPalette.LightElderhoodGradient
                        val sunCol = if (darkTheme) BackdropPalette.ElderhoodSun else BackdropPalette.LightElderhoodSun
                        val rayCol = if (darkTheme) BackdropPalette.ElderhoodRay else BackdropPalette.LightElderhoodRay
                        val horizonCol = if (darkTheme) BackdropPalette.ElderhoodHorizon else BackdropPalette.LightElderhoodHorizon
                        val brush = Brush.verticalGradient(grad)
                        val sunCenter = Offset(w * 0.5f, h * 1.05f)
                        val rays = (-60..60 step 20).map { angle ->
                            val rad = Math.toRadians(angle.toDouble() - 90.0)
                            Offset(
                                sunCenter.x + (w * 0.8f * Math.cos(rad)).toFloat(),
                                sunCenter.y + (w * 0.8f * Math.sin(rad)).toFloat()
                            )
                        }.toTypedArray()
                        val horizonL = Offset(0f, h * 0.82f)
                        val horizonR = Offset(w, h * 0.82f)
                        onDrawBehind {
                            drawRect(brush = brush)
                            drawCircle(color = sunCol, radius = h * 0.75f, center = sunCenter)
                            for (endPt in rays) {
                                drawLine(color = rayCol, start = sunCenter, end = endPt, strokeWidth = 3f)
                            }
                            drawLine(color = horizonCol, start = horizonL, end = horizonR, strokeWidth = 2f)
                        }
                    }
                    StageBackdropType.PRISON -> {
                        val grad = if (darkTheme) BackdropPalette.PrisonGradient else BackdropPalette.LightPrisonGradient
                        val bar = if (darkTheme) BackdropPalette.PrisonBar else BackdropPalette.LightPrisonBar
                        val hl = if (darkTheme) BackdropPalette.PrisonBarHighlight else BackdropPalette.LightPrisonBarHighlight
                        val cross = if (darkTheme) BackdropPalette.PrisonCrossBracket else BackdropPalette.LightPrisonCrossBracket
                        val brush = Brush.verticalGradient(grad)
                        val barCount = 10
                        val step = w / barCount
                        val barSize = Size(6f, h)
                        val barTops = Array(barCount + 1) { i -> Offset(i * step, 0f) }
                        val highlightLines = Array(barCount + 1) { i ->
                            val hx = i * step + 1.5f
                            Offset(hx, 0f) to Offset(hx, h)
                        }
                        val cross1 = Offset(0f, h * 0.28f)
                        val cross2 = Offset(0f, h * 0.72f)
                        val crossSize = Size(w, 8f)
                        onDrawBehind {
                            drawRect(brush = brush)
                            for (tl in barTops) {
                                drawRect(color = bar, topLeft = tl, size = barSize)
                            }
                            for ((start, end) in highlightLines) {
                                drawLine(color = hl, start = start, end = end, strokeWidth = 1.5f)
                            }
                            drawRect(color = cross, topLeft = cross1, size = crossSize)
                            drawRect(color = cross, topLeft = cross2, size = crossSize)
                        }
                    }
                    StageBackdropType.HOSPITAL -> {
                        val grad = if (darkTheme) BackdropPalette.HospitalGradient else BackdropPalette.LightHospitalGradient
                        val cross = if (darkTheme) BackdropPalette.HospitalCross else BackdropPalette.LightHospitalCross
                        val pulse = if (darkTheme) BackdropPalette.HospitalPulse else BackdropPalette.LightHospitalPulse
                        val brush = Brush.verticalGradient(grad)
                        val cx = w * 0.82f
                        val cy = h * 0.38f
                        val arm = 22f
                        val th = 7f
                        val crossVertTop = Offset(cx - th / 2f, cy - arm)
                        val crossVertSize = Size(th, arm * 2f)
                        val crossHorzTop = Offset(cx - arm, cy - th / 2f)
                        val crossHorzSize = Size(arm * 2f, th)
                        val pulsePath = Path().apply {
                            moveTo(0f, h * 0.75f)
                            lineTo(w * 0.30f, h * 0.75f)
                            lineTo(w * 0.36f, h * 0.65f)
                            lineTo(w * 0.42f, h * 0.88f)
                            lineTo(w * 0.48f, h * 0.52f)
                            lineTo(w * 0.54f, h * 0.79f)
                            lineTo(w * 0.60f, h * 0.75f)
                            lineTo(w, h * 0.75f)
                        }
                        onDrawBehind {
                            drawRect(brush = brush)
                            drawRect(cross, topLeft = crossVertTop, size = crossVertSize)
                            drawRect(cross, topLeft = crossHorzTop, size = crossHorzSize)
                            drawPath(path = pulsePath, color = pulse, style = BackdropPalette.Stroke2_5f)
                        }
                    }
                }
            }
        )
    }
}

/**
 * Screen edge-glow feedback overlay for critical state changes or major positive windfalls.
 * Caches radial gradient shaders in [Modifier.drawWithCache] so animation modulates alpha only.
 */
@Composable
fun EdgeGlowOverlay(
    isPositiveWindfall: Boolean,
    isCriticalWarning: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isPositiveWindfall && !isCriticalWarning) return

    val performanceTier = LocalPerformanceTier.current
    val baseColor = if (isCriticalWarning) Color(0xFFEF4444) else Color(0xFFF59E0B)
    val shouldAnimateIdle = rememberShouldRunIdleAnimation(layerKey = "edge_glow_overlay")

    val alphaPulse = if (performanceTier == PerformanceTier.LOW || !shouldAnimateIdle) {
        0.65f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "edgeGlowPulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = MaishaMotion.EasingStandard),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowAlpha"
        )
        animated
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val radius = maxOf(size.width, size.height) * 0.72f
                val brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        baseColor.copy(alpha = 0.05f),
                        baseColor.copy(alpha = 0.35f)
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = radius.coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawRect(brush = brush, alpha = alphaPulse)
                }
            }
    )
}
