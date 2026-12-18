package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.YearSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyLifeEngineTest {

    @Test
    fun generateDailyProfile_isDeterministicPerUtcDateAndDistinctAcrossDays() {
        val dateA = LocalDate.of(2026, 5, 14)
        val dateB = LocalDate.of(2026, 5, 15)

        val run1 = DailyLifeEngine.generateDailyProfile(dateA)
        val run2 = DailyLifeEngine.generateDailyProfile(dateA)
        val nextDay = DailyLifeEngine.generateDailyProfile(dateB)

        assertEquals(run1.dayNumber, run2.dayNumber)
        assertEquals(run1.seed, run2.seed)
        assertEquals(run1.character, run2.character)
        assertEquals(run1.archetype, run2.archetype)

        assertEquals(run1.dayNumber + 1, nextDay.dayNumber)
        assertNotEquals(run1.seed, nextDay.seed)
        assertNotEquals(run1.character.name, nextDay.character.name)
    }

    @Test
    fun buildDailyShareText_isSpoilerFreeAndFormattedPredictably() {
        val line = DailyLifeEngine.buildDailyShareText(
            dayNumber = 345,
            age = 71,
            score = 8_420
        )
        assertEquals("Maisha Daily #345 - Age 71 - Score 8,420", line)
    }

    @Test
    fun computeLifeScore_rewardsAgeWealthHappinessAndLegacyFairlyAcrossCurrencies() {
        val shortPoor = TestFixtures.character(
            age = 18,
            countryCode = "US",
            stats = Stats(happiness = 35, karma = 40)
        )
        val wealthyHappyElderKe = TestFixtures.character(
            age = 84,
            countryCode = "KE",
            stats = Stats(happiness = 90, karma = 92),
            family = listOf(
                TestFixtures.person(relation = RelationType.CHILD),
                TestFixtures.person(id = "c2", relation = RelationType.CHILD)
            )
        ).copy(
            unlockedMilestoneIds = listOf("m1", "m2", "m3", "m4"),
            yearSnapshots = listOf(
                YearSnapshot(age = 40, netWorth = 2_000_000, cash = 500_000, health = 80, happiness = 88, smarts = 70),
                YearSnapshot(age = 70, netWorth = 5_000_000, cash = 1_000_000, health = 75, happiness = 90, smarts = 75)
            )
        )
        val equivalentUsWorth = EconomyScaler.scaleAmount(5_000_000, "US")
        val wealthyHappyElderUs = wealthyHappyElderKe.copy(
            countryCode = "US",
            birthCountryCode = "US"
        )

        val poorScore = DailyLifeEngine.computeLifeScore(shortPoor, netWorth = 100)
        val elderKeScore = DailyLifeEngine.computeLifeScore(wealthyHappyElderKe, netWorth = 5_000_000)
        val elderUsScore = DailyLifeEngine.computeLifeScore(wealthyHappyElderUs, netWorth = equivalentUsWorth)

        assertTrue(elderKeScore.totalScore > poorScore.totalScore)
        assertTrue(elderKeScore.yearsScore > poorScore.yearsScore)
        assertTrue(elderKeScore.wealthScore > poorScore.wealthScore)
        assertTrue(elderKeScore.happinessScore > poorScore.happinessScore)
        assertTrue(elderKeScore.legacyScore > poorScore.legacyScore)
        assertTrue(
            "Cross-currency scaled wealth should yield comparable wealthScore (KE=${elderKeScore.wealthScore}, US=${elderUsScore.wealthScore})",
            kotlin.math.abs(elderKeScore.wealthScore - elderUsScore.wealthScore) <= 60
        )
    }

    @Test
    fun streakEngine_handlesConsecutiveDaysWeeklyFreezeAndResetsCosmeticsOnly() {
        val monday = LocalDate.of(2026, 6, 1) // ISO Monday 2026-W23
        val tuesday = monday.plusDays(1)
        val thursday = monday.plusDays(3) // 1 missed day (Wednesday) -> uses weekly freeze!
        val saturday = monday.plusDays(5) // 1 missed day (Friday) -> same ISO week, freeze already spent -> resets!
        val sampleChar = TestFixtures.character(age = 68, stats = Stats(happiness = 80))

        val day1 = DailyLifeEngine.applyDailyCompletion(DailyStreakState(), monday, sampleChar, 100_000)
        assertEquals(1, day1.updatedStreakState.currentStreak)
        assertFalse(day1.usedWeeklyFreeze)
        assertTrue(day1.newlyUnlockedCosmetics.any { it.id == "ribbon_daily_contender" })

        // Same day completion is idempotent for streak and LP
        val repeatDay1 = DailyLifeEngine.applyDailyCompletion(day1.updatedStreakState, monday, sampleChar, 500_000)
        assertEquals(1, repeatDay1.updatedStreakState.currentStreak)
        assertEquals(0, repeatDay1.legacyPointsAwarded)
        assertTrue(repeatDay1.updatedStreakState.bestScore >= day1.updatedStreakState.bestScore)

        val day2 = DailyLifeEngine.applyDailyCompletion(day1.updatedStreakState, tuesday, sampleChar, 200_000)
        assertEquals(2, day2.updatedStreakState.currentStreak)
        assertFalse(day2.usedWeeklyFreeze)

        // Miss Wednesday, finish Thursday -> weekly freeze keeps streak alive and reaches 3 (unlocks Sunrise Brass frame!)
        val day3Freeze = DailyLifeEngine.applyDailyCompletion(day2.updatedStreakState, thursday, sampleChar, 300_000)
        assertEquals(3, day3Freeze.updatedStreakState.currentStreak)
        assertTrue(day3Freeze.usedWeeklyFreeze)
        assertFalse(day3Freeze.updatedStreakState.hasFreezeAvailable(thursday))
        assertTrue(day3Freeze.newlyUnlockedCosmetics.any { it.id == "frame_sunrise_brass" })

        // Miss Friday inside same ISO week -> freeze already spent -> streak resets to 1
        val dayReset = DailyLifeEngine.applyDailyCompletion(day3Freeze.updatedStreakState, saturday, sampleChar, 300_000)
        assertEquals(1, dayReset.updatedStreakState.currentStreak)
        assertFalse(dayReset.usedWeeklyFreeze)
        assertEquals(3, dayReset.updatedStreakState.bestStreak)

        // Next ISO week (Monday 2026-W24) replenishes freeze and builds streak cleanly
        val nextMonday = LocalDate.of(2026, 6, 8) // 2 days after Saturday -> misses Sunday, uses fresh weekly freeze!
        val nextWeekOutcome = DailyLifeEngine.applyDailyCompletion(dayReset.updatedStreakState, nextMonday, sampleChar, 350_000)
        assertEquals(2, nextWeekOutcome.updatedStreakState.currentStreak)
        assertTrue(nextWeekOutcome.usedWeeklyFreeze)

        // Every reward is strictly cosmetic/meta
        DailyLifeEngine.COSMETIC_MILESTONES.forEach { milestone ->
            assertTrue(milestone.kind == DailyCosmeticKind.RIBBON || milestone.kind == DailyCosmeticKind.PORTRAIT_FRAME)
        }
    }
}
