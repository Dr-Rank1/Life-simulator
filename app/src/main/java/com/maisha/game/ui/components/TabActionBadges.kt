package com.maisha.game.ui.components

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.SchoolStage
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap

/**
 * Derives per-tab actionable badge counts from the live [Character] and cash-flow state
 * backing the old `AgeUpHudPillsRow`, keeping navigation dots and counts consistent across
 * both [ActionDockWithCenterAge] and [LeftNavRail].
 */
fun computeTabActionCounts(
    character: Character,
    projectedNetCashFlow: Int
): ImmutableMap<MainTab, Int> {
    if (!character.alive) return persistentMapOf()

    if (character.criminalRecord.currentlyIncarcerated) {
        val familyWaitCount = character.family.count { it.alive && !it.interactedThisYear }
        val map = LinkedHashMap<MainTab, Int>(2)
        if (familyWaitCount > 0) map[MainTab.FAMILY] = familyWaitCount
        map[MainTab.ACTIONS] = 1
        return map.toImmutableMap()
    }

    var careerCount = 0
    if (!character.career.isRetired &&
        character.career.currentJob != null &&
        !character.career.officeWorkActionDoneThisYear
    ) {
        careerCount++
    }
    if (character.career.onPip) {
        careerCount++
    }
    val activeInSchool = character.education.droppedOutFrom == null &&
        !character.education.expelled &&
        (character.education.stage == SchoolStage.UNIVERSITY ||
            (character.education.stage == SchoolStage.PRIMARY && character.age <= 15) ||
            (character.education.stage == SchoolStage.SECONDARY && character.age <= 18 &&
                !(character.education.currentGrade >= 4 &&
                    character.education.kcseGrade != null &&
                    character.age >= 18)))
    if (activeInSchool &&
        !character.education.examPrepDoneThisYear &&
        character.education.pendingExams.any { it.yearsUntilDue <= 0 }
    ) {
        careerCount++
    }

    var assetsCount = 0
    if (character.age >= 18 && projectedNetCashFlow < 0) {
        assetsCount++
    }
    if (character.finance.mobileOverdraftUsed > 0) {
        assetsCount++
    }

    val familyCount = character.family.count { it.alive && !it.interactedThisYear }

    var actionsCount = 0
    if (!character.career.isRetired &&
        character.age >= 14 &&
        !character.career.sideHustleDoneThisYear
    ) {
        actionsCount++
    }
    if (character.stats.health < 40 || character.activeConditions.isNotEmpty()) {
        actionsCount++
    }
    if (character.age in 4..10 && !character.education.aptitudeExploredThisYear) {
        actionsCount++
    }

    val result = LinkedHashMap<MainTab, Int>(4)
    if (careerCount > 0) result[MainTab.CAREER] = careerCount
    if (assetsCount > 0) result[MainTab.ASSETS] = assetsCount
    if (familyCount > 0) result[MainTab.FAMILY] = familyCount
    if (actionsCount > 0) result[MainTab.ACTIONS] = actionsCount
    return result.toImmutableMap()
}
