# Career System Audit (`docs/CAREER_AUDIT.md`)

> **Phase 4 Baseline (`Prompt 44`)** — Full inventory of Maisha's existing Career 1.0 data models, catalogs, domain engines, cross-system readers/writers, persistence storage, stage-gating invariants, UI components, event packs, and documentation reconciliation prior to Career 2.0 implementation (`Prompts 45–61`).
> **Baseline DB Version:** Room `v34` (`app/schemas/com.maisha.game.data.local.MaishaDatabase/34.json`).

---

## 1. Doc Conflict Resolution (`GAME_OVERVIEW.md` vs `CLAUDE.md`)

**Conflict Identified:**
- `docs/GAME_OVERVIEW.md` (`L148`, `L151`) previously described a **"6-tier corporate ladder"** (`Entry -> Mid -> Senior -> Lead -> Director -> Executive`) without clarifying that it is a UI display abstraction, whereas `docs/GAME_OVERVIEW.md` (`L494`) and `CLAUDE.md` (`L220`, `L377`) described a **5-rung `JobLadder`** across **9 job families**.

**Ground Truth in Code:**
1. **Domain Model (`app/src/main/java/com/maisha/game/data/model/Career.kt:289–402`):**
   - `object JobLadder` defines **9 families** (`SOFTWARE`, `MEDICAL`, `LEGAL`, `CORPORATE`, `EDUCATION`, `MEDIA`, `SERVICE`, `MILITARY`, `GENERAL`).
   - Every single family list in `JobLadder` has **exact length `5`** (`levels 1..5`, `JobLadder.maxLevel(jobId) == 5`).
   - Separately, `enum class CareerTrack` (`Career.kt:209–217`) defines **6 non-`NONE` parallel tracks** (`ENTERTAINMENT`, `PRO_SPORTS`, `MEDICAL`, `LEGAL`, `SOFTWARE`, `CORPORATE`) each spanning **`4` levels** (`trackLevel` `0..3`, `MAX_TRACK_LEVEL = 3`).
2. **UI Mapping (`app/src/main/java/com/maisha/game/ui/components/CareerHeroCard.kt:114–120` & `CareerProgressVisuals.kt:461–521`):**
   - `CareerSixRankRoad` renders **6 visual labels** (`Entry`, `Mid`, `Senior`, `Lead`, `Director`, `Executive`) mapped over the 5 domain rungs via:
     - `job.level == 1 -> tier 0 (Entry)`
     - `job.level == 2 -> tier 1 (Mid)`
     - `job.level == 3 -> tier 2 (Senior)`
     - `job.level == 4 -> tier 3 (Lead)`
     - `job.level == 5 -> tier 5 (Executive)`, jumping over index `4 (Director)` when `job.level >= maxLevel && maxLevel >= 5`.

**Resolution:** **`CLAUDE.md` is accurate** (`5`-rung `JobLadder` across `9` families). **`docs/GAME_OVERVIEW.md:148, 151` has been corrected** to clarify that the **5-rung `JobLadder`** is the domain truth and `CareerSixRankRoad` is a 6-slot UI display stepper.

**Secondary Code Discrepancy Found During Audit:**
- `CareerEngine.promoteJob` (`CareerEngine.kt:2430–2436`) mutates `Job.baseSalary` directly on every promotion (`baseSalary * (1.15 + [0.0..0.08])`), and `CareerEngine.calculateAnnualSalary(job)` returns `job.baseSalary` (`CareerEngine.kt:2540`). However, legacy `CareerFormatter.formatSalary` (`CareerFormatter.kt:19–23`, still called at `CareerScreen.kt:5020`) computes `job.baseSalary * (1.0 + (job.level - 1) * 0.15)`, double-counting `job.level` in that secondary card label while `CareerHeroCard` displays raw `job.baseSalary`. Career 2.0's `Contract` / Salary Band model (`Prompt 45` & `Prompt 50`) will unify salary calculation behind a single source of truth.

---

## 2. Persisted Entities, Fields & Serialization Map

### 2.1 Primary Career Model (`app/src/main/java/com/maisha/game/data/model/Career.kt`)

| Entity | Field | Type | Default | Semantics & Reader/Writer Scope |
|---|---|---|---|---|
| `CareerState` | `currentJob` | `Job?` | `null` | Active full-time job snapshot; `null` when unemployed/retired. Read/written across `CareerEngine`, `FinanceEngine`, `GameEngine`, `CrimeEngine`, `RelocationEngine`, `AchievementEngine`, `LifeArchetypeEngine`, `CollectionsCatalog`, UI. |
| `CareerState` | `jobHistory` | `List<String>` | `emptyList()` | Append-only former `Job.title` strings (unbounded; pushed in `clearEmployment`, `CrimeEngine`, `RelocationEngine`). Read by `CareerScreen`, `MilestoneEngine`, `LifeArchetypeEngine`, `CollectionsCatalog`, `AchievementEngine`. |
| `CareerState` | `yearsAtCurrentJob` | `Int` | `0` | Reset on hire/promotion (`promoteJob`) and job loss; incremented in `CareerEngine.workYear`. Drives `PROMOTION_INTERVAL_YEARS` (every `3` yrs) and `"five_year_tenure"` (10 yrs in `AchievementEngine`). |
| `CareerState` | `isRetired` | `Boolean` | `false` | Set permanently in `CareerEngine.retire` (age `>= 60`). Hides Job Listings & Trade Academy in UI; enables pension payout. |
| `CareerState` | `pensionAmount` | `Int` | `0` | Annual EconomyScaler-scaled pension (`40%..60%` of `calculateAnnualSalary` rolled at retirement). Paid by `FinanceEngine.applyPension` (`L1761`) & projected in `FinanceEngine.computeAnnualCashFlow` (`L2100`). |
| `CareerState` | `sideHustleDoneThisYear` | `Boolean` | `false` | Anti-farming lock (`executeSideHustle`); doubles burnout stress if `GRIND`; reset in `GameEngine.ageUp` (`L182`). |
| `CareerState` | `workEffortThisYear` | `WorkEffort?` | `null` | Records effort executed during last `workYear` (`COAST`/`NORMAL`/`GRIND`); reset in `GameEngine.ageUp` (`L183`). |
| `CareerState` | `plannedWorkEffort` | `WorkEffort` | `NORMAL` | Chosen effort for upcoming `workYear`; mirrored by `OfficeAction.WORK_HARDER`/`SLACK_OFF` and `ACCEPT_PIP`. |
| `CareerState` | `isDeployed` | `Boolean` | `false` | Military deployment active this year (`2x` pay, combat risk in `HealthEngine` & `MortalityEngine`). |
| `CareerState` | `pendingDeployment` | `Boolean` | `false` | Schedules next-year deployment (`DEPLOYMENT_CHANCE = 0.20f`) and surfaces UI alert. |
| `CareerState` | `careerTrack` | `CareerTrack` | `NONE` | Parallel pathway (`NONE`, `ENTERTAINMENT`, `PRO_SPORTS`, `MEDICAL`, `LEGAL`, `SOFTWARE`, `CORPORATE`). Started at age `>= 16`. |
| `CareerState` | `trackLevel` | `Int` | `0` | `0..3` within `careerTrack`; feeds `AchievementEngine`, `WeeklyChallengeEngine`, `LifeArchetypeEngine`, endorsements. |
| `CareerState` | `trackProgress` | `Int` | `0` | `0..99` progress toward `TRACK_LEVEL_THRESHOLD = 100` (+18 practice, +8 passive/yr, +20 on `CareerLicense` pass, +35 captaincy boost). |
| `CareerState` | `partTimeWorkedThisYear` | `Boolean` | `false` | Anti-farming 1 student part-time hire/yr (age `16+`); reset in `GameEngine.ageUp`. |
| `CareerState` | `activePartTimeJob` | `PartTimeJob?` | `null` | Active student role (`FAST_FOOD`, `BARISTA`, `RETAIL`, `BABYSITTING`, `TUTORING`, `FREELANCE_CODER`); residual paid & cleared in `finishStudentWorkYear`. |
| `CareerState` | `partTimeEarningsCollected` | `Int` | `0` | Tracks hire + residual cash this year (cleared in `finishStudentWorkYear`). |
| `CareerState` | `partTimeHoursWorked` | `Int` | `0` | `(energyCost * 0.5f).roundToInt().coerceIn(6, 24)`. |
| `CareerState` | `energyLevel` | `Int` | `100` | Student & side-hustle energy pool (`0..100`); recovers `+40/yr` or `+28` once/yr via `restToRecoverEnergy`. |
| `CareerState` | `energyRestedThisYear` | `Boolean` | `false` | Anti-farming guard on `restToRecoverEnergy`; reset in `GameEngine.ageUp`. |
| `CareerState` | `companyName` | `String?` | `null` | Employer display name (12 hardcoded names in `JobLadder.COMPANIES`, `{employer}` token in `FlavorInterpolator`). |
| `CareerState` | `performance` | `Float` | `50f` | `0f..100f` fine performance score synced with `Job.performanceScore`. |
| `CareerState` | `stress` | `Float` | `25f` | `0f..100f` workplace stress (`BURNOUT_STRESS_THRESHOLD = 80f`); also read/modified by `DoubleLifeEngine` and `HealthEngine`. |
| `CareerState` | `bossRelationship` | `Int` | `10` | `-100..100` standing with supervisor; synced cleanly on boss actions (`SCHMOOZE`, `KISS_UP`, `MENTOR_REQUEST`, `PITCH_PROJECT`, `WORK_HARDER`/`SLACK_OFF`). |
| `CareerState` | `colleagueRelationships` | `Map<String, Int>` | `emptyMap()` | Legacy 3-name coworker standings (`-100..100`) used by `NETWORK_COLLEAGUE`, `KISS_UP`, `ENGAGE_ROMANCE`, `DEFEND_CREDIT`, `buildPassedOverEvent`. |
| `CareerState` | `workplaceRoster` | `List<WorkplacePerson>` | `emptyList()` | 5 generated team members (`1` supervisor + `4` coworkers including `1` rival & `1` mentor). |
| `CareerState` | `officeWorkActionDoneThisYear` | `Boolean` | `false` | Limits `WORK_HARDER`/`SLACK_OFF` to 1/yr; reset in `workYear`. |
| `CareerState` | `kissUpDoneThisYear` | `Boolean` | `false` | Limits `KISS_UP` to 1/yr; reset in `workYear`. |
| `CareerState` | `askPromotionDoneThisYear` | `Boolean` | `false` | Shared yearly lock for `ASK_PROMOTION` & `REQUEST_RAISE`; reset in `workYear`. |
| `CareerState` | `networkColleagueDoneThisYear` | `Boolean` | `false` | Limits `NETWORK_COLLEAGUE` to 1/yr; reset in `workYear`. |
| `CareerState` | `athleticism` | `Int` | `25` | `0..100` physical talent boosted by gym (`+3/yr`), `FOOTBALL` club (`+2/yr`), `GYM_SESSION`/`SPORTS_DRILL`/`EXHIBITION_MATCH`, `HealthEngine`. |
| `CareerState` | `musicalTalent` | `Int` | `25` | `0..100` musical talent boosted by `MUSIC`/`DRAMA` club (`+2/yr`), `MUSIC_LESSON`/`STAGE_PRACTICE`/`STREET_BUSK`. |
| `CareerState` | `fame` | `Int` | `0` | `0..100` celebrity metric; passive decay `2 + idleYears` (max 8) after 2 idle yrs if `fame >= 20`; triggers paparazzi at `45`, social follower spikes at `40`, `LifeRibbon.FAME_ICON` at `60`. |
| `CareerState` | `endorsementActive` | `Boolean` | `false` | Active sponsorship on `PRO_SPORTS`/`ENTERTAINMENT` track (`trackLevel >= 1`, `fame >= 35`). |
| `CareerState` | `endorsementPayoutPerYear` | `Int` | `0` | EconomyScaler-scaled `(15_000 + fame*900 + trackLevel*12_000)` paid in `tickFameAndTalentYear` (grows monotonically via `maxOf`). |
| `CareerState` | `gymTrainedThisYear` | `Boolean` | `false` | Limits `GYM_SESSION`/`SPORTS_DRILL` to 1/yr. |
| `CareerState` | `musicTrainedThisYear` | `Boolean` | `false` | Limits `MUSIC_LESSON`/`STAGE_PRACTICE` to 1/yr. |
| `CareerState` | `talentGigDoneThisYear` | `Boolean` | `false` | Limits `STREET_BUSK`/`EXHIBITION_MATCH` to 1/yr. |
| `CareerState` | `fameIdleYears` | `Int` | `0` | Consecutive years without talent/track fame activity. |
| `CareerState` | `onPip` | `Boolean` | `false` | Performance Improvement Plan active; cleared next `workYear` if `newPerformance >= 65f || pipDeliverableCompletedThisYear`, else fires if `< 45f || effort == COAST`. |
| `CareerState` | `pipDeliverableCompletedThisYear` | `Boolean` | `false` | `workPipDeliverable` 1/yr flag; guarantees PIP survival (+14..19 perf, +12 stress, -4 happiness). |
| `CareerState` | `pipAppealedThisYear` | `Boolean` | `false` | `rebutPipWithHR` 1/yr flag; `0.15..0.75` odds to clear `onPip`. |
| `CareerState` | `acquiredLicenses` | `Set<CareerLicense>` | `emptySet()` | Earned premier licenses (`MEDICAL_BOARD`, `BAR_EXAM`, `ENGINEERING_CHARTER`, `FLIGHT_COMMERCIAL`, `EXECUTIVE_MBA`). |
| `CareerState` | `licenseExamAttemptedThisYear` | `Boolean` | `false` | Limits license exam sits to 1/yr; reset in `tickCareerTrackYear`. |

#### Supporting Sub-Models (`Career.kt`, `JobInterview.kt`, `SocialMedia.kt`, `Skill.kt`, `Education.kt`)
- **`Job` (`Career.kt:12–32`):** `id`, `title`, `minEducation` (`SchoolStage`), `baseSalary` (Kenya base before hire, country-scaled after hire), `level` (`1..5`), `performanceScore` (`0..100`), `minFollowers` (`0`), `skillBypass: SkillType?`, `minSkillLevel`, `isMilitary`, `requiresDrivingLicense`, `requiredLicense: CareerLicense?`, `requiredTrade: TradeCertificate?`.
- **`WorkplacePerson` (`Career.kt:139–151`):** `id`, `name`, `role`, `relationshipLevel` (`0..100`), `competence`, `strictness`, `isSupervisor`, `avatarConfig`, `interactedThisYear`, `isRival`, `isMentor`.
- **`JobInterviewSession` (`JobInterview.kt:34–48`):** Transient UI/Moment state (`jobId`, `jobTitle`, `companyName`, `countryCode`, `questions`, `currentQuestionIndex`, `accumulatedScore`, `previousFeedbackKey`, `isConcluded`, `isHired`, `finalFeedbackKey`).
- **`SocialMediaState` (`SocialMedia.kt:19–44`):** `hasAccount`, `followers`, `isVerified`, `monetizedThisYear`, `fameTier` (`UNKNOWN`, `LOCAL`, `REGIONAL`, `NATIONAL`, `GLOBAL`), `reputation`, `creatorBurnout`, `activeBrandDeal`, `brandDealDoneThisYear`, `collabDoneThisYear`, `detoxDoneThisYear`, `postDoneThisYear`, `dramaActive`, `scandalMessage`.
- **`SkillProgress` (`Skill.kt:20–23`):** `type: SkillType` (`GUITAR`, `COOKING`, `MARTIAL_ARTS`, `PROGRAMMING`, `WRITING`), `level` (`0..100`). Read for `Job.skillBypass` in `CareerEngine.isJobEligible` and `JobOpportunityCard`.
- **`EducationState` career fields (`Education.kt:355–480`):** `universityMajor`, `courseOfStudy`, `tradeCertificates: Set<TradeCertificate>`, `nightSchoolAttendedThisYear`, `schoolClub`, `clubRank`, `clubResumeClub`, `childhoodAptitude`, `aptitudeScore`, `internshipYearsCompleted`, `pendingCareerTrackOffer`.
- **Related Career Hubs (`Business.kt`, `Politics.kt`):**
  - `Business`: `id`, `name`, `industry: BusinessIndustry`, `valuation`, `revenue`, `employeeCount`, `lastYearProfit`, `stage: CompanyStage`, `annualBurn`, `equityShare`, `teamMorale`, `productQuality`, `actionDoneThisYear`, `familyEmployeeIds`, `founderName`, `founderGeneration`, `lineageHistory`.
  - `PoliticalState`: `currentOffice` (`MAYOR`/`GOVERNOR`/`PRESIDENT`), `approvalRating`, `campaignFunds`, `activeTaxPolicy` (`TAX_CUTS`/`WEALTH_TAX`), `yearsInOffice`, `campaignedThisYear`, `voterSupport`, `campaignActiveFor`, `campaignAgenda`, `termYearsLeft`, `termsServed`, `scandalHeat`, `politicalActionDoneThisYear`.

### 2.2 Persistence Locations (Room DB v34 + Portable JSON)

| Storage | Column / Field | Target Model | Notes |
|---|---|---|---|
| Room `character_save` (`CharacterEntity.kt:44`) | `careerJson TEXT NOT NULL DEFAULT '{}'` | `CareerState` | Serialized/deserialized via `SerializationUtils.safeDeserialize(..., default = CareerState())` in `CharacterSaveMapper.kt:72–77`. |
| Room `character_save` (`CharacterEntity.kt:51`) | `socialMediaJson TEXT NOT NULL DEFAULT '{}'` | `SocialMediaState` | Mapped at `CharacterSaveMapper.kt:126–131`. |
| Room `character_save` (`CharacterEntity.kt:52`) | `skillsJson TEXT NOT NULL DEFAULT '[]'` | `List<SkillProgress>` | Mapped at `CharacterSaveMapper.kt:132–137`. |
| Room `character_save` (`CharacterEntity.kt:53`) | `businessesJson TEXT NOT NULL DEFAULT '[]'` | `List<Business>` | Mapped at `CharacterSaveMapper.kt:138–143`. |
| Room `character_save` (`CharacterEntity.kt:54`) | `politicsJson TEXT NOT NULL DEFAULT '{}'` | `PoliticalState` | Mapped at `CharacterSaveMapper.kt:144–149`. |
| Room `character_save` (`CharacterEntity.kt:43`) | `educationJson TEXT NOT NULL DEFAULT '{}'` | `EducationState` | Holds `tradeCertificates`, `universityMajor`, `nightSchoolAttendedThisYear`. |
| Room `character_save_backup` & `.maisha` (`MaishaSaveCodec.kt:14–20`) | `payloadJson` / `character` (`formatVersion = 1`) | Full `Character` | Rolling slot backup + Cloud Save snapshots + SAF `.maisha` export/import. |
| Summary metadata (`CharacterSaveMapper.kt:357–359`) | `SlotSummary.jobTitle`, `SlotSummary.isRetired` | `CareerState.currentJob?.title ?: jobHistory.lastOrNull()` | Shown in `SlotPickerScreen`. |

---

## 3. Catalogs, Engines, Rules & Constants

### 3.1 `JobPool` (`app/src/main/java/com/maisha/game/data/JobPool.kt`)
- **Total Jobs:** **`130`** unique job templates = **`68` universal jobs** (`L52–128`) + **`62` country-flavor jobs** across all 15 supported countries (`KE`: 5, `NG`: 5, `ZA`: 4, `EG`: 4, `US`: 4, `CA`: 4, `GB`: 4, `FR`: 4, `DE`: 4, `IN`: 4, `JP`: 4, `PH`: 4, `ID`: 4, `BR`: 4, `MX`: 4).
- **Special Tiers within `universalJobs`:**
  - `3` Military roles (`military_private`, `military_sergeant`, `military_general`, `minEducation = NONE`, `isMilitary = true`).
  - `3` Creator/Audience roles (`brand_ambassador` 50k followers, `professional_streamer` 100k, `content_creator` 25k).
  - `5` Premier License roles (`chief_surgeon`, `senior_trial_partner`, `principal_chartered_engineer`, `airline_captain`, `managing_director`, `1,850,000..2,400,000` KE base).
  - `5` Vocational Trade roles (`master_diagnostic_tech`, `industrial_electrical_lead`, `executive_head_chef`, `cloud_systems_specialist`, `commercial_site_foreman`, `680,000..960,000` KE base).
- **Foreign Work Visa Listings:** `CareerEngine.getEligibleJobs` (`L257–282`) appends sponsored international jobs (`id@CC` for degree-tier jobs where `minEducation == GRADUATED || UNIVERSITY`). Hiring via `id@CC` calls `RelocationEngine.relocate(..., VisaType.WORK)`.
- **Side Hustles (`JobPool.sideHustleSpecs`, `L257–309`):** `8` types: `RIDE_SHARE` (age 18, vehicle, 8k–28k KE), `FREELANCE_CODING` (age 18, ICT/Smarts>=75, 15k–45k KE), `TUTORING` (age 18, Graduated, 6k–18k KE), `FOOD_DELIVERY` (age 16, 4k–14k KE), `RESELLING` (age 18, Smarts>=40, 3k–12k KE), `HANDMADE_CRAFTS` (age **14**, 2k–9k KE), `STREAMING` (age 16, Smarts>=35, 1.5k–18k KE), `SCRIPT_CODING` (age 16, Smarts>=60, 4k–22k KE).

### 3.2 `EconomyScaler` & `WorldSectorCatalog`
- **`EconomyScaler` (`data/EconomyScaler.kt`):** Converts KE baseline amounts across 15 countries (`KE=1.0`, `NG=0.95`, `ZA=0.18`, `EG=0.35`, `US=0.25`, `CA=0.28`, `GB=0.22`, `FR=0.21`, `DE=0.23`, `IN=0.55`, `JP=0.85`, `PH=0.45`, `ID=1.1`, `BR=0.28`, `MX=0.22`) with **`NEUTRAL_BASELINE_MULTIPLIER = 0.25`** (US-scale) for `"XX"` and unknown country codes.
- **`WorldSectorCatalog` (`domain/WorldEngine.kt:30–130`):** Maps job IDs to `WorldJobSector` (`TECH`, `HEALTHCARE`, `FINANCE`, `TRADES_TRANSIT`, `SERVICES_HOSPITALITY`, `PUBLIC_SERVICE`, `MEDIA_CREATOR`) for `WorldModifiers.sectorBias` hiring modifiers (`-0.25f..+0.30f`).

### 3.3 `CareerEngine` Constants & Core Rules (`domain/CareerEngine.kt`)

| Constant / Rule | Value | Scope & Behavior |
|---|---|---|
| `MIN_JOB_AGE` | `18` | Minimum age for full-time adult employment. |
| `MIN_MILITARY_AGE` | `18` | Military bypasses school requirement (`!expelled`) when `age >= 18`. |
| `MIN_LICENSE_AGE` | `21` | Minimum age to sit `CareerLicense` exams. |
| `MIN_PART_TIME_AGE` | `16` | Minimum age for student `PartTimeJob` (enrolled `SECONDARY`/`UNIVERSITY`). |
| `MIN_SIDE_HUSTLE_AGE` | `14` | Minimum age for side hustles (`HANDMADE_CRAFTS` at 14; 16/18 for others). |
| `MIN_TRACK_AGE` | `16` | Minimum age to join a `CareerTrack`. |
| `MIN_TALENT_TRAINING_AGE` | `12` | Minimum age for Talent & Fame Hub (`GYM_SESSION`, `MUSIC_LESSON`, gigs). |
| `MIN_RETIREMENT_AGE` | `60` | Minimum age for `canRetire` (also duplicated in `CareerScreen.kt:183`). |
| `TRADE_ACADEMY_MIN_AGE` | `18` | `EducationEngine`: minimum age for 5 `TradeCertificate`s (`+8%` pay raise on uncertified jobs). |
| `ADULT_NIGHT_SCHOOL_MIN_AGE` | `19` | `EducationEngine`: minimum age for Night School GED (`18,000` KE base). |
| `COAST_PAY_MULTIPLIER` / `GRIND_PAY_MULTIPLIER` | `0.72` / `1.38` | Annual salary multiplier in `workYear`. |
| `EffortResolver` (`workYear`) | COAST perf `-15..-5` happy `+1..+3`; NORMAL `-2..+5` happy `0..+1`; GRIND `+5..+15` happy `-5..-2` health `-3..-1` | Applied inside `workYear`; `HealthEngine.applyWorkEffortStress` additionally applies health/happiness drain on `NORMAL` (`1x`) & `GRIND` (`2x`, doubled again if `sideHustleDoneThisYear`). |
| `PUBLIC_TRANSIT_STRESS` | `4` | Happiness hit when `isHighTierJob` (`GRADUATED`/`UNIVERSITY`/level>=3) and no Car/Motorbike. |
| `BURNOUT_STRESS_THRESHOLD` | `80f` | Above 80 stress: `-8` happiness (`BURNOUT_HAPPINESS_HIT`), `-5` health (`BURNOUT_HEALTH_HIT`), `+5f` stress spiral. |
| `DEPLOYMENT_CHANCE` / `HAZARD_PAY_MULTIPLIER` | `0.20f` / `2` | Military deployment frequency and hazard pay multiplier; adds trauma & PTSD risk in `HealthEngine` + mortality bump in `MortalityEngine`. |
| `PROMOTION_OPPORTUNITY_PERFORMANCE` | `90f` | Threshold for fast-track promotion & `ASK_PROMOTION` (`bossRelationship > 0`, lowered by mentor `-10`, Traits, Heirlooms, FamilyPerks clamped `65f..95f`). |
| `PROMOTION_INTERVAL_YEARS` / `PROMOTION_THRESHOLD` | `3` / `65` | Automatic 3-year interval review promotion if performance `>= 65f`. |
| `FIRING_THRESHOLD` | `20` | Performance `< 20f` fires employee in `evaluateFiring`. |
| `DOWNSIZING_CHANCE` | `0.04f` | Scaled by `EconomicClimate`: `BOOM 0.4x`, `STEADY 1.0x`, `INFLATION_SURGE 1.5x`, `RECESSION 2.5x`. (`-15` happiness). |
| `OFFICE_POLITICS_CHANCE` | `0.18f` | Raised to `0.55f` PIP trigger when `perf < 45f && bossRelationship < 5`. |
| `PENSION_RATE_MIN..MAX` | `0.40..0.60` | Rolled on retirement (`0.50` midpoint preview). |
| `CULTURE_SHOCK_YEARS` / `HIRE_PENALTY` | `3` / `0.10f` | Expat penalty on hire odds while `yearsInCurrentCountry < 3`. |
| `CRIMINAL_RECORD_HIRE_PENALTY` | `0.15f` | Decays by clean years: `<5: 1.0x`, `5–9: 0.75x`, `10–14: 0.50x`, `15+: 0.25x`, expunged: `0`. |
| `LOOKS_HIRE_WEIGHT` / `HEALTH_HIRE_WEIGHT` | `0.08f` / `0.07f` | Weighted alongside `base=0.35`, `smarts*0.35`, `gpa/4*0.25`, `CommunityStanding` (`-0.15..+0.12`), Traits, Heirlooms, Perks, Passion, `WorldSector` bias (`0.1f..0.95f`). |
| `JobInterviewSession` pass score | `>= 35` | 2 questions (`+25/+10/-15..-25` each) + `smarts/4` + `happy>=60: +10` − `hasRecord: 15`. Can launch `ActiveMoment.JobInterview`. |
| `LicenseExam` fees (KE base) | `18k–25k` | Pass odds `0.35..0.94` from `0.40 + smarts*0.45 + perf*0.10`. Grants `+10%` raise if uncertified job. |
| `SocialMediaEngine` (`MIN_ACCOUNT_AGE = 13`) | `13` | `VIRAL_CHANCE = 0.03f`, Verified `50k`, Sponsorship `5k`, Monetization `100k`, Fame Tiers `1k/10k/100k/1M`, Burnout hit `>= 80` (`-5%` followers, `-8` happiness). |
| `GameEngine.ageUp` Order (`L181–224`, `L2147–2199`) | — | Resets yearly flags -> (unless incarcerated) `finishStudentWorkYear` -> `processCareerProgression` (`workYear` -> `tickCareerTrackYear`) -> `tickFameAndTalentYear` -> `processFinanceProgression` (pension) -> `Business` -> `Politics` -> Career events priority: Downsizing -> Firing -> Promotion -> JobFlavor -> OfficePolitics -> News. |

---

## 4. Complete Caller / Reader / Writer Matrix

- **Domain Writers (mutate `Character.career`):** `CareerEngine` (`workYear`, `applyForJob`, `hireFromInterview`, `performOfficeAction`, `handleWorkplaceAction`, `workPipDeliverable`, `rebutPipWithHR`, `evaluatePromotion`, `evaluateFiring`, `quitJob`, `retire`, `applyDownsizing`, `executeSideHustle`, `workPartTime`, `quitPartTimeJob`, `restToRecoverEnergy`, `finishStudentWorkYear`, `startCareerTrack`, `practiceCareerTrack`, `tickCareerTrackYear`, `takeLicenseExam`, `trainTalent`, `signEndorsementDeal`, `dropEndorsementDeal`, `applyOfficePoliticsAction`, `applyFameEventAction`, `tickFameAndTalentYear`), `GameEngine` (age-up resets & delegation), `EducationEngine` (`earnTradeCertificate`, graduation track offer, club synergy), `CrimeEngine` (clears `currentJob` on incarceration), `RelocationEngine` (clears `currentJob` on relocation), `SocialEcosystemEngine` (favor performance boost), `DoubleLifeEngine` (secret stress penalties/relief), `HealthEngine` (gym athleticism bump & stress).
- **Domain Readers:** `FinanceEngine` (salary, tax, `applyPension`, `computeAnnualCashFlow`), `MortalityEngine` & `HealthEngine` (`isDeployed`), `AchievementEngine` & `AchievementCatalog` (`27`+ career/track/license achievements), `LifeArchetypeEngine` (`29` archetype/chapter/highlight checks), `WeeklyChallengeEngine`, `YearQuestEngine`, `CollectionsCatalog` (`CAREERS` collection), `DailyLifeEngine` (promotions score), `MilestoneEngine` (first job), `LegacyEngine` (epitaph/ancestor occupation), `FlavorInterpolator` (`{employer}`), `TargetRoleResolver` (`boss` target resolution), `EventRepository` (`requires_job`, `requires_military`, `requires_work_effort`, `office_politics`).
- **UI & ViewModel Readers:** `LifeViewModel` (68 call sites across interviews, Moments, negotiations, office/workplace/PIP actions, licenses, trades, social media, tracks, part-time, hiring), `CareerScreen.kt` (181 hits), `CareerHeroCard.kt`, `CareerProgressVisuals.kt`, `CareerStagePanels.kt`, `CareerFormatter.kt`, `JobOpportunityCard.kt`, `JobInterviewDialog.kt`, `WorkplaceRosterSheet.kt`, `FameSocialMediaBoard.kt`, `PartTimeMarketplace.kt`, `SkillsAndHustlesBoards.kt`, `SimuSheet.kt`, `LifeScreen.kt`, `LifeChromeAndFeed.kt`, `ActionsScreen.kt`, `CharacterStatsScreen.kt`, `LifeSummaryScreen.kt`, `SlotPickerScreen.kt`, `BottomNav.kt` (Year Ring uses workplace actions), `CharacterDossierSheet.kt`, `EventNpcResolver.kt`, `StorySceneComposer.kt`, `StageBackdropCanvas.kt`.

---

## 5. Career Narrative Event Packs Baseline

All event packs reside in `app/src/main/assets/data/events/`:
- `career_events.json`: **48** events (`18–70`, `career`, `requires_job`, `work_effort`).
- `wave4_workplace_events.json`: **11** events (`18–65`, `requires_job`, `target: "boss"`, Schema 2.0 `schedules` & `requires`).
- `wave4_side_hustle_events.json`: **7** events (`14–60`, side hustles).
- Additional career/job-tagged entries exist inside `general_events.json`, `midlife_events.json`, `narrative_arcs_events.json`, `universal_wave5_events.json`, and `wave5_*_events.json` (`1,432` total events across `37` JSON packs).
-Schema conventions & linting live in `docs/EVENTS_SYSTEM.md`, `EventContentLintTest` (`lintEvents`), and `GlobalContentCoverageTest` (`EventRepository.ALL_EVENT_ASSET_PATHS`).

---

## 6. Hard Invariants That Must NEVER Break ("What Must Not Change")

Any Career 2.0 work (`Prompts 45–61`) **must preserve**:
1. **Stage & Age Gating:**
   - Infant (`3–5`): "Early Childhood", hides Work / Job Listings / Night School.
   - Primary & Secondary Students (`6–18`): Shows School / Classmates / Clubs; hides University & Night School; full-time Job Listings locked `< 18` with `R.string.full_time_locked_age`.
   - **Military Age:** `MIN_MILITARY_AGE = 18` (bypasses school gate unless expelled).
   - **Part-Time Jobs:** `MIN_PART_TIME_AGE = 16` (`canWorkPartTime`: `SECONDARY`/`UNIVERSITY`, `!isRetired`, `currentJob == null`).
   - **Side Hustles:** `MIN_SIDE_HUSTLE_AGE = 14` (`HANDMADE_CRAFTS` 14+, others 16+ or 18+).
   - **Adult Trade Academy:** `TRADE_ACADEMY_MIN_AGE = 18`.
   - **Adult Night School GED:** `ADULT_NIGHT_SCHOOL_MIN_AGE = 19`.
   - **Professional Licenses:** `MIN_LICENSE_AGE = 21` (hides license row `< 21` in UI & blocks exam sit `< 21`).
   - **Social Media / Talent:** Account age `>= 13`, Talent training `>= 12`, CareerTrack `>= 16`.
   - **Retirement:** Age `>= 60` standard retirement floor (unless optional phased retirement adds opt-in hooks strictly honoring Pension rules; standard job listings remain hidden when `isRetired` unless unretired via `Prompt 58`).
   - **Incarceration & Awaiting Trial Lock:** Displays `"Career & School Suspended"` on `CareerScreen`; suspends school/work ticks in `GameEngine.ageUp` and blocks job applications, licenses, part-time, side hustles, and social media.
2. **Anti-Farming Rules:**
   - `WorkplacePerson.interactedThisYear` (1 action per coworker per year).
   - Yearly 1-use locks on `officeWorkActionDoneThisYear`, `kissUpDoneThisYear`, `askPromotionDoneThisYear`, `networkColleagueDoneThisYear`, `pipDeliverableCompletedThisYear`, `pipAppealedThisYear`, `partTimeWorkedThisYear`, `energyRestedThisYear`, `sideHustleDoneThisYear`, `licenseExamAttemptedThisYear`, `gymTrainedThisYear`, `musicTrainedThisYear`, `talentGigDoneThisYear`, and SocialMedia per-action flags.
3. **Regression Suite (`StageGatingUiTest.kt`):** All existing visibility assertions (`Early Childhood`, `School`, `Night School & Trade Academy`, `GED Open`, `Career & School Suspended`, retired hiding `Job Listings` & `Night School & Trade Academy`) must continue passing without weakened assertions.
4. **Old Save Compatibility:** Every existing `CareerState`, `Job`, `JobLadder` level, `CareerTrack` level, `acquiredLicenses`, `tradeCertificates`, `workplaceRoster`, and `.maisha` export loads losslessly without crashes or erased pay/titles.
