# Maisha / Life-simulator — AI Continuity Prompt

> **Purpose:** Read this document at the start of any new session so the assistant or developer understands **what Maisha is**, **what has already been built**, **what just shipped**, **what is still missing**, and **how to work in this repo without undoing progress**.
>
> **Last updated:** 2026-12-08 (Synced through `eca506c`: Light Theme Redesign, Stage Gating, Deep Gameplay Expansion, Swahili `values-sw` Localization, Play Billing `8.0.0`, `targetSdk 36`, Unity Ads `4.21.0`; see root [`CLAUDE.md`](../CLAUDE.md) for the exhaustive AI reference)  
> **Repository:** `https://github.com/Dr-Rank1/Life-simulator` (`origin/main`)  
> **Package:** `com.maisha.game`

---

## 1. One-Paragraph Product Summary

**Maisha** (Swahili for *life*) is a single-player Android **life simulation** game in the BitLife / Age Sim genre. The player creates a character, ages **one year at a time**, and makes active choices across education, career, relationships, finances, crime, health, politics, leisure, and legacy. The game is **offline-first**: narrative content lives in 19 JSON packs (613 events) under `app/src/main/assets/data/events/`, and game rules live in pure Kotlin **domain engines**. It targets mid-range phones (**~360dp width**, **minSdk 26**, **targetSdk 36**) while supporting adaptive layouts (`LeftNavRail` for `>= 600dp` vs `ActionDockWithCenterAge` + Haze `DockedStatStrip` for `< 600dp`). The UI is localized into **6 languages** (`en`, `sw`, `fr`, `pt`, `es`, `hi`), and gameplay is natively localized for **15 countries** (Kenya, Nigeria, South Africa, Egypt, USA, Canada, UK, France, Germany, India, Japan, Philippines, Indonesia, Brazil, Mexico) with real currencies, names, exam systems, transport modes, localized financial instruments, and money apps.

**Design north star:** Every year should feel like there is something meaningful to *do* (interactive systems, NPC actions, career agency, asset management), not only a passive random event card.

---

## 2. Rules of Engagement for AI Assistants

1. **Read code before rewriting:** Prefer extending existing engines, viewmodels, and screens over inventing parallel systems.
2. **Domain engines stay pure:** No `Context`, `Bitmap`, `View`, `Room`, `Compose`, or Android framework classes inside `app/src/main/java/com/maisha/game/domain/`. Engines take immutable models and return updated copies.
3. **UI reads StateFlow only:** ViewModels (`@HiltViewModel`) own orchestration; Compose screens observe `StateFlow` and send user intents to ViewModel methods.
4. **Small, focused diffs:** Match existing Compose patterns, `Color.kt` light-theme tokens (`ObsidianBg = #F6F8FB`, `SlateNavyCard = #FFFFFF`, `RoyalIndigo = #2563EB`, `EmeraldCash = #059669`, `OffWhitePrimary = #0F172A`), and `strings.xml` for user-facing copy (note legacy dark-mode variable names now resolve to the daylight palette).
5. **Events are content + gates:** New JSON events must be wired in `EventRepository.loadAllFromAssets` and registered in `GlobalContentCoverageTest`.
6. **School NPCs are not family:** Classmates/teachers live on `education.schoolPeople` (`SchoolPerson`), not `Character.family`.
7. **Git:** Commit and push **only when asked**. Do not force-push, amend commits, or change git config without instructions.
8. **Documentation Location:** Master AI guidance lives in [`CLAUDE.md`](../CLAUDE.md); detailed docs live in `docs/` (`README.md`, `GAME_OVERVIEW.md`, `GEMINI.md`, `AI_CONTINUITY_PROMPT.md`, `EVENTS_SYSTEM.md`, `PRIVACY_POLICY.md`). Keep them synchronized.
9. **Country neutrality:** Prefer country catalogs + `{placeholders}` over hardcoding Kenya or any specific country as the default experience.
10. **Prefer player agency:** When asked for "more things to do," prefer interactive actions, bottom sheets, NPC mechanics, and UI surfaces over dumping static event text.

---

## 3. Tech Stack & Useful Commands

| Technology | Role |
|---|---|
| **Kotlin 2.0+** | App programming language (Java 17 bytecode) |
| **Jetpack Compose + Material 3** | Modern declarative UI, spring animations, Haze glassmorphism, MaterialKolor dynamic daylight scheme, Fredoka typography |
| **MVVM + Dagger Hilt** | Dependency injection & ViewModel lifecycle management |
| **Room Database** | Multi-slot character saves (v29, `Migration(28, 29)`, `exportSchema = true`, 3 slots + rolling `character_save_backup`, debounced/`onStop` transactional autosave via `SlotAutosaveCoordinator`, full `Character` field round-trip incl. `economicState`, `doubleLife`, `socialEcosystem`, `finance`, SAF `.maisha` export/import; see [`PERSISTENCE_AUDIT.md`](PERSISTENCE_AUDIT.md)) |
| **DataStore Preferences** | App settings (sound, haptics, language, onboarding, tips, weekly challenge claims, ad-free & creator pass) |
| **Kotlinx Serialization** | Event JSON parsing & deep state serialization (`1.7.3`) |
| **AndroidX WorkManager** | Contextual daily retention reminders & background flavor cache sync |
| **Unity Ads SDK 4.21.0** | Interstitial every 5 age-ups, banner on life summary, rewarded Second Wind (`USE_TEST_ADS` in debug) |
| **Google Play Billing 8.0.0** | In-app store (`billing-ktx`), country-scaled cash vouchers, permanent `unlock_ad_free` & `unlock_creator_pass` |
| **Google Play Games Services v2** | Cloud save snapshots (`SnapshotsClient`) & global leaderboards |
| **JUnit 4, Robolectric & Compose Test** | 82 domain, content-coverage, and UI stage-gating test files under `app/src/test/` |

**Useful Gradle Commands:**

```bash
# Build debug APK
./gradlew assembleDebug

# Install debug on connected device/emulator
./gradlew :app:installDebug

# Run all domain and content unit tests
./gradlew testDebugUnitTest

# Run specific engine test
./gradlew :app:testDebugUnitTest --tests "com.maisha.game.domain.EducationEngineTest"
```

---

## 4. Architecture & Data Flow

```
Compose Screens / Tabs
        ↓
  ViewModels (StateFlow)   e.g. LifeViewModel, CharacterCreationViewModel
        ↓
  GameEngine (central yearly tick coordinator + facades)
        ↓
  Feature Engines (Education, Career, Relationship, Finance, Health, Crime, ...)
        ↓
  Repositories (Room / DataStore / EventRepository + JSON assets)
```

### The Yearly Age-Up Loop
1. Player taps the tactile **3D AgeUpButton** on the Life tab.
2. `GameEngine.advanceYear` increments age and ticks sub-engines in sequence:
   - `EducationEngine.tickSchoolYear`: School stage, grades, classmate/teacher bond decay, club ranks.
   - `CareerEngine.tick`: Job performance, promotion/raise evaluations, PIPs, part-time pay, side hustle yields, fame decay.
   - `FinanceEngine.tick`: Tax liabilities, living expenses, mortgage amortization, vehicle upkeep, student loan interest, crypto yields.
   - `RelationshipEngine.tick`: Annual bond decay, family aging, partner status, pet health and mortality.
   - `HealthEngine.tick`: Age-based physical deterioration, chronic condition progress, sickness rolls.
   - `CrimeEngine.tick`: Parole board reviews, gang standing, sentence counters.
   - `MortalityEngine.checkMortality`: Age and health-based natural and accidental mortality odds.
3. `EventRepository.getEligibleEvents` filters JSON narrative events by age, career status, education gates, and country.
4. If an event fires, the player sees an `EventDialogStyled` modal with meaningful choices.
5. Choice outcomes apply immediate deltas (`statEffects`, GPA, relationships, money, crime flags, relocation).
6. The event log in `LifeScreen` updates with connected vertical milestone tracks and auto-scrolls to the top.

---

## 5. Project Layout Map

```
app/src/main/java/com/maisha/game/
  domain/                  # Pure game engines (18 engines, pure Kotlin)
  data/                    # Catalogs (Country, Job, Name), EventRepository
  data/model/              # Character, Person, EducationState, Career, Finance, Asset, Crime...
  data/events/             # EventRepository implementation
  data/local/              # Room database, DAOs, TypeConverters
  ui/main/                 # LifeScreen, ActionsScreen, FamilyScreen, CareerScreen, AssetsScreen, LifeViewModel
  ui/charactercreation/     # BitLife-style single-screen New Life creation flow
  ui/avatar/               # ProceduralAvatarPortrait (Canvas engine), ExpressionResolver
  ui/components/           # 3D AgeUpButton, DrillDownRow, InsetCardContainer, LeftNavRail, sheets
  ui/theme/                # Colors (CanvasBg, LifeGreen, StatTokens), Type, Shape
  ui/navigation/           # MaishaNavHost
  di/                      # Hilt modules (AppModule, DatabaseModule)
  notifications/          # WorkManager daily retention reminders
  feedback/                # FeedbackManager (44.1kHz audio synthesis + multi-waveform haptics)
  ads/                     # Unity Ads wrappers (AdManager, AdUnitConfig, AdFrequencyController)
  util/                    # Extensions, formatMoney, clampStat

app/src/main/assets/data/events/  # 19 JSON narrative event packs (613 total events, multi-year story arcs, country flavor)
app/src/test/java/com/maisha/game/ # Domain unit tests & content coverage tests
docs/                              # Centralized project documentation
```

---

## 6. Core UI & Navigation System

### Main Navigation (`MainTab`)
The game layout adapts dynamically at `600.dp` width: compact phones use `CompactTopHud` + `ActionDockWithCenterAge` (4 flanking tabs: Career, Assets, People, Actions with a center emerald `+ Age` button; re-tapping active tab returns to `LIFE`) stacked below `DockedStatStrip` inside a Haze glass bottom bar; tablets, foldables, and landscape mode switch to `LeftNavRail` (all 5 tabs + docked Age button).

| Tab | Key Surfaces & Responsibilities |
|---|---|
| **LIFE** | `CompactTopHud`, `AgeUpHudPillsRow` (action pips, net cash-flow forecast, economic climate), `YearRecapInlineBanner`, `UnifiedYearAgendaStrip` (Weekly Challenge, Year Quests, Bucket Goal), categorized journal timeline |
| **ACTIONS** | Filterable `ActivityGridCard` grid & bottom sheets: Childhood play (0–15), Leisure & Wellness, Health & Doctors, Crime & Underworld (`CrimeHeistBoard` / `PrisonYardBoard`), `DoubleLifeSheet`, Skills, Side Hustles, Relocation |
| **FAMILY** | Family list, `PersonCard` quick actions, `PersonDetailSheet`, dynamic dating candidate sheets (`DatingMatchSheet`), weddings & prenups, pet care (`PetDetailSheet`), Social Ecosystem feuds & alliances |
| **CAREER** | Stage-gated School (`AcademicDossierCard`, exams, roster, clubs, cliques), 7 University majors (loans, work-study, honors), Night School GED & 5 `TradeCertificate`s, Jobs & 2-question interviews, 5 `CareerLicense` exams, Corporate Ladders, `WorkplaceRosterSheet`, Fame/Talent Hub, Businesses & family hiring, Politics |
| **ASSETS** | `FinanceSummaryCard`, Real estate (cash or 30-year amortized mortgage), Revolving Credit Line & Bankruptcy (`DebtLiabilitiesSheet`), Multi-Asset `PortfolioAllocation`, 15 Country Finance Instruments, Remittances, Dynasty Vault Store, Luxury vehicles, Living tiers, Wills |

### Procedural 2D Avatar Portrait Engine (`ProceduralAvatarPortrait.kt`)
Completely offline Canvas drawing engine (1,180+ lines):
- Renders face shapes, dynamic skin tones, layered hairstyles & colors, eyes, expressive eyebrows, noses, dynamic mouths, facial hair (beards, goatees, mustaches), and accessories (glasses, hats, earrings, necklaces, collars).
- Life stage progression from chubby-cheeked infants to wrinkled elders with graying hair.
- Live expressions reflecting character mental/physical state: Happy, Neutral, Sad/Depressed, Sick/Injured, Stressed/Burned out.
- Under-14 minors are strictly protected from adult facial hair or eyeglasses.

---

## 7. Deep Systems Inventory

### Education & School Life
- Primary (6–12) and Secondary (13–17) with country exam names (KCSE, WAEC, SAT, GCSE, Abitur, etc.).
- Slacker / Normal / Grind study effort modes.
- Dynamic school roster: Classmates, Best Classmate, Bully, Teachers, School Crush.
- Yearly activities limit: 1 academic + 1 social action per year.
- School clubs: Debate, Football/Soccer, Drama, Coding, Music with ranks (*Member* &rarr; *Officer* &rarr; *Captain*), practice intensity, letter jackets, and rivalry matches.
- Club leadership agency: Strategy sessions (`leadClubStrategy`) trading stress for prestige/skills, and junior mentorship (`mentorClubJunior`) building reputation and classmate bonds.
- Misbehavior, detention, rebel achievements, principal appeals, expulsion hearings.

### University & Higher Education
- 7 Majors: CS, Law, Medicine, Business, Communications, Engineering, Nursing.
- Funding: Cash, Student Loans (with real interest and amortization), or Merit Scholarships.
- Campus life: Mixers, professor office hours, all-nighter crams, campus rivalry pranks, work-study jobs, corporate internships.
- Honors (*Cum Laude*, *Magna Cum Laude*, *Summa Cum Laude*) unlocking corporate fast-track offers.

### Workplace Agency & Corporate Ladders
- Corporate ranks: Entry &rarr; Mid &rarr; Senior &rarr; Lead &rarr; Director &rarr; Executive.
- `WorkplaceRosterSheet`: Supervisor (Strictness & Competence) and diverse Coworkers.
- Player actions: Schmooze boss, ask for raise/promotion, collaborate, prank (35% backfire risk), report to HR, request mentorship (`MENTOR_REQUEST`), and pitch innovative projects (`PITCH_PROJECT`).
- Workplace anti-farming: Coworkers track `interactedThisYear` with badge indicators to prevent repeated exploitation.
- Workplace hazards & PIP counter-moves: Performance Improvement Plans (PIPs), credit stealing, burnout, and layoffs. `PipAlertCard` provides interactive recovery via `workPipDeliverable` (+20% performance, guaranteed clearance) and `rebutPipWithHR` (HR appeal).

### Romance, Matchmaking & Weddings
- `DatingMatchSheet`: Browse dating app candidates with occupation, age, Looks bar, Smarts bar, and Crazy/Drama % rating.
- Progression: Casual Dating &rarr; Exclusive &rarr; Engaged &rarr; Married.
- Venues: Courthouse, Local Venue, Luxury Destination.
- Prenup agreements: Partner reaction driven by Crazy and Karma attributes.
- Anti-farming: `interactedTypesThisYear` prevents spamming interactions on the same NPC in a single turn across infants, toddlers, young children, adult children, and spouses.

### Underworld Crime, Courtroom Trials & Prison Life
- **Crime Heist Board (`CrimeHeistBoard.kt`):**
  - Police heat meter with 5 alertness states (*Cold*, *Monitored*, *Hot*, *Critical*, *Most Wanted*) and safehouse lay low & bribe informant countermeasures.
  - 3 crime escalation paths: Street Crimes (Pickpocketing, Shoplifting, Fraud), Property & GTA (Burglary, Sedan/SUV/Supercar theft), and Major Armed Heists (Bank Vault, Jewelry, Convenience store).
  - Target casing mechanics (`caseTarget`) granting +20% plan execution bonus (+5 Heat).
- **High-Stakes Courtroom Verdicts (`ArrestTrialDialog.kt`):**
  - "The State v. [Defendant]" caption, charged offense dossier, maximum sentence exposure warning, and prosecution evidence strength meter.
  - 3 Defense Strategies: Public Defender, Retained Private Attorney, Elite Defense Firm comparing retainer fees, acquittal probabilities, and sentence mitigation profiles.
  - Immediate verdict reveal with sound and haptic cues.
- **Penitentiary Incarceration & Prison Yard (`PrisonYardBoard.kt`):**
  - Security tier classifications (*County Detention*, *Medium Security*, *Maximum Security*) and sentence tracker (years served vs remaining).
  - Cellblock Respect (0-100), Inmate Rivalry Heat (0-100), and Yard Crew alliances (`Yard Syndicate`, `Lifer Crew`, `Block Brotherhood`).
  - Daily routine: Prison detail labor (commissary cash), law library research (+Smarts, +Parole prep), yard workout (+Health, +Respect), quiet good behavior (+2 Parole credit).
  - Early parole petitions with transparent criteria (>=33% served, zero infractions) and board approval odds.
  - Perimeter wire escape attempts with calculated breakout chances and +4-year capture penalty.

### Assets, Mortgages & Personal Finance Ecosystem
- **Credit Score (300-850):** Dynamic scoring tracking on-time debt payment streaks, default drops (-35), DTI ratio drag, and criminal record penalties. Gates mortgage down-payment tiers (10% to 40%), APR interest rates (5.5% to 12.0%), and approvals (minimum 500 score required).
- **Annual Cash-Flow Breakdown (`computeAnnualCashFlow`):** Itemized ledger computing Gross Income (salary, gigs, rentals, dividends, pension, business, content) minus Deductions (progressive income tax, living costs, mortgage payments, student loans, upkeep, child support, pets) yielding Net Cash Flow.
- **4-State Macroeconomic Cycle:** Simulates `BOOM`, `STEADY`, `INFLATION_SURGE`, and `RECESSION` cycles, impacting property valuations, living costs, investment returns, and corporate layoff frequency. Fully backwards-compatible with legacy saves via `EconomicClimateSerializer`.
- **Junior Trust Piggy Bank:** Safely stashes childhood gift money for minors (0-17), maturing into liquid wallet cash at age 18. Infancy zero-stress protection is strictly preserved.
- **Mortgage Engine & Prepayments:** 30-year fixed amortization with credit-based APR. `prepayMortgagePrincipal` reduces principal balance, lowers future annual installments, and boosts credit score (+15 for prepayment, +25 for full payoff).
- **15 Country-Authentic Financial Instruments:** Tailored financial instruments across all 15 countries with authentic localized naming, risk profiles, and yield rates (Kenya SACCO + Fuliza mobile overdraft living cost buffer, Nigeria FGN T-Bills, South Africa Stokvel, USA 401(k), UK ISA, India PPF, Japan NISA, Philippines Pag-IBIG MP2, Brazil Tesouro Direto, etc.) manageable via `CountryFinanceSheet`.
- **Relocation FX & International Remittances:** Cross-border relocation through `RelocationEngine` converts wealth via `EconomyScaler.convertCurrency` PPP ratios and resets credit baseline to 600. Expatriates can remit cash back home via `RemittanceSheet` to boost family relationships, Happiness, and Karma.
- **Google Play Billing Store (`DynastyVaultStoreSheet`):** Injected `@Singleton BillingManager` with `billing-ktx` 8.0.0, automatic reconnects, and `onResume` pending-purchase recovery. Consumable Dynasty Cash Vouchers scaled dynamically by country economy multipliers, plus permanent unlocks (`unlock_ad_free` disabling Unity Ads banners & interstitials, `unlock_creator_pass` granting custom starting stats and perks).
- **Preventative Asset Servicing:** `serviceAsset` restores condition, marks `servicedThisYear`, and shields vehicles/properties from annual wear and critical breakdown failure events.
- **Luxury vehicles:** Cars, speedboats, yachts, private jets with realistic depreciation and upkeep. Dedicated leisure activities (`YACHT_DAY`, `PRIVATE_JET_TRIP`).
- **Tactile UI Dashboard (`AssetsScreen`):** Prominent `FinanceSummaryCard` at the top of the tab with Net Worth, Liquid Cash, Net Cash Flow (+/-), Credit Rating meter, and Economic Climate chip, backed by `CashFlowLedgerSheet`, `DebtLiabilitiesSheet`, `CountryFinanceSheet`, `RemittanceSheet`, and `DynastyVaultStoreSheet`.

### Mortality & Dynasty Legacy
- Natural and accidental mortality checks.
- BitLife-style silk-sash tombstone ribbons (*Loaded*, *Academic*, *Saint*, *Scandalous*, *Fame Icon*, *Cunning*, *Family Anchor*, *Workaholic*, *Mediocre*).
- **Commemorative Monument Dossier (`MemorialHeader` & `LifeSummaryScreen`):** Arched gravestone slab with stone bevel styling, top Silk Sash Life Ribbon Banner with custom vector crest (`AppIcons.Tombstone`), gilded medallion holding `ProceduralAvatarPortrait` with peaceful expression, carved monument metrics strip (Lifetime Net Worth, Pinnacle Career, Family Lineage), cause-of-death plaque, and a prominent hero-grade "Continue as Heir" CTA button.
- **Rich Heir Succession (`HeirSelectionDialog`):** `previewHeirCandidates` in `LegacyEngine` calculates exact inheritance cash and percentage estate share based on will or equal division. Presents surviving children as selectable heir dossier cards showing 56dp `ProceduralAvatarPortrait`, relationship bond %, stats preview, and gold inheritance share pill.

### Entrepreneurship, Politics & Creator Economy Boards
- **Business & Startups (`BusinessProgressionCard.kt`, `BusinessEngine.kt`):**
  - 5-Tier Company Lifecycle: `BOOTSTRAP` -> `SEED` -> `GROWTH` -> `EXPANSION` -> `ENTERPRISE` with connected 5-node milestone stepper.
  - Startup progression board displaying Revenue vs. Burn Rate comparative visual meter, Net Cashflow status pills (*Cashflow Positive* vs *Burning Cash*), Equity Ownership %, Enterprise Valuation & liquid Founder Stake breakdown (`formatMoney(valuation * equityShare / 100)`), Team Morale, and Product Quality gauges.
  - Interactive founder agency with clear risk-reward feedback: Launch product/service, scale headcount (with real-time cost preview), pivot industry, raise venture capital (equity dilution), sell full founder stake, or orderly asset liquidation.
- **Politics & Public Office (`PoliticalCampaignBoard.kt`, `PoliticsEngine.kt`):**
  - Universal 5-step trajectory flow banner: `1. Candidacy` -> `2. Campaign` -> `3. Election Day` -> `4. In Office` -> `5. Term Legacy`.
  - Active Campaign Loop: Polling support meter with **50% Victory Line** marker, calculated **Win Probability Odds** (`format_win_probability`), war chest tracking, grassroots campaign rallies, donor fundraising banquets, and Election Day polling showdown.
  - Officeholder Governance Dashboard: 4-year term countdown stepper (`Yr 1`, `Yr 2`, `Yr 3`, `Yr 4`), 4-zone public approval rating gauge (*High Standing*, *Majority Support*, *Minority Opposition*, *Impeachment Hazard*), political controversy heat alert with Public Inquiry vs Cover-Up choices, state addresses, signature reforms, and tax relief policies.
- **Fame & Creator Economy (`FameSocialMediaBoard.kt`, `SocialMediaEngine.kt`):**
  - 5-Tier Fame Milestone Stepper: `UNKNOWN` (0) -> `LOCAL STAR` (1k) -> `REGIONAL INFLUENCER` (10k) -> `NATIONAL CELEBRITY` (100k) -> `GLOBAL ICON` (1M) with verified creator badge and real-time next-tier follower progress bar.
  - Audience trust gauge with **Organic Momentum Active** bonus (+5% annual word-of-mouth follower boost when reputation >= 85% and followers >= 1,000).
  - 3-tier Burnout Hazard Meter (*Calm and Creative* <50%, *Elevated Stress* 50-79%, *Critical Burnout Penalty* >=80% with follower loss and happiness drop).
  - Commercial decisions: Post viral update, tier-partnered brand deals with estimated payout previews, creator collaborations, digital detox burnout resets (-40%), platform ad monetization, and humble apology vs double down drama PR management.

---

## 8. Commit Timeline (Recent Highlights)

| Commit | Summary |
|---|---|
| `0d4d2f0` | Overhaul avatar vector compositor into procedural illustrated 2D portrait engine (`ProceduralAvatarPortrait.kt`) |
| `cb19c03` | Overhaul visual HUD: LeftNavRail, InsetCardContainer, connected Year Timeline, and 3D AgeUpButton |
| `f16e794` | Redesign Character Creation to BitLife-style single-screen New Life flow |
| `c4596bf` | Fix early game bugs: age-gates, character creation polish, infant balance, relationship anti-farming |
| `b75fa73` | BitLife overhaul: DrillDownRow sheets, matchmaking, workplace roster, crime specializations, tombstone ribbons, 44.1kHz audio & haptics |
| `06a54e4` | Overhaul UI design system: Material 3 polish, refined cards, modern hero header, sleek components |
| `e133e66` | Add Play Games Services, localization tooling, snapshot UI updates, mortgages & luxury vehicles |
| `c316e89` | Prefetch public flavor APIs into Room so gameplay can use real streets, art, quotes, and news offline |
| `8aeb4d0` | Expand country job and name catalogs and fetch optional random names from Random User |
| `56091a4` | School life rewrite: classmates, activities, events, Career UI |
| `feature` | Weekly Challenges overhaul: multi-step objective checklist, countdown timer, country-scaled rewards, `WeeklyChallengeCard`, `WeeklyChallengeSheet`, DataStore claim persistence |
| `feature` | Player Agency Expansion: Workplace anti-farming/mentorship/pitches, PIP recovery & HR rebuttals, Club strategy/mentoring, Crime heat/casing & age gates, Mortgage prepayment & preventative servicing |
| `feature` | Multi-Year Narrative Story Arcs & 15-Country Events: `narrative_arcs_events.json`, `requires_event_<id>` / `conflicts_with_event_<id>` gating, 6 multi-step arcs, and authentic universal life stage events |
| `feature` | Compose UI/UX Ergonomics & Adaptive Navigation Pass: Adaptive `BoxWithConstraints` (bottom bar for <600dp compact phones vs `LeftNavRail` for >=600dp wide layouts), memoized `ProceduralAvatarPortrait`, bounded `EventDialogStyled` & `HeirSelectionScreen`, flexible font-scaling on `DrillDownRow` & `AgeUpButton`, and insets polish |
| `hardening` | Persistence, Engine Edge-Cases, AdMob/Play Games & Release Configuration Audit: Kotlinx Serialization null/default coercion (`coerceInputValues = true`), net worth mortgage liability deduction, extreme lifecycle age-gates (0, 13, 14, 16, 18, 60, 100+), zero/multi-heir and estate insolvency guards, Play Games v2 init, and 507 unit tests |
| `feature` | 15-Country Financial Instruments, Relocation FX & Play Billing Store: Localized instruments & SACCO/overdraft, relocation PPP conversions & remittances, Play Billing v7 Dynasty Vault store (`DynastyVaultStoreSheet`, `CountryFinanceSheet`, `RemittanceSheet`), and 586 unit tests |
| `feature` | Mobile Life-Sim Visual & Tactile Arcade UI Overhaul: Procedural `StageBackdropCanvas` scene backdrop, rolling HUD counter transitions, 4-ring arc gauges (`StatGaugeCluster`), edge-glow windfall/critical alert overlays, 2-column arcade activity grid (`ActivityGridCard`), expressive Relationship Cards (`PersonCard`) with temperament pills, 5-segment bond meters & instant 1-tap quick actions, visual rank progression steppers, opportunity stamps (`JobOpportunityCard`), home equity gauges, and modal `CharacterDossierSheet` |
| `feature` | Game-Feel Character Creation, Commemorative Monument Dossier & Rich Heir Succession: `StartingStatArchetype` presets, instant shuffle, country preview cards, arched monument tombstone with silk-sash banner & carved metrics, and `HeirCandidatePreview` dossier cards with inheritance shares |
| `feature` | Entrepreneurship Stages, Politics Campaigns & Creator Economy Progression Boards: `BusinessEngine` 5-stage lifecycle, valuation milestones & founder agency (`BusinessProgressionCard`), `PoliticsEngine` campaign-to-governance boards (`PoliticalCampaignBoard`), and `SocialMediaEngine` 5-tier fame ribbon, creator burnout & brand deals (`FameSocialMediaBoard`) |
| `feature` | Underworld Crime Board, Courtroom Verdicts & Prison Yard Life: `CrimeEngine` prison gangs, cellblock respect & escape calculations, `CrimeHeistBoard` 3-tier heists & heat meter, `ArrestTrialDialog` high-stakes court proceedings, and `PrisonYardBoard` cellblock routines, parole petitions & breakouts |
| `feature` | Health & Wellness Hub, Leisure Lifestyle Board & Global Emigration: `HealthEngine` 4-tier care & infancy zero-cost protection (`HealthWellnessHub`), `LeisureEngine` 4-category boards & luxury yacht/jet trips (`LeisureLifestyleBoard`), `RelocationEngine` residence dossiers, dual citizenship naturalization & 15-country emigration with PPP conversions (`RelocationBoard`) |
| `feature` | Event Dialog Styling, Quest Progress Bars & Adaptive Chrome: `EventDialogStyled` holiday flavor interpolation & choice card index badges, `WeeklyChallengeCard` and `WeeklyChallengeSheet` vector iconography, `YearQuestsSheet` active Bucket List goals & reward breakdown, and `LeftNavRail` unclipped vertical scrolling |
| `fix` | Top-Anchored Game Notifications: Repositioned quest completions and snackbars from Scaffold bottom edge into a top-anchored `GameNotificationHost` pill below the HUD header, preventing obstruction of the Age+ button and providing 1-tap dismissal |
| `fix` | Bottom Sheet Scrollable Crash Fix: Replaced `LazyColumn` with `Column` in `HealthWellnessHub`, `LeisureLifestyleBoard`, and `RelocationBoard` to eliminate fatal infinite height constraint `IllegalStateException` inside `ActionCategorySheet` |
| `feature` | Dramatic Character Creation, Commemorative Tombstone Monument & Dynasty Heir Succession: Bold game header, instant life shuffle, newborn procedural avatar hero card with tap-to-cycle look, country opportunity preview card with 36dp flag & dossier pills, starting aptitude presets + custom point allocation sliders; arched stone monument (44dp top arch) with silk-sash crest ribbon, peaceful medallion portrait, cause-of-death plaque, dynamic highlight milestone chips, and prominent gold Continue as Heir card; rich Heir Dossier Cards with procedural avatars, relationship meter, dominant trait badges, 4-stat micro-strip, and inheritance cash/estate shares |
| `feature` | Expressive Health & Wellness Hub, Bold Leisure Payoffs & New Life Chapter Emigration: `HealthEngine` 4-tier vitality pills, active illness annual drain alerts (~X HP/yr), 4 care tier trade-off descriptions & infancy zero-cost protection (`HealthWellnessHub`); `LeisureEngine` mathematical payoff badges (+Mood, +Health, +Smarts, +Cash) & R&R summary cluster (`LeisureLifestyleBoard`); `RelocationEngine` New Life Chapter Migration modal, 32dp country flags, PPP currency exchange previews, and 5-year naturalization tracker (`RelocationBoard`) |
| `feature` | Narrative Event Hierarchy, Quest & Challenge Progression Boards & Adaptive Navigation Chrome: `EventDialogStyled` dynamic NPC speaker portrait resolution via `EventNpcResolver` and `ExpressionResolver`, country placeholder interpolation, and risk/reward pills on tactile choices; `WeeklyChallengeCard` rewards pill; `YearQuestsCard` and `BucketSpotlightRow` directly on `LifeScreen` with live progress bars, granular rewards (+Karma, +Joy, +Cash), and quick jump buttons (Actions, Family, Career, Assets); adaptive `LeftNavRail` and `CenterAgeUpTrigger` min-width relaxation for tablet/landscape layouts; `BucketListEngineTest` (100% pure Kotlin unit tests) |
| `e6e92b0`..`fa18c26` | Visual HUD & Dock Overhaul: `ActionDockWithCenterAge`, `DockedStatStrip`, categorized story feed, `CompactTopHud`, Haze translucent dock, tabular figures, redesigned Character Creation & Memorial Tombstone screens |
| `ec5c51e` | Deep Gameplay Expansion, Daylight Light Theme Redesign, Stage Gating & Swahili Localization: `Color.kt` Another-Life-inspired light palette + `MaterialKolor`, `Night School GED` & 5 `TradeCertificate`s, 5 `CareerLicense` exams, Revolving Credit Line & Bankruptcy, Multi-Asset `PortfolioAllocation`, Pretrial Bail & 4 `TrialDefenseStrategy` options, 4x4 Tactical Prison Break Grid, 5 `ScenarioPreset`s, Business Family Hiring & Inflation Burn, Political Conflict-of-Interest Scandals, `values-sw` Swahili strings, `StageGatingUiTest`, and `GameExpansionFeaturesTest` |
| `e1d5daa`..`e23f4cb` | Release Hardening, Store Branding, Play Billing `8.0.0`, `targetSdk 36`, `versionCode 2` |
| `eca506c` | Migrated completely from AdMob to **Unity Ads `4.21.0`** (`GAME_ID = "6237472"`, `Interstitial_Android`, `Rewarded_Android`, `Banner_Android`) and bumped `v1.0.2` (`versionCode 3`) |

---

## 9. Known Backlog & Suggested Next Steps

1. **Additional Narrative Packs & Story Arcs:** Expand multi-year storyline event chains across under-represented countries and specific career tracks (e.g. space exploration, politics, pro athletics).
2. **Production Release Prep:** Configure Unity Ads placements (`Interstitial_Android`, `Rewarded_Android`, `Banner_Android`) in Unity Dashboard (`Game ID 6237472`) and finalize Google Play Console app assets.
3. **Advanced Analytics & Sound Tuning:** Fine-tune audio latency on lower-end Android Go devices and verify custom haptic cues across Android 12–15.
