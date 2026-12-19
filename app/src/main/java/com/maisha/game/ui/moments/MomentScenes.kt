package com.maisha.game.ui.moments

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.data.model.Person
import com.maisha.game.domain.BanterCatalog
import com.maisha.game.domain.BanterInput
import com.maisha.game.ui.components.EmployerProfileCard
import com.maisha.game.domain.BanterPick
import com.maisha.game.domain.DatingBanterMoment
import com.maisha.game.domain.DrivingGate
import com.maisha.game.domain.DrivingInput
import com.maisha.game.domain.ExamQuestion
import com.maisha.game.domain.ExamSprintAnswer
import com.maisha.game.domain.ExamSprintInput
import com.maisha.game.domain.HaggleInput
import com.maisha.game.domain.HaggleMoment
import com.maisha.game.domain.HaggleRound
import com.maisha.game.domain.InterviewInput
import com.maisha.game.domain.InterviewPick
import com.maisha.game.domain.MomentSeeds
import com.maisha.game.domain.MomentTuning
import com.maisha.game.domain.PitchCatalog
import com.maisha.game.domain.PitchInput
import com.maisha.game.domain.PitchOption
import com.maisha.game.ui.avatar.ProceduralAvatarPortrait
import com.maisha.game.ui.components.InterviewStrings
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.random.Random
import kotlinx.coroutines.flow.first

// ---------------------------------------------------------------------------------------------
// Shared building blocks
// ---------------------------------------------------------------------------------------------

/** Horizontal timer bar; [fraction] is read in the draw phase so only the bar redraws each frame. */
@Composable
internal fun MomentTimerBar(fraction: () -> Float, modifier: Modifier = Modifier) {
    val tokens = MaishaKitTheme.tokens
    val track = tokens.surfaceSunken
    val good = tokens.brand.accent
    val low = tokens.danger.accent
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
    ) {
        drawRect(track)
        val f = fraction().coerceIn(0f, 1f)
        drawRect(color = if (f > 0.3f) good else low, size = Size(size.width * f, size.height))
    }
}

@Composable
private fun ChoiceCard(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL,
        hasLedge = true,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        enabled = enabled
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = tokens.inkPrimary
        )
    }
}

private fun seconds(ms: Long): Int = ((ms + 999L) / 1000L).toInt().coerceAtLeast(0)

// ---------------------------------------------------------------------------------------------
// 1. Job interview: answer picks against a per-question timer
// ---------------------------------------------------------------------------------------------

@Composable
internal fun InterviewScene(
    session: JobInterviewSession,
    running: Boolean,
    elapsed: State<Long>,
    feedback: MomentFeedback,
    onFinished: (InterviewInput) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val limit = MomentTuning.INTERVIEW_QUESTION_TIME_MS
    val questions = session.questions
    val picks = remember { mutableStateListOf<InterviewPick>() }
    var questionStart by remember { mutableLongStateOf(0L) }
    val index = picks.size
    val question = questions.getOrNull(index)

    fun submit(score: Int, elapsedMs: Long) {
        if (picks.size >= questions.size) return
        picks.add(InterviewPick(score, elapsedMs.coerceIn(0L, limit), limit))
        questionStart = elapsed.value
    }

    LaunchedEffect(running, index) {
        if (!running || question == null) return@LaunchedEffect
        snapshotFlow { elapsed.value - questionStart }.first { it >= limit }
        feedback.bad()
        submit(score = -10, elapsedMs = limit)
    }
    LaunchedEffect(index) {
        if (questions.isNotEmpty() && index >= questions.size) onFinished(InterviewInput(picks.toList()))
    }

    val panelCd = stringResource(R.string.moment_interview_panel_cd)
    val panel = tokens.inkTertiary
    val ring = tokens.brand.accent
    val ringLow = tokens.danger.accent
    val desk = tokens.surfaceSunken
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .semantics { contentDescription = panelCd }
    ) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = desk,
            topLeft = Offset(0f, h * 0.64f),
            size = Size(w, h * 0.36f),
            cornerRadius = CornerRadius(14.dp.toPx())
        )
        for (i in 0..2) {
            val cx = w * (0.2f + 0.3f * i)
            drawCircle(color = panel, radius = 17.dp.toPx(), center = Offset(cx, h * 0.28f))
            drawRoundRect(
                color = panel,
                topLeft = Offset(cx - 26.dp.toPx(), h * 0.46f),
                size = Size(52.dp.toPx(), h * 0.3f),
                cornerRadius = CornerRadius(18.dp.toPx())
            )
        }
        val remaining = 1f - ((elapsed.value - questionStart) / limit.toFloat()).coerceIn(0f, 1f)
        val diameter = 52.dp.toPx()
        drawArc(
            color = if (remaining > 0.3f) ring else ringLow,
            startAngle = -90f,
            sweepAngle = 360f * remaining,
            useCenter = false,
            topLeft = Offset(w * 0.5f - diameter / 2f, h * 0.28f - diameter / 2f),
            size = Size(diameter, diameter),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    if (question != null) {
        session.employerProfile?.let { emp ->
            EmployerProfileCard(
                employer = emp,
                countryCode = session.countryCode,
                compact = true
            )
        }
        val secondsLeft by remember(index) {
            derivedStateOf { seconds(limit - (elapsed.value - questionStart)) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.moment_interview_question_fmt, index + 1, questions.size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.brand.accent
            )
            Text(
                text = stringResource(R.string.moment_timer_cd, secondsLeft),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.inkSecondary
            )
        }
        Text(
            text = stringResource(InterviewStrings.stringResFor(question.promptResKey)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkPrimary
        )
        question.choices.forEach { choice ->
            ChoiceCard(
                text = stringResource(InterviewStrings.stringResFor(choice.textResKey)),
                onClick = {
                    feedback.tap()
                    submit(choice.scoreDelta, elapsed.value - questionStart)
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 2. Driving test: swipe lanes
// ---------------------------------------------------------------------------------------------

@Composable
internal fun DrivingScene(
    seed: Long,
    running: Boolean,
    elapsed: State<Long>,
    feedback: MomentFeedback,
    onFinished: (DrivingInput) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val course = remember(seed) { MomentSeeds.drivingCourse(seed) }
    var lane by remember { mutableIntStateOf(1) }
    var changes by remember { mutableIntStateOf(0) }
    val gates = remember { mutableStateListOf<DrivingGate>() }
    val gateMs = MomentTuning.DRIVING_GATE_MS

    fun move(delta: Int) {
        val next = (lane + delta).coerceIn(0, 2)
        if (next != lane) {
            lane = next
            changes += 1
            feedback.tap()
        }
    }

    val crossed by remember(course) {
        derivedStateOf { (elapsed.value / gateMs).toInt().coerceAtMost(course.size) }
    }
    LaunchedEffect(crossed) {
        while (gates.size < crossed) {
            val blocked = course[gates.size]
            gates.add(DrivingGate(blockedLane = blocked, playerLane = lane))
            if (blocked == lane) feedback.bad() else feedback.good()
        }
        if (crossed >= course.size && gates.size == course.size) {
            onFinished(DrivingInput(gates.toList(), changes))
        }
    }

    val currentGate = crossed.coerceAtMost(course.size - 1)
    val blockedNow = course[currentGate]
    val roadCd = stringResource(R.string.moment_driving_road_cd, lane + 1, blockedNow + 1)
    val carX by animateFloatAsState(
        targetValue = lane.toFloat(),
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 140),
        label = "drivingCarLane"
    )
    val road = tokens.surfaceSunken
    val marks = tokens.hairline
    val obstacle = tokens.danger.accent
    val car = tokens.brand.accent
    val density = LocalDensity.current
    val dash = remember(density) { PathEffect.dashPathEffect(floatArrayOf(with(density) { 14.dp.toPx() }, with(density) { 12.dp.toPx() })) }
    val swipePx = with(density) { 36.dp.toPx() }

    Text(
        text = stringResource(R.string.moment_driving_gate_fmt, currentGate + 1, course.size),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = tokens.brand.accent
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = roadCd }
            .pointerInput(Unit) {
                var accumulated = 0f
                detectHorizontalDragGestures(
                    onDragStart = { accumulated = 0f },
                    onDragEnd = { accumulated = 0f },
                    onDragCancel = { accumulated = 0f }
                ) { change, dragAmount ->
                    change.consume()
                    accumulated += dragAmount
                    if (accumulated <= -swipePx) {
                        move(-1)
                        accumulated = 0f
                    } else if (accumulated >= swipePx) {
                        move(1)
                        accumulated = 0f
                    }
                }
            }
    ) {
        val laneW = size.width / 3f
        drawRect(road)
        for (i in 1..2) {
            drawLine(
                color = marks,
                start = Offset(laneW * i, 0f),
                end = Offset(laneW * i, size.height),
                strokeWidth = 2.dp.toPx(),
                pathEffect = dash
            )
        }
        val progress = ((elapsed.value - currentGate * gateMs) / gateMs.toFloat()).coerceIn(0f, 1f)
        val obstacleH = 44.dp.toPx()
        val obstacleY = (size.height - obstacleH) * progress
        drawRoundRect(
            color = obstacle,
            topLeft = Offset(laneW * blockedNow + laneW * 0.12f, obstacleY),
            size = Size(laneW * 0.76f, obstacleH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        val carW = laneW * 0.5f
        val carH = 58.dp.toPx()
        drawRoundRect(
            color = car,
            topLeft = Offset(laneW * carX + (laneW - carW) / 2f, size.height - carH - 10.dp.toPx()),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(14.dp.toPx())
        )
    }
    Text(
        text = stringResource(R.string.moment_driving_swipe_hint),
        style = MaterialTheme.typography.labelSmall,
        color = tokens.inkTertiary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LedgeButton(
            text = stringResource(R.string.moment_driving_left),
            onClick = { move(-1) },
            variant = LedgeButtonVariant.SECONDARY,
            size = LedgeButtonSize.LARGE,
            modifier = Modifier.weight(1f)
        )
        LedgeButton(
            text = stringResource(R.string.moment_driving_right),
            onClick = { move(1) },
            variant = LedgeButtonVariant.SECONDARY,
            size = LedgeButtonSize.LARGE,
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 3. Exam sprint: quick-fire questions
// ---------------------------------------------------------------------------------------------

@Composable
internal fun ExamScene(
    questions: List<ExamQuestion>,
    running: Boolean,
    elapsed: State<Long>,
    feedback: MomentFeedback,
    onFinished: (ExamSprintInput) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val limit = MomentTuning.EXAM_QUESTION_TIME_MS
    val answers = remember { mutableStateListOf<ExamSprintAnswer>() }
    var questionStart by remember { mutableLongStateOf(0L) }
    val index = answers.size
    val question = questions.getOrNull(index)

    fun submit(correct: Boolean, elapsedMs: Long) {
        if (answers.size >= questions.size) return
        answers.add(ExamSprintAnswer(correct, elapsedMs.coerceIn(0L, limit), limit))
        questionStart = elapsed.value
        if (correct) feedback.good() else feedback.bad()
    }

    LaunchedEffect(running, index) {
        if (!running || question == null) return@LaunchedEffect
        snapshotFlow { elapsed.value - questionStart }.first { it >= limit }
        submit(correct = false, elapsedMs = limit)
    }
    LaunchedEffect(index) {
        if (questions.isNotEmpty() && index >= questions.size) onFinished(ExamSprintInput(answers.toList()))
    }

    val okColor = tokens.positive.accent
    val badColor = tokens.danger.accent
    val idleColor = tokens.hairline
    val total = questions.size
    Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
        val r = 9.dp.toPx()
        val gap = 12.dp.toPx()
        val startX = size.width / 2f - ((total - 1) * (2 * r + gap)) / 2f
        for (i in 0 until total) {
            val color = answers.getOrNull(i)?.let { if (it.correct) okColor else badColor } ?: idleColor
            drawCircle(color = color, radius = r, center = Offset(startX + i * (2 * r + gap), size.height / 2f))
        }
    }
    MomentTimerBar(fraction = { 1f - ((elapsed.value - questionStart) / limit.toFloat()) })

    if (question != null) {
        Text(
            text = stringResource(R.string.moment_exam_question_fmt, index + 1, total),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.brand.accent
        )
        Text(
            text = question.prompt,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkPrimary
        )
        question.options.forEachIndexed { i, option ->
            ChoiceCard(
                text = "${'A' + i}. $option",
                onClick = {
                    feedback.tap()
                    submit(i == question.correctIndex, elapsed.value - questionStart)
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 4. Haggle: timing slider against the seller's patience meter
// ---------------------------------------------------------------------------------------------

private const val HAGGLE_HALF_WIDTH = 0.11f
private const val HAGGLE_SWEEP_HALF_MS = 1_200L
private const val HAGGLE_TOTAL_MS = 15_000L

@Composable
internal fun HaggleScene(
    seed: Long,
    itemName: String,
    stickerPrice: Int,
    countryCode: String,
    running: Boolean,
    elapsed: State<Long>,
    feedback: MomentFeedback,
    onFinished: (HaggleInput) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val centres = remember(seed) { MomentSeeds.haggleCentres(seed) }
    val rounds = remember { mutableStateListOf<HaggleRound>() }
    var roundStart by remember { mutableLongStateOf(0L) }
    val patience = HaggleMoment.patienceRemaining(rounds)
    val roundIndex = rounds.size.coerceAtMost(MomentTuning.HAGGLE_ROUNDS - 1)
    val finished = rounds.size >= MomentTuning.HAGGLE_ROUNDS || (rounds.isNotEmpty() && patience <= 0)

    fun markerAt(): Float {
        val t = (elapsed.value - roundStart).coerceAtLeast(0L)
        val phase = (t % (HAGGLE_SWEEP_HALF_MS * 2)) / HAGGLE_SWEEP_HALF_MS.toFloat()
        return if (phase <= 1f) phase else 2f - phase
    }

    fun offer(position: Float) {
        if (finished) return
        val centre = centres[rounds.size]
        val round = HaggleRound(position.coerceIn(0f, 1f), centre, HAGGLE_HALF_WIDTH)
        val hit = kotlin.math.abs(round.markerPos - round.sweetCenter) <= HAGGLE_HALF_WIDTH
        rounds.add(round)
        roundStart = elapsed.value
        if (hit) feedback.good() else feedback.bad()
    }

    LaunchedEffect(rounds.size) {
        if (finished) onFinished(HaggleInput(rounds.toList()))
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        snapshotFlow { elapsed.value }.first { it >= HAGGLE_TOTAL_MS }
        if (!finished) {
            while (rounds.size < MomentTuning.HAGGLE_ROUNDS) {
                val centre = centres[rounds.size]
                rounds.add(HaggleRound((centre + 0.5f) % 1f, centre, HAGGLE_HALF_WIDTH))
            }
        }
    }

    Text(
        text = stringResource(R.string.moment_haggle_item_fmt, itemName, formatMoney(stickerPrice, countryCode)),
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.inkPrimary
    )
    Text(
        text = stringResource(R.string.moment_haggle_patience),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = tokens.inkSecondary
    )
    val patienceColor = when {
        patience > 60 -> tokens.positive.accent
        patience > 30 -> tokens.warning.accent
        else -> tokens.danger.accent
    }
    val track = tokens.surfaceSunken
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        drawRect(track)
        drawRect(patienceColor, size = Size(size.width * patience / 100f, size.height))
    }

    val trackCd = stringResource(R.string.moment_haggle_track_cd)
    val zone = tokens.positive.container
    val zoneEdge = tokens.positive.accent
    val marker = tokens.brand.accent
    val miss = tokens.danger.accent
    val bar = tokens.surfaceSunken
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .semantics { contentDescription = trackCd }
    ) {
        val barTop = size.height * 0.4f
        val barH = 26.dp.toPx()
        drawRoundRect(bar, Offset(0f, barTop), Size(size.width, barH), CornerRadius(13.dp.toPx()))
        val centre = centres[roundIndex]
        val zoneLeft = (centre - HAGGLE_HALF_WIDTH) * size.width
        val zoneW = 2 * HAGGLE_HALF_WIDTH * size.width
        drawRoundRect(zone, Offset(zoneLeft, barTop), Size(zoneW, barH), CornerRadius(8.dp.toPx()))
        drawRoundRect(
            color = zoneEdge,
            topLeft = Offset(zoneLeft, barTop),
            size = Size(zoneW, barH),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        rounds.forEach { past ->
            val hit = kotlin.math.abs(past.markerPos - past.sweetCenter) <= past.sweetHalfWidth
            drawCircle(
                color = if (hit) zoneEdge else miss,
                radius = 5.dp.toPx(),
                center = Offset(past.markerPos * size.width, barTop + barH + 14.dp.toPx())
            )
        }
        if (!finished) {
            val x = markerAt() * size.width
            drawLine(marker, Offset(x, barTop - 14.dp.toPx()), Offset(x, barTop + barH + 4.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
            drawCircle(marker, radius = 8.dp.toPx(), center = Offset(x, barTop - 14.dp.toPx()))
        }
    }
    Text(
        text = stringResource(R.string.moment_haggle_round_fmt, (rounds.size + 1).coerceAtMost(MomentTuning.HAGGLE_ROUNDS), MomentTuning.HAGGLE_ROUNDS),
        style = MaterialTheme.typography.labelLarge,
        color = tokens.inkSecondary
    )
    LedgeButton(
        text = stringResource(R.string.moment_haggle_offer),
        onClick = { offer(markerAt()) },
        size = LedgeButtonSize.LARGE,
        fillMaxWidth = true,
        enabled = !finished
    )
    LedgeButton(
        text = stringResource(R.string.moment_haggle_steady),
        onClick = { offer(centres[roundIndex] + HAGGLE_HALF_WIDTH * 0.9f) },
        variant = LedgeButtonVariant.SECONDARY,
        size = LedgeButtonSize.MEDIUM,
        fillMaxWidth = true,
        enabled = !finished
    )
}

// ---------------------------------------------------------------------------------------------
// 5. Dating banter: pick lines to fill the chemistry meter
// ---------------------------------------------------------------------------------------------

private const val BANTER_ROUND_MS = 4_000L

private val BANTER_TEXT: List<List<Int>> = listOf(
    listOf(R.string.moment_banter_r1a, R.string.moment_banter_r1b, R.string.moment_banter_r1c),
    listOf(R.string.moment_banter_r2a, R.string.moment_banter_r2b, R.string.moment_banter_r2c),
    listOf(R.string.moment_banter_r3a, R.string.moment_banter_r3b, R.string.moment_banter_r3c),
    listOf(R.string.moment_banter_r4a, R.string.moment_banter_r4b, R.string.moment_banter_r4c)
)

@Composable
internal fun BanterScene(
    seed: Long,
    prospect: Person,
    running: Boolean,
    elapsed: State<Long>,
    feedback: MomentFeedback,
    onFinished: (BanterInput) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val picks = remember { mutableStateListOf<BanterPick>() }
    var roundStart by remember { mutableLongStateOf(0L) }
    val round = picks.size
    val order = remember(seed) { BanterCatalog.ROUNDS.indices.map { r -> (0..2).shuffled(Random(seed + r)) } }
    val chemistry = DatingBanterMoment.chemistry(picks)
    val animatedChemistry by animateFloatAsState(
        targetValue = chemistry / 100f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 260),
        label = "banterChemistry"
    )

    fun pick(delta: Int) {
        if (picks.size >= BanterCatalog.ROUNDS.size) return
        picks.add(BanterPick(delta))
        roundStart = elapsed.value
        if (delta > 0) feedback.good() else feedback.bad()
    }

    LaunchedEffect(running, round) {
        if (!running || round >= BanterCatalog.ROUNDS.size) return@LaunchedEffect
        snapshotFlow { elapsed.value - roundStart }.first { it >= BANTER_ROUND_MS }
        pick(-6)
    }
    LaunchedEffect(round) {
        if (round >= BanterCatalog.ROUNDS.size) onFinished(BanterInput(picks.toList()))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(tokens.brand.container)
        ) {
            ProceduralAvatarPortrait(
                config = prospect.avatarConfig,
                age = prospect.age,
                expression = when {
                    chemistry >= 60 -> Expression.HAPPY
                    chemistry <= 15 -> Expression.SAD
                    else -> Expression.NEUTRAL
                },
                useCachedBitmap = false
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.moment_banter_with_fmt, prospect.name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.moment_banter_round_fmt,
                    (round + 1).coerceAtMost(BanterCatalog.ROUNDS.size),
                    BanterCatalog.ROUNDS.size
                ),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkSecondary
            )
        }
    }

    val meterCd = stringResource(R.string.moment_banter_chemistry_cd, chemistry)
    val meterTrack = tokens.surfaceSunken
    val meterFill = tokens.warm.accent
    val threshold = tokens.inkPrimary
    Text(
        text = stringResource(R.string.moment_banter_chemistry),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = tokens.inkSecondary
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .semantics { contentDescription = meterCd }
    ) {
        drawRoundRect(meterTrack, Offset.Zero, size, CornerRadius(11.dp.toPx()))
        drawRoundRect(
            color = meterFill,
            topLeft = Offset.Zero,
            size = Size(size.width * animatedChemistry, size.height),
            cornerRadius = CornerRadius(11.dp.toPx())
        )
        drawLine(threshold, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 2.dp.toPx())
    }
    MomentTimerBar(fraction = { 1f - ((elapsed.value - roundStart) / BANTER_ROUND_MS.toFloat()) })

    if (round < BanterCatalog.ROUNDS.size) {
        order[round].forEach { lineIndex ->
            val line = BanterCatalog.ROUNDS[round][lineIndex]
            ChoiceCard(
                text = stringResource(BANTER_TEXT[round][lineIndex]),
                onClick = {
                    feedback.tap()
                    pick(line.chemistryDelta)
                }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 6. Business pitch: stack arguments
// ---------------------------------------------------------------------------------------------

private val PITCH_TEXT: Map<String, Int> = mapOf(
    "traction" to R.string.moment_pitch_traction,
    "margins" to R.string.moment_pitch_margins,
    "market" to R.string.moment_pitch_market,
    "team" to R.string.moment_pitch_team,
    "vision" to R.string.moment_pitch_vision,
    "endorsement" to R.string.moment_pitch_endorsement,
    "hype" to R.string.moment_pitch_hype
)

@Composable
internal fun PitchScene(
    seed: Long,
    businessName: String,
    running: Boolean,
    elapsed: State<Long>,
    feedback: MomentFeedback,
    onFinished: (PitchInput) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val stack = remember { mutableStateListOf<PitchOption>() }
    var submitted by remember { mutableStateOf(false) }
    val pool = remember(seed) { PitchCatalog.POOL.shuffled(Random(seed)) }

    fun submit() {
        if (submitted) return
        submitted = true
        onFinished(PitchInput(stack.map { it.argument }))
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        snapshotFlow { elapsed.value }.first { it >= MomentTuning.PITCH_TIME_MS }
        submit()
    }

    Text(
        text = businessName,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = tokens.inkPrimary
    )
    MomentTimerBar(fraction = { 1f - (elapsed.value / MomentTuning.PITCH_TIME_MS.toFloat()) })
    Text(
        text = stringResource(R.string.moment_pitch_stack_title, stack.size, MomentTuning.PITCH_MAX_ARGUMENTS),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = tokens.brand.accent
    )

    val labels = stack.map { stringResource(PITCH_TEXT.getValue(it.id)) }
    val stackCd = stringResource(R.string.moment_pitch_stack_cd, stack.size)
    val textMeasurer = rememberTextMeasurer()
    val foundation = tokens.brand.accent
    val flashOk = tokens.warm.accent
    val flashBad = tokens.danger.accent
    val ground = tokens.surfaceSunken
    val onBlock = Color.White
    val emptyText = stringResource(R.string.moment_pitch_stack_empty)
    val emptyColor = tokens.inkTertiary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .semantics { contentDescription = stackCd }
    ) {
        val blockH = 29.dp.toPx()
        val gap = 4.dp.toPx()
        drawRoundRect(ground, Offset(0f, size.height - 8.dp.toPx()), Size(size.width, 8.dp.toPx()), CornerRadius(4.dp.toPx()))
        if (stack.isEmpty()) {
            drawText(
                textMeasurer = textMeasurer,
                text = emptyText,
                topLeft = Offset(8.dp.toPx(), size.height / 2f - 10.dp.toPx()),
                style = TextStyle(color = emptyColor, fontSize = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                size = Size(size.width - 16.dp.toPx(), 40.dp.toPx())
            )
        }
        var foundationBelow = false
        stack.forEachIndexed { i, option ->
            val supported = option.argument.isFoundation || foundationBelow
            if (option.argument.isFoundation) foundationBelow = true
            val widthFraction = if (option.argument.isFoundation) 0.9f else 0.7f
            val w = size.width * widthFraction
            val tilt = if (supported) 0f else 10.dp.toPx()
            val left = (size.width - w) / 2f + tilt
            val top = size.height - 8.dp.toPx() - (i + 1) * (blockH + gap) + gap
            val color = when {
                option.argument.isFoundation -> foundation
                supported -> flashOk
                else -> flashBad
            }
            drawRoundRect(color, Offset(left, top), Size(w, blockH), CornerRadius(10.dp.toPx()))
            drawText(
                textMeasurer = textMeasurer,
                text = labels[i],
                topLeft = Offset(left + 10.dp.toPx(), top + 6.dp.toPx()),
                style = TextStyle(color = onBlock, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                size = Size(w - 20.dp.toPx(), blockH - 10.dp.toPx())
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LedgeButton(
            text = stringResource(R.string.moment_pitch_undo),
            onClick = {
                if (stack.isNotEmpty()) {
                    stack.removeAt(stack.lastIndex)
                    feedback.tap()
                }
            },
            variant = LedgeButtonVariant.SECONDARY,
            enabled = stack.isNotEmpty() && !submitted,
            modifier = Modifier.weight(1f)
        )
        LedgeButton(
            text = stringResource(R.string.moment_pitch_submit),
            onClick = { submit() },
            enabled = stack.isNotEmpty() && !submitted,
            modifier = Modifier.weight(1f)
        )
    }

    Text(
        text = stringResource(R.string.moment_pitch_pool_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = tokens.inkSecondary
    )
    pool.forEach { option ->
        val used = stack.any { it.id == option.id }
        val kindLabel = stringResource(
            if (option.argument.isFoundation) R.string.moment_pitch_foundation else R.string.moment_pitch_flash
        )
        ChoiceCard(
            text = "${stringResource(PITCH_TEXT.getValue(option.id))}  ·  $kindLabel",
            enabled = !used && stack.size < MomentTuning.PITCH_MAX_ARGUMENTS && !submitted,
            onClick = {
                feedback.tap()
                stack.add(option)
            }
        )
    }
}
