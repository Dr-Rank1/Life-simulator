package com.maisha.game.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maisha.game.data.model.Character
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.HeroScenePalette
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.HeroSeason
import com.maisha.game.ui.theme.HeroTimeOfDay
import com.maisha.game.ui.theme.HeroWeather
import com.maisha.game.ui.theme.LocalGyroParallaxEnabled
import com.maisha.game.ui.theme.LocalIsDarkTheme
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.SkylineAccentStyle
import com.maisha.game.ui.theme.VegetationStyle
import com.maisha.game.ui.theme.rememberShouldRunIdleAnimation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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

/** Maps life stage & health to the atmospheric time-of-day band. */
fun resolveHeroTimeOfDay(
    stageType: StageBackdropType,
    darkTheme: Boolean
): HeroTimeOfDay = when (stageType) {
    StageBackdropType.INFANCY_CHILDHOOD -> HeroTimeOfDay.DAWN
    StageBackdropType.ELDERHOOD -> HeroTimeOfDay.GOLDEN_HOUR
    StageBackdropType.PRISON, StageBackdropType.HOSPITAL -> HeroTimeOfDay.NIGHT
    StageBackdropType.SCHOOL_CAMPUS, StageBackdropType.CAREER_SKYLINE -> {
        if (darkTheme) HeroTimeOfDay.NIGHT else HeroTimeOfDay.NOON
    }
}

/** Returns ambient environmental color tint blended over the hero portrait to anchor lighting. */
fun heroAmbientPortraitTint(
    stageType: StageBackdropType,
    countryCode: String,
    age: Int,
    health: Int,
    darkTheme: Boolean,
    timeOfDayOverride: HeroTimeOfDay? = null,
    seasonOverride: HeroSeason? = null
): Color {
    val timeOfDay = timeOfDayOverride ?: resolveHeroTimeOfDay(stageType, darkTheme)
    val season = seasonOverride ?: HeroScenePalettes.seasonFor(countryCode, age)
    val palette = HeroScenePalettes.resolve(
        timeOfDay = timeOfDay,
        season = season,
        darkTheme = darkTheme,
        vegetation = HeroScenePalettes.vegetationFor(countryCode),
        isPrison = stageType == StageBackdropType.PRISON,
        isHospital = stageType == StageBackdropType.HOSPITAL,
        health = health
    )
    return palette.ambientPortraitTint
}

internal data class HeroSceneBitmapKey(
    val stageType: StageBackdropType,
    val countryCode: String,
    val season: HeroSeason,
    val timeOfDay: HeroTimeOfDay,
    val weather: HeroWeather,
    val darkTheme: Boolean,
    val lowHealthBucket: Int,
    val staticTier: Boolean,
    val widthPx: Int,
    val heightPx: Int
)

internal class CachedHeroLayers(
    val staticComposite: ImageBitmap?,
    val farSkyAndSkyline: ImageBitmap?,
    val midCloudsAndProps: ImageBitmap?,
    val nearGroundAndShadow: ImageBitmap?,
    val weatherParticles: ImageBitmap?,
    val palette: HeroScenePalette
)

internal object HeroBackdropBitmapCache {
    private val cache = LruCache<HeroSceneBitmapKey, CachedHeroLayers>(20)

    fun getOrCreate(
        key: HeroSceneBitmapKey,
        density: Float,
        layoutDirection: LayoutDirection
    ): CachedHeroLayers {
        cache.get(key)?.let { return it }
        val built = renderHeroLayers(key, density, layoutDirection)
        cache.put(key, built)
        return built
    }

    fun size(): Int = cache.size()

    fun clear() {
        cache.evictAll()
    }
}

private fun createHeroImageBitmap(widthPx: Int, heightPx: Int): ImageBitmap =
    Bitmap.createBitmap(
        widthPx.coerceAtLeast(1),
        heightPx.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    ).asImageBitmap()

internal fun compositeCachedHeroLayers(
    layers: CachedHeroLayers,
    target: ImageBitmap,
    widthPx: Int,
    heightPx: Int,
    density: Float,
    layoutDirection: LayoutDirection
) {
    val dst = IntSize(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1))
    CanvasDrawScope().draw(
        androidx.compose.ui.unit.Density(density),
        layoutDirection,
        ComposeCanvas(target),
        Size(dst.width.toFloat(), dst.height.toFloat())
    ) {
        layers.staticComposite?.let { drawImage(image = it, dstSize = dst); return@draw }
        layers.farSkyAndSkyline?.let { drawImage(image = it, dstSize = dst) }
        layers.midCloudsAndProps?.let { drawImage(image = it, dstSize = dst) }
        layers.nearGroundAndShadow?.let { drawImage(image = it, dstSize = dst) }
        layers.weatherParticles?.let { drawImage(image = it, dstSize = dst) }
    }
}

private const val MAX_WEATHER_PARTICLES = 36

/**
 * Hero Scenes v2: Layered, living procedural backdrop rendering sky gradient, celestial orbs,
 * three cloud depths, regional skylines & flora across all 15 countries, life-stage mid props,
 * near foreground with soft avatar ground shadow, and weather overlays.
 *
 * Renders layers into cached [ImageBitmap]s keyed by `(stage, country, season, tier)`, driving
 * parallax and weather motion purely through at most two `graphicsLayer` transformations
 * with zero per-frame allocations in `DrawScope`. Static single-pass composition on [PerformanceTier.LOW]
 * and [LocalReducedMotion].
 */
@Composable
fun StageBackdropCanvas(
    stageType: StageBackdropType,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalIsDarkTheme.current,
    countryCode: String = "KE",
    age: Int = 24,
    health: Int = 85,
    scrollCollapseFraction: Float = 0f,
    seasonOverride: HeroSeason? = null,
    timeOfDayOverride: HeroTimeOfDay? = null,
    weatherOverride: HeroWeather? = null
) {
    val tier = LocalPerformanceTier.current
    val reducedMotion = LocalReducedMotion.current
    val staticMode = tier == PerformanceTier.LOW || reducedMotion
    val gyroEnabled = LocalGyroParallaxEnabled.current && !staticMode
    val shouldAnimateIdle = rememberShouldRunIdleAnimation(layerKey = "hero_living_backdrop") && !staticMode

    val season = seasonOverride ?: HeroScenePalettes.seasonFor(countryCode, age)
    val timeOfDay = timeOfDayOverride ?: resolveHeroTimeOfDay(stageType, darkTheme)
    val weather = weatherOverride ?: HeroScenePalettes.weatherFor(
        countryCode = countryCode,
        season = season,
        age = age,
        isHospitalOrInterior = stageType == StageBackdropType.HOSPITAL
    )
    val lowHealthBucket = if (health < 35) (health.coerceIn(0, 34) / 10) else 10

    val gyroOffsetXState = remember { mutableFloatStateOf(0f) }
    val gyroOffsetYState = remember { mutableFloatStateOf(0f) }
    if (gyroEnabled) {
        val context = LocalContext.current
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val xTilt = (event.values.getOrNull(0) ?: 0f).coerceIn(-4f, 4f) * 2.5f
                    val yTilt = (event.values.getOrNull(1) ?: 0f).coerceIn(-4f, 4f) * 1.5f
                    gyroOffsetXState.floatValue = gyroOffsetXState.floatValue * 0.8f + (-xTilt) * 0.2f
                    gyroOffsetYState.floatValue = gyroOffsetYState.floatValue * 0.8f + yTilt * 0.2f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (sensorManager != null && sensor != null) {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
            }
        }
    } else {
        gyroOffsetXState.floatValue = 0f
        gyroOffsetYState.floatValue = 0f
    }

    // Single gentle phase driver feeding at most 2 animated graphicsLayers without triggering recomposition
    val cyclePhaseState: State<Float>? = if (shouldAnimateIdle) {
        val infiniteTransition = rememberInfiniteTransition(label = "heroLivingScene")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "heroCyclePhase"
        )
    } else {
        null
    }

    val density = LocalDensity.current.density
    val layoutDirection = LocalLayoutDirection.current

    BoxWithConstraints(
        modifier = modifier.clipToBounds()
    ) {
        val wPx = with(LocalDensity.current) { maxWidth.toPx() }.roundToInt().coerceIn(240, 720)
        val hPx = with(LocalDensity.current) { maxHeight.toPx() }.roundToInt().coerceIn(110, 380)

        val layers = remember(
            stageType,
            countryCode.uppercase(),
            season,
            timeOfDay,
            weather,
            darkTheme,
            lowHealthBucket,
            staticMode,
            wPx,
            hPx,
            density,
            layoutDirection
        ) {
            HeroBackdropBitmapCache.getOrCreate(
                HeroSceneBitmapKey(
                    stageType = stageType,
                    countryCode = countryCode.uppercase(),
                    season = season,
                    timeOfDay = timeOfDay,
                    weather = weather,
                    darkTheme = darkTheme,
                    lowHealthBucket = lowHealthBucket,
                    staticTier = staticMode,
                    widthPx = wPx,
                    heightPx = hPx
                ),
                density = density,
                layoutDirection = layoutDirection
            )
        }

        val palette = layers.palette
        val collapse = scrollCollapseFraction.coerceIn(0f, 1f)

        if (staticMode || layers.farSkyAndSkyline == null) {
            val bmp = layers.staticComposite
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (bmp != null) {
                    drawImage(
                        image = bmp,
                        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                    )
                }
            }
        } else {
            val farBmp = layers.farSkyAndSkyline
            val midBmp = layers.midCloudsAndProps
            val nearBmp = layers.nearGroundAndShadow
            val weatherBmp = layers.weatherParticles

            // Layer 0 (static base): Sky, celestial orb, far clouds, far regional skyline & flora
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawImage(
                    image = farBmp,
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                )
            }

            // Animated Layer 1: Mid clouds + stage props with gentle cloud drift + scroll/gyro parallax
            if (midBmp != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val cycleProgress = cyclePhaseState?.value ?: 0f
                            val gyroX = gyroOffsetXState.floatValue
                            val gyroY = gyroOffsetYState.floatValue
                            val drift = sin(cycleProgress * 2.0 * PI).toFloat() * 14f
                            translationX = drift + gyroX * 0.65f
                            translationY = -collapse * 18f + gyroY * 0.45f
                        }
                ) {
                    drawImage(
                        image = midBmp,
                        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                    )
                }
            }

            // Static Foreground Anchor: Near ground, foreground foliage tufts, soft avatar shadow, & low-health vignette
            if (nearBmp != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawImage(
                        image = nearBmp,
                        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                    )
                }
            }

            // Animated Layer 2: Cached weather overlay (rain, snow, dust haze, shimmer) via graphicsLayer translation
            if (weatherBmp != null && weather != HeroWeather.CLEAR) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val cycleProgress = cyclePhaseState?.value ?: 0f
                            val gyroX = gyroOffsetXState.floatValue
                            when (weather) {
                                HeroWeather.RAIN -> {
                                    val loop = (cycleProgress * 5f) % 1f
                                    translationX = -loop * 22f + gyroX * 0.4f
                                    translationY = loop * 32f
                                }
                                HeroWeather.SNOW -> {
                                    val loop = (cycleProgress * 2f) % 1f
                                    translationX = sin(loop * 2.0 * PI).toFloat() * 10f + gyroX * 0.4f
                                    translationY = loop * 26f
                                }
                                HeroWeather.DUST_HAZE -> {
                                    translationX = sin(cycleProgress * 2.0 * PI).toFloat() * 16f + gyroX * 0.3f
                                    translationY = cos(cycleProgress * 2.0 * PI).toFloat() * 3f
                                }
                                HeroWeather.HEAT_SHIMMER -> {
                                    translationX = sin(cycleProgress * 4.0 * PI).toFloat() * 6f
                                    alpha = 0.65f + 0.35f * sin(cycleProgress * 2.0 * PI).toFloat()
                                }
                                HeroWeather.CLEAR -> Unit
                            }
                        }
                ) {
                    drawImage(
                        image = weatherBmp,
                        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                    )
                }
            }
        }

        // Low-health desaturated soft radial vignette when health drops below 35
        if (palette.lowHealthVignette.alpha > 0.02f) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val vignetteBrush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, palette.lowHealthVignette),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = maxOf(size.width, size.height) * 0.68f
                        )
                        onDrawBehind {
                            drawRect(vignetteBrush)
                        }
                    }
            )
        }
    }
}

private fun renderHeroLayers(
    key: HeroSceneBitmapKey,
    density: Float,
    layoutDirection: LayoutDirection
): CachedHeroLayers {
    val vegetation = HeroScenePalettes.vegetationFor(key.countryCode)
    val skylineStyle = HeroScenePalettes.skylineFor(key.countryCode)
    val palette = HeroScenePalettes.resolve(
        timeOfDay = key.timeOfDay,
        season = key.season,
        darkTheme = key.darkTheme,
        vegetation = vegetation,
        isPrison = key.stageType == StageBackdropType.PRISON,
        isHospital = key.stageType == StageBackdropType.HOSPITAL,
        health = if (key.lowHealthBucket >= 10) 100 else key.lowHealthBucket * 10 + 5
    )

    val w = key.widthPx.toFloat()
    val h = key.heightPx.toFloat()
    val size = Size(w, h)
    val drawDensity = androidx.compose.ui.unit.Density(density)

    if (key.staticTier) {
        val staticImg = createHeroImageBitmap(key.widthPx, key.heightPx)
        CanvasDrawScope().draw(drawDensity, layoutDirection, ComposeCanvas(staticImg), size) {
            drawFarSkyAndSkyline(key, palette, vegetation, skylineStyle)
            drawMidCloudsAndProps(key, palette)
            drawNearGroundAndAvatarShadow(key, palette, vegetation)
            if (key.weather != HeroWeather.CLEAR) {
                drawWeatherLayer(key.weather, palette, maxParticles = 16)
            }
        }
        return CachedHeroLayers(
            staticComposite = staticImg,
            farSkyAndSkyline = null,
            midCloudsAndProps = null,
            nearGroundAndShadow = null,
            weatherParticles = null,
            palette = palette
        )
    }

    val farImg = createHeroImageBitmap(key.widthPx, key.heightPx)
    CanvasDrawScope().draw(drawDensity, layoutDirection, ComposeCanvas(farImg), size) {
        drawFarSkyAndSkyline(key, palette, vegetation, skylineStyle)
    }

    val midImg = createHeroImageBitmap(key.widthPx, key.heightPx)
    CanvasDrawScope().draw(drawDensity, layoutDirection, ComposeCanvas(midImg), size) {
        drawMidCloudsAndProps(key, palette)
    }

    val nearImg = createHeroImageBitmap(key.widthPx, key.heightPx)
    CanvasDrawScope().draw(drawDensity, layoutDirection, ComposeCanvas(nearImg), size) {
        drawNearGroundAndAvatarShadow(key, palette, vegetation)
    }

    val weatherImg = if (key.weather != HeroWeather.CLEAR) {
        createHeroImageBitmap(key.widthPx, key.heightPx).also { bmp ->
            CanvasDrawScope().draw(drawDensity, layoutDirection, ComposeCanvas(bmp), size) {
                drawWeatherLayer(key.weather, palette, maxParticles = MAX_WEATHER_PARTICLES)
            }
        }
    } else {
        null
    }

    return CachedHeroLayers(
        staticComposite = null,
        farSkyAndSkyline = farImg,
        midCloudsAndProps = midImg,
        nearGroundAndShadow = nearImg,
        weatherParticles = weatherImg,
        palette = palette
    )
}

private fun DrawScope.drawFarSkyAndSkyline(
    key: HeroSceneBitmapKey,
    palette: HeroScenePalette,
    vegetation: VegetationStyle,
    skylineStyle: SkylineAccentStyle
) {
    val w = size.width
    val h = size.height

    // 1. Sky gradient (time of day & season)
    drawRect(
        brush = Brush.verticalGradient(
            0f to palette.skyTop,
            0.55f to palette.skyMid,
            1f to palette.skyHorizon
        )
    )

    // 2. Stars at night + Sun or Moon celestial body
    val isNightSky = key.timeOfDay == HeroTimeOfDay.NIGHT || (key.darkTheme && key.timeOfDay == HeroTimeOfDay.NOON)
    if (isNightSky && key.stageType != StageBackdropType.HOSPITAL) {
        for (s in 0 until 14) {
            val sx = ((s * 73 + 29) % 100) / 100f * w
            val sy = ((s * 41 + 11) % 45) / 100f * h
            drawCircle(
                color = Color.White.copy(alpha = if (s % 3 == 0) 0.55f else 0.30f),
                radius = if (s % 4 == 0) 2.2f else 1.4f,
                center = Offset(sx, sy)
            )
        }
    }

    val celX = when (key.timeOfDay) {
        HeroTimeOfDay.DAWN -> w * 0.86f
        HeroTimeOfDay.NOON -> w * 0.80f
        HeroTimeOfDay.GOLDEN_HOUR -> w * 0.72f
        HeroTimeOfDay.NIGHT -> w * 0.84f
    }
    val celY = when (key.timeOfDay) {
        HeroTimeOfDay.DAWN -> h * 0.32f
        HeroTimeOfDay.NOON -> h * 0.20f
        HeroTimeOfDay.GOLDEN_HOUR -> h * 0.44f
        HeroTimeOfDay.NIGHT -> h * 0.22f
    }
    drawCircle(color = palette.celestialHalo, radius = h * 0.28f, center = Offset(celX, celY))
    drawCircle(color = palette.celestialCore, radius = h * 0.11f, center = Offset(celX, celY))

    // Crescent cutout on night moon
    if (isNightSky && key.stageType != StageBackdropType.PRISON && key.stageType != StageBackdropType.HOSPITAL) {
        drawCircle(
            color = palette.skyTop,
            radius = h * 0.085f,
            center = Offset(celX + h * 0.045f, celY - h * 0.025f)
        )
    }

    // 3. Far cloud depth #1 (slow upper stratum)
    drawCloudPuff(Offset(w * 0.22f, h * 0.18f), w * 0.11f, h * 0.06f, palette.cloudFar)
    drawCloudPuff(Offset(w * 0.58f, h * 0.14f), w * 0.13f, h * 0.065f, palette.cloudFar)

    // 4. Far generic skyline + secular regional architectural accent
    if (key.stageType != StageBackdropType.PRISON && key.stageType != StageBackdropType.HOSPITAL) {
        val groundY = h * 0.74f
        drawRegionalSkyline(skylineStyle, groundY, w, h, palette)
        drawVegetationCluster(vegetation, groundY, w, h, palette)
    }
}

private fun DrawScope.drawRegionalSkyline(
    style: SkylineAccentStyle,
    groundY: Float,
    w: Float,
    h: Float,
    palette: HeroScenePalette
) {
    val heights = floatArrayOf(0.14f, 0.24f, 0.18f, 0.30f, 0.20f, 0.26f, 0.16f)
    val startX = w * 0.34f
    val span = w * 0.64f
    val step = span / heights.size
    heights.forEachIndexed { idx, hf ->
        val bx = startX + idx * step
        val bh = h * hf
        drawRect(
            color = palette.skylineFar,
            topLeft = Offset(bx, groundY - bh),
            size = Size(step * 0.78f, bh)
        )
    }

    // Regional landmark accent
    val cx = w * 0.68f
    when (style) {
        SkylineAccentStyle.TIERED_ROOFS -> {
            // Tiered curved eaves silhouette
            for (tier in 0..2) {
                val y = groundY - h * (0.14f + tier * 0.085f)
                val tw = w * (0.11f - tier * 0.025f)
                drawRoundRect(
                    color = palette.skylineAccent,
                    topLeft = Offset(cx - tw * 0.5f, y),
                    size = Size(tw, h * 0.032f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        SkylineAccentStyle.CIVIC_ARCH_CLOCK -> {
            // Classical civic clock tower spire
            drawRect(
                color = palette.skylineAccent,
                topLeft = Offset(cx - w * 0.025f, groundY - h * 0.38f),
                size = Size(w * 0.05f, h * 0.38f)
            )
            drawCircle(
                color = palette.celestialCore.copy(alpha = 0.55f),
                radius = h * 0.024f,
                center = Offset(cx, groundY - h * 0.31f)
            )
        }
        SkylineAccentStyle.COASTAL_GANTRY -> {
            // Harbor gantry crane silhouette
            val craneX = w * 0.80f
            drawLine(
                color = palette.skylineAccent,
                start = Offset(craneX, groundY),
                end = Offset(craneX, groundY - h * 0.30f),
                strokeWidth = 3f
            )
            drawLine(
                color = palette.skylineAccent,
                start = Offset(craneX - w * 0.04f, groundY - h * 0.27f),
                end = Offset(craneX + w * 0.09f, groundY - h * 0.34f),
                strokeWidth = 2.5f
            )
        }
        SkylineAccentStyle.HILLSIDE_TERRACES -> {
            // Hillside coastal bluff silhouette
            val ridge = Path().apply {
                moveTo(w * 0.45f, groundY)
                quadraticTo(w * 0.65f, groundY - h * 0.34f, w * 0.88f, groundY - h * 0.16f)
                lineTo(w, groundY)
                close()
            }
            drawPath(ridge, palette.skylineAccent.copy(alpha = 0.28f))
        }
        SkylineAccentStyle.DESERT_OBELISK -> {
            // Desert plateau ridge & obelisk monument
            val mesa = Path().apply {
                moveTo(w * 0.60f, groundY)
                lineTo(w * 0.69f, groundY - h * 0.24f)
                lineTo(w * 0.78f, groundY)
                close()
            }
            drawPath(mesa, palette.skylineAccent.copy(alpha = 0.42f))
        }
        SkylineAccentStyle.VERANDA_GABLES -> {
            // Broad arched civic veranda & dome arch
            drawRoundRect(
                color = palette.skylineAccent,
                topLeft = Offset(cx - w * 0.06f, groundY - h * 0.22f),
                size = Size(w * 0.12f, h * 0.22f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        SkylineAccentStyle.MODERN_TOWERS -> {
            // Tall spire highlight
            drawLine(
                color = palette.skylineAccent,
                start = Offset(cx, groundY - h * 0.30f),
                end = Offset(cx, groundY - h * 0.41f),
                strokeWidth = 2.5f
            )
        }
    }
}

private fun DrawScope.drawVegetationCluster(
    style: VegetationStyle,
    groundY: Float,
    w: Float,
    h: Float,
    palette: HeroScenePalette
) {
    val spots = floatArrayOf(0.42f, 0.56f, 0.86f)
    spots.forEachIndexed { idx, xFrac ->
        val tx = w * xFrac
        val scale = if (idx == 1) 1.15f else 0.90f
        when (style) {
            VegetationStyle.ACACIA_SAVANNA -> {
                drawLine(palette.propPrimary, Offset(tx, groundY), Offset(tx, groundY - h * 0.16f * scale), strokeWidth = 2.8f)
                drawOval(
                    color = palette.foliagePrimary,
                    topLeft = Offset(tx - w * 0.065f * scale, groundY - h * 0.22f * scale),
                    size = Size(w * 0.13f * scale, h * 0.07f * scale)
                )
            }
            VegetationStyle.TROPICAL_PALM, VegetationStyle.DATE_PALM_OASIS -> {
                drawLine(palette.propPrimary, Offset(tx, groundY), Offset(tx + 4f, groundY - h * 0.19f * scale), strokeWidth = 2.6f)
                val top = Offset(tx + 4f, groundY - h * 0.19f * scale)
                for (a in -2..2) {
                    val rad = (a * 0.42f - PI / 2f).toFloat()
                    drawLine(
                        color = palette.foliagePrimary,
                        start = top,
                        end = Offset(top.x + cos(rad) * w * 0.045f * scale, top.y + sin(rad) * h * 0.075f * scale),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }
            VegetationStyle.BANYAN_TEMPERATE -> {
                drawRect(palette.propPrimary, Offset(tx - 3f, groundY - h * 0.12f * scale), Size(6f, h * 0.12f * scale))
                drawCircle(palette.foliagePrimary, h * 0.095f * scale, Offset(tx, groundY - h * 0.17f * scale))
                drawCircle(palette.foliageSecondary, h * 0.07f * scale, Offset(tx - w * 0.03f, groundY - h * 0.15f * scale))
            }
            VegetationStyle.CHERRY_PINE -> {
                drawLine(palette.propPrimary, Offset(tx, groundY), Offset(tx, groundY - h * 0.14f * scale), strokeWidth = 2.6f)
                drawCircle(palette.foliagePrimary, h * 0.08f * scale, Offset(tx - 4f, groundY - h * 0.17f * scale))
                drawCircle(palette.foliageSecondary, h * 0.065f * scale, Offset(tx + 6f, groundY - h * 0.14f * scale))
            }
            VegetationStyle.CYPRESS_BROADLEAF -> {
                drawLine(palette.propPrimary, Offset(tx, groundY), Offset(tx, groundY - h * 0.12f * scale), strokeWidth = 2.4f)
                drawOval(
                    color = palette.foliagePrimary,
                    topLeft = Offset(tx - w * 0.028f * scale, groundY - h * 0.23f * scale),
                    size = Size(w * 0.056f * scale, h * 0.15f * scale)
                )
            }
        }
    }
}

private fun DrawScope.drawMidCloudsAndProps(
    key: HeroSceneBitmapKey,
    palette: HeroScenePalette
) {
    val w = size.width
    val h = size.height
    val groundY = h * 0.74f

    // Cloud depth #2 (mid stratum) & #3 (near cloud stratum)
    drawCloudPuff(Offset(w * 0.42f, h * 0.26f), w * 0.14f, h * 0.065f, palette.cloudMid)
    drawCloudPuff(Offset(w * 0.78f, h * 0.30f), w * 0.10f, h * 0.05f, palette.cloudNear)

    // Life-stage architectural & thematic props
    when (key.stageType) {
        StageBackdropType.INFANCY_CHILDHOOD -> {
            // Cozy family home gable + nursery mobile dangling gently at top-right
            val homeX = w * 0.74f
            drawRect(palette.propSecondary, Offset(homeX, groundY - h * 0.16f), Size(w * 0.14f, h * 0.16f))
            val roof = Path().apply {
                moveTo(homeX - w * 0.02f, groundY - h * 0.16f)
                lineTo(homeX + w * 0.07f, groundY - h * 0.26f)
                lineTo(homeX + w * 0.16f, groundY - h * 0.16f)
                close()
            }
            drawPath(roof, palette.propPrimary)
            // Nursery mobile arc + hanging pastel crescent & stars
            drawLine(palette.propHighlight, Offset(w * 0.62f, 0f), Offset(w * 0.62f, h * 0.16f), strokeWidth = 2f)
            drawLine(palette.propHighlight, Offset(w * 0.56f, h * 0.16f), Offset(w * 0.68f, h * 0.16f), strokeWidth = 2f)
            drawCircle(palette.celestialCore, h * 0.032f, Offset(w * 0.56f, h * 0.23f))
            drawCircle(palette.foliagePrimary, h * 0.028f, Offset(w * 0.68f, h * 0.25f))
        }
        StageBackdropType.SCHOOL_CAMPUS -> {
            // Wrought-iron school gate piers + uniform banner pennants OR campus quad columns
            val gateX = w * 0.50f
            drawRect(palette.propPrimary, Offset(gateX, groundY - h * 0.30f), Size(6f, h * 0.30f))
            drawRect(palette.propPrimary, Offset(gateX + w * 0.18f, groundY - h * 0.30f), Size(6f, h * 0.30f))
            val arch = Path().apply {
                moveTo(gateX, groundY - h * 0.28f)
                quadraticTo(gateX + w * 0.09f, groundY - h * 0.38f, gateX + w * 0.18f + 6f, groundY - h * 0.28f)
            }
            drawPath(arch, palette.propPrimary, style = Stroke(width = 3f, cap = StrokeCap.Round))
            // Campus / school banners
            for (p in 0..2) {
                val bx = gateX + w * (0.04f + p * 0.05f)
                drawCircle(palette.propHighlight, 4f, Offset(bx, groundY - h * 0.30f))
            }
        }
        StageBackdropType.CAREER_SKYLINE -> {
            // Foreground sleek glass office tower + lit panes + growth grid line
            val tx = w * 0.72f
            drawRoundRect(
                color = palette.propPrimary,
                topLeft = Offset(tx, groundY - h * 0.42f),
                size = Size(w * 0.14f, h * 0.42f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            for (row in 0..3) {
                drawLine(
                    color = palette.propHighlight,
                    start = Offset(tx + w * 0.025f, groundY - h * (0.10f + row * 0.075f)),
                    end = Offset(tx + w * 0.115f, groundY - h * (0.10f + row * 0.075f)),
                    strokeWidth = 2.5f
                )
            }
        }
        StageBackdropType.ELDERHOOD -> {
            // Timber retirement garden bench & warm garden lantern on right
            val benchX = w * 0.64f
            drawRoundRect(palette.propPrimary, Offset(benchX, groundY - h * 0.09f), Size(w * 0.18f, h * 0.03f), CornerRadius(3f, 3f))
            drawRoundRect(palette.propSecondary, Offset(benchX, groundY - h * 0.15f), Size(w * 0.18f, h * 0.04f), CornerRadius(3f, 3f))
            drawLine(palette.propPrimary, Offset(benchX + 6f, groundY - h * 0.15f), Offset(benchX + 6f, groundY), strokeWidth = 3f)
            drawLine(palette.propPrimary, Offset(benchX + w * 0.18f - 6f, groundY - h * 0.15f), Offset(benchX + w * 0.18f - 6f, groundY), strokeWidth = 3f)
            // Warm glowing garden lantern post
            val lampX = w * 0.88f
            drawLine(palette.propPrimary, Offset(lampX, groundY), Offset(lampX, groundY - h * 0.28f), strokeWidth = 3f)
            drawCircle(palette.celestialHalo, h * 0.075f, Offset(lampX, groundY - h * 0.29f))
            drawCircle(palette.celestialCore, h * 0.026f, Offset(lampX, groundY - h * 0.29f))
        }
        StageBackdropType.PRISON -> {
            // Concrete block wall + heavy steel bars & lintel
            val barSpacing = w / 9f
            for (i in 0..9) {
                val bx = i * barSpacing
                drawLine(palette.propPrimary, Offset(bx, 0f), Offset(bx, h), strokeWidth = 4.5f)
            }
            drawRect(palette.propSecondary, Offset(0f, h * 0.25f), Size(w, 6f))
            drawRect(palette.propSecondary, Offset(0f, h * 0.68f), Size(w, 6f))
        }
        StageBackdropType.HOSPITAL -> {
            // Calm clinical sunlit hospital window frame & smooth monitor wave (strictly NO red cross)
            drawRoundRect(
                color = palette.propSecondary,
                topLeft = Offset(w * 0.62f, h * 0.14f),
                size = Size(w * 0.28f, h * 0.44f),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 3.5f)
            )
            drawLine(palette.propSecondary, Offset(w * 0.76f, h * 0.14f), Offset(w * 0.76f, h * 0.58f), strokeWidth = 2f)
            drawLine(palette.propSecondary, Offset(w * 0.62f, h * 0.36f), Offset(w * 0.90f, h * 0.36f), strokeWidth = 2f)
            val ecg = Path().apply {
                val ey = groundY - h * 0.10f
                moveTo(w * 0.42f, ey)
                lineTo(w * 0.60f, ey)
                lineTo(w * 0.64f, ey - h * 0.08f)
                lineTo(w * 0.68f, ey + h * 0.07f)
                lineTo(w * 0.72f, ey - h * 0.16f)
                lineTo(w * 0.76f, ey + h * 0.09f)
                lineTo(w * 0.80f, ey)
                lineTo(w * 0.96f, ey)
            }
            drawPath(ecg, palette.skylineAccent, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawNearGroundAndAvatarShadow(
    key: HeroSceneBitmapKey,
    palette: HeroScenePalette,
    vegetation: VegetationStyle
) {
    val w = size.width
    val h = size.height
    val groundY = h * 0.74f

    // Undulating near ground shelf
    val groundPath = Path().apply {
        moveTo(0f, groundY)
        quadraticTo(w * 0.35f, groundY - h * 0.04f, w * 0.72f, groundY + h * 0.02f)
        lineTo(w, groundY - h * 0.01f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = groundPath,
        brush = Brush.verticalGradient(
            colors = listOf(palette.groundTop, palette.groundBottom),
            startY = groundY - h * 0.05f,
            endY = h
        )
    )

    // Subtle seasonal tuft near bottom-right when outdoors
    if (key.stageType != StageBackdropType.PRISON && key.stageType != StageBackdropType.HOSPITAL) {
        val grassColor = if (vegetation == VegetationStyle.DATE_PALM_OASIS) palette.foliageSecondary else palette.foliagePrimary
        drawCircle(grassColor.copy(alpha = 0.25f), h * 0.055f, Offset(w * 0.92f, h * 0.80f))
    }

    // Soft grounded shadow directly beneath left/hero avatar slot
    val shadowCenter = Offset(w * 0.14f, h * 0.79f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.avatarShadow, Color.Transparent),
            center = shadowCenter,
            radius = w * 0.11f
        ),
        topLeft = Offset(shadowCenter.x - w * 0.11f, shadowCenter.y - h * 0.045f),
        size = Size(w * 0.22f, h * 0.09f)
    )
}

private fun DrawScope.drawWeatherLayer(
    weather: HeroWeather,
    palette: HeroScenePalette,
    maxParticles: Int
) {
    val w = size.width
    val h = size.height
    val count = maxParticles.coerceIn(1, MAX_WEATHER_PARTICLES)
    val baseColor = palette.weatherParticle

    when (weather) {
        HeroWeather.RAIN -> {
            for (i in 0 until count) {
                val px = ((i * 53 + 17) % 100) / 100f * w
                val py = ((i * 37 + 9) % 100) / 100f * h
                drawLine(
                    color = baseColor.copy(alpha = 0.36f),
                    start = Offset(px, py),
                    end = Offset(px - 6f, py + 14f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }
        }
        HeroWeather.SNOW -> {
            for (i in 0 until count) {
                val px = ((i * 61 + 23) % 100) / 100f * w
                val py = ((i * 43 + 13) % 100) / 100f * h
                drawCircle(
                    color = baseColor.copy(alpha = if (i % 2 == 0) 0.58f else 0.35f),
                    radius = if (i % 3 == 0) 2.8f else 1.8f,
                    center = Offset(px, py)
                )
            }
        }
        HeroWeather.DUST_HAZE -> {
            for (i in 0 until (count.coerceAtMost(24))) {
                val px = ((i * 67 + 19) % 100) / 100f * w
                val py = h * 0.35f + ((i * 29) % 55) / 100f * h
                drawCircle(
                    color = baseColor.copy(alpha = 0.22f),
                    radius = 2.2f + (i % 3),
                    center = Offset(px, py)
                )
            }
        }
        HeroWeather.HEAT_SHIMMER -> {
            for (i in 0 until 4) {
                val y = h * (0.48f + i * 0.08f)
                drawLine(
                    color = baseColor.copy(alpha = 0.16f),
                    start = Offset(w * 0.25f, y),
                    end = Offset(w * 0.92f, y - 3f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }
        HeroWeather.CLEAR -> Unit
    }
}

private fun DrawScope.drawCloudPuff(center: Offset, rx: Float, ry: Float, color: Color) {
    drawOval(color, Offset(center.x - rx, center.y - ry), Size(rx * 2f, ry * 2f))
    drawOval(color, Offset(center.x - rx * 1.4f, center.y - ry * 0.45f), Size(rx * 1.15f, ry * 1.35f))
    drawOval(color, Offset(center.x + rx * 0.25f, center.y - ry * 0.55f), Size(rx * 1.1f, ry * 1.45f))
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
    val tokens = MaishaKitTheme.tokens
    val baseColor = if (isCriticalWarning) tokens.danger.accent else tokens.warning.accent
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
