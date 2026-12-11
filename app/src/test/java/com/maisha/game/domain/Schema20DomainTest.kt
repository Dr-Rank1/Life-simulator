package com.maisha.game.domain

import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.EventOutcome
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.ScheduledEventSpec
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkplacePerson
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Schema20DomainTest {

    private fun richCharacter(countryCode: String = "US"): Character = Character(
        name = "Talia",
        age = 27,
        gender = Gender.FEMALE,
        stats = Stats(health = 78, happiness = 70, smarts = 68, looks = 74, money = 2_000, karma = 55),
        birthYear = 1999,
        countryCode = countryCode,
        birthCountryCode = countryCode,
        avatarConfig = AvatarConfig(0, 0, 0, 0),
        family = listOf(
            Person("mom", "Elena", RelationType.MOTHER, Gender.FEMALE, age = 55, relationshipLevel = 75),
            Person("spouse", "Mateo", RelationType.SPOUSE, Gender.MALE, age = 28, relationshipLevel = 80),
            Person("bf", "Nia", RelationType.BEST_FRIEND, Gender.FEMALE, age = 27, relationshipLevel = 72)
        ),
        assets = listOf(
            Asset("car1", type = AssetType.CAR, name = "Sedan", purchasePrice = 10_000, currentValue = 8_000, monthlyUpkeep = 200)
        ),
        career = CareerState(
            currentJob = Job("j1", "Analyst", SchoolStage.GRADUATED, baseSalary = 25_000),
            companyName = "Atlas Analytics",
            bossRelationship = 60,
            workplaceRoster = listOf(
                WorkplacePerson(id = "boss1", name = "Ms. Sato", role = "Director", isSupervisor = true, relationshipLevel = 60)
            )
        ),
        skills = listOf(
            SkillProgress(SkillType.GUITAR, level = 5),
            SkillProgress(SkillType.PROGRAMMING, level = 12)
        ),
        traits = listOf("SMOOTH_TALKER")
    ).addConsequenceFlag("helpful_neighbor")

    @Test
    fun conditionEngine_evaluatesSkillsTraitsStatsCashFlagsAssetsAndRelations() {
        val usChar = richCharacter("US")
        // skill:GUITAR>=3
        assertTrue(EventConditionEngine.evaluateExpression("skill:GUITAR>=3", usChar))
        assertFalse(EventConditionEngine.evaluateExpression("skill:COOKING>=3", usChar))
        // trait:SMOOTH_TALKER
        assertTrue(EventConditionEngine.evaluateExpression("trait:SMOOTH_TALKER", usChar))
        assertFalse(EventConditionEngine.evaluateExpression("trait:HUSTLER", usChar))
        // stat:smarts>=60
        assertTrue(EventConditionEngine.evaluateExpression("stat:smarts>=60", usChar))
        // cash>=5000 scales by EconomyScaler("US") = 0.25 -> 1250
        assertTrue(EventConditionEngine.evaluateExpression("cash>=5000", usChar))
        // flag, asset, relation & negation
        assertTrue(EventConditionEngine.evaluateExpression("flag:helpful_neighbor", usChar))
        assertTrue(EventConditionEngine.evaluateExpression("asset:CAR", usChar))
        assertFalse(EventConditionEngine.evaluateExpression("asset:PRIVATE_JET", usChar))
        assertTrue(EventConditionEngine.evaluateExpression("relation:spouse", usChar))
        assertTrue(EventConditionEngine.evaluateExpression("!relation:rival", usChar))
    }

    @Test
    fun conditionEngine_rejectsUnknownPrefixesAndBadSyntax() {
        assertTrue(EventConditionEngine.parseCondition("unknown:FOO").isFailure)
        assertTrue(EventConditionEngine.parseCondition("trait:NOT_A_REAL_TRAIT").isFailure)
        assertTrue(EventConditionEngine.parseCondition("skill:DANCING>=2").isFailure)
        assertTrue(EventConditionEngine.parseModifier("bad modifier syntax").isFailure)
        assertTrue(EventConditionEngine.parseModifier("+10 if skill:PROGRAMMING>=2").isSuccess)
    }

    @Test
    fun outcomeResolver_appliesChanceModifiersComputesOddsTierAndMaterializesSingleRoll() {
        val baseChar = richCharacter("US").copy(skills = emptyList())
        val skilledChar = richCharacter("US").copy(
            skills = listOf(SkillProgress(SkillType.PROGRAMMING, level = 6))
        )

        val riskyChoice = EventChoice(
            label = "Audit system code",
            resultText = "Fallback",
            visibleOdds = true,
            outcomes = listOf(
                EventOutcome(
                    id = "win",
                    weight = 30,
                    modifiers = listOf("+60 if skill:PROGRAMMING>=2"),
                    statEffects = mapOf("money" to 5_000, "happiness" to 4),
                    karmaEffect = 3,
                    skillXp = mapOf("PROGRAMMING" to 5),
                    resultText = "Patch deployed cleanly."
                ),
                EventOutcome(
                    id = "fail",
                    weight = 30,
                    statEffects = mapOf("money" to -1_000, "happiness" to -3),
                    resultText = "Server crashed overnight."
                )
            )
        )

        val baseOdds = EventOutcomeResolver.computeOddsSummary(riskyChoice, baseChar)!!
        assertEquals(0.50f, baseOdds.favorableProbability, 0.01f)
        assertEquals(OddsTier.RISKY, baseOdds.tier)

        val skilledOdds = EventOutcomeResolver.computeOddsSummary(riskyChoice, skilledChar)!!
        assertEquals(0.75f, skilledOdds.favorableProbability, 0.01f) // 90 / (90 + 30) = 0.75
        assertEquals(OddsTier.SAFE, skilledOdds.tier)

        val winRoll = EventOutcomeResolver.materializeChoice(riskyChoice, skilledChar, randomRoll = 0.10f)
        assertEquals("Patch deployed cleanly.", winRoll.resultText)
        assertEquals(5_000, winRoll.statEffects["money"])
        assertEquals(3, winRoll.karmaEffect)
        assertEquals(5, winRoll.skillXp["PROGRAMMING"])
        assertTrue(winRoll.outcomes.isEmpty())
    }

    @Test
    fun flavorInterpolator_interpolatesNameNpcPartnerEmployerCityAndCurrency() {
        val character = richCharacter("JP")
        val event = LifeEvent(
            id = "evt_boss",
            minAge = 20,
            maxAge = 60,
            target = "boss",
            text = "{name} met {npcName} at {employer} in {city} while {partnerName} texted about {currency} bills.",
            choices = listOf(
                EventChoice(label = "Reply", resultText = "{npcName} nodded.")
            )
        )

        val resolved = FlavorInterpolator.resolveEvent(event, character)
        assertEquals(
            "Talia met Ms. Sato at Atlas Analytics in Tokyo while Mateo texted about JPY bills.",
            resolved.text
        )
        assertEquals("Ms. Sato nodded.", resolved.choices.single().resultText)
    }

    @Test
    fun gameEngine_appliesKarmaSkillXpTargetRelationshipAndDelayedScheduleLifecycle() = runBlocking {
        val followUpEvent = LifeEvent(
            id = "followup_secret_repay",
            minAge = 25,
            maxAge = 40,
            target = "bestFriend",
            tags = listOf(EventRepository.SCHEDULED_ONLY_TAG, EventRepository.ONE_TIME_TAG),
            text = "{npcName} remembers the favor you kept years ago.",
            choices = listOf(
                EventChoice(label = "Accept thanks", statEffects = mapOf("happiness" to 5), resultText = "Bond deepened.")
            )
        )
        val triggerEvent = LifeEvent(
            id = "trigger_secret",
            minAge = 25,
            maxAge = 40,
            target = "bestFriend",
            text = "{npcName} asks you to keep a quiet confidence.",
            choices = listOf(
                EventChoice(
                    label = "Keep secret",
                    karmaEffect = 7,
                    skillXp = mapOf("GUITAR" to 6),
                    relationshipEffect = 10,
                    schedules = listOf(
                        ScheduledEventSpec(
                            eventId = "followup_secret_repay",
                            afterYears = listOf(2, 2),
                            probability = 1.0f,
                            hint = "{npcName} still appreciates your discretion."
                        )
                    ),
                    resultText = "You promised {npcName} complete confidentiality."
                )
            )
        )

        val repo = EventRepository.forTesting(events = listOf(triggerEvent, followUpEvent))
        val engine = TestFixtures.gameEngine(eventRepository = repo)

        val start = richCharacter("US").copy(age = 27)
        val afterChoice = engine.applyChoice(start, triggerEvent.choices.single(), triggerEvent)

        // Karma applied
        assertEquals(62, afterChoice.stats.karma)
        // Skill XP applied (was 5, +6 = 11)
        assertEquals(11, afterChoice.skills.first { it.type == SkillType.GUITAR }.level)
        // Target relationship applied specifically to bestFriend (was 72 -> 82), spouse unchanged (80)
        assertEquals(82, afterChoice.family.first { it.relation == RelationType.BEST_FRIEND }.relationshipLevel)
        assertEquals(80, afterChoice.family.first { it.relation == RelationType.SPOUSE }.relationshipLevel)
        // Pending scheduled event queued for triggerAge = 29
        assertEquals(1, afterChoice.pendingEvents.size)
        assertEquals("followup_secret_repay", afterChoice.pendingEvents.single().eventId)
        assertEquals(29, afterChoice.pendingEvents.single().triggerAge)
        assertTrue(afterChoice.eventLog.first().contains("Nia"))

        // Scheduled_only event is excluded from normal random draws at age 27
        val normalEligible = repo.getEligibleEvents(27, emptySet(), start)
        assertFalse(normalEligible.any { it.id == "followup_secret_repay" })

        // Age 27 -> 28: not due yet, remains in pendingEvents
        val age28Outcome = engine.ageUp(afterChoice, emptySet(), emptyList(), slotId = 0)
        assertEquals(1, age28Outcome.character.pendingEvents.size)

        // Age 28 -> 29: due now, pops from pendingEvents and surfaces interpolated follow-up event!
        val age29Outcome = engine.ageUp(age28Outcome.character, emptySet(), emptyList(), slotId = 0)
        assertTrue(age29Outcome.character.pendingEvents.isEmpty())
        val surfacedEvents = when (val r = age29Outcome.result) {
            is AgeUpResult.SingleEvent -> listOf(r.event)
            is AgeUpResult.MultipleEvents -> r.events
            AgeUpResult.NoEvent -> emptyList()
        }
        val surfacedFollowUp = surfacedEvents.firstOrNull { it.id == "followup_secret_repay" }
        assertNotNull(surfacedFollowUp)
        assertEquals("Nia remembers the favor you kept years ago.", surfacedFollowUp!!.text)
        assertNull(afterChoice.pendingEvents.singleOrNull { it.eventId == "nonexistent" })
    }
}
