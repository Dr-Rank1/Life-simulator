# Production & Google Play Release Kit — Maisha: life simulator

This directory holds everything required to publish **Maisha: life simulator** (`com.maisha.game`) on the Google Play Store cleanly and safely.

## Folder Contents

| Path | Purpose | Play Console Mapping |
|---|---|---|
| [`play_store_listing.md`](./play_store_listing.md) | Store copy, ASO metadata (EN & SW), IAP SKUs, Data Safety & Content Rating guide | **Main store listing**, **App content**, **In-app products** |
| [`RELEASE_CHECKLIST.md`](./RELEASE_CHECKLIST.md) | Automated & manual sign-off report, keystore signing setup, Unity Ads / Play Games ID instructions | **Pre-release gate** & **App signing** |
| [`graphics/app_icon_512x512.png`](./graphics/app_icon_512x512.png) | High-res `512 × 512 px` 32-bit PNG store icon | **Store listing → App icon** |
| [`graphics/app_icon_1024x1024.png`](./graphics/app_icon_1024x1024.png) | Master `1024 × 1024 px` PNG emblem | Brand master / marketing |
| [`graphics/feature_graphic_1024x500.png`](./graphics/feature_graphic_1024x500.png) | `1024 × 500 px` Play Store Feature Graphic banner | **Store listing → Feature graphic** |
| [`screenshots/`](./screenshots/) | Live-device portrait phone screenshots captured across core gameplay tabs | **Store listing → Phone screenshots** |

## Quick Build Commands (From Repo Root)

1. Configure release secrets in `keystore.properties` and `gradle.properties` (never commit keystores or secret keys).
2. Run lint + full unit/UI tests + minified release APK & App Bundle:
   ```powershell
   .\gradlew.bat lintDebug testDebugUnitTest assembleRelease bundleRelease --console=plain
   ```
3. Upload the generated `.aab` from `app/build/outputs/bundle/release/app-release.aab` to **Google Play Console**.
