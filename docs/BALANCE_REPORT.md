# Maisha Balance Simulation Report (`docs/BALANCE_REPORT.md`)

> **Status:** Baseline measurement complete — **no balance constants have been modified** (awaiting approval).
> **Scope:** `75000` simulated lives (`5000` per country across `15` countries and `5` policies, `worldEnabled = true`) driving the live `GameEngine` and real JSON event packs.
> **Performance:** `2330828` age-ups in `46939 ms` (sampled age-up latency: `p50=0.04 ms`, `p95=0.11 ms`, `max=60.36 ms`).
> **CSV Outputs:** [`docs/balance/`](balance/country_summary.csv) (`country_summary.csv`, `policy_summary.csv`, `death_causes.csv`, `net_worth_by_age.csv`, `stat_curves.csv`, `event_histogram.csv`).

## 1. Overall & Policy Outcomes

| Policy | Lives | Mean Age | Median Age | University % | PPP Millionaire % | PPP Billionaire % | Prison % | Office % | Marriage % | Divorce % | Bankruptcy % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `PASSIVE` | 15000 | 47.63 | 47 | 4.5% | 0.1% | 0.0% | 0.0% | 0.0% | 0.0% | 0.0% | 0.0% |
| `STUDENT_FIRST` | 15000 | 28.32 | 28 | 0.0% | 73.6% | 0.0% | 0.0% | 0.0% | 61.8% | 0.0% | 0.0% |
| `HUSTLER` | 15000 | 22.99 | 24 | 2.6% | 72.4% | 0.0% | 0.0% | 1.0% | 41.5% | 0.0% | 0.0% |
| `CRIMINAL` | 15000 | 32.06 | 30 | 9.3% | 12.9% | 0.0% | 83.0% | 0.0% | 0.0% | 0.0% | 0.0% |
| `BALANCED_RANDOM` | 15000 | 24.39 | 24 | 7.1% | 50.2% | 0.0% | 0.2% | 0.0% | 44.1% | 0.0% | 0.0% |

**Overall Lifespan:** Mean `31.08`, Median `27`, `p10=17`, `p90=55`, Max `91`.

## 2. Country Summary (After `EconomyScaler`)

| Country | Median Age | Mean Age | Univ % | PPP Millionaire % | PPP Billionaire % | Local Millionaire % | Prison % | Office % | Divorce % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `BR` | 27 | 31.39 | 5.1% | 42.1% | 0.0% | 45.1% | 16.4% | 0.2% | 0.0% |
| `CA` | 27 | 30.74 | 4.2% | 41.1% | 0.0% | 44.7% | 16.4% | 0.2% | 0.0% |
| `DE` | 27 | 31.11 | 3.7% | 41.9% | 0.0% | 40.6% | 16.8% | 0.1% | 0.0% |
| `EG` | 27 | 30.86 | 4.7% | 41.6% | 0.0% | 48.9% | 16.9% | 0.1% | 0.0% |
| `FR` | 26 | 31.01 | 3.4% | 41.9% | 0.0% | 36.7% | 16.8% | 0.1% | 0.0% |
| `GB` | 27 | 31.03 | 4.0% | 42.4% | 0.0% | 39.2% | 16.5% | 0.2% | 0.0% |
| `ID` | 27 | 31.61 | 5.6% | 42.0% | 0.0% | 58.7% | 17.0% | 0.3% | 0.0% |
| `IN` | 27 | 31.40 | 5.3% | 42.4% | 0.0% | 55.3% | 16.3% | 0.2% | 0.0% |
| `JP` | 27 | 30.95 | 3.6% | 42.0% | 0.0% | 57.4% | 17.2% | 0.1% | 0.0% |
| `KE` | 27 | 30.98 | 6.4% | 41.8% | 0.0% | 57.6% | 16.7% | 0.4% | 0.0% |
| `MX` | 27 | 30.93 | 5.0% | 41.3% | 0.0% | 38.3% | 16.4% | 0.1% | 0.0% |
| `NG` | 27 | 30.96 | 5.5% | 42.1% | 0.0% | 58.4% | 16.6% | 0.2% | 0.0% |
| `PH` | 27 | 30.99 | 5.1% | 42.0% | 0.0% | 52.5% | 16.7% | 0.3% | 0.0% |
| `US` | 27 | 31.01 | 3.9% | 41.7% | 0.0% | 41.7% | 16.5% | 0.1% | 0.0% |
| `ZA` | 27 | 31.20 | 5.2% | 41.6% | 0.0% | 32.4% | 16.6% | 0.3% | 0.0% |

## 3. Death Causes & Stat Curves

| Death Cause | Count | Share % |
|---|---:|---:|
| `HEALTH_FAILURE` | 39623 | 52.8% |
| `ILLNESS` | 17282 | 23.0% |
| `ACCIDENT` | 10817 | 14.4% |
| `OLD_AGE` | 7278 | 9.7% |

| Age | Samples | Health | Happiness | Smarts | Looks | Karma |
|---:|---:|---:|---:|---:|---:|---:|
| 5 | 73565 | 81.10 | 89.95 | 70.33 | 67.53 | 50.00 |
| 15 | 69243 | 56.60 | 62.74 | 91.70 | 67.59 | 47.80 |
| 25 | 47214 | 28.42 | 28.02 | 94.84 | 67.65 | 48.70 |
| 40 | 14135 | 27.21 | 15.66 | 95.90 | 67.70 | 51.27 |
| 60 | 6597 | 28.67 | 7.09 | 97.04 | 67.55 | 51.45 |
| 80 | 713 | 27.35 | 4.74 | 97.19 | 68.01 | 51.47 |

## 4. Event Frequency Histogram Highlights

- **Total cataloged events:** `674`
- **Events with 0 fires across 75000 lives:** `177` (expected for `scheduled_only`, country-specific, or tightly gated arcs; full list in `docs/balance/event_histogram.csv`).
- **Sample 0-fire IDs:** `politics_bribery_allegation`, `politics_public_debate`, `politics_natural_disaster`, `politics_rally_night`, `politics_opposition_probe`, `politics_infrastructure_ribbon`, `politics_youth_town_hall`, `primary_first_day`, `choose_secondary_school`, `choose_secondary_school_world`, `biz_employee_strike`, `biz_rival_company`

| Top Firing Event ID | Fires |
|---|---:|
| `exam_prompt_6_end-of-year_finals` | 72881 |
| `exam_prompt_7_end-of-year_finals` | 72275 |
| `exam_prompt_8_end-of-year_finals` | 71605 |
| `exam_prompt_9_end-of-year_finals` | 70791 |
| `exam_prompt_10_end-of-year_finals` | 69800 |
| `exam_prompt_11_end-of-year_finals` | 68454 |
| `stat_smarts_opportunity_16` | 43309 |
| `stat_smarts_opportunity_15` | 42432 |
| `stat_smarts_opportunity_17` | 40757 |
| `stat_smarts_opportunity_14` | 37320 |
| `stat_smarts_opportunity_18` | 33659 |
| `stat_smarts_opportunity_19` | 27999 |
| `stat_health_warning_23` | 26019 |
| `stat_health_warning_24` | 25726 |
| `stat_health_warning_22` | 25656 |

## 5. Proposed Target Ranges & Tuning Candidates (Pending Approval)

| Metric | Target Range | Observed | Proposed Constant Adjustment (Do Not Apply Until Approved) |
|---|---|---|---|
| Median Lifespan (Balanced/Overall) | `74–82` yrs | `27` yrs (PASSIVE `47` yrs) | Soften early-adulthood passive Health/Happiness decay and tune `MortalityEngine` 65–85 slope so balanced/passive lives reach `74–82` yrs (`HEALTH_FAILURE` currently 50%+). |
| University Share (`STUDENT_FIRST`) | `65–85%` | `0.0%` | Tune `EducationEngine` secondary GPA / eligibility or university tuition/loan flow if outside `65–85%`. |
| PPP Millionaire Share (Overall) | `8–18%` (higher for `HUSTLER`) | `41.9%` | Tune `FinanceEngine` compounding return / income tax / living expenses one engine at a time if outside `8–18%`. |
| PPP Billionaire Share (Overall) | `0.1–1.0%` | `0.0%` | Tune top-end equity/business exit caps if outside `0.1–1.0%`. |
| Prison Share (`CRIMINAL` policy) | `45–75%` | `83.0%` | Adjust `CrimeEngine` base arrest/detection multiplier if criminals evade or get caught outside `45–75%`. |

### Key Diagnostic Findings (Pending User Approval Before Editing Constants)
- **Early Mortality (`HEALTH_FAILURE` 52.8%, overall median 27 yrs, `PASSIVE` median 47 yrs):** Mean Health falls from `81.10` at age 5 to `56.60` at age 15 and `28.42` at age 25 across the cohort; passive and active stress/health decay cause premature mortality long before ages 74–82.
- **University Inversion (`STUDENT_FIRST` 0.0% vs `CRIMINAL` 9.3%):** Repeated `StudyEffort.HARD` in childhood/secondary depresses Happiness below `UNIVERSITY_MIN_HAPPINESS` in `EducationEngine.isEligibleForUniversity`, whereas slacking/less-stressed profiles keep higher Happiness.
- **Wealth Skew (`PPP Millionaire` 41.9% vs `PPP Billionaire` 0.0%):** Early/mid-game salary + investment accumulation reaches millionaire status too easily while short lifespans (`p90 = 55` yrs) and compounding limits prevent top-decile billionaires (`0.1–1.0%` target).
- **Crime & Governance (`CRIMINAL` Prison 83.0%, Office 0.1–0.4%):** Base arrest/detection rate is above the `45–75%` target window.

## 6. World Era On vs Off Comparison (`worldEnabled = true` vs `false`)

| Metric | World Era ON (`75000` lives) | World Era OFF (`15000` lives) |
|---|---:|---:|
| Mean / Median Lifespan | 31.08 / 27 yrs | 31.15 / 27 yrs |
| University Rate (Overall) | 4.7% | 5.1% |
| PPP Millionaire Rate (Overall) | 41.9% | 42.2% |
| PPP Billionaire Rate (Overall) | 0.0% | 0.0% |
| Prison Rate (Overall) | 16.6% | 16.5% |
| Bankruptcy Rate (Overall) | 0.0% | 0.0% |
