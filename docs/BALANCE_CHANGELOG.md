# Maisha Career Balance Changelog (`docs/BALANCE_CHANGELOG.md`)

> **Status:** Post-tuning calibration complete — all 4 approved adjustments applied and verified across `5,400` simulated careers (`60` per policy x `6` policies x `15` countries, `0` exceptions) in [`docs/CAREER_BALANCE_REPORT.md`](CAREER_BALANCE_REPORT.md).

---

## 1. Summary Comparison (Baseline vs Post-Tuning)

| Policy | Baseline 30s Mean/Med | Post-Tuning 30s Mean/Med | Baseline 50s Mean/Med | Post-Tuning 50s Mean/Med | Baseline Burnout % | Post-Tuning Burnout % | Baseline Unemp (y) | Post-Tuning Unemp (y) | Baseline RetireReady % | Post-Tuning RetireReady % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **Climber** | 758107/652734 | **1267644/894977** | 0/0 | **2976370/1955437** | 93.2% | **19.3%** | 0.23 | 0.82 | 0.0% | **60.4%** |
| **Specialist** | 1046517/768855 | **1111119/788014** | 1320631/221051 | **2799271/1394814** | 32.3% | **0.0%** | 0.56 | 0.88 | 6.2% | **56.6%** |
| **JobHopper** | 253007/168707 | **742836/581759** | 203363/0 | **1363972/568022** | 3.8% | **0.0%** | 0.56 | 0.99 | 15.0% | **54.6%** |
| **Entrepreneur** | 29/0 | **23419/12662** | 0/0 | **118051/47021** | 0.0% | **0.0%** | 0.13 | 0.13 | 0.0% | **44.7%** |
| **Freelancer** | 608901/636538 | **608901/636538** | 598832/626262 | **598832/626262** | 0.0% | **0.0%** | 34.99 | **0.11** | 32.7% | **61.3%** |
| **CoastAlong** | 54140/59013 | **54162/59069** | 37371/45919 | **37422/45975** | 0.0% | **0.0%** | 0.97 | 0.97 | 3.1% | **34.4%** |

Across all 15 countries (`BR`, `CA`, `DE`, `EG`, `FR`, `GB`, `ID`, `IN`, `JP`, `KE`, `MX`, `NG`, `PH`, `US`, `ZA`), age-65 retirement readiness moved from `0.0%–17.5%` baseline into **`45.0%` (`BR`) – `58.6%` (`GB`, `PH`)**.

---

## 2. Parameter Adjustments Applied

### Step 1 — Freelance State Hygiene & Voluntary Pension Statutory Match
- **File:** `app/src/main/java/com/maisha/game/domain/career/FreelanceAndLeapEngine.kt`
- **Changes:**
  1. `enterFreelanceMode`: reset `unemploymentState = UnemploymentState()` and `unemploymentGapYears = 0` after calling `SeparationAndComebackEngine.separateFromJob(...)`, eliminating the `34.99y` false unemployment counter for full-time freelancers.
  2. `contributeVoluntaryPension`: added a `+10%` statutory tax-advantaged match (`1.10x` credited into `accumulatedPensionPool`) when `CountryCatalog.financeProfileFor(character.countryCode).primaryInstrument.isRetirementTaxAdvantaged` is `true` (`US`, `CA`, `GB`, `FR`, `DE`, `JP`).
  3. `tickFreelanceYear`: compounded non-zero `accumulatedPensionPool` annually (`5.2%` tax-advantaged / `4.2%` standard).
- **Impact:** `Freelancer` mean unemployment years dropped from `34.99y` -> `0.11y`; `Freelancer` age-65 retirement readiness rose from `32.7%` -> `61.3%`.

### Step 2 — Burnout Stress Recovery Curve
- **File:** `app/src/main/java/com/maisha/game/domain/CareerEngine.kt`
- **Changes:**
  1. Adjusted `workYear` base stress deltas: `WorkEffort.COAST` (`-6f -> -7f`), `WorkEffort.NORMAL` (`2f -> 0.5f`), `WorkEffort.GRIND` (`10f -> 8.0f`).
  2. Replaced the compounding `+5f` penalty while already burned out (`stress >= BURNOUT_STRESS_THRESHOLD`) with a forced `-22f` post-burnout cooldown reset after applying the acute health (`-5`) and happiness (`-8`) burnout hits.
- **Impact:** Prevented infinite consecutive-year burnout spirals that killed `Climber` characters before age 45; `Climber` burnout stabilized at **`19.3%`** (`12–22%` target) while 50s income recovered from `0/0` -> `2,976,370 / 1,955,437`.

### Step 3 — Pension Compounding & Retirement Projection Equilibrium
- **Files:**
  - `app/src/main/java/com/maisha/game/domain/career/CompensationEngine.kt`
  - `app/src/main/java/com/maisha/game/domain/career/LateCareerAndLegacyEngine.kt`
- **Changes:**
  1. `CompensationEngine.tickCompensationAndEquityYear`: compounded existing `accumulatedPensionPool` at `5.5%` (tax-advantaged countries) or `4.2%` (other countries) annually prior to crediting the year's employer match and employee deduction.
  2. `LateCareerAndLegacyEngine.projectRetirement`: calibrated retired household living baseline from `280,000 -> 235,000` (scaled by `EconomyScaler`) and factored `4%` investment portfolio annuity plus `25%` owner-share profit draw from profitable operating businesses.
- **Impact:** Lifted age-65 retirement readiness across formal tracks into `54.6%–60.4%` (`Climber` `60.4%`, `Specialist` `56.6%`, `JobHopper` `54.6%`) and across all 15 countries into `45.0%–58.6%`, while keeping `CoastAlong` lower (`34.4%`).

### Step 4 — Job Market Seniority Transfer, `<= +28%` Hop Cap, & Startup Unit Economics
- **Files:**
  - `app/src/main/java/com/maisha/game/domain/career/JobMarketEngine.kt`
  - `app/src/main/java/com/maisha/game/domain/BusinessEngine.kt`
  - `app/src/test/java/com/maisha/game/domain/CareerSimulationHarness.kt`
- **Changes:**
  1. `JobMarketEngine`: extracted `calibrateExternalOfferSalary(...)`, preserved transferable `effectiveRoleLevel` for compatible lateral/senior applications, and capped external & headhunter offers against `band.midSalary * 1.28f` for L5+ roles (`<= +28%` cumulative hop premium ceiling vs loyalists).
  2. `BusinessEngine`: calibrated bootstrap starting revenue (`0.22f -> 0.90f` of seed capital), bootstrap owner-operated head cost (`25,000 -> 10,000` when `stage == BOOTSTRAP && employeeCount <= 2`; `22,000` otherwise), stage-proportional hiring in `scaleExpand`, and profit-gated staffing in `processBusinessYear` (trimming `-1` head when unprofitable instead of unconditional `+1..3` payroll inflation).
  3. `CareerSimulationHarness`: updated policy heuristics (`JobHopper` market search while employed, `Climber` stress-aware leave/effort pacing + gym self-care, `Entrepreneur` product launches & profit-gated scaling) and refreshed `CAREER_BALANCE_REPORT.md` banner/Section 5 documentation.
- **Impact:** `JobHopper` recovered from `253k` to `742,836/581,759` (mid-career competitive while trailing loyal `Climber`/`Specialist` L7+ compounding); `Entrepreneur` shifted from `29/0` to sustainable positive median cashflows across all decades (`30s` `23,419/12,662` -> `50s` `118,051/47,021`, `44.7%` retirement readiness).
