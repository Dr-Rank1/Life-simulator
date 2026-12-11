package com.maisha.game.data

import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.HeirloomBuff
import com.maisha.game.data.model.HeirloomSpec
import com.maisha.game.data.model.ProvenanceEntry

/**
 * Pure catalog mapping every heirloom ID in [AssetCatalog.getHeirloomAssets] to its
 * evocative backstory, generational passive buff, and capped stacking rules.
 */
object HeirloomLoreCatalog {

    const val MAX_LUCK_NUDGE = 0.06f
    const val MAX_STUDY_SMARTS = 2
    const val MAX_STUDY_GPA = 0.06f
    const val MAX_CAREER_BONUS = 0.06f
    const val MAX_REL_DECAY_RELIEF = -2
    const val MAX_HEALTH_RISK_RELIEF = -0.08f
    const val MAX_EXPENSE_RELIEF = -0.06f
    const val MAX_STANDING_BONUS = 8

    val SPECS: List<HeirloomSpec> = listOf(
        HeirloomSpec(
            catalogId = "heirloom_pocket_watch",
            storyKey = "heirloom_story_pocket_watch",
            buffKey = "heirloom_buff_pocket_watch",
            buff = HeirloomBuff(luckNudge = 0.02f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_rare_gemstone",
            storyKey = "heirloom_story_rare_gemstone",
            buffKey = "heirloom_buff_rare_gemstone",
            buff = HeirloomBuff(standingBonus = 4)
        ),
        HeirloomSpec(
            catalogId = "heirloom_ancient_manuscript",
            storyKey = "heirloom_story_ancient_manuscript",
            buffKey = "heirloom_buff_ancient_manuscript",
            buff = HeirloomBuff(studySmartsBonus = 1)
        ),
        HeirloomSpec(
            catalogId = "heirloom_ivory_comb",
            storyKey = "heirloom_story_ivory_comb",
            buffKey = "heirloom_buff_ivory_comb",
            buff = HeirloomBuff(relationshipDecayDelta = -1)
        ),
        HeirloomSpec(
            catalogId = "heirloom_gold_signet",
            storyKey = "heirloom_story_gold_signet",
            buffKey = "heirloom_buff_gold_signet",
            buff = HeirloomBuff(careerBonus = 0.02f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_bronze_compass",
            storyKey = "heirloom_story_bronze_compass",
            buffKey = "heirloom_buff_bronze_compass",
            buff = HeirloomBuff(luckNudge = 0.015f, livingExpenseDelta = -0.02f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_master_violin",
            storyKey = "heirloom_story_master_violin",
            buffKey = "heirloom_buff_master_violin",
            buff = HeirloomBuff(relationshipDecayDelta = -1, studyGpaBonus = 0.015f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_calligraphy_set",
            storyKey = "heirloom_story_calligraphy_set",
            buffKey = "heirloom_buff_calligraphy_set",
            buff = HeirloomBuff(studyGpaBonus = 0.025f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_spiced_tea_chest",
            storyKey = "heirloom_story_spiced_tea_chest",
            buffKey = "heirloom_buff_spiced_tea_chest",
            buff = HeirloomBuff(relationshipDecayDelta = -1)
        ),
        HeirloomSpec(
            catalogId = "heirloom_mariner_spyglass",
            storyKey = "heirloom_story_mariner_spyglass",
            buffKey = "heirloom_buff_mariner_spyglass",
            buff = HeirloomBuff(luckNudge = 0.02f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_astronomer_astrolabe",
            storyKey = "heirloom_story_astronomer_astrolabe",
            buffKey = "heirloom_buff_astronomer_astrolabe",
            buff = HeirloomBuff(studySmartsBonus = 1, luckNudge = 0.01f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_weaver_tapestry",
            storyKey = "heirloom_story_weaver_tapestry",
            buffKey = "heirloom_buff_weaver_tapestry",
            buff = HeirloomBuff(standingBonus = 3, livingExpenseDelta = -0.02f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_ceramic_vessel",
            storyKey = "heirloom_story_ceramic_vessel",
            buffKey = "heirloom_buff_ceramic_vessel",
            buff = HeirloomBuff(healthRiskDelta = -0.03f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_foundry_typebox",
            storyKey = "heirloom_story_foundry_typebox",
            buffKey = "heirloom_buff_foundry_typebox",
            buff = HeirloomBuff(careerBonus = 0.025f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_silver_locket",
            storyKey = "heirloom_story_silver_locket",
            buffKey = "heirloom_buff_silver_locket",
            buff = HeirloomBuff(relationshipDecayDelta = -1, healthRiskDelta = -0.02f)
        ),
        HeirloomSpec(
            catalogId = "heirloom_obsidian_chess",
            storyKey = "heirloom_story_obsidian_chess",
            buffKey = "heirloom_buff_obsidian_chess",
            buff = HeirloomBuff(careerBonus = 0.02f, studyGpaBonus = 0.02f)
        )
    )

    private val byCatalogId: Map<String, HeirloomSpec> = SPECS.associateBy { it.catalogId }

    fun specFor(catalogId: String?): HeirloomSpec? = catalogId?.let { byCatalogId[it] }

    fun specForAsset(asset: Asset): HeirloomSpec? {
        if (!asset.isHeirloom) return null
        specFor(asset.catalogId)?.let { return it }
        return AssetCatalog.getHeirloomAssets()
            .firstOrNull { it.name.equals(asset.name, ignoreCase = true) }
            ?.let { specFor(it.id) }
    }

    /** Single-pass capped aggregate of passive buffs across distinct owned heirlooms. */
    fun modifiersFor(character: Character): HeirloomBuff {
        val ownedHeirlooms = character.assets.filter { it.isHeirloom || it.type == AssetType.HEIRLOOM }
        if (ownedHeirlooms.isEmpty()) return HeirloomBuff()
        var luck = 0f
        var smarts = 0
        var gpa = 0f
        var career = 0f
        var relDecay = 0
        var healthRisk = 0f
        var expense = 0f
        var standing = 0
        val seenSpecIds = hashSetOf<String>()
        ownedHeirlooms.forEach { asset ->
            val spec = specForAsset(asset)
            if (spec != null && seenSpecIds.add(spec.catalogId)) {
                luck += spec.buff.luckNudge
                smarts += spec.buff.studySmartsBonus
                gpa += spec.buff.studyGpaBonus
                career += spec.buff.careerBonus
                relDecay += spec.buff.relationshipDecayDelta
                healthRisk += spec.buff.healthRiskDelta
                expense += spec.buff.livingExpenseDelta
                standing += spec.buff.standingBonus
            } else if (spec == null) {
                // Unknown/custom heirloom fallback nudges luck slightly
                luck += 0.01f
            }
        }
        return HeirloomBuff(
            luckNudge = luck.coerceIn(0f, MAX_LUCK_NUDGE),
            studySmartsBonus = smarts.coerceIn(0, MAX_STUDY_SMARTS),
            studyGpaBonus = gpa.coerceIn(0f, MAX_STUDY_GPA),
            careerBonus = career.coerceIn(0f, MAX_CAREER_BONUS),
            relationshipDecayDelta = relDecay.coerceIn(MAX_REL_DECAY_RELIEF, 0),
            healthRiskDelta = healthRisk.coerceIn(MAX_HEALTH_RISK_RELIEF, 0f),
            livingExpenseDelta = expense.coerceIn(MAX_EXPENSE_RELIEF, 0f),
            standingBonus = standing.coerceIn(0, MAX_STANDING_BONUS)
        )
    }

    /** Formats a clean default provenance entry when provenance was missing from older saves. */
    fun fallbackOriginEntry(asset: Asset): ProvenanceEntry = ProvenanceEntry(
        generation = asset.generationAcquired.coerceAtLeast(1),
        ownerName = "Family Founder",
        year = 0,
        countryCode = "XX",
        note = "Entered family vault (${asset.name})"
    )
}
