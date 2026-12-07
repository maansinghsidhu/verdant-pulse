# VerdantPulse — Deep QA Button, Feature & 13-Language Visual Audit Report

- **Branch**: `feat/deep-qa-button-i18n-audit` (PR #7 -> `main`)
- **Verified Green CI Run**: [`47724686388`](https://github.com/maansinghsidhu/verdant-pulse/actions/runs/47724686388)
- **Emulator Target**: Android API 33 (`google_apis`, `x86_64`, `pixel_6`, KVM hardware acceleration)
- **App Flavors Verified**: `foss` (`io.appfactory.verdantpulse`, zero GMS/Firebase/Billing verified) & `play` (`com.verdantpulse`, R8 release build verified)

---

## 1. Executive Summary

A full-stack interactive button, feature, and 13-language visual QA audit was executed across VerdantPulse using:
1. **Stage 1 Static & Unit/Robolectric Suite**: `spotlessCheck`, `detekt`, `compileFossDebugKotlin`, `testFossDebugUnitTest`, `compilePlayDebugKotlin`, `testPlayDebugUnitTest`, and `fossReleaseRuntimeClasspath` purity check (`2m 13s`, PASS).
2. **Stage 2 Dual-Flavor R8 Release & KVM Maestro E2E**: `assembleFossRelease`, `assemblePlayRelease`, `assembleFossDebug`, 5 end-to-end Maestro flows covering 49 captured UI/button states, plus a 13-locale (`en`, `es`, `pt-BR`, `fr`, `de`, `it`, `ja`, `ko`, `zh-CN`, `hi`, `id`, `tr`, `ar`) cold-launch + settings screenshot sweep (`15m 59s`, PASS).

All 5 Maestro E2E suites (`01-smoke-launch`, `02-care-queue-and-add-plant`, `03-lux-meter-and-species`, `04-pro-studio-full-flow`, `05-settings-prefs-backup-legal`) passed with **0 failures** (`time="346.877s"`), zero `FATAL EXCEPTION` entries across all 13 locales, and all 49 button screenshots + 26 i18n screenshots visually inspected.

---

## 2. Root-Cause Defects Found & Fixed During Audit

| # | Area | Root Cause Found | Fix Applied | Verification |
|---|---|---|---|---|
| 1 | `AlertDialog` Window Semantics (`CareQueueScreen`, `LegalInfoDialogs`, `SettingsScreen`, `AccountDialogs`, `AuthScreen`) | Compose `AlertDialog` renders in a separate `DialogWindowProvider` window outside `AppRoot`'s `Scaffold`, so `semantics { testTagsAsResourceId = true }` on `AppRoot` did not expose dialog button `testTag`s (`btn_legal_close`, `btn_confirm_delete_plant`, `btn_language_cancel`, `btn_clear_cache_confirm`, etc.) to accessibility / UiAutomator / Maestro. | Added `@OptIn(ExperimentalComposeUiApi::class)` and `Modifier.semantics { testTagsAsResourceId = true }` to all 8 remaining `AlertDialog`s (`DeletePlantConfirmDialog`, `LegalDocumentDialog`, `ClearCacheDialog`, `LanguagePickerDialog`, `LogoutConfirmDialog`, `DeleteAccountTwoStepDialog`, `ReauthForDeleteDialog`, `ForgotPasswordDialog`). Extracted `DeleteAccountConfirmButton` to satisfy Detekt `LongMethod`. | All dialog flows (`02`, `04`, `05`) passed in Maestro KVM CI (`07_care_delete_dialog`, `25_legal_terms_dialog`, `40_settings_language_picker`, `46_settings_privacy_dialog`, `47_settings_licenses_dialog`). |
| 2 | Ambient Lux Preset Concurrency & Smoothing (`AndroidLuxSensorSource`, `LuxMeterViewModel`) | Updating `simulatedPreset` / `feedback` re-triggered `LuxMeterViewModel.uiState`'s 4-way `combine` before `readings` updated, re-feeding the previous `2850 lx` reading into `LuxMeterSampleAccumulator` so `[2850, 480]` averaged to `155 fc` (`Medium Indirect`) instead of `45 fc` (`Low Light`). | Replaced `combine` in `AndroidLuxSensorSource` with `simulatedLux.flatMapLatest` so simulated overrides immediately cancel live sensor emissions; isolated `LuxMeterSampleAccumulator` to `(readings, calibrationFactor)` via `smoothedReadingFlow`. Added regression tests in `LuxMeterViewModelTest`. | Unit tests pass; `09_lux_low` (`45 fc`), `10_lux_medium` (`181 fc`), `11_lux_bright` (`420 fc`), `12_lux_direct` (`1100 fc`), and `13_lux_live` (`265 fc`) verified visually. |
| 3 | Lux Meter Preset / Room Clipping & Dial Readout Overlap (`LuxMeterScreen`, `LuxMeterDial`) | `LuxPresetChipsRow` and `LuxSaveToRoomRow` used horizontal scroll `Row`s, clipping `Direct (1100 fc)` and `South Living Window` off the right edge; `LuxDialCenterReadout` top padding (`84.dp`) placed the readout slightly overlapping the dial center hub; `LuxControlCard` feedback sat below the bottom bar when wrapped. | Converted `LuxPresetChipsRow` and `LuxSaveToRoomRow` to `FlowRow`; increased `LuxDialCenterReadout` top padding to `136.dp` cleanly below the needle hub; moved `uiState.feedbackMessage` directly below `lux_controls_title`. | Verified in `09_lux_low.png`–`14_lux_saved_room.png`: zero overlap, all 5 presets and 4 rooms visible without horizontal cutoff, feedback immediately visible. |
| 4 | German & Italian Bottom Nav Truncation (`values-de`, `values-it`) | Visual inspection of `de_01_home.png`/`de_02_settings.png` and `it_02_settings.png` showed `Einstellungen` truncating to `Einstellun...` and `Impostazioni` truncating to `Impostazi...` in the 5-tab `NavigationBar`. | Updated `nav_settings` to `Optionen` (`de`) and `Opzioni` (`it`). | Verified in `de_02_settings.png` and `it_02_settings.png`: full labels render cleanly with zero ellipsis. |
| 5 | Arabic Locale Digit Formatting in `LocalizationTest` | `LocalizationTest.allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors` checked `pdfSummary.contains("24")`, whereas `Resources.getString` with `Locale.forLanguageTag("ar")` formats `%1$d` using Arabic-Indic numerals (`٢٤`). `createLocalizedContext` also mutated JVM default locale across tests. | Asserted `String.format(Locale.forLanguageTag(locale.languageTag), "%d", ...)` for size and room counts and restored `Locale.setDefault` in `finally` blocks. | `testFossDebugUnitTest` & `testPlayDebugUnitTest` pass across all 13 locales. |
| 6 | Maestro Screenshot Collection & Pet-Safe Sort Assertion (`run_maestro.sh`, `.maestro/*.yaml`) | Nested paths in `takeScreenshot` were saved under `~/.maestro/tests/` and missed by `find . -maxdepth 1`; `03-lux-meter-and-species.yaml` asserted `Orbifolia Prayer Plant` immediately after `chip_pet_safe` even though 97 pet-safe species sort alphabetically (`African Violet`..). | Flattened `takeScreenshot` names, updated `run_maestro.sh` to collect PNGs from Maestro output directories (`--test-output-dir`, `debug/`, `~/.maestro`) while excluding `app/build/`, and updated `03-lux-meter-and-species.yaml` to assert `African Violet` on `chip_pet_safe` (testing `Orbifolia Prayer Plant` after searching `Orbifolia`). | All 49 named button screenshots (`00_`–`48_`) and `buttons_contact_sheet.png` collected cleanly; 5/5 flows pass. |

---

## 3. 13-Language Visual & RTL Audit (`en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar`)

Every locale was installed on the API 33 emulator via `adb shell cmd locale set-app-locales`, launched cold to Care Queue (`_01_home.png`), and deep-linked to Settings (`_02_settings.png`), with logcat checked for `FATAL EXCEPTION`.

| Locale | Home (`_01_home`) | Settings (`_02_settings`) | Visual / Layout Notes |
|---|---|---|---|
| `en` (English) | Pass | Pass | Baseline typography, `0 due`, `Water` / `+2d` / `Mist Now` buttons fit cleanly. |
| `es` (Español) | Pass | Pass | `PulsoVerde`, `Cuidado \| Lux \| Especies \| Estudio \| Ajustes` zero clipping. |
| `pt-BR` (Português) | Pass | Pass | `PulsoVerde`, `Cuidados \| Lux \| Espécies \| Estúdio \| Ajustes` clean wrap on plant details. |
| `fr` (Français) | Pass | Pass | `PoulsVert`, `Soins \| Lux \| Espèces \| Studio \| Paramètres` zero clipping. |
| `de` (Deutsch) | Pass | Pass | `GrünPuls`, `Pflege \| Lux \| Arten \| Studio \| Optionen` (fixed truncation). |
| `it` (Italiano) | Pass | Pass | `PolsoVerde`, `Cura \| Lux \| Specie \| Studio \| Opzioni` (fixed truncation). |
| `ja` (日本語) | Pass | Pass | `ヴァーダントパルス`, crisp CJK wrapping, `お世話 \| 照度計 \| 植物図鑑 \| スタジオ \| 設定`. |
| `ko` (한국어) | Pass | Pass | `버던트펄스`, clean Hangul spacing, `관리 \| 조도 \| 도감 \| 스튜디오 \| 설정`. |
| `zh-CN` (简体中文) | Pass | Pass | `翠脉`, balanced card density, `养护 \| 测光 \| 图鉴 \| 工作室 \| 设置`. |
| `hi` (हिन्दी) | Pass | Pass | `हरितपल्स`, Devanagari matras unclipped, `देखभाल \| प्रकाश \| प्रजातियाँ \| स्टूडियो \| सेटिंग्स`. |
| `id` (Bahasa Indonesia) | Pass | Pass | `VerdantPulse`, `Rawat \| Lux \| Spesies \| Studio \| Setelan` zero clipping. |
| `tr` (Türkçe) | Pass | Pass | `YeşilNabız`, `Bakım \| Işık \| Türler \| Stüdyo \| Ayarlar` zero clipping. |
| `ar` (العربية, RTL) | Pass | Pass | `فيردانت بالس`, full RTL mirroring across cards, action row (`ري` / `+2ي` / `رش الآن`), FAB, switches, and bottom navigation bar; localized Arabic-Indic numerals (`٠ مستحق`). |

---

## 4. Button & Feature Coverage Summary (`00_`–`48_` Screenshots)

See [`BUTTON_AUDIT_MATRIX.md`](./BUTTON_AUDIT_MATRIX.md) for the complete control-by-control matrix. Key end-to-end flows verified in [`maestro-report.xml`](https://github.com/maansinghsidhu/verdant-pulse/actions/runs/47724686388):

- **Care Queue (`01`–`08`)**: Watering (`Velvet Orbifolia`), +2d snooze (`Conservatory Monstera`), misting (`Conservatory Monstera`), full `Add Houseplant` form (nickname, species filter, species chip, interval `+` stepper, misting switch, save), and two-step delete confirmation (`Desk Neon Pothos`).
- **Ambient Lux & Herbarium (`09`–`20`)**: All 5 presets (`Low`, `Medium`, `Bright`, `Direct`, `Live`), `Save to Room Microclimate` (`South Living Window`), `Pet-Safe` filter (`97 of 207`), `Low Light` zone filter (`15 of 207`), empty search state + `Clear Filters` (`207 of 207`), and `Species -> Add Houseplant` prefill (`Orbifolia Prayer Plant`).
- **Pro Botanical Studio & Plans (`21`–`38`)**: Free upgrade gate -> `VerdantPulse Plans` (`Monthly`, `Lifetime`, `Terms of Service` dialog, back nav) -> `Developer & Preview` (`Pro Preview` switch) -> `Propagation` (create `Hoya Cutting #1`, advance milestone `Ready to Pot (50 mm)`) -> `NPK & Repot` (winter dormancy pause respected on sensitive species, `Mark Fed` on `Desk Neon Pothos`, `Mark Repotted` on `Velvet Orbifolia`) -> `Microclimate` (`Harmony 53% -> 87%` after relocating plant, add `Sun Porch` room) -> `Care Sheet` (generate real PDF `340 KB` & PNG card `90 KB`).
- **Settings, Preferences, Backup & Legal (`39`–`48`)**: `LanguagePickerDialog` (`System Default` + 13 locales), `Dark` / `Light` theme toggle, `Summer` season override, `Export JSON` (`7525 bytes`), `Clear Export Cache` confirmation dialog, `Privacy Policy` dialog, `Open-Source Licenses` dialog, and `Manage Plan & Compare Features`.
