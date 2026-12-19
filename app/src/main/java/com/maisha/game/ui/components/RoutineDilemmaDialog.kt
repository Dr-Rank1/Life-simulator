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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.model.DilemmaChoice
import com.maisha.game.data.model.RoutineCategory
import com.maisha.game.data.model.RoutineDilemma
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.MaishaKitTheme

@Composable
fun RoutineDilemmaDialog(
    dilemma: RoutineDilemma,
    interpolatedPrompt: String,
    onChoiceSelected: (DilemmaChoice) -> Unit,
    onDismiss: () -> Unit
) {
    val categoryIcon = when (dilemma.category) {
        RoutineCategory.COMMUTE -> AppIcons.Travel
        RoutineCategory.WORK_STUDY -> AppIcons.Career
        RoutineCategory.WEEKEND_SPLURGE -> AppIcons.Money
        RoutineCategory.FAMILY_DINNER -> AppIcons.Family
    }
    val categoryColor = when (dilemma.category) {
        RoutineCategory.COMMUTE -> TealPrimary
        RoutineCategory.WORK_STUDY -> MaishaKitTheme.tokens.warning.accent
        RoutineCategory.WEEKEND_SPLURGE -> MaishaKitTheme.tokens.positive.accent
        RoutineCategory.FAMILY_DINNER -> MaishaKitTheme.tokens.accentPink
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = lerp(MaishaKitTheme.tokens.surface, categoryColor, 0.05f)),
            border = BorderStroke(1.5.dp, categoryColor.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Category Pill + Icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(categoryColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = categoryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = categoryColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = stringResource(RoutineDilemmaStrings.categoryTitleRes(dilemma.category)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = categoryColor,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Dilemma Headline Title
                Text(
                    text = stringResource(RoutineDilemmaStrings.stringResFor(dilemma.titleResKey)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Narrative Prompt
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = lerp(MaishaKitTheme.tokens.surface, categoryColor, 0.11f)),
                    border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.30f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        FadingCardArtwork(
                            drawableName = CardArtworkCatalog.forActionTopic(dilemma.category.name),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(width = 92.dp, height = 74.dp),
                            maxAlpha = 0.18f,
                            scale = 1.1f
                        )
                        Text(
                            text = interpolatedPrompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Choices
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    dilemma.choices.forEach { choice ->
                        DilemmaChoiceCard(
                            choice = choice,
                            categoryColor = categoryColor,
                            onClick = { onChoiceSelected(choice) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Dismiss Option
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.routine_dilemma_dismiss),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaishaKitTheme.tokens.inkTertiary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun DilemmaChoiceCard(
    choice: DilemmaChoice,
    categoryColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = lerp(MaishaKitTheme.tokens.surface, categoryColor, 0.05f)),
        border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(RoutineDilemmaStrings.stringResFor(choice.titleResKey)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = categoryColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = stringResource(RoutineDilemmaStrings.stringResFor(choice.tagResKey)),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = categoryColor,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(RoutineDilemmaStrings.stringResFor(choice.descResKey)),
                style = MaterialTheme.typography.bodySmall,
                color = MaishaKitTheme.tokens.inkSecondary,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Impact tags row
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (choice.karmaDelta != 0) {
                    ImpactBadge(
                        text = if (choice.karmaDelta > 0) "+Karma" else "-Karma",
                        color = if (choice.karmaDelta > 0) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent
                    )
                }
                if (choice.healthDelta != 0 || choice.failureHealthDelta != 0) {
                    val delta = if (choice.healthDelta != 0) choice.healthDelta else choice.failureHealthDelta
                    ImpactBadge(
                        text = if (delta > 0) "+Health" else "-Health",
                        color = if (delta > 0) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent
                    )
                }
                if (choice.happinessDelta != 0 || choice.failureHappinessDelta != 0) {
                    val delta = if (choice.happinessDelta != 0) choice.happinessDelta else choice.failureHappinessDelta
                    ImpactBadge(
                        text = if (delta > 0) "+Happiness" else "-Happiness",
                        color = if (delta > 0) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent
                    )
                }
                if (choice.smartsDelta != 0) {
                    ImpactBadge(
                        text = if (choice.smartsDelta > 0) "+Smarts" else "-Smarts",
                        color = if (choice.smartsDelta > 0) TealPrimary else MaishaKitTheme.tokens.danger.accent
                    )
                }
                if (choice.relationshipDelta != 0) {
                    ImpactBadge(
                        text = if (choice.relationshipDelta > 0) "+Bond" else "-Bond",
                        color = if (choice.relationshipDelta > 0) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.danger.accent
                    )
                }
                if (choice.heatDelta != 0 || choice.failureHeatDelta != 0) {
                    ImpactBadge(
                        text = "+Heat",
                        color = MaishaKitTheme.tokens.danger.accent
                    )
                }
                if (choice.cashDelta != 0 || choice.failureCashDelta != 0) {
                    val delta = if (choice.cashDelta != 0) choice.cashDelta else choice.failureCashDelta
                    ImpactBadge(
                        text = if (delta > 0) "+Cash" else "-Cash",
                        color = if (delta > 0) MaishaKitTheme.tokens.warning.accent else MaishaKitTheme.tokens.danger.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun ImpactBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}
