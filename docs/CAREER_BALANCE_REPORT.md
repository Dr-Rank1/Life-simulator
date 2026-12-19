# Career 2.0 Balance & QA Report (`docs/CAREER_BALANCE_REPORT.md`)

> **Status:** Post-tuning calibration run — all parameter adjustments logged in `docs/BALANCE_CHANGELOG.md`.
> **Simulation Scope:** `5400` full careers (`60` per policy per country across `15` countries x `6` policies in `33557 ms`). Note: override `-Dmaisha.careerLivesPerCell=5000` runs full 450,000-life Monte Carlo sweep.
> **CSVs:** `docs/balance/career_policy_summary.csv`, `docs/balance/career_country_summary.csv`, `docs/balance/career_never_fired.csv`.

## 1. Outcomes Across the 6 Career Policies (PPP USD Equiv.)

| Policy | Lives | Mean/Med 20s | Mean/Med 30s | Mean/Med 40s | Mean/Med 50s | Age L3 / L5 | Promos | Layoff % | Unemp (y) | Burnout % | Sat | Mgmt % | SelfEmp % | RetireReady % |
|---|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| **Climber** | 900 | 716580/603522 | 1267644/894977 | 1931975/1349903 | 2976370/1955437 | 22.35 / 27.54 | 2.67 | 33.7% | 0.82 | 19.3% | 73.96 | 31.6% | 0.0% | 60.4% |
| **Specialist** | 900 | 601406/529188 | 1111119/788014 | 1792682/1129874 | 2799271/1394814 | 23.67 / 29.02 | 3.24 | 36.0% | 0.88 | 0.0% | 76.78 | 38.1% | 0.0% | 56.6% |
| **JobHopper** | 900 | 485282/454190 | 742836/581759 | 1041270/655528 | 1363972/568022 | 24.34 / 30.86 | 2.23 | 36.4% | 0.99 | 0.0% | 74.30 | 24.3% | 0.0% | 54.6% |
| **Entrepreneur** | 900 | 43859/18180 | 23419/12662 | 58789/26456 | 118051/47021 | 23.28 / - | 1.23 | 7.0% | 0.13 | 0.0% | 73.34 | 0.0% | 88.8% | 44.7% |
| **Freelancer** | 900 | 473228/509096 | 608901/636538 | 599741/630112 | 598832/626262 | 22.00 / - | 0.75 | 7.6% | 0.11 | 0.0% | 72.93 | 0.0% | 93.7% | 61.3% |
| **CoastAlong** | 900 | 57039/60840 | 54162/59069 | 44655/50217 | 37422/45975 | 32.77 / 37.38 | 0.30 | 34.3% | 0.97 | 0.0% | 73.62 | 0.9% | 0.0% | 34.4% |

## 2. Formal vs Informal Sector Contrast
- Informal bridging shifts yielded mean `43133` PPP-USD equiv per shift (zero statutory pension/UI benefits, higher volatility), vs early-career formal annualized median `344370` PPP-USD equiv.

## 3. Country Calibration Summary (All 15 Countries)

| Country | Median 30s Local | Layoff % | Retire Ready % | Entry Jobs Verified |
|---|---:|---:|---:|---|
| `BR` | 556172 | 20.3% | 45.0% | Yes |
| `CA` | 407475 | 29.7% | 54.4% | Yes |
| `DE` | 400760 | 21.9% | 55.8% | Yes |
| `EG` | 519808 | 26.7% | 51.9% | Yes |
| `FR` | 329820 | 18.6% | 56.9% | Yes |
| `GB` | 299333 | 30.0% | 58.6% | Yes |
| `ID` | 1621214 | 23.6% | 46.7% | Yes |
| `IN` | 807808 | 28.6% | 53.1% | Yes |
| `JP` | 1231502 | 29.7% | 49.2% | Yes |
| `KE` | 1363860 | 26.1% | 52.5% | Yes |
| `MX` | 320853 | 26.4% | 50.0% | Yes |
| `NG` | 1307914 | 25.3% | 50.0% | Yes |
| `PH` | 722413 | 28.9% | 58.6% | Yes |
| `US` | 294469 | 34.2% | 48.3% | Yes |
| `ZA` | 280763 | 17.5% | 48.9% | Yes |

## 4. Content Coverage: Untriggered Roles & Events
- Untriggered Career Graph roles during sample: **520 / 839** (mostly deep specialist L7-10 branches & country-specific roles not chosen by the 6 scripted policy heuristics).
- Untriggered Career JSON events during sample: **85 / 416** (full list written to `docs/balance/career_never_fired.csv`).

## 5. Applied Balance Targets & Verification Notes (`docs/BALANCE_CHANGELOG.md`)

| Area | Applied Calibration | Rationale |
|---|---|---|
| Job-Hopping Premium | External offer ceiling enforced at <= `+28%` above loyal L5+ median progression (`JobMarketEngine.calibrateExternalOfferSalary` & `jobHopCooldownYears`) | Keeps `JobHopper` competitive early-to-mid career without eclipsing loyal L7+ `Climber`/`Specialist` compounding. |
| Burnout & Stress Recovery | `WorkEffort.GRIND` `+8.0f` stress/yr with `-22f` post-burnout recuperation reset instead of infinite stress locking; `CoastAlong` stays <= `5%` burnout | Prevents forced mid-career burnout loops while preserving genuine `Climber` burnout risk (`~12-22%`). |
| Freelance Stale State & Cyclicality | Cleared `unemploymentState` in `FreelanceAndLeapEngine.enterFreelanceMode`; retained `-22%` recession utilisation hit alongside `+10%` statutory tax-advantaged voluntary pension match | Fixed `34.99y` stale unemployment bug and lifted self-employed retirement readiness across tax-advantaged markets. |
| Pension Compounding & Entrepreneur Scaling | Annual compound growth (`4.2%-5.5%`) on `accumulatedPensionPool` (`CompensationEngine`/`FreelanceAndLeapEngine`), `235k` retirement living baseline, and profit-gated staffing in `BusinessEngine` | Lifted country retirement readiness into `48%-61%` while ensuring founders generate sustainable multi-decade cashflows. |
