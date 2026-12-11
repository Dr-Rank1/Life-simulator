// app/src/main/java/com/maisha/game/ui/components/EventDialogStyled.kt
package com.maisha.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.FlavorInterpolator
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
import com.maisha.game.data.model.Stats
import com.maisha.game.feedback.HapticType
import com.maisha.game.feedback.SoundEffect
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.avatar.EventNpcResolver
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.AccentPink
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.CoralNegative
import com.maisha.game.ui.theme.CreamBg
import com.maisha.game.ui.theme.CreamMuted
import com.maisha.game.ui.theme.GoldAccent
import com.maisha.game.ui.theme.Hairline
import com.maisha.game.ui.theme.InkPrimary
import com.maisha.game.ui.theme.InkSecondary
import com.maisha.game.ui.theme.LifeGreen
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.OutlineInk

import com.maisha.game.ui.theme.PaperWhite
import com.maisha.game.ui.theme.StatHappiness
import com.maisha.game.ui.theme.StatHealth
import com.maisha.game.ui.theme.StatMoney
import com.maisha.game.ui.theme.StatRelationship
import com.maisha.game.ui.theme.StatSmarts
import com.maisha.game.ui.theme.TealLight
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val CHOICE_FLASH_MS = 140L
private const val CHOICE_STAGGER_MS = 55L

private enum class EventTone { POSITIVE, NEGATIVE, HOLIDAY, NEUTRAL }

private data class EventCategoryVisual(
    val titleRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val artworkRes: String
)

private data class ChoiceStatHint(
    val type: StatType,
    val delta: Int,
    val label: String
)

@Composable
@Suppress("UNUSED_PARAMETER")
fun EventDialogStyled(
    event: LifeEvent,
    character: Character,
    playerAvatarConfig: AvatarConfig,
    playerAge: Int,
    playerExpression: Expression = Expression.NEUTRAL,
    eventQueueIndex: Int = 1,
    eventQueueTotal: Int = 1,
    onChoiceSelected: (EventChoice) -> Unit
) {
    var visible by remember(event.id) { mutableStateOf(false) }
    var selectionLocked by remember(event.id) { mutableStateOf(false) }
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()

    LaunchedEffect(event.id) {
        visible = true
        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
    }

    val flavor = remember(character.countryCode) { CountryCatalog.flavorFor(character.countryCode) }
    val holiday = remember(event.tags, flavor) {
        if (FlavorInterpolator.HOLIDAY_TAG in event.tags.map { it.lowercase() }) {
            flavor.notableHolidays.randomOrNull()
        } else null
    }
    val npc = remember(event.id, character) { EventNpcResolver.resolveNpc(character, event) }
    val resolvedNarrativeText = remember(event.text, flavor, holiday) {
        FlavorInterpolator.interpolate(event.text, flavor, holiday)
    }
    val category = remember(event.tags) { categoryVisualFor(event) }
    val tone = remember(event.tags) { toneFor(event) }
    val accentBarColor = remember(tone, category) { accentColorFor(tone, category) }
    val useLightweightScrim = LocalPerformanceTier.current == PerformanceTier.LOW

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color(0xFF0F172A).copy(alpha = if (useLightweightScrim) 0.72f else 0.48f)
                )
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = if (useLightweightScrim) {
                    fadeIn(animationSpec = tween(140))
                } else {
                    scaleIn(
                        initialScale = 0.88f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(animationSpec = tween(240))
                }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .heightIn(max = 640.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = lerp(com.maisha.game.ui.theme.SlateNavyCard, category.accent, 0.04f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, category.accent.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        EventDialogHeroHeader(
                            category = category,
                            tone = tone,
                            playerAge = playerAge,
                            countryCode = character.countryCode,
                            holiday = holiday,
                            npc = npc,
                            showQueue = eventQueueTotal > 1,
                            eventQueueIndex = eventQueueIndex,
                            eventQueueTotal = eventQueueTotal
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                        ) {
                            EventNarrativePanel(
                                text = resolvedNarrativeText,
                                accentBarColor = accentBarColor
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                event.choices.forEachIndexed { index, choice ->
                                    EventChoiceCard(
                                        index = index + 1,
                                        choice = choice,
                                        flavor = flavor,
                                        holiday = holiday,
                                        countryCode = character.countryCode,
                                        accent = category.accent,
                                        enabled = !selectionLocked,
                                        staggerIndex = index,
                                        eventId = event.id,
                                        onSelectStart = {
                                            selectionLocked = true
                                        },
                                        onClick = { onChoiceSelected(choice) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventDialogHeroHeader(
    category: EventCategoryVisual,
    tone: EventTone,
    playerAge: Int,
    countryCode: String,
    holiday: HolidayFlavor?,
    npc: Person?,
    showQueue: Boolean,
    eventQueueIndex: Int,
    eventQueueTotal: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(lerp(com.maisha.game.ui.theme.SlateNavyCard, category.accent, 0.10f))
    ) {
        FadingCardArtwork(
            drawableName = category.artworkRes,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = 132.dp, height = 104.dp),
            maxAlpha = 0.24f,
            scale = 1.15f
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (npc != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(category.accent.copy(alpha = 0.16f))
                                .border(1.5.dp, category.accent.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AvatarImage(
                                config = npc.avatarConfig,
                                size = 38.dp,
                                age = npc.age,
                                expression = ExpressionResolver.resolvePersonExpression(npc),
                                seed = npc.id
                            )
                        }
                        Column {
                            Text(
                                text = npc.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.maisha.game.ui.theme.OffWhitePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = relationLabel(npc.relation).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = category.accent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(category.accent.copy(alpha = 0.16f))
                                .border(1.dp, category.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            MaishaIcon(
                                icon = category.icon,
                                size = 20.dp,
                                tint = category.accent
                            )
                        }
                        Column {
                            Text(
                                text = if (holiday != null) holiday.name.uppercase() else stringResource(category.titleRes).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = category.accent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 11.sp
                            )
                            Text(
                                text = stringResource(R.string.event_dialog_subtitle),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.maisha.game.ui.theme.OffWhitePrimary
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(category.accent.copy(alpha = 0.12f))
                            .border(1.dp, category.accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = countryCode.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = category.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.maisha.game.ui.theme.SlateNavyMuted)
                            .border(1.dp, com.maisha.game.ui.theme.HairlineBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.event_age_badge, playerAge),
                            style = com.maisha.game.ui.theme.TabularFigures.copy(
                                fontSize = 12.sp,
                                color = com.maisha.game.ui.theme.OffWhitePrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (showQueue) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.event_queue_progress,
                            eventQueueIndex,
                            eventQueueTotal
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = com.maisha.game.ui.theme.SteelSecondary
                    )
                    Text(
                        text = "${((eventQueueIndex.toFloat() / eventQueueTotal) * 100).toInt()}%",
                        style = com.maisha.game.ui.theme.TabularFigures.copy(
                            fontSize = 11.sp,
                            color = com.maisha.game.ui.theme.OffWhitePrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { eventQueueIndex.toFloat() / eventQueueTotal.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = com.maisha.game.ui.theme.EmeraldCash,
                    trackColor = com.maisha.game.ui.theme.SlateNavyMuted
                )
            }
        }
    }
}

private fun relationLabel(relation: RelationType): String = when (relation) {
    RelationType.MOTHER -> "Mother"
    RelationType.FATHER -> "Father"
    RelationType.SIBLING -> "Sibling"
    RelationType.SPOUSE -> "Spouse"
    RelationType.CHILD -> "Child"
    RelationType.GRANDCHILD -> "Grandchild"
    RelationType.FRIEND -> "Friend"
    RelationType.BEST_FRIEND -> "Best Friend"
    RelationType.ENEMY -> "Rival"
}

@Composable
private fun EventAvatarScene(
    config: AvatarConfig,
    age: Int,
    expression: Expression,
    seed: String,
    speakerName: String,
    isPlayer: Boolean,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-12).dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(OutlineInk)
                    .border(3.dp, accent.copy(alpha = 0.65f), CircleShape)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                AvatarImage(
                    config = config,
                    size = 76.dp,
                    age = age,
                    expression = expression,
                    seed = seed
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (isPlayer) {
                    stringResource(R.string.event_speaker_you, speakerName)
                } else {
                    speakerName
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EventNarrativePanel(
    text: String,
    accentBarColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(com.maisha.game.ui.theme.SlateNavyElevated)
            .border(1.dp, com.maisha.game.ui.theme.HairlineBorder, RoundedCornerShape(14.dp))
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 72.dp)
                .background(accentBarColor)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = com.maisha.game.ui.theme.OffWhitePrimary,
                fontSize = 15.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventChoiceCard(
    index: Int,
    choice: EventChoice,
    flavor: CountryFlavor,
    holiday: HolidayFlavor? = null,
    countryCode: String,
    accent: Color,
    enabled: Boolean,
    staggerIndex: Int,
    eventId: String,
    onSelectStart: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current

    var visible by remember(eventId, index) { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var flashing by remember { mutableStateOf(false) }
    var pendingClick by remember { mutableStateOf(false) }

    val resolvedLabel = remember(choice.label, flavor, holiday) {
        FlavorInterpolator.interpolate(choice.label, flavor, holiday)
    }

    LaunchedEffect(eventId, index) {
        delay(staggerIndex * CHOICE_STAGGER_MS)
        visible = true
    }

    val scale by animateFloatAsState(
        targetValue = when {
            !visible -> 0.94f
            pressed || flashing -> 0.97f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "eventChoiceScale"
    )
    val backgroundColor by animateColorAsState(
        targetValue = when {
            flashing -> accent.copy(alpha = 0.22f)
            pressed -> accent.copy(alpha = 0.14f)
            else -> lerp(com.maisha.game.ui.theme.SlateNavyCard, accent, 0.06f)
        },
        animationSpec = tween(90),
        label = "eventChoiceBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            flashing -> accent
            pressed -> accent.copy(alpha = 0.55f)
            else -> accent.copy(alpha = 0.24f)
        },
        animationSpec = tween(90),
        label = "eventChoiceBorder"
    )

    val hints = remember(choice, countryCode) { buildChoiceStatHints(choice, countryCode) }
    val isRisky = remember(choice) {
        val happinessDelta = choice.statEffects["happiness"] ?: 0
        val healthDelta = choice.statEffects["health"] ?: 0
        choice.triggersCrime != null || "crime" in choice.label.lowercase() || "bribe" in choice.label.lowercase() ||
            "steal" in choice.label.lowercase() || "danger" in choice.label.lowercase() || "fight" in choice.label.lowercase() ||
            healthDelta <= -5 || happinessDelta <= -6
    }

    LaunchedEffect(pendingClick) {
        if (pendingClick) {
            flashing = true
            delay(CHOICE_FLASH_MS)
            onClick()
            pendingClick = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .semantics { role = Role.Button }

            .pointerInput(enabled, eventId, index) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null && enabled && !pendingClick) {
                            val moneyDelta = choice.statEffects["money"] ?: 0
                            val happinessDelta = choice.statEffects["happiness"] ?: 0
                            val healthDelta = choice.statEffects["health"] ?: 0
                            val (sound, haptic) = when {
                                moneyDelta > 0 -> SoundEffect.MONEY_GAIN to HapticType.SUCCESS
                                moneyDelta < 0 -> SoundEffect.PURCHASE to HapticType.LIGHT_TAP
                                happinessDelta >= 5 || healthDelta >= 5 -> SoundEffect.EVENT_POSITIVE to HapticType.SUCCESS
                                happinessDelta <= -5 || healthDelta <= -5 || "crime" in choice.label.lowercase() -> SoundEffect.EVENT_NEGATIVE to HapticType.WARNING
                                else -> SoundEffect.BUTTON_TAP to HapticType.LIGHT_TAP
                            }
                            feedbackManager?.playSound(context, sound)
                            feedbackManager?.triggerHaptic(view, haptic)
                            onSelectStart()
                            pendingClick = true
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = index.toString(),
                style = com.maisha.game.ui.theme.TabularFigures.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = resolvedLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = com.maisha.game.ui.theme.OffWhitePrimary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isRisky) {
                    ChoiceRiskChip(label = stringResource(R.string.badge_risk_high))
                }
            }
            if (hints.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    hints.forEach { hint ->
                        ChoiceStatChip(hint = hint)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRiskChip(label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(com.maisha.game.ui.theme.CrimsonDanger.copy(alpha = 0.16f))
            .border(0.5.dp, com.maisha.game.ui.theme.CrimsonDanger.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = AppIcons.UnderworldHeat,
            contentDescription = null,
            tint = com.maisha.game.ui.theme.CrimsonDanger,
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = com.maisha.game.ui.theme.CrimsonDanger,
            fontSize = 9.sp,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
private fun ChoiceStatChip(hint: ChoiceStatHint) {
    val chipColor = hint.type.color()
    val isPositive = hint.delta > 0
    val bg = if (isPositive) com.maisha.game.ui.theme.EmeraldCash.copy(alpha = 0.14f) else com.maisha.game.ui.theme.CrimsonDanger.copy(alpha = 0.14f)
    val fg = if (isPositive) com.maisha.game.ui.theme.EmeraldCash else com.maisha.game.ui.theme.CrimsonDanger

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(0.5.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MaishaStatIcon(type = hint.type, size = 12.dp)
        Text(
            text = hint.label,
            style = com.maisha.game.ui.theme.TabularFigures.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        )
    }
}

private fun buildChoiceStatHints(choice: EventChoice, countryCode: String): List<ChoiceStatHint> {
    val hints = mutableListOf<ChoiceStatHint>()

    fun addStat(type: StatType, delta: Int, format: (Int) -> String = ::formatStatDelta) {
        if (delta != 0) hints += ChoiceStatHint(type, delta, format(delta))
    }

    choice.statEffects.forEach { (key, delta) ->
        when (key) {
            "health" -> addStat(StatType.HEALTH, delta)
            "happiness" -> addStat(StatType.HAPPINESS, delta)
            "smarts" -> addStat(StatType.SMARTS, delta)
            "looks" -> addStat(StatType.LOOKS, delta)
            "money" -> addStat(StatType.MONEY, delta) { formatMoneyDelta(it, countryCode) }
            "karma" -> addStat(StatType.KARMA, delta)
        }
    }

    val relationshipDelta = listOf(
        choice.familyRelationshipEffect,
        choice.spouseRelationshipEffect,
        choice.childRelationshipEffect,
        choice.siblingRelationshipEffect
    ).firstOrNull { it != 0 } ?: 0
    addStat(StatType.RELATIONSHIP, relationshipDelta)

    addStat(StatType.PERFORMANCE, choice.performanceEffect)
    addStat(StatType.CONDITION, choice.conditionEffect)

    return hints
        .sortedByDescending { abs(it.delta) }
        .take(4)
}

private fun formatStatDelta(delta: Int): String = when {
    delta > 0 -> "+$delta"
    else -> delta.toString()
}

private fun formatMoneyDelta(delta: Int, countryCode: String): String {
    val formatted = formatMoney(abs(delta), countryCode)
    return if (delta > 0) "+$formatted" else "-$formatted"
}

private fun categoryVisualFor(event: LifeEvent): EventCategoryVisual {
    val tags = event.tags.map { it.lowercase() }
    val hasMoneyGain = event.choices.any { (it.statEffects["money"] ?: 0) > 0 }

    return when {
        "milestone" in tags || "graduation" in tags || "heritage" in tags || "birth" in tags -> EventCategoryVisual(
            R.string.event_category_milestone,
            AppIcons.Achievements,
            GoldAccent,
            "img_empty_achievements"
        )
        "windfall" in tags || "lottery" in tags || "inheritance" in tags || ("finance" in tags && hasMoneyGain) -> EventCategoryVisual(
            R.string.event_category_windfall,
            AppIcons.Wealth,
            LifeGreen,
            "img_achievement_wealth"
        )
        "scandal" in tags || "drama" in tags || "secret" in tags || "blackmail" in tags || "exposure" in tags -> EventCategoryVisual(
            R.string.event_category_scandal,
            AppIcons.Mischief,
            CoralNegative,
            "img_stat_karma"
        )
        "romance" in tags || "dating" in tags || "marriage" in tags || "crush" in tags || "partner" in tags -> EventCategoryVisual(
            R.string.event_category_romance,
            AppIcons.Relationship,
            AccentPink,
            "img_achievement_family"
        )
        "education" in tags || "school" in tags || "university" in tags || "exam" in tags || "study" in tags -> EventCategoryVisual(
            R.string.event_category_school,
            AppIcons.Education,
            StatSmarts,
            "img_achievement_education"
        )
        "career" in tags || "job" in tags || "workplace" in tags || "promotion" in tags || "salary" in tags -> EventCategoryVisual(
            R.string.event_category_career,
            AppIcons.Career,
            TealPrimary,
            "img_achievement_career"
        )
        "health" in tags || "illness" in tags || "disease" in tags || "hospital" in tags || "clinic" in tags -> EventCategoryVisual(
            R.string.event_category_health,
            AppIcons.Health,
            StatHealth,
            "img_stat_health"
        )
        "crime" in tags || "prison" in tags || "underworld" in tags || "heist" in tags || "theft" in tags || "gang" in tags -> EventCategoryVisual(
            R.string.event_category_underworld,
            AppIcons.CrimePickpocket,
            Color(0xFF881337),
            "img_icon_crime_fraud"
        )
        "finance" in tags -> EventCategoryVisual(
            R.string.event_category_finance,
            AppIcons.Wealth,
            StatMoney,
            "img_stat_money"
        )
        "family" in tags -> EventCategoryVisual(
            R.string.event_category_family,
            AppIcons.Family,
            StatRelationship,
            "img_empty_family"
        )
        FlavorInterpolator.HOLIDAY_TAG in tags || "holiday" in tags -> EventCategoryVisual(
            R.string.event_category_holiday,
            AppIcons.Happiness,
            GoldAccent,
            "img_achievement_worldly"
        )
        else -> EventCategoryVisual(
            R.string.event_category_life,
            AppIcons.NavLife,
            GoldAccent,
            "img_onboarding_world"
        )
    }
}

private fun toneFor(event: LifeEvent): EventTone {
    val tags = event.tags.map { it.lowercase() }
    return when {
        FlavorInterpolator.HOLIDAY_TAG in tags -> EventTone.HOLIDAY
        "negative" in tags || "crime" in tags || "prison" in tags || "illness" in tags ->
            EventTone.NEGATIVE
        "death" in tags -> EventTone.NEGATIVE
        else -> {
            val happiness = event.choices.mapNotNull { it.statEffects["happiness"] }
            val avgBest = happiness.maxOrNull() ?: 0
            val avgWorst = happiness.minOrNull() ?: 0
            if (avgBest >= 6 && avgWorst >= -2) EventTone.POSITIVE else EventTone.NEUTRAL
        }
    }
}

private fun accentColorFor(tone: EventTone, category: EventCategoryVisual): Color = when (tone) {
    EventTone.NEGATIVE -> CoralNegative
    EventTone.HOLIDAY -> GoldAccent
    EventTone.POSITIVE -> LifeGreen
    EventTone.NEUTRAL -> category.accent
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720, name = "Event dialog — finance")
@Composable
private fun EventDialogStyledPreview() {
    val event = LifeEvent(
        id = "preview_negative",
        minAge = 18,
        maxAge = 80,
        text = "Your landlord raises the rent without warning and gives you one week to decide. " +
            "Friends offer advice, but none of it is free. The market is brutal and your savings " +
            "are thinner than you hoped.",
        choices = listOf(
            EventChoice(
                label = "Pay the increase",
                resultText = "You stay, poorer.",
                statEffects = mapOf("money" to -25000, "happiness" to -6)
            ),
            EventChoice(
                label = "Argue and risk eviction",
                resultText = "Things escalate.",
                statEffects = mapOf("happiness" to -10, "health" to -2)
            ),
            EventChoice(
                label = "Move in with family",
                resultText = "Pride takes a hit.",
                statEffects = mapOf("happiness" to -4, "money" to -2000),
                familyRelationshipEffect = 8
            )
        ),
        tags = listOf("finance", "negative")
    )
    val character = Character(
        name = "Amina",
        age = 32,
        gender = Gender.FEMALE,
        stats = Stats(happiness = 40),
        birthYear = 1994,
        countryCode = "US",
        avatarConfig = AvatarConfig.DEFAULT.copy(skinTone = 4, hairStyle = 2)
    )
    MaishaTheme {
        EventDialogStyled(
            event = event,
            character = character,
            playerAvatarConfig = character.avatarConfig,
            playerAge = character.age,
            playerExpression = Expression.ANGRY,
            eventQueueIndex = 2,
            eventQueueTotal = 3,
            onChoiceSelected = {}
        )
    }
}
