// app/src/main/java/com/maisha/game/ui/share/ShareCardComposable.kt
package com.maisha.game.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.IllustrationCatalog
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Person
import com.maisha.game.domain.HighlightCategory
import com.maisha.game.domain.LifeCurvePoint
import com.maisha.game.domain.LifeHighlight
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.MilestoneEngine
import com.maisha.game.domain.MilestonePin
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.CrestGenerationBadge
import com.maisha.game.ui.components.EngravedStoneText
import com.maisha.game.ui.components.FamilyCrestCanvas
import com.maisha.game.ui.components.FamilyCrestHeaderCard
import com.maisha.game.ui.components.TombstoneDuskBackdrop
import com.maisha.game.ui.components.TombstoneSurroundingsPlinth
import com.maisha.game.ui.components.crestTierLabelRes
import com.maisha.game.ui.components.tombstoneStoneDetail
import com.maisha.game.ui.theme.ShareCardPalettes
import com.maisha.game.ui.components.IllustrationImage
import com.maisha.game.ui.splash.MaishaSunriseMark
import com.maisha.game.ui.summary.LifeCurveCanvas
import com.maisha.game.ui.summary.LifeSummaryFormatters
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.DarkMaishaKitTokens
import com.maisha.game.ui.theme.LightMaishaKitTokens
import com.maisha.game.ui.theme.LocalIsDarkTheme
import com.maisha.game.ui.theme.LocalKitTokens
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTokens
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone

/** Virtual canvas width matching `1080px / 2.0f` for pixel-identical preview and export scaling. */
private const val SHARE_VIRTUAL_WIDTH_DP = 540f

/**
 * Multi-template `1080x1920` story share card suite supporting Tombstone, Life Curve,
 * Heaviest Highlights, and Dynasty Tree posters across both Light and Dark themes.
 *
 * Uses proportional [LocalDensity] scaling inside a `9:16` viewport so dialog previews
 * match the offscreen `1080x1920` bitmap byte-for-byte without clipping.
 */
@Composable
fun ShareCardComposable(
    data: ShareCardData,
    modifier: Modifier = Modifier,
    template: ShareCardTemplate = ShareCardTemplate.TOMBSTONE,
    darkTheme: Boolean = LocalIsDarkTheme.current
) {
    val activeTokens = if (darkTheme) DarkMaishaKitTokens else LightMaishaKitTokens
    val outerDensity = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier.aspectRatio(9f / 16f)
    ) {
        val scaleFactor = (maxWidth.value / SHARE_VIRTUAL_WIDTH_DP).coerceIn(0.25f, 3.0f)
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = outerDensity.density * scaleFactor,
                fontScale = 1f
            ),
            LocalKitTokens provides activeTokens,
            LocalIsDarkTheme provides darkTheme,
            LocalReducedMotion provides true
        ) {
            ShareCardPosterContent(
                data = data,
                template = template,
                tokens = activeTokens,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ShareCardPosterContent(
    data: ShareCardData,
    template: ShareCardTemplate,
    tokens: MaishaKitTokens,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (tokens.isDark) {
        Brush.verticalGradient(ShareCardPalettes.DarkBackgroundGradient)
    } else {
        Brush.verticalGradient(ShareCardPalettes.LightBackgroundGradient)
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            tokens.brand.accent.copy(alpha = 0.72f),
            tokens.warm.accent.copy(alpha = 0.58f),
            tokens.info.accent.copy(alpha = 0.40f)
        )
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(bgBrush)
            .border(width = 3.dp, brush = borderBrush, shape = RoundedCornerShape(32.dp))
    ) {
        // Subtle ambient sunrise glow circles (zero per-frame alloc)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
                .size(260.dp)
                .clip(CircleShape)
                .background(tokens.warm.accent.copy(alpha = if (tokens.isDark) 0.08f else 0.12f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(28.dp)
                .size(180.dp)
                .clip(CircleShape)
                .background(tokens.brand.accent.copy(alpha = if (tokens.isDark) 0.06f else 0.09f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp, vertical = 42.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SharePosterTopHeader(
                template = template,
                countryCode = data.countryCode,
                generationNumber = data.generationNumber,
                tokens = tokens
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                when (template) {
                    ShareCardTemplate.TOMBSTONE -> TombstonePosterBody(data = data, tokens = tokens)
                    ShareCardTemplate.LIFE_CURVE -> LifeCurvePosterBody(data = data, tokens = tokens)
                    ShareCardTemplate.HIGHLIGHTS -> HighlightsPosterBody(data = data, tokens = tokens)
                    ShareCardTemplate.DYNASTY_TREE -> DynastyTreePosterBody(data = data, tokens = tokens)
                }
            }

            SharePosterFooter(tokens = tokens)
        }
    }
}

@Composable
private fun SharePosterTopHeader(
    template: ShareCardTemplate,
    countryCode: String,
    generationNumber: Int,
    tokens: MaishaKitTokens
) {
    val templateLabel = when (template) {
        ShareCardTemplate.TOMBSTONE -> stringResource(R.string.share_template_tombstone)
        ShareCardTemplate.LIFE_CURVE -> stringResource(R.string.share_card_headline_curve)
        ShareCardTemplate.HIGHLIGHTS -> stringResource(R.string.share_card_headline_highlights)
        ShareCardTemplate.DYNASTY_TREE -> stringResource(R.string.share_card_headline_dynasty)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MaishaSunriseMark(
                progressProvider = { 1f },
                modifier = Modifier.size(38.dp)
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    color = tokens.warm.accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.4.sp
                )
                Text(
                    text = templateLabel.uppercase(),
                    color = tokens.inkSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CountryFlag(countryCode = countryCode, size = 18.dp)
            CrestGenerationBadge(generationNumber = generationNumber)
        }
    }
}

@Composable
private fun SharePosterFooter(tokens: MaishaKitTokens) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(1.dp)
                .background(tokens.hairline)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.share_card_footer),
            color = tokens.warm.accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.share_card_watermark),
            color = tokens.inkTertiary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TombstonePosterBody(
    data: ShareCardData,
    tokens: MaishaKitTokens
) {
    val ribbonCol1 = Color(data.ribbon.primaryColorHex)
    val ribbonCol2 = Color(data.ribbon.secondaryColorHex)
    val ribbonTitleRes = when (data.ribbon) {
        LifeRibbon.LOADED -> R.string.ribbon_loaded
        LifeRibbon.ACADEMIC -> R.string.ribbon_academic
        LifeRibbon.CUNNING -> R.string.ribbon_cunning
        LifeRibbon.FAMILY_ANCHOR -> R.string.ribbon_family
        LifeRibbon.FAME_ICON -> R.string.ribbon_fame
        LifeRibbon.SAINT -> R.string.ribbon_saint
        LifeRibbon.SCANDALOUS -> R.string.ribbon_scandalous
        LifeRibbon.WORKAHOLIC -> R.string.ribbon_workaholic
        LifeRibbon.MEDIOCRE -> R.string.ribbon_mediocre
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Arched Monument Header + Stone/Dusk/Moss/Cracks/Surrounding Plinth + Silk Ribbon Crest
        TombstoneDuskBackdrop(
            deathCause = data.deathCause,
            ageAtDeath = data.ageAtDeath,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .padding(6.dp)
        ) {
            val stoneShape = RoundedCornerShape(topStart = 56.dp, topEnd = 56.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(stoneShape)
                    .tombstoneStoneDetail(
                        seedKey = "${data.characterName}-${data.birthYear}",
                        yearsSinceDeath = data.yearsSinceDeath,
                        cornerRadiusTop = 56.dp,
                        cornerRadiusBottom = 20.dp
                    )
                    .border(1.5.dp, tokens.warm.border, stoneShape),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(ribbonCol1, ribbonCol2)))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(ribbonTitleRes).uppercase(),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.4.sp
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(126.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceElevated)
                            .border(3.dp, tokens.warm.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarImage(
                            config = data.avatarConfig,
                            size = 118.dp,
                            age = data.ageAtDeath,
                            seed = data.characterName,
                            useCachedBitmap = false,
                            frameId = data.frameId,
                            countryCode = data.countryCode,
                            backgroundPlateId = data.backgroundPlateId ?: data.frameId,
                            outfitStyle = data.outfitStyle,
                            generationNumber = data.generationNumber
                        )
                    }
                    data.crestSpec?.let { crest ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FamilyCrestCanvas(spec = crest, size = 84.dp)
                            Text(
                                text = stringResource(crestTierLabelRes(crest.evolutionTier)),
                                color = tokens.warm.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                EngravedStoneText(
                    text = data.characterName,
                    color = tokens.inkPrimary,
                    style = androidx.compose.material3.MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                Text(
                    text = "${stringResource(R.string.share_card_life_span, data.birthYear, data.deathYear)} · ${stringResource(R.string.format_age, data.ageAtDeath)}",
                    color = tokens.info.accent,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.danger.container)
                        .border(1.dp, tokens.danger.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = data.deathCauseLabel,
                        color = tokens.danger.onContainer,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (data.legacyStamp.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(tokens.warm.container)
                            .border(1.dp, tokens.warm.border, RoundedCornerShape(99.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = data.legacyStamp,
                            color = tokens.warm.onContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                }
                if (data.epitaph.isNotBlank()) {
                    EngravedStoneText(
                        text = "\"${data.epitaph}\"",
                        color = tokens.inkPrimary,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                TombstoneSurroundingsPlinth(
                    deathCause = data.deathCause,
                    ageAtDeath = data.ageAtDeath,
                    yearsSinceDeath = data.yearsSinceDeath
                )
            }
        }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Key Totals & Achievements
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShareStatChip(
                    label = data.topStatLabel,
                    value = "${data.topStatValue}%",
                    accent = tokens.info.accent,
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
                ShareStatChip(
                    label = stringResource(R.string.label_net_worth),
                    value = data.netWorthFormatted,
                    accent = tokens.warm.accent,
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
            }
            ShareHighlightLine(
                illustration = data.careerJobId?.let { IllustrationCatalog.getIllustrationForJob(it) },
                text = data.careerHeadline,
                tokens = tokens
            )
            ShareHighlightLine(
                illustration = null,
                text = data.familySummary,
                tokens = tokens
            )
            if (data.achievementBadges.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    data.achievementBadges.take(2).forEach { badge ->
                        ShareAchievementChip(
                            badge = badge,
                            tokens = tokens,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifeCurvePosterBody(
    data: ShareCardData,
    tokens: MaishaKitTokens
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ShareMiniIdentityBanner(data = data, tokens = tokens)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(tokens.surface)
                .border(1.5.dp, tokens.hairline, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.summary_beat_curve_title),
                    color = tokens.inkPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = data.netWorthFormatted,
                    color = tokens.info.accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShareLegendSwatch(stringResource(R.string.summary_curve_happiness), tokens.warm.accent, tokens)
                ShareLegendSwatch(stringResource(R.string.summary_curve_health), tokens.danger.accent, tokens)
                ShareLegendSwatch(stringResource(R.string.summary_curve_net_worth), tokens.positive.accent, tokens)
            }

            LifeCurveCanvas(
                points = data.curvePoints.ifEmpty {
                    listOf(
                        LifeCurvePoint(0, 80, 80, 0, 70),
                        LifeCurvePoint(data.ageAtDeath.coerceAtLeast(1), 65, 72, 1000, 75)
                    )
                },
                milestonePins = data.milestonePins,
                revealProgressProvider = { 1f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.highlight_age_chip, data.curvePoints.firstOrNull()?.age ?: 0),
                    color = tokens.inkTertiary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.highlight_age_chip, data.ageAtDeath),
                    color = tokens.inkTertiary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Milestone pin legend (up to 4)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (data.milestonePins.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2
                ) {
                    data.milestonePins.take(4).forEach { pin ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.warm.container)
                                .border(1.dp, tokens.warm.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.highlight_age_chip, pin.age),
                                color = tokens.warm.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = LifeSummaryFormatters.milestoneLabel(pin.milestoneId),
                                color = tokens.inkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (data.legacySentence.isNotBlank()) {
                ShareHighlightLine(illustration = null, text = data.legacySentence, tokens = tokens)
            }
        }
    }
}

@Composable
private fun HighlightsPosterBody(
    data: ShareCardData,
    tokens: MaishaKitTokens
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ShareMiniIdentityBanner(data = data, tokens = tokens)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val items = data.highlights.take(5)
            if (items.isEmpty()) {
                ShareHighlightLine(
                    illustration = null,
                    text = data.legacySentence.ifBlank { data.deathCauseLabel },
                    tokens = tokens
                )
            } else {
                items.forEachIndexed { idx, item ->
                    val catTone = LifeSummaryFormatters.categoryTone(item.category)
                    val toneCols = tokens.resolve(catTone)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.surface)
                            .border(1.2.dp, toneCols.border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(toneCols.container),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LifeSummaryFormatters.categoryIcon(item.category),
                                contentDescription = null,
                                tint = toneCols.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${LifeSummaryFormatters.categoryLabel(item.category).uppercase()} · #${idx + 1}",
                                color = toneCols.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = LifeSummaryFormatters.formatHighlightTitle(item, data.countryCode),
                                color = tokens.inkPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(toneCols.container)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.highlight_age_chip, item.age),
                                color = toneCols.onContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShareStatChip(
                label = data.topStatLabel,
                value = "${data.topStatValue}%",
                accent = tokens.info.accent,
                tokens = tokens,
                modifier = Modifier.weight(1f)
            )
            ShareStatChip(
                label = stringResource(R.string.label_net_worth),
                value = data.netWorthFormatted,
                accent = tokens.warm.accent,
                tokens = tokens,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DynastyTreePosterBody(
    data: ShareCardData,
    tokens: MaishaKitTokens
) {
    val lineColor = tokens.warm.accent.copy(alpha = 0.65f)
    val recentAncestors = data.ancestryHistory
        .sortedBy { it.generationNumber }
        .takeLast(3)
    val descendantsOrKin = data.keyFamilyMembers.take(4)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Prior ancestors chain (up to 3 latest predecessors)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.surface)
                .border(1.2.dp, tokens.hairline, RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (recentAncestors.isEmpty()) {
                Text(
                    text = stringResource(R.string.share_card_ancestry_empty),
                    color = tokens.inkSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    recentAncestors.forEach { ancestor ->
                        ShareAncestorNodeCard(
                            entry = ancestor,
                            tokens = tokens,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Tree spine connector drawn with zero DrawScope alloc
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .drawWithCache {
                        val cx = size.width * 0.5f
                        val strokePx = 3.dp.toPx()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        onDrawBehind {
                            drawLine(
                                color = lineColor,
                                start = Offset(cx, 0f),
                                end = Offset(cx, size.height),
                                strokeWidth = strokePx,
                                cap = StrokeCap.Round,
                                pathEffect = dash
                            )
                            drawCircle(color = lineColor, radius = 5.dp.toPx(), center = Offset(cx, size.height * 0.5f))
                        }
                    }
            )

            // Featured Deceased Generation Node
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.warm.container)
                    .border(2.dp, tokens.warm.accent, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AvatarImage(
                    config = data.avatarConfig,
                    size = 76.dp,
                    age = data.ageAtDeath,
                    seed = data.characterName,
                    useCachedBitmap = false
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stringResource(R.string.share_card_gen_badge, data.generationNumber)} · ${stringResource(R.string.share_card_current_chapter)}",
                        color = tokens.warm.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = data.characterName,
                        color = tokens.inkPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stringResource(R.string.share_card_life_span, data.birthYear, data.deathYear)} · ${data.netWorthFormatted}",
                        color = tokens.inkSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                data.crestSpec?.let { crest ->
                    FamilyCrestCanvas(spec = crest, size = 64.dp)
                }
            }

            if (descendantsOrKin.isNotEmpty()) {
                // Branch fan connector
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .drawWithCache {
                            val cx = size.width * 0.5f
                            val strokePx = 2.4.dp.toPx()
                            val leftX = size.width * 0.2f
                            val rightX = size.width * 0.8f
                            onDrawBehind {
                                drawLine(lineColor, Offset(cx, 0f), Offset(cx, size.height * 0.5f), strokePx)
                                drawLine(lineColor, Offset(leftX, size.height * 0.5f), Offset(rightX, size.height * 0.5f), strokePx)
                                drawLine(lineColor, Offset(leftX, size.height * 0.5f), Offset(leftX, size.height), strokePx)
                                drawLine(lineColor, Offset(rightX, size.height * 0.5f), Offset(rightX, size.height), strokePx)
                            }
                        }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    descendantsOrKin.forEach { person ->
                        ShareFamilyTreeLeaf(
                            person = person,
                            tokens = tokens,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShareHighlightLine(illustration = null, text = data.familySummary, tokens = tokens)
            ShareHighlightLine(
                illustration = null,
                text = data.legacySentence.ifBlank { data.careerHeadline },
                tokens = tokens
            )
        }
    }
}

@Composable
private fun ShareAncestorNodeCard(
    entry: AncestryEntry,
    tokens: MaishaKitTokens,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceElevated)
            .border(1.dp, tokens.hairline, RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CrestGenerationBadge(generationNumber = entry.generationNumber)
        CountryFlag(countryCode = entry.countryCode, size = 18.dp)
        Text(
            text = entry.characterName,
            color = tokens.inkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        entry.ageAtDeath?.let { age ->
            Text(
                text = stringResource(R.string.format_age, age),
                color = tokens.inkSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ShareFamilyTreeLeaf(
    person: Person,
    tokens: MaishaKitTokens,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceElevated)
            .border(1.dp, tokens.hairline, RoundedCornerShape(14.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AvatarImage(
            config = person.avatarConfig,
            size = 46.dp,
            age = person.age,
            expression = if (person.alive && person.relationshipLevel >= 65) Expression.HAPPY else Expression.NEUTRAL,
            seed = person.id,
            useCachedBitmap = false
        )
        Text(
            text = person.name.substringBefore(" "),
            color = tokens.inkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = LifeSummaryFormatters.relationLabel(person.relation),
            color = tokens.positive.accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ShareMiniIdentityBanner(
    data: ShareCardData,
    tokens: MaishaKitTokens
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.surface)
            .border(1.dp, tokens.hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .border(2.dp, tokens.warm.accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AvatarImage(
                config = data.avatarConfig,
                size = 66.dp,
                age = data.ageAtDeath,
                seed = data.characterName,
                useCachedBitmap = false
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountryFlag(countryCode = data.countryCode, size = 20.dp)
                Text(
                    text = data.characterName,
                    color = tokens.inkPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${stringResource(R.string.share_card_life_span, data.birthYear, data.deathYear)} · ${stringResource(R.string.format_age, data.ageAtDeath)}",
                color = tokens.inkSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = data.careerHeadline,
                color = tokens.info.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShareLegendSwatch(
    label: String,
    color: Color,
    tokens: MaishaKitTokens
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = tokens.inkSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ShareStatChip(
    label: String,
    value: String,
    accent: Color,
    tokens: MaishaKitTokens,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surface)
            .border(1.dp, tokens.hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = tokens.inkSecondary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = accent,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ShareHighlightLine(
    illustration: com.maisha.game.data.model.IllustrationRef?,
    text: String,
    tokens: MaishaKitTokens
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surface)
            .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (illustration != null) {
            IllustrationImage(ref = illustration, size = 28.dp)
        }
        Text(
            text = text,
            color = tokens.inkPrimary,
            fontSize = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ShareAchievementChip(
    badge: ShareAchievementBadge,
    tokens: MaishaKitTokens,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.warm.container)
            .border(1.dp, tokens.warm.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = AppIcons.forAchievementCategory(badge.category),
            contentDescription = null,
            tint = tokens.warm.accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(badge.titleRes),
            color = tokens.warm.onContainer,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 14.sp
        )
    }
}

fun achievementEmoji(iconName: String): String = ""

@Preview(showBackground = true, widthDp = 270, heightDp = 480)
@Composable
private fun ShareCardPreview() {
    MaishaTheme {
        ShareCardComposable(
            data = ShareCardData(
                characterName = "Maya Chen",
                avatarConfig = AvatarConfig.DEFAULT,
                birthYear = 1965,
                deathYear = 2040,
                ageAtDeath = 75,
                countryCode = "US",
                deathCauseLabel = "Passed away peacefully in old age",
                topStatLabel = "Happiness",
                topStatValue = 88,
                netWorthFormatted = "$ 2.4M",
                careerHeadline = "Teacher · Level 4",
                familySummary = "Married with 2 children",
                legacySentence = "Maya Chen lived 75 years as a Teacher, built $ 2.4M, and raised 2 children.",
                achievementBadges = listOf(
                    ShareAchievementBadge(
                        titleRes = R.string.app_name,
                        emoji = "",
                        category = AchievementCategory.FAMILY
                    )
                ),
                highlights = listOf(
                    LifeHighlight("m1", 27, HighlightCategory.MARRIAGE, 90, "highlight_title_married", detailArg = "Alex")
                ),
                milestonePins = listOf(MilestonePin(18, MilestoneEngine.ID_AGE_18))
            ),
            template = ShareCardTemplate.TOMBSTONE,
            darkTheme = false,
            modifier = Modifier.fillMaxSize()
        )
    }
}
