package com.maisha.game.domain

import com.maisha.game.data.AssetCatalog
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.JobPool
import com.maisha.game.data.content.FallbackCarMakeCatalog
import com.maisha.game.data.content.FallbackInsultCatalog
import com.maisha.game.data.content.FallbackSpaceNewsCatalog
import com.maisha.game.data.content.FallbackStreetCatalog
import com.maisha.game.data.content.FallbackWantedCatalog
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EconomicClimate
import com.maisha.game.data.model.EconomicState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.WorldJobSector
import com.maisha.game.data.model.WorldModifiers
import com.maisha.game.data.model.WorldScope
import com.maisha.game.data.model.WorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldEngineTest {

    @Test
    fun catalog_hasAroundSixtyEvents_uniqueIds_andEveryCountryHasAtLeastTenScopedEventsAcrossDecades() {
        val allEvents = WorldCatalog.ALL_EVENTS
        assertTrue(
            "Expected at least 60 authored world events, found ${allEvents.size}",
            allEvents.size >= 60
        )
        assertEquals(
            "Duplicate WorldEvent IDs found",
            allEvents.size,
            allEvents.map { it.id }.distinct().size
        )

        val countries = CountryCatalog.all().map { it.code }
        val decades = listOf(1990..1999, 2000..2009, 2010..2019, 2020..2029, 2030..2045)
        for (country in countries) {
            val countryScoped = allEvents.filter {
                it.scope == WorldScope.COUNTRY && country in it.scopedCountries
            }
            assertTrue(
                "Country $country must have at least 10 country-scoped world events, found ${countryScoped.size}",
                countryScoped.size >= 10
            )
            val coveredDecades = decades.count { decade ->
                countryScoped.any { ev -> ev.yearStart <= decade.last && ev.yearEnd >= decade.first }
            }
            assertTrue(
                "Country $country should span at least 4 decades of scoped events, covered $coveredDecades",
                coveredDecades >= 4
            )
        }
    }

    @Test
    fun worldModifiers_clamped_enforcesStrictBoundsUnderExtremeStacking() {
        val overMax = WorldModifiers(
            inflationIndex = 9.0f,
            sectorJobBias = WorldJobSector.entries.associateWith { 5.0f },
            healthRiskMultiplier = 9.0f,
            moodDelta = 99,
            propertyPriceMultiplier = 9.0f,
            vehiclePriceMultiplier = 9.0f
        ).clamped()
        assertEquals(WorldModifiers.MAX_INFLATION_INDEX, overMax.inflationIndex, 0.0001f)
        assertEquals(WorldModifiers.MAX_HEALTH_RISK_MULT, overMax.healthRiskMultiplier, 0.0001f)
        assertEquals(WorldModifiers.MAX_MOOD_DELTA, overMax.moodDelta)
        assertEquals(WorldModifiers.MAX_PROPERTY_MULT, overMax.propertyPriceMultiplier, 0.0001f)
        assertEquals(WorldModifiers.MAX_VEHICLE_MULT, overMax.vehiclePriceMultiplier, 0.0001f)
        overMax.sectorJobBias.values.forEach { bias ->
            assertEquals(WorldModifiers.MAX_SECTOR_BIAS, bias, 0.0001f)
        }

        val underMin = WorldModifiers(
            inflationIndex = 0.01f,
            sectorJobBias = WorldJobSector.entries.associateWith { -5.0f },
            healthRiskMultiplier = 0.01f,
            moodDelta = -99,
            propertyPriceMultiplier = 0.01f,
            vehiclePriceMultiplier = 0.01f
        ).clamped()
        assertEquals(WorldModifiers.MIN_INFLATION_INDEX, underMin.inflationIndex, 0.0001f)
        assertEquals(WorldModifiers.MIN_HEALTH_RISK_MULT, underMin.healthRiskMultiplier, 0.0001f)
        assertEquals(WorldModifiers.MIN_MOOD_DELTA, underMin.moodDelta)
        assertEquals(WorldModifiers.MIN_PROPERTY_MULT, underMin.propertyPriceMultiplier, 0.0001f)
        assertEquals(WorldModifiers.MIN_VEHICLE_MULT, underMin.vehiclePriceMultiplier, 0.0001f)
        underMin.sectorJobBias.values.forEach { bias ->
            assertEquals(WorldModifiers.MIN_SECTOR_BIAS, bias, 0.0001f)
        }
    }

    @Test
    fun worldModifiers_feedFinanceCareerAndMortalityThroughSingleReadOnlyInterface() {
        val worldEngine = WorldEngine(worldEnabled = true)
        val finance = FinanceEngine(FallbackCarMakeCatalog, FallbackStreetCatalog, worldEngine)
        val career = CareerEngine(
            HealthEngine(),
            RelocationEngine(),
            FallbackInsultCatalog,
            FallbackWantedCatalog,
            FallbackSpaceNewsCatalog,
            worldEngine
        )
        val mortality = MortalityEngine(worldEngine)

        val neutralChar = TestFixtures.character(
            age = 28,
            countryCode = "US",
            birthYear = 1998,
            stats = Stats(health = 85, happiness = 75, smarts = 80, looks = 70, money = 5_000_000),
            worldStateSafe = WorldState(enabled = true, modifiers = WorldModifiers.NEUTRAL)
        )
        val boomHighInflChar = neutralChar.copy(
            worldState = WorldState(
                enabled = true,
                modifiers = WorldModifiers(
                    inflationIndex = 1.30f,
                    sectorJobBias = mapOf(WorldJobSector.TECH to 0.25f),
                    healthRiskMultiplier = 1.28f,
                    moodDelta = -3,
                    propertyPriceMultiplier = 1.35f,
                    vehiclePriceMultiplier = 1.25f
                )
            )
        )
        val bustLowBiasChar = neutralChar.copy(
            worldState = WorldState(
                enabled = true,
                modifiers = WorldModifiers(
                    inflationIndex = 0.88f,
                    sectorJobBias = mapOf(WorldJobSector.TECH to -0.22f),
                    healthRiskMultiplier = 0.85f,
                    propertyPriceMultiplier = 0.80f,
                    vehiclePriceMultiplier = 0.85f
                )
            )
        )

        // FinanceEngine: Cost of living, effective purchase price, and asset revaluation
        assertTrue(
            "Higher inflationIndex must raise annual cost of living",
            finance.estimateAnnualCostOfLiving(boomHighInflChar) > finance.estimateAnnualCostOfLiving(bustLowBiasChar)
        )
        val sampleHouse = AssetCatalog.getPurchasableAssetsForCountry("US").first { it.type == AssetType.HOUSE }
        val sampleCar = AssetCatalog.getPurchasableAssetsForCountry("US").first { it.type == AssetType.CAR }
        assertTrue(
            "Higher propertyPriceMultiplier must raise effective house price",
            finance.effectivePurchasePrice(boomHighInflChar, sampleHouse) >
                finance.effectivePurchasePrice(bustLowBiasChar, sampleHouse)
        )
        assertTrue(
            "Higher vehiclePriceMultiplier must raise effective vehicle price",
            finance.effectivePurchasePrice(boomHighInflChar, sampleCar) >
                finance.effectivePurchasePrice(bustLowBiasChar, sampleCar)
        )
        val testHouseAsset = TestFixtures.asset(type = AssetType.HOUSE, purchasePrice = 100_000, currentValue = 100_000)
        assertTrue(
            finance.recalculateValue(
                asset = testHouseAsset,
                marketModifier = 1.0f,
                rng = GameRandom.seeded(11L),
                worldModifiers = boomHighInflChar.activeWorldModifiers()
            ).currentValue >
                finance.recalculateValue(
                    asset = testHouseAsset,
                    marketModifier = 1.0f,
                    rng = GameRandom.seeded(11L),
                    worldModifiers = bustLowBiasChar.activeWorldModifiers()
                ).currentValue
        )

        // CareerEngine: TECH sector bias affects hiring odds on tech jobs
        val techJobId = JobPool.getJobsForCountry("US").first { it.id == "software_developer" }.id
        assertEquals(WorldJobSector.TECH, WorldSectorCatalog.sectorFor(techJobId))
        val highTechOdds = career.hireSuccessChance(boomHighInflChar, techJobId)
        val lowTechOdds = career.hireSuccessChance(bustLowBiasChar, techJobId)
        assertTrue(
            "Positive TECH sector bias ($highTechOdds) must raise hire chance over negative ($lowTechOdds)",
            highTechOdds > lowTechOdds
        )

        // MortalityEngine: higher healthRiskMultiplier yields higher critical-health mortality rate
        val weakHighRisk = boomHighInflChar.copy(stats = boomHighInflChar.stats.copy(health = 10))
        val weakLowRisk = bustLowBiasChar.copy(stats = bustLowBiasChar.stats.copy(health = 10))
        var highDeaths = 0
        var lowDeaths = 0
        for (i in 1..600) {
            if (mortality.checkDeath(weakHighRisk, GameRandom.seeded(1000L + i)) is DeathResult.Died) highDeaths++
            if (mortality.checkDeath(weakLowRisk, GameRandom.seeded(1000L + i)) is DeathResult.Died) lowDeaths++
        }
        assertTrue(
            "Higher healthRiskMultiplier should increase mortality ($highDeaths vs $lowDeaths)",
            highDeaths > lowDeaths
        )
    }

    @Test
    fun worldEngine_linksEconomicClimate_setsMobileMoneyEraFor1990sCohort_andRespectsToggle() {
        val worldEngine = WorldEngine(worldEnabled = true)
        val init1990 = worldEngine.initialWorldState(
            birthYear = 1990,
            countryCode = "KE",
            eraPreset = WorldEraPreset.BORN_1990,
            rng = GameRandom.seeded(42L)
        )
        assertTrue(init1990.enabled)
        assertEquals(WorldEraPreset.BORN_1990, init1990.eraPreset)
        assertTrue(init1990.recentHeadlines.isNotEmpty())

        var age22 = TestFixtures.character(
            age = 22,
            birthYear = 1990,
            countryCode = "KE",
            stats = Stats(health = 85, happiness = 75, smarts = 70, looks = 70, money = 10_000),
            economicState = EconomicState(climate = EconomicClimate.STEADY),
            worldStateSafe = init1990
        )
        val surgeChar = age22.copy(
            economicState = EconomicState(climate = EconomicClimate.INFLATION_SURGE)
        )
        val steadyTick = worldEngine.tickYear(age22, GameRandom.seeded(99L))
        val surgeTick = worldEngine.tickYear(surgeChar, GameRandom.seeded(99L))

        assertEquals("world_era_mobile_money_boom", steadyTick.worldState.activeEraTitleKey)
        assertTrue(
            "Inflation surge economic climate (${surgeTick.worldState.modifiers.inflationIndex}) must link into blended world modifiers (${steadyTick.worldState.modifiers.inflationIndex})",
            surgeTick.worldState.modifiers.inflationIndex > steadyTick.worldState.modifiers.inflationIndex
        )

        val disabledTick = worldEngine.tickYear(age22, GameRandom.seeded(99L), worldEnabledOverride = false)
        assertFalse(disabledTick.worldState.enabled)
        assertTrue(disabledTick.worldState.modifiers.isNeutral())
    }

    @Test
    fun hundredYearSimulation_allEraPresetsNeverError_stayWithinBounds_andLegacyInheritsCalendarYear() {
        val worldEngine = WorldEngine(worldEnabled = true)
        val engine = TestFixtures.gameEngine(
            eventRepository = EventRepository.forTesting(),
            worldEngine = worldEngine
        )
        val legacyEngine = LegacyEngine(
            MortalityEngine(worldEngine),
            FinanceEngine(FallbackCarMakeCatalog, FallbackStreetCatalog, worldEngine),
            SocialEcosystemEngine(FinanceEngine(FallbackCarMakeCatalog, FallbackStreetCatalog, worldEngine)),
            worldEngine
        )
        val presetCountries = listOf(
            WorldEraPreset.BORN_1990 to "KE",
            WorldEraPreset.TODAY to "US",
            WorldEraPreset.NEAR_FUTURE to "JP"
        )

        for ((idx, pair) in presetCountries.withIndex()) {
            val (preset, country) = pair
            val birthYear = preset.resolveBirthYear(2026)
            val initWorld = worldEngine.initialWorldState(
                birthYear = birthYear,
                countryCode = country,
                eraPreset = preset,
                rng = GameRandom.seeded(500L + idx)
            )
            var current = TestFixtures.character(
                age = 0,
                birthYear = birthYear,
                countryCode = country,
                stats = Stats(health = 95, happiness = 90, smarts = 75, looks = 75, money = 5_000),
                worldStateSafe = initWorld
            ).copy(rngSeed = 500L + idx)

            for (yearStep in 1..100) {
                val res = engine.ageUp(current, emptySet(), emptyList(), 0, worldEnabled = true)
                current = res.character
                assertEquals(birthYear + current.age, current.currentCalendarYear())
                assertTrue(current.worldState.recentHeadlines.size <= WorldStateCap.MAX_HEADLINES)
                val mods = current.worldState.modifiers
                assertTrue(mods.inflationIndex in WorldModifiers.MIN_INFLATION_INDEX..WorldModifiers.MAX_INFLATION_INDEX)
                assertTrue(mods.healthRiskMultiplier in WorldModifiers.MIN_HEALTH_RISK_MULT..WorldModifiers.MAX_HEALTH_RISK_MULT)
                assertTrue(mods.propertyPriceMultiplier in WorldModifiers.MIN_PROPERTY_MULT..WorldModifiers.MAX_PROPERTY_MULT)
                assertTrue(mods.vehiclePriceMultiplier in WorldModifiers.MIN_VEHICLE_MULT..WorldModifiers.MAX_VEHICLE_MULT)
                assertTrue(mods.moodDelta in WorldModifiers.MIN_MOOD_DELTA..WorldModifiers.MAX_MOOD_DELTA)
                mods.sectorJobBias.values.forEach { bias ->
                    assertTrue(bias in WorldModifiers.MIN_SECTOR_BIAS..WorldModifiers.MAX_SECTOR_BIAS)
                }
                if (!current.alive) {
                    // Revive safely for stress-testing full 100 calendar years across presets
                    current = current.copy(alive = true, stats = current.stats.copy(health = 90))
                }
            }
            assertNotNull(current.worldState.activeEraTitleKey)

            // Verify LegacyEngine derives heir birthYear from parent's calendar timeline, not wall clock
            val deceasedAt55 = current.copy(age = 55, alive = false)
            val heirChild = TestFixtures.child(id = "heir_1", age = 22, relationship = 90, countryCode = country)
            val nextGen = legacyEngine.createLegacyCharacter(deceasedAt55, heirChild)
            assertEquals(deceasedAt55.currentCalendarYear() - 22, nextGen.birthYear)
            assertEquals(preset, nextGen.worldState.eraPreset)
        }
    }

    @Test
    fun balanceHarnessToggle_producesNeutralWorldWhenDisabled_andDeterminismInBothModes() {
        val enabledEngine = WorldEngine(worldEnabled = true)
        val disabledEngine = WorldEngine(worldEnabled = false)

        val simEnabled = TestFixtures.gameEngine(worldEngine = enabledEngine)
        val simDisabled = TestFixtures.gameEngine(worldEngine = disabledEngine)

        fun runFiveYears(engine: GameEngine, worldEngine: WorldEngine, seed: Long, enabled: Boolean): Character {
            var ch = TestFixtures.character(
                age = 20,
                birthYear = 1995,
                countryCode = "BR",
                stats = Stats(health = 85, happiness = 80, smarts = 78, looks = 75, money = 25_000),
                worldStateSafe = worldEngine.initialWorldState(1995, "BR", WorldEraPreset.BORN_1990, GameRandom.seeded(seed), enabled)
            ).copy(rngSeed = seed)
            repeat(5) {
                ch = engine.ageUp(ch, emptySet(), emptyList(), 0, worldEnabled = enabled).character
            }
            return ch
        }

        val offRun1 = runFiveYears(simDisabled, disabledEngine, 777L, enabled = false)
        val offRun2 = runFiveYears(simDisabled, disabledEngine, 777L, enabled = false)
        assertEquals(offRun1.stats, offRun2.stats)
        assertTrue(offRun1.worldState.modifiers.isNeutral())
        assertFalse(offRun1.worldState.enabled)

        val onRun1 = runFiveYears(simEnabled, enabledEngine, 777L, enabled = true)
        val onRun2 = runFiveYears(simEnabled, enabledEngine, 777L, enabled = true)
        assertEquals(onRun1.worldState, onRun2.worldState)
        assertEquals(onRun1.stats, onRun2.stats)
        assertTrue(onRun1.worldState.enabled)
        assertTrue(onRun1.worldState.recentHeadlines.isNotEmpty())
    }

    private fun TestFixtures.character(
        age: Int = 25,
        birthYear: Int = 2000,
        countryCode: String = "US",
        stats: Stats = Stats(),
        career: CareerState = CareerState(),
        economicState: EconomicState = EconomicState(),
        worldStateSafe: WorldState = WorldState()
    ): Character = character(
        age = age,
        birthYear = birthYear,
        countryCode = countryCode,
        stats = stats,
        career = career,
        economicState = economicState
    ).copy(worldState = worldStateSafe)
}
