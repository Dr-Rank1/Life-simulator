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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.maisha.game.data.model.Character
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier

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
    val ChildhoodGradient = listOf(Color(0xFF1F1815), Color(0xFF171822), Color(0xFF131822))
    val ChildhoodSunOuter = Color(0xFFF59E0B).copy(alpha = 0.15f)
    val ChildhoodSunInner = Color(0xFFFBBF24).copy(alpha = 0.22f)
    val ChildhoodHill = Color(0xFF10B981).copy(alpha = 0.15f)
    val ChildhoodBubble1 = Color(0xFF60A5FA).copy(alpha = 0.22f)
    val ChildhoodBubble2 = Color(0xFFF472B6).copy(alpha = 0.22f)
    val ChildhoodBubble3 = Color(0xFFFBBF24).copy(alpha = 0.25f)

    val CampusGradient = listOf(Color(0xFF181B2E), Color(0xFF141824), Color(0xFF131822))
    val CampusCol = Color(0xFF6366F1).copy(alpha = 0.10f)
    val CampusArch = Color(0xFF6366F1).copy(alpha = 0.12f)
    val CampusCap = Color(0xFF818CF8).copy(alpha = 0.22f)

    val SkylineGradient = listOf(Color(0xFF101E1D), Color(0xFF121B21), Color(0xFF131822))
    val SkylineTower = Color(0xFF10B981).copy(alpha = 0.10f)
    val SkylineSpire = Color(0xFF10B981).copy(alpha = 0.20f)
    val SkylineTrend = Color(0xFF10B981).copy(alpha = 0.30f)

    val ElderhoodGradient = listOf(Color(0xFF221A12), Color(0xFF1A171D), Color(0xFF131822))
    val ElderhoodSun = Color(0xFFF59E0B).copy(alpha = 0.20f)
    val ElderhoodRay = Color(0xFFF59E0B).copy(alpha = 0.08f)
    val ElderhoodHorizon = Color(0xFFD97706).copy(alpha = 0.22f)

    val PrisonGradient = listOf(Color(0xFF0B0E14), Color(0xFF131822), Color(0xFF1A2130))
    val PrisonBar = Color(0xFF8E9BAE).copy(alpha = 0.20f)
    val PrisonBarHighlight = Color(0xFFF1F5F9).copy(alpha = 0.12f)
    val PrisonCrossBracket = Color(0xFF1F2736)

    val HospitalGradient = listOf(Color(0xFF0E1E22), Color(0xFF111A20), Color(0xFF131822))
    val HospitalCross = Color(0xFF14B8A6).copy(alpha = 0.10f)
    val HospitalPulse = Color(0xFF14B8A6).copy(alpha = 0.38f)

    val Stroke2f = Stroke(width = 2f)
    val Stroke2_5f = Stroke(width = 2.5f)
}

/**
 * Lightweight, 100% offline procedural Canvas scene backdrop.
 * Caches all Brushes and Paths via [Modifier.drawWithCache] so DrawScope performs zero allocations per frame.
 */
@Composable
fun StageBackdropCanvas(
    stageType: StageBackdropType,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            when (stageType) {
                StageBackdropType.INFANCY_CHILDHOOD -> {
                    val brush = Brush.verticalGradient(BackdropPalette.ChildhoodGradient)
                    val hillPath = Path().apply {
                        moveTo(0f, h * 0.65f)
                        cubicTo(w * 0.25f, h * 0.55f, w * 0.6f, h * 0.75f, w, h * 0.62f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val sunCenter = Offset(w * 0.95f, 0f)
                    val b1 = Offset(w * 0.15f, h * 0.35f)
                    val b2 = Offset(w * 0.32f, h * 0.22f)
                    val b3 = Offset(w * 0.78f, h * 0.42f)
                    onDrawBehind {
                        drawRect(brush = brush)
                        drawCircle(BackdropPalette.ChildhoodSunOuter, radius = h * 0.7f, center = sunCenter)
                        drawCircle(BackdropPalette.ChildhoodSunInner, radius = h * 0.45f, center = sunCenter)
                        drawPath(path = hillPath, color = BackdropPalette.ChildhoodHill)
                        drawCircle(BackdropPalette.ChildhoodBubble1, radius = 6f, center = b1)
                        drawCircle(BackdropPalette.ChildhoodBubble2, radius = 9f, center = b2)
                        drawCircle(BackdropPalette.ChildhoodBubble3, radius = 5f, center = b3)
                    }
                }
                StageBackdropType.SCHOOL_CAMPUS -> {
                    val brush = Brush.verticalGradient(BackdropPalette.CampusGradient)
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
                            drawRect(color = BackdropPalette.CampusCol, topLeft = pos, size = colSize)
                        }
                        drawPath(path = archPath, color = BackdropPalette.CampusArch)
                        drawPath(path = capPath, color = BackdropPalette.CampusCap)
                    }
                }
                StageBackdropType.CAREER_SKYLINE -> {
                    val brush = Brush.verticalGradient(BackdropPalette.SkylineGradient)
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
                            drawRect(color = BackdropPalette.SkylineTower, topLeft = tl, size = sz)
                        }
                        for ((start, end) in spires) {
                            drawLine(color = BackdropPalette.SkylineSpire, start = start, end = end, strokeWidth = 2.5f)
                        }
                        drawPath(path = trendPath, color = BackdropPalette.SkylineTrend, style = BackdropPalette.Stroke2f)
                    }
                }
                StageBackdropType.ELDERHOOD -> {
                    val brush = Brush.verticalGradient(BackdropPalette.ElderhoodGradient)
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
                        drawCircle(color = BackdropPalette.ElderhoodSun, radius = h * 0.75f, center = sunCenter)
                        for (endPt in rays) {
                            drawLine(color = BackdropPalette.ElderhoodRay, start = sunCenter, end = endPt, strokeWidth = 3f)
                        }
                        drawLine(color = BackdropPalette.ElderhoodHorizon, start = horizonL, end = horizonR, strokeWidth = 2f)
                    }
                }
                StageBackdropType.PRISON -> {
                    val brush = Brush.verticalGradient(BackdropPalette.PrisonGradient)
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
                            drawRect(color = BackdropPalette.PrisonBar, topLeft = tl, size = barSize)
                        }
                        for ((start, end) in highlightLines) {
                            drawLine(color = BackdropPalette.PrisonBarHighlight, start = start, end = end, strokeWidth = 1.5f)
                        }
                        drawRect(color = BackdropPalette.PrisonCrossBracket, topLeft = cross1, size = crossSize)
                        drawRect(color = BackdropPalette.PrisonCrossBracket, topLeft = cross2, size = crossSize)
                    }
                }
                StageBackdropType.HOSPITAL -> {
                    val brush = Brush.verticalGradient(BackdropPalette.HospitalGradient)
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
                        drawRect(BackdropPalette.HospitalCross, topLeft = crossVertTop, size = crossVertSize)
                        drawRect(BackdropPalette.HospitalCross, topLeft = crossHorzTop, size = crossHorzSize)
                        drawPath(path = pulsePath, color = BackdropPalette.HospitalPulse, style = BackdropPalette.Stroke2_5f)
                    }
                }
            }
        }
    )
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

    val alphaPulse = if (performanceTier == PerformanceTier.LOW) {
        0.65f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "edgeGlowPulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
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
