package com.maisha.game.domain

import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.LifeEventList
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentSafetyAuditTest {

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
        "data/events/wildcard_twists_events.json"
    )

    private fun loadAllAssetEvents(): List<Pair<String, LifeEvent>> {
        return eventAssetPaths.flatMap { relativePath ->
            val file = File("src/main/assets/$relativePath").let {
                if (it.exists()) it else File("app/src/main/assets/$relativePath")
            }
            require(file.exists()) { "Missing asset file: $relativePath" }
            val list = json.decodeFromString<LifeEventList>(file.readText(Charsets.UTF_8))
            list.events.map { relativePath to it }
        }
    }

    @Test
    fun `all authored and twin asset events with sensitive keywords carry required content comfort tags`() {
        val allEvents = loadAllAssetEvents()
        assertTrue(
            "Expected all >= 613 authored events (plus _world twins and scheduled consequences) to be audited, found ${allEvents.size}",
            allEvents.size >= 613
        )

        val failures = mutableListOf<String>()
        allEvents.forEach { (assetPath, event) ->
            val missing = ContentSafetyCatalog.missingRequiredTags(event)
            if (missing.isNotEmpty()) {
                failures += "$assetPath :: ${event.id} is missing tags $missing"
            }
        }
        assertTrue(
            "Events matching sensitive keywords without content_* tags:\n${failures.joinToString("\n")}",
            failures.isEmpty()
        )
    }

    @Test
    fun `no asset event describes actionable suicide or self harm methods`() {
        val allEvents = loadAllAssetEvents()
        val violatingIds = allEvents
            .filter { (_, event) -> ContentSafetyCatalog.containsUnsafeSelfHarmMethod(event) }
            .map { (asset, event) -> "$asset:${event.id}" }

        assertTrue(
            "Safe-messaging violation: events must never describe suicide/self-harm methods: $violatingIds",
            violatingIds.isEmpty()
        )
    }

    @Test
    fun `content comfort toggles filter each sensitive category cleanly in EventRepository`() {
        val allEvents = loadAllAssetEvents().map { it.second }
        val repo = EventRepository.forTesting(FinanceEngine(), allEvents)

        val marriedAdultInUs = TestFixtures.character(
            name = "Alex Rivera",
            age = 30,
            gender = Gender.MALE,
            countryCode = "US",
            stats = Stats(health = 75, happiness = 70, smarts = 70, looks = 68, money = 25_000),
            family = listOf(
                Person(
                    id = "spouse_1",
                    name = "Maya",
                    relation = RelationType.SPOUSE,
                    gender = Gender.FEMALE,
                    age = 29,
                    relationshipLevel = 80
                ),
                Person(
                    id = "parent_1",
                    name = "Elena",
                    relation = RelationType.MOTHER,
                    gender = Gender.FEMALE,
                    age = 58,
                    relationshipLevel = 75
                )
            )
        )
        val prisonAdult = marriedAdultInUs.copy(
            criminalRecord = CriminalRecord(currentlyIncarcerated = true, yearsRemaining = 3)
        )
        val ukAdult = marriedAdultInUs.copy(countryCode = "GB")

        // 1. Violence & crime toggle
        val defaultCrimeIds = repo.getEligibleEvents(30, emptySet(), prisonAdult, ContentComfortSettings())
            .map { it.id }
        assertTrue("Expected crime/prison events when toggle enabled", defaultCrimeIds.contains("prison_yard_fight"))

        val noViolenceIds = repo.getEligibleEvents(
            age = 30,
            usedIds = emptySet(),
            character = prisonAdult,
            contentComfort = ContentComfortSettings(allowViolenceAndCrime = false)
        ).map { it.id }
        assertFalse("prison_yard_fight must be filtered when violence & crime disabled", "prison_yard_fight" in noViolenceIds)
        assertFalse("crime_counterfeit_money_app_scam must be filtered when violence & crime disabled", "crime_counterfeit_money_app_scam" in noViolenceIds)
        assertFalse("wave4_crime_shoplift_opportunity must be filtered when violence & crime disabled", "wave4_crime_shoplift_opportunity" in noViolenceIds)

        // 2. Mature romance toggle
        val defaultRomanceIds = repo.getEligibleEvents(30, emptySet(), marriedAdultInUs, ContentComfortSettings())
            .map { it.id }
        assertTrue("Expected wave4_love_careless_night when mature romance enabled", "wave4_love_careless_night" in defaultRomanceIds)

        val noRomanceIds = repo.getEligibleEvents(
            age = 30,
            usedIds = emptySet(),
            character = marriedAdultInUs,
            contentComfort = ContentComfortSettings(allowMatureRomance = false)
        ).map { it.id }
        assertFalse("wave4_love_careless_night must be filtered when mature romance disabled", "wave4_love_careless_night" in noRomanceIds)
        assertFalse("wave4_love_affair_temptation must be filtered when mature romance disabled", "wave4_love_affair_temptation" in noRomanceIds)

        // 3. Substance use toggle
        val defaultUkIds = repo.getEligibleEvents(30, emptySet(), ukAdult, ContentComfortSettings())
            .map { it.id }
        assertTrue("Expected gb_pub_quiz when substance use enabled", "gb_pub_quiz" in defaultUkIds)

        val noSubstanceIds = repo.getEligibleEvents(
            age = 30,
            usedIds = emptySet(),
            character = ukAdult,
            contentComfort = ContentComfortSettings(allowSubstanceUse = false)
        ).map { it.id }
        assertFalse("gb_pub_quiz must be filtered when substance use disabled", "gb_pub_quiz" in noSubstanceIds)
        assertFalse("college_reunion must be filtered when substance use disabled", "college_reunion" in noSubstanceIds)

        // 4. Death and self-harm references toggle
        val defaultDeathIds = repo.getEligibleEvents(40, emptySet(), marriedAdultInUs.copy(age = 40), ContentComfortSettings())
            .map { it.id }
        assertTrue("Expected parent_health_crisis when death/self-harm refs enabled", "parent_health_crisis" in defaultDeathIds)

        val noDeathIds = repo.getEligibleEvents(
            age = 40,
            usedIds = emptySet(),
            character = marriedAdultInUs.copy(age = 40),
            contentComfort = ContentComfortSettings(allowDeathAndSelfHarm = false)
        ).map { it.id }
        assertFalse("parent_health_crisis must be filtered when death/self-harm refs disabled", "parent_health_crisis" in noDeathIds)
    }

    @Test
    fun `safe messaging detector identifies self harm support triggers and method violations`() {
        val crisisEvent = LifeEvent(
            id = "support_crisis_sample",
            minAge = 18,
            maxAge = 80,
            text = "After months of overwhelming grief, you admit to someone you trust that you are having thoughts of self-harm and need help coping.",
            choices = listOf(
                com.maisha.game.data.model.EventChoice(
                    label = "Reach out to a counselor",
                    resultText = "Opening up helped you find support and take one day at a time."
                )
            ),
            tags = listOf("health", ContentSafetyCatalog.TAG_DEATH_AND_SELF_HARM, ContentSafetyCatalog.TAG_SELF_HARM_SUPPORT)
        )
        assertTrue(ContentSafetyCatalog.requiresSelfHarmSupport(crisisEvent))
        assertFalse(ContentSafetyCatalog.containsUnsafeSelfHarmMethod(crisisEvent))
        assertTrue(
            ContentSafetyCatalog.isEventAllowed(
                crisisEvent,
                ContentComfortSettings(allowDeathAndSelfHarm = true)
            )
        )
        assertFalse(
            ContentSafetyCatalog.isEventAllowed(
                crisisEvent,
                ContentComfortSettings(allowDeathAndSelfHarm = false)
            )
        )

        val unsafeText = "You look up how to hang yourself after losing your job."
        assertTrue(ContentSafetyCatalog.containsUnsafeSelfHarmMethodText(unsafeText))
    }
}
