package com.maisha.game.domain

import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.BucketGoal
import com.maisha.game.data.model.BucketGoalKind
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.FameTier
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BucketListProgressionTest {

    private lateinit var engine: BucketListEngine

    @Before
    fun setup() {
        engine = BucketListEngine()
    }

    private fun testCharacter(
        age: Int = 25,
        money: Int = 100_000,
        karma: Int = 50,
        happiness: Int = 60
    ): Character = TestFixtures.character(
        name = "Kofi Mensah",
        age = age,
        gender = Gender.MALE,
        countryCode = "KE",
        alive = true,
        stats = Stats(
            happiness = happiness,
            health = 80,
            smarts = 70,
            looks = 65,
            money = money,
            karma = karma
        )
    )

    @Test
    fun templates_containsExpectedGoals() {
        val templates = engine.templates()
        assertEquals(7, templates.size)
        assertTrue(templates.any { it.kind == BucketGoalKind.OWN_HOME })
        assertTrue(templates.any { it.kind == BucketGoalKind.REACH_FAME })
        assertTrue(templates.any { it.kind == BucketGoalKind.START_BUSINESS })
        assertTrue(templates.any { it.kind == BucketGoalKind.WIN_OFFICE })
        assertTrue(templates.any { it.kind == BucketGoalKind.RAISE_CHILD })
        assertTrue(templates.any { it.kind == BucketGoalKind.HIT_WEALTH })
        assertTrue(templates.any { it.kind == BucketGoalKind.MASTER_SKILL })
    }

    @Test
    fun availableTemplates_filtersByAgeAndActive() {
        val toddler = testCharacter(age = 5)
        val toddlerTemplates = engine.availableTemplates(toddler)
        assertTrue(toddlerTemplates.isEmpty())

        val child = testCharacter(age = 10)
        val childTemplates = engine.availableTemplates(child)
        assertEquals(1, childTemplates.size)
        assertEquals(BucketGoalKind.MASTER_SKILL, childTemplates.single().kind)

        val adult = testCharacter(age = 30)
        val adultTemplates = engine.availableTemplates(adult)
        assertEquals(7, adultTemplates.size)

        // If already tracking one, it shouldn't appear in available
        val activeGoal = BucketGoal(
            id = "goal_home",
            kind = BucketGoalKind.OWN_HOME,
            templateId = "own_home",
            targetValue = 0,
            commitmentPaid = 5_000,
            completed = false
        )
        val adultWithGoal = adult.copy(bucketList = listOf(activeGoal))
        val filtered = engine.availableTemplates(adultWithGoal)
        assertEquals(6, filtered.size)
        assertFalse(filtered.any { it.kind == BucketGoalKind.OWN_HOME })
    }

    @Test
    fun adopt_successDeductsFundsAndAddsGoal() {
        val character = testCharacter(money = 50_000)
        val result = engine.adopt(character, "own_home")
        assertTrue(result is BucketAdoptResult.Success)

        val updated = (result as BucketAdoptResult.Success).character
        assertEquals(45_000, updated.stats.money)
        assertEquals(1, updated.bucketList.size)
        assertEquals(BucketGoalKind.OWN_HOME, updated.bucketList.first().kind)
        assertTrue(updated.eventLog.first().contains("Committed to a bucket-list goal"))
    }

    @Test
    fun adopt_insufficientFunds() {
        val poorCharacter = testCharacter(money = 1_000)
        val result = engine.adopt(poorCharacter, "own_home")
        assertTrue(result is BucketAdoptResult.InsufficientFunds)
    }

    @Test
    fun adopt_fullWhenMaxActiveReached() {
        val fullCharacter = testCharacter().copy(
            bucketList = listOf(
                BucketGoal(id = "1", kind = BucketGoalKind.OWN_HOME, templateId = "own_home", completed = false),
                BucketGoal(id = "2", kind = BucketGoalKind.REACH_FAME, templateId = "reach_fame", completed = false),
                BucketGoal(id = "3", kind = BucketGoalKind.START_BUSINESS, templateId = "start_business", completed = false)
            )
        )
        val result = engine.adopt(fullCharacter, "win_office")
        assertTrue(result is BucketAdoptResult.Full)
    }

    @Test
    fun adopt_ineligibleForUnderage() {
        val youngTeen = testCharacter(age = 15)
        val result = engine.adopt(youngTeen, "win_office") // Min age 25
        assertTrue(result is BucketAdoptResult.Ineligible)
    }

    @Test
    fun evaluate_ownHomeCompletion() {
        val goal = BucketGoal(
            id = "goal_home",
            kind = BucketGoalKind.OWN_HOME,
            templateId = "own_home",
            completed = false
        )
        val characterWithoutHouse = testCharacter().copy(bucketList = listOf(goal))
        val evaluated1 = engine.evaluate(characterWithoutHouse, netWorth = 50_000)
        assertFalse(evaluated1.bucketList.first().completed)

        val house = Asset(
            id = "house_1",
            name = "Suburban Home",
            type = AssetType.HOUSE,
            purchasePrice = 150_000,
            currentValue = 150_000,
            monthlyUpkeep = 500,
            condition = 85
        )
        val characterWithHouse = characterWithoutHouse.copy(assets = listOf(house))
        val evaluated2 = engine.evaluate(characterWithHouse, netWorth = 200_000)
        assertTrue(evaluated2.bucketList.first().completed)
        assertEquals(55, evaluated2.stats.karma) // +5 karma
        assertEquals(66, evaluated2.stats.happiness) // +6 happiness
        assertTrue(evaluated2.eventLog.first().contains("Bucket list complete: own a home"))
    }

    @Test
    fun evaluate_masterSkillCompletion() {
        val goal = BucketGoal(
            id = "goal_skill",
            kind = BucketGoalKind.MASTER_SKILL,
            templateId = "master_skill",
            completed = false
        )
        val character = testCharacter().copy(
            bucketList = listOf(goal),
            skills = listOf(SkillProgress(type = SkillType.GUITAR, level = 92))
        )
        val evaluated = engine.evaluate(character, netWorth = 50_000)
        assertTrue(evaluated.bucketList.first().completed)
    }

    @Test
    fun evaluate_hitWealthCompletion() {
        val goal = BucketGoal(
            id = "goal_wealth",
            kind = BucketGoalKind.HIT_WEALTH,
            templateId = "hit_wealth",
            targetValue = 1_000_000,
            completed = false
        )
        val character = testCharacter().copy(bucketList = listOf(goal))
        val evaluatedBelow = engine.evaluate(character, netWorth = 800_000)
        assertFalse(evaluatedBelow.bucketList.first().completed)

        val evaluatedAbove = engine.evaluate(character, netWorth = 1_200_000)
        assertTrue(evaluatedAbove.bucketList.first().completed)
    }

    @Test
    fun evaluate_raiseChildAndWinOfficeCompletion() {
        val childGoal = BucketGoal(id = "1", kind = BucketGoalKind.RAISE_CHILD, templateId = "raise_child", completed = false)
        val officeGoal = BucketGoal(id = "2", kind = BucketGoalKind.WIN_OFFICE, templateId = "win_office", completed = false)

        val child = Person(
            id = "child_1",
            name = "Amina",
            age = 5,
            relation = RelationType.CHILD,
            alive = true
        )
        val character = testCharacter().copy(
            bucketList = listOf(childGoal, officeGoal),
            family = listOf(child),
            politics = PoliticalState(currentOffice = PoliticalOffice.MAYOR)
        )

        val evaluated = engine.evaluate(character, netWorth = 50_000)
        assertTrue(evaluated.bucketList.all { it.completed })
    }
}
