package com.maisha.game.ui.onboarding

import com.maisha.game.ui.navigation.rememberPredictiveBackModifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Country
import com.maisha.game.data.model.CountryFlavor
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.DeltaChip
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.splash.MaishaSunriseMark
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MonumentPalettes
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import kotlinx.collections.immutable.toImmutableList

/**
 * Interactive 3-step onboarding flow replacing passive slide text:
 * - Step 0: Tap any country flag to preview its local exam gate, currency, and daily transport.
 * - Step 1: Make a real crossroads choice and watch the StatOrbs move.
 * - Step 2: Preview the commemorative tombstone & generational dynasty idea.
 *
 * Every step can be skipped immediately and steps persist into DataStore via [OnboardingViewModel].
 */
@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onCountrySelected: (String) -> Unit,
    onSampleChoiceSelected: (Int) -> Unit,
    onDynastyIndexSelected: (Int) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()

    val predictiveBackModifier = rememberPredictiveBackModifier(
        enabled = uiState.currentStep > 0,
        onBack = onBack
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier)
            .background(tokens.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = tokens.canvas,
        topBar = {
            OnboardingTopBar(
                currentStep = uiState.currentStep,
                onBack = onBack,
                onSkip = onSkip
            )
        },
        bottomBar = {
            OnboardingBottomBar(
                currentStep = uiState.currentStep,
                onNext = {
                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                    onNext()
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (uiState.currentStep) {
                0 -> OnboardingCountryStep(
                    selectedCountryCode = uiState.selectedCountryCode,
                    onCountrySelected = { code ->
                        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                        onCountrySelected(code)
                    }
                )
                1 -> OnboardingChoiceStep(
                    uiState = uiState,
                    onChoiceSelected = { index ->
                        feedbackManager?.triggerHaptic(view, HapticType.SUCCESS)
                        onSampleChoiceSelected(index)
                    }
                )
                else -> OnboardingDynastyStep(
                    selectedDynastyIndex = uiState.selectedDynastyIndex,
                    onDynastyIndexSelected = { idx ->
                        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                        onDynastyIndexSelected(idx)
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OnboardingTopBar(
    currentStep: Int,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1.35f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (currentStep > 0) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = tokens.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_back),
                        color = tokens.inkPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(start = 2.dp)
                ) {
                    MaishaSunriseMark(
                        progressProvider = { 1f },
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_game_brand_title).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = LocalMaishaFontFamily.current,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.2.sp,
                        color = tokens.brand.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        StepProgressIndicator(
            stepCount = ONBOARDING_STEP_COUNT,
            currentStep = currentStep
        )

        Box(
            modifier = Modifier.weight(0.85f),
            contentAlignment = Alignment.CenterEnd
        ) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    color = tokens.brand.accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StepProgressIndicator(
    stepCount: Int,
    currentStep: Int
) {
    val tokens = MaishaKitTheme.tokens
    val stepDesc = stringResource(R.string.onboarding_step_progress, currentStep + 1, stepCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics { contentDescription = stepDesc }
    ) {
        repeat(stepCount) { index ->
            val isCurrent = index == currentStep
            val isCompleted = index < currentStep
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (isCurrent) 24.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCurrent -> tokens.brand.accent
                            isCompleted -> tokens.positive.accent
                            else -> tokens.hairline
                        }
                    )
            )
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    currentStep: Int,
    onNext: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val isLast = currentStep == ONBOARDING_STEP_COUNT - 1
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tokens.canvas,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            LedgeButton(
                text = stringResource(
                    if (isLast) R.string.onboarding_start_first_life else R.string.btn_continue
                ),
                onClick = onNext,
                variant = if (isLast) LedgeButtonVariant.PRIMARY else LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.LARGE,
                fillMaxWidth = true
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingCountryStep(
    selectedCountryCode: String,
    onCountrySelected: (String) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val countries = remember { CountryCatalog.all() }
    val selectedCountry: Country = remember(selectedCountryCode) {
        CountryCatalog.getCountry(selectedCountryCode)
    }
    val flavor: CountryFlavor = remember(selectedCountryCode) {
        CountryCatalog.flavorFor(selectedCountryCode)
    }

    Text(
        text = stringResource(R.string.onboarding_step_country_title),
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = LocalMaishaFontFamily.current,
        fontWeight = FontWeight.Bold,
        color = tokens.inkPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        text = stringResource(R.string.onboarding_step_country_body),
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.inkSecondary
    )

    // Interactive tap-a-flag picker strip covering every country in CountryCatalog
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        countries.forEach { country ->
            val isSelected = country.code == selectedCountryCode
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) tokens.brand.container else tokens.surface,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) tokens.brand.accent else tokens.hairline
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCountrySelected(country.code) }
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = country.displayName
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CountryFlag(countryCode = country.code, size = 24.dp)
                    Text(
                        text = country.code,
                        style = TabularFigures.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isSelected) tokens.brand.onContainer else tokens.inkPrimary
                    )
                }
            }
        }
    }

    // Live country spotlight card showing exam, currency, and transport
    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = Tone.WARM,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CountryFlag(countryCode = selectedCountry.code, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedCountry.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = LocalMaishaFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.onboarding_country_local_flavor_tag),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.inkSecondary
                )
            }
        }

        HorizontalDivider(
            color = tokens.hairline,
            modifier = Modifier.padding(vertical = 10.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CountryFactRow(
                icon = AppIcons.Exam,
                label = stringResource(R.string.onboarding_country_fact_exam),
                value = "${flavor.primaryExamName} · ${flavor.secondaryExamName}"
            )
            CountryFactRow(
                icon = AppIcons.Money,
                label = stringResource(R.string.onboarding_country_fact_currency),
                value = "${selectedCountry.currencyCode} (${selectedCountry.currencySymbol})"
            )
            CountryFactRow(
                icon = AppIcons.Transport,
                label = stringResource(R.string.onboarding_country_fact_transport),
                value = flavor.commonTransportMode.replaceFirstChar { it.uppercase() }
            )
        }
    }
}

@Composable
private fun CountryFactRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tokens.brand.container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.brand.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OnboardingChoiceStep(
    uiState: OnboardingUiState,
    onChoiceSelected: (Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val healthLabel = stringResource(R.string.stat_health)
    val happyLabel = stringResource(R.string.stat_happiness)
    val smartsLabel = stringResource(R.string.stat_smarts)
    val looksLabel = stringResource(R.string.stat_looks)

    Text(
        text = stringResource(R.string.onboarding_step_choice_title),
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = LocalMaishaFontFamily.current,
        fontWeight = FontWeight.Bold,
        color = tokens.inkPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        text = stringResource(R.string.onboarding_step_choice_body),
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.inkSecondary
    )

    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = Tone.NEUTRAL,
        modifier = Modifier.fillMaxWidth()
    ) {
        StatOrbRow(
            items = listOf(
                StatOrbData(
                    id = "onb_health",
                    label = healthLabel,
                    value = uiState.healthStat,
                    icon = AppIcons.Health,
                    delta = uiState.healthDelta
                ),
                StatOrbData(
                    id = "onb_happy",
                    label = happyLabel,
                    value = uiState.happinessStat,
                    icon = AppIcons.Happiness,
                    delta = uiState.happinessDelta
                ),
                StatOrbData(
                    id = "onb_smarts",
                    label = smartsLabel,
                    value = uiState.smartsStat,
                    icon = AppIcons.Smarts,
                    delta = uiState.smartsDelta
                ),
                StatOrbData(
                    id = "onb_looks",
                    label = looksLabel,
                    value = uiState.looksStat,
                    icon = AppIcons.Looks,
                    delta = uiState.looksDelta
                )
            ).toImmutableList()
        )
    }

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        modifier = Modifier.fillMaxWidth()
    ) {
        StatusPill(
            label = stringResource(R.string.onboarding_choice_scene_badge),
            tone = Tone.INFO
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.onboarding_choice_scene_prompt),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tokens.inkPrimary
        )
    }

    SampleChoiceCard(
        index = 0,
        numberLabel = "1",
        title = stringResource(R.string.onboarding_choice_option_study),
        effects = listOf(
            smartsLabel to 12,
            happyLabel to 6,
            healthLabel to -2
        ),
        selected = uiState.selectedSampleChoiceIndex == 0,
        onClick = { onChoiceSelected(0) }
    )

    SampleChoiceCard(
        index = 1,
        numberLabel = "2",
        title = stringResource(R.string.onboarding_choice_option_sport),
        effects = listOf(
            healthLabel to 12,
            happyLabel to 10,
            smartsLabel to 2
        ),
        selected = uiState.selectedSampleChoiceIndex == 1,
        onClick = { onChoiceSelected(1) }
    )

    if (uiState.selectedSampleChoiceIndex != null) {
        val resultText = if (uiState.selectedSampleChoiceIndex == 0) {
            stringResource(R.string.onboarding_choice_result_study)
        } else {
            stringResource(R.string.onboarding_choice_result_sport)
        }
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.POSITIVE,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = resultText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.positive.onContainer
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SampleChoiceCard(
    index: Int,
    numberLabel: String,
    title: String,
    effects: List<Pair<String, Int>>,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = if (selected) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED,
        tone = if (selected) Tone.BRAND else Tone.NEUTRAL,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                this.selected = selected
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (selected) tokens.brand.accent else tokens.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = numberLabel,
                    style = TabularFigures.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) tokens.brand.onAccent else tokens.inkPrimary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                @Suppress("DEPRECATION")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    effects.forEach { (statName, delta) ->
                        val signed = if (delta > 0) "+$delta" else "$delta"
                        DeltaChip(delta = delta, formattedDelta = "$statName $signed")
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingDynastyStep(
    selectedDynastyIndex: Int,
    onDynastyIndexSelected: (Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val genHeaders = listOf(
        Triple(
            stringResource(R.string.onboarding_dynasty_gen1_chip),
            stringResource(R.string.onboarding_dynasty_gen1_name),
            stringResource(R.string.onboarding_dynasty_gen1_summary)
        ),
        Triple(
            stringResource(R.string.onboarding_dynasty_gen2_chip),
            stringResource(R.string.onboarding_dynasty_gen2_name),
            stringResource(R.string.onboarding_dynasty_gen2_summary)
        ),
        Triple(
            stringResource(R.string.onboarding_dynasty_gen3_chip),
            stringResource(R.string.onboarding_dynasty_gen3_name),
            stringResource(R.string.onboarding_dynasty_gen3_summary)
        )
    )
    val active = genHeaders[selectedDynastyIndex.coerceIn(0, genHeaders.lastIndex)]

    Text(
        text = stringResource(R.string.onboarding_step_dynasty_title),
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = LocalMaishaFontFamily.current,
        fontWeight = FontWeight.Bold,
        color = tokens.inkPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        text = stringResource(R.string.onboarding_step_dynasty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.inkSecondary
    )

    // Tombstone memorial preview card styled with Maisha's sunrise & ribbon language
    val stoneBrush = remember(tokens.isDark) {
        Brush.verticalGradient(
            if (tokens.isDark) MonumentPalettes.DarkStoneGradient else MonumentPalettes.LightStoneGradient
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        border = BorderStroke(1.5.dp, tokens.warm.border.copy(alpha = 0.65f)),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(stoneBrush)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MaishaSunriseMark(
                progressProvider = { 1f },
                modifier = Modifier.size(48.dp)
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = tokens.warm.accent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, tokens.warm.border.copy(alpha = 0.7f))
            ) {
                Text(
                    text = stringResource(R.string.onboarding_tombstone_sash).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = tokens.warm.border,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Text(
                text = stringResource(R.string.onboarding_tombstone_epitaph_header).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.5.sp,
                color = MonumentPalettes.StoneCaption
            )
            Text(
                text = active.second,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Black,
                color = MonumentPalettes.StoneTitle,
                textAlign = TextAlign.Center
            )
            Text(
                text = active.third,
                style = MaterialTheme.typography.bodySmall,
                color = MonumentPalettes.StoneSubtitle,
                textAlign = TextAlign.Center
            )
            HorizontalDivider(
                color = tokens.warm.border.copy(alpha = 0.35f),
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                text = stringResource(R.string.onboarding_dynasty_heirloom_line),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.warm.border,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }

    // Interactive generation chain selector
    LedgeCard(
        variant = LedgeCardVariant.FLAT,
        tone = Tone.NEUTRAL,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.onboarding_dynasty_tap_generation),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.inkSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            genHeaders.forEachIndexed { idx, triple ->
                TagChip(
                    label = triple.first,
                    tone = Tone.WARM,
                    selected = selectedDynastyIndex == idx,
                    onClick = { onDynastyIndexSelected(idx) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
