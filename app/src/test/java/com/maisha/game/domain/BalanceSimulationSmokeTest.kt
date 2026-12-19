package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Normal-suite balance smoke test (Prompt 22):
 * Runs 500 simulated lives across all 15 countries and all 5 player policies,
 * asserting money/stat/age/inertness invariants, zero exceptions, and JVM age-up latency < 20ms p95.
 */
class BalanceSimulationSmokeTest {

    @Test
    fun smoke500Lives_invariantsAndLatencyPassUnderBudget() {
        val countries = CountryCatalog.all().map { it.code }
        val livesPerCountry = 34 // 34 * 15 = 510 lives (>= 500)
        val summary = SimulationHarness.run(
            livesPerCountry = livesPerCountry,
            countries = countries,
            worldEnabled = true,
            parallelism = 1
        )
        println(
            "[SMOKE] lives=${summary.totalLives} ageUps=${summary.totalAgeUps} elapsed=${summary.elapsedMs}ms " +
                "p50=${"%.3f".format(summary.ageUpP50Ms)}ms p95=${"%.3f".format(summary.ageUpP95Ms)}ms max=${"%.3f".format(summary.ageUpMaxMs)}ms"
        )

        assertTrue("Expected >= 500 simulated lives, got ${summary.totalLives}", summary.totalLives >= 500)
        assertTrue(
            "Smoke test took ${summary.elapsedMs}ms (> 60,000ms budget)",
            summary.elapsedMs < 60_000L
        )
        assertTrue(
            "Age-up p95 latency ${"%.2f".format(summary.ageUpP95Ms)}ms exceeds 20.0ms JVM budget",
            summary.ageUpP95Ms < 20.0
        )
    }
}
