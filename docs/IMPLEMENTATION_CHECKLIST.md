# Screen implementation checklist (design-reference → Compose)

| # | Reference | Compose | Honest-state notes |
|---|---|---|---|
| 1 | 01_splash_screen | `SplashScreen` | version/model header; floating glass sphere, reveal animation |
| 2 | 02_welcome | `WelcomeScreen` | preview bezel shows phone clock; demo entry |
| 3 | 03_bluetooth_permissions | `PermissionsScreen` | real runtime permission request; notification mirroring explained as unavailable |
| 4 | 04_find_your_watch | `FindWatchScreen` | real scan; "Likely PRISM" not "Verified"; retry, BT-off, no-permission states |
| 5 | 05_successful_connection | `ConnectedScreen` | battery/model/firmware from device or "Not reported" |
| 6 | 06_home_dashboard | `HomeScreen` | dock, quick actions, telemetry with provenance |
| 7 | 07_watch_face_studio | `FaceStudioScreen` | 20 presets; 10 palettes; seconds/24h/accent controls; local save; CA3 template/photo builder; validated `02 8E` upload after WA37V1 handshake |
| 8 | 08_boot_animation_studio | `BootStudioScreen` | 8 local styles and full editor; PRISM-only visibility gated by WA37V1 handshake; watch flash remains disabled |
| 9 | 09_full_screen_animation_preview | `AnimPreviewScreen` | Local preview; PRISM-only visibility gated; Apply disabled |
| 10 | 10_prism_appearance_studio | `AppearanceScreen` | transparency applies live app-wide; light/dark |
| 11 | 11_watch_settings | `WatchSettingsScreen` | local preview only; "Forget watch" instead of reset |
| 12 | 12_notifications_centre | `NotificationsScreen` | explicit Android notification-listener permission; per-app switches; supported app forwarding over verified UART |
| 13 | 13_health_dashboard | `HealthScreen` | standard/live WA37V1 HR and steps when received; one-minute local HR history; unsupported metrics never fabricated |
| 14 | 14_sports_and_activity | `SportsScreen` | searchable 119-item boAt Crest reference catalogue; entries are not WA37V1 commands; real history unavailable |
| 15 | 15_synchronization_centre | `SyncScreen` | re-reads battery/device info; verified WA37V1 time, vibration, live HR/steps and test notification controls |
| 16 | 16_device_information | `DeviceInfoScreen` | DIS values or "Not reported" |
| 17 | 17_firmware_and_updates | `FirmwareScreen` | PRISM-only visibility gated; firmware/OTA controls disabled; Realtek DFU never touched |
| 18 | 18_diagnostics | `DiagnosticsScreen` | real services, capabilities, log, share report |
| 19 | 19_saved_customizations | `SavedScreen` | DataStore-backed edit/duplicate/delete |
| 20 | 20_profile_and_settings | `ProfileScreen` | editable name, theme, demo toggle |
| W1–W6 | prism_os_* (6 watch designs) | `WatchUiPrototypeScreen` | six-page phone prototype; hidden until WA37V1 handshake; not firmware installed on watch |

Design-reference `components/*.html` (button, card, slider, toggle, typography) are cited in the Markdown but were **not in the ZIP**;
components were derived from the screens' Tailwind classes instead.
