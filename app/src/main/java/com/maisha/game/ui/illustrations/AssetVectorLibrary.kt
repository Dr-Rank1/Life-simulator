package com.maisha.game.ui.illustrations

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AssetPaintPalettes
import com.maisha.game.ui.theme.AssetTierBand
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.maishaSurface
import kotlin.math.abs
import kotlin.math.roundToInt

/** Procedural asset illustration archetypes covering every catalog & localized transport vehicle. */
enum class AssetIllustrationArchetype {
    BICYCLE,
    MOTORBIKE,
    HATCHBACK,
    SEDAN,
    SUV,
    PICKUP,
    MINIBUS,
    MASS_TRANSIT_LOCAL,
    SPORTS_CAR,
    SPEEDBOAT,
    YACHT,
    PRIVATE_JET,
    RENTED_ROOM,
    APARTMENT,
    TOWNHOUSE,
    BUNGALOW,
    RURAL_HOMESTEAD,
    VILLA,
    MANSION,
    PENTHOUSE,
    LAND_PLOT,
    HEIRLOOM_RELIC
}

/** Three cached raster detail levels: crisp thumbnail (56dp), shop/owned card (120dp), hero detail (220dp). */
enum class AssetDetailLevel(val targetDp: Dp) {
    THUMBNAIL_56(56.dp),
    CARD_120(120.dp),
    HERO_220(220.dp)
}

internal data class AssetBitmapCacheKey(
    val archetype: AssetIllustrationArchetype,
    val detail: AssetDetailLevel,
    val paintIndex: Int,
    val conditionBucket: Int,
    val countryCode: String,
    val catalogId: String,
    val darkTheme: Boolean,
    val widthPx: Int,
    val heightPx: Int
)

internal object AssetVectorBitmapCache {
    private val cache = LruCache<AssetBitmapCacheKey, ImageBitmap>(64)

    fun getOrCreate(
        key: AssetBitmapCacheKey,
        density: Float,
        layoutDirection: LayoutDirection
    ): ImageBitmap {
        cache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(
            key.widthPx.coerceAtLeast(1),
            key.heightPx.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        ).asImageBitmap()
        CanvasDrawScope().draw(
            androidx.compose.ui.unit.Density(density),
            layoutDirection,
            ComposeCanvas(bmp),
            Size(key.widthPx.toFloat(), key.heightPx.toFloat())
        ) {
            val swatch = AssetPaintPalettes.swatchFor(key.paintIndex)
            when (key.archetype) {
                AssetIllustrationArchetype.BICYCLE,
                AssetIllustrationArchetype.MOTORBIKE,
                AssetIllustrationArchetype.HATCHBACK,
                AssetIllustrationArchetype.SEDAN,
                AssetIllustrationArchetype.SUV,
                AssetIllustrationArchetype.PICKUP,
                AssetIllustrationArchetype.MINIBUS,
                AssetIllustrationArchetype.MASS_TRANSIT_LOCAL,
                AssetIllustrationArchetype.SPORTS_CAR,
                AssetIllustrationArchetype.SPEEDBOAT,
                AssetIllustrationArchetype.YACHT,
                AssetIllustrationArchetype.PRIVATE_JET -> drawVehicleVector(
                    archetype = key.archetype,
                    countryCode = key.countryCode,
                    swatch = swatch,
                    detail = key.detail,
                    darkTheme = key.darkTheme
                )
                else -> drawPropertyOrRelicVector(
                    archetype = key.archetype,
                    catalogId = key.catalogId,
                    swatch = swatch,
                    detail = key.detail,
                    darkTheme = key.darkTheme
                )
            }
            drawConditionOverlay(key.conditionBucket, key.detail)
        }
        cache.put(key, bmp)
        return bmp
    }

    fun size(): Int = cache.size()

    fun clear() {
        cache.evictAll()
    }
}

private fun DrawScope.drawConditionOverlay(conditionBucket: Int, detail: AssetDetailLevel) {
    val w = size.width
    val h = size.height
    val strokeW = (w * 0.011f).coerceIn(1f, 2.6f)
    when (conditionBucket) {
        0 -> { // Worn < 40%: dust puffs & hairline dents
            drawCircle(AssetPaintPalettes.DustSmudge, minOf(w, h) * 0.08f, Offset(w * 0.28f, h * 0.65f))
            drawCircle(AssetPaintPalettes.DustSmudge, minOf(w, h) * 0.065f, Offset(w * 0.66f, h * 0.62f))
            drawLine(AssetPaintPalettes.ScratchDark, Offset(w * 0.36f, h * 0.48f), Offset(w * 0.43f, h * 0.56f), strokeW, StrokeCap.Round)
            drawLine(AssetPaintPalettes.ScratchDark, Offset(w * 0.56f, h * 0.44f), Offset(w * 0.62f, h * 0.50f), strokeW, StrokeCap.Round)
            if (detail != AssetDetailLevel.THUMBNAIL_56) {
                drawLine(AssetPaintPalettes.ScratchDark, Offset(w * 0.44f, h * 0.58f), Offset(w * 0.51f, h * 0.54f), strokeW * 0.9f, StrokeCap.Round)
            }
        }
        2 -> { // Mint > 85%: diagonal gleam + sparkle glints
            drawLine(
                color = Color.White.copy(alpha = 0.42f),
                start = Offset(w * 0.24f, h * 0.34f),
                end = Offset(w * 0.36f, h * 0.22f),
                strokeWidth = strokeW * 1.4f,
                cap = StrokeCap.Round
            )
            drawSparkleCross(w * 0.78f, h * 0.25f, minOf(w, h) * 0.055f, Color.White.copy(alpha = 0.85f), strokeW)
            if (detail != AssetDetailLevel.THUMBNAIL_56) {
                drawSparkleCross(w * 0.21f, h * 0.31f, minOf(w, h) * 0.04f, AssetPaintPalettes.WarmWindowGlow, strokeW * 0.85f)
            }
        }
    }
}

private fun DrawScope.drawSparkleCross(cx: Float, cy: Float, r: Float, color: Color, strokeW: Float) {
    drawLine(color, Offset(cx - r, cy), Offset(cx + r, cy), strokeW, StrokeCap.Round)
    drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r), strokeW, StrokeCap.Round)
}

fun resolveArchetypeForCatalog(
    catalogId: String?,
    type: AssetType,
    name: String = "",
    purchasePrice: Int = 0
): AssetIllustrationArchetype {
    val id = catalogId.orEmpty().lowercase()
    val lowerName = name.lowercase()
    if (type == AssetType.HEIRLOOM) return AssetIllustrationArchetype.HEIRLOOM_RELIC
    if (type == AssetType.PRIVATE_JET || "jet" in id) return AssetIllustrationArchetype.PRIVATE_JET
    if (type == AssetType.BOAT) {
        return if ("yacht" in id || "yacht" in lowerName || purchasePrice >= 8_000_000) {
            AssetIllustrationArchetype.YACHT
        } else {
            AssetIllustrationArchetype.SPEEDBOAT
        }
    }
    if (type == AssetType.MOTORBIKE) {
        return if ("bicycle" in id || "bike_pedal" in id || "bicycle" in lowerName) {
            AssetIllustrationArchetype.BICYCLE
        } else {
            AssetIllustrationArchetype.MOTORBIKE
        }
    }
    if (type == AssetType.LAND) {
        return when {
            "farm" in id || "homestead" in id -> AssetIllustrationArchetype.RURAL_HOMESTEAD
            "compound" in id || "manor" in id -> AssetIllustrationArchetype.MANSION
            else -> AssetIllustrationArchetype.LAND_PLOT
        }
    }
    if (type == AssetType.CAR) {
        return when {
            "sport" in id || "sport" in lowerName -> AssetIllustrationArchetype.SPORTS_CAR
            "pickup" in id || "truck" in id -> AssetIllustrationArchetype.PICKUP
            "suv" in id || "probox" in id -> AssetIllustrationArchetype.SUV
            "minibus" in id || "matatu" in id || "danfo" in id || "transit" in id -> AssetIllustrationArchetype.MASS_TRANSIT_LOCAL
            "compact" in id || "vitz" in id -> AssetIllustrationArchetype.HATCHBACK
            else -> AssetIllustrationArchetype.SEDAN
        }
    }
    // HOUSE archetypes
    return when {
        "cobertura" in id || "condo" in id -> AssetIllustrationArchetype.PENTHOUSE
        "house_karen" in id || "house_family" in id -> AssetIllustrationArchetype.VILLA
        "manor" in id || "mansion" in id || purchasePrice >= 12_000_000 -> AssetIllustrationArchetype.MANSION
        "house_thika" in id || "casa" in id -> AssetIllustrationArchetype.TOWNHOUSE
        "house_suburban" in id || "us_suburban" in id -> AssetIllustrationArchetype.BUNGALOW
        "apartment_1br" in id || "kasarani" in id || "london" in id || "haussmann" in id || "altbau" in id -> AssetIllustrationArchetype.APARTMENT
        else -> AssetIllustrationArchetype.RENTED_ROOM
    }
}

fun resolveArchetypeForOwnedAsset(asset: Asset): AssetIllustrationArchetype =
    resolveArchetypeForCatalog(asset.catalogId, asset.type, asset.name, asset.purchasePrice)

fun resolvePaintVariantForOwnedAsset(asset: Asset): Int =
    if (asset.paintVariant >= 0) asset.paintVariant
    else abs(asset.id.hashCode()) % AssetPaintPalettes.swatches.size

fun resolveDefaultPaintVariantForCatalogId(catalogId: String): Int =
    abs(catalogId.hashCode()) % AssetPaintPalettes.swatches.size

fun resolveAssetTierBand(
    basePrice: Int,
    type: AssetType,
    isHeirloom: Boolean = false
): AssetTierBand = when {
    isHeirloom -> AssetTierBand.LUXURY
    type == AssetType.PRIVATE_JET -> AssetTierBand.LUXURY
    type == AssetType.BOAT && basePrice >= 10_000_000 -> AssetTierBand.LUXURY
    basePrice >= 10_000_000 -> AssetTierBand.LUXURY
    basePrice >= 3_000_000 -> AssetTierBand.PREMIUM
    basePrice >= 750_000 -> AssetTierBand.STANDARD
    else -> AssetTierBand.BASIC
}

private fun conditionBucketFor(condition: Int): Int = when {
    condition < 40 -> 0
    condition > 85 -> 2
    else -> 1
}

/**
 * Pure-vector cached [ImageBitmap] view rendered at [detail] (`56 / 120 / 220dp`) with parametric
 * [paintIndex] and condition cues (`< 40%` dust/dents, `> 85%` gleam/sparkle).
 */
@Composable
fun AssetIllustrationView(
    archetype: AssetIllustrationArchetype,
    modifier: Modifier = Modifier,
    detail: AssetDetailLevel = AssetDetailLevel.CARD_120,
    paintIndex: Int = 0,
    condition: Int = 95,
    countryCode: String = "KE",
    catalogId: String = ""
) {
    val tokens = MaishaKitTheme.tokens
    val density = LocalDensity.current.density
    val layoutDirection = LocalLayoutDirection.current
    val conditionBucket = conditionBucketFor(condition)
    val safePaint = ((paintIndex % AssetPaintPalettes.swatches.size) + AssetPaintPalettes.swatches.size) % AssetPaintPalettes.swatches.size
    val widthPx = when (detail) {
        AssetDetailLevel.THUMBNAIL_56 -> (56 * density).roundToInt().coerceIn(48, 180)
        AssetDetailLevel.CARD_120 -> (160 * density).roundToInt().coerceIn(120, 420)
        AssetDetailLevel.HERO_220 -> (240 * density).roundToInt().coerceIn(180, 640)
    }
    val heightPx = when (detail) {
        AssetDetailLevel.THUMBNAIL_56 -> (48 * density).roundToInt().coerceIn(40, 150)
        AssetDetailLevel.CARD_120 -> (108 * density).roundToInt().coerceIn(84, 300)
        AssetDetailLevel.HERO_220 -> (156 * density).roundToInt().coerceIn(120, 440)
    }

    val cachedBitmap = remember(
        archetype,
        detail,
        safePaint,
        conditionBucket,
        countryCode.uppercase(),
        catalogId,
        tokens.isDark,
        widthPx,
        heightPx,
        density,
        layoutDirection
    ) {
        AssetVectorBitmapCache.getOrCreate(
            AssetBitmapCacheKey(
                archetype = archetype,
                detail = detail,
                paintIndex = safePaint,
                conditionBucket = conditionBucket,
                countryCode = countryCode.uppercase(),
                catalogId = catalogId,
                darkTheme = tokens.isDark,
                widthPx = widthPx,
                heightPx = heightPx
            ),
            density = density,
            layoutDirection = layoutDirection
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawImage(
            image = cachedBitmap,
            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
        )
    }
}

/**
 * Framed illustration plate combining a two-tone gradient floor, Prompt 29 metallic/surface tier
 * framing (`Basic`, `Standard`, `Premium`, `Luxury`), tier badge, and optional condition pill.
 */
@Composable
fun IllustratedAssetPlate(
    archetype: AssetIllustrationArchetype,
    tierBand: AssetTierBand,
    paintIndex: Int,
    modifier: Modifier = Modifier,
    detail: AssetDetailLevel = AssetDetailLevel.CARD_120,
    condition: Int = 95,
    countryCode: String = "KE",
    catalogId: String = "",
    height: Dp = 128.dp,
    showConditionBadge: Boolean = false,
    showTierBadge: Boolean = true,
    contentDescriptionText: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val (floorTop, floorBottom) = AssetPaintPalettes.floorPlateColors(tierBand, tokens.isDark)
    val borderColor = AssetPaintPalettes.tierBorderColor(tierBand, tokens.isDark)
    val useMetal = tierBand == AssetTierBand.PREMIUM || tierBand == AssetTierBand.LUXURY

    val tierTone = when (tierBand) {
        AssetTierBand.BASIC -> Tone.NEUTRAL
        AssetTierBand.STANDARD -> Tone.INFO
        AssetTierBand.PREMIUM -> Tone.POSITIVE
        AssetTierBand.LUXURY -> Tone.WARM
    }
    val tierLabelRes = when (tierBand) {
        AssetTierBand.BASIC -> R.string.asset_tier_basic
        AssetTierBand.STANDARD -> R.string.asset_tier_standard
        AssetTierBand.PREMIUM -> R.string.asset_tier_premium
        AssetTierBand.LUXURY -> R.string.asset_tier_luxury
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .maishaSurface(
                recipe = if (useMetal) MaishaSurface.METAL else MaishaSurface.PAPER,
                tone = tierTone,
                tokens = tokens,
                lowTier = lowTier,
                cornerRadius = 14.dp,
                customBaseColor = floorTop,
                borderColorOverride = borderColor,
                includeOuterShadow = false
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(floorTop, floorBottom)))
            .border(
                width = if (tierBand == AssetTierBand.LUXURY) 2.dp else 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clipToBounds()
            .then(
                if (contentDescriptionText != null) {
                    Modifier.semantics { contentDescription = contentDescriptionText }
                } else {
                    Modifier
                }
            )
    ) {
        // Subtle gradient horizon floor band inside plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height * 0.34f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, floorBottom.copy(alpha = 0.72f))
                    )
                )
        )

        AssetIllustrationView(
            archetype = archetype,
            detail = detail,
            paintIndex = paintIndex,
            condition = condition,
            countryCode = countryCode,
            catalogId = catalogId,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )

        if (showTierBadge) {
            StatusPill(
                label = stringResource(tierLabelRes),
                tone = tierTone,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }

        if (showConditionBadge && (condition < 40 || condition > 85)) {
            StatusPill(
                label = if (condition < 40) {
                    stringResource(R.string.asset_condition_worn_badge, condition)
                } else {
                    stringResource(R.string.asset_condition_mint_badge, condition)
                },
                tone = if (condition < 40) Tone.WARNING else Tone.POSITIVE,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            )
        }
    }
}

/** Parametric paint color swatch selector rendered on shop cards before purchase. */
@Composable
fun AssetPaintSwatchPicker(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.shop_paint_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkSecondary
        )
        AssetPaintPalettes.swatches.take(6).forEachIndexed { idx, swatch ->
            val selected = idx == selectedIndex
            val cd = stringResource(R.string.asset_paint_color_cd_fmt, idx + 1)
            Box(
                modifier = Modifier
                    .size(width = 32.dp, height = 40.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(idx) }
                    .semantics {
                        role = Role.Button
                        contentDescription = cd
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 20.dp else 16.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(swatch.bodyLight, swatch.bodyDark)))
                        .border(
                            BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) tokens.inkPrimary else swatch.outline
                            ),
                            CircleShape
                        )
                )
            }
        }
    }
}
