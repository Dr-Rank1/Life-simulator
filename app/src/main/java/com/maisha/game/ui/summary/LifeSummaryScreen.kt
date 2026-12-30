// app/src/main/java/com/maisha/game/ui/summary/LifeSummaryScreen.kt
package com.maisha.game.ui.summary

import android.content.Intent
import com.maisha.game.domain.DailyLifeScoreResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.ads.AdUnitConfig
import com.maisha.game.ui.components.CareerTimelineSection
import com.maisha.game.data.IllustrationCatalog
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.IllustrationRef
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.ageStageFor
import com.maisha.game.domain.HighlightCategory
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.DeathCause
import com.maisha.game.ui.avatar.resolveCharacterOutfitStyle
import com.maisha.game.domain.LifeCurvePoint
import com.maisha.game.domain.FamilyCrestResolver
import com.maisha.game.domain.LifeHighlight
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.MilestoneEngine
import com.maisha.game.domain.MilestonePin
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.avatar.ProceduralAvatarPortrait
import com.maisha.game.ui.components.AdaptiveBannerAd
import com.maisha.game.ui.components.AppLoadingIndicator
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.DismissibleTipCard
import com.maisha.game.ui.components.EngravedStoneText
import com.maisha.game.ui.components.FamilyCrestCanvas
import com.maisha.game.ui.components.FamilyPerksSheet
import com.maisha.game.ui.components.crestTierLabelRes
import com.maisha.game.ui.components.IllustrationImage
import com.maisha.game.ui.components.StatBar
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.TombstoneDuskBackdrop
import com.maisha.game.ui.components.TombstoneSurroundingsPlinth
import com.maisha.game.ui.components.tombstoneStoneDetail
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.legacy.AncestryTimelinePreview
import com.maisha.game.ui.share.ShareAchievementBadge
import com.maisha.game.ui.share.ShareCardComposable
import com.maisha.game.ui.share.ShareCardData
import com.maisha.game.ui.share.ShareCardDimensions
import com.maisha.game.ui.share.ShareCardTemplate
import com.maisha.game.ui.splash.MaishaSunriseMark
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalIsDarkTheme
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.util.ComposableToImage
import com.maisha.game.util.ShareIntentHelper
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.icons.rounded.WbSunny
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BEAT_FADE_MS = 280

/**
 * Seven-beat animated post-mortem life documentary with a 4-template `1080x1920` story share suite.
 *
 * Ad placement strictly honors policy: never overlaid over documentary beats, Second Wind is
 * offered on the Tombstone beat (Beat 1) only, and the banner ad sits exclusively beneath the
 * docked navigation chrome.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeSummaryScreen(
    uiState: LifeSummaryUiState,
    isAdsInitialized: Boolean = true,
    onStartNewLife: () -> Unit,
    onContinueLegacy: () -> Unit,
    onHeirSelected: (com.maisha.game.data.model.Person) -> Unit,
    onConfirmLegacyContinuation: () -> Unit,
    onDismissHeirSelection: () -> Unit,
    onDismissLegacyConfirmation: () -> Unit,
    onWatchSecondWind: () -> Unit,
    onDismissAchievementsTip: () -> Unit,
    onShareMyLife: () -> Unit,
    onDismissSharePreview: () -> Unit,
    onShareCapturingStarted: () -> Unit,
    onShareCompleted: () -> Unit,
    onShareFailed: (String) -> Unit,
    onDismissShareError: () -> Unit,
    onSelectShareTemplate: (ShareCardTemplate) -> Unit = {},
    onToggleShareDarkTheme: (Boolean) -> Unit = {},
    onUnlockFamilyPerk: (String) -> Unit = {},
    onToggleFamilyPerk: (String) -> Unit = {},
    onWatchDoubleDailyReward: () -> Unit = {},
    initialBeat: Int = 0,
    initialShowAllChapters: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current

    if (uiState.isLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.canvas),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLoadingIndicator()
        }
        return
    }

    val character = uiState.character ?: return
    val context = LocalContext.current
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val shareCardData = uiState.shareCardData
    val isAppDark = LocalIsDarkTheme.current
    var showFamilyPerksSheet by remember { mutableStateOf(false) }

    var currentBeat by remember(character.name, character.age) {
        mutableIntStateOf(initialBeat.coerceIn(0, DOCUMENTARY_BEAT_COUNT - 1))
    }
    var showAllChapters by remember(character.name, character.age) {
        mutableStateOf(initialShowAllChapters)
    }
    var tombstoneEntered by remember(character.name, character.age, reducedMotion) {
        mutableStateOf(reducedMotion || initialBeat > 0 || initialShowAllChapters)
    }

    LaunchedEffect(character.name, character.age, reducedMotion) {
        if (!reducedMotion && !tombstoneEntered) {
            delay(40)
            tombstoneEntered = true
        } else {
            tombstoneEntered = true
        }
    }

    LaunchedEffect(currentBeat, showAllChapters) {
        scrollState.scrollTo(0)
    }

    if (uiState.showSharePreview && shareCardData != null) {
        var localTemplate by remember(uiState.selectedShareTemplate) {
            mutableStateOf(uiState.selectedShareTemplate)
        }
        var localDark by remember(uiState.shareDarkTheme, isAppDark) {
            mutableStateOf(uiState.shareDarkTheme)
        }
        SharePreviewDialog(
            cardData = shareCardData,
            selectedTemplate = localTemplate,
            darkTheme = localDark,
            isCapturing = uiState.isShareCapturing,
            onSelectTemplate = { template ->
                localTemplate = template
                onSelectShareTemplate(template)
            },
            onToggleDarkTheme = { dark ->
                localDark = dark
                onToggleShareDarkTheme(dark)
            },
            onDismiss = onDismissSharePreview,
            onShare = {
                onShareCapturingStarted()
                scope.launch {
                    try {
                        val bitmap = withContext(Dispatchers.Main) {
                            ComposableToImage.captureComposableAsBitmap(
                                context = context,
                                widthPx = ShareCardDimensions.WIDTH_PX,
                                heightPx = ShareCardDimensions.HEIGHT_PX
                            ) {
                                MaishaTheme(darkTheme = localDark, reducedMotion = true) {
                                    ShareCardComposable(
                                        data = shareCardData,
                                        template = localTemplate,
                                        darkTheme = localDark,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        val uri = ComposableToImage.saveBitmapToCache(context, bitmap)
                        ShareIntentHelper.shareImage(
                            context = context,
                            imageUri = uri,
                            caption = context.getString(R.string.share_default_caption)
                        )
                        onShareCompleted()
                    } catch (_: Exception) {
                        onShareFailed(context.getString(R.string.share_error))
                    }
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // -- Persistent Top Documentary Progress & Skip All Header ------
            DocumentaryControlHeader(
                currentBeat = currentBeat,
                showAllChapters = showAllChapters,
                onSelectBeat = { beat ->
                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                    showAllChapters = false
                    currentBeat = beat.coerceIn(0, DOCUMENTARY_BEAT_COUNT - 1)
                },
                onSkipAll = {
                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                    showAllChapters = true
                    currentBeat = DOCUMENTARY_BEAT_COUNT - 1
                }
            )

            // -- Main Scrollable Beat Content Area ---------------------------
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!showAllChapters) {
                    AnimatedContent(
                        targetState = currentBeat,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(BEAT_FADE_MS)) togetherWith fadeOut(tween(180))
                            }
                        },
                        label = "documentaryBeat"
                    ) { beat ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (beat) {
                                // Beat 1: Fade to tombstone, cause of death & Second Wind (Tombstone ONLY)
                                0 -> {
                                    AnimatedVisibility(
                                        visible = tombstoneEntered,
                                        enter = if (reducedMotion) {
                                            fadeIn(tween(0))
                                        } else {
                                            fadeIn(tween(380))
                                        }
                                    ) {
                                        MemorialHeader(
                                            character = character,
                                            deathCauseLabel = uiState.deathCauseLabel,
                                            deathFlavorText = uiState.deathFlavorText,
                                            lifeArchetypeLabel = uiState.lifeArchetypeLabel,
                                            ribbon = uiState.ribbon,
                                            legacyStamp = uiState.legacyStamp,
                                            epitaph = uiState.epitaphText,
                                            netWorth = uiState.netWorth,
                                            careerRecap = uiState.careerRecap,
                                            childrenCount = uiState.childrenCount,
                                            equippedFrameId = uiState.equippedFrameId,
                                            deathCause = uiState.deathCause,
                                            yearsSinceDeath = uiState.yearsSinceDeath
                                        )
                                    }

                                    if (uiState.showAchievementsCarryOverTip) {
                                        DismissibleTipCard(
                                            text = stringResource(R.string.tip_first_death_achievements),
                                            onDismiss = onDismissAchievementsTip
                                        )
                                    }

                                    // Policy rule: Second Wind offered ONLY on the tombstone beat
                                    if (uiState.showSecondWindButton) {
                                        LedgeButton(
                                            text = stringResource(R.string.btn_watch_second_wind),
                                            onClick = onWatchSecondWind,
                                            variant = LedgeButtonVariant.SECONDARY,
                                            size = LedgeButtonSize.MEDIUM,
                                            tone = Tone.POSITIVE,
                                            leadingIcon = AppIcons.Sunrise,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("second_wind_tombstone_btn")
                                        )
                                    }

                                    uiState.secondWindMessage?.let { message ->
                                        Text(
                                            text = message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.brand.accent,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    if (uiState.isDailyLife && uiState.dailyScoreResult != null) {
                                        DailyLifeSummaryCard(
                                            uiState = uiState,
                                            onWatchDoubleDailyReward = onWatchDoubleDailyReward
                                        )
                                    }
                                }

                                // Beat 2: Your life in numbers with count-ups + final dossier
                                1 -> {
                                    YourLifeInNumbersBeat(
                                        character = character,
                                        numbers = uiState.summaryNumbers
                                    )
                                    SummarySectionCard(title = stringResource(R.string.section_wealth_career)) {
                                        WealthCareerSection(
                                            educationRecap = uiState.educationRecap,
                                            careerRecap = uiState.careerRecap,
                                            careerIllustration = shareCardData?.careerJobId?.let {
                                                IllustrationCatalog.getIllustrationForJob(it)
                                            },
                                            spouseRecap = uiState.spouseRecap,
                                            closestBondRecap = uiState.closestBondRecap,
                                            childrenCount = uiState.childrenCount,
                                            netWorth = uiState.netWorth,
                                            money = character.stats.money,
                                            countryCode = character.countryCode
                                        )
                                    }
                                    if (character.career.cvTimeline.isNotEmpty() || character.career.jobHistory.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        CareerTimelineSection(character = character)
                                    }
                                }

                                // Beat 3: Life Curve Canvas + MilestoneEngine pins
                                2 -> {
                                    val points = uiState.lifeCurve.ifEmpty {
                                        LifeArchetypeEngine.buildLifeCurve(character, uiState.netWorth)
                                    }
                                    val pins = if (uiState.milestonePins.isNotEmpty() || character.unlockedMilestoneIds.isEmpty()) {
                                        uiState.milestonePins
                                    } else {
                                        LifeArchetypeEngine.extractMilestonePins(character)
                                    }
                                    LifeCurveBeat(
                                        curvePoints = points,
                                        milestonePins = pins,
                                        countryCode = character.countryCode,
                                        hasRecordedSnapshots = character.yearSnapshots.isNotEmpty()
                                    )
                                }

                                // Beat 4: Five heaviest highlights carousel
                                3 -> {
                                    val highlights = uiState.highlights.ifEmpty {
                                        LifeArchetypeEngine.scoreLifeHighlights(character, uiState.netWorth)
                                    }
                                    HeaviestMomentsBeat(
                                        highlights = highlights,
                                        countryCode = character.countryCode
                                    )
                                }

                                // Beat 5: Family portrait montage
                                4 -> {
                                    val montageMembers = shareCardData?.keyFamilyMembers
                                        ?.takeIf { it.isNotEmpty() }
                                        ?: character.family.take(8)
                                    FamilyPortraitMontageBeat(members = montageMembers)
                                }

                                // Beat 6: Legacy ribbon, epitaph, achievements, ancestry, Share
                                5 -> {
                                    LegacyRibbonAndEpitaphBeat(
                                        character = character,
                                        ribbon = uiState.ribbon,
                                        lifeArchetypeLabel = uiState.lifeArchetypeLabel,
                                        legacyStamp = uiState.legacyStamp,
                                        epitaphText = uiState.epitaphText,
                                        badges = shareCardData?.achievementBadges.orEmpty(),
                                        legacyPointsEarned = uiState.legacyPointsEarned,
                                        showShareButton = shareCardData != null,
                                        isShareCapturing = uiState.isShareCapturing,
                                        onShareMyLife = onShareMyLife,
                                        onOpenFamilyPerks = { showFamilyPerksSheet = true }
                                    )
                                }

                                // Beat 7: Inline Heir Selection (standard lives) or Daily Life Final Score
                                else -> {
                                    if (uiState.isDailyLife && uiState.dailyScoreResult != null) {
                                        DailyLifeSummaryCard(
                                            uiState = uiState,
                                            onWatchDoubleDailyReward = onWatchDoubleDailyReward
                                        )
                                    } else {
                                        HeirSelectionBeat(
                                            heirPreviews = uiState.heirPreviews,
                                            countryCode = character.countryCode,
                                            onHeirSelected = onHeirSelected,
                                            onStartNewLife = onStartNewLife
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Skip-all Complete Dossier view (no Second Wind ad outside tombstone beat)
                    MemorialHeader(
                        character = character,
                        deathCauseLabel = uiState.deathCauseLabel,
                        deathFlavorText = uiState.deathFlavorText,
                        lifeArchetypeLabel = uiState.lifeArchetypeLabel,
                        ribbon = uiState.ribbon,
                        legacyStamp = uiState.legacyStamp,
                        epitaph = uiState.epitaphText,
                        netWorth = uiState.netWorth,
                        careerRecap = uiState.careerRecap,
                        childrenCount = uiState.childrenCount,
                        equippedFrameId = uiState.equippedFrameId,
                        compactMode = false,
                        deathCause = uiState.deathCause,
                        yearsSinceDeath = uiState.yearsSinceDeath
                    )

                    if (uiState.isDailyLife && uiState.dailyScoreResult != null) {
                        DailyLifeSummaryCard(
                            uiState = uiState,
                            onWatchDoubleDailyReward = onWatchDoubleDailyReward
                        )
                    }

                    if (!uiState.isDailyLife) {
                        HeirSelectionBeat(
                            heirPreviews = uiState.heirPreviews,
                            countryCode = character.countryCode,
                            onHeirSelected = onHeirSelected,
                            onStartNewLife = onStartNewLife
                        )
                    }

                    YourLifeInNumbersBeat(
                        character = character,
                        numbers = uiState.summaryNumbers
                    )

                    val points = uiState.lifeCurve.ifEmpty {
                        LifeArchetypeEngine.buildLifeCurve(character, uiState.netWorth)
                    }
                    val pins = if (uiState.milestonePins.isNotEmpty() || character.unlockedMilestoneIds.isEmpty()) {
                        uiState.milestonePins
                    } else {
                        LifeArchetypeEngine.extractMilestonePins(character)
                    }
                    LifeCurveBeat(
                        curvePoints = points,
                        milestonePins = pins,
                        countryCode = character.countryCode,
                        hasRecordedSnapshots = character.yearSnapshots.isNotEmpty()
                    )

                    val scoredHighlights = uiState.highlights.ifEmpty {
                        LifeArchetypeEngine.scoreLifeHighlights(character, uiState.netWorth)
                    }
                    HeaviestMomentsBeat(
                        highlights = scoredHighlights,
                        countryCode = character.countryCode
                    )

                    val montageMembers = shareCardData?.keyFamilyMembers
                        ?.takeIf { it.isNotEmpty() }
                        ?: character.family.take(8)
                    FamilyPortraitMontageBeat(members = montageMembers)

                    LegacyRibbonAndEpitaphBeat(
                        character = character,
                        ribbon = uiState.ribbon,
                        lifeArchetypeLabel = uiState.lifeArchetypeLabel,
                        legacyStamp = uiState.legacyStamp,
                        epitaphText = uiState.epitaphText,
                        badges = shareCardData?.achievementBadges.orEmpty(),
                        legacyPointsEarned = uiState.legacyPointsEarned,
                        showShareButton = false,
                        isShareCapturing = uiState.isShareCapturing,
                        onShareMyLife = onShareMyLife,
                        onOpenFamilyPerks = { showFamilyPerksSheet = true }
                    )

                    SummarySectionCard(title = stringResource(R.string.section_wealth_career)) {
                        WealthCareerSection(
                            educationRecap = uiState.educationRecap,
                            careerRecap = uiState.careerRecap,
                            careerIllustration = shareCardData?.careerJobId?.let {
                                IllustrationCatalog.getIllustrationForJob(it)
                            },
                            spouseRecap = uiState.spouseRecap,
                            closestBondRecap = uiState.closestBondRecap,
                            childrenCount = uiState.childrenCount,
                            netWorth = uiState.netWorth,
                            money = character.stats.money,
                            countryCode = character.countryCode
                        )
                    }
                    if (character.career.cvTimeline.isNotEmpty() || character.career.jobHistory.isNotEmpty()) {
                        CareerTimelineSection(character = character)
                    }

                    if (uiState.eventHighlights.isNotEmpty()) {
                        SummarySectionCard(title = stringResource(R.string.section_life_highlights)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.eventHighlights.forEachIndexed { index, entry ->
                                    SummaryEventLogCard(
                                        entry = entry,
                                        ageTag = (character.age - index).coerceAtLeast(0)
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.shareErrorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.danger.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = onDismissShareError,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.btn_cancel), color = tokens.inkSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // -- Docked Documentary Step Controls + Persistent CTAs ---------
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.hairline),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!showAllChapters) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentBeat > 0) {
                                LedgeButton(
                                    text = stringResource(R.string.summary_doc_prev),
                                    onClick = {
                                        currentBeat = (currentBeat - 1).coerceAtLeast(0)
                                    },
                                    variant = LedgeButtonVariant.SECONDARY,
                                    size = LedgeButtonSize.SMALL,
                                    tone = Tone.NEUTRAL,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("doc_prev_button")
                                )
                            }
                            val isLastBeat = currentBeat >= DOCUMENTARY_BEAT_COUNT - 1
                            LedgeButton(
                                text = if (isLastBeat) {
                                    stringResource(R.string.summary_doc_finish)
                                } else {
                                    stringResource(R.string.summary_doc_next)
                                },
                                onClick = {
                                    if (isLastBeat) {
                                        showAllChapters = true
                                    } else {
                                        currentBeat = (currentBeat + 1).coerceAtMost(DOCUMENTARY_BEAT_COUNT - 1)
                                    }
                                },
                                variant = LedgeButtonVariant.PRIMARY,
                                size = LedgeButtonSize.SMALL,
                                tone = Tone.BRAND,
                                leadingIcon = Icons.Rounded.ChevronRight,
                                modifier = Modifier
                                    .weight(if (currentBeat > 0) 1.3f else 1f)
                                    .testTag("doc_next_button")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (shareCardData != null) {
                            LedgeButton(
                                text = stringResource(R.string.btn_share_my_life),
                                onClick = onShareMyLife,
                                enabled = !uiState.isShareCapturing,
                                loading = uiState.isShareCapturing,
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.SMALL,
                                tone = Tone.INFO,
                                leadingIcon = AppIcons.Share,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("doc_share_button")
                            )
                        }
                        if (uiState.eligibleHeirs.isNotEmpty() && showAllChapters) {
                            LedgeButton(
                                text = stringResource(R.string.btn_continue_as_heir_banner),
                                onClick = onContinueLegacy,
                                variant = LedgeButtonVariant.PRIMARY,
                                size = LedgeButtonSize.SMALL,
                                tone = Tone.WARM,
                                leadingIcon = AppIcons.HeirCrown,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            LedgeButton(
                                text = stringResource(R.string.btn_new_life),
                                onClick = onStartNewLife,
                                variant = LedgeButtonVariant.PRIMARY,
                                size = LedgeButtonSize.SMALL,
                                tone = Tone.POSITIVE,
                                leadingIcon = Icons.Rounded.Person,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // -- Sponsored Banner Ad Strictly Outside & Below Documentary ----
            if (!uiState.isAdFree && !uiState.adsGraceActive && AdUnitConfig.isBannerEnabled) {
                Text(
                    text = stringResource(R.string.label_sponsored),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.surface)
                        .padding(bottom = 2.dp),
                    textAlign = TextAlign.Center
                )
                AdaptiveBannerAd(
                    adUnitId = AdUnitConfig.BANNER,
                    isSdkInitialized = isAdsInitialized,
                    modifier = Modifier
                        .background(tokens.surface)
                        .padding(bottom = 4.dp)
                )
            }
        }
    }

    // -- Heir Selection Confirmation Dialog Flow ----------------------------
    if (uiState.showHeirSelection && uiState.eligibleHeirs.isNotEmpty()) {
        HeirSelectionDialog(
            heirs = uiState.eligibleHeirs,
            slotNumber = uiState.slotId + 1,
            selectedHeir = uiState.selectedHeir,
            showConfirmation = uiState.showLegacyConfirmation,
            heirPreviews = uiState.heirPreviews,
            onHeirSelected = onHeirSelected,
            onConfirmContinue = onConfirmLegacyContinuation,
            onDismissConfirmation = onDismissLegacyConfirmation,
            onDismiss = onDismissHeirSelection,
            deceasedName = character.name,
            legacyStamp = uiState.legacyStamp,
            epitaphText = uiState.epitaphText
        )
    }

    if (showFamilyPerksSheet) {
        FamilyPerksSheet(
            snapshot = uiState.legacyPerksSnapshot,
            onUnlockPerk = onUnlockFamilyPerk,
            onToggleActivePerk = onToggleFamilyPerk,
            onDismiss = { showFamilyPerksSheet = false }
        )
    }
}

@Composable
private fun LegacyRibbonAndEpitaphBeat(
    character: Character,
    ribbon: LifeRibbon,
    lifeArchetypeLabel: String,
    legacyStamp: String,
    epitaphText: String,
    badges: List<ShareAchievementBadge>,
    legacyPointsEarned: Int = 0,
    showShareButton: Boolean,
    isShareCapturing: Boolean,
    onShareMyLife: () -> Unit,
    onOpenFamilyPerks: () -> Unit = {}
) {
    val tokens = MaishaKitTheme.tokens
    val col1 = Color(ribbon.primaryColorHex)
    val col2 = Color(ribbon.secondaryColorHex)
    val ribbonTitleRes = when (ribbon) {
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
    val ribbonDescRes = when (ribbon) {
        LifeRibbon.LOADED -> R.string.ribbon_loaded_desc
        LifeRibbon.ACADEMIC -> R.string.ribbon_academic_desc
        LifeRibbon.CUNNING -> R.string.ribbon_cunning_desc
        LifeRibbon.FAMILY_ANCHOR -> R.string.ribbon_family_desc
        LifeRibbon.FAME_ICON -> R.string.ribbon_fame_desc
        LifeRibbon.SAINT -> R.string.ribbon_saint_desc
        LifeRibbon.SCANDALOUS -> R.string.ribbon_scandalous_desc
        LifeRibbon.WORKAHOLIC -> R.string.ribbon_workaholic_desc
        LifeRibbon.MEDIOCRE -> R.string.ribbon_mediocre_desc
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DocumentaryBeatHeaderCard(
            title = stringResource(R.string.summary_beat_legacy_title),
            subtitle = stringResource(R.string.summary_beat_legacy_subtitle),
            icon = AppIcons.Tombstone,
            tone = Tone.WARM
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = tokens.surface),
            border = BorderStroke(1.5.dp, tokens.warm.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(col1, col2)))
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(ribbonTitleRes).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(ribbonDescRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary,
                    textAlign = TextAlign.Center
                )
                if (lifeArchetypeLabel.isNotBlank()) {
                    StatusPill(label = lifeArchetypeLabel, tone = Tone.BRAND)
                }
                if (legacyStamp.isNotBlank()) {
                    StatusPill(label = legacyStamp, tone = Tone.WARM)
                }
                if (epitaphText.isNotBlank()) {
                    Text(
                        text = "\"$epitaphText\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = tokens.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        if (badges.isNotEmpty()) {
            SummarySectionCard(title = stringResource(R.string.section_achievements_unlocked)) {
                AchievementsShowcase(badges = badges)
            }
        }

        if (character.ancestryHistory.isNotEmpty() || character.generationNumber > 1) {
            AncestryTimelinePreview(character = character)
        }

        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.WARM,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (legacyPointsEarned > 0) {
                        Text(
                            text = stringResource(R.string.family_perks_lp_earned_fmt, legacyPointsEarned),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.warm.accent
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.family_perks_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.family_perks_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                LedgeButton(
                    text = stringResource(R.string.family_perks_open_btn),
                    onClick = onOpenFamilyPerks,
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL,
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.HeirCrown
                )
            }
        }

        if (showShareButton) {
            LedgeButton(
                text = stringResource(R.string.btn_share_my_life),
                onClick = onShareMyLife,
                enabled = !isShareCapturing,
                loading = isShareCapturing,
                variant = LedgeButtonVariant.PRIMARY,
                size = LedgeButtonSize.MEDIUM,
                tone = Tone.INFO,
                leadingIcon = AppIcons.Share,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharePreviewDialog(
    cardData: ShareCardData,
    selectedTemplate: ShareCardTemplate,
    darkTheme: Boolean,
    isCapturing: Boolean,
    onSelectTemplate: (ShareCardTemplate) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    Dialog(
        onDismissRequest = { if (!isCapturing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalContext provides context,
            LocalConfiguration provides configuration,
            LocalDensity provides density,
            LocalLayoutDirection provides layoutDirection
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.scrim)
                .padding(14.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = tokens.surface),
                border = BorderStroke(1.dp, tokens.hairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.share_preview_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.warm.accent
                    )
                    Text(
                        text = stringResource(R.string.share_preview_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )

                    // 4-Template Picker Row
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShareCardTemplate.entries.forEach { template ->
                            val label = when (template) {
                                ShareCardTemplate.TOMBSTONE -> stringResource(R.string.share_template_tombstone)
                                ShareCardTemplate.LIFE_CURVE -> stringResource(R.string.share_template_life_curve)
                                ShareCardTemplate.HIGHLIGHTS -> stringResource(R.string.share_template_highlights)
                                ShareCardTemplate.DYNASTY_TREE -> stringResource(R.string.share_template_dynasty_tree)
                            }
                            TagChip(
                                label = label,
                                tone = Tone.BRAND,
                                selected = template == selectedTemplate,
                                enabled = !isCapturing,
                                onClick = { onSelectTemplate(template) }
                            )
                        }
                    }

                    // Light / Dark Poster Theme Selector
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagChip(
                            label = stringResource(R.string.share_theme_light),
                            tone = Tone.WARM,
                            selected = !darkTheme,
                            enabled = !isCapturing,
                            onClick = { onToggleDarkTheme(false) }
                        )
                        TagChip(
                            label = stringResource(R.string.share_theme_dark),
                            tone = Tone.INFO,
                            selected = darkTheme,
                            enabled = !isCapturing,
                            onClick = { onToggleDarkTheme(true) }
                        )
                    }

                    ShareCardComposable(
                        data = cardData,
                        template = selectedTemplate,
                        darkTheme = darkTheme,
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .aspectRatio(9f / 16f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.btn_cancel),
                            onClick = onDismiss,
                            enabled = !isCapturing,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            tone = Tone.NEUTRAL,
                            modifier = Modifier.weight(1f)
                        )
                        LedgeButton(
                            text = stringResource(R.string.btn_share),
                            onClick = onShare,
                            enabled = !isCapturing,
                            loading = isCapturing,
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL,
                            tone = Tone.BRAND,
                            leadingIcon = AppIcons.Share,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * Arched commemorative monument preserving the signature ribbon sash crest,
 * sunrise medallion backdrop, cause-of-death plaque, legacy stamp, epitaph,
 * and 4 key life metrics.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemorialHeader(
    character: Character,
    deathCauseLabel: String,
    deathFlavorText: String,
    lifeArchetypeLabel: String = "",
    ribbon: LifeRibbon = LifeRibbon.MEDIOCRE,
    legacyStamp: String = "",
    epitaph: String = "",
    netWorth: Int = 0,
    careerRecap: String = "",
    childrenCount: Int = 0,
    equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    compactMode: Boolean = true,
    deathCause: DeathCause = DeathCause.OLD_AGE,
    yearsSinceDeath: Int = 0
) {
    val tokens = MaishaKitTheme.tokens
    val deathYear = character.birthYear + character.age
    val stage = ageStageFor(character.age)
    val ribbonTitleRes = when (ribbon) {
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
    val ribbonDescRes = when (ribbon) {
        LifeRibbon.LOADED -> R.string.ribbon_loaded_desc
        LifeRibbon.ACADEMIC -> R.string.ribbon_academic_desc
        LifeRibbon.CUNNING -> R.string.ribbon_cunning_desc
        LifeRibbon.FAMILY_ANCHOR -> R.string.ribbon_family_desc
        LifeRibbon.FAME_ICON -> R.string.ribbon_fame_desc
        LifeRibbon.SAINT -> R.string.ribbon_saint_desc
        LifeRibbon.SCANDALOUS -> R.string.ribbon_scandalous_desc
        LifeRibbon.WORKAHOLIC -> R.string.ribbon_workaholic_desc
        LifeRibbon.MEDIOCRE -> R.string.ribbon_mediocre_desc
    }
    val col1 = Color(ribbon.primaryColorHex)
    val col2 = Color(ribbon.secondaryColorHex)

    TombstoneDuskBackdrop(
        deathCause = deathCause,
        ageAtDeath = character.age,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 4.dp)
    ) {
        val stoneShape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stoneShape)
                .tombstoneStoneDetail(
                    seedKey = "${character.name}-${character.birthYear}",
                    yearsSinceDeath = yearsSinceDeath
                ),
            shape = stoneShape,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.5.dp, tokens.warm.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(col1, col2)))
                .padding(vertical = 9.dp, horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Tombstone,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(ribbonTitleRes).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sunrise horizon motif framing the portrait medallion & evolving Family Crest
            val crestSpec = remember(character.name, character.traits, character.generationNumber, character.ancestryHistory) {
                FamilyCrestResolver.resolveForCharacter(character)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaishaSunriseMark(
                        progressProvider = { 1f },
                        modifier = Modifier.size(width = 112.dp, height = 70.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceElevated)
                            .border(2.5.dp, tokens.warm.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        ProceduralAvatarPortrait(
                            config = character.avatarConfig,
                            age = character.age,
                            expression = Expression.NEUTRAL,
                            frameId = equippedFrameId,
                            outfitStyle = resolveCharacterOutfitStyle(character),
                            countryCode = character.countryCode,
                            backgroundPlateId = character.avatarConfig.backgroundPlateId ?: equippedFrameId,
                            generationNumber = character.generationNumber,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FamilyCrestCanvas(spec = crestSpec, size = 56.dp)
                    Text(
                        text = stringResource(crestTierLabelRes(crestSpec.evolutionTier)),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.warm.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(ribbonDescRes),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.brand.accent,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.monument_in_loving_memory).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.warm.accent,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountryFlag(countryCode = character.countryCode, size = 20.dp)
                EngravedStoneText(
                    text = character.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            Text(
                text = "${character.birthYear} – $deathYear · ${stringResource(R.string.format_age, character.age)} · ${stage.name.lowercase().replaceFirstChar { it.titlecase() }}",
                style = TabularFigures.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.inkSecondary
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = tokens.danger.container),
                border = BorderStroke(1.dp, tokens.danger.border)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.monument_cause_of_death_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.danger.accent,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = deathCauseLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (deathFlavorText.isNotBlank()) {
                        Text(
                            text = deathFlavorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (legacyStamp.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tokens.warm.container,
                            border = BorderStroke(1.dp, tokens.warm.border),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Text(
                                text = legacyStamp,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.warm.onContainer,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (epitaph.isNotBlank()) {
                        EngravedStoneText(
                            text = "\"$epitaph\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            color = tokens.inkPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            modifier = Modifier.padding(top = 5.dp, start = 6.dp, end = 6.dp)
                        )
                    }
                }
            }

            if (!compactMode) {
                val monumentHighlights = remember(character, netWorth) {
                    LifeArchetypeEngine.resolveMonumentHighlights(character, netWorth)
                }
                if (monumentHighlights.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.monument_life_highlights_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.warm.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            monumentHighlights.take(4).forEach { key ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.surfaceElevated,
                                    border = BorderStroke(1.dp, tokens.warm.border),
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = resolveMonumentHighlightIcon(key),
                                            contentDescription = null,
                                            tint = tokens.warm.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(resolveMonumentHighlightRes(key)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.inkPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MonumentMetricChip(
                    icon = AppIcons.Money,
                    label = stringResource(R.string.label_net_worth),
                    value = formatCompactMoney(netWorth, character.countryCode),
                    valueColor = tokens.positive.accent,
                    modifier = Modifier.weight(1f)
                )
                MonumentMetricChip(
                    icon = AppIcons.Career,
                    label = stringResource(R.string.label_career),
                    value = careerRecap.split("·").firstOrNull()?.trim() ?: "Independent",
                    valueColor = tokens.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                MonumentMetricChip(
                    icon = AppIcons.Family,
                    label = stringResource(R.string.label_family),
                    value = pluralStringResource(R.plurals.child_count, childrenCount, childrenCount),
                    valueColor = tokens.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                MonumentMetricChip(
                    icon = AppIcons.Tombstone,
                    label = stringResource(R.string.label_legacy),
                    value = stringResource(ribbonTitleRes),
                    valueColor = tokens.warm.accent,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TombstoneSurroundingsPlinth(
                deathCause = deathCause,
                ageAtDeath = character.age,
                yearsSinceDeath = yearsSinceDeath
            )
        }
    }
    }
}

private fun resolveMonumentHighlightRes(key: String): Int = when (key) {
    "monument_highlight_wealth_millionaire" -> R.string.monument_highlight_wealth_millionaire
    "monument_highlight_wealth_prosperous" -> R.string.monument_highlight_wealth_prosperous
    "monument_highlight_graduated" -> R.string.monument_highlight_graduated
    "monument_highlight_career_pinnacle" -> R.string.monument_highlight_career_pinnacle
    "monument_highlight_career_promotions" -> R.string.monument_highlight_career_promotions
    "monument_highlight_family_large" -> R.string.monument_highlight_family_large
    "monument_highlight_family_parent" -> R.string.monument_highlight_family_parent
    "monument_highlight_public_servant" -> R.string.monument_highlight_public_servant
    "monument_highlight_virtuous" -> R.string.monument_highlight_virtuous
    else -> R.string.monument_highlight_virtuous
}

private fun resolveMonumentHighlightIcon(key: String): ImageVector = when (key) {
    "monument_highlight_wealth_millionaire", "monument_highlight_wealth_prosperous" -> AppIcons.Money
    "monument_highlight_graduated" -> AppIcons.Exam
    "monument_highlight_career_pinnacle", "monument_highlight_career_promotions" -> AppIcons.Career
    "monument_highlight_family_large", "monument_highlight_family_parent" -> AppIcons.Family
    "monument_highlight_public_servant" -> AppIcons.VoteBallot
    else -> AppIcons.Achievements
}

@Composable
private fun MonumentMetricChip(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = tokens.surfaceElevated,
        border = BorderStroke(1.dp, tokens.hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = valueColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = value,
                style = TabularFigures.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SummarySectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.brand.accent,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun WealthCareerSection(
    educationRecap: String,
    careerRecap: String,
    careerIllustration: IllustrationRef?,
    spouseRecap: String,
    closestBondRecap: String,
    childrenCount: Int,
    netWorth: Int,
    money: Int,
    countryCode: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RecapRow(label = stringResource(R.string.label_education), value = educationRecap)
        RecapRow(
            label = stringResource(R.string.label_career),
            value = careerRecap,
            illustration = careerIllustration
        )
        RecapRow(label = stringResource(R.string.label_family), value = spouseRecap)
        RecapRow(label = stringResource(R.string.label_closest_bond), value = closestBondRecap)
        RecapRow(
            label = stringResource(R.string.label_children),
            value = pluralStringResource(R.plurals.child_count, childrenCount, childrenCount)
        )
        RecapRow(
            label = stringResource(R.string.stat_money),
            value = formatMoney(money, countryCode)
        )
        RecapRow(
            label = stringResource(R.string.label_net_worth),
            value = formatMoney(netWorth, countryCode)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AchievementsShowcase(badges: List<ShareAchievementBadge>) {
    val tokens = MaishaKitTheme.tokens
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        badges.forEach { badge ->
            Row(
                modifier = Modifier
                    .background(tokens.warm.container, RoundedCornerShape(10.dp))
                    .border(1.dp, tokens.warm.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = AppIcons.forAchievementCategory(badge.category),
                    contentDescription = null,
                    tint = tokens.warm.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(badge.titleRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.warm.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecapRow(
    label: String,
    value: String,
    illustration: IllustrationRef? = null
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (illustration != null) {
            IllustrationImage(ref = illustration, size = 28.dp)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.inkSecondary,
            modifier = Modifier.weight(0.35f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkPrimary,
            modifier = Modifier.weight(0.65f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SummaryEventLogCard(entry: String, ageTag: Int) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceElevated)
            .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusPill(label = stringResource(R.string.highlight_age_chip, ageTag), tone = Tone.BRAND)
        Text(
            text = entry,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true, widthDp = 360, name = "Life summary 360dp")
@Composable
private fun LifeSummaryScreenPreview() {
    val character = Character(
        name = "Sofia Reyes",
        age = 75,
        gender = Gender.FEMALE,
        stats = Stats(health = 20, happiness = 70, smarts = 65, looks = 55, money = 400_000),
        birthYear = 1965,
        alive = false,
        countryCode = "MX",
        avatarConfig = AvatarConfig.DEFAULT,
        generationNumber = 2,
        ancestryHistory = listOf(
            AncestryEntry(
                generationNumber = 1,
                characterName = "Diego Reyes",
                countryCode = "MX",
                ageAtDeath = 68,
                cause = "Passed away peacefully in old age"
            )
        )
    )
    MaishaTheme {
        LifeSummaryScreen(
            uiState = LifeSummaryUiState(
                isLoading = false,
                character = character,
                deathCauseLabel = "Passed away peacefully in old age",
                deathFlavorText = "Passed away peacefully at home in your sleep.",
                netWorth = 2_400_000,
                careerRecap = "Teacher · Level 4",
                educationRecap = "University graduate",
                spouseRecap = "Married to David",
                closestBondRecap = "Closest bond: David",
                childrenCount = 2,
                eventHighlights = listOf("Promoted at work.", "Welcomed a child."),
                shareCardData = ShareCardData(
                    characterName = character.name,
                    avatarConfig = character.avatarConfig,
                    birthYear = 1965,
                    deathYear = 2040,
                    ageAtDeath = 75,
                    countryCode = "MX",
                    deathCauseLabel = "Passed away peacefully in old age",
                    topStatLabel = "Happiness",
                    topStatValue = 70,
                    netWorthFormatted = "$ 2.4M",
                    careerHeadline = "Teacher · Level 4",
                    familySummary = "Married with 2 children",
                    legacySentence = "Sofia Reyes lived 75 years as a Teacher, built $ 2.4M, and raised 2 children.",
                    achievementBadges = listOf(
                        ShareAchievementBadge(
                            titleRes = R.string.app_name,
                            emoji = "",
                            category = AchievementCategory.FAMILY
                        )
                    )
                )
            ),
            onStartNewLife = {},
            onContinueLegacy = {},
            onHeirSelected = {},
            onConfirmLegacyContinuation = {},
            onDismissHeirSelection = {},
            onDismissLegacyConfirmation = {},
            onWatchSecondWind = {},
            onDismissAchievementsTip = {},
            onShareMyLife = {},
            onDismissSharePreview = {},
            onShareCapturingStarted = {},
            onShareCompleted = {},
            onShareFailed = {},
            onDismissShareError = {}
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLifeSummaryCard(
    uiState: LifeSummaryUiState,
    onWatchDoubleDailyReward: () -> Unit
) {
    val score = uiState.dailyScoreResult ?: return
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = Tone.WARM,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_life_summary_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = tokens.warm.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.daily_life_score_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = LocalMaishaFontFamily.current,
                        fontWeight = FontWeight.Black,
                        color = tokens.inkPrimary
                    )
                }
                StatusPill(
                    label = stringResource(R.string.daily_life_badge_fmt, uiState.dailyDayNumber),
                    tone = Tone.WARM
                )
            }

            Text(
                text = stringResource(
                    R.string.daily_life_score_total_fmt,
                    numberFmt.format(score.totalScore)
                ),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Black,
                color = tokens.warm.accent
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = "${stringResource(R.string.daily_life_score_years)}: ${numberFmt.format(score.yearsScore)}",
                    tone = Tone.INFO
                )
                StatusPill(
                    label = "${stringResource(R.string.daily_life_score_wealth)}: ${numberFmt.format(score.wealthScore)}",
                    tone = Tone.POSITIVE
                )
                StatusPill(
                    label = "${stringResource(R.string.daily_life_score_happiness)}: ${numberFmt.format(score.happinessScore)}",
                    tone = Tone.BRAND
                )
                StatusPill(
                    label = "${stringResource(R.string.daily_life_score_legacy)}: ${numberFmt.format(score.legacyScore)}",
                    tone = Tone.WARM
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.daily_life_streak_fmt, uiState.dailyStreakCount),
                    tone = Tone.POSITIVE
                )
                if (uiState.dailyIsNewPersonalBest) {
                    StatusPill(
                        label = stringResource(R.string.daily_life_new_personal_best),
                        tone = Tone.WARM
                    )
                }
                if (uiState.dailyUsedWeeklyFreeze) {
                    StatusPill(
                        label = stringResource(R.string.daily_life_freeze_saved_streak),
                        tone = Tone.INFO
                    )
                }
            }

            Text(
                text = if (uiState.dailyLeaderboardSubmitted) {
                    stringResource(R.string.daily_life_leaderboard_submitted)
                } else {
                    stringResource(R.string.daily_life_leaderboard_local_note)
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            if (uiState.dailyBaseLegacyPoints > 0) {
                Text(
                    text = stringResource(
                        R.string.daily_life_reward_lp_fmt,
                        uiState.legacyPointsEarned.coerceAtLeast(uiState.dailyBaseLegacyPoints)
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.positive.accent
                )
            }

            if (uiState.dailyUnlockedCosmeticIds.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.daily_life_cosmetics_unlocked_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.dailyUnlockedCosmeticIds.forEach { cosmeticId ->
                        val resId = context.resources.getIdentifier(cosmeticId, "string", context.packageName)
                        val label = if (resId != 0) stringResource(resId) else cosmeticId
                        TagChip(label = label, tone = Tone.WARM)
                    }
                }
            }

            uiState.dailyShareText?.let { shareLine ->
                LedgeButton(
                    text = stringResource(R.string.daily_life_btn_share_text),
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareLine)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.MEDIUM,
                    tone = Tone.INFO,
                    leadingIcon = AppIcons.Share,
                    fillMaxWidth = true,
                    modifier = Modifier.testTag("daily_share_text_btn")
                )
            }

            if (!uiState.dailyDoubleRewardClaimed && uiState.dailyBaseLegacyPoints > 0) {
                LedgeButton(
                    text = stringResource(
                        R.string.btn_double_daily_reward_ad,
                        uiState.dailyBaseLegacyPoints
                    ),
                    onClick = onWatchDoubleDailyReward,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.MEDIUM,
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.Sunrise,
                    fillMaxWidth = true,
                    modifier = Modifier.testTag("daily_double_reward_btn")
                )
            }

            uiState.dailyRewardMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.positive.accent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
