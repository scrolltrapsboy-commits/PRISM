# PRISM Companion (native Android)

Native Kotlin / Jetpack Compose companion app for the boAt Ultima Prism (KaHa WA37V1, BLE name `PRISM_8E23`),
implementing the supplied **PRISM OS – White Liquid Glass** design system. No WebView; every screen is Compose.

> **Build status: source complete, NOT yet compiled.** The authoring environment had no Android SDK, Gradle distribution or network,
> so no APK exists yet. GitHub Actions is configured to compile, test and produce it. See `docs/VERIFICATION_REPORT.md`.

## Get the APK from GitHub (browser only)
1. Create a GitHub repository and upload / push this whole folder (keep the `.github` folder).
2. Open the **Actions** tab and select **Android APK Build**.
3. If it has not started, click **Run workflow** (it also runs on every push to `main` and on pull requests).
4. Wait for a green run.
5. Open the run and download the artifact **PRISM-Companion-Debug-APK**.
6. Unzip it and install `app-debug.apk` on your Android phone (allow "install unknown apps").

The wrapper JAR (`gradle/wrapper/gradle-wrapper.jar`) could not be downloaded when this project was prepared. The workflow detects its absence
and regenerates the official wrapper with Gradle 8.9 before building. If you build locally, run `gradle wrapper --gradle-version 8.9` once.
If the first run fails, download the **PRISM-Companion-Build-Logs** artifact and share it; compile errors can only be found by a real build.

## Local build
JDK 17 + Android SDK 35: `./gradlew testDebugUnitTest assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.

## Architecture (`app/src/main/java/com/prism/companion`)
| Package | Role |
|---|---|
| `designsystem` | Tokens (colours, type, spacing, shapes, motion), glass modifier, reusable components, icon map |
| `navigation` | Route table, `Nav` helper, animated NavHost (21 destinations) |
| `bluetooth` | `BleManager` (scan, GATT, notifications, timeouts, bounded exponential reconnect), `GattQueue`, parsers, UUIDs |
| `capabilities` | `CapabilityEngine`: capabilities derived only from discovered services and received data |
| `storage` | DataStore persistence: devices, preferences, faces, boot animations, appearance presets, event log |
| `prismos` | Local watch-face and boot-animation previews (8 animation styles) |
| `ui` | The 20 Companion screens + watch-UI prototype |
| `core` | `Reading` (value + provenance: DEVICE / DEMO / NONE) |

## Screens
All 20: Splash, Welcome, Bluetooth Permissions, Find Your Watch, Successful Connection, Home, Watch Face Studio, Boot Animation Studio,
Full-Screen Animation Preview, Appearance Studio, Watch Settings, Notifications Centre, Health, Sports & Activity, Sync Centre,
Device Information, Firmware & Updates, Diagnostics, Saved Customizations, Profile & Settings.
The six watch-side references are combined in **PRISM OS Watch UI** (Home → "Open PRISM OS Watch UI"): a labelled prototype, not firmware.
Originals are preserved in `design-reference/`; per-screen mapping is in `docs/IMPLEMENTATION_CHECKLIST.md`.

## Design system
Tokens in `designsystem/Tokens.kt` are transcribed from the supplied Markdown (light + dark palettes, type scale, spacing, 24/16/pill radii,
120/280/180 ms motion). Glass = translucent fill + hairline border + inner highlight + soft shadow. Real backdrop blur is not available in
Compose for arbitrary content, so blur is used only on decorative layers (Android 12+; ignored on older versions). Glass transparency is user-tunable.
**Fonts:** Wix Madefor Display, Instrument Sans and Spline Sans Mono are not bundled (no network when built). `Fonts` in `Tokens.kt` falls back to
system sans/mono with identical sizes and weights. To add them: download the OFL files, put them in `res/font/`, and change three lines in `Fonts`.

## Bluetooth
Real Android BLE: runtime permissions (API 31+ scan/connect; location ≤ API 30), adapter checks, scan with timeout, GATT connect with 15 s timeout,
service discovery, serialized operation queue, Battery (0x180F/0x2A19), Heart Rate notifications (0x180D/0x2A37), Device Information (0x180A),
reconnect with 1→30 s backoff capped at 6 attempts, scan stopped when the app is backgrounded.
Connection is held only while the app process is alive (no foreground service).

## Hardware honesty
* Nothing is ever written to the Nordic UART characteristics; the service is only detected. No commands, UUIDs or protocols are invented.
* Steps, calories, sleep, SpO2 have no documented characteristic: they show "Not supported by this device" (never 0). Sample values appear only in labelled **Demo mode**.
* Notification delivery, watch-face transfer, boot-animation transfer and firmware update are **unavailable** (disabled with explanation). Designs are saved on the phone only.
* A Bluetooth name is not treated as proof of PRISM OS; devices are only "KaHa WA37V1 candidate" from services + manufacturer string.
* Not verified on a physical watch. Unit tests cover parsers, backoff, GATT queue and capability logic.
