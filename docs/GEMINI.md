# Maisha (Life Simulator) — Project Overview & Gemini Context

> **Last Updated:** 2026-12-12 (See also root [`CLAUDE.md`](../CLAUDE.md); note repo keeps this guide at `docs/GEMINI.md`)  
> **Package:** `com.maisha.game`  
> **Repository:** `https://github.com/Dr-Rank1/Life-simulator` (`origin/main`)  
> **Target Platform:** Android (`minSdk 26`, `targetSdk` / `compileSdk 36`)  
> **Primary Audience for this Document:** AI assistants (Gemini, Claude), developers, and maintainers.

---

## 1. What Maisha Is

**Maisha** (Swahili for *life*) is an offline-first, single-player life simulation mobile game for Android in the BitLife / Age Sim genre. 

Players create a custom character and guide them year-by-year from birth to death and across generations:
1. **Age Up:** Each year starts with an "Age Up" tick where time advances, life events trigger, and core engine calculations run.
2. **Yearly Choices & Events:** The character faces rich contextual narrative events with meaningful trade-offs (affecting happiness, health, smarts, looks, karma, money, and relationships).
3. **Player Agency Between Age-Ups:** Rather than simply tapping "Age Up", players have extensive agency across five core tabs:
   - **Life:** Character status header, cash/net worth, connected year journal timeline, live quests, tactile 3D Age Up primary button.
   - **Actions:** Activities categorized into childhood play, leisure, wellness, crime & underworld, lifestyle, finances, and international relocation.
   - **Family & Relationships:** Parents, siblings, romantic partners, spouses, children, friends, enemies, and pets with interactive candidate matchmaking (`DatingMatchSheet`).
   - **Career & School:** Primary school, secondary school (`SchoolStagePath` stepping stones + circular GPA ring), school clubs (3-step `Member -> Officer -> Captain` track, rivalry matches, letter jackets), 7 university majors (degree progress ring, GPA trend, loans, work-study, honors), student part-time jobs, side hustles, corporate career ladders (`CareerHeroCard` 6-rank road, `SalarySparkline`, `CareerEngine.projectPromotionOdds`, `"What should I do this year?"` advisor chips, org-chart `WorkplaceRosterSheet`), retirement pension dashboard, fame/talent hubs, military, businesses, and politics.
   - **Assets:** Real estate (purchased cash or 30-year amortized mortgage), luxury vehicles (cars, speedboats, yachts, private jets), investments, living standards, and wills/testaments.
4. **Mortality & Dynasty Legacy:** Characters die naturally or through misfortune. They receive BitLife-style silk-sash tombstone ribbons (*Loaded*, *Academic*, *Saint*, *Scandalous*, *Fame Icon*, *Cunning*, *Family Anchor*, *Workaholic*, *Mediocre*). Players can inherit accumulated wealth and continue the family dynasty as one of their surviving children.

### Core Design Philosophy
- **True Global Flavor:** The game natively supports **15 countries** (Kenya, Nigeria, South Africa, Egypt, USA, Canada, UK, France, Germany, India, Japan, Philippines, Indonesia, Brazil, Mexico). It is not a US template with flags swapped: countries have custom currencies, real name catalogs, localized exam systems (e.g., KCSE, WAEC, SAT, GCSE, Abitur, Baccalauréat), realistic transport modes, mobile money apps (M-Pesa, OPay, Venmo, Pix, UPI), holidays, and country-tailored economies.
- **Offline-First:** All core narrative packs and game engines run 100% locally on the device without requiring an internet connection.
- **Player Agency Over Randomness:** The game prioritizes interactive systems, actions, and NPC relationships over pure passive random event generation.

---

## 2. Architecture & Tech Stack

```
┌──────────────────────────────────────────────────────────┐
│                   Jetpack Compose UI                     │
│  LifeScreen | ActionsScreen | FamilyScreen | Career...   │
│  LeftNavRail | InsetCardContainer | 3D AgeUpButton       │
│  ProceduralAvatarPortrait (Offline Canvas Engine)        │
└────────────────────────────┬─────────────────────────────┘
                             │ StateFlow
┌────────────────────────────▼─────────────────────────────┐
│                 Hilt ViewModels (MVVM)                   │
│           LifeViewModel, CharacterCreationViewModel      │
└────────────────────────────┬─────────────────────────────┘
                             │
┌────────────────────────────▼─────────────────────────────┐
│           GameEngine (Central Orchestrator)              │
├──────────────────────────────────────────────────────────┤
│ Pure Domain Engines:                                     │
│  • EducationEngine       • CareerEngine                  │
│  • FinanceEngine         • RelationshipEngine            │
│  • HealthEngine          • CrimeEngine                   │
│  • LeisureEngine         • PoliticsEngine                │
│  • BusinessEngine        • RelocationEngine              │
│  • MilestoneEngine       • LegacyEngine ...              │
└────────────────────────────┬─────────────────────────────┘
                             │
┌────────────────────────────▼─────────────────────────────┐
│             Data & Persistence Layer                     │
│  • Room Database (Multi-slot saves & Room entities)      │
│  • DataStore Preferences (Audio, haptics, settings)      │
│  • EventRepository (13+ JSON event packs in assets)      │
│  • PlayGamesService (Cloud saves & Leaderboards)         │
└──────────────────────────────────────────────────────────┘
```

### Languages & Frameworks
| Layer | Technologies | Details |
|---|---|---|
| **Language** | Kotlin 2.0.21 | 100% Kotlin codebase (340 main files), targeting Java 17 bytecode. |
| **UI Framework** | Jetpack Compose + Material 3 | Daylight light-theme redesign via MaterialKolor (`RoyalIndigo #2563EB` seed), warm-sunrise Light/Dark `Tone` tokens + reusable `ui/kit/` ([`UI_KIT.md`](UI_KIT.md)), Fredoka typography (`tnum`), `material-icons-core` + compact vector subset, `PerformanceTier`-gated Haze glass/solid fallback, and cached Canvas portraits (`AvatarBitmapCache`). See [`PERF.md`](PERF.md). |
| **Architecture** | MVVM + Clean Architecture | Strict separation between pure domain rules and Android UI. |
| **Dependency Injection** | Dagger Hilt `2.52` | `@HiltAndroidApp`, `@HiltViewModel`, modular DI structure. |
| **Persistence** | Room v34 (`exportSchema = true`) + DataStore | Room for 3 character save slots (`character_save` incl. `yearSnapshotsJson`, `pendingEventsJson`, `traitsJson`, `rngSeed`, `rngDrawCount`, `worldStateJson`, `activeFamilyPerkIdsJson`) + dedicated `DAILY_SLOT_ID = 3` run slot, rolling age-up backups (`character_save_backup`), debounced/`onStop` transactional autosave (`SlotAutosaveCoordinator`), SAF `.maisha` export/import (`MaishaSaveCodec`), offline flavor cache; DataStore for preferences, ad-pacing install/death metrics (`MetaBonusRepository`), Legacy Points & `FamilyPerksSheet` snapshots, Daily Life streaks/cosmetics (`DailyLifeRepository`), and 7-track `CollectionsRepository`. See [`PERSISTENCE_AUDIT.md`](PERSISTENCE_AUDIT.md). |
| **Serialization** | Kotlinx Serialization `1.7.3` | JSON parser for 20 narrative event packs (674 events incl. `_world` twins, `scheduled_only` consequences & Schema 2.0 conditional/weighted/scheduled consequences) and deep state serialization. See [`EVENTS_SYSTEM.md`](EVENTS_SYSTEM.md) & [`EVENT_COVERAGE.md`](EVENT_COVERAGE.md). |
| **Concurrency** | Kotlin Coroutines & Flow | Asynchronous event processing and reactive `StateFlow` state streams. |
| **Background Tasks** | AndroidX WorkManager `2.10.0` | Contextual daily notifications, retention nudges, and flavor cache sync. |
| **Cloud & Social** | Google Play Games Services v2 | Cloud save snapshots (`SnapshotsClient`) and global leaderboards. |
| **Monetization** | Unity Ads `4.21.0` & Play Billing `8.0.0` | Fair `AdPacingPolicy` interstitials (none day 1 or first 20 age-ups, 4m cooldown, max 6/session, blocked during events, near death, or within 10m of rewarded ads), banners on summary, 3 optional rewarded placements (**Second Wind** revive, **Reroll Event Outcome**, **2x Daily LP Reward**), country-scaled cash vouchers, and permanent unlocks (`unlock_ad_free`, `unlock_creator_pass`). |
| **Unit Testing** | JUnit 4, Robolectric `4.14.1` | Comprehensive JUnit 4 + Robolectric test suite (`115` test files) covering domain engines, Schema 2.0 event linting, content coverage, benchmarks, soak, UI stage gating, persistence migrations, Canvas Moments, Daily Life / Collections, fake-clock Ad Pacing, and Light/Dark Low-tier screenshots (`app/src/test/`). LeakCanary `2.14` enabled in `debugImplementation` only. |

---

## 3. Domain Engine Inventory (The Brain)

All business rules live in `app/src/main/java/com/maisha/game/domain/`.
> **Critical Rule:** Domain engines must remain **pure Kotlin**. They do not touch Android `Context`, Compose, or Room. They take immutable models and return updated copies.

1. **`GameEngine`**: The central coordinator. Ticks the yearly age loop, orchestrates all sub-engines in sequence, and provides facades for ViewModels.
2. **`EducationEngine`**:
   - Manages school stages: Primary, Secondary, University.
   - School life roster: Classmates, Best Classmate, Teachers, Bully, and Crush.
   - Yearly academic & social activity limits (study group, library study, hang out, confront bully, skip class, school dance).
   - School clubs (Debate, Football, Drama, Coding, Music) with ranks, practice intensity, letter jackets, rival matches, and scholarships.
   - Gamified exams with preparation, stress, and cheating risks.
   - Detention, misbehavior, principal appeals, and expulsion hearings.
   - University system: 7 majors (CS, Law, Medicine, Business, Communications, Engineering, Nursing), funding methods (Cash, Loan, Scholarship), campus jobs, internships, honors, and post-grad career track offers.
3. **`CareerEngine`**:
   - Country job pools, qualifications, hiring tests, promotions, and firings.
   - Corporate ladder progression (`JobLadder` stores 5 domain rungs per profession mapped visually onto the 6-tier `CareerSixRankRoad`: Entry &rarr; Mid &rarr; Senior &rarr; Lead &rarr; Director &rarr; Executive) plus read-only `CareerEngine.projectPromotionOdds(character)` and clickable `"What should I do this year?"` advisor recommendations (`WORK_HARDER`, `KISS_UP_BOSS`, `SET_EFFORT_GRIND`, `ASK_PROMOTION_NOW`, `SEEK_MENTOR_ADVOCACY`).
   - Org-chart workplace agency (`WorkplaceRosterSheet`): Supervisor anchored above `You` &amp; Coworkers in `SheetScaffold`, with mood-synced avatars; schmoozing, raises, promotions, collaborating, pranks (35% backfire risk), HR reporting.
   - Office hazards: Performance Improvement Plans (PIP), credit-stealing, burnout, and networking.
   - Student part-time jobs (energy and study balance).
   - Youth and adult side hustles.
   - Fame and talent pathways: Pro sports / entertainment tracks, training, street gigs, exhibitions, paparazzi, and endorsements.
4. **`FinanceEngine`**:
   - Dynamic credit score (300-850) gating mortgage approvals, down-payment tiers, and APR rates.
   - Itemized annual cash-flow breakdown (`computeAnnualCashFlow`) computing gross income minus deductions.
   - 4-state macroeconomic cycle (`BOOM`, `STEADY`, `INFLATION_SURGE`, `RECESSION`).
   - 15 Country-authentic financial instruments (SACCO, T-Bills, 401(k), ISA, PPF, NISA, Pag-IBIG MP2, etc.) and mobile overdraft buffers.
   - Relocation PPP FX currency conversions and international remittances (`remitMoneyHome`).
   - Flexible-term amortized mortgages (`10..30` yrs, `FinanceEngine.calculateMortgageQuote` / `estimateAffordability`) with principal prepayments.
   - Luxury assets (cars, speedboats, yachts, private jets) with depreciation, upkeep, and preventative servicing.
   - Junior trust piggy bank for minors (0-17) unlocking at age 18.
5. **`RelationshipEngine`**:
   - Family (parents, siblings, children), dating, proposals, weddings, prenups, affairs, and divorces.
   - **Interactive Matchmaking:** `DatingMatchSheet` candidate profiles (age, occupation, Looks, Smarts, Crazy/Drama %).
   - Relationship progression: Casual &rarr; Exclusive &rarr; Engaged &rarr; Married; prenups driven by partner Crazy/Karma.
   - Anti-farming protection (`interactedTypesThisYear`).
   - Pet adoption, veterinary care, feeding, training, and mortality.
6. **`SocialEcosystemEngine`, `LegacyEngine` & `DynastyLegacySystems`**:
   - Recurring rivals, mentors, benefactors, family feuds, and alliances that persist across decades and pass to designated heirs.
   - Multi-generation Family Estate (`HOUSE` + `AssetType.LAND` preserved across generations with `ProvenanceEntry` logs & `Business` lineage), 16 cataloged heirlooms (`HeirloomLoreCatalog` passive buffs + lore), percentage/charity (`__CHARITY__`)/disinheritance wills w/ progressive country duty (`EstateTaxCatalog`) and 3-step contested-will events (`legacy_events.json`), evolved 5-tier Canvas `FamilyCrestCanvas`, **Hall of Generations** (`AncestryScreen`), and Legacy Points / `FamilyPerkCatalog` (`FamilyPerksSheet`, up to `3` active perks) plus `LeaderboardIds.GENERATIONS` Play Games sync.
7. **`RoutineDilemmaEngine`**:
   - Fast-resolving snap decisions during everyday routines (commute via `{transportMode}`, study crams, work crunch, weekend splurges).
8. **`HealthEngine`**:
   - Health deterioration, acute diseases, chronic illnesses, and medical treatment tiers (Free, Private, Alternative).
9. **`CrimeEngine`**:
   - Targeted crime specializations: Shoplifting, Pickpocketing, Grand Theft Auto (GTA), Burglary, Armed Heists.
   - Lawyer representation (Public Defender vs Elite Attorney), trials, prison yard life (gangs, jobs, parole), and escape attempts.
10. **`LeisureEngine`**:
    - Hobbies, gym, meditation, vacations, yacht days, and private jet trips.
11. **`BusinessEngine` & `PoliticsEngine`**:
    - Founding, funding, and managing startups; political campaigns, municipal/national office, and tax policy.
12. **`RelocationEngine`**:
    - Emigration, work visas, permanent residency, and expat restrictions across 15 countries.
13. **`AchievementEngine`, `MilestoneEngine`, `YearQuestEngine`, `WeeklyChallengeEngine`, `LifeArchetypeEngine`, `TraitEngine`, `WorldEngine`, `DailyLifeEngine`, `CollectionsCatalog`, `AdPacingPolicy` & `GameRandom`:**
    - Player progression (`125` achievements across `RarityTier`s + 7-track `CollectionsScreen` with ribbons, titles, equippable Portrait Frames, heirlooms, countries, careers & endings), UTC-seeded `DailyLifeEngine` (deterministic character/event stream, Life Score formula, Play Games daily leaderboard w/ local Personal Best fallback, spoiler-free share text, consecutive-day streak w/ 1 forgiving weekly freeze & purely cosmetic/meta rewards), fair fake-clock-tested `AdPacingPolicy`, dynamic yearly goals, live era/chapter titles (combining life chapter with active world decade/era), evocative epitaphs, silk-sash tombstone ribbons, pure documentary highlight scoring (`scoreLifeHighlights`), life trajectory & milestone pin synthesis (`buildLifeCurve`, `extractMilestonePins`), heir succession (inheriting 1 parent trait and coherent `birthYear`), 30 bonus+flaw character/NPC `TraitCatalog` traits, unified `Passion` / `PassionTier` mastery ladder, offline `WorldEngine` macro simulation (`WorldCatalog`: 68 global/country events linking `EconomicState` to `FinanceEngine`/`CareerEngine`/`MortalityEngine` via `WorldModifierProvider`, toggleable for balance harnesses, `WorldEraPreset`, `WorldHeadlinesStrip`), counter-mode SplitMix64 `GameRandom` seeded determinism, and **7 playable skill-based `Moment`s** (`Moments.kt`, `MomentHost`, `MomentScenes`: Job Interview, Driving Test, Exam Sprint, Asset Haggle, Dating Banter, Business Pitch, and Heist Nerve Push-Luck polish w/ stats/traits scoring, `Auto-resolve`, first-time tutorials, haptics/sound, and accessible gesture alternatives).

---

## 4. UI System & Design Language

The UI features an **Another-Life-inspired Material 3 Daylight Simulator Aesthetic** (note: `Color.kt` retains legacy variable names like `ObsidianBg`, `SlateNavyCard`, and `OffWhitePrimary` for backwards compatibility, but maps them to light-mode hex values):
- **Palette (`Color.kt` & `Theme.kt`):**
  - Canvas: Crisp porcelain alabaster `ObsidianBg` / `CanvasBg = #F6F8FB`, muted slate `SlateNavyMuted = #E9EEF5`, elevated `SlateNavyElevated = #EDF1F7`.
  - Cards: Pure white `SlateNavyCard` / `PaperWhite = #FFFFFF` with `1.dp` `HairlineBorder = #DCE4EE` outlines and pastel tinted cards (`CardMintBg`, `CardHoneyBg`, `CardAzureBg`, `CardRoseBg`, `CardLavenderBg`, `CardCoralBg`, `CardTealBg`).
  - Typography: `Fredoka` (`res/font/fredoka.ttf`) with tabular numerals (`tnum`), high-contrast slate ink `OffWhitePrimary = #0F172A`, secondary `#475569`, tertiary `#64748B`.
  - Brand Accents: `RoyalIndigo = #2563EB` (MaterialKolor seed), `EmeraldCash` / `LifeGreen = #059669` (`Age Up`, cash), `HeroForestStart = #1E3A8A` -> `HeroForestEnd = #2563EB`, `AmberWarning = #D97706`, `CrimsonDanger = #DC2626`.
  - Stat Tokens: Health (`#EF4444`), Happiness (`#D97706`), Smarts (`#2563EB`), Looks (`#DB2777`), Karma (`#7C3AED`).
- **Components:**
  - **Procedural 2D Avatar (`ProceduralAvatarPortrait.kt`):** 1,200+ lines of 100% offline Canvas-rendered portraits compositing skin, hair, facial features, expressions, and accessories with age and emotional progression.
  - **Redesigned Life Chrome & Story Feed (`LifeScreen.kt` & `LifeChromeAndFeed.kt`) + Full-Screen `StoryScene` (`EventDialogStyled.kt`, `StorySceneBackdrop.kt`):** 56dp Light/Dark `LifeTopBar` (collapsing `MiniStatOrb`s on scroll), collapsing `CompactLifeHeroScene`, `YearRecapFeedCard` with animated count-up numbers, `GoalsRingRow` progress pills, `ThisYearPrioritySection`, and sticky `YearChapterHeader` chapters; life events open into full-screen `StoryScene` with 8 category Canvas backdrops (tinted by life era & country motif), overlapping NPC/player portrait, typewriter reveal, sticky numbered `LedgeCard` choices with risk/profit/stat chips or gamble `?` badge and locked requirement pills, scrim backdrop (no blur), category `FeedbackManager` sound/haptic cues, TalkBack text-then-choices ordering, and in-screen Result morphing.
  - **Adaptive Navigation & Haze Glass Dock:** Compact phones (`< 600.dp`) use `ActionDockWithCenterAge` (4 flanking tabs with `computeTabActionCounts` dot/count badges + raised emerald `CenterAgeUpTrigger` showing next age); wide screens (`>= 600.dp`) use `LeftNavRail` with `WideLifeHeroPane` on the left and the Life feed on the right (`DockedStatStrip` removed from the dock).
  - **Family & Relationships Redesign (`FamilyScreen.kt`, `FamilyTreeCanvas.kt`, `PersonDetailSheet.kt`, `DatingMatchSheet.kt`, `PersonProfileHelpers.kt`):** Segmented `ALL` / `FAMILY` / `FRIENDS` / `PETS` filter with List / Tree view toggle; pannable Canvas `FamilyTreeCanvas` rendering generational rows + spouse links using cached `ImageBitmap`s (`AvatarBitmapCache`), bond rings, and neutral deceased markers smoothly across 30+ nodes on `PerformanceTier.LOW`; `PersonDetailSheet` profile page (`SheetScaffoldContent`) with mood portrait, personality `TagChip`s, Bond/Drama `StatBar`s, `"Last time: ..."` memory line, 3 most recent milestones, per-person chronological timeline, and Canvas cooldown rings; swipeable `DatingMatchSheet` card stack (right = Ask Out, left = Pass) with compatibility hints; and `SocialEcosystemPanel` with explicit next-step action CTAs for rivals, mentors/benefactors, alliances, and feuds.
  - **Assets Wealth Dashboard & My Place Diorama (`AssetsScreen.kt`, `AssetsChartsAndDiorama.kt`, `MortgageConfiguratorSheet.kt`, `AssetsDetailSheets.kt`, `CountryFinanceSheet.kt`):** Rebuilt on `MaishaKitTheme.tokens`, `LedgeCard`, and `SheetScaffold`: `MyPlaceDioramaCard` (`drawWithCache` scene synced with house tier, `"Mortgage paid"` badge, vehicles, boat, and jet, plus renter `"Browse Homes"` view), pure Canvas `NetWorthHistoryChartCard` (persisted `YearSnapshot` 1/10/90yr trajectory), `AllocationDonutCard`, `CashFlowWaterfallCard`, `CreditScoreGaugeCard` (300–850), generic `CountryInstrumentWalletCard`, shop affordability meters (`FinanceEngine.estimateAffordability`), live Down Payment & Term mortgage slider sheet (`MortgageConfiguratorSheet` -> `purchaseWithMortgage`), and dependent-minor (`<18`) protections.

---

## 5. Recent Architecture & Feature Additions

1. **Procedural Illustrated 2D Portrait Engine (`0d4d2f0`)**:
   - Completely replaces external vector URLs with a local, 100% offline Canvas-rendered portrait compositor (`ProceduralAvatarPortrait.kt`). Supports custom hair textures, colors, skin tones, facial features, facial hair, accessories, and emotional/age progression.
2. **Visual HUD Overhaul (`cb19c03`)**:
   - Added responsive `LeftNavRail` for larger screens and landscape orientation.
   - Implemented `InsetCardContainer` with elevated card styling.
   - Connected Year Timeline with milestone pins and auto-scroll in `LifeScreen.kt`.
   - Tactile `3D AgeUpButton` with spring physics and audio-haptic sync.
3. **First Three Minutes, Sunrise Splash & Birth Announcement Creation:**
   - **Splash & Monochrome Icon:** Vector adaptive sunrise foreground (`ic_launcher_foreground.xml`), Android 13+ monochrome sunrise icon (`ic_launcher_monochrome.xml`), light/night `splash_background` colors (`#FBF8F3` / `#161412`), `isSystemInDarkTheme()` wiring in `MainActivity`, and `< 1.2s` Compose Canvas `MaishaSunriseMark` (`SplashScreen.kt`).
   - **Interactive Onboarding & Guided Tour:** 3 interactive DataStore-persisted onboarding steps (15-flag Country Explorer, interactive choice + live `StatOrbRow`, Commemorative Tombstone & Dynasty preview, skippable at every step) + 4 non-blocking first-life coach marks (`GuidedTourCoachCard` via `seen_tip_ids`: Age Up, Stat Orbs, Actions tab, First Event).
   - **Birth Announcement Card & Save Slots:** `CharacterCreationScreen` styled as a Birth Announcement Card with newborn portrait, `Random` / `Modest` / `Comfortable` / `Wealthy` `'Born into'` circumstance + 1-line consequence, `StartingStatArchetype` pills, `SheetScaffold` country/stat sheets, and `Shuffle Life`; `SlotPickerScreen` upgraded with `StageBackdropCanvas` slot headers, per-slot menu (Continue, Summary, `.maisha` SAF Export, named Delete `SheetScaffold`), and 6-section `SettingsScreen` (`Sound`, `Appearance` incl. `Visual quality` & `Reduce motion`, `Gameplay`, `Data`, `About`, `Privacy`) with 1-line toggle descriptions.
  - **Coherent Motion & Feedback System (`MaishaMotion.kt`, [`FEEDBACK_MAP.md`](FEEDBACK_MAP.md), `FeedbackManager.kt`):** Shared-axis tab transitions, `SheetScaffold` container-transform reveals, fade-through route transitions, tabular rolling numbers (`RollingMoneyText`/`RollingIntText`), 900 ms skippable Age Up beat (press -> age flip -> staggered orb delta pills -> `YearRecapFeedCard` slide), scaled celebrations (`SMALL_SPARKLE` vs `FULL_CONFETTI`), API 29+ predefined `VibrationEffect`s + silent secondary taps, `Settings > Reduce motion` + system `ANIMATOR_DURATION_SCALE = 0`, and lifecycle-gated idle animations capped at 2 concurrent layers on `PerformanceTier.LOW`.
4. **Early Game Age-Gating, Infant Balancing & Character Polish (`c4596bf`)**:
   - Infancy (0–2): Exclusively baby interactions (*Cuddle*, *Babble*, *Tantrum*); shielded from debt stress and macroeconomic inflation spam.
   - Strict age locks: Part-time jobs (16+), full-time careers & businesses (18+), independent health insurance (18+), minor asset blocker (`DependentMinorCard`).
   - Anti-exploit protection: `interactedTypesThisYear` stops infinite relationship farming.
   - Pranks carry a 35% backfire risk.
   - Under-14 minors strictly protected from adult facial hair or eyeglasses.
5. **DrillDownRow Architecture, Matchmaking & Workplace Agency (`b75fa73`)**:
   - Transformed all 5 tabs to clean `DrillDownRow` list pattern opening `ModalBottomSheet`s.
   - Interactive dating candidate cards (`DatingMatchSheet.kt`) with occupation, Looks, Smarts, and Crazy/Drama % rating.
   - `WorkplaceRosterSheet.kt`: Supervisor and coworkers with schmoozing, raises, promotions, pranks, and HR reports.
   - Targeted crime specializations (Burglary, GTA, Heists), lawyers, trials, prison yard gangs, and parole petitions.
   - Silk-sash tombstone ribbons (*Loaded*, *Academic*, *Saint*, *Scandalous*, etc.) and multi-generational dynasty succession.
   - 16-bit 44.1kHz OGG Vorbis audio effects and multi-waveform haptic vibration patterns.
6. **Tactile Dashboard Overhauls (Another Life & BitLife Style)**:
   - Career Hero Card with corporate tier stepper, salary/raise projection pills, job opportunity cards with 2-question interview mini-checks, and PIP deliverable recovery.
   - `PersonDetailSheet.kt` with 64dp procedural avatar synced to emotions, drama meters, speech bubble thought quotes, floating delta pills, and 2-column vector action tiles with anti-farming tracking.
7. **Living Social Ecosystem & Generational Memory (`SocialEcosystemEngine.kt`)**:
   - Recurring rivals, mentors, benefactors, family feuds, and alliances that persist across years and pass into heir succession.
8. **Routine Micro-Dilemmas & Snap Decisions (`RoutineDilemmaEngine.kt`)**:
   - Snappy dilemmas during daily routines (commuting via `{transportMode}`, late-night cramming, work crunch, weekend splurges) with crisp stat trade-offs.
9. **Dynamic Chapter Titles & Evocative Epitaphs (`LifeArchetypeEngine.kt`)**:
   - Live era titles reflecting current life stage and achievements; rich obituaries and legacy stamps.
10. **15-Country Finance, Remittances & Google Play Billing v7**:
    - Dynamic credit score (300-850), itemized annual cash-flow breakdown, 4-state macroeconomic cycle, junior trust piggy bank (0-17).
    - 15 Country-authentic financial instruments (SACCO, T-Bills, 401(k), ISA, PPF, NISA, Pag-IBIG MP2, etc.) and mobile overdraft buffer.
    - Relocation PPP FX currency conversion and international remittances (`remitMoneyHome`).
    - Google Play Billing `8.0.0` (`BillingManager.kt`): consumable country-scaled cash vouchers and permanent unlocks (`unlock_ad_free`, `unlock_creator_pass`).
11. **Deep Gameplay Expansion & 6-Locale Localization (`ec5c51e`–`eca506c`):**
    - `ScenarioPreset`s on creation, Night School GED & 5 `TradeCertificate`s, 5 `CareerLicense` exams, Revolving Credit Line & Bankruptcy, Multi-Asset `PortfolioAllocation`, Pretrial Bail & 4 `TrialDefenseStrategy` options, 4x4 Tactical Prison Break Grid, Business Family Hiring, and `values-sw` Swahili UI localization alongside `en`, `fr`, `pt`, `es`, `hi`.
    - Migrated completely from AdMob to Unity Ads `4.21.0` and bumped to `targetSdk 36` (`v1.0.2`).

---

## 6. Standing Rules for AI Assistants (Claude & Gemini)

Read first in every session: [`CLAUDE.md`](../CLAUDE.md), `docs/GEMINI.md`, [`docs/GAME_OVERVIEW.md`](GAME_OVERVIEW.md), [`docs/EVENTS_SYSTEM.md`](EVENTS_SYSTEM.md). If docs and code disagree, the code is the truth: report the mismatch.

1. **Pure Domain Engines:** Keep `app/src/main/java/com/maisha/game/domain/` pure Kotlin (no `android.*`, Compose, or Room imports).
2. **StateFlow-Only UI:** UI reads `StateFlow` from Hilt ViewModels; Composables never mutate engine models directly.
3. **Strings & Localization:** Put all user-facing copy in `res/values/strings.xml` (no hardcoded strings). List new string keys at task end; do not run `scripts/backfill_translations.py` unless requested.
4. **Country Neutrality:** Never default to Kenya. Use `CountryCatalog`, `EconomyScaler`, and `{placeholders}`. Use `restrictedToCountry` only for genuinely local content with a `_world` fallback twin.
5. **Persistence:** New `Character` fields need serialization-safe defaults and Room migrations if columns are added; never break existing saves.
6. **Event Registration:** Wire new event JSON files in both `EventRepository.loadAllFromAssets` and `GlobalContentCoverageTest.eventAssetPaths`.
7. **UI Color.kt Warning:** Do not trust variable names in `Color.kt` (`ObsidianBg` is `#F6F8FB` light; `OffWhitePrimary` is `#0F172A` dark ink). Always read hex values.
8. **Bottom Sheet Scrolling:** Never put `LazyColumn` inside a `ModalBottomSheet` without bounded height; use `Column` + `verticalScroll`.
9. **No Emoji in UI Chrome:** Use `AppIcons`, `MaishaIcon`, or `CountryFlag`.
10. **Stage & Prison Gating:** Run `StageGatingUiTest` before and after touching tab/card visibility.
11. **Responsive & Accessibility:** Support `360dp` width, font scale `1.3` and up to `2.0x` via **Settings > Appearance > Text size**, Light & Dark `MaishaKitTheme` tokens, RTL (`supportsRtl`, `values-ar` stub, mirrored directional UI), `40%` longer text (pseudo-localised in debug), deuteranopia-safe non-color cues, TalkBack condition/feed semantics, Switch Access focus traversal (`kitSwitchFocusTarget`), **Settings > Sound > Haptic intensity**, **Settings > Content comfort** opt-outs, `StoryScene` `Need support?` link (`findahelpline.com` — see [`CONTENT_SAFETY.md`](CONTENT_SAFETY.md)), and `48dp` minimum touch targets.
12. **Entry-Level Android 13 Performance (e.g. itel A665L):** No allocations inside `DrawScope` hot paths, no unbounded blur (`PerformanceTier` automatically steps down on `<= 4 GiB`/low-RAM/janky devices or via **Settings > Appearance > Visual quality**), prefer animating transform & alpha, and preserve [`PERF.md`](PERF.md) size budgets.
13. **Extend Existing Systems:** Read code before writing; keep diffs focused; zero stubs, TODOs, lorem ipsum, or dead buttons.
14. **Verification:** Run `.\gradlew.bat assembleDebug` and `.\gradlew.bat testDebugUnitTest` on every change; never delete or weaken tests. For UI work, render & visually inspect results before finishing.
15. **Git, Privacy & Closeout:** Commit and push to `https://github.com/Dr-Rank1/Life-simulator` after every prompt. Update `docs/PRIVACY_POLICY.md` and flag Play Data Safety impact on any new SDK/permission/network call/data collection. Close every task with: files changed, manual verification steps, new string keys, and known gaps, keeping `CLAUDE.md`, `docs/GEMINI.md`, and `docs/` synced.
