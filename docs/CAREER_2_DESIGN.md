# Career 2.0 Architecture & Migration Design (`docs/CAREER_2_DESIGN.md`)

> **Phase 4 Architecture Blueprint (`Prompt 44`)** — Target data-driven career simulation spanning **Prompts 45–61**, bridging seamlessly from Career 1.0 (`Room v34`) with lossless save migration.

---

## 1. Design Goals & Architectural Principles

1. **Structural Depth Without Dead Ends:** Replace the flat `JobPool` + uniform 5-rung `JobLadder` with a hierarchical, branched career graph (`Industry -> CareerPath -> Role`), living `Employer` companies, detailed `Contract` compensation packages, 12 `Competency` dimensions, an interactive `YearPlan` / calibration `PerformanceReview` cycle, a dynamic `MarketState` with multi-application pipelines, management hierarchy, 8 signature `JobMode` engines, freelance/startup bridging, late-career retirement planning, and 15 authentic `CountryWorkProfile`s.
2. **Modular Pure-Kotlin Engines:** Split responsibilities cleanly out of the monolithic `3,979`-line `CareerEngine.kt` into cohesive pure-Kotlin engines in `app/src/main/java/com/maisha/game/domain/` (`CareerGraphCatalog`, `CompetencyEngine`, `EmployerEngine`, `ReviewEngine`, `MarketEngine`, `CompensationEngine`, `ManagementEngine`, `JobModeEngine`, `SeparationEngine`, `FreelanceEngine`, `RetirementEngine`) orchestrated by `CareerEngine` + `GameEngine`.
3. **100% Backwards-Compatible Bridge:** Existing callers (`CareerEngine.calculateAnnualSalary`, `Job.level`, `Job.title`, `CareerState.performance`, `CareerTrack`, `acquiredLicenses`, `tradeCertificates`, `AchievementEngine`, `LifeArchetypeEngine`, `FinanceEngine`, `WorldSectorCatalog`) continue resolving cleanly via synchronized compatibility adapters while legacy saves migrate deterministically with zero lost earnings, titles, credentials, or coworkers.
4. **Hard Stage & Anti-Farming Locks Preserved:** Never bypass `age >= 18` full-time & military (`!expelled`), `age >= 21` licenses, `age >= 16` student part-time & tracks, `age >= 14` side hustles, incarceration `"Career & School Suspended"` lock, per-year anti-farming flags, or `StageGatingUiTest`.

---

## 2. Target Domain Model & Career Lifecycle State Diagram

```
Industry (~16)
  └── CareerPath (~60; includes universal + 15 country-flavor clusters)
        └── Role (levels 1..10, branched from L5: Specialist IC vs Manager, plus domain sub-specialisations)
              ├── Qualifications (SchoolStage / UniversityMajor / CareerLicense / TradeCertificate / Competency floor / Min XP)
              └── Assigned to Employer (persistent company per country/run, 6 culture traits, financial health, BenefitsPackage)
                    └── Active Employment Contract (salary band, base, bonus, commission, overtime, equity+cliff+vesting, allowances, 13th month, pension match, commute/remote)
                          ├── Competencies (12 scores 0..100, Role Fit %, Path XP, Industry Years, decay/obsolescence)
                          ├── Work Year Cycle (10 Effort Points YearPlan -> 2-3 Role Goals + Stretch Projects -> Calibration PerformanceReview)
                          ├── Team & Management (5-10 person org, Rivals, Mentors/Proteges, L5+ Direct Reports, Executive Strategy)
                          ├── Signature JobMode (Medical, Legal, Software, Education, Sales, Trades, Agriculture, Transport)
                          ├── Market & Applications (MarketState heat, up to 5 open JobApplications, Headhunters, Counter-offers, Reliability, CV Timeline)
                          └── Transitions (Separation/Severance/Unemployed Runway <-> Freelance/Consulting <-> Startup/BusinessEngine <-> Phased/Full Retirement + Legacy)
```

### Career Lifecycle State Diagram

```mermaid
stateDiagram-v2
    [*] --> YouthAndStudent: Age 0..17
    YouthAndStudent --> JobMarket: Age 18+ or School Leaver
    YouthAndStudent --> FreelanceGig: Age 14+ Crafts / 16+ Gig & Part-Time

    state "Employed Lifecycle (Year Loop)" as Employed {
        [*] --> SetYearPlan
        SetYearPlan --> ActiveYearExecution: 10 Effort Points + JobMode Actions + Training + Team Interactions
        ActiveYearExecution --> AgeUpReview: Compensation + Taxes + Leave + Cross-System Health/Family
        AgeUpReview --> PromotedOrRaised: Review = Exceeds/Meets & Promotion Won (L1..L10 / BranchChoice)
        AgeUpReview --> CalibrationOrPIP: Review = Unfair Calibration -> Appeal OR Needs Improvement -> PIP
        PromotedOrRaised --> SetYearPlan
        CalibrationOrPIP --> SetYearPlan
    }

    JobMarket --> Employed: Application -> Interview (+Moment) -> Offer Accepted / Countered
    Employed --> Employed: Internal Transfer / Counter-Offer Stay / Branch Fork (L5+)
    Employed --> SeparationSettlement: Layoff / Company Bust / Fired / Resigned (Notice Period) / Contract End
    Employed --> FreelanceConsulting: The Leap / Retainer / Intrapreneur Spin-Out
    Employed --> StartupFounder: The Leap -> BusinessEngine (hireFamilyMember)
    Employed --> PhasedOrFullRetirement: Age 60+ (or Early Penalty) -> Golden Handshake & Pension

    SeparationSettlement --> Unemployed: Severance + Unemployment Support + CV Gap Recorded
    Unemployed --> JobMarket: Search / Retraining / Boomerang / Returnship -> Re-hired
    Unemployed --> FreelanceConsulting: Bridge Gigs / Consulting Clients
    Unemployed --> IncarceratedSuspended: Arrest / Sentence
    Employed --> IncarceratedSuspended: Arrest / Felony Separation
    IncarceratedSuspended --> Unemployed: Sentence Completed / Released

    FreelanceConsulting --> Employed: Return to Payroll
    FreelanceConsulting --> StartupFounder: Scale Clients -> BusinessEngine
    FreelanceConsulting --> PhasedOrFullRetirement: Wind Down & Retire

    PhasedOrFullRetirement --> Employed: Unretire / Advisory Consulting
    PhasedOrFullRetirement --> [*]: End of Life -> LifeSummary Career Timeline & Legacy Points
```

---

## 3. Detailed Target Model Specifications (`Prompts 45–58`)

### 3.1 Career Graph JSON (`assets/data/careers/`, `Prompt 45`)
- **Asset Layout:**
  - `assets/data/careers/industries.json` — `16` industries (`technology`, `healthcare`, `law_justice`, `finance`, `education`, `construction_trades`, `manufacturing`, `agriculture_food`, `transport_logistics`, `hospitality_tourism`, `retail_sales`, `media_creative`, `public_service`, `energy_mining`, `security_military`, `science_research`), each with ID, title key, aging competency tags, and `WorldJobSector` mapping.
  - `assets/data/careers/paths_*.json` — `~60` `CareerPath` definitions (`40+` at Prompt 45 launch; covering all 9 `JobLadder` families + all 130 `JobPool` IDs + 15 country-distinctive local paths), each linking to optional `jobModeId` (`Prompt 52–53`), industry ID, and branched `Role` graph.
  - `assets/data/careers/country_work_profiles.json` — `15` `CountryWorkProfile` entries + neutral `"XX"` (`Prompt 54`).
- **`Role` Definition (`8–10` levels per path):**
  - `id`, `pathId`, `titleKey` (resolved via `res/values/strings.xml`), `level` (`1..10`), `branch` (`CORE`, `IC_SPECIALIST`, `MANAGER`, `EXECUTIVE`, or domain specialisation e.g. `MEDICAL_SURGEON`, `MEDICAL_GP`, `MEDICAL_PAEDIATRICS`, `MEDICAL_PSYCHIATRY`, `MEDICAL_PUBLIC_HEALTH`; `SOFTWARE_BACKEND`/`MOBILE`/`DATA`/`SECURITY`; `LEGAL_LITIGATION`/`CORPORATE`/`PROSECUTOR`/`JUDGE`; `EDUCATION_TEACHER`/`HOD`/`PRINCIPAL`/`INSPECTOR`), `salaryMultiplier` (resolved through `EconomyScaler` from industry base), `requiredEducation`, `requiredLicense`, `requiredTrade`, `requiredSkillBypass`, `competencyWeights: Map<CompetencyType, Int>`, `requiredCompetencyFloor`, `minYearsInIndustry`, `allowedCountries` (`empty` = universal), `lateralRoleIds`.
- **Legacy Mapping:** Every existing `JobPool.jobs` ID (`130` jobs) carries an explicit mapping entry to `(pathId, entryLevel)` + a level-proportional migration table from `Job.level` (`1..5`) to new `Role.level` (`1..10`).

### 3.2 Competencies & Career XP (`Prompt 46`)
- **`CompetencyType` (`12` enum entries):** `TECHNICAL`, `ANALYTICAL`, `COMMUNICATION`, `LEADERSHIP`, `CREATIVITY`, `SALES`, `FINANCE`, `MANUAL_TRADE`, `CARE_EMPATHY`, `ORGANISATION`, `NEGOTIATION`, `RESILIENCE`.
- **Seeding (old & new saves):** Computed deterministically on migration/creation from `education.stage`, `universityMajor`, `education.childhoodAptitude` + `aptitudeScore`, active `traits`, `skills`, `tradeCertificates`, and `acquiredLicenses`, clamped `5..85` (leaving headroom for training).
- **Dynamics:** `RoleFit = sum(playerComp[c] * role.weight[c]) / sum(role.weight[c])`. Role Fit feeds annual performance (`CareerState.performance` kept synced), interview/application screening, and promotion readiness. Training actions (`COURSE`, `CERTIFICATION`, `STRETCH_ASSIGNMENT`, `MENTOR_SESSION`, `SELF_STUDY`, `CONFERENCE`) respect annual time/energy budgets and apply diminishing returns above `75`; dormant competencies decay (`-1..-2/yr`), and `WorldModifiers` + industry obsolescence flags adjust competency weight/decay.
- **Experience Counters:** `pathXp: Map<String, Int>`, `industryYears: Map<String, Int>`, `roleXp: Int`, plus `50%` transferable path XP when switching within the same industry (`20%` cross-industry).

### 3.3 Employers, Culture & Benefits (`Prompt 47`)
- **`EmployerProfile` (`id`, `name`, `industryId`, `sizeBand`, `countryCode`, `city`, `foundedYear`, `reputation`, `financialHealth`, `culture: CultureProfile`, `benefits: BenefitsPackage`, `isPublicBody`):**
  - `SizeBand`: `MICRO`, `SMALL`, `MEDIUM`, `LARGE`, `MULTINATIONAL`, `PUBLIC_BODY`.
  - `CultureProfile` (`0..100` each): `pay`, `stability`, `growth`, `workLife`, `ethics`, `prestige`.
  - `BenefitsPackage`: `healthCoverTier`, `pensionMatchPercent`, `paidLeaveDays`, `parentalLeaveWeeks`, `remotePolicy` (`ON_SITE`, `HYBRID`, `REMOTE`), `housingAllowancePct`, `transportAllowancePct`, `mealAllowanceFixed`, `bonusStyle`, `trainingBudget`.
  - Country-appropriate name generators + **real-company blocklist unit test** (`Prompt 47`). Persistent employer pool per character/country (`employersById: Map<String, EmployerProfile>` capped cleanly) reacts yearly to `EconomicClimate` & `WorldModifiers`.

### 3.4 Year Plan, Role Goals & Calibration Review (`Prompt 48`)
- **`YearPlanAllocation` (sum `== 10` Effort Points):** `coreDuties`, `stretchProjects`, `learning`, `networking`, `wellbeing`. One-tap **`Auto Plan`** presets map legacy `COAST` / `NORMAL` / `GRIND` cleanly so existing tests/balance behave predictably within tolerance.
- **`RoleGoal` (`2–3` per year):** Domain-relevant metrics (`quota`, `shipped`, `passRate`, `patientsSeen`, `safetyRecord`, `deadlineOnTime`) with progress (`0..100`).
- **`StretchProject`:** Multi-year (`1–3 yrs`) optional initiative shareable with workplace coworkers (`WorkplacePerson`).
- **`PerformanceReviewResult`:** `EXCEEDS`, `MEETS`, `NEEDS_IMPROVEMENT`, `UNACCEPTABLE`, itemized causal factors (RoleFit, Goals, Competency, Stretch, Supervisor fairness), and calibration appeal when low supervisor competence or high strictness produces an unfair rating. Connected seamlessly to `onPip`, credit-stealing, raises, bonuses, and promotions.

### 3.5 Job Market, Applications, Offers & Total Comp (`Prompts 49–50`)
- **`MarketState`:** Per `(countryCode, industryId)` tracking `hiringHeat` (`0..100`), `wageIndex` (`0.75..1.35`), and `applicantCompetition`, updated yearly from `EconomicClimate` and `WorldModifiers.sectorJobBias`.
- **`JobApplication` (`max 5` open simultaneously):** Stages `APPLIED` -> `SCREENED` -> `INTERVIEW` -> `OFFER` | `REJECTED`, resolved in `0..1` years via `JobInterviewSession` + `Moment` (`ActiveMoment.JobInterview`) -> `JobOffer` comparison -> `NegotiationChallenge` -> current employer `counterOffer`.
- **`CompensationPackage` & `SalaryBand`:** Role band `(min, mid, max)` with `bandPosition` (`0f..1f`), `baseSalary`, `annualBonusPct`, `commissionAmount`, `overtimePay`, `equityGrant` (`sharesGranted`, `strikeOrShareValue`, `vestYears` e.g. `4`, `cliffYears` e.g. `1`, `vestedUnits`, `cashedOutUnits`), `housingAllowance`, `transportAllowance`, `mealAllowance`, `has13thMonthPay`, `employerPensionMatch`, `insuranceBenefitValue`. Reconciled line-by-line into `FinanceEngine.computeAnnualCashFlow` and `CashFlowLedgerSheet`.
- **Network, Reliability & CV Gaps:** `NetworkContact` list (from coworkers/mentors, decaying without contact), `reliabilityScore` (`0..100`, falling on short `<2yr` hops), and `CvEntry` list recording employer ID/name, role title, start/end age, separation reason, gap explanation, and awards.

### 3.6 Workplace v2, Signature JobModes & Global Context (`Prompts 51–55`)
- **Teams & Management (`Prompt 51`):** `workplaceRoster` expands to `5–10` `WorkplacePerson`s (`Supervisor`, `Skip-Level`, `Rival`, `Mentors`, `Peers`, `Direct Reports`) adding `competencies`, `ambition`, `loyalty`, `salaryOrLevel`, `isDirectReport`, `menteeIds`. From Role `level >= 5` (`MANAGER` track), unlock Hiring/Coaching/Promoting/Disciplining/Firing direct reports, team morale/delivery, and delegation. From `Director+` (`L7+`), unlock executive board strategy reusing `BusinessEngine` primitives.
- **`JobModeEngine` (`Prompts 52–53`):** Pure-Kotlin interface `JobModeHandler` with per-mode feature flags (`FeatureFlags.jobModes`), yearly setup, capped energy/time actions, persisted `JobModeState` (`sealed interface` discriminated by `@Serializable`), and 8 modes (`MEDICAL`, `LEGAL`, `SOFTWARE`, `EDUCATION`, `SALES`, `TRADES`, `AGRICULTURE`, `TRANSPORT`).
- **`CountryWorkProfile` (`Prompt 54`):** Loaded from `country_work_profiles.json` for all `15` countries + `"XX"`; governs `informalEconomyShare`, `publicSectorEntry` (`EXAM`/`INTERVIEW`/`POSTING`), `apprenticeshipEnabled`, `nationalServiceAge`/`years`, `standardWeeklyHours`, `overtimeNorm`, `noticeWeeks`, `severanceWeeksPerYear`, `unemploymentSupportTier` (`NONE`/`LIMITED`/`GENEROUS`), `has13thMonthPay`, `unionStrength`, `typicalFirstJobs`, and overseas labor contract hooks (reusing `RelocationEngine.remitMoneyHome`). Document assumptions in `docs/CAREER_COUNTRY_NOTES.md`.
- **Work-Life & Satisfaction (`Prompt 55`):** Weekly breakdown (`workHours`, `commuteHours`, `familyHours`, `restHours`), commute mode/cost/stress from `CountryCatalog.flavorFor(code).commonTransportMode`, `jobSatisfaction` (`0..100`) separate from `performance`, `LeaveState` (`annualLeaveRemaining`, `sickLeaveUsed`, `parentalLeaveYears`, `sabbaticalActive`), and gentle cross-system health/relationship modifiers with clear UI explanation strings.

### 3.7 Separations, Freelance/Startups & Late Career (`Prompts 56–58`)
- **`SeparationReason` (`Prompt 56`):** `LAYOFF`, `FIRED_FOR_CAUSE`, `RESIGNED`, `COMPANY_CLOSURE`, `CONTRACT_END`, `RETIREMENT`, `INCARCERATED`. Applies country-specific notice, severance, unemployment stipend (`UnemploymentState`: `monthsRemaining`, `stipendPerYear`, `retrainingProgram`, `returnshipAvailable`), wrongful dismissal / whistleblower legal actions, and non-dead-end comebacks (boomerang, pivot w/ transferable XP, gig bridging).
- **`SelfEmploymentState` (`Prompt 57`):** Supports `FREELANCE_CONSULTING` (clients, `utilisationRate`, `dayRate`, retainers, feast-or-famine, self-managed tax & pension), `GIG_WORKER` (`ratingScore`, bridging pay), and **The Leap** calculator (`runwayMonths` vs burn) connecting cleanly to `BusinessEngine.startBusiness`, `BusinessEngine.hireFamilyMember`, and intrapreneurial `PITCH_PROJECT` spin-outs.
- **Late Career & Legacy (`Prompt 58`):** Age `>= 55` age-bias & skill-obsolescence dilemmas, phased retirement (`partTimeFraction = 0.5f`), post-retirement consulting, mentoring juniors -> protege outcomes, `GoldenHandshake` send-off `StoryScene`, Retirement Planner gap analysis backed by `FinanceEngine.applyPension`, career awards/publications feeding `LifeSummaryScreen` Documentary (`Prompt 13`) + Monument highlights + `LegacyPoints` (`Prompt 19`), and full-life visual **Career Timeline CV**.

---

## 4. Persistence & Migration Strategy (Room `v34+` & `.maisha`)

### 4.1 New Persisted Fields on `CareerState` (Serialized in `CharacterEntity.careerJson`)
To keep Room migrations minimal, fast, and `.maisha` (`MaishaSaveCodec`) cross-compatible, rich structured career sub-states live inside `CareerState` (`careerJson`, `TEXT NOT NULL DEFAULT '{}'`) with `kotlinx.serialization` default values (`ignoreUnknownKeys = true`, `encodeDefaults = true` in `SerializationUtils`), while optionally elevating compact queryable/indexed columns only when needed by `SlotSummary` or DAO queries:

| New Field on `CareerState` | Type & Default | Introduced | Purpose |
|---|---|---|---|
| `migrationVersion` | `Int = 0` (`1` after Career 2.0 backfill) | P45 | Tracks idempotent Career 2.0 one-time save upgrade. |
| `industryId` / `pathId` / `roleId` | `String? = null` | P45 | Active Career 2.0 graph pointers alongside synced `currentJob`. |
| `roleLevel` / `branchId` | `Int = 1` / `String? = null` | P45 | Graph role level (`1..10`) and chosen specialization/management branch. |
| `employerId` / `knownEmployers` | `String? = null` / `Map<String, EmployerProfile> = emptyMap()` | P47 | Active employer key + compact persisted employer snapshots (`<= 12`). |
| `competencies` | `Map<CompetencyType, Int> = emptyMap()` | P46 | 12 competency scores (`0..100`) seeded on load/creation if empty. |
| `pathXp` / `industryYears` | `Map<String, Int> = emptyMap()` | P46 | Cumulative XP per `CareerPath` and years per `Industry`. |
| `trainingActionsUsedThisYear` / `lastTrainedYear` | `Int = 0` / `Int = -1` | P46 | Anti-farming training caps and inactivity decay clock. |
| `contract` | `CompensationContract? = null` | P47/P50 | Base, band position, bonus, commission, allowances, equity grant/vesting, benefits. |
| `yearPlan` / `activeGoals` / `activeStretchProject` / `lastReview` | Nullable/List defaults (`emptyList()`, `null`) | P48 | Annual 10-pt effort split, 2–3 goals, multi-year project, last `PerformanceReviewResult`. |
| `marketState` / `openApplications` / `pendingOffers` / `networkContacts` | Collections/null defaults | P49 | Market conditions, max 5 open applications, offer queue, contact network. |
| `reliabilityScore` / `jobHopCount` / `lastHireAge` | `Int = 85` / `Int = 0` / `Int? = null` | P49 | Anti-hopping reliability meter and cooldown tracking. |
| `cvTimeline` | `List<CvEntry> = emptyList()` | P49/P58 | Structured CV ledger (employers, roles, gaps, separations, awards). |
| `directReports` / `executiveInitiatives` / `mentoredProteges` | Lists default `emptyList()` | P51 | Management team sub-nodes, multi-year exec bets, protege outcomes. |
| `jobModeState` | `JobModeState? = null` | P52/P53 | Polymorphic persisted state for active signature mode. |
| `workLifeState` / `jobSatisfaction` / `leaveState` | Default objects / `65` | P55 | Commute/hours, satisfaction (`0..100`), annual/parental/sabbatical leave. |
| `unemploymentState` / `lastSeparation` | Default / `null` | P56 | Runway months, benefits eligibility, gap count, wrongful-dismissal state. |
| `selfEmploymentState` | `SelfEmploymentState? = null` | P57 | Freelance clients/retainers/utilisation or gig rating. |
| `phasedRetirementFraction` / `careerAwards` / `protegeCount` | `Float = 1.0f` / `emptyList()` / `0` | P58 | Phased/consulting retirement, awards, publications, career legacy points. |

*(Every new enum uses forward-compatible unknown fallback; `CharacterEntity` adds a dedicated `careerExtendedJson` column ONLY if `careerJson` payload size profiling in `Prompt 49–58` indicates separation is cleaner, in which case `MaishaDatabase` increments `v34 -> v35` with `ALTER TABLE character_save ADD COLUMN careerExtendedJson TEXT NOT NULL DEFAULT '{}'` plus exported `35.json` schema in `app/schemas/`.)*

### 4.2 Lossless Legacy Save Migration Plan (`MigrateCareer1To2`)

Executed idempotently inside a pure-Kotlin `CareerMigrationBridge` (triggered in `CharacterSaveMapper.toSavedGame` post-decode AND inside `CareerEngine.ensureWorkplaceInitialized`):
1. **Before Prompt 45:** Capture real JSON fixture(s) of pre-Prompt-45 saves (covering: unemployed adult, mid-ladder Level 3 `Doctor`, Level 5 `Military General`, `CareerTrack.SOFTWARE` L2 + `EXECUTIVE_MBA`, `TradeCertificate.ELECTRICAL_SYSTEMS` worker, retired age 68 pensioner, incarcerated worker, student w/ `PartTimeJob.TUTORING`) in `app/src/test/resources/fixtures/pre_p45_saves/` and run them in `PersistenceHardeningTest` after **every** prompt.
2. **Existing `Job` -> `(CareerPath, Role)` Mapping Table:**
   - Explicit lookup mapping every one of the **130 `JobPool` IDs** (68 universal + 62 country-flavor) to its `industryId` and `pathId`.
   - Ladder scaling: old `Job.level` `1..5` maps onto new `Role.level` (`1 -> L1`, `2 -> L3`, `3 -> L5`, `4 -> L7`, `5 -> L9`) preserving exact **current `job.baseSalary`**, **`job.title`** (via fallback display preservation until next promotion), **`yearsAtCurrentJob`**, **`promotionsEarned`**, **`performance`**, **`stress`**, **`bossRelationship`**, and **`onPip`**.
   - Any unknown/custom job ID falls back cleanly to generic path `"general_operations"` at the role level closest in base pay to its `baseSalary`, keeping pay invariant (`0` pay drop).
3. **Existing `CareerTrack` (`trackLevel 0..3`) Mapping:**
   - Seeds proportional `pathXp` (`trackLevel * 250 + trackProgress * 2`), maps `PRO_SPORTS`/`ENTERTAINMENT` talent & `fame` continuity without losing `endorsementActive` or `endorsementPayoutPerYear`, and seeds `competencies` matching the track.
4. **Existing `CareerLicense` & `TradeCertificate` Mapping:**
   - Preserves `career.acquiredLicenses` and `education.tradeCertificates` intact (both continue unlocking specialist roles, raising competency caps, and maintaining `+10%`/`+8%` salary equivalence).
5. **Existing `workplaceRoster` & `colleagueRelationships` Mapping:**
   - Existing `WorkplacePerson` entries keep exact `id`, `name`, `role`, `relationshipLevel`, `competence`, `strictness`, `isSupervisor`, `isRival`, `isMentor`, `avatarConfig`, and `interactedThisYear`, receiving default `ambition = 50`, `loyalty = 55`, and seeded competencies in place. Any orphan names in `colleagueRelationships` not on `workplaceRoster` are converted into peers (`total roster 5..10`) instead of discarded.
6. **Existing `jobHistory` -> `cvTimeline` Mapping:**
   - Converts historical `jobHistory: List<String>` titles into sequential legacy `CvEntry(isLegacyEstimated = true)` entries on first upgrade while keeping `jobHistory` list intact for existing `AchievementEngine`, `CollectionsCatalog`, and UI readers.
7. **Verbatim Preserved Fields (No Remapping Drop / Safe Defaults Retained):**
   - `CareerState.yearsAtCurrentJob`, `isRetired`, `pensionAmount`, `sideHustleDoneThisYear`, `workEffortThisYear`, `plannedWorkEffort`, `isDeployed`, `pendingDeployment`, `partTimeWorkedThisYear`, `activePartTimeJob`, `partTimeEarningsCollected`, `partTimeHoursWorked`, `energyLevel`, `energyRestedThisYear`, `companyName`, `performance`, `stress`, `bossRelationship`, `officeWorkActionDoneThisYear`, `kissUpDoneThisYear`, `askPromotionDoneThisYear`, `networkColleagueDoneThisYear`, `promotionsEarned`, `athleticism`, `musicalTalent`, `fame`, `endorsementActive`, `endorsementPayoutPerYear`, `gymTrainedThisYear`, `musicTrainedThisYear`, `talentGigDoneThisYear`, `fameIdleYears`, `onPip`, `pipDeliverableCompletedThisYear`, `pipAppealedThisYear`, `licenseExamAttemptedThisYear`, all `Job` flags (`skillBypass`, `minSkillLevel`, `isMilitary`, `requiresDrivingLicense`, `requiredLicense`, `requiredTrade`, `minFollowers`), and all `SocialMediaState` fields stay populated and synchronized identically on old and migrated saves.

---

## 5. Phased Delivery Plan (`Prompts 45–61`) & Dependency Map

```mermaid
flowchart LR
    P44[44: Audit & Design] --> P45[45: Industries, Paths & Roles JSON]
    P45 --> P46[46: Competencies & Training]
    P46 --> P47[47: Employers, Culture & Benefits]
    P47 --> P48[48: Year Plan, Goals & Review Day]
    P48 --> P49[49: Job Market, Offers & CV]
    P49 --> P50[50: Total Comp, Equity & Taxes]
    P50 --> P51[51: Workplace v2, Rivals & Mgmt]
    P51 --> P52[52: JobMode Framework + Med/Legal/SWE]
    P51 --> P53[53: 5 Signature JobModes]
    P52 --> P54[54: 15 CountryWorkProfiles + XX]
    P53 --> P54
    P54 --> P55[55: Work-Life, Commute & Satisfaction]
    P55 --> P56[56: Separations, Gaps & Comebacks]
    P56 --> P57[57: Freelance, Gig & Startup Leap]
    P57 --> P58[58: Late Career, Retirement & Legacy]
    P58 --> P59[59: 150 Events + 8 Arcs]
    P59 --> P60[60: Career Hub Rich UI Rebuild]
    P60 --> P61[61: 5,000-Life Career Sim & Balance]
```

| Phase Cluster | Prompts | Key Deliverables | Verification Gate |
|---|---|---|---|
| **Foundation** | `44`–`47` | Audit/Design docs + `CAREER RULES`; 12+ industries & 40–60 paths JSON (`assets/data/careers/`); pre-P45 save fixtures; 12 competencies + XP; Employer entities + 6 culture axes + benefits | `assembleDebug`, `GlobalContentCoverageTest`, `PersistenceHardeningTest`, deterministic 30–40yr branch/employer tests |
| **Core Work Loop** | `48`–`50` | 10-pt Year Plan + goals + Review calibration StoryScene; MarketState + 5 applications + headhunters + NegotiationChallenge + Reliability/CV; Total Comp + equity cliff/vesting + `CashFlowLedgerSheet` reconciliation | Seeded YearPlan/Auto tests, 40yr tenure/hopping tests, 15-country ledger reconciliation |
| **Depth & Modes** | `51`–`53` | Living 5–10 person teams + Rivals + Mentors/Proteges + L5+ Manager Desk + Director+ strategy; `JobMode` framework (`feature-flagged`) + 8 signature modes + 6–10 events each | 30yr seeded Manager & per-mode sims, anti-farming tests, rollback flag tests |
| **Global & Life Integration** | `54`–`58` | 15 `CountryWorkProfile`s + `XX` + `CAREER_COUNTRY_NOTES.md`; Hours/Commute/Satisfaction/Leave donut; Separation/Severance/Unemployment/Comebacks; Freelance/Gig/Leap via `BusinessEngine`; Phased retirement + Planner + Career Timeline CV | 15-country profile coverage, KE vs DE divergence test, recession/overwork/leap/45yr retirement sims |
| **Narrative, Rich UI & Balance** | `59`–`61` | 150 career events + 8 3-step arcs (Schema 2.0) + `EVENT_COVERAGE.md`; Full Career Hub UI rebuild on UI Kit + Richness Bar + 360dp Light/Dark visual captures; Prompt 22 harness extension (6 policies x 5,000 lives/country + 300-career `<45s` smoke tests) -> Balance Report (await user approval before tuning) | `lintEvents`, `StageGatingUiTest`, pixel/visual screenshot QA, `assembleRelease`, 300-career smoke suite |

---

## 6. Risk Matrix & Mitigations

| Risk Area | Specific Threat | Mitigation Plan |
|---|---|---|
| **Save Compatibility** | Adding new `CareerState` fields, changing `Job.level` range (`1..5 -> 1..10`), or altering `WorkplacePerson` breaks pre-Prompt-45 Room rows or `.maisha` JSON imports. | Capture real pre-Prompt-45 serialized saves before Prompt 45 edits; never rename/remove legacy JSON keys (`currentJob`, `jobHistory`, `workplaceRoster`, `acquiredLicenses`); run idempotent `CareerMigrationBridge` on decode + round-trip tests in `PersistenceHardeningTest` on every prompt. |
| **Economic & Gameplay Balance** | Compounding salary bands, equity grants, 13th-month pay, bonuses, and job-hopping could inflate net worth 10x or make Freelance / Coast / Climbing obsolete. | Keep `COAST/NORMAL/GRIND` `Auto Plan` behavior calibrated to prior baselines until Prompt 61; cap hopping frequency via `reliabilityScore` + cooldown; enforce `EconomyScaler` on every cash figure; gate tuning cleanly behind Prompt 61's 5,000-life report & user sign-off. |
| **Content Volume & Localization Bloat** | 60 career paths x 8–10 roles + 150 new events + 8 mode desks + `values/` string keys can bloat APK size, create missing `XX` strings, or introduce cultural stereotypes. | Keep career graph & event data compact normalized JSON (`~100–250 KB` total, zero raster assets); validate every string key resolution across all 15 countries + `"XX"` in `GlobalContentCoverageTest`; enforce `< 280` chars + Schema 2.0 tags in `lintEvents`; document all country work assumptions in `docs/CAREER_COUNTRY_NOTES.md`. |
| **Complexity & Monolith Growth** | Packing prompts 45–58 into the existing `3,979`-line `CareerEngine.kt` and `5,857`-line `CareerScreen.kt` creates brittle coupling and slow incremental builds. | Modularize domain logic into dedicated pure-Kotlin files (`domain/career/*.kt`) and UI cards/sheets into focused feature components (`ui/components/career/*.kt`), delegating safely from `CareerEngine` / `CareerScreen`. |
| **Stage / Prison Gate Regressions** | New Year Plan, Job Market, Freelance, or Trade sheets accidentally surfacing for minors (`< 18` / `< 16` / `< 14` / `< 21`), retirees, or incarcerated characters. | Funnel every tab/CTA/action check through explicit pure-Kotlin eligibility helpers + Compose `LaunchedEffect` guards and run `StageGatingUiTest` on every UI-touching prompt. |
