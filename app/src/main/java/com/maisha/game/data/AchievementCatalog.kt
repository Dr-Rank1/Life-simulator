// app/src/main/java/com/maisha/game/data/AchievementCatalog.kt
package com.maisha.game.data

import com.maisha.game.R
import com.maisha.game.data.model.Achievement
import com.maisha.game.data.model.AchievementCategory
import com.maisha.game.data.model.RarityTier

object AchievementCatalog {

    private fun entry(
        id: String,
        titleRes: Int,
        descriptionRes: Int,
        category: AchievementCategory,
        iconName: String,
        rarity: RarityTier
    ) = Achievement(
        id = id,
        titleRes = titleRes,
        descriptionRes = descriptionRes,
        category = category,
        iconName = iconName,
        rarity = rarity
    )

    val all: List<Achievement> = listOf(
        // ── Original 43 Achievements (with assigned Rarity Tiers) ───────────────────
        entry("first_job", R.string.achievement_first_job_title, R.string.achievement_first_job_description, AchievementCategory.CAREER, "briefcase", RarityTier.COMMON),
        entry("corner_office", R.string.achievement_corner_office_title, R.string.achievement_corner_office_description, AchievementCategory.CAREER, "office", RarityTier.RARE),
        entry("career_changer", R.string.achievement_career_changer_title, R.string.achievement_career_changer_description, AchievementCategory.CAREER, "shuffle", RarityTier.UNCOMMON),
        entry("graduate", R.string.achievement_graduate_title, R.string.achievement_graduate_description, AchievementCategory.EDUCATION, "graduation_cap", RarityTier.COMMON),
        entry("straight_as", R.string.achievement_straight_as_title, R.string.achievement_straight_as_description, AchievementCategory.EDUCATION, "star", RarityTier.RARE),
        entry("dropout", R.string.achievement_dropout_title, R.string.achievement_dropout_description, AchievementCategory.EDUCATION, "door", RarityTier.COMMON),
        entry("club_captain", R.string.achievement_club_captain_title, R.string.achievement_club_captain_description, AchievementCategory.EDUCATION, "star", RarityTier.UNCOMMON),
        entry("club_champion", R.string.achievement_club_champion_title, R.string.achievement_club_champion_description, AchievementCategory.EDUCATION, "trophy", RarityTier.RARE),
        entry("letter_jacket", R.string.achievement_letter_jacket_title, R.string.achievement_letter_jacket_description, AchievementCategory.EDUCATION, "star", RarityTier.UNCOMMON),
        entry("school_rebel", R.string.achievement_school_rebel_title, R.string.achievement_school_rebel_description, AchievementCategory.MISCHIEF, "door", RarityTier.UNCOMMON),
        entry("expelled", R.string.achievement_expelled_title, R.string.achievement_expelled_description, AchievementCategory.MISCHIEF, "door", RarityTier.RARE),
        entry("tied_the_knot", R.string.achievement_tied_the_knot_title, R.string.achievement_tied_the_knot_description, AchievementCategory.FAMILY, "rings", RarityTier.COMMON),
        entry("first_child", R.string.achievement_first_child_title, R.string.achievement_first_child_description, AchievementCategory.FAMILY, "baby", RarityTier.COMMON),
        entry("growing_family", R.string.achievement_growing_family_title, R.string.achievement_growing_family_description, AchievementCategory.FAMILY, "family", RarityTier.UNCOMMON),
        entry("family_person", R.string.achievement_family_person_title, R.string.achievement_family_person_description, AchievementCategory.FAMILY, "heart", RarityTier.RARE),
        entry("six_figures", R.string.achievement_six_figures_title, R.string.achievement_six_figures_description, AchievementCategory.WEALTH, "coins", RarityTier.UNCOMMON),
        entry("first_million", R.string.achievement_first_million_title, R.string.achievement_first_million_description, AchievementCategory.WEALTH, "million", RarityTier.RARE),
        entry("property_owner", R.string.achievement_property_owner_title, R.string.achievement_property_owner_description, AchievementCategory.WEALTH, "house", RarityTier.UNCOMMON),
        entry("multiple_streams", R.string.achievement_multiple_streams_title, R.string.achievement_multiple_streams_description, AchievementCategory.WEALTH, "portfolio", RarityTier.UNCOMMON),
        entry("half_century", R.string.achievement_half_century_title, R.string.achievement_half_century_description, AchievementCategory.LONGEVITY, "calendar", RarityTier.COMMON),
        entry("golden_years", R.string.achievement_golden_years_title, R.string.achievement_golden_years_description, AchievementCategory.LONGEVITY, "sunset", RarityTier.RARE),
        entry("centenarian", R.string.achievement_centenarian_title, R.string.achievement_centenarian_description, AchievementCategory.LONGEVITY, "crown", RarityTier.LEGENDARY),
        entry("brush_with_law", R.string.achievement_brush_with_law_title, R.string.achievement_brush_with_law_description, AchievementCategory.MISCHIEF, "handcuffs", RarityTier.COMMON),
        entry("repeat_offender", R.string.achievement_repeat_offender_title, R.string.achievement_repeat_offender_description, AchievementCategory.MISCHIEF, "repeat", RarityTier.RARE),
        entry("clean_record", R.string.achievement_clean_record_title, R.string.achievement_clean_record_description, AchievementCategory.MISCHIEF, "shield", RarityTier.UNCOMMON),
        entry("world_citizen", R.string.achievement_world_citizen_title, R.string.achievement_world_citizen_description, AchievementCategory.FAMILY, "globe", RarityTier.UNCOMMON),
        entry("inseparable", R.string.achievement_inseparable_title, R.string.achievement_inseparable_description, AchievementCategory.FAMILY, "inseparable", RarityTier.UNCOMMON),
        entry("second_generation", R.string.achievement_second_generation_title, R.string.achievement_second_generation_description, AchievementCategory.FAMILY, "tree", RarityTier.UNCOMMON),
        entry("dynasty_builder", R.string.achievement_dynasty_builder_title, R.string.achievement_dynasty_builder_description, AchievementCategory.FAMILY, "dynasty", RarityTier.RARE),
        entry("true_friend", R.string.achievement_true_friend_title, R.string.achievement_true_friend_description, AchievementCategory.FAMILY, "handshake", RarityTier.COMMON),
        entry("social_circle", R.string.achievement_social_circle_title, R.string.achievement_social_circle_description, AchievementCategory.FAMILY, "friends", RarityTier.COMMON),
        entry("passport_stamped", R.string.achievement_passport_stamped_title, R.string.achievement_passport_stamped_description, AchievementCategory.WORLDLY, "passport", RarityTier.UNCOMMON),
        entry("global_family", R.string.achievement_global_family_title, R.string.achievement_global_family_description, AchievementCategory.WORLDLY, "heritage", RarityTier.RARE),
        entry("home_away_from_home", R.string.achievement_home_away_from_home_title, R.string.achievement_home_away_from_home_description, AchievementCategory.WORLDLY, "bond", RarityTier.RARE),
        entry("world_traveler", R.string.achievement_world_traveler_title, R.string.achievement_world_traveler_description, AchievementCategory.WORLDLY, "globe_travel", RarityTier.RARE),
        entry("deep_roots", R.string.achievement_deep_roots_title, R.string.achievement_deep_roots_description, AchievementCategory.WORLDLY, "tree_deep", RarityTier.EPIC),
        entry("skill_master", R.string.achievement_skill_master_title, R.string.achievement_skill_master_description, AchievementCategory.CAREER, "star", RarityTier.RARE),
        entry("well_rounded", R.string.achievement_well_rounded_title, R.string.achievement_well_rounded_description, AchievementCategory.CAREER, "shuffle", RarityTier.EPIC),
        entry("healer", R.string.achievement_healer_title, R.string.achievement_healer_description, AchievementCategory.CAREER, "medical", RarityTier.UNCOMMON),
        entry("legal_eagle", R.string.achievement_legal_eagle_title, R.string.achievement_legal_eagle_description, AchievementCategory.CAREER, "gavel", RarityTier.UNCOMMON),
        entry("adoptive_hero", R.string.achievement_adoptive_hero_title, R.string.achievement_adoptive_hero_description, AchievementCategory.FAMILY, "heart", RarityTier.UNCOMMON),
        entry("fresh_start", R.string.achievement_fresh_start_title, R.string.achievement_fresh_start_description, AchievementCategory.MISCHIEF, "shield", RarityTier.RARE),
        entry("property_flipper", R.string.achievement_property_flipper_title, R.string.achievement_property_flipper_description, AchievementCategory.WEALTH, "house", RarityTier.UNCOMMON),

        // ── +82 Expanded Catalog Achievements (Total = 125) ─────────────────────────
        // Career (+20)
        entry("promotions_5", R.string.achievement_promotions_5_title, R.string.achievement_promotions_5_description, AchievementCategory.CAREER, "office", RarityTier.RARE),
        entry("work_hard_grind", R.string.achievement_work_hard_grind_title, R.string.achievement_work_hard_grind_description, AchievementCategory.CAREER, "briefcase", RarityTier.COMMON),
        entry("corporate_exec", R.string.achievement_corporate_exec_title, R.string.achievement_corporate_exec_description, AchievementCategory.CAREER, "office", RarityTier.EPIC),
        entry("tech_titan", R.string.achievement_tech_titan_title, R.string.achievement_tech_titan_description, AchievementCategory.CAREER, "office", RarityTier.EPIC),
        entry("medical_chief", R.string.achievement_medical_chief_title, R.string.achievement_medical_chief_description, AchievementCategory.CAREER, "medical", RarityTier.EPIC),
        entry("senior_partner", R.string.achievement_senior_partner_title, R.string.achievement_senior_partner_description, AchievementCategory.CAREER, "gavel", RarityTier.EPIC),
        entry("stage_headliner", R.string.achievement_stage_headliner_title, R.string.achievement_stage_headliner_description, AchievementCategory.CAREER, "star", RarityTier.EPIC),
        entry("sports_legend", R.string.achievement_sports_legend_title, R.string.achievement_sports_legend_description, AchievementCategory.CAREER, "trophy", RarityTier.EPIC),
        entry("licensed_pro", R.string.achievement_licensed_pro_title, R.string.achievement_licensed_pro_description, AchievementCategory.CAREER, "briefcase", RarityTier.UNCOMMON),
        entry("license_collector", R.string.achievement_license_collector_title, R.string.achievement_license_collector_description, AchievementCategory.CAREER, "office", RarityTier.EPIC),
        entry("trade_certified", R.string.achievement_trade_certified_title, R.string.achievement_trade_certified_description, AchievementCategory.CAREER, "briefcase", RarityTier.COMMON),
        entry("happy_retirement", R.string.achievement_happy_retirement_title, R.string.achievement_happy_retirement_description, AchievementCategory.CAREER, "sunset", RarityTier.UNCOMMON),
        entry("business_founder", R.string.achievement_business_founder_title, R.string.achievement_business_founder_description, AchievementCategory.CAREER, "office", RarityTier.UNCOMMON),
        entry("enterprise_mogul", R.string.achievement_enterprise_mogul_title, R.string.achievement_enterprise_mogul_description, AchievementCategory.CAREER, "crown", RarityTier.LEGENDARY),
        entry("public_mayor", R.string.achievement_public_mayor_title, R.string.achievement_public_mayor_description, AchievementCategory.CAREER, "office", RarityTier.RARE),
        entry("head_of_state", R.string.achievement_head_of_state_title, R.string.achievement_head_of_state_description, AchievementCategory.CAREER, "crown", RarityTier.LEGENDARY),
        entry("viral_sensation", R.string.achievement_viral_sensation_title, R.string.achievement_viral_sensation_description, AchievementCategory.CAREER, "star", RarityTier.RARE),
        entry("global_icon", R.string.achievement_global_icon_title, R.string.achievement_global_icon_description, AchievementCategory.CAREER, "crown", RarityTier.LEGENDARY),
        entry("brand_ambassador_pro", R.string.achievement_brand_ambassador_pro_title, R.string.achievement_brand_ambassador_pro_description, AchievementCategory.CAREER, "briefcase", RarityTier.RARE),
        entry("five_year_tenure", R.string.achievement_five_year_tenure_title, R.string.achievement_five_year_tenure_description, AchievementCategory.CAREER, "briefcase", RarityTier.UNCOMMON),

        // Education (+12)
        entry("honor_roll", R.string.achievement_honor_roll_title, R.string.achievement_honor_roll_description, AchievementCategory.EDUCATION, "star", RarityTier.UNCOMMON),
        entry("summa_cum_laude", R.string.achievement_summa_cum_laude_title, R.string.achievement_summa_cum_laude_description, AchievementCategory.EDUCATION, "graduation_cap", RarityTier.EPIC),
        entry("merit_scholar", R.string.achievement_merit_scholar_title, R.string.achievement_merit_scholar_description, AchievementCategory.EDUCATION, "graduation_cap", RarityTier.UNCOMMON),
        entry("debt_free_grad", R.string.achievement_debt_free_grad_title, R.string.achievement_debt_free_grad_description, AchievementCategory.EDUCATION, "graduation_cap", RarityTier.UNCOMMON),
        entry("intern_pro", R.string.achievement_intern_pro_title, R.string.achievement_intern_pro_description, AchievementCategory.EDUCATION, "briefcase", RarityTier.UNCOMMON),
        entry("passion_virtuoso", R.string.achievement_passion_virtuoso_title, R.string.achievement_passion_virtuoso_description, AchievementCategory.EDUCATION, "star", RarityTier.RARE),
        entry("passion_master", R.string.achievement_passion_master_title, R.string.achievement_passion_master_description, AchievementCategory.EDUCATION, "crown", RarityTier.EPIC),
        entry("skill_double_master", R.string.achievement_skill_double_master_title, R.string.achievement_skill_double_master_description, AchievementCategory.EDUCATION, "shuffle", RarityTier.RARE),
        entry("guitar_virtuoso", R.string.achievement_guitar_virtuoso_title, R.string.achievement_guitar_virtuoso_description, AchievementCategory.EDUCATION, "star", RarityTier.RARE),
        entry("master_chef_skill", R.string.achievement_master_chef_skill_title, R.string.achievement_master_chef_skill_description, AchievementCategory.EDUCATION, "star", RarityTier.RARE),
        entry("code_ninja", R.string.achievement_code_ninja_title, R.string.achievement_code_ninja_description, AchievementCategory.EDUCATION, "star", RarityTier.RARE),
        entry("bestselling_author", R.string.achievement_bestselling_author_title, R.string.achievement_bestselling_author_description, AchievementCategory.EDUCATION, "star", RarityTier.RARE),

        // Family (+14)
        entry("happy_spouse", R.string.achievement_happy_spouse_title, R.string.achievement_happy_spouse_description, AchievementCategory.FAMILY, "heart", RarityTier.UNCOMMON),
        entry("first_pet", R.string.achievement_first_pet_title, R.string.achievement_first_pet_description, AchievementCategory.FAMILY, "heart", RarityTier.COMMON),
        entry("big_house_pets", R.string.achievement_big_house_pets_title, R.string.achievement_big_house_pets_description, AchievementCategory.FAMILY, "family", RarityTier.RARE),
        entry("community_pillar", R.string.achievement_community_pillar_title, R.string.achievement_community_pillar_description, AchievementCategory.FAMILY, "handshake", RarityTier.RARE),
        entry("trusted_ally", R.string.achievement_trusted_ally_title, R.string.achievement_trusted_ally_description, AchievementCategory.FAMILY, "handshake", RarityTier.RARE),
        entry("family_employer", R.string.achievement_family_employer_title, R.string.achievement_family_employer_description, AchievementCategory.FAMILY, "family", RarityTier.RARE),
        entry("trusted_mentor", R.string.achievement_trusted_mentor_title, R.string.achievement_trusted_mentor_description, AchievementCategory.FAMILY, "handshake", RarityTier.UNCOMMON),
        entry("big_romance", R.string.achievement_big_romance_title, R.string.achievement_big_romance_description, AchievementCategory.FAMILY, "rings", RarityTier.RARE),
        entry("full_house", R.string.achievement_full_house_title, R.string.achievement_full_house_description, AchievementCategory.FAMILY, "family", RarityTier.UNCOMMON),
        entry("heirloom_steward", R.string.achievement_heirloom_steward_title, R.string.achievement_heirloom_steward_description, AchievementCategory.FAMILY, "dynasty", RarityTier.EPIC),
        entry("four_generation_dynasty", R.string.achievement_four_generation_dynasty_title, R.string.achievement_four_generation_dynasty_description, AchievementCategory.FAMILY, "tree", RarityTier.EPIC),
        entry("silver_anniversary", R.string.achievement_silver_anniversary_title, R.string.achievement_silver_anniversary_description, AchievementCategory.FAMILY, "rings", RarityTier.RARE),
        entry("pure_karma", R.string.achievement_pure_karma_title, R.string.achievement_pure_karma_description, AchievementCategory.FAMILY, "heart", RarityTier.EPIC),
        entry("will_prepared", R.string.achievement_will_prepared_title, R.string.achievement_will_prepared_description, AchievementCategory.FAMILY, "dynasty", RarityTier.COMMON),

        // Wealth (+14)
        entry("first_nest_egg", R.string.achievement_first_nest_egg_title, R.string.achievement_first_nest_egg_description, AchievementCategory.WEALTH, "coins", RarityTier.COMMON),
        entry("ten_millionaire", R.string.achievement_ten_millionaire_title, R.string.achievement_ten_millionaire_description, AchievementCategory.WEALTH, "million", RarityTier.LEGENDARY),
        entry("first_car", R.string.achievement_first_car_title, R.string.achievement_first_car_description, AchievementCategory.WEALTH, "portfolio", RarityTier.COMMON),
        entry("luxury_yacht", R.string.achievement_luxury_yacht_title, R.string.achievement_luxury_yacht_description, AchievementCategory.WEALTH, "portfolio", RarityTier.EPIC),
        entry("private_aviator", R.string.achievement_private_aviator_title, R.string.achievement_private_aviator_description, AchievementCategory.WEALTH, "million", RarityTier.LEGENDARY),
        entry("land_baron", R.string.achievement_land_baron_title, R.string.achievement_land_baron_description, AchievementCategory.WEALTH, "house", RarityTier.UNCOMMON),
        entry("landlord_tycoon", R.string.achievement_landlord_tycoon_title, R.string.achievement_landlord_tycoon_description, AchievementCategory.WEALTH, "house", RarityTier.RARE),
        entry("prime_credit", R.string.achievement_prime_credit_title, R.string.achievement_prime_credit_description, AchievementCategory.WEALTH, "portfolio", RarityTier.UNCOMMON),
        entry("market_investor", R.string.achievement_market_investor_title, R.string.achievement_market_investor_description, AchievementCategory.WEALTH, "portfolio", RarityTier.RARE),
        entry("country_saver", R.string.achievement_country_saver_title, R.string.achievement_country_saver_description, AchievementCategory.WEALTH, "coins", RarityTier.UNCOMMON),
        entry("zero_overdraft_pro", R.string.achievement_zero_overdraft_pro_title, R.string.achievement_zero_overdraft_pro_description, AchievementCategory.WEALTH, "coins", RarityTier.RARE),
        entry("luxury_living", R.string.achievement_luxury_living_title, R.string.achievement_luxury_living_description, AchievementCategory.WEALTH, "million", RarityTier.RARE),
        entry("remittance_hero", R.string.achievement_remittance_hero_title, R.string.achievement_remittance_hero_description, AchievementCategory.WEALTH, "coins", RarityTier.UNCOMMON),
        entry("bankruptcy_survivor", R.string.achievement_bankruptcy_survivor_title, R.string.achievement_bankruptcy_survivor_description, AchievementCategory.WEALTH, "portfolio", RarityTier.EPIC),

        // Longevity (+8)
        entry("sweet_sixteen", R.string.achievement_sweet_sixteen_title, R.string.achievement_sweet_sixteen_description, AchievementCategory.LONGEVITY, "calendar", RarityTier.COMMON),
        entry("quarter_century", R.string.achievement_quarter_century_title, R.string.achievement_quarter_century_description, AchievementCategory.LONGEVITY, "calendar", RarityTier.COMMON),
        entry("vital_elder", R.string.achievement_vital_elder_title, R.string.achievement_vital_elder_description, AchievementCategory.LONGEVITY, "sunset", RarityTier.RARE),
        entry("joyful_senior", R.string.achievement_joyful_senior_title, R.string.achievement_joyful_senior_description, AchievementCategory.LONGEVITY, "sunset", RarityTier.RARE),
        entry("quest_streak_5", R.string.achievement_quest_streak_5_title, R.string.achievement_quest_streak_5_description, AchievementCategory.LONGEVITY, "calendar", RarityTier.UNCOMMON),
        entry("quest_streak_10", R.string.achievement_quest_streak_10_title, R.string.achievement_quest_streak_10_description, AchievementCategory.LONGEVITY, "crown", RarityTier.EPIC),
        entry("bucket_list_3", R.string.achievement_bucket_list_3_title, R.string.achievement_bucket_list_3_description, AchievementCategory.LONGEVITY, "calendar", RarityTier.RARE),
        entry("milestone_collector", R.string.achievement_milestone_collector_title, R.string.achievement_milestone_collector_description, AchievementCategory.LONGEVITY, "sunset", RarityTier.RARE),

        // Mischief (+10)
        entry("first_heist_payday", R.string.achievement_first_heist_payday_title, R.string.achievement_first_heist_payday_description, AchievementCategory.MISCHIEF, "handcuffs", RarityTier.UNCOMMON),
        entry("kingpin_notoriety", R.string.achievement_kingpin_notoriety_title, R.string.achievement_kingpin_notoriety_description, AchievementCategory.MISCHIEF, "handcuffs", RarityTier.EPIC),
        entry("double_life_agent", R.string.achievement_double_life_agent_title, R.string.achievement_double_life_agent_description, AchievementCategory.MISCHIEF, "shield", RarityTier.UNCOMMON),
        entry("master_of_disguise", R.string.achievement_master_of_disguise_title, R.string.achievement_master_of_disguise_description, AchievementCategory.MISCHIEF, "shield", RarityTier.RARE),
        entry("bluff_artist", R.string.achievement_bluff_artist_title, R.string.achievement_bluff_artist_description, AchievementCategory.MISCHIEF, "repeat", RarityTier.RARE),
        entry("prison_veteran", R.string.achievement_prison_veteran_title, R.string.achievement_prison_veteran_description, AchievementCategory.MISCHIEF, "handcuffs", RarityTier.RARE),
        entry("escape_artist", R.string.achievement_escape_artist_title, R.string.achievement_escape_artist_description, AchievementCategory.MISCHIEF, "door", RarityTier.EPIC),
        entry("bail_jumper", R.string.achievement_bail_jumper_title, R.string.achievement_bail_jumper_description, AchievementCategory.MISCHIEF, "shield", RarityTier.UNCOMMON),
        entry("feud_starter", R.string.achievement_feud_starter_title, R.string.achievement_feud_starter_description, AchievementCategory.MISCHIEF, "repeat", RarityTier.RARE),
        entry("martial_champion", R.string.achievement_martial_champion_title, R.string.achievement_martial_champion_description, AchievementCategory.MISCHIEF, "shield", RarityTier.RARE),

        // Worldly (+4)
        entry("triple_passport", R.string.achievement_triple_passport_title, R.string.achievement_triple_passport_description, AchievementCategory.WORLDLY, "passport", RarityTier.EPIC),
        entry("licensed_driver", R.string.achievement_licensed_driver_title, R.string.achievement_licensed_driver_description, AchievementCategory.WORLDLY, "world", RarityTier.COMMON),
        entry("world_explorer", R.string.achievement_world_explorer_title, R.string.achievement_world_explorer_description, AchievementCategory.WORLDLY, "globe_travel", RarityTier.EPIC),
        entry("ten_years_abroad", R.string.achievement_ten_years_abroad_title, R.string.achievement_ten_years_abroad_description, AchievementCategory.WORLDLY, "globe", RarityTier.RARE)
    )

    fun byId(id: String): Achievement? = all.find { it.id == id }
}
