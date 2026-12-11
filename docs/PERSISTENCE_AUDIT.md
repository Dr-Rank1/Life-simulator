# Maisha Persistence Audit (`docs/PERSISTENCE_AUDIT.md`)

> **Baseline Audited:** `MaishaDatabase` v28 (`f1f6b9a`)  
> **Target Remediation:** `MaishaDatabase` v29 (`Migration(28, 29)`, `exportSchema = true`, rolling backups, debounced transactional autosave, Play Games conflict chooser, SAF `.maisha` export/import).

---

## 1. Executive Summary

An exhaustive field-by-field audit of [`Character`](../app/src/main/java/com/maisha/game/data/model/Character.kt), `SavedGame`, and every nested `@Serializable` model against [`CharacterEntity`](../app/src/main/java/com/maisha/game/data/local/CharacterEntity.kt), `CharacterRepository.toEntity`, and [`CharacterSaveMapper.toSavedGame`](../app/src/main/java/com/maisha/game/data/local/CharacterSaveMapper.kt) confirmed **4 entire top-level `Character` sub-states were silently dropped on every save/load cycle in v28**:

1. **`Character.economicState` (`EconomicState`)** — macro climate (`BOOM`, `STEADY`, `INFLATION_SURGE`, `RECESSION`) and `marketModifier`.
2. **`Character.doubleLife` (`DoubleLifeState`)** — clandestine `activeSecret` (`SecretIdentity` + `SecretConfrontation`), `exposedHistory`, `alibisPlantedTotal`, and `successfulBluffs`.
3. **`Character.socialEcosystem` (`SocialEcosystemState`)** — `communityStandingScore`, `familyHeritage`, `activeFeuds`, `activeAlliances`, `socialActionDoneThisYear`, `neighborhoodFavorsRemaining`, and `pastAncestralVictories`.
4. **`Character.finance` (`PersonalFinanceState`)** — `creditScore`, `juniorTrustBalance`, `onTimePaymentStreak`, `missedPaymentsCount`, `lastCashFlow`, `countryInstrumentBalance`, `countryInstrumentId`, `mobileOverdraftUsed`, `lifetimeRemittancesSent`, `portfolioAllocation`, `portfolioReturnHistory`, `creditLineBalance`, `yearsSinceBankruptcy`, and `totalCreditInterestPaid`.

Additionally, the audit checked all explicitly flagged fields (`consequenceFlags`, `triggeredEventIds`, `pets`, `bucketList`, `skills`, `interactedTypesThisYear`, and recent `ec5c51e` additions) plus storage-lifecycle hardening gaps (debouncing, `onStop` flush, rolling backups, cloud save conflicts, and `.maisha` export/import).

---

## 2. Complete `Character` Field Audit (v28 Baseline vs. v29 Fix)

| # | `Character` / `SavedGame` Field | Type | v28 Column / Storage | v28 Round-Trip Status | Notes & v29 Resolution |
|---|---|---|---|---|---|
| 1 | `name` | `String` | `name` | Exact | Non-null column |
| 2 | `age` | `Int` | `age` | Exact | — |
| 3 | `gender` | `Gender` | `gender` (`String`) | Exact | Unknown enum marks row `Corrupted` |
| 4 | `stats` | `Stats` | `health`, `happiness`, `smarts`, `looks`, `money`, `karma` | Clamped (`karma`) | `karma` clamped `0..100` in `toSavedGame`; other 5 stats exact |
| 5 | `birthYear` | `Int` | `birthYear` | Exact | — |
| 6 | `alive` | `Boolean` | `alive` | Exact | — |
| 7 | `countryCode` | `String` | `countryCode` | Exact | — |
| 8 | `birthCountryCode` | `String` | `birthCountryCode` | Exact | — |
| 9 | `secondaryCountryCode` | `String?` | `secondaryCountryCode` | Exact | — |
| 10 | `citizenships` | `List<String>` | `citizenshipsJson` | Normalized | `toEntity` writes `passportsHeld()` (`[]` -> `[birthCountryCode]`, distinct); `toSavedGame` applies `.ifEmpty { listOf(birthCountryCode) }` |
| 11 | `currentVisa` | `VisaType?` | `currentVisa` (`String?`) | Safe fallback | Unknown string maps to `null` |
| 12 | `visaYearsRemaining` | `Int` | `visaYearsRemaining` | Floored (`>= 0`) | `coerceAtLeast(0)` in `toSavedGame` |
| 13 | `hasDrivingLicense` | `Boolean` | `hasDrivingLicense` | Exact | — |
| 14 | `will` | `Map<String, Int>?` | `willJson` | Normalized | `emptyMap()` becomes `null` via `.takeIf { it.isNotEmpty() }` |
| 15 | `relocationCount` | `Int` | `relocationCount` | Exact | — |
| 16 | `yearsInCurrentCountry` | `Int` | `yearsInCurrentCountry` | Exact | — |
| 17 | `lastRelocationAge` | `Int?` | `lastRelocationAge` | Exact | — |
| 18 | `lastHolidayAge` | `Int?` | `lastHolidayAge` | Exact | — |
| 19 | `relocationHistory` | `List<String>` | `relocationHistoryJson` | Exact | `safeDeserialize` fallback to `emptyList()` |
| 20 | `ancestryHistory` | `List<AncestryEntry>` | `ancestryHistoryJson` | Bounded (`<= 25`) | `AncestryHistoryCap.trim` keeps earliest 25 generations on save |
| 21 | `avatarConfig` | `AvatarConfig` | `avatarConfigJson` | Exact | All 9 avatar fields serialized |
| 22 | `eventLog` | `List<String>` | `eventLogJson` | Bounded (`<= 150`) | `EventLogCap.trim` caps to 150 entries (always keeping `::DEATH:` markers) |
| 23 | `family` | `List<Person>` | `familyJson` | Bounded (`milestones <= 25`) | `RelationshipMilestoneCap.trimFamily` keeps last 25 milestones/person; all other fields incl. `interactedTypesThisYear` round-trip |
| 24 | `education` | `EducationState` | `educationJson` | Exact | All 41 fields incl. `consequenceFlags`, `tradeCertificates`, `nightSchoolAttendedThisYear`, `schoolPeople`, `pendingExams` |
| 25 | `career` | `CareerState` | `careerJson` | Exact | All 30 fields incl. `acquiredLicenses`, `licenseExamAttemptedThisYear`, `workplaceRoster`, `onPip`, `currentJob` |
| 26 | `assets` | `List<Asset>` | `assetsJson` | Exact | All 16 `Asset` fields incl. `mortgageBalance`, `annualMortgagePayment`, `servicedThisYear`, `isRentedOut`, `renovationLevel` |
| 27 | `pets` | `List<Pet>` | `petsJson` | Exact | All 8 `Pet` fields (`id`, `name`, `species`, `age`, `health`, `relationshipLevel`, `playedThisYear`, `caredThisYear`) |
| 28 | `criminalRecord` | `CriminalRecord` | `criminalRecordJson` | Exact | All 21 fields incl. `bailPosted`, `inmateRivalryHeat`, `prisonGang`, `casedTarget` |
| 29 | `activeConditions` | `List<HealthCondition>` | `healthConditionsJson` | Exact | All 6 fields incl. `yearsUntreated`, `isChronic` |
| 30 | `generationNumber` | `Int` | `generationNumber` | Exact | — |
| **31** | **`economicState`** | **`EconomicState`** | **NONE in v28 -> `economicStateJson` in v29** | **LOST in v28** | **Fixed in v29** via `economicStateJson` (`Migration(28, 29)` default `'{}'`) + `safeDeserialize` |
| 32 | `investmentPortfolioValue` | `Int` | `investmentPortfolioValue` | Floored (`>= 0`) | `coerceAtLeast(0)` in `toSavedGame` |
| 33 | `lastPortfolioReturnPercent` | `Int` | `lastPortfolioReturnPercent` | Exact | — |
| 34 | `savingsBalance` | `Int` | `savingsBalance` | Floored (`>= 0`) | `coerceAtLeast(0)` in `toSavedGame` |
| 35 | `lastSavingsInterestPercent` | `Int` | `lastSavingsInterestPercent` | Exact | — |
| 36 | `lifestyle` | `LifestyleState` | `lifestyleJson` | Exact | All 7 fields (`livingStandard`, `portfolioStrategy`, subscriptions, `socializedThisYear`) |
| 37 | `socialMedia` | `SocialMediaState` | `socialMediaJson` | Exact | All 13 fields (`fameTier`, `reputation`, `creatorBurnout`, `activeBrandDeal`, yearly flags, `dramaActive`) |
| 38 | `skills` | `List<SkillProgress>` | `skillsJson` | Exact | `type`, `level` |
| 39 | `businesses` | `List<Business>` | `businessesJson` | Exact | All 12 fields incl. `stage`, `annualBurn`, `equityShare`, `familyEmployeeIds` |
| 40 | `politics` | `PoliticalState` | `politicsJson` | Exact | All 12 fields incl. `currentOffice`, `campaignActiveFor`, `campaignAgenda`, `scandalHeat` |
| 41 | `activeYearQuests` | `List<YearQuest>` | `activeYearQuestsJson` | Exact | All 6 `YearQuest` fields |
| 42 | `questYearStreak` | `Int` | `questYearStreak` | Floored (`>= 0`) | `coerceAtLeast(0)` in `toSavedGame` |
| 43 | `questsCompletedThisYear` | `Int` | `questsCompletedThisYear` | Floored (`>= 0`) | `coerceAtLeast(0)` in `toSavedGame` |
| 44 | `unlockedMilestoneIds` | `List<String>` | `unlockedMilestoneIdsJson` | Exact | — |
| 45 | `bucketList` | `List<BucketGoal>` | `bucketListJson` | Exact | `id`, `kind`, `templateId`, `targetValue`, `commitmentPaid`, `completed` |
| 46 | `skillShowcaseDoneThisYear` | `Boolean` | `skillShowcaseDoneThisYear` | Exact | — |
| **47** | **`doubleLife`** | **`DoubleLifeState`** | **NONE in v28 -> `doubleLifeJson` in v29** | **LOST in v28** | **Fixed in v29** via `doubleLifeJson` (`Migration(28, 29)` default `'{}'`) + `safeDeserialize` |
| **48** | **`socialEcosystem`** | **`SocialEcosystemState`** | **NONE in v28 -> `socialEcosystemJson` in v29** | **LOST in v28** | **Fixed in v29** via `socialEcosystemJson` (`Migration(28, 29)` default `'{}'`) + `safeDeserialize` |
| **49** | **`finance`** | **`PersonalFinanceState`** | **NONE in v28 -> `financeJson` in v29** | **LOST in v28** | **Fixed in v29** via `financeJson` (`Migration(28, 29)` default `'{}'`) + `safeDeserialize` |
| 50 | `SavedGame.triggeredEventIds` | `Set<String>` | `triggeredEventIdsJson` | Exact | Persisted per slot as JSON list -> `Set<String>` |

---

## 3. Nested Types Verification

All nested types referenced inside `Character` were verified for `@Serializable` annotations, field coverage, and backwards-compatible defaults:

- **`Stats`**: All 6 numeric fields (`health`, `happiness`, `smarts`, `looks`, `money`, `karma`) map to scalar columns on `CharacterEntity`.
- **`EducationState`** (persisted via `educationJson`):
  - Specifically verified `consequenceFlags: Set<String>` (`Character.hasConsequenceFlag`/`addConsequenceFlag`/`removeConsequenceFlag` mutate `education.consequenceFlags`).
  - Recently added `tradeCertificates: Set<TradeCertificate>`, `nightSchoolAttendedThisYear: Boolean`, `schoolPeople: List<SchoolPerson>` (including `traits`, `secret`, `status`, `secretRevealed`, `clique`, `interactedThisYear`), `pendingExams: List<ExamSchedule>`, `childhoodAptitude`, `aptitudeScore`, `schoolClique`, `cliqueStanding`, `parentalTrust`, `curfewHour`.
- **`CareerState`** (persisted via `careerJson`):
  - `currentJob: Job?` (including `minFollowers`, `skillBypass`, `minSkillLevel`, `isMilitary`, `requiresDrivingLicense`, `requiredLicense`, `requiredTrade`), `acquiredLicenses: Set<CareerLicense>`, `licenseExamAttemptedThisYear`, `workplaceRoster: List<WorkplacePerson>`, `onPip`, `pipDeliverableCompletedThisYear`, `pipAppealedThisYear`.
- **`Person` inside `Character.family`** (persisted via `familyJson`):
  - Specifically verified `interactedTypesThisYear: List<String>` — `@Serializable` field on `Person`, preserved intact.
  - `milestones: List<RelationshipMilestone>` — preserved up to `RelationshipMilestoneCap.MAX_ENTRIES = 25` per person.
  - `socialBond: SocialBondType` and `feudFamilyName: String?` — preserved intact; however without `socialEcosystemJson` (v28), the corresponding `FamilyFeud`/`FamilyAlliance` objects on `Character.socialEcosystem` were lost.
- **`Pet` inside `Character.pets`** (persisted via `petsJson`): All fields round-trip intact.
- **`BucketGoal` inside `Character.bucketList`** (persisted via `bucketListJson`): All fields round-trip intact.
- **`SkillProgress` inside `Character.skills`** (persisted via `skillsJson`): All fields (`type`, `level`) round-trip intact.
- **`PersonalFinanceState`** (now persisted via `financeJson`):
  - `creditScore` (default `650`), `juniorTrustBalance`, `onTimePaymentStreak`, `missedPaymentsCount`, `lastCashFlow: AnnualCashFlow` (all 21 ledger fields), `countryInstrumentBalance`, `countryInstrumentId`, `mobileOverdraftUsed`, `lifetimeRemittancesSent`, `portfolioAllocation: PortfolioAllocation`, `portfolioReturnHistory`, `creditLineBalance`, `yearsSinceBankruptcy`, `totalCreditInterestPaid`.
  - Note: Prior to v29, `CharacterSaveMapper.toSlotSummary` also omitted `juniorTrustBalance`, `countryInstrumentBalance`, `mobileOverdraftUsed`, `creditLineBalance`, `studentLoanBalance`, and `mortgageBalance` because `finance` wasn't loaded; v29 unifies slot net-worth calculation with `FinanceEngine.calculateNetWorth`.
- **`DoubleLifeState`** (now persisted via `doubleLifeJson`):
  - `activeSecret: SecretIdentity?` (including nested `pendingConfrontation: SecretConfrontation?`), `exposedHistory: List<ExposedSecretRecord>`, `alibisPlantedTotal`, `successfulBluffs`.
- **`SocialEcosystemState`** (now persisted via `socialEcosystemJson`):
  - `communityStandingScore`, `familyHeritage`, `activeFeuds: List<FamilyFeud>`, `activeAlliances: List<FamilyAlliance>`, `socialActionDoneThisYear`, `neighborhoodFavorsRemaining`, `pastAncestralVictories`.
- **`EconomicState`** (now persisted via `economicStateJson`):
  - `climate: EconomicClimate` (`EconomicClimateSerializer` bridges legacy `NEUTRAL` -> `STEADY` and `BUST` -> `RECESSION`), `marketModifier: Float`.

---

## 4. Lifecycle, Recovery, Conflict & Portability Gaps Remediated in v29

1. **Missing `lastSavedAtMillis` metadata:** Added `lastSavedAtMillis: Long = 0L` column to `character_save` (`Migration(28, 29)`) so slot cards, exports, and cloud conflict choosers can display accurate last-played timestamps.
2. **Non-transactional writes & un-debounced UI taps:** Replaced uncoordinated direct saves with Room transactions (`inTransaction` / `@Transaction`) and `SlotAutosaveCoordinator` (debouncing rapid completed actions, flushing immediately on age-up / resolved events / `MainActivity.onStop` / `ProcessLifecycleOwner` `ON_STOP` / `ViewModel.onCleared`).
3. **No rolling last-known-good backup:** Added `character_save_backup` table (`CharacterBackupEntity`) in v29 storing the previous valid age-up snapshot (`MaishaSaveDocument` JSON) per slot, never overwritten by corrupted saves; `SlotPickerScreen` surfaces **Restore Backup** ahead of **Clear & Start Fresh** whenever a slot fails to load and has a valid backup.
4. **Play Games Cloud Save conflicts:** Wired `PlayGamesService` via `CloudSaveGateway` and added a non-destructive conflict chooser dialog (Device vs Cloud showing `name`, `age`, `country`, `netWorth`, and `lastPlayed`) whenever remote and local slot states differ.
5. **No single-slot export/import:** Added versioned `.maisha` JSON export and import (`MaishaSaveDocument` v1 + `MaishaSaveCodec`) via Android Storage Access Framework (`Settings > Data Management`), requiring zero storage permissions and validating schema/format before prompting to overwrite an occupied slot.

---

## 5. `MaishaDatabase` v30 Extension (`Migration(29, 30)`)

- Added `YearSnapshot(age, netWorth, cash, health, happiness, smarts)` (`YearSnapshot.kt`) recorded once per age-up (`GameEngine.finalizeYear`) onto `Character.yearSnapshots: List<YearSnapshot> = emptyList()`.
- Added `yearSnapshotsJson: String = "[]"` column to `CharacterEntity` (`Migration(29, 30)` in `DatabaseMigrations.kt`, exported schema [`30.json`](../app/schemas/com.maisha.game.data.local.MaishaDatabase/30.json)).
- `CharacterRepository` bounds serialized snapshots via `YearSnapshotCap.trim` (`MAX_ENTRIES = 120` unique ages), and `CharacterSaveMapper.toSavedGame` deserializes with per-column `safeDeserialize(..., default = emptyList())` fallback.
- Verified in `PersistenceHardeningTest`: `migration29To30_opensRealV29DatabaseAndLoadsWithEmptyYearSnapshotsDefault`, `yearSnapshotCap_keeps120MostRecentUniqueYearsAndPersistsRoundTrip`, corrupted `yearSnapshotsJson` resilience, and the updated `characterFieldsGuard`.

---

## 6. `MaishaDatabase` v31 Extension (`Migration(30, 31)`) — Event Schema 2.0 & Traits Foundation

- Added `Character.pendingEvents: List<PendingScheduledEvent> = emptyList()` (`pendingEventsJson: String = "[]"` column) to store delayed consequences (`eventId`, `triggerAge`, `sourceEventId`, `probability`, spoiler-free `hint`) queued by `choice.schedules` / `outcome.schedules` and consumed on age-up in `GameEngine`.
- Added `Character.traits: List<String> = emptyList()` (`traitsJson: String = "[]"` column) supporting Schema 2.0 `trait:<ID>` condition requirements and persisted across saves.
- Non-destructive `Migration(30, 31)` in `DatabaseMigrations.kt`, exported schema [`31.json`](../app/schemas/com.maisha.game.data.local.MaishaDatabase/31.json), per-column `safeDeserialize(..., default = emptyList())` fallback, and Robolectric `migration30To31_opensRealV30DatabaseAndLoadsWithEmptyPendingEventsAndTraitsDefault` + `characterFieldsGuard` round-trip coverage in `PersistenceHardeningTest`.

---

## 7. `MaishaDatabase` v32 Extension (`Migration(31, 32)`) — Deterministic `GameRandom`, NPC Traits & Passion Ladder

- Added `Character.rngSeed: Long = 0L` (`rngSeed INTEGER NOT NULL DEFAULT 0`) and `Character.rngDrawCount: Long = 0L` (`rngDrawCount INTEGER NOT NULL DEFAULT 0`) on `CharacterEntity` so every life's SplitMix64 `GameRandom` stream resumes seamlessly across force-stop / reload cycles.
- Added `Person.traits: List<String> = emptyList()` inside `familyJson` (safe default when absent on pre-v32 JSON payloads) so NPCs retain rolled personality traits across reloads.
- Added `EducationState.passionPracticedThisYear: Boolean = false` inside `educationJson` and unified `ChildhoodAptitude` + `aptitudeScore` into the lifelong `Passion` / `PassionTier` mastery ladder (`UNEXPLORED` -> `SPARK` -> `HOBBY` -> `DEDICATED` -> `VIRTUOSO` -> `MASTER`).
- Non-destructive `Migration(31, 32)` in `DatabaseMigrations.kt`, exported schema [`32.json`](../app/schemas/com.maisha.game.data.local.MaishaDatabase/32.json), and Robolectric `migration31To32_opensRealV31DatabaseAndLoadsWithSafeRngDefaults` + `characterFieldsGuard` round-trip coverage in `PersistenceHardeningTest`.

---

## 8. `MaishaDatabase` v33 Extension (`Migration(32, 33)`) — `WorldEngine` Calendar & Headlines

- Added `Character.worldState: WorldState = WorldState()` (`worldStateJson TEXT NOT NULL DEFAULT '{}'` on `CharacterEntity`), storing `enabled`, `eraPreset` (`BORN_1990`, `TODAY`, `NEAR_FUTURE`), `activeEraTitleKey`, `activeEventIds`, clamped `WorldModifiers`, and `recentHeadlines` (capped at `WorldStateCap.MAX_HEADLINES = 6` on write).
- Safe `safeDeserialize` fallback in `CharacterSaveMapper.toSavedGame` preserves existing v32 rows seamlessly with default neutral `WorldState()`.
- Non-destructive `Migration(32, 33)` in `DatabaseMigrations.kt`, exported schema [`33.json`](../app/schemas/com.maisha.game.data.local.MaishaDatabase/33.json), and Robolectric `migration32To33_opensRealV32DatabaseAndLoadsWithDefaultWorldState` + `characterFieldsGuard` round-trip coverage in `PersistenceHardeningTest`.

---

## 9. `MaishaDatabase` v34 Extension (`Migration(33, 34)`) — Family Legacy Estate, Heirlooms, Business Lineage & Perks

- Added `Character.activeFamilyPerkIds: List<String> = emptyList()` (`activeFamilyPerkIdsJson TEXT NOT NULL DEFAULT '[]'` on `CharacterEntity`), storing up to 3 equipped `FamilyPerkCatalog` perk IDs carried into new lives and heir continuations.
- Extended existing `@Serializable` models with backwards-compatible defaults (so all pre-v34 JSON payloads deserialize cleanly):
  - `Asset` (21 constructor fields in `assetsJson`): added `catalogId: String? = null`, `generationAcquired: Int = 1`, `isFamilyEstate: Boolean = false`, `familyHistoryNote: String = ""`, and `provenance: List<ProvenanceEntry> = emptyList()` (`ProvenanceCap.MAX_ENTRIES = 20`) plus `AssetType.LAND`.
  - `Business` (16 constructor fields in `businessesJson`): added `founderName: String = ""`, `founderGeneration: Int = 1`, and `lineageHistory: List<String> = emptyList()`.
  - `AncestryEntry` (16 constructor fields in `ancestryHistoryJson`): added `birthYear`, `deathYear`, `peakNetWorth`, `finalNetWorth`, `childrenCount`, `headlineOccupation`, `dominantTraits`, `ribbonName`, `heirloomsHeldCount`, and `estateAssetsHeldCount`.
- Persistent DataStore state in `MetaBonusRepository.LegacyPerksSnapshot`: stores cumulative Legacy Points (`legacy_points`), unlocked perk IDs (`unlocked_family_perks`), and equipped active perk IDs (`active_family_perks`, capped at `3`).
- Non-destructive `Migration(33, 34)` in `DatabaseMigrations.kt`, exported schema [`34.json`](../app/schemas/com.maisha.game.data.local.MaishaDatabase/34.json), per-column `safeDeserialize(..., default = emptyList())` fallback in `CharacterSaveMapper.toSavedGame`, Robolectric `migration33To34_opensRealV33DatabaseAndLoadsWithEmptyActiveFamilyPerksDefault`, corrupt `activeFamilyPerkIdsJson` resilience, `characterFieldsGuard`, and 4-generation integration coverage in `LegacyDeepeningTest`.
