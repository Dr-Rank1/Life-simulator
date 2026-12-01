# Google Play Store Listing — Maisha: life simulator

---

## 1. Main Store Listing (English — Default)

- **App Name (22 / 30 chars):**
  `Maisha: life simulator`
- **App Launcher Label (Home Screen):**
  `Maisha`
- **Package ID:**
  `com.maisha.game`
- **Category:**
  `Simulation` (`Games → Simulation`)
- **Tags / Genres:**
  `Life simulation`, `Casual`, `Offline`, `Single player`, `Choice-driven`
- **Privacy Policy URL:**
  `https://github.com/Dr-Rank1/Life-simulator/blob/main/docs/PRIVACY_POLICY.md`

### Short Description (78 / 80 chars)
```text
Live across 15 nations—build wealth, careers, family dynasties & global legacy.
```

### Full Description (2,462 / 4,000 chars)
```text
Welcome to Maisha: life simulator — the rich, offline-first life simulation game where every year brings choices, consequences, and a global family legacy across 15 nations.

Start your story in Kenya, Nigeria, the United States, France, Japan, Brazil, India, the UK, Canada, Germany, South Africa, UAE, Singapore, Sweden, or Mexico — complete with authentic local currencies, purchasing-power economies, naming pools, schools, careers, and transit systems.

LIVE YOUR STORY YEAR BY YEAR
• Shape your childhood, school clubs, cliques, exam prep, and curfews.
• Take your own path into University with majors and honors, or conquer Adult Night School (GED) and Vocational Trade Certificates later in life.
• Sit professional board exams to earn specialist licenses and boost your earning power.

BUILD CAREERS, BUSINESSES & POLITICAL INFLUENCE
• Climb the corporate ladder, negotiate salary raises live with supervisors, pivot careers, or pursue Entertainment and Pro Sports tracks.
• Launch startups across Tech, Food, Logistics, Finance, and Retail — launch products, hire trusted family allies, scale operations, or liquidate at peak valuation.
• Run for Mayor, Governor, or President — deliver State Addresses, enact Tax Cuts or Wealth Taxes, and weather political scandals.

DEEP PERSONAL FINANCE & ASSET EMPIRE
• Buy and renovate houses, rent properties to tenants, manage mortgages, or upgrade your vehicles and private jets.
• Balance multi-sleeve investment portfolios (Index Core, Equities, Bonds, Venture) and country-specific financial instruments.
• Access revolving personal credit lines, watch APR compounding, or file for financial restructuring when debt overwhelms you.

COURTROOM DRAMA & DOUBLE LIVES
• Pull off tactical heists, dodge prison lockdowns, navigate cellblock escape grids, or post bail and pick your courtroom defense strategy.
• Lead a secret double life with cover stories, alibis, and high-stakes confrontations.

FAMILIES, GRANDCHILDREN & GENERATIONAL DYNASTIES
• Date, get engaged, sign prenuptial agreements, raise children, celebrate adult milestones, and watch grandchildren arrive organically.
• Write a custom Will (careful—disinheriting spouses or adult children creates lasting grudges) and continue your family dynasty across generations with heirloom assets.

Play offline anytime, switch effortlessly between 6 supported languages including English and Kiswahili, and share your illustrated tombstone recap card at the end of every unforgettable life.
```

---

## 2. Swahili Store Listing (`Kiswahili — sw`)

- **Jina la Programu:**
  `Maisha: life simulator`
- **Maelezo Mafupi (78 / 80 chars):**
  `Ishi katika nchi 15—jenga utajiri, kazi, familia na urithi wa vizazi vingi.`
- **Maelezo Marefu:**
  `Maisha: life simulator ni mchezo wa kuiga maisha ambapo unaanza utotoni na kujenga hadithi yako mwaka baada ya mwaka katika nchi 15 duniani zikiwemo Kenya, Marekani, Ufaransa, Japani, na Nigeria. Soma shuleni, pata vyeti vya ufundi au chuo kikuu, anzisha biashara, wekeza katika nyumba na hisa, gombea uongozi wa kisiasa, jenga familia hadi wajukuu, na uendeleze urithi wa nasaba yako hata ukiwa nje ya mtandao.`

---

## 3. Google Play In-App Purchase SKUs (`BillingProducts.kt`)

| SKU ID (`productId`) | Type | Display Purpose | Reference Value (KE base) |
|---|---|---|---|
| `dynasty_cash_starter` | Consumable | Starter Dynasty Cash Voucher | 100,000 scaled |
| `dynasty_cash_fortune` | Consumable | Fortune Dynasty Cash Voucher | 500,000 scaled |
| `dynasty_cash_tycoon` | Consumable | Tycoon Dynasty Cash Voucher | 2,500,000 scaled |
| `unlock_ad_free` | Non-consumable | Permanent Banner & Interstitial Removal | Permanent entitlement |
| `unlock_creator_pass` | Non-consumable | Creator Pass Permanent Unlock | Permanent entitlement |

---

## 4. Play Console App Content & Data Safety Guide

- **Offline-First Core Storage:** All character slots, dynasty ancestry trees, achievements, and preferences are stored locally via Room Database and Jetpack DataStore (`allowBackup` configured with `data_extraction_rules.xml` & `backup_rules.xml`).
- **HTTPS-Only Network Requests:** `android:usesCleartextTraffic="false"` is enforced in `AndroidManifest.xml`; all optional flavor APIs use HTTPS with graceful bundled offline fallbacks and zero PII transmitted.
- **Advertising ID (`AD_ID`):** Declared via Google Mobile Ads SDK (`com.google.android.gms.permission.AD_ID`); ad-supported tiers support opting out or unlocking `unlock_ad_free`.
- **Target Audience / Content Rating:** General teen/mature life simulation (`12+` / `Teen` recommended due to simulated crime/courtroom/romance/alcohol-free mild themes — complete IARC questionnaire accordingly, confirming no real-money gambling).
- **Play Games Services v2:** Optional cloud snapshots (`maisha_life_save`) and leaderboards (`NET_WORTH`, `LONGEST_LIFE`, `GENERATIONS`, `HAPPINESS`).
