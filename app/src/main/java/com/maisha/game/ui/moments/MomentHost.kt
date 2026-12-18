package com.maisha.game.ui.moments

import android.content.Context
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.domain.MomentInput
import com.maisha.game.domain.MomentKind
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

/**
 * Drives a Moment scene clock in scaled milliseconds. While [running] is false the clock holds its
 * value (for example during the first-time tutorial). With [frozenAtMs] set the clock never ticks,
 * which keeps screenshot tests deterministic. [timeScale] of `2f` runs timers at half speed.
 */
@Composable
fun rememberMomentClock(running: Boolean, timeScale: Float, frozenAtMs: Long?): State<Long> {
    val elapsed: MutableState<Long> = remember { mutableStateOf(frozenAtMs ?: 0L) }
    if (frozenAtMs != null) {
        LaunchedEffect(frozenAtMs) { elapsed.value = frozenAtMs }
        return elapsed
    }
    LaunchedEffect(running, timeScale) {
        if (!running) return@LaunchedEffect
        val base = elapsed.value
        var startNanos = -1L
        while (true) {
            withFrameNanos { now ->
                if (startNanos < 0L) startNanos = now
                elapsed.value = base + ((now - startNanos) / 1_000_000L / timeScale).toLong()
            }
        }
    }
    return elapsed
}

/** Haptic and sound cues for in-scene gestures, routed through the shared [FeedbackManager]. */
@Stable
class MomentFeedback internal constructor(
    private val manager: FeedbackManager?,
    private val context: Context,
    private val view: View
) {
    /** Quiet tick for ordinary taps and swipes (no audio, to avoid sound fatigue). */
    fun tap() = fire(GameFeedbackEvent.SECONDARY_TAP)

    /** Positive beat for a clean hit or correct answer. */
    fun good() = fire(GameFeedbackEvent.EVENT_POSITIVE_OUTCOME)

    /** Negative beat for a crash, miss, or timeout. */
    fun bad() = fire(GameFeedbackEvent.EVENT_NEGATIVE_OUTCOME)

    private fun fire(event: GameFeedbackEvent) {
        manager?.trigger(event, context, view)
    }
}

@Composable
fun rememberMomentFeedback(): MomentFeedback {
    val manager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val context = LocalContext.current
    val view = LocalView.current
    return remember(manager, context, view) { MomentFeedback(manager, context, view) }
}

@StringRes
internal fun momentTitleRes(kind: MomentKind): Int = when (kind) {
    MomentKind.JOB_INTERVIEW -> R.string.moment_title_job_interview
    MomentKind.DRIVING_TEST -> R.string.moment_title_driving_test
    MomentKind.EXAM_SPRINT -> R.string.moment_title_exam_sprint
    MomentKind.HAGGLE -> R.string.moment_title_haggle
    MomentKind.DATING_BANTER -> R.string.moment_title_dating_banter
    MomentKind.BUSINESS_PITCH -> R.string.moment_title_business_pitch
    MomentKind.HEIST_NERVE -> R.string.moment_title_heist_nerve
}

@StringRes
internal fun momentDescRes(kind: MomentKind): Int = when (kind) {
    MomentKind.JOB_INTERVIEW -> R.string.moment_desc_job_interview
    MomentKind.DRIVING_TEST -> R.string.moment_desc_driving_test
    MomentKind.EXAM_SPRINT -> R.string.moment_desc_exam_sprint
    MomentKind.HAGGLE -> R.string.moment_desc_haggle
    MomentKind.DATING_BANTER -> R.string.moment_desc_dating_banter
    MomentKind.BUSINESS_PITCH -> R.string.moment_desc_business_pitch
    MomentKind.HEIST_NERVE -> R.string.moment_desc_heist_nerve
}

@StringRes
internal fun momentTutorialRes(kind: MomentKind): Int = when (kind) {
    MomentKind.JOB_INTERVIEW -> R.string.moment_tutorial_job_interview
    MomentKind.DRIVING_TEST -> R.string.moment_tutorial_driving_test
    MomentKind.EXAM_SPRINT -> R.string.moment_tutorial_exam_sprint
    MomentKind.HAGGLE -> R.string.moment_tutorial_haggle
    MomentKind.DATING_BANTER -> R.string.moment_tutorial_dating_banter
    MomentKind.BUSINESS_PITCH -> R.string.moment_tutorial_business_pitch
    MomentKind.HEIST_NERVE -> R.string.moment_tutorial_heist_nerve
}

@StringRes
internal fun momentStakesRes(kind: MomentKind): Int? = when (kind) {
    MomentKind.DRIVING_TEST -> R.string.moment_stakes_driving_test
    MomentKind.BUSINESS_PITCH -> R.string.moment_stakes_business_pitch
    MomentKind.HEIST_NERVE -> R.string.moment_stakes_heist_nerve
    else -> null
}

internal fun momentIcon(kind: MomentKind): ImageVector = when (kind) {
    MomentKind.JOB_INTERVIEW -> AppIcons.Career
    MomentKind.DRIVING_TEST -> AppIcons.Transport
    MomentKind.EXAM_SPRINT -> AppIcons.Education
    MomentKind.HAGGLE -> AppIcons.Money
    MomentKind.DATING_BANTER -> Icons.Rounded.Favorite
    MomentKind.BUSINESS_PITCH -> AppIcons.Performance
    MomentKind.HEIST_NERVE -> AppIcons.HeistMask
}

/** Inline first-time tutorial card shared by the full-screen host and the heist nerve sheet. */
@Composable
fun MomentTutorialCard(
    kind: MomentKind,
    onGotIt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = false,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.moment_tutorial_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(momentTutorialRes(kind)),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkSecondary
            )
            LedgeButton(
                text = stringResource(R.string.moment_tutorial_got_it),
                onClick = onGotIt,
                size = LedgeButtonSize.SMALL,
                fillMaxWidth = true
            )
        }
    }
}

/** Plain-language "what is at risk" banner for high-stakes Moments. */
@Composable
internal fun MomentStakesBanner(kind: MomentKind, modifier: Modifier = Modifier) {
    val stakes = momentStakesRes(kind) ?: return
    val tokens = MaishaKitTheme.tokens
    val colors = tokens.resolve(Tone.WARNING)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.container
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.moment_stakes_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black,
                color = colors.accent
            )
            Text(
                text = stringResource(stakes),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkPrimary
            )
        }
    }
}

/**
 * Full-screen host for the six scene-based Moments: header, stakes banner, first-time tutorial,
 * the Canvas scene, an Auto-resolve button, and a skip action. The host only draws and collects raw
 * input; scoring and effects are applied by the ViewModel through the pure Kotlin Moments engine.
 *
 * @param showTutorial Shows the first-time tutorial card and pauses the clock until it is dismissed.
 * @param frozenAtMs Test hook that freezes the scene clock at a fixed time.
 */
@Composable
fun MomentHost(
    moment: ActiveMoment,
    showTutorial: Boolean,
    countryCode: String,
    onComplete: (MomentInput) -> Unit,
    onAutoResolve: () -> Unit,
    onSkip: () -> Unit,
    onTutorialSeen: () -> Unit,
    modifier: Modifier = Modifier,
    frozenAtMs: Long? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    var tutorialOpen by remember(moment.kind) { mutableStateOf(showTutorial) }
    val clock = rememberMomentClock(
        running = !tutorialOpen,
        timeScale = if (reducedMotion) 2f else 1f,
        frozenAtMs = frozenAtMs
    )
    val feedback = rememberMomentFeedback()
    val kind = moment.kind
    val skipLabel = R.string.moment_skip

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(modifier = modifier.fillMaxSize(), color = tokens.surface) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val brand = tokens.resolve(Tone.BRAND)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(brand.container),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = momentIcon(kind),
                            contentDescription = null,
                            tint = brand.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(momentTitleRes(kind)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(momentDescRes(kind)),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }

                if (reducedMotion) {
                    Text(
                        text = stringResource(R.string.moment_relaxed_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                }
                if (kind.highStakes) MomentStakesBanner(kind)
                if (tutorialOpen) {
                    MomentTutorialCard(
                        kind = kind,
                        onGotIt = {
                            tutorialOpen = false
                            onTutorialSeen()
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val running = !tutorialOpen
                    when (moment) {
                        is ActiveMoment.JobInterview -> InterviewScene(
                            session = moment.session,
                            running = running,
                            elapsed = clock,
                            feedback = feedback,
                            onFinished = { onComplete(it) }
                        )
                        is ActiveMoment.DrivingTest -> DrivingScene(
                            seed = moment.seed,
                            running = running,
                            elapsed = clock,
                            feedback = feedback,
                            onFinished = { onComplete(it) }
                        )
                        is ActiveMoment.ExamSprint -> ExamScene(
                            questions = moment.challenge.sprintQuestions,
                            running = running,
                            elapsed = clock,
                            feedback = feedback,
                            onFinished = { onComplete(it) }
                        )
                        is ActiveMoment.Haggle -> HaggleScene(
                            seed = moment.seed,
                            itemName = moment.itemName,
                            stickerPrice = moment.stickerPrice,
                            countryCode = countryCode,
                            running = running,
                            elapsed = clock,
                            feedback = feedback,
                            onFinished = { onComplete(it) }
                        )
                        is ActiveMoment.DatingBanter -> BanterScene(
                            seed = moment.seed,
                            prospect = moment.prospect,
                            running = running,
                            elapsed = clock,
                            feedback = feedback,
                            onFinished = { onComplete(it) }
                        )
                        is ActiveMoment.BusinessPitch -> PitchScene(
                            seed = moment.seed,
                            businessName = moment.businessName,
                            running = running,
                            elapsed = clock,
                            feedback = feedback,
                            onFinished = { onComplete(it) }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LedgeButton(
                            text = stringResource(R.string.moment_auto_resolve),
                            onClick = onAutoResolve,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.MEDIUM,
                            modifier = Modifier.weight(1f)
                        )
                        LedgeButton(
                            text = stringResource(skipLabel),
                            onClick = onSkip,
                            variant = LedgeButtonVariant.GHOST,
                            size = LedgeButtonSize.MEDIUM,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = stringResource(R.string.moment_auto_resolve_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                }
            }
        }
    }
}
