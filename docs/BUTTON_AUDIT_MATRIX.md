# VerdantPulse — Complete Button, Control & Feature Audit Matrix

**App**: VerdantPulse (`io.appfactory.verdantpulse` FOSS / `com.verdantpulse` Play)  
**Scope**: Every navigation tab, screen, top-bar action, FAB, button, chip, switch, slider, dialog, and native Android superpower audited against real source handlers and verified end-to-end on KVM Android Emulator (`fossDebug` + Maestro).

---

## 1. Global Navigation Bar (`AppRoot.kt` / `VerdantTab.kt`)

| Control / TestTag | Screen / Location | Expected Real Function | Code Status |
|---|---|---|---|
| `nav_care` | Bottom Bar | Switches to Care Queue (`care`) saving & restoring tab state | Verified |
| `nav_lux` | Bottom Bar | Switches to Ambient Light Meter (`lux`) | Verified |
| `nav_species` | Bottom Bar | Switches to Herbarium Library (`species`) | Verified |
| `nav_studio` | Bottom Bar | Switches to Botanical Studio (`studio`) | Verified |
| `nav_settings` | Bottom Bar | Switches to Settings & Herbarium (`settings`) | Verified |

---

## 2. Care Queue Screen & Add Plant Dialog (`CareQueueScreen.kt`, `AddPlantDialog.kt`)

| Control / TestTag | Screen / Location | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_water_<plantId>` | Care Queue Card | Logs watering (`lastWateredEpochDay = today`), clears snooze, writes `CareLogEntry(WATERED)` in Room, recalculates cadence & due count | Verified |
| `btn_snooze_<plantId>` | Care Queue Card | Snoozes plant `+2d` (`snoozedUntilEpochDay = today + 2`), writes `CareLogEntry(SNOOZED)` in Room | Verified |
| `btn_mist_<plantId>` | Care Queue Card (when `mistingEnabled`) | Logs misting (`lastMistedEpochDay = today`), writes `CareLogEntry(MISTED)` in Room | Verified (added `testTag` + localized banner) |
| `btn_delete_<plantId>` | Care Queue Card | Opens `DeletePlantConfirmDialog` for confirmation | Verified (added `testTag`) |
| `btn_confirm_delete_plant` | Delete Plant Dialog | Deletes plant from Room DB and updates queue + banner | Verified (added `testTag`) |
| `btn_cancel_delete_plant` | Delete Plant Dialog | Dismisses dialog without modifying Room DB | Verified (added `testTag`) |
| `fab_add_plant` | Care Queue FAB | Opens `AddPlantDialog` | Verified |
| `btn_empty_add_plant` | Empty Conservatory Card | Opens `AddPlantDialog` when queue is empty | Verified (added `testTag`) |
| `btn_empty_restore_sample` | Empty Conservatory Card | Restores starter 3 plants & 4 rooms into Room DB | Verified (added `testTag`) |
| `input_plant_nickname` | Add Plant Dialog | Edits houseplant nickname | Verified |
| `input_add_species_filter` | Add Plant Dialog | Filters 207+ species presets live by common/botanical name | Verified (added `testTag`) |
| `chip_add_species_<id>` | Add Plant Dialog | Pre-fills species watering interval, substrate & misting default | Verified (added `testTag`) |
| `chip_add_room_<id>` | Add Plant Dialog | Assigns target room microclimate (localized starter room names) | Verified (added `testTag`) |
| `chip_add_pot_material_<material>` | Add Plant Dialog | Selects pot material multiplier (`TERRACOTTA`, `CERAMIC_GLAZED`, etc.) | Verified (added `testTag`) |
| `chip_add_pot_size_<size>` | Add Plant Dialog | Selects pot size multiplier (`TINY`..`XL`) | Verified (added `testTag`) |
| `btn_decrease_watering_days` / `btn_increase_watering_days` | Add Plant Dialog | Adjusts `baseWateringDays` in `[2..45]` | Verified (added `testTag`) |
| `switch_misting_reminders` | Add Plant Dialog | Toggles `mistingEnabled` for new plant | Verified (added `testTag`) |
| `btn_save_plant` | Add Plant Dialog | Persists `OwnedPlant` in Room DB and shows localized added banner | Verified |
| `btn_cancel_add_plant` | Add Plant Dialog | Closes dialog and clears pending species preselection | Verified (added `testTag`) |

---

## 3. Ambient Light Meter (`LuxMeterScreen.kt`, `LuxMeterDial.kt`)

| Control / TestTag | Screen / Location | Expected Real Function | Code Status |
|---|---|---|---|
| `sim_lux_live` | Sensor Mode Chips | Switches to live `TYPE_LIGHT` sensor reading (or baseline if none) | Verified |
| `sim_lux_low` | Sensor Mode Chips | Simulates `480 lx` (`Low Light`) and updates dial, owned fits & species matches | Verified |
| `sim_lux_medium` | Sensor Mode Chips | Simulates `1,950 lx` (`Medium Indirect`) | Verified |
| `sim_lux_bright` | Sensor Mode Chips | Simulates `4,520 lx` (`Bright Indirect`) | Verified |
| `sim_lux_direct` | Sensor Mode Chips | Simulates `11,840 lx` (`Direct Sun`) | Verified |
| `slider_lux_calibration` | Calibration Slider | Adjusts `luxCalibrationFactor` (`0.5x..2.0x`), persists to DataStore, recalculates smoothed lx/fc | Verified (added `testTag`) |
| `btn_save_lux_<roomId>` | Save to Room Chips | Persists measured lux & fc to `RoomMicroclimate` in Room DB and displays localized confirmation | Verified |

---

## 4. Herbarium Library (`SpeciesLibraryScreen.kt`)

| Control / TestTag | Screen / Location | Expected Real Function | Code Status |
|---|---|---|---|
| `input_species_search` | Search Field | Filters 207 bundled species by common name, botanical name, or family | Verified |
| `chip_pet_safe` | Filter Chips | Toggles `petSafeOnly` filter and updates match count | Verified |
| `chip_light_zone_<zone>` | Filter Chips | Filters species by `idealLightZone` or `acceptedLightZones` | Verified (added `testTag`) |
| `btn_clear_species_filters` | Empty Search Card | Clears search query, pet-safe filter, and zone filter | Verified (added `testTag`) |
| `btn_add_species_<id>` | Species Card | Sets preselected species, switches to `CARE` tab, and opens `AddPlantDialog` prefilled | Verified |

---

## 5. Botanical Studio (`ProStudioScreen.kt`, `ProStudioPanels.kt`, `BotanicalComponents.kt`)

| Control / TestTag | Screen / Location | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_unlock_pro_preview` | Free Upgrade Gate | Navigates to `SubscriptionScreen` (`subscription`) | Verified |
| `studio_tab_propagation` | Pro Studio Tabs | Opens Propagation & Growth Studio panel | Verified |
| `studio_tab_npk` | Pro Studio Tabs | Opens NPK & Repotting Planner panel | Verified |
| `studio_tab_matrix` | Pro Studio Tabs | Opens Multi-Room Microclimate Matrix panel | Verified |
| `studio_tab_caresheet` | Pro Studio Tabs | Opens Plant-Sitter PDF & Card Studio panel | Verified |
| `input_prop_title` / `input_prop_species` | New Cutting Form | Sets cutting project title and species name | Verified (added `testTag`) |
| `chip_prop_medium_<medium>` | New Cutting Form | Selects `PropagationMedium` (`WATER`, `SPHAGNUM_MOSS`, `PERLITE`, `LECA`, `AROID_SOIL`) | Fixed & Verified (added medium picker chips) |
| `btn_create_propagation` | New Cutting Form | Inserts new `PropagationProject` + baseline `GrowthMilestoneEntry` in Room | Verified |
| `slider_prop_compare` | Propagation Card | Adjusts side-by-side baseline vs latest root comparison split (RTL-aware) | Verified (added `testTag`) |
| `btn_advance_prop_<id>` | Propagation Card | Records next `PropagationStage` milestone (`+12 mm` root length, `+1` leaf) in Room | Verified |
| `btn_mark_fed_<plantId>` | NPK & Repot Card | Logs NPK feeding in Room (disabled automatically during Winter dormancy pause) | Verified (added `testTag` + localized NPK copy) |
| `btn_mark_repotted_<plantId>` | NPK & Repot Card | Updates `lastRepottedEpochDay = today` and logs `CareLogEntry(REPOTTED)` | Verified (added `testTag` + localized repot copy) |
| `btn_relocate_<plantId>` | Microclimate Match Card | Moves plant to suggested optimal room in Room DB and recomputes Harmony score | Verified (localized summary notes) |
| `input_new_room_name` | Rooms Card | Enters new room name | Verified (added `testTag`) |
| `chip_window_dir_<dir>` | Rooms Card | Selects `WindowDirection` (`NORTH`, `EAST`, `SOUTH`, `WEST`, `INTERIOR`, `GROW_LIGHT`) | Verified (added `testTag`) |
| `btn_add_room` | Rooms Card | Upserts `RoomMicroclimate` in Room DB; disabled when name is blank to prevent silent no-op | Fixed & Verified (`enabled = newRoomName.isNotBlank()`) |
| `input_sitter_title` / `input_sitter_dates` / `input_sitter_notes` | Care Sheet Studio | Edits printable care sheet title, dates, and instructions; updates live markdown preview | Verified (added `testTag` + localized defaults) |
| `btn_export_pdf` | Care Sheet Studio | Renders & saves real `PdfDocument` in `cacheDir/exports/` | Verified (localized summary & canvas labels) |
| `btn_export_png` | Care Sheet Studio | Renders & saves real PNG card in `cacheDir/exports/` | Verified (localized summary & canvas labels) |
| `btn_share_caresheet` | Care Sheet Studio | Launches `ACTION_SEND` chooser via `FileProvider` for generated PDF/PNG | Verified (added `testTag`) |

---

## 6. Settings, Subscription, Auth & Legal (`SettingsScreen.kt`, `SubscriptionScreen.kt`, `AuthScreen.kt`, `AccountDialogs.kt`, `LegalInfoDialogs.kt`)

| Control / TestTag | Screen / Location | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_export_local_backup` | Offline Privacy Card (FOSS) | Exports full JSON snapshot to cache and updates summary | Verified (added `testTag`) |
| `btn_open_auth` | Account Card (Play) | Navigates to `AuthScreen` (`auth`) | Verified |
| `btn_sync_now` / `btn_logout` / `btn_delete_account` | Signed-In Account Card (Play) | Runs cloud sync / opens logout confirm / opens 2-step delete + reauth dialogs | Verified |
| `btn_open_subscription` | Plan & Membership Card | Navigates to `SubscriptionScreen` (`subscription`) | Verified |
| `btn_sub_back` | Subscription Top Bar | Pops back to Settings | Verified (added `testTag`) |
| `plan_card_monthly` / `plan_card_yearly` / `plan_card_lifetime` | Subscription Plans | Selects billing tier option and updates CTA label | Verified |
| `btn_upgrade_plan` / `btn_restore_purchases` / `btn_sub_manage` | Subscription Actions (Play) | Previews/initiates upgrade, restores purchases, or opens Play Subscriptions | Verified |
| `btn_sub_terms` / `btn_sub_privacy` | Subscription Legal Links | Opens Terms of Service / Privacy Policy dialog | Verified (added `testTag`) |
| `chip_theme_system` / `chip_theme_light` / `chip_theme_dark` | App Preferences | Persists `ThemeMode` in DataStore and updates app theme immediately | Verified |
| `switch_dynamic_color` | App Preferences | Toggles Material You dynamic color in DataStore | Verified |
| `chip_light_unit_foot_candles` / `chip_light_unit_lux` | App Preferences | Persists `LightUnit` (`fc` vs `lx`) and updates Lux Meter primary readout | Verified (added `testTag`) |
| `switch_haptics` | App Preferences | Toggles watering haptic feedback in DataStore | Verified |
| `switch_southern_hemisphere` | App Preferences | Toggles Southern Hemisphere seasonal inversion in DataStore | Verified |
| `chip_season_auto` / `chip_season_<season>` | App Preferences | Persists seasonal evapotranspiration override and updates Care & NPK schedules | Verified (added `testTag`) |
| `btn_language_picker` | Language Card | Opens `LanguagePickerDialog` with System Default + all 13 locales | Verified |
| `lang_option_<tag>` / `btn_language_cancel` | Language Picker Dialog | Applies per-app locale via `AppLocaleManager.setApplicationLocale` | Verified (added `testTag`) |
| `btn_export_json` | Data & Privacy Card | Generates JSON backup file in `cacheDir/exports/` & displays byte/char count | Verified |
| `btn_share_backup_file` | Data & Privacy Card | Shares exported JSON file via `FileProvider` | Verified (added `testTag`) |
| `btn_restore_sample` | Data & Privacy Card | Re-seeds starter plants & rooms into Room DB | Verified (added `testTag`) |
| `input_restore_json` / `btn_restore_pasted_json` | Data & Privacy Card | Validates schema & sanitizes fields transactionally to restore Room + DataStore | Verified (added `testTag`) |
| `btn_import_json_file` | Data & Privacy Card | Launches `OpenDocument` SAF file picker (`<= 512 KB` JSON) | Verified |
| `btn_clear_export_cache` -> `btn_clear_cache_confirm` | Data & Privacy Card | Confirms and deletes cached PDF/PNG/JSON export files | Verified (added `testTag`) |
| `btn_privacy_policy` / `btn_terms_of_service` | Data & Privacy Card | Opens localized in-app legal dialogs (`btn_legal_close`) | Verified |
| `btn_studio_privacy_link` / `btn_dialog_online_privacy` | Data & Privacy / Legal Dialog | Opens online Privacy Policy URL safely with fallback status message | Verified |
| `btn_rate_app` / `btn_share_app` / `btn_send_feedback` / `btn_open_source_licenses` | About & Growth Card | Opens GitHub/Play listing, system share sheet, GitHub Issues, or Apache 2.0 licenses dialog | Verified (added `testTag`) |
| `section_developer_preview` | Developer & Preview Card | Expands/collapses Free <-> Pro Preview toggle | Verified |
| `switch_pro_preview` | Developer & Preview Card | Switches `AppTier.FREE <-> AppTier.PRO` in `LocalPreviewEntitlementRepository` | Verified |
| `btn_auth_back` / `btn_google_signin` / `chip_auth_signin` / `chip_auth_signup` / `btn_forgot_password` / `btn_email_auth_submit` / `btn_auth_continue_offline` | Auth Screen (Play) | Complete Google Credential Manager + Email/Password sign-in, signup, reset, and offline bypass | Verified |

---

## 7. Native Android Superpowers (`platform/`)

| Feature | Component | Real Implementation | Status |
|---|---|---|---|
| Glance Home Widget | `WateringQueueWidget` + `MarkPlantWateredAction` | Displays top 4 care queue plants with 1-tap `Water` callback updating Room DB & widget | Verified |
| Quick Settings Tile | `QuickLuxTileService` | Opens `MainActivity` directly to `lux` tab using `PendingIntent` on API 34+ | Verified |
| App Shortcuts | `res/xml/shortcuts.xml` + `src/play/res/xml/shortcuts.xml` | `Measure Light` (`lux`) & `Log Watering` (`care`); fixed Play flavor `targetPackage` (`com.verdantpulse`) | Fixed & Verified |
