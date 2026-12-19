package com.maisha.game.ui.illustrations

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as UiCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.CountryMotifStyle
import com.maisha.game.ui.components.StoryEventCategory
import com.maisha.game.ui.components.resolveCountryMotif
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.HeroSeason
import com.maisha.game.ui.theme.HeroWeather
import com.maisha.game.ui.theme.LocalIsDarkTheme
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.StorySceneColorPalettes
import com.maisha.game.ui.theme.StorySceneComposerPalettes
import com.maisha.game.ui.theme.Tone
import kotlin.math.abs

/** 30 layered vector settings for the Prompt 36 Story Scene Composer (zero houses of worship). */
enum class StorySceneSetting(val isIndoor: Boolean) {
    HOME_INTERIOR(true),
    KITCHEN(true),
    CLASSROOM(true),
    PLAYGROUND(false),
    SCHOOL_GATE(false),
    EXAM_HALL(true),
    LECTURE_HALL(true),
    DORM(true),
    OPEN_PLAN_OFFICE(true),
    MEETING_ROOM(true),
    WORKSHOP(true),
    MARKET_STALL(false),
    STREET_AT_NIGHT(false),
    BUS_STOP(false),
    CLINIC(true),
    HOSPITAL_WARD(true),
    COURTROOM(true),
    POLICE_STATION(true),
    PRISON_YARD(false),
    BANK(true),
    SHOP(true),
    RESTAURANT(true),
    COMMUNITY_HALL(true),
    PARTY(true),
    AIRPORT(false),
    BEACH(false),
    VILLAGE_PATH(false),
    FARM(false),
    STADIUM(false),
    STAGE(true)
}

enum class SceneTimeOfDay {
    DAWN,
    MORNING,
    AFTERNOON,
    DUSK,
    NIGHT
}

enum class SceneMood {
    WARM_JOY,
    COOL_FEAR,
    SEPIA_MEMORY,
    CRISP_FOCUS,
    TENSE_NOIR
}

enum class SceneProp {
    LOCAL_TRANSPORT,
    MONEY_APP_PHONE,
    BOOKS_STACK,
    LAPTOP,
    COFFEE_MUG,
    MEDICAL_CHART
}

@Immutable
data class NpcSlotPlacement(
    val side: Int,
    val scale: Float,
    val variant: Int
)

/** Deterministic scene composition blueprint derived from event + country + age + life seed. */
@Immutable
data class SceneSpec(
    val setting: StorySceneSetting,
    val timeOfDay: SceneTimeOfDay,
    val season: HeroSeason,
    val weather: HeroWeather,
    val props: List<SceneProp>,
    val npcSlots: List<NpcSlotPlacement>,
    val mood: SceneMood,
    val countryCode: String = "KE",
    val category: StoryEventCategory = StoryEventCategory.LIFE,
    val moneyAppLabel: String = "M-Pesa",
    val countryMotif: CountryMotifStyle = CountryMotifStyle.AFRO_GEOMETRIC,
    val variantSeed: Int = 0
)

/**
 * Deterministically composes a [SceneSpec] from `(event, category, countryCode, age, hasNpc, lifeSeed)`
 * so repeated lives render visibly distinct scenes while identical runs are 100% reproducible.
 */
fun composeSceneSpec(
    event: LifeEvent,
    category: StoryEventCategory,
    countryCode: String,
    age: Int,
    hasNpc: Boolean,
    lifeSeed: Long,
    resultTone: Tone? = null
): SceneSpec {
    val tags = event.tags.map { it.lowercase() }
    val textLower = "${event.id} ${event.text}".lowercase()
    val seedInt = mixSceneSeed(event.id, countryCode, age, lifeSeed)
    val season = HeroScenePalettes.seasonFor(countryCode, age)
    val flavor = CountryCatalog.flavorFor(countryCode)
    val motif = resolveCountryMotif(countryCode)

    val candidatePool = resolveSettingCandidates(category, tags, textLower, age)
    val settingIdx = abs(seedInt xor (seedInt ushr 11)) % candidatePool.size
    val setting = candidatePool[settingIdx]
    val weather = HeroScenePalettes.weatherFor(countryCode, season, age, isHospitalOrInterior = setting.isIndoor)

    val timePool = when (setting) {
        StorySceneSetting.STREET_AT_NIGHT, StorySceneSetting.PARTY -> listOf(SceneTimeOfDay.DUSK, SceneTimeOfDay.NIGHT)
        StorySceneSetting.CLASSROOM, StorySceneSetting.EXAM_HALL, StorySceneSetting.PLAYGROUND ->
            listOf(SceneTimeOfDay.MORNING, SceneTimeOfDay.AFTERNOON)
        else -> when {
            age < 13 -> listOf(SceneTimeOfDay.DAWN, SceneTimeOfDay.MORNING, SceneTimeOfDay.AFTERNOON)
            age < 55 -> listOf(SceneTimeOfDay.MORNING, SceneTimeOfDay.AFTERNOON, SceneTimeOfDay.DUSK)
            else -> listOf(SceneTimeOfDay.DAWN, SceneTimeOfDay.DUSK, SceneTimeOfDay.NIGHT)
        }
    }
    val timeOfDay = timePool[abs((seedInt ushr 5) xor (seedInt shl 3)) % timePool.size]

    val baseMood = when (resultTone) {
        Tone.POSITIVE, Tone.WARM -> SceneMood.WARM_JOY
        Tone.DANGER -> if (timeOfDay == SceneTimeOfDay.NIGHT) SceneMood.TENSE_NOIR else SceneMood.COOL_FEAR
        else -> when {
            "heritage" in tags || "nostalgia" in tags || age >= 65 -> SceneMood.SEPIA_MEMORY
            category == StoryEventCategory.CRIME || setting == StorySceneSetting.PRISON_YARD -> SceneMood.TENSE_NOIR
            category == StoryEventCategory.HEALTH && (abs(seedInt ushr 7) % 2 == 0) -> SceneMood.COOL_FEAR
            category == StoryEventCategory.MILESTONE || category == StoryEventCategory.RELATIONSHIP -> SceneMood.WARM_JOY
            category == StoryEventCategory.EDUCATION || category == StoryEventCategory.CAREER ->
                if (abs(seedInt ushr 7) % 3 == 0) SceneMood.WARM_JOY else SceneMood.CRISP_FOCUS
            else -> SceneMood.entries[abs((seedInt ushr 9) xor (seedInt ushr 17)) % SceneMood.entries.size]
        }
    }

    val props = buildList {
        val preferTransit = !setting.isIndoor ||
            setting in setOf(StorySceneSetting.BUS_STOP, StorySceneSetting.SCHOOL_GATE, StorySceneSetting.AIRPORT, StorySceneSetting.MARKET_STALL, StorySceneSetting.VILLAGE_PATH)
        val localProp = if (preferTransit && abs(seedInt ushr 2) % 3 != 0) {
            SceneProp.LOCAL_TRANSPORT
        } else {
            SceneProp.MONEY_APP_PHONE
        }
        add(localProp)
        when (category) {
            StoryEventCategory.EDUCATION -> add(SceneProp.BOOKS_STACK)
            StoryEventCategory.CAREER, StoryEventCategory.FINANCE -> add(SceneProp.LAPTOP)
            StoryEventCategory.HEALTH -> add(SceneProp.MEDICAL_CHART)
            StoryEventCategory.RELATIONSHIP, StoryEventCategory.LIFE -> add(SceneProp.COFFEE_MUG)
            else -> add(if (localProp == SceneProp.LOCAL_TRANSPORT) SceneProp.MONEY_APP_PHONE else SceneProp.BOOKS_STACK)
        }
    }.distinct()

    val npcCount = when {
        hasNpc && abs(seedInt ushr 9) % 2 == 0 -> 2
        hasNpc -> 1
        setting in setOf(StorySceneSetting.MARKET_STALL, StorySceneSetting.PARTY, StorySceneSetting.LECTURE_HALL, StorySceneSetting.CLASSROOM) -> 2
        abs(seedInt ushr 10) % 3 == 0 -> 1
        else -> 0
    }
    val npcSlots = (0 until npcCount).map { slotIdx ->
        val side = if ((slotIdx + (seedInt ushr 11)) % 2 == 0) -1 else 1
        NpcSlotPlacement(
            side = side,
            scale = if (slotIdx == 0) 1.0f else 0.85f,
            variant = abs(seedInt + slotIdx) % 4
        )
    }

    return SceneSpec(
        setting = setting,
        timeOfDay = timeOfDay,
        season = season,
        weather = weather,
        props = props,
        npcSlots = npcSlots,
        mood = baseMood,
        countryCode = countryCode.uppercase(),
        category = category,
        moneyAppLabel = flavor.popularMoneyAppOrBank ?: "mobile banking",
        countryMotif = motif,
        variantSeed = abs(seedInt)
    )
}

private fun resolveSettingCandidates(
    category: StoryEventCategory,
    tags: List<String>,
    textLower: String,
    age: Int
): List<StorySceneSetting> {
    val specific = mutableListOf<StorySceneSetting>()
    fun addIf(cond: Boolean, setting: StorySceneSetting) {
        if (cond && setting !in specific) specific += setting
    }
    addIf("kitchen" in textLower || "cook" in textLower || "dinner" in textLower, StorySceneSetting.KITCHEN)
    addIf("classroom" in textLower || "teacher" in textLower || "homework" in textLower, StorySceneSetting.CLASSROOM)
    addIf("playground" in textLower || "recess" in textLower, StorySceneSetting.PLAYGROUND)
    addIf("exam" in textLower || "test" in textLower || "finals" in textLower, StorySceneSetting.EXAM_HALL)
    addIf("lecture" in textLower || "professor" in textLower || "university" in textLower, StorySceneSetting.LECTURE_HALL)
    addIf("dorm" in textLower || "roommate" in textLower || "hostel" in textLower, StorySceneSetting.DORM)
    addIf("office" in textLower || "deadline" in textLower || "promotion" in textLower, StorySceneSetting.OPEN_PLAN_OFFICE)
    addIf("meeting" in textLower || "pitch" in textLower || "board" in textLower, StorySceneSetting.MEETING_ROOM)
    addIf("workshop" in textLower || "repair" in textLower || "mechanic" in textLower, StorySceneSetting.WORKSHOP)
    addIf("market" in textLower || "vendor" in textLower || "stall" in textLower, StorySceneSetting.MARKET_STALL)
    addIf("bus" in textLower || "commute" in textLower || "matatu" in textLower || "train" in textLower, StorySceneSetting.BUS_STOP)
    addIf("clinic" in textLower || "checkup" in textLower || "doctor" in textLower, StorySceneSetting.CLINIC)
    addIf("hospital" in textLower || "ward" in textLower || "surgery" in textLower, StorySceneSetting.HOSPITAL_WARD)
    addIf("court" in textLower || "judge" in textLower || "trial" in textLower, StorySceneSetting.COURTROOM)
    addIf("police" in textLower || "officer" in textLower || "arrest" in textLower, StorySceneSetting.POLICE_STATION)
    addIf("prison" in textLower || "cell" in textLower || "yard" in textLower || "requires_incarcerated" in tags, StorySceneSetting.PRISON_YARD)
    addIf("bank" in textLower || "loan" in textLower || "mortgage" in textLower || "finance" in tags, StorySceneSetting.BANK)
    addIf("shop" in textLower || "store" in textLower || "grocer" in textLower || "finance" in tags, StorySceneSetting.SHOP)
    addIf("restaurant" in textLower || "cafe" in textLower || "date" in textLower || "family" in tags || "relationship" in tags, StorySceneSetting.RESTAURANT)
    addIf("party" in textLower || "birthday" in textLower || "dance" in textLower, StorySceneSetting.PARTY)
    addIf("airport" in textLower || "flight" in textLower || "travel" in textLower, StorySceneSetting.AIRPORT)
    addIf("beach" in textLower || "coast" in textLower || "sea" in textLower, StorySceneSetting.BEACH)
    addIf("village" in textLower || "countryside" in textLower || "family" in textLower, StorySceneSetting.VILLAGE_PATH)
    addIf("farm" in textLower || "harvest" in textLower || "crop" in textLower, StorySceneSetting.FARM)
    addIf("stadium" in textLower || "match" in textLower || "football" in textLower, StorySceneSetting.STADIUM)
    addIf("stage" in textLower || "graduation" in textLower || "concert" in textLower, StorySceneSetting.STAGE)

    val categoryDefaults = when (category) {
        StoryEventCategory.EDUCATION -> when {
            age < 12 -> listOf(StorySceneSetting.CLASSROOM, StorySceneSetting.PLAYGROUND, StorySceneSetting.SCHOOL_GATE, StorySceneSetting.COMMUNITY_HALL)
            age < 18 -> listOf(StorySceneSetting.CLASSROOM, StorySceneSetting.SCHOOL_GATE, StorySceneSetting.EXAM_HALL, StorySceneSetting.STADIUM)
            else -> listOf(StorySceneSetting.LECTURE_HALL, StorySceneSetting.DORM, StorySceneSetting.EXAM_HALL, StorySceneSetting.SHOP)
        }
        StoryEventCategory.CAREER -> listOf(StorySceneSetting.OPEN_PLAN_OFFICE, StorySceneSetting.MEETING_ROOM, StorySceneSetting.WORKSHOP, StorySceneSetting.BUS_STOP, StorySceneSetting.STAGE)
        StoryEventCategory.FINANCE -> listOf(StorySceneSetting.BANK, StorySceneSetting.SHOP, StorySceneSetting.MARKET_STALL, StorySceneSetting.OPEN_PLAN_OFFICE, StorySceneSetting.RESTAURANT)
        StoryEventCategory.CRIME -> listOf(StorySceneSetting.STREET_AT_NIGHT, StorySceneSetting.POLICE_STATION, StorySceneSetting.COURTROOM, StorySceneSetting.PRISON_YARD)
        StoryEventCategory.HEALTH -> listOf(StorySceneSetting.CLINIC, StorySceneSetting.HOSPITAL_WARD, StorySceneSetting.HOME_INTERIOR)
        StoryEventCategory.RELATIONSHIP -> listOf(StorySceneSetting.HOME_INTERIOR, StorySceneSetting.KITCHEN, StorySceneSetting.RESTAURANT, StorySceneSetting.PARTY, StorySceneSetting.BEACH, StorySceneSetting.COMMUNITY_HALL)
        StoryEventCategory.MILESTONE -> listOf(StorySceneSetting.STAGE, StorySceneSetting.COMMUNITY_HALL, StorySceneSetting.STADIUM, StorySceneSetting.PARTY, StorySceneSetting.AIRPORT)
        StoryEventCategory.LIFE -> listOf(StorySceneSetting.HOME_INTERIOR, StorySceneSetting.VILLAGE_PATH, StorySceneSetting.BUS_STOP, StorySceneSetting.MARKET_STALL, StorySceneSetting.FARM, StorySceneSetting.BEACH)
    }

    categoryDefaults.forEach { if (it !in specific) specific += it }
    return specific
}

private fun mixSceneSeed(eventId: String, countryCode: String, age: Int, lifeSeed: Long): Int {
    var h = (lifeSeed * 0x9E3779B97F4A7C15uL.toLong()) xor
        (eventId.hashCode().toLong() * 0xBF58476D1CE4E5B9uL.toLong())
    h = h xor (countryCode.uppercase().hashCode().toLong() shl 16) xor (age.toLong() * 0x94D049BB133111EBuL.toLong())
    h = (h xor (h ushr 30)) * 0xBF58476D1CE4E5B9uL.toLong()
    h = (h xor (h ushr 27)) * 0x94D049BB133111EBuL.toLong()
    return (h xor (h ushr 31)).toInt()
}

data class StorySceneCacheKey(
    val setting: StorySceneSetting,
    val timeOfDay: SceneTimeOfDay,
    val season: HeroSeason,
    val weather: HeroWeather,
    val mood: SceneMood,
    val propsHash: Int,
    val npcCount: Int,
    val countryCode: String,
    val moneyAppLabel: String,
    val variantBucket: Int,
    val darkTheme: Boolean,
    val widthPx: Int,
    val heightPx: Int
)

/** Offscreen LRU cache for composed Story Scene layers with ColorMatrix mood grading. */
object StorySceneBitmapCache {
    private const val MAX_ENTRIES = 48
    private val cache = object : LruCache<StorySceneCacheKey, ImageBitmap>(MAX_ENTRIES) {}

    fun size(): Int = cache.size()

    fun clear() {
        cache.evictAll()
    }

    fun getOrCreate(
        spec: SceneSpec,
        darkTheme: Boolean,
        widthPx: Int,
        heightPx: Int,
        density: Float = 2f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr
    ): ImageBitmap {
        val safeW = widthPx.coerceIn(64, 1440)
        val safeH = heightPx.coerceIn(48, 900)
        val key = StorySceneCacheKey(
            setting = spec.setting,
            timeOfDay = spec.timeOfDay,
            season = spec.season,
            weather = spec.weather,
            mood = spec.mood,
            propsHash = spec.props.hashCode(),
            npcCount = spec.npcSlots.size,
            countryCode = spec.countryCode.uppercase(),
            moneyAppLabel = spec.moneyAppLabel,
            variantBucket = spec.variantSeed and 0x7,
            darkTheme = darkTheme,
            widthPx = safeW,
            heightPx = safeH
        )
        cache.get(key)?.let { return it }

        val rendered = renderSceneBitmap(spec, darkTheme, safeW, safeH, density, layoutDirection)
        cache.put(key, rendered)
        return rendered
    }

    private fun renderSceneBitmap(
        spec: SceneSpec,
        darkTheme: Boolean,
        widthPx: Int,
        heightPx: Int,
        density: Float,
        layoutDirection: LayoutDirection
    ): ImageBitmap {
        val rawBmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val rawImage = rawBmp.asImageBitmap()
        val rawCanvas = UiCanvas(rawImage)
        val drawScope = CanvasDrawScope()

        val (_, _, accent) = when (spec.category) {
            StoryEventCategory.CAREER -> StorySceneColorPalettes.careerTriple(darkTheme)
            StoryEventCategory.EDUCATION -> StorySceneColorPalettes.educationTriple(darkTheme)
            StoryEventCategory.FINANCE -> StorySceneColorPalettes.financeTriple(darkTheme)
            StoryEventCategory.RELATIONSHIP -> StorySceneColorPalettes.relationshipTriple(darkTheme)
            StoryEventCategory.HEALTH -> StorySceneColorPalettes.healthTriple(darkTheme)
            StoryEventCategory.CRIME -> StorySceneColorPalettes.crimeTriple(darkTheme)
            StoryEventCategory.MILESTONE -> StorySceneColorPalettes.milestoneTriple(darkTheme)
            StoryEventCategory.LIFE -> StorySceneColorPalettes.lifeTriple(darkTheme)
        }
        val baseFade = StorySceneColorPalettes.baseSurface(darkTheme)

        drawScope.draw(
            density = Density(density),
            layoutDirection = layoutDirection,
            canvas = rawCanvas,
            size = Size(widthPx.toFloat(), heightPx.toFloat())
        ) {
            if (spec.setting.isIndoor) {
                drawIndoorSettingLayers(spec, accent, darkTheme)
            } else {
                drawOutdoorSettingLayers(spec, accent, darkTheme)
            }
            drawNpcSlotSilhouettes(spec.npcSlots, darkTheme)
            drawScenePropsLayer(spec, accent, darkTheme)
            if (!spec.setting.isIndoor) {
                drawSceneWeatherParticles(spec.weather, darkTheme)
            }
        }

        val gradedBmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val gradedAndroidCanvas = AndroidCanvas(gradedBmp)
        val matrix = ColorMatrix(StorySceneComposerPalettes.moodColorMatrixValues(spec.mood.ordinal))
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        gradedAndroidCanvas.drawBitmap(rawBmp, 0f, 0f, paint)
        rawBmp.recycle()

        val gradedImage = gradedBmp.asImageBitmap()
        val gradedComposeCanvas = UiCanvas(gradedImage)
        drawScope.draw(
            density = Density(density),
            layoutDirection = layoutDirection,
            canvas = gradedComposeCanvas,
            size = Size(widthPx.toFloat(), heightPx.toFloat())
        ) {
            drawRect(StorySceneComposerPalettes.moodOverlayColor(spec.mood.ordinal, darkTheme))
            // Soft bottom scrim blending scene into card surface & keeping HUD pills >= 4.5:1
            val scrim = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.80f to Color.Transparent,
                1.0f to baseFade
            )
            drawRect(scrim)
        }

        return gradedImage
    }
}

/**
 * Renders a cached multi-layer procedural [SceneSpec] backdrop with optional:
 * - Animated element 1: gentle ambient light gleam (skipped on Low / ReduceMotion)
 * - Animated element 2: slow 1.0 -> 1.04 result zoom over 600ms (skipped on Low / ReduceMotion)
 */
@Composable
fun StorySceneComposedCanvas(
    spec: SceneSpec,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalIsDarkTheme.current,
    resultZoom: Boolean = false
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val reducedMotion = LocalReducedMotion.current
    val perfTier = LocalPerformanceTier.current
    val allowMotion = !reducedMotion && perfTier != PerformanceTier.LOW

    val zoomAnim = remember(spec.setting, spec.variantSeed) { Animatable(1f) }
    LaunchedEffect(resultZoom, allowMotion) {
        if (!allowMotion || !resultZoom) {
            zoomAnim.snapTo(1f)
        } else {
            zoomAnim.animateTo(
                targetValue = 1.04f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }
    }

    val driftProgress = if (allowMotion) {
        val transition = rememberInfiniteTransition(label = "sceneAmbientDrift")
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sceneBeamDrift"
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                val s = zoomAnim.value
                scaleX = s
                scaleY = s
            }
    ) {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            val wPx = size.width.toInt().coerceAtLeast(120)
            val hPx = size.height.toInt().coerceAtLeast(90)
            val cached = StorySceneBitmapCache.getOrCreate(
                spec = spec,
                darkTheme = darkTheme,
                widthPx = wPx,
                heightPx = hPx,
                density = density.density,
                layoutDirection = layoutDirection
            )
            drawImage(
                image = cached,
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
            )
        }

        if (allowMotion && driftProgress != null) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = driftProgress.value * (size.width * 0.03f)
                    }
                    .drawWithCache {
                        val sheen = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (darkTheme) 0.06f else 0.12f), Color.Transparent),
                            center = Offset(size.width * 0.35f, size.height * 0.25f),
                            radius = (size.width * 0.45f).coerceAtLeast(1f)
                        )
                        onDrawBehind {
                            drawRect(sheen)
                        }
                    }
            )
        }
    }
}
