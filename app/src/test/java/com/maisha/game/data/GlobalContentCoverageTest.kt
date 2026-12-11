package com.maisha.game.data

import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.LifeEventList
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * P35: roster content coverage, placeholder wiring, and ISO country-code consistency.
 */
class GlobalContentCoverageTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val eventAssetPaths = listOf(
        "data/events/starter_events.json",
        "data/events/education_events.json",
        "data/events/career_events.json",
        "data/events/finance_events.json",
        "data/events/relationship_events.json",
        "data/events/general_events.json",
        "data/events/midlife_events.json",
        "data/events/holiday_events.json",
        "data/events/crime_events.json",
        "data/events/wave3_events.json",
        "data/events/wave4_workplace_events.json",
        "data/events/wave4_hobbies_events.json",
        "data/events/wave4_side_hustle_events.json",
        "data/events/wave4_love_sex_events.json",
        "data/events/wave4_children_events.json",
        "data/events/wave4_crime_events.json",
        "data/events/school_life_events.json",
        "data/events/narrative_arcs_events.json",
        "data/events/wildcard_twists_events.json",
        "data/events/legacy_events.json"
    )

    @Test
    fun `every roster country has name pool with at least 40 names per gender`() {
        CountryCatalog.all().forEach { country ->
            val pool = NamePool.getNamePool(country.code)
            assertTrue(
                "${country.code} male names: ${pool.maleFirstNames.size}",
                pool.maleFirstNames.size >= 40
            )
            assertTrue(
                "${country.code} female names: ${pool.femaleFirstNames.size}",
                pool.femaleFirstNames.size >= 40
            )
            assertTrue(
                "${country.code} surnames: ${pool.surnames.size}",
                pool.surnames.size >= 40
            )
        }
    }

    @Test
    fun `every roster country has researched CountryFlavor with transport and exams`() {
        CountryCatalog.all().forEach { country ->
            assertTrue(CountryCatalog.hasResearchedFlavor(country.code))
            val flavor = CountryCatalog.flavorFor(country.code)
            assertTrue(flavor.primaryExamName.isNotBlank())
            assertTrue(flavor.secondaryExamName.isNotBlank())
            assertTrue(flavor.commonTransportMode.isNotBlank())
            assertTrue(flavor.privateHospitalName.isNotBlank())
            assertTrue(flavor.secondaryGradeLabel.isNotBlank())
            assertTrue(flavor.notableHolidays.size >= 2)
        }
    }

    @Test
    fun `unknown country code does not resolve as Kenya`() {
        assertEquals("XX", CountryCatalog.getCountry("ZZ").code)
        assertNotEquals("KE", CountryCatalog.getCountry("ZZ").code)
        assertEquals(
            NamePool.getNamePool("US").maleFirstNames.first(),
            NamePool.getNamePool("ZZ").maleFirstNames.first()
        )
    }

    @Test
    fun `unknown country economy uses neutral baseline not Kenya multiplier`() {
        val unknown = EconomyScaler.scaleAmount(1000, "ZZ")
        val us = EconomyScaler.scaleAmount(1000, "US")
        val ke = EconomyScaler.scaleAmount(1000, "KE")
        assertEquals(us, unknown)
        assertNotEquals(ke, unknown)
    }

    @Test
    fun `country catalog codes align with name pool and economy scaler keys`() {
        val rosterCodes = CountryCatalog.all().map { it.code }.toSet()
        assertTrue(rosterCodes.contains("KE"))
        assertNotEquals(
            "US and KE should have distinct name pools",
            NamePool.getNamePool("US").maleFirstNames.first(),
            NamePool.getNamePool("KE").maleFirstNames.first()
        )
        rosterCodes.forEach { code ->
            assertEquals(code, CountryCatalog.getCountry(code).code)
            assertTrue("Name pool should resolve for $code", NamePool.getNamePool(code).maleFirstNames.isNotEmpty())
        }
    }

    @Test
    fun `all placeholder-bearing events resolve for every roster country`() {
        val events = loadAllEvents()
        val placeholderEvents = events.filter { event ->
            containsKnownPlaceholder(event.text) ||
                event.choices.any { choice ->
                    containsKnownPlaceholder(choice.label) || containsKnownPlaceholder(choice.resultText)
                }
        }
        assertTrue("Expected placeholder events in assets", placeholderEvents.isNotEmpty())

        CountryCatalog.all().forEach { country ->
            placeholderEvents.forEach { event ->
                val resolved = resolveLikeEventRepository(event, country.code)
                assertNotNull("Holiday event should resolve for ${country.code}: ${event.id}", resolved)
                assertNoUnresolvedPlaceholders(resolved!!, "${country.code}/${event.id}")
            }
        }
    }

    @Test
    fun `placeholder events degrade gracefully for unknown country code`() {
        val events = loadAllEvents().filter { event ->
            FlavorInterpolator.HOLIDAY_TAG !in event.tags &&
                (containsKnownPlaceholder(event.text) ||
                    event.choices.any { containsKnownPlaceholder(it.label) || containsKnownPlaceholder(it.resultText) })
        }
        assertTrue(events.isNotEmpty())
        events.forEach { event ->
            val resolved = resolveLikeEventRepository(event, "XX")!!
            assertNoUnresolvedPlaceholders(resolved, "XX/${event.id}")
            val flavor = CountryCatalog.flavorFor("XX")
            if (event.text.contains("{transportMode}")) {
                assertTrue(resolved.text.contains(flavor.commonTransportMode))
            }
            if (event.text.contains("{moneyApp}")) {
                assertTrue(resolved.text.contains(flavor.popularMoneyAppOrBank!!))
            }
        }
    }

    @Test
    fun `ExamNames delegates to same flavor as interpolator`() {
        CountryCatalog.all().forEach { country ->
            val flavor = CountryCatalog.flavorFor(country.code)
            assertEquals(flavor.primaryExamName, ExamNames.primaryExamName(country.code))
            assertEquals(flavor.secondaryExamName, ExamNames.secondaryExamName(country.code))
        }
    }

    @Test
    fun `new job flavor entries are present for ZA and EG`() {
        assertTrue(JobPool.getJobsForCountry("ZA").any { it.id == "minibus_taxi_conductor" })
        assertTrue(JobPool.getJobsForCountry("EG").any { it.id == "microbus_driver" })
    }

    @Test
    fun `new asset flavor entries are present for NG and PH`() {
        assertTrue(AssetCatalog.getAssetsForCountry("NG").any { it.name == "Self-Contain" })
        assertTrue(AssetCatalog.getAssetsForCountry("PH").any { it.name == "Bedspace" })
    }

    @Test
    fun `bundled flavor content json files parse as non-empty string lists`() {
        listOf("car_makes", "insults", "books", "quotes", "streets", "artworks", "wanted", "space_news").forEach { name ->
            val file = File("src/main/assets/data/content/$name.json")
            assertTrue("Missing $name.json", file.exists())
            val items = json.decodeFromString<List<String>>(file.readText())
            assertTrue("$name.json is empty", items.size >= 4)
            assertTrue(items.all { it.isNotBlank() })
        }
    }

    @Test
    fun `all event ids are globally unique across all packs`() {
        val events = loadAllEvents()
        val ids = events.map { it.id }
        val duplicates = ids.groupBy { it }.filter { it.value.size > 1 }.keys
        assertTrue("Duplicate event IDs found: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun `all events have valid age bounds and non-empty choices`() {
        val events = loadAllEvents()
        events.forEach { event ->
            assertTrue("minAge > maxAge in ${event.id}", event.minAge <= event.maxAge)
            assertTrue("minAge < 0 in ${event.id}", event.minAge >= 0)
            assertTrue("choices empty in ${event.id}", event.choices.isNotEmpty())
            event.choices.forEach { choice ->
                assertTrue("blank label in ${event.id}", choice.label.isNotBlank())
                assertTrue("blank resultText in ${event.id}", choice.resultText.isNotBlank())
            }
        }
    }

    @Test
    fun `all prerequisite event tags point to existing events`() {
        val events = loadAllEvents()
        val allIds = events.map { it.id }.toSet()
        val prefix = "requires_event_"
        events.forEach { event ->
            val prereqs = event.tags.filter { it.startsWith(prefix) }.map { it.removePrefix(prefix) }
            prereqs.forEach { prereqId ->
                assertTrue(
                    "Prerequisite event '$prereqId' referenced by '${event.id}' does not exist in event pool",
                    allIds.contains(prereqId)
                )
            }
        }
    }

    private fun loadAllEvents(): List<LifeEvent> =
        eventAssetPaths.flatMap { path -> loadEventsFromAsset(path) }

    private fun loadEventsFromAsset(relativePath: String): List<LifeEvent> {
        val file = File("src/main/assets/$relativePath")
        assertTrue("Missing asset $relativePath at ${file.absolutePath}", file.exists())
        val text = file.readText()
        return json.decodeFromString<LifeEventList>(text).events
    }

    private fun resolveLikeEventRepository(event: LifeEvent, countryCode: String): LifeEvent? {
        if (FlavorInterpolator.HOLIDAY_TAG in event.tags) {
            return FlavorInterpolator.resolveHolidayEvent(event, countryCode)
        }
        return FlavorInterpolator.resolveEvent(event, countryCode)
    }

    private fun containsKnownPlaceholder(text: String): Boolean =
        FlavorInterpolator.containsPlaceholders(text)

    private fun assertNoUnresolvedPlaceholders(event: LifeEvent, label: String) {
        assertFalse("$label text unresolved: ${event.text}", hasBracePlaceholder(event.text))
        event.choices.forEach { choice ->
            assertFalse("$label choice label unresolved: ${choice.label}", hasBracePlaceholder(choice.label))
            assertFalse("$label choice result unresolved: ${choice.resultText}", hasBracePlaceholder(choice.resultText))
        }
    }

    private fun hasBracePlaceholder(text: String): Boolean =
        FlavorInterpolator.knownPlaceholders.any { placeholder -> "{$placeholder}" in text }
}
