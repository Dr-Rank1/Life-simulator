package com.maisha.game.domain

import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM proxy for the 50+ year memory soak — verifies capped lists stay bounded without UI.
 * Device heap profiling still recommended; see docs/PERFORMANCE_AUDIT.md (Prompt 49).
 */
class MemorySoakTest {

    @Test
    fun fiftyAgeUps_eventLogStaysWithinCap() {
        val engine = TestFixtures.gameEngine()
        var character = TestFixtures.character(
            age = 20,
            stats = Stats(money = 50_000, smarts = 60, health = 70, happiness = 60),
            education = com.maisha.game.data.model.EducationState(stage = SchoolStage.GRADUATED),
            career = com.maisha.game.data.model.CareerState(
                currentJob = TestFixtures.job(),
                yearsAtCurrentJob = 3
            )
        )
        val progress = AchievementCatalog.all.map {
            AchievementProgress(achievementId = it.id, unlocked = false, unlockedAt = null)
        }

        repeat(55) {
            val outcome = engine.ageUp(character, emptySet(), progress, slotId = 0)
            character = outcome.character.copy(
                eventLog = EventLogCap.trim(outcome.character.eventLog)
            )
        }

        assertTrue(
            "eventLog should stay <= ${EventLogCap.MAX_ENTRIES}, was ${character.eventLog.size}",
            character.eventLog.size <= EventLogCap.MAX_ENTRIES
        )
    }

    @Test
    fun legacyChain_ancestryHistoryStaysWithinCap() {
        var history = emptyList<AncestryEntry>()
        repeat(30) { index ->
            val gen = index + 1
            history = AncestryHistoryCap.trim(
                history + AncestryEntry(
                    generationNumber = gen,
                    characterName = "Gen $gen",
                    countryCode = "KE",
                    ageAtDeath = 80,
                    cause = "OLD_AGE"
                )
            )
        }
        assertTrue(history.size <= AncestryHistoryCap.MAX_ENTRIES)
    }

    @Test
    fun repeatedMilestones_perPersonStaysWithinCap() {
        var milestones = emptyList<com.maisha.game.data.model.RelationshipMilestone>()
        repeat(40) { year ->
            milestones = RelationshipMilestoneCap.trim(
                milestones + com.maisha.game.data.model.RelationshipMilestone(
                    ageAtEvent = 20 + year,
                    kind = com.maisha.game.data.model.MilestoneKind.BIG_ARGUMENT.name,
                    subjectName = "Pat"
                )
            )
        }
        assertTrue(
            "milestones should stay <= ${RelationshipMilestoneCap.MAX_ENTRIES}, was ${milestones.size}",
            milestones.size <= RelationshipMilestoneCap.MAX_ENTRIES
        )
    }

    @Test
    fun hundredYearLife_twentyTimes_memoryAndCapsStayBounded() {
        val engine = TestFixtures.gameEngine()
        val progress = AchievementCatalog.all.map {
            AchievementProgress(achievementId = it.id, unlocked = false, unlockedAt = null)
        }
        val runtime = Runtime.getRuntime()
        System.gc()
        val heapBeforeBytes = runtime.totalMemory() - runtime.freeMemory()
        val startNs = System.nanoTime()

        var totalYears = 0
        var maxEventLogSize = 0
        repeat(20) { runIndex ->
            var character = TestFixtures.character(
                age = 0,
                stats = Stats(money = 25_000 + runIndex * 1_000, smarts = 60, health = 80, happiness = 70),
                family = listOf(
                    TestFixtures.person(id = "mom_$runIndex", relation = com.maisha.game.data.model.RelationType.MOTHER, age = 26),
                    TestFixtures.person(id = "dad_$runIndex", relation = com.maisha.game.data.model.RelationType.FATHER, age = 28)
                )
            )
            repeat(100) {
                val outcome = engine.ageUp(character, emptySet(), progress, slotId = runIndex % 3)
                character = outcome.character.copy(
                    eventLog = EventLogCap.trim(outcome.character.eventLog),
                    ancestryHistory = AncestryHistoryCap.trim(outcome.character.ancestryHistory)
                )
                totalYears++
                if (character.eventLog.size > maxEventLogSize) {
                    maxEventLogSize = character.eventLog.size
                }
                assertTrue(
                    "eventLog exceeded cap on run=$runIndex: ${character.eventLog.size}",
                    character.eventLog.size <= EventLogCap.MAX_ENTRIES
                )
                assertTrue(
                    "ancestryHistory exceeded cap on run=$runIndex: ${character.ancestryHistory.size}",
                    character.ancestryHistory.size <= AncestryHistoryCap.MAX_ENTRIES
                )
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        System.gc()
        Thread.sleep(50)
        val heapAfterBytes = runtime.totalMemory() - runtime.freeMemory()
        val heapDeltaMb = (heapAfterBytes - heapBeforeBytes) / (1024.0 * 1024.0)
        println(
            "[SOAK] runs=20 yearsEach=100 totalTicks=$totalYears elapsed=${"%.1f".format(elapsedMs)}ms " +
                "maxEventLog=$maxEventLogSize heapDelta=${"%.2f".format(heapDeltaMb)}MB"
        )
        assertTrue("Expected 2000 total age-up ticks", totalYears == 2000)
        assertTrue("Retained heap delta ${"%.2f".format(heapDeltaMb)}MB unexpectedly high (>64MB)", heapDeltaMb < 64.0)
    }
}
