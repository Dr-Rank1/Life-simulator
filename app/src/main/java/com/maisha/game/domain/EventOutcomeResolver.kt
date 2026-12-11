package com.maisha.game.domain

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.EventOutcome

/** Qualitative probability bracket displayed when [EventChoice.visibleOdds] is enabled. */
enum class OddsTier {
    SAFE,
    RISKY,
    LONG_SHOT
}

data class ChoiceOddsSummary(
    val favorableProbability: Float,
    val tier: OddsTier
)

/**
 * Pure-Kotlin weighted outcome selector and odds calculator for Schema 2.0 `choice.outcomes`.
 */
object EventOutcomeResolver {

    /**
     * Computes effective integer weight for a single [outcome] on [character] after applying all
     * matching `"+10 if <cond>"` [EventOutcome.modifiers]. Never drops below 0.
     */
    fun effectiveWeight(outcome: EventOutcome, character: Character): Int {
        var total = outcome.weight.coerceAtLeast(0)
        for (rawMod in outcome.modifiers) {
            val mod = EventConditionEngine.parseModifier(rawMod).getOrNull() ?: continue
            if (EventConditionEngine.evaluate(mod.condition, character)) {
                total += mod.weightDelta
            }
        }
        return total.coerceAtLeast(0)
    }

    fun selectOutcome(
        choice: EventChoice,
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): EventOutcome? = selectOutcome(choice, character, rng.nextFloat())

    /**
     * Picks one [EventOutcome] according to character-adjusted weights using [randomRoll] (`0f..1f`).
     * Returns `null` when [choice.outcomes] is empty.
     */
    fun selectOutcome(
        choice: EventChoice,
        character: Character,
        randomRoll: Float
    ): EventOutcome? {
        if (choice.outcomes.isEmpty()) return null
        val rawWeights = choice.outcomes.map { effectiveWeight(it, character) }
        val sum = rawWeights.sum()
        val normalizedWeights = if (sum > 0) rawWeights else List(choice.outcomes.size) { 1 }
        val total = normalizedWeights.sum()
        val target = (randomRoll.coerceIn(0f, 0.999999f) * total).toInt()
        var cursor = 0
        for (i in choice.outcomes.indices) {
            cursor += normalizedWeights[i]
            if (target < cursor) {
                return choice.outcomes[i]
            }
        }
        return choice.outcomes.last()
    }

    fun materializeChoice(
        choice: EventChoice,
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): EventChoice = materializeChoice(choice, character, rng.nextFloat())

    /**
     * Materializes a selected [EventOutcome] into a flat [EventChoice] with `outcomes = emptyList()`
     * so UI Result previews and `GameEngine.applyChoice` share the exact same rolled result.
     */
    fun materializeChoice(
        choice: EventChoice,
        character: Character,
        randomRoll: Float
    ): EventChoice {
        val outcome = selectOutcome(choice, character, randomRoll) ?: return choice
        val mergedStats = LinkedHashMap(choice.statEffects)
        outcome.statEffects.forEach { (key, delta) ->
            mergedStats[key] = (mergedStats[key] ?: 0) + delta
        }
        val mergedSkillXp = LinkedHashMap(choice.skillXp)
        outcome.skillXp.forEach { (skill, xp) ->
            mergedSkillXp[skill] = (mergedSkillXp[skill] ?: 0) + xp
        }
        return choice.copy(
            resultText = outcome.resultText,
            statEffects = mergedStats,
            karmaEffect = choice.karmaEffect + outcome.karmaEffect,
            skillXp = mergedSkillXp,
            gpaEffect = choice.gpaEffect + outcome.gpaEffect,
            siblingRelationshipEffect = choice.siblingRelationshipEffect + outcome.siblingRelationshipEffect,
            performanceEffect = choice.performanceEffect + outcome.performanceEffect,
            conditionEffect = choice.conditionEffect + outcome.conditionEffect,
            targetAssetType = outcome.targetAssetType ?: choice.targetAssetType,
            familyRelationshipEffect = choice.familyRelationshipEffect + outcome.familyRelationshipEffect,
            spouseRelationshipEffect = choice.spouseRelationshipEffect + outcome.spouseRelationshipEffect,
            childRelationshipEffect = choice.childRelationshipEffect + outcome.childRelationshipEffect,
            triggersHaveChild = choice.triggersHaveChild || outcome.triggersHaveChild,
            triggersCrime = outcome.triggersCrime ?: choice.triggersCrime,
            triggersIllnessRoll = choice.triggersIllnessRoll || outcome.triggersIllnessRoll,
            triggersExpulsion = choice.triggersExpulsion || outcome.triggersExpulsion,
            triggersDropout = choice.triggersDropout || outcome.triggersDropout,
            doctorCareTier = outcome.doctorCareTier ?: choice.doctorCareTier,
            relocateToCountry = outcome.relocateToCountry ?: choice.relocateToCountry,
            forceConditionValue = outcome.forceConditionValue ?: choice.forceConditionValue,
            economicShift = outcome.economicShift ?: choice.economicShift,
            paroleEffect = choice.paroleEffect + outcome.paroleEffect,
            grantHeirloom = outcome.grantHeirloom ?: choice.grantHeirloom,
            followerEffect = choice.followerEffect + outcome.followerEffect,
            businessValuationEffect = choice.businessValuationEffect + outcome.businessValuationEffect,
            businessRevenueEffect = choice.businessRevenueEffect + outcome.businessRevenueEffect,
            portfolioReturnPercent = outcome.portfolioReturnPercent ?: choice.portfolioReturnPercent,
            universityMajor = outcome.universityMajor ?: choice.universityMajor,
            universityFunding = outcome.universityFunding ?: choice.universityFunding,
            examPrepAction = outcome.examPrepAction ?: choice.examPrepAction,
            expulsionHearingAction = outcome.expulsionHearingAction ?: choice.expulsionHearingAction,
            careerTrackStart = outcome.careerTrackStart ?: choice.careerTrackStart,
            officePoliticsAction = outcome.officePoliticsAction ?: choice.officePoliticsAction,
            fameEventAction = outcome.fameEventAction ?: choice.fameEventAction,
            setsConsequenceFlag = outcome.setsConsequenceFlag ?: choice.setsConsequenceFlag,
            clearsConsequenceFlag = outcome.clearsConsequenceFlag ?: choice.clearsConsequenceFlag,
            parentalTrustEffect = choice.parentalTrustEffect + outcome.parentalTrustEffect,
            aptitudeBoost = outcome.aptitudeBoost ?: choice.aptitudeBoost,
            schedules = choice.schedules + outcome.schedules,
            relationshipEffect = choice.relationshipEffect + outcome.relationshipEffect,
            outcomes = emptyList()
        )
    }

    /**
     * Computes the character's current probability tier (`Safe`, `Risky`, `Long shot`) for
     * choices that set `visibleOdds = true`.
     */
    fun computeOddsSummary(choice: EventChoice, character: Character): ChoiceOddsSummary? {
        if (!choice.visibleOdds || choice.outcomes.isEmpty()) return null
        val weights = choice.outcomes.map { effectiveWeight(it, character) }
        val total = weights.sum().takeIf { it > 0 } ?: choice.outcomes.size
        val useEqual = weights.sum() <= 0
        val scores = choice.outcomes.map { outcomeScore(it) }
        val minScore = scores.minOrNull() ?: 0
        val maxScore = scores.maxOrNull() ?: 0

        var favorableWeight = 0
        choice.outcomes.forEachIndexed { idx, outcome ->
            val w = if (useEqual) 1 else weights[idx]
            val favorable = if (maxScore > minScore && maxScore <= 0) {
                scores[idx] == maxScore
            } else {
                isFavorableOutcome(outcome)
            }
            if (favorable) favorableWeight += w
        }
        val probability = (favorableWeight.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val tier = when {
            probability >= 0.70f -> OddsTier.SAFE
            probability >= 0.35f -> OddsTier.RISKY
            else -> OddsTier.LONG_SHOT
        }
        return ChoiceOddsSummary(favorableProbability = probability, tier = tier)
    }

    private fun isFavorableOutcome(outcome: EventOutcome): Boolean {
        if (outcome.triggersCrime != null || outcome.triggersExpulsion || outcome.triggersDropout) {
            return false
        }
        val money = outcome.statEffects["money"] ?: 0
        val health = outcome.statEffects["health"] ?: 0
        if (money < 0 || health < 0) return false
        return outcomeScore(outcome) >= 0
    }

    private fun outcomeScore(outcome: EventOutcome): Int {
        var score = 0
        outcome.statEffects.forEach { (key, value) ->
            score += if (key == "money") (value / 500) else value * 4
        }
        score += outcome.karmaEffect * 3
        score += outcome.skillXp.values.sum() * 4
        score += outcome.performanceEffect * 3
        score += outcome.relationshipEffect * 3
        score += outcome.familyRelationshipEffect * 3
        score += outcome.spouseRelationshipEffect * 3
        score += outcome.childRelationshipEffect * 3
        score += outcome.siblingRelationshipEffect * 3
        if (outcome.triggersCrime != null) score -= 40
        if (outcome.triggersExpulsion || outcome.triggersDropout) score -= 35
        return score
    }
}
