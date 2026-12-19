// app/src/main/java/com/maisha/game/ui/main/ArrestTrialDialog.kt
package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.LawyerTier
import com.maisha.game.data.model.TrialDefenseStrategy
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.ui.components.FadingCardArtwork
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import com.maisha.game.ui.theme.MaishaKitTheme

@Composable
fun ArrestTrialDialog(
    character: Character,
    publicDefenderAffordable: Boolean,
    averageFee: Int,
    averageAffordable: Boolean,
    expensiveFee: Int,
    expensiveAffordable: Boolean,
    onSelectLawyer: (LawyerTier) -> Unit,
    onSelectDefense: ((LawyerTier, TrialDefenseStrategy) -> Unit)? = null,
    onPostBail: () -> Unit = {}
) {
    val crimeEngine = remember { CrimeEngine() }
    val record = character.criminalRecord
    val crimeType = runCatching {
        record.pendingCrimeType?.let { CrimeType.valueOf(it) }
    }.getOrNull() ?: CrimeType.PICKPOCKET

    val maxSentence = crimeEngine.maxSentenceYears(crimeType, record.timesArrested)
    val prosecutionStrength = (crimeEngine.calculateProsecutionStrength(character) * 100).toInt()
    val smartsDefense = (character.stats.smarts * 0.15f).toInt()
    val karmaMitigation = if (character.stats.karma >= 60) 10 else 0

    var selectedTier by remember { mutableStateOf(LawyerTier.PUBLIC_DEFENDER) }
    var selectedStrategy by remember { mutableStateOf(TrialDefenseStrategy.PLEAD_NOT_GUILTY) }

    val publicOdds = (crimeEngine.calculateAcquittalChance(character, LawyerTier.PUBLIC_DEFENDER, selectedStrategy) * 100).toInt()
    val averageOdds = (crimeEngine.calculateAcquittalChance(character, LawyerTier.AVERAGE, selectedStrategy) * 100).toInt()
    val expensiveOdds = (crimeEngine.calculateAcquittalChance(character, LawyerTier.EXPENSIVE, selectedStrategy) * 100).toInt()
    val bailFee = crimeEngine.bailAmount(character)
    val canPostBail = crimeEngine.canPostBail(character)
    val docketNumber = (character.age * 137 + record.timesArrested * 23) % 90000 + 10000

    AlertDialog(
        onDismissRequest = { },
        containerColor = MaishaKitTheme.tokens.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.12f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.CourtGavel,
                            contentDescription = null,
                            tint = MaishaKitTheme.tokens.danger.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.court_proceedings_title),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaishaKitTheme.tokens.inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaishaKitTheme.tokens.hairline.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = stringResource(R.string.court_docket_case_no, docketNumber),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaishaKitTheme.tokens.inkTertiary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.court_case_heading, character.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Charge & Sentence Exposure Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaishaKitTheme.tokens.pastels.coral.container,
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.coral.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        FadingCardArtwork(
                            drawableName = "img_stat_karma",
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(width = 100.dp, height = 74.dp),
                            maxAlpha = 0.20f,
                            scale = 1.1f
                        )
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val crimeName = when (crimeType) {
                                    CrimeType.PICKPOCKET -> stringResource(R.string.crime_type_pickpocket)
                                    CrimeType.SHOPLIFT -> stringResource(R.string.crime_type_shoplift)
                                    CrimeType.FRAUD -> stringResource(R.string.crime_type_fraud)
                                }
                                Text(
                                    text = stringResource(R.string.court_charge_dossier, crimeName),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.danger.accent
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "Arrest #${record.timesArrested}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaishaKitTheme.tokens.danger.accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (selectedStrategy == TrialDefenseStrategy.PLEA_BARGAIN && maxSentence > 0) {
                                    val pleaYears = ((maxSentence * 0.5f).toInt()).coerceAtLeast(1)
                                    pluralStringResource(
                                        R.plurals.court_plea_reduced_exposure,
                                        pleaYears,
                                        pleaYears
                                    )
                                } else {
                                    stringResource(R.string.court_max_sentence_warning, maxSentence)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaishaKitTheme.tokens.danger.accent
                            )
                        }
                    }
                }

                // Pretrial Bail Section
                if (record.bailPosted) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaishaKitTheme.tokens.pastels.mint.container,
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.mint.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.badge_bail_posted),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.positive.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                } else if (canPostBail) {
                    OutlinedButton(
                        onClick = onPostBail,
                        enabled = character.stats.money >= bailFee,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TealPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                R.string.btn_post_bail,
                                formatMoney(bailFee, character.countryCode)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (character.stats.money >= bailFee) TealPrimary else MaishaKitTheme.tokens.inkTertiary
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaishaKitTheme.tokens.hairline.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.badge_no_bail_hold),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Defense Tactic Selector
                Text(
                    text = stringResource(R.string.label_tactical_stance),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrialDefenseStrategy.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { tactic ->
                                val active = selectedStrategy == tactic
                                Surface(
                                    onClick = { selectedStrategy = tactic },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaishaKitTheme.tokens.pastels.mint.container else MaishaKitTheme.tokens.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) EmeraldCash else MaishaKitTheme.tokens.hairline
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = tactic.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) EmeraldCash else MaishaKitTheme.tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tactic.summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaishaKitTheme.tokens.inkSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Prosecution Evidence Strength vs Mitigations
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.court_prosecution_meter, prosecutionStrength),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.danger.accent
                        )
                        Text(
                            text = if (prosecutionStrength >= 70) "Overwhelming Proof" else "Contested Proof",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkTertiary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { prosecutionStrength / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaishaKitTheme.tokens.danger.accent,
                        trackColor = MaishaKitTheme.tokens.pastels.coral.border.copy(alpha = 0.55f)
                    )

                    // Defendant Mitigations Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TealPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.label_smarts_defense, smartsDefense),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TealPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (karmaMitigation > 0) MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.12f) else MaishaKitTheme.tokens.hairline.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.label_karma_mitigation, karmaMitigation),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (karmaMitigation > 0) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.inkTertiary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Defense Strategy Header
                Text(
                    text = stringResource(R.string.label_defense_strategy),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )

                // 1. Public Defender Card
                DefenseCounselCard(
                    title = stringResource(R.string.lawyer_public_defender),
                    description = stringResource(R.string.lawyer_public_defender_desc),
                    feeLabel = stringResource(R.string.lawyer_fee_free),
                    riskOutlook = stringResource(R.string.outlook_max_penalty),
                    acquittalOdds = publicOdds,
                    selected = selectedTier == LawyerTier.PUBLIC_DEFENDER,
                    enabled = publicDefenderAffordable,
                    onClick = { selectedTier = LawyerTier.PUBLIC_DEFENDER }
                )

                // 2. Retained Attorney Card
                DefenseCounselCard(
                    title = stringResource(R.string.lawyer_average),
                    description = stringResource(R.string.lawyer_average_desc),
                    feeLabel = stringResource(
                        R.string.lawyer_fee_amount,
                        formatMoney(averageFee, character.countryCode)
                    ),
                    riskOutlook = stringResource(R.string.outlook_reduced_sentence),
                    acquittalOdds = averageOdds,
                    selected = selectedTier == LawyerTier.AVERAGE,
                    enabled = averageAffordable,
                    onClick = { selectedTier = LawyerTier.AVERAGE }
                )

                // 3. Elite Defense Firm Card
                DefenseCounselCard(
                    title = stringResource(R.string.lawyer_expensive),
                    description = stringResource(R.string.lawyer_expensive_desc),
                    feeLabel = stringResource(
                        R.string.lawyer_fee_amount,
                        formatMoney(expensiveFee, character.countryCode)
                    ),
                    riskOutlook = stringResource(R.string.outlook_full_acquittal),
                    acquittalOdds = expensiveOdds,
                    selected = selectedTier == LawyerTier.EXPENSIVE,
                    enabled = expensiveAffordable,
                    onClick = { selectedTier = LawyerTier.EXPENSIVE }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val handler = onSelectDefense
                    if (handler != null) handler(selectedTier, selectedStrategy)
                    else onSelectLawyer(selectedTier)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedTier == LawyerTier.EXPENSIVE) MaishaKitTheme.tokens.warning.pressed else MaishaKitTheme.tokens.heroBannerStart,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Icon(AppIcons.CourtGavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_plea_verdict),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = { }
    )
}

@Composable
private fun DefenseCounselCard(
    title: String,
    description: String,
    feeLabel: String,
    riskOutlook: String,
    acquittalOdds: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaishaKitTheme.tokens.pastels.mint.container else lerp(MaishaKitTheme.tokens.surface, MaishaKitTheme.tokens.warning.accent, 0.03f),
            disabledContainerColor = MaishaKitTheme.tokens.hairline.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) EmeraldCash else MaishaKitTheme.tokens.hairline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (selected) TealPrimary else MaishaKitTheme.tokens.hairline),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaishaKitTheme.tokens.surface)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) MaishaKitTheme.tokens.inkPrimary else MaishaKitTheme.tokens.inkTertiary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (acquittalOdds >= 50) MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.15f) else MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "$acquittalOdds% Odds",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (acquittalOdds >= 50) MaishaKitTheme.tokens.positive.accent else MaishaKitTheme.tokens.warning.accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) MaishaKitTheme.tokens.inkSecondary else MaishaKitTheme.tokens.inkTertiary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = feeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaishaKitTheme.tokens.warning.accent else MaishaKitTheme.tokens.inkTertiary
                )
                Text(
                    text = riskOutlook,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) TealPrimary else MaishaKitTheme.tokens.inkTertiary
                )
            }
        }
    }
}
