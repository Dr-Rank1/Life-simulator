# Maisha Phase 3 Visual Richness Audit (`docs/RICHNESS_AUDIT.md`)

> **Baseline Binary Size (Pre-Enrichment, Post-v1.1.0):**
> - `app-debug.apk`: **`27,316,724 B`** (`26.05 MB`)
> - `app-release.apk`: **`10,056,543 B`** (`9.59 MB`)
> **Audit Scope:** `307` rendered PNGs (`287` active existing screenshots under `app/build/screenshots/` excluding `before/` + `20` newly captured sheet/secondary-screen PNGs under `app/build/screenshots/richness_audit/` via [`RichnessAuditScreenshotTest.kt`](../app/src/test/java/com/maisha/game/ui/RichnessAuditScreenshotTest.kt)), plus static UI source inspection across `app/src/main/java/com/maisha/game/ui/`. Zero production UI code was modified in Prompt 28.

---

## 1. Richness Rubric Scoring Matrix (`1` = bare/flat -> `5` = illustrated/tactile/rich)

Dimensions: **Depth** · **Illustration** · **Colour** · **Typography** · **Iconography** · **Detail** · **State** · **Motion**

| Domain / Tab | Screen or Sheet | Depth | Illus | Colour | Type | Icons | Detail | State | Motion | Mean | Primary Evidence (`app/build/screenshots/...`) | Fixing Prompts |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|---|
| **Life Hub** | `LifeScreen` Hero & Feed | 3.0 | 3.0 | 3.5 | 3.5 | 3.0 | 2.5 | 3.0 | 3.5 | **3.13** | `life_redesign/after/after_adult_360dp_light_font13.png` | 29, 31, 33, 35, 41, 42 |
| **Life Hub** | `StoryScene` (`EventDialogStyled`) | 3.0 | 2.5 | 3.0 | 3.5 | 2.5 | 2.5 | 3.5 | 3.0 | **2.94** | `story_scene/story_crime_360dp_light_font13.png` | 29, 35, 36 |
| **Life Hub** | `CharacterDossierSheet` | 2.0 | 2.0 | 2.5 | 2.5 | 2.0 | 2.0 | 2.5 | 2.0 | **2.19** | `story_scene/schema20_dossier_loose_threads_light.png` | 29, 30, 32, 33, 35 |
| **Life Hub** | `WorldHeadlineDetailSheet` | 2.0 | 2.0 | 2.5 | 2.5 | 2.0 | 2.0 | 2.0 | 2.0 | **2.13** | `world_engine/05_headline_detail_sheet_light_360dp_130.png` | 29, 30, 35 |
| **Life Hub** | `SimuSheet` (Phone Hub) | 3.0 | 3.0 | 3.0 | 3.0 | 3.0 | 3.0 | 3.5 | 2.5 | **3.00** | `simu_home_smartphone_light_font13_360dp.png` | 29, 34, 35 |
| **Actions** | `ActionsScreen` Hub | 2.5 | 2.0 | 3.0 | 3.0 | 2.5 | 2.0 | 3.0 | 2.0 | **2.50** | `actions_redesign/actions_tab_adult_light_f13.png` | 29, 30, 35, 41 |
| **Actions** | `SkillsMasteryBoard` (`Grow & Master`) | 2.0 | 1.0 | 2.0 | 2.5 | 1.5 | 1.5 | 2.0 | 1.5 | **1.75** | `actions_redesign/sheet_skills_light_f13.png` | 29, 30, 33, 35 |
| **Actions** | `HealthWellnessHub` (`Doctor & Health`) | 2.0 | 1.5 | 2.5 | 2.5 | 2.0 | 2.0 | 2.5 | 1.5 | **2.06** | `actions_redesign/sheet_health_hub_light_f13.png` | 29, 30, 33, 35 |
| **Actions** | `RelocationBoard` & `RemittanceSheet` | 2.0 | 1.5 | 2.0 | 2.5 | 2.0 | 1.5 | 2.0 | 1.5 | **1.88** | `richness_audit/audit_remittance_light.png` | 29, 30, 35, 41 |
| **Actions** | `PhilanthropyGoalsSheet` | 2.0 | 1.0 | 2.0 | 2.5 | 2.0 | 1.5 | 2.0 | 1.5 | **1.81** | `richness_audit/audit_philanthropy_light.png` | 29, 30, 35 |
| **Actions** | `ActionConfirmSheetContent` / `Leisure` / `Crime` / `Prison` | 2.0 | 1.5 | 2.5 | 2.5 | 2.0 | 1.5 | 2.5 | 1.5 | **2.00** | `actions_redesign/sheet_confirm_odds_light_f13.png` | 29, 30, 35 |
| **Family** | `FamilyScreen` Empty / List Roster | 2.0 | 2.0 | 2.5 | 2.5 | 2.0 | 2.0 | 2.0 | 2.0 | **2.13** | `family_redesign/family_empty_light_f13.png` | 29, 30, 35, 40, 41 |
| **Family** | `FamilyTreeCanvas` | 2.0 | 2.5 | 2.5 | 2.5 | 2.0 | 2.0 | 2.5 | 2.0 | **2.25** | `family_redesign/family_tree_12_light_f13.png` | 29, 32, 40 |
| **Family** | `PersonDetailSheet` & `PetDetailSheet` | 2.0 | 2.0 | 2.5 | 2.5 | 2.0 | 2.0 | 2.0 | 2.0 | **2.13** | `family_redesign/person_detail_light_f13.png` · `richness_audit/audit_pet_detail_light.png` | 29, 30, 32, 33, 35, 40 |
| **Family** | `DatingMatchSheet` | 2.5 | 2.5 | 2.5 | 2.5 | 2.0 | 2.0 | 2.5 | 2.5 | **2.38** | `family_redesign/dating_match_light_f13.png` | 29, 30, 32, 40 |
| **Career** | `CareerScreen` (Student / Employed / Incarcerated) | 2.5 | 2.0 | 2.5 | 3.0 | 2.0 | 2.0 | 2.0 | 2.0 | **2.25** | `career_redesign/career_stage_employed_light_f13.png` · `career_stage_incarcerated_light_f13.png` | 29, 30, 33, 35, 37, 40, 41 |
| **Career** | `WorkplaceRosterSheet` | 2.0 | 2.0 | 2.0 | 2.5 | 2.0 | 1.5 | 2.0 | 1.5 | **1.94** | `career_redesign/career_org_chart_light_f13.png` | 29, 30, 32, 35, 40 |
| **Career** | `PoliticalCampaignBoard` & `FameSocialMediaBoard` | 2.0 | 1.5 | 2.0 | 2.0 | 2.0 | 1.5 | 2.0 | 1.5 | **1.81** | `richness_audit/audit_politics_light.png` · `audit_fame_social_light.png` | 29, 30, 33, 35 *(+ layout fix)* |
| **Assets** | `AssetsScreen` & `MyPlaceDioramaCard` | 2.5 | 2.5 | 3.0 | 3.0 | 2.0 | 2.5 | 2.5 | 2.0 | **2.50** | `assets_redesign/assets_homeowner_light_f13.png` | 29, 33, 34, 35, 37 |
| **Assets** | `CountryFinanceSheet` & `DynastyVaultStoreSheet` | 1.5 | 1.0 | 2.0 | 2.5 | 1.5 | 1.5 | 2.0 | 1.0 | **1.63** | `richness_audit/audit_country_finance_light.png` · `audit_dynasty_vault_light.png` | 29, 30, 33, 35 |
| **Assets** | `AssetsCharts` (`Line` / `Donut` / `Waterfall`) & `Shop` | 2.0 | 2.0 | 2.5 | 2.5 | 2.0 | 2.0 | 2.0 | 1.5 | **2.06** | `assets_redesign/assets_donut_waterfall_light_f13.png` · `assets_shop_affordability_light_f13.png` | 29, 34, 37 |
| **Legacy** | `AncestryScreen` (Hall of Generations) | 2.5 | 3.0 | 3.0 | 2.5 | 2.0 | 2.0 | 2.5 | 2.0 | **2.44** | `legacy_deepening/hall_6_gen_light_f13.png` | 29, 30, 35, 39 |
| **Legacy** | `WillEditorSheet` & `FamilyPerksSheet` | 2.0 | 1.5 | 2.0 | 2.5 | 2.0 | 1.5 | 2.0 | 1.5 | **1.88** | `legacy_deepening/will_editor_charity_tax_light_f13.png` | 29, 30, 34, 35 |
| **Summary** | `LifeSummaryScreen` (Tombstone Beat 1 + Curve + Share) | 2.5 | 2.5 | 2.5 | 3.0 | 2.0 | 2.0 | 2.5 | 2.5 | **2.44** | `prompt14_4yr_beat1_tombstone_light.png` | 29, 37, 38, 39 |
| **Progress** | `AchievementsScreen` & `CollectionsScreen` | 2.0 | 1.5 | 2.0 | 2.5 | 1.5 | 1.5 | 2.0 | 1.5 | **1.81** | `daily_collections/achievements_upgraded_light.png` · `collections_frames_light.png` | 29, 30, 32, 35, 38 |
| **Progress** | `WeeklyChallengeSheet` | 1.5 | 1.0 | 2.0 | 2.5 | 1.5 | 1.5 | 2.0 | 1.0 | **1.63** | `richness_audit/audit_weekly_challenge_light.png` | 29, 30, 35, 38 |
| **Moments** | 7 Skill `Moment`s (e.g. `ExamSprint`, `Haggle`, `DatingBanter`) | 1.5 | 1.5 | 2.0 | 2.5 | 2.0 | 1.5 | 2.0 | 2.5 | **1.94** | `moments/moment_exam_sprint_light.png` · `moment_haggle_light.png` | 29, 30, 35, 41 |
| **Flow / Meta** | `OnboardingScreen` & `CharacterCreationScreen` | 2.0 | 2.0 | 2.5 | 2.5 | 2.0 | 2.0 | 2.5 | 2.0 | **2.19** | `first_three_minutes/05_creation_birth_card_light.png` · `02_onboarding_country_light.png` | 29, 32, 35, 39, 41 |
| **Flow / Meta** | `StatsCustomizationScreen` & `AvatarPickerScreen` | 1.5 | 1.5 | 2.0 | 2.0 | 1.5 | 1.5 | 2.0 | 1.5 | **1.69** | `richness_audit/audit_stats_custom_light.png` · `audit_avatar_picker_light.png` | 29, 32, 33, 35 *(+ swatch wrap fix)* |
| **Flow / Meta** | `SlotPickerScreen` | 2.5 | 2.5 | 2.5 | 2.5 | 2.0 | 2.0 | 2.5 | 2.0 | **2.31** | `first_three_minutes/08_slot_picker_light.png` | 29, 32, 39, 41 |
| **Flow / Meta** | `SettingsScreen` | 1.5 | 1.0 | 1.5 | 2.0 | 2.0 | 1.5 | 2.0 | 1.5 | **1.63** | `first_three_minutes/10_settings_sections_light.png` | 29, 30, 35, 41, 42 |

---

## 2. Automated Flag Summary (Pixel & Static Code Scan)

1. **Flat Single-Color Area `> 60%` (Pillow pixel scan across `307` PNGs):**
   - `Moments`: `moment_exam_sprint` (`92.3%` `#FFFFFF`), `moment_dating_banter` (`89.8%`), `moment_haggle` (`85.6%`), `moment_business_pitch` (`77.2%`), `moment_heist_nerve` (`69.4%`), `moment_job_interview` (`64.9%`).
   - `Career` locked/empty state: `career_stage_incarcerated` (`75.2%` `#FBF8F3`/`#161412`).
   - `Settings`: `10_settings_sections` (`69.3%`), `10_settings_content_font20` (`75.0%`), `10_settings_appearance_font20` (`72.1%`).
   - `Actions` & Sheets: `sheet_skills` (`65.1%`), `sheet_confirm_odds` (`64.0%`), `actions_tab_inmate` (`63.7%` light / `63.4%` dark).
   - `Life Dossier` & `Legacy`: `schema20_dossier_loose_threads` (`62.8%`), `will_editor_charity_tax` (`61.1%`).
   - *(Test harness artifacts also flagged cleanly as expected isolates: `prompt15_celebration_*` 96.5–98.7%, `portrait_frames_showcase_*` 93.1%, `01_splash_*` 92.8%.)*
2. **Lists of 5+ Identically Built Rows / Cards:**
   - `AchievementsScreen` (`6` uniform outlined cards with identical briefcase icons in `achievements_upgraded_light.png`), `DynastyVaultStoreSheet` (`5` near-identical blue outlined `Card`s in `audit_dynasty_vault_light.png`), `ActionsScreen` & `SkillsMasteryBoard` (`>= 5` uniform bordered cards/rows), `SettingsScreen`, `RelocationBoard`, `WorldUiHelper`, `CareerScreen` job/stage lists, `AssetsScreen` shop/owned rows.
3. **Text-Only Cards & Generic Flat Borders:**
   - `StatsCustomizationScreen`, `CountryFinanceSheet` (`UK Individual Savings Account...`, `Annual Yield`, `Tax-Advantaged` flat boxes), `RemittanceSheet`, `WeeklyChallengeSheet` (`1 / 2 / 3` grey objective rows), `Legacy` records & `WillEditor` tax boxes, legacy `InsetCardContainer` / `ElevatedCard` / `OutlinedCard` usages across 18 UI files.
4. **Stats Shown Only as a Number or Linear Bar:**
   - `StatBar` / `LinearProgressIndicator` / `CircularProgressIndicator` in `HealthWellnessHub` (`Health 64%`, `Happy 72%`), `PersonDetailSheet` (`Relationship 84%`, `Temperament 28%`), `PetDetailSheet` (`Bond 84%`, `Health 88%`), `CareerScreen` (`Promotion Odds`, `Performance`, `Workplace stress`), `PoliticalCampaignBoard` (`Polling Support`), `FameSocialMediaBoard` (`Audience Trust`, `Creator Burnout`), `StatsCustomizationScreen` (`Budget` & stat sliders), `AchievementsScreen` & `CollectionsScreen` (`16 / 148 collected`).
5. **Default Material Components Without Theme Surface Styling:**
   - `AchievementsScreen`, `CollectionsScreen`, `DynastyVaultStoreSheet`, `FameSocialMediaBoard`, `PoliticalCampaignBoard`, `RemittanceSheet`, `WorkplaceRosterSheet`, `CareerScreen`, `AssetsScreen`, `SettingsScreen`, `SlotPickerScreen`, `CharacterCreationScreen`, `StatsCustomizationScreen`, `AvatarPickerScreen`, `OnboardingScreen`, `LifeSummaryScreen` (`Card`, `ElevatedCard`, `OutlinedCard`, `CircularProgressIndicator`, `LinearProgressIndicator`).
6. **Sheets With Zero Illustrated Header Art:**
   - `SheetScaffold` / `SheetScaffoldContent` (`SheetScaffold.kt`), `CountryFinanceSheet`, `RemittanceSheet`, `WeeklyChallengeSheet`, `DynastyVaultStoreSheet`, `HealthWellnessHub`, `SkillsMasteryBoard`, `LeisureLifestyleBoard`, `RelocationBoard`, `CrimeHeistBoard`, `PrisonYardBoard`, `DoubleLifeSheet`, `PhilanthropyGoalsSheet`, `PetDetailSheet`, `CharacterDossierSheet`, `WorkplaceRosterSheet`, `WorldHeadlineDetailSheet`, `ActionConfirmSheetContent` (all currently show only a flat `32dp` circle icon + two text lines on `#FFFFFF`).
7. **Font-Scale `1.3` / Narrow-Width Defects Observed Visually During Audit (to fix during Phase 3):**
   - `audit_politics_light.png`: `Est. Win Odds: 74%` squeezes vertically letter-by-letter on the right edge (`Missing weight(1f)`) and `War Chest` overlaps `FadingCardArtwork`.
   - `audit_fame_social_light.png`: `100%` and `Normal` wrap into narrow single-character columns at right edge of cards.
   - `audit_avatar_picker_light.png`: 8th skin-tone swatch clips off the right edge of `360dp` width.

---

## 3. Three Plainest Screens Per Tab & Remediation Map

### 1. Life Tab & Narrative Chrome
1. **`CharacterDossierSheet` (`story_scene/schema20_dossier_loose_threads_light.png`, Score `2.19`)** — `62.8%` flat background, no illustrated banner, flat trait chips. **Fix:** `Prompt 29` (`MaishaSurface.Paper`/`Cloth`), `Prompt 30` (themed collapsible sheet header), `Prompt 32` (equipped portrait frame + background), `Prompt 33` (enamel stat orbs), `Prompt 35` (duotone medallion icons).
2. **`WorldHeadlineDetailSheet` (`world_engine/05_headline_detail_sheet_light_360dp_130.png`, Score `2.13`)** — Flat `#FFFFFF` sheet, plain square badge, bare linear modifier pills. **Fix:** `Prompt 29` (tonal cards + hairline highlight), `Prompt 30` (themed News/Politics header art + parallax), `Prompt 35` (duotone world event medallions).
3. **`StoryScene` (`story_scene/story_crime_360dp_light_font13.png`, Score `2.94`)** — Every crime/work/school event shares 1 abstract category grid; choice cards are flat white rectangles; stat outcomes lack visual flair. **Fix:** `Prompt 36` (`SceneSpec` layered 30-setting composer + weather/mood grading + local prop + choice type icons + 1.0->1.04 result zoom), `Prompt 29` (`MaishaSurface` choice cards), `Prompt 35` (duotone icons).

### 2. Actions Tab & Activity Sheets
1. **`SkillsMasteryBoard` (`actions_redesign/sheet_skills_light_f13.png`, Score `1.75`)** — `65.1%` flat color, no header art, identical document icon across unrelated skills (Guitar, Cooking, Martial Arts), plain linear progress bar. **Fix:** `Prompt 30` (Education/Growth sheet header artwork), `Prompt 35` (distinct duotone icons per skill), `Prompt 29` (`MaishaSurface`), `Prompt 33` (enamel/sparkline metric).
2. **`PhilanthropyGoalsSheet` (`richness_audit/audit_philanthropy_light.png`, Score `1.81`)** — Stacked near-identical green-outlined `Donate` cards on flat white sheet with no header illustration. **Fix:** `Prompt 30` (warm Leisure/Legacy themed sheet header), `Prompt 29` (`MaishaSurface` tier contrast), `Prompt 35` (`Medallion` sizes + duotone icons).
3. **`RemittanceSheet` & `RelocationBoard` (`richness_audit/audit_remittance_light.png`, Score `1.88`)** — Plain white background, flat wire-amount rectangles, no route-lines visual header. **Fix:** `Prompt 30` (Relocation sky-with-route-lines parallax header + ramp), `Prompt 29` (`MaishaSurface.Glass`/`Paper`), `Prompt 35` (duotone transit/remittance medallions).

### 3. Family & Relationships Tab
1. **`FamilyScreen` Empty State & `PetDetailSheet` (`family_redesign/family_empty_light_f13.png`, `richness_audit/audit_pet_detail_light.png`, Score `2.13`)** — Over half the screen is flat canvas/white around an empty box or generic paw icon + plain linear bars. **Fix:** `Prompt 41` (Jua sunbird illustrated empty state), `Prompt 30` (Family honey parchment header), `Prompt 33` (enamel meters replacing bare bars), `Prompt 40` (expressive dual-ring bond meter & pet/family depth).
2. **`PersonDetailSheet` (`family_redesign/person_detail_light_f13.png`, Score `2.13`)** — Flat `#FFFFFF` sheet header, plain horizontal bond/drama bars, uniform memory rows. **Fix:** `Prompt 30` (Family parallax header), `Prompt 40` (dual-ring bond meter w/ center mood portrait, flame drama gauge, sticker trait tags), `Prompt 32` (portrait frame & outfit), `Prompt 29` (`MaishaSurface`).
3. **`FamilyTreeCanvas` (`family_redesign/family_tree_12_light_f13.png`, Score `2.25`)** — Flat cream frame box with thin orthogonal grey lines and identical circle rings. **Fix:** `Prompt 40` (curved vine connectors w/ leaf accents, bond-tinted rings, heir crown, deceased wreath, generation bands, LOD labels on zoom, large-tree minimap, 600 ms child birth growth motion), `Prompt 29` (`MaishaPatterns` background).

### 4. Career & School Tab
1. **`PoliticalCampaignBoard` & `FameSocialMediaBoard` (`richness_audit/audit_politics_light.png`, `audit_fame_social_light.png`, Score `1.81`)** — Flat stepper bars, overlapping `FadingCardArtwork`, narrow right-column text wrap at `fontScale 1.3`, flat sheet header. **Fix:** `Prompt 30` (Politics navy/gold & Fame spotlight headers), `Prompt 33` (`MoneyText` + metrics), `Prompt 35` (duotone medallions), `Prompt 40` (word-wrap/layout fixes + richer stepped track).
2. **`WorkplaceRosterSheet` (`career_redesign/career_org_chart_light_f13.png`, Score `1.94`)** — Generic white sheet header and plain flat avatar tiles without desk/context depth. **Fix:** `Prompt 30` (Career steel-blue grid header), `Prompt 40` (org-chart nodes w/ small desk props & visual hierarchy), `Prompt 32` (job outfits on avatars).
3. **`CareerScreen` Incarcerated / Employed (`career_redesign/career_stage_incarcerated_light_f13.png`, `career_stage_employed_light_f13.png`, Score `2.25`)** — `75.2%` flat canvas when incarcerated; straight 1D line for 6-rank road; flat linear bars everywhere. **Fix:** `Prompt 41` (illustrated Jua locked/prison state), `Prompt 40` (curved/isometric career road w/ signposts, walking avatar token, fogged locked ranks, salary ladder), `Prompt 33` & `Prompt 37` (enamel/sparkline metrics).

### 5. Assets & Wealth Tab
1. **`CountryFinanceSheet` & `DynastyVaultStoreSheet` (`richness_audit/audit_country_finance_light.png`, `audit_dynasty_vault_light.png`, Score `1.63`)** — Plainest sheets in the entire app: 5 identical blue-bordered Material `Card`s in `DynastyVault`, flat cream info boxes in `CountryFinance`, zero header art, zero metallic recipe treatment. **Fix:** `Prompt 29` (`MaishaSurface.Metal` / `Enamel` recipes), `Prompt 30` (Finance emerald + coin-stacks / Legacy gold+stone parallax headers), `Prompt 33` (`MoneyText`), `Prompt 35` (`Medallion`).
2. **`AssetsCharts` & `Shop` (`assets_redesign/assets_shop_affordability_light_f13.png`, `assets_donut_waterfall_light_f13.png`, Score `2.06`)** — Lower half empty flat cream; shop uses static raster artwork without metallic tier finishes or condition wear; charts lack scrubber/country median comparison/pattern fills. **Fix:** `Prompt 34` (procedural vector vehicle/home catalog at 56/120/220dp + condition dust/shine + `Metal` tier frames), `Prompt 37` (line gradient glow + drag scrubber + country typical-life curve + patterned donut + sparklines + `View as table`), `Prompt 29` (`MaishaSurface`).
3. **`AssetsScreen` Header & Wallet (`assets_redesign/assets_homeowner_light_f13.png`, Score `2.50`)** — Simple sun circle & basic 2-shape car/house in My Place; Credit Score shown as plain text number without rich dial accents. **Fix:** `Prompt 34` (upgrade `MyPlaceDioramaCard` with full procedural vehicle/home vectors + condition shine), `Prompt 33` (`MoneyText` w/ raised currency symbol & coin sparkle), `Prompt 29` (`MaishaSurface` & country pattern accent).

### 6. Meta, Progress, Onboarding, Settings, Legacy & Moments
1. **`SettingsScreen` (`first_three_minutes/10_settings_sections_light.png`, Score `1.63`)** — `69.3–75.0%` flat single color, uniform ungrouped white container, zero section illustrations or surface recipes. **Fix:** `Prompt 29` (`MaishaSurface.Paper` / `Enamel`), `Prompt 30` (domain context header strip + icon medallions per Settings section), `Prompt 35` (duotone icons), `Prompt 42` (top bar glass + detents).
2. **`AchievementsScreen`, `CollectionsScreen` & `WeeklyChallengeSheet` (`achievements_upgraded_light.png`, `collections_frames_light.png`, `audit_weekly_challenge_light.png`, Score `1.63–1.81`)** — Identical briefcase icon on 6 flat cards, identical portrait duplicates on 6 frames, flat un-illustrated weekly challenge checklist (`1/2/3`). **Fix:** `Prompt 38` (5-tier layered Bronze/Silver/Gold/Platinum/Dynasty medals w/ shine sweep, sticker-book album w/ locked silhouettes + flip cards + page-curl pager, typed confetti emitter), `Prompt 35` (unique duotone category/achievement icons), `Prompt 30` (`WeeklyChallengeSheet` header art).
3. **`Moments`, `StatsCustomizationScreen` & `Tombstone / Creation` (`moments/moment_exam_sprint_light.png`, `audit_stats_custom_light.png`, `prompt14_4yr_beat1_tombstone_light.png`, Score `1.69–2.44`)** — `Moments` are `64.9–92.3%` plain `#FFFFFF`; `StatsCustomizationScreen` uses flat bars + clipped swatches in `AvatarPickerScreen`; `Tombstone`, `Birth Announcement Creation`, and `SlotPicker` use simple flat colored borders instead of tactile paper/stone craft. **Fix:** `Prompt 30` (themed `SheetScaffold` backgrounds inside Moments), `Prompt 39` (procedural stone grain + moss + engraved text + dusk/candles/flowers + OFL display serif subset <= 80 KB in `docs/FONT_LICENSES.md`, paper-grain Birth Announcement w/ wristband + baby blanket pattern + flip traits, Polaroid taped Slot Cards), `Prompt 41` (Jua mascot across coach marks, empty states & loading skeletons).
