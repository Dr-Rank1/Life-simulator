package com.maisha.game.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.model.AssetType
import com.maisha.game.domain.ChoiceOddsSummary
import com.maisha.game.domain.ChoiceRequirementFailure
import com.maisha.game.domain.ConditionOperator
import com.maisha.game.domain.ContentSafetyCatalog
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.EventConditionEngine
import com.maisha.game.domain.EventOutcomeResolver
import com.maisha.game.domain.GameRandom
import com.maisha.game.domain.OddsTier
import com.maisha.game.domain.ParsedCondition
import com.maisha.game.domain.TargetRoleResolver
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CountryFlavor
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.HolidayFlavor
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.Stats
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.avatar.EventNpcResolver
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.avatar.ResolvedNpcSpeaker
import com.maisha.game.ui.components.ActionCardAccent
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.illustrations.SceneSpec
import com.maisha.game.ui.illustrations.StorySceneComposedCanvas
import com.maisha.game.ui.illustrations.composeSceneSpec
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.RiskChip
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.staggeredEntrance
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.delay

private const val TYPEWRITER_STEPS = 16
private const val TYPEWRITER_TICK_MS = 20L
private const val RESULT_ROLL_DURATION_MS = 460
private const val RESULT_STAGGER_MS = 55

@Immutable
private data class ResolvedSpeaker(
    val config: AvatarConfig,
    val age: Int,
    val expression: Expression,
    val name: String,
    val relationLabel: String,
    val isPlayer: Boolean,
    val seed: String
)

/**
 * Full-screen interactive [StoryScene] modal presentation for a [LifeEvent].
 * Keeps full ViewModel compatibility (`onChoiceSelected` fires once the user completes the
 * in-screen Result card via its Continue button).
 */
@Composable
fun EventDialogStyled(
    event: LifeEvent,
    character: Character,
    playerAvatarConfig: AvatarConfig,
    playerAge: Int,
    playerExpression: Expression = Expression.NEUTRAL,
    eventQueueIndex: Int = 1,
    eventQueueTotal: Int = 1,
    lockedChoiceRequirements: Map<Int, String> = emptyMap(),
    triggeredEventIds: Set<String> = emptySet(),
    showFirstEventCoachMark: Boolean = false,
    onDismissFirstEventCoachMark: () -> Unit = {},
    onSkipGuidedTour: () -> Unit = {},
    outcomeRerollNonce: Int = 0,
    canRerollOutcome: Boolean = false,
    onRequestOutcomeReroll: (() -> Unit)? = null,
    outcomeRerollMessage: String? = null,
    playerFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    instantResolve: Boolean = false,
    previousOutcome: OutcomeNotice? = null,
    onPreviousOutcomeDismissed: (Long) -> Unit = {},
    onChoiceSelected: (EventChoice) -> Unit
) {
    StoryScene(
        instantResolve = instantResolve,
        previousOutcome = previousOutcome,
        onPreviousOutcomeDismissed = onPreviousOutcomeDismissed,
        event = event,
        character = character,
        playerAvatarConfig = playerAvatarConfig,
        playerAge = playerAge,
        playerExpression = playerExpression,
        eventQueueIndex = eventQueueIndex,
        eventQueueTotal = eventQueueTotal,
        lockedChoiceRequirements = lockedChoiceRequirements.toImmutableMap(),
        triggeredEventIds = triggeredEventIds,
        showFirstEventCoachMark = showFirstEventCoachMark,
        onDismissFirstEventCoachMark = onDismissFirstEventCoachMark,
        onSkipGuidedTour = onSkipGuidedTour,
        outcomeRerollNonce = outcomeRerollNonce,
        canRerollOutcome = canRerollOutcome,
        onRequestOutcomeReroll = onRequestOutcomeReroll,
        outcomeRerollMessage = outcomeRerollMessage,
        playerFrameId = playerFrameId,
        onChoiceSelected = onChoiceSelected
    )
}

/**
 * Full-screen [LifeEvent] scene with a Top 40% category-illustrated Canvas backdrop,
 * overlapping speaker portrait, typewriter narrative reveal (with tap-to-complete and
 * reduced-motion instant mode), sticky bottom choice stack with risk/profit/stat chips,
 * gamble mystery icons, locked choice requirements, and in-place Result card morphing.
 */
@Composable
fun StoryScene(
    event: LifeEvent,
    character: Character,
    playerAvatarConfig: AvatarConfig,
    playerAge: Int,
    playerExpression: Expression = Expression.NEUTRAL,
    eventQueueIndex: Int = 1,
    eventQueueTotal: Int = 1,
    lockedChoiceRequirements: ImmutableMap<Int, String> = persistentMapOf(),
    triggeredEventIds: Set<String> = emptySet(),
    showFirstEventCoachMark: Boolean = false,
    onDismissFirstEventCoachMark: () -> Unit = {},
    onSkipGuidedTour: () -> Unit = {},
    outcomeRerollNonce: Int = 0,
    canRerollOutcome: Boolean = false,
    onRequestOutcomeReroll: (() -> Unit)? = null,
    outcomeRerollMessage: String? = null,
    playerFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    instantResolve: Boolean = false,
    previousOutcome: OutcomeNotice? = null,
    onPreviousOutcomeDismissed: (Long) -> Unit = {},
    onChoiceSelected: (EventChoice) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val reducedMotion = LocalReducedMotion.current
    val tokens = MaishaKitTheme.tokens

    val flavor = remember(character.countryCode) { CountryCatalog.flavorFor(character.countryCode) }
    val holiday = remember(event.tags, flavor) {
        if (FlavorInterpolator.HOLIDAY_TAG in event.tags.map { it.lowercase() }) {
            flavor.notableHolidays.firstOrNull()
        } else {
            null
        }
    }
    val category = remember(event.id, event.tags, event.choices) { resolveStoryEventCategory(event) }
    val resolvedNarrativeText = remember(event.id, event.text, character, flavor, holiday) {
        FlavorInterpolator.interpolate(event.text, character, event, flavor, holiday)
    }
    val npcSpeaker = remember(event.id, event.target, character) {
        EventNpcResolver.resolveSpeakerTarget(character, event)
    }

    var originalPickedChoice by remember(event.id) { mutableStateOf<EventChoice?>(null) }
    var selectedChoice by remember(event.id) { mutableStateOf<EventChoice?>(null) }
    val resultTone = selectedChoice?.let(::resolveChoiceResultTone)
    val sceneSpec = remember(
        event.id,
        category,
        character.countryCode,
        playerAge,
        npcSpeaker != null,
        character.rngSeed,
        resultTone
    ) {
        composeSceneSpec(
            event = event,
            category = category,
            countryCode = character.countryCode,
            age = playerAge,
            hasNpc = npcSpeaker != null,
            lifeSeed = character.rngSeed,
            resultTone = resultTone
        )
    }
    var consumedRerollNonce by remember(event.id) { mutableIntStateOf(outcomeRerollNonce) }
    var continueLocked by remember(event.id) { mutableStateOf(false) }

    LaunchedEffect(event.id, outcomeRerollNonce) {
        if (outcomeRerollNonce != consumedRerollNonce) {
            consumedRerollNonce = outcomeRerollNonce
            val sourceChoice = originalPickedChoice
            if (sourceChoice != null && sourceChoice.outcomes.size >= 2) {
                val previousText = selectedChoice?.resultText
                val rng = GameRandom.seeded(
                    character.rngSeed xor (outcomeRerollNonce.toLong() * 0x9E3779B9L) xor event.id.hashCode().toLong()
                )
                var rerolled = EventOutcomeResolver.materializeChoice(sourceChoice, character, rng.nextFloat())
                var tries = 0
                while (rerolled.resultText == previousText && tries < 6) {
                    rerolled = EventOutcomeResolver.materializeChoice(sourceChoice, character, rng.nextFloat())
                    tries++
                }
                selectedChoice = rerolled
            } else {
                selectedChoice = null
            }
        }
    }
    var revealedCharCount by remember(event.id, resolvedNarrativeText, reducedMotion) {
        mutableIntStateOf(if (reducedMotion) resolvedNarrativeText.length else 0)
    }

    LaunchedEffect(event.id, category) {
        feedbackManager?.playCue(context, feedbackCueForCategory(category), view)
    }

    LaunchedEffect(event.id, resolvedNarrativeText, reducedMotion) {
        if (reducedMotion) {
            revealedCharCount = resolvedNarrativeText.length
            return@LaunchedEffect
        }
        val totalLength = resolvedNarrativeText.length
        if (revealedCharCount >= totalLength) return@LaunchedEffect
        val stepSize = ((totalLength + TYPEWRITER_STEPS - 1) / TYPEWRITER_STEPS).coerceAtLeast(1)
        while (revealedCharCount < totalLength) {
            delay(TYPEWRITER_TICK_MS)
            revealedCharCount = (revealedCharCount + stepSize).coerceAtMost(totalLength)
        }
    }

    val speaker = resolveSpeaker(
        event = event,
        character = character,
        npcSpeaker = npcSpeaker,
        playerAvatarConfig = playerAvatarConfig,
        playerAge = playerAge,
        playerExpression = playerExpression,
        selectedChoice = selectedChoice
    )

    val onCompleteTypewriter = remember(event.id, resolvedNarrativeText) {
        { revealedCharCount = resolvedNarrativeText.length }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(
            LocalContext provides context,
            LocalConfiguration provides configuration,
            LocalDensity provides density,
            LocalLayoutDirection provides layoutDirection
        ) {
            // Consume system Back inside the full-screen modal window so an unresolved event
            // cannot be bypassed in either Prompt or Result phase.
            BackHandler(enabled = true) {}

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.scrim)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                val isWideWindow = maxWidth >= 600.dp
                val maxAvailableHeight = maxHeight
                val isLargeScale = density.fontScale >= 1.45f
                val isDenseFourChoice = !isLargeScale && density.fontScale >= 1.20f && event.choices.size >= 4
                val backdropHeight = when {
                    isLargeScale -> (maxAvailableHeight * 0.21f).coerceIn(112.dp, 152.dp)
                    isDenseFourChoice -> (maxAvailableHeight * 0.21f).coerceIn(128.dp, 168.dp)
                    else -> (maxAvailableHeight * 0.34f).coerceIn(164.dp, 248.dp)
                }
                val surfaceModifier = if (isWideWindow) {
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxHeight()
                        .padding(vertical = 12.dp)
                } else {
                    Modifier.fillMaxSize()
                }
                val containerShape = if (isWideWindow) RoundedCornerShape(24.dp) else RoundedCornerShape(0.dp)

                Surface(
                    modifier = surfaceModifier.semantics { isTraversalGroup = true },
                    shape = containerShape,
                    color = tokens.canvas,
                    shadowElevation = if (isWideWindow) 12.dp else 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        StorySceneHeroBackdrop(
                            sceneSpec = sceneSpec,
                            resultZoom = selectedChoice != null,
                            category = category,
                            backdropHeight = backdropHeight,
                            playerAge = playerAge,
                            countryCode = character.countryCode,
                            holiday = holiday,
                            speaker = speaker,
                            playerFrameId = playerFrameId,
                            showQueue = eventQueueTotal > 1,
                            eventQueueIndex = eventQueueIndex,
                            eventQueueTotal = eventQueueTotal,
                            modifier = Modifier.semantics { traversalIndex = 20f }
                        )

                        AnimatedContent(
                            targetState = selectedChoice,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(if (reducedMotion) 0 else 180)) togetherWith
                                    fadeOut(animationSpec = tween(if (reducedMotion) 0 else 140))
                            },
                            label = "storyScenePhaseMorph",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) { choiceOutcome ->
                            if (choiceOutcome == null) {
                                val allowCoachJua = showFirstEventCoachMark &&
                                    category != StoryEventCategory.HEALTH &&
                                    category != StoryEventCategory.CRIME
                                StoryScenePromptBody(
                                    event = event,
                                    character = character,
                                    triggeredEventIds = triggeredEventIds,
                                    resolvedNarrativeText = resolvedNarrativeText,
                                    revealedCharCount = revealedCharCount,
                                    onCompleteTypewriter = onCompleteTypewriter,
                                    flavor = flavor,
                                    holiday = holiday,
                                    countryCode = character.countryCode,
                                    category = category,
                                    lockedChoiceRequirements = lockedChoiceRequirements,
                                    showFirstEventCoachMark = allowCoachJua,
                                    onDismissFirstEventCoachMark = onDismissFirstEventCoachMark,
                                    onSkipGuidedTour = onSkipGuidedTour,
                                    maxChoicesHeight = when {
                                        isLargeScale -> (maxAvailableHeight * 0.38f).coerceIn(170.dp, 260.dp)
                                        isDenseFourChoice -> (maxAvailableHeight * 0.58f).coerceAtLeast(240.dp)
                                        else -> (maxAvailableHeight * 0.46f).coerceAtLeast(220.dp)
                                    },
                                    feedbackContext = context,
                                    feedbackView = view,
                                    onPickChoice = { picked ->
                                        revealedCharCount = resolvedNarrativeText.length
                                        originalPickedChoice = picked
                                        val materialized = EventOutcomeResolver.materializeChoice(picked, character)
                                        if (instantResolve) {
                                            // One-tap flow: commit immediately; the outcome is surfaced as a
                                            // transient banner instead of a separate Result screen + Continue.
                                            if (!continueLocked) {
                                                continueLocked = true
                                                onChoiceSelected(materialized)
                                            }
                                        } else {
                                            selectedChoice = materialized
                                        }
                                    }
                                )
                            } else {
                                val resolvedOutcomeLabel = remember(choiceOutcome.label, character, event, flavor, holiday) {
                                    FlavorInterpolator.interpolate(choiceOutcome.label, character, event, flavor, holiday)
                                }
                                val resolvedResultText = remember(choiceOutcome.resultText, character, event, flavor, holiday) {
                                    FlavorInterpolator.interpolate(choiceOutcome.resultText, character, event, flavor, holiday)
                                }
                                StorySceneResultBody(
                                    eventId = event.id,
                                    choice = choiceOutcome,
                                    resolvedChoiceLabel = resolvedOutcomeLabel,
                                    resolvedResultText = resolvedResultText,
                                    countryCode = character.countryCode,
                                    continueEnabled = !continueLocked,
                                    hasWeightedOutcomes = (originalPickedChoice?.outcomes?.size ?: 0) >= 2,
                                    canRerollOutcome = canRerollOutcome && onRequestOutcomeReroll != null,
                                    outcomeRerollMessage = outcomeRerollMessage,
                                    onRequestOutcomeReroll = { onRequestOutcomeReroll?.invoke() },
                                    onContinue = {
                                        if (!continueLocked) {
                                            continueLocked = true
                                            onChoiceSelected(choiceOutcome)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                if (previousOutcome != null) {
                    OutcomeBanner(
                        notice = previousOutcome,
                        onDismiss = { onPreviousOutcomeDismissed(previousOutcome.id) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 12.dp, end = 12.dp)
                            .widthIn(max = 520.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveSpeaker(
    event: LifeEvent,
    character: Character,
    npcSpeaker: ResolvedNpcSpeaker?,
    playerAvatarConfig: AvatarConfig,
    playerAge: Int,
    playerExpression: Expression,
    selectedChoice: EventChoice?
): ResolvedSpeaker {
    if (npcSpeaker != null) {
        val npcExpression = if (selectedChoice != null) {
            val relDelta = npcSpeaker.relationshipLevel + (
                selectedChoice.relationshipEffect +
                    selectedChoice.familyRelationshipEffect +
                    selectedChoice.spouseRelationshipEffect +
                    selectedChoice.childRelationshipEffect +
                    selectedChoice.siblingRelationshipEffect
                )
            val happinessDelta = selectedChoice.statEffects["happiness"] ?: 0
            when {
                happinessDelta <= -6 || relDelta < npcSpeaker.relationshipLevel -> Expression.SAD
                happinessDelta >= 5 || relDelta > npcSpeaker.relationshipLevel -> Expression.HAPPY
                else -> npcSpeaker.expression
            }
        } else {
            npcSpeaker.expression
        }
        return ResolvedSpeaker(
            config = npcSpeaker.config,
            age = npcSpeaker.age,
            expression = npcExpression,
            name = npcSpeaker.name,
            relationLabel = stringResource(speakerRelationLabelRes(npcSpeaker)),
            isPlayer = false,
            seed = npcSpeaker.seed
        )
    }

    val resolvedExpression = if (selectedChoice != null) {
        val rawHappiness = selectedChoice.statEffects["happiness"] ?: 0
        val rawMoney = selectedChoice.statEffects["money"] ?: 0
        val rawHealth = selectedChoice.statEffects["health"] ?: 0
        val effectiveHappiness = when {
            rawHappiness != 0 -> rawHappiness
            selectedChoice.triggersCrime != null ||
                selectedChoice.triggersExpulsion ||
                selectedChoice.triggersDropout ||
                rawHealth <= -4 ||
                selectedChoice.performanceEffect <= -4 -> -6
            rawHealth >= 4 || selectedChoice.performanceEffect >= 4 || selectedChoice.karmaEffect >= 3 -> 6
            else -> 0
        }
        val outcome = ExpressionResolver.outcomeFromChoiceEffects(effectiveHappiness, rawMoney)
        ExpressionResolver.resolveExpression(character, outcome)
    } else if (playerExpression != Expression.NEUTRAL) {
        playerExpression
    } else {
        ExpressionResolver.expressionForEventPrompt(event)
    }

    return ResolvedSpeaker(
        config = playerAvatarConfig,
        age = playerAge,
        expression = resolvedExpression,
        name = character.name,
        relationLabel = stringResource(R.string.event_speaker_you_badge),
        isPlayer = true,
        seed = "${character.gender.name}-${character.name}"
    )
}

@StringRes
private fun speakerRelationLabelRes(speaker: ResolvedNpcSpeaker): Int {
    speaker.relation?.let { return relationLabelRes(it) }
    return when (speaker.canonicalRole) {
        TargetRoleResolver.ROLE_BOSS -> R.string.relation_boss
        TargetRoleResolver.ROLE_RIVAL -> R.string.relation_rival
        TargetRoleResolver.ROLE_BEST_FRIEND -> R.string.relation_best_friend
        TargetRoleResolver.ROLE_FRIEND -> R.string.relation_friend
        TargetRoleResolver.ROLE_SPOUSE -> R.string.relation_spouse
        TargetRoleResolver.ROLE_PARENT -> R.string.relation_mother
        TargetRoleResolver.ROLE_SIBLING -> R.string.relation_sibling
        TargetRoleResolver.ROLE_CHILD -> R.string.relation_child
        else -> R.string.relation_friend
    }
}

@StringRes
private fun relationLabelRes(relation: RelationType): Int = when (relation) {
    RelationType.MOTHER -> R.string.relation_mother
    RelationType.FATHER -> R.string.relation_father
    RelationType.SIBLING -> R.string.relation_sibling
    RelationType.SPOUSE -> R.string.relation_spouse
    RelationType.CHILD -> R.string.relation_child
    RelationType.GRANDCHILD -> R.string.relation_grandchild
    RelationType.FRIEND -> R.string.relation_friend
    RelationType.BEST_FRIEND -> R.string.relation_best_friend
    RelationType.ENEMY -> R.string.badge_rival
}

@Composable
private fun StorySceneHeroBackdrop(
    sceneSpec: SceneSpec,
    resultZoom: Boolean,
    category: StoryEventCategory,
    backdropHeight: Dp,
    playerAge: Int,
    countryCode: String,
    holiday: HolidayFlavor?,
    speaker: ResolvedSpeaker,
    playerFrameId: String,
    showQueue: Boolean,
    eventQueueIndex: Int,
    eventQueueTotal: Int,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val categoryToneColors = tokens.resolve(category.tone)
    val categoryLabel = holiday?.name ?: stringResource(category.titleRes)
    val speakerCd = if (speaker.isPlayer) {
        stringResource(R.string.event_speaker_you_cd, speaker.name)
    } else {
        stringResource(R.string.event_speaker_npc_cd, speaker.name, speaker.relationLabel)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        StorySceneComposedCanvas(
            spec = sceneSpec,
            resultZoom = resultZoom,
            modifier = Modifier
                .fillMaxWidth()
                .height(backdropHeight)
                .align(Alignment.TopCenter)
        )

        // Top floating category / region / age chips anchored cleanly inside backdrop
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = tokens.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, categoryToneColors.border),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = categoryToneColors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = tokens.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, tokens.hairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CountryFlag(countryCode = countryCode, size = 14.dp)
                        Text(
                            text = countryCode.uppercase(),
                            style = TabularFigures.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = tokens.inkPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = tokens.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, tokens.hairline)
                ) {
                    Text(
                        text = stringResource(R.string.event_age_badge, playerAge),
                        style = TabularFigures.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = tokens.inkPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }

                if (showQueue) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = tokens.positive.container.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, tokens.positive.border)
                    ) {
                        Text(
                            text = "$eventQueueIndex/$eventQueueTotal",
                            style = TabularFigures.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.positive.onContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val isCompactHero = LocalDensity.current.fontScale >= 1.20f
        val portraitOuterSize = if (isCompactHero) 68.dp else 86.dp
        val portraitInnerSize = if (isCompactHero) 60.dp else 76.dp

        // Speaker portrait overlapping the bottom edge of backdrop with relation badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = (backdropHeight - portraitOuterSize / 2).coerceAtLeast(48.dp))
                .padding(horizontal = 16.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = speakerCd
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactHero) 4.dp else 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(portraitOuterSize)
                    .shadow(6.dp, CircleShape, spotColor = categoryToneColors.accent.copy(alpha = 0.25f))
                    .clip(CircleShape)
                    .background(tokens.canvas)
                    .border(3.dp, categoryToneColors.accent, CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = speaker.expression to speaker.name,
                    transitionSpec = {
                        fadeIn(tween(if (reducedMotion) 0 else 150)) togetherWith
                            fadeOut(tween(if (reducedMotion) 0 else 120))
                    },
                    label = "storySpeakerExpressionMorph"
                ) { (animatedExpression, animatedName) ->
                    AvatarImage(
                        config = speaker.config,
                        size = portraitInnerSize,
                        age = speaker.age,
                        expression = animatedExpression,
                        forPlayerCharacter = speaker.isPlayer,
                        hideFromAccessibility = true,
                        seed = speaker.seed.ifEmpty { animatedName },
                        frameId = if (speaker.isPlayer) playerFrameId else null
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Text(
                    text = speaker.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                StatusPill(
                    label = speaker.relationLabel,
                    tone = if (speaker.isPlayer) category.tone else Tone.INFO
                )
            }
        }
    }
}

@Composable
private fun StoryScenePromptBody(
    event: LifeEvent,
    character: Character,
    triggeredEventIds: Set<String>,
    resolvedNarrativeText: String,
    revealedCharCount: Int,
    onCompleteTypewriter: () -> Unit,
    flavor: CountryFlavor,
    holiday: HolidayFlavor?,
    countryCode: String,
    category: StoryEventCategory,
    lockedChoiceRequirements: ImmutableMap<Int, String>,
    showFirstEventCoachMark: Boolean,
    onDismissFirstEventCoachMark: () -> Unit,
    onSkipGuidedTour: () -> Unit,
    maxChoicesHeight: Dp,
    feedbackContext: Context,
    feedbackView: View,
    onPickChoice: (EventChoice) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val categoryToneColors = tokens.resolve(category.tone)
    val isRevealing = revealedCharCount < resolvedNarrativeText.length
    val visibleText = if (isRevealing) {
        resolvedNarrativeText.take(revealedCharCount)
    } else {
        resolvedNarrativeText
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .semantics { isTraversalGroup = true }
    ) {
        // Scrollable narrative text above the sticky choices stack
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = isRevealing,
                    onClick = onCompleteTypewriter
                )
                .semantics(mergeDescendants = true) {
                    traversalIndex = 0f
                    contentDescription = resolvedNarrativeText
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showFirstEventCoachMark) {
                    GuidedTourCoachCard(
                        step = GuidedTourStep.FIRST_EVENT,
                        onAdvance = onDismissFirstEventCoachMark,
                        onSkipTour = onSkipGuidedTour
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surface,
                    border = BorderStroke(1.dp, tokens.hairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.18f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(categoryToneColors.accent)
                        )
                        Text(
                            text = visibleText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.event_tap_to_reveal),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkTertiary,
                            modifier = Modifier.alpha(if (isRevealing) 1f else 0f)
                        )
                    }
                }
                if (ContentSafetyCatalog.requiresSelfHarmSupport(event)) {
                    SelfHarmSupportCard(
                        onOpenHelpline = {
                            runCatching {
                                feedbackContext.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(ContentSafetyCatalog.HELPLINE_URL))
                                )
                            }
                        }
                    )
                }
            }
            val scrollFadeBrush = remember(tokens.canvas) {
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, tokens.canvas.copy(alpha = 0.92f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.BottomCenter)
                    .background(scrollFadeBrush)
            )
        }

        // Sticky bottom choices stack
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxChoicesHeight)
                .semantics {
                    isTraversalGroup = true
                    traversalIndex = 1f
                },
            color = tokens.surfaceElevated,
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                val compactChoices = event.choices.size >= 4 && LocalDensity.current.fontScale >= 1.20f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 14.dp,
                            vertical = if (compactChoices) 6.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (compactChoices) 5.dp else 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.event_choose_prompt),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkSecondary,
                        modifier = Modifier.semantics { heading() }
                    )

                    event.choices.forEachIndexed { index, choice ->
                        val explicitLock = lockedChoiceRequirements[index]
                        val schemaFailure = remember(choice, character, triggeredEventIds) {
                            EventConditionEngine.evaluateChoiceRequirements(choice, character, triggeredEventIds)
                        }
                        val autoLockText = schemaFailure?.let { formatChoiceRequirementLock(it, countryCode) }
                        val oddsSummary = remember(choice, character) {
                            EventOutcomeResolver.computeOddsSummary(choice, character)
                        }
                        StoryChoiceCard(
                            index = index,
                            choice = choice,
                            character = character,
                            event = event,
                            flavor = flavor,
                            holiday = holiday,
                            countryCode = countryCode,
                            category = category,
                            lockedRequirement = explicitLock ?: autoLockText,
                            oddsSummary = oddsSummary,
                            feedbackContext = feedbackContext,
                            feedbackView = feedbackView,
                            compactMode = compactChoices,
                            onSelected = { onPickChoice(choice) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryChoiceCard(
    index: Int,
    choice: EventChoice,
    character: Character,
    event: LifeEvent,
    flavor: CountryFlavor,
    holiday: HolidayFlavor?,
    countryCode: String,
    category: StoryEventCategory,
    lockedRequirement: String?,
    oddsSummary: ChoiceOddsSummary?,
    feedbackContext: Context,
    feedbackView: View,
    onSelected: () -> Unit,
    compactMode: Boolean = false
) {
    val categoryTone = category.tone
    val choiceType = remember(choice, event.tags, category) {
        resolveChoiceTypeIconKind(choice, event.tags, category)
    }
    val tokens = MaishaKitTheme.tokens
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val isLocked = lockedRequirement != null
    val resolvedLabel = remember(choice.label, character, event, flavor, holiday) {
        FlavorInterpolator.interpolate(choice.label, character, event, flavor, holiday)
    }
    val riskLevel = remember(choice) { resolveChoiceRiskLevel(choice) }
    val riskLabel = riskLabelText(riskLevel)
    val isGamble = remember(choice) { isGambleChoice(choice) }
    val moneyDelta = choice.statEffects["money"] ?: 0
    val statHints = remember(choice) { buildNonMoneyChoiceStatHints(choice) }

    val cardTone = when {
        isLocked -> Tone.MUTED
        riskLevel == ActivityRiskLevel.UNDERWORLD || riskLevel == ActivityRiskLevel.HIGH -> Tone.DANGER
        riskLevel == ActivityRiskLevel.MODERATE -> Tone.WARNING
        categoryTone != Tone.NEUTRAL -> categoryTone
        else -> Tone.BRAND
    }
    val badgeColors = tokens.resolve(if (isLocked) Tone.MUTED else cardTone)

    val oddsLabel = oddsSummary?.let { oddsTierLabel(it.tier) }
    val outcomeCd = when {
        oddsLabel != null -> stringResource(R.string.event_odds_cd_fmt, oddsLabel)
        isGamble -> stringResource(R.string.event_outcome_unknown_cd)
        else -> buildOutcomeSummaryForTalkBack(moneyDelta, statHints, countryCode)
    }
    val accessibilityDescription = if (isLocked) {
        stringResource(
            R.string.event_choice_locked_cd_fmt,
            index + 1,
            resolvedLabel,
            riskLabel,
            lockedRequirement ?: ""
        )
    } else {
        stringResource(
            R.string.event_choice_unlocked_cd_fmt,
            index + 1,
            resolvedLabel,
            riskLabel,
            outcomeCd
        )
    }

    LedgeCard(
        modifier = Modifier
            .staggeredEntrance(index = index, triggerKey = "${event.id}:$index")
            .semantics { traversalIndex = 2f + index },
        variant = if (isLocked) LedgeCardVariant.SUNKEN else LedgeCardVariant.RAISED,
        tone = if (isLocked) Tone.MUTED else Tone.NEUTRAL,
        hasLedge = !isLocked,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(
            horizontal = if (compactMode) 10.dp else 12.dp,
            vertical = if (compactMode) 6.dp else 9.dp
        ),
        enabled = !isLocked,
        contentDescription = accessibilityDescription,
        onClick = {
            if (!isLocked) {
                feedbackManager?.playCue(feedbackContext, feedbackCueForChoiceOutcome(choice), feedbackView)
                onSelected()
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compactMode) 24.dp else 28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColors.container)
                        .border(1.dp, badgeColors.border, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLocked) {
                        Icon(
                            imageVector = AppIcons.Lock,
                            contentDescription = null,
                            tint = tokens.inkTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = TabularFigures.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = badgeColors.onContainer
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(if (compactMode) 18.dp else 20.dp)
                        .clip(CircleShape)
                        .background(badgeColors.container.copy(alpha = 0.72f))
                        .testTag("choice_type_icon_${index}_${choiceType.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = choiceType.icon,
                        contentDescription = null,
                        tint = if (isLocked) tokens.inkTertiary else badgeColors.onContainer,
                        modifier = Modifier.size(if (compactMode) 11.dp else 13.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compactMode) 3.dp else 5.dp)
            ) {
                Text(
                    text = resolvedLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLocked) tokens.inkTertiary else tokens.inkPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(if (compactMode) 4.dp else 6.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactMode) 3.dp else 4.dp)
                ) {
                    if (lockedRequirement != null) {
                        StatusPill(
                            label = lockedRequirement,
                            tone = Tone.MUTED,
                            leadingIcon = AppIcons.Lock
                        )
                    }
                    RiskChip(riskLevel = riskLevel)
                    if (!isLocked) {
                        if (oddsSummary != null && oddsLabel != null) {
                            StatusPill(
                                label = oddsLabel,
                                tone = oddsTierTone(oddsSummary.tier),
                                leadingIcon = oddsTierIcon(oddsSummary.tier)
                            )
                        } else if (isGamble) {
                            StatusPill(
                                label = stringResource(R.string.event_outcome_unknown),
                                tone = Tone.WARNING,
                                leadingIcon = AppIcons.QuestionMark
                            )
                        } else {
                            if (moneyDelta != 0) {
                                ProfitOutcomePill(delta = moneyDelta, countryCode = countryCode)
                            }
                            statHints.forEach { hint ->
                                ChoiceStatChip(hint = hint)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfitOutcomePill(
    delta: Int,
    countryCode: String,
    displayValue: Int = delta
) {
    val tone = if (delta >= 0) Tone.POSITIVE else Tone.DANGER
    val formatted = formatMoney(abs(displayValue), countryCode)
    val signed = if (delta >= 0) "+$formatted" else "-$formatted"
    StatusPill(
        label = signed,
        tone = tone,
        leadingIcon = AppIcons.Money
    )
}

@Composable
private fun ChoiceStatChip(
    hint: ChoiceStatHint,
    displayDelta: Int = hint.delta
) {
    val tokens = MaishaKitTheme.tokens
    val isPositive = hint.delta >= 0
    val toneColors = tokens.resolve(if (isPositive) Tone.POSITIVE else Tone.DANGER)
    val signedText = if (hint.delta > 0) "+${abs(displayDelta)}" else "-${abs(displayDelta)}"

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(toneColors.container)
            .border(1.dp, toneColors.border, RoundedCornerShape(99.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (hint.delta != 0) {
            Icon(
                imageVector = if (isPositive) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(10.dp)
            )
        }
        MaishaStatIcon(type = hint.type, size = 11.dp)
        Text(
            text = signedText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = toneColors.onContainer,
            maxLines = 1
        )
    }
}

private fun resolveChoiceResultTone(choice: EventChoice): Tone {
    val moneyDelta = choice.statEffects["money"] ?: 0
    val happinessDelta = choice.statEffects["happiness"] ?: 0
    val healthDelta = choice.statEffects["health"] ?: 0
    return when {
        moneyDelta > 0 || happinessDelta >= 4 || healthDelta >= 4 || choice.performanceEffect >= 4 -> Tone.POSITIVE
        moneyDelta < 0 || happinessDelta <= -4 || healthDelta <= -4 || choice.triggersCrime != null || choice.triggersExpulsion -> Tone.DANGER
        else -> Tone.WARM
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorySceneResultBody(
    eventId: String,
    choice: EventChoice,
    resolvedChoiceLabel: String,
    resolvedResultText: String,
    countryCode: String,
    continueEnabled: Boolean,
    hasWeightedOutcomes: Boolean = false,
    canRerollOutcome: Boolean = false,
    outcomeRerollMessage: String? = null,
    onRequestOutcomeReroll: () -> Unit = {},
    onContinue: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val moneyDelta = choice.statEffects["money"] ?: 0
    val statHints = remember(choice) { buildNonMoneyChoiceStatHints(choice) }
    val resultTone = remember(choice) { resolveChoiceResultTone(choice) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .semantics { isTraversalGroup = true }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LedgeCard(
                variant = LedgeCardVariant.RAISED,
                tone = resultTone,
                hasLedge = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.semantics { traversalIndex = 0f }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = stringResource(R.string.event_result_title),
                            tone = resultTone,
                            leadingIcon = AppIcons.Sunrise
                        )
                    }

                    Text(
                        text = stringResource(R.string.event_result_chosen_fmt, resolvedChoiceLabel),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )

                    Text(
                        text = resolvedResultText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = tokens.inkPrimary
                    )

                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)

                    if (moneyDelta == 0 && statHints.isEmpty() && choice.skillXp.isEmpty() && choice.schedules.isEmpty()) {
                        StatusPill(
                            label = stringResource(R.string.event_no_stat_change),
                            tone = Tone.NEUTRAL
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (moneyDelta != 0) {
                                RollingResultMoneyChip(
                                    eventId = eventId,
                                    targetDelta = moneyDelta,
                                    countryCode = countryCode
                                )
                            }
                            statHints.forEachIndexed { idx, hint ->
                                RollingResultStatChip(
                                    eventId = eventId,
                                    hint = hint,
                                    index = idx + if (moneyDelta != 0) 1 else 0
                                )
                            }
                            choice.skillXp.forEach { (skillKey, xp) ->
                                if (xp > 0) {
                                    val skillLabel = skillDisplayName(skillKey)
                                    StatusPill(
                                        label = stringResource(R.string.event_skill_xp_fmt, xp, skillLabel),
                                        tone = Tone.BRAND,
                                        leadingIcon = AppIcons.SkillCraft
                                    )
                                }
                            }
                            if (choice.schedules.isNotEmpty()) {
                                StatusPill(
                                    label = stringResource(R.string.event_consequence_pending),
                                    tone = Tone.WARM,
                                    leadingIcon = AppIcons.Timeline
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { traversalIndex = 1f },
            color = tokens.surfaceElevated,
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                outcomeRerollMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.brand.accent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (canRerollOutcome) {
                    LedgeButton(
                        text = stringResource(
                            if (hasWeightedOutcomes) {
                                R.string.btn_reroll_outcome_ad
                            } else {
                                R.string.btn_rewind_choice_ad
                            }
                        ),
                        onClick = onRequestOutcomeReroll,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.MEDIUM,
                        tone = Tone.INFO,
                        leadingIcon = AppIcons.Sunrise,
                        fillMaxWidth = true,
                        modifier = Modifier.testTag("story_reroll_outcome_btn")
                    )
                }
                LedgeButton(
                    text = stringResource(R.string.btn_continue),
                    onClick = onContinue,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.LARGE,
                    leadingIcon = AppIcons.Sunrise,
                    fillMaxWidth = true,
                    enabled = continueEnabled
                )
                }
            }
        }
    }
}

@Composable
private fun RollingResultMoneyChip(
    eventId: String,
    targetDelta: Int,
    countryCode: String
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember(eventId, targetDelta, reducedMotion) {
        Animatable(if (reducedMotion) targetDelta.toFloat() else 0f)
    }
    LaunchedEffect(eventId, targetDelta, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(targetDelta.toFloat())
        } else {
            anim.animateTo(
                targetValue = targetDelta.toFloat(),
                animationSpec = tween(durationMillis = RESULT_ROLL_DURATION_MS, easing = FastOutSlowInEasing)
            )
        }
    }
    ProfitOutcomePill(
        delta = targetDelta,
        countryCode = countryCode,
        displayValue = anim.value.roundToInt()
    )
}

@Composable
private fun RollingResultStatChip(
    eventId: String,
    hint: ChoiceStatHint,
    index: Int
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember(eventId, hint.type, hint.delta, reducedMotion) {
        Animatable(if (reducedMotion) hint.delta.toFloat() else 0f)
    }
    LaunchedEffect(eventId, hint.type, hint.delta, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(hint.delta.toFloat())
        } else {
            delay((index * RESULT_STAGGER_MS).toLong())
            anim.animateTo(
                targetValue = hint.delta.toFloat(),
                animationSpec = tween(durationMillis = RESULT_ROLL_DURATION_MS, easing = FastOutSlowInEasing)
            )
        }
    }
    ChoiceStatChip(
        hint = hint,
        displayDelta = anim.value.roundToInt()
    )
}

@Composable
private fun oddsTierLabel(tier: OddsTier): String = when (tier) {
    OddsTier.SAFE -> stringResource(R.string.event_odds_safe)
    OddsTier.RISKY -> stringResource(R.string.event_odds_risky)
    OddsTier.LONG_SHOT -> stringResource(R.string.event_odds_long_shot)
}

private fun oddsTierTone(tier: OddsTier): Tone = when (tier) {
    OddsTier.SAFE -> Tone.POSITIVE
    OddsTier.RISKY -> Tone.WARNING
    OddsTier.LONG_SHOT -> Tone.DANGER
}

private fun oddsTierIcon(tier: OddsTier) = when (tier) {
    OddsTier.SAFE -> AppIcons.Peaceful
    OddsTier.RISKY -> AppIcons.QuestionMark
    OddsTier.LONG_SHOT -> AppIcons.UnderworldHeat
}

@Composable
private fun skillDisplayName(rawKey: String): String = when (
    SkillType.entries.firstOrNull { it.name.equals(rawKey.trim(), ignoreCase = true) }
) {
    SkillType.GUITAR -> stringResource(R.string.skill_guitar)
    SkillType.COOKING -> stringResource(R.string.skill_cooking)
    SkillType.MARTIAL_ARTS -> stringResource(R.string.skill_martial_arts)
    SkillType.PROGRAMMING -> stringResource(R.string.skill_programming)
    SkillType.WRITING -> stringResource(R.string.skill_writing)
    null -> rawKey.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun assetDisplayName(assetType: AssetType): String = when (assetType) {
    AssetType.HOUSE -> stringResource(R.string.asset_short_house)
    AssetType.CAR -> stringResource(R.string.asset_short_car)
    AssetType.MOTORBIKE -> stringResource(R.string.asset_short_motorbike)
    AssetType.BOAT -> stringResource(R.string.asset_short_boat)
    AssetType.PRIVATE_JET -> stringResource(R.string.asset_short_private_jet)
    AssetType.LAND -> stringResource(R.string.asset_short_land)
    AssetType.HEIRLOOM -> stringResource(R.string.asset_short_heirloom)
}

@Composable
private fun relationDisplayName(role: String): String = when (role.lowercase()) {
    "spouse", "married" -> stringResource(R.string.relation_spouse)
    "parent" -> stringResource(R.string.relation_mother)
    "child" -> stringResource(R.string.relation_child)
    "sibling" -> stringResource(R.string.relation_sibling)
    "bestfriend", "best_friend" -> stringResource(R.string.relation_best_friend)
    "friend" -> stringResource(R.string.relation_friend)
    "boss" -> stringResource(R.string.relation_boss)
    "rival", "enemy" -> stringResource(R.string.relation_rival)
    "pet" -> stringResource(R.string.relation_pet)
    else -> role.lowercase().replaceFirstChar { it.uppercase() }
}

@Composable
private fun formatChoiceRequirementLock(
    failure: ChoiceRequirementFailure,
    countryCode: String
): String {
    if (!failure.requiresEventId.isNullOrBlank()) {
        return stringResource(R.string.event_req_past_event)
    }
    val cond = failure.condition ?: return stringResource(R.string.event_req_past_choice)
    return when (cond) {
        is ParsedCondition.Skill -> {
            val label = skillDisplayName(cond.skillType.name)
            if (cond.negated) {
                stringResource(R.string.event_req_must_not_have_fmt, label)
            } else {
                val targetLevel = if (cond.operator == ConditionOperator.GT) cond.threshold + 1 else cond.threshold
                stringResource(R.string.event_req_needs_level_fmt, label, targetLevel)
            }
        }
        is ParsedCondition.Trait -> {
            val label = TraitUiHelper.traitDisplayName(cond.traitId)
            if (cond.negated) {
                stringResource(R.string.event_req_must_not_have_fmt, label)
            } else {
                stringResource(R.string.event_req_needs_fmt, label)
            }
        }
        is ParsedCondition.Stat -> {
            val statLabel = when (cond.statName) {
                "health" -> stringResource(R.string.stat_health)
                "happiness" -> stringResource(R.string.stat_happiness)
                "smarts" -> stringResource(R.string.stat_smarts)
                "looks" -> stringResource(R.string.stat_looks)
                "karma" -> stringResource(R.string.stat_karma)
                else -> stringResource(R.string.stat_money)
            }
            if (cond.statName == "money") {
                val formatted = formatMoney(abs(failure.scaledAmount ?: cond.threshold), countryCode)
                stringResource(R.string.event_req_cash_min_fmt, formatted)
            } else if (!cond.negated && (cond.operator == ConditionOperator.LT || cond.operator == ConditionOperator.LTE)) {
                val cap = if (cond.operator == ConditionOperator.LTE) cond.threshold + 1 else cond.threshold
                stringResource(R.string.event_req_stat_max_fmt, statLabel, cap)
            } else {
                val req = if (cond.operator == ConditionOperator.GT) cond.threshold + 1 else cond.threshold
                stringResource(R.string.event_req_needs_stat_fmt, statLabel, req)
            }
        }
        is ParsedCondition.Cash -> {
            val formatted = formatMoney(abs(failure.scaledAmount ?: cond.thresholdKenya), countryCode)
            if (!cond.negated && (cond.operator == ConditionOperator.LT || cond.operator == ConditionOperator.LTE)) {
                stringResource(R.string.event_req_cash_max_fmt, formatted)
            } else {
                stringResource(R.string.event_req_cash_min_fmt, formatted)
            }
        }
        is ParsedCondition.Asset -> {
            val assetLabel = assetDisplayName(cond.assetType)
            if (cond.negated) {
                stringResource(R.string.event_req_must_not_have_fmt, assetLabel)
            } else {
                stringResource(R.string.event_req_needs_fmt, assetLabel)
            }
        }
        is ParsedCondition.Relation -> {
            val relLabel = relationDisplayName(cond.role)
            if (cond.negated) {
                stringResource(R.string.event_req_must_not_have_fmt, relLabel)
            } else {
                stringResource(R.string.event_req_needs_fmt, relLabel)
            }
        }
        is ParsedCondition.Flag -> stringResource(R.string.event_req_past_choice)
        is ParsedCondition.Age -> if (!cond.negated && (cond.operator == ConditionOperator.LT || cond.operator == ConditionOperator.LTE)) {
            val cap = if (cond.operator == ConditionOperator.LTE) cond.threshold + 1 else cond.threshold
            stringResource(R.string.event_req_age_max_fmt, cap)
        } else {
            val min = if (cond.operator == ConditionOperator.GT) cond.threshold + 1 else cond.threshold
            stringResource(R.string.event_req_age_min_fmt, min)
        }
        is ParsedCondition.Country -> stringResource(
            R.string.event_req_country_fmt,
            CountryCatalog.getCountry(cond.countryCode).displayName
        )
    }
}

@Composable
private fun riskLabelText(riskLevel: ActivityRiskLevel): String = when (riskLevel) {
    ActivityRiskLevel.SAFE -> stringResource(R.string.kit_risk_safe)
    ActivityRiskLevel.LOW -> stringResource(R.string.kit_risk_low)
    ActivityRiskLevel.MODERATE -> stringResource(R.string.kit_risk_moderate)
    ActivityRiskLevel.HIGH -> stringResource(R.string.kit_risk_high)
    ActivityRiskLevel.UNDERWORLD -> stringResource(R.string.kit_risk_underworld)
}

@Composable
private fun buildOutcomeSummaryForTalkBack(
    moneyDelta: Int,
    statHints: List<ChoiceStatHint>,
    countryCode: String
): String {
    val parts = mutableListOf<String>()
    if (moneyDelta != 0) {
        val formatted = formatMoney(abs(moneyDelta), countryCode)
        val sign = if (moneyDelta > 0) "+" else "-"
        parts += "$sign$formatted"
    }
    for (hint in statHints) {
        val statName = when (hint.type) {
            StatType.HEALTH -> stringResource(R.string.stat_health)
            StatType.HAPPINESS -> stringResource(R.string.stat_happiness)
            StatType.SMARTS -> stringResource(R.string.stat_smarts)
            StatType.LOOKS -> stringResource(R.string.stat_looks)
            StatType.KARMA -> stringResource(R.string.stat_karma)
            StatType.RELATIONSHIP -> stringResource(R.string.stat_relationship)
            StatType.PERFORMANCE -> stringResource(R.string.stat_performance)
            StatType.CONDITION -> stringResource(R.string.stat_condition)
            StatType.FOLLOWERS -> stringResource(R.string.stat_followers)
            else -> ""
        }
        val sign = if (hint.delta > 0) "+" else ""
        if (statName.isNotEmpty()) {
            parts += "$sign${hint.delta} $statName"
        }
    }
    return parts.joinToString(", ")
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "StoryScene — finance & locked")
@Composable
private fun SelfHarmSupportCard(
    onOpenHelpline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val supportCd = stringResource(R.string.event_need_support_cd)
    LedgeCard(
        modifier = modifier.semantics { traversalIndex = 0.5f },
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = false,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Health,
                    contentDescription = null,
                    tint = tokens.info.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.event_need_support_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.info.onContainer
                )
            }
            Text(
                text = stringResource(R.string.event_need_support_body),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkPrimary
            )
            LedgeButton(
                text = stringResource(R.string.event_need_support_cta),
                onClick = onOpenHelpline,
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.SMALL,
                leadingIcon = AppIcons.Health,
                fillMaxWidth = true,
                contentDescription = supportCd
            )
        }
    }
}

@Composable
private fun StoryScenePreview() {
    val event = LifeEvent(
        id = "preview_story_scene",
        minAge = 18,
        maxAge = 80,
        text = "Your landlord announces an unexpected renovation surcharge and gives you until Friday to respond. " +
            "Neighbors are split between pooling legal fees, negotiating directly at the community hall, or " +
            "betting your emergency reserve on an unlicensed speculative syndicate tip.",
        choices = listOf(
            EventChoice(
                label = "Negotiate direct payment terms",
                resultText = "You stayed calm and secured a staggered three-month plan.",
                statEffects = mapOf("money" to -2500, "happiness" to -2, "smarts" to 3)
            ),
            EventChoice(
                label = "Take a chance and bet reserve funds",
                resultText = "The gamble went sideways fast.",
                statEffects = mapOf("happiness" to -8, "money" to -12000)
            ),
            EventChoice(
                label = "Charm the property board",
                resultText = "They waived the fee entirely.",
                statEffects = mapOf("happiness" to 6, "money" to 1500)
            ),
            EventChoice(
                label = "Organize tenant union buyout",
                resultText = "Your flatmates applaud your leadership.",
                statEffects = mapOf("happiness" to 5, "smarts" to 4),
                familyRelationshipEffect = 6
            )
        ),
        tags = listOf("finance")
    )
    val character = Character(
        name = "Amina",
        age = 32,
        gender = Gender.FEMALE,
        stats = Stats(happiness = 65),
        birthYear = 1994,
        countryCode = "KE",
        avatarConfig = AvatarConfig.DEFAULT.copy(skinTone = 4, hairStyle = 2)
    )
    MaishaTheme {
        EventDialogStyled(
            event = event,
            character = character,
            playerAvatarConfig = character.avatarConfig,
            playerAge = character.age,
            playerExpression = Expression.NEUTRAL,
            eventQueueIndex = 1,
            eventQueueTotal = 2,
            lockedChoiceRequirements = mapOf(2 to stringResource(R.string.event_fixture_req_smooth_talker)),
            onChoiceSelected = {}
        )
    }
}
