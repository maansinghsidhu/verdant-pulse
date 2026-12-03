# VerdantPulse

![VerdantPulse Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="verdant-pulse screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="verdant-pulse screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="verdant-pulse screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="verdant-pulse screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Offline houseplant care rhythm, live lux light meter & propagation journal — zero ads, zero subscriptions, 100% offline-first.**

[Website & App Showcase](https://maansinghsidhu.github.io/northfield-software-ltd/apps/verdant-pulse.html) · [GitHub Releases (FOSS APK)](https://github.com/maansinghsidhu/verdant-pulse/releases)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

VerdantPulse (`io.appfactory.verdantpulse`) is an open-source Android houseplant care companion built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Jetpack Glance.

---

## Key Features

### Free Tier (Generous, 100% Offline, Zero Ads)
- **Unlimited Plant Inventory**: Track pot material (terracotta, glazed ceramic, plastic, nursery, self-watering, glass), pot size, substrate mix, room tags, and custom soil dryness checks.
- **Seasonal Evapotranspiration Cadence Engine**: Dynamically recalculates watering intervals from pot porosity, pot volume, substrate drainage, room microclimate, and season (with Northern/Southern Hemisphere support).
- **Live Ambient Lux & Foot-Candle Light Meter**: Uses Android's `TYPE_LIGHT` sensor with a custom radial Canvas gauge, calibration slider, horticultural zone classifier (`Low`, `Medium`, `Bright Indirect`, `Direct Sun`), and instant plant-suitability matching.
- **207+ Bundled Offline Species Cards**: Searchable herbarium library with ideal foot-candle ranges, humidity targets, soil rules, and ASPCA pet-safety flags — zero internet required.
- **Today's Care Queue + Native Android Superpowers**:
  - **Glance Home Screen Widget** (*Today's Watering Queue* with 1-tap *Mark Watered*)
  - **Quick Settings Tile** (*Quick Lux Meter*)
  - **App Shortcuts** (*Measure Light*, *Log Watering*)
- **Offline JSON Backup & Restore**: Full local export and restore with zero account requirement.

### Pro Conservatory Studio (Local `Free <-> Pro Preview` Toggle Built-In)
- **Propagation & Growth Studio**: Track cutting milestones, root length (`mm`), rooting velocity (`mm/day`), and compare baseline vs. latest progress with an interactive split-plate slider.
- **Smart NPK Fertilizer & Repotting Planner**: Seasonal NPK dilution schedules with automatic winter dormancy auto-pause and repot readiness tracking.
- **Multi-Room Microclimate Matrix**: Cross-reference measured room lux & humidity against every plant's needs to detect mismatches and relocate plants in one tap.
- **Printable Plant-Sitter PDF & PNG Care Sheet Generator**: Export room-grouped watering guides and botanical care cards with pet-toxicity warnings.

---

## Privacy & Flavor Architecture

VerdantPulse builds two strictly isolated Android product flavors from one codebase:

| Aspect | `foss` (F-Droid / IzzyOnDroid / GitHub) | `play` (Google Play) |
|---|---|---|
| Core features & offline DB | 100% offline | 100% offline |
| Ads / Analytics / Trackers | **None** | **None** |
| `INTERNET` permission | **Not requested** | Optional (cloud backup & plan sync) |
| Google Play Services / Firebase | **Zero dependencies** | Isolated under `src/play/` (Tenant `verdant-pulse-18sp9` + Named Firestore `verdant-pulse`) |
| Account & Backup | Local JSON export/restore only | Optional Google Sign-In / Email + Cloud Sync + Account Deletion |
| Reproducible signing metadata | `dependenciesInfo` disabled | Standard Play AAB/APK |

---

## Build from Source

Requirements: JDK 17, Android SDK 35 (`compileSdk = 35`, `minSdk = 26`).

```bash
# Build & test the 100% FOSS debug APK
./gradlew testFossDebugUnitTest assembleFossDebug

# Build minified R8 release APKs (FOSS & Play)
./gradlew assembleFossRelease assemblePlayRelease
```

---

## License

Licensed under the [Apache License 2.0](LICENSE).
