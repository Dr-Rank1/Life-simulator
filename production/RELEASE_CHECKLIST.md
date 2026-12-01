# Production Release Checklist — Maisha: life simulator

**Application ID:** `com.maisha.game`  
**Version:** `1.0.1` (`versionCode = 2`)  
**Min / Target SDK:** `26` / `36`  
**Play Billing:** `8.0.0` (with `enableAutoServiceReconnection`)  
**Native Debug Symbols:** `FULL` configured in `app/build.gradle.kts` (note: app has no custom C/C++ code; bundled `.so` files come pre-stripped from AndroidX AARs)  
**Play Store Title:** `Maisha: life simulator`

---

## 1. Automated Verification Summary (Verified for v2 / 1.0.1)

| Check | Command | Verified Outcome |
|---|---|---|
| Full Unit & Robolectric UI Tests | `.\gradlew.bat testDebugUnitTest --console=plain` | **PASSED** — `110` suites, `674` tests, `0` failures, `0` errors, `0` skipped |
| Android Lint | `.\gradlew.bat lintDebug --console=plain` | **PASSED** — `0` errors |
| Signed Release App Bundle | `.\gradlew.bat bundleRelease --console=plain` | **PASSED** — signed `app-release.aab` (`13.74 MB`), verified with `jarsigner -verify` |
| Live Device Verification (`882aedd`) | `adb -s 882aedd install -r app-debug.apk` + `logcat -b crash -d` | **PASSED** — zero crashes across Slot Picker, Character Creation, Life, Career, Assets, People, and Actions (prior v1 device run) |

---

## 2. Hardening Applied

- **R8 & Resource Shrinking:** Enabled `isMinifyEnabled = true` and `isShrinkResources = true` for `release` in [`app/build.gradle.kts`](../app/build.gradle.kts), backed by keep rules in [`app/proguard-rules.pro`](../app/proguard-rules.pro) covering `kotlinx.serialization`, Hilt, Room, Google Play Billing, Google Mobile Ads, Play Games Services, and OkHttp.
- **JVM Heap:** Raised `org.gradle.jvmargs` in [`gradle.properties`](../gradle.properties) to `-Xmx4096m -XX:MaxMetaspaceSize=1024m` so R8 release optimization does not exhaust daemon heap.
- **Network Security:** Enforced `android:usesCleartextTraffic="false"` in [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) and verified all remote APIs in `data/remote/` use HTTPS. Fixed stale `USER_AGENT` and `PRIVACY_POLICY_URL` owner links to `Dr-Rank1/Life-simulator`.
- **Backup & Data Extraction Rules:** Added explicit [`backup_rules.xml`](../app/src/main/res/xml/backup_rules.xml) and [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml) for Android 12+ (`targetSdk = 36`).
- **Ads & SDK Safety:** Fixed recomposition ad reloading in `AdaptiveBannerAd.kt` so `loadAd(...)` runs once per ad unit rather than on every recomposition; migrated `admobAppId` and `playGamesAppId` into `manifestPlaceholders`. Replaced `e.printStackTrace()` calls in `PlayGamesService.kt` with `Log.w`.
- **Store Graphics & Listing Kit:** Prepared `production/graphics/app_icon_512x512.png`, `production/graphics/feature_graphic_1024x500.png` (24-bit RGB, no alpha), `production/screenshots/`, and `production/play_store_listing.md`.

---

## 3. External Console Credentials Needed Before Play Console Upload

These credentials are owned by your Google Play Console / AdMob account and **must not** be committed to Git (`keystore.properties`, `*.jks`, and `*.keystore` are excluded in `.gitignore`):

1. **Upload Keystore (`keystore.properties` at repo root):**
   Generate a keystore (back it up safely + enroll in Play App Signing):
   ```powershell
   keytool -genkey -v -keystore maisha-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias maisha_upload
   ```
   Create `keystore.properties` at the repository root:
   ```properties
   storeFile=maisha-upload.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=maisha_upload
   keyPassword=YOUR_KEY_PASSWORD
   ```
2. **Production AdMob IDs (`gradle.properties` or `-P` flags during release build):**
   Without these properties, `release` keeps `AD_INTERSTITIAL`, `AD_REWARDED`, and `AD_BANNER` empty (ads cleanly disabled, zero sample ads shipped):
   ```properties
   ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
   ADMOB_INTERSTITIAL=ca-app-pub-XXXXXXXXXXXXXXXX/1111111111
   ADMOB_REWARDED=ca-app-pub-XXXXXXXXXXXXXXXX/2222222222
   ADMOB_BANNER=ca-app-pub-XXXXXXXXXXXXXXXX/3333333333
   ```
3. **Google Play Games Services v2 (`gradle.properties` & `LeaderboardIds.kt`):**
   Set `PLAY_GAMES_APP_ID` in `gradle.properties` and replace the 4 `CgkI_placeholder_*` constants in [`LeaderboardIds.kt`](../app/src/main/java/com/maisha/game/data/remote/LeaderboardIds.kt) once created in Play Console.
4. **Google Play In-App Products:**
   Create active SKUs in Play Console matching [`BillingProducts.kt`](../app/src/main/java/com/maisha/game/billing/BillingProducts.kt): `dynasty_cash_starter`, `dynasty_cash_fortune`, `dynasty_cash_tycoon`, `unlock_ad_free`, and `unlock_creator_pass`.
5. **Final Signed Bundle Build:**
   ```powershell
   .\gradlew.bat bundleRelease --console=plain
   ```
   Upload `app/build/outputs/bundle/release/app-release.aab` to Play Console Internal Testing first, verify IAP test purchases & Play Games sign-in, then promote to Production.
