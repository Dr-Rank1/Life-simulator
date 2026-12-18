package com.maisha.game.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.ads.AdFrequencyController
import com.maisha.game.ads.SessionAdTracker
import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.local.CollectionsRepository
import com.maisha.game.data.local.DailyLifeRepository
import com.maisha.game.data.local.MetaBonusRepository
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.FameTier
import com.maisha.game.data.model.GraduationHonors
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.RarityTier
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.SkillProgress
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.remote.LeaderboardIds
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DailyLifeAndAdControllerTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private class FakeAdClock(var currentMillis: Long) : AdClock {
        override fun nowMillis(): Long = currentMillis
    }

    @Test
    fun adFrequencyController_enforcesAllPacingRulesWithFakeClock() = runBlocking {
        val context = appContext()
        val fakeClock = FakeAdClock(1_700_000_000_000L)
        val metaRepo = MetaBonusRepository(context)
        val controller = AdFrequencyController(
            metaBonusRepository = metaRepo,
            sessionAdTracker = SessionAdTracker(),
            clock = fakeClock
        )

        val firstDecision = controller.evaluateAgeUpInterstitial()
        assertEquals(AdBlockReason.INSTALL_AGE_UP_GRACE, firstDecision.reason)

        fakeClock.currentMillis += AdPacingPolicy.DAY_ONE_MILLIS + 10_000L
        repeat(19) {
            val d = controller.evaluateAgeUpInterstitial()
            assertFalse(d.shouldShow)
            assertEquals(AdBlockReason.INSTALL_AGE_UP_GRACE, d.reason)
        }

        val duringEvent = controller.evaluateAgeUpInterstitial(isDuringEvent = true)
        assertFalse(duringEvent.shouldShow)
        assertEquals(AdBlockReason.DURING_EVENT, duringEvent.reason)

        val allowed1 = controller.evaluateAgeUpInterstitial()
        assertTrue(allowed1.shouldShow)
        assertEquals(AdBlockReason.ALLOWED, allowed1.reason)

        fakeClock.currentMillis += 60_000L
        val cooldown = controller.evaluateAgeUpInterstitial()
        assertFalse(cooldown.shouldShow)
        assertEquals(AdBlockReason.INTERSTITIAL_COOLDOWN, cooldown.reason)

        controller.recordRewardedAdCompleted()
        fakeClock.currentMillis += 9L * 60L * 1000L
        val rewardedBlocked = controller.evaluateAgeUpInterstitial()
        assertFalse(rewardedBlocked.shouldShow)
        assertEquals(AdBlockReason.REWARDED_COOLDOWN, rewardedBlocked.reason)

        fakeClock.currentMillis += 2L * 60L * 1000L
        assertTrue(controller.evaluateAgeUpInterstitial().shouldShow)

        val onDeath = controller.evaluateAgeUpInterstitial(isCharacterDead = true)
        assertFalse(onDeath.shouldShow)
        assertEquals(AdBlockReason.NEAR_DEATH, onDeath.reason)

        fakeClock.currentMillis += AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS + 1_000L
        assertEquals(AdBlockReason.NEAR_DEATH, controller.evaluateAgeUpInterstitial().reason)
        assertEquals(AdBlockReason.NEAR_DEATH, controller.evaluateAgeUpInterstitial().reason)

        assertTrue(controller.evaluateAgeUpInterstitial().shouldShow)

        fakeClock.currentMillis += AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS + 1_000L
        assertTrue(controller.evaluateAgeUpInterstitial().shouldShow) // #4
        fakeClock.currentMillis += AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS + 1_000L
        assertTrue(controller.evaluateAgeUpInterstitial().shouldShow) // #5
        fakeClock.currentMillis += AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS + 1_000L
        assertTrue(controller.evaluateAgeUpInterstitial().shouldShow) // #6
        fakeClock.currentMillis += AdPacingPolicy.INTERSTITIAL_COOLDOWN_MILLIS + 1_000L
        val seventh = controller.evaluateAgeUpInterstitial()
        assertFalse(seventh.shouldShow)
        assertEquals(AdBlockReason.SESSION_CAP, seventh.reason)
    }

    @Test
    fun dailyLife_playsDeterministicallyEndToEndOfflineAndSupportsDoubleReward() = runBlocking {
        val context = appContext()
        val fakeClock = FakeAdClock(1_780_000_000_000L)
        val utcDate = DailyLifeEngine.todayUtc(fakeClock.currentMillis)

        val metaRepo = MetaBonusRepository(context)
        val settingsRepo = SettingsRepository(context)
        val dailyRepo = DailyLifeRepository(context, metaRepo, fakeClock)
        val collectionsRepo = CollectionsRepository(context, settingsRepo, dailyRepo)
        dailyRepo.clearAll()
        collectionsRepo.clearAll()

        val sampleEvent = LifeEvent(
            id = "daily_deterministic_sample",
            minAge = 1,
            maxAge = 20,
            text = "A neighborhood craft fair opens.",
            choices = listOf(
                EventChoice(
                    label = "Join the booth",
                    resultText = "You learned a lot!",
                    statEffects = mapOf("happiness" to 4, "smarts" to 2)
                )
            )
        )
        val engine = TestFixtures.gameEngine(
            eventRepository = EventRepository.forTesting(events = listOf(sampleEvent))
        )

        val startedRun = dailyRepo.startOrResumeToday(utcDate = utcDate)
        assertFalse(startedRun.completed)
        assertEquals(utcDate.toString(), startedRun.utcDateIso)

        // Deterministic event stream check: playing 5 age-ups twice from same UTC seed produces identical outcomes
        var simA = startedRun.character
        var simB = DailyLifeEngine.generateDailyProfile(utcDate).character
        repeat(5) { idx ->
            val outA = engine.ageUp(simA, emptySet(), emptyList(), slotId = 3)
            val outB = engine.ageUp(simB, emptySet(), emptyList(), slotId = 3)
            assertEquals("Age-up #$idx mismatch", outA.character, outB.character)
            assertEquals("Event mismatch at #$idx", outA.result, outB.result)
            simA = outA.character
            simB = outB.character
        }

        dailyRepo.saveDailyProgress(simA, emptySet(), utcDate)
        val deceased = simA.copy(alive = false, age = 62, stats = simA.stats.copy(happiness = 85))
        val completion = dailyRepo.recordDailyCompletion(deceased, netWorth = 450_000, utcDate = utcDate)
        collectionsRepo.recordFromCharacter(deceased, netWorth = 450_000, deathCause = DeathCause.OLD_AGE)

        assertTrue(completion.score.totalScore > 0)
        assertTrue(completion.isNewPersonalBest)
        assertEquals(1, completion.updatedStreakState.currentStreak)
        assertTrue(completion.legacyPointsAwarded > 0)
        assertFalse(LeaderboardIds.isConfigured(LeaderboardIds.DAILY_LIFE))

        val lpBeforeDouble = metaRepo.getLegacyPerksSnapshot().legacyPoints
        val bonusLp = dailyRepo.claimDoubleDailyReward(utcDate)
        assertEquals(completion.legacyPointsAwarded, bonusLp)
        assertEquals(lpBeforeDouble + bonusLp, metaRepo.getLegacyPerksSnapshot().legacyPoints)
        assertEquals(0, dailyRepo.claimDoubleDailyReward(utcDate))

        val summary = collectionsRepo.getSummarySnapshot()
        assertTrue(summary.totalUnlocked >= 3)
        assertTrue(CollectionsCatalog.entriesFor(CollectionCategory.PORTRAIT_FRAMES).size >= 6)
    }

    @Test
    fun achievementCatalogAndCollections_coverAtLeast120AchievementsAndAll7Tracks() = runBlocking {
        assertTrue(
            "Expected >= 120 achievements but found ${AchievementCatalog.all.size}",
            AchievementCatalog.all.size >= 120
        )
        assertEquals(
            "Achievement IDs must be unique",
            AchievementCatalog.all.size,
            AchievementCatalog.all.map { it.id }.toSet().size
        )
        assertTrue(RarityTier.entries.all { tier -> AchievementCatalog.all.any { it.rarity == tier } })

        val context = appContext()
        AchievementCatalog.all.forEach { achievement ->
            assertTrue("Missing title string for ${achievement.id}", context.getString(achievement.titleRes).isNotBlank())
            assertTrue("Missing desc string for ${achievement.id}", context.getString(achievement.descriptionRes).isNotBlank())
        }

        val engine = AchievementEngine(FinanceEngine())
        val base = TestFixtures.character(
            age = 75,
            countryCode = "KE",
            relocationCount = 3,
            hasDrivingLicense = true,
            stats = Stats(health = 88, happiness = 90, smarts = 85, looks = 80, money = 2_000_000, karma = 96),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                gpa = 3.9f,
                graduationHonors = GraduationHonors.SUMMA_CUM_LAUDE,
                internshipYearsCompleted = 2,
                aptitudeScore = 92
            ),
            career = CareerState(
                currentJob = JobPool.findById("software_developer"),
                careerTrack = CareerTrack.SOFTWARE,
                trackLevel = 3,
                promotionsEarned = 6,
                endorsementActive = true
            ),
            businesses = listOf(
                Business(
                    id = "biz1",
                    name = "Studio",
                    industry = BusinessIndustry.TECH,
                    valuation = 2_000_000,
                    revenue = 500_000,
                    employeeCount = 12,
                    stage = CompanyStage.ENTERPRISE
                )
            ),
            politics = PoliticalState(currentOffice = PoliticalOffice.PRESIDENT),
            socialMedia = SocialMediaState(followers = 120_000, fameTier = FameTier.GLOBAL),
            skills = listOf(
                SkillProgress(SkillType.PROGRAMMING, 85),
                SkillProgress(SkillType.GUITAR, 82),
                SkillProgress(SkillType.COOKING, 81),
                SkillProgress(SkillType.WRITING, 84),
                SkillProgress(SkillType.MARTIAL_ARTS, 80)
            ),
            finance = PersonalFinanceState(creditScore = 790, countryInstrumentBalance = 75_000, lifetimeRemittancesSent = 60_000),
            doubleLife = DoubleLifeState(
                activeSecret = SecretIdentity(type = SecretIdentityType.HIDDEN_CREATOR, codename = "Owl", coverStory = "Code", yearsActive = 6),
                successfulBluffs = 3
            ),
            assets = listOf(
                TestFixtures.asset(type = AssetType.HOUSE, currentValue = 12_000_000, isRentedOut = true, isHeirloom = true),
                TestFixtures.asset(id = "a2", type = AssetType.LAND, currentValue = 1_000_000, isHeirloom = true),
                TestFixtures.asset(id = "a3", type = AssetType.PRIVATE_JET, currentValue = 2_000_000, isHeirloom = true)
            )
        )
        val achiever = base.copy(
            birthCountryCode = "US",
            citizenships = listOf("US", "CA", "KE"),
            yearsInCurrentCountry = 12,
            savingsBalance = 25_000,
            investmentPortfolioValue = 300_000
        )

        val unlocked = engine.checkAchievements(achiever, emptyList()).map { it.id }.toSet()
        assertTrue(unlocked.contains("promotions_5"))
        assertTrue(unlocked.contains("tech_titan"))
        assertTrue(unlocked.contains("head_of_state"))
        assertTrue(unlocked.contains("summa_cum_laude"))
        assertTrue(unlocked.contains("passion_master"))
        assertTrue(unlocked.contains("ten_millionaire"))
        assertTrue(unlocked.contains("private_aviator"))
        assertTrue(unlocked.contains("triple_passport"))
        assertTrue(unlocked.contains("vital_elder"))
        assertTrue(unlocked.contains("master_of_disguise"))

        val prog = engine.progressFor("first_nest_egg", unlocked = false, countryCode = "US", bestNetWorth = 0, bestAge = 20, character = achiever)
        assertTrue(prog != null && prog.fraction >= 1f)

        assertEquals(7, CollectionCategory.entries.size)
        val settings = SettingsRepository(context)
        val daily = DailyLifeRepository(context)
        val collections = CollectionsRepository(context, settings, daily)
        collections.clearAll()
        collections.recordFromCharacter(
            achiever.copy(alive = false),
            netWorth = 15_000_000,
            deathCause = DeathCause.OLD_AGE
        )
        val summary = collections.getSummarySnapshot()
        assertEquals(7, summary.categories.size)
        assertTrue(summary.categories.first { it.category == CollectionCategory.COUNTRIES }.unlockedCount >= 2)
        assertTrue(summary.categories.first { it.category == CollectionCategory.CAREERS }.unlockedCount >= 2)
        assertTrue(summary.categories.first { it.category == CollectionCategory.ENDINGS }.unlockedCount >= 1)
    }
}
