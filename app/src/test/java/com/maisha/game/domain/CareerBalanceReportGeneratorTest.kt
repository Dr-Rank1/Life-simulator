package com.maisha.game.domain

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Generates `docs/CAREER_BALANCE_REPORT.md` + `docs/balance/career_*.csv` + `docs/BALANCE_CHANGELOG.md`
 * across all 6 career policies and all 15 countries without modifying any balance constants (Prompt 61).
 * Pass `-Dmaisha.careerLivesPerCell=5000` for the full 450,000-life exhaustive sweep.
 */
class CareerBalanceReportGeneratorTest {

    @Test
    fun generateCareerBalanceReport() {
        assumeTrue(
            "Set -Dmaisha.runCareerBalanceReport=true to generate Career Balance Report",
            System.getProperty("maisha.runCareerBalanceReport") == "true"
        )
        val livesPerCell = System.getProperty("maisha.careerLivesPerCell")?.toIntOrNull() ?: 60
        val summary = CareerSimulationHarness.run(
            livesPerPolicyCountry = livesPerCell
        )
        val docsDir = SimulationHarness.resolveDocsDir()
        CareerBalanceReportWriter.writeAll(summary, docsDir)
        assertTrue(File(docsDir, "CAREER_BALANCE_REPORT.md").exists())
        assertTrue(File(docsDir, "BALANCE_CHANGELOG.md").exists())
    }
}
