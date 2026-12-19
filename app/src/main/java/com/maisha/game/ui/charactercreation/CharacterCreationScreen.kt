package com.maisha.game.ui.charactercreation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import com.maisha.game.ui.theme.icons.rounded.Public
import com.maisha.game.ui.theme.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.model.Country
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.domain.FamilyPerkCatalog
import com.maisha.game.domain.ScenarioPreset
import com.maisha.game.domain.StartingStatArchetype
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.feedback.HapticType
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.avatar.ProceduralAvatarPortrait
import com.maisha.game.ui.components.BabyBlanketPortraitFrame
import com.maisha.game.ui.components.BornInCountryStamp
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.CreationTraitFlipCard
import com.maisha.game.ui.components.FamilyPerksSheet
import com.maisha.game.ui.components.HospitalWristbandStrip
import com.maisha.game.ui.components.TraitUiHelper
import com.maisha.game.ui.components.WorldUiHelper
import com.maisha.game.ui.components.familyPerkNameRes
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.splash.MaishaSunriseMark
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.maishaSurface
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import kotlinx.collections.immutable.toImmutableList
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Single-screen Birth Announcement Card for starting a new life.
 * Combines live newborn portrait, name + randomize, gender, birthplace flag & local dossier,
 * 'Born into' family circumstance selector (Modest / Comfortable / Wealthy / Random with
 * one-line consequence), starting archetype pills, Shuffle Life CTA, and optional
 * two-level drill-down sheets using [SheetScaffold] (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CharacterCreationScreen(
    uiState: CharacterCreationUiState,
    filteredCountries: List<Country>,
    onNameChange: (String) -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onCountrySelected: (String) -> Unit,
    onCountrySearchChange: (String) -> Unit,
    onRandomName: () -> Unit,
    onCycleAvatar: () -> Unit = {},
    onRandomizeLife: () -> Unit = {},
    onRerollTraits: () -> Unit = {},
    onEraPresetSelected: (WorldEraPreset) -> Unit = {},
    onArchetypeSelected: (StartingStatArchetype) -> Unit = {},
    onScenarioSelected: (ScenarioPreset) -> Unit = {},
    onCircumstanceSelected: (FamilyCircumstance) -> Unit = {},
    onCircumstanceRandomSelected: () -> Unit = {},
    onStatsChange: (Stats) -> Unit = {},
    legacyPerksSnapshot: LegacyPerksSnapshot = LegacyPerksSnapshot(),
    onUnlockFamilyPerk: (String) -> Unit = {},
    onToggleFamilyPerk: (String) -> Unit = {},
    onStartLife: () -> Unit = {},
    onContinueToAvatar: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()

    val selectedCountry = remember(uiState.selectedCountryCode) {
        CountryCatalog.getCountry(uiState.selectedCountryCode)
    }
    val countryFlavor = remember(uiState.selectedCountryCode) {
        CountryCatalog.flavorFor(uiState.selectedCountryCode)
    }

    var showCountrySheet by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    var showAdvancedChallenges by remember { mutableStateOf(false) }
    var showFamilyPerksSheet by remember { mutableStateOf(false) }

    val birthYear = uiState.birthYear
    val firstName = uiState.name.trim().split(" ").firstOrNull()?.ifBlank { null }
    val startLabel = if (firstName != null) {
        stringResource(R.string.btn_start_named_life, firstName)
    } else {
        stringResource(R.string.btn_start_life)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = tokens.canvas,
        topBar = {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = tokens.inkPrimary
                            )
                        }
                    } else {
                        MaishaSunriseMark(
                            progressProvider = { 1f },
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.birth_announcement_header).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalMaishaFontFamily.current,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                            color = tokens.brand.accent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${birthYear} · ${selectedCountry.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                LedgeButton(
                    text = stringResource(R.string.btn_shuffle_life),
                    leadingIcon = AppIcons.Dice,
                    onClick = {
                        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                        onRandomizeLife()
                    },
                    variant = LedgeButtonVariant.SECONDARY,
                    size = LedgeButtonSize.SMALL
                )
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = tokens.canvas
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    LedgeButton(
                        text = startLabel,
                        leadingIcon = AppIcons.Sunrise,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.SUCCESS)
                            onStartLife()
                        },
                        enabled = !uiState.isSaving,
                        loading = uiState.isSaving,
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.LARGE,
                        fillMaxWidth = true
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // -- Hero Birth Announcement Certificate Card --------------------
            val isLowTier = LocalPerformanceTier.current == PerformanceTier.LOW
            LedgeCard(
                variant = LedgeCardVariant.RAISED,
                tone = Tone.WARM,
                modifier = Modifier
                    .fillMaxWidth()
                    .maishaSurface(
                        recipe = MaishaSurface.PAPER,
                        tokens = tokens,
                        tone = Tone.WARM,
                        cornerRadius = 16.dp,
                        lowTier = isLowTier,
                        includeOuterShadow = false
                    )
            ) {
                HospitalWristbandStrip(birthYear = birthYear)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val cycleLookDesc = stringResource(R.string.hint_cycle_look)
                    BabyBlanketPortraitFrame(
                        size = 90.dp,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            onCycleAvatar()
                        },
                        contentDescriptionText = cycleLookDesc
                    ) {
                        ProceduralAvatarPortrait(
                            config = uiState.avatarConfig,
                            age = 0,
                            expression = Expression.HAPPY,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                label = stringResource(
                                    if (uiState.selectedGender == Gender.MALE) {
                                        R.string.birth_announcement_boy
                                    } else {
                                        R.string.birth_announcement_girl
                                    }
                                ),
                                tone = Tone.BRAND
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.brand.container,
                                border = BorderStroke(1.dp, tokens.brand.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CountryFlag(countryCode = selectedCountry.code, size = 16.dp)
                                    Text(
                                        text = selectedCountry.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.brand.onContainer
                                    )
                                }
                            }
                        }
                        BornInCountryStamp(countryName = selectedCountry.displayName)
                        Text(
                            text = uiState.name.ifBlank { stringResource(R.string.title_new_life) },
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = LocalMaishaFontFamily.current,
                            fontWeight = FontWeight.Black,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                onCycleAvatar()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = tokens.brand.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_cycle_look),
                                color = tokens.brand.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (uiState.secondWindBonusLabel != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusPill(
                        label = uiState.secondWindBonusLabel,
                        tone = Tone.POSITIVE,
                        leadingIcon = AppIcons.Sunrise
                    )
                }

                HorizontalDivider(
                    color = tokens.hairline,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                // Baby name input + dice randomize button
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.label_your_name)) },
                    placeholder = { Text(stringResource(R.string.hint_enter_name)) },
                    singleLine = true,
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { errorMsg ->
                        { Text(text = errorMsg, color = tokens.danger.accent) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = tokens.inkSecondary
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                onRandomName()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Dice,
                                contentDescription = stringResource(R.string.btn_random_name),
                                tint = tokens.brand.accent
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.inkPrimary,
                        unfocusedTextColor = tokens.inkPrimary,
                        focusedBorderColor = tokens.brand.accent,
                        unfocusedBorderColor = tokens.hairline,
                        focusedContainerColor = tokens.surface,
                        unfocusedContainerColor = tokens.surface,
                        cursorColor = tokens.brand.accent,
                        focusedLabelColor = tokens.brand.accent,
                        unfocusedLabelColor = tokens.inkSecondary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Gender segmented choice row (48dp touch height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GenderSegmentButton(
                        label = stringResource(R.string.gender_male),
                        icon = AppIcons.Male,
                        selected = uiState.selectedGender == Gender.MALE,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            onGenderSelected(Gender.MALE)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    GenderSegmentButton(
                        label = stringResource(R.string.gender_female),
                        icon = AppIcons.Female,
                        selected = uiState.selectedGender == Gender.FEMALE,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            onGenderSelected(Gender.FEMALE)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Birthplace Flag & Local Preview Row
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            showCountrySheet = true
                        }
                        .semantics { role = Role.Button },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                CountryFlag(countryCode = selectedCountry.code, size = 32.dp)
                                Column {
                                    Text(
                                        text = selectedCountry.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.label_country_dossier_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.btn_change_country),
                                tint = tokens.inkSecondary
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TagChip(
                                label = "${selectedCountry.currencyCode} (${selectedCountry.currencySymbol})",
                                leadingIcon = AppIcons.Money,
                                tone = Tone.NEUTRAL
                            )
                            TagChip(
                                label = countryFlavor.secondaryExamName,
                                leadingIcon = AppIcons.Exam,
                                tone = Tone.INFO
                            )
                            TagChip(
                                label = countryFlavor.commonTransportMode.replaceFirstChar { it.uppercase() },
                                leadingIcon = AppIcons.Transport,
                                tone = Tone.NEUTRAL
                            )
                        }
                    }
                }
            }

            // -- 'Born into' Family Circumstance Card -------------------------
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.NEUTRAL,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.label_born_into_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = LocalMaishaFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TagChip(
                        label = stringResource(R.string.circumstance_random_title),
                        leadingIcon = AppIcons.Dice,
                        tone = Tone.WARM,
                        selected = uiState.isCircumstanceRandom,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            onCircumstanceRandomSelected()
                        }
                    )
                    FamilyCircumstance.entries.forEach { circumstance ->
                        val isPicked = !uiState.isCircumstanceRandom && uiState.selectedCircumstance == circumstance
                        val chipTone = when (circumstance) {
                            FamilyCircumstance.MODEST -> Tone.INFO
                            FamilyCircumstance.COMFORTABLE -> Tone.POSITIVE
                            FamilyCircumstance.WEALTHY -> Tone.WARM
                        }
                        TagChip(
                            label = stringResource(circumstance.titleRes),
                            tone = chipTone,
                            selected = isPicked,
                            onClick = {
                                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                onCircumstanceSelected(circumstance)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val consequenceText = if (uiState.isCircumstanceRandom) {
                    stringResource(R.string.circumstance_random_consequence)
                } else {
                    stringResource(uiState.selectedCircumstance.consequenceRes)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairline)
                ) {
                    Text(
                        text = consequenceText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = tokens.inkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // -- Calendar Era Preset Card ('Born in 1990', 'Today', 'Near future') --
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.NEUTRAL,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_world_era_preset),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = LocalMaishaFontFamily.current,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    StatusPill(
                        label = "$birthYear",
                        tone = Tone.BRAND,
                        leadingIcon = AppIcons.Sunrise
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorldEraPreset.entries.forEach { preset ->
                        TagChip(
                            label = stringResource(WorldUiHelper.eraPresetTitleRes(preset)),
                            tone = Tone.INFO,
                            selected = uiState.selectedEraPreset == preset,
                            onClick = {
                                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                onEraPresetSelected(preset)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(WorldUiHelper.eraPresetDescRes(uiState.selectedEraPreset)),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }

            // -- 'Born under...' Starting Traits Reveal + 1 Free Reroll -----
            val displayedTraits = uiState.startingTraits.distinctBy { it.uppercase() }
            if (displayedTraits.isNotEmpty()) {
                LedgeCard(
                    variant = LedgeCardVariant.FLAT,
                    tone = Tone.NEUTRAL,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_born_under_traits),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = LocalMaishaFontFamily.current,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = stringResource(R.string.label_born_under_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )
                        }
                        StatusPill(
                            label = if (uiState.traitRerollsRemaining > 0) {
                                stringResource(R.string.badge_reroll_one_left)
                            } else {
                                stringResource(R.string.badge_reroll_used)
                            },
                            tone = if (uiState.traitRerollsRemaining > 0) Tone.WARM else Tone.NEUTRAL
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    var flippedTraits by remember(displayedTraits) { mutableStateOf(emptySet<String>()) }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayedTraits.forEach { traitId ->
                            val isFlipped = traitId in flippedTraits
                            CreationTraitFlipCard(
                                traitId = traitId,
                                isFlipped = isFlipped,
                                onToggleFlip = {
                                    feedbackManager?.trigger(GameFeedbackEvent.CARD_FLIP, view.context, view)
                                    flippedTraits = if (isFlipped) {
                                        flippedTraits - traitId
                                    } else {
                                        flippedTraits + traitId
                                    }
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LedgeButton(
                        text = stringResource(R.string.btn_reroll_traits),
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            onRerollTraits()
                        },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        tone = Tone.WARM,
                        leadingIcon = AppIcons.Dice,
                        enabled = uiState.traitRerollsRemaining > 0,
                        fillMaxWidth = true
                    )
                }
            }

            // -- Dynasty Perks Preview & Picker Trigger ----------------------
            if (legacyPerksSnapshot.legacyPoints > 0 || legacyPerksSnapshot.unlockedPerkIds.isNotEmpty()) {
                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = Tone.WARM,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.family_perks_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = LocalMaishaFontFamily.current,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = "${stringResource(R.string.family_perks_lp_fmt, legacyPerksSnapshot.legacyPoints)} · ${stringResource(R.string.family_perks_active_cap_fmt, legacyPerksSnapshot.activePerkIds.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.warm.accent
                            )
                        }
                        LedgeButton(
                            text = stringResource(R.string.family_perks_open_btn),
                            onClick = { showFamilyPerksSheet = true },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            tone = Tone.WARM,
                            leadingIcon = AppIcons.HeirCrown
                        )
                    }
                    if (legacyPerksSnapshot.activePerkIds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            legacyPerksSnapshot.activePerkIds.forEach { id ->
                                val perk = FamilyPerkCatalog.find(id)
                                if (perk != null) {
                                    TagChip(
                                        label = stringResource(familyPerkNameRes(perk.nameKey)),
                                        tone = Tone.WARM,
                                        leadingIcon = AppIcons.HeirCrown
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // -- Starting Archetype Pills + Live Newborn Stat Orbs -----------
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.NEUTRAL,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_starting_aptitude),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = LocalMaishaFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.label_starting_aptitude_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            showStatsSheet = true
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.btn_fine_tune_stats),
                            tint = tokens.brand.accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StartingStatArchetype.entries.forEach { archetype ->
                        val labelRes = when (archetype) {
                            StartingStatArchetype.BALANCED -> R.string.archetype_preset_balanced
                            StartingStatArchetype.PRODIGY -> R.string.archetype_preset_prodigy
                            StartingStatArchetype.ATHLETE -> R.string.archetype_preset_athlete
                            StartingStatArchetype.CHARMER -> R.string.archetype_preset_charmer
                            StartingStatArchetype.HUSTLER -> R.string.archetype_preset_hustler
                        }
                        TagChip(
                            label = stringResource(labelRes),
                            tone = Tone.BRAND,
                            selected = uiState.selectedArchetype == archetype,
                            onClick = {
                                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                onArchetypeSelected(archetype)
                            }
                        )
                    }
                    TagChip(
                        label = stringResource(R.string.archetype_preset_custom),
                        tone = Tone.INFO,
                        selected = uiState.selectedArchetype == null,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            showStatsSheet = true
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                StatOrbRow(
                    items = listOf(
                        StatOrbData(
                            id = "cc_health",
                            label = stringResource(R.string.stat_health),
                            value = uiState.selectedStats.health,
                            icon = AppIcons.Health
                        ),
                        StatOrbData(
                            id = "cc_happy",
                            label = stringResource(R.string.stat_happiness),
                            value = uiState.selectedStats.happiness,
                            icon = AppIcons.Happiness
                        ),
                        StatOrbData(
                            id = "cc_smarts",
                            label = stringResource(R.string.stat_smarts),
                            value = uiState.selectedStats.smarts,
                            icon = AppIcons.Smarts
                        ),
                        StatOrbData(
                            id = "cc_looks",
                            label = stringResource(R.string.stat_looks),
                            value = uiState.selectedStats.looks,
                            icon = AppIcons.Looks
                        )
                    ).toImmutableList(),
                    orbSize = 52.dp
                )

                HorizontalDivider(
                    color = tokens.hairline,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                // Optional challenge preset drawer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAdvancedChallenges = !showAdvancedChallenges }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_scenario_preset),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                    Icon(
                        imageVector = if (showAdvancedChallenges) {
                            Icons.Rounded.KeyboardArrowDown
                        } else {
                            Icons.Rounded.ChevronRight
                        },
                        contentDescription = null,
                        tint = tokens.inkSecondary
                    )
                }

                if (showAdvancedChallenges) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScenarioPreset.entries.forEach { preset ->
                            val labelRes = when (preset) {
                                ScenarioPreset.CLASSIC_BALANCED -> R.string.scenario_classic_title
                                ScenarioPreset.ORPHAN_FROM_SCRATCH -> R.string.scenario_orphan_title
                                ScenarioPreset.POLITICAL_DYNASTY -> R.string.scenario_dynasty_title
                                ScenarioPreset.HARDCORE_ECONOMY -> R.string.scenario_hardcore_title
                                ScenarioPreset.UNDERWORLD_HUSTLE -> R.string.scenario_underworld_title
                            }
                            TagChip(
                                label = stringResource(labelRes),
                                tone = Tone.POSITIVE,
                                selected = uiState.selectedScenario == preset,
                                onClick = {
                                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                                    onScenarioSelected(preset)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // -- Country Picker Sheet using SheetScaffold (Standing Rule 8: Column + verticalScroll) --
    if (showFamilyPerksSheet) {
        FamilyPerksSheet(
            snapshot = legacyPerksSnapshot,
            onUnlockPerk = onUnlockFamilyPerk,
            onToggleActivePerk = onToggleFamilyPerk,
            onDismiss = { showFamilyPerksSheet = false }
        )
    }

    if (showCountrySheet) {
        SheetScaffold(
            title = stringResource(R.string.select_country_title),
            leadingIcon = Icons.Rounded.Public,
            tone = Tone.WARM,
            context = com.maisha.game.ui.theme.MaishaContext.RELOCATION,
            onDismiss = {
                showCountrySheet = false
                onCountrySearchChange("")
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            OutlinedTextField(
                value = uiState.countrySearchQuery,
                onValueChange = onCountrySearchChange,
                placeholder = { Text(stringResource(R.string.hint_search_countries)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            val list = if (uiState.countrySearchQuery.isBlank()) {
                CountryCatalog.all()
            } else {
                filteredCountries
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { country ->
                    val isSelected = country.code == uiState.selectedCountryCode
                    val flavor = CountryCatalog.flavorFor(country.code)
                    LedgeCard(
                        variant = if (isSelected) LedgeCardVariant.TINTED else LedgeCardVariant.FLAT,
                        tone = if (isSelected) Tone.BRAND else Tone.NEUTRAL,
                        onClick = {
                            feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                            onCountrySelected(country.code)
                            showCountrySheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CountryFlag(countryCode = country.code, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = country.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = "${country.currencyCode} (${country.currencySymbol}) · ${flavor.secondaryExamName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = tokens.positive.accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // -- Custom Stat Allocation Sheet using SheetScaffold --
    if (showStatsSheet) {
        val totalPoints = uiState.selectedStats.health +
            uiState.selectedStats.happiness +
            uiState.selectedStats.smarts +
            uiState.selectedStats.looks
        val pointsBudget = 300
        val remainingPoints = pointsBudget - totalPoints

        SheetScaffold(
            title = stringResource(R.string.label_custom_stat_allocation),
            subtitle = stringResource(R.string.label_stat_allocation_hint),
            leadingIcon = Icons.Rounded.Tune,
            tone = Tone.INFO,
            context = com.maisha.game.ui.theme.MaishaContext.LEGACY,
            onDismiss = { showStatsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            bottomBar = {
                LedgeButton(
                    text = stringResource(R.string.btn_done),
                    onClick = {
                        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                        showStatsSheet = false
                    },
                    variant = LedgeButtonVariant.PRIMARY,
                    fillMaxWidth = true
                )
            }
        ) {
            StatusPill(
                label = stringResource(R.string.label_stat_points_left, remainingPoints),
                tone = if (remainingPoints >= 0) Tone.POSITIVE else Tone.DANGER
            )
            Spacer(modifier = Modifier.height(10.dp))
            SimpleStatSlider(
                icon = AppIcons.Health,
                name = stringResource(R.string.stat_health),
                value = uiState.selectedStats.health,
                onValueChange = { onStatsChange(uiState.selectedStats.copy(health = it)) }
            )
            SimpleStatSlider(
                icon = AppIcons.Happiness,
                name = stringResource(R.string.stat_happiness),
                value = uiState.selectedStats.happiness,
                onValueChange = { onStatsChange(uiState.selectedStats.copy(happiness = it)) }
            )
            SimpleStatSlider(
                icon = AppIcons.Smarts,
                name = stringResource(R.string.stat_smarts),
                value = uiState.selectedStats.smarts,
                onValueChange = { onStatsChange(uiState.selectedStats.copy(smarts = it)) }
            )
            SimpleStatSlider(
                icon = AppIcons.Looks,
                name = stringResource(R.string.stat_looks),
                value = uiState.selectedStats.looks,
                onValueChange = { onStatsChange(uiState.selectedStats.copy(looks = it)) }
            )
        }
    }
}

@Composable
private fun GenderSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val container = if (selected) tokens.brand.container else tokens.surfaceElevated
    val border = if (selected) tokens.brand.accent else tokens.hairline
    val content = if (selected) tokens.brand.onContainer else tokens.inkSecondary

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SimpleStatSlider(
    icon: ImageVector,
    name: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val accentColor = when {
        value > 65 -> tokens.positive.accent
        value >= 35 -> tokens.warning.accent
        else -> tokens.danger.accent
    }

    Column(modifier = Modifier.fillMaxWidth()) {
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
            }
            Text(
                text = "$value%",
                style = TabularFigures.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 100)) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = tokens.surfaceSunken
            )
        )
    }
}

@Preview(name = "Birth Announcement Light - 360dp", widthDp = 360)
@Composable
private fun CharacterCreationLightPreview() {
    MaishaTheme(darkTheme = false) {
        CharacterCreationScreen(
            uiState = CharacterCreationUiState(
                name = "Sofia Reyes",
                selectedGender = Gender.FEMALE,
                selectedCountryCode = "MX",
                selectedCircumstance = FamilyCircumstance.COMFORTABLE,
                selectedArchetype = StartingStatArchetype.BALANCED,
                selectedStats = Stats(health = 75, happiness = 80, smarts = 65, looks = 70),
                startingTraits = listOf("QUICK_LEARNER", "LUCKY")
            ),
            filteredCountries = CountryCatalog.all(),
            onNameChange = {},
            onGenderSelected = {},
            onCountrySelected = {},
            onCountrySearchChange = {},
            onRandomName = {}
        )
    }
}
