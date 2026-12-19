# Google Play Store Listing & Release Operations — Maisha (`v1.1.0` / Build `4`)

---

## 1. Store Listing Copy — English (`en-US`)

### App Name (Max 30 chars)
- **Copy:** `Maisha: Global Life Sim` (`23 / 30` chars)

### Short Description (Max 80 chars)
- **Copy:** `Live a grounded life across 15+ nations—from Nairobi & Tokyo to London & Lagos.` (`79 / 80` chars)

### Full Description (Max 4000 chars)
**Copy (`2,133 / 4000` chars):**

Live a grounded, multi-generational life story shaped by real-world culture, local economies, and the choices you make every year.

In **Maisha**, every newborn begins in a distinct country with local schooling, exams, transit, currencies, housing, and social norms — from Kenya, Nigeria, South Africa, and Egypt to India, the Philippines, Indonesia, Japan, Brazil, Mexico, the US, UK, Canada, France, and Germany.

**SHAPE EVERY CHAPTER**
- **1,430+ Story Events & Long-Arc Consequences:** Navigate childhood milestones, national secondary exams, university scholarships or trade academies, career ladders, romance, parenthood, courtrooms, and retirement. Delayed consequences ripple years down the road.
- **Meet Simu — Your In-World Phone (Age 12+):** Upgrade from a 2000s classic keypad feature phone to a modern smartphone as eras shift. Check your country's mobile wallet, savings, remittances, jobs board, world headlines, social feed, dating matches, and contacts from one pocket hub.
- **Realistic Economies & Dynasties:** Build businesses, invest in diversified sleeves, manage credit scores or student loans, send remittances home while living abroad, and pass preserved estates and heirlooms down to future generations in the Hall of Generations.
- **Dynamic World Eras & Daily Life:** Play through changing economic cycles and technology shifts, or compete in the Daily Life challenge where everyone starts the same seed and compares final Life Scores.
- **Adaptive Stage Audio & 11 Languages:** Enjoy 7 original stage soundscapes that react to your life phase and mood, with full RTL layout support for Arabic plus English, Kiswahili, French, Portuguese, Spanish, German, Hindi, Indonesian, Japanese, and Filipino.

**PLAYER-FIRST DESIGN**
- **100% Offline-First Core:** All 3 save slots live privately on your device; optional Play Games Cloud Save syncs when you sign in.
- **Built-in Accessibility & Comfort:** Scales smoothly up to 200% text size, honors Reduce Motion, and includes toggleable Content Comfort filters plus EEA/UK privacy controls.

Download Maisha and shape your family's legacy one year at a time.

### ASO Keywords & Category
- **Category:** Simulation (Life Simulation)
- **Tags / Keywords:** `life simulator`, `offline life sim`, `text rpg`, `dynasty simulator`, `global career game`, `family legacy sim`, `east africa game`, `multilingual story sim`, `ad-free optional`

---

## 2. Store Listing Copy — Kiswahili (`sw-KE`)

### App Name (Max 30 chars)
- **Copy:** `Maisha: Simulizi ya Maisha` (`26 / 30` chars)

### Short Description (Max 80 chars)
- **Copy:** `Ishi simulizi halisi ya maisha katika nchi 15+ — kuanzia Nairobi hadi Tokyo.` (`76 / 80` chars)

### Full Description (Max 4000 chars)
**Copy (`1,644 / 4000` chars):**

Ishi maisha ya vizazi vingi yanayoundwa na utamaduni halisi, uchumi wa ndani, na maamuzi unayofanya kila mwaka.

Katika **Maisha**, kila mhusika huanza katika nchi yenye shule zake, mitihani ya taifa, usafiri, sarafu, na maisha ya kijamii — kuanzia Kenya, Nigeria, Afrika Kusini, na Misri hadi India, Ufilipino, Indonesia, Japani, Brazili, Mexico, Marekani, Uingereza, Kanada, Ufaransa, na Ujerumani.

**UNDA KILA SURA YA MAISHA**
- **Matukio 1,430+ ya Hadithi:** Pitia utoto, mitihani ya upili, vyuo vikuu au ufundi stadi, kupanda ngazi kazini, mapenzi, malezi, biashara, na kustaafu. Matokeo ya maamuzi yako hujitokeza miaka baadaye.
- **Simu ya Mkononi (Simu, Umri 12+):** Anza na simu ya vibonyezo ya zamani kisha uendelee hadi simu janja kulingana na zama za dunia. Dhibiti pochi ya fedha, akiba, pesa za kutuma nyumbani, nafasi za kazi, habari za dunia, mtandao wa kijamii, na mawasiliano ya familia mahali pamoja.
- **Uchumi Halisi na Urithi wa Ukoo:** Jenga biashara, wekeza, lipa mikopo, tuma pesa nyumbani ukiwa ughaibuni, na urithishe vizazi vijavyo katika Ukumbi wa Vizazi.
- **Sauti za Mazingira na Lugha 11:** Furahia muziki unaobadilika kulingana na hatua za maisha yako pamoja na Kiswahili, Kiingereza, Kiarabu (RTL), Kifaransa, Kireno, Kihispania, Kijerumani, Kihindi, Kiindonesia, Kijapani, na Kifilipino.

**FARAGHA NA URAHISI**
- **Cheza Nje ya Mtandao:** Nafasi 3 za kuhifadhi zipo ndani ya kifaa chako; hifadhi ya wingu ya Play Games ni hiari.
- **Udhibiti Kamili:** Kuza maandishi hadi 200%, punguza mwendo, na chagua vichujio vya maudhui pamoja na udhibiti wa matangazo.

Pakua Maisha leo na uunde historia ya ukoo wako!

---

## 3. Store Screenshots (`1080x1920`) & Visual Assets

Generated deterministically via `PlayStoreScreenshotsTest` at `w360dp-h640dp-xxhdpi` (`1080x1920` PNG) under `app/build/screenshots/store/`:
1. `store_01_life_hub_1080x1920.png` — Main Life hub, stats orbs, world headline, and Simu phone launcher.
2. `store_02_simu_phone_1080x1920.png` — Simu in-world phone hub (`Bank`, `Feed`, `Match`, `Jobs`, `News`, `Contacts`).
3. `store_03_story_scene_1080x1920.png` — Interactive Story Scene choice card.
4. `store_04_career_hub_1080x1920.png` — Career ladder, Workplace & School/University hub.
5. `store_05_assets_hub_1080x1920.png` — Assets, Real Estate, Markets, Savings & Will hub.
6. `store_06_family_legacy_1080x1920.png` — Family relationships, Milestones & Legacy tree.

---

## 4. Play Console Pre-Submission & Configuration Checklist

### A. Google Play Games Services v2
Replace placeholder IDs before production release:
- Set `-PPLAY_GAMES_APP_ID=<your-12-digit-app-id>` in `gradle.properties` or CI release secrets (`app/build.gradle.kts` reads this into `manifestPlaceholders["playGamesAppId"]`).
- Update `app/src/main/java/com/maisha/game/data/remote/LeaderboardIds.kt`:
  - `NET_WORTH` (Net Worth scaled benchmark)
  - `LONGEST_LIFE` (Oldest Age Reached)
  - `GENERATIONS` (Longest Dynasty Generations)
  - `HAPPINESS` (Peak Happiness Record)
  - `DAILY_LIFE` (Daily Seed Challenge Life Score)
- Enable **Saved Games** in Google Play Console &rarr; Play Games Services &rarr; Configuration (matches snapshot prefix `maisha_slot_*`).

### B. Unity Ads Production Configuration
Verify Unity Monetization Dashboard before enabling real traffic:
- Supply `UNITY_GAME_ID`, `UNITY_INTERSTITIAL`, `UNITY_REWARDED`, `UNITY_BANNER` via `gradle.properties` or Gradle `-P` properties (`release` sets `USE_TEST_ADS = false` automatically).
- Confirm Unity Dashboard age designation is set to **Mixed Audience / Teen (12+)** to match our in-app `Non-Behavioral Ads (Under-Age Mode)` & `Personalized Ads (EEA / UK Consent)` flags (`MetaData` `gdpr.consent`, `privacy.consent`, `user.nonbehavioral`, `privacy.useroveragelimit`).
- Test rewarded ad completion callbacks (`Second Wind`, `Outcome Reroll`, `2x Daily Life`) and Ad-Free Dynasty purchase suppression in internal testing track.

### C. Release Build, R8 Mapping & App Bundle Signing
1. Verify release keystore properties exist (`keystore.properties` excluded from VCS).
2. Build signed AAB: `./gradlew bundleRelease`
3. Verify release artifacts generated cleanly:
   - App Bundle: `app/build/outputs/bundle/release/app-release.aab`
   - ProGuard/R8 Deobfuscation Mapping (upload to Play Console for crash stack deobfuscation): `app/build/outputs/mapping/release/mapping.txt`
   - Native debug symbols (`debugSymbolLevel = "FULL"`): `app/build/outputs/native-debug-symbols/release/native-debug-symbols.zip`
4. Run Play Console **Pre-launch report** across Android 8–15 devices (verifying `ar` RTL layout, `1080x1920` density rendering, `AdaptiveBannerAd`, and Play Billing sandbox purchases).
5. Publish staged rollout (`10% -> 25% -> 100%`) after verifying crash-free rate and ANR rate in Google Play Vitals.
