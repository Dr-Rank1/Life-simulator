package com.maisha.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import com.maisha.game.ui.theme.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import com.maisha.game.ui.theme.icons.rounded.Block
import com.maisha.game.ui.theme.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.maisha.game.R
import com.maisha.game.domain.CrimePushLuckSession
import com.maisha.game.domain.ExamFocusChallenge
import com.maisha.game.domain.ExamFocusTactic
import com.maisha.game.domain.GridCellPos
import com.maisha.game.domain.HeistNerveMoment
import com.maisha.game.domain.MomentKind
import com.maisha.game.domain.MomentTuning
import com.maisha.game.domain.NegotiationChallenge
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.NegotiationType
import com.maisha.game.domain.NerveInput
import com.maisha.game.domain.PrisonBreakSession
import com.maisha.game.domain.PushLuckAction
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.moments.MomentStakesBanner
import com.maisha.game.ui.moments.MomentTutorialCard
import com.maisha.game.ui.moments.rememberMomentClock
import com.maisha.game.ui.moments.rememberMomentFeedback
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.StatHealth
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import com.valentinilk.shimmer.shimmer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive focus + live exam trivia/logic check for major exams and finals.
 */
@Composable
fun ExamFocusDialog(
    challenge: ExamFocusChallenge,
    onResolve: (ExamFocusTactic, Boolean, Boolean?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timerProgress = remember { Animatable(1f) }
    var timerExpired by remember { mutableStateOf(false) }
    var selectedAnswerIndex by remember(challenge.question?.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        timerProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 8000, easing = LinearEasing)
        )
        timerExpired = true
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = lerp(MaishaKitTheme.tokens.surface, TealPrimary, 0.04f)),
            border = BorderStroke(1.5.dp, MaishaKitTheme.tokens.pastels.azure.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                FadingCardArtwork(
                    drawableName = "img_stat_smarts",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 110.dp, height = 88.dp),
                    maxAlpha = 0.20f,
                    scale = 1.12f
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = challenge.examTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.dialog_exam_focus_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = TealPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaishaKitTheme.tokens.inkTertiary)
                    }
                }

                // 3-second focus timer bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.label_focus_timer),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (timerProgress.value > 0.3f) TealPrimary else MaishaKitTheme.tokens.danger.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (timerProgress.value > 0f) {
                                stringResource(R.string.moment_exam_bonus_active)
                            } else {
                                stringResource(R.string.moment_exam_standard)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (timerProgress.value > 0f) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.inkTertiary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { timerProgress.value },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (timerProgress.value > 0.3f) TealPrimary else MaishaKitTheme.tokens.danger.accent,
                        trackColor = MaishaKitTheme.tokens.surfaceSunken
                    )
                }

                // Status Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.5.dp, MaishaKitTheme.tokens.hairline)
                    ) {
                        Text(
                            text = stringResource(R.string.label_exam_focus_preparedness, challenge.basePreparedness),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (challenge.baseStress > 50) MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(0.5.dp, MaishaKitTheme.tokens.hairline)
                    ) {
                        Text(
                            text = stringResource(R.string.label_exam_focus_stress, challenge.baseStress),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (challenge.baseStress > 50) MaishaKitTheme.tokens.danger.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.dialog_exam_focus_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkSecondary,
                    lineHeight = 16.sp
                )

                val question = challenge.question
                if (question != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaishaKitTheme.tokens.pastels.azure.container,
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_exam_question_header, question.category),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary
                            )
                            Text(
                                text = question.prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaishaKitTheme.tokens.inkPrimary
                            )
                            question.options.forEachIndexed { idx, opt ->
                                val isPicked = selectedAnswerIndex == idx
                                val isRight = idx == question.correctIndex
                                val bg = when {
                                    selectedAnswerIndex == null -> MaishaKitTheme.tokens.surface
                                    isPicked && isRight -> MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.14f)
                                    isPicked && !isRight -> MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.14f)
                                    isRight -> MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.08f)
                                    else -> MaishaKitTheme.tokens.surface
                                }
                                val border = when {
                                    selectedAnswerIndex == null -> MaishaKitTheme.tokens.hairline
                                    isPicked && isRight -> MaishaKitTheme.tokens.positive.accent
                                    isPicked && !isRight -> MaishaKitTheme.tokens.danger.accent
                                    isRight -> MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.5f)
                                    else -> MaishaKitTheme.tokens.hairline
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = selectedAnswerIndex == null) {
                                            selectedAnswerIndex = idx
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border)
                                ) {
                                    Text(
                                        text = "${('A' + idx)}. $opt",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                        color = MaishaKitTheme.tokens.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val questionCorrect = question?.let { q ->
                    selectedAnswerIndex?.let { it == q.correctIndex }
                }

                // Tactical Choice 1: Analytical
                FocusTacticCard(
                    title = stringResource(R.string.btn_tactic_analytical),
                    description = stringResource(R.string.desc_tactic_analytical),
                    accentColor = TealPrimary,
                    onClick = { onResolve(ExamFocusTactic.ANALYTICAL_PRECISION, !timerExpired, questionCorrect) }
                )

                // Tactical Choice 2: Instinctive
                FocusTacticCard(
                    title = stringResource(R.string.btn_tactic_instinctive),
                    description = stringResource(R.string.desc_tactic_instinctive),
                    accentColor = MaishaKitTheme.tokens.positive.accent,
                    onClick = { onResolve(ExamFocusTactic.INSTINCTIVE_SPEED, !timerExpired, questionCorrect) }
                )

                // Tactical Choice 3: High-Stakes Shortcut
                FocusTacticCard(
                    title = stringResource(R.string.btn_tactic_shortcut),
                    description = stringResource(R.string.desc_tactic_shortcut),
                    accentColor = MaishaKitTheme.tokens.warning.accent,
                    onClick = { onResolve(ExamFocusTactic.HIGH_STAKES_SHORTCUT, !timerExpired, questionCorrect) }
                )
                }
            }
        }
    }
}

@Composable
private fun FocusTacticCard(
    title: String,
    description: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = lerp(MaishaKitTheme.tokens.surface, accentColor, 0.08f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontSize = 14.sp
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaishaKitTheme.tokens.inkSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

private const val HEIST_NERVE_HALF_ZONE = 0.16f

/**
 * Interactive Push-Your-Luck street crime and heist sheet with a Compose Canvas stealth nerve gauge,
 * up-front high-stakes banner, optional first-time tutorial, accessible alternative input, and
 * stats-based Auto-resolve.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrimePushLuckSheet(
    session: CrimePushLuckSession,
    countryCode: String,
    onAction: (PushLuckAction) -> Unit,
    onDismiss: () -> Unit,
    showTutorial: Boolean = false,
    onTutorialSeen: () -> Unit = {},
    onPushWithNerve: ((NerveInput) -> Unit)? = null,
    onAutoResolve: (() -> Unit)? = null,
    frozenNervePos: Float? = null
) {
    SheetScaffold(
        title = stringResource(R.string.dialog_push_luck_title),
        subtitle = stringResource(R.string.label_push_luck_stage, session.stage, session.maxStages),
        leadingIcon = AppIcons.HeistMask,
        tone = Tone.DANGER,
        context = com.maisha.game.ui.theme.MaishaContext.CRIME,
        onDismiss = onDismiss
    ) {
        CrimePushLuckSheetContent(
            session = session,
            countryCode = countryCode,
            onAction = onAction,
            showTutorial = showTutorial,
            onTutorialSeen = onTutorialSeen,
            onPushWithNerve = onPushWithNerve,
            onAutoResolve = onAutoResolve,
            frozenNervePos = frozenNervePos
        )
    }
}

@Composable
internal fun CrimePushLuckSheetContent(
    session: CrimePushLuckSession,
    countryCode: String,
    onAction: (PushLuckAction) -> Unit,
    showTutorial: Boolean = false,
    onTutorialSeen: () -> Unit = {},
    onPushWithNerve: ((NerveInput) -> Unit)? = null,
    onAutoResolve: (() -> Unit)? = null,
    frozenNervePos: Float? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val feedback = rememberMomentFeedback()
    var tutorialOpen by remember(session.stage) { mutableStateOf(showTutorial) }
    val clock = rememberMomentClock(
        running = !tutorialOpen && session.stage < session.maxStages,
        timeScale = if (reducedMotion) 2f else 1f,
        frozenAtMs = if (frozenNervePos != null) 0L else null
    )

    fun currentMarkerPos(): Float {
        if (frozenNervePos != null) return frozenNervePos.coerceIn(0f, 1f)
        val halfMs = MomentTuning.NERVE_SWEEP_MS
        val phase = (clock.value.coerceAtLeast(0L) % (halfMs * 2L)) / halfMs.toFloat()
        return if (phase <= 1f) phase else 2f - phase
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MomentStakesBanner(MomentKind.HEIST_NERVE)

        if (tutorialOpen) {
            MomentTutorialCard(
                kind = MomentKind.HEIST_NERVE,
                onGotIt = {
                    tutorialOpen = false
                    onTutorialSeen()
                }
            )
        }

        // Stage + Bust risk row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = stringResource(R.string.label_push_luck_stage, session.stage, session.maxStages),
                tone = Tone.WARNING
            )
            StatusPill(
                label = stringResource(R.string.label_bust_risk, (session.currentBustChance * 100).roundToInt()),
                tone = Tone.DANGER,
                leadingIcon = AppIcons.UnderworldHeat
            )
        }

        Text(
            text = stringResource(R.string.dialog_push_luck_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary
        )

        // Vault Loot LedgeCard
        LedgeCard(
            modifier = Modifier.fillMaxWidth(),
            variant = LedgeCardVariant.TINTED,
            tone = Tone.WARM,
            hasLedge = true,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.label_current_loot,
                        formatMoney(session.currentLoot, countryCode)
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.warm.accent
                )
                if (session.stage < session.maxStages) {
                    Text(
                        text = stringResource(
                            R.string.label_next_stage_loot,
                            formatMoney(session.nextStageLoot, countryCode)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        if (session.stage < session.maxStages) {
            // Compose Canvas Nerve Gauge (steady zone + sweeping needle)
            val markerNow = currentMarkerPos()
            val inSteadyZone = abs(markerNow - 0.5f) <= HEIST_NERVE_HALF_ZONE
            val gaugeCd = stringResource(R.string.moment_nerve_gauge_cd)
            val trackColor = tokens.surfaceSunken
            val zoneFill = tokens.positive.container
            val zoneEdge = tokens.positive.accent
            val needleColor = if (inSteadyZone) tokens.positive.accent else tokens.danger.accent
            val tumblerIdle = tokens.hairline

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.moment_nerve_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(
                            if (inSteadyZone) R.string.moment_nerve_steady_zone else R.string.moment_nerve_shaky
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (inSteadyZone) tokens.positive.accent else tokens.inkTertiary
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .semantics { contentDescription = gaugeCd }
                ) {
                    val w = size.width
                    // 3-tumbler stage lock bar across top
                    val tumblerR = 7.dp.toPx()
                    val gap = 16.dp.toPx()
                    val totalW = session.maxStages * tumblerR * 2f + (session.maxStages - 1) * gap
                    val startX = (w - totalW) / 2f + tumblerR
                    for (i in 0 until session.maxStages) {
                        val cleared = i < session.stage
                        drawCircle(
                            color = if (cleared) zoneEdge else tumblerIdle,
                            radius = tumblerR,
                            center = Offset(startX + i * (tumblerR * 2f + gap), 9.dp.toPx())
                        )
                    }

                    // Sweep track & green center sweet spot
                    val barTop = 38.dp.toPx()
                    val barH = 22.dp.toPx()
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, barTop),
                        size = Size(w, barH),
                        cornerRadius = CornerRadius(11.dp.toPx())
                    )
                    val zLeft = (0.5f - HEIST_NERVE_HALF_ZONE) * w
                    val zW = (HEIST_NERVE_HALF_ZONE * 2f) * w
                    drawRoundRect(
                        color = zoneFill,
                        topLeft = Offset(zLeft, barTop),
                        size = Size(zW, barH),
                        cornerRadius = CornerRadius(8.dp.toPx())
                    )
                    drawRoundRect(
                        color = zoneEdge,
                        topLeft = Offset(zLeft, barTop),
                        size = Size(zW, barH),
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val mx = currentMarkerPos() * w
                    drawLine(
                        color = needleColor,
                        start = Offset(mx, barTop - 8.dp.toPx()),
                        end = Offset(mx, barTop + barH + 8.dp.toPx()),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = needleColor,
                        radius = 6.dp.toPx(),
                        center = Offset(mx, barTop - 8.dp.toPx())
                    )
                }

                Text(
                    text = stringResource(R.string.moment_nerve_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }

            // Primary tactical actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LedgeButton(
                    text = stringResource(R.string.btn_cash_out),
                    onClick = {
                        feedback.good()
                        onAction(PushLuckAction.CASH_OUT)
                    },
                    variant = LedgeButtonVariant.SECONDARY,
                    tone = Tone.POSITIVE,
                    size = LedgeButtonSize.MEDIUM,
                    modifier = Modifier.weight(1f)
                )

                LedgeButton(
                    text = stringResource(R.string.moment_nerve_push_timed),
                    onClick = {
                        val pos = currentMarkerPos()
                        val offset = (abs(pos - 0.5f) * 2f).coerceIn(0f, 1f)
                        if (abs(pos - 0.5f) <= HEIST_NERVE_HALF_ZONE) feedback.good() else feedback.tap()
                        if (onPushWithNerve != null) {
                            onPushWithNerve(NerveInput(offset))
                        } else {
                            onAction(PushLuckAction.PUSH_LUCK)
                        }
                    },
                    variant = LedgeButtonVariant.DANGER,
                    tone = Tone.DANGER,
                    size = LedgeButtonSize.MEDIUM,
                    modifier = Modifier.weight(1f)
                )
            }

            // Accessible no-timing steady alternative + stats-only Auto-resolve
            LedgeButton(
                text = stringResource(R.string.moment_nerve_steady),
                onClick = {
                    feedback.tap()
                    if (onPushWithNerve != null) {
                        onPushWithNerve(NerveInput(HeistNerveMoment.ACCESSIBLE_OFFSET))
                    } else {
                        onAction(PushLuckAction.PUSH_LUCK)
                    }
                },
                variant = LedgeButtonVariant.SECONDARY,
                tone = Tone.INFO,
                size = LedgeButtonSize.SMALL,
                fillMaxWidth = true
            )

            if (onAutoResolve != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LedgeButton(
                        text = stringResource(R.string.moment_auto_resolve),
                        onClick = {
                            feedback.tap()
                            onAutoResolve()
                        },
                        variant = LedgeButtonVariant.GHOST,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                    Text(
                        text = stringResource(R.string.moment_auto_resolve_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                }
            }
        } else {
            LedgeButton(
                text = "${stringResource(R.string.btn_cash_out)} · ${stringResource(R.string.moment_heist_safe_sub)}",
                onClick = {
                    feedback.good()
                    onAction(PushLuckAction.CASH_OUT)
                },
                variant = LedgeButtonVariant.PRIMARY,
                tone = Tone.POSITIVE,
                size = LedgeButtonSize.LARGE,
                fillMaxWidth = true
            )
        }
    }
}

/**
 * Interactive negotiation & persuasion mini-check for raises, promotions, prenups, and confrontations.
 */
@Composable
fun NegotiationDialog(
    challenge: NegotiationChallenge,
    onResolve: (NegotiationTactics, Int, Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var askPercent by remember(challenge.subjectLabel) { mutableIntStateOf(10) }
    var rapportBoosted by remember(challenge.subjectLabel) { mutableStateOf(false) }
    val effectiveResistance = (challenge.party.resistanceLevel - if (rapportBoosted) 10 else 0).coerceIn(0, 100)
    val patienceFraction = ((100 - effectiveResistance) / 100f).coerceIn(0.10f, 1f)
    val showsCounterOffer = challenge.type == NegotiationType.SALARY_RAISE ||
        challenge.type == NegotiationType.PROMOTION

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = lerp(MaishaKitTheme.tokens.surface, TealPrimary, 0.04f)),
            border = BorderStroke(1.5.dp, MaishaKitTheme.tokens.pastels.azure.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                FadingCardArtwork(
                    drawableName = "img_stat_smarts",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 110.dp, height = 88.dp),
                    maxAlpha = 0.20f,
                    scale = 1.12f
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dialog_negotiation_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Text(
                            text = challenge.subjectLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TealPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaishaKitTheme.tokens.inkTertiary)
                    }
                }

                // Counterpart Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaishaKitTheme.tokens.pastels.azure.container,
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        FadingCardArtwork(
                            drawableName = "img_nav_career",
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(width = 86.dp, height = 62.dp),
                            maxAlpha = 0.16f,
                            scale = 1.1f
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        PersonAvatar(
                            avatarConfig = com.maisha.game.data.model.AvatarConfig.DEFAULT,
                            size = 38,
                            age = 35,
                            seed = challenge.party.avatarSeed.ifBlank { challenge.party.name }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = challenge.party.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.inkPrimary
                            )
                            Text(
                                text = challenge.party.roleTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaishaKitTheme.tokens.inkSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.label_counterpart_rapport, challenge.party.relationshipLevel),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.positive.accent,
                                fontSize = 10.sp
                            )
                            Text(
                                text = stringResource(R.string.label_counterpart_resistance, challenge.party.resistanceLevel),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (challenge.party.resistanceLevel > 60) MaishaKitTheme.tokens.danger.accent else MaishaKitTheme.tokens.inkSecondary,
                                fontSize = 10.sp
                            )
                        }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.dialog_negotiation_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkSecondary,
                    lineHeight = 16.sp
                )

                // Counterpart Patience Meter + Rapport Warmup
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = lerp(MaishaKitTheme.tokens.surface, MaishaKitTheme.tokens.warning.accent, 0.06f),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_counterpart_patience, (patienceFraction * 100).roundToInt()),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (patienceFraction >= 0.45f) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent
                            )
                            FilterChip(
                                selected = rapportBoosted,
                                onClick = { if (!rapportBoosted) rapportBoosted = true },
                                enabled = !rapportBoosted,
                                label = {
                                    Text(
                                        text = if (rapportBoosted) {
                                            stringResource(R.string.label_rapport_built)
                                        } else {
                                            stringResource(R.string.btn_build_rapport)
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                            )
                        }
                        LinearProgressIndicator(
                            progress = { patienceFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (patienceFraction >= 0.45f) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent,
                            trackColor = MaishaKitTheme.tokens.surfaceSunken
                        )

                        if (showsCounterOffer) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.label_counter_offer_ask),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaishaKitTheme.tokens.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "+$askPercent%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (askPercent >= 16) MaishaKitTheme.tokens.warning.accent else TealPrimary
                                )
                            }
                            Slider(
                                value = askPercent.toFloat(),
                                onValueChange = { askPercent = it.roundToInt().coerceIn(4, 25) },
                                valueRange = 4f..25f,
                                steps = 20,
                                colors = SliderDefaults.colors(
                                    thumbColor = TealPrimary,
                                    activeTrackColor = TealPrimary
                                )
                            )
                        }
                    }
                }

                // Tactic 1: Value / Metrics
                FocusTacticCard(
                    title = stringResource(R.string.btn_tactic_metrics),
                    description = stringResource(R.string.desc_tactic_metrics),
                    accentColor = TealPrimary,
                    onClick = { onResolve(NegotiationTactics.VALUE_METRICS, askPercent, rapportBoosted) }
                )

                // Tactic 2: Charisma / Empathy
                FocusTacticCard(
                    title = stringResource(R.string.btn_tactic_empathy),
                    description = stringResource(R.string.desc_tactic_empathy),
                    accentColor = MaishaKitTheme.tokens.positive.accent,
                    onClick = { onResolve(NegotiationTactics.CHARISMA_EMPATHY, askPercent, rapportBoosted) }
                )

                // Tactic 3: Assertive Leverage
                FocusTacticCard(
                    title = stringResource(R.string.btn_tactic_leverage),
                    description = stringResource(R.string.desc_tactic_leverage),
                    accentColor = MaishaKitTheme.tokens.warning.accent,
                    onClick = { onResolve(NegotiationTactics.ASSERTIVE_LEVERAGE, askPercent, rapportBoosted) }
                )
                }
            }
        }
    }
}

/**
 * Interactive 4x4 tactical grid for prison escape attempts.
 */
@Composable
fun PrisonBreakGridDialog(
    session: PrisonBreakSession,
    onStep: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.surface),
            border = BorderStroke(1.5.dp, MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dialog_prison_break_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.label_turns_left, session.turnsRemaining),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (session.turnsRemaining <= 3) MaishaKitTheme.tokens.danger.accent else TealPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaishaKitTheme.tokens.inkTertiary)
                    }
                }

                Text(
                    text = session.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaishaKitTheme.tokens.inkSecondary
                )

                // 4x4 Tactical Grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until session.gridSize) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until session.gridSize) {
                                val pos = GridCellPos(r, c)
                                val isPlayer = session.playerPos == pos
                                val isExit = session.exitPos == pos
                                val isBlocked = pos in session.blockedCells
                                val hasGuard = session.guards.any { it.row == r && it.col == c }
                                val manhattan = abs(r - session.playerPos.row) + abs(c - session.playerPos.col)
                                val isReachable = manhattan <= 1 && !isBlocked

                                val tileColor = when {
                                    isPlayer -> TealPrimary
                                    isExit -> MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.22f)
                                    hasGuard -> MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.20f)
                                    isBlocked -> MaishaKitTheme.tokens.surfaceSunken
                                    isReachable -> TealPrimary.copy(alpha = 0.08f)
                                    else -> MaishaKitTheme.tokens.surface
                                }
                                val tileBorder = when {
                                    isPlayer -> TealPrimary
                                    isExit -> MaishaKitTheme.tokens.positive.accent
                                    hasGuard -> MaishaKitTheme.tokens.danger.accent
                                    isReachable -> TealPrimary.copy(alpha = 0.45f)
                                    else -> MaishaKitTheme.tokens.hairline
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = isReachable) { onStep(r, c) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tileColor,
                                    border = BorderStroke(1.dp, tileBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when {
                                            isPlayer -> Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                                                contentDescription = stringResource(R.string.cd_breakout_player),
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            hasGuard -> Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = stringResource(R.string.cd_breakout_guard),
                                                tint = MaishaKitTheme.tokens.danger.accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            isExit -> Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                                contentDescription = stringResource(R.string.cd_breakout_exit),
                                                tint = MaishaKitTheme.tokens.positive.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            isBlocked -> Icon(
                                                imageVector = Icons.Rounded.Block,
                                                contentDescription = null,
                                                tint = MaishaKitTheme.tokens.inkTertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            isReachable -> Text(
                                                text = stringResource(R.string.label_step_here),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TealPrimary,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onStep(session.playerPos.row, session.playerPos.col) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.btn_wait_turn))
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.btn_abort))
                    }
                }
            }
        }
    }
}
