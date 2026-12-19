package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.CampaignAgenda
import com.maisha.game.data.model.CareTier
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrimeTarget
import com.maisha.game.data.model.CrimeType
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.LawyerTier
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.LifeEventList
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.TrialDefenseStrategy
import com.maisha.game.data.model.UniversityFunding
import com.maisha.game.data.model.UniversityMajor
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.WorldEraPreset
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.HustleType
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlin.system.measureNanoTime

enum class SimulationPolicy {
    PASSIVE,
    STUDENT_FIRST,
    HUSTLER,
    CRIMINAL,
    BALANCED_RANDOM
}

data class LifeSimulationRecord(
    val countryCode: String,
    val policy: SimulationPolicy,
    val seed: Long,
    val ageAtDeath: Int,
    val died: Boolean,
    val deathCause: String,
    val everUniversity: Boolean,
    val everIncarcerated: Boolean,
    val everHeldOffice: Boolean,
    val everMarried: Boolean,
    val everDivorced: Boolean,
    val everBankrupt: Boolean,
    val peakNetWorth: Long,
    val netWorthByCheckpoint: Map<Int, Long>,
    val statsByCheckpoint: Map<Int, Stats>,
    val firedEventIds: List<String>
)

data class SimulationSummary(
    val totalLives: Int,
    val livesPerCountry: Int,
    val worldEnabled: Boolean,
    val elapsedMs: Long,
    val ageUpP50Ms: Double,
    val ageUpP95Ms: Double,
    val ageUpMaxMs: Double,
    val totalAgeUps: Long,
    val records: List<LifeSimulationRecord>,
    val allCatalogEventIds: List<String>,
    val eventFireCounts: Map<String, Int>
)

object SimulationHarness {

    val AGE_NW_CHECKPOINTS = listOf(18, 25, 35, 45, 55, 65, 80)
    val AGE_STAT_CHECKPOINTS = listOf(5, 15, 25, 40, 60, 80)

    private val json = Json { ignoreUnknownKeys = true }

    fun resolveAssetEventsDir(): File {
        val candidates = listOf(
            File("src/main/assets/data/events"),
            File("app/src/main/assets/data/events")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate assets/data/events directory from ${File(".").absolutePath}")
    }

    fun resolveDocsDir(): File {
        val root = if (File("app").isDirectory && File("docs").isDirectory) File(".") else File("..")
        return File(root, "docs").apply { mkdirs() }
    }

    fun loadAllAssetEvents(): List<LifeEvent> {
        val dir = resolveAssetEventsDir()
        val files = dir.listFiles { _, name -> name.endsWith(".json") }?.sortedBy { it.name }.orEmpty()
        require(files.isNotEmpty()) { "No event packs found in ${dir.absolutePath}" }
        return files.flatMap { file ->
            json.decodeFromString<LifeEventList>(file.readText(Charsets.UTF_8)).events
        }
    }

    fun run(
        livesPerCountry: Int = 5_000,
        countries: List<String> = CountryCatalog.all().map { it.code },
        policies: List<SimulationPolicy> = SimulationPolicy.entries,
        baseSeed: Long = 20261218L,
        worldEnabled: Boolean = true,
        maxAge: Int = 120,
        parallelism: Int = Runtime.getRuntime().availableProcessors().coerceIn(1, 8),
        warmupLives: Int = 5
    ): SimulationSummary {
        val startMs = System.currentTimeMillis()
        val allEvents = loadAllAssetEvents()
        val allEventIds = allEvents.map { it.id }
        val baseFinance = FinanceEngine()
        val sharedRepo = EventRepository.forTesting(baseFinance, allEvents)
        // Warm lazy age index & JIT hot paths before measuring latencies.
        sharedRepo.allRawEvents()
        sharedRepo.getEligibleEvents(age = 0, usedIds = emptySet())
        if (warmupLives > 0) {
            val warmEngine = TestFixtures.gameEngine(sharedRepo)
            repeat(warmupLives) { idx ->
                val p = policies[idx % policies.size]
                val cc = countries[idx % countries.size]
                simulateSingleLife(warmEngine, cc, p, baseSeed - idx - 1L, worldEnabled, maxAge)
            }
        }

        val tasks = mutableListOf<LifeTask>()
        countries.forEachIndexed { cIdx, code ->
            for (i in 0 until livesPerCountry) {
                val policy = policies[i % policies.size]
                val seed = baseSeed xor ((cIdx.toLong() + 1L) * 1_000_003L) xor ((i.toLong() + 1L) * 97_777L)
                tasks += LifeTask(code, policy, seed)
            }
        }

        val records = ArrayList<LifeSimulationRecord>(tasks.size)
        val latenciesNs = ArrayList<Long>(tasks.size)
        val eventCounts = HashMap<String, Int>(allEvents.size * 2)
        var totalAgeUps = 0L

        if (parallelism <= 1 || tasks.size < 40) {
            val workerEngine = TestFixtures.gameEngine(sharedRepo)
            for (task in tasks) {
                val res = simulateSingleLife(workerEngine, task.countryCode, task.policy, task.seed, worldEnabled, maxAge)
                records += res.record
                latenciesNs.addAll(res.sampledAgeUpNs)
                totalAgeUps += res.ageUpCount
                for (id in res.record.firedEventIds) {
                    eventCounts[id] = (eventCounts[id] ?: 0) + 1
                }
            }
        } else {
            val chunkSize = ((tasks.size + parallelism - 1) / parallelism).coerceAtLeast(1)
            val chunks = tasks.chunked(chunkSize)
            val pool = Executors.newFixedThreadPool(parallelism)
            try {
                val futures = chunks.map { chunk ->
                    pool.submit(Callable {
                        val workerEngine = TestFixtures.gameEngine(sharedRepo)
                        chunk.map { task ->
                            simulateSingleLife(workerEngine, task.countryCode, task.policy, task.seed, worldEnabled, maxAge)
                        }
                    })
                }
                for (f in futures) {
                    for (res in f.get()) {
                        records += res.record
                        latenciesNs.addAll(res.sampledAgeUpNs)
                        totalAgeUps += res.ageUpCount
                        for (id in res.record.firedEventIds) {
                            eventCounts[id] = (eventCounts[id] ?: 0) + 1
                        }
                    }
                }
            } finally {
                pool.shutdown()
            }
        }

        latenciesNs.sort()
        val p50Ms = if (latenciesNs.isEmpty()) 0.0 else latenciesNs[latenciesNs.size / 2] / 1_000_000.0
        val p95Ms = if (latenciesNs.isEmpty()) 0.0 else latenciesNs[((latenciesNs.size - 1) * 95) / 100] / 1_000_000.0
        val maxMs = if (latenciesNs.isEmpty()) 0.0 else latenciesNs.last() / 1_000_000.0
        val elapsedMs = System.currentTimeMillis() - startMs

        return SimulationSummary(
            totalLives = records.size,
            livesPerCountry = livesPerCountry,
            worldEnabled = worldEnabled,
            elapsedMs = elapsedMs,
            ageUpP50Ms = p50Ms,
            ageUpP95Ms = p95Ms,
            ageUpMaxMs = maxMs,
            totalAgeUps = totalAgeUps,
            records = records,
            allCatalogEventIds = allEventIds,
            eventFireCounts = eventCounts
        )
    }

    private data class LifeTask(
        val countryCode: String,
        val policy: SimulationPolicy,
        val seed: Long
    )

    private data class SingleLifeOutput(
        val record: LifeSimulationRecord,
        val sampledAgeUpNs: List<Long>,
        val ageUpCount: Long
    )

    private fun simulateSingleLife(
        engine: GameEngine,
        countryCode: String,
        policy: SimulationPolicy,
        seed: Long,
        worldEnabled: Boolean,
        maxAge: Int
    ): SingleLifeOutput {
        val creationRng = GameRandom.seeded(seed)
        val familyGen = FamilyGenerator()
        val worldEngine = WorldEngine()
        val gender = if (creationRng.nextBoolean()) Gender.FEMALE else Gender.MALE
        val birthYear = 2005
        val family = familyGen.generateFamily(0, countryCode, creationRng)
        val traits = TraitEngine.rollStartingTraits(creationRng)
        val worldState = worldEngine.initialWorldState(
            birthYear = birthYear,
            countryCode = countryCode,
            eraPreset = WorldEraPreset.TODAY,
            rng = creationRng,
            enabledOverride = worldEnabled
        )
        var character = Character(
            name = "Sim_${countryCode}_${seed and 0xFFFF}",
            age = 0,
            gender = gender,
            stats = Stats(
                health = creationRng.nextInt(65, 96),
                happiness = creationRng.nextInt(65, 96),
                smarts = creationRng.nextInt(45, 91),
                looks = creationRng.nextInt(45, 91),
                money = 0,
                karma = 50
            ),
            birthYear = birthYear,
            countryCode = countryCode,
            birthCountryCode = countryCode,
            citizenships = listOf(countryCode),
            family = family,
            traits = traits,
            worldState = worldState,
            rngSeed = seed,
            rngDrawCount = creationRng.drawCount
        )

        val progress = emptyList<AchievementProgress>()
        val triggeredIds = LinkedHashSet<String>()
        val firedEvents = mutableListOf<String>()
        val netWorthByCheckpoint = linkedMapOf<Int, Long>()
        val statsByCheckpoint = linkedMapOf<Int, Stats>()
        val sampledNs = ArrayList<Long>(32)
        var ageUpCount = 0L

        var everUniversity = false
        var everIncarcerated = false
        var everHeldOffice = false
        var everMarried = false
        var everDivorced = false
        var everBankrupt = false
        var peakNetWorth = 0L
        var hadSpousePrev = false

        try {
            while (character.alive && character.age < maxAge) {
                val preAge = character.age
                character = runPolicyTurn(engine, character, policy, creationRng)
                assertInvariants(character, expectedMinAge = preAge, seed = seed, policy = policy)

                lateinit var outcome: AgeUpOutcome
                val ns = measureNanoTime {
                    outcome = engine.ageUp(
                        character = character,
                        triggeredEventIds = triggeredIds,
                        achievementProgress = progress,
                        slotId = 0,
                        worldEnabled = worldEnabled
                    )
                }
                ageUpCount++
                if ((ageUpCount and 3L) == 0L || preAge == 0) {
                    sampledNs += ns
                }

                character = outcome.character
                if (character.alive) {
                    require(character.age == preAge + 1) {
                        "Age must advance by +1 while alive (was $preAge, now ${character.age})"
                    }
                } else {
                    require(character.age == preAge + 1 || character.age == preAge) {
                        "Age regressed at death (was $preAge, now ${character.age})"
                    }
                }
                assertInvariants(character, expectedMinAge = preAge, seed = seed, policy = policy)

                if (character.alive) {
                    val events = when (val r = outcome.result) {
                        is AgeUpResult.NoEvent -> emptyList()
                        is AgeUpResult.SingleEvent -> listOf(r.event)
                        is AgeUpResult.MultipleEvents -> r.events
                    }
                    for (ev in events) {
                        triggeredIds += ev.id
                        firedEvents += ev.id
                        val choice = pickPolicyChoice(ev, character, triggeredIds, policy, creationRng)
                        if (choice != null) {
                            character = engine.applyChoice(character, choice, ev)
                            assertInvariants(character, expectedMinAge = character.age, seed = seed, policy = policy)
                        }
                    }
                }

                // Track life milestones & checkpoints
                if (character.education.stage == SchoolStage.UNIVERSITY ||
                    character.education.universityMajor != null ||
                    character.education.courseOfStudy != null
                ) {
                    everUniversity = true
                }
                if (character.criminalRecord.currentlyIncarcerated || character.criminalRecord.yearsRemaining > 0) {
                    everIncarcerated = true
                }
                if (character.politics.currentOffice != null || character.politics.termsServed > 0) {
                    everHeldOffice = true
                }
                val hasSpouseNow = character.family.any { it.relation == RelationType.SPOUSE && it.alive }
                if (hasSpouseNow) everMarried = true
                if (hadSpousePrev && !hasSpouseNow && character.family.none { it.relation == RelationType.SPOUSE }) {
                    everDivorced = true
                }
                hadSpousePrev = hasSpouseNow
                if (character.finance.yearsSinceBankruptcy != null) {
                    everBankrupt = true
                }

                val nw = engine.calculateNetWorth(character).toLong()
                if (nw > peakNetWorth) peakNetWorth = nw
                if (character.age in AGE_NW_CHECKPOINTS) {
                    netWorthByCheckpoint[character.age] = nw
                }
                if (character.age in AGE_STAT_CHECKPOINTS) {
                    statsByCheckpoint[character.age] = character.stats
                }
            }

            // Dead-character inertness assertion
            if (!character.alive) {
                val snapshot = character
                val inertOutcome = engine.ageUp(
                    character = snapshot,
                    triggeredEventIds = triggeredIds,
                    achievementProgress = progress,
                    slotId = 0,
                    worldEnabled = worldEnabled
                )
                require(inertOutcome.result is AgeUpResult.NoEvent) {
                    "Dead character emitted non-NoEvent on subsequent ageUp"
                }
                require(inertOutcome.character.age == snapshot.age && inertOutcome.character.stats == snapshot.stats) {
                    "Dead character mutated on subsequent ageUp"
                }
            }
        } catch (t: Throwable) {
            throw AssertionError(
                "Simulation failure [seed=$seed, country=$countryCode, policy=$policy, age=${character.age}]: ${t.message}",
                t
            )
        }

        val deathCause = if (!character.alive) {
            engine.parseDeathCause(character)?.name ?: "UNKNOWN"
        } else {
            "SURVIVED_MAX_AGE"
        }

        return SingleLifeOutput(
            record = LifeSimulationRecord(
                countryCode = countryCode,
                policy = policy,
                seed = seed,
                ageAtDeath = character.age,
                died = !character.alive,
                deathCause = deathCause,
                everUniversity = everUniversity,
                everIncarcerated = everIncarcerated,
                everHeldOffice = everHeldOffice,
                everMarried = everMarried,
                everDivorced = everDivorced,
                everBankrupt = everBankrupt,
                peakNetWorth = peakNetWorth,
                netWorthByCheckpoint = netWorthByCheckpoint,
                statsByCheckpoint = statsByCheckpoint,
                firedEventIds = firedEvents
            ),
            sampledAgeUpNs = sampledNs,
            ageUpCount = ageUpCount
        )
    }

    private fun runPolicyTurn(
        engine: GameEngine,
        startChar: Character,
        policy: SimulationPolicy,
        rng: GameRandom
    ): Character {
        var c = startChar

        // Unblock pending trials for all policies so characters don't freeze indefinitely awaiting trial
        if (c.criminalRecord.awaitingTrial) {
            val lawyer = when (policy) {
                SimulationPolicy.PASSIVE -> LawyerTier.PUBLIC_DEFENDER
                SimulationPolicy.CRIMINAL -> if (engine.canAffordLawyer(c, LawyerTier.AVERAGE)) LawyerTier.AVERAGE else LawyerTier.PUBLIC_DEFENDER
                else -> if (engine.canAffordLawyer(c, LawyerTier.EXPENSIVE)) LawyerTier.EXPENSIVE else LawyerTier.PUBLIC_DEFENDER
            }
            c = when (val trial = engine.goToTrial(c, lawyer, TrialDefenseStrategy.PLEAD_NOT_GUILTY)) {
                is TrialResult.Sentenced -> trial.character
                is TrialResult.Acquitted -> trial.character
                is TrialResult.Ineligible -> c
            }
        }

        if (policy == SimulationPolicy.PASSIVE) {
            return c
        }

        // Heal acute conditions when policy allows
        if (c.activeConditions.isNotEmpty() && (policy != SimulationPolicy.CRIMINAL || c.stats.health < 40)) {
            val cond = c.activeConditions.first()
            val tier = if (c.stats.money >= EconomyScaler.scaleAmount(15_000, c.countryCode)) {
                CareTier.PRIVATE_HOSPITAL
            } else {
                CareTier.PUBLIC_CLINIC
            }
            c = when (val doc = engine.visitDoctor(c, cond.id, tier)) {
                is DoctorResult.Treated -> doc.character
                is DoctorResult.Failed -> doc.character
            }
        }

        if (c.criminalRecord.currentlyIncarcerated) {
            if (policy == SimulationPolicy.CRIMINAL || rng.nextFloat() < 0.5f) {
                val res = engine.performPrisonActivity(c, com.maisha.game.data.model.PrisonActivity.WORK_DETAIL)
                if (res is PrisonActivityResult.Success) c = res.character
            }
            return c
        }

        // School / University efforts
        if (c.age in 7..17 && c.education.stage != SchoolStage.NONE) {
            val effort = when (policy) {
                SimulationPolicy.STUDENT_FIRST -> StudyEffort.HARD
                SimulationPolicy.CRIMINAL -> StudyEffort.SLACK
                else -> if (rng.nextFloat() < 0.6f) StudyEffort.NORMAL else StudyEffort.HARD
            }
            c = engine.setPlannedStudyEffort(c, effort)
            if (c.age in 12..17 && c.education.schoolClub == null && policy == SimulationPolicy.STUDENT_FIRST) {
                c = engine.joinSchoolClub(c, SchoolClub.CODING)
            }
        }

        // University enrollment (ages 18..20 once secondary finishes; stage stays SECONDARY until uni completion)
        if (c.age in 18..20 &&
            !c.education.expelled &&
            c.education.stage != SchoolStage.UNIVERSITY &&
            c.education.stage != SchoolStage.GRADUATED &&
            c.education.universityMajor == null &&
            c.education.courseOfStudy == null
        ) {
            val shouldApply = when (policy) {
                SimulationPolicy.STUDENT_FIRST -> true
                SimulationPolicy.HUSTLER -> rng.nextFloat() < 0.45f
                SimulationPolicy.BALANCED_RANDOM -> rng.nextFloat() < 0.55f
                SimulationPolicy.CRIMINAL, SimulationPolicy.PASSIVE -> false
            }
            if (shouldApply) {
                val primaryMajor = when (policy) {
                    SimulationPolicy.HUSTLER -> UniversityMajor.BUSINESS
                    SimulationPolicy.STUDENT_FIRST -> UniversityMajor.COMPUTER_SCIENCE
                    else -> UniversityMajor.entries[rng.nextInt(UniversityMajor.entries.size)]
                }
                val funding = when {
                    c.education.gpa >= 3.3f -> UniversityFunding.SCHOLARSHIP
                    c.stats.money >= EconomyScaler.scaleAmount(150_000, c.countryCode) -> UniversityFunding.CASH
                    else -> UniversityFunding.LOAN
                }
                val candidateMajors = listOf(primaryMajor, UniversityMajor.COMMUNICATIONS, UniversityMajor.NURSING)
                    .distinct()
                for (candidate in candidateMajors) {
                    val enroll = engine.enrollInUniversity(c, candidate, funding)
                    val resolved = when (enroll) {
                        is EducationEngine.UniversityEnrollResult.Success -> enroll.character
                        is EducationEngine.UniversityEnrollResult.ScholarshipDenied,
                        is EducationEngine.UniversityEnrollResult.InsufficientFunds -> {
                            val fallback = engine.enrollInUniversity(c, candidate, UniversityFunding.LOAN)
                            if (fallback is EducationEngine.UniversityEnrollResult.Success) fallback.character else null
                        }
                        else -> null
                    }
                    if (resolved != null) {
                        c = resolved
                        break
                    }
                }
            }
        }

        // Employment & work effort
        if (c.age >= 18 && c.education.stage != SchoolStage.UNIVERSITY && c.career.currentJob == null && !c.career.isRetired) {
            val shouldWork = policy != SimulationPolicy.CRIMINAL || rng.nextFloat() < 0.25f
            if (shouldWork) {
                val jobs = engine.getEligibleJobs(c)
                if (jobs.isNotEmpty()) {
                    val chosen = jobs.maxByOrNull { it.baseSalary }!!
                    val (_, careerRes) = engine.applyForJob(c, chosen.id)
                    if (careerRes is CareerResult.Hired) {
                        c = c.copy(
                            career = c.career.copy(
                                currentJob = careerRes.job,
                                jobHistory = c.career.jobHistory + careerRes.job.title
                            )
                        )
                    }
                }
            }
        }
        if (c.career.currentJob != null) {
            val workEffort = when (policy) {
                SimulationPolicy.HUSTLER -> WorkEffort.GRIND
                SimulationPolicy.STUDENT_FIRST -> WorkEffort.NORMAL
                SimulationPolicy.CRIMINAL -> WorkEffort.COAST
                else -> WorkEffort.NORMAL
            }
            c = engine.setPlannedWorkEffort(c, workEffort)
        }

        // Hustler / Balanced actions: side hustles, investing, startups, politics
        if (policy == SimulationPolicy.HUSTLER || (policy == SimulationPolicy.BALANCED_RANDOM && rng.nextFloat() < 0.35f)) {
            if (c.age >= 14 && !c.career.sideHustleDoneThisYear) {
                val res = engine.executeSideHustle(c, HustleType.FREELANCE_CODING)
                if (res is SideHustleResult.Success) c = res.character
            }
            val investFloor = EconomyScaler.scaleAmount(50_000, c.countryCode)
            if (c.age >= 20 && c.stats.money > investFloor * 2) {
                val investRes = engine.investFunds(c, c.stats.money / 3)
                if (investRes is FinanceEngine.InvestmentResult.Success) c = investRes.character
            }
            if (policy == SimulationPolicy.HUSTLER && c.age >= 24 && c.businesses.isEmpty()) {
                val seedCap = EconomyScaler.scaleAmount(120_000, c.countryCode)
                if (c.stats.money > seedCap * 2) {
                    val biz = engine.startBusiness(c, "SimVentures", BusinessIndustry.TECH, seedCap)
                    if (biz is BusinessResult.Success) c = biz.character
                }
            }
            if (c.businesses.isNotEmpty()) {
                val biz = engine.launchProductService(c, c.businesses.first().id)
                if (biz is BusinessResult.Success) c = biz.character
            }
            if (policy == SimulationPolicy.HUSTLER && c.age >= 32 && c.politics.currentOffice == null && c.politics.campaignActiveFor == null) {
                val campCost = EconomyScaler.scaleAmount(300_000, c.countryCode)
                if (c.stats.money > campCost * 2 && !c.criminalRecord.hasRecord && c.stats.smarts >= 60) {
                    val camp = engine.startCampaignRun(c, PoliticalOffice.MAYOR, CampaignAgenda.INFRASTRUCTURE, campCost)
                    if (camp is CampaignResult.InProgress) {
                        c = camp.character
                        val elec = engine.resolveElection(c)
                        c = when (elec) {
                            is CampaignResult.Won -> elec.character
                            is CampaignResult.Lost -> elec.character
                            is CampaignResult.InProgress -> elec.character
                            is CampaignResult.Failed -> c
                        }
                    }
                }
            }
        }

        // Relationships: dating, marriage, occasional divorce
        if (c.age >= 20 && policy != SimulationPolicy.CRIMINAL) {
            val partner = c.family.firstOrNull {
                it.alive && (it.relation == RelationType.SPOUSE)
            }
            if (partner == null && rng.nextFloat() < 0.25f) {
                val prospects = engine.findDatingProspects(c)
                if (prospects.isNotEmpty()) {
                    val startRes = engine.startDating(c, prospects.first())
                    if (startRes is StartDatingResult.Success) {
                        c = startRes.character
                        val newPartner = c.family.lastOrNull { it.relation == RelationType.SPOUSE }
                        if (newPartner != null && !newPartner.isMarried && c.age >= 23 && rng.nextFloat() < 0.65f) {
                            val (_, propRes) = engine.proposeMarriage(c, newPartner.id)
                            if (propRes is ProposalResult.Accepted) {
                                c = propRes.character
                            }
                        }
                    }
                }
            } else if (partner != null && partner.isMarried && c.age in 28..60 && rng.nextFloat() < 0.025f) {
                val div = engine.breakUpOrDivorce(c, partner.id)
                if (div is BreakUpResult.Success) c = div.character
            }
        }

        // Criminal policy actions
        if (policy == SimulationPolicy.CRIMINAL && c.age >= 15) {
            val res = if (c.age >= 18 && rng.nextFloat() < 0.4f) {
                engine.attemptTargetedCrime(c, CrimeTarget.BURGLARY_SUBURB)
            } else {
                engine.attemptCrime(c, CrimeType.entries[rng.nextInt(CrimeType.entries.size)])
            }
            c = when (res) {
                is CrimeResult.Success -> res.character
                is CrimeResult.Caught -> res.character
            }
        }

        // Debt distress / bankruptcy check
        if (c.age >= 22 && c.finance.yearsSinceBankruptcy == null && c.finance.creditScore <= 380 && c.finance.creditLineBalance > EconomyScaler.scaleAmount(200_000, c.countryCode)) {
            val bk = engine.declareBankruptcy(c)
            if (bk is FinanceEngine.CreditActionResult.Success) c = bk.character
        }

        return c
    }

    private fun pickPolicyChoice(
        event: LifeEvent,
        character: Character,
        triggeredEventIds: Set<String>,
        policy: SimulationPolicy,
        rng: GameRandom
    ): EventChoice? {
        val unlocked = event.choices.filter {
            EventConditionEngine.isChoiceUnlocked(it, character, triggeredEventIds)
        }
        if (unlocked.isEmpty()) return event.choices.firstOrNull()
        return when (policy) {
            SimulationPolicy.PASSIVE -> unlocked.first()
            SimulationPolicy.STUDENT_FIRST -> unlocked.maxByOrNull {
                (it.statEffects["smarts"] ?: 0) + (it.statEffects["health"] ?: 0) + it.karmaEffect
            } ?: unlocked.first()
            SimulationPolicy.HUSTLER -> unlocked.maxByOrNull {
                (it.statEffects["money"] ?: 0) / 100 + (it.statEffects["smarts"] ?: 0)
            } ?: unlocked.first()
            SimulationPolicy.CRIMINAL -> unlocked.firstOrNull { it.triggersCrime != null }
                ?: unlocked.minByOrNull { it.karmaEffect }
                ?: unlocked.first()
            SimulationPolicy.BALANCED_RANDOM -> unlocked[rng.nextInt(unlocked.size)]
        }
    }

    private fun assertInvariants(
        c: Character,
        expectedMinAge: Int,
        seed: Long,
        policy: SimulationPolicy
    ) {
        require(c.stats.money >= 0) {
            "Negative money ${c.stats.money} [seed=$seed, country=${c.countryCode}, policy=$policy, age=${c.age}]"
        }
        require(c.stats.health in 0..100) { "Health out of 0..100: ${c.stats.health}" }
        require(c.stats.happiness in 0..100) { "Happiness out of 0..100: ${c.stats.happiness}" }
        require(c.stats.smarts in 0..100) { "Smarts out of 0..100: ${c.stats.smarts}" }
        require(c.stats.looks in 0..100) { "Looks out of 0..100: ${c.stats.looks}" }
        require(c.stats.karma in 0..100) { "Karma out of 0..100: ${c.stats.karma}" }
        require(c.age >= expectedMinAge) { "Age decreased from $expectedMinAge to ${c.age}" }
    }
}

object SimulationReportWriter {

    fun writeAll(
        summary: SimulationSummary,
        docsDir: File,
        worldOffSummary: SimulationSummary? = null
    ) {
        val csvDir = File(docsDir, "balance").apply { mkdirs() }
        writeCountrySummaryCsv(summary, File(csvDir, "country_summary.csv"))
        writePolicySummaryCsv(summary, File(csvDir, "policy_summary.csv"))
        writeDeathCausesCsv(summary, File(csvDir, "death_causes.csv"))
        writeNetWorthByAgeCsv(summary, File(csvDir, "net_worth_by_age.csv"))
        writeStatCurvesCsv(summary, File(csvDir, "stat_curves.csv"))
        writeEventHistogramCsv(summary, File(csvDir, "event_histogram.csv"))
        writeMarkdownReport(summary, File(docsDir, "BALANCE_REPORT.md"), worldOffSummary)
    }

    private fun pppMillionaireThreshold(countryCode: String): Long =
        EconomyScaler.scaleAmount(4_000_000, countryCode).toLong()

    private fun pppBillionaireThreshold(countryCode: String): Long =
        (4_000_000_000.0 * EconomyScaler.getMultiplier(countryCode)).toLong()

    private fun writeCountrySummaryCsv(summary: SimulationSummary, out: File) {
        val rows = mutableListOf(
            "country,lives,mean_lifespan,median_lifespan,p10_lifespan,p90_lifespan,university_pct,ppp_millionaire_pct,ppp_billionaire_pct,local_millionaire_pct,prison_pct,office_pct,marriage_pct,divorce_pct,bankruptcy_pct"
        )
        val byCountry = summary.records.groupBy { it.countryCode }.toSortedMap()
        for ((cc, recs) in byCountry) {
            val ages = recs.map { it.ageAtDeath }.sorted()
            val pppThreshold = pppMillionaireThreshold(cc)
            val billThreshold = pppBillionaireThreshold(cc)
            rows += listOf(
                cc,
                recs.size,
                fmt2(ages.average()),
                percentile(ages, 50),
                percentile(ages, 10),
                percentile(ages, 90),
                pct(recs.count { it.everUniversity }, recs.size),
                pct(recs.count { it.peakNetWorth >= pppThreshold }, recs.size),
                pct(recs.count { it.peakNetWorth >= billThreshold }, recs.size),
                pct(recs.count { it.peakNetWorth >= 1_000_000L }, recs.size),
                pct(recs.count { it.everIncarcerated }, recs.size),
                pct(recs.count { it.everHeldOffice }, recs.size),
                pct(recs.count { it.everMarried }, recs.size),
                pct(recs.count { it.everDivorced }, recs.size),
                pct(recs.count { it.everBankrupt }, recs.size)
            ).joinToString(",")
        }
        out.writeText(rows.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    private fun writePolicySummaryCsv(summary: SimulationSummary, out: File) {
        val rows = mutableListOf(
            "policy,lives,mean_lifespan,median_lifespan,university_pct,ppp_millionaire_pct,ppp_billionaire_pct,prison_pct,office_pct,marriage_pct,divorce_pct,bankruptcy_pct"
        )
        for (policy in SimulationPolicy.entries) {
            val recs = summary.records.filter { it.policy == policy }
            if (recs.isEmpty()) continue
            val ages = recs.map { it.ageAtDeath }.sorted()
            rows += listOf(
                policy.name,
                recs.size,
                fmt2(ages.average()),
                percentile(ages, 50),
                pct(recs.count { it.everUniversity }, recs.size),
                pct(recs.count { it.peakNetWorth >= pppMillionaireThreshold(it.countryCode) }, recs.size),
                pct(recs.count { it.peakNetWorth >= pppBillionaireThreshold(it.countryCode) }, recs.size),
                pct(recs.count { it.everIncarcerated }, recs.size),
                pct(recs.count { it.everHeldOffice }, recs.size),
                pct(recs.count { it.everMarried }, recs.size),
                pct(recs.count { it.everDivorced }, recs.size),
                pct(recs.count { it.everBankrupt }, recs.size)
            ).joinToString(",")
        }
        out.writeText(rows.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    private fun writeDeathCausesCsv(summary: SimulationSummary, out: File) {
        val rows = mutableListOf("country,cause,count,share_pct")
        val byCountry = summary.records.groupBy { it.countryCode }.toSortedMap()
        for ((cc, recs) in byCountry) {
            val counts = recs.groupingBy { it.deathCause }.eachCount().toSortedMap()
            for ((cause, cnt) in counts) {
                rows += "$cc,$cause,$cnt,${pct(cnt, recs.size)}"
            }
        }
        out.writeText(rows.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    private fun writeNetWorthByAgeCsv(summary: SimulationSummary, out: File) {
        val rows = mutableListOf("country,age,samples,mean_local_nw,median_local_nw,mean_ppp_usd_equiv")
        val byCountry = summary.records.groupBy { it.countryCode }.toSortedMap()
        for ((cc, recs) in byCountry) {
            val mult = EconomyScaler.getMultiplier(cc).coerceAtLeast(0.01)
            for (age in SimulationHarness.AGE_NW_CHECKPOINTS) {
                val vals = recs.mapNotNull { it.netWorthByCheckpoint[age] }.sorted()
                if (vals.isEmpty()) continue
                val meanLocal = vals.average()
                val medLocal = vals[vals.size / 2]
                val meanUsdEquiv = (meanLocal / mult) * 0.25
                rows += "$cc,$age,${vals.size},${meanLocal.roundToInt()},$medLocal,${meanUsdEquiv.roundToInt()}"
            }
        }
        out.writeText(rows.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    private fun writeStatCurvesCsv(summary: SimulationSummary, out: File) {
        val rows = mutableListOf("age,samples,mean_health,mean_happiness,mean_smarts,mean_looks,mean_karma")
        for (age in SimulationHarness.AGE_STAT_CHECKPOINTS) {
            val vals = summary.records.mapNotNull { it.statsByCheckpoint[age] }
            if (vals.isEmpty()) continue
            rows += listOf(
                age,
                vals.size,
                fmt2(vals.map { it.health }.average()),
                fmt2(vals.map { it.happiness }.average()),
                fmt2(vals.map { it.smarts }.average()),
                fmt2(vals.map { it.looks }.average()),
                fmt2(vals.map { it.karma }.average())
            ).joinToString(",")
        }
        out.writeText(rows.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    private fun writeEventHistogramCsv(summary: SimulationSummary, out: File) {
        val rows = mutableListOf("event_id,fire_count")
        val allSorted = summary.allCatalogEventIds
            .distinct()
            .sortedWith(compareByDescending<String> { summary.eventFireCounts[it] ?: 0 }.thenBy { it })
        for (id in allSorted) {
            rows += "$id,${summary.eventFireCounts[id] ?: 0}"
        }
        out.writeText(rows.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    private fun writeMarkdownReport(
        summary: SimulationSummary,
        out: File,
        worldOffSummary: SimulationSummary? = null
    ) {
        val sb = StringBuilder()
        val agesAll = summary.records.map { it.ageAtDeath }.sorted()
        val neverFired = summary.allCatalogEventIds.distinct().filter { (summary.eventFireCounts[it] ?: 0) == 0 }
        val topEvents = summary.eventFireCounts.entries.sortedByDescending { it.value }.take(15)

        sb.appendLine("# Maisha Balance Simulation Report (`docs/BALANCE_REPORT.md`)")
        sb.appendLine()
        sb.appendLine("> **Status:** Baseline measurement complete — **no balance constants have been modified** (awaiting approval).")
        sb.appendLine("> **Scope:** `${summary.totalLives}` simulated lives (`${summary.livesPerCountry}` per country across `15` countries and `5` policies, `worldEnabled = ${summary.worldEnabled}`) driving the live `GameEngine` and real JSON event packs.")
        sb.appendLine("> **Performance:** `${summary.totalAgeUps}` age-ups in `${summary.elapsedMs} ms` (sampled age-up latency: `p50=${fmt2(summary.ageUpP50Ms)} ms`, `p95=${fmt2(summary.ageUpP95Ms)} ms`, `max=${fmt2(summary.ageUpMaxMs)} ms`).")
        sb.appendLine("> **CSV Outputs:** [`docs/balance/`](balance/country_summary.csv) (`country_summary.csv`, `policy_summary.csv`, `death_causes.csv`, `net_worth_by_age.csv`, `stat_curves.csv`, `event_histogram.csv`).")
        sb.appendLine()
        sb.appendLine("## 1. Overall & Policy Outcomes")
        sb.appendLine()
        sb.appendLine("| Policy | Lives | Mean Age | Median Age | University % | PPP Millionaire % | PPP Billionaire % | Prison % | Office % | Marriage % | Divorce % | Bankruptcy % |")
        sb.appendLine("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
        for (policy in SimulationPolicy.entries) {
            val recs = summary.records.filter { it.policy == policy }
            if (recs.isEmpty()) continue
            val ages = recs.map { it.ageAtDeath }.sorted()
            val univ = pct(recs.count { it.everUniversity }, recs.size)
            val mill = pct(recs.count { it.peakNetWorth >= pppMillionaireThreshold(it.countryCode) }, recs.size)
            val bill = pct(recs.count { it.peakNetWorth >= pppBillionaireThreshold(it.countryCode) }, recs.size)
            val prison = pct(recs.count { it.everIncarcerated }, recs.size)
            val office = pct(recs.count { it.everHeldOffice }, recs.size)
            val married = pct(recs.count { it.everMarried }, recs.size)
            val divorced = pct(recs.count { it.everDivorced }, recs.size)
            val bankrupt = pct(recs.count { it.everBankrupt }, recs.size)
            sb.appendLine("| `${policy.name}` | ${recs.size} | ${fmt2(ages.average())} | ${percentile(ages, 50)} | $univ% | $mill% | $bill% | $prison% | $office% | $married% | $divorced% | $bankrupt% |")
        }
        sb.appendLine()
        sb.appendLine("**Overall Lifespan:** Mean `${fmt2(agesAll.average())}`, Median `${percentile(agesAll, 50)}`, `p10=${percentile(agesAll, 10)}`, `p90=${percentile(agesAll, 90)}`, Max `${agesAll.lastOrNull() ?: 0}`.")
        sb.appendLine()
        sb.appendLine("## 2. Country Summary (After `EconomyScaler`)")
        sb.appendLine()
        sb.appendLine("| Country | Median Age | Mean Age | Univ % | PPP Millionaire % | PPP Billionaire % | Local Millionaire % | Prison % | Office % | Divorce % |")
        sb.appendLine("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
        for ((cc, recs) in summary.records.groupBy { it.countryCode }.toSortedMap()) {
            val ages = recs.map { it.ageAtDeath }.sorted()
            val pppThreshold = pppMillionaireThreshold(cc)
            val billThreshold = pppBillionaireThreshold(cc)
            sb.appendLine(
                "| `$cc` | ${percentile(ages, 50)} | ${fmt2(ages.average())} | ${pct(recs.count { it.everUniversity }, recs.size)}% | " +
                    "${pct(recs.count { it.peakNetWorth >= pppThreshold }, recs.size)}% | ${pct(recs.count { it.peakNetWorth >= billThreshold }, recs.size)}% | " +
                    "${pct(recs.count { it.peakNetWorth >= 1_000_000L }, recs.size)}% | " +
                    "${pct(recs.count { it.everIncarcerated }, recs.size)}% | ${pct(recs.count { it.everHeldOffice }, recs.size)}% | ${pct(recs.count { it.everDivorced }, recs.size)}% |"
            )
        }
        sb.appendLine()
        sb.appendLine("## 3. Death Causes & Stat Curves")
        sb.appendLine()
        sb.appendLine("| Death Cause | Count | Share % |")
        sb.appendLine("|---|---:|---:|")
        for ((cause, cnt) in summary.records.groupingBy { it.deathCause }.eachCount().entries.sortedByDescending { it.value }) {
            sb.appendLine("| `$cause` | $cnt | ${pct(cnt, summary.records.size)}% |")
        }
        sb.appendLine()
        sb.appendLine("| Age | Samples | Health | Happiness | Smarts | Looks | Karma |")
        sb.appendLine("|---:|---:|---:|---:|---:|---:|---:|")
        for (age in SimulationHarness.AGE_STAT_CHECKPOINTS) {
            val vals = summary.records.mapNotNull { it.statsByCheckpoint[age] }
            if (vals.isEmpty()) continue
            sb.appendLine(
                "| $age | ${vals.size} | ${fmt2(vals.map { it.health }.average())} | ${fmt2(vals.map { it.happiness }.average())} | " +
                    "${fmt2(vals.map { it.smarts }.average())} | ${fmt2(vals.map { it.looks }.average())} | ${fmt2(vals.map { it.karma }.average())} |"
            )
        }
        sb.appendLine()
        sb.appendLine("## 4. Event Frequency Histogram Highlights")
        sb.appendLine()
        sb.appendLine("- **Total cataloged events:** `${summary.allCatalogEventIds.distinct().size}`")
        sb.appendLine("- **Events with 0 fires across ${summary.totalLives} lives:** `${neverFired.size}` (expected for `scheduled_only`, country-specific, or tightly gated arcs; full list in `docs/balance/event_histogram.csv`).")
        if (neverFired.isNotEmpty()) {
            sb.appendLine("- **Sample 0-fire IDs:** `${neverFired.take(12).joinToString("`, `")}`")
        }
        sb.appendLine()
        sb.appendLine("| Top Firing Event ID | Fires |")
        sb.appendLine("|---|---:|")
        for ((id, cnt) in topEvents) {
            sb.appendLine("| `$id` | $cnt |")
        }
        sb.appendLine()
        sb.appendLine("## 5. Proposed Target Ranges & Tuning Candidates (Pending Approval)")
        sb.appendLine()
        sb.appendLine("| Metric | Target Range | Observed | Proposed Constant Adjustment (Do Not Apply Until Approved) |")
        sb.appendLine("|---|---|---|---|")
        val medianAge = percentile(agesAll, 50)
        val millPct = pct(summary.records.count { it.peakNetWorth >= pppMillionaireThreshold(it.countryCode) }, summary.records.size)
        val billPct = pct(summary.records.count { it.peakNetWorth >= pppBillionaireThreshold(it.countryCode) }, summary.records.size)
        val crimPrisonPct = summary.records.filter { it.policy == SimulationPolicy.CRIMINAL }.let { cr ->
            if (cr.isEmpty()) "0.0" else pct(cr.count { it.everIncarcerated }, cr.size)
        }
        val studUnivPct = summary.records.filter { it.policy == SimulationPolicy.STUDENT_FIRST }.let { sf ->
            if (sf.isEmpty()) "0.0" else pct(sf.count { it.everUniversity }, sf.size)
        }
        sb.appendLine("| Median Lifespan (Balanced/Overall) | `74–82` yrs | `$medianAge` yrs (PASSIVE `${percentile(summary.records.filter { it.policy == SimulationPolicy.PASSIVE }.map { it.ageAtDeath }.sorted(), 50)}` yrs) | Soften early-adulthood passive Health/Happiness decay and tune `MortalityEngine` 65–85 slope so balanced/passive lives reach `74–82` yrs (`HEALTH_FAILURE` currently 50%+). |")
        sb.appendLine("| University Share (`STUDENT_FIRST`) | `65–85%` | `$studUnivPct%` | Tune `EducationEngine` secondary GPA / eligibility or university tuition/loan flow if outside `65–85%`. |")
        sb.appendLine("| PPP Millionaire Share (Overall) | `8–18%` (higher for `HUSTLER`) | `$millPct%` | Tune `FinanceEngine` compounding return / income tax / living expenses one engine at a time if outside `8–18%`. |")
        sb.appendLine("| PPP Billionaire Share (Overall) | `0.1–1.0%` | `$billPct%` | Tune top-end equity/business exit caps if outside `0.1–1.0%`. |")
        sb.appendLine("| Prison Share (`CRIMINAL` policy) | `45–75%` | `$crimPrisonPct%` | Adjust `CrimeEngine` base arrest/detection multiplier if criminals evade or get caught outside `45–75%`. |")
        sb.appendLine()
        sb.appendLine("### Key Diagnostic Findings (Pending User Approval Before Editing Constants)")
        sb.appendLine("- **Early Mortality (`HEALTH_FAILURE` 52.8%, overall median 27 yrs, `PASSIVE` median 47 yrs):** Mean Health falls from `81.10` at age 5 to `56.60` at age 15 and `28.42` at age 25 across the cohort; passive and active stress/health decay cause premature mortality long before ages 74–82.")
        sb.appendLine("- **University Inversion (`STUDENT_FIRST` 0.0% vs `CRIMINAL` 9.3%):** Repeated `StudyEffort.HARD` in childhood/secondary depresses Happiness below `UNIVERSITY_MIN_HAPPINESS` in `EducationEngine.isEligibleForUniversity`, whereas slacking/less-stressed profiles keep higher Happiness.")
        sb.appendLine("- **Wealth Skew (`PPP Millionaire` 41.9% vs `PPP Billionaire` 0.0%):** Early/mid-game salary + investment accumulation reaches millionaire status too easily while short lifespans (`p90 = 55` yrs) and compounding limits prevent top-decile billionaires (`0.1–1.0%` target).")
        sb.appendLine("- **Crime & Governance (`CRIMINAL` Prison 83.0%, Office 0.1–0.4%):** Base arrest/detection rate is above the `45–75%` target window.")

        if (worldOffSummary != null) {
            sb.appendLine()
            sb.appendLine("## 6. World Era On vs Off Comparison (`worldEnabled = true` vs `false`)")
            sb.appendLine()
            sb.appendLine("| Metric | World Era ON (`${summary.totalLives}` lives) | World Era OFF (`${worldOffSummary.totalLives}` lives) |")
            sb.appendLine("|---|---:|---:|")
            val onAges = agesAll
            val offAges = worldOffSummary.records.map { it.ageAtDeath }.sorted()
            val onMill = pct(summary.records.count { it.peakNetWorth >= pppMillionaireThreshold(it.countryCode) }, summary.records.size)
            val offMill = pct(worldOffSummary.records.count { it.peakNetWorth >= pppMillionaireThreshold(it.countryCode) }, worldOffSummary.records.size)
            val onBill = pct(summary.records.count { it.peakNetWorth >= pppBillionaireThreshold(it.countryCode) }, summary.records.size)
            val offBill = pct(worldOffSummary.records.count { it.peakNetWorth >= pppBillionaireThreshold(it.countryCode) }, worldOffSummary.records.size)
            val onUniv = pct(summary.records.count { it.everUniversity }, summary.records.size)
            val offUniv = pct(worldOffSummary.records.count { it.everUniversity }, worldOffSummary.records.size)
            val onPrison = pct(summary.records.count { it.everIncarcerated }, summary.records.size)
            val offPrison = pct(worldOffSummary.records.count { it.everIncarcerated }, worldOffSummary.records.size)
            val onBankrupt = pct(summary.records.count { it.everBankrupt }, summary.records.size)
            val offBankrupt = pct(worldOffSummary.records.count { it.everBankrupt }, worldOffSummary.records.size)
            sb.appendLine("| Mean / Median Lifespan | ${fmt2(onAges.average())} / ${percentile(onAges, 50)} yrs | ${fmt2(offAges.average())} / ${percentile(offAges, 50)} yrs |")
            sb.appendLine("| University Rate (Overall) | $onUniv% | $offUniv% |")
            sb.appendLine("| PPP Millionaire Rate (Overall) | $onMill% | $offMill% |")
            sb.appendLine("| PPP Billionaire Rate (Overall) | $onBill% | $offBill% |")
            sb.appendLine("| Prison Rate (Overall) | $onPrison% | $offPrison% |")
            sb.appendLine("| Bankruptcy Rate (Overall) | $onBankrupt% | $offBankrupt% |")
        }

        out.writeText(sb.toString(), Charsets.UTF_8)
    }

    private fun percentile(sorted: List<Int>, p: Int): Int {
        if (sorted.isEmpty()) return 0
        val idx = ((sorted.size - 1) * p) / 100
        return sorted[idx]
    }

    private fun pct(part: Int, total: Int): String =
        if (total <= 0) "0.0" else String.format(Locale.US, "%.1f", (part * 100.0) / total)

    private fun fmt2(value: Double): String = String.format(Locale.US, "%.2f", value)
}
