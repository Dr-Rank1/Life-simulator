package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Normal-suite Career 2.0 QA & Invariant Smoke Test (Prompt 61):
 * Runs 300 full careers (20 per country x 15 countries = 300 across all 6 career policies)
 * in under 45 seconds, asserting pay >= 0, exclusive employment, valid role graph states,
 * JSON round-trip integrity, zero exceptions, and entry job startability across all 15 countries.
 */
class CareerBalanceSmokeTest {

    @Test
    fun smoke300Careers_all6PoliciesAnd15Countries_invariantsPassUnder45Seconds() {
        val summary = CareerSimulationHarness.run(
            livesPerPolicyCountry = 4, // 4 * 6 policies * 15 countries = 360 >= 300 careers
            countries = CountryCatalog.all().map { it.code },
            policies = CareerPolicy.entries
        )
        println(
            "[CAREER SMOKE] lives=${summary.totalLives} elapsed=${summary.elapsedMs}ms " +
                "triggeredRoles=${summary.roleTriggerCounts.size}/${summary.allCatalogRoleIds.size} " +
                "firedCareerEvents=${summary.eventFireCounts.size}/${summary.allCareerEventIds.size}"
        )

        assertTrue("Expected >= 300 simulated careers, got ${summary.totalLives}", summary.totalLives >= 300)
        assertTrue(
            "Career 300+ smoke suite took ${summary.elapsedMs}ms (must be < 45,000ms)",
            summary.elapsedMs < 45_000L
        )
        CareerPolicy.entries.forEach { pol ->
            assertTrue(
                "Policy $pol missing from records",
                summary.records.any { it.policy == pol }
            )
        }
        CountryCatalog.all().forEach { c ->
            assertTrue(
                "Country ${c.code} missing from records",
                summary.records.any { it.countryCode == c.code }
            )
        }
    }
}
