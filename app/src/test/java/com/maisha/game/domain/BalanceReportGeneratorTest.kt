package com.maisha.game.domain

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Generates `docs/BALANCE_REPORT.md` and `docs/balance/` CSV files across 5,000 lives per country
 * (75,000 total lives). Invoked explicitly via `-Dmaisha.runBalanceReport=true` so normal CI stays fast.
 */
class BalanceReportGeneratorTest {

    @Test
    fun generateFullBalanceReport() {
        assumeTrue(
            "Set -Dmaisha.runBalanceReport=true to run the 75,000-life balance report",
            System.getProperty("maisha.runBalanceReport") == "true"
        )
        val livesPerCountry = System.getProperty("maisha.livesPerCountry")?.toIntOrNull() ?: 5_000
        val worldOffLivesPerCountry = System.getProperty("maisha.worldOffLivesPerCountry")?.toIntOrNull()
            ?: (livesPerCountry / 5).coerceAtLeast(200)
        val summary = SimulationHarness.run(
            livesPerCountry = livesPerCountry,
            worldEnabled = true
        )
        val worldOffSummary = SimulationHarness.run(
            livesPerCountry = worldOffLivesPerCountry,
            worldEnabled = false
        )
        val docsDir = SimulationHarness.resolveDocsDir()
        SimulationReportWriter.writeAll(summary, docsDir, worldOffSummary)
        assertTrue("Expected docs/BALANCE_REPORT.md", java.io.File(docsDir, "BALANCE_REPORT.md").exists())
    }
}
