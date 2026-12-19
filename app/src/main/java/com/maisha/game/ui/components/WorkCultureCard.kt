package com.maisha.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.ApprenticeshipSystem
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PublicSectorEntryRoute
import com.maisha.game.data.model.UnemploymentSupportLevel
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkCultureCard(
    character: Character,
    onCountryWorkAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val profile = CountryCatalog.workProfileFor(character.countryCode)
    val country = CountryCatalog.getCountry(character.countryCode)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.work_culture_title_fmt, country.displayName),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Text(
                text = profile.cultureSummaryPlainText,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.work_culture_hours_fmt, profile.standardWeeklyHours, profile.annualLeaveDays),
                    tone = Tone.NEUTRAL
                )
                StatusPill(
                    label = when (profile.publicSectorEntryRoute) {
                        PublicSectorEntryRoute.EXAM -> stringResource(R.string.work_culture_public_exam)
                        PublicSectorEntryRoute.INTERVIEW -> stringResource(R.string.work_culture_public_interview)
                        PublicSectorEntryRoute.POSTING -> stringResource(R.string.work_culture_public_posting)
                    },
                    tone = if (character.career.civilExamPassed) Tone.POSITIVE else Tone.INFO
                )
                StatusPill(
                    label = when (profile.unemploymentSupportLevel) {
                        UnemploymentSupportLevel.NONE -> stringResource(R.string.work_culture_ui_none)
                        UnemploymentSupportLevel.LIMITED -> stringResource(R.string.work_culture_ui_limited)
                        UnemploymentSupportLevel.GENEROUS -> stringResource(R.string.work_culture_ui_generous)
                    },
                    tone = when (profile.unemploymentSupportLevel) {
                        UnemploymentSupportLevel.GENEROUS -> Tone.POSITIVE
                        UnemploymentSupportLevel.LIMITED -> Tone.WARM
                        UnemploymentSupportLevel.NONE -> Tone.WARNING
                    }
                )
                StatusPill(
                    label = stringResource(R.string.work_culture_informal_fmt, profile.informalEconomySharePct),
                    tone = Tone.NEUTRAL
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (profile.publicSectorEntryRoute == PublicSectorEntryRoute.EXAM && !character.career.civilExamPassed) {
                    LedgeButton(
                        text = stringResource(R.string.work_culture_btn_civil_exam),
                        onClick = { onCountryWorkAction("CIVIL_EXAM") },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL
                    )
                }
                if (profile.apprenticeshipSystem != ApprenticeshipSystem.NONE &&
                    character.career.activeApprenticeshipYearsRemaining == 0 &&
                    !character.career.apprenticeshipCompleted
                ) {
                    LedgeButton(
                        text = stringResource(R.string.work_culture_btn_apprentice),
                        onClick = { onCountryWorkAction("APPRENTICESHIP") },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL
                    )
                }
                if (profile.nationalServiceRequired && !character.career.nationalServiceCompleted) {
                    LedgeButton(
                        text = stringResource(R.string.work_culture_btn_national_service),
                        onClick = { onCountryWorkAction("NATIONAL_SERVICE") },
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL
                    )
                }
                if (!character.career.sideHustleDoneThisYear) {
                    LedgeButton(
                        text = stringResource(R.string.work_culture_btn_informal),
                        onClick = { onCountryWorkAction("INFORMAL_SHIFT") },
                        variant = LedgeButtonVariant.GHOST,
                        size = LedgeButtonSize.SMALL
                    )
                }
                if (!character.career.isOverseasContractActive && profile.commonMigrationRoutes.isNotEmpty()) {
                    val hostCode = profile.commonMigrationRoutes.first()
                    LedgeButton(
                        text = stringResource(R.string.work_culture_btn_overseas_fmt, hostCode),
                        onClick = { onCountryWorkAction("OVERSEAS:$hostCode") },
                        variant = LedgeButtonVariant.GHOST,
                        size = LedgeButtonSize.SMALL
                    )
                }
            }
        }
    }
}
