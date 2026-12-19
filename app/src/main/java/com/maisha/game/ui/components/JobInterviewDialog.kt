package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.maisha.game.ui.theme.icons.rounded.Business
import com.maisha.game.ui.theme.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.valentinilk.shimmer.shimmer
import com.maisha.game.data.model.InterviewChoice
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.ui.theme.TealPrimary

@Composable
fun JobInterviewDialog(
    session: JobInterviewSession,
    onAnswerSelected: (InterviewChoice) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LedgeCard(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp),
            variant = LedgeCardVariant.RAISED,
            tone = Tone.NEUTRAL,
            hasLedge = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Badge
                val badgeColors = tokens.resolve(
                    when {
                        session.isConcluded && session.isHired -> Tone.POSITIVE
                        session.isConcluded && !session.isHired -> Tone.DANGER
                        else -> Tone.WARM
                    }
                )
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(badgeColors.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            session.isConcluded && session.isHired -> Icons.Rounded.CheckCircle
                            session.isConcluded && !session.isHired -> Icons.Rounded.Cancel
                            else -> Icons.Rounded.Business
                        },
                        contentDescription = null,
                        tint = badgeColors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.interview_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(
                        R.string.interview_dialog_subtitle,
                        session.companyName,
                        session.jobTitle
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.brand.accent,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                session.employerProfile?.let { emp ->
                    Spacer(modifier = Modifier.height(10.dp))
                    EmployerProfileCard(
                        employer = emp,
                        countryCode = session.countryCode,
                        compact = true
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (session.isConcluded) {
                    val conclusionTone = if (session.isHired) Tone.POSITIVE else Tone.DANGER
                    val conclusionColors = tokens.resolve(conclusionTone)
                    LedgeCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = LedgeCardVariant.TINTED,
                        tone = conclusionTone,
                        hasLedge = false
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(
                                    if (session.isHired) R.string.interview_hired_headline else R.string.interview_rejected_headline
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = conclusionColors.accent,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = if (session.isHired) {
                                    stringResource(
                                        R.string.interview_hired_body,
                                        session.jobTitle,
                                        session.companyName
                                    )
                                } else {
                                    stringResource(R.string.interview_rejected_body)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.inkSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    LedgeButton(
                        text = stringResource(R.string.interview_close_btn),
                        onClick = onDismiss,
                        variant = LedgeButtonVariant.PRIMARY,
                        tone = if (session.isHired) Tone.POSITIVE else Tone.BRAND,
                        size = LedgeButtonSize.MEDIUM,
                        fillMaxWidth = true
                    )
                } else {
                    // Question Screen
                    val question = session.questions.getOrNull(session.currentQuestionIndex)
                    if (question != null) {
                        // Progress Counter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaishaKitTheme.tokens.surfaceSunken
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.interview_question_indicator,
                                        session.currentQuestionIndex + 1,
                                        session.questions.size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = stringResource(
                                    R.string.interview_score_preview,
                                    session.accumulatedScore
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaishaKitTheme.tokens.warning.accent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Previous Feedback Note if answering Question 2
                        session.previousFeedbackKey?.let { fbKey ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaishaKitTheme.tokens.pastels.honey.container,
                                border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border)
                            ) {
                                Text(
                                    text = stringResource(InterviewStrings.stringResFor(fbKey)),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaishaKitTheme.tokens.inkSecondary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Question Prompt Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaishaKitTheme.tokens.pastels.azure.container,
                            border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                FadingCardArtwork(
                                    drawableName = "img_nav_career",
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .size(width = 96.dp, height = 74.dp),
                                    maxAlpha = 0.16f,
                                    scale = 1.1f
                                )
                                Text(
                                    text = stringResource(InterviewStrings.stringResFor(question.promptResKey)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaishaKitTheme.tokens.inkPrimary,
                                    modifier = Modifier.padding(14.dp),
                                    lineHeight = 21.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.interview_panel_reaction),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkTertiary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Answer Choice Cards
                        question.choices.forEach { choice ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onAnswerSelected(choice) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = lerp(MaishaKitTheme.tokens.surface, TealPrimary, 0.05f)),
                                border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(TealPrimary)
                                    )
                                    Text(
                                        text = stringResource(InterviewStrings.stringResFor(choice.textResKey)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaishaKitTheme.tokens.inkPrimary,
                                        modifier = Modifier.weight(1f),
                                        lineHeight = 19.sp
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
