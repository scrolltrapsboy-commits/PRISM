# Screen implementation checklist (design-reference → Compose)

| # | Reference | Compose | Honest-state notes |
|---|---|---|---|
| 1 | 01_splash_screen | `SplashScreen` | version/model header; floating glass sphere, reveal animation |
| 2 | 02_welcome | `WelcomeScreen` | preview bezel shows phone clock; demo entry |
| 3 | 03_bluetooth_permissions | `PermissionsScreen` | real runtime permission request; notification mirroring explained as unavailable |
| 4 | 04_find_your_watch | `FindWatchScreen` | real scan; "Likely PRISM" not "Verified"; retry, BT-off, no-permission states |
| 5 | 05_successful_connection | `ConnectedScreen` | battery/model/firmware from device or "Not reported" |
| 6 | 06_home_dashboard | `HomeScreen` | dock, quick actions, telemetry with provenance |
| 7 | 07_watch_face_studio | `FaceStudioScreen` | Digital/Analog/Minimal preview; Apply disabled (no transfer) |
| 8 | 08_boot_animation_studio | `BootStudioScreen` | 8 styles, text, font, size, spacing, align, speed, theme; Update Watch disabled |
| 9 | 09_full_screen_animation_preview | `AnimPreviewScreen` | Apply disabled |
| 10 | 10_prism_appearance_studio | `AppearanceScreen` | transparency applies live app-wide; light/dark |
| 11 | 11_watch_settings | `WatchSettingsScreen` | local preview only; "Forget watch" instead of reset |
| 12 | 12_notifications_centre | `NotificationsScreen` | local prefs; "Not delivering" |
| 13 | 13_health_dashboard | `HealthScreen` | real HR only; others unsupported/demo |
| 14 | 14_sports_and_activity | `SportsScreen` | modes unverified; history unavailable |
| 15 | 15_synchronization_centre | `SyncScreen` | Synchronize Now re-reads battery + device info |
| 16 | 16_device_information | `DeviceInfoScreen` | DIS values or "Not reported" |
| 17 | 17_firmware_and_updates | `FirmwareScreen` | all update controls disabled |
| 18 | 18_diagnostics | `DiagnosticsScreen` | real services, capabilities, log, share report |
| 19 | 19_saved_customizations | `SavedScreen` | DataStore-backed edit/duplicate/delete |
| 20 | 20_profile_and_settings | `ProfileScreen` | editable name, theme, demo toggle |
| W1–W6 | prism_os_* (6 watch designs) | `WatchUiPrototypeScreen` | one pager of six labelled prototype pages |

Design-reference `components/*.html` (button, card, slider, toggle, typography) are cited in the Markdown but were **not in the ZIP**;
components were derived from the screens' Tailwind classes instead.
