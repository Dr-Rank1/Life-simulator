# Maisha (Life Simulator) — Project Overview & Gemini Context

> **Last Updated:** 2026-12-18 (v1.1.0 / `versionCode 4`; see also root [`CLAUDE.md`](../CLAUDE.md); note repo keeps this guide at `docs/GEMINI.md`)  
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
│  • EventRepository (37 JSON event packs + events_<lang>/ overlays)│
│  • PlayGamesService (Cloud saves & Leaderboards)         │
└──────────────────────────────────────────────────────────┘
```

### Languages & Frameworks
| Layer | Technologies | Details |
|---|---|---|
| **Language** | Kotlin 2.0.21 | 100% Kotlin codebase (`371` main `.kt` files), targeting Java 17 bytecode. |
| **UI Framework** | Jetpack Compose + Material 3 | Warm Sunrise Light & Warm Espresso Dusk `MaishaKitTokens` ([`DESIGN_TOKENS.md`](DESIGN_TOKENS.md)), 6 `MaishaSurface` materials + 12 `MaishaPatterns`, 14 `MaishaContext` parallax headers, reusable `ui/kit/` ([`UI_KIT.md`](UI_KIT.md)), Fredoka typography (`tnum`), `115` audited `AppIcons` + morphing nav vectors, pure Canvas `StorySceneComposer`/`AssetVectorLibrary`/`JuaMascot`, predictive back, `PerformanceTier`-gated Haze glass/solid fallback, and cached Canvas portraits (`AvatarBitmapCache`). See [`PERF.md`](PERF.md) & [`RICHNESS_BEFORE_AFTER.md`](RICHNESS_BEFORE_AFTER.md). |
| **Architecture** | MVVM + Clean Architecture | Strict separation between pure domain rules and Android UI. |
| **Dependency Injection** | Dagger Hilt `2.52` | `@HiltAndroidApp`, `@HiltViewModel`, modular DI structure. |
| **Persistence** | Room v34 (`exportSchema = true`) + DataStore | Room for 3 character save slots (`character_save` incl. `yearSnapshotsJson`, `pendingEventsJson`, `traitsJson`, `rngSeed`, `rngDrawCount`, `worldStateJson`, `activeFamilyPerkIdsJson`) + dedicated `DAILY_SLOT_ID = 3` run slot, rolling age-up backups (`character_save_backup`), debounced/`onStop` transactional autosave (`SlotAutosaveCoordinator`), SAF `.maisha` export/import (`MaishaSaveCodec`), offline flavor cache; DataStore for preferences, ad-pacing install/death metrics (`MetaBonusRepository`), Legacy Points & `FamilyPerksSheet` snapshots, Daily Life streaks/cosmetics (`DailyLifeRepository`), and 7-track `CollectionsRepository`. See [`PERSISTENCE_AUDIT.md`](PERSISTENCE_AUDIT.md). |
| **Serialization** | Kotlinx Serialization `1.7.3` | JSON parser for 37 narrative event packs (1,432 events incl. `_world` twins, `scheduled_only` consequences & Schema 2.0 conditional/weighted/scheduled consequences) + `events_sw/` starter overlays and deep state serialization. See [`EVENTS_SYSTEM.md`](EVENTS_SYSTEM.md) & [`EVENT_COVERAGE.md`](EVENT_COVERAGE.md). |
| **Concurrency** | Kotlin Coroutines & Flow | Asynchronous event processing and reactive `StateFlow` state streams. |
| **Background Tasks** | AndroidX WorkManager `2.10.0` | Contextual daily notifications, retention nudges, and flavor cache sync. |
| **Cloud & Social** | Google Play Games Services v2 | Cloud save snapshots (`SnapshotsClient`) and global leaderboards. |
| **Monetization & Release** | Unity Ads `4.21.0`, Play Billing `8.0.0`, Play Review `2.0.2` | Fair `AdPacingPolicy` interstitials (none day 1 or first 20 age-ups, 4m cooldown, max 6/session, blocked during events, near death, or within 10m of rewarded ads), EEA/UK personalized consent & under-age non-behavioral Unity Ads metadata toggles, banners on summary, 3 optional rewarded placements (**Second Wind** revive, **Reroll Event Outcome**, **2x Daily LP Reward**), country-scaled cash vouchers, permanent unlocks (`unlock_ad_free`, `unlock_creator_pass`), Play In-App Review eligibility policy (`sessionCount >= 2`, alive, positive beat, 90-day cooldown), and anonymized local diagnostic export via `FileProvider`. See [`DATA_SAFETY.md`](DATA_SAFETY.md) & [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md). |
| **Unit Testing** | JUnit 4, Robolectric `4.14.1` | Comprehensive JUnit 4 + Robolectric suite (`141` test `.kt` files / `959` tests across `169` XML suites: `958` passed, `1` pre-existing skipped) covering domain engines, 75k-life balance simulation ([`BALANCE_REPORT.md`](BALANCE_REPORT.md)), adaptive `AudioDirector`, 11-locale script/token parity, `Simu` phone hub, Play compliance & `1080x1920` store screenshots, Schema 2.0 event linting, content coverage, benchmarks, soak, UI stage gating, persistence migrations, Canvas Moments, Daily Life / Collections, fake-clock Ad Pacing, pixel-sampled Phase 3 contrast/surfaces/illustrations/Jua/nav chrome/predictive back, and Light/Dark Low-tier screenshots (`app/src/test/`). LeakCanary `2.14` enabled in `debugImplementation` only. |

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

Maisha's Phase 3 UI (`Prompts 28–43`) combines **Warm Sunrise Light & Warm Espresso Dusk semantic tokens** (`LightMaishaKitTokens` / `DarkMaishaKitTokens` in [`MaishaTokens.kt`](../app/src/main/java/com/maisha/game/ui/theme/MaishaTokens.kt)) with a pure-Compose procedural material, illustration, and motion system — zero `Color(0x...)` literals exist outside `ui/theme/` (`ContrastAndTokenAuditTest`), and zero new raster assets were added (`docs/RICHNESS_BEFORE_AFTER.md`):

- **Tokens & Palettes ([`DESIGN_TOKENS.md`](DESIGN_TOKENS.md)):**
  - `canvas` (`#FBF8F3` Light / `#161412` Dark), `surface` (`#FFFFFF` / `#211D19`), `surfaceElevated`, `surfaceSunken`, `hairline` (`outlineStrong`), `inkPrimary` (`#1C1917` / `#F5F2EC`), `inkSecondary`, `inkTertiary`.
  - Semantic `Tone` roles (`NEUTRAL`, `BRAND` `#C2410C`/`#FB923C`, `POSITIVE` `#047857`/`#34D399`, `WARNING` `#D97706`/`#FBBF24`, `DANGER` `#DC2626`/`#EF4444`, `INFO` `#0F766E`/`#2DD4BF`, `MUTED`, `WARM`), 7 `Pastel` roles, and 10 stat color tokens.
  - All illustration, scene, diorama, chart, tomb, Jua, and chrome hex palettes live exclusively in [`IllustrationPalettes.kt`](../app/src/main/java/com/maisha/game/ui/theme/IllustrationPalettes.kt).
  - Typography: `Fredoka` (`res/font/fredoka.ttf`, SIL OFL 1.1) with tabular numerals (`tnum`), `TabularFigures` monospace (`tnum`), plus platform `FontFamily.Serif` (`0 B`) on engraved epitaphs & documentary chapter titles ([`FONT_LICENSES.md`](FONT_LICENSES.md)).
- **Material System & 14 Domain Contexts ([`UI_KIT.md`](UI_KIT.md)):**
  - `MaishaSurface` (`PAPER`, `ENAMEL`, `GLASS`, `METAL`, `STONE`, `CLOTH`) computes OKLab tonal ramps, 1dp inner top specular highlights, layered outer shadows, and 12 vector `MaishaPatterns` cached in `SurfaceAssetCache` (automatically collapsing to solid single-pass fills on `PerformanceTier.LOW`).
  - `MaishaContext` themes all sheets and banners across `14` realms (`HEALTH`, `CAREER`, `FINANCE`, `ROMANCE`, `CRIME`, `PRISON`, `EDUCATION`, `LEISURE`, `POLITICS`, `BUSINESS`, `FAME`, `FAMILY`, `RELOCATION`, `LEGACY`), rendered by 3-layer parallax `ContextHeaderBanner`s inside `SheetScaffold` with `PredictiveBackHandler` and detent haptic ticks.
- **Procedural Canvas Illustration Library, Mascot `Jua` & Navigation Chrome:**
  - **Procedural Avatar (`ProceduralAvatarPortrait.kt`):** Offline Canvas portrait compositor (`AvatarBitmapCache` LRU for lists, live draw for hero) enforcing hard `<14` age gating on facial hair and adult reading eyewear.
  - **30-Setting `StorySceneComposer` & 40+ `AssetVectorLibrary`:** Era/weather/country-graded full-screen event scenes (`EventDialogStyled` with scrim, no blur, result zoom) and 56/120/220dp LoD homes/vehicles/aircraft + `MyPlaceDioramaCard`.
  - **Memorial, Creation & People/Career v2 (`DetailPassVisuals.kt`, `PeopleAndCareerVisuals.kt`, `FamilyTreeCanvas.kt`):** Dusk tombstones with age/cause props, growing moss, embossed `EngravedStoneText` (`clearAndSetSemantics` on bevel layer), birth cards w/ flippable trait cards, sepia Polaroid slots w/ black mourning ribbons, 6-gen Bezier vine family trees w/ minimap, dual-ring bond frames, dating compatibility plates, and S-bend `CareerSixRankRoad` + `SalarySparkline`.
  - **Mascot `Jua` (`JuaMascot.kt`) & 20 `DesignedStateScene`s:** 6-pose `graphicsLayer`-rigged sunbird for coach marks, empty/error states, non-blocking offline notices, streaks, and `AdFreeThankYouBanner` — **suppressed during sad/health/crime/death events and `INCARCERATED` locks**; zero bare `CircularProgressIndicator`s remain.
  - **Navigation Chrome & Predictive Back (`BottomNav.kt`, `LeftNavRail.kt`, `LifeTopBar`, `NavAnimations.kt`):** Sliding spring dock blob, outline-to-filled duotone tab icon morphing, badge ring pop, `PathMeasure` segmented **Year Ring** around `CenterAgeUpTrigger` driven by `yearQuestProgress` & `Person.interactedTypesThisYear`, frosted `GLASS` Top Bar with coin gain sparkles & scroll elevation, `android:enableOnBackInvokedCallback="true"`, and Compose `PredictiveBackHandler` for sheets and routes.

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
11. **Deep Gameplay Expansion & 11-Locale Release Readiness (`ec5c51e`–`v1.1.0`):**
    - `ScenarioPreset`s on creation, Night School GED & 5 `TradeCertificate`s, 5 `CareerLicense` exams, Revolving Credit Line & Bankruptcy, Multi-Asset `PortfolioAllocation`, Pretrial Bail & 4 `TrialDefenseStrategy` options, 4x4 Tactical Prison Break Grid, Business Family Hiring, and `v1.1.0` (`versionCode 4`) additions: 75k-life balance harness ([`BALANCE_REPORT.md`](BALANCE_REPORT.md)), Wave 5 expansion (`1,432` events across `37` packs), `AudioDirector` (`7` stage ambient beds + calm layer + `29` SFX = `37` CC0 `.ogg` files in `res/raw/`, [`AUDIO_LICENSES.md`](AUDIO_LICENSES.md)), **11 locales** (`en`, `sw`, `fr`, `pt`, `es`, `hi`, `ar` RTL, `de`, `id`/`in`, `ja`, `fil`) w/ per-script typography (`Type.kt`), dedicated `plurals.xml`, `FormatUtils`, and `events_sw/` starter overlays, `Simu` in-world phone hub (`age >= 12`, Feature Phone vs Smartphone eras, 6 integrated apps), and Play release compliance (`PlayReviewManager`, Unity Ads privacy consent/under-age flags, `FeedbackReportExporter`, [`DATA_SAFETY.md`](DATA_SAFETY.md), [`CONTENT_DISCLOSURE.md`](CONTENT_DISCLOSURE.md), [`STORE_LISTING.md`](STORE_LISTING.md), and `targetSdk 36`).

---

## 6. Standing Rules for AI Assistants (Claude & Gemini)

Read first in every session: [`CLAUDE.md`](../CLAUDE.md), `docs/GEMINI.md`, [`docs/GAME_OVERVIEW.md`](GAME_OVERVIEW.md), [`docs/EVENTS_SYSTEM.md`](EVENTS_SYSTEM.md). If docs and code disagree, the code is the truth: report the mismatch.

1. **Pure Domain Engines:** Keep `app/src/main/java/com/maisha/game/domain/` pure Kotlin (no `android.*`, Compose, or Room imports).
2. **StateFlow-Only UI:** UI reads `StateFlow` from Hilt ViewModels; Composables never mutate engine models directly.
3. **Strings & Localization:** Put all user-facing copy in `res/values/strings.xml` (no hardcoded strings). List new string keys at task end; do not run `scripts/backfill_translations.py` unless requested.
4. **Country Neutrality:** Never default to Kenya. Use `CountryCatalog`, `EconomyScaler`, and `{placeholders}`. Use `restrictedToCountry` only for genuinely local content with a `_world` fallback twin.
5. **Persistence:** New `Character` fields need serialization-safe defaults and Room migrations if columns are added; never break existing saves.
6. **Event Registration:** Wire new event JSON files in both `EventRepository.loadAllFromAssets` and `GlobalContentCoverageTest.eventAssetPaths`.
7. **Semantic Color Tokens Only (`docs/DESIGN_TOKENS.md`):** Use `MaishaTheme.colors` / `MaishaKitTheme.tokens` in `@Composable` UI and keep all `Color(0x...)` literals inside `ui/theme/` (`ContrastAndTokenAuditTest` enforces zero legacy aliases and `>= 4.5:1` WCAG AA contrast in Light and Dark).
8. **Bottom Sheet Scrolling:** Never put `LazyColumn` inside a `ModalBottomSheet` without bounded height; use `Column` + `verticalScroll`.
9. **No Emoji in UI Chrome:** Use `AppIcons`, `MaishaIcon`, or `CountryFlag`.
10. **Stage & Prison Gating:** Run `StageGatingUiTest` before and after touching tab/card visibility.
11. **Responsive & Accessibility:** Support `360dp` width, font scale `1.3` and up to `2.0x` via **Settings > Appearance > Text size**, Light & Dark `MaishaKitTheme` tokens, full Arabic RTL (`supportsRtl`, `values-ar`, `LocalLayoutDirection = Rtl`, mirrored directional UI) & per-script typography across 11 locales, `40%` longer text (pseudo-localised in debug), deuteranopia-safe non-color cues, TalkBack condition/feed semantics, Switch Access focus traversal (`kitSwitchFocusTarget`), separate **Music** / **Effects** / **Haptic intensity** sliders, **Settings > Content comfort** opt-outs, `StoryScene` `Need support?` link (`findahelpline.com` — see [`CONTENT_SAFETY.md`](CONTENT_SAFETY.md)), and `48dp` minimum touch targets.
12. **Zero Raster Art & APK Budgets:** Keep all new visuals procedural Canvas / `ImageVector` with zero new raster images; record `app-release.apk` deltas (`<= +2 MB` Phase 3 budget, currently `+218,309 B` at `10,274,852 B`) in [`RICHNESS_BEFORE_AFTER.md`](RICHNESS_BEFORE_AFTER.md).
13. **Mascot `Jua` Editorial Rule:** Use `JuaMascot` for onboarding/coach marks, `DesignedEmptyState`, streaks, offline notices, and ad-free banners; **never render Jua** during `HEALTH`/`CRIME`/sad/death events or `INCARCERATED` locks.
13. **Extend Existing Systems:** Read code before writing; keep diffs focused; zero stubs, TODOs, lorem ipsum, or dead buttons.
14. **Verification:** Run `.\gradlew.bat assembleDebug` and `.\gradlew.bat testDebugUnitTest` on every change; never delete or weaken tests. For UI work, render & visually inspect results before finishing.
15. **Git, Privacy & Closeout:** Update `docs/PRIVACY_POLICY.md` and flag Play Data Safety impact on any new SDK/permission/network call/data collection. Never commit, push, or change git config unless explicitly asked by the user. Close every task with: files changed, manual verification steps, new string keys, and known gaps, keeping `CLAUDE.md`, `docs/GEMINI.md`, and `docs/` synced.

---

## 7. RICHNESS BAR

A screen or sheet is **not finished** unless it satisfies all six richness criteria:

1. **Illustrated or Procedural Graphic:** At least one bespoke vector or Canvas visual beyond basic UI icons (scene backdrop, diorama, procedural pattern, avatar layer, or layered medal).
2. **Physical Depth:** Tonal surface ramps/gradients, a subtle `1dp` inner top highlight, and layered shadows (`MaishaSurface`) instead of flat uniform rectangles.
3. **Three Clear Type Levels:** Distinct display numeral/title, section/card header, and supporting body/label hierarchy using tabular figures (`tnum`) on changing numbers.
4. **Designed States:** Custom illustrated or patterned empty, locked, loading (shimmer skeleton — never bare `CircularProgressIndicator`), and error states.
5. **Purposeful Motion:** At least one meaningful animation (scroll parallax, breathing/blink, reveal flip, liquid gauge wave, count-up, shine sweep, or spring transition) with a clean static fallback.
6. **Domain Context Accent:** A recognizable domain colour ramp, surface pattern, and header artwork (`MaishaContext`) signaling immediately which realm of life the player is viewing.

---

## 8. GUARDRAILS (Phase 3 Visual Enrichment)

Apply all guardrails strictly on every UI enrichment task (`Prompts 28–43`):

1. **Vector & Procedural Only:** All new art, textures, icons, patterns, and illustrations must be pure Jetpack Compose vector / Canvas / `ImageVector` drawing. **Zero new raster art assets (`png`/`webp`/`jpg`) and zero third-party image libraries.** Any display font added (e.g., for Tombstone/Creation headers) must be **OFL-licensed**, **Latin-subsetted (`<= 80 KB`)**, and documented in [`docs/FONT_LICENSES.md`](FONT_LICENSES.md).
2. **Low-Tier & Reduce Motion Fallbacks:** Every animated, grain, pattern, shimmer, or multi-layer backdrop effect **must** degrade cleanly to a static, GPU-cheap fallback on `PerformanceTier.LOW` (`LocalPerformanceTier == PerformanceTier.LOW`) and when `LocalReducedMotion.current == true`. Zero object allocations inside active `DrawScope` hot loops.
3. **Pixel-Sampled Contrast Gate (`>= 4.5:1`):** Every text label placed over a gradient, surface grain, translucent card, or Canvas vector pattern must keep at least **`4.5:1` WCAG AA contrast** against the actual rendered background pixels (verified automatically by pixel-sampling harness tests, not just theoretical color token math).
4. **Strict APK Size Budgets:** Measure and report the APK size delta on every enrichment prompt against the Phase 3 baseline (`app-debug.apk = 27,316,724 B`; total Phase 3 increase must stay well under `+2 MB`).
5. **Culturally Respectful Generic Motifs:** Country patterns and motifs must use **abstract generic geometry only** (waves, lattices, paper bunting, weave bands, contour lines, hexagonal/diamond tile grids). **Never** include religious/sacred symbols, national flags/coats of arms outside `CountryFlag`, or ethnic stereotypes. Record cultural/architectural/flora assumptions explicitly for native reviewer inspection.
6. **Age & Stage Gating Integrity:** Preserve every avatar age rule (under-14 minors must never receive facial hair or adult eyeglasses) and every life-stage / incarceration visibility gate (`StageGatingUiTest` stays green throughout).

---

## 9. CAREER RULES (Phase 4 — Career 2.0)

Apply all rules strictly on every Career 2.0 task (`Prompts 45–61`):

1. **Data-Driven Career JSON:** All new industries, career paths, branched roles, country work profiles, and profession flavor definitions live under `app/src/main/assets/data/careers/` (and new career events under `app/src/main/assets/data/events/`). Every catalog and event pack must be registered cleanly and verified by `GlobalContentCoverageTest` across all 15 supported countries plus neutral `"XX"`.
2. **Pure-Kotlin Domain Engines:** Keep every new/updated career domain file in `app/src/main/java/com/maisha/game/domain/` 100% pure Kotlin (`no android.*`, Compose, or Room imports). JSON asset loading lives in `data/` behind clean repository/catalog interfaces so unit and balance tests run purely in Kotlin/JVM without Robolectric.
3. **Deterministic Randomness (`GameRandom`):** Route all career RNG rolls (hiring, interview panels, employer culture/health shifts, performance review calibration, market fluctuations, JobMode decks, downsizing, separation/severance events) through `GameRandom.forCharacter(character)` and `GameRandom.stamp(...)` — never `kotlin.random.Random.Default` inside production career logic.
4. **Schema 2.0 Narrative Conditions:** Author new career events and story arcs using Schema 2.0 (`requires`, `requires_event`, `outcomes`, `visibleOdds`, `schedules`, `target`, `karmaEffect`, `skillXp`, `relationshipEffect`) checked by `EventContentLintTest` (`./gradlew.bat lintEvents`) and `ContentSafetyCatalog`.
5. **World Modifiers (`WorldEngine` / `WorldModifierProvider`):** Consume macro economic, inflation, aging-skill, and sector hiring/demand effects exclusively through the read-only `WorldModifierProvider.modifiersFor(character)` adapter (respecting the neutral fallback when `worldEnabled == false`).
6. **Country-Neutral Economy (`EconomyScaler`):** All salaries, salary bands, stipends, bonuses, equity buyouts, exam/course fees, severance formulas, unemployment stipends, and freelance retainers **must** scale through `EconomyScaler` using Kenya baseline units (with `"XX"` neutral US-scale baseline `0.25`) — never hardcode country currencies, Kenya defaults, or localized dollar values.
7. **Lossless Persistence & Save Compatibility:** Every new persisted field added to `CareerState`, `Job`, `WorkplacePerson`, `Employer`, `Contract`, `CompetencyState`, `YearPlan`, `MarketState`, `JobModeState`, `SelfEmploymentState`, or `CareerHistory` must carry deserialization-safe defaults in `kotlinx.serialization`, maintain `.maisha` portable JSON compatibility (`MaishaSaveCodec`), increment `MaishaDatabase` version with explicit non-destructive SQL `Migration(n, n+1)` entries in `DatabaseMigrations.kt` whenever `CharacterEntity` columns change, and pass pre-Prompt-45 old-save migration + round-trip serialization assertions in `PersistenceHardeningTest`.
8. **UI Kit, Richness Bar & Stage/Prison Gating:** Every new career card, board, hub, and bottom sheet must use `MaishaKitTheme.tokens` (`LedgeCard`, `LedgeButton`, `StatusPill`, `TagChip`, `SheetScaffold`/`SheetScaffoldContent`), satisfy all 6 criteria of the **RICHNESS BAR** (`Section 7`), render zero raw `Color(0x...)` outside `ui/theme/` and zero raw Unicode emoji, degrade cleanly for `PerformanceTier.LOW` / `LocalReducedMotion`, pass `360dp` Light/Dark and `1.3x–2.0x` font scaling, and keep `StageGatingUiTest` (`military >= 18`, `licence >= 21`, `part-time >= 16`, `side hustles >= 14`, anti-farming locks, incarceration suspension) green at every step.
