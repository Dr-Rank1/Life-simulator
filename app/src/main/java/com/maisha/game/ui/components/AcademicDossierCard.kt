package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import com.maisha.game.ui.theme.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.ExamNames
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.main.EducationFormatter
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.Schedule

/**
 * Academic Dossier displaying:
 * - Current school/program name with localized academic status
 * - Circular GPA Ring Gauge + honors standing badge
 * - Visual [SchoolStagePath] stepping stones to country exam gate
 * - Localized exam countdown banner
 * - Accessible Study Effort selector pills (`Slacker` / `Normal` / `Grind`)
 * - Yearly Academic & Social Agency pips
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicDossierCard(
    character: Character,
    education: EducationState,
    countryCode: String,
    onSetStudyEffort: (StudyEffort) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val resources = LocalContext.current.resources
    val schoolName = education.schoolName ?: stringResource(R.string.label_education)

    val gpa = education.gpa.coerceIn(0f, 4.0f)
    val honorsTone: Tone
    val honorsRes: Int
    when {
        gpa >= 3.85f -> {
            honorsTone = Tone.POSITIVE
            honorsRes = R.string.dossier_honors_summa
        }
        gpa >= 3.50f -> {
            honorsTone = Tone.POSITIVE
            honorsRes = R.string.dossier_honors_magna
        }
        gpa >= 3.00f -> {
            honorsTone = Tone.BRAND
            honorsRes = R.string.dossier_honors_cum_laude
        }
        gpa >= 2.00f -> {
            honorsTone = Tone.WARM
            honorsRes = R.string.dossier_honors_good
        }
        else -> {
            honorsTone = Tone.DANGER
            honorsRes = R.string.dossier_honors_probation
        }
    }
    val gpaColors = tokens.resolve(honorsTone)
    val honorsLabel = stringResource(honorsRes)

    val flavor = CountryCatalog.flavorFor(countryCode)
    val examName: String
    val yearsUntilExam: Int
    when (education.stage) {
        SchoolStage.PRIMARY -> {
            examName = if (education.kcpePassed != true) ExamNames.primaryExamName(countryCode) else ""
            yearsUntilExam = (8 - education.currentGrade).coerceAtLeast(0)
        }
        SchoolStage.SECONDARY -> {
            examName = if (education.kcseGrade == null) ExamNames.secondaryExamName(countryCode) else ""
            yearsUntilExam = (4 - education.currentGrade).coerceAtLeast(0)
        }
        else -> {
            examName = ""
            yearsUntilExam = 0
        }
    }

    val universityYears = education.universityMajor?.programYears ?: 4
    val showPath = education.stage in setOf(SchoolStage.PRIMARY, SchoolStage.SECONDARY, SchoolStage.UNIVERSITY)
    val formattedGpa = stringResource(R.string.school_gpa_value_fmt, gpa)
    val gpaCd = stringResource(R.string.school_gpa_ring_cd_fmt, gpa, honorsLabel)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.BRAND,
        hasLedge = true,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Circular GPA Ring Gauge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(tokens.brand.container),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Education,
                                contentDescription = null,
                                tint = tokens.brand.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.academic_dossier_title).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.brand.accent
                        )
                    }
                    Text(
                        text = schoolName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = EducationFormatter.formatStatus(education, resources, countryCode, character.age),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPill(
                        label = honorsLabel,
                        tone = honorsTone
                    )
                }

                CircularRingGauge(
                    progress = gpa / 4.0f,
                    centerValue = formattedGpa,
                    centerLabel = stringResource(R.string.school_gpa_label),
                    accentColor = gpaColors.accent,
                    contentDescription = gpaCd,
                    size = 76.dp,
                    strokeWidth = 7.dp
                )
            }

            // Visual School Stage Path with country exam gate
            if (showPath) {
                SchoolStagePath(
                    stage = education.stage,
                    currentGrade = education.currentGrade.coerceAtLeast(1),
                    countryCode = countryCode,
                    kcpePassed = education.kcpePassed,
                    kcseGrade = education.kcseGrade,
                    universityYears = universityYears
                )
            } else if (flavor.primaryExamName.isNotEmpty() && education.kcpePassed == true) {
                StatusPill(
                    label = stringResource(R.string.school_path_exam_passed_fmt, flavor.primaryExamName),
                    tone = Tone.POSITIVE,
                    leadingIcon = AppIcons.Exam
                )
            }

            // Localized Exam Countdown Banner
            if (examName.isNotEmpty()) {
                val countdownTone = if (yearsUntilExam <= 0) Tone.DANGER else Tone.WARM
                val countdownColors = tokens.resolve(countdownTone)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(countdownColors.container)
                        .border(BorderStroke(1.dp, countdownColors.border), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = countdownColors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (yearsUntilExam <= 0) {
                            stringResource(R.string.exam_countdown_due_this_year, examName)
                        } else if (yearsUntilExam == 1) {
                            stringResource(R.string.exam_countdown_format, examName, 1)
                        } else {
                            stringResource(R.string.exam_countdown_format_plural, examName, yearsUntilExam)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = countdownColors.onContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Study Effort Selector (48dp touch targets via TagChip)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_study_effort),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TagChip(
                        label = stringResource(R.string.study_pill_slacker),
                        tone = Tone.DANGER,
                        selected = education.plannedStudyEffort == StudyEffort.SLACK,
                        onClick = { onSetStudyEffort(StudyEffort.SLACK) },
                        modifier = Modifier.weight(1f)
                    )
                    TagChip(
                        label = stringResource(R.string.study_pill_normal),
                        tone = Tone.BRAND,
                        selected = education.plannedStudyEffort == StudyEffort.NORMAL,
                        onClick = { onSetStudyEffort(StudyEffort.NORMAL) },
                        modifier = Modifier.weight(1f)
                    )
                    TagChip(
                        label = stringResource(R.string.study_pill_grind),
                        tone = Tone.WARM,
                        selected = education.plannedStudyEffort == StudyEffort.HARD,
                        onClick = { onSetStudyEffort(StudyEffort.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Remaining Yearly Action Pips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.surfaceSunken)
                    .border(BorderStroke(0.5.dp, tokens.hairline), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.dossier_pips_header),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActionPip(
                        label = stringResource(
                            R.string.dossier_pip_academic,
                            if (education.academicActionDoneThisYear) {
                                stringResource(R.string.dossier_pip_used)
                            } else {
                                stringResource(R.string.dossier_pip_available)
                            }
                        ),
                        used = education.academicActionDoneThisYear,
                        activeTone = Tone.BRAND
                    )
                    ActionPip(
                        label = stringResource(
                            R.string.dossier_pip_social,
                            if (education.socialActionDoneThisYear) {
                                stringResource(R.string.dossier_pip_used)
                            } else {
                                stringResource(R.string.dossier_pip_available)
                            }
                        ),
                        used = education.socialActionDoneThisYear,
                        activeTone = Tone.POSITIVE
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPip(
    label: String,
    used: Boolean,
    activeTone: Tone,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val activeColor = tokens.resolve(activeTone).accent
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (used) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (used) tokens.inkTertiary else activeColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = if (used) tokens.inkTertiary else tokens.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
