package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.WorldCategory
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.WorldHeadline
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldScope
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.ui.theme.icons.rounded.Public
import kotlin.math.roundToInt

/**
 * Shared Compose localization, icon, headline strip, and detail sheet helpers
 * for [com.maisha.game.domain.WorldEngine].
 */
object WorldUiHelper {

    @StringRes
    fun eraPresetTitleRes(preset: WorldEraPreset): Int = when (preset) {
        WorldEraPreset.BORN_1990 -> R.string.era_preset_born_1990
        WorldEraPreset.TODAY -> R.string.era_preset_today
        WorldEraPreset.NEAR_FUTURE -> R.string.era_preset_near_future
    }

    @StringRes
    fun eraPresetDescRes(preset: WorldEraPreset): Int = when (preset) {
        WorldEraPreset.BORN_1990 -> R.string.era_preset_desc_1990
        WorldEraPreset.TODAY -> R.string.era_preset_desc_today
        WorldEraPreset.NEAR_FUTURE -> R.string.era_preset_desc_future
    }

    @StringRes
    fun eraTitleRes(key: String?): Int? = when (key) {
        "world_era_feature_phones" -> R.string.world_era_feature_phones
        "world_era_early_web" -> R.string.world_era_early_web
        "world_era_mobile_money_boom" -> R.string.world_era_mobile_money_boom
        "world_era_smartphone_rush" -> R.string.world_era_smartphone_rush
        "world_era_ai_shift" -> R.string.world_era_ai_shift
        "world_era_clean_energy" -> R.string.world_era_clean_energy
        "world_era_bio_frontier" -> R.string.world_era_bio_frontier
        else -> null
    }

    @StringRes
    fun categoryRes(category: WorldCategory): Int = when (category) {
        WorldCategory.TECH_ERA -> R.string.world_cat_tech_era
        WorldCategory.BOOM_BUST -> R.string.world_cat_boom_bust
        WorldCategory.CLIMATE_WEATHER -> R.string.world_cat_climate_weather
        WorldCategory.ENERGY_SHOCK -> R.string.world_cat_energy_shock
        WorldCategory.INFRASTRUCTURE_POWER -> R.string.world_cat_infrastructure_power
        WorldCategory.HOUSING_CYCLE -> R.string.world_cat_housing_cycle
        WorldCategory.PUBLIC_HEALTH -> R.string.world_cat_public_health
        WorldCategory.LABOR_STRIKE -> R.string.world_cat_labor_strike
        WorldCategory.ELECTION_SEASON -> R.string.world_cat_election_season
    }

    fun categoryIcon(category: WorldCategory): ImageVector = when (category) {
        WorldCategory.TECH_ERA -> AppIcons.Rocket
        WorldCategory.BOOM_BUST -> AppIcons.MarketsChart
        WorldCategory.CLIMATE_WEATHER -> AppIcons.Sunrise
        WorldCategory.ENERGY_SHOCK -> AppIcons.VehicleCar
        WorldCategory.INFRASTRUCTURE_POWER -> AppIcons.Activity
        WorldCategory.HOUSING_CYCLE -> AppIcons.RealEstate
        WorldCategory.PUBLIC_HEALTH -> AppIcons.Health
        WorldCategory.LABOR_STRIKE -> AppIcons.Megaphone
        WorldCategory.ELECTION_SEASON -> AppIcons.VoteBallot
    }

    fun categoryTone(category: WorldCategory): Tone = when (category) {
        WorldCategory.TECH_ERA -> Tone.BRAND
        WorldCategory.BOOM_BUST -> Tone.INFO
        WorldCategory.CLIMATE_WEATHER -> Tone.WARNING
        WorldCategory.ENERGY_SHOCK -> Tone.DANGER
        WorldCategory.INFRASTRUCTURE_POWER -> Tone.WARM
        WorldCategory.HOUSING_CYCLE -> Tone.WARM
        WorldCategory.PUBLIC_HEALTH -> Tone.DANGER
        WorldCategory.LABOR_STRIKE -> Tone.WARNING
        WorldCategory.ELECTION_SEASON -> Tone.INFO
    }

    @StringRes
    fun sectorNameRes(sector: WorldJobSector): Int = when (sector) {
        WorldJobSector.TECH -> R.string.world_sector_tech
        WorldJobSector.HEALTHCARE -> R.string.world_sector_healthcare
        WorldJobSector.FINANCE -> R.string.world_sector_finance
        WorldJobSector.TRADES_TRANSIT -> R.string.world_sector_trades_transit
        WorldJobSector.SERVICES_HOSPITALITY -> R.string.world_sector_services_hospitality
        WorldJobSector.PUBLIC_SERVICE -> R.string.world_sector_public_service
        WorldJobSector.MEDIA_CREATOR -> R.string.world_sector_media_creator
    }

    @StringRes
    fun headlineTitleRes(key: String): Int? = when (key) {
        "world_h_global_feature_phones" -> R.string.world_h_global_feature_phones
        "world_h_global_early_web" -> R.string.world_h_global_early_web
        "world_h_global_smartphones" -> R.string.world_h_global_smartphones
        "world_h_global_ai_tools" -> R.string.world_h_global_ai_tools
        "world_h_global_clean_grid" -> R.string.world_h_global_clean_grid
        "world_h_global_bio_frontier" -> R.string.world_h_global_bio_frontier
        "world_h_global_trade_boom" -> R.string.world_h_global_trade_boom
        "world_h_global_credit_chill" -> R.string.world_h_global_credit_chill
        "world_h_global_shipping_squeeze" -> R.string.world_h_global_shipping_squeeze
        "world_h_global_harvest_dip" -> R.string.world_h_global_harvest_dip
        "world_h_global_fuel_jump" -> R.string.world_h_global_fuel_jump
        "world_h_global_battery_drop" -> R.string.world_h_global_battery_drop
        "world_h_global_housing_cycle" -> R.string.world_h_global_housing_cycle
        "world_h_global_flu_wave" -> R.string.world_h_global_flu_wave
        "world_h_global_clinic_push" -> R.string.world_h_global_clinic_push
        "world_h_global_port_strike" -> R.string.world_h_global_port_strike
        "world_h_global_election_forum" -> R.string.world_h_global_election_forum
        "world_h_global_remote_work" -> R.string.world_h_global_remote_work
        "world_h_ce_sim_payg" -> R.string.world_h_ce_sim_payg
        "world_h_ce_dialup_wave" -> R.string.world_h_ce_dialup_wave
        "world_h_ce_mobile_money_boom" -> R.string.world_h_ce_mobile_money_boom
        "world_h_ce_qr_wallet_boom" -> R.string.world_h_ce_qr_wallet_boom
        "world_h_ce_fintech_tap" -> R.string.world_h_ce_fintech_tap
        "world_h_ce_cloud_ai_hubs" -> R.string.world_h_ce_cloud_ai_hubs
        "world_h_ce_robotics_ai" -> R.string.world_h_ce_robotics_ai
        "world_h_ce_solar_microgrid" -> R.string.world_h_ce_solar_microgrid
        "world_h_ce_biotech_corridor" -> R.string.world_h_ce_biotech_corridor
        "world_h_ce_agritech_wave" -> R.string.world_h_ce_agritech_wave
        "world_h_ce_commodity_boom" -> R.string.world_h_ce_commodity_boom
        "world_h_ce_factory_expansion" -> R.string.world_h_ce_factory_expansion
        "world_h_ce_textile_exports" -> R.string.world_h_ce_textile_exports
        "world_h_ce_credit_freeze" -> R.string.world_h_ce_credit_freeze
        "world_h_ce_import_pinch" -> R.string.world_h_ce_import_pinch
        "world_h_ce_retail_surge" -> R.string.world_h_ce_retail_surge
        "world_h_ce_silver_care" -> R.string.world_h_ce_silver_care
        "world_h_ce_smallbiz_grants" -> R.string.world_h_ce_smallbiz_grants
        "world_h_ce_automation_dividend" -> R.string.world_h_ce_automation_dividend
        "world_h_ce_prolonged_drought" -> R.string.world_h_ce_prolonged_drought
        "world_h_ce_monsoon_floods" -> R.string.world_h_ce_monsoon_floods
        "world_h_ce_basin_drought" -> R.string.world_h_ce_basin_drought
        "world_h_ce_river_floods" -> R.string.world_h_ce_river_floods
        "world_h_ce_bumper_harvest" -> R.string.world_h_ce_bumper_harvest
        "world_h_ce_freeze_gales" -> R.string.world_h_ce_freeze_gales
        "world_h_ce_flood_parks" -> R.string.world_h_ce_flood_parks
        "world_h_ce_pump_shock" -> R.string.world_h_ce_pump_shock
        "world_h_ce_diesel_surge" -> R.string.world_h_ce_diesel_surge
        "world_h_ce_commuter_fuel_hike" -> R.string.world_h_ce_commuter_fuel_hike
        "world_h_ce_ev_rebates" -> R.string.world_h_ce_ev_rebates
        "world_h_ce_power_outages" -> R.string.world_h_ce_power_outages
        "world_h_ce_grid_brownouts" -> R.string.world_h_ce_grid_brownouts
        "world_h_ce_rooftop_solar" -> R.string.world_h_ce_rooftop_solar
        "world_h_ce_rail_modernization" -> R.string.world_h_ce_rail_modernization
        "world_h_ce_nextgen_grid" -> R.string.world_h_ce_nextgen_grid
        "world_h_ce_periurban_boom" -> R.string.world_h_ce_periurban_boom
        "world_h_ce_rent_squeeze" -> R.string.world_h_ce_rent_squeeze
        "world_h_ce_mortgage_dip" -> R.string.world_h_ce_mortgage_dip
        "world_h_ce_modular_homes" -> R.string.world_h_ce_modular_homes
        "world_h_ce_clinic_outreach" -> R.string.world_h_ce_clinic_outreach
        "world_h_ce_winter_health_wave" -> R.string.world_h_ce_winter_health_wave
        "world_h_ce_telehealth_wave" -> R.string.world_h_ce_telehealth_wave
        "world_h_ce_clean_water" -> R.string.world_h_ce_clean_water
        "world_h_ce_transit_strike" -> R.string.world_h_ce_transit_strike
        "world_h_ce_factory_strike" -> R.string.world_h_ce_factory_strike
        "world_h_ce_four_day_pilot" -> R.string.world_h_ce_four_day_pilot
        "world_h_ce_civic_election_season" -> R.string.world_h_ce_civic_election_season
        "world_h_ce_civic_ballot_budget" -> R.string.world_h_ce_civic_ballot_budget
        "world_h_ce_parliament_election" -> R.string.world_h_ce_parliament_election
        "world_h_ce_national_vote" -> R.string.world_h_ce_national_vote
        else -> null
    }

    @StringRes
    fun headlineDetailRes(key: String): Int? = when (key) {
        "world_d_global_feature_phones" -> R.string.world_d_global_feature_phones
        "world_d_global_early_web" -> R.string.world_d_global_early_web
        "world_d_global_smartphones" -> R.string.world_d_global_smartphones
        "world_d_global_ai_tools" -> R.string.world_d_global_ai_tools
        "world_d_global_clean_grid" -> R.string.world_d_global_clean_grid
        "world_d_global_bio_frontier" -> R.string.world_d_global_bio_frontier
        "world_d_global_trade_boom" -> R.string.world_d_global_trade_boom
        "world_d_global_credit_chill" -> R.string.world_d_global_credit_chill
        "world_d_global_shipping_squeeze" -> R.string.world_d_global_shipping_squeeze
        "world_d_global_harvest_dip" -> R.string.world_d_global_harvest_dip
        "world_d_global_fuel_jump" -> R.string.world_d_global_fuel_jump
        "world_d_global_battery_drop" -> R.string.world_d_global_battery_drop
        "world_d_global_housing_cycle" -> R.string.world_d_global_housing_cycle
        "world_d_global_flu_wave" -> R.string.world_d_global_flu_wave
        "world_d_global_clinic_push" -> R.string.world_d_global_clinic_push
        "world_d_global_port_strike" -> R.string.world_d_global_port_strike
        "world_d_global_election_forum" -> R.string.world_d_global_election_forum
        "world_d_global_remote_work" -> R.string.world_d_global_remote_work
        "world_d_ce_sim_payg" -> R.string.world_d_ce_sim_payg
        "world_d_ce_dialup_wave" -> R.string.world_d_ce_dialup_wave
        "world_d_ce_mobile_money_boom" -> R.string.world_d_ce_mobile_money_boom
        "world_d_ce_qr_wallet_boom" -> R.string.world_d_ce_qr_wallet_boom
        "world_d_ce_fintech_tap" -> R.string.world_d_ce_fintech_tap
        "world_d_ce_cloud_ai_hubs" -> R.string.world_d_ce_cloud_ai_hubs
        "world_d_ce_robotics_ai" -> R.string.world_d_ce_robotics_ai
        "world_d_ce_solar_microgrid" -> R.string.world_d_ce_solar_microgrid
        "world_d_ce_biotech_corridor" -> R.string.world_d_ce_biotech_corridor
        "world_d_ce_agritech_wave" -> R.string.world_d_ce_agritech_wave
        "world_d_ce_commodity_boom" -> R.string.world_d_ce_commodity_boom
        "world_d_ce_factory_expansion" -> R.string.world_d_ce_factory_expansion
        "world_d_ce_textile_exports" -> R.string.world_d_ce_textile_exports
        "world_d_ce_credit_freeze" -> R.string.world_d_ce_credit_freeze
        "world_d_ce_import_pinch" -> R.string.world_d_ce_import_pinch
        "world_d_ce_retail_surge" -> R.string.world_d_ce_retail_surge
        "world_d_ce_silver_care" -> R.string.world_d_ce_silver_care
        "world_d_ce_smallbiz_grants" -> R.string.world_d_ce_smallbiz_grants
        "world_d_ce_automation_dividend" -> R.string.world_d_ce_automation_dividend
        "world_d_ce_prolonged_drought" -> R.string.world_d_ce_prolonged_drought
        "world_d_ce_monsoon_floods" -> R.string.world_d_ce_monsoon_floods
        "world_d_ce_basin_drought" -> R.string.world_d_ce_basin_drought
        "world_d_ce_river_floods" -> R.string.world_d_ce_river_floods
        "world_d_ce_bumper_harvest" -> R.string.world_d_ce_bumper_harvest
        "world_d_ce_freeze_gales" -> R.string.world_d_ce_freeze_gales
        "world_d_ce_flood_parks" -> R.string.world_d_ce_flood_parks
        "world_d_ce_pump_shock" -> R.string.world_d_ce_pump_shock
        "world_d_ce_diesel_surge" -> R.string.world_d_ce_diesel_surge
        "world_d_ce_commuter_fuel_hike" -> R.string.world_d_ce_commuter_fuel_hike
        "world_d_ce_ev_rebates" -> R.string.world_d_ce_ev_rebates
        "world_d_ce_power_outages" -> R.string.world_d_ce_power_outages
        "world_d_ce_grid_brownouts" -> R.string.world_d_ce_grid_brownouts
        "world_d_ce_rooftop_solar" -> R.string.world_d_ce_rooftop_solar
        "world_d_ce_rail_modernization" -> R.string.world_d_ce_rail_modernization
        "world_d_ce_nextgen_grid" -> R.string.world_d_ce_nextgen_grid
        "world_d_ce_periurban_boom" -> R.string.world_d_ce_periurban_boom
        "world_d_ce_rent_squeeze" -> R.string.world_d_ce_rent_squeeze
        "world_d_ce_mortgage_dip" -> R.string.world_d_ce_mortgage_dip
        "world_d_ce_modular_homes" -> R.string.world_d_ce_modular_homes
        "world_d_ce_clinic_outreach" -> R.string.world_d_ce_clinic_outreach
        "world_d_ce_winter_health_wave" -> R.string.world_d_ce_winter_health_wave
        "world_d_ce_telehealth_wave" -> R.string.world_d_ce_telehealth_wave
        "world_d_ce_clean_water" -> R.string.world_d_ce_clean_water
        "world_d_ce_transit_strike" -> R.string.world_d_ce_transit_strike
        "world_d_ce_factory_strike" -> R.string.world_d_ce_factory_strike
        "world_d_ce_four_day_pilot" -> R.string.world_d_ce_four_day_pilot
        "world_d_ce_civic_election_season" -> R.string.world_d_ce_civic_election_season
        "world_d_ce_civic_ballot_budget" -> R.string.world_d_ce_civic_ballot_budget
        "world_d_ce_parliament_election" -> R.string.world_d_ce_parliament_election
        "world_d_ce_national_vote" -> R.string.world_d_ce_national_vote
        else -> null
    }

    @Composable
    fun headlineTitle(headline: WorldHeadline): String {
        val res = headlineTitleRes(headline.headlineKey)
        return if (res != null) stringResource(res) else headline.id.replace('_', ' ')
    }

    @Composable
    fun headlineDetail(headline: WorldHeadline): String {
        val res = headlineDetailRes(headline.detailKey)
        return if (res != null) stringResource(res) else ""
    }

    @Composable
    fun eraLabel(eraKey: String?): String? {
        val res = eraTitleRes(eraKey) ?: return null
        return stringResource(res)
    }
}

/**
 * Compact 1–2 headline strip on the Life Hub letting the player tap any yearly world headline
 * to read its full local/global dispatch and modifier breakdown.
 */
@Composable
fun WorldHeadlinesStrip(
    headlines: List<WorldHeadline>,
    currentYear: Int,
    onSelectHeadline: (WorldHeadline) -> Unit,
    modifier: Modifier = Modifier
) {
    if (headlines.isEmpty()) return
    val currentYearItems = headlines.filter { it.year == currentYear }
        .ifEmpty { headlines }
        .take(2)
    val tokens = MaishaKitTheme.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionHeader(
            title = stringResource(R.string.world_headlines_section_title),
            icon = androidx.compose.material.icons.Icons.Rounded.Public,
            tone = Tone.INFO
        )
        currentYearItems.forEach { headline ->
            val tone = WorldUiHelper.categoryTone(headline.category)
            val catIcon = WorldUiHelper.categoryIcon(headline.category)
            val title = WorldUiHelper.headlineTitle(headline)
            val scopeText = if (headline.scope == WorldScope.COUNTRY && !headline.countryCode.isNullOrBlank()) {
                CountryCatalog.getCountry(headline.countryCode).displayName
            } else {
                stringResource(R.string.world_headline_scope_global)
            }
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = tone,
                hasLedge = false,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                onClick = { onSelectHeadline(headline) },
                contentDescription = "$title, $scopeText"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (headline.scope == WorldScope.COUNTRY && !headline.countryCode.isNullOrBlank()) {
                        CountryFlag(countryCode = headline.countryCode, size = 24.dp)
                    } else {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = null,
                            tint = tokens.resolve(tone).accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$scopeText · ${headline.year}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = tokens.inkTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Tappable modal sheet detailing a [WorldHeadline] using [SheetScaffold] (`Column + verticalScroll`).
 * Authoritative impact comes from the offline [WorldHeadline] payload; [WorldHeadline.enrichmentLine]
 * appears cleanly below as optional cached dispatch context when available.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorldHeadlineDetailSheet(
    headline: WorldHeadline,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val tone = WorldUiHelper.categoryTone(headline.category)
    val catIcon = WorldUiHelper.categoryIcon(headline.category)
    val categoryLabel = stringResource(WorldUiHelper.categoryRes(headline.category))
    val title = WorldUiHelper.headlineTitle(headline)
    val detail = WorldUiHelper.headlineDetail(headline)
    val eraTitle = WorldUiHelper.eraLabel(headline.eraTitleKey)

    SheetScaffold(
        title = title,
        subtitle = "${stringResource(R.string.world_headline_year_fmt, headline.year)} · $categoryLabel",
        leadingIcon = catIcon,
        tone = tone,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss,
        bottomBar = {
            LedgeButton(
                text = stringResource(R.string.btn_done),
                onClick = onDismiss,
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.MEDIUM,
                fillMaxWidth = true
            )
        }
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (headline.scope == WorldScope.COUNTRY && !headline.countryCode.isNullOrBlank()) {
                TagChip(
                    label = CountryCatalog.getCountry(headline.countryCode).displayName,
                    tone = tone,
                    leadingIcon = AppIcons.RelocationCompass
                )
            } else {
                StatusPill(
                    label = stringResource(R.string.world_headline_scope_global),
                    tone = Tone.INFO,
                    leadingIcon = androidx.compose.material.icons.Icons.Rounded.Public
                )
            }
            if (eraTitle != null) {
                StatusPill(
                    label = eraTitle,
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.Sunrise
                )
            }
        }

        if (detail.isNotBlank()) {
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.NEUTRAL,
                hasLedge = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.world_headline_source_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
            }
        }

        Text(
            text = stringResource(R.string.world_headline_impact_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )

        val chips = buildWorldImpactLabels(headline)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (chips.isEmpty()) {
                StatusPill(
                    label = stringResource(R.string.world_impact_balanced),
                    tone = Tone.NEUTRAL
                )
            } else {
                chips.forEach { (label, chipTone, icon) ->
                    TagChip(
                        label = label,
                        tone = chipTone,
                        leadingIcon = icon
                    )
                }
            }
        }

        val enrichment = headline.enrichmentLine?.trim().orEmpty()
        if (enrichment.isNotEmpty()) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.INFO,
                hasLedge = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.world_headline_enrichment_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.info.onContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = enrichment,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun buildWorldImpactLabels(headline: WorldHeadline): List<Triple<String, Tone, ImageVector>> {
    val result = mutableListOf<Triple<String, Tone, ImageVector>>()
    val inflationPct = ((headline.inflationIndex - 1.0f) * 100f).roundToInt()
    if (inflationPct != 0) {
        val sign = if (inflationPct > 0) "+" else ""
        result += Triple(
            stringResource(R.string.world_impact_inflation_fmt, "$sign$inflationPct%"),
            if (inflationPct > 0) Tone.WARNING else Tone.POSITIVE,
            AppIcons.Money
        )
    }
    val propPct = ((headline.propertyPriceMultiplier - 1.0f) * 100f).roundToInt()
    if (propPct != 0) {
        val sign = if (propPct > 0) "+" else ""
        result += Triple(
            stringResource(R.string.world_impact_property_fmt, "$sign$propPct%"),
            if (propPct > 0) Tone.WARM else Tone.INFO,
            AppIcons.RealEstate
        )
    }
    val vehPct = ((headline.vehiclePriceMultiplier - 1.0f) * 100f).roundToInt()
    if (vehPct != 0) {
        val sign = if (vehPct > 0) "+" else ""
        result += Triple(
            stringResource(R.string.world_impact_vehicle_fmt, "$sign$vehPct%"),
            if (vehPct > 0) Tone.WARNING else Tone.POSITIVE,
            AppIcons.VehicleCar
        )
    }
    val healthPct = ((headline.healthRiskMultiplier - 1.0f) * 100f).roundToInt()
    if (healthPct != 0) {
        val sign = if (healthPct > 0) "+" else ""
        result += Triple(
            stringResource(R.string.world_impact_health_fmt, "$sign$healthPct%"),
            if (healthPct > 0) Tone.DANGER else Tone.POSITIVE,
            AppIcons.Health
        )
    }
    if (headline.moodDelta > 0) {
        result += Triple(
            stringResource(R.string.world_impact_mood_pos_fmt, headline.moodDelta),
            Tone.POSITIVE,
            AppIcons.Happiness
        )
    } else if (headline.moodDelta < 0) {
        result += Triple(
            stringResource(R.string.world_impact_mood_neg_fmt, headline.moodDelta),
            Tone.WARNING,
            AppIcons.Happiness
        )
    }
    headline.sectorJobBias.forEach { (sector, delta) ->
        val pct = (delta * 100f).roundToInt()
        if (pct != 0) {
            val sign = if (pct > 0) "+" else ""
            val sectorName = stringResource(WorldUiHelper.sectorNameRes(sector))
            result += Triple(
                stringResource(R.string.world_impact_sector_hiring_fmt, sectorName, "$sign$pct%"),
                if (pct > 0) Tone.POSITIVE else Tone.WARNING,
                AppIcons.Career
            )
        }
    }
    return result
}
