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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Country
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.PriceChip
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

private enum class RelocationTab {
    DOSSIER,
    EMIGRATION
}

/**
 * Standard [SheetScaffold] host for [RelocationBoard] (`Column + verticalScroll`).
 * Renders destination confirmation inline so navigation stays within two levels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelocationBoardSheet(
    character: Character,
    onRenewVisa: () -> Unit,
    onApplyForCitizenship: () -> Unit,
    onTakeDrivingTest: () -> Unit,
    onRelocate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.act_cat_relocate_title),
        subtitle = stringResource(R.string.act_cat_relocate_desc),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.RELOCATION),
        tone = Tone.INFO,
        onDismiss = onDismiss
    ) {
        RelocationBoard(
            character = character,
            onRenewVisa = onRenewVisa,
            onApplyForCitizenship = onApplyForCitizenship,
            onTakeDrivingTest = onTakeDrivingTest,
            onRelocate = onRelocate,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelocationBoard(
    character: Character,
    onRenewVisa: () -> Unit,
    onApplyForCitizenship: () -> Unit,
    onTakeDrivingTest: () -> Unit,
    onRelocate: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val relocationEngine = remember { RelocationEngine() }
    var selectedTab by remember { mutableStateOf(RelocationTab.DOSSIER) }
    var destinationToConfirm by remember { mutableStateOf<Country?>(null) }

    val currentCountry = remember(character.countryCode) {
        CountryCatalog.getCountry(character.countryCode)
    }
    val currentFlavor = remember(character.countryCode) {
        CountryCatalog.flavorFor(character.countryCode)
    }
    val destinations = remember(character.countryCode) {
        CountryCatalog.all().filter { it.code != character.countryCode }
    }

    val canRenewVisa = relocationEngine.canRenewVisa(character)
    val visaRenewalFee = relocationEngine.visaRenewalFee(character)
    val canAffordVisa = character.stats.money >= visaRenewalFee

    val canApplyCitizenship = relocationEngine.canApplyForCitizenship(character)
    val citizenshipFee = relocationEngine.citizenshipFee(character)
    val canAffordCitizenship = character.stats.money >= citizenshipFee

    val drivingTestFee = EconomyScaler.scaleAmount(50_000, character.countryCode)
    val canAffordDriving = character.stats.money >= drivingTestFee
    val showDrivingTest = character.alive && character.age >= 16 && !character.hasDrivingLicense

    val pendingDestination = destinationToConfirm

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (pendingDestination != null) {
            val flightFee = relocationEngine.relocationFee(character)
            val canAffordMove = character.stats.money >= flightFee
            val convertedCash = EconomyScaler.convertCurrency(
                (character.stats.money - flightFee).coerceAtLeast(0),
                character.countryCode,
                pendingDestination.code
            )
            val pppRate = relocationEngine.pppRateComparison(character.countryCode, pendingDestination.code)
            val holdsPassport = character.holdsCitizenship(pendingDestination.code)

            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.WARNING,
                hasLedge = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CountryFlag(countryCode = pendingDestination.code, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.relocation_chapter_banner),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = stringResource(R.string.relocation_confirm_subtitle_fmt, pendingDestination.displayName),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.brand.accent
                            )
                        }
                        StatusPill(
                            label = stringResource(R.string.action_confirm_destructive_header),
                            tone = Tone.WARNING
                        )
                    }

                    LedgeCard(
                        variant = LedgeCardVariant.SUNKEN,
                        tone = Tone.NEUTRAL,
                        hasLedge = false,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.relocation_starting_cash),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkSecondary
                                )
                                Text(
                                    text = "${pendingDestination.currencySymbol}$convertedCash ${pendingDestination.currencyCode}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.brand.accent
                                )
                            }
                            Text(
                                text = stringResource(R.string.label_exchange_rate_ratio, pppRate),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary
                            )
                            Text(
                                text = stringResource(R.string.label_career_reset_notice, pendingDestination.displayName),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )
                            Text(
                                text = stringResource(R.string.label_credit_reset_notice, pendingDestination.displayName),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )
                            StatusPill(
                                label = stringResource(
                                    if (holdsPassport) R.string.label_holds_passport else R.string.label_tourist_entry
                                ),
                                tone = if (holdsPassport) Tone.POSITIVE else Tone.WARNING
                            )
                        }
                    }

                    PriceChip(
                        formattedPrice = stringResource(
                            R.string.label_flight_moving_fee,
                            formatMoney(flightFee, character.countryCode)
                        ),
                        affordable = canAffordMove
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.btn_cancel),
                            onClick = { destinationToConfirm = null },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.MEDIUM,
                            modifier = Modifier.weight(1f)
                        )
                        LedgeButton(
                            text = stringResource(R.string.relocation_btn_emigrate),
                            onClick = {
                                destinationToConfirm = null
                                onRelocate(pendingDestination.code)
                            },
                            enabled = canAffordMove,
                            variant = LedgeButtonVariant.PRIMARY,
                            tone = Tone.WARNING,
                            size = LedgeButtonSize.MEDIUM,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }
        } else {
            ResidenceHeaderCard(
                character = character,
                currentCountry = currentCountry,
                currentFlavor = currentFlavor,
                relocationEngine = relocationEngine
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TagChip(
                    label = stringResource(R.string.tab_relocation_status),
                    selected = selectedTab == RelocationTab.DOSSIER,
                    tone = Tone.INFO,
                    onClick = { selectedTab = RelocationTab.DOSSIER }
                )
                TagChip(
                    label = stringResource(R.string.tab_relocation_destinations),
                    selected = selectedTab == RelocationTab.EMIGRATION,
                    tone = Tone.BRAND,
                    onClick = { selectedTab = RelocationTab.EMIGRATION }
                )
            }

            if (selectedTab == RelocationTab.DOSSIER) {
                if (showDrivingTest) {
                    DrivingTestActionCard(
                        fee = drivingTestFee,
                        country = currentCountry,
                        canAfford = canAffordDriving,
                        onTakeTest = onTakeDrivingTest
                    )
                }

                if (character.isLivingAbroad()) {
                    VisaRenewalActionCard(
                        character = character,
                        canRenew = canRenewVisa,
                        fee = visaRenewalFee,
                        canAfford = canAffordVisa,
                        onRenew = onRenewVisa
                    )

                    CitizenshipApplicationCard(
                        character = character,
                        canApply = canApplyCitizenship,
                        fee = citizenshipFee,
                        canAfford = canAffordCitizenship,
                        relocationEngine = relocationEngine,
                        onApply = onApplyForCitizenship
                    )
                } else {
                    NativeCitizenDossierCard(currentCountry = currentCountry)
                }

                PassportStampsCard(character = character)
            } else {
                LedgeCard(
                    variant = LedgeCardVariant.SUNKEN,
                    tone = Tone.NEUTRAL,
                    hasLedge = false,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.relocation_chapter_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }

                destinations.forEach { destination ->
                    key(destination.code) {
                        val flavor = CountryCatalog.flavorFor(destination.code)
                        val flightFee = relocationEngine.relocationFee(character)
                        val canAffordMove = character.stats.money >= flightFee
                        val holdsPassport = character.holdsCitizenship(destination.code)
                        val convertedCash = EconomyScaler.convertCurrency(
                            (character.stats.money - flightFee).coerceAtLeast(0),
                            character.countryCode,
                            destination.code
                        )
                        val pppRate = relocationEngine.pppRateComparison(character.countryCode, destination.code)

                        DestinationCountryCard(
                            character = character,
                            destination = destination,
                            flavor = flavor,
                            flightFee = flightFee,
                            canAfford = canAffordMove,
                            holdsPassport = holdsPassport,
                            convertedCash = convertedCash,
                            pppRate = pppRate,
                            onSelect = { destinationToConfirm = destination }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResidenceHeaderCard(
    character: Character,
    currentCountry: Country,
    currentFlavor: com.maisha.game.data.model.CountryFlavor,
    relocationEngine: RelocationEngine
) {
    val tokens = MaishaKitTheme.tokens
    val isExpat = character.isLivingAbroad()

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CountryFlag(countryCode = currentCountry.code, size = 32.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = currentCountry.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "${currentCountry.currencyCode} (${currentCountry.currencySymbol})",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }

                StatusPill(
                    label = stringResource(
                        if (isExpat) R.string.label_tourist_entry else R.string.label_holds_passport
                    ),
                    tone = if (isExpat) Tone.INFO else Tone.POSITIVE
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfoTag(
                    label = stringResource(R.string.relocation_commute_label),
                    value = currentFlavor.commonTransportMode
                )
                InfoTag(
                    label = stringResource(R.string.relocation_hospital_label),
                    value = currentFlavor.privateHospitalName
                )
                currentFlavor.popularMoneyAppOrBank?.let { app ->
                    InfoTag(
                        label = stringResource(R.string.relocation_money_app_label),
                        value = app
                    )
                }
            }

            if (isExpat) {
                val (served, needed) = relocationEngine.naturalizationProgress(character)
                val pct = ((served.toFloat() / needed.coerceAtLeast(1).toFloat()) * 100).toInt().coerceIn(0, 100)
                StatBar(
                    label = stringResource(R.string.label_residence_progress, served),
                    value = pct,
                    icon = AppIcons.GovernmentSeal
                )
            }
        }
    }
}

@Composable
private fun InfoTag(label: String, value: String) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        variant = LedgeCardVariant.SUNKEN,
        tone = Tone.NEUTRAL,
        hasLedge = false,
        cornerRadius = 10.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NativeCitizenDossierCard(currentCountry: Country) {
    val tokens = MaishaKitTheme.tokens
    val positiveColors = tokens.resolve(Tone.POSITIVE)
    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE,
        hasLedge = false,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(positiveColors.container)
                    .border(BorderStroke(1.dp, positiveColors.border), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.GovernmentSeal,
                    contentDescription = null,
                    tint = positiveColors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = currentCountry.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Text(
                text = stringResource(R.string.label_holds_passport),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun VisaRenewalActionCard(
    character: Character,
    canRenew: Boolean,
    fee: Int,
    canAfford: Boolean,
    onRenew: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val warningTone = if (character.visaYearsRemaining <= 1) Tone.DANGER else Tone.POSITIVE
    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = warningTone,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.btn_renew_visa),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.immigration_status_summary,
                            character.visaYearsRemaining,
                            character.currentVisa?.name?.lowercase() ?: stringResource(R.string.immigration_no_visa),
                            character.visaYearsRemaining
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                StatusPill(
                    label = pluralStringResource(
                        R.plurals.visa_years_chip,
                        character.visaYearsRemaining,
                        character.visaYearsRemaining
                    ),
                    tone = warningTone
                )
            }

            if (canRenew) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PriceChip(
                        formattedPrice = formatMoney(fee, character.countryCode),
                        affordable = canAfford
                    )
                    LedgeButton(
                        text = stringResource(R.string.btn_renew_visa),
                        onClick = onRenew,
                        enabled = canAfford,
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL
                    )
                }
            }
        }
    }
}

@Composable
private fun CitizenshipApplicationCard(
    character: Character,
    canApply: Boolean,
    fee: Int,
    canAfford: Boolean,
    relocationEngine: RelocationEngine,
    onApply: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val remainingYears = relocationEngine.yearsUntilNaturalization(character)

    LedgeCard(
        variant = if (canApply) LedgeCardVariant.TINTED else LedgeCardVariant.FLAT,
        tone = if (canApply) Tone.POSITIVE else Tone.MUTED,
        hasLedge = canApply,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.btn_apply_citizenship),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = if (canApply) {
                            stringResource(R.string.label_naturalization_ready)
                        } else {
                            stringResource(R.string.label_naturalization_needed, remainingYears)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                StatusPill(
                    label = stringResource(R.string.action_odds_coin_flip),
                    tone = if (canApply) Tone.POSITIVE else Tone.MUTED
                )
            }

            if (canApply) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PriceChip(
                        formattedPrice = formatMoney(fee, character.countryCode),
                        affordable = canAfford
                    )
                    LedgeButton(
                        text = stringResource(R.string.btn_apply_citizenship),
                        onClick = onApply,
                        enabled = canAfford,
                        variant = LedgeButtonVariant.PRIMARY,
                        tone = Tone.POSITIVE,
                        size = LedgeButtonSize.SMALL
                    )
                }
            }
        }
    }
}

@Composable
private fun DrivingTestActionCard(
    fee: Int,
    country: Country,
    canAfford: Boolean,
    onTakeTest: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val brandColors = tokens.resolve(Tone.BRAND)
    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp),
        onClick = { if (canAfford) onTakeTest() },
        enabled = canAfford
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brandColors.container)
                        .border(BorderStroke(1.dp, brandColors.border), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Transport,
                        contentDescription = null,
                        tint = brandColors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.label_driving_exam_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriceChip(
                    formattedPrice = formatMoney(fee, country.code),
                    affordable = canAfford
                )

                LedgeButton(
                    text = stringResource(R.string.btn_take_driving_test),
                    onClick = onTakeTest,
                    enabled = canAfford,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PassportStampsCard(character: Character) {
    val tokens = MaishaKitTheme.tokens
    val historyCountries = remember(character.relocationHistory, character.birthCountryCode) {
        (listOf(character.birthCountryCode) + character.relocationHistory).distinct()
    }

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = false,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.label_passport_stamps),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                historyCountries.forEach { code ->
                    val country = CountryCatalog.getCountry(code)
                    LedgeCard(
                        variant = LedgeCardVariant.FLAT,
                        tone = Tone.NEUTRAL,
                        hasLedge = false,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CountryFlag(countryCode = code, size = 16.dp)
                            Text(
                                text = country.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.inkPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestinationCountryCard(
    character: Character,
    destination: Country,
    flavor: com.maisha.game.data.model.CountryFlavor,
    flightFee: Int,
    canAfford: Boolean,
    holdsPassport: Boolean,
    convertedCash: Int,
    pppRate: String,
    onSelect: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens

    LedgeCard(
        variant = if (canAfford) LedgeCardVariant.RAISED else LedgeCardVariant.FLAT,
        tone = if (canAfford) Tone.NEUTRAL else Tone.MUTED,
        hasLedge = canAfford,
        contentPadding = PaddingValues(14.dp),
        onClick = { if (canAfford) onSelect() },
        enabled = canAfford
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    CountryFlag(countryCode = destination.code, size = 30.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = destination.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "${destination.currencyCode} (${destination.currencySymbol})",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }

                StatusPill(
                    label = if (holdsPassport) stringResource(R.string.label_holds_passport) else stringResource(R.string.label_tourist_entry),
                    tone = if (holdsPassport) Tone.POSITIVE else Tone.NEUTRAL
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfoTag(
                    label = stringResource(R.string.relocation_commute_label),
                    value = flavor.commonTransportMode
                )
                InfoTag(
                    label = stringResource(R.string.relocation_hospital_label),
                    value = flavor.privateHospitalName
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            R.string.label_flight_moving_fee,
                            formatMoney(flightFee, character.countryCode)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canAfford) tokens.inkSecondary else tokens.danger.accent
                    )
                    Text(
                        text = stringResource(
                            R.string.relocation_ppp_preview_fmt,
                            destination.currencySymbol,
                            convertedCash.toString(),
                            destination.currencyCode
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.brand.accent
                    )
                    Text(
                        text = pppRate,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                }

                LedgeButton(
                    text = stringResource(R.string.relocation_btn_emigrate),
                    onClick = onSelect,
                    enabled = canAfford,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL
                )
            }
        }
    }
}
